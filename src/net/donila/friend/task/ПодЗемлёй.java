/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Follow;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Task;
import net.donila.friend.task.Блоки;
import net.donila.friend.task.ЗапасБлоков;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.ПодбираетРуду;
import net.donila.friend.task.Разглядывает;
import net.donila.friend.task.Теснота;
import net.donila.friend.task.Уверенность;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.LightType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;

public final class ПодЗемлёй {
    public static volatile boolean намёкСейчас;
    static final double ДАЛЬ = 16.0;
    static final double ТЫ_ДАЛЬШЕ = 16.0;
    static final long ВИД_РАЗ_В = 2400L;
    static final long УГОЛЬ_РАЗ_В = 3600L;
    static final long МНОГО_РАЗ_В = 2400L;
    static final double ЖИЛА = 3.0;
    static final int ПОЛНО = 3;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
    static final int ТЕМНО = 3;
    private final Map<Руда, Long> назвалВ = new EnumMap<Руда, Long>(Руда.class);
    private final Set<Руда> называл = EnumSet.noneOf(Руда.class);
    private final Set<BlockPos> названные = new HashSet<BlockPos>();
    private final Map<BlockPos,Long> тыЛомал = new HashMap<>();
    static final int ЖИЛА_ДАЛЬ = 8;
    static final int ЖИЛА_БЛОКОВ = 64;
    static final long ЛАВА_РАЗ_В = 1200L;
    private long лаваВ = -1200L;
    private long многоВ = -2400L;
    private Показ ждёт;
    public static volatile boolean последняяЛаваПод;
    static final double ОБРОНИЛ = 10.0;
    static final long ПОМНИТ_ВЫКОПАЛ = 6000L;
    static final long НАВЕРХУ = 40L;
    private final List<Выкопал> выкопал = new ArrayList<Выкопал>();
    private ItemEntity обронил;
    private final Set<UUID> недостал = new HashSet<UUID>();
    private final Map<Item, Integer> твоя = new LinkedHashMap<Item, Integer>();
    private UUID oreRecipient;
    private UUID candidateRecipient;
    private long тыНаверхуС = -1L;
    static final double ОТДАТЬ_ИЩЕТ = 64.0;
    private final Map<UUID, Long> слушал = new HashMap<UUID, Long>();
    static final long СЛУШАТЬ_РАЗ_В = 400L;
    private long слушалВ = -400L;
    static final double ЗА_СТЕНОЙ = 8.0;
    static final int МНОГО_ЗЛЫХ = 3;
    private MobEntity слышен;
    static final double НАЗВАТЬ = 0.6666666666666666;
    static final long ТЕМНОТА_РАЗ_В = 1800L;
    static final double ТЕМНОТА_БЛИЖЕ = 16.0;
    static final long ТЕМНОТА_ПОМНИТ = 6000L;
    private final Map<String, Long> темнотаВид = new HashMap<String, Long>();
    private final Map<UUID, Long> темнотаПро = new HashMap<UUID, Long>();
    private Vec3d тыГде;
    private UUID observedPlayer;
    private World observationWorld;
    private Vec3d тыШёл = Vec3d.ZERO;
    static final double ИДЁШЬ = 0.4;
    static final double ЗВЕРЬ_ДАЛЬ = 12.0;
    static final long СПОКОЙНО = 100L;
    private Встреча встреча;
    private final Map<Identifier, String> вспомнить = new LinkedHashMap<Identifier, String>();
    private long злойЖдёмВ = -4611686018427387904L;
    static final long ПРИМЕТА_РАЗ_В = 2400L;
    static final long ГРАВИЙ_РАЗ_В = 1200L;
    static final int КАПЛИ_ДАЛЬ = 8;
    static final int ЛАВА_СЛЫШНО = 8;
    private final Map<String, Long> приметаВ = new HashMap<String, Long>();
    private final Set<BlockPos> капалоГде = new HashSet<BlockPos>();
    static final double НАВЕРХУ_С = 3.0;
    static final double ВНИЗУ_ДО = -2.0;
    static final double ПОД_НОГАМИ = 4.0;

    private static final TagKey<Block> COMMON_ORES = TagKey.of(RegistryKeys.BLOCK, Identifier.of("c", "ores"));
    private static final TagKey<Block> EXTRA_ORES = TagKey.of(RegistryKeys.BLOCK, Identifier.of("mcfriend", "additional_ores"));
    private static final TagKey<Item> RAW_MATERIALS = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "raw_materials"));

    public static Руда руда(BlockState state) {
        if (state.isIn(BlockTags.COAL_ORES)) {
            return Руда.УГОЛЬ;
        }
        if (state.isIn(BlockTags.IRON_ORES)) {
            return Руда.ЖЕЛЕЗО;
        }
        if (state.isIn(BlockTags.REDSTONE_ORES)) {
            return Руда.КРАСНАЯ;
        }
        if (state.isIn(BlockTags.LAPIS_ORES)) {
            return Руда.ЛАЗУРИТ;
        }
        if (state.isIn(BlockTags.GOLD_ORES)) {
            return Руда.ЗОЛОТО;
        }
        if (state.isIn(BlockTags.EMERALD_ORES)) {
            return Руда.ИЗУМРУД;
        }
        if (state.isIn(BlockTags.DIAMOND_ORES)) {
            return Руда.АЛМАЗ;
        }
        if (state.isIn(BlockTags.COPPER_ORES)) return Руда.МЕДЬ;
        if (state.isIn(COMMON_ORES) || state.isIn(EXTRA_ORES)) return Руда.ДРУГАЯ;
        return null;
    }

    /** Generic ores are grouped by their actual block, not all metals at once. */
    static boolean sameOre(BlockState sample, BlockState candidate) {
        Руда kind = руда(sample);
        return kind != null && kind == руда(candidate)
                && (kind != Руда.ДРУГАЯ || sample.isOf(candidate.getBlock()));
    }

    public Показ ждёт() {
        return this.ждёт;
    }

    public Показ взять() {
        Показ п = this.ждёт;
        this.ждёт = null;
        return п;
    }

    public boolean показГоден(BoryaEntity who, double отМеста) {
        Показ п = this.ждёт;
        if (п == null) {
            return false;
        }
        boolean много = п.нужно().contains("много");
        if (!много && (!who.getWorld().isChunkLoaded(п.где().getX() >> 4, п.где().getZ() >> 4) || ПодЗемлёй.руда(who.getWorld().getBlockState(п.где())) == null)) {
            McFriend.LOGGER.info("Боря: под землёй — руды {} уже нет, молчу про неё", п.где().toShortString());
            this.ждёт = null;
            return false;
        }
        if (п.откуда() != null && who.getPos().distanceTo(п.откуда()) > отМеста) {
            McFriend.LOGGER.info("Боря: под землёй — ушёл от места, где заметил руду {}, дальше {} бл, молчу про неё", п.где().toShortString(), ((int)отМеста));
            this.ждёт = null;
            return false;
        }
        return true;
    }

    public Показ взятьСейчас(BoryaEntity who) {
        Показ п = this.взять();
        if (п == null || п.нужно().contains("много")) {
            return п;
        }
        World мир = who.getWorld();
        BlockPos блок = ПодЗемлёй.ближнийВЖиле(мир, who, п.где());
        HashMap<String, String> слова = new HashMap<String, String>(п.слова());
        if (слова.containsKey("где")) {
            слова.put("где", ПодЗемлёй.где(who, блок));
        }
        return new Показ(блок, Vec3d.ofCenter((Vec3i)блок), п.вид(), п.нужно(), Map.copyOf(слова), п.когда(), п.взгляд(), п.голос(), п.откуда());
    }

    static BlockPos ближнийВЖиле(World мир, BoryaEntity who, BlockPos где) {
        Руда какая = ПодЗемлёй.руда(мир.getBlockState(где));
        if (какая == null) {
            return где;
        }
        Vec3d глаза = who.getEyePos();
        BlockPos лучшая = где;
        double ближе = Vec3d.ofCenter((Vec3i)где).squaredDistanceTo(глаза);
        int r = (int)Math.ceil(3.0);
        BlockPos.Mutable к = new BlockPos.Mutable();
        for (int dx = -r; dx <= r; ++dx) {
            for (int dy = -r; dy <= r; ++dy) {
                for (int dz = -r; dz <= r; ++dz) {
                    double д;
                    к.set(где.getX() + dx, где.getY() + dy, где.getZ() + dz);
                    if (к.getSquaredDistance((Vec3i)где) > 9.0 || !мир.isChunkLoaded(к.getX() >> 4, к.getZ() >> 4) || !sameOre(мир.getBlockState(где), мир.getBlockState(к)) || !((д = Vec3d.ofCenter((Vec3i)к).squaredDistanceTo(глаза)) < ближе) || !ПодЗемлёй.видит(мир, who, (BlockPos)к)) continue;
                    ближе = д;
                    лучшая = к.toImmutable();
                }
            }
        }
        return лучшая;
    }

    public static void подключить() {
        AttackBlockCallback.EVENT.register((ты, мир, рука, где, сторона) -> {
            if (мир instanceof ServerWorld) {
                ServerWorld сервер = (ServerWorld)мир;
                if (!ты.isSpectator()) {
                    Руда какая;
                    if (мир.getBlockState(где.up()).isOf(Blocks.GRAVEL)) {
                        for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, ты.getBoundingBox().expand(16.0))) {
                            if (боря.мой(ты)) боря.подЗемлёй().гравийНад(боря, где.up());
                        }
                    }
                    if ((какая = ПодЗемлёй.руда(мир.getBlockState(где))) != null) {
                        for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, new Box(где).expand(40.0))) {
                            боря.подЗемлёй().тыЛомаешь(боря, где);
                        }
                    }
                }
            }
            return ActionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((мир, ты, где, что, блок) -> {
            ServerWorld сервер;
            block4: {
                block3: {
                    if (!(мир instanceof ServerWorld)) break block3;
                    сервер = (ServerWorld)мир;
                    if (!ты.isSpectator()) break block4;
                }
                return;
            }
            for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, ты.getBoundingBox().expand(16.0))) {
                боря.подЗемлёй().тыСломал(боря, ты, где);
                if (боря.мой(ты)) боря.подЗемлёй().тыВыкопал(сервер, где, что, ты.getUuid());
            }
        });
    }

    void тыЛомаешь(BoryaEntity who, BlockPos где) {
        long until = who.getWorld().getTime() + 200L;
        // Reserve only the actual block struck by a player, not the entire vein.
        this.тыЛомал.put(где.toImmutable(), until);
        Показ п = this.ждёт;
        if (п != null && !п.нужно().contains("много") && п.где().equals(где)) {
            this.ждёт = null;
            McFriend.LOGGER.info("Боря: под землёй — ты начал ломать руду {}, молчу про неё", где.toShortString());
        }
    }

    boolean лаваПоказ(ServerWorld мир, BoryaEntity who, BlockPos где, Кирка.Решение какая) {
        long сейчас = мир.getTime();
        Руда рл = ПодЗемлёй.руда(мир.getBlockState(где));
        if (рл == null || this.ждёт != null || сейчас - this.лаваВ < 1200L || this.названные.stream().anyMatch(н -> н.getSquaredDistance((Vec3i)где) <= 9.0) || ПодЗемлёй.ты(who) == null) {
            return false;
        }
        this.ждёт = new Показ(где.toImmutable(), Vec3d.ofCenter((Vec3i)где), какая == Кирка.Решение.ЛАВА_У ? Lines.ШАХТА_ЛАВА_У : Lines.ШАХТА_ЛАВА_ЗА, ПодЗемлёй.лаваМетки(мир, какая, где), Map.of("где", ПодЗемлёй.где(who, где), "руда", рл.название), сейчас, null, null, who.getPos());
        this.назвал(сейчас, рл, где);
        this.лаваВ = сейчас;
        McFriend.LOGGER.info("Боря: под землёй — {} в {}, а у неё лава ({}): не трогаю, говорю сразу", new Object[]{рл.метка, где.toShortString(), какая == Кирка.Решение.ЛАВА_У ? "видна" : "за камнем"});
        return true;
    }

    static Set<String> лаваМетки(ServerWorld мир, Кирка.Решение какая, BlockPos где) {
        boolean под;
        последняяЛаваПод = под = какая == Кирка.Решение.ЛАВА_У && Кирка.жилаНадЛавой(мир, где);
        McFriend.LOGGER.info("Боря: под землёй — лава у жилы {}: {}", где.toShortString(), (под ? "под ней" : "сбоку"));
        return под ? Set.of("под") : Set.of();
    }

    boolean тыЛомалЖилу(BlockPos где) {
        return this.тыЛомал.containsKey(где);
    }

    static Set<BlockPos> жила(World мир, BlockPos где, Руда какая) {
        HashSet<BlockPos> жила = new HashSet<BlockPos>();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        if (!мир.isChunkLoaded(где.getX() >> 4, где.getZ() >> 4) || какая == null) return жила;
        BlockState sample = мир.getBlockState(где);
        if (руда(sample) != какая) return жила;
        жила.add(где.toImmutable());
        очередь.add(где.toImmutable());
        int r = (int)Math.ceil(3.0);
        while (!очередь.isEmpty() && жила.size() < 64) {
            BlockPos б = (BlockPos)очередь.poll();
            for (int dx = -r; dx <= r; ++dx) {
                for (int dy = -r; dy <= r; ++dy) {
                    for (int dz = -r; dz <= r; ++dz) {
                        BlockPos к = б.add(dx, dy, dz);
                        if (к.getSquaredDistance((Vec3i)б) > 9.0 || к.getSquaredDistance((Vec3i)где) > 64.0 || жила.size() >= 64 || жила.contains(к) || !мир.isChunkLoaded(к.getX() >> 4, к.getZ() >> 4) || !sameOre(sample, мир.getBlockState(к))) continue;
                        жила.add(к);
                        очередь.add(к);
                    }
                }
            }
        }
        return жила;
    }

    void тыСломал(BoryaEntity who, PlayerEntity ты, BlockPos где) {
        if (!Threat.validCompanionRecipient(who, ты, 16.0)
                || !ПодЗемлёй.свободен(who) || !Теснота.подЗемлёй(who.getWorld(), who.getBlockPos())) {
            return;
        }
        World мир = who.getWorld();
        Vec3d глаза = who.getEyePos();
        BlockPos лучшая = null;
        Руда какая = null;
        for (Direction d : Direction.values()) {
            BlockPos к = где.offset(d);
            Руда р = ПодЗемлёй.руда(мир.getBlockState(к));
            if (р == null || какая != null && какая.цена >= р.цена || Vec3d.ofCenter((Vec3i)к).distanceTo(глаза) > 16.0 || !ПодЗемлёй.видит(мир, who, к)) continue;
            лучшая = к;
            какая = р;
        }
        if (лучшая == null || who.кирка().мояЖила(лучшая) || !this.можноНазвать(мир.getTime(), какая, лучшая)) {
            return;
        }
        Set<String> нужно = Set.of(какая.метка);
        Set<String> есть = this.называл.contains(какая) ? Set.of(какая.метка, "снова") : Set.of(какая.метка);
        who.смотретьПокаГоворит(Vec3d.ofCenter(лучшая), this);
        if (Remark.сказать(who, Lines.ШАХТА_ВСКРЫЛ, this, есть, нужно)) {
            this.назвал(мир.getTime(), какая, лучшая);
            who.кирка().показал(who, лучшая, какая);
            McFriend.LOGGER.info("Боря: под землёй — ты вскрыл руду: {} в {}", какая.метка, лучшая.toShortString());
        }
    }

    /** Discard transient cave observations, not the saved ore ledger or remembered encounters. */
    public void invalidateObservation() {
        this.ждёт = null;
        this.встреча = null;
        this.слышен = null;
        this.названные.clear();
        this.тыЛомал.clear();
        this.выкопал.clear();
        this.обронил = null;
        this.candidateRecipient = null;
        this.недостал.clear();
        this.тыНаверхуС = -1L;
        this.слушал.clear();
        this.темнотаПро.clear();
        this.капалоГде.clear();
        this.тыГде = null;
        this.тыШёл = Vec3d.ZERO;
        this.observedPlayer = null;
        this.observationWorld = null;
    }

    public void tick(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (observationWorld != world) {
            if (observationWorld != null) invalidateObservation();
            observationWorld = world;
        }
        if (who.age % 10 == 0) {
            this.искатьОброненное(мир, who);
            this.следитьНаверху(мир, who);
        }
        if (who.age % 10 == 0) {
            this.следитьЗаТобой(who);
        }
        if (who.age % 20 == 0) {
            this.живое(мир, who);
            this.темнотаБлиже(who);
        }
        if (who.age % 40 != 0) {
            return;
        }
        this.приметы(мир, who);
        if (this.ждёт != null && мир.getTime() - this.ждёт.когда() > 600L) {
            this.ждёт = null;
        }
        this.названные.removeIf(к -> к.getSquaredDistance((Vec3i)who.getBlockPos()) > 4096.0);
        this.тыЛомал.entrySet().removeIf(e -> e.getValue() <= мир.getTime() || e.getKey().getSquaredDistance((Vec3i)who.getBlockPos()) > 4096.0);
        if (this.ждёт != null || this.встреча != null || who.постройки().естьВстреча() || !ПодЗемлёй.свободен(who) || !Теснота.подЗемлёй((World)мир, who.getBlockPos())) {
            return;
        }
        PlayerEntity ты = Threat.companionPlayer(who, 16.0);
        if (ты == null) {
            return;
        }
        this.осмотреть(мир, who);
    }

    private void осмотреть(ServerWorld мир, BoryaEntity who) {
        Enum р2;
        Enum какая;
        Vec3d глаза = who.getEyePos();
        BlockPos центр = BlockPos.ofFloored((Position)глаза);
        int r = 16;
        ArrayList<BlockPos> видно = new ArrayList<BlockPos>();
        BlockPos.Mutable к = new BlockPos.Mutable();
        for (int dx = -r; dx <= r; ++dx) {
            for (int dy = -r; dy <= r; ++dy) {
                for (int dz = -r; dz <= r; ++dz) {
                    if (dx * dx + dy * dy + dz * dz > r * r) continue;
                    к.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                    if (!BehaviorMining.canChange(мир, к) || ПодЗемлёй.руда(мир.getBlockState((BlockPos)к)) == null || !ПодЗемлёй.видит((World)мир, who, (BlockPos)к)) continue;
                    видно.add(к.toImmutable());
                }
            }
        }
        if (видно.isEmpty()) {
            return;
        }
        видно.sort(Comparator.comparingDouble(р -> Vec3d.ofCenter((Vec3i)р).squaredDistanceTo(глаза)));
        ArrayList<BlockPos> жилы = new ArrayList<BlockPos>();
        for (BlockPos р3 : видно) {
            if (!жилы.stream().noneMatch(ж -> ж.getSquaredDistance((Vec3i)р3) <= 9.0)) continue;
            жилы.add(р3);
        }
        жилы.removeIf(ж -> this.названные.stream().anyMatch(н -> н.getSquaredDistance((Vec3i)ж) <= 9.0));
        жилы.removeIf(this::тыЛомалЖилу);
        PlayerEntity тыВШахте = Кирка.ты(мир, who, 64.0);
        HashMap<BlockPos, Кирка.Решение> решено = new HashMap<>();
        жилы.removeIf(ж -> {
            Кирка.Решение р = Кирка.вместоПоказа(мир, who, тыВШахте, ж);
            if (р != null) {
                решено.put(ж, р);
            }
            return р == Кирка.Решение.ДОБУДЕТ || р == Кирка.Решение.МОЛЧА;
        });
        if (жилы.isEmpty()) {
            return;
        }
        long сейчас = мир.getTime();
        if (сейчас - this.лаваВ >= 1200L) {
            Руда рл;
            BlockPos уЛавы = null;
            какая = null;
            for (BlockPos ж2 : жилы) {
                р2 = решено.get(ж2);
                if (р2 != Кирка.Решение.ЛАВА_У && р2 != Кирка.Решение.ЛАВА_ЗА || уЛавы != null && !(Vec3d.ofCenter((Vec3i)ж2).squaredDistanceTo(глаза) < Vec3d.ofCenter((Vec3i)уЛавы).squaredDistanceTo(глаза))) continue;
                уЛавы = ж2;
                какая = р2;
            }
            рл = уЛавы == null ? null : ПодЗемлёй.руда(мир.getBlockState(уЛавы));
            if (рл != null) {
                this.ждёт = new Показ(уЛавы, Vec3d.ofCenter(уЛавы), какая == Кирка.Решение.ЛАВА_У ? Lines.ШАХТА_ЛАВА_У : Lines.ШАХТА_ЛАВА_ЗА, ПодЗемлёй.лаваМетки(мир, (Кирка.Решение)какая, уЛавы), Map.of("где", ПодЗемлёй.где(who, уЛавы), "руда", ((Руда)(рл)).название), сейчас, null, null, who.getPos());
                this.назвал(сейчас, (Руда)(рл), уЛавы);
                this.лаваВ = сейчас;
                McFriend.LOGGER.info("Боря: под землёй — {} в {}, а у неё лава ({}): не трогаю", new Object[]{((Руда)(рл)).метка, уЛавы.toShortString(), какая == Кирка.Решение.ЛАВА_У ? "видна" : "за камнем"});
                return;
            }
        }
        if (жилы.size() >= 3 && сейчас - this.многоВ >= 2400L) {
            BlockPos ближняя = ПодЗемлёй.ближняя(жилы, глаза);
            this.ждёт = new Показ(ближняя, Vec3d.ofCenter((Vec3i)ближняя), Lines.ШАХТА_ЗАМЕТИЛ, Set.of("много"), Map.of(), сейчас, null, null, who.getPos());
            this.многоВ = сейчас;
            this.названные.addAll(жилы);
            return;
        }
        BlockPos лучшая = null;
        какая = null;
        for (BlockPos ж2 : жилы) {
            р2 = ПодЗемлёй.руда(мир.getBlockState(ж2));
            if (р2 == null || какая != null && ((Руда)какая).цена >= ((Руда)р2).цена) continue;
            лучшая = ж2;
            какая = р2;
        }
        boolean другаяРядом = видно.stream().anyMatch(р -> ПодЗемлёй.руда(мир.getBlockState(р)) != Руда.УГОЛЬ);
        if (какая == null || какая == Руда.УГОЛЬ && (жилы.size() > 1 || другаяРядом) || who.кирка().мояЖила(лучшая) || !this.можноНазвать(сейчас, (Руда)какая, лучшая)) {
            return;
        }
        Кирка.Решение решение = решено.get(лучшая);
        if (решение == Кирка.Решение.ЛАВА_У || решение == Кирка.Решение.ЛАВА_ЗА) {
            this.ждёт = new Показ(лучшая, Vec3d.ofCenter((Vec3i)лучшая), решение == Кирка.Решение.ЛАВА_У ? Lines.ШАХТА_ЛАВА_У : Lines.ШАХТА_ЛАВА_ЗА, ПодЗемлёй.лаваМетки(мир, решение, лучшая), Map.of("где", ПодЗемлёй.где(who, лучшая), "руда", ((Руда)какая).название), сейчас, null, null, who.getPos());
            this.назвал(сейчас, (Руда)какая, лучшая);
            McFriend.LOGGER.info("Боря: под землёй — {} в {}, а у неё лава ({}): не трогаю", new Object[]{((Руда)какая).метка, лучшая.toShortString(), решение == Кирка.Решение.ЛАВА_У ? "видна" : "за камнем"});
            return;
        }
        BlockState какЕсть = мир.getBlockState(лучшая);
        if (Кирка.былаБы(who, какЕсть) && (намёкСейчас || who.getRandom().nextInt(5) == 0)) {
            намёкСейчас = false;
            this.ждёт = new Показ(лучшая, Vec3d.ofCenter((Vec3i)лучшая), Lines.ШАХТА_НЕ_ВЗЯТЬ, Set.of(), Map.of("где", ПодЗемлёй.где(who, лучшая), "руда", ((Руда)какая).название, "кирка", Кирка.какаяНужна(какЕсть)), сейчас, null, null, who.getPos());
            this.назвал(сейчас, (Руда)какая, лучшая);
            McFriend.LOGGER.info("Боря: под землёй — {} в {}: была бы у меня {}", new Object[]{((Руда)какая).метка, лучшая.toShortString(), Кирка.какаяНужна(какЕсть)});
            return;
        }
        this.ждёт = ПодЗемлёй.темно((World)мир, лучшая) ? new Показ(лучшая, Vec3d.ofCenter((Vec3i)лучшая), Lines.ШАХТА_ЗАМЕТИЛ, Set.of("в темноте"), Map.of("где", ПодЗемлёй.где(who, лучшая), "руда", ((Руда)какая).название), сейчас, ((Руда)какая).взгляд, ((Руда)какая).голос, who.getPos()) : new Показ(лучшая, Vec3d.ofCenter((Vec3i)лучшая), Lines.ШАХТА_ЗАМЕТИЛ, Set.of(((Руда)какая).метка), Map.of("где", ПодЗемлёй.где(who, лучшая)), сейчас, null, null, who.getPos());
        this.назвал(сейчас, (Руда)какая, лучшая);
        McFriend.LOGGER.info("Боря: под землёй — заметил руду: {} в {}, жил {}", new Object[]{((Руда)какая).метка, лучшая.toShortString(), жилы.size()});
    }

    private boolean можноНазвать(long сейчас, Руда какая, BlockPos где) {
        // Existing authored dialogue has no dedicated copper or arbitrary-mod ore tags.
        if (какая == Руда.МЕДЬ || какая == Руда.ДРУГАЯ) return false;
        if (this.названные.stream().anyMatch(н -> н.getSquaredDistance((Vec3i)где) <= 9.0)) {
            return false;
        }
        if (какая.всегда()) {
            return true;
        }
        Long было = this.назвалВ.get(какая);
        return было == null || сейчас - было >= (какая == Руда.УГОЛЬ ? 3600L : 2400L);
    }

    private void назвал(long сейчас, Руда какая, BlockPos где) {
        this.назвалВ.put(какая, сейчас);
        this.называл.add(какая);
        this.названные.add(где);
    }

    void недостал(ItemEntity e) {
        if (this.недостал.size() > 64) {
            this.недостал.clear();
        }
        this.недостал.add(e.getUuid());
    }

    static boolean рудное(ItemStack s) {
        BlockItem блок;
        if (s.isIn(RAW_MATERIALS) || s.isOf(Items.RAW_COPPER) || s.isOf(Items.COAL) || s.isOf(Items.RAW_IRON) || s.isOf(Items.RAW_GOLD) || s.isOf(Items.REDSTONE) || s.isOf(Items.LAPIS_LAZULI) || s.isOf(Items.EMERALD) || s.isOf(Items.DIAMOND)) {
            return true;
        }
        Item item = s.getItem();
        return item instanceof BlockItem && ПодЗемлёй.руда((блок = (BlockItem)item).getBlock().getDefaultState()) != null;
    }

    void тыВыкопал(ServerWorld мир, BlockPos где, BlockState что, UUID player) {
        if (ПодЗемлёй.руда(что) == null) {
            return;
        }
        this.выкопал.add(new Выкопал(где.toImmutable(), мир.getTime(), мир, player));
        while (this.выкопал.size() > 64) {
            this.выкопал.remove(0);
        }
    }

    public ItemEntity обронил() {
        return this.обронил != null && this.обронил.isAlive() ? this.обронил : null;
    }

    boolean playerOre(ItemEntity e) { return рудное(e.getStack()) && изВыкопанного(e) != null; }

    private UUID изВыкопанного(ItemEntity e) {
        UUID player = null;
        for (Выкопал в : this.выкопал) {
            if (в.world() != e.getWorld()) continue;
            double dx = e.getX() - (в.где().getX() + 0.5);
            double dz = e.getZ() - (в.где().getZ() + 0.5);
            double dy = e.getY() - в.где().getY();
            if (dx * dx + dz * dz > 6.25 || dy < -3.0 || dy > 1.5) continue;
            if (player != null && !player.equals(в.player())) return null; // ambiguous provenance
            player = в.player();
        }
        return player;
    }

    UUID candidateRecipient() { return candidateRecipient; }

    private void искатьОброненное(ServerWorld мир, BoryaEntity who) {
        long сейчас = мир.getTime();
        this.выкопал.removeIf(в -> в.world() != мир || сейчас < в.когда() || сейчас - в.когда() > 6000L);
        this.обронил = null;
        this.candidateRecipient = null;
        if (this.выкопал.isEmpty() || !ПодЗемлёй.свободен(who) || !Теснота.подЗемлёй((World)мир, who.getBlockPos())) {
            return;
        }
        ItemEntity лучшая = null;
        for (ItemEntity e2 : мир.getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(16.0), e -> Drops.availableTo(who, e) && !Drops.ownMiningDrop(who,e) && e.getOwner() == null && ПодЗемлёй.рудное(e.getStack()))) {
            UUID recipient = this.изВыкопанного(e2);
            PlayerEntity ты = recipient == null ? null : мир.getPlayerByUuid(recipient);
            if (ты == null || !ты.isAlive() || ты.isSpectator() || !who.мой(ты)
                    || ты.squaredDistanceTo(who) > 256 || !this.твоя.isEmpty()
                    && (oreRecipient != null ? !oreRecipient.equals(recipient) : !recipient.equals(who.хозяин()))
                    || e2.distanceTo(ты) < 10 || this.недостал.contains(e2.getUuid()) || !Pickup.лежит(e2)
                    || !ПодЗемлёй.видитВещь(мир, who, e2)
                    || лучшая != null && e2.squaredDistanceTo(who) >= лучшая.squaredDistanceTo(who)) continue;
            лучшая = e2;
            this.candidateRecipient = recipient;
        }
        this.обронил = лучшая;
    }

    private static boolean видитВещь(World мир, BoryaEntity who, ItemEntity e) {
        Vec3d вещь = e.getPos().add(0.0, 0.2, 0.0);
        return мир.raycast(new RaycastContext(who.getEyePos(), вещь, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who)).getType() == HitResult.Type.MISS;
    }

    public void подобрал(BoryaEntity who, Drops.Taken взял) {
        if (взял.from() != null || !ПодЗемлёй.рудное(взял.what())
                || !(who.tasks().current() instanceof ПодбираетРуду task)
                || !task.matchesPickup(взял.entityId()) || task.recipient() == null) return;
        UUID recipient = task.recipient();
        if (!this.твоя.isEmpty() && !(oreRecipient != null ? oreRecipient.equals(recipient)
                : recipient.equals(who.хозяин()))) return;
        oreRecipient = recipient;
        this.твоя.merge(взял.what().getItem(), взял.what().getCount(), ПодЗемлёй::sumCounts);
        McFriend.LOGGER.info("Боря: под землёй — подобрал твою руду: {} ×{}, отдам на выходе", взял.what().getName().getString(), взял.what().getCount());
    }

    public int твоей(Item что) {
        return this.твоя.getOrDefault(что, 0);
    }

    public boolean естьТвоя() {
        return !this.твоя.isEmpty();
    }

    static PlayerEntity тыДляРуды(BoryaEntity who) {
        UUID recipient = who.подЗемлёй().oreRecipient;
        if (recipient == null) recipient = who.хозяин(); // old save migration
        if (recipient == null || who.хозяин() != null && !recipient.equals(who.хозяин())) return null;
        PlayerEntity player = who.getWorld().getPlayerByUuid(recipient);
        return Threat.validCompanionRecipient(who, player, 64.0) ? player : null;
    }

    private void следитьНаверху(ServerWorld мир, BoryaEntity who) {
        PlayerEntity ты;
        PlayerEntity playerEntity = ты = this.твоя.isEmpty() ? null : ПодЗемлёй.тыДляРуды(who);
        if (ты == null || Теснота.подЗемлёй((World)мир, ты.getBlockPos()) || Where.вШахте(мир, ты.getBlockPos())) {
            this.тыНаверхуС = -1L;
            return;
        }
        if (this.тыНаверхуС < 0L) {
            this.тыНаверхуС = мир.getTime();
        }
    }

    public boolean пораОтдать(BoryaEntity who) {
        return !this.твоя.isEmpty() && this.тыНаверхуС >= 0L && who.getWorld().getTime() - this.тыНаверхуС >= 40L && ПодЗемлёй.тыДляРуды(who) != null;
    }

    int отдать(BoryaEntity who, PlayerEntity ты) {
        if (ты == null || ты != тыДляРуды(who) || ты.getWorld() != who.getWorld()
                || ты.squaredDistanceTo(who) > 6.25) return 0;
        int бросил = 0;
        var entries = this.твоя.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            ItemStack template = new ItemStack(entry.getKey());
            int left = entry.getValue();
            int available = 0;
            for (int slot = 0; slot < who.bag().size(); slot++) {
                ItemStack stack = who.bag().getStack(slot);
                if (ItemStack.areItemsAndComponentsEqual(stack, template)) available += stack.getCount();
            }
            int requested = Math.min(left, available);
            int sent = 0;
            while (sent < requested) {
                int count = Math.min(requested - sent, template.getMaxCount());
                int actual = Toss.returnMatching(who, who.bag(), template.copyWithCount(count), ты.getPos(), false);
                sent += actual;
                if (actual < count) break;
            }
            бросил += sent;
            if (left == sent) entries.remove();
            else entry.setValue(left - sent);
        }
        if (this.твоя.isEmpty()) oreRecipient = null;
        this.тыНаверхуС = -1L;
        if (бросил > 0) {
            Remark.сказать(who, Lines.ШАХТА_ОТДАЮ, this);
            McFriend.LOGGER.info("Боря: вышли наверх — отдал тебе руду, что подобрал за тобой: {} шт.", бросил);
        }
        return бросил;
    }

    public void save(NbtCompound tag) {
        NbtList список = new NbtList();
        for (Map.Entry<Item, Integer> entry : this.твоя.entrySet()) {
            NbtCompound nbtCompound = new NbtCompound();
            nbtCompound.putString("id", Registries.ITEM.getId(entry.getKey()).toString());
            nbtCompound.putInt("n", entry.getValue().intValue());
            список.add(nbtCompound);
        }
        tag.put("ШахтаТвояРуда", (NbtElement)список);
        if (oreRecipient != null && !this.твоя.isEmpty()) tag.putUuid("ШахтаРудаКому", oreRecipient);
        NbtCompound вспомнить = new NbtCompound();
        for (Map.Entry<Identifier, String> entry : this.вспомнить.entrySet()) {
            вспомнить.putString(entry.getKey().toString(), entry.getValue());
        }
        tag.put("ШахтаВспомнить", (NbtElement)вспомнить);
        NbtCompound nbtCompound = new NbtCompound();
        for (Map.Entry<String, Long> е : this.темнотаВид.entrySet()) {
            nbtCompound.putLong(е.getKey(), е.getValue().longValue());
        }
        tag.put("ШахтаТемнота", (NbtElement)nbtCompound);
    }

    private static int sumCounts(int first, int second) {
        return (int)Math.min(Integer.MAX_VALUE, (long)first + second);
    }

    public void load(NbtCompound tag) {
        invalidateObservation();
        this.темнотаВид.clear();
        NbtCompound темнота = tag.getCompound("ШахтаТемнота");
        for (String вид : темнота.getKeys()) {
            this.темнотаВид.put(вид, темнота.getLong(вид));
        }
        this.вспомнить.clear();
        NbtCompound вспомнить = tag.getCompound("ШахтаВспомнить");
        for (String ключ : вспомнить.getKeys()) {
            Identifier вид = Identifier.tryParse((String)ключ);
            if (вид == null) continue;
            this.вспомнить.put(вид, вспомнить.getString(ключ));
        }
        this.твоя.clear();
        oreRecipient = tag.containsUuid("ШахтаРудаКому") ? tag.getUuid("ШахтаРудаКому") : null;
        this.тыНаверхуС = -1L;
        for (NbtElement т : tag.getList("ШахтаТвояРуда", 10)) {
            NbtCompound к = (NbtCompound)т;
            Identifier id = Identifier.tryParse((String)к.getString("id"));
            if (id == null || !Registries.ITEM.containsId(id)
                    || !к.contains("n", NbtElement.INT_TYPE) || к.getInt("n") <= 0) continue;
            this.твоя.merge((Item)Registries.ITEM.get(id), к.getInt("n"), ПодЗемлёй::sumCounts);
        }
        if (this.твоя.isEmpty()) oreRecipient = null;
    }

    static PlayerEntity ты(BoryaEntity who) {
        return Threat.companionPlayer(who, 16.0);
    }

    public static boolean слушаетСам(BoryaEntity who) {
        return Теснота.подЗемлёй(who.getWorld(), who.getBlockPos()) && ПодЗемлёй.ты(who) != null;
    }

    public MobEntity услышал(BoryaEntity who) {
        ServerWorld мир;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld) || (мир = (ServerWorld)world).getTime() - this.слушалВ < 400L || !ПодЗемлёй.свободен(who) || !ПодЗемлёй.слушаетСам(who) || who.bubble().говорит()) {
            return null;
        }
        long сейчас = мир.getTime();
        this.слушал.values().removeIf(когда -> сейчас - когда > 600L);
        this.темнотаПро.values().removeIf(когда -> сейчас - когда > 6000L);
        this.слышен = who.враги().слышуНевидного(who, м -> !this.слушал.containsKey(м.getUuid()) && !this.темнотаПро.containsKey(м.getUuid()));
        return this.слышен;
    }

    MobEntity взятьУслышанного() {
        MobEntity м = this.слышен;
        this.слышен = null;
        return м != null && м.isAlive() ? м : null;
    }

    void слушает(BoryaEntity who, MobEntity м) {
        long сейчас = who.getWorld().getTime();
        this.слушал.put(м.getUuid(), сейчас);
        this.слушалВ = сейчас;
    }

    static boolean небоится(BoryaEntity who, MobEntity м) {
        boolean дерётся = (Fight.всегда || OpenSkills.бой()) && !who.getCommandTags().contains("mcfriend.без_драки");
        return дерётся && Уверенность.осилит(who, м);
    }

    static String ктоЭто(MobEntity м) {
        Set<String> про = Enemies.про(м);
        if (про.contains("утопленник")) {
            return "утопленник";
        }
        for (String к : List.of("зомби", "скелет", "паук")) {
            if (!про.contains(к)) continue;
            return к;
        }
        return null;
    }

    static boolean сказатьПроЗлого(BoryaEntity who, MobEntity м, Object чья, boolean вТемноте, boolean небоится) {
        Identifier вид;
        if (м.getType() == EntityType.WARDEN) {
            return false;
        }
        HashSet<String> есть = new HashSet<String>();
        HashSet<String> нужно = new HashSet<String>();
        String кто = ПодЗемлёй.ктоЭто(м);
        есть.add("кто-то");
        if (вТемноте) {
            есть.add("в темноте");
            нужно.add("в темноте");
            if (who.подЗемлёй().тыИдёшьК(м)) {
                есть.add("туда");
            }
        } else {
            if (who.враги().слышноНевидных() >= 3) {
                есть.add("много");
                нужно.add("много");
            }
            if ((double)м.distanceTo((Entity)who) <= 8.0) {
                есть.add("за стеной");
            }
        }
        Identifier identifier = вид = небоится ? Lines.ШАХТА_СЛЫШУ_НЕ_БОЮСЬ : Lines.ШАХТА_СЛЫШУ_БОЮСЬ;
        if (кто != null && who.getRandom().nextDouble() < 0.6666666666666666) {
            HashSet<String> сНим = new HashSet<String>(нужно);
            сНим.add(кто);
            if (Lines.сМетками(вид, сНим)) {
                есть.add(кто);
                нужно = сНим;
            }
        }
        who.смотретьПокаГоворит(м.getEyePos(), чья);
        return Remark.сказать(who, вид, чья, есть, нужно);
    }

    static boolean вТемноте(BoryaEntity who, MobEntity м) {
        return м != null && ПодЗемлёй.слушаетСам(who) && ПодЗемлёй.темноВ(who.getWorld(), BlockPos.ofFloored((Position)м.getEyePos()));
    }

    static boolean вТемнотеСказал(BoryaEntity who, MobEntity м, Object чья) {
        return ПодЗемлёй.вТемноте(who, м) && who.подЗемлёй().предупредить(who, м, чья);
    }

    public void сказалПро(MobEntity м) {
        this.темнотаПро.put(м.getUuid(), м.getWorld().getTime());
    }

    boolean предупредить(BoryaEntity who, MobEntity м, Object чья) {
        long сейчас = who.getWorld().getTime();
        this.темнотаПро.values().removeIf(когда -> сейчас - когда > 6000L);
        if (this.темнотаПро.containsKey(м.getUuid())) {
            return false;
        }
        double даль = ПодЗемлёй.доВас(who, м);
        String вид = ПодЗемлёй.видЗлого(м);
        if (даль > 16.0) {
            McFriend.LOGGER.info("Боря: под землёй вижу злого в темноте — {} в {} бл, дальше {}: молчу, подойдёт — скажу", new Object[]{вид, String.format(Locale.ROOT, "%.1f", даль), 16});
            return false;
        }
        Long было = this.темнотаВид.get(вид);
        if (было != null && сейчас - было < 1800L) {
            this.темнотаПро.put(м.getUuid(), сейчас);
            McFriend.LOGGER.info("Боря: под землёй вижу злого в темноте — {} в {} бл: про {} говорил {} с назад, молчу", new Object[]{вид, String.format(Locale.ROOT, "%.1f", даль), вид, (сейчас - было) / 20L});
            return false;
        }
        boolean небоится = ПодЗемлёй.небоится(who, м);
        if (!ПодЗемлёй.сказатьПроЗлого(who, м, чья, true, небоится)) {
            return false;
        }
        this.темнотаПро.put(м.getUuid(), сейчас);
        this.темнотаВид.put(вид, сейчас);
        McFriend.LOGGER.info("Боря: под землёй вижу злого в темноте, тебе не видно — {} в {} бл, {}", new Object[]{вид, String.format(Locale.ROOT, "%.1f", даль), небоится ? "не боюсь" : "тревожно"});
        return true;
    }

    long проВидРано(BoryaEntity who, MobEntity м) {
        Long было = this.темнотаВид.get(ПодЗемлёй.видЗлого(м));
        long сейчас = who.getWorld().getTime();
        return было != null && сейчас - было < 1800L ? (сейчас - было) / 20L : -1L;
    }

    void проВидСказал(BoryaEntity who, MobEntity м) {
        this.темнотаВид.put(ПодЗемлёй.видЗлого(м), who.getWorld().getTime());
    }

    private static double доВас(BoryaEntity who, MobEntity м) {
        PlayerEntity ты = ПодЗемлёй.ты(who);
        return Math.min((double)м.distanceTo((Entity)who), ты == null ? Double.MAX_VALUE : (double)м.distanceTo((Entity)ты));
    }

    static String видЗлого(MobEntity м) {
        String кто = ПодЗемлёй.ктоЭто(м);
        if (кто != null) {
            return кто;
        }
        String группа = Enemies.группа(м);
        return группа != null ? группа : Registries.ENTITY_TYPE.getId(м.getType()).getPath();
    }

    private void темнотаБлиже(BoryaEntity who) {
        if (!ПодЗемлёй.слушаетСам(who) || who.bubble().говорит() || who.isSleeping() || who.вОбмороке() || who.погиб()) {
            return;
        }
        Enemies враги = who.враги();
        for (MobEntity м : враги.злые()) {
            if (!м.isAlive() || !враги.замечен(м) || !враги.видит(м) || this.темнотаПро.containsKey(м.getUuid()) || !(ПодЗемлёй.доВас(who, м) <= 16.0) || !ПодЗемлёй.вТемноте(who, м) || !this.предупредить(who, м, this)) continue;
            return;
        }
    }

    private void следитьЗаТобой(BoryaEntity who) {
        PlayerEntity ты = ПодЗемлёй.ты(who);
        if (ты == null) {
            this.тыГде = null;
            this.тыШёл = Vec3d.ZERO;
            this.observedPlayer = null;
            return;
        }
        Vec3d где = ты.getPos();
        this.тыШёл = this.тыГде == null || !ты.getUuid().equals(observedPlayer)
                ? Vec3d.ZERO : new Vec3d(где.x - this.тыГде.x, 0.0, где.z - this.тыГде.z);
        this.тыГде = где;
        this.observedPlayer = ты.getUuid();
    }

    boolean тыИдёшьК(MobEntity м) {
        if (this.тыГде == null || this.тыШёл.length() < 0.4) {
            return false;
        }
        Vec3d к = new Vec3d(м.getX() - this.тыГде.x, 0.0, м.getZ() - this.тыГде.z);
        return к.length() > 0.01 && this.тыШёл.dotProduct(к) / (this.тыШёл.length() * к.length()) >= 0.5;
    }

    public static boolean первуюОставить(BoryaEntity who, Entity зверь) {
        return зверь != null && Теснота.подЗемлёй(who.getWorld(), who.getBlockPos()) && Lines.знаем(зверь) && who.met().встреч(Lines.имя(зверь)) == 0;
    }

    public Встреча встреча() {
        return this.встреча;
    }

    Встреча взятьВстречу() {
        Встреча в = this.встреча;
        this.встреча = null;
        return в;
    }

    void прервана(Identifier вид, String метка) {
        this.вспомнить.put(вид, метка);
        McFriend.LOGGER.info("Боря: под землёй — первую встречу ({}) перебили, вспомню, когда будет спокойно", вид.getPath());
    }

    void состоялась(Identifier вид) {
        this.вспомнить.remove(вид);
    }

    static String меткаВспомнить(Identifier вид) {
        return switch (вид.getPath()) {
            case "bat" -> "летучая мышь";
            case "glow_squid" -> "спрут";
            case "axolotl" -> "аксолотль";
            default -> "общее";
        };
    }

    static Identifier пещера(World мир, BlockPos где) {
        RegistryEntry<net.minecraft.world.biome.Biome> биом = мир.getBiome(где);
        if (биом.matchesKey(BiomeKeys.LUSH_CAVES)) {
            return Lines.ШАХТА_ПЫШНАЯ;
        }
        if (биом.matchesKey(BiomeKeys.DRIPSTONE_CAVES)) {
            return Lines.ШАХТА_КАРСТОВАЯ;
        }
        return null;
    }

    static Entity виденЗверь(ServerWorld мир, BoryaEntity who) {
        MobEntity ближний = null;
        MobEntity ближнийНовый = null;
        double ближе = Double.MAX_VALUE;
        double ближеНовый = Double.MAX_VALUE;
        for (MobEntity м2 : мир.getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(12.0), м -> м.isAlive() && !(м instanceof Monster) && Lines.знаем((Entity)м))) {
            double даль = м2.squaredDistanceTo((Entity)who);
            if (даль > 144.0 || даль >= ближе && даль >= ближеНовый || !ПодЗемлёй.видноЕго((World)мир, who, (Entity)м2)) continue;
            if (who.met().встреч(Lines.имя((Entity)м2)) == 0 && даль < ближеНовый) {
                ближеНовый = даль;
                ближнийНовый = м2;
            }
            if (!(даль < ближе)) continue;
            ближе = даль;
            ближний = м2;
        }
        return ближнийНовый != null ? ближнийНовый : ближний;
    }

    static boolean видноЕго(World мир, BoryaEntity who, Entity кто) {
        Vec3d глаза = who.getEyePos();
        Box коробка = кто.getBoundingBox();
        Vec3d середина = коробка.getCenter();
        for (Vec3d точка : List.of(середина, new Vec3d(середина.x, коробка.maxY - 0.05, середина.z), кто.getEyePos())) {
            if (мир.raycast(new RaycastContext(глаза, точка, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who)).getType() != HitResult.Type.MISS) continue;
            return true;
        }
        return false;
    }

    private static boolean видноЕщё(ServerWorld мир, BoryaEntity who, Identifier вид) {
        if (Lines.ШАХТА_ПЫШНАЯ.equals(вид) || Lines.ШАХТА_КАРСТОВАЯ.equals(вид)) {
            return вид.equals(ПодЗемлёй.пещера((World)мир, who.getBlockPos()));
        }
        for (MobEntity м2 : мир.getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(16.0), м -> м.isAlive() && вид.equals(Lines.имя((Entity)м)))) {
            if (!ПодЗемлёй.видноЕго((World)мир, who, (Entity)м2)) continue;
            return true;
        }
        return false;
    }

    private void живое(ServerWorld мир, BoryaEntity who) {
        this.встреча = null;
        if (!ПодЗемлёй.свободен(who) || !Теснота.подЗемлёй((World)мир, who.getBlockPos()) || ПодЗемлёй.ты(who) == null) {
            return;
        }
        MobEntity злой = who.враги().злойРядом((Entity)who, 16.0);
        if (злой != null) {
            if (мир.getTime() - this.злойЖдёмВ >= 100L) {
                this.злойЖдёмВ = мир.getTime();
                McFriend.LOGGER.info("Боря: под землёй злой рядом — «впервые» подождёт ({} в {} бл)", злой.getType().getName().getString(), String.format(Locale.ROOT, "%.1f", Float.valueOf(злой.distanceTo((Entity)who))));
            }
            return;
        }
        long сейчас = мир.getTime();
        Identifier пещера = ПодЗемлёй.пещера((World)мир, who.getBlockPos());
        if (пещера != null && who.met().встреч(пещера) == 0 && !Разглядывает.целиВПещере(who, пещера).isEmpty()) {
            this.встреча = new Встреча(Как.ПЕРВАЯ, пещера, Lines.ШАХТА_ПЫШНАЯ.equals(пещера) ? "пышная" : "карстовая", null);
            return;
        }
        Встреча место = who.постройки().встреча(мир, who);
        if (место != null) {
            this.встреча = место;
            return;
        }
        Entity зверь = ПодЗемлёй.виденЗверь(мир, who);
        if (зверь != null) {
            Identifier вид = Lines.имя(зверь);
            if (who.met().встреч(вид) == 0) {
                this.встреча = new Встреча(Как.ПЕРВАЯ, вид, ПодЗемлёй.меткаВспомнить(вид), зверь);
                return;
            }
            if (who.said().можно(вид, сейчас) && !who.bubble().говорит()) {
                if (Follow.наХоду(who)) {
                    this.сказатьНаХоду(who, зверь, вид);
                    return;
                }
                if (who.tasks().current() instanceof Follow) {
                    this.встреча = new Встреча(Как.СТОЯ, вид, ПодЗемлёй.меткаВспомнить(вид), зверь);
                    return;
                }
            }
        }
        if (!this.вспомнить.isEmpty() && who.враги().тихо() >= 100L && !who.bubble().говорит()) {
            for (Map.Entry<Identifier, String> е : this.вспомнить.entrySet()) {
                if (ПодЗемлёй.видноЕщё(мир, who, е.getKey())) continue;
                this.встреча = new Встреча(Как.ВСПОМИНАЕТ, е.getKey(), е.getValue(), null);
                return;
            }
        }
    }

    private void сказатьНаХоду(BoryaEntity who, Entity зверь, Identifier вид) {
        Lines.Фраза фраза = Lines.про(зверь, who.met(), who.getRandom());
        if (фраза.пусто()) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        who.said().сказал(вид, сейчас);
        who.met().встретил(вид);
        who.eyes().глянуть(зверь.getEyePos());
        who.bubble().сказатьСЛицом(фраза, who.tasks().current(), вид.getPath());
        McFriend.LOGGER.info("Боря: под землёй на ходу — {}: «{}»", вид.getPath(), фраза.текст());
    }

    private void приметы(ServerWorld мир, BoryaEntity who) {
        if (!ПодЗемлёй.свободен(who) || who.bubble().говорит() || !Теснота.подЗемлёй((World)мир, who.getBlockPos()) || ПодЗемлёй.ты(who) == null) {
            return;
        }
        long сейчас = мир.getTime();
        this.капалоГде.removeIf(к -> к.getSquaredDistance((Vec3i)who.getBlockPos()) > 4096.0);
        for (boolean лава : new boolean[]{true, false}) {
            BlockPos потолок;
            String метка;
            String string = метка = лава ? "лава сверху" : "вода сверху";
            if (сейчас - this.приметаВ.getOrDefault(метка, -2400L) < 2400L || лава && ПодЗемлёй.лаваТебеВидна(мир, who) || (потолок = this.капли(мир, who, лава)) == null) continue;
            this.капалоГде.add(потолок);
            this.сказатьПримету(who, метка, new Vec3d((double)потолок.getX() + 0.5, (double)потолок.getY() - 0.05, (double)потолок.getZ() + 0.5));
            return;
        }
        if (сейчас - this.приметаВ.getOrDefault("лава звук", -2400L) >= 2400L && ПодЗемлёй.лаваЗаСтеной(мир, who) && !ПодЗемлёй.лаваТебеВидна(мир, who)) {
            who.eyes().оглянуться(who.getEyePos().add(who.getRotationVector().multiply(-4.0)), 30);
            this.сказатьПримету(who, "лава звук", null);
        }
    }

    private BlockPos капли(ServerWorld мир, BoryaEntity who, boolean лава) {
        BlockPos я = who.getBlockPos();
        Vec3d глаза = who.getEyePos();
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        for (int dx = -8; dx <= 8; ++dx) {
            for (int dz = -8; dz <= 8; ++dz) {
                for (int dy = 1; dy <= 8; ++dy) {
                    Vec3d капля;
                    double даль;
                    FluidState жидкость;
                    BlockState что;
                    BlockPos потолок = я.add(dx, dy, dz);
                    if (this.капалоГде.contains(потолок) || (что = мир.getBlockState(потолок)).isAir() || !что.getFluidState().isEmpty() || что.isIn(BlockTags.IMPERMEABLE) || !что.isFullCube((BlockView)мир, потолок) || (жидкость = мир.getFluidState(потолок.up())).isEmpty()) continue;
                    if (лава) {
                        if (!жидкость.isIn(FluidTags.LAVA)) continue;
                    } else if (!жидкость.isIn(FluidTags.WATER)) continue;
                    BlockState под = мир.getBlockState(потолок.down());
                    if (!под.getFluidState().isEmpty() || под.isFullCube((BlockView)мир, потолок.down()) || (даль = (капля = new Vec3d((double)потолок.getX() + 0.5, (double)потолок.getY() - 0.05, (double)потолок.getZ() + 0.5)).squaredDistanceTo(глаза)) >= ближе || мир.raycast(new RaycastContext(глаза, капля, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who)).getType() != HitResult.Type.MISS) continue;
                    ближе = даль;
                    лучший = потолок;
                }
            }
        }
        return лучший;
    }

    private static boolean лаваЗаСтеной(ServerWorld мир, BoryaEntity who) {
        BlockPos я = who.getBlockPos();
        Vec3d глаза = who.getEyePos();
        for (BlockPos к : BlockPos.iterate((BlockPos)я.add(-8, -8, -8), (BlockPos)я.add(8, 8, 8))) {
            Vec3d над;
            if (!мир.getFluidState(к).isIn(FluidTags.LAVA) || !мир.getBlockState(к.up()).isAir() || Vec3d.ofCenter((Vec3i)к).distanceTo(глаза) > 8.0 || мир.raycast(new RaycastContext(глаза, над = Vec3d.ofCenter((Vec3i)к.up()), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who)).getType() == HitResult.Type.MISS) continue;
            return true;
        }
        return false;
    }

    private static boolean лаваТебеВидна(ServerWorld мир, BoryaEntity who) {
        PlayerEntity ты = ПодЗемлёй.ты(who);
        if (ты == null || ты.getWorld() != мир) {
            return false;
        }
        BlockPos я = who.getBlockPos();
        Vec3d егоГлаза = who.getEyePos();
        Vec3d твоиГлаза = ты.getEyePos();
        for (BlockPos к : BlockPos.iterate((BlockPos)я.add(-8, -8, -8), (BlockPos)я.add(8, 8, 8))) {
            Vec3d верх;
            if (!мир.getFluidState(к).isIn(FluidTags.LAVA) || !мир.getBlockState(к.up()).isAir() || Vec3d.ofCenter((Vec3i)к).distanceTo(егоГлаза) > 8.0 || мир.raycast(new RaycastContext(твоиГлаза, верх = new Vec3d((double)к.getX() + 0.5, (double)к.getY() + 0.95, (double)к.getZ() + 0.5), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)ты)).getType() != HitResult.Type.MISS) continue;
            return true;
        }
        return false;
    }

    void гравийНад(BoryaEntity who, BlockPos гравий) {
        long сейчас = who.getWorld().getTime();
        if (сейчас - this.приметаВ.getOrDefault("гравий", -1200L) < 1200L || !ПодЗемлёй.свободен(who) || who.bubble().говорит() || !Теснота.подЗемлёй(who.getWorld(), who.getBlockPos()) || ПодЗемлёй.ты(who) == null) {
            return;
        }
        this.сказатьПримету(who, "гравий", Vec3d.ofCenter((Vec3i)гравий));
    }

    private void сказатьПримету(BoryaEntity who, String метка, Vec3d куда) {
        if (куда != null) {
            who.смотретьПокаГоворит(куда, this);
        }
        if (Remark.сказать(who, Lines.ШАХТА_ПРИМЕТА, this, Set.of(метка), Set.of(метка))) {
            this.приметаВ.put(метка, who.getWorld().getTime());
            McFriend.LOGGER.info("Боря: под землёй примета — {}", метка);
        }
    }

    public static boolean камень(ItemStack s) {
        return s.isOf(Items.COBBLESTONE) || s.isOf(Items.STONE) || s.isOf(Items.DIORITE) || s.isOf(Items.ANDESITE) || s.isOf(Items.GRANITE) || s.isOf(Items.TUFF) || s.isOf(Items.COBBLED_DEEPSLATE) || s.isOf(Items.DEEPSLATE) || s.isOf(Items.GRAVEL) || s.isOf(Items.DIRT);
    }

    public static boolean судитьКамень(ItemEntity e) {
        return ПодЗемлёй.камень(e.getStack()) && Теснота.подЗемлёй(e.getWorld(), e.getBlockPos());
    }

    public static boolean лишнийКамень(BoryaEntity who, ItemEntity e) {
        return ПодЗемлёй.судитьКамень(e) && ЗапасБлоков.всего(who) >= 128;
    }

    static boolean свободен(BoryaEntity who) {
        if (who.isSleeping() || who.вОбмороке() || who.ordered() || who.неДоРазговоров()) {
            return false;
        }
        Task дело = who.tasks().current();
        return дело == null || дело instanceof NothingToDo || дело instanceof Follow || дело instanceof Блоки;
    }

    static boolean видит(World мир, BoryaEntity who, BlockPos руда) {
        Vec3d глаза = who.getEyePos();
        double[] offsets = {0, -.28, .28};
        for (Direction d : Direction.values()) {
            BlockPos перед = руда.offset(d);
            BlockState что = мир.getBlockState(перед);
            Vec3d normal = new Vec3d(d.getOffsetX(), d.getOffsetY(), d.getOffsetZ());
            Vec3d face = Vec3d.ofCenter(руда).add(normal.multiply(.5));
            Vec3d delta = глаза.subtract(face);
            if (!что.getCollisionShape(мир, перед).isEmpty()
                    || delta.dotProduct(normal) <= 0 || delta.lengthSquared() > 256) continue;
            Vec3d u = d.getAxis() == Direction.Axis.X ? new Vec3d(0, 0, 1) : new Vec3d(1, 0, 0);
            Vec3d v = d.getAxis() == Direction.Axis.Y ? new Vec3d(0, 0, 1) : new Vec3d(0, 1, 0);
            for (double x : offsets) for (double y : offsets) {
                Vec3d point = face.add(normal.multiply(.05)).add(u.multiply(x)).add(v.multiply(y));
                if (мир.raycast(new RaycastContext(глаза, point, RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, who)).getType() == HitResult.Type.MISS
                        && !ПодЗемлёй.лаваНаЛуче(мир, глаза, point)) return true;
            }
        }
        return false;
    }

    static boolean лаваНаЛуче(World мир, Vec3d от, Vec3d до) {
        double длина = от.distanceTo(до);
        int шагов = Math.max(1, (int)Math.ceil(длина / 0.2));
        BlockPos.Mutable к = new BlockPos.Mutable();
        for (int i = 1; i <= шагов; ++i) {
            Vec3d т = от.lerp(до, (double)i / (double)шагов);
            к.set(MathHelper.floor((double)т.x), MathHelper.floor((double)т.y), MathHelper.floor((double)т.z));
            if (!мир.getFluidState((BlockPos)к).isIn(FluidTags.LAVA)) continue;
            return true;
        }
        return false;
    }

    static boolean темноВ(World мир, BlockPos где) {
        return Math.max(мир.getLightLevel(LightType.BLOCK, где), мир.getLightLevel(LightType.SKY, где)) <= 3;
    }

    static boolean темно(World мир, BlockPos руда) {
        int свет = 0;
        for (Direction d : Direction.values()) {
            BlockPos перед = руда.offset(d);
            if (!мир.getBlockState(перед).isAir()) continue;
            свет = Math.max(свет, Math.max(мир.getLightLevel(LightType.BLOCK, перед), мир.getLightLevel(LightType.SKY, перед)));
        }
        return свет <= 3;
    }

    static String где(BoryaEntity who, BlockPos руда) {
        double выше = (double)руда.getY() + 0.5 - who.getY();
        double вбок = Math.hypot((double)руда.getX() + 0.5 - who.getX(), (double)руда.getZ() + 0.5 - who.getZ());
        if (выше >= 3.0) {
            return "наверху";
        }
        if (выше <= -2.0) {
            return "внизу";
        }
        if (выше <= -0.5 && ПодЗемлёй.верхОткрыт(who.getWorld(), руда)) {
            return вбок <= 4.0 ? "под ногами" : "на полу";
        }
        return "на стене";
    }

    static boolean верхОткрыт(World мир, BlockPos руда) {
        BlockPos над = руда.up();
        return мир.getBlockState(над).getCollisionShape((BlockView)мир, над).isEmpty();
    }

    private static BlockPos ближняя(List<BlockPos> что, Vec3d к) {
        BlockPos лучшая = что.get(0);
        for (BlockPos р : что) {
            if (!(Vec3d.ofCenter((Vec3i)р).squaredDistanceTo(к) < Vec3d.ofCenter((Vec3i)лучшая).squaredDistanceTo(к))) continue;
            лучшая = р;
        }
        return лучшая;
    }

    public static enum Руда {
        УГОЛЬ("уголь", 1, "уголь", "обычный", "спокойно"),
        ЖЕЛЕЗО("железо", 3, "железо", "радость", "радость"),
        КРАСНАЯ("красная пыль", 4, "красная руда", "обычный", "спокойно"),
        ЛАЗУРИТ("лазурит", 4, "лазурит", "обычный", "спокойно"),
        ЗОЛОТО("золото", 5, "золото", "радость", "радость"),
        ИЗУМРУД("изумруд", 8, "изумруд", "удивление", "радость"),
        АЛМАЗ("алмаз", 9, "алмазы", "удивление", "радость"),
        МЕДЬ("медь", 2, "медь", "обычный", "спокойно"),
        ДРУГАЯ("другая руда", 3, "руда", "обычный", "спокойно");

        public final String метка;
        final int цена;
        public final String название;
        public final String взгляд;
        public final String голос;

        private Руда(String метка, int цена, String название, String взгляд, String голос) {
            this.метка = метка;
            this.цена = цена;
            this.название = название;
            this.взгляд = взгляд;
            this.голос = голос;
        }

        boolean всегда() {
            return this == АЛМАЗ || this == ИЗУМРУД;
        }
    }

    public record Показ(BlockPos где, Vec3d точка, Identifier вид, Set<String> нужно, Map<String, String> слова, long когда, String взгляд, String голос, Vec3d откуда) {
    }

    public record Встреча(Как как, Identifier вид, String метка, Entity моб, Set<String> есть, Set<String> нужно) {
        public Встреча(Как как, Identifier вид, String метка, Entity моб) {
            this(как, вид, метка, моб, Set.of(), Set.of());
        }
    }

    private record Выкопал(BlockPos где, long когда, ServerWorld world, UUID player) {
    }

    public static enum Как {
        ПЕРВАЯ,
        СТОЯ,
        ВСПОМИНАЕТ;

    }
}


