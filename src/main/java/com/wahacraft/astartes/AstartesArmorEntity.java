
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
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;

import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AstartesArmorEntity extends PathfinderMob
        implements GeoEntity {

    private final AnimatableInstanceCache animationCache =
            GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Integer> PARTS =
            SynchedEntityData.defineId(
                    AstartesArmorEntity.class,
                    EntityDataSerializers.INT
            );

    private static final EntityDataAccessor<CompoundTag> COMPONENTS =
            SynchedEntityData.defineId(
                    AstartesArmorEntity.class,
                    EntityDataSerializers.COMPOUND_TAG
            );

    private static final EntityDataAccessor<String> PAINT_SCHEME =
            SynchedEntityData.defineId(
                    AstartesArmorEntity.class,
                    EntityDataSerializers.STRING
            );

    private final AstartesMovement movement =
            new AstartesMovement();

    private long nextAttackTick = 0;

    public AstartesArmorEntity(
            EntityType<? extends PathfinderMob> type,
            Level level
    ) {
        super(type, level);

        setPersistenceRequired();
    }

    @Override
    public void registerControllers(
            AnimatableManager.ControllerRegistrar controllers
    ) {
        // The model uses procedural limb and helmet animation.
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    public static AttributeSupplier.Builder createAttributes() {

        return Mob.createMobAttributes()

                .add(
                        Attributes.MAX_HEALTH,
                        AstartesSettings.MAX_HEALTH
                )

                .add(
                        Attributes.MOVEMENT_SPEED,
                        AstartesSettings.MOVEMENT_SPEED
                )

                .add(
                        Attributes.ARMOR,
                        AstartesSettings.ARMOR
                )

                .add(
                        Attributes.ARMOR_TOUGHNESS,
                        AstartesSettings.ARMOR_TOUGHNESS
                )

                .add(
                        Attributes.ATTACK_DAMAGE,
                        AstartesSettings.MELEE_DAMAGE
                )

                .add(
                        Attributes.STEP_HEIGHT,
                        AstartesSettings.STEP_HEIGHT
                )

                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {}

    @Override
    protected void defineSynchedData(
            SynchedEntityData.Builder builder
    ) {

        super.defineSynchedData(builder);

        builder.define(
                PARTS,
                AstartesArmorPart.LEGS.mask()
        );

        builder.define(
                COMPONENTS,
                new CompoundTag()
        );

        builder.define(PAINT_SCHEME, AstartesPaintScheme.UNPAINTED.id());
    }

    // ==========================================
    // COMPONENT SYSTEM
    // ==========================================

    public AstartesPaintScheme getPaintScheme() {
        return AstartesPaintScheme.byId(entityData.get(PAINT_SCHEME));
    }

    public int getInstalledPartsMask() {
        return entityData.get(PARTS);
    }

    public AstartesComponents getComponents() {

        AstartesComponents result =
                new AstartesComponents();

        result.load(entityData.get(COMPONENTS));

        result.migrateLegacy(
                getInstalledPartsMask()
        );

        return result;
    }

    public boolean hasPart(AstartesArmorPart part) {

        return (
                getInstalledPartsMask()
                & part.mask()
        ) != 0;
    }

    public boolean isComplete() {

        return getInstalledPartsMask() ==
                AstartesArmorPart.COMPLETE_MASK;
    }

    public int getInstalledPartCount() {

        return Integer.bitCount(
                getInstalledPartsMask()
        );
    }

    public boolean installPart(
            AstartesArmorPart part,
            ItemStack stack
    ) {

        if (hasPart(part)) {
            return false;
        }

        AstartesComponents components =
                getComponents();

        components.install(part, stack);

        entityData.set(
                COMPONENTS,
                components.save()
        );

        entityData.set(
                PARTS,
                getInstalledPartsMask() | part.mask()
        );

        return true;
    }

    public void initializeLegs(ItemStack stack) {

        AstartesComponents components =
                getComponents();

        components.install(
                AstartesArmorPart.LEGS,
                stack
        );

        entityData.set(
                COMPONENTS,
                components.save()
        );
    }

    private AstartesArmorPart resolvePart(
            AstartesArmorPart requested
    ) {

        if (requested ==
                AstartesArmorPart.LEFT_PAULDRON
                && hasPart(
                        AstartesArmorPart.LEFT_PAULDRON
                )) {

            return AstartesArmorPart.RIGHT_PAULDRON;
        }

        if (requested ==
                AstartesArmorPart.LEFT_GAUNTLET
                && hasPart(
                        AstartesArmorPart.LEFT_GAUNTLET
                )) {

            return AstartesArmorPart.RIGHT_GAUNTLET;
        }

        return requested;
    }

    private boolean canInstall(
            AstartesArmorPart part
    ) {

        if (hasPart(part) || isVehicle()) {
            return false;
        }

        return switch (part) {

            case LEGS -> false;

            case CHESTPLATE ->
                    hasPart(AstartesArmorPart.LEGS);

            default ->
                    hasPart(AstartesArmorPart.CHESTPLATE);
        };
    }

    // ==========================================
    // INTERACTION
    // ==========================================

    @Override
    protected InteractionResult mobInteract(
            Player player,
            InteractionHand hand
    ) {

        ItemStack stack = player.getItemInHand(hand);

        if (stack.getItem() instanceof AstartesPaintTemplateItem template) {
            if (!level().isClientSide) {
                if (isVehicle()) {
                    player.displayClientMessage(
                            Component.translatable("message.wahacraft.paint.occupied"), true);
                } else {
                    AstartesPaintScheme scheme = template.getScheme();
                    if (scheme == getPaintScheme()) {
                        player.displayClientMessage(
                                Component.translatable("message.wahacraft.paint.already",
                                        Component.translatable(scheme.translationKey())), true);
                    } else {
                        entityData.set(PAINT_SCHEME, scheme.id());
                        player.displayClientMessage(
                                Component.translatable("message.wahacraft.paint.applied",
                                        Component.translatable(scheme.translationKey())), true);
                    }
                }
            }

            // The pattern is reusable; only the suit's appearance changes.
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (stack.getItem()
                instanceof AstartesArmorPartItem item) {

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

                installPart(part, stack);

                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }

                player.displayClientMessage(

                        Component.literal(
                                "Power armour: "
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
                                    "Incomplete armour."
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

                player.stopUsingItem();

                movement.reset();

                player.startRiding(this);
            }

            return InteractionResult.sidedSuccess(
                    level().isClientSide
            );
        }

        return InteractionResult.PASS;
    }

    @Override
    protected boolean canAddPassenger(
            Entity passenger
    ) {

        return isComplete()
                && passenger instanceof Player
                && getPassengers().isEmpty();
    }

    @Override
    public LivingEntity getControllingPassenger() {

        Entity passenger = getFirstPassenger();

        if (isComplete()
                && passenger instanceof Player player) {

            return player;
        }

        return null;
    }

    // ==========================================
    // CAMERA AND PILOT POSITION
    // ==========================================

    @Override
    protected Vec3 getPassengerAttachmentPoint(
            Entity passenger,
            EntityDimensions dimensions,
            float scale
    ) {

        return new Vec3(
                0.0,
                AstartesSettings.EYE_HEIGHT
                        - passenger.getEyeHeight(),
                0.0
        );
    }

    // ==========================================
    // MOVEMENT
    // ==========================================

    @Override
    protected void tickRidden(
            Player player,
            Vec3 travelVector
    ) {

        super.tickRidden(player, travelVector);

        float rotation = movement.rotate(
                getYRot(),
                player.getYRot()
        );

        setYRot(rotation);
        setXRot(0.0F);

        yBodyRot = rotation;
        yHeadRot = player.getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(
            Player player,
            Vec3 travelVector
    ) {

        return movement.update(
                player.zza,
                player.xxa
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

            movement.reset();

            setDeltaMovement(
                    0.0,
                    getDeltaMovement().y,
                    0.0
            );

            super.travel(
                    new Vec3(0.0, travelVector.y, 0.0)
            );

            return;
        }

        super.travel(travelVector);
    }

    // ==========================================
    // COMBAT
    // ==========================================

    public boolean powerPunch(
            Player pilot,
            Entity target
    ) {

        if (level().isClientSide) {
            return false;
        }

        if (!isComplete()
                || getControllingPassenger() != pilot
                || !isAlive()
                || target == this
                || target == pilot
                || !target.isAlive()) {

            return false;
        }

        long now = level().getGameTime();

        if (now < nextAttackTick) {
            return false;
        }

        nextAttackTick = now
                + AstartesSettings.ATTACK_COOLDOWN;

        return target.hurt(
                damageSources().mobAttack(this),
                AstartesSettings.MELEE_DAMAGE
        );
    }

    // ==========================================
    // SAVE DATA
    // ==========================================

    @Override
    public void addAdditionalSaveData(
            CompoundTag tag
    ) {

        super.addAdditionalSaveData(tag);

        tag.putString("AstartesPaintScheme", getPaintScheme().id());

        tag.putInt(
                "AstartesParts",
                getInstalledPartsMask()
        );

        tag.put(
                "AstartesComponents",
                getComponents().save()
        );
    }

    @Override
    public void readAdditionalSaveData(
            CompoundTag tag
    ) {

        super.readAdditionalSaveData(tag);

        // Suits saved before the paint system were originally Imperial Fists.
        // Freshly constructed suits instead start unpainted.
        AstartesPaintScheme scheme = tag.contains("AstartesPaintScheme")
                ? AstartesPaintScheme.byId(tag.getString("AstartesPaintScheme"))
                : AstartesPaintScheme.IMPERIAL_FISTS;
        entityData.set(PAINT_SCHEME, scheme.id());

        if (tag.contains("AstartesParts")) {

            entityData.set(
                    PARTS,
                    tag.getInt("AstartesParts") & 255
            );
        }

        AstartesComponents components =
                new AstartesComponents();

        if (tag.contains("AstartesComponents")) {

            components.load(
                    tag.getCompound(
                            "AstartesComponents"
                    )
            );
        }

        components.migrateLegacy(
                getInstalledPartsMask()
        );

        entityData.set(
                COMPONENTS,
                components.save()
        );
    }

    @Override
    public boolean removeWhenFarAway(
            double distance
    ) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
