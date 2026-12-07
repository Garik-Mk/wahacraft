package com.wahacraft.datagen;

import com.wahacraft.Wahacraft;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = Wahacraft.MODID)

public final class DataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {

        DataGenerator generator = event.getGenerator();

        PackOutput output = generator.getPackOutput();

        ExistingFileHelper existingFileHelper =
                event.getExistingFileHelper();

        CompletableFuture<HolderLookup.Provider> lookupProvider =
                event.getLookupProvider();

        // Blockstates, block models and item models

        generator.addProvider(
                event.includeClient(),
                new ModBlockStateProvider(
                        output,
                        existingFileHelper
                )
        );

        // Block loot tables

        generator.addProvider(
                event.includeServer(),
                new LootTableProvider(
                        output,
                        Set.of(),
                        List.of(
                                new LootTableProvider.SubProviderEntry(
                                        ModBlockLootProvider::new,
                                        LootContextParamSets.BLOCK
                                )
                        ),
                        lookupProvider
                )
        );

        // Block tags

        generator.addProvider(
                event.includeServer(),
                new ModBlockTagProvider(
                        output,
                        lookupProvider,
                        existingFileHelper
                )
        );

        Wahacraft.LOGGER.info(
                "Wahacraft data generators registered"
        );
    }

    private DataGenerators() {}
}