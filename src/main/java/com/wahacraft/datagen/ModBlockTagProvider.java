package com.wahacraft.datagen;

import com.wahacraft.Wahacraft;
import com.wahacraft.registry.ModBlocks;

import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockTagProvider extends BlockTagsProvider {

    public static final TagKey<Block> MARTIAN_ROCKS =
            TagKey.create(
                    Registries.BLOCK,
                    ResourceLocation.fromNamespaceAndPath(
                            Wahacraft.MODID,
                            "martian_rocks"
                    )
            );

    public static final TagKey<Block> MARTIAN_SOILS =
            TagKey.create(
                    Registries.BLOCK,
                    ResourceLocation.fromNamespaceAndPath(
                            Wahacraft.MODID,
                            "martian_soils"
                    )
            );

    public ModBlockTagProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider,
            ExistingFileHelper existingFileHelper) {

        super(
                output,
                lookupProvider,
                Wahacraft.MODID,
                existingFileHelper
        );
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {

        // Blocks mined with a shovel

        tag(BlockTags.MINEABLE_WITH_SHOVEL)
                .add(
                        ModBlocks.MARTIAN_REGOLITH.get(),
                        ModBlocks.MARTIAN_DUST.get(),
                        ModBlocks.MARTIAN_SAND.get()
                );

        // Blocks mined with a pickaxe

        tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(
                        ModBlocks.MARTIAN_STONE.get(),
                        ModBlocks.MARTIAN_DEEPSTONE.get(),
                        ModBlocks.MARTIAN_BASALT.get(),
                        ModBlocks.OXIDIZED_IRONSTONE.get(),
                        ModBlocks.SOLIDIFIED_LAVA.get(),
                        ModBlocks.TRADE_TERMINAL.get()
                );

        // Blocks requiring at least a stone pickaxe

        tag(BlockTags.NEEDS_STONE_TOOL)
                .add(
                        ModBlocks.MARTIAN_DEEPSTONE.get(),
                        ModBlocks.MARTIAN_BASALT.get(),
                        ModBlocks.OXIDIZED_IRONSTONE.get()
                );

        // Blocks requiring at least an iron pickaxe

        tag(BlockTags.NEEDS_IRON_TOOL)
                .add(
                        ModBlocks.SOLIDIFIED_LAVA.get()
                );

        // Wahacraft geological categories

        tag(MARTIAN_ROCKS)
                .add(
                        ModBlocks.MARTIAN_STONE.get(),
                        ModBlocks.MARTIAN_DEEPSTONE.get(),
                        ModBlocks.MARTIAN_BASALT.get(),
                        ModBlocks.OXIDIZED_IRONSTONE.get(),
                        ModBlocks.SOLIDIFIED_LAVA.get()
                );

        tag(MARTIAN_SOILS)
                .add(
                        ModBlocks.MARTIAN_REGOLITH.get(),
                        ModBlocks.MARTIAN_DUST.get(),
                        ModBlocks.MARTIAN_SAND.get()
                );
    }
}