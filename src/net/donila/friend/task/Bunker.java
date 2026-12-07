/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Gaze;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;

final class Bunker {
    static final int СТАВИТЬ = 4;
    static final int СТАВИТЬ_ВПЛОТНУЮ = 2;
    static final double ВПЛОТНУЮ = 3.0;
    static final int ЖДЁТ_КЛЕТКУ = 20;
    static final int ОТТОЛКНУТЬ_РАЗ = 2;
    static final int ОТТОЛКНУТЬ_КАЖДЫЕ = 12;
    static final double НА_МЕСТЕ = 0.8;
    final BlockPos низ;
    private final List<BlockPos> надо = new ArrayList<BlockPos>();
    private final List<BlockPos> required = new ArrayList<>();
    private int buildTicks;

    List<BlockPos> requiredCells() { return List.copyOf(required); }
    final List<BlockPos> поставлено = new ArrayList<BlockPos>();
    private final List<Direction> стороны = new ArrayList<Direction>();
    private int верх;
    private long ставитьВ;
    private int ждал;
    private int неНаЗемле;
    int толкнул;
    private long толкнутьВ;

    private Bunker(BlockPos низ) {
        this.низ = низ.toImmutable();
    }

    static Bunker вокруг(BoryaEntity who, ServerWorld мир, MobEntity от) {
        if (who.isTouchingWater() || who.isInLava()) {
            return null;
        }
        BlockPos низ = who.getBlockPos();
        for (int i = 0; i < 3 && Bunker.пусто(мир, низ.down()); ++i) {
            низ = низ.down();
        }
        if (Bunker.пусто(мир, низ.down()) || !низ.equals(who.getBlockPos()) && !мир.getFluidState(низ).isEmpty()) {
            return null;
        }
        Bunker коробка = new Bunker(низ);
        if (!коробка.расчёт(who, мир, от) || коробка.надо.isEmpty() || Burrow.блоков(who) < коробка.надо.size()) {
            return null;
        }
        return коробка;
    }

    private static boolean пусто(ServerWorld мир, BlockPos где) {
        return мир.getBlockState(где).getCollisionShape((BlockView)мир, где).isEmpty();
    }

    private boolean расчёт(BoryaEntity who, ServerWorld мир, MobEntity от) {
        this.надо.clear();
        this.required.clear();
        this.стороны.clear();
        double ноги = who.isOnGround() && this.низ.equals(who.getBlockPos()) ? who.getY() : Terrain.footHeight((BlockView)мир, this.низ);
        this.верх = MathHelper.floor((double)(ноги + (double)who.getHeight() - 0.001));
        this.стороны.addAll(Direction.Type.HORIZONTAL.stream().toList());
        if (от != null) {
            double dx = от.getX() - ((double)this.низ.getX() + 0.5);
            double dz = от.getZ() - ((double)this.низ.getZ() + 0.5);
            this.стороны.sort(Comparator.comparingDouble(к -> -((double)к.getOffsetX() * dx + (double)к.getOffsetZ() * dz)));
        }
        for (Direction сторона : this.стороны) {
            BlockPos рядом = this.низ.offset(сторона);
            for (int y = this.низ.getY(); y <= this.верх; ++y) {
                if (this.учесть(мир, new BlockPos(рядом.getX(), y, рядом.getZ()))) continue;
                return false;
            }
        }
        return this.учесть(мир, new BlockPos(this.низ.getX(), this.верх + 1, this.низ.getZ()));
    }

    private boolean учесть(ServerWorld мир, BlockPos где) {
        if (!BehaviorMining.canChange(мир, где)) return false;
        required.add(где.toImmutable());
        BlockState s = мир.getBlockState(где);
        if (s.isFullCube((BlockView)мир, где)) {
            return true;
        }
        if (s.isAir() || s.isReplaceable()) {
            this.надо.add(где);
            return true;
        }
        return false;
    }

    boolean ждёт() {
        return this.ждал > 0;
    }

    boolean готов(ServerWorld world) {
        return !required.isEmpty() && required.stream().allMatch(pos ->
                BehaviorMining.canChange(world, pos) && world.getBlockState(pos).isFullCube(world, pos));
    }

    boolean наМесте(BoryaEntity who) {
        double dx = who.getX() - ((double)this.низ.getX() + 0.5);
        double dz = who.getZ() - ((double)this.низ.getZ() + 0.5);
        double dy = who.getY() - (double)this.низ.getY();
        return dx * dx + dz * dz <= 0.6400000000000001 && dy >= -1.5 && dy <= 3.5;
    }

    void держать(BoryaEntity who) {
        Vec3d v = who.getVelocity();
        who.setVelocity(0.0, v.y, 0.0);
        who.refreshPositionAndAngles((double)this.низ.getX() + 0.5, who.getY(), (double)this.низ.getZ() + 0.5, who.getYaw(), who.getPitch());
    }

    boolean строить(BoryaEntity who, ServerWorld мир) {
        if (who.getWorld() != мир || ++buildTicks > 400) return false;
        long сейчас = мир.getTime();
        this.держать(who);
        if (сейчас < this.ставитьВ) {
            return true;
        }
        // Re-evaluate the entire enclosure, including previously existing walls.
        // Destroyed cells may need repair; do not certify a stale placement list.
        this.надо.clear();
        for (BlockPos pos : required) {
            if (!BehaviorMining.canChange(мир, pos)) return false;
            BlockState state = мир.getBlockState(pos);
            if (state.isFullCube(мир, pos)) continue;
            if (!state.isReplaceable()) return false;
            this.надо.add(pos);
        }
        if (this.надо.isEmpty()) {
            return true;
        }
        MobEntity злой = who.враги().нацелился(who);
        BlockPos куда = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos где2 : this.надо) {
            double даль;
            if (Bunker.занята(who, мир, где2)) continue;
            boolean крыша = где2.getX() == this.низ.getX() && где2.getZ() == this.низ.getZ();
            double d = даль = злой == null || крыша ? 8.988465674311579E307 : злой.squaredDistanceTo(Vec3d.ofCenter((Vec3i)где2));
            if (куда != null && !(даль < ближе)) continue;
            куда = где2;
            ближе = даль;
        }
        if (куда == null) {
            this.оттолкнуть(who, мир, сейчас);
            return ++this.ждал < 20;
        }
        if (!who.isOnGround() && куда.getX() == this.низ.getX() && куда.getZ() == this.низ.getZ() && this.неНаЗемле++ < 20) {
            return true;
        }
        this.ждал = 0;
        if (!Burrow.поставить(who, мир, куда)) {
            return false;
        }
        this.надо.remove(куда);
        if (!this.поставлено.contains(куда)) this.поставлено.add(куда);
        who.shelterMemory().record(мир, куда);
        this.ставитьВ = сейчас + (long)(who.враги().рядом(who, 3.0) ? 2 : 4);
        return true;
    }

    private void оттолкнуть(BoryaEntity who, ServerWorld мир, long сейчас) {
        if (this.толкнул >= 2 || сейчас < this.толкнутьВ) {
            return;
        }
        for (BlockPos где : this.надо) {
            Iterator<MobEntity> iterator = мир.getEntitiesByClass(MobEntity.class, new Box(где), кто -> кто.isAlive() && Enemies.злой(кто)).iterator();
            if (!iterator.hasNext()) continue;
            MobEntity злой = (MobEntity)iterator.next();
            ++this.толкнул;
            this.толкнутьВ = сейчас + 12L;
            Bunker.оттолкнуть(who, злой);
            return;
        }
    }

    static void оттолкнуть(BoryaEntity who, MobEntity злой) {
        who.swingHand(Hand.MAIN_HAND);
        who.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 1.0f, 1.0f);
        Gaze.глазами(who, (Entity)злой);
        злой.damage(who.getDamageSources().mobAttack((LivingEntity)who), 2.0f);
        McFriend.LOGGER.info("Боря: {} мешает спрятаться — ударил, чтобы отлетел", злой.getType().getName().getString());
    }

    private static boolean занята(BoryaEntity who, ServerWorld мир, BlockPos где) {
        return !мир.getEntitiesByClass(LivingEntity.class, new Box(где), кто -> кто.isAlive() && !кто.isSpectator()).isEmpty();
    }

    List<BlockPos> чтоЛомать(BoryaEntity who, ServerWorld мир) {
        ArrayList<BlockPos> выход = new ArrayList<>();
        for (int i = this.стороны.size() - 1; i >= 0 && выход.isEmpty(); --i) {
            BlockPos рядом = this.низ.offset(this.стороны.get(i));
            ArrayList<BlockPos> сторона = new ArrayList<BlockPos>();
            for (int y = this.верх; y >= this.низ.getY(); --y) {
                сторона.add(new BlockPos(рядом.getX(), y, рядом.getZ()));
            }
            if (!this.поставлено.containsAll(сторона)) continue;
            выход.addAll(сторона);
        }
        ArrayList<BlockPos> что = new ArrayList<BlockPos>(выход);
        for (BlockPos где : this.поставлено) {
            if (!who.shelterMemory().matches(мир, где)) continue;
            BlockState s = мир.getBlockState(где);
            if (что.contains(где) || !(Breaking.ticks((BlockView)мир, где, s, Burrow.лучшийДля(who, s)) <= 60.0)) continue;
            что.add(где);
        }
        return что.isEmpty() ? new ArrayList<BlockPos>(this.поставлено) : что;
    }
}

