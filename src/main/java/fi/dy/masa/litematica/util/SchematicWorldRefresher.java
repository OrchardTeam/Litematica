package fi.dy.masa.litematica.util;

import fi.dy.masa.litematica.render.LitematicaRenderer;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.malilib.interfaces.IRangeChangeListener;
import fi.dy.masa.malilib.util.LayerRange;
import fi.dy.masa.malilib.util.SubChunkPos;
import net.minecraft.client.Minecraft;
import fi.dy.masa.eagler.Chunks;
import fi.dy.masa.litematica.render.schematic.RenderGlobalSchematic;
import fi.dy.masa.litematica.world.ChunkProviderSchematic;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public class SchematicWorldRefresher implements IRangeChangeListener
{
    public static final SchematicWorldRefresher INSTANCE = new SchematicWorldRefresher();

    @Override
    public void updateAll()
    {
        this.updateBetweenY(LayerRange.WORLD_VERTICAL_SIZE_MIN, LayerRange.WORLD_VERTICAL_SIZE_MAX);
    }

    @Override
    public void updateBetweenX(int minX, int maxX)
    {
        World world = SchematicWorldHandler.getSchematicWorld();

        if (world != null)
        {
            final int xMin = Math.min(minX, maxX);
            final int xMax = Math.max(minX, maxX);
            final int cxMin = (xMin >> 4);
            final int cxMax = (xMax >> 4);
            RenderGlobalSchematic rg = LitematicaRenderer.getInstance().getWorldRenderer();
            ChunkProviderSchematic schematicChunks = (ChunkProviderSchematic) world.getChunkProvider();
            World clientWorld = Minecraft.getMinecraft().theWorld;

            for (Chunk chunk : schematicChunks.getLoadedChunks())
            {
                // Only mark chunks that are actually rendered (if the schematic world contains more chunks)
                if (chunk.xPosition >= cxMin && chunk.xPosition <= cxMax && chunk.isEmpty() == false &&
                    Chunks.isLoaded(clientWorld, chunk.xPosition, chunk.zPosition))
                {
                    minX = Math.max( chunk.xPosition << 4      , xMin);
                    maxX = Math.min((chunk.xPosition << 4) + 15, xMax);
                    rg.markBlockRangeForRenderUpdate(minX, 0, (chunk.zPosition << 4), maxX, 255, (chunk.zPosition << 4) + 15);
                }
            }
        }
    }

    @Override
    public void updateBetweenY(int minY, int maxY)
    {
        World world = SchematicWorldHandler.getSchematicWorld();

        if (world != null)
        {
            RenderGlobalSchematic rg = LitematicaRenderer.getInstance().getWorldRenderer();
            ChunkProviderSchematic schematicChunks = (ChunkProviderSchematic) world.getChunkProvider();
            World clientWorld = Minecraft.getMinecraft().theWorld;

            for (Chunk chunk : schematicChunks.getLoadedChunks())
            {
                // Only mark chunks that are actually rendered (if the schematic world contains more chunks)
                if (chunk.isEmpty() == false && Chunks.isLoaded(clientWorld, chunk.xPosition, chunk.zPosition))
                {
                    rg.markBlockRangeForRenderUpdate((chunk.xPosition << 4) - 1, minY, (chunk.zPosition << 4) - 1, (chunk.xPosition << 4) + 16, maxY, (chunk.zPosition << 4) + 16);
                }
            }
        }
    }

    @Override
    public void updateBetweenZ(int minZ, int maxZ)
    {
        World world = SchematicWorldHandler.getSchematicWorld();

        if (world != null)
        {
            final int zMin = Math.min(minZ, maxZ);
            final int zMax = Math.max(minZ, maxZ);
            final int czMin = (zMin >> 4);
            final int czMax = (zMax >> 4);
            RenderGlobalSchematic rg = LitematicaRenderer.getInstance().getWorldRenderer();
            ChunkProviderSchematic schematicChunks = (ChunkProviderSchematic) world.getChunkProvider();
            World clientWorld = Minecraft.getMinecraft().theWorld;

            for (Chunk chunk : schematicChunks.getLoadedChunks())
            {
                // Only mark chunks that are actually rendered (if the schematic world contains more chunks)
                if (chunk.zPosition >= czMin && chunk.zPosition <= czMax && chunk.isEmpty() == false &&
                    Chunks.isLoaded(clientWorld, chunk.xPosition, chunk.zPosition))
                {
                    minZ = Math.max( chunk.zPosition << 4      , zMin);
                    maxZ = Math.min((chunk.zPosition << 4) + 15, zMax);
                    rg.markBlockRangeForRenderUpdate((chunk.xPosition << 4), 0, minZ, (chunk.xPosition << 4) + 15, 255, maxZ);
                }
            }
        }
    }

    public static void markSchematicChunkForRenderUpdate(SubChunkPos chunkPos)
    {
        World world = SchematicWorldHandler.getSchematicWorld();

        if (world != null)
        {
            ChunkProviderSchematic schematicChunks = (ChunkProviderSchematic) world.getChunkProvider();
            World clientWorld = Minecraft.getMinecraft().theWorld;

            if (schematicChunks.chunkExists(chunkPos.getX(), chunkPos.getZ()) && Chunks.isLoaded(clientWorld, chunkPos.getX(), chunkPos.getZ()))
            {
                RenderGlobalSchematic rg = LitematicaRenderer.getInstance().getWorldRenderer();
                rg.markBlockRangeForRenderUpdate((chunkPos.getX() << 4) - 1, (chunkPos.getY() << 4) - 1, (chunkPos.getZ() << 4) - 1,
                                                 (chunkPos.getX() << 4) + 1, (chunkPos.getY() << 4) + 1, (chunkPos.getZ() << 4) + 1);
            }
        }
    }

    public static void markSchematicChunksForRenderUpdate(ChunkCoordIntPair chunkPos)
    {
        World world = SchematicWorldHandler.getSchematicWorld();

        if (world != null)
        {
            ChunkProviderSchematic schematicChunks = (ChunkProviderSchematic) world.getChunkProvider();
            World clientWorld = Minecraft.getMinecraft().theWorld;

            if (schematicChunks.chunkExists(chunkPos.chunkXPos, chunkPos.chunkZPos) && Chunks.isLoaded(clientWorld, chunkPos.chunkXPos, chunkPos.chunkZPos))
            {
                RenderGlobalSchematic rg = LitematicaRenderer.getInstance().getWorldRenderer();
                rg.markBlockRangeForRenderUpdate((chunkPos.chunkXPos << 4) - 1,   0, (chunkPos.chunkZPos << 4) - 1,
                                                 (chunkPos.chunkXPos << 4) + 1, 255, (chunkPos.chunkZPos << 4) + 1);
            }
        }
    }

    public static void markSchematicChunkForRenderUpdate(BlockPos pos)
    {
        World world = SchematicWorldHandler.getSchematicWorld();

        if (world != null)
        {
            ChunkProviderSchematic schematicChunks = (ChunkProviderSchematic) world.getChunkProvider();
            World clientWorld = Minecraft.getMinecraft().theWorld;

            if (schematicChunks.chunkExists(pos.getX() >> 4, pos.getZ() >> 4) && Chunks.isLoaded(clientWorld, pos.getX() >> 4, pos.getZ() >> 4))
            {
                RenderGlobalSchematic rg = LitematicaRenderer.getInstance().getWorldRenderer();
                rg.markBlockRangeForRenderUpdate(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1,pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
            }
        }
    }
}
