package fi.dy.masa.litematica.render.schematic;

import javax.annotation.Nullable;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.client.Minecraft;
import fi.dy.masa.malilib.util.LayerRange;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

public class ChunkCacheSchematic implements IBlockAccess
{
    private static final IBlockState AIR = Blocks.air.getDefaultState();

    protected int chunkStartX;
    protected int chunkStartZ;
    protected Chunk[][] chunkArray;
    protected boolean empty;
    protected World world;
    @Nullable
    private final LayerRange range;

    public ChunkCacheSchematic(World worldIn, BlockPos pos, int expand)
    {
        this(worldIn, pos, expand, null);
    }

    public ChunkCacheSchematic(World worldIn, BlockPos pos, int expand, @Nullable LayerRange range)
    {
        this.range = range;
        this.world = worldIn;
        this.chunkStartX = (pos.getX() - expand) >> 4;
        this.chunkStartZ = (pos.getZ() - expand) >> 4;
        int chunkEndX = (pos.getX() + expand + 15) >> 4;
        int chunkEndZ = (pos.getZ() + expand + 15) >> 4;
        this.chunkArray = new Chunk[chunkEndX - this.chunkStartX + 1][chunkEndZ - this.chunkStartZ + 1];
        this.empty = true;

        for (int cx = this.chunkStartX; cx <= chunkEndX; ++cx)
        {
            for (int cz = this.chunkStartZ; cz <= chunkEndZ; ++cz)
            {
                this.chunkArray[cx - this.chunkStartX][cz - this.chunkStartZ] = worldIn.getChunkFromChunkCoords(cx, cz);
            }
        }

        for (int cx = pos.getX() >> 4; cx <= (pos.getX() + 15) >> 4; ++cx)
        {
            for (int cz = pos.getZ() >> 4; cz <= (pos.getZ() + 15) >> 4; ++cz)
            {
                Chunk chunk = this.chunkArray[cx - this.chunkStartX][cz - this.chunkStartZ];

                if (chunk != null && chunk.getAreLevelsEmpty(pos.getY(), pos.getY() + 15) == false)
                {
                    this.empty = false;
                    break;
                }
            }
        }
    }

    public boolean isEmpty()
    {
        return this.empty;
    }

    @Override
    public IBlockState getBlockState(BlockPos pos)
    {
        if (pos.getY() >= 0 && pos.getY() < 256 && (this.range == null || this.range.isPositionWithinRange(pos)))
        {
            int cx = (pos.getX() >> 4) - this.chunkStartX;
            int cz = (pos.getZ() >> 4) - this.chunkStartZ;

            if (cx >= 0 && cx < this.chunkArray.length &&
                cz >= 0 && cz < this.chunkArray[cx].length)
            {
                Chunk chunk = this.chunkArray[cx][cz];

                if (chunk != null)
                {
                    return chunk.getBlockState(pos);
                }
            }
        }

        return AIR;
    }

    @Override
    public BiomeGenBase getBiomeGenForCoords(BlockPos pos)
    {
        return Minecraft.getMinecraft().theWorld.getBiomeGenForCoords(pos);
    }

    @Override
    @Nullable
    public TileEntity getTileEntity(BlockPos pos)
    {
        return this.getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK);
    }

    @Nullable
    public TileEntity getTileEntity(BlockPos pos, Chunk.EnumCreateEntityType type)
    {
        int i = (pos.getX() >> 4) - this.chunkStartX;
        int j = (pos.getZ() >> 4) - this.chunkStartZ;
        return this.chunkArray[i][j].getTileEntity(pos, type);
    }

    @Override
    public boolean isAirBlock(BlockPos pos)
    {
        return this.getBlockState(pos).getBlock().getMaterial() == Material.air;
    }

    @Override
    public int getCombinedLight(BlockPos pos, int lightValue)
    {
        int sky = 15;
        int block = 0;

        if (block < lightValue)
        {
            block = lightValue;
        }

        return sky << 20 | block << 4;
    }

    @Override
    public int getStrongPower(BlockPos pos, EnumFacing direction)
    {
        IBlockState state = this.getBlockState(pos);
        return state.getBlock().getStrongPower(this, pos, state, direction);
    }

    @Override
    public WorldType getWorldType()
    {
        return this.world.getWorldType();
    }

    @Override
    public int getBiomeColorForCoords(BlockPos pos, int index)
    {
        return Minecraft.getMinecraft().theWorld.getBiomeColorForCoords(pos, index);
    }

    @Override
    public boolean extendedLevelsInChunkCache()
    {
        return this.empty;
    }

    @Override
    public int getLightFor(EnumSkyBlock type, BlockPos pos)
    {
        return type == EnumSkyBlock.SKY ? 15 : 0;
    }
}
