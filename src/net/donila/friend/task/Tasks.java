package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

public final class Tasks {
    private static final int RETRY_TICKS = 40;
    private static final int URGENT_RETRY_TICKS = 10;
    private static final int UNINTERRUPTIBLE_RANK = 60;
    private final TaskBackoff<Task> backoff = new TaskBackoff<>();
    private final ChestKnowledge chestKnowledge = new ChestKnowledge();
    ChestKnowledge chestKnowledge() { return chestKnowledge; }
    public void invalidateStock(net.minecraft.util.math.BlockPos pos){chestKnowledge.invalidate(pos);}
    private final List<Task> all;
    private Task current;
    private Task ending;
    private Task executing;
    private Task вытесняет;

    private Tasks(List<Task> tasks) {
        this.all = new ArrayList<Task>(tasks);
        this.all.sort(Comparator.comparingInt((Task task) -> task.rank()).reversed());
    }

    public static Tasks forBorya() {
        return new Tasks(TaskRegistry.all());
    }

    public boolean безДела() {
        return this.current == null || this.current instanceof Follow || this.current instanceof NothingToDo || this.current instanceof HomeIdle || this.current instanceof УВхода || this.current instanceof Блоки;
    }

    public boolean стоитЗаТобой(BoryaEntity who) {
        Follow за;
        Task task = this.current;
        return task instanceof Follow && (за = (Follow)task).стоитРядом(who);
    }

    public boolean ведётВТоннеле(BoryaEntity who) {
        Follow за;
        Task task = this.current;
        return task instanceof Follow && (за = (Follow)task).ведётВТоннеле(who);
    }

    public boolean заТобой() {
        return this.current instanceof Follow;
    }

    public <T extends Task> T find(Class<T> type) {
        for (Task task : all) if (type.isInstance(task)) return type.cast(task);
        throw new IllegalArgumentException("Unregistered behavior: " + type.getName());
    }

    public Task current() {
        return this.current;
    }

    public Task ending() { return ending; }
    public Task movementRequester() { return ending != null ? ending : executing; }

    private void execute(Task task, Runnable action) {
        Task previous = executing;
        executing = task;
        try { action.run(); }
        finally { executing = previous; }
    }

    private void finish(BoryaEntity who, Task task) {
        Task previous = ending;
        ending = task;
        try { task.end(who); }
        finally {
            try {
                who.clearOffhand(task);
                who.eyes().clearWork(task);
            } finally {
                try { who.finishMovement(task); }
                finally { ending = previous; }
            }
        }
    }

    public Task вытесняет() {
        return this.вытесняет;
    }

    public String откуда() {
        if (this.current == null) {
            return null;
        }
        String где = this.current.откуда();
        return где != null ? где : this.current.getClass().getSimpleName() + ".claims";
    }

    public String now() {
        if (this.current == null) {
            return "—";
        }
        String doing = this.current.doing();
        return doing.isEmpty() ? this.current.name() : this.current.name() + " · " + doing;
    }

    public void observeNeeds(BoryaEntity who) {
        find(Поесть.class).observe(who);
    }

    public void tick(BoryaEntity who) {
        backoff.advance();
        if (who.ordered()) {
            drop(who, "приказ человека", true);
            return;
        }
        if (who.fleeing()) {
            drop(who, "жар — отходит", true);
            return;
        }
        if (who.выбирается()) {
            drop(who, "застрял — выбирается", true);
            return;
        }

        Task ended = checkCompletion(who);
        // Sleep and other state-dependent priorities must be evaluated live.
        TaskOrder.refresh(all, task -> task.rank(who));
        select(who, ended);
        Task running = current;
        if (running != null) {
            try {
                execute(running, () -> running.tick(who));
            } catch (RuntimeException fault) {
                failed(who, running, "tick", fault);
            }
        }
    }

    private Task checkCompletion(BoryaEntity who) {
        Task running = current;
        if (running == null) return null;
        final boolean done;
        try {
            done = running.done(who);
        } catch (RuntimeException fault) {
            failed(who, running, "done", fault);
            return running;
        }
        if (!done || current != running) return null;
        drop(who, "кончилось само", false);
        TaskOrder.completed(all, running, task -> task.rank(who));
        try {
            who.освободился();
        } catch (RuntimeException fault) {
            failed(who, running, "release", fault);
        }
        return running;
    }

    private void select(BoryaEntity who, Task ended) {
        for (Task candidate : all) {
            if (!who.allowsTask(candidate)) continue;
            if (who.ordered() || who.fleeing() || who.выбирается()) return;
            Task running = current;
            if (running != null && candidate.rank(who) <= running.rank(who)) continue;
            if (candidate == ended || !backoff.available(candidate)) continue;
            // A protected task cannot be interrupted by ordinary work.
            // Check before claims: several original predicates also prepare actions.
            if (running != null && candidate.rank(who) < UNINTERRUPTIBLE_RANK) {
                try {
                    if (running.держит(who)) return;
                } catch (RuntimeException fault) {
                    failed(who, running, "holds", fault);
                    return;
                }
            }
            try {
                if (!candidate.claims(who)) continue;
            } catch (RuntimeException fault) {
                // A failed predicate has not started: do not end it or drop an unrelated task.
                failed(who, candidate, "claims", fault);
                continue;
            }
            if (current != running) return;

            вытесняет = candidate;
            try {
                drop(who, "важнее «" + candidate.name() + "»", true);
            } finally {
                вытесняет = null;
            }
            if (current != null || who.ordered() || who.fleeing() || who.выбирается()) return;
            current = candidate;
            McFriend.LOGGER.info("Боря: взялся за «{}»", candidate.name());
            try {
                execute(candidate, () -> candidate.begin(who));
            } catch (RuntimeException fault) {
                failed(who, candidate, "begin", fault);
            }
            return;
        }
    }

    public void прервать(BoryaEntity who, String why) {
        drop(who, why, true);
    }

    private void drop(BoryaEntity who, String why, boolean interrupted) {
        Task was = current;
        if (was == null) return;
        // Detach before callbacks: a reentrant interrupt cannot end the same task twice.
        current = null;
        McFriend.LOGGER.info("Боря: бросил «{}» — {}", was.name(), why);
        try {
            if (interrupted && !(was instanceof Foe && вытесняет instanceof Fight)) {
                who.bubble().оборвать(was);
            }
        } catch (RuntimeException fault) {
            recordFailure(was, "bubble cleanup", fault);
        } finally {
            try {
                finish(who, was);
            } catch (RuntimeException fault) {
                recordFailure(was, "end", fault);
            }
        }
    }

    private void failed(BoryaEntity who, Task task, String phase, RuntimeException fault) {
        recordFailure(task, phase, fault);
        if (current == task) drop(who, "сбой " + phase, true);
    }

    private void recordFailure(Task task, String phase, RuntimeException fault) {
        int delay = task.rank() >= 50 ? URGENT_RETRY_TICKS : RETRY_TICKS;
        backoff.failed(task, delay);
        McFriend.LOGGER.error("Боря: сбой задачи {} ({}), повтор через {} тиков",
                task.getClass().getSimpleName(), phase, delay, fault);
    }
}
