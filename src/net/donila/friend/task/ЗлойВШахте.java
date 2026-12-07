/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Moves;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Лаз;
import net.donila.friend.task.СвояШахта;
import net.donila.friend.task.ХодЗлого;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class ЗлойВШахте {
    static final int ДАЛЬ = 20;
    static final int КЛЕТОК = 15000;
    static final int ШАГОВ = 40;
    static final int ШАГОВ_ОТСТАЛ = 80;
    static final int ВЕРИТ_СТЕНЕ = 200;
    static final int ДАЛЬ_ОТСТАЛ = 40;
    static final int КЛЕТОК_ОТСТАЛ = 20000;
    static final int СТЕНА_НЕ_БОЛЬШЕ = 4;
    static final int СТЕНА_ОТ = 2;
    static final int СТЕНА_ДО = 8;
    static final int РАНЬШЕ_ЗЛОГО = 3;
    static final double ХОД_ОТ = 40.0;
    static final int ПЕРЕСЧЁТ = 10;
    static final long В_КОРОБКЕ = 600L;
    static final int ОТСТУПИТЬ = 8;
    static final int ОТ_СТРЕЛКА = 3;
    static final int ОТ_СТРЕЛКА_ШАГОВ = 8;
    static final double РУДА_НЕ_БЛИЖЕ = 10.0;
    static final double ПЕЩЕРА_НЕ_БЛИЖЕ = 12.0;
    static final int СОГНАЛИ_ДОМОЙ = 3;
    static final long СОГНАЛИ_РАЗ_В = 600L;
    static final int МНОГО = 2;
    static final double МНОГО_БЛИЖЕ = 16.0;
    static final int ПЕШКОМ_ШАГОВ = 40;
    static final int ПЕШКОМ_ВНИЗ = 8;
    static final int ПЕШКОМ_КЛЕТОК = 6000;
    static final int ПЕШКОМ_ДАЛЬ = 24;
    static final int ПЕШКОМ_РАЗ_В = 20;
    public static volatile boolean ПО_ВОЗДУХУ;
    static final int НЕ_ОТСТУПАТЬ = 200;
    static final int НЕ_ДОШЁЛ_РАЗ = 3;

    private ЗлойВШахте() {
    }

    public static boolean свои(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        СвояШахта ш = who.свояШахта();
        СвояШахта.Поход п = ш.поход();
        if (п == null || п.шаг != СвояШахта.Шаг.ВНИЗ && п.шаг != СвояШахта.Шаг.НАВЕРХ || !ш.есть() || Foe.игрок(who, 32.0) != null) {
            return false;
        }
        BlockPos я = who.getBlockPos();
        return Where.подЗемлёй(мир, я) || я.getY() <= ш.вход().getY() - 3 && (ЗлойВШахте.вСвоёмХоде(ш, who) || мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, я.getX(), я.getZ()) > я.getY() + 2);
    }

    public static MobEntity злойУ(BoryaEntity who, BlockPos где, double r) {
        if (!ЗлойВШахте.свои(who)) {
            return null;
        }
        for (MobEntity м : who.враги().злые()) {
            if (!м.isAlive() || !who.враги().знает(м) || Fight.возьмётся(who, м) || !м.getBlockPos().isWithinDistance((Vec3i)где, r)) continue;
            return м;
        }
        return null;
    }

    static boolean вСвоёмХоде(СвояШахта ш, BoryaEntity who) {
        return ш.место(who.getBlockPos()) || ш.гдеЯ(who) >= 0 || ш.этажГде(who) >= 0;
    }

    private static boolean открыта(ServerWorld мир, BlockPos к) {
        return BehaviorMining.canChange(мир, к) && мир.getBlockState(к).getCollisionShape((BlockView)мир, к).isEmpty();
    }

    private static boolean пролезет(ServerWorld мир, BlockPos.Mutable к) {
        if (!ЗлойВШахте.открыта(мир, (BlockPos)к)) {
            return false;
        }
        int y = к.getY();
        boolean над = ЗлойВШахте.открыта(мир, (BlockPos)к.setY(y + 1));
        boolean под = над || ЗлойВШахте.открыта(мир, (BlockPos)к.setY(y - 1));
        к.setY(y);
        return под;
    }

    private static Поиск искать(ServerWorld мир, BoryaEntity who, Box цель, Set<Long> закрыто, int дальше, int неБольше, int шаговНеБольше) {
        BlockPos от = who.getBlockPos();
        HashSet<Long> цели = new HashSet<Long>();
        Box коробка = цель.contract(0.1);
        for (int x = MathHelper.floor((double)коробка.minX); x <= MathHelper.floor((double)коробка.maxX); ++x) {
            for (int y = MathHelper.floor((double)коробка.minY); y <= MathHelper.floor((double)коробка.maxY); ++y) {
                for (int z = MathHelper.floor((double)коробка.minZ); z <= MathHelper.floor((double)коробка.maxZ); ++z) {
                    цели.add(BlockPos.asLong((int)x, (int)y, (int)z));
                }
            }
        }
        int цx = MathHelper.floor((double)((цель.minX + цель.maxX) / 2.0));
        int цy = MathHelper.floor((double)цель.minY);
        int цz = MathHelper.floor((double)((цель.minZ + цель.maxZ) / 2.0));
        PriorityQueue<Узел> очередь = new PriorityQueue<Узел>();
        HashMap<Long, Long> откуда = new HashMap<Long, Long>();
        HashMap<Long, Integer> шаги = new HashMap<Long, Integer>();
        int номер = 0;
        for (BlockPos старт : new BlockPos[]{от, от.up()}) {
            long к = старт.asLong();
            if (закрыто.contains(к)) continue;
            шаги.put(к, 0);
            очередь.add(new Узел(Math.abs(старт.getX() - цx) + Math.abs(старт.getY() - цy) + Math.abs(старт.getZ() - цz), 0, к, номер++));
        }
        BlockPos.Mutable туда = new BlockPos.Mutable();
        int клеток = 0;
        boolean unknown = false;
        while (!очередь.isEmpty()) {
            Узел у = (Узел)очередь.poll();
            if (шаги.getOrDefault(у.где, Integer.MAX_VALUE) < у.шагов) continue;
            if (цели.contains(у.где)) {
                ArrayList<BlockPos> путь = new ArrayList<BlockPos>();
                Long к = у.где;
                while (к != null) {
                    путь.add(BlockPos.fromLong((long)к));
                    к = (Long)откуда.get(к);
                }
                Collections.reverse(путь);
                return new Поиск(Итог.ДА, путь);
            }
            if (клеток++ > неБольше) {
                return new Поиск(Итог.НЕ_ЗНАЮ, null);
            }
            int x = BlockPos.unpackLongX((long)у.где);
            int y = BlockPos.unpackLongY((long)у.где);
            int z = BlockPos.unpackLongZ((long)у.где);
            for (Direction d : Direction.values()) {
                int nx = x + d.getOffsetX();
                int ny = y + d.getOffsetY();
                int nz = z + d.getOffsetZ();
                if (Math.abs(nx - от.getX()) > дальше || Math.abs(ny - от.getY()) > дальше || Math.abs(nz - от.getZ()) > дальше) continue;
                long к = BlockPos.asLong((int)nx, (int)ny, (int)nz);
                if (у.шагов + 1 > шаговНеБольше || закрыто.contains(к) || шаги.getOrDefault(к, Integer.MAX_VALUE) <= у.шагов + 1) continue;
                туда.set(nx, ny, nz);
                if (!мир.isChunkLoaded(nx >> 4, nz >> 4)) {
                    unknown = true;
                    continue;
                }
                if (!цели.contains(к) && !ЗлойВШахте.пролезет(мир, туда)) continue;
                шаги.put(к, у.шагов + 1);
                откуда.put(к, у.где);
                очередь.add(new Узел(у.шагов + 1 + Math.abs(nx - цx) + Math.abs(ny - цy) + Math.abs(nz - цz), у.шагов + 1, к, номер++));
            }
        }
        return new Поиск(unknown ? Итог.НЕ_ЗНАЮ : Итог.НЕТ, null);
    }

    public static boolean заСтеной(BoryaEntity who, MobEntity м) {
        if (!Threat.present(who, м) || !ЗлойВШахте.свои(who)) return false;
        MineThreatMemory memory = who.mineThreatMemory();
        BlockPos from = who.getBlockPos(), target = м.getBlockPos();
        Boolean reachable = memory.cached(false, м.getUuid(), from, target, who.age);
        if (reachable != null) return !reachable;
        Итог итог = ЗлойВШахте.искать((ServerWorld)who.getWorld(), who, м.getBoundingBox(),
                Set.of(), 20, 15000, 40).итог;
        // An unknown/unloaded region is not proof of safety.
        memory.remember(false, м.getUuid(), from, target, who.age, итог != Итог.НЕТ);
        return итог == Итог.НЕТ;
    }

    private static int блоков(BoryaEntity who) {
        int всего = Moves.canLayWith(who.getMainHandStack()) ? who.getMainHandStack().getCount() : 0;
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack с = who.bag().getStack(i);
            if (!Moves.canLayWith(с)) continue;
            всего += с.getCount();
        }
        return всего;
    }

    private static List<BlockPos> сечение(ServerWorld мир, BlockPos клетка, Direction.Axis ось) {
        ArrayList<BlockPos> стена = new ArrayList<BlockPos>();
        HashSet<Long> было = new HashSet<Long>();
        стена.add(клетка.toImmutable());
        было.add(клетка.asLong());
        for (int i = 0; i < стена.size(); ++i) {
            for (Direction d : Direction.values()) {
                BlockPos рядом;
                if (d.getAxis() == ось || !было.add((рядом = ((BlockPos)стена.get(i)).offset(d)).asLong()) || !ЗлойВШахте.открыта(мир, рядом)) continue;
                стена.add(рядом);
                if (стена.size() <= 4) continue;
                return null;
            }
        }
        return стена;
    }

    private static List<BlockPos> стена(ServerWorld мир, BoryaEntity who, Box цель, int дальше, int неБольше, int шагов) {
        BlockPos с;
        Поиск путь = ЗлойВШахте.искать(мир, who, цель, Set.of(), дальше, неБольше, шагов);
        if (путь.итог == Итог.НЕТ) {
            return List.of();
        }
        if (путь.итог != Итог.ДА) {
            return null;
        }
        int есть = ЗлойВШахте.блоков(who);
        BlockPos я = who.getBlockPos();
        List<BlockPos> лучшая = null;
        for (int i = 2; i <= Math.min(путь.путь.size() - 2, 8); ++i) {
            BlockPos к = путь.путь.get(i);
            BlockPos пред = путь.путь.get(i - 1);
            Direction.Axis ось = к.getX() != пред.getX() ? Direction.Axis.X : (к.getY() != пред.getY() ? Direction.Axis.Y : Direction.Axis.Z);
            List<BlockPos> стена = ЗлойВШахте.сечение(мир, к, ось);
            if (стена == null || стена.size() > есть || лучшая != null && стена.size() >= лучшая.size()) continue;
            HashSet<Long> закрыто = new HashSet<Long>();
            boolean занято = false;
            for (BlockPos с2 : стена) {
                закрыто.add(с2.asLong());
                занято |= с2.equals(я) || с2.equals(я.up()) || !мир.getNonSpectatingEntities(LivingEntity.class, new Box(с2)).isEmpty();
            }
            if (занято || ЗлойВШахте.искать((ServerWorld)мир, (BoryaEntity)who, (Box)цель, закрыто, (int)дальше, (int)неБольше, (int)шагов).итог != Итог.НЕТ) continue;
            лучшая = стена;
            if (стена.size() <= 2) break;
        }
        if (лучшая == null) {
            return null;
        }
        лучшая.sort((а, б) -> Integer.compare(а.getY(), б.getY()));
        Placed твоё = Placed.of(мир);
        ArrayList<BlockPos> поставил = new ArrayList<BlockPos>();
        Iterator<BlockPos> iterator = лучшая.iterator();
        while (iterator.hasNext() && Burrow.поставить(who, мир, с = iterator.next())) {
            твоё.отметить(с);
            who.свояШахта().стена(с);
            поставил.add(с);
        }
        who.mineThreatMemory().invalidateReachability();
        return поставил.size() == лучшая.size() ? поставил : null;
    }

    public static boolean ходыЕсть(BoryaEntity who) {
        return !who.mineThreatMemory().passages().isEmpty();
    }

    static Лаз лаз(BoryaEntity who, ServerWorld мир) {
        BlockPos я = who.getBlockPos();
        ArrayList<Vec3d> злые = new ArrayList<Vec3d>();
        for (MobEntity м : who.враги().злые()) {
            if (!м.isAlive() || !who.враги().знает(м) || Fight.возьмётся(who, м) || !м.getBlockPos().isWithinDistance((Vec3i)я, 40.0)) continue;
            злые.add(м.getPos());
        }
        return new Лаз(мир, who, who.свояШахта(), я, who.mineThreatMemory().passages(), злые);
    }

    public static void ходЗлых(BoryaEntity who, ServerWorld мир, int камня) {
        СвояШахта ш = who.свояШахта();
        BlockPos я = who.getBlockPos();
        ArrayList<BlockPos> места = new ArrayList<BlockPos>();
        for (MobEntity м : who.враги().злые()) {
            if (!м.isAlive() || !who.враги().знает(м) || Fight.возьмётся(who, м) || !м.getBlockPos().isWithinDistance((Vec3i)я, 40.0)) continue;
            места.add(м.getBlockPos());
        }
        for (BlockPos о : ш.опасные()) {
            if (!о.isWithinDistance((Vec3i)я, 40.0)) continue;
            места.add(о);
        }
        HashSet<BlockPos> стенки = new HashSet<BlockPos>();
        ArrayList<ХодЗлого> ходы = new ArrayList<ХодЗлого>();
        int клеток = 0;
        int общих = 0;
        block2: for (BlockPos место : места) {
            for (ХодЗлого был : ходы) {
                if (!был.есть(место) && !был.есть(место.up())) continue;
                continue block2;
            }
            ХодЗлого ход = ХодЗлого.от(мир, место, я);
            if (ход.пуст()) continue;
            ходы.add(ход);
            if (ход.общий()) {
                ++общих;
                continue;
            }
            клеток += ход.клеток();
            ход.стенки(мир, камня, стенки);
        }
        boolean сменилось = стенки.size() != ш.неКопать().size();
        ш.запретить(стенки);
        who.mineThreatMemory().passages(ходы.stream().filter(ход -> !ход.общий()).toList());
        if (сменилось) {
            McFriend.LOGGER.info("Боря: своя шахта — ход злых: мест {}, ходов {} (в одном ходе со мной {}), клеток {}; камень у хода не ломаю: {} бл, держу {} бл; я в {}", new Object[]{места.size(), ходы.size(), общих, клеток, стенки.size(), камня, я.toShortString()});
        }
    }

    private static String имя(MobEntity м) {
        return м.getType().getName().getString();
    }

    private static String даль(BoryaEntity who, MobEntity м) {
        return String.format(Locale.ROOT, "%.1f", Float.valueOf(м.distanceTo((Entity)who)));
    }

    public static boolean заложить(BoryaEntity who, ServerWorld мир, MobEntity м) {
        if (!Threat.present(who, м) || who.getWorld() != мир || !ЗлойВШахте.свои(who)) {
            return false;
        }
        СвояШахта ш = who.свояШахта();
        Enemies враги = who.враги();
        if (враги.нацелился(who) == null && враги.стрелок(who) == null && (м.squaredDistanceTo((Entity)who) > 256.0 || ЗлойВШахте.заСтеной(who, м))) {
            ЗлойВШахте.отстали(who, мир, м);
            return true;
        }
        List<BlockPos> стена = ЗлойВШахте.стена(мир, who, м.getBoundingBox(), 20, 15000, 40);
        if (стена == null) {
            return false;
        }
        if (стена.isEmpty()) {
            McFriend.LOGGER.info("Боря: своя шахта — {} в {} бл до меня не достанет (прохода нет): не бегу; я в {}", new Object[]{ЗлойВШахте.имя(м), ЗлойВШахте.даль(who, м), who.getBlockPos().toShortString()});
            return true;
        }
        BlockPos где = м.getBlockPos();
        ш.опасно(где);
        ш.согнал(где, стена, мир.getTime());
        who.mineThreatMemory().invalidateReachability();
        McFriend.LOGGER.info("Боря: своя шахта — {} в {} бл, отбиться не могу: закладываю ход, блоков {}, в {}; злой в {}, я в {}", new Object[]{ЗлойВШахте.имя(м), ЗлойВШахте.даль(who, м), стена.size(), стена.get(0).toShortString(), где.toShortString(), who.getBlockPos().toShortString()});
        who.eyes().выходка(5, 1.0f);
        return true;
    }

    public static BlockPos кудаБежать(BoryaEntity who, ServerWorld мир, MobEntity м) {
        return ЗлойВШахте.кудаБежать(who, мир, м, false);
    }

    public static BlockPos кудаБежать(BoryaEntity who, ServerWorld мир, MobEntity м, boolean рядом) {
        if (!Threat.present(who, м) || who.getWorld() != мир || !ЗлойВШахте.свои(who)) {
            return null;
        }
        MineThreatMemory memory = who.mineThreatMemory();
        MineThreatMemory.Retreat было = memory.retreat;
        if (было != null && who.age < было.retryAt && (long)было.retryAt - who.age <= 200L) {
            return null;
        }
        СвояШахта ш = who.свояШахта();
        BlockPos я = who.getBlockPos();
        boolean стреляет = Enemies.стрелок(м) && м.isAlive() && м.canSee((Entity)who);
        boolean подСтрелами = рядом || стреляет;
        int последняя = ш.ступени().size() - 1;
        int этаж;
        ArrayList<BlockPos> места = new ArrayList<BlockPos>();
        if (!ЗлойВШахте.вСвоёмХоде(ш, who)) {
            BlockPos окно = ш.окно();
            if (окно != null) {
                этаж = ш.этажКлетки(окно);
                int w = ш.ступени().indexOf(окно);
                if (этаж >= 0 && ш.этаж(этаж).начат()) {
                    места.add(ш.этаж(этаж).площадка());
                }
                if (w >= 0) {
                    if (подСтрелами) {
                        места.add(ш.ступени().get(Math.max(0, w - 3)));
                        места.add(ш.ступени().get(Math.min(последняя, w + 3)));
                    }
                    места.add(ш.ступени().get(Math.max(0, w - 8)));
                    места.add(ш.ступени().get(Math.min(последняя, w + 8)));
                }
                места.add(окно);
            }
            места.add(ш.ступени().get(ш.ближняя(who)));
        } else {
            int k = ш.гдеЯ(who);
            int n = этаж = k < 0 ? ш.этажГде(who) : -1;
            if (k < 0) {
                int n2 = k = этаж >= 0 && ш.этаж(этаж).начат() ? ш.ступени().indexOf(ш.этаж(этаж).площадка()) : ш.ближняя(who);
            }
            if (k < 0) {
                return null;
            }
            if (подСтрелами) {
                места.add(ш.ступени().get(Math.max(0, k - 3)));
            }
            места.add(ш.ступени().get(Math.max(0, k - 8)));
            места.add(ш.ступени().get(Math.min(последняя, k + 8)));
            if (этаж >= 0 && ш.этаж(этаж).начат()) {
                места.add(ш.этаж(этаж).площадка());
            }
        }
        ХодЗлого ход = ХодЗлого.от(мир, м.getBlockPos(), я);
        BlockPos цель = null;
        int дальше = -1;
        block0: for (BlockPos место : места) {
            if (место.isWithinDistance((Vec3i)я, 2.5)) continue;
            Поиск путь = ЗлойВШахте.искать(мир, who, new Box(место).contract(0.2), Set.of(), 20, 15000, 40);
            if (путь.итог != Итог.ДА || подСтрелами && путь.путь.size() > 8) continue;
            for (int i = 0; i < путь.путь.size(); ++i) {
                int злому = ход.шагов(путь.путь.get(i));
                if (злому >= 0 && злому < i + 3) continue block0;
            }
            int злому = ход.шагов(место);
            int даль = злому < 0 ? Integer.MAX_VALUE : злому;
            if (даль <= дальше) continue;
            цель = место;
            дальше = даль;
        }
        if (цель == null) {
            if (стреляет) {
                McFriend.LOGGER.info("Боря: своя шахта — {} в {} бл видит меня и стреляет: своего хода рядом нет, не бегу, закрываюсь тут; я в {}", new Object[]{ЗлойВШахте.имя(м), ЗлойВШахте.даль(who, м), я.toShortString()});
            }
            return null;
        }
        McFriend.LOGGER.info(стреляет ? "Боря: своя шахта — {} в {} бл видит меня и стреляет: свой ход рядом — туда, к {}, и заложу за собой; я в {}" : (рядом ? "Боря: своя шахта — злых рядом несколько, ближний {} в {} бл: в пещеру не выхожу, отхожу в свой ход, к {}, и заложу за собой; я в {}" : "Боря: своя шахта — {} в {} бл, тут не заложить: отступаю в свой ход, к {}; я в {}"), new Object[]{ЗлойВШахте.имя(м), ЗлойВШахте.даль(who, м), цель.toShortString(), я.toShortString()});
        memory.retreat = new MineThreatMemory.Retreat(я, было == null ? 0 : было.failures);
        return цель;
    }

    public static boolean домойОтВхода(BoryaEntity who, ServerWorld мир, MobEntity м, BlockPos куда) {
        СвояШахта ш = who.свояШахта();
        if (!ш.есть() || !куда.isWithinDistance((Vec3i)ш.вход(), 2.5)) {
            return false;
        }
        СвояШахта.Поход п = ш.поход();
        if (п != null && п.шаг == СвояШахта.Шаг.ВНИЗ) {
            BlockPos где = м.getBlockPos();
            ш.опасно(где);
            ш.согнал(где, List.of(), мир.getTime());
        }
        McFriend.LOGGER.info("Боря: своя шахта — {} в {} бл, отступать по своей лестнице — до самого входа ({}): бегу домой, как на земле; я в {}", new Object[]{ЗлойВШахте.имя(м), ЗлойВШахте.даль(who, м), куда.toShortString(), who.getBlockPos().toShortString()});
        return true;
    }

    public static MobEntity многоЗлых(BoryaEntity who, ServerWorld мир) {
        if (!ЗлойВШахте.свои(who)) {
            return null;
        }
        ArrayList<MobEntity> рядом = new ArrayList<MobEntity>();
        for (MobEntity м2 : who.враги().злые()) {
            if (!ЗлойВШахте.вСчёт(who, мир, м2)) continue;
            рядом.add(м2);
        }
        if (рядом.size() < 2) {
            return null;
        }
        рядом.sort(Comparator.comparingDouble(м -> м.squaredDistanceTo((Entity)who)));
        return (MobEntity)рядом.get(0);
    }

    private static boolean вСчёт(BoryaEntity who, ServerWorld мир, MobEntity м) {
        return Threat.present(who, м) && who.враги().знает(м) && !Fight.возьмётся(who, м) && м.squaredDistanceTo((Entity)who) <= 256.0 && Where.подЗемлёй(мир, м.getBlockPos()) && ЗлойВШахте.дойдёт(who, мир, м);
    }

    public static int злыхРядом(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return 0;
        }
        ServerWorld мир = (ServerWorld)world;
        int сколько = 0;
        for (MobEntity м : who.враги().злые()) {
            if (!ЗлойВШахте.вСчёт(who, мир, м)) continue;
            ++сколько;
        }
        return сколько;
    }

    static boolean дойдёт(BoryaEntity who, ServerWorld мир, MobEntity м) {
        if (!Threat.present(who, м) || who.getWorld() != мир) return false;
        if (ПО_ВОЗДУХУ) {
            return !ЗлойВШахте.заСтеной(who, м);
        }
        if (Enemies.стрелок(м) && м.canSee((Entity)who)) {
            return true;
        }
        if (м instanceof SpiderEntity) {
            return !ЗлойВШахте.заСтеной(who, м);
        }
        MineThreatMemory memory = who.mineThreatMemory();
        BlockPos from = м.getBlockPos(), target = who.getBlockPos();
        Boolean known = memory.cached(true, м.getUuid(), from, target, who.age);
        if (known != null) return known;
        boolean да = ЗлойВШахте.пешком(мир, from, target);
        memory.remember(true, м.getUuid(), from, target, who.age, да);
        return да;
    }

    private static boolean стоять(ServerWorld мир, BlockPos.Mutable к) {
        int y = к.getY();
        boolean да = ЗлойВШахте.открыта(мир, (BlockPos)к) && ЗлойВШахте.открыта(мир, (BlockPos)к.setY(y + 1)) && !ЗлойВШахте.открыта(мир, (BlockPos)к.setY(y - 1));
        к.setY(y);
        return да;
    }

    private static boolean пешком(ServerWorld мир, BlockPos от, BlockPos цель) {
        if (!мир.isChunkLoaded(от.getX() >> 4, от.getZ() >> 4)
                || !мир.isChunkLoaded(цель.getX() >> 4, цель.getZ() >> 4)) return true;
        BlockPos.Mutable к = new BlockPos.Mutable();
        long старт = Long.MIN_VALUE;
        for (int dy = 0; dy <= 3 && старт == Long.MIN_VALUE; ++dy) {
            if (!ЗлойВШахте.стоять(мир, к.set(от.getX(), от.getY() - dy, от.getZ()))) continue;
            старт = к.asLong();
        }
        if (старт == Long.MIN_VALUE) {
            return false;
        }
        Long2IntOpenHashMap шаги = new Long2IntOpenHashMap();
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        шаги.defaultReturnValue(-1);
        шаги.put(старт, 0);
        очередь.enqueue(старт);
        boolean unknown = false;
        while (!очередь.isEmpty() && шаги.size() < 6000) {
            long тут = очередь.dequeueLong();
            int шагов = шаги.get(тут);
            int x = BlockPos.unpackLongX((long)тут);
            int y = BlockPos.unpackLongY((long)тут);
            int z = BlockPos.unpackLongZ((long)тут);
            if (Math.abs(x - цель.getX()) + Math.abs(z - цель.getZ()) <= 1 && Math.abs(y - цель.getY()) <= 1) {
                return true;
            }
            if (шагов >= 40) continue;
            boolean вверх = ЗлойВШахте.открыта(мир, (BlockPos)к.set(x, y + 2, z));
            block2: for (Direction d : Direction.Type.HORIZONTAL) {
                int nx = x + d.getOffsetX();
                int nz = z + d.getOffsetZ();
                if (Math.abs(nx - от.getX()) > 24 || Math.abs(nz - от.getZ()) > 24) continue;
                if (!мир.isChunkLoaded(nx >> 4, nz >> 4)) {
                    unknown = true;
                    continue;
                }
                if (вверх && ЗлойВШахте.стоять(мир, к.set(nx, y + 1, nz))) {
                    long туда = к.asLong();
                    if (шаги.containsKey(туда)) continue;
                    шаги.put(туда, шагов + 1);
                    очередь.enqueue(туда);
                    continue;
                }
                if (!ЗлойВШахте.открыта(мир, (BlockPos)к.set(nx, y, nz)) || !ЗлойВШахте.открыта(мир, (BlockPos)к.set(nx, y + 1, nz))) continue;
                for (int вниз = 0; вниз <= 8; ++вниз) {
                    if (ЗлойВШахте.открыта(мир, (BlockPos)к.set(nx, y - вниз - 1, nz))) continue;
                    long туда = BlockPos.asLong((int)nx, (int)(y - вниз), (int)nz);
                    if (шаги.containsKey(туда)) continue block2;
                    шаги.put(туда, шагов + 1);
                    очередь.enqueue(туда);
                    continue block2;
                }
            }
        }
        return unknown || !очередь.isEmpty();
    }

    public static void неДобежал(BoryaEntity who, BlockPos куда) {
        MineThreatMemory.Retreat было = who.mineThreatMemory().retreat;
        if (было == null || куда == null) {
            return;
        }
        BlockPos я = who.getBlockPos();
        boolean наМесте = я.isWithinDistance(было.start, 1.5);
        if (!наМесте && куда.isWithinDistance((Vec3i)я, 2.5)) {
            было.failures = 0;
            return;
        }
        if (наМесте || ++было.failures >= 3) {
            было.failures = 0;
            было.retryAt = who.age + 200;
            McFriend.LOGGER.info("Боря: своя шахта — отступить не вышло ({}), до точки {} далеко: не отступаю, коробка тут; я в {}", new Object[]{наМесте ? "дороги бегом нет" : "не дошёл который раз", куда.toShortString(), я.toShortString()});
        }
    }

    public static boolean наБегу(BoryaEntity who, ServerWorld мир, MobEntity моб) {
        boolean рядом;
        MobEntity от;
        if (!ЗлойВШахте.свои(who)) {
            return false;
        }
        СвояШахта ш = who.свояШахта();
        Enemies враги = who.враги();
        MobEntity гонится = враги.нацелился(who);
        MobEntity mobEntity = от = гонится != null ? гонится : моб;
        if (who.age % 5 == 0 && от != null && от.isAlive() && ЗлойВШахте.заложить(who, мир, от)) {
            ш.спокойноС(-1L);
            return true;
        }
        boolean bl = рядом = моб != null && моб.isAlive() && моб.squaredDistanceTo((Entity)who) <= 100.0 && !ЗлойВШахте.заСтеной(who, моб);
        if (гонится != null || рядом || who.ранен() && враги.ближний(who, 16.0) != null) {
            ш.спокойноС(-1L);
            return false;
        }
        long сейчас = мир.getTime();
        if (ш.спокойноС() < 0L) {
            ш.спокойноС(сейчас);
        }
        if (сейчас - ш.спокойноС() < 40L) {
            return false;
        }
        ш.спокойноС(-1L);
        ЗлойВШахте.отстали(who, мир, моб);
        return true;
    }

    private static void отстали(BoryaEntity who, ServerWorld мир, MobEntity м) {
        List<BlockPos> стена;
        СвояШахта ш = who.свояШахта();
        if (м == null) {
            McFriend.LOGGER.info("Боря: своя шахта — за мной никто не гонится: останавливаюсь; я в {}", who.getBlockPos().toShortString());
            return;
        }
        BlockPos где = м.getBlockPos();
        List<BlockPos> list = стена = м.isAlive() ? ЗлойВШахте.стена(мир, who, м.getBoundingBox(), 40, 20000, 80) : null;
        if (стена != null && !стена.isEmpty()) {
            who.mineThreatMemory().invalidateReachability();
        }
        ш.опасно(где);
        ш.согнал(где, стена, мир.getTime());
        McFriend.LOGGER.info("Боря: своя шахта — {} отстал (до него {} бл): останавливаюсь, туда больше не пойду; {}; злой в {}, я в {}", new Object[]{ЗлойВШахте.имя(м), ЗлойВШахте.даль(who, м), стена == null ? "ход за собой заложить не вышло" : (стена.isEmpty() ? "прохода ко мне и так нет" : "ход за собой заложил, блоков " + стена.size()), где.toShortString(), who.getBlockPos().toShortString()});
    }

    public static boolean изКоробкиНаверх(BoryaEntity who, ServerWorld мир, boolean тихо) {
        if (!ЗлойВШахте.свои(who)) {
            return false;
        }
        СвояШахта ш = who.свояШахта();
        long сейчас = мир.getTime();
        if (ш.коробкаС() < 0L || сейчас - ш.коробкаВидел() > 40L) {
            ш.коробкаС(сейчас);
        }
        ш.коробкаВидел(сейчас);
        if (тихо || сейчас - ш.коробкаС() < 600L) {
            return false;
        }
        СвояШахта.Поход п = ш.поход();
        ш.коробкаС(-1L);
        ш.опасно(who.getBlockPos());
        if (п.бросил.isEmpty()) {
            п.бросил = "злые";
        }
        п.шаг = СвояШахта.Шаг.НАВЕРХ;
        ш.наверхСам(true);
        McFriend.LOGGER.info("Боря: своя шахта — {} с в коробке, злые не уходят: выкапываюсь наверх и домой; руды {} из {} ({}/{}/{}), я в {}", new Object[]{30L, п.всего(), п.норма, п.добыто[0], п.добыто[1], п.добыто[2], who.getBlockPos().toShortString()});
        return true;
    }

    private record Узел(int оценка, int шагов, long где, int номер) implements Comparable<Узел>
    {
        @Override
        public int compareTo(Узел другой) {
            return this.оценка != другой.оценка ? Integer.compare(this.оценка, другой.оценка) : Integer.compare(this.номер, другой.номер);
        }
    }

    private record Поиск(Итог итог, List<BlockPos> путь) {
    }

    private static enum Итог {
        ДА,
        НЕТ,
        НЕ_ЗНАЮ;

    }
}

