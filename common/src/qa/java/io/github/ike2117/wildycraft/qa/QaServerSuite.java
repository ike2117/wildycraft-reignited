package io.github.ike2117.wildycraft.qa;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.Difficulty;

/**
 * One headless dedicated-server QA run: checks manifest consistency and isolated directories, configures world game
 * rules, runs the selected server-capable tests in order and reports each result. Must never reference client classes.
 */
final class QaServerSuite {
    private static final long TEST_LIMIT_NANOS = 110_000_000_000L;
    private static final long STARTUP_LIMIT_NANOS = 120_000_000_000L;

    private final QaServerRuntime runtime;
    private final QaSpec spec;

    QaServerSuite(QaServerRuntime runtime) {
        this.runtime = runtime;
        this.spec = runtime.spec;
    }

    boolean run() throws IOException {
        Map<String, QaServerTests.Test> tests = QaServerTests.all();
        checkManifest(tests);
        checkIsolated();

        runtime.deadline = System.nanoTime() + STARTUP_LIMIT_NANOS;
        configureWorld(new QaServerContext(runtime));
        runtime.deadline = Long.MAX_VALUE;

        boolean allPassed = true;
        for (int i = 0; i < spec.tests().size(); i++) {
            String id = spec.tests().get(i);
            boolean passed = runTest(id, tests.get(id), i == 0 && spec.injectFailure());
            allPassed &= passed;
        }
        runtime.reporter.suiteComplete(allPassed);
        return allPassed;
    }

    private boolean runTest(String id, QaServerTests.Test test, boolean injectFailure) {
        runtime.reporter.testStart(id);
        long start = System.nanoTime();
        long firstTick = runtime.ticks();
        runtime.deadline = start + TEST_LIMIT_NANOS;
        runtime.activeTestId = id;
        QaServerContext q = new QaServerContext(runtime);
        boolean passed;
        String detail;
        try {
            test.run(q);
            List<String> missing = new ArrayList<>(spec.manifest().get(id));
            missing.removeAll(q.screenshots());
            QaServerContext.check(missing.isEmpty(), "missing screenshots " + missing);
            List<String> unlisted = new ArrayList<>(q.screenshots());
            unlisted.removeAll(spec.manifest().get(id));
            QaServerContext.check(unlisted.isEmpty(), "screenshots that tests.json does not list " + unlisted);
            passed = true;
            detail = q.detail();
            if (injectFailure) {
                passed = false;
                detail = "Injected failure (--inject-failure) after the test ran: " + detail;
            }
        } catch (Throwable t) {
            passed = false;
            detail = (t instanceof QaServerContext.QaFailure ? t.getMessage() : t.toString())
                    + (q.detail().isEmpty() ? "" : " | before: " + q.detail());
            if (!(t instanceof QaServerContext.QaFailure)) {
                t.printStackTrace();
            }
        } finally {
            runtime.activeTestId = null;
            runtime.deadline = Long.MAX_VALUE;
        }
        System.out.println("[wildycraft-qa] " + id + " took " + (runtime.ticks() - firstTick) + " ticks");
        runtime.reporter.testResult(id, passed, detail, (System.nanoTime() - start) / 1_000_000L);
        return passed;
    }

    private void checkManifest(Map<String, QaServerTests.Test> tests) {
        Set<String> manifest = spec.manifest().keySet();
        QaServerContext.check(manifest.containsAll(tests.keySet()),
                "server tests " + tests.keySet() + " are not all listed in tests.json " + manifest);
        QaServerContext.check(new LinkedHashSet<>(spec.tests()).size() == spec.tests().size(),
                "duplicate tests in run spec");
        for (String id : spec.tests()) {
            QaServerContext.check(tests.containsKey(id), "unknown or client-only test " + id);
        }
        QaServerContext.check(!spec.tests().isEmpty(), "no tests selected");
    }

    private void checkIsolated() throws IOException {
        File gameDir = QaServerCompat.serverDirectory(runtime.server()).getCanonicalFile();
        QaServerContext.check(gameDir.equals(spec.gameDir().getCanonicalFile()),
                "game directory " + gameDir + " is not the run spec's " + spec.gameDir());
        QaServerContext.check(spec.screenshotDir().isDirectory(),
                "missing screenshot directory " + spec.screenshotDir());
    }

    private static void configureWorld(QaServerContext q) {
        for (String rule : List.of("doDaylightCycle", "doWeatherCycle", "doMobSpawning", "doPatrolSpawning",
                "doTraderSpawning", "doInsomnia", "showDeathMessages")) {
            q.gameRule(rule, false);
        }
        q.gameRule("randomTickSpeed", 0);
        // 26.1+ only ticks fire spread near a player unless the radius is -1; a headless server has no players.
        //? if >=26.1
        q.cmd("gamerule fire_spread_radius_around_player -1");
        q.server(() -> q.minecraftServer().setDifficulty(Difficulty.PEACEFUL, true));
        q.cmd("time set 1000", "weather clear");
    }
}
