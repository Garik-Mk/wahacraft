package com.wahacraft.astartes;

import net.minecraft.world.item.Item;

public final class AstartesPaintTemplateItem extends Item {
    private final AstartesPaintScheme scheme;

    public AstartesPaintTemplateItem(AstartesPaintScheme scheme, Properties properties) {
        super(properties);
        this.scheme = scheme;
    }

    public AstartesPaintScheme getScheme() {
        return scheme;
    }
}
