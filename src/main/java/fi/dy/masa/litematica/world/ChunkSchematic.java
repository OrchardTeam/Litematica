package fi.dy.masa.litematica.world;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

public class ChunkSchematic extends Chunk
{
    private final IBlockState[][] states = new IBlockState[16][];

    public ChunkSchematic(World worldIn, int x, int z)
    {
        super(worldIn, x, z);

        this.setLightPopulated(true);
    }

    @Override
    public IBlockState getBlockState(BlockPos pos)
    {
        int y = pos.getY();
        IBlockState[] section = y >= 0 && y < 256 ? this.states[y >> 4] : null;
        IBlockState state = section != null ? section[getIndex(pos)] : null;

        return state != null ? state : Blocks.air.getDefaultState();
    }

    private static int getIndex(BlockPos pos)
    {
        return (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4 | (pos.getX() & 15);
    }

    @Override
    public IBlockState setBlockState(BlockPos pos, IBlockState state)
    {
        int x = pos.getX() & 15;
        int y = pos.getY();
        int z = pos.getZ() & 15;

        IBlockState stateOld = this.getBlockState(pos);

        if (stateOld == state)
        {
            return null;
        }
        else
        {
            Block blockNew = state.getBlock();
            Block blockOld = stateOld.getBlock();
            ExtendedBlockStorage storage = this.getBlockStorageArray()[y >> 4];

            if (storage == null)
            {
                if (blockNew == Blocks.air)
                {
                    return null;
                }

                storage = new ExtendedBlockStorage(y >> 4 << 4, false);
                this.getBlockStorageArray()[y >> 4] = storage;
            }

            storage.set(x, y & 15, z, state);

            if (this.states[y >> 4] == null)
            {
                this.states[y >> 4] = new IBlockState[4096];
            }

            this.states[y >> 4][getIndex(pos)] = state;

            if (blockOld != blockNew)
            {
                this.getWorld().removeTileEntity(pos);
            }

            if (storage.get(x, y & 0xF, z).getBlock() != blockNew)
            {
                return null;
            }
            else
            {
                if (blockOld instanceof ITileEntityProvider)
                {
                    TileEntity tileentity = this.getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK);

                    if (tileentity != null)
                    {
                        tileentity.updateContainingBlockInfo();
                    }
                }

                /*
                if (this.getWorld().isRemote && blockOld != blockNew)
                {
                    blockNew.onBlockAdded(this.getWorld(), pos, state);
                }
                */

                if (blockNew instanceof ITileEntityProvider)
                {
                    TileEntity te = this.getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK);

                    if (te == null)
                    {
                        te = ((ITileEntityProvider) blockNew).createNewTileEntity(this.getWorld(), blockNew.getMetaFromState(state));
                        this.getWorld().setTileEntity(pos, te);
                    }

                    if (te != null)
                    {
                        te.updateContainingBlockInfo();
                    }
                }

                this.setChunkModified();

                return stateOld;
            }
        }
    }

    @Override
    public int getLightFor(EnumSkyBlock type, BlockPos pos)
    {
        return 15;
    }

    @Override
    public int getLightSubtracted(BlockPos pos, int amount)
    {
        return 15;
    }

    @Override
    public void setLightFor(EnumSkyBlock type, BlockPos pos, int value)
    {
        // NO-OP
    }

    @Override
    public boolean getAreLevelsEmpty(int startY, int endY)
    {
        return super.getAreLevelsEmpty(Math.max(startY, 0), Math.min(endY, 255));
    }

    @Override
    public void func_150804_b(boolean skipRecheckGaps)
    {
        // NO-OP
    }

    @Override
    public void func_150809_p()
    {
        // NO-OP
    }

    @Override
    public void generateSkylightMap()
    {
        // NO-OP
    }

    @Override
    public void enqueueRelightChecks()
    {
        // NO-OP
    }
}
