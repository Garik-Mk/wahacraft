package com.wahacraft.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Arrays;
import java.util.List;

/**
 * Supports the actual footprint of one rigid template. No chunk tickets,
 * neighbor chunk reads, noise sampling, global caches or tick handlers.
 */
public final class FoundationProcessor extends StructureProcessor {
    public static final MapCodec<FoundationProcessor> CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.intRange(0, 255).fieldOf("floor_y")
                            .forGetter(p -> p.floorY),
                    Codec.intRange(1, 32).fieldOf("max_depth")
                            .forGetter(p -> p.maxDepth),
                    BlockState.CODEC.fieldOf("fill")
                            .forGetter(p -> p.fill)
            ).apply(instance, FoundationProcessor::new));

    private final int floorY;
    private final int maxDepth;
    private final BlockState fill;

    public FoundationProcessor(int floorY, int maxDepth, BlockState fill) {
        this.floorY = floorY;
        this.maxDepth = maxDepth;
        this.fill = fill;
    }

    @Override
    public StructureTemplate.StructureBlockInfo process(
            LevelReader level, BlockPos origin, BlockPos pivot,
            StructureTemplate.StructureBlockInfo original,
            StructureTemplate.StructureBlockInfo transformed,
            StructurePlaceSettings settings, StructureTemplate template) {
        // Air below the floor must never excavate the natural ground.
        if (original.pos().getY() < floorY && transformed.state().isAir()) {
            return null;
        }
        return transformed;
    }

    @Override
    public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(
            ServerLevelAccessor level, BlockPos origin, BlockPos pivot,
            List<StructureTemplate.StructureBlockInfo> original,
            List<StructureTemplate.StructureBlockInfo> processed,
            StructurePlaceSettings settings) {
        BoundingBox box = settings.getBoundingBox();

        // Only operate on a single chunk's placement slice. If a different
        // caller supplies a larger/unbounded box, leave its template alone.
        if (box == null || (box.minX() >> 4) != (box.maxX() >> 4)
                || (box.minZ() >> 4) != (box.maxZ() >> 4)) {
            return processed;
        }

        int width = box.maxX() - box.minX() + 1;
        int depth = box.maxZ() - box.minZ() + 1;
        int worldFloor = origin.getY() + floorY;
        int[] bottom = new int[width * depth];
        boolean[] footprint = new boolean[bottom.length];
        Arrays.fill(bottom, Integer.MAX_VALUE);

        // One linear pass over the already processed template. Retain only
        // the footprint and lowest existing template block in each column.
        for (StructureTemplate.StructureBlockInfo info : processed) {
            BlockPos pos = info.pos();
            int y = pos.getY();
            if (y > worldFloor || info.state().isAir()
                    || info.state().is(Blocks.STRUCTURE_VOID)) {
                continue;
            }
            int x = pos.getX() - box.minX();
            int z = pos.getZ() - box.minZ();
            if (x < 0 || x >= width || z < 0 || z >= depth) {
                continue;
            }
            int i = x + z * width;
            bottom[i] = Math.min(bottom[i], y);
            if (y == worldFloor && info.state().getFluidState().isEmpty()) {
                footprint[i] = true;
            }
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minY = Math.max(level.getMinBuildHeight(), box.minY());
        for (int i = 0; i < footprint.length; i++) {
            if (!footprint[i]) continue;

            int x = box.minX() + i % width;
            int z = box.minZ() + i / width;
            int top = bottom[i] - 1;
            if (top < minY || top > box.maxY()) continue;
            int limit = Math.max(minY, top - maxDepth);
            int y = top;

            // Stop at the first existing block, never replace terrain or
            // fluids, and never add an unsupported column over a deep cave.
            while (y >= limit) {
                cursor.set(x, y, z);
                BlockState state = level.getBlockState(cursor);
                if (!state.isAir()) break;
                y--;
            }
            if (y == top || y < limit) continue;
            cursor.set(x, y, z);
            BlockState ground = level.getBlockState(cursor);
            if (!ground.getFluidState().isEmpty()
                    || !ground.isFaceSturdy(level, cursor, Direction.UP)) {
                continue;
            }

            for (int fy = y + 1; fy <= top; fy++) {
                processed.add(new StructureTemplate.StructureBlockInfo(
                        new BlockPos(x, fy, z), fill, null));
            }
        }
        return processed;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return WorldgenProcessors.FOUNDATION.get();
    }
}
