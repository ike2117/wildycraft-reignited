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
        return tests;
    }
}
