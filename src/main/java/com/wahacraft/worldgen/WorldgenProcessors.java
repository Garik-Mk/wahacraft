package com.wahacraft.worldgen;

import com.wahacraft.Wahacraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WorldgenProcessors {
    private static final DeferredRegister<StructureProcessorType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, Wahacraft.MODID);

    public static final DeferredHolder<StructureProcessorType<?>,
            StructureProcessorType<FoundationProcessor>> FOUNDATION =
            TYPES.register("foundation", () -> () -> FoundationProcessor.CODEC);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    private WorldgenProcessors() {}
}
