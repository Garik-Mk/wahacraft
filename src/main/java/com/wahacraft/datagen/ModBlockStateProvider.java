package com.wahacraft.datagen;

import com.wahacraft.Wahacraft;
import com.wahacraft.registry.ModBlocks;

import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;

import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

public class ModBlockStateProvider extends BlockStateProvider {

    public ModBlockStateProvider(
            PackOutput output,
            ExistingFileHelper existingFileHelper) {

        super(output, Wahacraft.MODID, existingFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {

        cubeBlock(ModBlocks.MARTIAN_REGOLITH, "red_sand");
        cubeBlock(ModBlocks.MARTIAN_DUST, "terracotta");
        cubeBlock(ModBlocks.MARTIAN_STONE, "red_terracotta");
        cubeBlock(ModBlocks.MARTIAN_DEEPSTONE, "deepslate");
        cubeBlock(ModBlocks.MARTIAN_BASALT, "basalt_side");
        cubeBlock(ModBlocks.OXIDIZED_IRONSTONE, "raw_iron_block");
        cubeBlock(ModBlocks.MARTIAN_SAND, "red_sand");
        cubeBlock(ModBlocks.SOLIDIFIED_LAVA, "blackstone");
    }

    private void cubeBlock(
            DeferredBlock<? extends Block> block,
            String texture) {

        String name = block.getId().getPath();

        simpleBlockWithItem(
                block.get(),
                models().cubeAll(
                        name,
                        mcLoc("block/" + texture)
                )
        );
    }
}