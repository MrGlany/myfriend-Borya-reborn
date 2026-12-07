/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Sights;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.math.Vec3d;

public final class Watched {
    public static final double ДАЛЬ = 16.0;
    static final double ГОЛОВА_ШИРЕ = 0.6;
    public static final int ПОТОЛОК = 140;
    public static final int ПОСЛЕ_РЕЧИ = 40;
    private int копилка;
    private int молчит = 40;
    private boolean смотрит;
    private boolean началось;
    private PlayerEntity кто;

    public void tick(BoryaEntity who) {
        PlayerEntity игрок = Threat.companionPlayer(who, ДАЛЬ);
        if (this.кто != игрок) this.копилка = 0;
        int было = this.копилка;
        this.молчит = who.bubble().говорит() ? 0 : Math.min(40, this.молчит + 1);
        this.кто = игрок;
        this.смотрит = Watched.смотритНа(игрок, who);
        boolean копить = this.смотрит && this.молчит >= 40;
        this.копилка = копить ? Math.min(140, this.копилка + 1) : Math.max(0, this.копилка - 1);
        this.началось = было == 0 && this.копилка > 0;
    }

    public boolean смотрит() {
        return this.смотрит;
    }

    public int копилка() {
        return this.копилка;
    }

    public boolean началось() {
        return this.началось;
    }

    public PlayerEntity кто() {
        return this.кто;
    }

    static boolean смотритНа(PlayerEntity игрок, BoryaEntity who) {
        if (!Threat.present(who, игрок) || игрок.isSpectator()) {
            return false;
        }
        Vec3d туда = who.getEyePos().subtract(игрок.getEyePos());
        double даль = туда.length();
        if (даль < 0.5 || даль > 16.0) {
            return false;
        }
        double косинус = игрок.getRotationVec(1.0f).dotProduct(туда.multiply(1.0 / даль));
        double угол = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, косинус))));
        if (угол > Math.toDegrees(Math.atan2(0.6, даль))) {
            return false;
        }
        return Sights.видно((Entity)игрок, (Entity)who);
    }
}

