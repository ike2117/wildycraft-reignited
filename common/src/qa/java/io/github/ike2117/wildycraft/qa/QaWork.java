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
    private static final int THREADS = 4;

    private QaWork() {
    }

    /**
     * Works on all inputs, several at a time, and hands the results over on the test thread in the order of the inputs. The
     * first one that failed, in that order, fails the test. Game time goes on by a tick after each.
     */
    static <I, O> void inOrder(QaContext q, List<I> inputs, Function<I, O> work, Consumer<O> results) {
        ExecutorService threads = Executors.newFixedThreadPool(THREADS, task -> {
            Thread thread = new Thread(task, "Wildycraft QA sums");
            thread.setDaemon(true);
            return thread;
        });
        try {
            List<Future<O>> futures = new ArrayList<>();
            inputs.forEach(input -> futures.add(threads.submit(() -> work.apply(input))));
            int done = 0;
            for (Future<O> future : futures) {
                results.accept(q.runtime.await(future, "a calculation"));
                done++;
                q.ticks(1);
            }
            QaContext.equal(done, inputs.size(), "finished calculations");
        } finally {
            threads.shutdownNow();
        }
    }
}
