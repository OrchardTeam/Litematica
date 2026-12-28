package fi.dy.masa.litematica.util;

import fi.dy.masa.eagler.ItemStacks;
import java.util.List;
import net.lax1dude.eaglercraft.v1_8.EaglercraftUUID;
import javax.annotation.Nullable;
import com.google.common.base.Predicate;
import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.litematica.config.Hotkeys;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement;
import fi.dy.masa.malilib.util.Constants;
import fi.dy.masa.malilib.util.InventoryUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class EntityUtils
{
    public static final Predicate<Entity> NOT_PLAYER = new Predicate<Entity>()
    {
        @Override
        public boolean apply(@Nullable Entity entity)
        {
            return (entity instanceof EntityPlayer) == false;
        }
    };

    public static boolean hasToolItem(EntityLivingBase entity)
    {
        return hasToolItemInHand(entity);
    }

    public static boolean hasToolItemInHand(EntityLivingBase entity)
    {
        // If the configured tool item has NBT data, then the NBT is compared, otherwise it's ignored

        ItemStack toolItem = DataManager.getToolItem();

        if (ItemStacks.isEmpty(toolItem))
        {
            return ItemStacks.isEmpty(entity.getHeldItem());
        }

        ItemStack stackHand = entity.getHeldItem();

        if (ItemStacks.areItemsEqualIgnoreDurability(toolItem, stackHand))
        {
            return toolItem.hasTagCompound() == false || ItemStack.areItemStackTagsEqual(toolItem, stackHand);
        }

        return false;
    }

    /**
     * Checks if the requested item is currently in the player's hand such that it would be used for using/placing.
     * This means, that it must either be in the main hand, or the main hand must be empty and the item is in the offhand.
     * @param player
     * @param stack
     * @return
     */
    public static boolean isHoldingItem(EntityPlayer player, ItemStack stack)
    {
        return InventoryUtils.areStacksEqual(player.getHeldItem(), stack);
    }

    public static boolean areStacksEqualIgnoreDurability(ItemStack stack1, ItemStack stack2)
    {
        return ItemStacks.areItemsEqualIgnoreDurability(stack1, stack2) && ItemStack.areItemStackTagsEqual(stack1, stack2);
    }

    public static EnumFacing getHorizontalLookingDirection(Entity entity)
    {
        return EnumFacing.fromAngle(entity.rotationYaw);
    }

    public static EnumFacing getVerticalLookingDirection(Entity entity)
    {
        return entity.rotationPitch > 0 ? EnumFacing.DOWN : EnumFacing.UP;
    }

    public static EnumFacing getClosestLookingDirection(Entity entity)
    {
        if (entity.rotationPitch > 60.0f)
        {
            return EnumFacing.DOWN;
        }
        else if (-entity.rotationPitch > 60.0f)
        {
            return EnumFacing.UP;
        }

        return getHorizontalLookingDirection(entity);
    }

    @Nullable
    public static <T extends Entity> T findEntityByUUID(List<T> list, EaglercraftUUID uuid)
    {
        if (uuid == null)
        {
            return null;
        }

        for (T entity : list)
        {
            if (entity.getUniqueID().equals(uuid))
            {
                return entity;
            }
        }

        return null;
    }

    @Nullable
    private static Entity createEntityFromNBTSingle(NBTTagCompound nbt, World world)
    {
        try
        {
            EaglercraftUUID uuid = EaglercraftUUID.randomUUID();
            nbt = (NBTTagCompound) nbt.copy();
            nbt.setLong("UUIDMost", uuid.getMostSignificantBits());
            nbt.setLong("UUIDLeast", uuid.getLeastSignificantBits());

            return EntityList.createEntityFromNBT(nbt, world);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * Note: This does NOT spawn any of the entities in the world!
     * @param nbt
     * @param world
     * @return
     */
    @Nullable
    public static Entity createEntityAndPassengersFromNBT(NBTTagCompound nbt, World world)
    {
        Entity entity = createEntityFromNBTSingle(nbt, world);

        if (entity == null)
        {
            return null;
        }
        else
        {
            if (nbt.hasKey("Passengers", Constants.NBT.TAG_LIST))
            {
                NBTTagList taglist = nbt.getTagList("Passengers", Constants.NBT.TAG_COMPOUND);

                for (int i = 0; i < taglist.tagCount(); ++i)
                {
                    Entity passenger = createEntityAndPassengersFromNBT(taglist.getCompoundTagAt(i), world);

                    if (passenger != null)
                    {
                        passenger.mountEntity(entity);
                    }
                }
            }

            return entity;
        }
    }

    public static void spawnEntityAndPassengersInWorld(Entity entity, World world)
    {
        if (world.spawnEntityInWorld(entity) && entity.riddenByEntity != null)
        {
            Entity passenger = entity.riddenByEntity;
            passenger.setPosition(entity.posX, entity.posY + entity.getMountedYOffset() + passenger.getYOffset(), entity.posZ);
            spawnEntityAndPassengersInWorld(passenger, world);
        }
    }

    public static List<Entity> getEntitiesWithinSubRegion(World world, BlockPos origin, BlockPos regionPos, BlockPos regionSize,
            SchematicPlacement schematicPlacement, SubRegionPlacement placement)
    {
        // These are the untransformed relative positions
        BlockPos regionPosRelTransformed = PositionUtils.getTransformedBlockPos(regionPos, schematicPlacement.getMirror(), schematicPlacement.getRotation());
        BlockPos posEndAbs = PositionUtils.getTransformedPlacementPosition(regionSize.add(-1, -1, -1), schematicPlacement, placement).add(regionPosRelTransformed).add(origin);
        BlockPos regionPosAbs = regionPosRelTransformed.add(origin);
        AxisAlignedBB bb = PositionUtils.createEnclosingAABB(regionPosAbs, posEndAbs);

        return world.getEntitiesInAABBexcluding(null, bb, null);
    }

    public static boolean shouldPickBlock(EntityPlayer player)
    {
        return Configs.Generic.PICK_BLOCK_ENABLED.getBooleanValue() &&
                areSchematicBlocksCurrentlyRendered() &&
                (Configs.Generic.TOOL_ITEM_ENABLED.getBooleanValue() == false || hasToolItem(player) == false);
    }

    /**
     * Returns true if the main rendering is on, and the schematic rendering is on,
     * taking into account the invert rendering hotkey.
     * This method does not check the schematic <i>block</i> rendering!
     * @return
     */
    public static boolean isSchematicCurrentlyRendered()
    {
        return Configs.Visuals.ENABLE_RENDERING.getBooleanValue() &&
               Configs.Visuals.ENABLE_SCHEMATIC_RENDERING.getBooleanValue() != Hotkeys.INVERT_GHOST_BLOCK_RENDER_STATE.getKeybind().isKeybindHeld();
    }

    /**
     * Returns true if the main, schematic and block rendering are all on,
     * taking into account the invert rendering hotkey.
     * @return
     */
    public static boolean areSchematicBlocksCurrentlyRendered()
    {
        return isSchematicCurrentlyRendered() &&
               Configs.Visuals.ENABLE_SCHEMATIC_BLOCKS.getBooleanValue();
    }
}
