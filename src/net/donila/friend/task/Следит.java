/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;

final class Следит {
    static final double БЛИЖЕ = 10.0;
    static final int ВЕРХ_ОТ = 160;
    static final int ВЕРХ_ДО = 300;
    static final int ТЫ_ВСТАЛ = 40;
    static final int НА_БЛОК = 30;
    static final int ПЕРЕВОДИТ_ЧЕРЕЗ = 10;
    static final int БЛОКОВ = 3;
    static final int БЛОКОВ_ЗА = 200;
    static final int ВСТАЁТ = 80;
    static final double ДВИЖЕШЬСЯ = 0.03;
    static final int ВИДНО_КАЖДЫЕ = 10;
    private int копилка;
    private int верх;
    private boolean надоело;
    private long былТик = -1L;
    private Vec3d тыБыл;
    private long двигалсяВ = -4611686018427387904L;
    private Vec3d блок;
    private long блокВ = -4611686018427387904L;
    private long перевёлВ = -4611686018427387904L;
    private final LongArrayList блоки = new LongArrayList();
    private boolean видно;
    private boolean blockVisible;
    private long lastCue = Long.MIN_VALUE / 2;
    private long nextCue = Long.MIN_VALUE / 2;
    private long cueUntil = Long.MIN_VALUE / 2;
    private Vec3d cuePoint;
    private boolean смотрит;
    private boolean присел;
    private boolean сел;

    Следит() {
    }

    boolean занят() {
        return this.смотрит;
    }

    boolean присел() {
        return this.присел;
    }

    boolean сел() {
        boolean был = this.сел;
        this.сел = false;
        return был;
    }

    void tick(BoryaEntity who, PlayerEntity ты, boolean можно, boolean глазаМои) {
        boolean наТебя;
        boolean рядом;
        Ears.Звук звук;
        long сейчас = who.getWorld().getTime();
        if (this.былТик >= 0L && сейчас - this.былТик > 1L) {
            this.убыло((int)Math.min(сейчас - this.былТик - 1L, Integer.MAX_VALUE));
        }
        this.былТик = сейчас;
        while ((звук = who.уши().взять(сейчас, з -> Следит.твойБлок(who, ты, з))) != null) {
            this.блокВ = сейчас;
            this.блоки.add(сейчас);
            if (сейчас - this.перевёлВ < 10L) continue;
            this.блок = звук.где();
            this.blockVisible = Sights.видноВКлетке(who,net.minecraft.util.math.BlockPos.ofFloored(блок));
            this.перевёлВ = сейчас;
        }
        while (!this.блоки.isEmpty() && сейчас - this.блоки.getLong(0) > 200L) {
            this.блоки.removeLong(0);
        }
        if (ты != null) {
            if (this.тыБыл != null && ты.getPos().squaredDistanceTo(this.тыБыл) > 9.0E-4) {
                this.двигалсяВ = сейчас;
            }
            this.тыБыл = ты.getPos();
        }
        boolean bl = рядом = ты != null && !ты.isSpectator() && (double)ты.distanceTo((Entity)who) <= 10.0;
        if (!рядом) {
            this.видно = false;
        } else if (who.age % 10 == 0) {
            this.видно = who.canSee((Entity)ты);
        }
        if(who.age%10==0 && блок!=null && сейчас-блокВ<80L)
            blockVisible=Sights.видноВКлетке(who,net.minecraft.util.math.BlockPos.ofFloored(блок));
        // Hearing a block through a wall is not the same as seeing someone build.
        boolean наБлок = blockVisible && сейчас - this.блокВ < 30L;
        boolean работаешь = рядом && this.видно && blockVisible && сейчас - this.блокВ < 80L && (this.присел || this.блоки.size() >= 3);
        boolean bl2 = наТебя = рядом && this.видно && сейчас - this.двигалсяВ < 40L;
        if (можно && !надоело && рядом && !работаешь && !наБлок && сейчас>=nextCue && who.age%5==0) {
            Ears.Звук cue=who.уши().найти(сейчас,z -> z.когда()>lastCue && сейчас-z.когда()<=12
                    && z.кто()==ты && Threat.present(who,ты) && z.где().squaredDistanceTo(who.getEyePos())<=36
                    && (z.это(GameEvent.CONTAINER_OPEN) || z.это(GameEvent.BLOCK_OPEN) || z.это(GameEvent.EAT)));
            if(cue!=null){
                lastCue=cue.когда();
                nextCue=сейчас+60+who.getRandom().nextInt(41);
                cueUntil=сейчас+14+who.getRandom().nextInt(13);
                // The sound is a direction cue, not permission to see an object behind a wall.
                var at=net.minecraft.util.math.BlockPos.ofFloored(cue.где());
                if (cue.это(GameEvent.EAT) && Sights.видно(who,ты)) cuePoint=ты.getEyePos();
                else if(Sights.видноВКлетке(who,at))cuePoint=cue.где();
                else {
                    Vec3d delta=cue.где().subtract(who.getEyePos());
                    cuePoint=who.getEyePos().add(delta.normalize().multiply(2.0));
                }
            }
        }
        boolean наДействие=рядом && cuePoint!=null && сейчас<cueUntil;
        if (!можно || this.надоело || !наБлок && !работаешь && !наТебя && !наДействие) {
            this.перестать(who, глазаМои);
            this.убыло(1);
            return;
        }
        if (this.верх == 0) {
            this.верх = 160 + who.getRandom().nextInt(141);
        }
        if (++this.копилка >= this.верх) {
            this.надоело = true;
            this.блоки.clear();
            this.перестать(who, глазаМои);
            McFriend.LOGGER.info("Боря: насмотрелся на тебя за {} с, занимаюсь своим", (this.копилка / 20));
            return;
        }
        if (!this.смотрит) {
            McFriend.LOGGER.info("Боря: слежу за тобой — {}", (наБлок ? "твой блок" : (работаешь ? "ты строишь" : (наДействие ? "услышал твоё действие" : "ты бегаешь рядом"))));
        }
        this.смотрит = true;
        if (работаешь != this.присел) {
            this.присел = работаешь;
            this.сел = работаешь;
            who.присесть(работаешь);
            McFriend.LOGGER.info("Боря: {}", (работаешь ? "присел смотреть, как ты строишь" : "встал: ты больше не строишь"));
        }
        if (наБлок) {
            who.eyes().смотреть(this.блок, false);
        } else if (наДействие && !работаешь) {
            who.eyes().смотреть(cuePoint,false);
        } else if (ты != null) {
            who.eyes().смотреть((Entity)ты);
        }
    }

    private void убыло(int сколько) {
        this.копилка = Math.max(0, this.копилка - сколько);
        if (this.копилка == 0) {
            this.надоело = false;
            this.верх = 0;
        }
    }

    private void перестать(BoryaEntity who, boolean глазаМои) {
        if (this.смотрит && глазаМои) {
            who.eyes().отпустить();
        }
        if (this.присел) {
            who.присесть(false);
        }
        this.смотрит = false;
        this.присел = false;
    }

    void кончил() {
        this.смотрит = false;
        this.присел = false;
    }

    void resetPlayer(BoryaEntity who, boolean active) {
        if (active) this.перестать(who, true);
        this.кончил();
        this.сел = false;
        this.копилка = 0;
        this.верх = 0;
        this.надоело = false;
        this.былТик = -1L;
        this.тыБыл = null;
        this.двигалсяВ = Long.MIN_VALUE / 2;
        this.блок = null;
        this.блокВ = Long.MIN_VALUE / 2;
        this.перевёлВ = Long.MIN_VALUE / 2;
        this.блоки.clear();
        this.видно = false;
        this.blockVisible = false;
        this.cuePoint=null;
        this.lastCue=this.nextCue=this.cueUntil=Long.MIN_VALUE/2;
    }

    private static boolean твойБлок(BoryaEntity who, PlayerEntity player, Ears.Звук з) {
        return player != null && з.кто() == player && Threat.present(who, player) && !player.isSpectator() && (з.это((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_PLACE) || з.это((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_DESTROY)) && з.где().distanceTo(who.getEyePos()) <= 10.0;
    }
}

