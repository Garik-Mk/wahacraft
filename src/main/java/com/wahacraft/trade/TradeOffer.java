package com.wahacraft.trade;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An offer is always described from the player's point of view. */
public record TradeOffer(String id, boolean buying, Item item, int count,
                         int credits, int maxUses) {
    public ItemStack goods() {
        return new ItemStack(item, count);
    }

    public void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeUtf(id, 64);
        buffer.writeBoolean(buying);
        buffer.writeResourceLocation(BuiltInRegistries.ITEM.getKey(item));
        buffer.writeVarInt(count);
        buffer.writeVarInt(credits);
        buffer.writeVarInt(maxUses);
    }

    public static TradeOffer read(RegistryFriendlyByteBuf buffer) {
        String id = buffer.readUtf(64);
        boolean buying = buffer.readBoolean();
        ResourceLocation itemId = buffer.readResourceLocation();
        return new TradeOffer(id, buying, BuiltInRegistries.ITEM.get(itemId),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }
}
