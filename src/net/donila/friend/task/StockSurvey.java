package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.box.Box;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** When free at home, physically inspect an unfamiliar/expired store rather than reading it remotely. */
final class StockSurvey implements Task {
    private final ДоСундука visit=new ДоСундука();
    private ServerWorld world;
    private BlockPos target;
    private long revision;
    private int next;
    private boolean finished;
    private final java.util.Map<BlockPos,Integer> retry=new java.util.HashMap<>();
    private static boolean nearHome(BoryaEntity who) { return who.дом().дом()!=null && who.запасБлоков().уСвоегоДома(who); }
    @Override public String name(){return "осматривает домашние сундуки";}
    @Override public int rank(){return 3;}
    @Override public boolean claims(BoryaEntity who){
        if(!(who.getWorld() instanceof ServerWorld w) || !nearHome(who)
                || who.isSleeping() || who.вОбмороке() || who.ordered() || who.fleeing()
                || who.выбирается() || who.age-next<0) return false;
        Task current=who.tasks().current();
        if(current!=null && !(current instanceof HomeIdle || current instanceof NothingToDo)) return false;
        if(world!=w || revision!=who.interactionRevision()){retry.clear();world=w;revision=who.interactionRevision();}
        next=who.age+40;
        retry.entrySet().removeIf(e->who.age-e.getValue()>=0);
        target=java.util.stream.Stream.concat(ДеревянныеВещи.сундукиДома(who,w).stream(),SophisticatedStock.nearHome(who,w).stream())
                .filter(p->who.squaredDistanceTo(Vec3d.ofCenter(p))<=1024 && !retry.containsKey(p)
                        && (Box.autonomousAt(who,w,p)!=null || SophisticatedStock.candidate(who,w,p)) && ChestKnowledge.remembered(who,w,p)==null)
                .findFirst().orElse(null);
        return target!=null;
    }
    @Override public void begin(BoryaEntity who){finished=target==null;if(!finished)visit.survey(who,target);}
    @Override public void tick(BoryaEntity who){
        if(done(who))return;
        var result=visit.тик(world,who,inv->{});
        if(result!=ДоСундука.Итог.ИДЁТ){
            if(retry.size()>=64)retry.clear();
            retry.put(target,who.age+(result==ДоСундука.Итог.ГОТОВО?1200:400));
            finished=true;
        }
    }
    @Override public boolean done(BoryaEntity who){
        return finished || world!=who.getWorld() || revision!=who.interactionRevision() || !nearHome(who)
                || who.isSleeping() || who.вОбмороке() || !who.isAlive() || who.ordered() || who.fleeing() || who.выбирается();
    }
    @Override public void end(BoryaEntity who){visit.стоп(who);visit.закрыть(world);target=null;next=who.age+100;}
}
