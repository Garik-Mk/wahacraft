
package com.wahacraft.client.astartes;

import com.wahacraft.astartes.AstartesArmorEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class AstartesArmorRenderer extends MobRenderer<
        AstartesArmorEntity,
        AstartesArmorModel
> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    "wahacraft",
                    "textures/entity/astartes_mark_vii.png"
            );

    public AstartesArmorRenderer(
            EntityRendererProvider.Context context
    ) {

        super(
                context,
                new AstartesArmorModel(
                        context.bakeLayer(
                                AstartesClientEvents.MODEL_LAYER
                        )
                ),
                0.7F
        );
    }

    @Override
    protected void scale(
            AstartesArmorEntity entity,
            PoseStack poseStack,
            float partialTick
    ) {

        poseStack.scale(1.0F, 1.0F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(
            AstartesArmorEntity entity
    ) {
        return TEXTURE;
    }
}
