package net.donila.friend.entity;

import net.donila.friend.move.MovementOwnership;
import net.donila.friend.task.Task;

/** Ownership of the current companion route, separate from physical path execution. */
final class CompanionRouteOwnership {
    private Task task;
    private boolean ordered,exact;
    private int trip;

    boolean ordered(){return ordered;}
    int trip(){return trip;}
    boolean mayRequest(Task requester,Task current,boolean explicit,boolean hasGoal){
        return MovementOwnership.mayRequest(requester,task,current,explicit,ordered,hasGoal);
    }
    boolean same(Task requester,boolean exact){return !ordered&&task==requester&&this.exact==exact;}
    void accept(Task requester,boolean explicit,boolean exact){
        task=requester;ordered=explicit;this.exact=exact;trip++;
    }
    boolean mayRetarget(Task requester,boolean emergency){return MovementOwnership.mayRetarget(requester,task,ordered||emergency);}
    void exact(boolean value){exact=value;}
    boolean ownedBy(Task requester){return requester!=null&&task==requester&&!ordered;}
    boolean mayChange(Task ending,boolean emergency,boolean hasGoal){
        return MovementOwnership.mayChange(ending,task,ordered||emergency,hasGoal);
    }
    void stop(){task=null;ordered=false;exact=false;trip++;}
    void fled(){task=null;trip++;}
}
