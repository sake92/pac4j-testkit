package org.pac4j.testkit;

import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.*;

/** Package-private: fires many requests at once, to expose state shared between concurrent requests. */
final class Concurrent {

    static final int REQUESTS = 300;
    private static final int THREADS = 16;

    interface Task {
        void run(int i) throws Exception;
    }

    private Concurrent() {}

    /** Runs {@code task(0..requests-1)} on a thread pool, all released at once; rethrows the first failure. */
    static void run(int requests, Task task) throws IOException {
        var pool = Executors.newFixedThreadPool(THREADS);
        var start = new CountDownLatch(1);
        try {
            var futures = new ArrayList<Future<?>>();
            for (int i = 0; i < requests; i++) {
                int n = i;
                futures.add(pool.submit(() -> {
                    start.await();
                    task.run(n);
                    return null;
                }));
            }
            start.countDown();
            for (var future : futures) {
                try {
                    future.get(60, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    switch (e.getCause()) {
                        case AssertionError a -> throw a;
                        case IOException io -> throw io;
                        case RuntimeException r -> throw r;
                        default -> throw new RuntimeException(e.getCause());
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while waiting for concurrent requests", e);
        } catch (TimeoutException e) {
            throw new IOException("concurrent requests did not finish within 60s", e);
        } finally {
            pool.shutdownNow();
        }
    }
}