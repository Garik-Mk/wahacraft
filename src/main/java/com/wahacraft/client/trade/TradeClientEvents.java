package com.wahacraft.client.trade;

import com.wahacraft.Wahacraft;
import com.wahacraft.trade.TradeRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Wahacraft.MODID, value = Dist.CLIENT)
public final class TradeClientEvents {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(TradeRegistry.TERMINAL_MENU.get(), TradeTerminalScreen::new);
    }

    private TradeClientEvents() {}
}
