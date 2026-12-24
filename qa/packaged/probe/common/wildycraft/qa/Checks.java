package wildycraft.qa;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Records named checks and hands them to qa/packaged/probe.gradle as a tab-separated file. Every line is
 * {@code check<TAB>PASS|FAIL<TAB>name<TAB>detail}; the file ends with {@code end<TAB>nonce<TAB>count}, so a missing,
 * truncated or stale file is detected by the Gradle side.
 */
final class Checks {
    interface Section {
        void run() throws Exception;
    }

    private record Result(String name, boolean passed, String detail) {
    }

    private final List<Result> results = new ArrayList<>();

    boolean check(String name, boolean passed, Object detail) {
        String text = String.valueOf(detail);
        results.add(new Result(name, passed, text));
        System.out.println("QA " + (passed ? "PASS " : "FAIL ") + name + " :: " + text);
        return passed;
    }

    /** Runs one group of checks; an exception fails the group without stopping the others. */
    void section(String name, Section body) {
        System.out.println("QA section " + name);
        try {
            body.run();
        } catch (Throwable t) {
            StringWriter trace = new StringWriter();
            t.printStackTrace(new PrintWriter(trace));
            check(name + ": section completed", false, trace.toString());
        }
    }

    boolean allPassed() {
        return !results.isEmpty() && results.stream().allMatch(Result::passed);
    }

    void write(Path file, String nonce) throws IOException {
        StringBuilder out = new StringBuilder();
        for (Result r : results) {
            out.append("check\t").append(r.passed() ? "PASS" : "FAIL").append('\t')
                    .append(escape(r.name())).append('\t').append(escape(r.detail())).append('\n');
        }
        out.append("end\t").append(nonce).append('\t').append(results.size()).append('\n');
        Path partial = file.resolveSibling(file.getFileName() + ".partial");
        Files.writeString(partial, out, StandardCharsets.UTF_8);
        Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r");
    }
}
