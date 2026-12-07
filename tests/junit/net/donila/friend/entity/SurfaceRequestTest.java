package net.donila.friend.entity;

import java.util.ArrayDeque;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.move.Surface;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SurfaceRequestTest {
    @Test void cancelledOrLateResultCannotAffectNewRequest() {
        var request = new WalkerSurfaceRequest();
        var callbacks = new ArrayDeque<Runnable>();
        var old = new CompletableFuture<Surface.Exit>();
        var count = new AtomicInteger();
        request.start(old, callbacks::add, () -> true, () -> 20, (exit,error) -> count.incrementAndGet());
        old.complete(null);
        request.invalidate();
        var next = new CompletableFuture<Surface.Exit>();
        request.start(next, callbacks::add, () -> true, () -> 20, (exit,error) -> count.incrementAndGet());
        callbacks.remove().run();
        assertTrue(request.busy());
        assertEquals(0,count.get());
        next.complete(null);
        callbacks.remove().run();
        assertEquals(1,count.get());
        assertFalse(request.busy());
    }

    @Test void rejectedWorkerRetriesAndInvalidationClearsRetry() {
        var request = new WalkerSurfaceRequest();
        var count = new AtomicInteger();
        request.start(CompletableFuture.failedFuture(new RejectedExecutionException()), Runnable::run,
                () -> true, () -> 30, (exit,error) -> count.incrementAndGet());
        assertTrue(request.busy());
        assertFalse(request.retryDue(29));
        assertTrue(request.retryDue(30));
        assertEquals(0,count.get());
        request.invalidate();
        assertFalse(request.busy());
    }

    @Test void invalidContextNeverAppliesCompletedResult() {
        var request = new WalkerSurfaceRequest();
        var count = new AtomicInteger();
        request.start(CompletableFuture.completedFuture(null), Runnable::run,
                () -> false, () -> 30, (exit,error) -> count.incrementAndGet());
        assertEquals(0,count.get());
        assertFalse(request.busy());
    }
}
