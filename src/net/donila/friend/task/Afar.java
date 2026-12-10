/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Task;
import net.donila.friend.task.Threat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

public final class Afar
implements Task {
    static final int RANK = 1;
    static final double ДАЛЬ = 32.0;
    static final int ПРОВЕРЯТЬ = 4;
    static final int ВСЛЕД = 20;
    private Entity кто;
    private long revision;
    private int unseen;
    private boolean сказал;
    private int вслед;
    private boolean кончилось = true;

    @Override
    public String name() {
        return "издали";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        return this.кто == null ? "" : "смотрит на " + this.кто.getType().getName().getString();
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.age % 4 != 0) {
            return false;
        }
        if (who.неДоРазговоров()) {
            return false;
        }
        if (who.вода().занят(who)) {
            return false;
        }
        if (who.погода().вСухомУДождя()) {
            return false;
        }
        Task сейчас = who.tasks().current();
        if (сейчас != null && !(сейчас instanceof NothingToDo)) {
            return false;
        }
        return Afar.кого(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кто = Afar.кого(who);
        this.revision=who.interactionRevision();
        this.unseen=0;
        this.сказал = false;
        this.вслед = 20;
        boolean bl = this.кончилось = this.кто == null;
        if (this.кончилось) {
            return;
        }
        Identifier вид = Lines.имя(this.кто);
        long сейчас = who.getWorld().getTime();
        Lines.Фраза фраза = Lines.про(this.кто, who.met(), who.getRandom());
        if (фраза.пусто()) {
            this.кончилось = true;
            return;
        }
        who.said().сказал(вид, сейчас);
        who.met().встретил(вид);
        who.bubble().сказать(фраза, this);
        who.eyes().смотреть(this.кто);
        who.eyes().выходка(фраза.взглядНачала(), фраза.прогон(0));
        this.сказал = true;
        McFriend.LOGGER.info("Боря: заметил издалека {} — «{}»", вид, фраза.текст());
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончилось) {
            return;
        }
        if (this.кто == null || !this.кто.isAlive() || this.кто.isRemoved() || this.кто.getWorld() != who.getWorld()) {
            this.кончилось = true;
            return;
        }
        if (!Sights.видно(who,кто)) {
            Gaze.отпустить(who,кто);
            if(++unseen>=20)кончилось=true;
            return;
        }
        unseen=0;
        who.eyes().смотреть(this.кто);
        if (who.bubble().говорит()) {
            return;
        }
        if (--this.вслед <= 0) {
            this.кончилось = true;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        Gaze.отпустить(who,кто);
        this.кто = null;
        this.кончилось = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончилось || revision!=who.interactionRevision() || !Threat.present(who,кто);
    }

    static Entity кого(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        List<MobEntity> рядом = who.getWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(32.0), кто -> кто.isAlive() && Lines.издалека((Entity)кто) && !Threat.угроза((Entity)кто) && (double)кто.distanceTo((Entity)who) <= Lines.издалекаДаль((Entity)кто) && who.said().можно(Lines.имя((Entity)кто), сейчас));
        MobEntity ближний = null;
        double ближе = 1024.0;
        for (MobEntity кто2 : рядом) {
            double даль = кто2.squaredDistanceTo((Entity)who);
            if (!(даль <= ближе) || !Sights.видит(who,кто2)) continue;
            ближе = даль;
            ближний = кто2;
        }
        return ближний;
    }
}

