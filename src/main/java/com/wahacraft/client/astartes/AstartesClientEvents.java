
package com.wahacraft.client.astartes;

import com.wahacraft.Wahacraft;
import com.wahacraft.astartes.AstartesRegistry;
import com.wahacraft.astartes.AstartesArmorEntity;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@EventBusSubscriber(
        modid = Wahacraft.MODID,
        value = Dist.CLIENT
)
public final class AstartesClientEvents {

    @SubscribeEvent
    public static void registerRenderers(
            EntityRenderersEvent.RegisterRenderers event
    ) {

        event.registerEntityRenderer(
                AstartesRegistry.ARMOR.get(),
                AstartesArmorRenderer::new
        );
    }

    @SubscribeEvent
    public static void hidePilot(
            RenderPlayerEvent.Pre event
    ) {

        if (event.getEntity().getVehicle()
                instanceof AstartesArmorEntity) {

            event.setCanceled(true);
        }
    }

    private AstartesClientEvents() {}
}
