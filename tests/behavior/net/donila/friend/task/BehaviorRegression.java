package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;

public final class BehaviorRegression {
    private static int scenarios;

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    private static BoryaEntity setup(Task... tasks) {
        TaskRegistry.tasks = List.of(tasks);
        BoryaEntity who = new BoryaEntity();
        who.scheduler = Tasks.forBorya();
        return who;
    }

    private static void tick(BoryaEntity who) { who.scheduler.tick(who); }

    private static void claimsFaultDoesNotCancelCurrent() {
        FakeTask high = new FakeTask("high", 50);
        high.enabled = false;
        FakeTask low = new FakeTask("low", 1);
        BoryaEntity who = setup(high, low);
        tick(who);
        high.fail = "claims";
        tick(who);
        check(who.scheduler.current() == low && low.ticks == 2 && low.ends == 0,
                "failed predicate cancelled unrelated task");
        int attempts = high.claims;
        tick(who);
        check(high.claims == attempts && low.ticks == 3, "retry was not isolated");
        scenarios++;
    }

    private static void activeFault(String phase) {
        FakeTask bad = new FakeTask("bad", 10);
        FakeTask safe = new FakeTask("emergency", 100);
        safe.enabled = false;
        BoryaEntity who = setup(bad, safe);
        if (phase.equals("begin") || phase.equals("tick")) bad.fail = phase;
        tick(who);
        if (phase.equals("done")) {
            bad.fail = phase;
            tick(who);
        }
        check(who.scheduler.current() == null && bad.ends == 1 && who.movements == 1,
                "failed active task did not clean up: " + phase);
        safe.enabled = true;
        tick(who);
        check(who.scheduler.current() == safe && safe.ticks == 1,
                "emergency was delayed by failed task: " + phase);
        scenarios++;
    }

    private static void cleanupFaults() {
        FakeTask bad = new FakeTask("bad", 1);
        FakeTask safe = new FakeTask("safe", 100);
        safe.enabled = false;
        BoryaEntity who = setup(bad, safe);
        tick(who);
        bad.fail = "end";
        who.failBubble = true;
        who.failMovement = true;
        bad.onEnd = () -> who.scheduler.прервать(who, "nested");
        safe.enabled = true;
        tick(who);
        check(bad.ends == 1 && who.bubbles == 1 && who.movements == 1,
                "cleanup callbacks not independently attempted");
        check(who.scheduler.current() == safe && who.scheduler.ending() == null
                && who.scheduler.movementRequester() == null, "cleanup poisoned scheduler context");
        scenarios++;
    }

    private static void equalRankRotation() {
        FakeTask first = new FakeTask("first", 10);
        FakeTask second = new FakeTask("second", 10);
        FakeTask third = new FakeTask("third", 10);
        FakeTask lower = new FakeTask("lower", 1);
        BoryaEntity who = setup(first, second, third, lower);
        tick(who);
        check(who.scheduler.current() == first, "initial authored priority changed");
        tick(who);
        check(first.ticks == 2 && second.begins == 0, "equal rank preempted live task");
        first.finished = true;
        tick(who);
        check(who.scheduler.current() == second, "second peer starved");
        second.finished = true;
        tick(who);
        check(who.scheduler.current() == third, "third peer starved");
        third.finished = true;
        tick(who);
        check(who.scheduler.current() == first && lower.begins == 0, "strict priority lost");
        scenarios++;
    }

    private static void protectedTaskAndEmergency() {
        FakeTask held = new FakeTask("held", 10);
        FakeTask ordinary = new FakeTask("ordinary", 59);
        FakeTask emergency = new FakeTask("emergency", 60);
        ordinary.enabled = emergency.enabled = false;
        held.held = true;
        BoryaEntity who = setup(held, ordinary, emergency);
        tick(who);
        ordinary.enabled = true;
        tick(who);
        check(who.scheduler.current() == held && held.ends == 0, "held action interrupted");
        check(ordinary.claims == 1, "protected task allowed competing predicate side effects");
        emergency.enabled = true;
        tick(who);
        check(who.scheduler.current() == emergency && held.ends == 1, "emergency blocked");
        scenarios++;
    }

    private static void externalControl(String mode) {
        FakeTask action = new FakeTask("action", 10);
        BoryaEntity who = setup(action);
        tick(who);
        switch (mode) {
            case "order" -> who.ordered = true;
            case "heat" -> who.fleeing = true;
            case "escape" -> who.escaping = true;
            default -> throw new AssertionError(mode);
        }
        tick(who);
        tick(who);
        check(who.scheduler.current() == null && action.ends == 1 && action.ticks == 1,
                "external control not respected: " + mode);
        who.ordered = who.fleeing = who.escaping = false;
        tick(who);
        check(action.begins == 2, "autonomy did not resume: " + mode);
        scenarios++;
    }

    private static void originalFoeFightTransition() {
        Foe foe = new Foe();
        Fight fight = new Fight();
        fight.enabled = false;
        BoryaEntity who = setup(foe, fight);
        tick(who);
        fight.enabled = true;
        tick(who);
        check(who.scheduler.current() == fight && foe.ends == 1 && who.bubbles == 0,
                "original Foe -> Fight dialogue handoff changed");
        scenarios++;
    }

    private static void retryDeadlineAndInstanceIsolation() {
        TaskBackoff<Object> one = new TaskBackoff<>();
        TaskBackoff<Object> two = new TaskBackoff<>();
        Object task = new Object();
        one.failed(task, 40);
        check(two.available(task), "retry state shared by companions");
        for (int i = 0; i < 39; i++) {
            one.advance();
            check(!one.available(task), "retry early");
        }
        one.advance();
        check(one.available(task), "retry expired too late");
        scenarios++;
    }

    private static void dynamicRankChanges() {
        FakeTask sleep = new FakeTask("sleep", 3);
        FakeTask follow = new FakeTask("follow", 10);
        FakeTask threat = new FakeTask("threat", 55);
        sleep.enabled = threat.enabled = false;
        BoryaEntity who = setup(follow, sleep, threat);
        tick(who);
        sleep.enabled = true;
        sleep.priority = 15;
        tick(who);
        check(who.scheduler.current() == sleep, "dynamic rank did not preempt");
        sleep.priority = 50;
        tick(who);
        check(who.scheduler.current() == sleep && follow.begins == 1, "sleep priority lost");
        threat.enabled = true;
        tick(who);
        check(who.scheduler.current() == threat, "urgent reaction blocked");
        scenarios++;
    }

    private static void contextualPriority() {
        boolean[] exhausted = {false};
        FakeTask work = new FakeTask("work", 12);
        FakeTask sleep = new FakeTask("sleep", 3) {
            @Override public int rank(BoryaEntity who) {
                return exhausted[0] ? 15 : rank();
            }
        };
        BoryaEntity who = setup(work, sleep);
        tick(who);
        check(who.scheduler.current() == work, "ordinary sleep interrupted work");
        exhausted[0] = true;
        tick(who);
        check(who.scheduler.current() == sleep && work.ends == 1, "exhausted sleep starved");
        scenarios++;
    }

    private static void independentBackgroundStages() {
        BehaviorTicks one = new BehaviorTicks();
        BehaviorTicks two = new BehaviorTicks();
        int[] calls = {0, 0, 0};
        one.advance();
        one.run(BehaviorTicks.Stage.EQUIPMENT, () -> { calls[0]++; throw new IllegalStateException(); });
        one.run(BehaviorTicks.Stage.HUNGER, () -> calls[1]++);
        one.run(BehaviorTicks.Stage.EQUIPMENT, () -> calls[0]++);
        two.run(BehaviorTicks.Stage.EQUIPMENT, () -> calls[2]++);
        check(calls[0] == 1 && calls[1] == 1 && calls[2] == 1, "background fault leaked");
        for (int i = 0; i < 20; i++) one.advance();
        one.run(BehaviorTicks.Stage.EQUIPMENT, () -> calls[0]++);
        check(calls[0] == 2, "background stage never retried");
        scenarios++;
    }

    public static void main(String[] args) {
        dynamicRankChanges();
        contextualPriority();
        independentBackgroundStages();
        claimsFaultDoesNotCancelCurrent();
        activeFault("begin");
        activeFault("tick");
        activeFault("done");
        cleanupFaults();
        equalRankRotation();
        protectedTaskAndEmergency();
        externalControl("order");
        externalControl("heat");
        externalControl("escape");
        originalFoeFightTransition();
        retryDeadlineAndInstanceIsolation();
        System.out.println("Behavior scheduler: " + scenarios + " scenarios passed");
    }
}
