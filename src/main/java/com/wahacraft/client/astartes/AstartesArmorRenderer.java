package com.wahacraft.client.astartes;

import com.wahacraft.astartes.AstartesArmorEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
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

    @Override
    public void render(
            AstartesArmorEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        Minecraft mc = Minecraft.getInstance();

        // Hide only the suit occupied by the local first-person camera.
        // Never change server-side visibility or other suits/players.
        if (mc.player != null
                && mc.getCameraEntity() == mc.player
                && mc.options.getCameraType().isFirstPerson()
                && mc.player.getVehicle() == entity) {
            return;
        }

        super.render(entity, entityYaw, partialTick,
                poseStack, bufferSource, packedLight);
    }
}
