package com.wahacraft.astartes;

import com.wahacraft.Wahacraft;
import net.minecraft.resources.ResourceLocation;

public enum AstartesPaintScheme {
    UNPAINTED("unpainted", "empty.png"),
    IMPERIAL_FISTS("imperial_fists", "imperial_fist.png"),
    ULTRAMARINES("ultramarines", "ultramarine.png"),
    SALAMANDERS("salamanders", "salamander.png");

    private static final AstartesPaintScheme[] SCHEMES = values();

    private final String id;
    private final ResourceLocation texture;

    AstartesPaintScheme(String id, String textureFile) {
        this.id = id;
        this.texture = ResourceLocation.fromNamespaceAndPath(
                Wahacraft.MODID, "textures/entity/" + textureFile);
    }

    public String id() {
        return id;
    }

    public ResourceLocation texture() {
        return texture;
    }

    public String translationKey() {
        return "paint_scheme.wahacraft." + id;
    }

    public static AstartesPaintScheme byId(String id) {
        for (AstartesPaintScheme scheme : SCHEMES) {
            if (scheme.id.equals(id)) {
                return scheme;
            }
        }
        return UNPAINTED;
    }
}
