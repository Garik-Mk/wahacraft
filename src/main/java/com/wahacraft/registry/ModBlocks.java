package com.wahacraft.registry;

import com.wahacraft.Wahacraft;
import com.wahacraft.trade.TradeTerminalBlock;

import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(Wahacraft.MODID);

    public static final DeferredBlock<Block> MARTIAN_REGOLITH =
            BLOCKS.registerSimpleBlock(
                    "martian_regolith",
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.TERRACOTTA_RED)
                            .strength(0.6f)
                            .sound(SoundType.GRAVEL)
            );

    public static final DeferredBlock<Block> MARTIAN_DUST =
            BLOCKS.register(
                    "martian_dust",
                    () -> new ColoredFallingBlock(
                            new ColorRGBA(0xB36B45),
                            BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_ORANGE)
                            .strength(0.3f)
                            .sound(SoundType.SAND))
            );

    public static final DeferredBlock<Block> MARTIAN_STONE =
            BLOCKS.registerSimpleBlock(
                    "martian_stone",
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.TERRACOTTA_RED)
                            .strength(1.8f, 6.0f)
                            .sound(SoundType.STONE)
                            .requiresCorrectToolForDrops()
            );

    public static final DeferredBlock<Block> MARTIAN_DEEPSTONE =
            BLOCKS.registerSimpleBlock(
                    "martian_deepstone",
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.TERRACOTTA_BROWN)
                            .strength(3.5f, 8.0f)
                            .sound(SoundType.DEEPSLATE)
                            .requiresCorrectToolForDrops()
            );

    public static final DeferredBlock<Block> MARTIAN_BASALT =
            BLOCKS.registerSimpleBlock(
                    "martian_basalt",
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_GRAY)
                            .strength(2.5f, 7.0f)
                            .sound(SoundType.BASALT)
                            .requiresCorrectToolForDrops()
            );

    public static final DeferredBlock<Block> OXIDIZED_IRONSTONE =
            BLOCKS.registerSimpleBlock(
                    "oxidized_ironstone",
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.TERRACOTTA_ORANGE)
                            .strength(3.0f, 7.0f)
                            .sound(SoundType.STONE)
                            .requiresCorrectToolForDrops()
            );

    public static final DeferredBlock<Block> MARTIAN_SAND =
            BLOCKS.register(
                    "martian_sand",
                    () -> new ColoredFallingBlock(
                            new ColorRGBA(0xA85B39),
                            BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_ORANGE)
                            .strength(0.5f)
                            .sound(SoundType.SAND))
            );

    public static final DeferredBlock<Block> SOLIDIFIED_LAVA =
            BLOCKS.registerSimpleBlock(
                    "solidified_lava",
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .strength(4.0f, 12.0f)
                            .sound(SoundType.STONE)
                            .requiresCorrectToolForDrops()
            );

    public static final DeferredBlock<TradeTerminalBlock> TRADE_TERMINAL =
            BLOCKS.register("trade_terminal", () -> new TradeTerminalBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                            .strength(3.5F, 6.0F).sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }

    private ModBlocks() {}
}