package com.wahacraft.physics;

public record PlanetPhysics(
        double gravityMultiplier,
        double atmosphericPressure,
        double airDensity,
        double temperature,
        double oxygenFraction
) {
    public static final PlanetPhysics EARTH =
            new PlanetPhysics(
                    1.0,
                    101325.0,
                    1.225,
                    288.15,
                    0.2095
            );

    public static final PlanetPhysics MARS =
            new PlanetPhysics(
                    0.38,
                    610.0,
                    0.020,
                    210.15,
                    0.0013
            );

    public double relativePressure() {
        return atmosphericPressure / EARTH.atmosphericPressure();
    }

    public double relativeDensity() {
        return airDensity / EARTH.airDensity();
    }

    public double oxygenPartialPressure() {
        return atmosphericPressure * oxygenFraction;
    }
}