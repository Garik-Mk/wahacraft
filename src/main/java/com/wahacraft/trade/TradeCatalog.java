package com.wahacraft.trade;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wahacraft.Wahacraft;
import com.wahacraft.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

@EventBusSubscriber(modid = Wahacraft.MODID)
public final class TradeCatalog extends SimplePreparableReloadListener<TradeCatalog.Catalog> {
    public static final int MAX_OFFERS = 64;
    private static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(
            Wahacraft.MODID, "trading/terminal.json");
    private static volatile Catalog current = new Catalog(24000, List.of());

    public record Catalog(int restockTicks, List<TradeOffer> offers) {
        public Catalog {
            offers = List.copyOf(offers);
        }
    }

    public static Catalog current() {
        return current;
    }

    @SubscribeEvent
    public static void registerReloadListener(AddReloadListenerEvent event) {
        event.addListener(new TradeCatalog());
    }

    @Override
    protected Catalog prepare(ResourceManager manager, ProfilerFiller profiler) {
        try (var reader = manager.getResourceOrThrow(FILE).openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            int interval = integer(root, "restock_ticks", 20, Integer.MAX_VALUE);
            var entries = root.getAsJsonArray("offers");
            if (entries.size() > MAX_OFFERS) {
                throw new IllegalArgumentException("Too many terminal offers");
            }
            var ids = new HashSet<String>();
            var offers = new ArrayList<TradeOffer>();
            for (var element : entries) {
                var definition = element.getAsJsonObject();
                String id = definition.get("id").getAsString();
                if (!id.matches("[a-z0-9_.-]{1,64}") || !ids.add(id)) {
                    throw new IllegalArgumentException("Invalid or duplicate offer ID: " + id);
                }
                String direction = definition.get("direction").getAsString();
                if (!direction.equals("buy") && !direction.equals("sell")) {
                    throw new IllegalArgumentException("Unknown direction in " + id);
                }
                ResourceLocation itemId = ResourceLocation.parse(definition.get("item").getAsString());
                Item item = BuiltInRegistries.ITEM.get(itemId);
                if (item == Items.AIR || item == ModItems.IMPERIAL_CREDIT.get()) {
                    throw new IllegalArgumentException("Invalid trade item: " + itemId);
                }
                int count = integer(definition, "count", 1, new ItemStack(item).getMaxStackSize());
                int credits = integer(definition, "credits", 1, 64);
                int maxUses = integer(definition, "max_uses", 1, 32767);
                offers.add(new TradeOffer(id, direction.equals("buy"), item, count, credits, maxUses));
            }
            return new Catalog(interval, offers);
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException("Invalid trade catalog " + FILE, e);
        }
    }

    private static int integer(JsonObject obj, String name, int min, int max) {
        int value = obj.get(name).getAsBigDecimal().intValueExact();
        if (value < min || value > max) {
            throw new IllegalArgumentException(name + " must be between " + min + " and " + max);
        }
        return value;
    }

    @Override
    protected void apply(Catalog catalog, ResourceManager manager, ProfilerFiller profiler) {
        current = catalog;
        Wahacraft.LOGGER.info("Loaded {} trade terminal offers", catalog.offers().size());
    }
}
