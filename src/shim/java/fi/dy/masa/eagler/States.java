package fi.dy.masa.eagler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class States {
    public static IBlockState actual(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getBlock().getActualState(state, world, pos);
    }

    public static AxisAlignedBB collisionBox(IBlockState state, World world, BlockPos pos) {
        return state.getBlock().getCollisionBoundingBox(world, pos, state);
    }

    public static AxisAlignedBB selectedBox(IBlockState state, World world, BlockPos pos) {
        Block block = state.getBlock();
        block.setBlockBoundsBasedOnState(world, pos);
        return block.getSelectedBoundingBox(world, pos);
    }

    public static MovingObjectPosition rayTrace(IBlockState state, World world, BlockPos pos, Vec3 start, Vec3 end) {
        return state.getBlock().collisionRayTrace(world, pos, start, end);
    }

    public static List<BakedQuad> quads(IBakedModel model, EnumFacing side) {
        return side == null ? model.getGeneralQuads() : model.getFaceQuads(side);
    }

    public static Vec3 scale(Vec3 vec, double by) {
        return new Vec3(vec.xCoord * by, vec.yCoord * by, vec.zCoord * by);
    }

    public static ItemStack item(IBlockState state, World world, BlockPos pos) {
        Block block = state.getBlock();
        Item item = block.getItem(world, pos);
        return item == null ? null : new ItemStack(item, 1, block.getDamageValue(world, pos));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static NBTTagCompound write(NBTTagCompound tag, IBlockState state) {
        tag.setString("Name", String.valueOf(Block.blockRegistry.getNameForObject(state.getBlock())));
        if (!state.getProperties().isEmpty()) {
            NBTTagCompound properties = new NBTTagCompound();
            for (Map.Entry<IProperty, Comparable> entry : state.getProperties().entrySet()) {
                properties.setString(entry.getKey().getName(), entry.getKey().getName(entry.getValue()));
            }
            tag.setTag("Properties", properties);
        }
        return tag;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static IBlockState read(NBTTagCompound tag) {
        ResourceLocation name = new ResourceLocation(tag.getString("Name"));
        if (!Block.blockRegistry.containsKey(name)) {
            return Blocks.air.getDefaultState();
        }
        IBlockState state = Block.blockRegistry.getObject(name).getDefaultState();
        NBTTagCompound properties = tag.getCompoundTag("Properties");
        for (IProperty property : new ArrayList<IProperty>(state.getPropertyNames())) {
            String value = properties.getString(property.getName());
            for (Object each : property.getAllowedValues()) {
                if (property.getName((Comparable) each).equals(value)) {
                    state = state.withProperty(property, (Comparable) each);
                }
            }
        }
        return state;
    }
}
