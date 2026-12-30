package io.github.ike2117.wildycraft.qa;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

/**
 * One client run: checks that the game directory is the isolated one from the run spec, creates a fresh flat world,
 * runs the selected tests in order in a reset arena and reports each result.
 */
final class QaSuite {
    static final String WORLD = "wildycraft-qa";
    /** Tests stay inside this arena around the origin, which is reset before each test. */
    static final int ARENA = 24;
    static final int FLOOR = QaServerContext.FLOOR;
    /** Ticks that a new world may take. The test's deadline is the real limit. */
    private static final int LOADING = 6_000;
    private static final long TEST_LIMIT_NANOS = 110_000_000_000L;
    private static final long STARTUP_LIMIT_NANOS = 600_000_000_000L;

    private final QaClientRuntime runtime;
    private final QaSpec spec;

    QaSuite(QaClientRuntime runtime) {
        this.runtime = runtime;
        this.spec = runtime.spec;
    }

    boolean run() throws IOException {
        Map<String, QaTests.Test> tests = QaTests.all();
        checkManifest(tests);
        checkIsolated();

        QaContext q = new QaContext(runtime);
        runtime.deadline = System.nanoTime() + STARTUP_LIMIT_NANOS;
        q.waitClient("title screen", Integer.MAX_VALUE,
                () -> q.mc.getOverlay() == null && (q.mc.screen instanceof TitleScreen || OtherWoodTests.passWarnings(q)));
        q.client(() -> QaCompat.createFlatWorld(q.mc, WORLD, 42L));
        joinWorld(q, WORLD, Integer.MAX_VALUE);
        configureWorld(q);
        runtime.deadline = Long.MAX_VALUE;

        boolean allPassed = true;
        for (int i = 0; i < spec.tests().size(); i++) {
            String id = spec.tests().get(i);
            boolean passed = runTest(id, tests.get(id), i == 0 && spec.injectFailure());
            allPassed &= passed;
        }

        runtime.deadline = System.nanoTime() + STARTUP_LIMIT_NANOS;
        q.input.closeScreen();
        runtime.clock.stop();
        q.client(() -> QaCompat.leaveWorld(q.mc));
        q.waitClient("title screen after leaving the world", 1200, () -> q.mc.level == null
                && q.mc.getSingleplayerServer() == null && q.mc.screen instanceof TitleScreen);
        System.out.println("[wildycraft-qa] times the clock went on without the client, the server or the test thread: "
                + runtime.clock.stalls());
        System.out.println("[wildycraft-qa] in all, " + runtime.times.count());
        runtime.reporter.suiteComplete(allPassed);
        return allPassed;
    }

    private boolean runTest(String id, QaTests.Test test, boolean injectFailure) {
        runtime.reporter.testStart(id);
        long start = System.nanoTime();
        long firstTick = runtime.ticks();
        QaTimes.Count first = runtime.times.count();
        int stalls = runtime.clock.stalls();
        runtime.deadline = start + TEST_LIMIT_NANOS;
        runtime.activeTestId = id;
        QaContext q = new QaContext(runtime);
        boolean passed;
        String detail;
        try {
            reset(q);
            test.run(q);
            List<String> missing = new ArrayList<>(spec.manifest().get(id));
            missing.removeAll(q.screenshots());
            QaContext.check(missing.isEmpty(), "missing screenshots " + missing);
            List<String> unlisted = new ArrayList<>(q.screenshots());
            unlisted.removeAll(spec.manifest().get(id));
            QaContext.check(unlisted.isEmpty(), "screenshots that tests.json does not list " + unlisted);
            passed = true;
            detail = q.detail();
            if (injectFailure) {
                passed = false;
                detail = "Injected failure (--inject-failure) after the test ran: " + detail;
            }
        } catch (Throwable t) {
            passed = false;
            detail = (t instanceof QaContext.QaFailure ? t.getMessage() : t.toString())
                    + (q.detail().isEmpty() ? "" : " | before: " + q.detail());
            if (!(t instanceof QaContext.QaFailure)) {
                t.printStackTrace();
            }
            if (runtime.clock.stalls() != stalls) {
                detail += " | the clock was out of step during this test, see client.log";
            }
        } finally {
            runtime.activeTestId = null;
            runtime.deadline = Long.MAX_VALUE;
        }
        System.out.println("[wildycraft-qa] " + id + " took " + (runtime.ticks() - firstTick) + " ticks, " + runtime.times.count().since(first));
        runtime.reporter.testResult(id, passed, detail, (System.nanoTime() - start) / 1_000_000L);
        return passed;
    }

    private void checkManifest(Map<String, QaTests.Test> tests) {
        Set<String> manifest = spec.manifest().keySet();
        QaContext.check(manifest.equals(tests.keySet()) && List.copyOf(manifest).equals(List.copyOf(tests.keySet())),
                "tests.json " + manifest + " does not match the runtime's tests " + tests.keySet());
        QaContext.check(new LinkedHashSet<>(spec.tests()).size() == spec.tests().size(), "duplicate tests in run spec");
        for (String id : spec.tests()) {
            QaContext.check(tests.containsKey(id), "unknown test " + id);
        }
        QaContext.check(!spec.tests().isEmpty(), "no tests selected");
    }

    /** The game must run in the run spec's fresh game directory, with no saved worlds yet. */
    private void checkIsolated() throws IOException {
        File gameDir = runtime.mc.gameDirectory.getCanonicalFile();
        QaContext.check(gameDir.equals(spec.gameDir().getCanonicalFile()),
                "game directory " + gameDir + " is not the run spec's " + spec.gameDir());
        File[] saves = new File(gameDir, "saves").listFiles();
        QaContext.check(saves == null || saves.length == 0, "the game directory already has saved worlds");
        QaContext.check(spec.screenshotDir().isDirectory(), "missing screenshot directory " + spec.screenshotDir());
    }

    /**
     * Leaves the world and opens it again, as a player would from the world list. The game may first warn that the world
     * has experimental settings, as it does for all but vanilla's dimensions; returns whether it did.
     */
    static boolean reopenWorld(QaContext q) {
        String name = q.server(() -> q.minecraftServer().getWorldData().getLevelName());
        leaveWorld(q);
        return openWorld(q, name);
    }

    /**
     * Does something in a world with another seed, and then goes back to the usual one. The player starts in a flat Overworld there, too. The world is new for
     * the first test that needs it, and as that one left it for the next.
     */
    static void inOtherWorld(QaContext q, long seed, QaServerContext.Action steps) throws Exception {
        String name = WORLD + "-" + seed;
        leaveWorld(q);
        // What fails in here is reported first, even if the way back fails as well.
        try (AutoCloseable back = () -> backToUsualWorld(q)) {
            if (q.client(() -> q.mc.getLevelSource().levelExists(name))) {
                openWorld(q, name);
            } else {
                q.client(() -> QaCompat.createFlatWorld(q.mc, name, seed));
                joinWorld(q, name, LOADING);
                q.runtime.clock.attach();
            }
            configureWorld(q);
            steps.run();
        }
    }

    private static void backToUsualWorld(QaContext q) {
        leaveWorld(q);
        openWorld(q, WORLD);
    }

    private static void leaveWorld(QaContext q) {
        // Closing the connection while the last packets are on their way logs an error.
        q.ticks(20);
        q.runtime.clock.detach();
        q.client(() -> {
            if (q.mc.level != null) {
                QaCompat.leaveWorld(q.mc);
            } else if (q.mc.getSingleplayerServer() == null) {
                // None was opened, and the game may still say why.
                q.mc.setScreen(new TitleScreen());
            }
        });
        q.waitClient("title screen after leaving the world", 1200, () -> q.mc.level == null
                && q.mc.getSingleplayerServer() == null && q.mc.screen instanceof TitleScreen);
    }

    private static boolean openWorld(QaContext q, String name) {
        q.client(() -> QaCompat.openWorld(q.mc, name));
        AtomicBoolean warned = new AtomicBoolean();
        q.waitClient("the world or a warning about it", 1200, () -> {
            // Once: the warning stays while the world loads, and a second press would load it a second time.
            if (!warned.get() && QaCompat.acceptExperimentalWorld(q.mc)) {
                warned.set(true);
            }
            return q.mc.level != null;
        });
        joinWorld(q, name, 1200);
        q.runtime.clock.attach();
        return warned.get();
    }

    private static void joinWorld(QaContext q, String wanted, int maxTicks) {
        q.waitClient("the world to load", maxTicks, () -> q.mc.player != null && q.mc.level != null
                && q.mc.getSingleplayerServer() != null && q.mc.screen == null && q.mc.getOverlay() == null);
        QaContext.check(q.client(() -> q.mc.isLocalServer() && q.mc.getCurrentServer() == null),
                "not a local single-player world");
        String name = q.server(() -> q.mc.getSingleplayerServer().getWorldData().getLevelName());
        QaContext.equal(name, wanted, "world name");
    }

    private static void configureWorld(QaContext q) {
        for (String rule : List.of("doDaylightCycle", "doWeatherCycle", "doMobSpawning", "doPatrolSpawning",
                "doTraderSpawning", "doInsomnia", "showDeathMessages")) {
            q.gameRule(rule, false);
        }
    }

    /** Restores the arena, the player and the view so that each test starts from the same state. */
    static void reset(QaContext q) {
        q.input.closeScreen();
        q.resetView();
        GielinorVisit.leave(q);
        q.server(() -> {
            ServerLevel level = q.level();
            ServerPlayer player = q.player();
            player.getInventory().clearContent();
            player.removeAllEffects();
            resetArena(level);
            AABB box = new AABB(-ARENA - 8, FLOOR - 4, -ARENA - 8, ARENA + 8, FLOOR + 40, ARENA + 8);
            for (Entity entity : level.getEntities((Entity) null, box, entity -> !(entity instanceof Player))) {
                entity.discard();
            }
        });
        q.gameRule("randomTickSpeed", 0);
        q.gameRule("naturalRegeneration", true);
        q.gameRule("doTileDrops", true);
        q.cmd("gamemode creative", "time set 1000", "weather clear", "xp set @s 0 levels", "xp set @s 0 points",
                "tp @s 0.5 -60 0.5 0 0");
        q.server(() -> {
            ServerPlayer player = q.player();
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            player.setDeltaMovement(0, 0, 0);
        });
        q.input.moveTo(0.5, -60, 0.5);
    }

    private static void resetArena(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minChunk = (-ARENA) >> 4;
        int maxChunk = ARENA >> 4;
        for (int cx = minChunk; cx <= maxChunk; cx++) {
            for (int cz = minChunk; cz <= maxChunk; cz++) {
                resetChunk(level, level.getChunk(cx, cz), cx, cz, pos);
            }
        }
    }

    private static void resetChunk(ServerLevel level, LevelChunk chunk, int cx, int cz, BlockPos.MutableBlockPos pos) {
        int minX = Math.max(-ARENA, cx << 4);
        int maxX = Math.min(ARENA, (cx << 4) + 15);
        int minZ = Math.max(-ARENA, cz << 4);
        int maxZ = Math.min(ARENA, (cz << 4) + 15);
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int y = FLOOR - 2; y <= FLOOR; y++) {
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
            resetLayer(level, section, minX, maxX, minZ, maxZ, y, y == FLOOR ? grass : dirt, pos);
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        int minSection = (FLOOR + 1) >> 4;
        int maxSection = (FLOOR + 20) >> 4;
        for (int secY = minSection; secY <= maxSection; secY++) {
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(secY << 4));
            if (section.hasOnlyAir()) {
                continue;
            }
            int yFrom = Math.max(FLOOR + 1, secY << 4);
            int yTo = Math.min(FLOOR + 20, (secY << 4) + 15);
            for (int y = yFrom; y <= yTo; y++) {
                resetLayer(level, section, minX, maxX, minZ, maxZ, y, air, pos);
            }
        }
    }

    private static void resetLayer(ServerLevel level, LevelChunkSection section, int minX, int maxX, int minZ, int maxZ,
                                   int y, BlockState wanted, BlockPos.MutableBlockPos pos) {
        int ly = y & 15;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (section.getBlockState(x & 15, ly, z & 15) != wanted) {
                    level.setBlock(pos.set(x, y, z), wanted, Block.UPDATE_CLIENTS);
                }
            }
        }
    }
}
