package com.wahacraft.client.astartes;

import com.wahacraft.Wahacraft;
import com.wahacraft.astartes.AstartesArmorEntity;
import com.wahacraft.astartes.AstartesArmorPart;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;

import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class AstartesArmorModel extends GeoModel<AstartesArmorEntity> {

    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(
                    Wahacraft.MODID,
                    "geo/entity/astartes_mk_vii.geo.json"
            );

    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(
                    Wahacraft.MODID,
                    "animations/entity/astartes_mk_vii.animation.json"
            );

    @Override
    public ResourceLocation getModelResource(AstartesArmorEntity entity) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(AstartesArmorEntity entity) {
        return entity.getPaintScheme().texture();
    }

    @Override
    public ResourceLocation getAnimationResource(AstartesArmorEntity entity) {
        return ANIMATION;
    }

    @Override
    public void setCustomAnimations(
            AstartesArmorEntity entity,
            long instanceId,
            AnimationState<AstartesArmorEntity> state
    ) {
        super.setCustomAnimations(entity, instanceId, state);

        // All suit variants will use the same joint names and part slots.
        // A complete suit keeps the old heavy walk; the paired shoulder
        // and gauntlet bones have identical pivots in the exported model.
        float swing = Mth.cos(state.getLimbSwing() * 0.6662F)
                * 0.65F * state.getLimbSwingAmount();
        float leftArm = swing * 0.45F;
        float rightArm = -leftArm;

        float partialTick = state.getPartialTick();
        float bodyYaw = Mth.rotLerp(
                partialTick, entity.yBodyRotO, entity.yBodyRot
        );
        float headYaw = Mth.rotLerp(
                partialTick, entity.yHeadRotO, entity.yHeadRot
        );

        LivingEntity pilot = entity.getControllingPassenger();
        if (pilot != null) {
            // Use the same synchronized swing progress as the pilot's vanilla
            // animation. Blend the walking motion into a forward punch.
            float attackProgress = pilot.getAttackAnim(partialTick);
            float punch = Mth.sin(attackProgress * Mth.PI);
            if (pilot.getMainArm() == HumanoidArm.RIGHT) {
                rightArm = Mth.lerp(punch, rightArm, 1.35F);
            } else {
                leftArm = Mth.lerp(punch, leftArm, 1.35F);
            }
        }
        float headPitch = pilot == null
                ? entity.getViewXRot(partialTick)
                : pilot.getViewXRot(partialTick);

        float helmetYaw = -Mth.clamp(
                Mth.wrapDegrees(headYaw - bodyYaw), -60.0F, 60.0F
        ) * Mth.DEG_TO_RAD;
        float helmetPitch = -Mth.clamp(
                headPitch, -45.0F, 45.0F
        ) * Mth.DEG_TO_RAD;

        // Reset every bone's visibility and rotation for this entity.
        // GeckoLib's baked geometry is shared between installed suits.
        int installed = entity.getInstalledPartsMask();

        posePart("l_leg", installed, AstartesArmorPart.LEGS, -swing, 0.0F);
        posePart("r_leg", installed, AstartesArmorPart.LEGS, swing, 0.0F);
        posePart("torso", installed, AstartesArmorPart.CHESTPLATE, 0.0F, 0.0F);
        posePart("l_hand", installed, AstartesArmorPart.LEFT_GAUNTLET, leftArm, 0.0F);
        posePart("r_hand", installed, AstartesArmorPart.RIGHT_GAUNTLET, rightArm, 0.0F);
        posePart("l_pauldron", installed, AstartesArmorPart.LEFT_PAULDRON, leftArm, 0.0F);
        posePart("r_pauldron", installed, AstartesArmorPart.RIGHT_PAULDRON, rightArm, 0.0F);
        posePart("head", installed, AstartesArmorPart.HELMET, helmetPitch, helmetYaw);
        posePart("backpack", installed, AstartesArmorPart.POWER_PACK, 0.0F, 0.0F);
    }

    private void posePart(
            String name,
            int installed,
            AstartesArmorPart slot,
            float pitch,
            float yaw
    ) {
        var bone = getBone(name).orElse(null);
        if (bone == null) {
            return;
        }

        bone.setHidden((installed & slot.mask()) == 0);
        bone.setRotX(pitch);
        bone.setRotY(yaw);
        bone.setRotZ(0.0F);
    }
}
