/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import net.minecraft.entity.ai.control.JumpControl;
import net.minecraft.entity.mob.MobEntity;

public final class Hop
extends JumpControl {
    private final MobEntity actor;

    public Hop(MobEntity mob) {
        super(mob);
        this.actor=mob;
    }

    private boolean blocked(){
        return actor instanceof BoryaEntity && net.donila.friend.move.FarmFooting.onBed(actor);
    }

    @Override public void setActive(){
        if(!blocked())super.setActive();
        else release();
    }

    @Override public void tick(){
        if(blocked())release();
        super.tick();
    }

    public boolean pressed() {
        return this.active;
    }

    public void release() {
        this.active = false;
    }

    public static boolean needless(MobEntity mob, double wantedY) {
        return mob.isClimbing() && wantedY - mob.getY() <= (double)mob.getStepHeight();
    }
}

