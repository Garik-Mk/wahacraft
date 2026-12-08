
package com.wahacraft.astartes;

public enum AstartesArmorPart {

    LEGS(0),
    CHESTPLATE(1),
    LEFT_PAULDRON(2),
    RIGHT_PAULDRON(3),
    LEFT_GAUNTLET(4),
    RIGHT_GAUNTLET(5),
    HELMET(6),
    POWER_PACK(7);

    public static final int COMPLETE_MASK = 255;

    private final int mask;

    AstartesArmorPart(int bit) {
        this.mask = 1 << bit;
    }

    public int mask() {
        return mask;
    }
}
