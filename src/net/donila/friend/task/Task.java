/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

public interface Task {
    public String name();

    public int rank();

    /** Context-dependent scheduling priority; the authored rank remains available. */
    default int rank(BoryaEntity who) { return rank(); }

    public boolean claims(BoryaEntity var1);

    public void begin(BoryaEntity var1);

    public void tick(BoryaEntity var1);

    public void end(BoryaEntity var1);

    public boolean done(BoryaEntity var1);

    default public String doing() {
        return "";
    }

    default public String откуда() {
        return null;
    }

    default public boolean держит(BoryaEntity who) {
        return false;
    }
}

