package fi.dy.masa.eagler;

import net.minecraft.client.multiplayer.ChunkProviderClient;
import net.minecraft.world.World;

public class Chunks {
    public static boolean isLoaded(World world, int x, int z) {
        return !world.getChunkFromChunkCoords(x, z).isEmpty();
    }

    public static void load(World world, int x, int z) {
        ((ChunkProviderClient) world.getChunkProvider()).loadChunk(x, z);
    }

    public static void unload(World world, int x, int z) {
        ((ChunkProviderClient) world.getChunkProvider()).unloadChunk(x, z);
    }
}
