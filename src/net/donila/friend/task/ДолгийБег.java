/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Follow;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Task;
import net.donila.friend.task.Teleport;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class ДолгийБег {
    static final long ПЕРВАЯ = 2400L;
    static final long СНОВА = 3600L;
    static final long СТОЯЛИ = 3600L;
    static final double НЕ_НА_МЕСТЕ = 30.0;
    static final int НАЗАД = 10;
    static final double У_ДОМА = 16.0;
    static final double СЛЫШНО = 10.0;
    static final int РАЗ_В = 20;
    static final long ЖДЁТ_РАЗ_В = 200L;
    private long бег;
    private long стоим;
    private boolean второй;
    private int сказано;
    private final ArrayDeque<Vec3d> тыБыл = new ArrayDeque<>();
    private UUID чей;
    private ServerWorld sampleWorld;
    private long записан = -4611686018427387904L;
    private String ждёт = "";
    private long ждётВ = -4611686018427387904L;

    public long бег() {
        return this.бег;
    }

    public long стоим() {
        return this.стоим;
    }

    public boolean второй() {
        return this.второй;
    }

    public int сказано() {
        return this.сказано;
    }

    public void поставить(long бег, long стоим, boolean второй) {
        this.бег = Math.max(0, Math.min(СНОВА, бег));
        this.стоим = Math.max(0, Math.min(СТОЯЛИ, стоим));
        this.второй = второй;
    }

    public void tick(BoryaEntity who) {
        World world;
        if (who.age % 20 != 0 || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        PlayerEntity ты = FollowMovement.target(who);
        if (ты == null) {
            this.тыБыл.clear();
            return;
        }
        this.записать(мир, ты);
        if (ты.isSleeping()) {
            this.сначала("ты лёг");
            return;
        }
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && Math.hypot(ты.getX() - дом.x(), ты.getZ() - дом.z()) <= 16.0) {
            this.сначала("ты у дома");
            return;
        }
        if (ДолгийБег.вместе(who, ты) && this.бежишь(мир, ты)) {
            this.бег = Math.min(СНОВА, this.бег + 20L);
            this.стоим = 0L;
        } else {
            this.стоим = Math.min(СТОЯЛИ, this.стоим + 20L);
            if (this.стоим >= 3600L) {
                this.сначала("3 минуты не бежали");
                return;
            }
        }
        if (this.бег >= (this.второй ? 3600L : 2400L)) {
            this.сказать(who, мир, ты);
        }
    }

    private void записать(ServerWorld мир, PlayerEntity ты) {
        long сейчас = мир.getTime();
        if (чей != null && !ты.getUuid().equals(чей)) сначала("сменился спутник");
        if (!ты.getUuid().equals(this.чей) || sampleWorld != мир || сейчас < записан || сейчас - записан > 25L) {
            this.тыБыл.clear();
        }
        sampleWorld = мир;
        this.чей = ты.getUuid();
        this.записан = сейчас;
        this.тыБыл.addLast(ты.getPos());
        while (this.тыБыл.size() > 11) {
            this.тыБыл.removeFirst();
        }
    }

    static boolean вместе(BoryaEntity who, PlayerEntity ты) {
        Task дело = who.tasks().current();
        return (double)who.distanceTo((Entity)ты) <= 60.0 && (дело == null || дело instanceof Follow || дело instanceof NothingToDo) && !who.ordered() && !who.fleeing() && !who.выбирается() && !who.isSleeping() && !who.вОбмороке() && !who.уДома() && !who.шахта().нельзяЗаТобой() && !who.погода().вУкрытии() && who.былРядом();
    }

    private boolean бежишь(ServerWorld мир, PlayerEntity ты) {
        if (!ты.isSprinting() || ты.isTouchingWater() || ты.hasVehicle() || ты.isFallFlying() || ты.getAbilities().flying || this.тыБыл.size() <= 10 || Where.подЗемлёй(мир, ты.getBlockPos())) {
            return false;
        }
        Vec3d тогда = this.тыБыл.peekFirst();
        Vec3d сейчас = this.тыБыл.peekLast();
        return Math.hypot(сейчас.x - тогда.x, сейчас.z - тогда.z) > 30.0;
    }

    private void сказать(BoryaEntity who, ServerWorld мир, PlayerEntity ты) {
        long сейчас = мир.getTime();
        if (!ДолгийБег.вместе(who, ты)) {
            this.ждать(сейчас, "Боря занят своим или не рядом");
            return;
        }
        if (who.bubble().говорит()) {
            this.ждать(сейчас, "Боря говорит другое");
            return;
        }
        if (who.злитсяМолчит(null) || who.молчитБезТебя() || !who.said().можно(Lines.ДОЛГИЙ_БЕГ, сейчас)) {
            this.ждать(сейчас, "Боря сейчас молчит");
            return;
        }
        double было = who.distanceTo((Entity)ты);
        if (было > 10.0 && !Teleport.заСпину(who, ты, 10.0)) {
            this.ждать(сейчас, "до тебя дальше 10 блоков, а за спину не перенести: ты смотришь на него или места нет");
            return;
        }
        long секунд = this.бег / 20L;
        if (!Remark.сказать(who, Lines.ДОЛГИЙ_БЕГ, null)) {
            this.ждать(сейчас, "фраза не сказалась");
            return;
        }
        McFriend.LOGGER.info("Боря: долгий бег — {} с бега в счёт, спрашиваю, куда мы так долго бежим{}; до тебя {} бл (было {})", new Object[]{секунд, this.второй ? " (снова)" : "", String.format(Locale.ROOT, "%.1f", Float.valueOf(who.distanceTo((Entity)ты))), String.format(Locale.ROOT, "%.1f", было)});
        this.бег = 0L;
        this.стоим = 0L;
        this.второй = true;
        ++this.сказано;
        this.ждёт = "";
    }

    private void ждать(long сейчас, String почему) {
        if (почему.equals(this.ждёт) && сейчас - this.ждётВ < 200L) {
            return;
        }
        this.ждёт = почему;
        this.ждётВ = сейчас;
        McFriend.LOGGER.info("Боря: долгий бег — пора спросить, куда бежим, но ждёт: {}", почему);
    }

    private void сначала(String почему) {
        if (this.бег > 0L || this.второй) {
            McFriend.LOGGER.info("Боря: долгий бег — счёт с нуля: {} (было {} с бега в счёт{})", new Object[]{почему, this.бег / 20L, this.второй ? ", первая фраза была" : ""});
        }
        this.бег = 0L;
        this.стоим = 0L;
        this.второй = false;
    }

    public void clearOwnerObservation() {
        сначала("сменился хозяин");
        this.тыБыл.clear();
        this.чей = null;
        this.sampleWorld = null;
        this.записан = Long.MIN_VALUE / 2;
        this.ждёт = "";
        this.ждётВ = Long.MIN_VALUE / 2;
    }

    public void save(NbtCompound tag) {
        tag.putLong("ДолгийБег", this.бег);
        tag.putLong("ДолгийБегСтоим", this.стоим);
        tag.putBoolean("ДолгийБегВторой", this.второй);
    }

    public void load(NbtCompound tag) {
        поставить(tag.getLong("ДолгийБег"), tag.getLong("ДолгийБегСтоим"), tag.getBoolean("ДолгийБегВторой"));
        this.тыБыл.clear();
        this.чей = null;
        this.sampleWorld = null;
        this.записан = -4611686018427387904L;
    }
}

