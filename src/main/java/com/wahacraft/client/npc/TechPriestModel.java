
package com.wahacraft.client.npc;

import com.wahacraft.Wahacraft;
import com.wahacraft.npc.TechPriestEntity;

import net.minecraft.resources.ResourceLocation;

import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.animation.AnimationState;

public class TechPriestModel
        extends GeoModel<TechPriestEntity> {

    private final VanillaHumanoidAnimator<TechPriestEntity>
            animator = new VanillaHumanoidAnimator<>();

    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(
                    Wahacraft.MODID,
                    "geo/entity/tech_priest.geo.json"
            );

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    Wahacraft.MODID,
                    "textures/entity/tech_priest.png"
            );

    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(
                    Wahacraft.MODID,
                    "animations/entity/tech_priest.animation.json"
            );

    @Override
    public ResourceLocation getModelResource(
            TechPriestEntity entity
    ) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(
            TechPriestEntity entity
    ) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(
            TechPriestEntity entity
    ) {
        return ANIMATION;
    }

    @Override
    public void setCustomAnimations(
            TechPriestEntity entity,
            long instanceId,
            AnimationState<TechPriestEntity> animationState
    ) {

        super.setCustomAnimations(
                entity,
                instanceId,
                animationState
        );

        animator.animate(
                entity,
                this,
                animationState
        );
    }
}
