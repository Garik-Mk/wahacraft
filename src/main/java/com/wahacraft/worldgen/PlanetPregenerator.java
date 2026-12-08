
package com.wahacraft.worldgen;

import com.wahacraft.Wahacraft;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = Wahacraft.MODID)
public final class PlanetPregenerator {

    private static final int MAX_IN_FLIGHT = 32;
    private static final int REQUESTS_PER_TICK = 16;

    private static final TicketType<ChunkPos> PREGEN_TICKET =
            TicketType.create(
                    "wahacraft_pregen",
                    Comparator.comparingLong(ChunkPos::toLong)
            );

    private static Job job;

    private record Request(
            ChunkPos pos,
            CompletableFuture<ChunkResult<ChunkAccess>> future
    ) {}

    private static class Job {

        final MinecraftServer server;
        final List<ServerLevel> planets;
        final int radius;
        final long chunksPerPlanet;
        final long total;

        final List<Request> active = new ArrayList<>();

        int planetIndex = 0;

        long cursor = 0;
        long completed = 0;
        long failed = 0;

        long started = System.currentTimeMillis();

        boolean stopping = false;

        Job(
                MinecraftServer server,
                List<ServerLevel> planets,
                int radius
        ) {
            this.server = server;
            this.planets = planets;
            this.radius = radius;

            long side = 2L * radius + 1;

            this.chunksPerPlanet = side * side;
            this.total = chunksPerPlanet * planets.size();
        }

        ServerLevel level() {
            return planets.get(planetIndex);
        }

        ChunkPos nextPosition() {

            long side = 2L * radius + 1;

            int x = (int) (cursor % side) - radius;
            int z = (int) (cursor / side) - radius;

            cursor++;

            return new ChunkPos(x, z);
        }
    }

    // =============================================
    // COMMAND REGISTRATION
    // =============================================

    @SubscribeEvent
    public static void registerCommands(
            RegisterCommandsEvent event
    ) {

        event.getDispatcher().register(

            Commands.literal("wahacraft")
                .requires(source -> source.hasPermission(2))

                .then(Commands.literal("pregen")

                    .then(Commands.literal("all")

                        .then(Commands.argument(
                                "radius",
                                IntegerArgumentType.integer(16, 20000)
                        )

                        .executes(ctx -> start(
                                ctx.getSource(),
                                null,
                                IntegerArgumentType.getInteger(
                                        ctx, "radius"
                                )
                        ))
                    ))

                    .then(Commands.literal("planet")

                        .then(Commands.argument(
                                "dimension",
                                StringArgumentType.string()
                        )

                        .suggests((ctx, builder) -> {

                            String remaining = builder.getRemaining();

                            for (ServerLevel level :
                                    ctx.getSource()
                                            .getServer()
                                            .getAllLevels()) {

                                String id =
                                        level.dimension()
                                                .location()
                                                .toString();

                                if (level.dimension()
                                        .location()
                                        .getNamespace()
                                        .equals(Wahacraft.MODID)) {

                                    if (id.startsWith(remaining)) {
                                        builder.suggest(id);
                                    }
                                }
                            }

                            return builder.buildFuture();
                        })

                        .then(Commands.argument(
                                "radius",
                                IntegerArgumentType.integer(16, 20000)
                        )

                        .executes(ctx -> start(
                                ctx.getSource(),
                                StringArgumentType.getString(
                                        ctx, "dimension"
                                ),
                                IntegerArgumentType.getInteger(
                                        ctx, "radius"
                                )
                        ))
                    )))

                    .then(Commands.literal("status")
                        .executes(ctx -> status(ctx.getSource()))
                    )

                    .then(Commands.literal("stop")
                        .executes(ctx -> stop(ctx.getSource()))
                    )
                )
        );
    }

    // =============================================
    // START GENERATION
    // =============================================

    private static int start(
            CommandSourceStack source,
            String dimension,
            int radiusBlocks
    ) {

        if (job != null) {

            source.sendFailure(Component.literal(
                    "Pregeneration is already running."
            ));

            return 0;
        }

        MinecraftServer server = source.getServer();

        List<ServerLevel> planets = new ArrayList<>();

        for (ServerLevel level : server.getAllLevels()) {

            var id = level.dimension().location();

            if (!id.getNamespace().equals(Wahacraft.MODID)) {
                continue;
            }

            if (dimension != null &&
                    !id.toString().equals(dimension)) {
                continue;
            }

            planets.add(level);
        }

        if (planets.isEmpty()) {

            source.sendFailure(Component.literal(
                    "No matching Wahacraft dimensions found."
            ));

            return 0;
        }

        planets.sort(
                Comparator.comparing(
                        level -> level.dimension()
                                .location().toString()
                )
        );

        int radiusChunks = (radiusBlocks + 15) / 16;

        job = new Job(
                server,
                planets,
                radiusChunks
        );

        long total = job.total;
        int count = planets.size();

        source.sendSuccess(
                () -> Component.literal(
                        "Pregeneration started. Planets: "
                        + count
                        + ", chunks: "
                        + total
                ),
                true
        );

        return 1;
    }

    // =============================================
    // GENERATION LOOP
    // =============================================

    @SubscribeEvent
    public static void serverTick(
            ServerTickEvent.Post event
    ) {

        Job current = job;

        if (current == null ||
                current.server != event.getServer()) {
            return;
        }

        ServerLevel level = current.level();

        ServerChunkCache cache = level.getChunkSource();

        // Collect finished requests without blocking.

        Iterator<Request> iterator =
                current.active.iterator();

        while (iterator.hasNext()) {

            Request request = iterator.next();

            if (!request.future().isDone()) {
                continue;
            }

            try {

                var result = request.future().join();

                if (result != null && result.isSuccess()) {
                    current.completed++;
                } else {
                    current.failed++;
                }

            } catch (RuntimeException exception) {

                current.failed++;

            } finally {

                cache.removeRegionTicket(
                        PREGEN_TICKET,
                        request.pos(),
                        0,
                        request.pos()
                );

                iterator.remove();
            }
        }

        // Stop submitting new chunks.

        if (current.stopping) {

            if (current.active.isEmpty()) {

                announce(current.server,
                        "Pregeneration stopped. "
                        + current.completed
                        + " successful chunks; "
                        + current.failed + " failed.");

                job = null;
            }

            return;
        }

        // Move to the next planet.

        if (current.cursor >= current.chunksPerPlanet
                && current.active.isEmpty()) {

            announce(current.server,
                    "Finished dimension: "
                    + level.dimension().location());

            current.planetIndex++;
            current.cursor = 0;

            if (current.planetIndex >=
                    current.planets.size()) {

                announce(current.server,
                        "Pregeneration completed. "
                        + current.completed
                        + " successful chunks; "
                        + current.failed + " failed.");

                job = null;
            }

            return;
        }

        // Submit a limited number of requests per tick.

        for (int i = 0; i < REQUESTS_PER_TICK; i++) {

            if (current.active.size() >= MAX_IN_FLIGHT ||
                    current.cursor >= current.chunksPerPlanet) {
                break;
            }

            ChunkPos pos = current.nextPosition();

            cache.addRegionTicket(
                    PREGEN_TICKET,
                    pos,
                    0,
                    pos
            );

            try {

                var future = cache.getChunkFuture(
                        pos.x,
                        pos.z,
                        ChunkStatus.FULL,
                        true
                );

                current.active.add(
                        new Request(pos, future)
                );

            } catch (RuntimeException exception) {

                current.failed++;

                cache.removeRegionTicket(
                        PREGEN_TICKET,
                        pos,
                        0,
                        pos
                );
            }
        }
    }

    // =============================================
    // STATUS
    // =============================================

    private static int status(CommandSourceStack source) {

        if (job == null) {

            source.sendSuccess(
                    () -> Component.literal(
                            "No active pregeneration job."
                    ),
                    false
            );

            return 1;
        }

        long processed = job.completed + job.failed;

        double percent = 100.0 * processed / job.total;

        double seconds = Math.max(
                1.0,
                (System.currentTimeMillis() - job.started)
                        / 1000.0
        );

        double speed = processed / seconds;

        String message = String.format(
                Locale.ROOT,
                "Planet: %s | Progress: %.2f%% | "
                + "Chunks: %d/%d | Speed: %.1f ch/s | "
                + "Active: %d | Failed: %d",
                job.level().dimension().location(),
                percent,
                processed,
                job.total,
                speed,
                job.active.size(),
                job.failed
        );

        source.sendSuccess(
                () -> Component.literal(message),
                false
        );

        return 1;
    }

    // =============================================
    // STOP
    // =============================================

    private static int stop(CommandSourceStack source) {

        if (job == null) {

            source.sendFailure(Component.literal(
                    "No active pregeneration job."
            ));

            return 0;
        }

        job.stopping = true;

        source.sendSuccess(
                () -> Component.literal(
                        "Stopping after active requests finish."
                ),
                true
        );

        return 1;
    }

    @SubscribeEvent
    public static void serverStopping(
            ServerStoppingEvent event
    ) {

        if (job == null ||
                job.server != event.getServer()) {
            return;
        }

        ServerChunkCache cache =
                job.level().getChunkSource();

        for (Request request : job.active) {

            cache.removeRegionTicket(
                    PREGEN_TICKET,
                    request.pos(),
                    0,
                    request.pos()
            );
        }

        job = null;
    }

    private static void announce(
            MinecraftServer server,
            String message
    ) {

        server.getPlayerList().broadcastSystemMessage(
                Component.literal("[Wahacraft] " + message),
                false
        );
    }

    private PlanetPregenerator() {}
}
