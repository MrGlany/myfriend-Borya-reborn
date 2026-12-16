/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.skills.BoryaProgress;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

/**
 * Прогресс навыков Бори.
 *
 * <p>Раньше на весь мир был один набор очков: прокачал дружбу — её
 * получили все Бори на сервере. Теперь у каждого хозяина свой профиль
 * (issue #11): очки дружбы, боя, шахты, сада, стада и строительства, а
 * также купленные узлы лежат отдельно. Профили хранятся в одном
 * сохранении мира, но читаются и пишутся только для выбранного хозяина.
 *
 * <p>Выбор профиля — {@link #под(UUID)} / {@link #назад()}. Он нужен там,
 * где код работает с конкретной Борей: тик сущности, команды, экраны
 * навыков. Вне выбора {@link #get()} отдаёт общий профиль (дикая Боря,
 * консоль, старые миры).
 */
public final class WorldSkills
extends PersistentState {
    private static final String ИМЯ = "mcfriend_skills";
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private static final List<String> ИНСТРУМЕНТЫ_НА_СТЕНДЕ = List.of("borya.и1", "borya.и2", "borya.и3", "borya.и4", "borya.и5");
    private static final PersistentState.Type<WorldSkills> FACTORY = new PersistentState.Type<>(WorldSkills::новая, WorldSkills::load, null);
    /** Загруженное сохранение мира. У профилей это поле null. */
    private static volatile WorldSkills КОРЕНЬ = new WorldSkills();
    /** Выбранный на этом потоке профиль: сервер и клиент друг другу не мешают. */
    private static final ProfileContext<WorldSkills> CONTEXT = new ProfileContext<>();

    volatile List<String> открытые = List.of();
    volatile int очкиБоя;
    volatile int уровеньБоя;
    volatile int опытБоя;
    volatile List<Integer> стенкиПоказаны;
    volatile List<String> узлыПоказаны;
    volatile Integer ступеньБояПоказана;
    volatile boolean замокБояСломан;
    volatile long прожито = -1L;
    volatile long часыБыли = -1L;
    volatile int debugBoryaPoints; // Operator grants, independent of lived time.
    volatile int очкиБориВзято;
    volatile int очкиБориПоказано;
    volatile Integer ступеньБориПоказана;
    volatile int очкиШахты;
    volatile int уровеньШахты;
    volatile int опытШахты;
    volatile List<Integer> стенкиШахтыПоказаны;
    volatile List<String> узлыШахтыПоказаны;
    volatile Integer ступеньШахтыПоказана;
    volatile boolean киркаШахтыПоказана;
    volatile long вместеВШахте;
    volatile List<String> рудыУчёбы = List.of();
    volatile boolean первыйУголь;
    volatile boolean первоеЖелезо;
    volatile boolean первыйЛазурит;
    volatile List<String> первыеРуды = List.of();
    volatile boolean первоеКопаниеЖдёт;
    volatile long окноШахтыОткрылосьМс;
    volatile boolean вернулсяВИгру;
    volatile long первоеКопаниеЖдётСМс;
    // Прокачки сада/стада/дружбы раньше жили в обычном ConcurrentHashMap
    // и терялись при перезапуске. Теперь хранятся в сохранении мира.
    // Ступени от 0: на свежем мире ветка ещё не прокачана, и экран навыков
    // не должен показывать фантомный «1» и заполненную шкалу (issue #5).
    volatile int ступеньСада;
    volatile int ступеньСтада;
    volatile int ступеньСтройки;
    volatile int очкиСтройки;
    volatile int ступеньДружбы;
    // Свои очки каждой ветки: очки Бори сюда больше не попадают.
    volatile int очкиСада;
    volatile int очкиСтада;
    int gardenActionRemainder;
    int herdActionRemainder;
    volatile int очкиДружбы;

    /** Профили по хозяину. Заполнено только у корня. */
    private final Map<UUID, WorldSkills> профили = new LinkedHashMap<UUID, WorldSkills>();
    /** У профиля — корень, у корня — null. */
    private WorldSkills мойКорень;
    /** Хозяин профиля; у общего профиля null. */
    private UUID чей;
    /** Старый мир: данные лежат в корне и ещё не отданы первому хозяину. */
    private boolean наследие;

    private WorldSkills() {
    }

    private static WorldSkills новая() {
        WorldSkills п = new WorldSkills();
        if (СТЕНД) {
            п.открытые = ИНСТРУМЕНТЫ_НА_СТЕНДЕ;
        }
        return п;
    }

    public static WorldSkills get() {
        return CONTEXT.current(КОРЕНЬ);
    }

    /**
     * Дальше работать с профилем хозяина {@code чей}. Парная к {@link #назад()}.
     * null — общий профиль (дикая Боря, консоль).
     */
    public static void под(UUID чей) {
        WorldSkills root = КОРЕНЬ;
        CONTEXT.push(root, root.профиль(чей));
    }

    /** Вернуться к профилю, который был до последнего {@link #под(UUID)}. */
    public static void назад() {
        CONTEXT.pop(КОРЕНЬ);
    }

    /** Держать профиль хозяина на этом потоке, не трогая стек (клиентские экраны). */
    public static void держать(UUID чей) {
        WorldSkills root = КОРЕНЬ;
        CONTEXT.select(root, root.профиль(чей));
    }

    /** Хозяин выбранного профиля; null — общий. */
    /** Snapshot of one selected owner only; never serializes the world's profile map. */
    static NbtCompound selectedSnapshot() {
        NbtCompound tag = new NbtCompound();
        get().тело(tag);
        return tag;
    }

    /** Detached client-only view. Presentation fields can change locally without modifying the server. */
    public static WorldSkills remoteView(UUID owner, NbtCompound tag, WorldSkills previous) {
        WorldSkills view = new WorldSkills();
        view.чей = owner;
        if (tag != null) view.прочитать(tag);
        if (previous != null && owner.equals(previous.чей)
                && view.открытые.containsAll(previous.открытые)) {
            view.стенкиПоказаны = previous.стенкиПоказаны;
            view.узлыПоказаны = previous.узлыПоказаны;
            view.ступеньБояПоказана = previous.ступеньБояПоказана;
            view.замокБояСломан = previous.замокБояСломан;
            view.очкиБориПоказано = previous.очкиБориПоказано;
            view.ступеньБориПоказана = previous.ступеньБориПоказана;
            view.стенкиШахтыПоказаны = previous.стенкиШахтыПоказаны;
            view.узлыШахтыПоказаны = previous.узлыШахтыПоказаны;
            view.ступеньШахтыПоказана = previous.ступеньШахтыПоказана;
            view.киркаШахтыПоказана = previous.киркаШахтыПоказана;
        }
        return view;
    }

    public static void selectRemote(WorldSkills view) {
        CONTEXT.select(КОРЕНЬ, view);
    }

    UUID ownerId() { return чей; }

    public static UUID чей() {
        return WorldSkills.get().чей;
    }

    /** Все профили (включая общий) — для начисления прожитого времени. */
    public static List<WorldSkills> все() {
        WorldSkills к = КОРЕНЬ;
        ArrayList<WorldSkills> с = new ArrayList<WorldSkills>();
        с.add(к);
        synchronized (к) {
            с.addAll(к.профили.values());
        }
        return с;
    }

    synchronized WorldSkills профиль(UUID чей) {
        if (чей == null) {
            return this;
        }
        WorldSkills п = this.профили.get(чей);
        if (п != null) {
            return п;
        }
        п = new WorldSkills();
        п.мойКорень = this;
        п.чей = чей;
        if (this.наследие) {
            // Старый мир хранил один общий прогресс: отдаём его первому,
            // кто зашёл, и дальше у всех свои очки.
            this.скопироватьВ(п);
            this.наследие = false;
            this.статьПустым();
        }
        this.профили.put(чей, п);
        this.markDirty();
        return п;
    }

    private void статьПустым() {
        WorldSkills свежий = new WorldSkills();
        свежий.скопироватьВ(this);
        this.наследие = false;
    }

    private void скопироватьВ(WorldSkills к) {
        к.открытые = this.открытые;
        к.очкиБоя = this.очкиБоя;
        к.уровеньБоя = this.уровеньБоя;
        к.опытБоя = this.опытБоя;
        к.стенкиПоказаны = this.стенкиПоказаны;
        к.узлыПоказаны = this.узлыПоказаны;
        к.ступеньБояПоказана = this.ступеньБояПоказана;
        к.замокБояСломан = this.замокБояСломан;
        к.прожито = this.прожито;
        к.часыБыли = this.часыБыли;
        к.debugBoryaPoints = this.debugBoryaPoints;
        к.очкиБориВзято = this.очкиБориВзято;
        к.очкиБориПоказано = this.очкиБориПоказано;
        к.ступеньБориПоказана = this.ступеньБориПоказана;
        к.очкиШахты = this.очкиШахты;
        к.уровеньШахты = this.уровеньШахты;
        к.опытШахты = this.опытШахты;
        к.стенкиШахтыПоказаны = this.стенкиШахтыПоказаны;
        к.узлыШахтыПоказаны = this.узлыШахтыПоказаны;
        к.ступеньШахтыПоказана = this.ступеньШахтыПоказана;
        к.киркаШахтыПоказана = this.киркаШахтыПоказана;
        к.вместеВШахте = this.вместеВШахте;
        к.рудыУчёбы = this.рудыУчёбы;
        к.первыйУголь = this.первыйУголь;
        к.первоеЖелезо = this.первоеЖелезо;
        к.первыйЛазурит = this.первыйЛазурит;
        к.первыеРуды = this.первыеРуды;
        к.первоеКопаниеЖдёт = this.первоеКопаниеЖдёт;
        к.окноШахтыОткрылосьМс = this.окноШахтыОткрылосьМс;
        к.вернулсяВИгру = this.вернулсяВИгру;
        к.первоеКопаниеЖдётСМс = this.первоеКопаниеЖдётСМс;
        к.ступеньСада = this.ступеньСада;
        к.ступеньСтада = this.ступеньСтада;
        к.ступеньСтройки = this.ступеньСтройки;
        к.очкиСтройки = this.очкиСтройки;
        к.ступеньДружбы = this.ступеньДружбы;
        к.очкиСада = this.очкиСада;
        к.очкиСтада = this.очкиСтада;
        к.gardenActionRemainder = this.gardenActionRemainder;
        к.herdActionRemainder = this.herdActionRemainder;
        к.очкиДружбы = this.очкиДружбы;
    }

    public static void register() {
        SkillNetwork.register();
        ServerWorldEvents.LOAD.register((сервер, мир) -> {
            if (мир.getRegistryKey() == World.OVERWORLD) {
                WorldSkills.открыт(мир);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(сервер -> {
            КОРЕНЬ = new WorldSkills();
            CONTEXT.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(сервер -> BoryaProgress.тик(сервер.getOverworld()));
    }

    private static void открыт(ServerWorld мир) {
        КОРЕНЬ = (WorldSkills)мир.getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
        CONTEXT.clear();
    }

    void изменено() {
        if (this.мойКорень != null) {
            this.мойКорень.markDirty();
        } else if (this == КОРЕНЬ) {
            this.markDirty();
        }
    }

    static WorldSkills load(NbtCompound тег, RegistryWrapper.WrapperLookup реестры) {
        WorldSkills п = new WorldSkills();
        п.прочитать(тег);
        if (тег.contains("профили")) {
            NbtCompound все = тег.getCompound("профили");
            for (String ключ : все.getKeys()) {
                WorldSkills профиль;
                try {
                    UUID чей = UUID.fromString(ключ);
                    профиль = new WorldSkills();
                    профиль.прочитать(все.getCompound(ключ));
                    профиль.мойКорень = п;
                    профиль.чей = чей;
                    п.профили.put(чей, профиль);
                }
                catch (IllegalArgumentException illegalArgumentException) {
                    // мусорный ключ в сохранении — просто пропускаем
                }
            }
        } else {
            // Мир до разделения очков: прогресс один, отдадим первому хозяину.
            п.наследие = true;
        }
        boolean cleaned = SkillPurchaseRules.clearCompleted(п);
        for (WorldSkills profile : п.профили.values()) cleaned |= SkillPurchaseRules.clearCompleted(profile);
        if (cleaned) п.markDirty();
        return п;
    }

    private void прочитать(NbtCompound тег) {
        this.открытые = WorldSkills.строки(тег, "открытые");
        this.очкиБоя = Math.max(0, тег.getInt("очкиБоя"));
        this.уровеньБоя = Math.max(0, Math.min(FightProgress.ПОСЛЕДНИЙ, тег.getInt("уровеньБоя")));
        this.опытБоя = Math.max(0, тег.getInt("опытБоя"));
        this.стенкиПоказаны = тег.contains("стенкиПоказаны") ? WorldSkills.числа(тег, "стенкиПоказаны") : null;
        this.узлыПоказаны = тег.contains("узлыПоказаны") ? WorldSkills.строки(тег, "узлыПоказаны") : null;
        this.ступеньБояПоказана = тег.contains("ступеньБояПоказана") ? Integer.valueOf(тег.getInt("ступеньБояПоказана")) : null;
        this.замокБояСломан = тег.getBoolean("замокБояСломан");
        this.прожито = тег.contains("прожито") ? тег.getLong("прожито") : -1L;
        this.часыБыли = тег.contains("часыБыли") ? тег.getLong("часыБыли") : -1L;
        this.debugBoryaPoints = Math.max(0, тег.getInt("debugBoryaPoints"));
        this.очкиБориВзято = Math.max(0, тег.getInt("очкиБориВзято"));
        this.очкиБориПоказано = Math.max(0, тег.getInt("очкиБориПоказано"));
        this.ступеньБориПоказана = тег.contains("ступеньБориПоказана") ? Integer.valueOf(тег.getInt("ступеньБориПоказана")) : null;
        this.очкиШахты = Math.max(0, тег.getInt("очкиШахты"));
        this.уровеньШахты = Math.max(0, Math.min(MineProgress.ПОСЛЕДНИЙ, тег.getInt("уровеньШахты")));
        this.опытШахты = Math.max(0, тег.getInt("опытШахты"));
        this.стенкиШахтыПоказаны = тег.contains("стенкиШахтыПоказаны") ? WorldSkills.числа(тег, "стенкиШахтыПоказаны") : null;
        this.узлыШахтыПоказаны = тег.contains("узлыШахтыПоказаны") ? WorldSkills.строки(тег, "узлыШахтыПоказаны") : null;
        this.ступеньШахтыПоказана = тег.contains("ступеньШахтыПоказана") ? Integer.valueOf(тег.getInt("ступеньШахтыПоказана")) : null;
        this.киркаШахтыПоказана = тег.getBoolean("киркаШахтыПоказана");
        this.вместеВШахте = тег.getLong("вместеВШахте");
        this.рудыУчёбы = тег.contains("рудыУчёбы") ? WorldSkills.строки(тег, "рудыУчёбы") : List.of();
        this.первыйУголь = тег.getBoolean("первыйУголь");
        this.первоеЖелезо = тег.getBoolean("первоеЖелезо");
        this.первыйЛазурит = тег.getBoolean("первыйЛазурит");
        this.первыеРуды = тег.contains("первыеРуды") ? WorldSkills.строки(тег, "первыеРуды") : List.of();
        this.первоеКопаниеЖдёт = тег.getBoolean("первоеКопаниеЖдёт");
        this.ступеньСада = SkillTiers.boundedTier(тег.getInt("ступеньСада"));
        this.ступеньСтада = SkillTiers.boundedTier(тег.getInt("ступеньСтада"));
        this.ступеньДружбы = SkillTiers.boundedTier(тег.getInt("ступеньДружбы"));
        this.ступеньСтройки = SkillTiers.boundedTier(тег.getInt("ступеньСтройки"));
        this.очкиСтройки = Math.max(0, тег.getInt("очкиСтройки"));
        // Pre-intro saves had a free oak_log even without completing any work.
        if (!тег.getBoolean("buildIntroV1") && this.очкиСтройки == 0
                && this.открытые.stream().noneMatch(id -> id.startsWith("build.") && !id.equals("build.oak_log")))
            this.открытые = this.открытые.stream().filter(id -> !id.equals("build.oak_log")).toList();
        this.очкиСада = Math.max(0, тег.getInt("очкиСада"));
        this.очкиСтада = Math.max(0, тег.getInt("очкиСтада"));
        this.gardenActionRemainder = Math.max(0, Math.min(BranchPoints.GARDEN_ACTIONS_PER_POINT - 1, тег.getInt("gardenActionRemainder")));
        this.herdActionRemainder = Math.max(0, Math.min(1, тег.getInt("herdActionRemainder")));
        this.очкиДружбы = Math.max(0, тег.getInt("очкиДружбы"));
    }

    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        this.тело(nbt);
        if (!this.профили.isEmpty()) {
            NbtCompound все = new NbtCompound();
            synchronized (this) {
                for (Map.Entry<UUID, WorldSkills> пара : this.профили.entrySet()) {
                    NbtCompound под = new NbtCompound();
                    пара.getValue().тело(под);
                    все.put(пара.getKey().toString(), под);
                }
            }
            nbt.put("профили", все);
        }
        return nbt;
    }

    private void тело(NbtCompound nbt) {
        nbt.putBoolean("buildIntroV1", true);
        NbtList открытые = new NbtList();
        this.открытые.forEach(s -> открытые.add(NbtString.of((String)s)));
        nbt.put("открытые", (NbtElement)открытые);
        nbt.putInt("очкиБоя", this.очкиБоя);
        nbt.putInt("уровеньБоя", this.уровеньБоя);
        nbt.putInt("опытБоя", this.опытБоя);
        if (this.стенкиПоказаны != null) {
            final NbtList стенки = new NbtList();
            this.стенкиПоказаны.forEach(i -> стенки.add(NbtInt.of((int)i)));
            nbt.put("стенкиПоказаны", (NbtElement)стенки);
        }
        if (this.узлыПоказаны != null) {
            final NbtList узлы = new NbtList();
            this.узлыПоказаны.forEach(s -> узлы.add(NbtString.of((String)s)));
            nbt.put("узлыПоказаны", (NbtElement)узлы);
        }
        if (this.ступеньБояПоказана != null) {
            nbt.putInt("ступеньБояПоказана", this.ступеньБояПоказана.intValue());
        }
        nbt.putBoolean("замокБояСломан", this.замокБояСломан);
        nbt.putLong("прожито", this.прожито);
        nbt.putLong("часыБыли", this.часыБыли);
        nbt.putInt("debugBoryaPoints", this.debugBoryaPoints);
        nbt.putInt("очкиБориВзято", this.очкиБориВзято);
        nbt.putInt("очкиБориПоказано", this.очкиБориПоказано);
        if (this.ступеньБориПоказана != null) {
            nbt.putInt("ступеньБориПоказана", this.ступеньБориПоказана.intValue());
        }
        nbt.putInt("очкиШахты", this.очкиШахты);
        nbt.putInt("уровеньШахты", this.уровеньШахты);
        nbt.putInt("опытШахты", this.опытШахты);
        if (this.стенкиШахтыПоказаны != null) {
            final NbtList стенкиШахты = new NbtList();
            this.стенкиШахтыПоказаны.forEach(i -> стенкиШахты.add(NbtInt.of((int)i)));
            nbt.put("стенкиШахтыПоказаны", (NbtElement)стенкиШахты);
        }
        if (this.узлыШахтыПоказаны != null) {
            final NbtList узлыШахты = new NbtList();
            this.узлыШахтыПоказаны.forEach(s -> узлыШахты.add(NbtString.of((String)s)));
            nbt.put("узлыШахтыПоказаны", (NbtElement)узлыШахты);
        }
        if (this.ступеньШахтыПоказана != null) {
            nbt.putInt("ступеньШахтыПоказана", this.ступеньШахтыПоказана.intValue());
        }
        nbt.putBoolean("киркаШахтыПоказана", this.киркаШахтыПоказана);
        nbt.putLong("вместеВШахте", this.вместеВШахте);
        NbtList руды = new NbtList();
        this.рудыУчёбы.forEach(s -> руды.add(NbtString.of((String)s)));
        nbt.put("рудыУчёбы", (NbtElement)руды);
        nbt.putBoolean("первыйУголь", this.первыйУголь);
        nbt.putBoolean("первоеЖелезо", this.первоеЖелезо);
        nbt.putBoolean("первыйЛазурит", this.первыйЛазурит);
        NbtList первые = new NbtList();
        this.первыеРуды.forEach(s -> первые.add(NbtString.of((String)s)));
        nbt.put("первыеРуды", (NbtElement)первые);
        nbt.putBoolean("первоеКопаниеЖдёт", this.первоеКопаниеЖдёт);
        nbt.putInt("ступеньСада", this.ступеньСада);
        nbt.putInt("ступеньСтада", this.ступеньСтада);
        nbt.putInt("ступеньДружбы", this.ступеньДружбы);
        nbt.putInt("ступеньСтройки", this.ступеньСтройки);
        nbt.putInt("очкиСтройки", this.очкиСтройки);
        nbt.putInt("очкиСада", this.очкиСада);
        nbt.putInt("очкиСтада", this.очкиСтада);
        nbt.putInt("gardenActionRemainder", this.gardenActionRemainder);
        nbt.putInt("herdActionRemainder", this.herdActionRemainder);
        nbt.putInt("очкиДружбы", this.очкиДружбы);
    }

    private static List<String> строки(NbtCompound тег, String ключ) {
        ArrayList<String> с = new ArrayList<String>();
        NbtList список = тег.getList(ключ, 8);
        for (int i = 0; i < список.size(); ++i) {
            с.add(список.getString(i));
        }
        return List.copyOf(с);
    }

    private static List<Integer> числа(NbtCompound тег, String ключ) {
        ArrayList<Integer> с = new ArrayList<Integer>();
        NbtList список = тег.getList(ключ, 3);
        for (int i = 0; i < список.size(); ++i) {
            с.add(список.getInt(i));
        }
        return List.copyOf(с);
    }
}
