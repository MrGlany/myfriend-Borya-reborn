/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.Placed;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Добывает;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Получил;
import net.donila.friend.task.ПослеСна;
import net.donila.friend.task.Теснота;
import net.donila.friend.task.УчитсяКопать;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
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
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Кирка {
    public static final long ВМЕСТЕ_НАДО = 12000L;
    public static final long ВМЕСТЕ_САМ = 36000L;
    public static final double ВМЕСТЕ_БЛИЖЕ = 20.0;
    public static final int РУД_НАДО = 2;
    static final long ПОМНИТ_ПОКАЗ = 24000L;
    static final int ПОКАЗАННЫХ = 32;
    static final String ЖЕЛЕЗНАЯ = "к3";
    private final List<Показанная> показал = new ArrayList<Показанная>();
    boolean окноЖдёт;
    private final Map<Item, Integer> своя = new LinkedHashMap<Item, Integer>();
    BlockPos самОт;
    static final double ПОВОДОК = 16.0;
    static final int ЖИЛА_ТИКОВ = 600;
    static final double ОТ_ТЕБЯ = 24.0;
    static final long ТЫ_ВСКРЫЛ_ЖДЁТ = 100L;
    static final long БРОСИЛ_НЕ_ТРОГАЕТ = 3600L;
    static final long НЕ_ДОСТАТЬ = 1200L;
    static final int ЛАВА_ВОКРУГ = 2;
    static final int ЛАВА_ПОД = 4;
    long грустьДо = -1L;
    Жила жила;
    final Set<BlockPos> полВыбит = new LinkedHashSet<BlockPos>();
    final Set<BlockPos> местаУЛавы = new HashSet<BlockPos>();
    boolean трещалаСказал;
    private final Map<BlockPos, Long> неТрогать = new HashMap<BlockPos, Long>();
    final Set<BlockPos> мои = new HashSet<BlockPos>();
    final Set<Long> плохиеМеста = new HashSet<Long>();
    private int искалВ = -1073741824;
    private BlockPos нашёл;
    private BlockPos oreScanPosition;
    private ServerWorld oreScanWorld;
    private boolean oreScanAutonomous, oreExposure;
    public static boolean навыкНаСтенде;
    private static final boolean СТЕНД;
    boolean другойКиркой;
    private static final double[] ТОЧКИ_ГРАНИ;
    static final double БЛИЗКО = 2.5;
    static final double РУКА_СТРОЯ = 3.7;
    private String самЛог;
    private int самЛогВ = -1073741824;
    private final Map<BlockPos, int[]> запретОт = new HashMap<BlockPos, int[]>();
    private final Map<BlockPos, Integer> отложены = new HashMap<BlockPos, Integer>();
    long рудуТебеВ = -1L;
    UUID рудуТебеКому;
    static final long ПРОСИТ_ЧЕРЕЗ = 1200L;
    long сломаласьВ = -1L;
    boolean просилЗаСпуск;
    private boolean былаХозяйкина;
    static final int КРОВАТЬ_РЯДОМ = 8;
    static final long КРОВАТЬ_СВЕЖАЯ = 2400L;
    static final double ТЫ_ТУТ = 8.0;
    BlockPos кроватьПослеСна;
    boolean тыБылТут;
    long проснулсяВ = -1L;
    boolean несётКровать; // legacy flag only; an unidentifiable carried bed is left in the bag
    private UUID wakeOwner;
    private String wakeWorld = "";
    String wakeBedType = "";
    private UUID wakeHeadIdentity, wakeFootIdentity;
    public BlockPos поблагодарилЗа;
    private boolean сказалНетВторой;

    static PlayerEntity ты(ServerWorld мир, BoryaEntity who, double ближе) {
        return who.getWorld() == мир ? Threat.companionPlayer(who, ближе) : null;
    }

    static boolean вместе(ServerWorld мир, BoryaEntity who, PlayerEntity ты) {
        return who.getWorld() == мир && Threat.present(who, ты) && !ты.isSpectator()
                && (who.хозяин() == null || who.хозяин().equals(ты.getUuid()))
                && (double)who.distanceTo((Entity)ты) <= 40.0 && Where.вШахте(мир, who.getBlockPos()) && Where.вШахте(мир, ты.getBlockPos());
    }

    public static boolean умеет() {
        return MineProgress.взят("к1");
    }

    public static boolean пораУчиться() {
        // Раньше учёба требовала ещё и купленный узел «Шахта» в ветке Бори.
        // Из-за этого опыт копился, а кирка не открывалась — выглядело как
        // «шахта не качается». Теперь достаточно вместе покопать.
        if (Кирка.умеет()) {
            return false;
        }
        long вместе = MineProgress.вместеВШахте();
        return вместе >= 36000L || вместе >= 12000L && MineProgress.рудыУчёбы().size() >= 2;
    }

    public void tick(BoryaEntity who) {
        PlayerEntity ты;
        ServerWorld мир;
        block11: {
            block10: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block10;
                мир = (ServerWorld)world;
                if (who.age % 20 == 0) break block11;
            }
            return;
        }
        if (!Кирка.умеет() && Кирка.вместе(мир, who, ты = Кирка.ты(мир, who, 20.0))) {
            boolean было = Кирка.пораУчиться();
            long стало = MineProgress.плюсВместе(20L);
            if (стало % 1200L < 20L) {
                McFriend.LOGGER.info("Боря: учёба кирке — вместе в шахте {} мин, руд {} {}", new Object[]{стало / 1200L, MineProgress.рудыУчёбы().size(), MineProgress.рудыУчёбы()});
            }
            if (!было && Кирка.пораУчиться()) {
                McFriend.LOGGER.info("Боря: учёба кирке — пора: вместе {} мин, руды {}", (стало / 1200L), MineProgress.рудыУчёбы());
            }
        }
        this.показал.removeIf(п -> мир.getTime() < п.когда() || мир.getTime() - п.когда() > 24000L);
        if (!this.мои.isEmpty() && !who.шахта().заперта()) {
            this.мои.clear();
        }
        this.проситьКирку(мир, who);
        this.нетВторой(мир, who);
        if (this.окноЖдёт && ПодЗемлёй.свободен(who) && !who.bubble().говорит() && (ты = Кирка.ты(мир, who, 64.0)) != null) {
            this.окноЖдёт = false;
            УчитсяКопать.послатьОкно(ты);
        }
    }

    public void показал(BoryaEntity who, BlockPos где, ПодЗемлёй.Руда какая) {
        if (где == null || какая == null || Кирка.умеет()) {
            return;
        }
        this.показал.add(new Показанная(где.toImmutable(), какая, who.getWorld().getTime()));
        while (this.показал.size() > 32) {
            this.показал.remove(0);
        }
    }

    public static void подключить() {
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
            boolean руда = Кирка.рудаЛюбая(что);
            for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, ты.getBoundingBox().expand(40.0))) {
                if (!руда) continue;
                боря.кирка().тыДобыл(сервер, боря, ты, где, что);
            }
        });
    }

    static boolean рудаЛюбая(BlockState s) {
        return ПодЗемлёй.руда(s) != null;
    }

    void тыДобыл(ServerWorld мир, BoryaEntity who, PlayerEntity ты, BlockPos где, BlockState что) {
        if (!Кирка.вместе(мир, who, ты)) {
            return;
        }
        net.donila.friend.skills.WorldSkills.под(who.хозяин());
        try {
            this.learnFromOre(who, где, что);
        } finally {
            net.donila.friend.skills.WorldSkills.назад();
        }
    }

    private void learnFromOre(BoryaEntity who, BlockPos где, BlockState что) {
        ПодЗемлёй.Руда какая;
        if (!MineProgress.взят(ЖЕЛЕЗНАЯ)) {
            int уровень = MineProgress.добавитьОпыт(who, 1);
            McFriend.LOGGER.info("Боря: шахта — ты добыл руду при мне, +1 опыта ({} из {}{})", new Object[]{MineProgress.опыт(), MineProgress.нужноОпыта(), уровень > 0 ? ", уровень " + уровень : ""});
        }
        if ((какая = ПодЗемлёй.руда(что)) == null || Кирка.умеет()) {
            return;
        }
        for (Показанная п : this.показал) {
            if (п.какая() != какая || !Кирка.близко(п.где(), где)) continue;
            if (MineProgress.плюсРуда(какая.метка)) {
                McFriend.LOGGER.info("Боря: учёба кирке — ты добыл руду, что я показал: {} (всего {} {})", new Object[]{какая.метка, MineProgress.рудыУчёбы().size(), MineProgress.рудыУчёбы()});
            }
            return;
        }
    }

    private static boolean близко(BlockPos показанный, BlockPos где) {
        return показанный.getSquaredDistance((Vec3i)где) <= 64.0;
    }

    public void добыл(Item что, int сколько) {
        if (сколько > 0) {
            this.своя.merge(что, сколько, Кирка::saturatedAdd);
        }
    }

    private static int saturatedAdd(int a, int b) { return (int)Math.min(Integer.MAX_VALUE, (long)a + b); }

    public int своя(BoryaEntity who, Item что) {
        Integer n = this.своя.get(что);
        return n == null ? 0 : Math.min(n, Кирка.сколькоУНего(who, что));
    }

    public Map<Item, Integer> своя(BoryaEntity who) {
        LinkedHashMap<Item, Integer> есть = new LinkedHashMap<Item, Integer>();
        for (Item что : this.своя.keySet()) {
            int n = this.своя(who, что);
            if (n <= 0) continue;
            есть.put(что, n);
        }
        return есть;
    }

    public void отдал(Item что, int сколько) {
        if (сколько <= 0) return;
        Integer n = this.своя.get(что);
        if (n == null) {
            return;
        }
        if (n - сколько <= 0) {
            this.своя.remove(что);
        } else {
            this.своя.put(что, n - сколько);
        }
    }

    static int сколькоУНего(BoryaEntity who, Item что) {
        int n = 0;
        if (who.getMainHandStack().isOf(что)) {
            n += who.getMainHandStack().getCount();
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!who.bag().getStack(i).isOf(что)) continue;
            n += who.bag().getStack(i).getCount();
        }
        return n;
    }

    boolean сам() {
        return this.самОт != null;
    }

    boolean мояЖила(BlockPos где) {
        return this.мои.stream().anyMatch(м -> м.getSquaredDistance((Vec3i)где) <= 9.0);
    }

    public static int ступеньКирки() {
        if (!Кирка.какВИгре()) {
            return 5;
        }
        if (MineProgress.взят("к5")) {
            return 5;
        }
        if (MineProgress.взят("к4")) {
            return 4;
        }
        if (MineProgress.взят(ЖЕЛЕЗНАЯ)) {
            return 3;
        }
        if (MineProgress.взят("к2")) {
            return 2;
        }
        return Кирка.умеет() ? 1 : 0;
    }

    public static boolean какВИгре() {
        return !СТЕНД || навыкНаСтенде;
    }

    public static boolean хозяйкинаВДеле(BoryaEntity who) {
        return Кирка.какВИгре() && Кирка.умеет() && Кирка.естьХозяйкина(who) && !who.кирка().другойКиркой;
    }

    static boolean хозяйкинаНеБерёт(BoryaEntity who, BlockState s) {
        return Кирка.какВИгре() && Кирка.умеет() && Кирка.естьХозяйкина(who) && !КиркаХозяйки.новая().isSuitableFor(s);
    }

    static ItemStack эталон() {
        if (MineProgress.взят("к5")) {
            return new ItemStack((ItemConvertible)Items.NETHERITE_PICKAXE);
        }
        if (MineProgress.взят("к4")) {
            return new ItemStack((ItemConvertible)Items.DIAMOND_PICKAXE);
        }
        if (MineProgress.взят(ЖЕЛЕЗНАЯ)) {
            return new ItemStack((ItemConvertible)Items.IRON_PICKAXE);
        }
        if (MineProgress.взят("к2")) {
            return new ItemStack((ItemConvertible)Items.STONE_PICKAXE);
        }
        return Кирка.умеет() ? new ItemStack((ItemConvertible)Items.WOODEN_PICKAXE) : ItemStack.EMPTY;
    }

    static boolean поНавыку(BlockState s) {
        ItemStack э = Кирка.эталон();
        return !э.isEmpty() && ПодЗемлёй.руда(s) != null && э.isSuitableFor(s);
    }

    static boolean естьЧем(BoryaEntity who, BlockState s) {
        if (Кирка.годна(who.getMainHandStack(), s)) {
            return true;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!Кирка.годна(who.bag().getStack(i), s)) continue;
            return true;
        }
        return false;
    }

    private static boolean годна(ItemStack к, BlockState s) {
        return к.getItem() instanceof PickaxeItem && !КиркаХозяйки.спрятана(к) && МешокБори.поСилам(к) && к.isSuitableFor(s);
    }

    static String какаяНужна(BlockState s) {
        if (new ItemStack((ItemConvertible)Items.WOODEN_PICKAXE).isSuitableFor(s)) {
            return "деревянная кирка";
        }
        if (new ItemStack((ItemConvertible)Items.STONE_PICKAXE).isSuitableFor(s)) {
            return "каменная кирка";
        }
        return new ItemStack((ItemConvertible)Items.IRON_PICKAXE).isSuitableFor(s) ? "железная кирка" : "алмазная кирка";
    }

    static String какойУмеет() {
        if (MineProgress.взят("к5")) {
            return "незеритовая кирка";
        }
        if (MineProgress.взят("к4")) {
            return "алмазная кирка";
        }
        if (MineProgress.взят(ЖЕЛЕЗНАЯ)) {
            return "железная кирка";
        }
        return MineProgress.взят("к2") ? "каменная кирка" : "деревянная кирка";
    }

    static boolean былаБы(BoryaEntity who, BlockState s) {
        return Кирка.умеет() && Кирка.поНавыку(s) && !Кирка.естьЧем(who, s);
    }

    static Решение вместоПоказа(ServerWorld мир, BoryaEntity who, PlayerEntity ты, BlockPos б) {
        BlockState s = мир.getBlockState(б);
        if (!Кирка.поНавыку(s) || !Кирка.естьЧем(who, s) || Tiredness.устал(who) || ты == null || Vec3d.ofCenter((Vec3i)б).distanceTo(ты.getPos()) > 40.0) {
            return null;
        }
        return Кирка.решитьЖилу(мир, who, б);
    }

    static Решение решитьЖилу(ServerWorld мир, BoryaEntity who, BlockPos б) {
        ПодЗемлёй.Руда какая = ПодЗемлёй.руда(мир.getBlockState(б));
        if (какая == null) {
            return Решение.МОЛЧА;
        }
        Boolean лава = Кирка.лаваУ(мир, who, б);
        if (лава != null) return лава ? Решение.ЛАВА_У : Решение.ЛАВА_ЗА;
        if (Кирка.водаУ(мир, б)) return Решение.МОЛЧА;
        return Решение.ДОБУДЕТ;
    }

    static Boolean лаваУ(ServerWorld мир, BoryaEntity who, BlockPos руда) {
        Boolean видна = null;
        Vec3d глаза = who.getEyePos();
        int лучей = 0;
        for (BlockPos к : Кирка.опасныеКлетки(мир, руда)) {
            if (!Кирка.лава(мир, к)) continue;
            if (видна == null) {
                видна = false;
            }
            if (видна.booleanValue() || лучей++ >= 24) continue;
            double верх = мир.getFluidState(к).getHeight((BlockView)мир, к);
            видна = Кирка.виднаТочка(мир, who, глаза, new Vec3d((double)к.getX() + 0.5, (double)к.getY() + Math.max(0.05, верх - 0.05), (double)к.getZ() + 0.5)) || Кирка.виднаТочка(мир, who, глаза, Vec3d.ofCenter((Vec3i)к));
        }
        return видна;
    }

    static List<BlockPos> опасныеКлетки(ServerWorld мир, BlockPos руда) {
        ArrayList<BlockPos> клетки = new ArrayList<BlockPos>();
        for (Direction d : Direction.values()) {
            клетки.add(руда.offset(d));
        }
        клетки.add(руда.down(2));
        return клетки;
    }

    static boolean лава(ServerWorld мир, BlockPos к) {
        return мир.getFluidState(к).isIn(FluidTags.LAVA);
    }

    static boolean лаваПод(ServerWorld мир, BlockPos руда) {
        return Кирка.лава(мир, руда.down()) || Кирка.лава(мир, руда.down(2));
    }

    static boolean жилаНадЛавой(ServerWorld мир, BlockPos б) {
        ПодЗемлёй.Руда какая = ПодЗемлёй.руда(мир.getBlockState(б));
        if (какая == null) {
            return false;
        }
        for (BlockPos к : ПодЗемлёй.жила((World)мир, б, какая)) {
            if (!Кирка.лаваПод(мир, к)) continue;
            return true;
        }
        return false;
    }

    private static boolean виднаТочка(ServerWorld мир, BoryaEntity who, Vec3d глаза, Vec3d точка) {
        BlockHitResult луч = мир.raycast(new RaycastContext(глаза, точка, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, (Entity)who));
        return луч.getType() != HitResult.Type.MISS && мир.getFluidState(луч.getBlockPos()).isIn(FluidTags.LAVA);
    }

    static boolean водаУ(ServerWorld мир, BlockPos руда) {
        for (Direction d : Direction.values()) {
            if (!мир.getFluidState(руда.offset(d)).isIn(FluidTags.WATER)) continue;
            return true;
        }
        return false;
    }

    static boolean сыплетсяСверху(ServerWorld мир, BlockPos руда) {
        return мир.getBlockState(руда.up()).getBlock() instanceof FallingBlock;
    }

    static boolean рудаЛи(ServerWorld мир, BlockPos б, ПодЗемлёй.Руда какая) {
        return какая != null && BehaviorMining.canChange(мир, б) && ПодЗемлёй.руда(мир.getBlockState(б)) == какая;
    }

    static boolean matchesVein(ServerWorld мир, BlockPos б, Жила жила) {
        return жила != null && рудаЛи(мир, б, жила.какая)
                && ПодЗемлёй.sameOre(жила.образец, мир.getBlockState(б));
    }

    /** Partial collision is meaningful for slabs/stairs, not the narrow
     * boundary of storage or protected work blocks. */
    private static boolean проходДляЛуча(World world, BlockPos pos) {
        BlockState state=world.getBlockState(pos);
        return !state.hasBlockEntity()
                && !state.isIn(net.donila.friend.net.WorldAccess.PROTECTED_WORK_BLOCKS)
                && !Block.isShapeFullCube(state.getCollisionShape(world,pos));
    }

    static boolean открыт(ServerWorld мир, BlockPos б) {
        for (Direction d : Direction.values()) {
            BlockPos перед = б.offset(d);
            if (!BehaviorMining.canChange(мир, перед) || !проходДляЛуча(мир,перед)
                    || !мир.getFluidState(перед).isEmpty()) continue;
            return true;
        }
        return false;
    }

    static boolean можноПодСобой(ServerWorld мир, BlockPos руда) {
        BlockPos под = руда.down();
        return BehaviorMining.canChange(мир, под) && Block.isShapeFullCube((VoxelShape)мир.getBlockState(под).getCollisionShape((BlockView)мир, под)) && мир.getFluidState(под).isEmpty() && !Кирка.лаваПод(мир, руда);
    }

    static boolean подИгроком(ServerWorld мир, BlockPos б) {
        return мир.getPlayers().stream().anyMatch(p -> p.isAlive() && !p.isSpectator() && подТобой(p, б));
    }

    static boolean подТобой(PlayerEntity ты, BlockPos б) {
        if (ты == null) {
            return false;
        }
        Box тело = ты.getBoundingBox();
        Box под = new Box(тело.minX, тело.minY - 0.6, тело.minZ, тело.maxX, тело.minY, тело.maxZ);
        return под.intersects(new Box(б));
    }

    static boolean дотянется(ServerWorld мир, BoryaEntity who, Vec3d глаза, BlockPos б) {
        return Кирка.дотянется(мир, who, глаза, б, 4.5);
    }

    static boolean дотянется(ServerWorld мир, BoryaEntity who, Vec3d глаза, BlockPos б, double рука) {
        return видимаяГрань(мир,who,глаза,б,рука,false);
    }

    /** One physical face-ray test for both perception and striking. Partial
     * obstacles (slabs, stairs, fences) are handled by the actual ray. */
    static boolean видимаяГрань(World мир, BoryaEntity who, Vec3d глаза, BlockPos б, double reach) {
        return видимаяГрань(мир,who,глаза,б,reach,true);
    }

    private static boolean видимаяГрань(World мир, BoryaEntity who, Vec3d глаза, BlockPos б, double reach, boolean checkLava) {
        if (!мир.isChunkLoaded(б.getX() >> 4, б.getZ() >> 4)
                || new Box(б).squaredMagnitude(глаза) > reach * reach) return false;
        var shapeType=мир.getBlockState(б).getCollisionShape(мир,б).isEmpty()
                ? RaycastContext.ShapeType.OUTLINE : RaycastContext.ShapeType.COLLIDER;
        for (Direction d : Direction.values()) {
            BlockPos перед = б.offset(d);
            if (!мир.isChunkLoaded(перед.getX() >> 4, перед.getZ() >> 4)
                    || !проходДляЛуча(мир,перед)) continue;
            Vec3d normal = new Vec3d(d.getOffsetX(),d.getOffsetY(),d.getOffsetZ());
            Vec3d face = Vec3d.ofCenter(б).add(normal.multiply(.45));
            if (глаза.subtract(face).dotProduct(normal)<=0) continue;
            Vec3d u = d.getAxis() == Direction.Axis.X ? new Vec3d(0,0,1) : new Vec3d(1,0,0);
            Vec3d v = d.getAxis() == Direction.Axis.Y ? new Vec3d(0,0,1) : new Vec3d(0,1,0);
            for (double x : ТОЧКИ_ГРАНИ) for (double y : ТОЧКИ_ГРАНИ) {
                Vec3d point=face.add(u.multiply(x)).add(v.multiply(y));
                if (глаза.squaredDistanceTo(point)>reach*reach) continue;
                var hit=мир.raycast(new RaycastContext(глаза,point,shapeType,
                        RaycastContext.FluidHandling.NONE,who));
                if (hit.getType()!=HitResult.Type.MISS && hit.getBlockPos().equals(б)
                        && (!checkLava || !ПодЗемлёй.лаваНаЛуче(мир,глаза,point))) return true;
            }
        }
        return false;
    }

    static BlockPos гдеСтоит(ServerWorld мир, BoryaEntity who) {
        BlockPos я = who.getBlockPos();
        if (!who.isOnGround() || Terrain.standable((BlockView)мир, я, who.getHeight())) {
            return я;
        }
        Box коробка = who.getBoundingBox();
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (int x = MathHelper.floor((double)(коробка.minX + 0.001)); x <= MathHelper.floor((double)(коробка.maxX - 0.001)); ++x) {
            for (int z = MathHelper.floor((double)(коробка.minZ + 0.001)); z <= MathHelper.floor((double)(коробка.maxZ - 0.001)); ++z) {
                double даль;
                BlockPos клетка = new BlockPos(x, я.getY(), z);
                if (!Terrain.standable((BlockView)мир, клетка, who.getHeight()) || !((даль = who.squaredDistanceTo((double)x + 0.5, who.getY(), (double)z + 0.5)) < ближе)) continue;
                ближе = даль;
                лучшая = клетка;
            }
        }
        return лучшая != null ? лучшая : я;
    }

    static Vec3d глазаВ(BoryaEntity who, BlockPos ноги) {
        return Vec3d.ofBottomCenter((Vec3i)ноги).add(0.0, (double)who.getStandingEyeHeight(), 0.0);
    }

    static BlockPos гдеВстать(ServerWorld мир, BoryaEntity who, BlockPos б) {
        boolean[] уЛавы;
        Heat жар = Heat.of((BlockView)мир);
        BlockPos близко = Кирка.гдеВстать(мир, who, б, 2.5, жар, уЛавы = new boolean[1]);
        if (близко != null || уЛавы[0]) {
            return близко;
        }
        return Кирка.гдеВстать(мир, who, б, 4.2, жар, уЛавы);
    }

    static boolean местоУЛавы(ServerWorld мир, BoryaEntity who, BlockPos б) {
        boolean[] уЛавы;
        Heat жар = Heat.of((BlockView)мир);
        if (Кирка.гдеВстать(мир, who, б, 2.5, жар, уЛавы = new boolean[1]) != null) {
            return false;
        }
        if (уЛавы[0]) {
            return true;
        }
        if (Кирка.гдеВстать(мир, who, б, 4.2, жар, уЛавы) != null) {
            return false;
        }
        if (уЛавы[0]) {
            return true;
        }
        boolean[] точкаУЛавы = new boolean[1];
        return Кирка.гдеСтроить(мир, who, б, who.кирка().плохиеМеста, жар, точкаУЛавы) == null && точкаУЛавы[0];
    }

    void уЛавы(ServerWorld мир, BlockPos б) {
        if (this.местаУЛавы.size() > 256) {
            this.местаУЛавы.clear();
        }
        this.местаУЛавы.add(б.toImmutable());
        this.недостать(мир, б);
    }

    static boolean близко(BoryaEntity who, BlockPos место, BlockPos б) {
        return new Box(б).squaredMagnitude(Кирка.глазаВ(who, место)) <= 6.250001;
    }

    private static BlockPos гдеВстать(ServerWorld мир, BoryaEntity who, BlockPos б, double дальше, Heat жар, boolean[] уЛавы) {
        boolean сыплется = Кирка.сыплетсяСверху(мир, б);
        Set<Long> плохие = who.кирка().плохиеМеста;
        BlockPos лучшая = null;
        double лучше = Double.MAX_VALUE;
        double рука = дальше * дальше;
        for (BlockPos к : BlockPos.iterate((BlockPos)б.add(-4, -6, -4), (BlockPos)б.add(4, 1, 4))) {
            boolean горячо;
            if (к.equals(б) || к.down().equals(б) || плохие.contains(к.asLong()) || Кирка.лава(мир, к.down()) || Кирка.лава(мир, к.down(2)) || сыплется && к.getX() == б.getX() && к.getZ() == б.getZ() && к.getY() < б.getY()) continue;
            Vec3d глаза = Кирка.глазаВ(who, к);
            if (new Box(б).squaredMagnitude(глаза) > рука) continue;
            double оценка = к.getSquaredDistance((Vec3i)who.getBlockPos()) + 0.5 * Vec3d.ofCenter((Vec3i)б).squaredDistanceTo(глаза);
            boolean bl = горячо = жар.body(к) < 3;
            if (!горячо ? оценка >= лучше : уЛавы[0]) continue;
            if (!Terrain.standable((BlockView)мир, к, who.getHeight()) || !Кирка.дотянется(мир, who, глаза, б)) continue;
            if (горячо) {
                уЛавы[0] = true;
                continue;
            }
            лучшая = к.toImmutable();
            лучше = оценка;
        }
        return лучшая;
    }

    static BlockPos гдеСтроить(ServerWorld мир, BoryaEntity who, BlockPos б) {
        return Кирка.гдеСтроить(мир, who, б, who.кирка().плохиеМеста);
    }

    private static BlockPos гдеСтроить(ServerWorld мир, BoryaEntity who, BlockPos б, Set<Long> плохие) {
        return Кирка.гдеСтроить(мир, who, б, плохие, Heat.of((BlockView)мир), new boolean[1]);
    }

    private static BlockPos гдеСтроить(ServerWorld мир, BoryaEntity who, BlockPos б, Set<Long> плохие, Heat жар, boolean[] уЛавы) {
        if (!who.естьЧемСтроить()) {
            return null;
        }
        boolean сыплется = Кирка.сыплетсяСверху(мир, б);
        int рост = MathHelper.ceil((float)who.getHeight());
        double рука = 13.690000000000001;
        ArrayList<BlockPos> годные = new ArrayList<BlockPos>();
        ArrayList<BlockPos> горячие = new ArrayList<BlockPos>();
        for (BlockPos к2 : BlockPos.iterate((BlockPos)б.add(-4, -6, -4), (BlockPos)б.add(4, 2, 4))) {
            if (к2.equals(б) || к2.down().equals(б) || плохие.contains(к2.asLong()) || к2.getX() == б.getX() && к2.getZ() == б.getZ() && к2.getY() > б.getY() || сыплется && к2.getX() == б.getX() && к2.getZ() == б.getZ() && к2.getY() < б.getY()) continue;
            if (new Box(б).squaredMagnitude(Кирка.глазаВ(who, к2)) > рука || Кирка.лава(мир, к2.down()) || Кирка.лава(мир, к2.down(2))) continue;
            boolean пусто = true;
            for (int y = 0; y < рост && пусто; ++y) {
                BlockPos клетка = к2.up(y);
                пусто = мир.getBlockState(клетка).getCollisionShape((BlockView)мир, клетка).isEmpty() && мир.getFluidState(клетка).isEmpty();
            }
            if (!пусто || Terrain.standable((BlockView)мир, к2, who.getHeight())) continue;
            (жар.body(к2) < 3 ? горячие : годные).add(к2.toImmutable());
        }
        BlockPos я = who.getBlockPos();
        годные.sort(Comparator.comparingDouble(к -> к.getSquaredDistance((Vec3i)я) + 0.5 * Vec3d.ofCenter((Vec3i)б).squaredDistanceTo(Кирка.глазаВ(who, к))));
        for (BlockPos к3 : годные) {
            if (!Кирка.дотянется(мир, who, Кирка.глазаВ(who, к3), б, 3.7)) continue;
            return к3;
        }
        for (BlockPos к4 : горячие) {
            if (!Кирка.дотянется(мир, who, Кирка.глазаВ(who, к4), б, 3.7)) continue;
            уЛавы[0] = true;
            break;
        }
        return null;
    }

    /** A newly cut face must be inspected before the next stair/corridor block. */
    void exposedOreFace() { oreExposure = true; }

    boolean orderAllows(BoryaEntity who, BlockState state) {
        var order = who.заказДобычи();
        var trip = who.свояШахта().поход();
        return !order.активен() || !order.matchesTrip(trip) || order.requested(trip,state.getBlock());
    }

    BlockPos найти(ServerWorld мир, BoryaEntity who) {
        BlockPos here = who.getBlockPos();
        if (!this.сам() && (who.вПутиДомой() || !Теснота.подЗемлёй(мир, here))) {
            clearOreScan();
            return null;
        }
        boolean sameContext = oreScanWorld == мир && oreScanAutonomous == this.сам();
        boolean cached = sameContext && who.age >= this.искалВ && who.age - this.искалВ < 20;
        if (cached && this.нашёл != null && (!доступен(мир,who,this.нашёл)
                || !Кирка.поНавыку(мир.getBlockState(this.нашёл))
                || !Кирка.естьЧем(who,мир.getBlockState(this.нашёл))
                || this.сам() && (!orderAllows(who, мир.getBlockState(this.нашёл))
                    || this.нашёл.getSquaredDistance(this.самОт) > 256.0)
                || !Кирка.открыт(мир,this.нашёл)
                || Кирка.решитьЖилу(мир,who,this.нашёл)!=Решение.ДОБУДЕТ)) this.нашёл = null;
        if (cached) {
            if (this.сам() && (oreExposure || oreScanPosition == null || !here.equals(oreScanPosition))) {
                oreExposure = false;
                oreScanPosition = here.toImmutable();
                // A small local scan is independent of the expensive 16-block scan cooldown.
                BlockPos nearby = this.искать(мир, who, 4, false);
                if (nearby != null) this.нашёл = nearby;
            }
            return this.нашёл;
        }
        oreScanWorld = мир;
        oreScanAutonomous = this.сам();
        oreScanPosition = here.toImmutable();
        oreExposure = false;
        this.искалВ = who.age;
        this.нашёл = this.искать(мир, who, 16, true);
        return this.нашёл;
    }

    private BlockPos искать(ServerWorld мир, BoryaEntity who, int r, boolean full) {
        String итог;
        boolean сам = this.сам();
        if (!Кирка.умеет() || Tiredness.устал(who) || !сам && !Теснота.подЗемлёй((World)мир, who.getBlockPos()) || who.getHealth() <= who.getMaxHealth() / 2.0f) {
            return null;
        }
        PlayerEntity ты = Кирка.ты(мир, who, 40.0);
        if (ты == null && !сам) {
            return null;
        }
        long сейчас = мир.getTime();
        this.неТрогать.values().removeIf(до -> до <= сейчас);
        this.снятьЗапретыПоМесту();
        Vec3d глаза = who.getEyePos();
        double leashSq = FollowMovement.oreTargetLimitSq(who);
        PlayerEntity escortOwner = Double.isInfinite(leashSq) ? null : FollowMovement.target(who);
        BlockPos центр = BlockPos.ofFloored((Position)глаза);
        ArrayList<BlockPos> годные = new ArrayList<BlockPos>();
        BlockPos.Mutable к = new BlockPos.Mutable();
        for (int dx = -r; dx <= r; ++dx) {
            for (int dy = -r; dy <= r; ++dy) {
                for (int dz = -r; dz <= r; ++dz) {
                    if (dx * dx + dy * dy + dz * dz > r * r) continue;
                    к.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                    if (!BehaviorMining.canChange(мир, к)) continue;
                    BlockState s = мир.getBlockState((BlockPos)к);
                    if (!Кирка.поНавыку(s) || сам && !orderAllows(who,s) || this.неТрогать.containsKey(к) || (сам ? к.getSquaredDistance((Vec3i)this.самОт) > 256.0 : Vec3d.ofCenter((Vec3i)к).distanceTo(ты.getPos()) > 40.0)
                            || !FollowMovement.oreTargetAllowed(escortOwner, к, leashSq)) continue;
                    годные.add(к.toImmutable());
                }
            }
        }
        // In one's own mine, rare finds are worth a short detour rather than
        // letting a nearby coal seam or continuous staircase hide diamonds.
        Comparator<BlockPos> distance = Comparator.comparingDouble(б -> oreScore(глаза, who.getY(), б, мир.getBlockState(б)));
        if (сам) годные.sort(Comparator.<BlockPos>comparingInt(б -> rareOre(мир.getBlockState(б)) ? 0 : 1).thenComparing(distance));
        else годные.sort(distance);
        int неВижу = 0;
        int неБерёт = 0;
        int лаваВода = 0;
        int занято = 0;
        for (BlockPos б2 : годные) {
            BlockState s = мир.getBlockState(б2);
            if (!Кирка.естьЧем(who, s)) {
                ++неБерёт;
                continue;
            }
            if (!ПодЗемлёй.видит((World)мир, who, б2)) {
                ++неВижу;
                continue;
            }
            if (!доступен(мир,who,б2) || !Кирка.открыт(мир,б2)) { ++занято; continue; }
            Решение р = Кирка.решитьЖилу(мир, who, б2);
            if (р != Решение.ДОБУДЕТ) {
                ++лаваВода;
                if (сам || р != Решение.ЛАВА_У && р != Решение.ЛАВА_ЗА || !who.подЗемлёй().лаваПоказ(мир, who, б2, р)) continue;
                return null;
            }
            return б2;
        }
        if (full && сам && !годные.isEmpty() && !(итог = годные.size() + " бл, не вижу " + неВижу + ", у лавы или воды " + лаваВода + ", кирка не берёт " + неБерёт + ", занято/защищено " + занято).equals(this.самЛог) && who.age - this.самЛогВ >= 200) {
            this.самЛог = итог;
            this.самЛогВ = who.age;
            McFriend.LOGGER.info("Боря: добыча — руда не дальше {} бл от моего хода: {}; не беру; я в {}, смотрю от {}", new Object[]{16, итог, who.getBlockPos().toShortString(), this.самОт.toShortString()});
        }
        return null;
    }

    /** Lower cost favours near, low-access-cost ore and useful iron over copper.
     * The eye-height penalty avoids climbing a ceiling for marginally nearer copper. */
    static double oreScore(Vec3d eyes, double feetY, BlockPos pos, BlockState state) {
        double vertical = Math.max(0, pos.getY() - feetY - 1.0);
        var kind = ПодЗемлёй.руда(state);
        double material = kind == ПодЗемлёй.Руда.МЕДЬ ? 12.0
                : kind == ПодЗемлёй.Руда.ЖЕЛЕЗО ? -4.0 : 0.0;
        return new Box(pos).squaredMagnitude(eyes) + vertical * vertical * 4 + material;
    }

    private static boolean rareOre(BlockState state) {
        var kind = ПодЗемлёй.руда(state);
        return kind == ПодЗемлёй.Руда.АЛМАЗ || kind == ПодЗемлёй.Руда.ИЗУМРУД;
    }

    boolean начать(ServerWorld мир, BoryaEntity who, BlockPos начало) {
        BlockState s = мир.getBlockState(начало);
        ПодЗемлёй.Руда какая = ПодЗемлёй.руда(s);
        if (какая == null) {
            return false;
        }
        this.жила = new Жила(ПодЗемлёй.жила((World)мир, начало, какая), какая, s);
        this.жила.вход = начало.toImmutable();
        this.мои.addAll(this.жила.блоки);
        this.плохиеМеста.clear();
        this.отложены.clear();
        this.нашёл = null;
        this.искалВ = -1073741824;
        McFriend.LOGGER.info("Боря: добыча — беру жилу: {} в {}, блоков {}, ты в {} бл", new Object[]{какая.метка, начало.toShortString(), this.жила.блоки.size(), String.format(Locale.ROOT, "%.0f", Math.sqrt(начало.getSquaredDistance((Position)who.getPos())))});
        return true;
    }

    private boolean заблокирован(ServerWorld world, BlockPos pos) {
        Long until=this.неТрогать.get(pos);
        if(until==null)return false;
        if(until<=world.getTime()){this.неТрогать.remove(pos);return false;}
        return true;
    }

    private boolean доступен(ServerWorld world, BoryaEntity who, BlockPos pos) {
        return BehaviorMining.canChange(world,pos) && !заблокирован(world,pos)
                && FollowMovement.oreTargetAllowed(who,pos)
                && !Кирка.подИгроком(world,pos) && !who.подЗемлёй().тыЛомалЖилу(pos)
                && !Placed.of(world).есть(pos)
                && net.donila.friend.net.WorldAccess.autonomous(who,world,pos,
                    net.donila.friend.net.WorldAccess.Action.BREAK);
    }

    /** Recheck changing rights, players and fluids before a strike or approach. */
    boolean рабочаяЦель(ServerWorld world, BoryaEntity who, BlockPos pos) {
        return Кирка.matchesVein(world,pos,this.жила) && доступен(world,who,pos)
                && Кирка.решитьЖилу(world,who,pos)==Решение.ДОБУДЕТ;
    }

    BlockPos следующий(ServerWorld мир, BoryaEntity who, BlockPos прошлая) {
        if (this.жила == null) return null;
        Vec3d глаза = who.getEyePos();
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        int unavailable=0, fluids=0, deferred=0, covered=0;
        this.жила.причинаПаузы=null;
        for (BlockPos б : this.жила.блоки) {
            if (!Кирка.matchesVein(мир,б,this.жила)) continue;
            if (!доступен(мир,who,б)) {++unavailable;continue;}
            if (Кирка.решитьЖилу(мир,who,б)!=Решение.ДОБУДЕТ) {++fluids;continue;}
            if (this.отложен(б)) {++deferred;continue;}
            boolean открыт = Кирка.открыт(мир, б);
            if (!открыт && (this.жила.добыто == 0 || Кирка.заслон(мир, who, б) == null)) {++covered;continue;}
            // Do not discard the actual observed entrance to an unworked vein
            // in favour of a nearer block exposed only on the far side.
            if (this.жила.добыто==0 && б.equals(this.жила.вход)
                    && Кирка.видимаяГрань(мир,who,глаза,б,16.0)) return б;
            double д = oreScore(глаза, who.getY(), б, мир.getBlockState(б))
                    + (открыт ? 0 : 100)
                    + (Кирка.дотянется(мир,who,глаза,б) ? 0 : 16)
                    + (открыт && !Кирка.видимаяГрань(мир,who,глаза,б,16.0) ? 32 : 0);
            if (д >= ближе) continue;
            лучшая = б;
            ближе = д;
        }
        if (лучшая==null) this.жила.причинаПаузы="занято/защищено/вне зоны="+unavailable
                +", жидкость="+fluids+", не найден подход="+deferred+", закрыто="+covered;
        return лучшая;
    }

    int осталось(ServerWorld мир) {
        if (this.жила == null) {
            return 0;
        }
        int n = 0;
        for (BlockPos б : this.жила.блоки) {
            if (!Кирка.matchesVein(мир, б, this.жила)) continue;
            ++n;
        }
        return n;
    }

    boolean докопать(ServerWorld мир, BoryaEntity who) {
        return this.жила != null && (this.сам() || !who.вПутиДомой()
                && Теснота.подЗемлёй(мир, who.getBlockPos())
                && Кирка.ты(мир, who, 40.0) != null)
                && who.getHealth() > who.getMaxHealth() / 2.0f && !Tiredness.устал(who)
                && Кирка.естьЧем(who, this.жила.образец) && this.осталось(мир) > 0 && this.жила.безТебя <= 600;
    }

    private void clearOreScan() {
        this.нашёл = null;
        this.искалВ = -1073741824;
        this.oreScanPosition = null;
        this.oreScanWorld = null;
        this.oreExposure = false;
    }

    /** Explicit return ends this vein, not the ownership of previously mined loot
     * or the separate mining-order system. */
    public void cancelForHome(ServerWorld world) {
        this.бросить(world, "игрок попросил идти домой");
        clearOreScan();
    }

    void бросить(ServerWorld мир, String почему) {
        if (this.жила == null) {
            return;
        }
        long до = мир.getTime() + (this.сам() ? 24000L : 3600L);
        for (BlockPos б : this.жила.блоки) {
            this.неТрогать.put(б, до);
        }
        McFriend.LOGGER.info("Боря: добыча — бросаю жилу ({}): {}, добыл {}, копал {} с", new Object[]{почему, this.жила.какая.метка, this.жила.добыто, this.жила.тиков / 20});
        this.отложены.clear();
        this.жила = null;
    }

    /** Finishes only the current attempt. Any untouched blocks can be
     * rediscovered after a short cooldown rather than being lost for minutes. */
    void паузаЖилы(ServerWorld мир, String причина) {
        if (this.жила==null) return;
        int остаток=осталось(мир);
        if (остаток==0) {
            McFriend.LOGGER.info("Боря: добыча — жила кончилась, добыл блоков {}",this.жила.добыто);
        } else {
            long until=мир.getTime()+60L;
            for (BlockPos б : this.жила.блоки) {
                if (Кирка.matchesVein(мир,б,this.жила))
                    this.неТрогать.merge(б.toImmutable(),until,Math::max);
            }
            McFriend.LOGGER.info("Боря: добыча — жилу приостановил ({}), добыл {}, осталось {}, перепроверю позже",
                    причина,this.жила.добыто,остаток);
        }
        this.отложены.clear();
        this.жила=null;
        clearOreScan();
    }

    void докопал(ServerWorld мир) {
        паузаЖилы(мир,this.жила!=null && this.жила.причинаПаузы!=null
                ? this.жила.причинаПаузы : "нет доступной безопасной цели или сменилось место");
    }

    void недостать(ServerWorld мир, BlockPos б) {
        if (б.equals(this.нашёл)) this.нашёл = null;
        this.неТрогать.put(б.toImmutable(), мир.getTime() + (this.сам() ? 24000L : 1200L));
        if (this.сам()) {
            int[] было = this.запретОт.get(б);
            this.запретОт.put(б.toImmutable(), new int[]{this.самОт.getX(), this.самОт.getY(), this.самОт.getZ(), было == null ? 0 : было[3] + 1});
        }
    }

    private void снятьЗапретыПоМесту() {
        if (!this.сам() || this.запретОт.isEmpty()) {
            return;
        }
        for (Map.Entry<BlockPos, int[]> е : this.запретОт.entrySet()) {
            int[] о = е.getValue();
            if (о[3] >= 2) continue;
            BlockPos blockPos = new BlockPos(о[0], о[1], о[2]);
            if (!(this.самОт.getSquaredDistance((Vec3i)blockPos) >= 9.0)) continue;
            this.неТрогать.remove(е.getKey());
            о[3] = о[3] + 1;
            о[0] = -536870912;
        }
    }

    void отложить(BlockPos б) {
        if (this.жила != null) {
            this.отложены.put(б.toImmutable(), this.жила.добыто);
        }
    }

    private boolean отложен(BlockPos б) {
        Integer было = this.отложены.get(б);
        return было != null && this.жила != null && было >= this.жила.добыто;
    }

    static BlockPos помеха(ServerWorld мир, BoryaEntity who, BlockPos б) {
        Vec3d глаза = who.getEyePos();
        Box box = new Box(б);
        if (box.squaredMagnitude(глаза) > 20.25) {
            return null;
        }
        double[] сдвиги = ТОЧКИ_ГРАНИ;
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (Direction d : Direction.values()) {
            BlockPos перед = б.offset(d);
            if (!мир.getBlockState(перед).getCollisionShape((BlockView)мир, перед).isEmpty()) continue;
            Vec3d нормаль = new Vec3d((double)d.getOffsetX(), (double)d.getOffsetY(), (double)d.getOffsetZ());
            Vec3d у = d.getAxis() == Direction.Axis.Y ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
            Vec3d в = d.getAxis() == Direction.Axis.Z ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 0.0, 1.0);
            for (double а : сдвиги) {
                for (double бб : сдвиги) {
                    BlockPos к;
                    double даль;
                    BlockHitResult луч;
                    Vec3d точка = Vec3d.ofCenter((Vec3i)б).add(нормаль.multiply(0.45)).add(у.multiply(а)).add(в.multiply(бб));
                    if (глаза.subtract(точка).dotProduct(нормаль) <= 0.0 || (луч = мир.raycast(new RaycastContext(глаза, точка, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who))).getType() == HitResult.Type.MISS || луч.getBlockPos().equals(б) || !((даль = (к = луч.getBlockPos()).getSquaredDistance((Vec3i)б)) < ближе) || !Кирка.годнаПомеха(мир, who, к, глаза)) continue;
                    ближе = даль;
                    лучшая = к.toImmutable();
                }
            }
        }
        return лучшая;
    }

    static BlockPos заслон(ServerWorld мир, BoryaEntity who, BlockPos б) {
        Vec3d глаза = who.getEyePos();
        Box box = new Box(б);
        if (box.squaredMagnitude(глаза) > 20.25) {
            return null;
        }
        PlayerEntity ты = Кирка.ты(мир, who, 64.0);
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        for (Direction d : Direction.values()) {
            double даль;
            BlockHitResult луч;
            BlockPos к;
            BlockState s;
            Vec3d нормаль = new Vec3d((double)d.getOffsetX(), (double)d.getOffsetY(), (double)d.getOffsetZ());
            if (глаза.subtract(Vec3d.ofCenter((Vec3i)б).add(нормаль.multiply(0.5))).dotProduct(нормаль) <= 0.0 || (s = мир.getBlockState(к = б.offset(d))).getCollisionShape((BlockView)мир, к).isEmpty() || ПодЗемлёй.руда(s) != null || Кирка.подИгроком(мир, к) || !Кирка.годнаПомеха(мир, who, к, глаза) || (луч = мир.raycast(new RaycastContext(глаза, Vec3d.ofCenter((Vec3i)к), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who))).getType() == HitResult.Type.MISS || !луч.getBlockPos().equals(к) || !((даль = Vec3d.ofCenter((Vec3i)к).squaredDistanceTo(глаза)) < ближе)) continue;
            ближе = даль;
            лучший = к.toImmutable();
        }
        return лучший;
    }

    static boolean годнаПомеха(ServerWorld мир, BoryaEntity who, BlockPos к, Vec3d глаза) {
        BlockState s = мир.getBlockState(к);
        if (!BehaviorMining.canChange(мир, к) || !net.donila.friend.net.WorldAccess.autonomous(who,мир,к,net.donila.friend.net.WorldAccess.Action.BREAK) || Кирка.подИгроком(мир, к) || ПодЗемлёй.руда(s) != null || !Terrain.natural(s) || s.getHardness((BlockView)мир, к) < 0.0f || new Box(к).squaredMagnitude(глаза) > 20.25 || who.свояШахта().пол(к) || к.equals(who.getBlockPos().down()) || Placed.of(мир).есть(к) || мир.getBlockState(к.up()).getBlock() instanceof FallingBlock) {
            return false;
        }
        for (Direction d : Direction.values()) {
            if (мир.getFluidState(к.offset(d)).isEmpty()) continue;
            return false;
        }
        return true;
    }

    static BlockPos гдеВстатьБезЛуча(ServerWorld мир, BoryaEntity who, BlockPos б) {
        Heat жар = Heat.of((BlockView)мир);
        BlockPos лучшая = null;
        double лучше = Double.MAX_VALUE;
        double рука = 16.0;
        for (BlockPos к : BlockPos.iterate((BlockPos)б.add(-4, -5, -4), (BlockPos)б.add(4, 1, 4))) {
            double оценка;
            if (к.equals(б) || к.down().equals(б) || Кирка.лава(мир, к.down()) || Кирка.лава(мир, к.down(2)) || жар.body(к) < 3 || new Box(б).squaredMagnitude(Кирка.глазаВ(who, к)) > рука || !((оценка = к.getSquaredDistance((Vec3i)who.getBlockPos()) + 0.5 * Vec3d.ofCenter((Vec3i)б).squaredDistanceTo(Кирка.глазаВ(who, к))) < лучше) || !Terrain.standable((BlockView)мир, к, who.getHeight())) continue;
            лучшая = к.toImmutable();
            лучше = оценка;
        }
        return лучшая;
    }

    static String почемуОстался(ServerWorld мир, BoryaEntity who, BlockPos б) {
        String почему = Кирка.почемуОсталсяБлок(мир, who, б);
        return who.свояШахта().пол(б) ? "в полу его хода; " + почему : почему;
    }

    private static String почемуОсталсяБлок(ServerWorld мир, BoryaEntity who, BlockPos б) {
        if (Кирка.лаваУ(мир, who, б) != null || Кирка.водаУ(мир, б)) {
            return "у лавы или воды (не берёт по правилу)";
        }
        if (who.кирка().местаУЛавы.contains(б)) {
            return "у лавы или воды (не берёт по правилу): встать можно только ближе трёх клеток к лаве";
        }
        BlockPos поПравилу = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos к : BlockPos.iterate((BlockPos)б.add(-4, -6, -4), (BlockPos)б.add(4, 2, 4))) {
            Vec3d глаза;
            double даль;
            if (к.equals(б) || к.down().equals(б) || !Terrain.standable((BlockView)мир, к, who.getHeight()) || !((даль = new Box(б).squaredMagnitude(глаза = Кирка.глазаВ(who, к))) < ближе) || !(даль <= 20.25) || !Кирка.дотянется(мир, who, глаза, б)) continue;
            ближе = даль;
            поПравилу = к.toImmutable();
        }
        if (поПравилу != null) {
            return String.format(Locale.ROOT, "место есть в %s, оттуда достаёт (%.1f бл): не дошёл или место записано плохим", поПравилу.toShortString(), Math.sqrt(ближе));
        }
        if (!who.естьЧемСтроить()) {
            return "готового места нет, а строить нечем";
        }
        BlockPos точка = Кирка.гдеСтроить(мир, who, б, Set.of());
        if (точка != null) {
            return "точка для стройки есть в " + точка.toShortString() + (who.кирка().плохиеМеста.contains(точка.asLong()) ? ": записана плохой (ходок к ней не дошёл или оттуда не достал)" : ": к ней не шёл или не дошёл");
        }
        return "ни готового места, ни точки для стройки (грань в тесной щели или под точкой лава)";
    }

    static int[] осталосьОткрыто(ServerWorld мир, BoryaEntity who, Жила жила) {
        int[] счёт = new int[3];
        for (BlockPos б : жила.блоки) {
            if (!Кирка.matchesVein(мир, б, жила)) continue;
            счёт[0] = счёт[0] + 1;
            if (!Кирка.открыт(мир, б)) continue;
            счёт[1] = счёт[1] + 1;
            if (Кирка.лаваУ(мир, who, б) == null && !Кирка.водаУ(мир, б) && !who.кирка().местаУЛавы.contains(б)) continue;
            счёт[2] = счёт[2] + 1;
        }
        return счёт;
    }

    void плохоеМесто(BlockPos к) {
        this.плохиеМеста.add(к.asLong());
    }

    static Map<Item, Integer> рудноеУНего(BoryaEntity who) {
        HashMap<Item, Integer> есть = new HashMap<Item, Integer>();
        if (ПодЗемлёй.рудное(who.getMainHandStack())) {
            есть.merge(who.getMainHandStack().getItem(), who.getMainHandStack().getCount(), Integer::sum);
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (!ПодЗемлёй.рудное(s)) continue;
            есть.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        return есть;
    }

    public static boolean показная(ItemStack s) {
        return Добывает.показывает(s);
    }



    PlayerEntity рудуТебе(BoryaEntity who) {
        PlayerEntity ты = this.рудуТебеКому == null ? null : who.getWorld().getPlayerByUuid(this.рудуТебеКому);
        return Threat.validCompanionRecipient(who, ты, 64.0) ? ты : null;
    }

    static boolean естьХозяйкина(BoryaEntity who) {
        if (КиркаХозяйки.она(who.getMainHandStack())) {
            return true;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!КиркаХозяйки.она(who.bag().getStack(i))) continue;
            return true;
        }
        return false;
    }

    public void сломалась(BoryaEntity who, Item что) {
        World world;
        if (!(что instanceof PickaxeItem) || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        boolean хозяйкина = this.былаХозяйкина && !Кирка.естьХозяйкина(who);
        this.былаХозяйкина = Кирка.естьХозяйкина(who);
        this.сломаласьВ = мир.getTime();
        if (хозяйкина) {
            this.грустьДо = мир.getTime() + 60L;
        }
        Remark.сказать(who, хозяйкина ? Lines.ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ : Lines.ШАХТА_КИРКА_ВСЁ, null);
        McFriend.LOGGER.info("Боря: кирка сломалась — {}", (хозяйкина ? "кирка хозяйки" : что));
    }

    private void проситьКирку(ServerWorld мир, BoryaEntity who) {
        this.былаХозяйкина = Кирка.естьХозяйкина(who);
        if (!who.шахта().заперта()) {
            this.просилЗаСпуск = false;
        }
        if (this.сломаласьВ < 0L) {
            return;
        }
        if (who.естьКирка()) {
            this.сломаласьВ = -1L;
            return;
        }
        if (!Кирка.умеет() || !who.шахта().заперта() || this.просилЗаСпуск || мир.getTime() - this.сломаласьВ < 1200L || !ПодЗемлёй.свободен(who) || who.bubble().говорит() || Кирка.ты(мир, who, 24.0) == null) {
            return;
        }
        if (Remark.сказать(who, Lines.ШАХТА_ДАЙ_КИРКУ, null, Set.of(), Set.of(), Map.of("кирка", Кирка.какойУмеет()))) {
            this.просилЗаСпуск = true;
            McFriend.LOGGER.info("Боря: кирка сломалась минуту назад, новой нет — прошу у тебя ({})", Кирка.какойУмеет());
        }
    }

    public BlockPos тыПоставилКровать(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return null;
        }
        ServerWorld мир = (ServerWorld)world;
        for (BlockPos p : Placed.of(мир).свежие(who.getBlockPos(), 8, мир.getTime() - 2400L)) {
            BlockState s = мир.getBlockState(p);
            if (!(s.getBlock() instanceof BedBlock)) continue;
            return ПослеСна.изголовье(p, s);
        }
        return null;
    }

    public void clearOwnerRequests() {
        this.рудуТебеВ = -1L;
        this.рудуТебеКому = null;
        this.проснулсяВ = -1L;
        this.кроватьПослеСна = null;
        this.wakeOwner = null;
        this.wakeWorld = "";
        this.wakeBedType = "";
        this.wakeHeadIdentity = this.wakeFootIdentity = null;
        this.несётКровать = false;
    }

    boolean validWake(BoryaEntity who, ServerWorld world) {
        return wakeOwner != null && wakeOwner.equals(who.хозяин())
                && wakeWorld.equals(world.getRegistryKey().getValue().toString())
                && проснулсяВ >= 0 && world.getTime() >= проснулсяВ && world.getTime() - проснулсяВ <= КРОВАТЬ_СВЕЖАЯ;
    }

    boolean matchesWakeBed(ServerWorld world, BlockPos head) {
        if (head == null || !net.donila.friend.home.BedTransfer.available(world, head)) return false;
        BlockState state = world.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock)
                || state.get(BedBlock.PART) != net.minecraft.block.enums.BedPart.HEAD
                || !Registries.BLOCK.getId(state.getBlock()).toString().equals(wakeBedType)) return false;
        BlockPos foot = head.offset(state.get(BedBlock.FACING).getOpposite());
        return net.donila.friend.home.BedTransfer.available(world, foot)
                && Placed.of(world).matchesIdentity(head, wakeHeadIdentity)
                && Placed.of(world).matchesIdentity(foot, wakeFootIdentity);
    }

    public void проснулсяВШахте(BoryaEntity who, ServerWorld мир, BlockPos кровать) {
        PlayerEntity ты = Кирка.ты(мир, who, 512.0);
        this.кроватьПослеСна = кровать == null ? null : кровать.toImmutable();
        wakeOwner = who.хозяин();
        wakeWorld = мир.getRegistryKey().getValue().toString();
        wakeBedType = кровать != null && net.donila.friend.home.BedTransfer.available(мир, кровать)
                && мир.getBlockState(кровать).getBlock() instanceof BedBlock
                ? Registries.BLOCK.getId(мир.getBlockState(кровать).getBlock()).toString() : "";
        wakeHeadIdentity = wakeFootIdentity = null;
        if (!wakeBedType.isEmpty()) {
            BlockPos head = ПослеСна.изголовье(кровать, мир.getBlockState(кровать));
            if (net.donila.friend.home.BedTransfer.available(мир, head)
                    && мир.getBlockState(head).getBlock() instanceof BedBlock) {
                BlockState state = мир.getBlockState(head);
                BlockPos foot = head.offset(state.get(BedBlock.FACING).getOpposite());
                if (state.get(BedBlock.PART) == net.minecraft.block.enums.BedPart.HEAD
                        && net.donila.friend.home.BedTransfer.available(мир, foot)
                        && мир.getBlockState(foot).getBlock() == state.getBlock()
                        && мир.getBlockState(foot).get(BedBlock.PART) == net.minecraft.block.enums.BedPart.FOOT
                        && мир.getBlockState(foot).get(BedBlock.FACING) == state.get(BedBlock.FACING)) {
                    wakeHeadIdentity = Placed.of(мир).trackIdentity(head);
                    wakeFootIdentity = Placed.of(мир).trackIdentity(foot);
                }
            }
        }
        this.тыБылТут = ты != null && (double)who.distanceTo((Entity)ты) <= 8.0;
        this.проснулсяВ = мир.getTime();
        McFriend.LOGGER.info("Боря: сон в шахте — выспался до 7, ты {}", (ты == null ? "далеко" : String.format(Locale.ROOT, "в %.0f бл", Float.valueOf(who.distanceTo((Entity)ты)))));
    }

    private void нетВторой(ServerWorld мир, BoryaEntity who) {
        if (!who.шахта().заперта() || who.isSleeping() || !Sleep.тыЛёг(мир, who)) {
            this.сказалНетВторой = false;
            return;
        }
        if (this.сказалНетВторой || Sleep.кудаЛечь(мир, who) != null || who.bubble().говорит()) {
            return;
        }
        this.сказалНетВторой = Remark.сказать(who, Lines.СОН_НЕТ_ВТОРОЙ, null);
        if (this.сказалНетВторой) {
            McFriend.LOGGER.info("Боря: сон в шахте — ты лёг, а второй кровати рядом нет");
        }
    }

    public void save(NbtCompound tag) {
        NbtList список = new NbtList();
        for (Map.Entry<Item, Integer> е : this.своя.entrySet()) {
            NbtCompound т = new NbtCompound();
            т.putString("id", Registries.ITEM.getId(е.getKey()).toString());
            т.putInt("n", е.getValue().intValue());
            список.add(т);
        }
        tag.put("КиркаСвояРуда", (NbtElement)список);
        NbtList показал = new NbtList();
        for (Показанная п : this.показал) {
            NbtCompound т = new NbtCompound();
            т.putLong("где", п.где().asLong());
            т.putString("руда", п.какая().name());
            т.putLong("когда", п.когда());
            показал.add(т);
        }
        tag.put("КиркаПоказал", (NbtElement)показал);
        tag.putBoolean("КиркаОкноЖдёт", this.окноЖдёт);
        tag.putBoolean("КиркаТрещала", this.трещалаСказал);
        tag.putLong("КиркаСломалась", this.сломаласьВ);
        tag.putBoolean("КиркаПросил", this.просилЗаСпуск);
        if (this.кроватьПослеСна != null) {
            tag.putLong("КиркаКроватьСна", this.кроватьПослеСна.asLong());
        }
        tag.putBoolean("КиркаТыБылТут", this.тыБылТут);
        tag.putLong("КиркаПроснулся", this.проснулсяВ);
        tag.putBoolean("КиркаНесётКровать", false);
        if (wakeOwner != null) tag.putUuid("КиркаКомуКровать", wakeOwner);
        tag.putString("КиркаМирСна", wakeWorld);
        tag.putString("КиркаТипКровати", wakeBedType);
        if (wakeHeadIdentity != null) tag.putUuid("КиркаГоловаКровати", wakeHeadIdentity);
        if (wakeFootIdentity != null) tag.putUuid("КиркаНогиКровати", wakeFootIdentity);
    }

    public void load(NbtCompound tag) {
        NbtCompound к;
        clearOwnerRequests();
        this.своя.clear();
        this.мои.clear();
        this.плохиеМеста.clear();
        this.нашёл = null;
        this.искалВ = -1073741824;
        this.oreScanPosition = null;
        this.oreScanWorld = null;
        this.oreExposure = false;
        for (NbtElement т : tag.getList("КиркаСвояРуда", 10)) {
            к = (NbtCompound)т;
            Identifier id = Identifier.tryParse((String)к.getString("id"));
            if (id == null || !Registries.ITEM.containsId(id) || к.getInt("n") <= 0) continue;
            this.своя.merge(Registries.ITEM.get(id), к.getInt("n"), Кирка::saturatedAdd);
        }
        this.показал.clear();
        for (NbtElement т : tag.getList("КиркаПоказал", 10)) {
            к = (NbtCompound)т;
            try {
                if (!к.contains("где", NbtElement.NUMBER_TYPE) || !к.contains("когда", NbtElement.NUMBER_TYPE) || к.getLong("когда") < 0L) continue;
                this.показал.add(new Показанная(BlockPos.fromLong(к.getLong("где")), ПодЗемлёй.Руда.valueOf(к.getString("руда")), к.getLong("когда")));
                if (this.показал.size() > ПОКАЗАННЫХ) this.показал.remove(0);
            }
            catch (IllegalArgumentException illegalArgumentException) {}
        }
        this.окноЖдёт = tag.getBoolean("КиркаОкноЖдёт");
        this.трещалаСказал = tag.getBoolean("КиркаТрещала");
        this.сломаласьВ = tag.contains("КиркаСломалась") ? tag.getLong("КиркаСломалась") : -1L;
        this.просилЗаСпуск = tag.getBoolean("КиркаПросил");
        this.кроватьПослеСна = tag.contains("КиркаКроватьСна") ? BlockPos.fromLong((long)tag.getLong("КиркаКроватьСна")) : null;
        this.тыБылТут = tag.getBoolean("КиркаТыБылТут");
        this.проснулсяВ = tag.contains("КиркаПроснулся") ? tag.getLong("КиркаПроснулся") : -1L;
        // Legacy carried-bed records have no exact item or recipient; do not guess.
        this.несётКровать = false;
        wakeOwner = tag.containsUuid("КиркаКомуКровать") ? tag.getUuid("КиркаКомуКровать") : null;
        wakeWorld = tag.getString("КиркаМирСна");
        wakeBedType = tag.getString("КиркаТипКровати");
        wakeHeadIdentity = tag.containsUuid("КиркаГоловаКровати") ? tag.getUuid("КиркаГоловаКровати") : null;
        wakeFootIdentity = tag.containsUuid("КиркаНогиКровати") ? tag.getUuid("КиркаНогиКровати") : null;
    }

    static {
        СТЕНД = System.getProperty("fabric-api.gametest") != null;
        ТОЧКИ_ГРАНИ = new double[]{0.0, -0.35, 0.35};
    }

    private record Показанная(BlockPos где, ПодЗемлёй.Руда какая, long когда) {
    }

    public static enum Решение {
        ДОБУДЕТ,
        ЛАВА_ЗА,
        ЛАВА_У,
        МОЛЧА;

    }

    static final class Жила {
        final Set<BlockPos> блоки;
        final ПодЗемлёй.Руда какая;
        final BlockState образец;
        BlockPos вход;
        String причинаПаузы;
        int тиков;
        int безТебя;
        int добыто;

        Жила(Set<BlockPos> блоки, ПодЗемлёй.Руда какая, BlockState образец) {
            this.блоки = блоки;
            this.какая = какая;
            this.образец = образец;
        }

        BlockState руда() {
            return this.образец;
        }
    }
}


