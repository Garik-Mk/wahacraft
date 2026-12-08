
package com.wahacraft.astartes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class AstartesArmorPartItem extends Item {

    private final AstartesArmorPart part;

    public AstartesArmorPartItem(
            AstartesArmorPart part,
            Properties properties
    ) {
        super(properties);

        this.part = part;
    }

    public AstartesArmorPart getPart() {
        return part;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {

        if (part != AstartesArmorPart.LEGS) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();

        BlockPos pos = context.getClickedPos()
                .relative(context.getClickedFace());

        Player player = context.getPlayer();

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        AstartesArmorEntity armor =
                AstartesRegistry.ARMOR.get().create(level);

        if (armor == null) {
            return InteractionResult.FAIL;
        }

        float rotation = player == null
                ? 0.0F
                : player.getYRot();

        armor.moveTo(
                pos.getX() + 0.5,
                pos.getY(),
                pos.getZ() + 0.5,
                rotation,
                0.0F
        );

        armor.yBodyRot = rotation;
        armor.yHeadRot = rotation;

        if (!level.noCollision(armor)) {
            return InteractionResult.FAIL;
        }

        armor.initializeLegs(context.getItemInHand());

        if (!level.addFreshEntity(armor)) {
            return InteractionResult.FAIL;
        }

        if (player == null ||
                !player.getAbilities().instabuild) {

            context.getItemInHand().shrink(1);
        }

        return InteractionResult.SUCCESS;
    }
}
