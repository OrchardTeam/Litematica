package fi.dy.masa.eagler;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class Template {
    private NBTTagCompound data = new NBTTagCompound();
    private BlockPos size = BlockPos.ORIGIN;

    public BlockPos getSize() {
        return size;
    }

    public String getAuthor() {
        String author = data.getString("author");
        return author.isEmpty() ? "?" : author;
    }

    public void read(NBTTagCompound tag) {
        data = tag;
        size = position(tag.getTagList("size", 3));
    }

    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        for (String key : data.getKeySet()) {
            tag.setTag(key, data.getTag(key));
        }
        return tag;
    }

    public void addBlocksToWorld(World world, BlockPos origin) {
        NBTTagList palette = data.getTagList("palette", 10);
        IBlockState[] states = new IBlockState[palette.tagCount()];
        for (int i = 0; i < states.length; i++) {
            states[i] = States.read(palette.getCompoundTagAt(i));
        }
        NBTTagList blocks = data.getTagList("blocks", 10);
        for (int i = 0; i < blocks.tagCount(); i++) {
            NBTTagCompound block = blocks.getCompoundTagAt(i);
            BlockPos pos = position(block.getTagList("pos", 3)).add(origin);
            world.setBlockState(pos, states[block.getInteger("state")], 2);
            if (block.hasKey("nbt", 10)) {
                TileEntity tile = world.getTileEntity(pos);
                if (tile != null) {
                    NBTTagCompound nbt = (NBTTagCompound) block.getCompoundTag("nbt").copy();
                    nbt.setInteger("x", pos.getX());
                    nbt.setInteger("y", pos.getY());
                    nbt.setInteger("z", pos.getZ());
                    tile.readFromNBT(nbt);
                }
            }
        }
    }

    public void takeBlocksFromWorld(World world, BlockPos origin, BlockPos size) {
        this.size = size;
        Map<IBlockState, Integer> ids = new HashMap<>();
        NBTTagList palette = new NBTTagList();
        NBTTagList blocks = new NBTTagList();
        for (BlockPos pos : BlockPos.getAllInBox(BlockPos.ORIGIN, size.add(-1, -1, -1))) {
            BlockPos at = pos.add(origin);
            IBlockState state = world.getBlockState(at);
            Integer id = ids.get(state);
            if (id == null) {
                id = ids.size();
                ids.put(state, id);
                palette.appendTag(States.write(new NBTTagCompound(), state));
            }
            NBTTagCompound block = new NBTTagCompound();
            block.setTag("pos", list(pos));
            block.setInteger("state", id);
            TileEntity tile = world.getTileEntity(at);
            if (tile != null) {
                NBTTagCompound nbt = new NBTTagCompound();
                tile.writeToNBT(nbt);
                nbt.removeTag("x");
                nbt.removeTag("y");
                nbt.removeTag("z");
                block.setTag("nbt", nbt);
            }
            blocks.appendTag(block);
        }
        data = new NBTTagCompound();
        data.setTag("size", list(size));
        data.setTag("palette", palette);
        data.setTag("blocks", blocks);
        data.setTag("entities", new NBTTagList());
        data.setString("author", "?");
        data.setInteger("DataVersion", 1343);
    }

    private static NBTTagList list(BlockPos pos) {
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagInt(pos.getX()));
        list.appendTag(new NBTTagInt(pos.getY()));
        list.appendTag(new NBTTagInt(pos.getZ()));
        return list;
    }

    private static BlockPos position(NBTTagList list) {
        return new BlockPos(number(list, 0), number(list, 1), number(list, 2));
    }

    private static int number(NBTTagList list, int index) {
        return index < list.tagCount() ? ((NBTTagInt) list.get(index)).getInt() : 0;
    }
}
