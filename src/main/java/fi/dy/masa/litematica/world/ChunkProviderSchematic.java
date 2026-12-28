package fi.dy.masa.litematica.world;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ChunkProviderClient;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public class ChunkProviderSchematic extends ChunkProviderClient
{
    private final World world;
    private final Map<Long, Chunk> loadedChunks = new HashMap<>();
    private Chunk lastChunk;

    public ChunkProviderSchematic(World world)
    {
        super(world);

        this.world = world;
    }

    public Collection<Chunk> getLoadedChunks()
    {
        return new ArrayList<>(this.loadedChunks.values());
    }

    @Override
    public boolean chunkExists(int chunkX, int chunkZ)
    {
        return this.loadedChunks.containsKey(ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ));
    }

    @Override
    public Chunk loadChunk(int chunkX, int chunkZ)
    {
        Chunk chunk = new ChunkSchematic(this.world, chunkX, chunkZ);

        this.loadedChunks.put(ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ), chunk);
        this.lastChunk = null;
        chunk.setChunkLoaded(true);

        return chunk;
    }

    @Override
    public void unloadChunk(int chunkX, int chunkZ)
    {
        Chunk chunk = this.loadedChunks.remove(ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ));
        this.lastChunk = null;

        if (chunk != null)
        {
            chunk.onChunkUnload();
        }
    }

    @Override
    public Chunk provideChunk(int chunkX, int chunkZ)
    {
        Chunk last = this.lastChunk;

        if (last != null && last.xPosition == chunkX && last.zPosition == chunkZ)
        {
            return last;
        }

        Chunk chunk = this.loadedChunks.get(ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ));

        if (chunk == null)
        {
            return super.provideChunk(chunkX, chunkZ);
        }

        this.lastChunk = chunk;
        return chunk;
    }

    @Override
    public Chunk getLoadedChunk(int chunkX, int chunkZ)
    {
        return this.loadedChunks.get(ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ));
    }

    @Override
    public boolean unloadQueuedChunks()
    {
        return false;
    }
}
