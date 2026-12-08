package com.wahacraft.astartes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Map;

public final class AstartesComponents {

    private final Map<AstartesArmorPart, ResourceLocation> parts =
            new EnumMap<>(AstartesArmorPart.class);

    public void install(
            AstartesArmorPart slot,
            ItemStack stack
    ) {
        parts.put(
                slot,
                BuiltInRegistries.ITEM.getKey(stack.getItem())
        );
    }

    public ResourceLocation get(AstartesArmorPart slot) {
        return parts.get(slot);
    }

    public boolean has(AstartesArmorPart slot) {
        return parts.containsKey(slot);
    }

    public CompoundTag save() {

        CompoundTag tag = new CompoundTag();

        parts.forEach((slot, id) ->
                tag.putString(slot.name(), id.toString())
        );

        return tag;
    }

    public void load(CompoundTag tag) {

        parts.clear();

        for (AstartesArmorPart slot :
                AstartesArmorPart.values()) {

            if (!tag.contains(slot.name())) {
                continue;
            }

            ResourceLocation id = ResourceLocation.tryParse(
                    tag.getString(slot.name())
            );

            if (id != null) {
                parts.put(slot, id);
            }
        }
    }

    public void migrateLegacy(int mask) {

        for (AstartesArmorPart slot :
                AstartesArmorPart.values()) {

            if ((mask & slot.mask()) == 0 || has(slot)) {
                continue;
            }

            String name = switch (slot) {
                case LEGS -> "astartes_legs";
                case CHESTPLATE -> "astartes_chestplate";
                case LEFT_PAULDRON,
                     RIGHT_PAULDRON -> "astartes_pauldron";
                case LEFT_GAUNTLET,
                     RIGHT_GAUNTLET -> "astartes_gauntlet";
                case HELMET -> "astartes_helmet";
                case POWER_PACK -> "astartes_power_pack";
            };

            parts.put(
                    slot,
                    ResourceLocation.fromNamespaceAndPath(
                            "wahacraft", name
                    )
            );
        }
    }
}