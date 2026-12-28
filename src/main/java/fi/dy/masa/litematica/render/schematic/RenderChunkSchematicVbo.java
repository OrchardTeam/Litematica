package fi.dy.masa.litematica.render.schematic;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.lax1dude.eaglercraft.v1_8.opengl.EaglercraftGPU;
import net.lax1dude.eaglercraft.v1_8.opengl.WorldRenderer;
import net.lax1dude.eaglercraft.v1_8.opengl.WorldVertexBufferUploader;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.Vec3i;
import net.minecraft.world.World;
import fi.dy.masa.eagler.GL11;
import fi.dy.masa.eagler.MutableBlockPos;
import fi.dy.masa.eagler.States;
import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.render.RenderUtils;
import fi.dy.masa.litematica.util.OverlayType;
import fi.dy.masa.litematica.util.PositionUtils;
import fi.dy.masa.malilib.util.Color4f;
import fi.dy.masa.malilib.util.IntBoundingBox;
import fi.dy.masa.malilib.util.LayerRange;
import fi.dy.masa.malilib.util.SubChunkPos;

public class RenderChunkSchematicVbo
{
    public static int schematicRenderChunksUpdated;

    private final RenderGlobalSchematic renderGlobal;
    private final World world;
    private final BlockPos position;
    public final AxisAlignedBB boundingBox;
    private final int[] displayLists = new int[EnumWorldBlockLayer._VALUES.length];
    private final int[] overlayLists = new int[OverlayRenderType.values().length];
    private final WorldRenderer.State[] overlayStates = new WorldRenderer.State[OverlayRenderType.values().length];
    private WorldRenderer.State translucentState;
    private final List<TileEntity> tileEntities = new ArrayList<>();
    private final List<IntBoundingBox> boxes = new ArrayList<>();
    private final EnumSet<EnumWorldBlockLayer> startedLayers = EnumSet.noneOf(EnumWorldBlockLayer.class);
    private final EnumSet<OverlayRenderType> existingOverlays = EnumSet.noneOf(OverlayRenderType.class);
    private boolean ignoreFluidsAsExtra;
    private boolean needsUpdate = true;
    private boolean needsImmediateUpdate;

    private ChunkCacheSchematic schematicWorldView;
    private ChunkCacheSchematic layeredWorldView;
    private ChunkCacheSchematic clientWorldView;
    private Color4f overlayColor;

    public RenderChunkSchematicVbo(World worldIn, RenderGlobalSchematic renderGlobalIn, SubChunkPos pos)
    {
        this.world = worldIn;
        this.renderGlobal = renderGlobalIn;
        this.position = new BlockPos(pos.getX() << 4, pos.getY() << 4, pos.getZ() << 4);
        this.boundingBox = new AxisAlignedBB(this.position, this.position.add(16, 16, 16));

        for (int i = 0; i < this.displayLists.length; ++i)
        {
            this.displayLists[i] = GLAllocation.generateDisplayLists();
        }

        for (int i = 0; i < this.overlayLists.length; ++i)
        {
            this.overlayLists[i] = GLAllocation.generateDisplayLists();
        }
    }

    public BlockPos getPosition()
    {
        return this.position;
    }

    public List<TileEntity> getTileEntities()
    {
        return this.tileEntities;
    }

    public boolean needsUpdate()
    {
        return this.needsUpdate;
    }

    public boolean needsImmediateUpdate()
    {
        return this.needsUpdate && this.needsImmediateUpdate;
    }

    public void setNeedsUpdate(boolean immediate)
    {
        this.needsImmediateUpdate = immediate || this.needsImmediateUpdate();
        this.needsUpdate = true;
    }

    public void clearNeedsUpdate()
    {
        this.needsUpdate = false;
        this.needsImmediateUpdate = false;
    }

    public boolean isEmpty()
    {
        return this.startedLayers.isEmpty() && this.existingOverlays.isEmpty();
    }

    public boolean hasLayer(EnumWorldBlockLayer layer)
    {
        return this.startedLayers.contains(layer);
    }

    public boolean hasOverlay(OverlayRenderType type)
    {
        return this.existingOverlays.contains(type);
    }

    public void renderLayer(EnumWorldBlockLayer layer)
    {
        EaglercraftGPU.glCallList(this.displayLists[layer.ordinal()]);
    }

    public void renderOverlay(OverlayRenderType type)
    {
        EaglercraftGPU.glCallList(this.overlayLists[type.ordinal()]);
    }

    private void releaseStates()
    {
        if (this.translucentState != null)
        {
            this.translucentState.release();
            this.translucentState = null;
        }

        for (int i = 0; i < this.overlayStates.length; ++i)
        {
            if (this.overlayStates[i] != null)
            {
                this.overlayStates[i].release();
                this.overlayStates[i] = null;
            }
        }
    }

    public void deleteGlResources()
    {
        this.releaseStates();

        for (int list : this.displayLists)
        {
            GLAllocation.deleteDisplayLists(list);
        }

        for (int list : this.overlayLists)
        {
            GLAllocation.deleteDisplayLists(list);
        }
    }

    public void resortTransparency(float x, float y, float z, BufferBuilderCache buffers)
    {
        if (this.translucentState != null)
        {
            WorldRenderer buffer = buffers.getBuffer(EnumWorldBlockLayer.TRANSLUCENT);
            this.preRenderBlocks(buffer);
            buffer.setVertexState(this.translucentState);
            this.postRenderBlocks(EnumWorldBlockLayer.TRANSLUCENT, x, y, z, buffer);
        }

        OverlayRenderType type = OverlayRenderType.QUAD;

        if (Configs.Visuals.ENABLE_SCHEMATIC_OVERLAY.getBooleanValue() && this.overlayStates[type.ordinal()] != null)
        {
            WorldRenderer buffer = buffers.getOverlayBuffer(type);
            this.preRenderOverlay(buffer, type);
            buffer.setVertexState(this.overlayStates[type.ordinal()]);
            this.postRenderOverlay(type, x, y, z, buffer);
        }
    }

    public void rebuildChunk(float x, float y, float z, BufferBuilderCache buffers)
    {
        LayerRange range = DataManager.getRenderLayerRange();

        this.releaseStates();
        this.rebuildWorldView();
        this.tileEntities.clear();
        this.startedLayers.clear();
        this.existingOverlays.clear();

        if (this.boxes.isEmpty() == false &&
            (this.schematicWorldView.isEmpty() == false || this.clientWorldView.isEmpty() == false) &&
             range.intersects(new SubChunkPos(this.position.getX() >> 4, this.position.getY() >> 4, this.position.getZ() >> 4)))
        {
            ++schematicRenderChunksUpdated;

            for (IntBoundingBox box : this.boxes)
            {
                box = range.getClampedBox(box);

                // The rendered layer(s) don't intersect this sub-volume
                if (box == null)
                {
                    continue;
                }

                BlockPos posFrom = new BlockPos(box.minX, box.minY, box.minZ);
                BlockPos posTo   = new BlockPos(box.maxX, box.maxY, box.maxZ);

                for (BlockPos posMutable : BlockPos.getAllInBoxMutable(posFrom, posTo))
                {
                    this.renderBlocksAndOverlay(posMutable, buffers);
                }
            }

            for (EnumWorldBlockLayer layer : this.startedLayers)
            {
                this.postRenderBlocks(layer, x, y, z, buffers.getBuffer(layer));
            }

            for (OverlayRenderType type : this.existingOverlays)
            {
                this.postRenderOverlay(type, x, y, z, buffers.getOverlayBuffer(type));
            }
        }
    }

    protected void renderBlocksAndOverlay(BlockPos pos, BufferBuilderCache buffers)
    {
        IBlockState stateSchematic = this.schematicWorldView.getBlockState(pos);
        IBlockState stateClient    = this.clientWorldView.getBlockState(pos);
        stateSchematic = States.actual(stateSchematic, this.schematicWorldView, pos);
        stateClient = States.actual(stateClient, this.clientWorldView, pos);
        Block blockSchematic = stateSchematic.getBlock();
        Block blockClient = stateClient.getBlock();
        boolean clientHasAir = blockClient == Blocks.air;
        boolean schematicHasAir = blockSchematic == Blocks.air;
        boolean missing = false;

        if (clientHasAir && schematicHasAir)
        {
            return;
        }

        this.overlayColor = null;

        // Schematic has a block, client has air
        if (clientHasAir || (stateSchematic != stateClient && Configs.Visuals.RENDER_COLLIDING_SCHEMATIC_BLOCKS.getBooleanValue()))
        {
            if (blockSchematic.hasTileEntity())
            {
                this.addTileEntity(pos);
            }

            EnumWorldBlockLayer layer = Configs.Visuals.RENDER_BLOCKS_AS_TRANSLUCENT.getBooleanValue() ? EnumWorldBlockLayer.TRANSLUCENT : blockSchematic.getBlockLayer();

            if (stateSchematic.getBlock().getRenderType() != -1)
            {
                WorldRenderer bufferSchematic = buffers.getBuffer(layer);

                if (this.startedLayers.contains(layer) == false)
                {
                    this.startedLayers.add(layer);
                    this.preRenderBlocks(bufferSchematic);
                }

                this.renderGlobal.renderBlock(stateSchematic, pos, this.layeredWorldView, bufferSchematic);

                if (clientHasAir)
                {
                    missing = true;
                }
            }
        }

        if (Configs.Visuals.ENABLE_SCHEMATIC_OVERLAY.getBooleanValue())
        {
            OverlayType type = this.getOverlayType(stateSchematic, stateClient);

            this.overlayColor = this.getOverlayColor(type);

            if (this.overlayColor != null)
            {
                this.renderOverlay(type, pos, stateSchematic, missing, buffers);
            }
        }
    }

    protected void renderOverlay(OverlayType type, BlockPos pos, IBlockState stateSchematic, boolean missing, BufferBuilderCache buffers)
    {
        if (Configs.Visuals.SCHEMATIC_OVERLAY_ENABLE_SIDES.getBooleanValue())
        {
            WorldRenderer bufferOverlayQuads = buffers.getOverlayBuffer(OverlayRenderType.QUAD);

            if (this.existingOverlays.contains(OverlayRenderType.QUAD) == false)
            {
                this.preRenderOverlay(bufferOverlayQuads, OverlayRenderType.QUAD);
            }

            if (Configs.Visuals.OVERLAY_REDUCED_INNER_SIDES.getBooleanValue())
            {
                MutableBlockPos posMutable = new MutableBlockPos();

                for (int i = 0; i < 6; ++i)
                {
                    EnumFacing side = PositionUtils.FACING_ALL[i];
                    posMutable.setPos(pos.getX() + side.getFrontOffsetX(), pos.getY() + side.getFrontOffsetY(), pos.getZ() + side.getFrontOffsetZ());
                    IBlockState adjStateSchematic = this.schematicWorldView.getBlockState(posMutable);
                    IBlockState adjStateClient    = this.clientWorldView.getBlockState(posMutable);

                    OverlayType typeAdj = this.getOverlayType(adjStateSchematic, adjStateClient);

                    // Only render the model-based outlines or sides for missing blocks
                    if (missing && Configs.Visuals.SCHEMATIC_OVERLAY_MODEL_SIDES.getBooleanValue())
                    {
                        IBakedModel bakedModel = this.renderGlobal.getModelForState(stateSchematic);

                        if (type.getRenderPriority() > typeAdj.getRenderPriority() ||
                            stateSchematic.getBlock().isFullCube() == false)
                        {
                            RenderUtils.drawBlockModelQuadOverlayBatched(bakedModel, stateSchematic, pos, side, this.overlayColor, 0, bufferOverlayQuads);
                        }
                    }
                    else
                    {
                        if (type.getRenderPriority() > typeAdj.getRenderPriority())
                        {
                            fi.dy.masa.malilib.render.RenderUtils.drawBlockSpaceSideBatchedQuads(pos, side, this.overlayColor, 0, bufferOverlayQuads);
                        }
                    }
                }

            }
            else
            {
                // Only render the model-based outlines or sides for missing blocks
                if (missing && Configs.Visuals.SCHEMATIC_OVERLAY_MODEL_SIDES.getBooleanValue())
                {
                    IBakedModel bakedModel = this.renderGlobal.getModelForState(stateSchematic);
                    RenderUtils.drawBlockModelQuadOverlayBatched(bakedModel, stateSchematic, pos, this.overlayColor, 0, bufferOverlayQuads);
                }
                else
                {
                    fi.dy.masa.malilib.render.RenderUtils.drawBlockSpaceAllSidesBatchedQuads(pos, this.overlayColor, 0, bufferOverlayQuads);
                }
            }
        }

        if (Configs.Visuals.SCHEMATIC_OVERLAY_ENABLE_OUTLINES.getBooleanValue())
        {
            WorldRenderer bufferOverlayOutlines = buffers.getOverlayBuffer(OverlayRenderType.OUTLINE);

            if (this.existingOverlays.contains(OverlayRenderType.OUTLINE) == false)
            {
                this.preRenderOverlay(bufferOverlayOutlines, OverlayRenderType.OUTLINE);
            }

            this.overlayColor = new Color4f(this.overlayColor.r, this.overlayColor.g, this.overlayColor.b, 1f);

            if (Configs.Visuals.OVERLAY_REDUCED_INNER_SIDES.getBooleanValue())
            {
                OverlayType[][][] adjTypes = new OverlayType[3][3][3];
                MutableBlockPos posMutable = new MutableBlockPos();

                for (int y = 0; y <= 2; ++y)
                {
                    for (int z = 0; z <= 2; ++z)
                    {
                        for (int x = 0; x <= 2; ++x)
                        {
                            if (x != 1 || y != 1 || z != 1)
                            {
                                posMutable.setPos(pos.getX() + x - 1, pos.getY() + y - 1, pos.getZ() + z - 1);
                                IBlockState adjStateSchematic = this.schematicWorldView.getBlockState(posMutable);
                                IBlockState adjStateClient    = this.clientWorldView.getBlockState(posMutable);
                                adjTypes[x][y][z] = this.getOverlayType(adjStateSchematic, adjStateClient);
                            }
                            else
                            {
                                adjTypes[x][y][z] = type;
                            }
                        }
                    }
                }


                // Only render the model-based outlines or sides for missing blocks
                if (missing && Configs.Visuals.SCHEMATIC_OVERLAY_MODEL_OUTLINE.getBooleanValue())
                {
                    IBakedModel bakedModel = this.renderGlobal.getModelForState(stateSchematic);

                    // FIXME: how to implement this correctly here... >_>
                    if (stateSchematic.getBlock().isFullCube())
                    {
                        this.renderOverlayReducedEdges(pos, adjTypes, type, bufferOverlayOutlines);
                    }
                    else
                    {
                        RenderUtils.drawBlockModelOutlinesBatched(bakedModel, stateSchematic, pos, this.overlayColor, 0, bufferOverlayOutlines);
                    }
                }
                else
                {
                    this.renderOverlayReducedEdges(pos, adjTypes, type, bufferOverlayOutlines);
                }
            }
            else
            {
                // Only render the model-based outlines or sides for missing blocks
                if (missing && Configs.Visuals.SCHEMATIC_OVERLAY_MODEL_OUTLINE.getBooleanValue())
                {
                    IBakedModel bakedModel = this.renderGlobal.getModelForState(stateSchematic);
                    RenderUtils.drawBlockModelOutlinesBatched(bakedModel, stateSchematic, pos, this.overlayColor, 0, bufferOverlayOutlines);
                }
                else
                {
                    fi.dy.masa.malilib.render.RenderUtils.drawBlockSpaceAllOutlinesBatchedLines(pos, this.overlayColor, 0, bufferOverlayOutlines);
                }
            }
        }
    }

    protected void renderOverlayReducedEdges(BlockPos pos, OverlayType[][][] adjTypes, OverlayType typeSelf, WorldRenderer bufferOverlayOutlines)
    {
        OverlayType[] neighborTypes = new OverlayType[4];
        Vec3i[] neighborPositions = new Vec3i[4];
        int lines = 0;

        for (EnumFacing.Axis axis : PositionUtils.AXES_ALL)
        {
            for (int corner = 0; corner < 4; ++corner)
            {
                Vec3i[] offsets = PositionUtils.getEdgeNeighborOffsets(axis, corner);
                int index = -1;
                boolean hasCurrent = false;

                // Find the position(s) around a given edge line that have the shared greatest rendering priority
                for (int i = 0; i < 4; ++i)
                {
                    Vec3i offset = offsets[i];
                    OverlayType type = adjTypes[offset.getX() + 1][offset.getY() + 1][offset.getZ() + 1];

                    // type NONE
                    if (type == OverlayType.NONE)
                    {
                        continue;
                    }

                    // First entry, or sharing at least the current highest found priority
                    if (index == -1 || type.getRenderPriority() >= neighborTypes[index - 1].getRenderPriority())
                    {
                        // Actually a new highest priority, add it as the first entry and rewind the index
                        if (index < 0 || type.getRenderPriority() > neighborTypes[index - 1].getRenderPriority())
                        {
                            index = 0;
                        }
                        // else: Same priority as a previous entry, append this position

                        //System.out.printf("plop 0 axis: %s, corner: %d, i: %d, index: %d, type: %s\n", axis, corner, i, index, type);
                        neighborPositions[index] = new Vec3i(pos.getX() + offset.getX(), pos.getY() + offset.getY(), pos.getZ() + offset.getZ());
                        neighborTypes[index] = type;
                        // The self position is the first (offset = [0, 0, 0]) in the arrays
                        hasCurrent |= (i == 0);
                        ++index;
                    }
                }

                //System.out.printf("plop 1 index: %d, pos: %s\n", index, pos);
                // Found something to render, and the current block is among the highest priority for this edge
                if (index > 0 && hasCurrent)
                {
                    Vec3i posTmp = new Vec3i(pos.getX(), pos.getY(), pos.getZ());
                    int ind = -1;

                    for (int i = 0; i < index; ++i)
                    {
                        Vec3i tmp = neighborPositions[i];
                        //System.out.printf("posTmp: %s, tmp: %s\n", posTmp, tmp);

                        // Just prioritize the position to render a shared highest priority edge by the coordinates
                        if (tmp.getX() <= posTmp.getX() && tmp.getY() <= posTmp.getY() && tmp.getZ() <= posTmp.getZ())
                        {
                            posTmp = tmp;
                            ind = i;
                        }
                    }

                    // The current position is the one that should render this edge
                    if (posTmp.getX() == pos.getX() && posTmp.getY() == pos.getY() && posTmp.getZ() == pos.getZ())
                    {
                        //System.out.printf("plop 2 index: %d, ind: %d, pos: %s, off: %s\n", index, ind, pos, posTmp);
                        RenderUtils.drawBlockBoxEdgeBatchedLines(pos, axis, corner, this.overlayColor, bufferOverlayOutlines);
                        lines++;
                    }
                }
            }
        }
        //System.out.printf("typeSelf: %s, pos: %s, lines: %d\n", typeSelf, pos, lines);
    }

    protected OverlayType getOverlayType(IBlockState stateSchematic, IBlockState stateClient)
    {
        if (stateSchematic == stateClient)
        {
            return OverlayType.NONE;
        }
        else
        {
            boolean clientHasAir = stateClient.getBlock() == Blocks.air;
            boolean schematicHasAir = stateSchematic.getBlock() == Blocks.air;

            if (schematicHasAir)
            {
                return (clientHasAir || (this.ignoreFluidsAsExtra && stateClient.getBlock().getMaterial().isLiquid())) ? OverlayType.NONE : OverlayType.EXTRA;
            }
            else
            {
                if (clientHasAir)
                {
                    return OverlayType.MISSING;
                }
                // Wrong block
                else if (stateSchematic.getBlock() != stateClient.getBlock())
                {
                    return OverlayType.WRONG_BLOCK;
                }
                // Wrong state
                else
                {
                    return OverlayType.WRONG_STATE;
                }
            }
        }
    }

    @Nullable
    protected Color4f getOverlayColor(OverlayType overlayType)
    {
        Color4f overlayColor = null;

        switch (overlayType)
        {
            case MISSING:
                if (Configs.Visuals.SCHEMATIC_OVERLAY_TYPE_MISSING.getBooleanValue())
                {
                    overlayColor = Configs.Colors.SCHEMATIC_OVERLAY_COLOR_MISSING.getColor();
                }
                break;
            case EXTRA:
                if (Configs.Visuals.SCHEMATIC_OVERLAY_TYPE_EXTRA.getBooleanValue())
                {
                    overlayColor = Configs.Colors.SCHEMATIC_OVERLAY_COLOR_EXTRA.getColor();
                }
                break;
            case WRONG_BLOCK:
                if (Configs.Visuals.SCHEMATIC_OVERLAY_TYPE_WRONG_BLOCK.getBooleanValue())
                {
                    overlayColor = Configs.Colors.SCHEMATIC_OVERLAY_COLOR_WRONG_BLOCK.getColor();
                }
                break;
            case WRONG_STATE:
                if (Configs.Visuals.SCHEMATIC_OVERLAY_TYPE_WRONG_STATE.getBooleanValue())
                {
                    overlayColor = Configs.Colors.SCHEMATIC_OVERLAY_COLOR_WRONG_STATE.getColor();
                }
                break;
            default:
        }

        return overlayColor;
    }

    private void addTileEntity(BlockPos pos)
    {
        TileEntity te = this.schematicWorldView.getTileEntity(pos);

        if (te != null && TileEntityRendererDispatcher.instance.getSpecialRenderer(te) != null)
        {
            this.tileEntities.add(te);
        }
    }

    private void preRenderBlocks(WorldRenderer buffer)
    {
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        buffer.setTranslation(-this.position.getX(), -this.position.getY(), -this.position.getZ());
    }

    private void postRenderBlocks(EnumWorldBlockLayer layer, float x, float y, float z, WorldRenderer buffer)
    {
        if (layer == EnumWorldBlockLayer.TRANSLUCENT && buffer.getVertexCount() > 0)
        {
            buffer.func_181674_a(x, y, z);

            if (this.translucentState == null)
            {
                this.translucentState = buffer.func_181672_a();
            }
        }

        buffer.finishDrawing();
        WorldVertexBufferUploader.uploadDisplayList(this.displayLists[layer.ordinal()], buffer);
        buffer.setTranslation(0, 0, 0);
    }

    private void preRenderOverlay(WorldRenderer buffer, OverlayRenderType type)
    {
        this.existingOverlays.add(type);
        buffer.begin(type.getGlMode(), DefaultVertexFormats.POSITION_COLOR);
        buffer.setTranslation(-this.position.getX(), -this.position.getY(), -this.position.getZ());
    }

    private void postRenderOverlay(OverlayRenderType type, float x, float y, float z, WorldRenderer buffer)
    {
        if (type == OverlayRenderType.QUAD && buffer.getVertexCount() > 0)
        {
            buffer.func_181674_a(x, y, z);

            if (this.overlayStates[type.ordinal()] == null)
            {
                this.overlayStates[type.ordinal()] = buffer.func_181672_a();
            }
        }

        buffer.finishDrawing();
        WorldVertexBufferUploader.uploadDisplayList(this.overlayLists[type.ordinal()], buffer);
        buffer.setTranslation(0, 0, 0);
    }

    private void rebuildWorldView()
    {
        synchronized (this.boxes)
        {
            this.ignoreFluidsAsExtra = Configs.Visuals.IGNORE_FLUIDS_AS_EXTRA.getBooleanValue();
            this.schematicWorldView = new ChunkCacheSchematic(this.world, this.getPosition(), 2);
            this.layeredWorldView   = new ChunkCacheSchematic(this.world, this.getPosition(), 2, DataManager.getRenderLayerRange());
            this.clientWorldView    = new ChunkCacheSchematic(Minecraft.getMinecraft().theWorld, this.getPosition(), 2);

            BlockPos pos = this.getPosition();
            SubChunkPos subChunk = new SubChunkPos(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
            this.boxes.clear();
            this.boxes.addAll(DataManager.getSchematicPlacementManager().getTouchedBoxesInSubChunk(subChunk));
        }
    }

    public enum OverlayRenderType
    {
        OUTLINE     (GL11.GL_LINES),
        QUAD        (GL11.GL_QUADS);

        private final int glMode;

        private OverlayRenderType(int glMode)
        {
            this.glMode = glMode;
        }

        public int getGlMode()
        {
            return this.glMode;
        }
    }
}
