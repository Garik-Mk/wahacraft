package com.wahacraft.registry;

import com.wahacraft.Wahacraft;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(
                    Registries.CREATIVE_MODE_TAB,
                    Wahacraft.MODID
            );

    public static final DeferredHolder<
            CreativeModeTab, CreativeModeTab> MARS_GEOLOGY =
            TABS.register("mars_geology", () ->
                    CreativeModeTab.builder()
                            .title(Component.translatable(
                                    "itemGroup.wahacraft.mars_geology"
                            ))
                            .icon(() -> ModItems.MARTIAN_REGOLITH
                                    .get().getDefaultInstance())
                            .displayItems((parameters, output) -> {

                                output.accept(ModItems.MARTIAN_REGOLITH.get());
                                output.accept(ModItems.MARTIAN_DUST.get());
                                output.accept(ModItems.MARTIAN_STONE.get());
                                output.accept(ModItems.MARTIAN_DEEPSTONE.get());
                                output.accept(ModItems.MARTIAN_BASALT.get());
                                output.accept(ModItems.OXIDIZED_IRONSTONE.get());
                                output.accept(ModItems.MARTIAN_SAND.get());
                                output.accept(ModItems.SOLIDIFIED_LAVA.get());

                            })
                            .build()
            );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TRADE =
            TABS.register("trade", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.wahacraft.trade"))
                    .icon(() -> ModItems.IMPERIAL_CREDIT.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.TRADE_TERMINAL.get());
                        output.accept(ModItems.IMPERIAL_CREDIT.get());
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        TABS.register(eventBus);
    }

    private ModCreativeTabs() {}
}