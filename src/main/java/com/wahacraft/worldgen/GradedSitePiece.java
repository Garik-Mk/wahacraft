package com.wahacraft.worldgen;

import com.wahacraft.Wahacraft;
import com.wahacraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Chunk-local cut and fill, before the building is placed. Only edits the
 * existing surface and the bounded difference to the desired grade.
 */
public final class GradedSitePiece extends StructurePiece {
    private static final TagKey<Block> TERRAIN = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(Wahacraft.MODID, "mars_earthwork"));
    // Avoid neighbor cascades during generation, especially falling dust/sand.
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private final int floor, blend, maxEarthwork;

    public GradedSitePiece(BoundingBox box, int floor, int blend, int maxEarthwork) {
        super(MarsStructureTypes.SITE_PIECE.get(), 0, box);
        this.floor = floor;
        this.blend = blend;
        this.maxEarthwork = maxEarthwork;
    }

    public GradedSitePiece(CompoundTag tag) {
        super(MarsStructureTypes.SITE_PIECE.get(), tag);
        this.floor = tag.getInt("Floor");
        this.blend = Math.max(1, Math.min(16, tag.getInt("Blend")));
        this.maxEarthwork = Math.max(1, Math.min(24, tag.getInt("MaxEarthwork")));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("Floor", floor);
        tag.putInt("Blend", blend);
        tag.putInt("MaxEarthwork", maxEarthwork);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager,
                            ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        BoundingBox site = getBoundingBox();
        int minX = Math.max(Math.max(site.minX(), chunkBox.minX()), chunk.getMinBlockX());
        int maxX = Math.min(Math.min(site.maxX(), chunkBox.maxX()), chunk.getMaxBlockX());
        int minZ = Math.max(Math.max(site.minZ(), chunkBox.minZ()), chunk.getMinBlockZ());
        int maxZ = Math.min(Math.min(site.maxZ(), chunkBox.maxZ()), chunk.getMaxBlockZ());
        int flatMinX = site.minX() + blend, flatMaxX = site.maxX() - blend;
        int flatMinZ = site.minZ() + blend, flatMaxZ = site.maxZ() - blend;
        int minY = Math.max(level.getMinBuildHeight(), chunkBox.minY());
        int maxY = Math.min(level.getMaxBuildHeight() - 1, chunkBox.maxY());

        BlockState stone = ModBlocks.MARTIAN_STONE.get().defaultBlockState();
        BlockState surface = ModBlocks.MARTIAN_REGOLITH.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int z = minZ; z <= maxZ; z++) {
            int dz = Math.max(0, Math.max(flatMinZ - z, z - flatMaxZ));
            for (int x = minX; x <= maxX; x++) {
                int dx = Math.max(0, Math.max(flatMinX - x, x - flatMaxX));
                // Chamfered corners. Weight goes to zero at the outer edge.
                int distance = Math.max(dx, dz) + (Math.min(dx, dz) + 1) / 2;
                if (distance >= blend) continue;

                // Actual already-generated column, not a fresh noise query.
                int current = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                int target = gradeHeight(current, floor, distance, blend);
                if (target == current || Math.abs(target - current) > maxEarthwork
                        || current < minY || current > maxY
                        || target < minY || target > maxY) continue;

                // Never excavate another structure, player blocks or liquids.
                if (!level.getBlockState(pos.set(x, current, z)).is(TERRAIN)) continue;

                if (target > current) {
                    // Deposit only above a natural surface, never fill a cave
                    // from its roof down or walk into a neighboring chunk.
                    for (int y = current + 1; y <= target; y++) {
                        level.setBlock(pos.set(x, y, z), y == target ? surface : stone, FLAGS);
                    }
                } else {
                    // Validate the full bounded cut before making any writes.
                    BlockState bottom = level.getBlockState(pos.set(x, target, z));
                    if (!bottom.is(TERRAIN)) continue;
                    boolean safe = true;
                    for (int y = current; y > target; y--) {
                        BlockState state = level.getBlockState(pos.set(x, y, z));
                        if (!state.isAir() && !state.is(TERRAIN)) {
                            safe = false;
                            break;
                        }
                    }
                    if (!safe) continue;
                    for (int y = current; y > target; y--) {
                        pos.set(x, y, z);
                        if (!level.getBlockState(pos).isAir()) level.setBlock(pos, air, FLAGS);
                    }
                    if (bottom != surface) level.setBlock(pos.set(x, target, z), surface, FLAGS);
                }
            }
        }
    }

    static int gradeHeight(int current, int floor, int distance, int blend) {
        if (distance <= 0) return floor;
        if (distance >= blend) return current;
        return floor + (int) Math.round((current - floor) * (double) distance / blend);
    }
}
