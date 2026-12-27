package com.wahacraft.trade;

import com.wahacraft.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Server-side all-or-nothing exchange in the 36 normal inventory slots. */
public final class TradeInventory {
    private static final int SLOT_COUNT = 36;

    public enum Result { SUCCESS, NOT_ENOUGH, NO_SPACE }

    public static int credits(Inventory inventory) {
        ItemStack credit = new ItemStack(ModItems.IMPERIAL_CREDIT.get());
        int total = 0;
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, credit)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static Result exchange(Inventory inventory, TradeOffer offer) {
        ItemStack currency = new ItemStack(ModItems.IMPERIAL_CREDIT.get(), offer.credits());
        ItemStack payment = offer.buying() ? currency : offer.goods();
        ItemStack reward = offer.buying() ? offer.goods() : currency;

        ItemStack[] simulation = new ItemStack[SLOT_COUNT];
        for (int i = 0; i < SLOT_COUNT; i++) {
            simulation[i] = inventory.getItem(i).copy();
        }

        int needed = payment.getCount();
        for (int i = 0; i < SLOT_COUNT && needed > 0; i++) {
            ItemStack stack = simulation[i];
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, payment)) {
                int take = Math.min(needed, stack.getCount());
                stack.shrink(take);
                needed -= take;
                if (stack.isEmpty()) simulation[i] = ItemStack.EMPTY;
            }
        }
        if (needed > 0) return Result.NOT_ENOUGH;

        int left = reward.getCount();
        for (int i = 0; i < SLOT_COUNT && left > 0; i++) {
            ItemStack stack = simulation[i];
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, reward)) {
                int add = Math.min(left, stack.getMaxStackSize() - stack.getCount());
                if (add > 0) {
                    stack.grow(add);
                    left -= add;
                }
            }
        }
        for (int i = 0; i < SLOT_COUNT && left > 0; i++) {
            if (simulation[i].isEmpty()) {
                int add = Math.min(left, reward.getMaxStackSize());
                simulation[i] = reward.copyWithCount(add);
                left -= add;
            }
        }
        if (left > 0) return Result.NO_SPACE;

        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack existing = inventory.getItem(i);
            ItemStack next = simulation[i];
            if (existing.getCount() != next.getCount()
                    || !ItemStack.isSameItemSameComponents(existing, next)) {
                inventory.setItem(i, next);
            }
        }
        inventory.setChanged();
        return Result.SUCCESS;
    }

    private TradeInventory() {}
}
