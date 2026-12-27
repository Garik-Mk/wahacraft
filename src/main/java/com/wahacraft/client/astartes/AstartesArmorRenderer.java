package com.wahacraft.client.astartes;

import com.wahacraft.astartes.AstartesArmorEntity;
import com.wahacraft.astartes.AstartesSettings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;

import software.bernie.geckolib.cache.object.GeoCube;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AstartesArmorRenderer extends GeoEntityRenderer<AstartesArmorEntity> {

    private static final float MODEL_SCALE = AstartesSettings.MODEL_SCALE;

    public AstartesArmorRenderer(EntityRendererProvider.Context context) {
        super(context, new AstartesArmorModel());

        // The 40.5-unit Blockbench model becomes approximately 2.8 blocks tall.
        // Uniform scale preserves the user's proportions and UV mapping.
        withScale(MODEL_SCALE);
        this.shadowRadius = 0.7F;
    }

    public void renderFirstPersonArm(AstartesArmorEntity entity, HumanoidArm arm,
            PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        boolean right = arm == HumanoidArm.RIGHT;
        var model = getGeoModel();
        var baked = model.getBakedModel(model.getModelResource(entity));
        var hand = baked.getBone(right ? "r_hand" : "l_hand").orElse(null);
        if (hand == null) {
            return;
        }

        // Mark VII's hand bones are independent top-level groups. Use their
        // actual baked cubes/UVs, never shared animation state or visibility.
        // Model-space hand bounds: x = +/-[6,12], y = [17,29].
        // Align the shoulder end and centre of the gauntlet to the vanilla
        // arm's rest coordinates, then convert GeckoLib's axes to ModelPart.
        double side = right ? -1.0 : 1.0;
        poseStack.pushPose();
        try {
            poseStack.translate(side * (6.0 - 9.0 * MODEL_SCALE) / 16.0,
                    29.0 * MODEL_SCALE / 16.0, 0.0);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
            poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);

            var buffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(
                    getTextureLocation(entity)));
            for (GeoCube cube : hand.getCubes()) {
                poseStack.pushPose();
                try {
                    renderCube(poseStack, cube, buffer, packedLight,
                            OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                } finally {
                    poseStack.popPose();
                }
            }
        } finally {
            poseStack.popPose();
        }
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
