
package com.wahacraft.client.npc;

import com.wahacraft.Wahacraft;
import com.wahacraft.npc.NpcRegistry;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(
        modid = Wahacraft.MODID,
        value = Dist.CLIENT
)
public final class NpcClientEvents {

    @SubscribeEvent
    public static void registerRenderers(
            EntityRenderersEvent.RegisterRenderers event
    ) {

        event.registerEntityRenderer(
                NpcRegistry.TECH_PRIEST.get(),
                TechPriestRenderer::new
        );
    }

    private NpcClientEvents() {}
}
