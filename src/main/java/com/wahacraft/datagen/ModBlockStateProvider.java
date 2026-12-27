
package com.wahacraft.datagen;

import com.wahacraft.Wahacraft;
import com.wahacraft.registry.ModBlocks;

import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;

import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockStateProvider extends BlockStateProvider {

    public ModBlockStateProvider(
            PackOutput output,
            ExistingFileHelper existingFileHelper) {

        super(output, Wahacraft.MODID, existingFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {

        randomRotatedBlock(ModBlocks.MARTIAN_REGOLITH.get());
        randomRotatedBlock(ModBlocks.MARTIAN_DUST.get());
        randomRotatedBlock(ModBlocks.MARTIAN_STONE.get());
        randomRotatedBlock(ModBlocks.MARTIAN_DEEPSTONE.get());
        randomRotatedBlock(ModBlocks.MARTIAN_BASALT.get());
        randomRotatedBlock(ModBlocks.OXIDIZED_IRONSTONE.get());
        randomRotatedBlock(ModBlocks.MARTIAN_SAND.get());
        randomRotatedBlock(ModBlocks.SOLIDIFIED_LAVA.get());
        Block terminal = ModBlocks.TRADE_TERMINAL.get();
        ModelFile terminalModel = models().orientable("trade_terminal",
                modLoc("block/trade_terminal_side"),
                modLoc("block/trade_terminal_front"),
                modLoc("block/trade_terminal_top"));
        horizontalBlock(terminal, terminalModel);
        simpleBlockItem(terminal, terminalModel);
    }

    private void randomRotatedBlock(Block block) {

        ModelFile model = cubeAll(block);

        getVariantBuilder(block)
                .partialState()
                .setModels(
                        new ConfiguredModel(model, 0, 0, false),
                        new ConfiguredModel(model, 0, 90, false),
                        new ConfiguredModel(model, 0, 180, false),
                        new ConfiguredModel(model, 0, 270, false)
                );

        simpleBlockItem(block, model);
    }
}
