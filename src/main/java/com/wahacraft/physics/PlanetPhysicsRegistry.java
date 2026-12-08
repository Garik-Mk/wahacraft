package com.wahacraft.physics;

import com.wahacraft.Wahacraft;

import java.util.Map;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class PlanetPhysicsRegistry {

    private static final Map<ResourceLocation, PlanetPhysics> PLANETS =
            Map.of(
                    ResourceLocation.fromNamespaceAndPath(
                            Wahacraft.MODID,
                            "mars"
                    ),
                    PlanetPhysics.MARS
            );

    public static PlanetPhysics get(Level level) {
        return PLANETS.getOrDefault(
                level.dimension().location(),
                PlanetPhysics.EARTH
        );
    }

    private PlanetPhysicsRegistry() {}
}