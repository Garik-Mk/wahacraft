package com.wahacraft.mixin;

import com.wahacraft.physics.PlanetPhysics;
import com.wahacraft.physics.PlanetPhysicsRegistry;

import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityGravityMixin {

    @Inject(
            method = "getGravity",
            at = @At("RETURN"),
            cancellable = true
    )
    private void wahacraft$applyPlanetGravity(
            CallbackInfoReturnable<Double> cir
    ) {
        Entity entity = (Entity) (Object) this;

        PlanetPhysics physics =
                PlanetPhysicsRegistry.get(entity.level());

        double originalGravity = cir.getReturnValue();

        double modifiedGravity =
                originalGravity * physics.gravityMultiplier();

        cir.setReturnValue(modifiedGravity);
    }
}