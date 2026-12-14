
package com.wahacraft.client.npc;

import com.wahacraft.npc.TechPriestEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;

import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TechPriestRenderer
        extends GeoEntityRenderer<TechPriestEntity> {

    public TechPriestRenderer(
            EntityRendererProvider.Context context
    ) {

        super(
                context,
                new TechPriestModel()
        );

        this.shadowRadius = 0.4F;
    }
}
