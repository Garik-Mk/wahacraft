
package com.wahacraft.client.astartes;

import com.wahacraft.Wahacraft;
import com.wahacraft.astartes.AstartesRegistry;
import com.wahacraft.astartes.AstartesArmorEntity;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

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

    public static final ModelLayerLocation MODEL_LAYER =
            new ModelLayerLocation(
                    ResourceLocation.fromNamespaceAndPath(
                            Wahacraft.MODID,
                            "astartes_mark_vii"
                    ),
                    "main"
            );

    @SubscribeEvent
    public static void registerLayers(
            EntityRenderersEvent.RegisterLayerDefinitions event
    ) {

        event.registerLayerDefinition(
                MODEL_LAYER,
                AstartesArmorModel::createBodyLayer
        );
    }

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
