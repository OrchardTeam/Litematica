package fi.dy.masa.litematica.util;

import net.lax1dude.eaglercraft.v1_8.HString;
import fi.dy.masa.eagler.States;
import fi.dy.masa.eagler.ItemStacks;
import java.util.IdentityHashMap;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class ItemUtils
{
    private static final IdentityHashMap<IBlockState, ItemStack> ITEMS_FOR_STATES = new IdentityHashMap<>();

    public static ItemStack getItemForState(IBlockState state)
    {
        ItemStack stack = ITEMS_FOR_STATES.get(state);
        return stack != null ? stack : ItemStacks.EMPTY;
    }

    public static void setItemForBlock(World world, BlockPos pos, IBlockState state)
    {
        if (ITEMS_FOR_STATES.containsKey(state) == false)
        {
            ITEMS_FOR_STATES.put(state, getItemForBlock(world, pos, state, false));
        }
    }

    @SuppressWarnings("deprecation")
    public static ItemStack getItemForBlock(World world, BlockPos pos, IBlockState state, boolean checkCache)
    {
        if (checkCache)
        {
            ItemStack stack = ITEMS_FOR_STATES.get(state);

            if (stack != null)
            {
                return stack;
            }
        }

        if (state.getBlock().getMaterial() == Material.air)
        {
            return ItemStacks.EMPTY;
        }

        ItemStack stack = getStateToItemOverride(state);

        if (ItemStacks.isEmpty(stack))
        {
            stack = States.item(state, world, pos);
        }

        if (ItemStacks.isEmpty(stack))
        {
            stack = ItemStacks.EMPTY;
        }
        else
        {
            overrideStackSize(state, stack);
        }

        ITEMS_FOR_STATES.put(state, stack);

        return stack;
    }

    public static ItemStack getStateToItemOverride(IBlockState state)
    {
        if (state.getBlock() == Blocks.lava || state.getBlock() == Blocks.flowing_lava)
        {
            return new ItemStack(Items.lava_bucket);
        }
        else if (state.getBlock() == Blocks.water || state.getBlock() == Blocks.flowing_water)
        {
            return new ItemStack(Items.water_bucket);
        }

        return ItemStacks.EMPTY;
    }

    private static void overrideStackSize(IBlockState state, ItemStack stack)
    {
        if (state.getBlock() instanceof BlockSlab && ((BlockSlab) state.getBlock()).isDouble())
        {
            stack.stackSize = 2;
        }
    }

    public static ItemStack storeTEInStack(ItemStack stack, TileEntity te)
    {
        NBTTagCompound nbt = new NBTTagCompound();
                        te.writeToNBT(nbt);

        if (stack.getItem() == Items.skull && nbt.hasKey("Owner"))
        {
            NBTTagCompound tagOwner = nbt.getCompoundTag("Owner");
            NBTTagCompound tagSkull = new NBTTagCompound();

            tagSkull.setTag("SkullOwner", tagOwner);
            stack.setTagCompound(tagSkull);

            return stack;
        }
        else
        {
            NBTTagCompound tagLore = new NBTTagCompound();
            NBTTagList tagList = new NBTTagList();

            tagList.appendTag(new NBTTagString("(+NBT)"));
            tagLore.setTag("Lore", tagList);
            stack.setTagInfo("display", tagLore);
            stack.setTagInfo("BlockEntityTag", nbt);

            return stack;
        }
    }

    public static String getStackString(ItemStack stack)
    {
        if (ItemStacks.isEmpty(stack) == false)
        {
            ResourceLocation rl = Item.itemRegistry.getNameForObject(stack.getItem());

            return HString.format("[%s @ %d - display: %s - NBT: %s] (%s)",
                    rl != null ? rl.toString() : "null", stack.getMetadata(), stack.getDisplayName(),
                    stack.getTagCompound() != null ? stack.getTagCompound().toString() : "<no NBT>",
                    stack.toString());
        }

        return "<empty>";
    }
}
