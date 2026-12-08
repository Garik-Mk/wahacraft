
package com.wahacraft.client.astartes;

import com.wahacraft.astartes.AstartesArmorEntity;
import com.wahacraft.astartes.AstartesArmorPart;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import net.minecraft.util.Mth;

public class AstartesArmorModel
        extends EntityModel<AstartesArmorEntity> {

    private final ModelPart root;

    private final ModelPart helmet;
    private final ModelPart chest;
    private final ModelPart pelvis;

    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    private final ModelPart leftPauldron;
    private final ModelPart rightPauldron;

    private final ModelPart leftGauntlet;
    private final ModelPart rightGauntlet;

    private final ModelPart powerPack;

    public AstartesArmorModel(ModelPart root) {

        this.root = root;

        helmet = root.getChild("helmet");
        chest = root.getChild("chest");
        pelvis = root.getChild("pelvis");

        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");

        leftPauldron = root.getChild("left_pauldron");
        rightPauldron = root.getChild("right_pauldron");

        leftGauntlet = root.getChild("left_gauntlet");
        rightGauntlet = root.getChild("right_gauntlet");

        powerPack = root.getChild("power_pack");
    }

    public static LayerDefinition createBodyLayer() {

        MeshDefinition mesh = new MeshDefinition();

        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild(
                "helmet",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-5, -9, -5, 10, 10, 10),
                PartPose.offset(0, -11, 0)
        );

        root.addOrReplaceChild(
                "chest",
                CubeListBuilder.create()
                        .texOffs(0, 24)
                        .addBox(-9, -10, -5, 18, 15, 10),
                PartPose.offset(0, -1, 0)
        );

        root.addOrReplaceChild(
                "pelvis",
                CubeListBuilder.create()
                        .texOffs(0, 50)
                        .addBox(-7, 0, -4, 14, 5, 8),
                PartPose.offset(0, 4, 0)
        );

        root.addOrReplaceChild(
                "left_leg",
                CubeListBuilder.create()
                        .texOffs(64, 0)
                        .addBox(-3.5F, 0, -4, 7, 15, 8)
                        .texOffs(64, 24)
                        .addBox(-4, 14, -6, 8, 3, 11),
                PartPose.offset(4, 7, 0)
        );

        root.addOrReplaceChild(
                "right_leg",
                CubeListBuilder.create()
                        .texOffs(104, 0)
                        .addBox(-3.5F, 0, -4, 7, 15, 8)
                        .texOffs(104, 24)
                        .addBox(-4, 14, -6, 8, 3, 11),
                PartPose.offset(-4, 7, 0)
        );

        root.addOrReplaceChild(
                "left_pauldron",
                CubeListBuilder.create()
                        .texOffs(0, 80)
                        .addBox(-4, -3, -5, 8, 9, 10),
                PartPose.offset(12, -7, 0)
        );

        root.addOrReplaceChild(
                "right_pauldron",
                CubeListBuilder.create()
                        .texOffs(40, 80)
                        .addBox(-4, -3, -5, 8, 9, 10),
                PartPose.offset(-12, -7, 0)
        );

        root.addOrReplaceChild(
                "left_gauntlet",
                CubeListBuilder.create()
                        .texOffs(80, 80)
                        .addBox(-3, 0, -3, 6, 15, 6),
                PartPose.offset(12, -1, 0)
        );

        root.addOrReplaceChild(
                "right_gauntlet",
                CubeListBuilder.create()
                        .texOffs(112, 80)
                        .addBox(-3, 0, -3, 6, 15, 6),
                PartPose.offset(-12, -1, 0)
        );

        root.addOrReplaceChild(
                "power_pack",
                CubeListBuilder.create()
                        .texOffs(0, 110)
                        .addBox(-7, -7, 0, 14, 17, 7)
                        .texOffs(64, 110)
                        .addBox(-11, -6, 0, 4, 16, 5)
                        .texOffs(88, 110)
                        .addBox(7, -6, 0, 4, 16, 5),
                PartPose.offset(0, -3, 5)
        );

        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(
            AstartesArmorEntity entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {

        helmet.visible =
                entity.hasPart(AstartesArmorPart.HELMET);

        chest.visible =
                entity.hasPart(AstartesArmorPart.CHESTPLATE);

        pelvis.visible =
                entity.hasPart(AstartesArmorPart.LEGS);

        leftLeg.visible = pelvis.visible;
        rightLeg.visible = pelvis.visible;

        leftPauldron.visible =
                entity.hasPart(AstartesArmorPart.LEFT_PAULDRON);

        rightPauldron.visible =
                entity.hasPart(AstartesArmorPart.RIGHT_PAULDRON);

        leftGauntlet.visible =
                entity.hasPart(AstartesArmorPart.LEFT_GAUNTLET);

        rightGauntlet.visible =
                entity.hasPart(AstartesArmorPart.RIGHT_GAUNTLET);

        powerPack.visible =
                entity.hasPart(AstartesArmorPart.POWER_PACK);

        float swing = Mth.cos(limbSwing * 0.6662F)
                * 0.65F * limbSwingAmount;

        leftLeg.xRot = swing;
        rightLeg.xRot = -swing;

        leftGauntlet.xRot = -swing * 0.45F;
        rightGauntlet.xRot = swing * 0.45F;

        helmet.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        helmet.xRot = headPitch * Mth.DEG_TO_RAD;
    }

    @Override
    public void renderToBuffer(
            PoseStack poseStack,
            VertexConsumer vertexConsumer,
            int packedLight,
            int packedOverlay,
            int color
    ) {

        root.render(
                poseStack,
                vertexConsumer,
                packedLight,
                packedOverlay,
                color
        );
    }
}
