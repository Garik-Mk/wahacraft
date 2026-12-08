package com.wahacraft.astartes;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class AstartesMovement {

    private float forward;
    private float strafe;

    public Vec3 update(
            float targetForward,
            float targetStrafe
    ) {

        targetForward = Mth.clamp(
                targetForward, -1.0F, 1.0F
        );

        targetStrafe = Mth.clamp(
                targetStrafe, -1.0F, 1.0F
        );

        if (targetForward < 0.0F) {
            targetForward *=
                    AstartesSettings.BACKWARD_MULTIPLIER;
        }

        targetStrafe *=
                AstartesSettings.STRAFE_MULTIPLIER;

        forward = approachInput(forward, targetForward);
        strafe = approachInput(strafe, targetStrafe);

        Vec3 movement = new Vec3(
                strafe,
                0.0,
                forward
        );

        if (movement.lengthSqr() > 1.0) {
            movement = movement.normalize();
        }

        return movement;
    }

    private float approachInput(
            float current,
            float target
    ) {

        boolean braking =
                Math.abs(target) < Math.abs(current)
                || current * target < 0.0F;

        float step = braking
                ? 1.0F / AstartesSettings.BRAKING_TICKS
                : 1.0F / AstartesSettings.ACCELERATION_TICKS;

        return Mth.approach(
                current,
                target,
                step
        );
    }

    public float rotate(
            float current,
            float target
    ) {

        float difference =
                Mth.wrapDegrees(target - current);

        return current + Mth.clamp(
                difference,
                -AstartesSettings.ROTATION_SPEED,
                AstartesSettings.ROTATION_SPEED
        );
    }

    public void reset() {
        forward = 0.0F;
        strafe = 0.0F;
    }
}