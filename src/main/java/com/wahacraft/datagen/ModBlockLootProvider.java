package com.wahacraft.datagen;

import com.wahacraft.registry.ModBlocks;

import java.util.Set;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;

import net.neoforged.neoforge.registries.DeferredHolder;

public class ModBlockLootProvider extends BlockLootSubProvider {

    public ModBlockLootProvider(
            HolderLookup.Provider registries) {

        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {

        dropSelf(ModBlocks.MARTIAN_REGOLITH.get());
        dropSelf(ModBlocks.MARTIAN_DUST.get());
        dropSelf(ModBlocks.MARTIAN_STONE.get());
        dropSelf(ModBlocks.MARTIAN_DEEPSTONE.get());
        dropSelf(ModBlocks.MARTIAN_BASALT.get());
        dropSelf(ModBlocks.OXIDIZED_IRONSTONE.get());
        dropSelf(ModBlocks.MARTIAN_SAND.get());
        dropSelf(ModBlocks.SOLIDIFIED_LAVA.get());
        // The creative-only test terminal cannot be farmed by breaking and replacing it.
        add(ModBlocks.TRADE_TERMINAL.get(), noDrop());
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {

        return ModBlocks.BLOCKS.getEntries()
                .stream()
                .<Block>map(DeferredHolder::value)
                .toList();
    }
}