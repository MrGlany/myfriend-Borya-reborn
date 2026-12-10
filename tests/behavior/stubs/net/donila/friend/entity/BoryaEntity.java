package net.donila.friend.entity;

import net.donila.friend.task.Task;
import net.donila.friend.task.Tasks;

/** Only the scheduler-facing entity API; not a simulation of Minecraft. */
public final class BoryaEntity {
    public Tasks scheduler;
    public boolean ordered, fleeing, escaping, failBubble, failMovement;
    public int bubbles, releases, movements;
    public boolean allowsTask(Task task) { return true; }
    public boolean ordered() { return ordered; }
    public boolean fleeing() { return fleeing; }
    public boolean выбирается() { return escaping; }
    public void освободился() { releases++; }
    public Bubble bubble() { return new Bubble(); }

    public void finishMovement(Task task) {
        if (scheduler.ending() != task || scheduler.movementRequester() != task)
            throw new AssertionError("cleanup lost movement ownership");
        movements++;
        if (failMovement) throw new IllegalStateException("movement cleanup");
    }

    public final class Bubble {
        public void оборвать(Task task) {
            bubbles++;
            if (failBubble) throw new IllegalStateException("bubble cleanup");
        }
    }
    public void clearOffhand(Task task) {}
    public Eyes eyes() { return new Eyes(); }
    public final class Eyes { public void clearWork(Task task) {} }
}
