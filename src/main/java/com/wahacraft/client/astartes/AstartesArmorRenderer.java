package com.wahacraft.client.astartes;

import com.wahacraft.astartes.AstartesArmorEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;

import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AstartesArmorRenderer extends GeoEntityRenderer<AstartesArmorEntity> {

    public AstartesArmorRenderer(EntityRendererProvider.Context context) {
        super(context, new AstartesArmorModel());

        // The 40.5-unit Blockbench model becomes approximately 2.8 blocks tall.
        // Uniform scale preserves the user's proportions and UV mapping.
        withScale(1.1F);
        this.shadowRadius = 0.7F;
    }
}
