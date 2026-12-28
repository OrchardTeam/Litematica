package fi.dy.masa.eagler;

import net.minecraft.item.ItemStack;

public class ItemStacks {
    public static final ItemStack EMPTY = null;

    public static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.getItem() == null || stack.stackSize <= 0;
    }

    public static boolean areItemsEqualIgnoreDurability(ItemStack a, ItemStack b) {
        if (a == null || b == null) {
            return a == b;
        }
        return a.getItem() == b.getItem() && (a.isItemStackDamageable() || a.getMetadata() == b.getMetadata());
    }
}
