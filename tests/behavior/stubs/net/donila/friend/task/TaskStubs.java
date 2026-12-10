package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;

final class TaskRegistry {
    static List<Task> tasks = List.of();
    static List<Task> all() { return tasks; }
}

class FakeTask implements Task {
    final String id;
    int priority;
    boolean enabled = true, finished, held;
    String fail = "";
    Runnable onEnd = () -> {};
    int claims, begins, ticks, ends;

    FakeTask(String id, int priority) {
        this.id = id;
        this.priority = priority;
    }

    private void check(String phase) {
        if (fail.equals(phase)) throw new IllegalStateException(phase);
    }

    public String name() { return id; }
    public int rank() { return priority; }
    public boolean claims(BoryaEntity who) { claims++; check("claims"); return enabled; }
    public boolean done(BoryaEntity who) { check("done"); return finished; }
    public boolean держит(BoryaEntity who) { check("holds"); return held; }
    public void begin(BoryaEntity who) {
        begins++;
        if (who.scheduler.movementRequester() != this) throw new AssertionError("begin ownership");
        check("begin");
    }
    public void tick(BoryaEntity who) {
        ticks++;
        if (who.scheduler.movementRequester() != this) throw new AssertionError("tick ownership");
        check("tick");
    }
    public void end(BoryaEntity who) {
        ends++;
        onEnd.run();
        check("end");
    }
}
class Follow extends FakeTask {
    Follow() { super("follow", 10); }
    boolean стоитРядом(BoryaEntity who) { return false; }
    boolean ведётВТоннеле(BoryaEntity who) { return false; }
}
class NothingToDo extends FakeTask { NothingToDo() { super("idle", 0); } }
class HomeIdle extends FakeTask { HomeIdle() { super("home", 0); } }
class УВхода extends FakeTask { УВхода() { super("entrance", 0); } }
class Блоки extends FakeTask { Блоки() { super("blocks", 0); } }
class Foe extends FakeTask { Foe() { super("foe", 55); } }
class Fight extends FakeTask { Fight() { super("fight", 56); } }

class Поесть extends FakeTask {
    Поесть() { super("food", 11); }
    void observe(BoryaEntity who) {}
}

/** Scheduler fixture: no Minecraft inventory dependency. */
final class ChestKnowledge {}
