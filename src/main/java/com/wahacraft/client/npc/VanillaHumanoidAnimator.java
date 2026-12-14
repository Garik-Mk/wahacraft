
package com.wahacraft.client.npc;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import net.minecraft.util.Mth;

import net.minecraft.world.entity.LivingEntity;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationState;

import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;

import software.bernie.geckolib.model.data.EntityModelData;

public final class VanillaHumanoidAnimator<
        T extends LivingEntity & GeoAnimatable
> {

    private final HumanoidModel<T> vanillaModel;

    public VanillaHumanoidAnimator() {

        LayerDefinition layer =
                LayerDefinition.create(
                        HumanoidModel.createMesh(
                                CubeDeformation.NONE,
                                0.0F
                        ),
                        64,
                        64
                );

        vanillaModel = new HumanoidModel<>(
                layer.bakeRoot()
        );
    }

    public void animate(
            T entity,
            GeoModel<T> geoModel,
            AnimationState<T> state
    ) {

        float partialTick =
                state.getPartialTick();

        float limbSwing =
                state.getLimbSwing();

        float limbSwingAmount =
                state.getLimbSwingAmount();

        float ageInTicks =
                entity.tickCount + partialTick;

        EntityModelData modelData =
                state.getData(
                        DataTickets.ENTITY_MODEL_DATA
                );

        float headYaw;
        float headPitch;

        if (modelData != null) {

            headYaw = modelData.netHeadYaw();
            headPitch = modelData.headPitch();

        } else {

            float bodyRotation = Mth.rotLerp(
                    partialTick,
                    entity.yBodyRotO,
                    entity.yBodyRot
            );

            float headRotation = Mth.rotLerp(
                    partialTick,
                    entity.yHeadRotO,
                    entity.yHeadRot
            );

            headYaw = Mth.wrapDegrees(
                    headRotation - bodyRotation
            );

            headPitch = entity.getViewXRot(
                    partialTick
            );
        }

        vanillaModel.young =
                entity.isBaby();

        vanillaModel.riding =
                entity.isPassenger();

        vanillaModel.attackTime =
                entity.getAttackAnim(partialTick);

        vanillaModel.crouching =
                entity.isCrouching();

        vanillaModel.leftArmPose =
                HumanoidModel.ArmPose.EMPTY;

        vanillaModel.rightArmPose =
                HumanoidModel.ArmPose.EMPTY;

        vanillaModel.prepareMobModel(
                entity,
                limbSwing,
                limbSwingAmount,
                partialTick
        );

        vanillaModel.setupAnim(
                entity,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                headYaw,
                headPitch
        );

        transferRotation(
                geoModel,
                "head",
                vanillaModel.head
        );

        transferRotation(
                geoModel,
                "body",
                vanillaModel.body
        );

        transferRotation(
                geoModel,
                "left_arm",
                vanillaModel.leftArm
        );

        transferRotation(
                geoModel,
                "right_arm",
                vanillaModel.rightArm
        );

        transferRotation(
                geoModel,
                "left_leg",
                vanillaModel.leftLeg
        );

        transferRotation(
                geoModel,
                "right_leg",
                vanillaModel.rightLeg
        );
    }

    private void transferRotation(
            GeoModel<T> model,
            String boneName,
            ModelPart vanillaPart
    ) {

        model.getBone(boneName).ifPresent(bone -> {

            bone.setRotX(-vanillaPart.xRot);
            bone.setRotY(-vanillaPart.yRot);
            bone.setRotZ(vanillaPart.zRot);

        });
    }
}
