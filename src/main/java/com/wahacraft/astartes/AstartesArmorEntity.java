
package com.wahacraft.astartes;

import net.minecraft.nbt.CompoundTag;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;

import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AstartesArmorEntity extends PathfinderMob {

    private static final EntityDataAccessor<Integer> PARTS =
            SynchedEntityData.defineId(
                    AstartesArmorEntity.class,
                    EntityDataSerializers.INT
            );

    public AstartesArmorEntity(
            EntityType<? extends PathfinderMob> type,
            Level level
    ) {
        super(type, level);

        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ARMOR, 20.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        // No autonomous AI.
    }

    @Override
    protected void defineSynchedData(
            SynchedEntityData.Builder builder
    ) {
        super.defineSynchedData(builder);

        builder.define(
                PARTS,
                AstartesArmorPart.LEGS.mask()
        );
    }

    public int getInstalledPartsMask() {
        return entityData.get(PARTS);
    }

    public boolean hasPart(AstartesArmorPart part) {
        return (getInstalledPartsMask() & part.mask()) != 0;
    }

    public boolean isComplete() {
        return getInstalledPartsMask() ==
                AstartesArmorPart.COMPLETE_MASK;
    }

    public int getInstalledPartCount() {
        return Integer.bitCount(getInstalledPartsMask());
    }

    public boolean installPart(AstartesArmorPart part) {

        if (hasPart(part)) {
            return false;
        }

        entityData.set(
                PARTS,
                getInstalledPartsMask() | part.mask()
        );

        return true;
    }

    private AstartesArmorPart resolvePart(
            AstartesArmorPart requested
    ) {

        if (requested == AstartesArmorPart.LEFT_PAULDRON
                && hasPart(AstartesArmorPart.LEFT_PAULDRON)) {

            return AstartesArmorPart.RIGHT_PAULDRON;
        }

        if (requested == AstartesArmorPart.LEFT_GAUNTLET
                && hasPart(AstartesArmorPart.LEFT_GAUNTLET)) {

            return AstartesArmorPart.RIGHT_GAUNTLET;
        }

        return requested;
    }

    private boolean canInstall(AstartesArmorPart part) {

        if (hasPart(part) || isVehicle()) {
            return false;
        }

        return switch (part) {

            case LEGS -> false;

            case CHESTPLATE ->
                    hasPart(AstartesArmorPart.LEGS);

            case LEFT_PAULDRON,
                 RIGHT_PAULDRON,
                 LEFT_GAUNTLET,
                 RIGHT_GAUNTLET,
                 HELMET,
                 POWER_PACK ->
                    hasPart(AstartesArmorPart.CHESTPLATE);
        };
    }

    @Override
    protected InteractionResult mobInteract(
            Player player,
            InteractionHand hand
    ) {

        ItemStack stack = player.getItemInHand(hand);

        if (stack.getItem() instanceof AstartesArmorPartItem item) {

            AstartesArmorPart part =
                    resolvePart(item.getPart());

            if (!canInstall(part)) {

                if (!level().isClientSide) {
                    player.displayClientMessage(
                            Component.literal(
                                    "Cannot install this component."
                            ),
                            true
                    );
                }

                return InteractionResult.sidedSuccess(
                        level().isClientSide
                );
            }

            if (!level().isClientSide) {

                installPart(part);

                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }

                player.displayClientMessage(
                        Component.literal(
                                "Astartes Mark VII: "
                                + getInstalledPartCount()
                                + "/8 components installed."
                        ),
                        true
                );

                if (isComplete()) {

                    player.displayClientMessage(
                            Component.literal(
                                    "Power armour assembly complete."
                            ),
                            false
                    );
                }
            }

            return InteractionResult.sidedSuccess(
                    level().isClientSide
            );
        }

        if (stack.isEmpty()) {

            if (!isComplete()) {

                if (!level().isClientSide) {
                    player.displayClientMessage(
                            Component.literal(
                                    "Incomplete armour: "
                                    + getInstalledPartCount()
                                    + "/8"
                            ),
                            true
                    );
                }

                return InteractionResult.sidedSuccess(
                        level().isClientSide
                );
            }

            if (isVehicle()) {
                return InteractionResult.PASS;
            }

            if (!level().isClientSide) {
                player.startRiding(this);
            }

            return InteractionResult.sidedSuccess(
                    level().isClientSide
            );
        }

        return InteractionResult.PASS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {

        return isComplete()
                && passenger instanceof Player
                && getPassengers().isEmpty();
    }

    @Override
    public LivingEntity getControllingPassenger() {

        Entity passenger = getFirstPassenger();

        if (isComplete() && passenger instanceof Player player) {
            return player;
        }

        return null;
    }

    @Override
    protected void tickRidden(
            Player player,
            Vec3 travelVector
    ) {

        super.tickRidden(player, travelVector);

        setYRot(player.getYRot());
        setXRot(0.0F);

        yRotO = getYRot();
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(
            Player player,
            Vec3 travelVector
    ) {

        float strafe = player.xxa;
        float forward = player.zza;

        if (forward < 0.0F) {
            forward *= 0.6F;
        }

        return new Vec3(
                strafe * 0.7F,
                0.0,
                forward
        );
    }

    @Override
    protected float getRiddenSpeed(Player player) {

        return (float) getAttributeValue(
                Attributes.MOVEMENT_SPEED
        );
    }

    @Override
    public void travel(Vec3 travelVector) {

        if (!isVehicle() || !isComplete()) {

            setDeltaMovement(
                    0.0,
                    getDeltaMovement().y,
                    0.0
            );

            super.travel(new Vec3(0, travelVector.y, 0));

            return;
        }

        super.travel(travelVector);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {

        super.addAdditionalSaveData(tag);

        tag.putInt("AstartesParts", getInstalledPartsMask());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {

        super.readAdditionalSaveData(tag);

        if (tag.contains("AstartesParts")) {

            entityData.set(
                    PARTS,
                    tag.getInt("AstartesParts") & 255
            );
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
