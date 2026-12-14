package com.wahacraft.worldgen;

import com.wahacraft.Wahacraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MarsStructureTypes {
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Wahacraft.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Wahacraft.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<GradedSiteStructure>> GRADED_SITE =
            TYPES.register("graded_site", () -> () -> GradedSiteStructure.CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> SITE_PIECE =
            PIECES.register("graded_site", () -> (context, tag) -> new GradedSitePiece(tag));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private MarsStructureTypes() {}
}
