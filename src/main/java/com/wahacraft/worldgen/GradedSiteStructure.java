package com.wahacraft.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import java.util.Arrays;
import java.util.Optional;

/**
 * One rigid building plus a graded terrain piece. Selects the elevation before
 * any blocks are placed, using at most nine generator height queries.
 * No live chunk access is performed during structure-start discovery.
 */
public final class GradedSiteStructure extends Structure {
    public static final MapCodec<GradedSiteStructure> CODEC =
            RecordCodecBuilder.mapCodec(i -> i.group(
                    settingsCodec(i),
                    StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.pool),
                    Codec.intRange(0, 64).fieldOf("floor_y").forGetter(s -> s.floorOffset),
                    Codec.intRange(0, 8).optionalFieldOf("apron", 3).forGetter(s -> s.apron),
                    Codec.intRange(1, 16).optionalFieldOf("blend", 8).forGetter(s -> s.blend),
                    Codec.intRange(0, 16).optionalFieldOf("max_relief", 8).forGetter(s -> s.maxRelief),
                    Codec.intRange(1, 24).optionalFieldOf("max_earthwork", 12).forGetter(s -> s.maxEarthwork)
            ).apply(i, GradedSiteStructure::new));

    private final Holder<StructureTemplatePool> pool;
    private final int floorOffset, apron, blend, maxRelief, maxEarthwork;

    public GradedSiteStructure(StructureSettings settings,
                               Holder<StructureTemplatePool> pool, int floorOffset,
                               int apron, int blend, int maxRelief, int maxEarthwork) {
        super(settings);
        this.pool = pool;
        this.floorOffset = floorOffset;
        this.apron = apron;
        this.blend = blend;
        this.maxRelief = maxRelief;
        this.maxEarthwork = maxEarthwork;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (pool.value().size() == 0) return Optional.empty();
        StructurePoolElement element = pool.value().getRandomTemplate(context.random());
        if (!(element instanceof SinglePoolElement)
                || element.getProjection() != StructureTemplatePool.Projection.RIGID) {
            return Optional.empty();
        }

        Rotation rotation = Rotation.getRandom(context.random());
        var templates = context.structureTemplateManager();
        BoundingBox local = element.getBoundingBox(templates, BlockPos.ZERO, rotation);
        if (local.getXSpan() < 1 || local.getZSpan() < 1
                || local.getXSpan() > 64 || local.getZSpan() > 64
                || floorOffset >= local.getYSpan()) return Optional.empty();

        int cx = context.chunkPos().getMiddleBlockX();
        int cz = context.chunkPos().getMiddleBlockZ();
        int ox = cx - Math.floorDiv(local.minX() + local.maxX(), 2);
        int oz = cz - Math.floorDiv(local.minZ() + local.maxZ(), 2);
        int minX = ox + local.minX() - apron;
        int maxX = ox + local.maxX() + apron;
        int minZ = oz + local.minZ() - apron;
        int maxZ = oz + local.maxZ() + apron;

        // Center first, then corners and edge midpoints. Reject steep sites
        // immediately. Median minimizes the sum of absolute cut/fill depths.
        int[] xs = {cx, minX, maxX, minX, maxX, cx, cx, minX, maxX};
        int[] zs = {cz, minZ, minZ, maxZ, maxZ, minZ, maxZ, cz, cz};
        int[] samples = new int[9];
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        int reliefLimit = Math.min(maxRelief, maxEarthwork);
        for (int n = 0; n < samples.length; n++) {
            int y = context.chunkGenerator().getFirstFreeHeight(xs[n], zs[n],
                    Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(),
                    context.randomState()) - 1;
            samples[n] = y;
            low = Math.min(low, y);
            high = Math.max(high, y);
            if (high - low > reliefLimit) return Optional.empty();
        }

        Arrays.sort(samples);
        int floor = samples[4];
        BlockPos origin = new BlockPos(ox, floor - floorOffset, oz);
        BoundingBox building = element.getBoundingBox(templates, origin, rotation);
        if (building.minY() < context.heightAccessor().getMinBuildHeight()
                || building.maxY() >= context.heightAccessor().getMaxBuildHeight()
                || floor - maxEarthwork < context.heightAccessor().getMinBuildHeight()
                || floor + maxEarthwork >= context.heightAccessor().getMaxBuildHeight()) {
            return Optional.empty();
        }

        BoundingBox site = new BoundingBox(minX - blend, floor - maxEarthwork,
                minZ - blend, maxX + blend, floor + maxEarthwork, maxZ + blend);

        return Optional.of(new GenerationStub(new BlockPos(cx, floor + 1, cz), builder -> {
            // Pieces run in insertion order for each chunk: earthworks FIRST,
            // then vanilla template placement (including block/entity NBT).
            builder.addPiece(new GradedSitePiece(site, floor, blend, maxEarthwork));
            builder.addPiece(new PoolElementStructurePiece(templates, element, origin,
                    element.getGroundLevelDelta(), rotation, building,
                    LiquidSettings.APPLY_WATERLOGGING));
        }));
    }

    @Override
    public StructureType<?> type() {
        return MarsStructureTypes.GRADED_SITE.get();
    }
}
