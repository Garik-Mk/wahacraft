
package com.wahacraft.npc;

import com.wahacraft.Wahacraft;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;

import net.neoforged.fml.common.EventBusSubscriber;

import net.neoforged.neoforge.common.DeferredSpawnEggItem;

import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

@EventBusSubscriber(modid = Wahacraft.MODID)
public final class NpcRegistry {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(
                    Registries.ENTITY_TYPE,
                    Wahacraft.MODID
            );

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(Wahacraft.MODID);

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(
                    Registries.CREATIVE_MODE_TAB,
                    Wahacraft.MODID
            );

    public static final DeferredHolder<
            EntityType<?>,
            EntityType<TechPriestEntity>
    > TECH_PRIEST = ENTITIES.register(
            "tech_priest",
            () -> EntityType.Builder
                    .of(
                            TechPriestEntity::new,
                            MobCategory.CREATURE
                    )
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("wahacraft:tech_priest")
    );

    public static final DeferredHolder<Item, DeferredSpawnEggItem>
            TECH_PRIEST_SPAWN_EGG = ITEMS.register(
                    "tech_priest_spawn_egg",
                    () -> new DeferredSpawnEggItem(
                            TECH_PRIEST,
                            0x8A2E2A,
                            0x535658,
                            new Item.Properties()
                    )
            );

    public static final DeferredHolder<
            CreativeModeTab,
            CreativeModeTab
    > NPC_TAB = TABS.register(
            "npc",
            () -> CreativeModeTab.builder()
                    .title(
                            Component.translatable(
                                    "itemGroup.wahacraft.npc"
                            )
                    )
                    .icon(
                            () -> TECH_PRIEST_SPAWN_EGG
                                    .get()
                                    .getDefaultInstance()
                    )
                    .displayItems((parameters, output) -> {

                        output.accept(
                                TECH_PRIEST_SPAWN_EGG.get()
                        );

                    })
                    .build()
    );

    @SubscribeEvent
    public static void registerAttributes(
            EntityAttributeCreationEvent event
    ) {

        event.put(
                TECH_PRIEST.get(),
                TechPriestEntity.createAttributes().build()
        );
    }

    public static void register(IEventBus bus) {

        ENTITIES.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }

    private NpcRegistry() {}
}
