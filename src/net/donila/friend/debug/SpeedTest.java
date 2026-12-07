/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.debug.HoldKeys;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Terrain;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;

public final class SpeedTest {
    private static final int COUNTDOWN = 80;
    private static final int STILL_TICKS = 5;
    private static final double STILL_SPEED = 0.004;
    private static final double ARRIVE_SLACK = 0.6;
    private static final int STOPPED_ON_TRACK = 10;
    private static final int MAX_RUN = 400;
    private static final int MAX_SETTLE = 100;
    private static final int SPRINT_AT = 25;
    private static final double[] WALKER_SPEEDS = new double[]{0.2, 0.3163, 0.3606, 0.75};
    private static SpeedTest active;
    private final ServerPlayerEntity player;
    private final net.minecraft.server.world.ServerWorld world;
    private double oldSpeed = Double.NaN;
    private boolean oldSprint;
    private final BlockPos startPos;
    private final BlockPos finishPos;
    private final Vec3d start;
    private final Vec3d axis;
    private final double length;
    private final float yaw;
    private final List<double[]> samples = new ArrayList<double[]>();
    private final List<String> summary = new ArrayList<String>();
    private final List<double[]> curve = new ArrayList<double[]>();
    private int legIndex;
    private Phase phase;
    private int ticks;
    private int stillFor;
    private Vec3d last;
    private boolean movedYet;
    private WalkerEntity walker;

    private static double attributeOf(Leg leg) {
        return switch (leg.ordinal()) {
            case 3 -> WALKER_SPEEDS[0];
            case 4 -> 0.27738461538461534;
            case 5 -> WALKER_SPEEDS[2];
            case 6 -> WALKER_SPEEDS[3];
            default -> -1.0;
        };
    }

    private static boolean isWalker(Leg leg) {
        return SpeedTest.attributeOf(leg) > 0.0;
    }

    private SpeedTest(ServerPlayerEntity player, BlockPos startPos, BlockPos finishPos) {
        this.player = player;
        this.world = player.getServerWorld();
        this.startPos = startPos;
        this.finishPos = finishPos;
        this.start = Vec3d.ofBottomCenter((Vec3i)startPos);
        Vec3d end = Vec3d.ofBottomCenter((Vec3i)finishPos);
        Vec3d flat = new Vec3d(end.x - this.start.x, 0.0, end.z - this.start.z);
        this.length = flat.length();
        this.axis = this.length < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : flat.multiply(1.0 / this.length);
        this.yaw = (float)(Math.atan2(this.axis.z, this.axis.x) * 57.29577951308232) - 90.0f;
    }

    public static boolean running() {
        return active != null;
    }

    public static void start(ServerPlayerEntity player, BlockPos from, BlockPos to) {
        SpeedTest test = new SpeedTest(player, from, to);
        if (test.length < 8.0) {
            SpeedTest.say(player, "Тропа коротка: нужно хотя бы 8 блоков, лучше 30");
            return;
        }
        if (!player.hasPermissionLevel(2) || !player.isAlive() || player.isSpectator()
                || !ServerPlayNetworking.canSend(player, HoldKeys.TYPE)) return;
        SpeedTest.stop();
        JumpTest.stop();
        active = test;
        McFriend.LOGGER.info("=== ЗАМЕР СКОРОСТИ: {} -> {}, длина {} бл ===", new Object[]{from.toShortString(), to.toShortString(), String.format("%.2f", test.length)});
        test.beginLeg(0);
    }

    public static void stop() {
        SpeedTest previous = active;
        active = null;
        if (previous != null) {
            try { previous.restoreWalker(); }
            finally { previous.release(); }
        }
    }

    private void rememberWalker() {
        if (walker == null || Double.isFinite(oldSpeed)) return;
        var attribute = walker.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (attribute != null) oldSpeed = attribute.getBaseValue();
        oldSprint = walker.isSprinting();
    }

    private void restoreWalker() {
        if (walker == null || walker.isRemoved()) return;
        if (walker.getWorld() == world) walker.stop();
        walker.setSprinting(oldSprint);
        walker.applyDefaultSpeed();
        var attribute = walker.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (attribute != null && Double.isFinite(oldSpeed)) attribute.setBaseValue(oldSpeed);
    }

    public static void disconnect(ServerPlayerEntity player) {
        if (active != null && active.player == player) stop();
    }

    public static void tickAll() {
        SpeedTest test = active;
        if (test == null) return;
        if (!test.player.isAlive() || test.player.isSpectator() || !test.player.hasPermissionLevel(2)
                || test.player.getWorld() != test.world
                || test.world.getServer().getPlayerManager().getPlayer(test.player.getUuid()) != test.player
                || test.walker != null && (!test.walker.isAlive() || test.walker.isRemoved() || test.walker.getWorld() != test.world)) {
            stop();
            return;
        }
        try { test.tick(); }
        catch (RuntimeException failure) {
            stop();
            throw failure;
        }
    }

    private void beginLeg(int index) {
        this.legIndex = index;
        this.phase = Phase.COUNTDOWN;
        this.ticks = 0;
        this.stillFor = 0;
        this.samples.clear();
        this.last = null;
        this.movedYet = false;
        Leg leg = Leg.values()[index];
        if (this.walker == null) {
            this.walker = this.findWalker();
            rememberWalker();
        }
        if (SpeedTest.isWalker(leg) && this.walker == null) {
            SpeedTest.say(this.player, "Ходока рядом нет — пропускаю его прогон");
            this.summary.add("Ходок: не найден");
            this.nextLeg();
            return;
        }
        BlockPos aside = this.findAside();
        if (SpeedTest.isWalker(leg)) {
            this.walker.setSprinting(false);
            this.walker.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(SpeedTest.attributeOf(leg));
            this.walker.stop();
            this.walker.refreshPositionAndAngles(this.start.x, this.startPos.getY(), this.start.z, this.yaw, 0.0f);
            this.walker.setBodyYaw(this.yaw);
            this.walker.setVelocity(Vec3d.ZERO);
            if (aside != null) {
                this.player.networkHandler.requestTeleport((double)aside.getX() + 0.5, (double)aside.getY(), (double)aside.getZ() + 0.5, this.yaw, 0.0f);
            }
        } else {
            if (this.walker != null) {
                this.walker.stop();
                if (aside != null) {
                    this.walker.refreshPositionAndAngles((double)aside.getX() + 0.5, aside.getY(), (double)aside.getZ() + 0.5, this.yaw, 0.0f);
                    this.walker.setVelocity(Vec3d.ZERO);
                }
            }
            this.player.networkHandler.requestTeleport(this.start.x, (double)this.startPos.getY(), this.start.z, this.yaw, 0.0f);
        }
        this.player.setVelocity(Vec3d.ZERO);
        SpeedTest.say(this.player, SpeedTest.name(leg) + " — приготовься, отпусти клавиши");
    }

    private void tick() {
        ++this.ticks;
        switch (this.phase.ordinal()) {
            case 0: {
                this.countdown();
                break;
            }
            case 1: {
                this.run();
                break;
            }
            case 2: {
                this.settle();
            }
        }
    }

    private void countdown() {
        if (this.ticks % 20 == 0 && this.ticks < 80) {
            SpeedTest.say(this.player, String.valueOf((80 - this.ticks) / 20));
        }
        if (this.ticks < 80) {
            return;
        }
        this.phase = Phase.RUNNING;
        this.ticks = 0;
        this.last = this.subject().getPos();
        Leg leg = Leg.values()[this.legIndex];
        if (SpeedTest.isWalker(leg)) {
            if (!this.walker.WalkTo(this.finishPos, this.player)) {
                SpeedTest.say(this.player, "Маршрут теста не принят");
                this.finish();
                return;
            }
        } else {
            ServerPlayNetworking.send((ServerPlayerEntity)this.player, (CustomPayload)new HoldKeys(true, leg == Leg.PLAYER_SPRINT, false));
        }
        SpeedTest.say(this.player, "ПОШЁЛ");
    }

    private void run() {
        boolean stopped;
        double along = this.sample();
        double speed = this.samples.get(this.samples.size() - 1)[1];
        if (Leg.values()[this.legIndex] == Leg.WALK_TO_SPRINT && this.samples.size() == 25) {
            ServerPlayNetworking.send((ServerPlayerEntity)this.player, (CustomPayload)new HoldKeys(true, true, false));
            McFriend.LOGGER.info("--- НАЖАЛИ БЕГ на тике {}, скорость была {} ---", 25, String.format("%.4f", speed));
        }
        if (speed > 0.004) {
            this.movedYet = true;
        }
        this.stillFor = this.movedYet && speed < 0.004 ? this.stillFor + 1 : 0;
        boolean arrived = along >= this.length - 0.6;
        boolean bl = stopped = this.stillFor >= 10;
        if (arrived || stopped || this.ticks > 400) {
            this.release();
            this.phase = Phase.SETTLING;
            this.ticks = 0;
            this.stillFor = 0;
        }
    }

    private void settle() {
        this.sample();
        double speed = this.samples.get(this.samples.size() - 1)[1];
        int n = this.stillFor = speed < 0.004 ? this.stillFor + 1 : 0;
        if (this.stillFor >= 5 || this.ticks > 100) {
            this.report();
            this.nextLeg();
        }
    }

    private double sample() {
        Vec3d now = this.subject().getPos();
        double dx = now.x - this.last.x;
        double dz = now.z - this.last.z;
        double speed = Math.sqrt(dx * dx + dz * dz);
        double along = (now.x - this.start.x) * this.axis.x + (now.z - this.start.z) * this.axis.z;
        this.samples.add(new double[]{along, speed, this.phase == Phase.RUNNING ? 1.0 : 0.0});
        this.last = now;
        return along;
    }

    private Entity subject() {
        return SpeedTest.isWalker(Leg.values()[this.legIndex]) ? this.walker : this.player;
    }

    private void nextLeg() {
        if (this.legIndex + 1 >= Leg.values().length) {
            this.finish();
            return;
        }
        this.beginLeg(this.legIndex + 1);
    }

    private void release() {
        if (world.getServer().getPlayerManager().getPlayer(player.getUuid()) == player
                && ServerPlayNetworking.canSend(player, HoldKeys.TYPE))
            ServerPlayNetworking.send(player, new HoldKeys(false, false, false));
    }

    private void report() {
        Leg leg = Leg.values()[this.legIndex];
        McFriend.LOGGER.info("--- {} ---", SpeedTest.name(leg));
        McFriend.LOGGER.info("тик | скорость бл/тик | пройдено бл | фаза");
        double max = 0.0;
        for (double[] s : this.samples) {
            max = Math.max(max, s[2] > 0.5 ? s[1] : 0.0);
        }
        int accelTicks = -1;
        int brakeTicks = 0;
        double brakeFrom = -1.0;
        double brakeTo = 0.0;
        for (int i = 0; i < this.samples.size(); ++i) {
            boolean moving;
            double[] s = this.samples.get(i);
            boolean bl = moving = s[2] > 0.5;
            if (moving && accelTicks < 0 && s[1] >= max * 0.95) {
                accelTicks = i + 1;
            }
            if (!moving) {
                if (brakeFrom < 0.0) {
                    brakeFrom = s[0];
                }
                brakeTo = s[0];
                ++brakeTicks;
            }
            McFriend.LOGGER.info("{} | {} | {} | {}", new Object[]{String.format("%3d", i + 1), String.format("%.4f", s[1]), String.format("%7.3f", s[0]), moving ? "ход" : "торможение"});
        }
        double perBlock = max < 1.0E-6 ? 0.0 : 1.0 / max;
        McFriend.LOGGER.info("ИТОГ {}: предел {} бл/тик = {} бл/сек = {} тиков на блок", new Object[]{SpeedTest.name(leg), String.format("%.4f", max), String.format("%.3f", max * 20.0), String.format("%.2f", perBlock)});
        double brakeDistance = Math.max(0.0, brakeTo - brakeFrom);
        double accelBlocks = accelTicks > 0 && accelTicks <= this.samples.size() ? this.samples.get(accelTicks - 1)[0] : -1.0;
        McFriend.LOGGER.info("разгон: до 95% предела за {} тиков = {} бл пути | торможение: {} тиков, проехал {} бл", new Object[]{accelTicks < 0 ? "?" : Integer.valueOf(accelTicks), accelBlocks < 0.0 ? "?" : String.format("%.2f", accelBlocks), brakeTicks, String.format("%.3f", brakeDistance)});
        if (max > 0.1 && brakeDistance < 0.15) {
            McFriend.LOGGER.info("ВНИМАНИЕ: торможение НЕ замерено — упёрся в преграду. Нужно 3-4 блока свободного пола за финишем.");
        }
        if (SpeedTest.isWalker(leg)) {
            this.curve.add(new double[]{SpeedTest.attributeOf(leg), max});
        }
        this.summary.add(String.format("%s: %.4f бл/тик, %.2f тиков на блок, разгон %s тиков = %s бл, юз %.2f бл", SpeedTest.name(leg), max, perBlock, accelTicks < 0 ? "?" : String.valueOf(accelTicks), accelBlocks < 0.0 ? "?" : String.format("%.2f", accelBlocks), Math.max(0.0, brakeTo - brakeFrom)));
    }

    private void finish() {
        McFriend.LOGGER.info("=== ЗАМЕР ЗАКОНЧЕН ===");
        for (String line : this.summary) {
            McFriend.LOGGER.info(line);
        }
        McFriend.LOGGER.info("В ценах сейчас стоит {} тиков на блок", String.format("%.2f", WalkerEntity.defaultBody().walkCost()));
        this.reportCurve();
        SpeedTest.say(this.player, "Замер закончен — числа в логе");
        stop();
    }

    private void reportCurve() {
        double last;
        if (this.curve.size() < 2) {
            return;
        }
        McFriend.LOGGER.info("--- Ходок: атрибут против скорости ---");
        McFriend.LOGGER.info("атрибут | бл/тик | тиков на блок | во сколько раз к атрибуту");
        for (double[] point : this.curve) {
            McFriend.LOGGER.info("{} | {} | {} | {}", new Object[]{String.format("%7.4f", point[0]), String.format("%.4f", point[1]), String.format("%6.2f", point[1] < 1.0E-6 ? 0.0 : 1.0 / point[1]), String.format("%.3f", point[1] / point[0])});
        }
        double first = this.curve.get(0)[1] / this.curve.get(0)[0];
        boolean straight = Math.abs(first - (last = this.curve.get(this.curve.size() - 1)[1] / this.curve.get(this.curve.size() - 1)[0])) / Math.max(first, last) < 0.05;
        McFriend.LOGGER.info("связь {}", (straight ? "ПРЯМАЯ — можно считать делением" : "НЕ прямая — нужное значение придётся подбирать по таблице"));
        McFriend.LOGGER.info("для бега нужна скорость 0.2806 бл/тик — смотри, между какими строками она лежит");
    }

    private BlockPos findAside() {
        int[][] tries;
        for (int[] shift : tries = new int[][]{{-3, 0}, {3, 0}, {-2, 0}, {2, 0}, {0, -3}, {0, -5}}) {
            double x = this.start.x - this.axis.z * (double)shift[0] + this.axis.x * (double)shift[1];
            double z = this.start.z + this.axis.x * (double)shift[0] + this.axis.z * (double)shift[1];
            BlockPos spot = BlockPos.ofFloored((double)x, (double)this.startPos.getY(), (double)z);
            if (!Terrain.standable((BlockView)this.player.getWorld(), spot, 1.8)) continue;
            return spot;
        }
        McFriend.LOGGER.info("Замер: некуда отставить второго — рядом нет свободного места");
        return null;
    }

    private WalkerEntity findWalker() {
        Box around = new Box(this.startPos).expand(256.0);
        List<WalkerEntity> found = ((ServerWorld)this.player.getWorld()).getNonSpectatingEntities(WalkerEntity.class, around);
        return found.isEmpty() ? null : found.get(0);
    }

    private static String name(Leg leg) {
        return switch (leg.ordinal()) {
            case 0 -> "игрок пешком";
            case 1 -> "игрок бегом";
            case 2 -> "игрок: шёл и побежал";
            default -> String.format("Ходок при атрибуте %.4f", SpeedTest.attributeOf(leg));
        };
    }

    private static void say(ServerPlayerEntity player, String text) {
        player.sendMessage((Text)Text.literal((String)("[замер] " + text)), true);
    }

    private static enum Leg {
        PLAYER_WALK,
        PLAYER_SPRINT,
        WALK_TO_SPRINT,
        WALKER_SLOW,
        WALKER,
        WALKER_FAST,
        WALKER_FASTER;

    }

    private static enum Phase {
        COUNTDOWN,
        RUNNING,
        SETTLING;

    }
}

