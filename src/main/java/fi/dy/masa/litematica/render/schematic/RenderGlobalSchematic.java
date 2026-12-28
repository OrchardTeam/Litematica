package fi.dy.masa.litematica.render.schematic;

import net.lax1dude.eaglercraft.v1_8.HString;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.lax1dude.eaglercraft.v1_8.opengl.WorldRenderer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ClassInheritanceMultiMap;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.IWorldAccess;
import net.minecraft.world.chunk.Chunk;
import fi.dy.masa.eagler.Chunks;
import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.render.schematic.RenderChunkSchematicVbo.OverlayRenderType;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.LayerRange;
import fi.dy.masa.malilib.util.SubChunkPos;

public class RenderGlobalSchematic implements IWorldAccess
{
    private final Minecraft mc;
    private final RenderManager renderManager;
    private final BlockRendererDispatcher dispatcher;
    private final BufferBuilderCache buffers = new BufferBuilderCache();
    private final Map<SubChunkPos, RenderChunkSchematicVbo> renderChunks = new HashMap<>();
    private final List<RenderChunkSchematicVbo> renderInfos = new ArrayList<>(1024);
    private Set<RenderChunkSchematicVbo> chunksToUpdate = new LinkedHashSet<>();
    private WorldClient world;
    private double lastViewEntityX = Double.MIN_VALUE;
    private double lastViewEntityY = Double.MIN_VALUE;
    private double lastViewEntityZ = Double.MIN_VALUE;
    private float lastViewEntityPitch = Float.MIN_VALUE;
    private float lastViewEntityYaw = Float.MIN_VALUE;
    private double viewX;
    private double viewY;
    private double viewZ;

    private int renderDistanceChunks = -1;
    private int renderEntitiesStartupCounter = 2;
    private int countEntitiesTotal;
    private int countEntitiesRendered;
    private int countEntitiesHidden;

    private double prevRenderSortX;
    private double prevRenderSortY;
    private double prevRenderSortZ;
    private boolean displayListEntitiesDirty = true;

    public RenderGlobalSchematic(Minecraft mc)
    {
        this.mc = mc;
        this.renderManager = mc.getRenderManager();
        this.dispatcher = mc.getBlockRendererDispatcher();
    }

    public void markNeedsUpdate()
    {
        this.displayListEntitiesDirty = true;
    }

    public String getDebugInfoRenders()
    {
        return HString.format("C: %d/%d %sD: %d, L: %d, pC: %03d", this.getRenderedChunks(), this.renderChunks.size(), this.mc.renderChunksMany ? "(s) " : "", this.renderDistanceChunks, 0, this.chunksToUpdate.size());
    }

    public String getDebugInfoEntities()
    {
        return "E: " + this.countEntitiesRendered + "/" + this.countEntitiesTotal + ", B: " + this.countEntitiesHidden;
    }

    private int getRenderedChunks()
    {
        int count = 0;

        for (RenderChunkSchematicVbo renderChunk : this.renderInfos)
        {
            if (renderChunk.isEmpty() == false)
            {
                ++count;
            }
        }

        return count;
    }

    public void setWorldAndLoadRenderers(@Nullable WorldClient worldClientIn)
    {
        if (this.world != null)
        {
            this.world.removeWorldAccess(this);
        }

        this.world = worldClientIn;
        this.loadRenderers();

        if (worldClientIn != null)
        {
            worldClientIn.addWorldAccess(this);
        }
    }

    public void loadRenderers()
    {
        this.displayListEntitiesDirty = true;
        this.renderDistanceChunks = this.mc.gameSettings.renderDistanceChunks;
        this.chunksToUpdate.clear();
        this.renderInfos.clear();

        for (RenderChunkSchematicVbo renderChunk : this.renderChunks.values())
        {
            renderChunk.deleteGlResources();
        }

        this.renderChunks.clear();
        this.renderEntitiesStartupCounter = 2;
    }

    public void setupTerrain(Entity viewEntity, double partialTicks, ICamera camera)
    {
        if (this.world == null)
        {
            return;
        }

        if (this.mc.gameSettings.renderDistanceChunks != this.renderDistanceChunks)
        {
            this.loadRenderers();
        }

        double x = viewEntity.lastTickPosX + (viewEntity.posX - viewEntity.lastTickPosX) * partialTicks;
        double y = viewEntity.lastTickPosY + (viewEntity.posY - viewEntity.lastTickPosY) * partialTicks;
        double z = viewEntity.lastTickPosZ + (viewEntity.posZ - viewEntity.lastTickPosZ) * partialTicks;
        this.viewX = x;
        this.viewY = y;
        this.viewZ = z;

        BlockPos viewPos = new BlockPos(x, y + (double) viewEntity.getEyeHeight(), z);
        final int centerChunkX = (viewPos.getX() >> 4);
        final int centerChunkZ = (viewPos.getZ() >> 4);
        final int renderDistance = this.mc.gameSettings.renderDistanceChunks;
        SubChunkPos viewSubChunk = new SubChunkPos(centerChunkX, viewPos.getY() >> 4, centerChunkZ);

        this.displayListEntitiesDirty = this.displayListEntitiesDirty || this.chunksToUpdate.isEmpty() == false ||
                x != this.lastViewEntityX ||
                y != this.lastViewEntityY ||
                z != this.lastViewEntityZ ||
                viewEntity.rotationPitch != this.lastViewEntityPitch ||
                viewEntity.rotationYaw != this.lastViewEntityYaw;
        this.lastViewEntityX = x;
        this.lastViewEntityY = y;
        this.lastViewEntityZ = z;
        this.lastViewEntityPitch = viewEntity.rotationPitch;
        this.lastViewEntityYaw = viewEntity.rotationYaw;

        if (this.displayListEntitiesDirty)
        {
            this.displayListEntitiesDirty = false;
            this.renderInfos.clear();

            Set<SubChunkPos> set = DataManager.getSchematicPlacementManager().getAllTouchedSubChunks();
            this.removeUntouchedChunks(set, centerChunkX, centerChunkZ, renderDistance);

            List<SubChunkPos> positions = new ArrayList<>(set);
            Collections.sort(positions, new SubChunkPos.DistanceComparator(viewSubChunk));

            for (int i = 0; i < positions.size(); ++i)
            {
                SubChunkPos subChunk = positions.get(i);

                // Only render sub-chunks that are within the client's render distance, and that
                // have been already properly loaded on the client
                if (Math.abs(subChunk.getX() - centerChunkX) <= renderDistance &&
                    Math.abs(subChunk.getZ() - centerChunkZ) <= renderDistance &&
                    subChunk.getY() >= 0 && subChunk.getY() < 16 &&
                    Chunks.isLoaded(this.world, subChunk.getX(), subChunk.getZ()))
                {
                    RenderChunkSchematicVbo renderChunk = this.renderChunks.get(subChunk);

                    if (renderChunk == null)
                    {
                        renderChunk = new RenderChunkSchematicVbo(this.world, this, subChunk);
                        this.renderChunks.put(subChunk, renderChunk);
                    }

                    if (camera.isBoundingBoxInFrustum(renderChunk.boundingBox))
                    {
                        if (renderChunk.needsUpdate() && subChunk.equals(viewSubChunk))
                        {
                            renderChunk.setNeedsUpdate(true);
                        }

                        this.renderInfos.add(renderChunk);
                    }
                }
            }
        }

        Set<RenderChunkSchematicVbo> set = this.chunksToUpdate;
        this.chunksToUpdate = new LinkedHashSet<>();

        for (RenderChunkSchematicVbo renderChunk : this.renderInfos)
        {
            if (renderChunk.needsUpdate())
            {
                this.displayListEntitiesDirty = true;

                if (renderChunk.needsImmediateUpdate())
                {
                    this.rebuild(renderChunk);
                }
                else
                {
                    this.chunksToUpdate.add(renderChunk);
                }
            }
        }

        for (RenderChunkSchematicVbo renderChunk : set)
        {
            if (renderChunk.needsUpdate())
            {
                this.chunksToUpdate.add(renderChunk);
            }
        }
    }

    private void removeUntouchedChunks(Set<SubChunkPos> touched, int centerChunkX, int centerChunkZ, int renderDistance)
    {
        Iterator<Map.Entry<SubChunkPos, RenderChunkSchematicVbo>> iterator = this.renderChunks.entrySet().iterator();

        while (iterator.hasNext())
        {
            Map.Entry<SubChunkPos, RenderChunkSchematicVbo> entry = iterator.next();
            SubChunkPos pos = entry.getKey();

            if (touched.contains(pos) == false ||
                Math.abs(pos.getX() - centerChunkX) > renderDistance + 1 ||
                Math.abs(pos.getZ() - centerChunkZ) > renderDistance + 1)
            {
                this.chunksToUpdate.remove(entry.getValue());
                entry.getValue().deleteGlResources();
                iterator.remove();
            }
        }
    }

    private void rebuild(RenderChunkSchematicVbo renderChunk)
    {
        renderChunk.clearNeedsUpdate();
        renderChunk.rebuildChunk((float) this.viewX, (float) this.viewY, (float) this.viewZ, this.buffers);
    }

    public void updateChunks(long finishTimeNano)
    {
        Iterator<RenderChunkSchematicVbo> iterator = this.chunksToUpdate.iterator();

        while (iterator.hasNext())
        {
            RenderChunkSchematicVbo renderChunk = iterator.next();
            iterator.remove();
            this.rebuild(renderChunk);
            this.displayListEntitiesDirty = true;

            if (finishTimeNano - EagRuntime.nanoTime() < 0L)
            {
                break;
            }
        }
    }

    public int renderBlockLayer(EnumWorldBlockLayer blockLayerIn, double partialTicks, Entity entityIn)
    {
        RenderUtils.disableItemLighting();

        if (blockLayerIn == EnumWorldBlockLayer.TRANSLUCENT)
        {
            double diffX = entityIn.posX - this.prevRenderSortX;
            double diffY = entityIn.posY - this.prevRenderSortY;
            double diffZ = entityIn.posZ - this.prevRenderSortZ;

            if (diffX * diffX + diffY * diffY + diffZ * diffZ > 1.0D)
            {
                this.prevRenderSortX = entityIn.posX;
                this.prevRenderSortY = entityIn.posY;
                this.prevRenderSortZ = entityIn.posZ;
                int i = 0;

                for (RenderChunkSchematicVbo renderChunk : this.renderInfos)
                {
                    if ((renderChunk.hasLayer(blockLayerIn) || renderChunk.hasOverlay(OverlayRenderType.QUAD)) && i++ < 15)
                    {
                        renderChunk.resortTransparency((float) this.viewX, (float) this.viewY, (float) this.viewZ, this.buffers);
                    }
                }
            }
        }

        boolean reverse = blockLayerIn == EnumWorldBlockLayer.TRANSLUCENT;
        int startIndex = reverse ? this.renderInfos.size() - 1 : 0;
        int stopIndex = reverse ? -1 : this.renderInfos.size();
        int increment = reverse ? -1 : 1;
        int count = 0;

        this.mc.entityRenderer.enableLightmap();

        for (int i = startIndex; i != stopIndex; i += increment)
        {
            RenderChunkSchematicVbo renderChunk = this.renderInfos.get(i);

            if (renderChunk.hasLayer(blockLayerIn))
            {
                ++count;
                this.pushTranslation(renderChunk);
                renderChunk.renderLayer(blockLayerIn);
                GlStateManager.popMatrix();
            }
        }

        this.mc.entityRenderer.disableLightmap();

        return count;
    }

    private void pushTranslation(RenderChunkSchematicVbo renderChunk)
    {
        BlockPos pos = renderChunk.getPosition();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) (pos.getX() - this.viewX), (float) (pos.getY() - this.viewY), (float) (pos.getZ() - this.viewZ));
    }

    public void renderBlockOverlays()
    {
        this.renderBlockOverlay(OverlayRenderType.OUTLINE);
        this.renderBlockOverlay(OverlayRenderType.QUAD);
    }

    private void renderBlockOverlay(OverlayRenderType type)
    {
        for (int i = this.renderInfos.size() - 1; i >= 0; --i)
        {
            RenderChunkSchematicVbo renderChunk = this.renderInfos.get(i);

            if (renderChunk.hasOverlay(type))
            {
                this.pushTranslation(renderChunk);
                renderChunk.renderOverlay(type);
                GlStateManager.popMatrix();
            }
        }
    }

    public boolean renderBlock(IBlockState state, BlockPos pos, IBlockAccess blockAccess, WorldRenderer buffer)
    {
        if (state.getBlock().getRenderType() == 3)
        {
            boolean checkSides = Configs.Visuals.RENDER_BLOCKS_AS_TRANSLUCENT.getBooleanValue() == false ||
                                 Configs.Visuals.RENDER_TRANSLUCENT_INNER_SIDES.getBooleanValue() == false;
            state.getBlock().setBlockBoundsBasedOnState(blockAccess, pos);
            return this.dispatcher.getBlockModelRenderer().renderModel(blockAccess, this.getModelForState(state), state, pos, buffer, checkSides);
        }

        return this.dispatcher.renderBlock(state, pos, blockAccess, buffer);
    }

    public IBakedModel getModelForState(IBlockState state)
    {
        return this.dispatcher.getBlockModelShapes().getModelForState(state);
    }

    public void renderEntities(Entity renderViewEntity, ICamera camera, float partialTicks)
    {
        if (this.renderEntitiesStartupCounter > 0)
        {
            --this.renderEntitiesStartupCounter;
            return;
        }

        this.countEntitiesRendered = 0;
        this.countEntitiesHidden = 0;
        this.countEntitiesTotal = this.world.getLoadedEntityList().size();

        TileEntityRendererDispatcher tileRenderer = TileEntityRendererDispatcher.instance;
        tileRenderer.cacheActiveRenderInfo(this.world, this.mc.getTextureManager(), this.mc.fontRendererObj, renderViewEntity, partialTicks);
        this.renderManager.cacheActiveRenderInfo(this.world, this.mc.fontRendererObj, renderViewEntity, this.mc.pointedEntity, this.mc.gameSettings, partialTicks);
        TileEntityRendererDispatcher.staticPlayerX = this.viewX;
        TileEntityRendererDispatcher.staticPlayerY = this.viewY;
        TileEntityRendererDispatcher.staticPlayerZ = this.viewZ;
        this.renderManager.setRenderPosition(this.viewX, this.viewY, this.viewZ);
        this.mc.entityRenderer.enableLightmap();

        LayerRange layerRange = DataManager.getRenderLayerRange();

        for (RenderChunkSchematicVbo renderChunk : this.renderInfos)
        {
            BlockPos pos = renderChunk.getPosition();
            Chunk chunk = this.world.getChunkFromBlockCoords(pos);
            ClassInheritanceMultiMap<Entity> entities = chunk.getEntityLists()[pos.getY() / 16];

            for (Entity entity : entities)
            {
                if (layerRange.isPositionWithinRange((int) entity.posX, (int) entity.posY, (int) entity.posZ) &&
                    this.renderManager.shouldRender(entity, camera, this.viewX, this.viewY, this.viewZ))
                {
                    ++this.countEntitiesRendered;
                    this.renderManager.renderEntityStatic(entity, 0f, false);
                }
            }
        }

        RenderUtils.enableItemLighting();

        for (RenderChunkSchematicVbo renderChunk : this.renderInfos)
        {
            for (TileEntity te : renderChunk.getTileEntities())
            {
                tileRenderer.renderTileEntity(te, partialTicks, -1);
            }
        }

        this.mc.entityRenderer.disableLightmap();
        tileRenderer.setWorld(this.mc.theWorld);
        this.renderManager.set(this.mc.theWorld);
    }

    @Override
    public void markBlockForUpdate(BlockPos pos)
    {
        this.markBlockRangeForRenderUpdate(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
    }

    @Override
    public void notifyLightSet(BlockPos pos)
    {
        // NO-OP
    }

    @Override
    public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2)
    {
        for (RenderChunkSchematicVbo renderChunk : this.renderChunks.values())
        {
            BlockPos pos = renderChunk.getPosition();

            if (pos.getX() <= x2 && pos.getX() + 15 >= x1 &&
                pos.getY() <= y2 && pos.getY() + 15 >= y1 &&
                pos.getZ() <= z2 && pos.getZ() + 15 >= z1)
            {
                renderChunk.setNeedsUpdate(false);
                this.displayListEntitiesDirty = true;
            }
        }
    }

    @Override
    public void playSound(String name, double x, double y, double z, float volume, float pitch)
    {
        // NO-OP
    }

    @Override
    public void playSoundToNearExcept(EntityPlayer player, String name, double x, double y, double z, float volume, float pitch)
    {
        // NO-OP
    }

    @Override
    public void spawnParticle(int id, boolean ignoreRange, double x, double y, double z, double xOffset, double yOffset, double zOffset, int... data)
    {
        // NO-OP
    }

    @Override
    public void onEntityAdded(Entity entity)
    {
        // NO-OP
    }

    @Override
    public void onEntityRemoved(Entity entity)
    {
        // NO-OP
    }

    @Override
    public void playRecord(String name, BlockPos pos)
    {
        // NO-OP
    }

    @Override
    public void broadcastSound(int id, BlockPos pos, int data)
    {
        // NO-OP
    }

    @Override
    public void playAuxSFX(EntityPlayer player, int id, BlockPos pos, int data)
    {
        // NO-OP
    }

    @Override
    public void sendBlockBreakProgress(int id, BlockPos pos, int progress)
    {
        // NO-OP
    }
}
