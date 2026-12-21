package io.github.ike2117.wildycraft.qa;

import java.util.LinkedHashMap;
import java.util.Map;

/** Every gameplay test by id, in the order of qa/tests.json. */
final class QaTests {
    @FunctionalInterface
    interface Test {
        void run(QaContext q) throws Exception;
    }

    private QaTests() {
    }

    static Map<String, Test> all() {
        Map<String, Test> tests = new LinkedHashMap<>();
        tests.put("smoke.world", SmokeTests::world);
        tests.put("prayer.progression", PrayerTests::progression);
        tests.put("prayer.altar_animations", PrayerTests::altarAnimations);
        tests.put("prayer.drops_and_loot", PrayerTests::dropsAndLoot);
        tests.put("prayer.book_and_ui", PrayerTests::bookAndUi);
        tests.put("prayer.drain_and_lifecycle", PrayerTests::drainAndLifecycle);
        tests.put("prayer.combat", PrayerTests::combat);
        tests.put("prayer.bonus", PrayerItemTests::bonus);
        tests.put("prayer.potions", PrayerItemTests::potions);
        return tests;
    }
}
