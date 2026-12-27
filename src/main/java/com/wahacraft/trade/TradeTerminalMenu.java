package com.wahacraft.trade;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class TradeTerminalMenu extends AbstractContainerMenu {
    private final Inventory inventory;
    private final TradeTerminalBlockEntity terminal;
    private final TradeCatalog.Catalog catalog;
    private final List<TradeOffer> offers;
    private final SimpleContainerData data;

    // Client: the authoritative offer snapshot arrives in the opening packet.
    public TradeTerminalMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, null, null, readOffers(buffer));
    }

    public TradeTerminalMenu(int id, Inventory inventory, TradeTerminalBlockEntity terminal,
                             TradeCatalog.Catalog catalog) {
        this(id, inventory, terminal, catalog, catalog.offers());
    }

    private TradeTerminalMenu(int id, Inventory inventory, TradeTerminalBlockEntity terminal,
                              TradeCatalog.Catalog catalog, List<TradeOffer> offers) {
        super(TradeRegistry.TERMINAL_MENU.get(), id);
        this.inventory = inventory;
        this.terminal = terminal;
        this.catalog = catalog;
        this.offers = List.copyOf(offers);
        this.data = new SimpleContainerData(offers.size() + 2);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 40 + col * 18, 139 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 40 + col * 18, 197));
        }
        addDataSlots(data);
        refreshData();
    }

    private static List<TradeOffer> readOffers(RegistryFriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > TradeCatalog.MAX_OFFERS) {
            throw new IllegalArgumentException("Invalid terminal offer count");
        }
        var offers = new ArrayList<TradeOffer>(count);
        for (int i = 0; i < count; i++) offers.add(TradeOffer.read(buffer));
        return offers;
    }

    public List<TradeOffer> offers() {
        return offers;
    }

    public int remaining(int index) {
        return data.get(index);
    }

    public int credits() {
        return data.get(offers.size());
    }

    public int status() {
        return data.get(offers.size() + 1);
    }

    private void refreshData() {
        if (terminal == null || !terminal.canUse(inventory.player)
                || catalog != TradeCatalog.current()) return;
        terminal.restockIfDue(catalog);
        for (int i = 0; i < offers.size(); i++) {
            data.set(i, terminal.remaining(offers.get(i)));
        }
        data.set(offers.size(), TradeInventory.credits(inventory));
    }

    @Override
    public void broadcastChanges() {
        refreshData();
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return terminal == null || (catalog == TradeCatalog.current() && terminal.canUse(player));
    }

    @Override
    public boolean clickMenuButton(Player player, int index) {
        if (terminal == null || player.level().isClientSide || !stillValid(player)
                || player != inventory.player || index < 0 || index >= offers.size()) {
            return false;
        }

        terminal.restockIfDue(catalog);
        TradeOffer offer = offers.get(index);
        if (terminal.remaining(offer) <= 0) {
            return report(2);
        }
        TradeInventory.Result result = TradeInventory.exchange(inventory, offer);
        if (result == TradeInventory.Result.NOT_ENOUGH) {
            return report(3);
        }
        if (result == TradeInventory.Result.NO_SPACE) {
            return report(4);
        }
        terminal.recordTrade(offer);
        data.set(offers.size() + 1, 1);
        broadcastChanges();
        return true;
    }

    private boolean report(int status) {
        data.set(offers.size() + 1, status);
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < 27
                ? moveItemStackTo(stack, 27, 36, false)
                : moveItemStackTo(stack, 0, 27, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
