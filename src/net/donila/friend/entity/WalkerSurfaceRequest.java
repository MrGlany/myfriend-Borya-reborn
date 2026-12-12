package net.donila.friend.entity;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.util.math.BlockPos;

/** Per-route surface state, owned by Walker, never by a behavioral task.
 * All mutations occur on the server thread. Worker results are polled by identity. */
final class WalkerSurfaceRequest<T> {
    enum Phase { NONE, SEARCH, WALK, DIG, SURFACE }
    private final Consumer<T> cancel;
    private long revision;
    private Phase phase=Phase.NONE;
    private T pending;
    private int retryAt=-1;
    private BlockPos waypoint, exitCandidate;
    private boolean partial;
    private int naturalFailures, digFailures, ascents;
    private final Set<BlockPos> excluded=new LinkedHashSet<>(), blocked=new LinkedHashSet<>(), progress=new LinkedHashSet<>();
    private int progressAt;

    WalkerSurfaceRequest(Consumer<T> cancel) { this.cancel=cancel; }
    long revision(){return revision;}
    Phase phase(){return phase;}
    boolean active(){return phase!=Phase.NONE;}
    boolean busy(){return phase==Phase.SEARCH || phase==Phase.DIG && waypoint==null;}
    T pending(){return pending;}
    BlockPos waypoint(){return waypoint;}
    BlockPos exitCandidate(){return exitCandidate;}
    boolean excludedExit(BlockPos pos){return excluded.contains(pos);}
    boolean partial(){return partial;}
    Set<BlockPos> excluded(){return Set.copyOf(excluded);}
    Set<BlockPos> blocked(){return Set.copyOf(blocked);}
    boolean retryDue(int age){return busy() && pending==null && age>=retryAt;}
    void cancelPending(){T old=pending;pending=null;if(old!=null)cancel.accept(old);}
    void invalidate(){
        revision++;cancelPending();phase=Phase.NONE;retryAt=-1;waypoint=null;exitCandidate=null;partial=false;
        naturalFailures=digFailures=ascents=0;excluded.clear();blocked.clear();progress.clear();
    }
    void retarget(){revision++;}
    void search(int age){cancelPending();phase=Phase.SEARCH;retryAt=age;waypoint=null;exitCandidate=null;partial=false;}
    void start(T request){cancelPending();pending=request;retryAt=-1;phase=Phase.SEARCH;}
    boolean accept(T request){if(request==null || pending!=request)return false;pending=null;return true;}
    void walk(BlockPos target,boolean ascent,int age,BlockPos origin){
        phase=Phase.WALK;waypoint=target;partial=ascent;resetProgress(age,origin);
    }
    void dig(int age){cancelPending();phase=Phase.DIG;waypoint=null;exitCandidate=null;partial=false;retryAt=age;}
    void digTo(BlockPos target,int age,BlockPos origin){phase=Phase.DIG;waypoint=target;resetProgress(age,origin);}
    void surface(int age,BlockPos origin){cancelPending();phase=Phase.SURFACE;waypoint=null;exitCandidate=null;partial=false;resetProgress(age,origin);}
    void verifyExit(int age,BlockPos origin){surface(age,origin);exitCandidate=origin.toImmutable();}
    void confirmExit(){exitCandidate=null;}
    boolean rejectExit(int age){
        if(exitCandidate==null)return false;
        remember(excluded,exitCandidate);
        if(++naturalFailures>=4)dig(age+20);else search(age+20);
        return true;
    }
    void ascentReached(int age){if(++ascents>=2)dig(age);else search(age);}
    boolean failed(BlockPos next,int age){
        if(waypoint!=null)remember(excluded,waypoint);
        if(phase==Phase.WALK){
            if(next!=null)remember(blocked,next);
            if(++naturalFailures>=4)dig(age+20);else search(age+20);
            return true;
        }
        if(phase==Phase.DIG && ++digFailures<4){dig(age+20);return true;}
        return false;
    }
    private static void remember(Set<BlockPos> set,BlockPos pos){
        set.add(pos.toImmutable());if(set.size()>32)set.remove(set.iterator().next());
    }
    private void resetProgress(int age,BlockPos origin){progress.clear();progress.add(origin.toImmutable());progressAt=age;}
    void progress(BlockPos pos,int age){
        if(progress.add(pos.toImmutable()))progressAt=age;
        // Bound memory even on a long surface route; do not reset on a tiny repeated loop.
        if(progress.size()>4096)progress.remove(progress.iterator().next());
    }
    void pauseProgress(int age){progressAt=age;}
    boolean stalled(int age){return age-progressAt>=240;}
}
