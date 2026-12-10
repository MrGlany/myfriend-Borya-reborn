/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Objects;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.donila.friend.home.Zones;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Язык;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class HomeEvents {
    public static final String ОБУСТРАИВАЕТ = "дом обустраивает";
    public static final String ПОЧТИ_ДОМ = "дом почти";
    public static final String СТАЛ_ДОМ = "дом стал";
    public static final int ДАЛЬ_БОРИ = 32;
    public static final long ОКНО = 2400L;
    public static final int НУЖНО_БЛОКОВ = 20;
    public static final double ПОРОГ_ВЕЩИ = 0.35;
    public static final double ПОРОГ_ПОЧТИ = 0.65;
    public static final long ПОСЛЕ_ПРЕДЫДУЩЕГО = 6000L;
    public static final long ОТЛОЖИТЬ = 1200L;
    public static final long ПЕРЕРЫВ = 12000L;
    private static final double ТОТ_ЖЕ = 4.0;
    public static final int У_ПОСТРОЙКИ = 3;
    private final List<Место> места = new ArrayList<Место>();
    private final List<double[]> выше = new ArrayList<double[]>();
    private final List<double[]> домом = new ArrayList<double[]>();
    private long последнее = -4611686018427387904L;
    private Ждёт ждёт;
    private Пункт пункт;
    private Как было;
    private Set<String> метки = Set.of();
    private String последняя;
    private Сказано звучит;
    static final String СВОЙ_В_ДЕРЕВНЕ = "свой в деревне";
    static final int У_ДЕРЕВНИ = 16;

    public Как было() {
        return this.было;
    }

    public Пункт пункт() {
        return this.пункт;
    }

    public Set<String> метки() {
        return this.метки;
    }

    public boolean ждёт() {
        return this.ждёт != null;
    }

    /** Opaque identity of this physical visit, stable across equivalent assessments. */
    public Object visitToken() {
        return this.ждёт;
    }

    public boolean тыУПостройки(PlayerEntity ты) {
        return this.ждёт != null && ты != null && HomeEvents.у(this.ждёт.зона(), ты);
    }

    private static boolean у(Zones.Зона з, PlayerEntity ты) {
        return ты.getY() >= (double)(з.низ() - 3) && ты.getY() <= (double)(з.верх() + 3) && HomeGuess.рядом(з, ты.getX(), ты.getZ(), 3);
    }

    public Zones.Зона зона() {
        return this.ждёт == null ? null : this.ждёт.зона();
    }

    public boolean тыВДоме(PlayerEntity ты) {
        if (this.ждёт == null || ты == null) {
            return false;
        }
        Zones.Зона з = this.ждёт.зона();
        return ты.getY() >= (double)(з.низ() - 1) && ты.getY() <= (double)(з.верх() + 1) && HomeGuess.внутри(з, ты.getX(), ты.getZ());
    }

    public boolean отложена(long сейчас) {
        return this.ждёт != null && сейчас - this.ждёт.место().отложено < 1200L;
    }

    public void отложить(long сейчас) {
        if (this.ждёт != null) {
            this.ждёт.место().отложено = сейчас;
        }
    }

    public Сказано приготовить(BoryaEntity who) {
        if (this.ждёт == null) {
            return null;
        }
        Ждёт ж = this.ждёт;
        Prepared prepared = HomeEvents.фраза(who, ж);
        List<Вещь> вещи = prepared.phrase().наВещи() ? HomeEvents.новыеВещи(who.getWorld(), ж.зона(), ж.место(), who.getEyePos()) : List.of();
        return new Сказано(prepared, вещи, ж.место(), ж.пункт());
    }

    public String готовая() {
        if (this.ждёт == null || this.ждёт.место().готова == null
                || this.ждёт.место().готова.point() != this.ждёт.пункт()) {
            return null;
        }
        return this.ждёт.место().готова.phrase().текст();
    }

    public String сказаноПоследним() {
        return this.последняя;
    }

    public void говорит(Сказано сказано) {
        this.звучит = сказано;
    }

    public void договорил() {
        this.звучит = null;
    }

    public int новыхВещей(World level) {
        return this.ждёт == null ? -1 : HomeEvents.новыеВещи(level, this.ждёт.зона(), this.ждёт.место(), Vec3d.ZERO).size();
    }

    private record Prepared(Пункт point, UUID owner, String language, Set<String> tags, Lines.Фраза phrase) {
        boolean matches(Ждёт pending, UUID actualOwner, String actualLanguage) {
            return point == pending.пункт() && Objects.equals(owner, actualOwner)
                    && language.equals(actualLanguage) && tags.equals(pending.метки());
        }
    }

    private static Prepared фраза(BoryaEntity who, Ждёт ж) {
        Место м = ж.место();
        String language = who.dialogueLanguage();
        UUID owner = who.хозяин();
        if (м.готова == null || !м.готова.matches(ж, owner, language)) {
            try (var scope = Язык.scope(language)) {
                Lines.Фраза phrase = ж.пункт() == Пункт.НАЧАЛ && ж.метки().contains(СВОЙ_В_ДЕРЕВНЕ)
                        ? Lines.про(ж.пункт().файл, who, who.met(), who.getRandom(), ж.метки(), Set.of(СВОЙ_В_ДЕРЕВНЕ))
                        : Lines.про(ж.пункт().файл, who, who.met(), who.getRandom(), ж.метки());
                м.готова = new Prepared(ж.пункт(), owner, language, Set.copyOf(ж.метки()), phrase);
            }
        }
        return м.готова;
    }

    /** Discard transient targets on owner change without erasing milestone history. */
    public void clearPending() {
        this.ждёт = null;
        this.выше.clear();
        this.домом.clear();
        for (Место place : this.места) place.готова = null;
    }

    public void сбросить() {
        this.последнее = -4611686018427387904L;
        this.места.clear();
        this.выше.clear();
        this.домом.clear();
        this.ждёт = null;
        this.пункт = null;
        this.было = null;
        this.метки = Set.of();
        this.последняя = null;
        this.звучит = null;
    }

    public void проверить(BoryaEntity who, ServerPlayerEntity игрок, List<HomeGuess.Оценка> рядом) {
        if (игрок == null || !who.мой(игрок) || !игрок.isAlive() || игрок.isSpectator() || игрок.getWorld() != who.getWorld()) return;
        ServerWorld мир = игрок.getServerWorld();
        long сейчас = мир.getTime();
        ArrayList<double[]> прошлые = new ArrayList<double[]>(this.выше);
        ArrayList<double[]> былиДомом = new ArrayList<double[]>(this.домом);
        this.выше.clear();
        this.домом.clear();
        for (HomeGuess.Оценка о : рядом) {
            if (о.вероятность() >= 0.65) {
                this.выше.add(HomeEvents.середина(о));
            }
            if (this.ступень(о) != HomeGuess.Ступень.ДОМ) continue;
            this.домом.add(HomeEvents.середина(о));
        }
        if (!this.пунктПервый(who, мир, рядом, сейчас)) {
            this.пунктВторой(who, мир, рядом, прошлые, сейчас);
            this.пунктТретий(who, мир, рядом, былиДомом, сейчас);
        }
        this.вОчередь(игрок, рядом, сейчас);
    }

    private boolean пунктПервый(BoryaEntity who, ServerWorld мир, List<HomeGuess.Оценка> рядом, long сейчас) {
        if (сейчас - this.последнее < 12000L) {
            return false;
        }
        List<BlockPos> свежие = Placed.of(мир).свежие(who.getBlockPos(), 32, сейчас - 2400L);
        if (свежие.isEmpty()) {
            return false;
        }
        for (BlockPos p : свежие) {
            Как как;
            HomeGuess.Оценка о;
            // A recent placement can outlive its loaded chunk; never load it for a remark.
            if (мир.isOutOfHeightLimit(p) || мир.getChunkManager().getWorldChunk(p.getX() >> 4, p.getZ() >> 4, false) == null) continue;
            BlockState state = мир.getBlockState(p);
            if (!HomeEvents.вещь(state) || (о = HomeEvents.зона(рядом, p)) == null || !о.есть(HomeGuess.Улика.КОРОБКА) || о.вероятность() < 0.35 || о.признаки().природные() < 0.5f || this.место(о) != null || HomeEvents.другойДом(who, о)) continue;
            float чужие = о.признаки().чужие();
            float природа = о.признаки().природные() - чужие;
            Structures.Постройка постройка = Structures.какая(мир, p);
            LinkedHashSet<String> метки = new LinkedHashSet<String>();
            if (постройка != null) {
                как = Как.ЧУЖОЙ;
                метки.addAll(постройка.метки());
            } else if (природа >= 0.5f) {
                как = Как.ПЕЩЕРА;
            } else {
                if (!(чужие >= 0.5f)) continue;
                как = Как.ЧУЖОЙ;
                метки.add("чужая постройка");
            }
            this.событие(who, о, как, метки, сейчас, String.format(Locale.ROOT, "поставил %s%s; стены: природа %.0f%%, чужое %.0f%%", state.getBlock().getName().getString(), постройка == null || постройка.часть().isEmpty() ? "" : "; часть " + постройка.часть(), Float.valueOf(природа * 100.0f), Float.valueOf(чужие * 100.0f)));
            return true;
        }
        for (HomeGuess.Оценка о : рядом) {
            if (this.место(о) != null || HomeEvents.другойДом(who, о)) continue;
            int свежих = 0;
            for (BlockPos p : свежие) {
                if (!HomeEvents.внутри(о, p)) continue;
                ++свежих;
            }
            if (свежих < 20 || свежих * 2 < о.зона().клеток()) continue;
            this.событие(who, о, Как.СТРОИТ, HomeEvents.своё(мир, о), сейчас, String.format(Locale.ROOT, "%d свежих из %d", свежих, о.зона().клеток()));
            return true;
        }
        return false;
    }

    private void пунктВторой(BoryaEntity who, ServerWorld мир, List<HomeGuess.Оценка> рядом, List<double[]> прошлые, long сейчас) {
        for (HomeGuess.Оценка о : рядом) {
            if (о.вероятность() < 0.65 || !HomeEvents.держалось(прошлые, о) || HomeEvents.другойДом(who, о)) continue;
            Место м = this.место(о);
            if (м == null) {
                if (сейчас - this.последнее < 12000L) continue;
                LinkedHashSet<String> постройка = new LinkedHashSet<String>();
                Как как = HomeEvents.какУстроено(мир, о, постройка);
                м = this.событие(who, о, как, постройка, сейчас, String.format(Locale.ROOT, "место уже %.0f%%, а пункт 1 про него не звучал", о.вероятность() * 100.0));
            }
            if (м.положен[Пункт.ПОЧТИ.ordinal()]) continue;
            м.положен[Пункт.ПОЧТИ.ordinal()] = true;
            LinkedHashSet<String> метки = new LinkedHashSet<String>(м.метки);
            метки.add(о.ступень().слово);
            this.метки = Collections.unmodifiableSet(метки);
            who.diary().write(сейчас, ПОЧТИ_ДОМ, String.join((CharSequence)", ", метки), "", 1, "", String.format(Locale.ROOT, "%.0f%%, у %.0f %.0f", о.вероятность() * 100.0, м.x, м.z));
            return;
        }
    }

    private void пунктТретий(BoryaEntity who, ServerWorld мир, List<HomeGuess.Оценка> рядом, List<double[]> былиДомом, long сейчас) {
        for (HomeGuess.Оценка о : рядом) {
            if (!HomeEvents.держалось(this.домом, о) || !HomeEvents.держалось(былиДомом, о) || HomeEvents.другойДом(who, о)) continue;
            Место м = this.место(о);
            if (м == null) {
                if (сейчас - this.последнее < 12000L) continue;
                LinkedHashSet<String> постройка = new LinkedHashSet<String>();
                Как как = HomeEvents.какУстроено(мир, о, постройка);
                м = this.событие(who, о, как, постройка, сейчас, String.format(Locale.ROOT, "место уже дом, %.0f%%, а пункт 1 про него не звучал", о.вероятность() * 100.0));
            }
            if (м.положен[Пункт.ДОМ.ordinal()]) continue;
            LinkedHashSet<String> метки = new LinkedHashSet<String>(м.метки);
            метки.add(о.ступень().слово);
            String где = String.format(Locale.ROOT, "%.0f%%, у %.0f %.0f", о.вероятность() * 100.0, м.x, м.z);
            if (!м.положен[Пункт.ПОЧТИ.ordinal()]) {
                м.положен[Пункт.ПОЧТИ.ordinal()] = true;
                who.diary().write(сейчас, ПОЧТИ_ДОМ, String.join((CharSequence)", ", метки), "", 1, "", где + ", вместе с пунктом 3");
            }
            м.положен[Пункт.ДОМ.ordinal()] = true;
            this.метки = Collections.unmodifiableSet(метки);
            who.diary().write(сейчас, СТАЛ_ДОМ, String.join((CharSequence)", ", метки), "", 1, "", где);
            return;
        }
    }

    private HomeGuess.Ступень ступень(HomeGuess.Оценка о) {
        Место м = this.место(о);
        if (м == null) {
            return о.ступень();
        }
        м.ступень = HomeGuess.ступень(о.вероятность(), м.ступень);
        return м.ступень;
    }

    private static boolean держалось(List<double[]> прошлые, HomeGuess.Оценка о) {
        double[] с = HomeEvents.середина(о);
        for (double[] было : прошлые) {
            if (!(Math.hypot(было[0] - с[0], было[1] - с[1]) <= 4.0) && !HomeGuess.внутри(о.зона(), было[0], было[1])) continue;
            return true;
        }
        return false;
    }

    private static Set<String> своё(ServerWorld мир, HomeGuess.Оценка о) {
        LinkedHashSet<String> метки = new LinkedHashSet<String>();
        double[] с = HomeEvents.середина(о);
        BlockPos где = BlockPos.ofFloored((double)с[0], (double)о.зона().низ(), (double)с[1]);
        Structures.Постройка игры = Structures.какая(мир, где);
        if (игры != null && игры.метки().contains("деревня") || мир.isNearOccupiedPointOfInterest(где) || Structures.уДеревни(мир, где, 16)) {
            метки.add(СВОЙ_В_ДЕРЕВНЕ);
        }
        return метки;
    }

    private static Как какУстроено(ServerWorld мир, HomeGuess.Оценка о, Set<String> постройка) {
        double[] с = HomeEvents.середина(о);
        Structures.Постройка игры = Structures.какая(мир, BlockPos.ofFloored((double)с[0], (double)о.зона().низ(), (double)с[1]));
        if (игры != null) {
            if (о.признаки().природные() < 0.5f) {
                постройка.addAll(HomeEvents.своё(мир, о));
                return Как.СТРОИТ;
            }
            постройка.addAll(игры.метки());
            return Как.ЧУЖОЙ;
        }
        float чужие = о.признаки().чужие();
        if (о.признаки().природные() - чужие >= 0.5f) {
            return Как.ПЕЩЕРА;
        }
        if (чужие >= 0.5f) {
            постройка.add("чужая постройка");
            return Как.ЧУЖОЙ;
        }
        return Как.СТРОИТ;
    }

    private void вОчередь(ServerPlayerEntity игрок, List<HomeGuess.Оценка> рядом, long сейчас) {
        HomeGuess.Оценка выбрал = null;
        Место место = null;
        Пункт какой = null;
        boolean тамТы = false;
        HomeGuess.Оценка incumbent = null;
        for (HomeGuess.Оценка о : рядом) {
            Пункт п;
            Место м = this.место(о);
            Пункт пункт = п = м == null ? null : м.следующий(сейчас);
            if (п == null) continue;
            boolean ты = HomeEvents.у(о.зона(), (PlayerEntity)игрок);
            if (this.ждёт != null && this.ждёт.место() == м && this.ждёт.пункт() == п
                    && (incumbent == null || ты && !HomeEvents.у(incumbent.зона(), игрок))) {
                incumbent = о;
            }
            if (выбрал != null && (!ты || тамТы)) continue;
            выбрал = о;
            место = м;
            какой = п;
            тамТы = ты;
        }
        if (выбрал == null) {
            // Keep the persistent milestone, not a stale physical visit target.
            this.ждёт = null;
            return;
        }
        // Retain a preferred incumbent only if it still has a fresh assessment.
        if (incumbent != null && this.ждёт.место() != место
                && (!тамТы || HomeEvents.у(incumbent.зона(), игрок))) {
            выбрал = incumbent;
            место = this.ждёт.место();
            какой = this.ждёт.пункт();
        }
        LinkedHashSet<String> метки = new LinkedHashSet<String>(место.метки);
        if (место.метки.contains(Как.ЧУЖОЙ.слово) && выбрал.признаки().природные() < 0.5f) {
            метки = new LinkedHashSet<>();
            метки.add(Как.СТРОИТ.слово);
            метки.addAll(HomeEvents.своё(игрок.getServerWorld(), выбрал));
        }
        метки.add(выбрал.ступень().слово);
        // Recreated hull arrays alone are not a change of destination or event.
        if (this.ждёт == null || this.ждёт.место() != место || this.ждёт.пункт() != какой
                || !this.ждёт.метки().equals(метки) || !this.ждёт.зона().sameGeometry(выбрал.зона())) {
            this.ждёт = new Ждёт(какой, Collections.unmodifiableSet(метки), выбрал.зона(), место);
        }
        this.пункт = какой;
    }

    public Сказано сказатьТебе(BoryaEntity who, Object чья) {
        if (this.ждёт == null) {
            return null;
        }
        Ждёт ж = this.ждёт;
        this.ждёт = null;
        ж.место().сказан[ж.пункт().ordinal()] = who.getWorld().getTime();
        Prepared prepared = HomeEvents.фраза(who, ж);
        Lines.Фраза фраза = prepared.phrase();
        ж.место().готова = null;
        List<Вещь> вещи = фраза.наВещи() ? HomeEvents.новыеВещи(who.getWorld(), ж.зона(), ж.место(), who.getEyePos()) : List.of();
        McFriend.LOGGER.info("Боря: дом — {}{} — {}{}", new Object[]{String.join((CharSequence)", ", ж.метки()), ж.пункт() == Пункт.ПОЧТИ ? " (почти дом)" : (ж.пункт() == Пункт.ДОМ ? " (стало домом)" : ""), фраза.куски().isEmpty() ? "реплики нет, молчит" : "«" + фраза.текст() + "»", фраза.наВещи() ? "; новых вещей " + вещи.size() : ""});
        who.bubble().сказатьСЛицом(фраза, чья);
        this.последняя = фраза.текст();
        return new Сказано(prepared, вещи, ж.место(), ж.пункт());
    }

    private Место событие(BoryaEntity who, HomeGuess.Оценка о, Как как, Set<String> постройка, long сейчас, String почему) {
        LinkedHashSet<String> своё = new LinkedHashSet<String>();
        своё.add(как.слово);
        своё.addAll(постройка);
        LinkedHashSet<String> метки = new LinkedHashSet<String>(своё);
        метки.add(о.ступень().слово);
        double[] середина = HomeEvents.середина(о);
        Место м = new Место(середина[0], середина[1], Collections.unmodifiableSet(своё));
        м.положен[Пункт.НАЧАЛ.ordinal()] = true;
        м.ступень = о.ступень();
        this.места.add(м);
        this.последнее = сейчас;
        this.было = как;
        this.метки = Collections.unmodifiableSet(метки);
        who.diary().write(сейчас, ОБУСТРАИВАЕТ, String.join((CharSequence)", ", метки), "", 1, "", String.format(Locale.ROOT, "%s, у %.0f %.0f", почему, середина[0], середина[1]));
        return м;
    }

    private Место место(HomeGuess.Оценка о) {
        double[] с = HomeEvents.середина(о);
        for (Место м : this.места) {
            if (!(Math.hypot(м.x - с[0], м.z - с[1]) <= 4.0) && !HomeGuess.внутри(о.зона(), м.x, м.z)) continue;
            return м;
        }
        return null;
    }

    private static boolean другойДом(BoryaEntity who, HomeGuess.Оценка о) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) {
            return false;
        }
        double[] с = HomeEvents.середина(о);
        return Math.hypot(дом.x() - с[0], дом.z() - с[1]) > 4.0 && !HomeGuess.внутри(о.зона(), дом.x(), дом.z());
    }

    private static List<Вещь> новыеВещи(World level, Zones.Зона з, Место место, Vec3d глаза) {
        if (!(level instanceof ServerWorld)) {
            return List.of();
        }
        ServerWorld мир = (ServerWorld)level;
        Placed отметки = Placed.of(мир);
        LinkedHashMap<Long, BlockState> клетки = new LinkedHashMap<Long, BlockState>();
        double x0 = Double.MAX_VALUE;
        double x1 = -1.7976931348623157E308;
        double z0 = Double.MAX_VALUE;
        double z1 = -1.7976931348623157E308;
        for (int i = 0; i < з.x().length; ++i) {
            x0 = Math.min(x0, з.x()[i]);
            x1 = Math.max(x1, з.x()[i]);
            z0 = Math.min(z0, з.z()[i]);
            z1 = Math.max(z1, з.z()[i]);
        }
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int y = з.низ(); y < з.верх(); ++y) {
            int x = (int)Math.floor(x0);
            while ((double)x < Math.ceil(x1)) {
                int z = (int)Math.floor(z0);
                while ((double)z < Math.ceil(z1)) {
                    if (HomeGuess.внутри(з, (double)x + 0.5, (double)z + 0.5)) {
                        BlockState s;
                        p.set(x, y, z);
                        if (отметки.есть((BlockPos)p) && !мир.isOutOfHeightLimit(p)
                                && мир.getChunkManager().getWorldChunk(x >> 4, z >> 4, false) != null
                                && HomeEvents.дляОсмотра(s = мир.getBlockState((BlockPos)p))) {
                            клетки.put(p.asLong(), s);
                        }
                    }
                    ++z;
                }
                ++x;
            }
        }
        ArrayList<Вещь> вещи = new ArrayList<Вещь>();
        HashSet<Long> взяты = new HashSet<Long>();
        for (Map.Entry к : клетки.entrySet()) {
            if (!взяты.add((Long)к.getKey())) continue;
            Block блок = ((BlockState)к.getValue()).getBlock();
            ArrayList<Long> своя = new ArrayList<Long>();
            ArrayDeque<Long> очередь = new ArrayDeque<Long>();
            своя.add((Long)к.getKey());
            очередь.add((Long)к.getKey());
            while (!очередь.isEmpty()) {
                BlockPos тут = BlockPos.fromLong((long)((Long)очередь.poll()));
                for (Direction сторона : Direction.values()) {
                    long рядом = тут.offset(сторона).asLong();
                    BlockState там = (BlockState)клетки.get(рядом);
                    if (там == null || там.getBlock() != блок || !взяты.add(рядом)) continue;
                    своя.add(рядом);
                    очередь.add(рядом);
                }
            }
            int знак = HomeEvents.знак(блок);
            long[] где = new long[своя.size()];
            double sx = 0.0;
            double sy = 0.0;
            double sz = 0.0;
            boolean новая = false;
            for (int i = 0; i < где.length; ++i) {
                где[i] = (Long)своя.get(i);
                BlockPos клетка = BlockPos.fromLong((long)где[i]);
                sx += (double)клетка.getX() + 0.5;
                sy += (double)клетка.getY() + 0.5;
                sz += (double)клетка.getZ() + 0.5;
                Integer был = место.осмотрено.get(где[i]);
                новая |= был == null || был != знак;
            }
            if (!новая) continue;
            вещи.add(new Вещь(new Vec3d(sx / (double)где.length, sy / (double)где.length, sz / (double)где.length), где, знак));
        }
        вещи.sort(Comparator.comparingDouble(в -> в.где().squaredDistanceTo(глаза)));
        return вещи;
    }

    private static boolean дляОсмотра(BlockState s) {
        if (s.isIn(BlockTags.WOOL_CARPETS)) {
            return false;
        }
        return HomeGuess.мебель(s) || s.getBlock() instanceof DoorBlock || s.getLuminance() > 0;
    }

    private static int знак(Block блок) {
        return Registries.BLOCK.getId(блок).toString().hashCode();
    }

    public void save(NbtCompound tag) {
        NbtCompound с = new NbtCompound();
        NbtList список = new NbtList();
        for (Место м : this.места) {
            NbtCompound точка = new NbtCompound();
            точка.putDouble("x", м.x);
            точка.putDouble("z", м.z);
            NbtList метки = new NbtList();
            for (String метка : м.метки) {
                метки.add(NbtString.of((String)метка));
            }
            точка.put("метки", (NbtElement)метки);
            byte[] положен = new byte[м.положен.length];
            for (int i = 0; i < положен.length; ++i) {
                положен[i] = (byte)(м.положен[i] ? 1 : 0);
            }
            точка.putByteArray("положен", положен);
            long[] сказан = (long[])м.сказан.clone();
            if (this.звучит != null && this.звучит.место == м) {
                сказан[this.звучит.пункт.ordinal()] = -1L;
            }
            точка.putLongArray("сказан", сказан);
            long[] клетки = new long[м.осмотрено.size()];
            int[] знаки = new int[клетки.length];
            int k = 0;
            for (Map.Entry<Long, Integer> о : м.осмотрено.entrySet()) {
                клетки[k] = о.getKey();
                знаки[k] = о.getValue();
                ++k;
            }
            точка.putLongArray("осмотрено", клетки);
            точка.putIntArray("знаки", знаки);
            точка.putLong("отложено", м.отложено);
            точка.putByte("ступень", (byte)(м.ступень == null ? -1 : м.ступень.ordinal()));
            список.add(точка);
        }
        с.put("места", (NbtElement)список);
        с.putLong("последнее", this.последнее);
        tag.put("СобытияДома", (NbtElement)с);
    }

    public void load(NbtCompound tag, long сейчас) {
        this.сбросить();
        if (!tag.contains("СобытияДома")) {
            return;
        }
        NbtCompound с = tag.getCompound("СобытияДома");
        NbtList прежние = с.getList("объявлено", 10);
        for (int i = 0; i < прежние.size(); ++i) {
            NbtCompound точка = прежние.getCompound(i);
            if (!validLocation(точка)) continue;
            Место м = new Место(точка.getDouble("x"), точка.getDouble("z"), Set.of());
            м.положен[Пункт.НАЧАЛ.ordinal()] = true;
            м.сказан[Пункт.НАЧАЛ.ordinal()] = сейчас;
            this.места.add(м);
        }
        NbtList список = с.getList("места", 10);
        for (int i = 0; i < список.size(); ++i) {
            NbtCompound точка = список.getCompound(i);
            if (!validLocation(точка)) continue;
            NbtList метки = точка.getList("метки", 8);
            LinkedHashSet<String> своё = new LinkedHashSet<String>();
            for (int k = 0; k < метки.size(); ++k) {
                своё.add(метки.getString(k));
            }
            Место м = new Место(точка.getDouble("x"), точка.getDouble("z"), Collections.unmodifiableSet(своё));
            if (точка.contains("положен")) {
                int ступень;
                byte[] положен = точка.getByteArray("положен");
                long[] сказан = точка.getLongArray("сказан");
                for (int k = 0; k < м.положен.length; ++k) {
                    м.положен[k] = k < положен.length && положен[k] != 0;
                    м.сказан[k] = k < сказан.length && сказан[k] >= 0L ? Math.min(сказан[k], сейчас) : -1L;
                }
                long[] клетки = точка.getLongArray("осмотрено");
                int[] знаки = точка.getIntArray("знаки");
                for (int k = 0; k < клетки.length && k < знаки.length; ++k) {
                    м.осмотрено.put(клетки[k], знаки[k]);
                }
                if (точка.contains("отложено")) {
                    м.отложено = Math.min(точка.getLong("отложено"), сейчас);
                }
                int n = ступень = точка.contains("ступень") ? (int)точка.getByte("ступень") : -1;
                if (ступень >= 0 && ступень < HomeGuess.Ступень.values().length) {
                    м.ступень = HomeGuess.Ступень.values()[ступень];
                }
            } else {
                long когда = точка.getLong("первыйДосказан");
                м.положен[Пункт.НАЧАЛ.ordinal()] = true;
                long l = м.сказан[Пункт.НАЧАЛ.ordinal()] = когда < 0L ? -1L : Math.min(когда, сейчас);
                if (точка.getBoolean("почти")) {
                    м.положен[Пункт.ПОЧТИ.ordinal()] = true;
                    м.сказан[Пункт.ПОЧТИ.ordinal()] = сейчас;
                }
            }
            this.места.add(м);
        }
        if (с.contains("последнее")) {
            this.последнее = Math.min(с.getLong("последнее"), сейчас);
        }
    }

    private static boolean validLocation(NbtCompound tag) {
        return tag.contains("x", NbtElement.NUMBER_TYPE) && tag.contains("z", NbtElement.NUMBER_TYPE)
                && Double.isFinite(tag.getDouble("x")) && Double.isFinite(tag.getDouble("z"));
    }

    private static boolean вещь(BlockState state) {
        return state.getBlock() instanceof BedBlock || state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock || state.getBlock() instanceof DoorBlock;
    }

    private static HomeGuess.Оценка зона(List<HomeGuess.Оценка> рядом, BlockPos p) {
        for (HomeGuess.Оценка о : рядом) {
            if (!HomeEvents.внутри(о, p)) continue;
            return о;
        }
        return null;
    }

    private static boolean внутри(HomeGuess.Оценка о, BlockPos p) {
        return p.getY() >= о.зона().низ() && p.getY() < о.зона().верх() && HomeGuess.внутри(о.зона(), (double)p.getX() + 0.5, (double)p.getZ() + 0.5);
    }

    private static double[] середина(HomeGuess.Оценка о) {
        double cx = 0.0;
        double cz = 0.0;
        int n = о.зона().x().length;
        for (int i = 0; i < n; ++i) {
            cx += о.зона().x()[i] / (double)n;
            cz += о.зона().z()[i] / (double)n;
        }
        return new double[]{cx, cz};
    }

    static {
        Diary.класс(ОБУСТРАИВАЕТ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(ПОЧТИ_ДОМ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(СТАЛ_ДОМ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
    }

    public static enum Как {
        СТРОИТ("строит сам"),
        ПЕЩЕРА("пещера"),
        ЧУЖОЙ("чужой дом");

        public final String слово;

        private Как(String слово) {
            this.слово = слово;
        }
    }

    public static enum Пункт {
        НАЧАЛ(Lines.ДОМ_НАЧАЛ),
        ПОЧТИ(Lines.ДОМ_ПОЧТИ),
        ДОМ(Lines.ДОМ_СТАЛ);

        public final Identifier файл;

        private Пункт(Identifier файл) {
            this.файл = файл;
        }
    }

    private record Ждёт(Пункт пункт, Set<String> метки, Zones.Зона зона, Место место) {
    }

    private static final class Место {
        final double x;
        final double z;
        final Set<String> метки;
        final boolean[] положен = new boolean[Пункт.values().length];
        final long[] сказан = new long[Пункт.values().length];
        final Map<Long, Integer> осмотрено = new HashMap<Long, Integer>();
        long отложено = -4611686018427387904L;
        HomeGuess.Ступень ступень;
        Prepared готова;

        Место(double x, double z, Set<String> метки) {
            this.x = x;
            this.z = z;
            this.метки = метки;
            Arrays.fill(this.сказан, -1L);
        }

        Пункт следующий(long сейчас) {
            for (Пункт п : Пункт.values()) {
                int i = п.ordinal();
                if (!this.положен[i]) {
                    return null;
                }
                if (this.сказан[i] >= 0L) continue;
                return i > 0 && сейчас - this.сказан[i - 1] < 6000L ? null : п;
            }
            return null;
        }
    }

    public static final class Сказано {
        private final Prepared prepared;
        private final List<Вещь> вещи;
        private final Место место;
        private final Пункт пункт;

        private Сказано(Prepared prepared, List<Вещь> вещи, Место место, Пункт пункт) {
            this.prepared = prepared;
            this.вещи = вещи;
            this.место = место;
            this.пункт = пункт;
        }

        public void несказано(long сейчас) {
            this.место.сказан[this.пункт.ordinal()] = -1L;
            this.место.готова = this.prepared;
            this.место.отложено = сейчас;
        }

        public Lines.Фраза фраза() {
            return this.prepared.phrase();
        }

        public List<Вещь> вещи() {
            return this.вещи;
        }

        public void осмотрел(Вещь вещь) {
            for (long клетка : вещь.клетки()) {
                this.место.осмотрено.put(клетка, вещь.знак());
            }
        }
    }

    public record Вещь(Vec3d где, long[] клетки, int знак) {
    }
}

