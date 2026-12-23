package lsfusion.server.logics.action.flow;

import lsfusion.server.base.controller.thread.ThreadUtils;
import lsfusion.server.logics.action.controller.context.ExecutionContext;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Server-pool dispatch: NEWTHREAD inside a NEWEXECUTOR THREADS n scope. */
public class ServerFutureService extends ScheduledFutureService {
    private final ScheduledExecutorService executor;
    private final AtomicInteger threadCount = new AtomicInteger();

    public ServerFutureService(ScheduledExecutorService executor, boolean awaited) {
        super(awaited);
        this.executor = executor;
        registerThread(); // the one that runs the body of the operator owns the pool too
    }

    public ScheduledExecutorService getExecutor() {
        return executor;
    }

    @Override
    public void addFuture(CompletableFuture<?> future) {
        super.addFuture(future);
        registerThread();
        future.whenComplete((v, t) -> unregisterThread());
    }

    // the owners of the pool are counted as those of a DataSession : each can still start a thread in it, the last one closes it
    private void registerThread() {
        threadCount.incrementAndGet();
    }

    private void unregisterThread() {
        if (threadCount.decrementAndGet() == 0) {
            executor.shutdown();
        }
    }

    @Override
    protected boolean awaitReady(long timeoutMs) throws InterruptedException {
        return executor.awaitTermination(timeoutMs, TimeUnit.MILLISECONDS);
    }

    /** The body of the operator is over; the threads it started go on, and can start others. */
    @Override
    public void shutdown() {
        unregisterThread();
    }

    @Override
    public void interruptIfPossible(ExecutionContext<?> context) {
        ThreadUtils.interruptThreadExecutor(executor, context);
    }
}
