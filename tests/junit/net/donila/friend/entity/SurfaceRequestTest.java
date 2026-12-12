package net.donila.friend.entity;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SurfaceRequestTest {
    @Test void cancelledOrLateResultCannotAffectNewRequest() {
        var cancelled=new ArrayList<Object>();
        var request=new WalkerSurfaceRequest<Object>(cancelled::add);
        Object old=new Object(), next=new Object();
        request.search(0);request.start(old);
        long revision=request.revision();
        request.invalidate();request.search(1);request.start(next);
        assertEquals(revision+1,request.revision());
        assertEquals(java.util.List.of(old),cancelled);
        assertFalse(request.accept(old));
        assertSame(next,request.pending());
        assertTrue(request.accept(next));
        assertNull(request.pending());
    }

    @Test void rejectedWorkerRetriesAndInvalidationClearsRetry() {
        var request=new WalkerSurfaceRequest<Object>(job->{});
        request.search(30);
        assertTrue(request.busy());
        assertFalse(request.retryDue(29));
        assertTrue(request.retryDue(30));
        request.invalidate();
        assertFalse(request.busy());
        assertFalse(request.retryDue(30));
    }

    @Test void rejectedSurfaceExitCannotBeAcceptedAgainAndPreservesRequest() {
        var request=new WalkerSurfaceRequest<Object>(job->{});
        var first=new net.minecraft.util.math.BlockPos(1,64,1);
        var second=first.east(4);
        request.search(0);long revision=request.revision();
        request.verifyExit(5,first);
        assertEquals(first,request.exitCandidate());
        assertTrue(request.rejectExit(6));
        assertEquals(WalkerSurfaceRequest.Phase.SEARCH,request.phase());
        assertTrue(request.excludedExit(first));
        assertFalse(request.retryDue(25));
        assertTrue(request.retryDue(26));
        assertEquals(revision,request.revision());
        request.verifyExit(40,second);request.confirmExit();
        assertNull(request.exitCandidate());
        assertEquals(WalkerSurfaceRequest.Phase.SURFACE,request.phase());
        assertTrue(request.excludedExit(first));
        request.invalidate();
        assertFalse(request.excludedExit(first));
    }

    @Test void invalidContextNeverAppliesCompletedResult() {
        var cancelled=new ArrayList<Object>();
        var request=new WalkerSurfaceRequest<Object>(cancelled::add);
        Object old=new Object();
        request.search(0);request.start(old);
        request.invalidate();
        assertFalse(request.accept(old));
        assertEquals(java.util.List.of(old),cancelled);
        assertFalse(request.active());
    }
}
