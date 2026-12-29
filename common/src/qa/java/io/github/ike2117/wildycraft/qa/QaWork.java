package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.function.Function;

/** Long calculations that need nothing of the running game, such as the maps of other seeds, on a few threads at once. */
final class QaWork {
    private static final int DEFAULT_THREADS = 4;
    private static final int MAX_THREADS = 8;

    private QaWork() {
    }

    private static int threads() {
        int configured = Integer.getInteger("wildycraft.qa.work_threads", DEFAULT_THREADS);
        return Math.max(1, Math.min(MAX_THREADS, configured));
    }

    /**
     * Works on all inputs, several at a time, and hands the results over on the test thread in the order of the inputs. The
     * first one that failed, in that order, fails the test. Game time goes on by a tick after each.
     */
    static <I, O> void inOrder(QaServerContext q, List<I> inputs, Function<I, O> work, Consumer<O> results) {
        ExecutorService threads = Executors.newFixedThreadPool(threads(), task -> {
            Thread thread = new Thread(task, "Wildycraft QA sums");
            thread.setDaemon(true);
            return thread;
        });
        try {
            List<Future<O>> futures = new ArrayList<>();
            inputs.forEach(input -> futures.add(threads.submit(() -> work.apply(input))));
            int done = 0;
            for (Future<O> future : futures) {
                results.accept(q.host.await(future, "a calculation"));
                done++;
                q.ticks(1);
            }
            QaServerContext.equal(done, inputs.size(), "finished calculations");
        } finally {
            threads.shutdownNow();
        }
    }
}
