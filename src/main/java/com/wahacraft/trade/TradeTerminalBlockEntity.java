package com.wahacraft.trade;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Stores per-terminal stock usage, not the players' currency or items. */
public final class TradeTerminalBlockEntity extends BlockEntity {
    private final Map<String, Integer> used = new HashMap<>();
    private long lastRestock = -1;

    public TradeTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(TradeRegistry.TERMINAL_ENTITY.get(), pos, state);
    }

    public void open(ServerPlayer player) {
        var catalog = TradeCatalog.current();
        restockIfDue(catalog);
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, ignored) -> new TradeTerminalMenu(id, inventory, this, catalog),
                Component.translatable("block.wahacraft.trade_terminal")),
                buffer -> {
                    buffer.writeVarInt(catalog.offers().size());
                    for (TradeOffer offer : catalog.offers()) {
                        offer.write(buffer);
                    }
                });
    }

    public boolean canUse(Player player) {
        return level != null && !isRemoved() && player.level() == level
                && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this
                && player.isAlive() && !player.isSpectator()
                && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 64.0;
    }

    public void restockIfDue(TradeCatalog.Catalog catalog) {
        if (level == null || level.isClientSide) return;
        long now = level.getGameTime();
        if (lastRestock < 0 || now < lastRestock || now - lastRestock >= catalog.restockTicks()) {
            used.clear();
            lastRestock = now;
            setChanged();
        }
    }

    public int remaining(TradeOffer offer) {
        return Math.max(0, offer.maxUses() - used.getOrDefault(offer.id(), 0));
    }

    public void recordTrade(TradeOffer offer) {
        used.merge(offer.id(), 1, Integer::sum);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("LastRestock", lastRestock);
        CompoundTag stock = new CompoundTag();
        used.forEach(stock::putInt);
        tag.put("UsedOffers", stock);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lastRestock = tag.contains("LastRestock") ? tag.getLong("LastRestock") : -1;
        used.clear();
        var stock = tag.getCompound("UsedOffers");
        for (String id : stock.getAllKeys()) {
            used.put(id, Math.max(0, stock.getInt(id)));
        }
    }
}
