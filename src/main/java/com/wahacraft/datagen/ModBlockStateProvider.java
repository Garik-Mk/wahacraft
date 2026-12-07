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
        cubeBlock(ModBlocks.MARTIAN_REGOLITH);
        cubeBlock(ModBlocks.MARTIAN_DUST);
        cubeBlock(ModBlocks.MARTIAN_STONE);
        cubeBlock(ModBlocks.MARTIAN_DEEPSTONE);
        cubeBlock(ModBlocks.MARTIAN_BASALT);
        cubeBlock(ModBlocks.OXIDIZED_IRONSTONE);
        cubeBlock(ModBlocks.MARTIAN_SAND);
        cubeBlock(ModBlocks.SOLIDIFIED_LAVA);
    }

    private void cubeBlock(DeferredBlock<? extends Block> block) {
        String name = block.getId().getPath();

        simpleBlockWithItem(
                block.get(),
                models().cubeAll(
                        name,
                        modLoc("block/" + name)
                )
        );
    }
}