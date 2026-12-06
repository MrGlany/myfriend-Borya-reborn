/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Появление;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.okno.ОкноБори;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Follow;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.Дорога;
import net.donila.friend.task.Теснота;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class Teleport {
    public static final double ДАЛЬ = 60.0;
    public static final double ДАЛЬ_НА_БЕГУ = 20.0;
    public static volatile boolean НА_БЕГУ_ТОЛЬКО_РЯДОМ = true;
    static final double БЕЖИШЬ_ОТ = 4.0;
    static final double БЕЖИШЬ_ДО = 12.0;
    static final double БЕЖИШЬ_ЗА_3С = 15.0;
    static final long НА_БЕГУ_НЕ_ЧАЩЕ = 60L;
    public static final double ДОМОЙ_ДАЛЬ = 120.0;
    private static final int ДОМОЙ_ВОКРУГ = 6;
    static final double БЛИЖЕ = 10.0;
    static final double ДАЛЬШЕ = 16.0;
    static final int ПЕРЕПАД = 4;
    static final double ОБЗОР = 80.0;
    static final int ПРОВЕРЯТЬ = 20;
    private static final int ПОПЫТОК = 32;
    private static final Map<UUID, String> ОТКАЗ = new ConcurrentHashMap<UUID, String>();
    private static final Map<UUID, Long> ОТКАЗ_В = new ConcurrentHashMap<UUID, Long>();
    static final long ОТКАЗ_РАЗ_В = 200L;
    private static final Map<UUID, ArrayDeque<Был>> ТЫ_БЫЛ = new ConcurrentHashMap<UUID, ArrayDeque<Был>>();
    private static final Map<UUID, Long> НА_БЕГУ_В = new ConcurrentHashMap<UUID, Long>();
    static final double ЗА_СПИНУ_НЕ_БЛИЖЕ = 1.5;
    private static final int ЗА_СПИНУ_ОБХОД = 300;
    static final int ВЫБРАТЬСЯ_ОТ = 16;
    static final int ВЫБРАТЬСЯ_ДО = 64;
    static final double ЭКРАН = 40.0;
    public static volatile boolean НЕ_НА_ГЛАЗАХ = true;
    private static final int ОБХОД = 2000;
    private static final int[] ТУДА_И_ОБРАТНО = new int[]{0, 1, -1};
    static final double ВНИЗУ_БЛИЖЕ = 3.0;
    static final double ВНИЗУ_ДАЛЬШЕ = 7.5;

    static boolean держитсяРядом(BoryaEntity who) {
        return !НА_БЕГУ_ТОЛЬКО_РЯДОМ || who.switched("ходить за мной") || Появление.первыеДни(who.getWorld()) || who.шахта().сам().тренировочнаяНочь(who);
    }

    private Teleport() {
    }

    public static void tick(BoryaEntity who) {
        BlockPos куда;
        boolean наБегу;
        Follow следом;
        ServerWorld мир;
        block21: {
            block20: {
                World world;
                if (who.age % 20 != 0 || !((world = who.getWorld()) instanceof ServerWorld)) break block20;
                мир = (ServerWorld)world;
                if (!who.ordered() && !who.fleeing() && !who.выбирается() && !who.вОбмороке() && !who.isSleeping() && !who.кровать().несёт() && !Teleport.окноОткрыто(who)) break block21;
            }
            return;
        }
        if (Sleep.ночь(мир)) {
            who.кровать().проверить(who);
        }
        if (Sleep.пораСпать(who)) {
            return;
        }
        Task дело = who.tasks().current();
        PlayerEntity ты = FollowMovement.target(who);
        if (!FollowMovement.mayRecover(who, ты)) return;
        boolean неДойти = дело instanceof Follow && (следом = (Follow)дело).неДойти(who);
        boolean бежишь = ты != null && Teleport.тыБежишь(who, мир, ты);
        boolean bl = наБегу = бежишь && !неДойти && Teleport.держитсяРядом(who) && (double)who.distanceTo((Entity)ты) > 20.0 && (double)who.distanceTo((Entity)ты) <= 60.0 && Teleport.наБегуМожно(who, мир, ты, дело instanceof Follow);
        if (ты != null && who.хозяин() != null && who.squaredDistanceTo(ты) > 48.0 * 48.0
                && Маршрут.canTravel(who) && FollowMovement.followTask(who)) return;
        if (ты == null || (double)who.distanceTo((Entity)ты) <= 60.0 && !неДойти && !наБегу) {
            return;
        }
        if (дело != null && !(дело instanceof NothingToDo) && !(дело instanceof Follow)) {
            Teleport.отказ(who, мир, "занят делом «" + дело.name() + "»");
            return;
        }
        if (who.уДома()) {
            Teleport.отказ(who, мир, "живёт у дома без тебя");
            return;
        }
        if (who.свояШахта().вПоходе()) {
            Teleport.отказ(who, мир, "в походе в свою шахту");
            return;
        }
        if (who.шахта().нельзяЗаТобой()) {
            Teleport.отказ(who, мир, "ты в шахте, ему туда нельзя — ждёт, пока выйдешь");
            return;
        }
        if (who.пешкомПослеСмерти()) {
            if (неДойти && !who.естьКирка() && Where.подЗемлёй(мир, who.getBlockPos())) {
                int x = who.getBlockX();
                int z = who.getBlockZ();
                мир.getChunk(x >> 4, z >> 4);
                BlockPos над = new BlockPos(x, мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (Teleport.наверх(who, над)) {
                    who.tasks().прервать(who, "наверх после твоей смерти");
                    McFriend.LOGGER.info("Боря: после твоей смерти под землёй дороги нет, кирки нет — наверх над собой, дальше пешком");
                    return;
                }
                Teleport.отказ(who, мир, "после смерти под землёй без кирки — наверху над ним места не нашлось");
                return;
            }
            Teleport.отказ(who, мир, "после твоей смерти — пешком, пока не ближе 60");
            return;
        }
        if (who.погода().вУкрытии()) {
            Teleport.отказ(who, мир, "в укрытии от дождя");
            return;
        }
        if (!who.былРядом() && !who.шахта().можноПрыгнуть(who)) {
            Teleport.отказ(who, мир, "рядом с тобой не был — сперва дойдёт сам");
            return;
        }
        if (Teleport.видишь(ты, who.getPos(), who.getHeight())) {
            Teleport.отказ(who, мир, "ты смотришь в его сторону");
            return;
        }
        boolean тыПодЗемлёй = Теснота.подЗемлёй((World)мир, ты.getBlockPos());
        if (тыПодЗемлёй && !OpenSkills.шахта()) {
            Teleport.отказ(who, мир, "ты под землёй, а навыка «Шахта» нет");
            return;
        }
        BlockPos blockPos = куда = неДойти ? Teleport.кТебе(мир, who, ты) : Teleport.куда(мир, who, ты);
        if (куда == null && !неДойти && тыПодЗемлёй) {
            куда = Teleport.кТебе(мир, who, ты);
        }
        if (куда == null) {
            Teleport.отказ(who, мир, "места рядом с тобой, где ты не видишь, не нашлось");
            return;
        }
        double было = who.distanceTo((Entity)ты);
        who.tasks().прервать(who, "телепорт к тебе");
        who.stop();
        who.requestTeleport((double)куда.getX() + 0.5, Terrain.footHeight((BlockView)мир, куда), (double)куда.getZ() + 0.5);
        who.setVelocity(Vec3d.ZERO);
        who.onLanding();
        if (наБегу) {
            НА_БЕГУ_В.put(who.getUuid(), мир.getTime());
        }
        McFriend.LOGGER.info("Боря: {} — был в {} бл, стал в {} бл, {}", new Object[]{неДойти ? "дороги нет, телепорт к тебе" : (наБегу ? "ты бежишь, телепорт к тебе" : "телепорт к тебе"), String.format("%.0f", было), String.format("%.1f", Float.valueOf(who.distanceTo((Entity)ты))), куда.toShortString()});
    }

    public static boolean поближе(BoryaEntity who, PlayerEntity ты) {
        if (ты == null || !who.мой(ты) || who.ordered() || who.fleeing() || who.выбирается()) return false;
        ServerWorld мир;
        block7: {
            block6: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block6;
                мир = (ServerWorld)world;
                if (ты != null && ты.getWorld() == мир && !Teleport.видишь(ты, who.getPos(), who.getHeight()) && !who.шахта().нельзяЗаТобой() && !who.пешкомПослеСмерти() && !Teleport.окноОткрыто(who)) break block7;
            }
            return false;
        }
        BlockPos куда = Teleport.куда(мир, who, ты);
        if (куда == null && Теснота.подЗемлёй((World)мир, ты.getBlockPos())) {
            if (!OpenSkills.шахта()) {
                Teleport.отказ(who, мир, "поближе: ты под землёй, а навыка «Шахта» нет");
                return false;
            }
            куда = Teleport.кТебе(мир, who, ты);
        }
        if (куда == null) {
            Teleport.отказ(who, мир, "поближе: места рядом с тобой, где ты не видишь, не нашлось");
            return false;
        }
        double было = who.distanceTo((Entity)ты);
        who.stop();
        who.requestTeleport((double)куда.getX() + 0.5, Terrain.footHeight((BlockView)мир, куда), (double)куда.getZ() + 0.5);
        who.setVelocity(Vec3d.ZERO);
        who.onLanding();
        McFriend.LOGGER.info("Боря: поближе к тебе по делу — был в {} бл, стал в {} бл, {}", new Object[]{String.format("%.0f", было), String.format("%.1f", Float.valueOf(who.distanceTo((Entity)ты))), куда.toShortString()});
        return true;
    }

    public static boolean заСпину(BoryaEntity who, PlayerEntity ты, double радиус) {
        if (!FollowMovement.mayRecover(who, ты)) return false;
        ServerWorld мир;
        block6: {
            block5: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block5;
                мир = (ServerWorld)world;
                if (ты != null && !Teleport.видишь(ты, who.getPos(), who.getHeight()) && !who.пешкомПослеСмерти() && !Teleport.окноОткрыто(who)) break block6;
            }
            return false;
        }
        double рост = who.getHeight();
        BlockPos от = Terrain.footing((BlockView)мир, ты.getBlockPos(), рост);
        if (!Terrain.standable((BlockView)мир, от, рост)) {
            return false;
        }
        Vec3d взгляд = ты.getRotationVec(1.0f);
        double вперёдX = взгляд.x;
        double вперёдZ = взгляд.z;
        double длина = Math.hypot(вперёдX, вперёдZ);
        Random жребий = who.getRandom();
        ArrayList<Место> места = new ArrayList<Место>();
        Heat жар = Heat.of((BlockView)мир);
        Дорога.обойти((World)мир, от, рост, ТУДА_И_ОБРАТНО, 300, false, клетка -> Math.hypot((double)клетка.getX() + 0.5 - ты.getX(), (double)клетка.getZ() + 0.5 - ты.getZ()) <= радиус, туда -> {
            double dz;
            double dx = (double)туда.getX() + 0.5 - ты.getX();
            double даль = Math.hypot(dx, dz = (double)туда.getZ() + 0.5 - ты.getZ());
            if (даль >= 1.5 && !Terrain.climbable((BlockView)мир, туда) && !Terrain.door((BlockView)мир, туда) && Teleport.безопасно(мир, туда, жар)) {
                double сзади = длина < 0.01 ? 0.0 : -(вперёдX * dx + вперёдZ * dz) / (длина * даль);
                места.add(new Место((BlockPos)туда, сзади + жребий.nextDouble() * 0.1));
            }
            return false;
        });
        места.sort(Comparator.comparingDouble(Место::цена).reversed());
        for (Место место : места) {
            BlockPos где = место.где();
            if (Teleport.видишь(ты, new Vec3d((double)где.getX() + 0.5, Terrain.footHeight((BlockView)мир, где), (double)где.getZ() + 0.5), рост)) continue;
            double было = who.distanceTo((Entity)ты);
            who.stop();
            who.requestTeleport((double)где.getX() + 0.5, Terrain.footHeight((BlockView)мир, где), (double)где.getZ() + 0.5);
            who.setVelocity(Vec3d.ZERO);
            who.onLanding();
            McFriend.LOGGER.info("Боря: к тебе за спину — был в {} бл, стал в {} бл, {}", new Object[]{String.format("%.0f", было), String.format("%.1f", Float.valueOf(who.distanceTo((Entity)ты))), где.toShortString()});
            return true;
        }
        return false;
    }

    public static boolean кТебеНетДороги(BoryaEntity who, PlayerEntity ты, String почему) {
        ServerWorld мир;
        block8: {
            block7: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block7;
                мир = (ServerWorld)world;
                if (ты != null && ты.getWorld() == мир && !Teleport.окноОткрыто(who)) break block8;
            }
            return false;
        }
        if (!FollowMovement.mayRecover(who, ты)) return false;
        if (who.пешкомПослеСмерти()) {
            Teleport.отказ(who, мир, почему + ": после твоей смерти — пешком");
            return false;
        }
        if (Teleport.видишь(ты, who.getPos(), who.getHeight())) {
            Teleport.отказ(who, мир, почему + ": ты смотришь в его сторону");
            return false;
        }
        if (Теснота.подЗемлёй((World)мир, ты.getBlockPos()) && !OpenSkills.шахта()) {
            Teleport.отказ(who, мир, почему + ": ты под землёй, а навыка «Шахта» нет");
            return false;
        }
        BlockPos куда = Teleport.кТебе(мир, who, ты);
        if (куда == null) {
            Teleport.отказ(who, мир, почему + ": места рядом с тобой, где ты не видишь, не нашлось");
            return false;
        }
        double было = who.distanceTo((Entity)ты);
        who.stop();
        who.requestTeleport((double)куда.getX() + 0.5, Terrain.footHeight((BlockView)мир, куда), (double)куда.getZ() + 0.5);
        who.setVelocity(Vec3d.ZERO);
        who.onLanding();
        McFriend.LOGGER.info("Боря: {} — дороги нет, перенёсся к тебе: был в {} бл, стал в {} бл, {}", new Object[]{почему, String.format("%.0f", было), String.format("%.1f", Float.valueOf(who.distanceTo((Entity)ты))), куда.toShortString()});
        return true;
    }

    private static boolean тыБежишь(BoryaEntity who, ServerWorld мир, PlayerEntity ты) {
        long сейчас = мир.getTime();
        ArrayDeque<Был> было = ТЫ_БЫЛ.computeIfAbsent(who.getUuid(), кто -> new ArrayDeque<Был>());
        if (!(было.isEmpty() || ((Был)было.peekLast()).кто().equals(ты.getUuid()) && сейчас - ((Был)было.peekLast()).когда() <= 25L)) {
            было.clear();
        }
        было.addLast(new Был(сейчас, ты.getUuid(), ты.getPos()));
        while (было.size() > 4) {
            было.removeFirst();
        }
        if (было.size() < 4) {
            return false;
        }
        Vec3d прошлая = null;
        for (Был точка : было) {
            double шаг;
            if (прошлая != null && ((шаг = Math.hypot(точка.где().x - прошлая.x, точка.где().z - прошлая.z)) < 4.0 || шаг > 12.0)) {
                return false;
            }
            прошлая = точка.где();
        }
        Vec3d первая = ((Был)было.peekFirst()).где();
        Vec3d последняя = ((Был)было.peekLast()).где();
        return Math.hypot(последняя.x - первая.x, последняя.z - первая.z) >= 15.0;
    }

    private static boolean наБегуМожно(BoryaEntity who, ServerWorld мир, PlayerEntity ты, boolean бежитСам) {
        Long был = НА_БЕГУ_В.get(who.getUuid());
        if (бежитСам && был != null && мир.getTime() - был < 60L) {
            return false;
        }
        return !Where.подЗемлёй(мир, ты.getBlockPos()) && !Where.подЗемлёй(мир, who.getBlockPos());
    }

    static void отказ(BoryaEntity who, ServerWorld мир, String почему) {
        long сейчас = мир.getTime();
        String было = ОТКАЗ.get(who.getUuid());
        Long когда = ОТКАЗ_В.get(who.getUuid());
        if (почему.equals(было) && когда != null && сейчас - когда < 200L) {
            return;
        }
        ОТКАЗ.put(who.getUuid(), почему);
        ОТКАЗ_В.put(who.getUuid(), сейчас);
        McFriend.LOGGER.info("Боря: перенос к тебе не вышел — {}", почему);
    }

    public static boolean домой(BoryaEntity who, HomeMemory.Дом дом) {
        if (who.ordered() || who.fleeing() || who.выбирается()) return false;
        ServerWorld мир;
        block5: {
            block4: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block4;
                мир = (ServerWorld)world;
                if (!who.пешкомПослеСмерти()) break block5;
            }
            return false;
        }
        PlayerEntity ты = Teleport.ближний(мир, who);
        if (ты == null || (double)who.distanceTo((Entity)ты) <= 120.0) {
            return false;
        }
        return Teleport.перенести(мир, who, ты, BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z()), "ты далеко, сразу домой");
    }

    public static boolean вМир(BoryaEntity who, BlockPos около, String почему) {
        if (who.ordered() || who.fleeing() || who.выбирается()) return false;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        if (Teleport.перенести(мир, who, null, около, почему)) {
            return true;
        }
        Heat жар = Heat.of((BlockView)мир);
        for (int r = 8; r <= 48; r += 8) {
            for (int шаг = 0; шаг < 16; ++шаг) {
                double угол = (double)шаг * Math.PI / 8.0;
                int x = около.getX() + (int)Math.round(Math.cos(угол) * (double)r);
                int z = около.getZ() + (int)Math.round(Math.sin(угол) * (double)r);
                мир.getChunk(x >> 4, z >> 4);
                BlockPos ноги = new BlockPos(x, мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (!Terrain.standable((BlockView)мир, ноги, who.getHeight()) || !мир.getFluidState(ноги).isEmpty() || !мир.getFluidState(ноги.down()).isEmpty() || !Teleport.безопасно(мир, ноги, жар)) continue;
                who.stop();
                who.requestTeleport((double)ноги.getX() + 0.5, Terrain.footHeight((BlockView)мир, ноги), (double)ноги.getZ() + 0.5);
                who.setVelocity(Vec3d.ZERO);
                who.onLanding();
                McFriend.LOGGER.info("Боря: {}, {} (в {} бл от места: ближе встать негде)", new Object[]{почему, ноги.toShortString(), r});
                return true;
            }
        }
        return false;
    }

    public static boolean наверх(BoryaEntity who, BlockPos куда) {
        ServerWorld мир;
        block3: {
            block2: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block2;
                мир = (ServerWorld)world;
                if (!Teleport.окноОткрыто(who)) break block3;
            }
            return false;
        }
        return Teleport.перенести(мир, who, Teleport.ближний(мир, who), куда, "застрял внизу, сам наверх");
    }

    public static boolean окноОткрыто(BoryaEntity who) {
        if (who.getServer() == null) {
            return false;
        }
        for (ServerPlayerEntity п : who.getServer().getPlayerManager().getPlayerList()) {
            ОкноБори окно;
            ScreenHandler screenHandler = п.currentScreenHandler;
            if (!(screenHandler instanceof ОкноБори) || (окно = (ОкноБори)screenHandler).чей() != who) continue;
            return true;
        }
        return false;
    }

    public static boolean выбраться(BoryaEntity who, HomeMemory.Дом дом) {
        ServerWorld мир;
        block9: {
            block8: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block8;
                мир = (ServerWorld)world;
                if (дом != null && !Teleport.окноОткрыто(who)) break block9;
            }
            return false;
        }
        PlayerEntity ты = Teleport.ближний(мир, who);
        if (ты != null && Teleport.видишь(ты, who.getPos(), who.getHeight())) {
            return false;
        }
        int x = who.getBlockX();
        int z = who.getBlockZ();
        if (Where.подЗемлёй(мир, who.getBlockPos())) {
            мир.getChunk(x >> 4, z >> 4);
            return Teleport.перенести(мир, who, ты, new BlockPos(x, мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z), "застрял под землёй по дороге домой, сам наверх");
        }
        double dx = дом.x() - who.getX();
        double dz = дом.z() - who.getZ();
        double до = Math.hypot(dx, dz);
        Heat жар = Heat.of((BlockView)мир);
        if (до < 1.0) {
            return false;
        }
        int r = 16;
        while ((double)r <= Math.min(64.0, до)) {
            for (double угол : new double[]{0.0, 0.35, -0.35, 0.7, -0.7}) {
                double c = Math.cos(угол);
                double s = Math.sin(угол);
                int tx = MathHelper.floor((double)(who.getX() + (dx * c - dz * s) / до * (double)r));
                int tz = MathHelper.floor((double)(who.getZ() + (dx * s + dz * c) / до * (double)r));
                мир.getChunk(tx >> 4, tz >> 4);
                BlockPos ноги = new BlockPos(tx, мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, tx, tz), tz);
                if (!Terrain.standable((BlockView)мир, ноги, who.getHeight()) || !мир.getFluidState(ноги).isEmpty() || !мир.getFluidState(ноги.down()).isEmpty() || !Teleport.безопасно(мир, ноги, жар) || ты != null && Teleport.видишь(ты, Vec3d.ofBottomCenter((Vec3i)ноги), who.getHeight())) continue;
                who.stop();
                who.requestTeleport((double)ноги.getX() + 0.5, Terrain.footHeight((BlockView)мир, ноги), (double)ноги.getZ() + 0.5);
                who.setVelocity(Vec3d.ZERO);
                who.onLanding();
                McFriend.LOGGER.info("Боря: застрял по дороге домой — выбрался в сторону дома на {} бл, {}", r, ноги.toShortString());
                return true;
            }
            r += 8;
        }
        return false;
    }

    public static boolean наЭкране(PlayerEntity ты, BoryaEntity who) {
        Vec3d ноги = who.getPos();
        double рост = who.getHeight();
        return Teleport.вКонусе(ты, ноги.add(0.0, 0.2, 0.0)) || Teleport.вКонусе(ты, ноги.add(0.0, рост / 2.0, 0.0)) || Teleport.вКонусе(ты, ноги.add(0.0, рост - 0.1, 0.0));
    }

    private static boolean вКонусе(PlayerEntity ты, Vec3d точка) {
        Vec3d глаза = ты.getEyePos();
        Vec3d до = точка.subtract(глаза);
        double длина = до.length();
        if (длина < 0.01) {
            return true;
        }
        if (ты.getRotationVec(1.0f).dotProduct(до) / длина < Math.cos(Math.toRadians(40.0))) {
            return false;
        }
        return Sights.видноТочку((Entity)ты, глаза, точка);
    }

    private static PlayerEntity ближний(ServerWorld мир, BoryaEntity who) {
        return FollowMovement.target(who);
    }

    private static boolean перенести(ServerWorld мир, BoryaEntity who, PlayerEntity ты, BlockPos около, String почему) {
        if (ты != null && Teleport.видишь(ты, who.getPos(), who.getHeight())) {
            return false;
        }
        for (int dx = -6; dx <= 6; dx += 6) {
            for (int dz = -6; dz <= 6; dz += 6) {
                мир.getChunk(около.add(dx, 0, dz));
            }
        }
        Heat жар = Heat.of((BlockView)мир);
        double рост = who.getHeight();
        BlockPos куда = Spots.near((BlockView)мир, Spots.of((World)мир), около, 0, 6, 3, 3, около, рост, место -> Teleport.безопасно(мир, место, жар) && (ты == null || !НЕ_НА_ГЛАЗАХ || !Teleport.видишь(ты, new Vec3d((double)место.getX() + 0.5, Terrain.footHeight((BlockView)мир, место), (double)место.getZ() + 0.5), рост)));
        if (куда == null) {
            return false;
        }
        who.stop();
        who.requestTeleport((double)куда.getX() + 0.5, Terrain.footHeight((BlockView)мир, куда), (double)куда.getZ() + 0.5);
        who.setVelocity(Vec3d.ZERO);
        who.onLanding();
        McFriend.LOGGER.info("Боря: {}, {}", почему, куда.toShortString());
        return true;
    }

    private static BlockPos куда(ServerWorld мир, BoryaEntity who, PlayerEntity ты) {
        Random жребий = who.getRandom();
        Heat жар = Heat.of((BlockView)мир);
        double кБоре = Math.atan2(who.getZ() - ты.getZ(), who.getX() - ты.getX());
        for (int попытка = 0; попытка < 32; ++попытка) {
            BlockPos ноги;
            int поверх;
            double угол = кБоре + (жребий.nextDouble() - 0.5) * Math.PI;
            double даль = 10.0 + жребий.nextDouble() * 6.0;
            int x = MathHelper.floor((double)(ты.getX() + Math.cos(угол) * даль));
            int z = MathHelper.floor((double)(ты.getZ() + Math.sin(угол) * даль));
            if (!мир.isChunkLoaded(new BlockPos(x, ты.getBlockY(), z)) || Math.abs((поверх = мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z)) - ты.getBlockY()) > 4 || (ноги = Spots.ground((BlockView)мир, x, z, поверх, 0, 0, who.getHeight())) == null || !Teleport.безопасно(мир, ноги, жар) || Teleport.видишь(ты, new Vec3d((double)x + 0.5, Terrain.footHeight((BlockView)мир, ноги), (double)z + 0.5), who.getHeight())) continue;
            return ноги;
        }
        return null;
    }

    private static BlockPos кТебе(ServerWorld мир, BoryaEntity who, PlayerEntity ты) {
        double рост = who.getHeight();
        boolean низ = Теснота.подЗемлёй((World)мир, ты.getBlockPos());
        BlockPos от = Terrain.footing((BlockView)мир, ты.getBlockPos(), рост);
        if (!Terrain.standable((BlockView)мир, от, рост)) {
            return null;
        }
        Random жребий = who.getRandom();
        ArrayList<Место> места = new ArrayList<Место>();
        Heat жар = Heat.of((BlockView)мир);
        Дорога.обойти((World)мир, от, рост, ТУДА_И_ОБРАТНО, 2000, false, клетка -> Math.hypot((double)клетка.getX() + 0.5 - ты.getX(), (double)клетка.getZ() + 0.5 - ты.getZ()) <= 16.0, туда -> {
            if (!Terrain.climbable((BlockView)мир, туда) && !Terrain.door((BlockView)мир, туда) && Teleport.безопасно(мир, туда, жар)) {
                места.add(new Место((BlockPos)туда, низ ? Teleport.ценаВнизу(who, ты, туда, жребий) : Teleport.цена(who, ты, туда, жребий)));
            }
            return false;
        });
        места.sort(Comparator.comparingDouble(Место::цена).reversed());
        for (Место место : места) {
            BlockPos где = место.где();
            if (Teleport.видишь(ты, new Vec3d((double)где.getX() + 0.5, Terrain.footHeight((BlockView)мир, где), (double)где.getZ() + 0.5), рост)) continue;
            return где;
        }
        return null;
    }

    private static double цена(BoryaEntity who, PlayerEntity ты, BlockPos где, Random жребий) {
        double dz;
        double dx = (double)где.getX() + 0.5 - ты.getX();
        double даль = Math.hypot(dx, dz = (double)где.getZ() + 0.5 - ты.getZ());
        if (даль < 10.0) {
            return даль;
        }
        boolean своя = dx * (who.getX() - ты.getX()) + dz * (who.getZ() - ты.getZ()) > 0.0;
        return (своя ? 200.0 : 100.0) + жребий.nextDouble();
    }

    private static double ценаВнизу(BoryaEntity who, PlayerEntity ты, BlockPos где, Random жребий) {
        double dz;
        double dx = (double)где.getX() + 0.5 - ты.getX();
        double даль = Math.hypot(dx, dz = (double)где.getZ() + 0.5 - ты.getZ());
        if (даль < 3.0) {
            return даль;
        }
        if (даль > 7.5) {
            return 50.0 - даль;
        }
        boolean своя = dx * (who.getX() - ты.getX()) + dz * (who.getZ() - ты.getZ()) > 0.0;
        return (своя ? 200.0 : 100.0) + жребий.nextDouble();
    }

    private static boolean безопасно(ServerWorld мир, BlockPos ноги, Heat жар) {
        if (!мир.isChunkLoaded(ноги) || !мир.getWorldBorder().contains(ноги) || !мир.isInBuildLimit(ноги)) return false;
        BlockState под = мир.getBlockState(ноги.down());
        BlockState тут = мир.getBlockState(ноги);
        return !Terrain.burning((BlockView)мир, ноги) && !Terrain.burning((BlockView)мир, ноги.down()) && !под.isOf(Blocks.MAGMA_BLOCK) && !под.isOf(Blocks.CAMPFIRE) && !под.isOf(Blocks.SOUL_CAMPFIRE) && !под.isOf(Blocks.CACTUS) && !тут.isOf(Blocks.FIRE) && !тут.isOf(Blocks.SOUL_FIRE) && !тут.isOf(Blocks.POWDER_SNOW) && !тут.isOf(Blocks.SWEET_BERRY_BUSH) && !тут.isOf(Blocks.COBWEB) && жар.body(ноги) >= 3;
    }

    private static boolean видишь(PlayerEntity ты, Vec3d ноги, double рост) {
        return Teleport.видишь(ты, ноги.add(0.0, 0.2, 0.0)) || Teleport.видишь(ты, ноги.add(0.0, рост / 2.0, 0.0)) || Teleport.видишь(ты, ноги.add(0.0, рост - 0.1, 0.0));
    }

    private static boolean видишь(PlayerEntity ты, Vec3d точка) {
        Vec3d глаза = ты.getEyePos();
        Vec3d до = точка.subtract(глаза);
        double длина = до.length();
        if (длина < 0.01) {
            return true;
        }
        if (ты.getRotationVec(1.0f).dotProduct(до) / длина < Math.cos(Math.toRadians(80.0))) {
            return false;
        }
        return Sights.видноТочку((Entity)ты, глаза, точка);
    }

    private record Место(BlockPos где, double цена) {
    }

    private record Был(long когда, UUID кто, Vec3d где) {
    }
}

