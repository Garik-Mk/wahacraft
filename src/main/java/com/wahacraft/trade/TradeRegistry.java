package com.wahacraft.trade;

import com.wahacraft.Wahacraft;
import com.wahacraft.registry.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TradeRegistry {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Wahacraft.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Wahacraft.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TradeTerminalBlockEntity>>
            TERMINAL_ENTITY = BLOCK_ENTITIES.register("trade_terminal",
                    () -> BlockEntityType.Builder.of(TradeTerminalBlockEntity::new,
                            ModBlocks.TRADE_TERMINAL.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<TradeTerminalMenu>>
            TERMINAL_MENU = MENUS.register("trade_terminal",
                    () -> IMenuTypeExtension.create(TradeTerminalMenu::new));

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private TradeRegistry() {}
}
