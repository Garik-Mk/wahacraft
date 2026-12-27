package com.wahacraft.astartes;

public final class AstartesSettings {

    // Physical properties
    public static final float MODEL_SCALE = 1.1F;
    public static final double MASS = 350.0;
    public static final double HEIGHT = 2.8;
    // At rest, 25 model units * 1.1 / 16 = 1.71875 blocks.
    public static final double WIDTH = 1.72;

    // Durability
    public static final double MAX_HEALTH = 100.0;
    public static final double ARMOR = 20.0;
    public static final double ARMOR_TOUGHNESS = 8.0;

    // Movement
    public static final float MOVEMENT_SPEED = 0.14F;

    public static final float ACCELERATION_TICKS = 8.0F;
    public static final float BRAKING_TICKS = 10.0F;

    public static final float ROTATION_SPEED = 9.0F;

    public static final float BACKWARD_MULTIPLIER = 0.6F;
    public static final float STRAFE_MULTIPLIER = 0.7F;

    public static final double STEP_HEIGHT = 1.0;

    // Combat
    public static final float MELEE_DAMAGE = 12.0F;
    public static final int ATTACK_COOLDOWN = 16;

    // Camera
    // The helmet spans model Y = 35..40.5; align the camera near its eye line.
    public static final double EYE_HEIGHT = 39.0 * MODEL_SCALE / 16.0;

    private AstartesSettings() {}
}