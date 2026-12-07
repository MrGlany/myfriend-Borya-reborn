package net.donila.friend.entity;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import net.donila.friend.move.Surface;

/** One revision-owned surface search; late results and cancelled futures cannot change a new route. */
final class WalkerSurfaceRequest {
    private long revision;
    private CompletableFuture<Surface.Exit> pending;
    private int retryAt=-1;

    long revision(){return revision;}
    boolean busy(){return pending!=null||retryAt>=0;}
    void invalidate(){
        revision++;
        var previous=pending;pending=null;retryAt=-1;
        if(previous!=null)previous.cancel(false);
    }
    void start(CompletableFuture<Surface.Exit> future,Executor executor,BooleanSupplier valid,
               java.util.function.IntSupplier retryTick,BiConsumer<Surface.Exit,Throwable> accepted) {
        long requested=revision;
        pending=future;
        future.whenCompleteAsync((exit,failure)->{
            if(requested!=revision||pending!=future)return;
            pending=null;
            if(!valid.getAsBoolean())return;
            if(failure instanceof RejectedExecutionException){retryAt=retryTick.getAsInt();return;}
            accepted.accept(exit,failure);
        },executor);
    }
    boolean retryDue(int age){return retryAt>=0&&age>=retryAt;}
    void consumeRetry(){retryAt=-1;}
}
