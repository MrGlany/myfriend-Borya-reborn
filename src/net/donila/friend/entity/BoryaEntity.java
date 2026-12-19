/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import net.donila.friend.task.Threat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.debug.Panel;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.debug.Откуда;
import net.donila.friend.diary.Diary;
import net.donila.friend.diary.When;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.entity.Появление;
import net.donila.friend.face.Eyes;
import net.donila.friend.face.Faced;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Meters;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.mind.Settings;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Terrain;
import net.donila.friend.note.Notes;
import net.donila.friend.perception.Ears;
import net.donila.friend.perception.Weather;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Met;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Said;
import net.donila.friend.talk.Speaks;
import net.donila.friend.talk.TalkPanel;
import net.donila.friend.task.Ashore;
import net.donila.friend.task.Boom;
import net.donila.friend.task.BehaviorTicks;
import net.donila.friend.task.BehaviorTicks.Stage;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.RainTalk;
import net.donila.friend.task.Shelter;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.Tasks;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.TeleportMemory;
import net.donila.friend.task.TiredTalk;
import net.donila.friend.task.Watched;
import net.donila.friend.task.Water;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Броски;
import net.donila.friend.task.Голод;
import net.donila.friend.task.ДержитРыбу;
import net.donila.friend.task.ДолгийБег;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.Замурован;
import net.donila.friend.task.ЗапасБлоков;
import net.donila.friend.task.ЗапасДерева;
import net.donila.friend.task.ЗапасЖелеза;
import net.donila.friend.task.Инвентарь;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.ПоказываетРуду;
import net.donila.friend.task.Получил;
import net.donila.friend.task.Постройка;
import net.donila.friend.task.Постройки;
import net.donila.friend.task.Разглядывает;
import net.donila.friend.task.Разлука;
import net.donila.friend.task.Роща;
import net.donila.friend.task.Рыба;
import net.donila.friend.task.СвояШахта;
import net.donila.friend.task.Снаряжение;
import net.donila.friend.task.Теснота;
import net.donila.friend.task.УВхода;
import net.donila.friend.task.Цветок;
import net.donila.friend.task.Цветы;
import net.donila.friend.task.Ценности;
import net.donila.friend.task.Шахта;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wood.Request;
import net.minecraft.block.BlockState;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.BodyControl;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandler;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import net.minecraft.world.event.listener.EntityGameEventHandler;
import net.minecraft.world.event.listener.GameEventListener;

public class BoryaEntity
extends WalkerEntity
implements Faced,
Speaks {
    private static final TrackedData<NbtCompound> FACE = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.NBT_COMPOUND);
    private final Eyes eyes = new Eyes((MobEntity)this, FACE).головаСвоя(false);
    private static final TrackedData<NbtCompound> SAYS = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.NBT_COMPOUND);
    private static final TrackedData<Integer> VEIN = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> VEIN_HOLD = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> LIE = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> SHOWS = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> LOOKS = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> TIGHT = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private int теснотаДо;
    private int сбойТик = -1000;
    private int осматриваетсяДо;
    private static final TrackedData<Float> HUNT = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<ItemStack> SHOWN_OFFHAND = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);
    private static final TrackedData<Integer> CATNIP_SCENE = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private final Bubble bubble = new Bubble((MobEntity)this, SAYS);
    private final Said said = new Said();
    private final Met met = new Met();
    private Identifier велено;
    private long веленоКогда;
    private boolean присел;
    private static final double СДВИНУЛИ = 0.5;
    private Vec3d гдеПрисел;
    private boolean крадётся;
    ChunkPos билетГде;
    int билетРадиус;
    private boolean вЩитСейчас;
    private static final double ПЫЛЬ_ОТ = 0.1;
    private long щитНельзяДо;
    private String щитГде;
    private long отпустилВ = -4611686018427387904L;
    private static final Identifier ЩИТ_МЕДЛЕННО = McFriend.id("shield_slow");
    private final ArrayDeque<UUID> стрелыВНего = new ArrayDeque<>();
    private long взрывомВ = -1000L;
    public static final float ЗЕЛЬЯ_СЛАБЕЕ = 2.5f;
    private long больноВ = -4611686018427387904L;
    private boolean горел;
    public static final int НЕ_ДО_РАЗГОВОРОВ = 60;
    private final Meters meters = Meters.forBorya(Settings.get().satietyPerMinute(), Settings.get().attentionPerMinute(), Settings.get().energyPerMinute());
    private final Tiredness усталость = new Tiredness();
    private final TiredTalk обУсталости = new TiredTalk();
    private boolean обморокСохранён;
    private final net.donila.friend.task.ShelterMemory shelterMemory = new net.donila.friend.task.ShelterMemory();
    private List<BlockPos> нораОткрыть = List.of();
    private List<BlockPos> нораВход = List.of();
    private boolean нораСтоя;
    private BlockPos ждётНочиУ;
    private final Object ворчание = new Object();
    private PlayerEntity ворчитНа;
    private static final double ВОРЧАТЬ_ДАЛЬ = 16.0;
    private final CompanionGrievances grievances = new CompanionGrievances();
    public static final long УДАРЫ_ОКНО = 2400L;
    private UUID толкнулКто;
    private long толкнулВ = -4611686018427387904L;
    private PlayerEntity сдачиКому;
    private long сдачиВ = -1L;
    private static final double СДАЧИ_ДОСТАТЬ = 3.5;
    private static final int СДАЧИ_ВСТАТЬ = 6;
    private static final int СДАЧИ_ЖДАТЬ = 160;
    private static final double СДАЧИ_ДОГОНЯТЬ = 16.0;
    private static final int СДАЧИ_ДОГОНЯТЬ_ТИКОВ = 200;
    private long сдачиДогоняетС = -1L;
    private Identifier подойдёшьВид;
    private PlayerEntity подойдёшьКому;
    private long подойдёшьДо = -1L;
    public static final double ПОДОЙДЁШЬ_БЛИЖЕ = 5.0;
    private static final long НЕ_ДОГНАЛ_ПОМНИТ = 2400L;
    private Vec3d смотрюНа;
    private Object смотрюЧья;
    private long смотрюЖдатьДо;
    private boolean смотрюНачал;
    private Object ответ = new Object();
    private PlayerEntity отвечаю;
    private long отвечаюС = -1L;
    private long отвечаюДоехал = -1L;
    private long отвечаюВ = -1L;
    static final int ОТВЕТ_ЖДЁТ = 200;
    static final int ГЛЯНУТЬ_ОТВЕЧАЯ = 20;
    static final int ГЛЯНУТЬ_НЕ_ДОЛЬШЕ = 40;
    private static final double ПРЫЖОК_БЕЗ_ПОЛЁТА = 16.0;
    private Lines.Фраза тебеФраза;
    private PlayerEntity тебеКто;
    private long тебеС = -1L;
    private long тебеДоехал = -1L;
    static final double ТЕБЕ_РЯДОМ = 12.0;
    static final int ПОСЛЕ_ДРАКИ_ГЛЯДИТ = 30;
    static final int ПОСЛЕ_ДРАКИ_НЕ_ДОЛЬШЕ = 60;
    private PlayerEntity послеДракиКто;
    private long послеДракиС;
    private long послеДракиДоехал = -1L;
    private boolean послеДракиСказать;
    private boolean пронеслоСказать;
    private final Броски броски = new Броски();
    private static final RegistryKey<DamageType> СДАЧИ_ВИД = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, (Identifier)McFriend.id("borya_hit"));
    private static final float СДАЧИ_УРОН = 1.0f;
    private BlockPos замуровал;
    private UUID замуровалКто;
    private static final float ВЕНА_ПУЛЬС = 0.4f;
    private static final float ВЕНА_ГАСНЕТ = 0.2f;
    private static final int ВЕНА_ЗЛОЙ = 100;
    private int венаЗнал = -1;
    private long венаС;
    private float венаДержит;
    private static final double ЛЁЖА_ДЛИНА = 2.0;
    private static final double ЛЁЖА_ВБОК = 0.35;
    private static final double ЛЁЖА_УШИ = 0.1;
    private boolean вКровать;
    private long злойОтказалДо = -1L;
    private boolean погиб;
    private long пострадалВ = -4611686018427387904L;
    static final int ЛЕЧИТСЯ_ПОСЛЕ = 200;
    static final int ЛЕЧИТСЯ_КАЖДЫЕ = 80;
    private Проводить проводить = Проводить.НЕТ;
    private String ответПроводить = "";
    private boolean отказалиПроводить;
    private final Снаряжение снаряжение = new Снаряжение();
    private final ПодЗемлёй подЗемлёй = new ПодЗемлёй();
    private final Кирка кирка = new Кирка();
    private final Постройки постройки = new Постройки();
    private final ДругойМир другойМир = new ДругойМир();
    private boolean изЗаписи;
    private final net.donila.friend.task.NetherMemory netherMemory = new net.donila.friend.task.NetherMemory();
    private final net.donila.friend.task.NetherRemarks netherRemarks = new net.donila.friend.task.NetherRemarks();
    public boolean netherExpedition() { return getWorld().getRegistryKey().equals(World.NETHER) && netherMemory.authorized(); }
    public boolean allowsTask(Task task) { return !netherExpedition() || net.donila.friend.task.NetherJourney.allowedTask(task); }
    public void portalArrived() { netherRemarks.arrived(this); }
    @Override
    protected boolean portalFooting() {
        return this.другойМир.netherJourney().protectsPortalFooting(this);
    }

    private final Инвентарь инвентарь = new Инвентарь();
    private final ЗапасБлоков запасБлоков = new ЗапасБлоков();
    private final ЗапасДерева запасДерева = new ЗапасДерева();
    private final ЗапасЖелеза запасЖелеза = new ЗапасЖелеза();
    private final Роща роща = new Роща();
    private final net.donila.friend.build.Стройки стройки = new net.donila.friend.build.Стройки();
    private final net.donila.friend.task.CraftOrder craftOrder = new net.donila.friend.task.CraftOrder();
    public net.donila.friend.task.CraftOrder craftOrder(){return craftOrder;}
    private final net.donila.friend.task.ЗаказДобычи заказДобычи = new net.donila.friend.task.ЗаказДобычи();
    private boolean дерётся;
    private boolean бросили;
    private int уровеньПоказанДо;
    private final Notes notes = new Notes();
    public static final String ДАЛ = "игрок дал";
    public static final String СКАЗАЛ = "сказал игроку";
    public static final String СКАЗАЛ_ЗВЕРЮ_ИГРОКА = "сказал зверю игрока";
    public static final String СКАЗАЛ_ЗВЕРЮ = "сказал зверю";
    public static final String СКАЗАЛ_ПРО_НЕБО = "сказал про небо";
    public static final String БРОСИЛ_РАЗГОВОР = "бросил разговор";
    public static final String СКАЗАЛ_ПРО_ГРОХОТ = "сказал про грохот";
    public static final String ВЗДРОГНУЛ = "вздрогнул";
    public static final String ОБМОРОК = "обморок";
    public static final String ПОГИБ = "без сознания";
    public static final String ДИНАМИТ_ИГРОКА = "игрок поджёг динамит";
    private final EntityGameEventHandler<Ears> уши = new EntityGameEventHandler<>(new Ears(this));
    private final Enemies враги = new Enemies();
    private final net.donila.friend.task.WorkBlockMemory workshopBlocks = new net.donila.friend.task.WorkBlockMemory();
    public net.donila.friend.task.WorkBlockMemory workshopBlocks() { return workshopBlocks; }

    private final net.donila.friend.task.MineThreatMemory mineThreatMemory = new net.donila.friend.task.MineThreatMemory();
    private final Watched watched = new Watched();
    private final net.donila.friend.task.SneakGreeting sneakGreeting = new net.donila.friend.task.SneakGreeting();
    private ItemStack lastPublishedHand = ItemStack.EMPTY;
    private final HomeMemory дом = new HomeMemory();
    private final BoryaBed кровать = new BoryaBed();
    private final HomeEvents событияДома = new HomeEvents();
    private final Water вода = new Water();
    private final Weather погода = new Weather();
    private final Шахта шахта = new Шахта();
    private final Разлука разлука = new Разлука();
    private final ДолгийБег долгийБег = new ДолгийБег();
    private final Цветы цветы = new Цветы();
    private final Ценности ценности = new Ценности();
    private final Голод голод = new Голод();
    private final Рыба рыба = new Рыба();
    private final СвояШахта свояШахта = new СвояШахта();
    private final ArrayDeque<Vec3d> тыБыл = new ArrayDeque<>();
    private UUID тыБылКто;
    private boolean заМнойДалеко;
    public static final double ДАЛЕКО_ОТ_ДОМА = 100.0;
    public static final double ДОМА_РЯДОМ = 32.0;
    private final Shelter укрытие = new Shelter();
    private final RainTalk оДожде = new RainTalk();
    private final Diary diary = new Diary();
    private static final int GATHER_EVERY = 10;
    private final CompanionPickupMemory pickups = new CompanionPickupMemory();
    private Request дрова;
    private final CompanionFoodRequest foodRequest = new CompanionFoodRequest();
    private boolean уДома;
    private boolean домойПоКнопке;
    private boolean caveHomeGuide;
    private boolean caveSurfaceReached;
    private boolean домойРазошлись;
    private boolean поздороваться;
    // Сказал ли уже первую фразу. Иначе Боря здоровался как в первый раз при
    // каждом входе в мир (issue #5).
    private boolean здоровался;
    private boolean домДошёл;
    private long помощьНеНадо;
    private boolean былЗанят;
    public static final double СЛЫШНО = 24.0;
    public static volatile boolean УДАР_НЕ_СБИВАЕТ_ДОМОЙ;
    static final double КОРОТКИЙ_ДАЛЬШЕ = 64.0;
    static final double КОРОТКИЙ_ОТ_ДОМА = 32.0;
    private String дроваОтказ;
    public static final String ОТКАЗ_ДОЖДЬ = "дождь";
    public static final String ОТКАЗ_УСТАЛ = "устал";
    private String едаОтказ;
    private static final double ДОМОЙ_ВЕРНУТЬСЯ_БЛИЖЕ = 20.0;
    private boolean былРядом;
    private boolean пешкомПослеСмерти;
    private int твоихСмертей;
    static final int ПОМНИТ_ПОДОБРАННОГО = 32;
    private static final int EVERY = 5;
    private int sinceShown;
    public static final String ЗА_МНОЙ = "ходить за мной";
    public static final String ИЗ_СУНДУКОВ = "брать из моих сундуков";
    public static final String ЛЛМ = "говорить через ЛЛМ";
    private final Map<String, Boolean> switches;
    private BlockPos заМнойМесто;
    private long заМнойС;
    private final Tasks tasks;
    private final OffhandPresentation offhandPresentation = new OffhandPresentation();
    private final BehaviorTicks behaviorTicks = new BehaviorTicks();
    private final TeleportMemory teleportMemory = new TeleportMemory();

    public TeleportMemory teleportMemory() {
        return teleportMemory;
    }
    private final CompanionRouteOwnership routeOwnership = new CompanionRouteOwnership();
    private boolean hurry;
    private boolean догоняет;
    private boolean удирает;
    private boolean бежитОтЗлого;
    private BlockPos целишьсяВ;
    private long целишьсяКогда;
    private World aimWorld;
    private BlockPos сломалГде;
    private long сломалКогда;
    private World breakWorld;
    private int стоитНаЗвукДо;
    static final double ЗЛЫЕ_ДАЛЬ = 48.0;
    private boolean вплавь;
    private boolean строить;
    private boolean строитьЕслиНет;
    private Set<BlockPos> craterExitCells = Set.of();
    private int pocketEscape;
    private Set<BlockPos> pocketCells = Set.of();
    private BlockPos pocketFailedFrom, pocketFailedGoal;
    private World pocketFailedWorld;
    private long pocketRetryAt;
    private boolean копатьЗаБлоками;
    private final Постройка постройка;
    private long вплавьДо;
    private long рыбачитьДо;
    private boolean digging;
    private boolean безЛопаты;
    private boolean подСебя;
    private boolean подЗемлёйКопает;
    private boolean пешком;
    private static final double ПОД_ЗЕМЛЁЙ_К_ТЕБЕ = 8.0;
    private int круговБезТолку;
    private long кругБлижеТик;
    private static final int ПРОСТОР = 64;
    // Скука: растёт, когда Боре нечего делать рядом с тобой.
    private final CompanionAttention attention = new CompanionAttention();
    private final CompanionSleepMemory sleepMemory = new CompanionSleepMemory();
    // Прокачки от деятельности: драки → HP, бег/рубка → выносливость, еда → сытость.
    private final CompanionExperience progress = new CompanionExperience();
    // Временная просьба: сходить к блоку, на который смотрит игрок.
    private final CompanionRequests requests = new CompanionRequests();
    // Взаимоотношения с игроком (0..10 каждое).
    private final BoryaRelationships relationships = new BoryaRelationships();
    private final ReunionMemory reunion = new ReunionMemory();
    // Временная просьба обыскать данж рядом с игроком.
    // В мультиплеере у каждого игрока свой Боря.
    private UUID хозяин;

    public BoryaEntity(EntityType<? extends BoryaEntity> type, World level) {
        super(type, level);
        this.diary.обстановка(() -> {
            Diary.Обстановка обстановка;
            World patt0$temp = this.getWorld();
            if (patt0$temp instanceof ServerWorld) {
                ServerWorld мир = (ServerWorld)patt0$temp;
                обстановка = new Diary.Обстановка(Where.словами(мир, this.getBlockPos()), When.словами((World)мир, this.getBlockPos()));
            } else {
                обстановка = Diary.Обстановка.НЕ_ЗНАЕМ;
            }
            return обстановка;
        });
        this.помощьНеНадо = -2L;
        this.дроваОтказ = "";
        this.едаОтказ = "";
        this.твоихСмертей = -1;
        this.switches = new LinkedHashMap<String, Boolean>();
        this.switches.put(ЗА_МНОЙ, false);
        this.switches.put(ИЗ_СУНДУКОВ, false);
        this.tasks = Tasks.forBorya();
        this.целишьсяКогда = -1L;
        this.сломалКогда = -1L;
        this.стоитНаЗвукДо = -1073741824;
        this.постройка = new Постройка();
        this.вплавьДо = Long.MIN_VALUE;
        this.рыбачитьДо = Long.MIN_VALUE;
        this.кругБлижеТик = Long.MIN_VALUE;
    }

    @Override
    public Eyes eyes() {
        return this.eyes;
    }

    public int getMaxLookYawChange() {
        return this.eyes != null && this.eyes.ставитГолову() ? this.eyes.getHeadRotSpeed() : super.getMaxLookYawChange();
    }

    @Override
    protected boolean глядетьГлазами(Vec3d куда, boolean работа) {
        this.eyes.ноги(куда, работа);
        return true;
    }

    public boolean показывает() {
        return (Boolean)this.dataTracker.get(SHOWS);
    }

    public void показывать(boolean да) {
        this.dataTracker.set(SHOWS, да);
    }

    /** A task may show an item without equipping, transferring or saving a copy. */
    public boolean hasGuaranteedOffhandDrop() {
        return this.getDropChance(EquipmentSlot.OFFHAND) > 1.0f;
    }

    public void showOffhand(Task owner, ItemStack stack) {
        if (this.getWorld().isClient) return;
        offhandPresentation.show(owner, stack, this.dataTracker, SHOWN_OFFHAND, SHOWS);
    }

    public void clearOffhand(Task owner) {
        offhandPresentation.clear(owner, this.dataTracker, SHOWN_OFFHAND, SHOWS);
    }

    public ItemStack shownOffhand() {
        return this.dataTracker.get(SHOWN_OFFHAND);
    }

    @Override
    public ItemStack getOffHandStack() {
        // The vanilla held-item renderer and BoryaModel use this getter.
        // On the logical server it always returns the actual equipment.
        if (this.getWorld().isClient && !shownOffhand().isEmpty()) return shownOffhand();
        return super.getOffHandStack();
    }

    public boolean тесно() {
        return (Boolean)this.dataTracker.get(TIGHT);
    }

    public boolean isPushable() {
        return !this.тесно() && super.isPushable();
    }

    public boolean canHit() {
        return !this.тесно() && super.canHit();
    }

    protected void pushAway(Entity entity) {
        if (!this.тесно()) {
            super.pushAway(entity);
        }
    }

    public UUID хозяин() {
        return this.хозяин;
    }

    private String ownerLanguage = "ru_ru";
    private long giftReactionRevision;

    public long giftReactionRevision() { return giftReactionRevision; }
    /** Shared lifetime of temporary player-bound interactions; changes on owner switch or NBT reload. */
    public long interactionRevision() { return giftReactionRevision; }

    private void invalidateGiftReactions() {
        ++giftReactionRevision;
        this.целишьсяВ = null;
        this.aimWorld = null;
        this.целишьсяКогда = 0L;
        this.сломалГде = null;
        this.breakWorld = null;
        this.сломалКогда = 0L;
        this.запасБлоков.clearObservation();
        this.запасДерева.clearObservation(this);
        clearPlayerRemarks();
        this.цветы.забыть();
        this.ценности.clearPending();
        this.рыба.сброс();
        this.снаряжение.clearPendingReactions(this);
    }

    private void clearPlayerRemarks() {
        if (this.отвечаю != null) this.bubble.оборвать(this.ответ);
        if (this.ворчитНа != null) this.bubble.оборвать(this.ворчание);
        this.отвечаю = null;
        this.ворчитНа = null;
        this.сдачиКому = null;
        this.сдачиДогоняетС = -1L;
        this.подойдёшьВид = null;
        this.подойдёшьКому = null;
        this.тебеФраза = null;
        this.тебеКто = null;
        this.послеДракиКто = null;
        this.послеДракиСказать = false;
    }

    public void хозяин(UUID кто) {
        boolean changed = !java.util.Objects.equals(this.хозяин, кто);
        if (changed) {
            ownerLanguage = "ru_ru";
            foodRequest.clearIfForeign(кто);
            requests.clear();
            this.дом.invalidateObservation();
            this.событияДома.clearPending();
            this.подЗемлёй.invalidateObservation();
            this.шахта.clearOwnerObservation();
            this.голод.clearPendingRequests();
            this.кирка.clearOwnerRequests();
            this.другойМир.clearOwnerEvents();
            this.долгийБег.clearOwnerObservation();
            this.разлука.врозь(0);
            invalidateGiftReactions();
            sneakGreeting.reset(this);
        }
        this.хозяин = кто;
        if (changed) discardForeignOwnerWork();
    }

    /** Active orders and a private shaft belong to one owner; never let old work block a new owner. */
    private void discardForeignOwnerWork() {
        if (this.craftOrder.active() && !java.util.Objects.equals(this.craftOrder.owner(), this.хозяин))
            this.craftOrder.cancel();
        if ((this.заказДобычи.активен() || this.заказДобычи.waitingForPickaxe())
                && !java.util.Objects.equals(this.заказДобычи.хозяин(), this.хозяин)) {
            this.заказДобычи.finish();
            this.заказДобычи.detachExpedition();
        }
        if (this.свояШахта.поход() != null
                && (this.хозяин == null || !java.util.Objects.equals(this.свояШахта.поход().чей, this.хозяин)))
            this.свояШахта.кончить(false);
    }

    /** Language belongs to the owner, never to the most recent server login. */
    public String dialogueLanguage() {
        if (this.getWorld().isClient) return net.donila.friend.talk.Язык.код();
        if (this.хозяин == null) return "ru_ru";
        if (this.getWorld() instanceof ServerWorld world) {
            var player = world.getServer().getPlayerManager().getPlayer(this.хозяин);
            if (player != null) ownerLanguage = net.donila.friend.talk.Язык.для(player);
        }
        return ownerLanguage;
    }

    public boolean мой(PlayerEntity игрок) {
        return игрок != null && (this.хозяин == null || this.хозяин.equals(игрок.getUuid()));
    }

    public int дальнийУровень() { return progress.rangedLevel(); }

    public float дальнийОпыт() { return progress.rangedExperience(); }

    public void засчитатьДальнийВыстрел() {
        if (progress.shot()) McFriend.LOGGER.info("Боря: дальний бой повысился до {}", progress.rangedLevel());
    }

    public void попроситьЛутать() { requests.loot(age); }
    public boolean лутатьДанж() { return requests.looting(age); }
    public void закончитьЛутать() { requests.clearLoot(); }

    public ReunionMemory reunion() { return reunion; }
    public boolean reunionApproaching() { return reunion.phase()==1; }
    public boolean reunionSitting() { return catnipSceneTick()>0; }
    private int catnipServerTick;
    private final CatnipScene.VisualClock catnipVisualClock=new CatnipScene.VisualClock();
    public int catnipSceneTick() { return getWorld().isClient ? dataTracker.get(CATNIP_SCENE) : catnipServerTick; }
    public float catnipVisualTime(float partial) { return catnipVisualClock.sample(catnipSceneTick(),partial); }
    private Task catnipSceneOwner;
    public void catnipScene(Task owner, int tick) {
        if (getWorld().isClient || owner==null || tick<1 || tick>CatnipScene.DURATION) return;
        boolean first=catnipSceneOwner!=owner || catnipServerTick==0 || tick<catnipServerTick;
        catnipSceneOwner=owner;
        catnipServerTick=tick;
        if (first || tick%4==0 || CatnipScene.bite(tick)) dataTracker.set(CATNIP_SCENE,tick);
    }
    public void clearCatnipScene(Task owner) {
        if (getWorld().isClient || catnipSceneOwner!=owner) return;
        catnipSceneOwner=null;
        catnipServerTick=0;
        dataTracker.set(CATNIP_SCENE,0);
        clearOffhand(owner);
    }
    public void beginReunion(UUID bait) { reunion.begin(bait,this.хозяин); }
    public NbtCompound reunionSnapshot() {
        NbtCompound nbt=new NbtCompound();
        progress.write(nbt);
        this.дом.save(nbt);
        this.кровать.save(nbt);
        var home=this.дом.дом();
        if (home!=null) {
            nbt.putDouble("ReturnHomeX",home.x());
            nbt.putDouble("ReturnHomeZ",home.z());
        }
        return nbt;
    }
    public void restoreReunionSnapshot(NbtCompound nbt) {
        progress.read(nbt);
        this.дом.load(nbt);
        this.кровать.load(nbt);
        WorldSkills.под(this.хозяин);
        try { this.применитьНавыки(); } finally { WorldSkills.назад(); }
        this.setHealth(this.getMaxHealth());
        relationships.reunionStart();
        this.flip("ходить за мной",false);
        this.поздороваться(false);
    }
    void reunionAnger() {
        long now=getWorld().getTime();
        if (!grievances.angry(now) || grievances.angryAt(CompanionGrievances.Cause.REUNION,now))
            grievances.anger(CompanionGrievances.Cause.REUNION,now+200);
    }
    void reunionForgive(float amount) { relationships.forgive(amount); }
    void reunionClearAnger() {
        if (grievances.angryAt(CompanionGrievances.Cause.REUNION,getWorld().getTime())) grievances.until(-1);
    }
    void reunionSay(String key) { localizedShortLine(key, 6, true); }

    private final CatnipEnjoyLines catnipEnjoyLines = new CatnipEnjoyLines();

    /** A pleasant treat, not the player's nausea effect. Called after actual consumption. */
    public void catnipEnjoyed() {
        if (!(getWorld() instanceof ServerWorld world)) return;
        var energy = meters().get("энергия");
        if (energy != null) energy.add(1.0);
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY()+1.0, getZ(), 8, 0.35, 0.45, 0.35, 0.02);
        if (!злится()) {
            localizedShortLine(catnipEnjoyLines.next(getRandom()::nextInt), 9, false);
        }
    }

    private void localizedShortLine(String key, int face, boolean interrupt) {
        String ru=net.donila.friend.talk.Язык.uiRussian(key);
        String en;
        try (var language=net.donila.friend.talk.Язык.scope("en_us")) { en=net.donila.friend.talk.Язык.ui(key); }
        String text="en_us".equals(dialogueLanguage())?en:ru;
        if (interrupt) bubble.замолчать();
        var phrase=new Lines.Фраза(List.of(new Lines.Кусок(text,face,"спокойно",0,false,ru,en)),face,"спокойно");
        if (interrupt) bubble.сказать(phrase,this.ворчание);
        else bubble.сказатьСЛицом(phrase,this.ворчание);
    }

    public float обида() { return relationships.resentment(); }
    public float уважение() { return relationships.respect(); }
    public float доверие() { return relationships.trust(); }

    /** Общая оценка отношения: 0 — ненависть, 10 — лучший друг. */
    public float отношение() { return relationships.score(); }
    public boolean дружит() { return отношение() >= 6.0f; }
    public boolean плохоОтносится() { return отношение() <= 3.0f; }
    public void обидеть(float сколько) { relationships.offend(сколько); }
    public void уважить(float сколько) { relationships.respect(сколько); }
    public void доверить(float сколько) { relationships.trust(сколько); }

    public void попроситьИдти(BlockPos куда) { requests.walk(куда, age); }
    public BlockPos идтиК() { return requests.destination(age); }
    public void закончитьИдти() { requests.clearWalk(); }
    public void попроситьРуду() { requests.ore(age); }
    public boolean рудуПросили() { return requests.mining(age); }
    public void закончитьРуду() { requests.clearOre(); }
    public void отозватьКСебе() { requests.recall(age); }
    public boolean отозванКСебе() { return requests.recalled(age); }

    public int уровеньХп() { return progress.healthLevel(); }
    public int уровеньВыносливости() { return progress.enduranceLevel(); }
    public int уровеньЕды() { return progress.foodLevel(); }
    public float доляХп() { return progress.healthFraction(); }
    public float доляВыносливости() { return progress.enduranceFraction(); }
    public float доляЕды() { return progress.foodFraction(); }

    public void отметитьЕду() {
        if (progress.ate()) this.повышение("еда");
    }

    private void применитьБонусХп() {
        EntityAttributeInstance а = this.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (а != null) {
            double бонус = (double)progress.healthLevel() * 2.0 + (BoryaSkills.есть(BoryaSkills.ДОЛГОЖИТЕЛЬ) ? 4.0 : 0.0);
            а.setBaseValue(20.0 + бонус);
        }
    }

    private void применитьНавыки() {
        this.применитьБонусХп();
        EntityAttributeInstance скорость = this.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (скорость != null) {
            скорость.setBaseValue(0.27738461538461534 * (BoryaSkills.есть(BoryaSkills.БЫСТРО) ? 1.25 : 1.0));
        }
    }

    private void повышение(String какое) {
        McFriend.LOGGER.info("Боря: прокачка «{}» повысилась", какое);
        Remark.сказать(this, Lines.РОСТ, this);
    }

    private void прогрессТик() {
        if (this.isSleeping() || this.вОбмороке()) return;
        Task дело = this.tasks.current();
        if ((дело instanceof Fight || дело instanceof Foe) && progress.combatTick()) {
            this.применитьБонусХп();
            this.setHealth(this.getHealth() + 2.0f);
            this.повышение("здоровье");
        }
        if (progress.enduranceTick(this.getVelocity().horizontalLength() > 0.12, дело instanceof Wood)) {
            this.повышение("выносливость");
        }
    }

    public float скука() { return attention.boredom(); }
    public boolean задумался() { return attention.paused(age); }
    public void задуматься(int тиков) { attention.pause(age, тиков); }
    public void скукуСбросить(float до) { attention.reduce(до); }
    public long смотрюС() { return attention.observedAt(); }
    public void смотрюС(long когда, float питч) { attention.observe(когда, питч); }
    public float смотрелПитч() { return attention.observedPitch(); }

    private void скукаТик() {
        if (this.задумался() || this.isSleeping() || this.вОбмороке()) return;
        PlayerEntity owner = Threat.companionPlayer(this, 12.0);
        attention.tick(owner != null && !owner.isSpectator(), this.tasks.безДела());
    }

    public boolean осматривается() {
        return (Boolean)this.dataTracker.get(LOOKS);
    }

    public void осматриваться() {
        this.осматриваетсяДо = this.age + 2;
        if (!((Boolean)this.dataTracker.get(LOOKS)).booleanValue()) {
            this.dataTracker.set(LOOKS, true);
        }
    }

    protected BodyControl createBodyControl() {
        return new BodyControl(this) {
            private final CompanionBodyYaw yaw = new CompanionBodyYaw();

            @Override
            public void tick() {
                BoryaEntity who = BoryaEntity.this;
                var result = yaw.tick(who.getX()-who.prevX, who.getZ()-who.prevZ, who.getYaw(), who.headYaw,
                        who.bodyYaw, who.getMaxHeadRotation(), who.getFirstPassenger() instanceof MobEntity, who.осматривается());
                who.bodyYaw = result.body();
                who.headYaw = result.head();
            }
        };
    }

    public float охотаСила() {
        return ((Float)this.dataTracker.get(HUNT)).floatValue();
    }

    public void охотаСила(float сила) {
        if (Math.abs(((Float)this.dataTracker.get(HUNT)).floatValue() - сила) >= 0.02f) {
            this.dataTracker.set(HUNT, Float.valueOf(сила));
        }
    }

    @Override
    public Bubble bubble() {
        return this.bubble;
    }

    public Said said() {
        return this.said;
    }

    public Met met() {
        return this.met;
    }

    public void присесть(boolean надо) {
        if (надо && !this.присел) {
            this.гдеПрисел = this.getPos();
        }
        this.присел = надо;
    }

    public void крадётся(boolean надо) {
        this.крадётся = надо;
    }

    @Override
    protected boolean присесть() {
        if (this.крадётся || this.постройки.присев() || (this.eyes != null && this.eyes.workCrouching())) {
            return true;
        }
        if (this.присел && this.гдеПрисел != null && this.getPos().squaredDistanceTo(this.гдеПрисел) > 0.25) {
            this.присел = false;
        }
        return this.присел;
    }

    public void велеть(Identifier вид) {
        this.велено = вид;
        this.веленоКогда = this.getWorld().getTime();
    }

    public Identifier велено() {
        Identifier вид = this.велено;
        this.велено = null;
        if (вид != null && this.getWorld().getTime() - this.веленоКогда > 100L) {
            return null;
        }
        return вид;
    }

    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(FACE, Eyes.начало());
        builder.add(SAYS, Bubble.начало());
        builder.add(VEIN, 0);
        builder.add(VEIN_HOLD, Float.valueOf(0.0f));
        builder.add(LIE, -1);
        builder.add(SHOWS, false);
        builder.add(SHOWN_OFFHAND, ItemStack.EMPTY);
        builder.add(HUNT, Float.valueOf(0.0f));
        builder.add(LOOKS, false);
        builder.add(TIGHT, false);
        builder.add(CATNIP_SCENE, 0);
    }

    UUID offlineSnapshotId;

    @Override
    public void tick() {
        if (!this.getWorld().isClient && OwnLoading.suspendIfOffline(this)) return;
        // Навыки у каждого хозяина свои: весь тик Бори читает и пишет только
        // его профиль (issue #11). У дикой Бори профиль общий.
        boolean сервер = !this.getWorld().isClient;
        if (сервер) {
            WorldSkills.под(this.хозяин);
        }
        try (var language = net.donila.friend.talk.Язык.scope(this)) {
            this.tickSelf();
            if (сервер && !this.isRemoved()) publishHandChange();
        }
        catch (RuntimeException fault) {
            this.сбойВТике(fault);
        }
        finally {
            if (сервер) {
                WorldSkills.назад();
            }
        }
    }

    /** Inventory slots and the world renderer share the real equipment slot.
     * Publish its final server state after behavior changes the tool, even if a
     * screen handler and vanilla equipment tracker updated at different phases. */
    private void publishHandChange() {
        ItemStack actual = this.getEquippedStack(EquipmentSlot.MAINHAND);
        if (ItemStack.areEqual(lastPublishedHand,actual)) return;
        lastPublishedHand=actual.copy();
        var viewers=net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(this);
        if (viewers.isEmpty()) return;
        var packet=handVisualPacket();
        for (ServerPlayerEntity player:viewers) player.networkHandler.sendPacket(packet);
    }

    private net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket handVisualPacket() {
        return new net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket(getId(),
                List.of(com.mojang.datafixers.util.Pair.of(EquipmentSlot.MAINHAND,
                        getEquippedStack(EquipmentSlot.MAINHAND).copy())));
    }

    public void syncHandVisual(ServerPlayerEntity player) {
        if (!this.getWorld().isClient && player.getWorld()==this.getWorld()
                && net.donila.friend.net.BoryaAccess.near(player,this))
            player.networkHandler.sendPacket(handVisualPacket());
    }

    private void tickSelf() {
        // Resolve an invalid dimension before vanilla calls mobTick and behavior mutates it.
        if (this.isRemoved() || this.неВСвоёмМире()) return;
        super.tick();
        if (this.isRemoved()) return;
        if (this.getWorld().isClient) catnipVisualClock.advance(catnipSceneTick());
        if (!this.getWorld().isClient) {
            reunion.tick(this);
            if (this.isRemoved()) return;
            sneakGreeting.tick(this);
            this.скукаТик();
            this.прогрессТик();
            if (this.age % 100 == 0) {
                this.применитьНавыки();
            }
        }
        if (!this.getWorld().isClient && this.age > this.осматриваетсяДо && ((Boolean)this.dataTracker.get(LOOKS)).booleanValue()) {
            this.dataTracker.set(LOOKS, false);
        }
        if (!this.getWorld().isClient && this.age % 5 == 0 && Теснота.узко(this.getWorld(), this.getBlockPos()) && Теснота.подЗемлёй(this.getWorld(), this.getBlockPos()) && this.getWorld().getClosestPlayer(this.getX(), this.getY(), this.getZ(), 8.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто)) != null) {
            this.теснотаДо = this.age + 40;
        }
        if (!this.getWorld().isClient) {
            boolean тесно = this.age < this.теснотаДо;
            if (тесно != ((Boolean)this.dataTracker.get(TIGHT)).booleanValue()) {
                // TIGHT зарегистрирован как BOOLEAN: писать сюда 1/0 нельзя —
                // это приводит к ClassCastException при чтении тесно().
                this.dataTracker.set(TIGHT, Boolean.valueOf(тесно));
            }
        }
        this.eyes.tick();
        this.bubble.tick();
        if (!this.getWorld().isClient && this.злится() && this.age % 100 == 0 && !this.bubble.говорит() && !this.isSleeping()) {
            this.вена(1.2f);
        }
        if (!this.getWorld().isClient) {
            long сейчас = this.getWorld().getTime();
            boolean злится = grievances.angry(сейчас) && this.isAlive() && !this.isSleeping() && !this.вОбмороке();
            Task дело = this.tasks.current();
            boolean важное = this.bubble.говорит() || дело instanceof Boom || дело instanceof Fear;
            this.eyes.злиться(злится ? (float)(grievances.until() - сейчас) / 20.0f : 0.0f, важное);
        }
        if (!this.getWorld().isClient && this.isAlive()) {
            OwnLoading.держать(this);
        }
        if (!this.getWorld().isClient && this.isLeashed()) {
            this.detachLeash(true, true);
        }
        if (!this.getWorld().isClient && this.isInPose(EntityPose.SLEEPING)) {
            this.setHeadYaw(this.bodyYaw);
            this.prevHeadYaw = this.headYaw;
            this.setPitch(0.0f);
            this.prevPitch = 0.0f;
        }
        if (!this.getWorld().isClient) {
            boolean горит;
            boolean bl = горит = this.isOnFire() && this.isAlive();
            if (горит && !this.горел) {
                this.загорелся();
            }
            this.горел = горит;
        }
        if (!this.getWorld().isClient) {
            ActionLog.тик(this);
        } else {
            ActionLog.тикКлиента(this);
        }
    }

    private void сбойВТике(RuntimeException fault) {
        if (this.age - this.сбойТик > 200) {
            this.сбойТик = this.age;
            McFriend.LOGGER.error("Боря: сбой в тике — пропустил тик, чтобы не уронить мир", (Throwable)fault);
        }
        if (!this.getWorld().isClient) {
            this.getNavigation().stop();
        }
    }

    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_CAT_HURT;
    }

    public void takeKnockback(double strength, double x, double z) {
        if (this.вЩитСейчас) {
            return;
        }
        super.takeKnockback(strength, x, z);
    }

    protected void playHurtSound(DamageSource damageSource) {
        if (this.вЩитСейчас) {
            return;
        }
        super.playHurtSound(damageSource);
    }

    public boolean shouldSpawnSprintingParticles() {
        return super.shouldSpawnSprintingParticles() && this.getVelocity().horizontalLength() > 0.1;
    }

    public boolean canBeLeashed() {
        return false;
    }

    public boolean щитМожно() {
        return this.getWorld().getTime() >= this.щитНельзяДо;
    }

    public boolean щитПоднят() {
        return this.isUsingItem() && this.getActiveItem().isOf(Items.SHIELD);
    }

    public void поднятьЩит() {
        if (this.щитПоднят() || !this.getOffHandStack().isOf(Items.SHIELD) || !this.щитМожно() || this.снаряжение.щитТолькоВзял(this)) {
            return;
        }
        if (this.isUsingItem()) {
            this.clearActiveItem();
        }
        this.setCurrentHand(Hand.OFF_HAND);
    }

    public void опуститьЩит() {
        if (this.щитПоднят()) {
            this.clearActiveItem();
        }
    }

    public String щитГде() {
        return this.щитГде;
    }

    public void setCurrentHand(Hand hand) {
        if (!this.getWorld().isClient && this.getWorld().getTime() == this.отпустилВ) {
            return;
        }
        super.setCurrentHand(hand);
        if (!this.getWorld().isClient && this.щитПоднят()) {
            this.щитГде = Откуда.где(BoryaEntity.class);
        }
    }

    public void clearActiveItem() {
        if (!this.getWorld().isClient && this.isUsingItem()) {
            this.отпустилВ = this.getWorld().getTime();
        }
        if (!this.getWorld().isClient && this.щитПоднят()) {
            this.щитГде = Откуда.где(BoryaEntity.class);
        }
        super.clearActiveItem();
    }

    @Override
    protected void дорогиНет(BlockPos куда) {
        ActionLog.дорогиНет(this, куда);
        if (pocketEscape != 0 && куда != null) {
            pocketFailedFrom = getBlockPos().toImmutable();
            pocketFailedGoal = куда.toImmutable();
            pocketFailedWorld = getWorld();
            pocketRetryAt = getWorld().getTime() + 40;
        }
    }

    public void damageShield(float amount) {
        if (!this.activeItemStack.isOf(Items.SHIELD) || amount < 3.0f) {
            return;
        }
        Hand рука = this.getActiveHand();
        this.activeItemStack.damage(1 + MathHelper.floor((float)amount), (LivingEntity)this, BoryaEntity.getSlotForHand((Hand)рука));
        if (this.activeItemStack.isEmpty()) {
            this.щитГде = "щит сломался";
            this.equipStack(рука == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            this.activeItemStack = ItemStack.EMPTY;
            this.playSound(SoundEvents.ITEM_SHIELD_BREAK, 0.8f, 0.8f + this.getWorld().random.nextFloat() * 0.4f);
            Remark.сказать(this, Lines.БОЙ_СЛОМАЛОСЬ, null, Set.of("щит"));
        }
    }

    protected void takeShieldHit(LivingEntity attacker) {
        super.takeShieldHit(attacker);
        if (attacker.disablesShield()) {
            this.щитНельзяДо = this.getWorld().getTime() + 100L;
            this.clearActiveItem();
            this.getWorld().sendEntityStatus((Entity)this, (byte)30);
        }
    }

    private void щитЗамедляет() {
        EntityAttributeInstance скорость = this.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (скорость == null || this.щитПоднят() == скорость.hasModifier(ЩИТ_МЕДЛЕННО)) {
            return;
        }
        if (this.щитПоднят()) {
            скорость.addTemporaryModifier(new EntityAttributeModifier(ЩИТ_МЕДЛЕННО, -0.8, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else {
            скорость.removeModifier(ЩИТ_МЕДЛЕННО);
        }
    }

    public boolean стрелаПопала(UUID стрела) {
        return this.стрелыВНего.contains(стрела);
    }

    public long взрывомВ() {
        return this.взрывомВ;
    }

    public boolean addStatusEffect(StatusEffectInstance effect, Entity source) {
        return super.addStatusEffect(BoryaEntity.слабее(effect), source);
    }

    private static StatusEffectInstance слабее(StatusEffectInstance эффект) {
        RegistryEntry<StatusEffect> что = эффект.getEffectType();
        if (((StatusEffect)что.value()).getCategory() != StatusEffectCategory.HARMFUL || ((StatusEffect)что.value()).isInstant() || эффект.isInfinite()) {
            return эффект;
        }
        return new StatusEffectInstance(что, Math.max(1, Math.round((float)эффект.getDuration() / 2.5f)), эффект.getAmplifier(), эффект.isAmbient(), эффект.shouldShowParticles(), эффект.shouldShowIcon());
    }

    public boolean неДоРазговоров() {
        return this.isOnFire() || this.getWorld().getTime() - this.больноВ < 60L;
    }

    private void загорелся() {
        boolean сказал = !this.isSleeping() && !this.вОбмороке() && Remark.сказать(this, Lines.ГОРИТ, null);
        McFriend.LOGGER.info("Боря: загорелся — {}", (сказал ? "фраза про огонь" : "молча"));
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public boolean damage(DamageSource source, float amount) {
        if (this.getWorld().isClient) return damageForOwner(source, amount);
        // Damage can occur outside our tick or during a different companion's tick.
        // Never consult or mutate the attacker's/outer owner's progression profile.
        WorldSkills.под(this.хозяин);
        try (var language = net.donila.friend.talk.Язык.scope(this)) {
            return damageForOwner(source, amount);
        } finally {
            WorldSkills.назад();
        }
    }

    private boolean damageForOwner(DamageSource source, float amount) {
        if (BoryaSkills.есть(BoryaSkills.ЗАЩИТА)) {
            amount *= 0.75f;
        }
        if (!this.getWorld().isClient && source.getAttacker() instanceof PlayerEntity && amount > 0.0f) {
            this.обидеть(0.5f + amount * 0.2f);
        }
        CreeperEntity крипер;
        PlayerEntity игрок;
        Entity entity;
        boolean больно;
        boolean щит;
        Entity entity2;
        if (source.isOf(DamageTypes.MAGIC) && source.getAttacker() == null && amount > 1.0f || source.isOf(DamageTypes.INDIRECT_MAGIC) && (source.getSource() instanceof PotionEntity || source.getSource() instanceof AreaEffectCloudEntity)) {
            amount /= 2.5f;
        }
        if (!this.getWorld().isClient && (entity2 = source.getSource()) instanceof PersistentProjectileEntity) {
            PersistentProjectileEntity стрела = (PersistentProjectileEntity)entity2;
            this.стрелыВНего.addLast(стрела.getUuid());
            while (this.стрелыВНего.size() > 8) {
                this.стрелыВНего.removeFirst();
            }
        }
        int щитТиков = (щит = this.щитПоднят()) ? this.getItemUseTime() : -1;
        boolean держит = this.isBlocking();
        boolean вЩит = !this.getWorld().isClient && this.blockedByShield(source);
        float было = this.getHealth();
        Vec3d ходДо = this.getVelocity();
        this.вЩитСейчас = вЩит && amount > 0.0f;
        try {
            больно = super.damage(source, amount);
        }
        finally {
            this.вЩитСейчас = false;
        }
        if (!this.getWorld().isClient && (entity = source.getAttacker()) instanceof PlayerEntity && !(игрок = (PlayerEntity)entity).isSpectator()) {
            this.толкнули(игрок);
        }
        if (вЩит && amount > 0.0f) {
            this.playSound(SoundEvents.ITEM_SHIELD_BLOCK, 1.0f, 0.8f + this.getWorld().random.nextFloat() * 0.4f);
        }
        if (больно && !this.getWorld().isClient && source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            this.взрывомВ = this.getWorld().getTime();
        }
        if (вЩит && source.getSource() instanceof PersistentProjectileEntity && this.getRandom().nextInt(3) == 0) {
            Remark.сказать(this, Lines.БОЙ_В_ЩИТ, this.tasks.current());
        }
        if (!(this.getWorld().isClient || !больно && !вЩит || source.getAttacker() == null && source.getSource() == null)) {
            ActionLog.поНему(this, source, было, щит, щитТиков, держит, вЩит, this.getVelocity().subtract(ходДо).horizontalLength());
        }
        if (больно && !this.getWorld().isClient) {
            this.eyes.ударили(source);
            this.больноВ = this.getWorld().getTime();
            this.присел = false;
            if (source.getAttacker() != null || source.getSource() != null) {
                this.bubble.замолчать();
                if (!Foe.ударНеСбивает(this) && !this.ударНеСбиваетДорогуДомой(source)) {
                    this.tasks.прервать(this, "ударили");
                }
            }
        }
        if (больно && !this.getWorld().isClient && source.isIn(DamageTypeTags.IS_EXPLOSION) && (entity = source.getAttacker()) instanceof CreeperEntity && Fight.ждалВзрыва((Entity)(крипер = (CreeperEntity)entity), this.getWorld().getTime())) {
            Fight.рванулЗадело(this);
        }
        return больно;
    }

    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (this.eyes == null) {
            return;
        }
        this.eyes.число(data);
        this.bubble.число(data);
    }

    public void onDataTrackerUpdate(List<DataTracker.SerializedEntry<?>> entries) {
        super.onDataTrackerUpdate(entries);
        if (this.eyes == null) {
            return;
        }
        this.eyes.числа(entries);
        this.bubble.числа(entries);
    }

    public Meters meters() {
        return this.meters;
    }

    public Tiredness усталость() {
        return this.усталость;
    }

    public TiredTalk обУсталости() {
        return this.обУсталости;
    }

    public boolean вОбмороке() {
        return this.tasks.current() instanceof Faint;
    }

    public boolean обморокСохранён() {
        return this.обморокСохранён;
    }

    public void обморокСохранён(boolean было) {
        this.обморокСохранён = было;
    }

    public net.donila.friend.task.ShelterMemory shelterMemory() { return shelterMemory; }

    public List<BlockPos> нораОткрыть() {
        return this.нораОткрыть;
    }

    public void нораОткрыть(List<BlockPos> что) {
        this.нораОткрыть = List.copyOf(что);
        if (что.isEmpty()) {
            this.shelterMemory.clear();
            this.нораСтоя = false;
            this.нораВход = List.of();
        }
    }

    public List<BlockPos> нораВход() {
        return this.нораВход;
    }

    public void нораВход(List<BlockPos> что) {
        this.нораВход = List.copyOf(что);
    }

    public boolean нораСтоя() {
        return this.нораСтоя;
    }

    public void нораСтоя(boolean стоя) {
        this.нораСтоя = стоя;
    }

    public BlockPos ждётНочиУ() {
        return this.ждётНочиУ;
    }

    public void ждётНочиУ(BlockPos кровать) {
        this.ждётНочиУ = кровать;
    }

    public long разбудилиВ() { return sleepMemory.wokeAt(); }
    public boolean разбудилиДоУтра() { return sleepMemory.untilMorning(); }
    public boolean разбудилиБезСил() { return sleepMemory.exhausted(); }
    public void разбудили(long когда, boolean доУтра, boolean безСил) { sleepMemory.wake(когда, доУтра, безСил); }
    public void разбудилиЗабыть() { sleepMemory.forgetWake(); }

    public boolean ворчать(Identifier вид, Set<String> есть, PlayerEntity кому) {
        if (!Remark.сказать(this, вид, this.ворчание, есть)) {
            return false;
        }
        this.ворчитНа = кому;
        return true;
    }

    public boolean ворчатьНеГлядя(Identifier вид) {
        this.ворчитНа = null;
        return Remark.сказать(this, вид, this.ворчание, Set.of());
    }

    public PlayerEntity ворчитНа() {
        return this.ворчитНа;
    }

    private void ворчит() {
        if (!(this.ворчитНа == null || this.bubble.моя(this.ворчание) && this.ворчитНа.isAlive() && this.ворчитНа.getWorld() == this.getWorld() && !((double)this.ворчитНа.distanceTo((Entity)this) > 16.0))) {
            this.ворчитНа = null;
        }
    }

    public int ударВоСне(long сейчас) { return sleepMemory.hit(сейчас); }
    public void ударыВоСнеЗабыть() { sleepMemory.forgetHits(); }

    public long обиделсяДо() { return grievances.until(); }
    public void обиделсяДо(long когда) { grievances.until(когда); }
    public void дуться(PlayerEntity на, long до) { grievances.sulk(на.getUuid(), до); }
    public boolean дуетсяНа(Entity кто) {
        return кто != null && кто.getUuid().equals(grievances.target(this.getWorld().getTime()));
    }
    public PlayerEntity дуетсяНаКого() {
        UUID target = grievances.target(this.getWorld().getTime());
        return target == null ? null : this.getWorld().getPlayerByUuid(target);
    }

    public void обиделсяЗаСтену(long когда) { grievances.anger(CompanionGrievances.Cause.WALL, когда); }
    public boolean злитсяЗаСтену() { return grievances.angryAt(CompanionGrievances.Cause.WALL, this.getWorld().getTime()); }

    public void обиделсяЗаДобычу(long когда) { grievances.anger(CompanionGrievances.Cause.MINING, когда); }
    public boolean злитсяЗаДобычу() { return grievances.angryAt(CompanionGrievances.Cause.MINING, this.getWorld().getTime()); }

    public void обиделсяЗаВоду(long когда) { grievances.anger(CompanionGrievances.Cause.WATER, когда); }
    public boolean злитсяЗаВоду() { return grievances.angryAt(CompanionGrievances.Cause.WATER, this.getWorld().getTime()); }

    public void обиделсяЗаПечку(long когда) { grievances.anger(CompanionGrievances.Cause.FURNACE, когда); }
    public boolean злитсяЗаПечку() { return grievances.angryAt(CompanionGrievances.Cause.FURNACE, this.getWorld().getTime()); }

    public PlayerEntity толкнул(long тиков) {
        if (this.толкнулКто == null || this.getWorld().getTime() - this.толкнулВ > тиков) {
            return null;
        }
        return this.getWorld().getPlayerByUuid(this.толкнулКто);
    }

    private void толкнули(PlayerEntity кто) {
        this.толкнулКто = кто.getUuid();
        this.толкнулВ = this.getWorld().getTime();
    }

    public void pushAwayFrom(Entity entity) {
        PlayerEntity игрок;
        if (!this.getWorld().isClient && entity instanceof PlayerEntity && !(игрок = (PlayerEntity)entity).isSpectator()) {
            this.толкнули(игрок);
        }
        super.pushAwayFrom(entity);
    }

    public void скажуКогдаПодойдёшь(Identifier вид, PlayerEntity кому, long помнитТиков) {
        this.подойдёшьВид = вид;
        this.подойдёшьКому = кому;
        this.подойдёшьДо = this.getWorld().getTime() + помнитТиков;
    }

    public Identifier скажуКогдаПодойдёшь() {
        return this.подойдёшьВид;
    }

    private void когдаПодойдёшь() {
        if (this.подойдёшьВид == null) {
            return;
        }
        PlayerEntity ты = this.подойдёшьКому;
        if (this.getWorld().getTime() > this.подойдёшьДо || !Threat.validCompanionRecipient(this, ты, -1.0)) {
            this.подойдёшьВид = null;
            this.подойдёшьКому = null;
            return;
        }
        if ((double)ты.distanceTo((Entity)this) > 5.0 || this.isSleeping() || this.вОбмороке() || this.bubble.говорит()) {
            return;
        }
        Identifier вид = this.подойдёшьВид;
        this.подойдёшьВид = null;
        this.подойдёшьКому = null;
        this.ворчать(вид, Set.of(), ты);
        McFriend.LOGGER.info("Боря: ты подошёл — «{}»", вид.getPath());
    }

    private void ворчаГлядит() {
        if (this.ворчитНа != null && this.bubble.чья() == this.ворчание && !this.isSleeping() && !this.вОбмороке() && this.eyes().кто() != this.ворчитНа) {
            this.eyes().оглянуться(this.ворчитНа.getEyePos(), 2);
        }
    }

    public void смотретьПокаГоворит(Vec3d куда, Object чья) {
        this.смотрюНа = куда;
        this.смотрюЧья = чья;
        this.смотрюЖдатьДо = this.getWorld().getTime() + 600L;
        this.смотрюНачал = false;
    }

    public Vec3d смотритПодРеплику() {
        return this.смотрюНа != null && this.bubble.чья() == this.смотрюЧья ? this.смотрюНа : null;
    }

    private void смотритПокаГоворит() {
        if (this.смотрюНа == null) {
            return;
        }
        if (this.bubble.чья() == this.смотрюЧья) {
            this.смотрюНачал = true;
            if (!this.isSleeping() && !this.вОбмороке()) {
                this.eyes().оглянуться(this.смотрюНа, 2);
            }
            return;
        }
        if (this.смотрюНачал || !this.bubble.моя(this.смотрюЧья) || this.getWorld().getTime() > this.смотрюЖдатьДо) {
            this.смотрюНа = null;
            this.смотрюЧья = null;
        }
    }

    public boolean ответить(Identifier вид, PlayerEntity кому) {
        return this.ответить(вид, кому, Set.of());
    }

    public boolean ответить(Identifier вид, PlayerEntity кому, Set<String> есть) {
        return this.ответить(вид, кому, есть, Map.of());
    }

    public boolean ответить(Identifier вид, PlayerEntity кому, Set<String> есть, Map<String,String> words) {
        Object знак = new Object();
        if (!Remark.сказать(this, вид, знак, есть, Set.of(), words)) {
            return false;
        }
        this.ответ = знак;
        this.отвечаю = кому;
        this.отвечаюС = -1L;
        this.отвечаюДоехал = -1L;
        this.отвечаюВ = this.getWorld().getTime();
        return true;
    }

    public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int interpolationSteps) {
        if (this.getWorld().isClient() && this.squaredDistanceTo(x, y, z) > 256.0) {
            this.setPosition(x, y, z);
            this.prevX = this.lastRenderX = x;
            this.prevY = this.lastRenderY = y;
            this.prevZ = this.lastRenderZ = z;
        }
        super.updateTrackedPositionAndAngles(x, y, z, yaw, pitch, interpolationSteps);
    }

    public boolean отвечает() {
        return this.отвечаю != null || this.тебеФраза != null && !this.опасно();
    }

    private boolean безДела() {
        Task дело = this.tasks.current();
        return дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle || дело instanceof УВхода || this.tasks.стоитЗаТобой(this);
    }

    public void тебеЗазвучала(Lines.Фраза фраза, Object чья) {
        if (this.getWorld().isClient() || фраза == null || this.isSleeping() || this.вОбмороке()) {
            return;
        }
        if (this.свойВзгляд(чья)) {
            return;
        }
        if (фраза.наВещи() || фраза.прячется() || фраза.храбрится() || фраза.подКровать() || фраза.пятится()) {
            return;
        }
        PlayerEntity ты = this.свойРядом(12.0);
        if (ты == null || ты.isSpectator()) {
            return;
        }
        this.тебеФраза = фраза;
        this.тебеКто = ты;
        this.тебеС = this.getWorld().getTime();
        this.тебеДоехал = -1L;
    }

    public boolean фразаТебе() {
        Object чья = this.bubble.чья();
        if (чья == null) {
            return false;
        }
        if (чья == this.ответ || чья == this.ворчание) {
            return true;
        }
        Lines.Фраза ф = this.bubble.фразаСейчас();
        return ф != null && ф.тебе();
    }

    public boolean тебяНеВидит(Object чья) {
        if (this.getWorld().isClient() || this.isSleeping() || this.вОбмороке() || this.дерётся || this.опасно() || this.tasks.current() instanceof Foe || чья instanceof Foe || чья instanceof Fight) {
            return false;
        }
        if (this.tasks.current() instanceof Замурован) {
            return false;
        }
        PlayerEntity ты = this.свойРядом(64.0);
        return ты != null && !ты.isSpectator() && !Sights.видитТебя((Entity)this, (Entity)ты);
    }

    private void тебеГлядит() {
        boolean хватит;
        if (this.тебеФраза == null) {
            return;
        }
        long сейчас = this.getWorld().getTime();
        PlayerEntity ты = this.тебеКто;
        if (this.bubble.фразаСейчас() != this.тебеФраза || !Threat.validCompanionRecipient(this, ты, -1.0) || this.isSleeping() || this.вОбмороке() || this.смотрюЧья != null && this.bubble.чья() == this.смотрюЧья) {
            this.тебеФраза = null;
            this.тебеКто = null;
            return;
        }
        if (this.дерётся || Foe.смотритНаЗлого(this)) {
            return;
        }
        double вбок = Gaze.вбокДо((MobEntity)this, ты.getEyePos());
        if (this.тебеДоехал < 0L && вбок <= (double)this.eyes().ходЗрачков()) {
            this.тебеДоехал = сейчас;
        }
        хватит = !this.безДела() && (this.тебеДоехал >= 0L ? сейчас - this.тебеДоехал >= 20L : сейчас - this.тебеС >= 40L);
        if (хватит) {
            this.тебеФраза = null;
            this.тебеКто = null;
            return;
        }
        if (this.опасно()) {
            if (вбок <= (double)this.eyes().ходЗрачков()) {
                this.eyes().оглянуться(ты.getEyePos(), 2);
            }
            return;
        }
        this.eyes().глядетьГоловой(ты.getEyePos(), 2);
    }

    public void послеДраки(PlayerEntity ты) {
        if (this.getWorld().isClient() || ты == null || this.isSleeping() || this.вОбмороке()) {
            return;
        }
        McFriend.LOGGER.info("Боря: после драки — гляжу на тебя");
        this.послеДракиКто = ты;
        this.послеДракиС = this.getWorld().getTime();
        this.послеДракиДоехал = -1L;
        this.послеДракиСказать = true;
    }

    public void пронесло() {
        this.пронеслоСказать = true;
    }

    private void послеДракиГлядит() {
        boolean хватит;
        PlayerEntity ты;
        if (this.пронеслоСказать && !Boom.смотритНаВзрыв(this)) {
            this.пронеслоСказать = false;
            if (!(this.isSleeping() || this.вОбмороке() || Remark.сказать(this, Lines.БОЙ_СПАССЯ, null))) {
                this.eyes().выходка(9, 1.0f);
            }
        }
        if ((ты = this.послеДракиКто) == null) {
            return;
        }
        long сейчас = this.getWorld().getTime();
        if (Boom.смотритНаВзрыв(this)) {
            this.послеДракиС = сейчас;
            this.послеДракиДоехал = -1L;
            return;
        }
        if (!Threat.validCompanionRecipient(this, ты, 24.0) || this.isSleeping() || this.вОбмороке()) {
            McFriend.LOGGER.info("Боря: после драки глядеть не вышло — {}", (!ты.isAlive() ? "тебя нет" : (this.isSleeping() ? "спит" : (this.вОбмороке() ? "в обмороке" : "ты далеко"))));
            this.послеДракиКто = null;
            return;
        }
        double вбок = Gaze.вбокДо((MobEntity)this, ты.getEyePos());
        if (this.послеДракиДоехал < 0L && вбок <= (double)this.eyes().ходЗрачков()) {
            this.послеДракиДоехал = сейчас;
            if (this.послеДракиСказать) {
                this.послеДракиСказать = false;
                Remark.сказать(this, Lines.БОЙ_СПАССЯ, null);
            }
        }
        хватит = this.послеДракиДоехал >= 0L ? сейчас - this.послеДракиДоехал >= 30L : сейчас - this.послеДракиС >= 60L;
        if (хватит) {
            this.послеДракиКто = null;
            return;
        }
        this.eyes().оглянуться(ты.getEyePos(), 2);
    }

    private boolean свойВзгляд(Object чья) {
        return чья != null && (чья == this.ответ || чья == this.ворчание || чья == this.смотрюЧья);
    }

    public boolean стеречьМожно() {
        return !(this.isSleeping() || this.вОбмороке() || this.опасно() || this.тебеФраза != null || this.отвечаю != null && this.отвечаюС >= 0L || this.смотрюЧья != null && this.bubble.чья() == this.смотрюЧья);
    }

    public String почемуНеСтеречь() {
        if (this.isSleeping()) {
            return "спит";
        }
        if (this.вОбмороке()) {
            return "в обмороке";
        }
        if (this.опасно()) {
            return this.удирает ? "удирает" : "опасно";
        }
        if (this.тебеФраза != null) {
            return "фраза тебе";
        }
        if (this.отвечаю != null && this.отвечаюС >= 0L) {
            return "отвечает тебе";
        }
        return this.смотрюЧья != null && this.bubble.чья() == this.смотрюЧья ? "смотрит, пока говорит" : "";
    }

    private boolean опасно() {
        Task дело = this.tasks.current();
        return дело instanceof Fear || дело instanceof Ashore || дело instanceof Boom || дело instanceof Faint || this.удирает || this.isOnFire() || this.isInLava();
    }

    private boolean стоитГлядя() {
        if (this.tasks.ведётВТоннеле(this)) {
            return false;
        }
        boolean глядит = this.тебеФраза != null || this.отвечаю != null && this.отвечаюС >= 0L || this.послеДракиКто != null;
        return глядит && !this.дерётся && !this.опасно() && this.isOnGround() && !this.isTouchingWater() && !this.isClimbing();
    }

    private void отвечаетГлядя() {
        boolean хватит;
        boolean ждёт;
        boolean звучит;
        if (this.отвечаю == null) {
            return;
        }
        long сейчас = this.getWorld().getTime();
        boolean bl = звучит = this.bubble.чья() == this.ответ;
        if (звучит && this.отвечаюС < 0L) {
            this.отвечаюС = сейчас;
        }
        if (звучит && this.отвечаюДоехал < 0L && Gaze.вбокДо((MobEntity)this, this.отвечаю.getEyePos()) <= (double)this.eyes().ходЗрачков()) {
            this.отвечаюДоехал = сейчас;
        }
        boolean bl2 = ждёт = this.отвечаюС < 0L && this.bubble.моя(this.ответ) && сейчас - this.отвечаюВ <= 200L;
        хватит = !this.безДела() && (this.отвечаюДоехал >= 0L ? сейчас - this.отвечаюДоехал >= 20L : сейчас - this.отвечаюС >= 40L);
        if (!ждёт && (!звучит || хватит) || !this.отвечаю.isAlive() || this.отвечаю.isRemoved() || this.отвечаю.isSpectator() || this.отвечаю.getWorld() != this.getWorld() || this.isSleeping() || this.вОбмороке()) {
            this.отвечаю = null;
            return;
        }
        if (звучит && !this.дерётся && !Foe.смотритНаЗлого(this)) {
            this.eyes().глядетьГоловой(this.отвечаю.getEyePos(), 2);
        }
    }

    public Броски броски() {
        return this.броски;
    }

    public boolean цветокМусор(ItemEntity e) {
        return this.броски.мусор(e);
    }

    public Boolean судилПодарок(ItemEntity e) {
        return this.броски.судил(e);
    }

    public ItemEntity брошеноМне() {
        return this.броски.ближнийПодарок(this, s -> true);
    }

    public ItemEntity брошеноМне(Predicate<ItemStack> какой) {
        return this.броски.ближнийПодарок(this, какой);
    }

    private void глядетьНаБросок() {
        ItemEntity e = this.броски.глядеть(this.getWorld().getTime());
        if (!(e == null || this.isSleeping() || this.вОбмороке() || this.дерётся)) {
            this.eyes().оглянуться(e.getPos().add(0.0, 0.2, 0.0), 2);
        }
    }

    public void датьСдачи(PlayerEntity кому) {
        this.сдачиКому = кому;
        this.сдачиВ = this.getWorld().getTime();
    }

    public boolean сдачиЖдут() {
        return this.сдачиКому != null;
    }

    public PlayerEntity сдачиКому() {
        return this.сдачиКому;
    }

    public boolean сдачиДогоняет() {
        return this.сдачиКому != null && this.сдачиДогоняетС >= 0L;
    }

    public boolean злится() {
        return grievances.angry(this.getWorld().getTime());
    }

    public BlockPos замуровал() {
        return this.замуровал;
    }

    public UUID замуровалКто() {
        return this.замуровалКто;
    }

    public void замуровал(BlockPos блок, UUID кто) {
        this.замуровал = блок;
        this.замуровалКто = кто;
    }

    public boolean злитсяМолчит(Object чья) {
        return this.злится() && чья != this.ворчание;
    }

    public void вена(float секунд) {
        if (this.getWorld().isClient) {
            return;
        }
        this.dataTracker.set(VEIN_HOLD, Float.valueOf(Math.max(1.2f, секунд)));
        this.dataTracker.set(VEIN, ((Integer)this.dataTracker.get(VEIN) + 1));
    }

    public int венаНомер() {
        return (Integer)this.dataTracker.get(VEIN);
    }

    public float венаМасштаб() {
        int номер = (Integer)this.dataTracker.get(VEIN);
        if (this.венаЗнал < 0) {
            this.венаЗнал = номер;
            return 0.0f;
        }
        if (номер != this.венаЗнал) {
            this.венаЗнал = номер;
            this.венаС = System.nanoTime();
            this.венаДержит = ((Float)this.dataTracker.get(VEIN_HOLD)).floatValue();
        }
        if (this.венаС == 0L) {
            return 0.0f;
        }
        double прошло = (double)(System.nanoTime() - this.венаС) / 1.0E9;
        if (прошло >= (double)(this.венаДержит + 0.2f)) {
            return 0.0f;
        }
        float масштаб = 1.0f;
        if (прошло < (double)1.2f) {
            double доля = прошло % (double)0.4f / (double)0.4f;
            масштаб += 0.25f * (float)Math.sin(доля * Math.PI);
        }
        if (прошло > (double)this.венаДержит) {
            масштаб *= (float)(1.0 - (прошло - (double)this.венаДержит) / (double)0.2f);
        }
        return масштаб;
    }

    public void sleep(BlockPos pos) {
        if (!(this.getWorld() instanceof ServerWorld world) || !net.donila.friend.home.BedTransfer.canSleep(this, world, pos)) return;
        this.вКровать = true;
        try {
            super.sleep(pos);
        }
        finally {
            this.вКровать = false;
        }
    }

    public void setPose(EntityPose pose) {
        super.setPose(pose);
        if (this.getWorld().isClient) {
            return;
        }
        if (pose != EntityPose.SLEEPING) {
            this.dataTracker.set(LIE, -1);
        } else if (!this.вКровать && this.getSleepingPosition().isEmpty() && (Integer)this.dataTracker.get(LIE) < 0) {
            this.dataTracker.set(LIE, this.лечьКуда().getHorizontal());
        }
    }

    public Direction getSleepingDirection() {
        Direction кровать = super.getSleepingDirection();
        if (кровать != null || !this.isInPose(EntityPose.SLEEPING) || this.getSleepingPosition().isPresent()) {
            return кровать;
        }
        int куда = (Integer)this.dataTracker.get(LIE);
        return куда >= 0 ? Direction.fromHorizontal((int)куда) : null;
    }

    private Direction лечьКуда() {
        Direction лицом = Direction.fromRotation((double)this.bodyYaw);
        Direction[] порядок = new Direction[]{лицом, лицом.getOpposite(), лицом.rotateYClockwise(), лицом.rotateYCounterclockwise()};
        Vec3d тут = this.getPos();
        Vec3d середина = new Vec3d(Math.floor(тут.x) + 0.5, тут.y, Math.floor(тут.z) + 0.5);
        for (double уши : new double[]{0.0, 0.1}) {
            for (Vec3d где : new Vec3d[]{тут, середина}) {
                for (Direction куда : порядок) {
                    if (!this.getWorld().isSpaceEmpty((Entity)this, this.лёжаТело(где, куда, уши))) continue;
                    if (где != тут) {
                        this.setPosition(где.x, где.y, где.z);
                        McFriend.LOGGER.info("Боря: лёг — сдвинулся на середину клетки");
                    }
                    return куда;
                }
            }
        }
        Direction лучше = лицом;
        int меньше = Integer.MAX_VALUE;
        for (Direction куда : порядок) {
            int упёрся = 0;
            for (VoxelShape форма : this.getWorld().getBlockCollisions((Entity)this, this.лёжаТело(тут, куда, 0.1))) {
                if (форма.isEmpty()) continue;
                ++упёрся;
            }
            if (упёрся >= меньше) continue;
            меньше = упёрся;
            лучше = куда;
        }
        McFriend.LOGGER.info("Боря: лёг — тесно со всех сторон, головой на {} (упёрся в {})", лучше.getName(), меньше);
        return лучше;
    }

    private Box лёжаТело(Vec3d где, Direction куда, double уши) {
        double назад = (double)this.getEyeHeight(EntityPose.STANDING) - 0.1;
        double от = -назад + 0.05;
        double до = 2.0 - назад - уши;
        double x1 = где.x + (double)куда.getOffsetX() * от;
        double x2 = где.x + (double)куда.getOffsetX() * до;
        double z1 = где.z + (double)куда.getOffsetZ() * от;
        double z2 = где.z + (double)куда.getOffsetZ() * до;
        if (куда.getAxis() == Direction.Axis.X) {
            z1 = где.z - 0.35;
            z2 = где.z + 0.35;
        } else {
            x1 = где.x - 0.35;
            x2 = где.x + 0.35;
        }
        return new Box(Math.min(x1, x2), где.y + 0.1, Math.min(z1, z2), Math.max(x1, x2), где.y + 0.25, Math.max(z1, z2));
    }

    public Object ворчание() {
        return this.ворчание;
    }

    public boolean злойОтказал() {
        return this.getWorld().getTime() < this.злойОтказалДо;
    }

    public void злойОтказал(long до) {
        this.злойОтказалДо = до;
    }

    private void сдачи() {
        boolean ранил;
        if (this.сдачиКому == null) {
            return;
        }
        long прошло = this.getWorld().getTime() - this.сдачиВ;
        if (прошло < 6L || this.bubble.моя(this.ворчание) && прошло < 160L) {
            return;
        }
        Object чья = this.bubble.чья();
        if (чья != null && чья != this.ворчание || this.вОбмороке() || this.isSleeping()) {
            this.сдачиКому = null;
            this.сдачиДогоняетС = -1L;
            McFriend.LOGGER.info("Боря: сдачи — не стал: «Ах так?!» оборвали или упал");
            return;
        }
        PlayerEntity кому = this.сдачиКому;
        if (!кому.isAlive() || кому.isRemoved() || кому.isSpectator() || кому.getWorld() != this.getWorld()) {
            this.сдачиКому = null;
            this.сдачиДогоняетС = -1L;
            return;
        }
        double даль = кому.distanceTo((Entity)this);
        if (даль > 3.5 || !this.canSee(кому)) {
            long сейчас = this.getWorld().getTime();
            if (this.сдачиДогоняетС < 0L) {
                this.сдачиДогоняетС = сейчас;
            }
            if (даль > 16.0 || сейчас - this.сдачиДогоняетС > 200L) {
                this.сдачиКому = null;
                this.сдачиДогоняетС = -1L;
                this.скажуКогдаПодойдёшь(Lines.НЕ_ДОГНАЛ, кому, 2400L);
                McFriend.LOGGER.info("Боря: сдачи — не догнал ({} бл)", String.format(Locale.ROOT, "%.1f", даль));
            }
            return;
        }
        this.сдачиКому = null;
        this.сдачиДогоняетС = -1L;
        Gaze.глазами(this, (Entity)кому);
        this.swingHand(Hand.MAIN_HAND);
        float урон = BoryaSkills.есть(BoryaSkills.СИЛА) ? 2.0f : 1.0f;
        boolean bl = ранил = кому.getHealth() > 2.0f && кому.damage(this.сдачиУдар(), урон);
        if (!ранил) {
            кому.takeKnockback(0.4, this.getX() - кому.getX(), this.getZ() - кому.getZ());
            кому.velocityModified = true;
        }
        McFriend.LOGGER.info("Боря: третий удар во сне — дал сдачи{}", (ранил ? "" : " (толчком, без урона)"));
    }

    private DamageSource сдачиУдар() {
        return this.getWorld().getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).getEntry(СДАЧИ_ВИД).map(вид -> new DamageSource(вид, this)).orElseGet(() -> this.getDamageSources().mobAttack((LivingEntity)this));
    }

    @Override
    protected boolean безСознания() {
        return Faint.лежит(this) || this.погиб || Foe.лежит(this);
    }

    public boolean погиб() {
        return this.погиб;
    }

    public Проводить проводить() {
        return this.проводить;
    }

    public void проводить(Проводить как) {
        this.проводить = как;
        this.ответПроводить = "";
    }

    public String ответПроводить() {
        return this.ответПроводить;
    }

    public void ответПроводить(String ответ) {
        this.ответПроводить = ответ;
    }

    public boolean отказалиПроводить() {
        return this.отказалиПроводить;
    }

    public void отказалиПроводить(boolean было) {
        this.отказалиПроводить = было;
    }

    public Снаряжение снаряжение() {
        return this.снаряжение;
    }

    public ПодЗемлёй подЗемлёй() {
        return this.подЗемлёй;
    }

    public Кирка кирка() {
        return this.кирка;
    }

    public Постройки постройки() {
        return this.постройки;
    }

    public ДругойМир другойМир() {
        return this.другойМир;
    }

    public void смотретьДальше(Vec3d куда, Object чья) {
        if (this.смотрюЧья == чья && this.смотрюНа != null) {
            this.смотрюНа = куда;
        }
    }

    public boolean occludeVibrationSignals() {
        return true;
    }

    public boolean canUsePortals(boolean allowVehicles) {
        return false;
    }

    public boolean canTeleportBetween(World from, World to) {
        return ДругойМир.верхний(to) || this.другойМир.netherJourney().authorizesWorld(to);
    }

    public Entity teleportTo(TeleportTarget teleportTarget) {
        if (this.другойМир.netherJourney().authorizes(teleportTarget)) return super.teleportTo(teleportTarget);
        if (netherExpedition() && teleportTarget.world() != this.getWorld()) return null;
        if (!ДругойМир.верхний((World)teleportTarget.world())) {
            McFriend.LOGGER.info("Боря: в {} меня не перенести — порталы и переносы в другой мир на меня не работают", teleportTarget.world().getRegistryKey().getValue().getPath());
            return null;
        }
        return super.teleportTo(teleportTarget);
    }

    private boolean неВСвоёмМире() {
        ServerWorld мир;
        World world = this.getWorld();
        if (!(world instanceof ServerWorld) || netherExpedition() || ДругойМир.верхний((World)(мир = (ServerWorld)world))) {
            return false;
        }
        if (!this.изЗаписи) {
            McFriend.LOGGER.info("Боря: появиться в {} не могу — только в обычном мире", мир.getRegistryKey().getValue().getPath());
            this.discard();
            return true;
        }
        ServerWorld верх = мир.getServer().getOverworld();
        HomeMemory.Дом дом = this.дом().дом();
        BlockPos куда = дом != null ? BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z()) : верх.getSpawnPos();
        верх.getChunk(куда);
        int y = верх.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, куда.getX(), куда.getZ());
        McFriend.LOGGER.info("Боря: я в {} — назад в обычный мир, {}", мир.getRegistryKey().getValue().getPath(), куда.toShortString());
        this.teleportTo(new TeleportTarget(верх, new Vec3d((double)куда.getX() + 0.5, дом != null ? (double)куда.getY() : (double)y, (double)куда.getZ() + 0.5), Vec3d.ZERO, this.getYaw(), this.getPitch(), TeleportTarget.NO_OP));
        return true;
    }

    @Override
    protected boolean тихоИдёт() {
        return this.постройки.тьма();
    }

    public Инвентарь инвентарь() {
        return this.инвентарь;
    }

    public ЗапасБлоков запасБлоков() {
        return this.запасБлоков;
    }

    public net.donila.friend.build.Стройки стройки() {
        return this.стройки;
    }

    public net.donila.friend.task.ЗаказДобычи заказДобычи() {
        return this.заказДобычи;
    }

    public ЗапасДерева запасДерева() {
        return this.запасДерева;
    }

    public ЗапасЖелеза запасЖелеза() {
        return this.запасЖелеза;
    }

    public Роща роща() {
        return this.роща;
    }

    public void damageArmor(DamageSource source, float amount) {
        this.damageEquipment(source, amount, new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD});
    }

    public void sendEquipmentBreakStatus(Item item, EquipmentSlot slot) {
        super.sendEquipmentBreakStatus(item, slot);
        if (!this.getWorld().isClient && slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            McFriend.LOGGER.info("Боря: сломалась броня — {}", item);
            Remark.сказать(this, Lines.БОЙ_СЛОМАЛОСЬ, null, Set.of("броня"));
            Снаряжение.надеть(this);
        }
        if (!this.getWorld().isClient && slot == EquipmentSlot.MAINHAND) {
            this.кирка.сломалась(this, item);
        }
    }

    public boolean дерётсяСейчас() {
        return this.дерётся;
    }

    public void дерётся(boolean да) {
        this.дерётся = да;
    }

    public boolean бросили() {
        return this.бросили;
    }

    public void бросили(boolean было) {
        this.бросили = было;
    }

    private void ждётОтвета() {
        if (this.age % 40 != 0) {
            return;
        }
        boolean ждёт = Wheel.ждётОтвета(this);
        if (!(ждёт || (FightProgress.естьНаЧтоПотратить() || net.donila.friend.skills.MineProgress.естьНаЧтоПотратить() || BoryaProgress.естьНаЧтоПотратить()) && this.age >= this.уровеньПоказанДо)) {
            return;
        }
        PlayerEntity ты = this.свойРядом(32.0);
        if (ты instanceof ServerPlayerEntity) {
            ServerPlayerEntity игрок = (ServerPlayerEntity)ты;
            игрок.sendMessage((Text)(ждёт ? Text.translatable((String)"mcfriend.wheel.waiting", (Object[])new Object[]{Text.keybind((String)"key.mcfriend.wheel")}) : Text.translatable((String)"mcfriend.fight.points")), true);
        }
    }

    private void очкоБори() {
        World world = this.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        BoryaProgress.боряЕсть(мир);
        if (this.age % 20 != 0 || мир.getPlayers().stream().noneMatch(игрок -> (double)игрок.distanceTo((Entity)this) <= 32.0)) {
            return;
        }
        int очко = BoryaProgress.новоеОчко();
        if (очко <= 0) {
            return;
        }
        if (!BoryaProgress.естьНаЧтоПотратить()) {
            McFriend.LOGGER.info("Боря: новое очко ветки Бори, заработано {}, неистрачено {} — потратить не на что, молчу", очко, BoryaProgress.очки());
            return;
        }
        McFriend.LOGGER.info("Боря: новое очко ветки Бори, заработано {}, неистрачено {}", очко, BoryaProgress.очки());
        мир.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0, this.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
        this.показалУровень();
        for (PlayerEntity игрок2 : мир.getPlayers()) {
            if (!((double)игрок2.distanceTo((Entity)this) <= 32.0)) continue;
            net.donila.friend.skills.BranchPoints.notifyPoint(игрок2, "borya", 1);
        }
    }

    public void показалУровень() {
        this.уровеньПоказанДо = this.age + 60;
    }

    public boolean ранен() {
        return this.getHealth() < this.getMaxHealth() / 2.0f;
    }

    private void лечиться() {
        if (this.погиб || !this.isAlive() || this.isSleeping() || this.вОбмороке() || this.getHealth() >= this.getMaxHealth() || this.meters.value("сытость") < 5.0) {
            return;
        }
        if (this.getWorld().getTime() - this.пострадалВ >= 200L && this.age % 80 == 0) {
            this.heal(1.0f);
        }
    }

    protected void applyDamage(DamageSource source, float amount) {
        if (source.getAttacker() instanceof PlayerEntity) {
            return;
        }
        float было = this.getHealth();
        super.applyDamage(source, amount);
        if (this.getHealth() < было) {
            this.пострадалВ = this.getWorld().getTime();
        }
    }

    @Override
    protected void dropEquipment(ServerWorld world, DamageSource source, boolean causedByPlayer) {
        super.dropEquipment(world, source, causedByPlayer);
        this.снаряжение.dropPendingReturns(this);
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (this.getWorld().isClient || damageSource.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // Настоящая смерть (например, /kill): снимаем запись хозяина, чтобы
            // яйцо снова могло призвать Борю, а не писало «Боря уже с тобой».
            if (!this.getWorld().isClient) {
                this.снаряжение.dropPendingReturns(this);
                Появление.забыть(this);
            }
            super.onDeath(damageSource);
            return;
        }
        this.setHealth(1.0f);
        if (!this.погиб) {
            this.погибнуть();
        }
    }

    private void погибнуть() {
        this.погиб = true;
        Text причина = this.getDamageTracker().getDeathMessage();
        BlockPos где = this.getBlockPos();
        this.bubble.замолчать();
        this.tasks.прервать(this, "здоровье кончилось");
        this.stop();
        this.diary.write(this.getWorld().getTime(), ПОГИБ, "упал без сознания", "", 1, ПОГИБ, причина.getString());
        World world = this.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            мир.getServer().getPlayerManager().broadcast((Text)Text.translatable((String)"mcfriend.fell", (Object[])new Object[]{причина, где.getX(), где.getY(), где.getZ()}), false);
        }
        McFriend.LOGGER.info("Боря: ЗДОРОВЬЕ КОНЧИЛОСЬ — без сознания, {} ({})", где.toShortString(), причина.getString());
    }

    public void очнуться() {
        if (!this.погиб) {
            return;
        }
        this.погиб = false;
        this.setHealth(this.getMaxHealth());
        this.пострадалВ = -4611686018427387904L;
        this.extinguish();
        // Если Боря упал в лаву, одно «очнись» раньше не помогало: он вставал
        // в тот же огонь и снова терял сознание, приходилось повторять 4–5 раз.
        // Вытаскиваем его на ближайшее безопасное место.
        if (this.isInLava() || this.isOnFire()) {
            this.выбратьсяИзОгня();
        }
        McFriend.LOGGER.info("Боря: очнулся (/боря очнись)");
    }

    private void выбратьсяИзОгня() {
        World world = this.getWorld();
        BlockPos base = this.getBlockPos();
        for (int r = 0; r <= 8; ++r) {
            for (int dx = -r; dx <= r; ++dx) {
                for (int dz = -r; dz <= r; ++dz) {
                    if (r > 0 && Math.abs(dx) != r && Math.abs(dz) != r) {
                        continue;
                    }
                    for (int dy = -2; dy <= 6; ++dy) {
                        BlockPos где = base.add(dx, dy, dz);
                        if (!world.isAir(где) || !world.isAir(где.up())) {
                            continue;
                        }
                        if (!world.getFluidState(где).isEmpty()
                                || world.getBlockState(где.down()).getFluidState().isIn(FluidTags.LAVA)) {
                            continue;
                        }
                        this.requestTeleport((double)где.getX() + 0.5, где.getY(), (double)где.getZ() + 0.5);
                        this.setVelocity(Vec3d.ZERO);
                        this.onLanding();
                        McFriend.LOGGER.info("Боря: очнулся в огне — выбрался в {}", где.toShortString());
                        return;
                    }
                }
            }
        }
    }

    public boolean isInvulnerableTo(DamageSource damageSource) {
        return this.погиб && !damageSource.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(damageSource);
    }

    public boolean canTakeDamage() {
        return !this.погиб && super.canTakeDamage();
    }

    public Notes notes() {
        return this.notes;
    }

    public net.donila.friend.task.MineThreatMemory mineThreatMemory() {
        mineThreatMemory.bind(this.getWorld());
        return mineThreatMemory;
    }

    public Enemies враги() {
        return this.враги;
    }

    public Ears уши() {
        return (Ears)this.уши.getListener();
    }

    public Watched watched() {
        return this.watched;
    }

    public HomeMemory дом() {
        return this.дом;
    }

    public BoryaBed кровать() {
        return this.кровать;
    }

    public HomeEvents событияДома() {
        return this.событияДома;
    }

    public Water вода() {
        return this.вода;
    }

    public Разлука разлука() {
        return this.разлука;
    }

    public ДолгийБег долгийБег() {
        return this.долгийБег;
    }

    public Ценности ценности() {
        return this.ценности;
    }

    public Голод голод() {
        return this.голод;
    }

    public Цветы цветы() {
        return this.цветы;
    }

    public Рыба рыба() {
        return this.рыба;
    }

    public boolean isLeftHanded() {
        return false;
    }

    public Шахта шахта() {
        return this.шахта;
    }

    public СвояШахта свояШахта() {
        return this.свояШахта;
    }

    public boolean заМнойДалеко() {
        return this.заМнойДалеко;
    }

    public void заМнойДалекоСразу() {
        this.заМнойДалекоПроверить();
    }

    private void тыБылЗаписать() {
        PlayerEntity ты = this.свойРядом(-1.0);
        if (ты == null) {
            this.тыБыл.clear();
            this.тыБылКто = null;
            return;
        }
        if (!ты.getUuid().equals(this.тыБылКто)) {
            this.тыБыл.clear();
            this.тыБылКто = ты.getUuid();
        }
        this.тыБыл.addLast(ты.getPos());
        while (this.тыБыл.size() > 6) {
            this.тыБыл.removeFirst();
        }
    }

    public boolean тыОстановился() {
        if (this.тыБыл.size() < 6) {
            return false;
        }
        Vec3d было = this.тыБыл.peekFirst();
        Vec3d стало = this.тыБыл.peekLast();
        return Math.hypot(стало.x - было.x, стало.z - было.z) < 10.0;
    }

    private void заМнойДалекоПроверить() {
        World world = this.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        HomeMemory.Дом дом = this.дом.дом();
        boolean кнопка = this.switched(ЗА_МНОЙ) || this.дрова != null && this.дрова.заМной || foodRequest.followingRequest();
        PlayerEntity ты = this.свойРядом(-1.0);
        if (дом == null || !кнопка || ты == null) {
            if (this.заМнойДалеко) {
                this.заМнойДалеко = false;
                McFriend.LOGGER.info("Боря: кнопка «Иди за мной» далеко от дома больше не заперта — {}", (дом == null ? "дома нет" : (!кнопка ? "кнопка выключена" : "тебя в этом мире нет")));
            }
            return;
        }
        double ты_ = Math.hypot(ты.getX() - дом.x(), ты.getZ() - дом.z());
        double он = Math.hypot(this.getX() - дом.x(), this.getZ() - дом.z());
        if (!this.заМнойДалеко && ты_ > 100.0 && он > 100.0) {
            this.заМнойДалеко = true;
            McFriend.LOGGER.info("Боря: мы с кнопкой далеко от дома (ты в {} бл, я в {} бл) — «Иди за мной» заперта, пока оба не вернёмся к дому", String.format(Locale.ROOT, "%.0f", ты_), String.format(Locale.ROOT, "%.0f", он));
        } else if (this.заМнойДалеко && ты_ <= 32.0 && он <= 32.0) {
            this.заМнойДалеко = false;
            McFriend.LOGGER.info("Боря: мы оба у дома — «Иди за мной» снова можно выключить");
        }
    }

    public Weather погода() {
        return this.погода;
    }

    public Shelter укрытие() {
        return this.укрытие;
    }

    public RainTalk оДожде() {
        return this.оДожде;
    }

    public void updateEventHandler(BiConsumer<EntityGameEventHandler<?>, ServerWorld> callback) {
        World world = this.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            callback.accept(this.уши, мир);
        }
    }

    public Diary diary() {
        return this.diary;
    }

    @Override
    protected void given(PlayerEntity who, ItemStack what) {
        super.given(who, what);
        this.noteGift(what, who);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        return ActionResult.PASS;
    }

    private void gather() {
        if (this.isInPose(EntityPose.SLEEPING)) {
            return;
        }
        if (reunionApproaching() || !pickups.due()) return;
        double reach = Settings.get().pickupReach();
        Box коробка = this.getBoundingBox().expand(reach, 0.5, reach);
        Predicate<ItemEntity> берёт = Drops.ОТЛЕЖАВШЕЕСЯ.and(лежит -> Drops.availableTo(this, лежит)).and(лежит -> this.проситДело((ItemEntity)лежит) || Drops.ownMiningDrop(this, лежит) && this.canSee(лежит) || Drops.notFrom((Entity)this).test((ItemEntity)лежит) && (BoryaEntity.брошеноТобой(лежит) && !this.цветокМусор((ItemEntity)лежит) && !this.броски.ждётСуда((ItemEntity)лежит) && !ПодЗемлёй.лишнийКамень(this, лежит) || this.хочетПоднять((ItemEntity)лежит)));
        for (Drops.Taken taken : Drops.gather((LivingEntity)this, коробка, this::stow, берёт)) {
            this.взял(taken);
        }
        this.инвентарь.подбор(this, коробка, берёт);
    }

    private void взял(Drops.Taken taken) {
        long когда = this.getWorld().getTime();
        if (taken.ownOre()) this.кирка().добыл(taken.what().getItem(), taken.what().getCount());
        this.noteGift(taken.what(), taken.from());
        reunion.gift(this, taken);
        pickups.record(taken, когда);
        this.цветы.подобрал(this, taken);
        this.подЗемлёй.подобрал(this, taken);
        this.рыба.подобрал(this, taken);
        this.снаряжение.инструменты().подобрал(this, taken);
        this.ценности.подобрал(this, taken);
    }

    public boolean притянуть(ItemEntity лежит) {
        boolean взял = false;
        for (Drops.Taken taken : Drops.gather((LivingEntity)this, лежит.getBoundingBox(), this::stow, Drops.ОТЛЕЖАВШЕЕСЯ.and(e -> e == лежит))) {
            this.взял(taken);
            взял = true;
        }
        return взял;
    }

    private boolean хочетПоднять(ItemEntity item) { return pickups.wants(item, this.getWorld().getTime()); }
    private static boolean брошеноТобой(ItemEntity item) { return item.getOwner() instanceof PlayerEntity; }
    private boolean проситДело(ItemEntity item) { return pickups.wantsReturn(item, this.getWorld().getTime()); }
    public void хочу(String зачем, Predicate<ItemEntity> что, long до) { pickups.want(зачем, что, до); }
    public void неХочу(String зачем) { pickups.cancel(зачем); }

    public UUID найдиЕды() { return foodRequest.owner(); }
    public long найдиЕдыС() { return foodRequest.since(); }
    public boolean найдиЕдыЗаМной() { return foodRequest.follow(); }
    public void найдиЕды(UUID кому, long с, boolean заМной) {
        if (кому != null && this.хозяин != null && !this.хозяин.equals(кому)) return;
        foodRequest.set(кому, с, заМной);
    }
    public boolean найдиЕдыПозвал() { return foodRequest.called(); }
    public void найдиЕдыПозвать() { foodRequest.call(); }

    public Request дрова() {
        return this.дрова;
    }

    public void дрова(Request просьба) {
        this.дрова = просьба;
    }

    public long помощьНеНадо() {
        return this.помощьНеНадо;
    }

    public void помощьНеНадо(long серия) {
        this.помощьНеНадо = серия;
    }

    public boolean уДома() {
        return this.уДома;
    }

    public boolean домойПоКнопке() {
        return this.домойПоКнопке;
    }

    public boolean ведётДомойИзШахты() { return caveHomeGuide; }

    public void проводиДомойИзШахты() {
        if (this.дом.дом() == null) return;
        this.домой();
        this.caveHomeGuide = true;
        this.шахта.выходПоПросьбе();
    }

    public boolean caveSurfaceReached() { return caveSurfaceReached; }
    public void caveSurfaceReached(boolean reached) { caveSurfaceReached=reached; }
    public void завершитьПутьИзШахты() { caveHomeGuide=false;caveSurfaceReached=false; }

    @Override protected boolean surfaceIntent(BlockPos destination){
        var home=this.дом.дом();
        return home!=null && !ordered() && вПутиДомой()
                && Math.hypot(destination.getX()+0.5-home.x(),destination.getZ()+0.5-home.z())<=12
                && destination.getY()>=home.низ()-2 && destination.getY()<=home.верх()+2;
    }
    @Override protected BlockPos surfaceProtectedHome(){
        var home=this.дом.дом();
        return home==null?null:BlockPos.ofFloored(home.x(),home.низ(),home.z());
    }
    @Override protected boolean canExcavateSurface(){return естьКирка()||body().laying().allowed();}
    @Override protected void surfaceReached(boolean reached){
        if(цельХода()!=null && surfaceIntent(цельХода()))caveSurfaceReached=reached;
    }
    @Override protected void surfaceThinkingRemark(){
        if(свойРядом(12.0)!=null && !bubble().говорит())
            Remark.сказать(this,McFriend.id("cave_exit_think"),tasks.current());
    }

    public void домой() {
        if (this.getWorld() instanceof ServerWorld world) this.кирка().cancelForHome(world);
        this.закончитьРуду();
        this.caveHomeGuide = false;
        this.caveSurfaceReached = false;
        this.домойПоКнопке = true;
        this.домойРазошлись = false;
        this.домДошёл = false;
        this.уДома = true;
        McFriend.LOGGER.info("Боря: «Иди домой» — иду домой сам");
    }

    public boolean молчитБезТебя() {
        return this.уДома && this.getWorld().getClosestPlayer((Entity)this, 24.0) == null;
    }

    private boolean ударНеСбиваетДорогуДомой(DamageSource откуда) {
        return УДАР_НЕ_СБИВАЕТ_ДОМОЙ && !(откуда.getAttacker() instanceof PlayerEntity) && this.tasks.current() instanceof HomeIdle && this.вПутиДомой();
    }

    public boolean вПутиДомой() {
        HomeMemory.Дом д = this.дом.дом();
        return this.уДома && д != null && (!this.домДошёл || Math.hypot(this.getX() - д.x(), this.getZ() - д.z()) > 32.0);
    }

    public void домДошёл(boolean да) {
        this.домДошёл = да;
    }

    public boolean поздороваться() {
        return this.поздороваться;
    }

    public void поздороваться(boolean да) {
        this.поздороваться = да;
    }

    public boolean здоровался() {
        return this.здоровался;
    }

    public void здоровался(boolean да) {
        this.здоровался = да;
    }

    @Override
    protected boolean короткийПервый(BlockPos from, BlockPos where) {
        // Раньше короткий первый кусок брали только когда Боря догонял игрока.
        // Из-за этого любой другой дальний поход (заказ добычи, стройка,
        // торговля) ждал полный A* до конца — секунды стоя на месте.
        // Теперь для дальней наземной цели всегда считаем короткий кусок,
        // а остальное достраиваем на ходу. Под землёй A* нужен полный:
        // «жадные» клетки на поверхности увели бы его наружу.
        return from.getSquaredDistance((Vec3i)where) > 4096.0
                && !BoryaEntity.подЗемлёй(this.getWorld(), from);
    }

    public void освободился() {
        if (!netherExpedition()) this.уДомаПроверить();
    }

    public String дроваОтказ() {
        return this.дроваОтказ;
    }

    public void дроваОтказ(String почему) {
        this.дроваОтказ = почему;
    }

    public String едаОтказ() {
        return this.едаОтказ;
    }

    public void едаОтказ(String почему) {
        this.едаОтказ = почему;
    }

    private void дроваОтказПроверить() {
        boolean прошло;
        World world;
        if (this.age % 20 != 0 || !((world = this.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (!this.едаОтказ.isEmpty() && (ОТКАЗ_УСТАЛ.equals(this.едаОтказ) ? !Tiredness.устал(this) : !Wood.дождь(мир, this))) {
            this.едаОтказ = "";
        }
        if (this.дроваОтказ.isEmpty()) {
            return;
        }
        прошло = ОТКАЗ_ДОЖДЬ.equals(this.дроваОтказ) ? !Wood.дождь(мир, this) : !Tiredness.устал(this);
        if (прошло) {
            this.дроваОтказ = "";
        }
    }

    private void уДомаПроверить() {
        Task сейчас = this.tasks.current();
        boolean занят = сейчас != null && !(сейчас instanceof NothingToDo) && !"ходить за мной".equals(сейчас.name()) && !(сейчас instanceof HomeIdle) && !(сейчас instanceof УВхода);
        PlayerEntity ты = this.свойРядом(-1.0);
        boolean вШахте = this.шахта.нельзяЗаТобой();
        boolean рядом = ты != null && (double)this.distanceTo((Entity)ты) <= 60.0 && !вШахте;
        boolean домЕсть = this.дом.дом() != null;
        boolean наблюдаешь = ты == null && this.getWorld().getPlayers().stream().anyMatch(PlayerEntity::isSpectator);
        boolean умер = ты == null && this.getWorld().getPlayers().stream().anyMatch(п -> !п.isAlive() && !п.isSpectator());
        if (this.caveHomeGuide) {
            if (домЕсть && !this.switched("ходить за мной")) {
                this.уДома = true;
                this.былЗанят = занят;
                return;
            }
            this.caveHomeGuide = false;
            this.caveSurfaceReached = false;
        }
        if (this.домойПоКнопке) {
            double до = ты == null ? Double.MAX_VALUE : (double)this.distanceTo((Entity)ты);
            if (до > 60.0) {
                this.домойРазошлись = true;
            }
            // Keep the home command until the owner has departed and actually returned.
            // The original intermediary branches converge when NOT separated OR still far away.
            if (домЕсть && !this.switched("ходить за мной")
                    && (!this.домойРазошлись || до > (this.домДошёл ? 60.0 : 20.0))) {
                this.уДома = true;
                this.былЗанят = занят;
                return;
            }
            this.домойПоКнопке = false;
            this.домойРазошлись = false;
            McFriend.LOGGER.info("Боря: «Иди домой» — всё, {}", (домЕсть == false ? "дома нет" : (this.switched("ходить за мной") != false ? "«Иди за мной»" : "ты пришёл")));
        }
        if (!(!this.былЗанят && !наблюдаешь && !this.шахта.пораДомой(this) || занят || рядом || !домЕсть || this.switched("ходить за мной") || this.уДома || умер || this.пешкомПослеСмерти || this.свояШахта.вПоходе())) {
            this.уДома = true;
            McFriend.LOGGER.info("Боря: освободился без тебя — буду у дома");
        }
        if (this.уДома && (рядом || this.switched("ходить за мной") || !домЕсть)) {
            this.уДома = false;
            this.caveSurfaceReached = false;
            McFriend.LOGGER.info("Боря: у дома — всё, {}", (рядом != false ? "ты пришёл" : (this.switched("ходить за мной") != false ? "«Иди за мной»" : "дома нет")));
        }
        this.былЗанят = занят;
    }

    public boolean былРядом() {
        return this.былРядом;
    }

    public void пешкомКТебе() {
        this.пешкомПослеСмерти = true;
        this.былРядом = false;
        if (!this.getWorld().isClient) {
            OwnLoading.держать(this);
        }
    }

    public boolean пешкомПослеСмерти() {
        return this.пешкомПослеСмерти || this.другойМир.домойПешком();
    }

    private void послеСмертиПроверить() {
        World world = this.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        PlayerEntity ты = this.свойРядом(-1.0);
        if (!(ты instanceof ServerPlayerEntity)) {
            return;
        }
        ServerPlayerEntity игрок = (ServerPlayerEntity)ты;
        int смертей = игрок.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.DEATHS));
        double даль = this.distanceTo((Entity)игрок);
        if (this.твоихСмертей < 0 || смертей < this.твоихСмертей) {
            this.твоихСмертей = смертей;
        } else if (смертей > this.твоихСмертей) {
            this.твоихСмертей = смертей;
            if (даль > 60.0) {
                this.пешкомПослеСмерти = true;
                this.былРядом = false;
                McFriend.LOGGER.info("Боря: ты умер — иду к тебе пешком, без телепорта, пока не подойду ближе {} (ты в {} бл)", String.format("%.0f", 60.0), String.format("%.0f", даль));
            }
        }
        if (this.пешкомПослеСмерти && даль <= 60.0) {
            this.пешкомПослеСмерти = false;
            McFriend.LOGGER.info("Боря: дошёл до тебя после твоей смерти (в {} бл) — телепорт снова можно", String.format("%.0f", даль));
        }
    }

    private void рядомПроверить() {
        PlayerEntity ты;
        boolean свободен;
        Task сейчас = this.tasks.current();
        boolean bl = свободен = !this.ordered() && (сейчас == null || сейчас instanceof NothingToDo || сейчас instanceof УВхода || ЗА_МНОЙ.equals(сейчас.name()));
        if (!свободен) {
            boolean поручениеСКнопкой;
            boolean bl2 = поручениеСКнопкой = this.дрова != null && this.дрова.заМной || foodRequest.followingRequest();
            if (!(!this.былРядом || this.switched(ЗА_МНОЙ) || поручениеСКнопкой || сейчас instanceof Поесть && this.switched(ЗА_МНОЙ) || сейчас instanceof Fight || сейчас instanceof Foe)) {
                this.былРядом = false;
            }
            return;
        }
        if (!this.былРядом && (ты = this.свойРядом(-1.0)) != null && (double)this.distanceTo((Entity)ты) <= 60.0) {
            this.былРядом = true;
            McFriend.LOGGER.info("Боря: рядом с тобой — отстану, догоню телепортом");
        }
    }

    public Подобрал подобрал() {
        return pickups.last();
    }

    public Collection<Подобрал> подобрано() {
        return pickups.history();
    }

    private void noteGift(ItemStack what, PlayerEntity from) {
        if (from == null || what.isEmpty()) {
            return;
        }
        Task now = this.tasks.current();
        this.diary.write(this.getWorld().getTime(), ДАЛ, what.getName().getString(), Registries.ITEM.getId(what.getItem()).toString(), what.getCount(), now == null ? "" : now.name());
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (this.isRemoved()) return;
        behaviorTicks.advance();
        this.notes.tidy(this.getWorld().getTime());
        this.gather();
        for (Panel.Flip flip : Panel.flips(this.getId())) {
            this.flip(flip.name(), flip.on());
        }
        TalkPanel.take(this);
        for (Panel.Edit edit : Panel.take(this.getId())) {
            this.meters.set(edit.meter(), edit.value());
        }
        for (Panel.Forget forget : Panel.forgets(this.getId())) {
            this.diary.drop(forget.entry());
        }
        behaviorTicks.run(Stage.TIREDNESS, () -> this.усталость.tick(this));
        if (routeOwnership.ordered() && Tiredness.безСил(this)) {
            McFriend.LOGGER.info("Боря: сил нет — приказ бросаю");
            this.stop();
            Remark.сказать(this, Lines.БЕЗ_СИЛ, null);
        }
        this.ворчит();
        this.сдачи();
        this.когдаПодойдёшь();
        this.броски.тик(this);
        this.глядетьНаБросок();
        this.ворчаГлядит();
        this.смотритПокаГоворит();
        this.отвечаетГлядя();
        this.тебеГлядит();
        this.послеДракиГлядит();
        if (Tiredness.шагом(this) && !this.удирает) {
            this.наШаг(ОТКАЗ_УСТАЛ);
        }
        for (Meters.Change change : this.meters.tick()) {
            McFriend.LOGGER.info("Боря: {} {} — пояс {} из {}", new Object[]{change.meter().name(), change.down() ? "упало до" : "поднялось до", change.to(), change.meter().levels() - 1});
        }
        this.уши().небо((Entity)this);
        this.уши().взрывы((Entity)this);
        this.watched.tick(this);
        if (!netherExpedition()) this.погода.tick(this);
        this.укрытие.tick(this);
        WeatherPanel.боря(this);
        if (!netherExpedition() && this.дом.tick(this)) {
            this.событияДома.проверить(this, this.дом.игрок(), this.дом.последние());
            this.кровать.проверить(this);
        }
        if (!netherExpedition() && this.age % 20 == 0) {
            this.кровать.глядеть(this);
        }
        if (!netherExpedition() && this.age % 20 == 0) {
            this.кровать.сказатьПроНовую(this);
        }
        if (!netherExpedition()) behaviorTicks.run(Stage.SHAFT, () -> this.шахта.tick(this));
        if (!netherExpedition()) behaviorTicks.run(Stage.OWN_SHAFT, () -> this.свояШахта.tick(this));
        this.разлука.tick(this);
        behaviorTicks.run(Stage.HUNGER, () -> this.голод.tick(this));
        this.послеСмертиПроверить();
        this.уДомаПроверить();
        boolean тихо = this.молчитБезТебя();
        this.met.молчит(тихо);
        this.said.молчит(тихо);
        if (!reunion.restricted() && this.поздороваться && this.age % 5 == 0) {
            Появление.поздороваться(this);
        }
        this.дроваОтказПроверить();
        this.рядомПроверить();
        if (this.age % 20 == 0) {
            this.заМнойДалекоПроверить();
            this.тыБылЗаписать();
        }
        this.враги.tick(this);
        this.лечиться();
        if (this.отказалиПроводить && this.getWorld().isDay()) {
            this.отказалиПроводить = false;
        }
        // «Иди за мной» больше не сбрасывается в первый день (issue #5):
        // кнопка теперь видна всегда, а привязь в первый день и так короткая.
        if (this.бросили && this.getWorld().isDay()) {
            this.бросили = false;
        }
        this.очкоБори();
        this.ждётОтвета();
        // Select the actual behavior before optional follow recovery or long-run dialogue.
        this.tasks.tick(this);
        // Departure can discard this entity from inside the active task.
        if (this.isRemoved()) return;
        behaviorTicks.run(Stage.FOOD_REACTIONS, () -> this.tasks.observeNeeds(this));
        if (!netherExpedition() && !reunion.restricted()) behaviorTicks.run(Stage.TELEPORT, () -> Teleport.tick(this));
        behaviorTicks.run(Stage.LONG_RUN, () -> this.долгийБег.tick(this));
        behaviorTicks.run(Stage.EQUIPMENT, () -> this.снаряжение.тик(this));
        if (!netherExpedition()) behaviorTicks.run(Stage.BLOCKS, () -> this.запасБлоков.тик(this));
        if (!netherExpedition()) behaviorTicks.run(Stage.WOOD, () -> this.запасДерева.тик(this));
        if (!netherExpedition()) behaviorTicks.run(Stage.IRON, () -> this.запасЖелеза.тик(this));
        if (!netherExpedition()) behaviorTicks.run(Stage.GROVE, () -> this.роща.тик(this));
        if (!netherExpedition()) behaviorTicks.run(Stage.BUILDINGS, () -> this.постройки.tick(this));
        if (!netherExpedition()) behaviorTicks.run(Stage.UNDERGROUND, () -> this.подЗемлёй.tick(this));
        if (!netherExpedition()) behaviorTicks.run(Stage.PICKAXE, () -> this.кирка.tick(this));
        behaviorTicks.run(Stage.DIMENSION, () -> this.другойМир.tick(this));
        behaviorTicks.run(Stage.NETHER_REMARKS, () -> netherRemarks.tick(this));
        this.щитЗамедляет();
        if (this.isSleeping() && !(this.tasks.current() instanceof Sleep)) {
            this.wakeUp();
            this.bubble.спит(false);
        } else if (this.isSleeping()) {
            this.getSleepingPosition().ifPresent(к -> {
                this.setPosition((double)к.getX() + 0.5, (double)к.getY() + 0.6875, (double)к.getZ() + 0.5);
                this.setVelocity(Vec3d.ZERO);
            });
        }
        behaviorTicks.run(Stage.WATER, () -> this.вода.tick(this));
        if (!netherExpedition()) {
            behaviorTicks.run(Stage.REPAIR_WEATHER, () -> this.tasks.find(net.donila.friend.task.CraterRepair.class).observeRain(this));
            behaviorTicks.run(Stage.RAIN_TALK, () -> this.оДожде.tick(this));
        }
        behaviorTicks.run(Stage.TIRED_TALK, () -> this.обУсталости.tick(this));
        if (Panel.running() && ++this.sinceShown >= 5) {
            this.sinceShown = 0;
            Panel.publish(this.getId(), this.snapshot());
        }
    }

    private String snapshot() {
        StringBuilder json = new StringBuilder();
        json.append("{\"кто\":").append(this.getId()).append(",\"имя\":").append(Panel.quote(this.getName().getString())).append(",\"где\":").append(Panel.quote(String.format("%d, %d, %d", this.getBlockPos().getX(), this.getBlockPos().getY(), this.getBlockPos().getZ()))).append(",\"дело\":").append(Panel.quote(routeOwnership.ordered() ? "приказ человека" : this.tasks.now())).append(",\"здоровье\":").append(Panel.quote(String.format(Locale.ROOT, "%.1f из %.0f", Float.valueOf(this.getHealth()), Float.valueOf(this.getMaxHealth())))).append(",\"погода\":").append(Panel.quote(this.погода.сейчас().словами())).append(",\"мокрый\":").append(this.вода.мокрый() ? this.вода.уровень() : 0).append(",\"вВоде\":").append(this.вода.вВоде()).append(",\"укрытие\":").append(Panel.quote(this.укрытие.словами())).append(",\"показатели\":[");
        boolean first = true;
        for (Meter meter : this.meters.all()) {
            if (!first) {
                json.append(',');
            }
            first = false;
            json.append("{\"имя\":").append(Panel.quote(meter.name())).append(",\"число\":").append(BoryaEntity.round(meter.value())).append(",\"низ\":").append(BoryaEntity.round(meter.min())).append(",\"верх\":").append(BoryaEntity.round(meter.max())).append(",\"пояс\":").append(meter.level()).append(",\"поясов\":").append(meter.levels()).append(",\"заминуту\":").append(BoryaEntity.round(meter.perMinute())).append(",\"границы\":[");
            double[] dArray = meter.edges();
            for (int i = 0; i < dArray.length; ++i) {
                if (i > 0) {
                    json.append(',');
                }
                json.append(BoryaEntity.round(dArray[i]));
            }
            json.append("]}");
        }
        json.append("],\"выключатели\":[");
        boolean firstSwitch = true;
        for (Map.Entry<String, Boolean> entry : this.switches.entrySet()) {
            if (!firstSwitch) {
                json.append(',');
            }
            firstSwitch = false;
            json.append("{\"имя\":").append(Panel.quote(entry.getKey())).append(",\"включён\":").append(entry.getValue()).append('}');
        }
        json.append("],\"журнал\":[");
        long l = this.getWorld().getTime();
        boolean firstEntry = true;
        for (Diary.Entry entry : this.diary.all(l)) {
            if (!firstEntry) {
                json.append(',');
            }
            firstEntry = false;
            json.append("{\"номер\":").append(entry.id()).append(",\"назад\":").append((l - entry.when()) / 20L).append(",\"что\":").append(Panel.quote(entry.what())).append(",\"с\":").append(Panel.quote(entry.detail())).append(",\"вещь\":").append(Panel.quote(entry.thing())).append(",\"сколько\":").append(entry.count()).append(",\"дело\":").append(Panel.quote(entry.chapter())).append(",\"почему\":").append(Panel.quote(entry.why())).append(",\"кому\":").append(Panel.quote(entry.whom())).append(",\"где\":").append(Panel.quote(entry.place())).append(",\"когда\":").append(Panel.quote(entry.daytime())).append(",\"класс\":").append(Panel.quote(Diary.классСобытия((String)entry.what()).имя)).append('}');
        }
        return json.append("]}").toString();
    }

    public boolean switched(String name) {
        return Boolean.TRUE.equals(this.switches.get(name));
    }

    public void flip(String name, boolean on) {
        if (ЗА_МНОЙ.equals(name) && on) { this.другойМир.cancelLegacyReturn(this); this.caveSurfaceReached=false; }
        if (ЗА_МНОЙ.equals(name) && !on) this.другойМир.netherJourney().clear();
        if (ЗА_МНОЙ.equals(name) && on && this.caveHomeGuide) {
            this.caveHomeGuide = false;
            this.домойПоКнопке = false;
            this.домойРазошлись = false;
            this.уДома = false;
            this.шахта.сноваВместе(this);
        }
        if (this.switches.containsKey(name)) {
            this.switches.put(name, on);
        }
        if (ЗА_МНОЙ.equals(name)) {
            this.заМнойМесто = null;
        }
    }

    public BlockPos заМнойМесто() {
        return this.заМнойМесто;
    }

    public long заМнойС() {
        return this.заМнойС;
    }

    public void заМнойОтсюда(BlockPos место, long с) {
        this.заМнойМесто = место;
        this.заМнойС = с;
    }

    private static String round(double raw) {
        return String.format(Locale.ROOT, "%.2f", raw);
    }

    public boolean ordered() {
        return routeOwnership.ordered();
    }

    public int trip() {
        return routeOwnership.trip();
    }

    public Tasks tasks() {
        return this.tasks;
    }

    public boolean hurrying() {
        return this.hurry;
    }

    public void hurry(boolean hurry) {
        this.hurry = hurry;
    }

    @Override
    protected boolean runsNow() {
        if (Tiredness.шагом(this) && !this.удирает) {
            return false;
        }
        if (routeOwnership.ordered()) {
            return super.runsNow();
        }
        if (this.удирает || this.догоняет) {
            return true;
        }
        return this.hurry && super.runsNow();
    }

    public void догоняет(boolean надо) {
        this.догоняет = надо;
    }

    public boolean удираетСейчас() {
        return this.удирает;
    }

    public void удирает(boolean надо) {
        this.удирает = надо;
    }

    public boolean бежитОтЗлого() {
        return this.бежитОтЗлого;
    }

    public void бежитОтЗлого(boolean надо) {
        if (надо && !this.бежитОтЗлого) {
            this.eyes().наБегу();
        }
        this.бежитОтЗлого = надо;
    }

    @Override
    protected boolean mayRunInstead() {
        if (Tiredness.шагом(this) && !this.удирает) {
            return false;
        }
        return routeOwnership.ordered() || this.hurry;
    }

    @Override
    public boolean sendTo(BlockPos destination, PlayerEntity owner) {
        if (!validDestination(destination) || this.fleeing() || this.выбирается() || !this.mayChangeEndingRoute()) return false;
        if (owner != null && (owner.getWorld() != this.getWorld() || !owner.isAlive() || owner.isSpectator())) return false;
        Task requester = owner == null && tasks != null ? tasks.movementRequester() : null;
        if (owner == null && !fleeing() && pocketFailedWorld == getWorld()
                && getWorld().getTime() < pocketRetryAt && getBlockPos().equals(pocketFailedFrom)
                && destination.equals(pocketFailedGoal)) return false;
        if (!routeOwnership.mayRequest(requester,tasks==null?null:tasks.current(),owner!=null,this.цельХода()!=null))return false;
        // Задачи зовут WalkTo чуть ли не каждый тик. Если цель та же и дорога
        // уже считается (или есть), новый поиск начинать нельзя: он сбрасывает
        // предыдущий до ответа, и Боря «вечно строит маршрут», стоя на месте.
        if (owner == null && routeOwnership.same(requester,exactNavigationRequest()) && this.цельХода() != null && destination.equals(this.заказЦель)
                && (this.ищетДорогу() || this.planStep() < this.plan().size())) {
            return true;
        }
        if (owner == null && recentlyFailedRoute(destination)) return false;
        if (owner != null && this.погиб) {
            return false;
        }
        if (owner != null && (Tiredness.безСил(this) || this.вОбмороке())) {
            McFriend.LOGGER.info("Боря: приказ не беру — сил нет");
            Remark.сказать(this, Lines.НЕ_ПОЙДУ, null);
            return false;
        }
        this.craterExitCells = Set.of();
        this.pocketEscape = 0;
        this.pocketCells = Set.of();
        this.заказЦель = destination.toImmutable();
        routeOwnership.accept(requester,owner!=null,exactNavigationRequest());
        this.круговБезТолку=0;
        this.кругБлижеТик=Long.MIN_VALUE;
        this.digging = false;
        this.подСебя = false;
        this.подЗемлёйКопает = false;
        this.присел = false;
        boolean accepted = super.sendTo(destination, owner);
        if (!accepted) this.stop();
        return accepted;
    }

    @Override
    public boolean перецелиться(BlockPos destination, boolean exact) {
        Task requester = tasks == null ? null : tasks.movementRequester();
        if(!mayChangeEndingRoute()||!routeOwnership.mayRetarget(requester,this.fleeing()||this.выбирается()))return false;
        boolean accepted = super.перецелиться(destination, exact);
        if (accepted) routeOwnership.exact(exact);
        return accepted;
    }

    /** Stop only the route still owned by the task whose cleanup just finished. */
    public void finishMovement(Task task) {
        if(routeOwnership.ownedBy(task)&&!fleeing()&&!выбирается())stop();
    }

    private boolean mayChangeEndingRoute() {
        return routeOwnership.mayChange(tasks==null?null:tasks.ending(),this.fleeing()||this.выбирается(),this.цельХода()!=null);
    }

    @Override
    public void stop() {
        if (!mayChangeEndingRoute()) return;
        super.stop();
        this.craterExitCells = Set.of();
        this.pocketEscape = 0;
        this.pocketCells = Set.of();
        routeOwnership.stop();
        this.digging = false;
        this.подСебя = false;
        this.подЗемлёйКопает = false;
    }

    @Override
    protected void fled() {
        routeOwnership.fled();
        this.присел = false;
    }

    public void requestTeleport(double destX, double destY, double destZ) {
        super.requestTeleport(destX, destY, destZ);
        this.держатьПослеПереноса();
    }

    public boolean teleport(ServerWorld world, double destX, double destY, double destZ, Set<PositionFlag> flags, float yaw, float pitch) {
        boolean вышло = super.teleport(world, destX, destY, destZ, flags, yaw, pitch);
        this.держатьПослеПереноса();
        return вышло;
    }

    private void держатьПослеПереноса() {
        World world = this.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            if (this.isAlive() && !this.isRemoved()) {
                OwnLoading.держать(this);
            }
        }
    }

    public void целишьсяВ(BlockPos клетка) {
        this.целишьсяВ = клетка.toImmutable();
        this.aimWorld = getWorld();
        this.целишьсяКогда = this.getWorld().getTime();
    }

    public BlockPos целишьсяВ() {
        return aimWorld == getWorld() ? this.целишьсяВ : null;
    }

    public long целишьсяКогда() {
        return this.целишьсяКогда;
    }

    public void сломалРядом(BlockPos блок) {
        this.сломалГде = блок.toImmutable();
        this.breakWorld = getWorld();
        this.сломалКогда = this.getWorld().getTime();
    }

    public BlockPos сломалГде() {
        return breakWorld == getWorld() ? this.сломалГде : null;
    }

    public long сломалКогда() {
        return this.сломалКогда;
    }

    @Override
    protected boolean постоять(Move move) {
        return super.постоять(move) || this.вода.постоять(this, move) || this.стоитГлядя() || this.стоитНаЗвук();
    }

    public void стоятьНаЗвук(int тиков) {
        this.стоитНаЗвукДо = this.age + тиков;
    }

    private boolean стоитНаЗвук() {
        return this.age < this.стоитНаЗвукДо && this.isOnGround() && !this.isTouchingWater() && !this.isClimbing();
    }

    @Override
    protected boolean hasWaterDoor() {
        return true;
    }

    @Override
    protected Danger злыеРядом() {
        if (!this.вПутиДомой()) {
            return Danger.NONE;
        }
        ArrayList<Vec3d> где = new ArrayList<Vec3d>();
        for (MobEntity м2 : this.getWorld().getEntitiesByClass(MobEntity.class, this.getBoundingBox().expand(48.0), м -> м instanceof Monster && м.isAlive())) {
            boolean ударил;
            boolean bl = ударил = м2 == this.getAttacker() && this.age - this.getLastAttackedTime() <= 40;
            if (!this.враги.знает(м2) && м2.getTarget() != this && !ударил) continue;
            где.add(м2.getPos());
        }
        return где.isEmpty() ? Danger.NONE : new Danger(List.copyOf(где));
    }

    @Override
    protected boolean объезжатьЗлых() {
        return this.tasks.current() instanceof HomeIdle;
    }

    @Override
    protected Moves.Body surfaceTravelBody(Moves.Body raw){
        Moves.Body restricted=super.surfaceTravelBody(raw).danger(this.злыеРядом());
        return Tiredness.устал(this)?restricted.afraidOfWater():restricted;
    }

    @Override
    public Moves.Body body() {
        Moves.Digging копать;
        Moves.Body body = super.body();
        // Do not re-enable underfoot digging or shaft work when world changes are forbidden.
        if (!navigationWorkAllowed()) return body.digging(Moves.Digging.NO).laying(Moves.Laying.NO)
                .danger(this.злыеРядом());
        if (surfaceNavigationActive()) {
            if(surfaceHomeRoute())return body;
            var digging = surfaceExcavating() ? body.digging().only(Moves.Only.GUIDE_UP).чужое(this.твоёРядом()) : Moves.Digging.NO;
            return body.digging(digging).laying(surfaceExcavating() ? body.laying() : Moves.Laying.NO).danger(this.злыеРядом()).afraidOfWater();
        }
        if (this.howMany(Items.OAK_DOOR) > 0 && this.howMany(Items.DIRT) > 0) body = body.digging(body.digging().withShaft());
        if (!this.craterExitCells.isEmpty() && !routeOwnership.ordered()) {
            return body.digging(Moves.Digging.NO).laying(body.laying().repairExit(this.craterExitCells)).afraidOfWater();
        }
        if (pocketEscape == 1) {
            return body.digging(body.digging().only(Moves.Only.LEAVES).own(pocketCells))
                    .laying(Moves.Laying.NO).afraidOfWater();
        }
        if (pocketEscape == 2) {
            return body.digging(Moves.Digging.NO).laying(body.laying().repairExit(pocketCells)).afraidOfWater();
        }
        if (this.tasks.current() instanceof net.donila.friend.task.ReunionTask || ordinaryHomeApproach()) {
            return surfaceTravelBody(body);
        }
        if (this.подСебя) {
            Moves.Digging копать2;
            Moves.Digging digging = копать2 = routeOwnership.ordered() ? body.digging() : body.digging().only(Moves.Only.NATURE).own(this.постройка.блоки());
            if (this.копатьЗаБлоками && !routeOwnership.ordered()) {
                копать2 = копать2.чужое(this.твоёРядом());
            }
            Moves.Body последняя = body.digging(копать2.lastResort()).laying(Moves.Laying.NO);
            return routeOwnership.ordered() || this.вплавь || this.плывуПоневоле() ? последняя : последняя.afraidOfWater();
        }
        if (routeOwnership.ordered()) {
            return body;
        }
        Moves.Laying стелет = this.строить || this.подЗемлёйКопает ? body.laying().cautious() : Moves.Laying.NO;
        boolean вШахте = this.вШахтеКопает();
        копать = this.подЗемлёйКопает || вШахте ? body.digging().only(this.естьКирка() ? Moves.Only.ANY : Moves.Only.МЯГКОЕ).own(this.постройка.блоки()).чужое(this.твоёРядом()) : body.digging().only(Moves.Only.NATURE).own(this.постройка.блоки());
        if (this.копатьЗаБлоками) {
            копать = копать.чужое(this.твоёРядом());
        }
        Moves.Body сам = body.digging(this.digging || вШахте || this.выбираетсяНаружу() ? копать : копать.underfootOnly()).laying(стелет);
        Moves.Body итог = this.вплавь || this.плывуПоневоле() ? сам : сам.afraidOfWater();
        return итог.danger(this.злыеРядом());
    }

    public void вплавь(boolean можно) {
        this.вплавь = можно;
    }

    public void строить(boolean можно) {
        this.строить = можно;
    }

    public void строитьЕслиНет(boolean можно) {
        this.строитьЕслиНет = можно;
    }

    public void копатьЗаБлоками(boolean можно) {
        this.копатьЗаБлоками = можно;
    }

    private Set<BlockPos> твоёРядом() {
        World world = this.getWorld();
        if (!(world instanceof ServerWorld)) {
            return Set.of();
        }
        ServerWorld мир = (ServerWorld)world;
        HashSet<BlockPos> твоё = new HashSet<BlockPos>();
        for (long к : Placed.of(мир).рядом(this.getBlockPos(), 72)) {
            твоё.add(BlockPos.fromLong((long)к));
        }
        твоё.addAll(this.свояШахта().неКопать());
        return твоё;
    }

    public boolean естьЧемСтроить() {
        return this.howMany(Items.COBBLESTONE) + this.howMany(Items.DIRT) > 0;
    }

    @Override
    protected boolean стелитьВообще() {
        return !routeOwnership.ordered() || super.стелитьВообще();
    }

    @Override
    protected boolean кирпич(ItemStack stack) {
        return super.кирпич(stack) && (routeOwnership.ordered() || stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.DIRT));
    }

    @Override
    protected int кирпичей(ItemStack found) {
        return routeOwnership.ordered() ? super.кирпичей(found) : this.howMany(Items.COBBLESTONE) + this.howMany(Items.DIRT);
    }

    @Override
    protected boolean routeMayBreak(BlockPos cell, BlockState state) {
        if (surfaceNavigationActive()) {
            if (!surfaceExcavating() || !Terrain.natural(state) || cell.getY() <= getBlockY()) return false;
            var home = this.дом.дом();
            if (home != null && cell.getY() >= home.низ()-3
                    && Math.hypot(cell.getX()+0.5-home.x(),cell.getZ()+0.5-home.z()) < 12.0) return false;
        }
        if (!surfaceNavigationActive() && pocketEscape == 0 && craterExitCells.isEmpty() && (ordinaryHomeApproach() || tasks.current() instanceof net.donila.friend.task.ReunionTask)) return false;
        return pocketEscape == 0 || pocketEscape == 1 && pocketCells.contains(cell)
                && state.isIn(net.minecraft.registry.tag.BlockTags.LEAVES);
    }

    /** A normal visit to a house/bed is not a request to modify the terrain.
     * Cave escape and bounded pocket/crater recovery retain their own policies.
     */
    private boolean ordinaryHomeApproach() {
        var task = tasks.current();
        if (task instanceof Sleep || task instanceof HomeIdle idle && idle.returningHome()) return true;
        if (!tasks.заТобой()) return false;
        var home = this.дом.дом();
        if (home == null) return false;
        BlockPos target = this.цельХода();
        return nearHome(getBlockPos(), home) || target != null && nearHome(target, home);
    }

    private static boolean nearHome(BlockPos cell, HomeMemory.Дом home) {
        return cell.getY() >= home.низ()-3 && cell.getY() <= home.верх()+4
                && Math.hypot(cell.getX()+0.5-home.x(), cell.getZ()+0.5-home.z()) < 12.0;
    }

    @Override
    protected boolean routeMayPlace(BlockPos cell) {
        if (surfaceNavigationActive() || pocketEscape != 0 || !craterExitCells.isEmpty()) return true;
        return !ordinaryHomeApproach() && !(tasks.current() instanceof net.donila.friend.task.ReunionTask);
    }

    @Override
    protected ItemStack routeBrick(BlockPos cell) {
        if (surfaceNavigationActive()) {
            // GUIDE_UP permits only rising placements; the planner and executor must agree.
            if (!surfaceExcavating() || cell.getY()<getBlockY()-1) return ItemStack.EMPTY;
            var home=this.дом.дом();
            if (home!=null && cell.getY()>=home.низ()-3 && Math.hypot(cell.getX()+0.5-home.x(),cell.getZ()+0.5-home.z())<12.0) return ItemStack.EMPTY;
            return super.routeBrick(cell);
        }
        if (pocketEscape != 0 && (pocketEscape != 2 || !pocketCells.contains(cell))) return ItemStack.EMPTY;
        if (!routeOwnership.ordered() && this.getWorld() instanceof ServerWorld world) {
            var repair=tasks.find(net.donila.friend.task.CraterRepair.class);
            if (!craterExitCells.isEmpty() && !craterExitCells.contains(cell)) return ItemStack.EMPTY;
            if (repair!=null && repair.routeFillCell(this,world,cell)) {
                var wanted=repair.routeFillMaterial(this,world,cell);
                if (wanted==null) return ItemStack.EMPTY;
                if (getMainHandStack().isOf(wanted)) return getMainHandStack();
                for (int i=0;i<bag().size();i++) if (bag().getStack(i).isOf(wanted)) return bag().getStack(i);
                return ItemStack.EMPTY;
            }
        }
        return super.routeBrick(cell);
    }

    @Override
    protected void положил(BlockPos cell) {
        if (!routeOwnership.ordered() && this.getWorld() instanceof ServerWorld world) {
            var repair=tasks.find(net.donila.friend.task.CraterRepair.class);
            if (repair!=null && repair.creditNavigationFill(this,world,cell)) return;
            this.постройка.положил(world, cell);
        }
    }

    public Постройка постройка() {
        return this.постройка;
    }

    public void вплавьДо(long до) {
        this.вплавьДо = до;
    }

    /** Просьба из колеса: пойти наловить рыбы до указанного времени. */
    public void рыбачить(long до) {
        this.рыбачитьДо = до;
    }

    public boolean рыбачитьПросили() {
        return this.getWorld().getTime() < this.рыбачитьДо;
    }

    @Override
    protected boolean плывётПоДелу() {
        if (this.плывуПоневоле()) {
            // Плывём через океан только пока есть куда: кончился маршрут —
            // снова ищем берег, а не висим на воде.
            return this.getRoute() != null && !this.getRoute().moves().isEmpty();
        }
        return this.getWorld().getTime() < this.вплавьДо;
    }

    /**
     * В мультиплеере Боря слушается только хозяина: чужие игроки не должны
     * сбивать его с задания и уводить маршрут на себя. Если хозяина нет
     * (дикий кот), подходит любой — как раньше.
     */
    @Override
    public PlayerEntity свойРядом(double радиус) {
        if (!Settings.get().ownerOnly) {
            return super.свойРядом(радиус);
        }
        PlayerEntity лучший = null;
        double ближе = Double.MAX_VALUE;
        for (PlayerEntity кто : this.getWorld().getPlayers()) {
            if (кто.isSpectator() || !кто.isAlive() || !this.мой(кто)) continue;
            double д = this.squaredDistanceTo(кто);
            if (радиус >= 0.0 && д > радиус * радиус) continue;
            if (д < ближе) {
                ближе = д;
                лучший = кто;
            }
        }
        return лучший;
    }

    public void безЛопаты(boolean нельзя) {
        this.безЛопаты = нельзя;
    }

    public boolean подЗемлёйКопает() {
        return this.подЗемлёйКопает;
    }

    private boolean вШахтеКопает() {
        ServerWorld мир;
        World world;
        return !this.пешком && (world = this.getWorld()) instanceof ServerWorld && Where.подЗемлёй(мир = (ServerWorld)world, this.getBlockPos());
    }

    public void пешком(boolean только) {
        this.пешком = только;
    }

    private boolean подЗемлёйКопатьЕсть() {
        if (this.выбираетсяНаружу()) {
            return true;
        }
        Task дело = this.tasks().current();
        if (дело == null || дело instanceof ПоказываетРуду || дело instanceof Разглядывает || дело instanceof NothingToDo) {
            return false;
        }
        BlockPos цель = this.цельХода();
        if (цель == null) {
            return false;
        }
        PlayerEntity ты = this.свойРядом(-1.0);
        return ты != null && ты.getBlockPos().getSquaredDistance(цель) <= 64.0;
    }

    public boolean естьКирка() {
        if (BoryaEntity.кирка(this.getMainHandStack()) || BoryaEntity.кирка(this.getOffHandStack())) {
            return true;
        }
        for (int i = 0; i < this.bag().size(); ++i) {
            if (!BoryaEntity.кирка(this.bag().getStack(i))) continue;
            return true;
        }
        return false;
    }

    private static boolean кирка(ItemStack s) {
        return s.getItem() instanceof PickaxeItem && !КиркаХозяйки.спрятана(s) && МешокБори.поСилам(s);
    }

    @Override
    protected boolean mustReach() {
        return this.подСебя;
    }

    @Override
    protected boolean послеПоследней() {
        if (surfaceNavigationActive()) return false;
        if (!this.подСебя) {
            return false;
        }
        this.подСебя = false;
        if (this.обычныйПусто() || this.давноНеБлиже()) {
            return false;
        }
        // A clipped search is not progress either. Previously only exhausted searches
        // counted, so budget-limited normal/digging passes could cycle indefinitely.
        this.круговБезТолку = this.ближеТик() == this.кругБлижеТик ? this.круговБезТолку + 1 : 1;
        this.кругБлижеТик = this.ближеТик();
        if (this.круговБезТолку >= 2) {
            this.круговБезТолку = 0;
            McFriend.LOGGER.info("Боря: второй круг поиска без приближения — прерываю повтор");
            return false;
        }
        McFriend.LOGGER.info("Боря: последняя попытка пути до цели не дала — снова обычный поиск");
        return true;
    }

    @Override
    protected boolean tryHarder(String why) {
        if (surfaceNavigationActive()) return false; // The shared surface planner owns escalation.
        ServerWorld мирПодЗемлёй;
        World world;
        // A short reachable pocket is not a successful escape from a blast crater.
        // Retry with the existing bridge/pillar movement, but only in the known footprint.
        if (!routeOwnership.ordered() && !this.fleeing() && !this.выбирается()
                && this.getWorld() instanceof ServerWorld worldNow) {
            if (!craterExitCells.isEmpty()) return false;
            var repair=tasks.find(net.donila.friend.task.CraterRepair.class);
            if (repair!=null) {
                var cells=repair.escapeCells(this,worldNow);
                if (!cells.isEmpty() && this.естьЧемСтроить()) {
                    craterExitCells=cells;
                    McFriend.LOGGER.info("Боря: {} — в воронке, пробую выбраться с засыпкой ({} клеток)",why,cells.size());
                    return true;
                }
            }
        }
        if (!routeOwnership.ordered() && !this.fleeing() && !this.выбирается()
                && !this.пешком && !this.безЛопаты && !this.подСебя && !this.подЗемлёйКопает
                && (pocketEscape != 0 || tinyRoutePocket()) && getWorld() instanceof ServerWorld pocketWorld) {
            if (pocketEscape == 0) {
                pocketEscape = 1;
                HashSet<BlockPos> leaves = new HashSet<>();
                BlockPos origin = getBlockPos();
                for (BlockPos cell : BlockPos.iterate(origin.add(-3,-1,-3), origin.add(3,3,3))) {
                    if (!net.donila.friend.net.WorldAccess.available(pocketWorld, cell)) continue;
                    if (pocketWorld.getBlockState(cell).isIn(net.minecraft.registry.tag.BlockTags.LEAVES)
                            && WalkerDigging.canAttempt(this, cell, pocketWorld.getBlockState(cell))) leaves.add(cell.toImmutable());
                }
                pocketCells = Set.copyOf(leaves);
                if (!pocketCells.isEmpty()) {
                    McFriend.LOGGER.info("Боря: {} — тесная ловушка, расчищаю только ближайшую листву", why);
                    return true;
                }
            }
            // A sealed underground tunnel without nearby foliage still needs the old mining escape.
            if (pocketEscape == 1 && pocketCells.isEmpty() && Where.подЗемлёй(pocketWorld, getBlockPos())) {
                pocketEscape = 0;
            } else {
                if (pocketEscape == 1 && this.естьЧемСтроить()) {
                    pocketEscape = 2;
                    HashSet<BlockPos> pillar = new HashSet<>();
                    for (BlockPos cell : List.of(getBlockPos(), getBlockPos().up())) {
                        if (net.donila.friend.net.WorldAccess.autonomous(this, pocketWorld, cell, net.donila.friend.net.WorldAccess.Action.PLACE)
                                && pocketWorld.getBlockState(cell).isAir() && !Placed.of(pocketWorld).есть(cell)) pillar.add(cell.toImmutable());
                    }
                    pocketCells = Set.copyOf(pillar);
                    if (!pocketCells.isEmpty()) {
                        McFriend.LOGGER.info("Боря: {} — листва не помогла, пробую подняться на своих блоках", why);
                        return true;
                    }
                }
                // No destructive broadening from a failed local escape.
                return false;
            }
        }
        if (this.пешком) {
            return false;
        }
        if (this.строитьЕслиНет && !this.строить && !this.подСебя) {
            this.строить = true;
            McFriend.LOGGER.info("Боря: {} — пешком к тебе не пройти, строю дорогу", why);
            return true;
        }
        if (!this.подЗемлёйКопает && !this.подСебя && (world = this.getWorld()) instanceof ServerWorld && Where.подЗемлёй(мирПодЗемлёй = (ServerWorld)world, this.getBlockPos()) && this.подЗемлёйКопатьЕсть()) {
            this.подЗемлёйКопает = true;
            this.digging = true;
            McFriend.LOGGER.info("Боря: {} — под землёй дороги нет: копаю {}, строю тем, что есть, твоё не трогаю", why, (this.естьКирка() ? "всё, кроме твоего" : "рукой (земля, песок, гравий)"));
            return true;
        }
        if (this.безЛопаты || this.подСебя) {
            return false;
        }
        if (routeOwnership.ordered() || this.digging) {
            this.подСебя = true;
            McFriend.LOGGER.info("Боря: {} — последняя попытка: копать под себя, без стройки", why);
            return true;
        }
        if (this.копатьЗаБлоками) {
            this.digging = true;
            McFriend.LOGGER.info("Боря: {} — иду за блоками: прокапываю природное, твоё не трогаю", why);
            return true;
        }
        if (!this.застрял()) {
            McFriend.LOGGER.info("Боря: {} — но я не застрял, копать не стану", why);
            return false;
        }
        this.digging = true;
        McFriend.LOGGER.info("Боря: {} — застрял, пробую ещё раз, с лопатой (только природное)", why);
        return true;
    }

    private boolean застрял() {
        World мир = this.getWorld();
        Spots.Columns колонны = Spots.of(мир);
        double рост = this.getHeight();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        HashSet<BlockPos> были = new HashSet<BlockPos>();
        очередь.add(this.getBlockPos());
        были.add(this.getBlockPos());
        int[][] стороны = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int[] высоты = new int[]{0, 1, -1, -2, -3};
        while (!очередь.isEmpty()) {
            BlockPos здесь = (BlockPos)очередь.poll();
            block1: for (int[] с : стороны) {
                int z;
                int x = здесь.getX() + с[0];
                if (!колонны.loaded(x, z = здесь.getZ() + с[1])) {
                    return false;
                }
                for (int dy : высоты) {
                    BlockPos туда = new BlockPos(x, здесь.getY() + dy, z);
                    BlockState там = мир.getBlockState(туда);
                    if (Terrain.wet(там) || !Terrain.standable((BlockView)мир, туда, рост, там)) continue;
                    if (!были.add(туда)) continue block1;
                    if (были.size() >= 64) {
                        return false;
                    }
                    очередь.add(туда);
                    continue block1;
                }
            }
        }
        return true;
    }

    public void remove(Entity.RemovalReason reason) {
        if (this.isRemoved()) return;
        mineThreatMemory.clear();
        this.дом.releaseScan();
        ActionLog.forget(this);
        if (this.getWorld() instanceof ServerWorld world) {
            net.donila.friend.okno.МирВокругБори.forget(this);
            net.donila.friend.task.Burrow.cancelDigging(this, world);
            OwnLoading.отпустить(this, reason);
            if (reason.shouldDestroy()) {
                this.другойМир.отпустить(this);
                Появление.забыть(this);
            }
        }
        super.remove(reason);
        Panel.forget(this.getId());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        nbt = netherMemory.read(nbt, getWorld());
        super.readCustomDataFromNbt(nbt);
        offlineSnapshotId = nbt.containsUuid("OfflineSnapshotV1") ? nbt.getUuid("OfflineSnapshotV1") : null;
        foodRequest.read(nbt, this.getWorld().getTime());
        pickups.clear();
        requests.clear();
        invalidateGiftReactions();
        sneakGreeting.reset(this);
        offhandPresentation.reset(this.dataTracker, SHOWN_OFFHAND, SHOWS);
        // Old saves may contain a display copy in actual equipment. Limit
        // legacy cleanup to the old zero-drop-chance convention.
        if (!nbt.getBoolean("VisualOffhandV2") && this.getDropChance(EquipmentSlot.OFFHAND) == 0.0f) {
            Цветок.убратьИзРуки(this);
            ДержитРыбу.убратьИзРуки(this);
            Получил.убратьИзРуки(this);
            if (Кирка.показная(this.getOffHandStack()) || this.getOffHandStack().getItem() instanceof net.minecraft.item.BedItem) {
                this.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                this.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085f);
            }
        }
        this.цветы.load(nbt);
        this.рыба.load(nbt);
        this.meters.load(nbt);
        this.усталость.load(nbt);
        this.обморокСохранён = nbt.getBoolean("Обморок");
        this.погиб = nbt.getBoolean("Погиб");
        attention.read(nbt, age);
        int previousHealthLevel = progress.healthLevel();
        progress.read(nbt);
        relationships.read(nbt);
        reunion.read(nbt);
        this.хозяин = nbt.containsUuid("Хозяин") ? nbt.getUuid("Хозяин") : null;
        this.ownerLanguage = this.хозяин == null ? "ru_ru" : net.donila.friend.talk.Язык.normalize(nbt.getString("OwnerLanguage"));
        foodRequest.clearIfForeign(this.хозяин);
        if (previousHealthLevel > 0 || progress.healthLevel() > 0) {
            WorldSkills.под(this.хозяин);
            try {
                this.применитьБонусХп();
            } finally {
                WorldSkills.назад();
            }
        }
        int проводы = nbt.getInt("Проводы");
        this.проводить = проводы >= 0 && проводы < Проводить.values().length ? Проводить.values()[проводы] : Проводить.НЕТ;
        this.отказалиПроводить = nbt.getBoolean("ПроводыОтказ");
        this.бросили = nbt.getBoolean("ПроводыБросили");
        this.замуровал = nbt.contains("Замуровал") ? BlockPos.fromLong((long)nbt.getLong("Замуровал")) : null;
        this.замуровалКто = nbt.containsUuid("ЗамуровалКто") ? nbt.getUuid("ЗамуровалКто") : null;
        this.снаряжение.прочитать(nbt);
        this.снаряжение.loadReturns(this, nbt);
        this.tasks.find(net.donila.friend.task.Замурован.class).loadDeparture(nbt);
        this.запасБлоков.прочитать(nbt);
        this.tasks.find(net.donila.friend.task.CraterRepair.class).load(nbt);
        this.стройки.load(nbt);
        this.стройки.bindDimension(this.getWorld().getRegistryKey().getValue().toString());
        this.заказДобычи.load(nbt);
        this.craftOrder.load(nbt);
        this.запасДерева.прочитать(nbt, this.getWorld().getTime());
        this.запасЖелеза.прочитать(nbt);
        this.роща.прочитать(nbt, this.getWorld().getTime());
        this.заМнойМесто = nbt.contains("ЗаМнойМесто") ? BlockPos.fromLong((long)nbt.getLong("ЗаМнойМесто")) : null;
        this.заМнойС = nbt.getLong("ЗаМнойС");
        sleepMemory.read(nbt, this.getWorld().getTime());
        grievances.read(nbt, this.getWorld().getTime());
        boolean shelterWorld = !nbt.contains("ShelterBlocksV2")
                || nbt.contains("ShelterBlocksV2", net.minecraft.nbt.NbtElement.COMPOUND_TYPE)
                && this.getWorld().getRegistryKey().getValue().toString().equals(nbt.getCompound("ShelterBlocksV2").getString("dimension"));
        this.нораОткрыть = shelterWorld ? readShelterPositions(nbt, "НораОткрыть") : List.of();
        this.нораСтоя = nbt.getBoolean("НораСтоя") && !this.нораОткрыть.isEmpty();
        this.нораВход = this.нораОткрыть.isEmpty() ? List.of() : readShelterPositions(nbt, "НораВход");
        this.shelterMemory.load(nbt, this.getWorld(), !this.нораОткрыть.isEmpty());
        this.workshopBlocks.load(nbt.getCompound("WorkshopBlocksV1"));
        if (this.нораОткрыть.isEmpty() && !this.shelterMemory.positions(this.getWorld()).isEmpty()) {
            this.нораОткрыть = this.shelterMemory.positions(this.getWorld());
        }
        this.notes.load(nbt);
        this.diary.load(nbt);
        this.дом.load(nbt);
        this.кровать.load(nbt);
        this.событияДома.load(nbt, this.getWorld().getTime());
        this.met.load(nbt);
        this.said.load(nbt, this.getWorld().getTime());
        this.дрова = nbt.contains("Дрова") ? Request.load(nbt.getCompound("Дрова")) : null;
        this.инвентарь.load(nbt.getCompound("Инвентарь"));
        this.уДома = nbt.getBoolean("УДома");
        this.домойПоКнопке = nbt.getBoolean("ДомойПоКнопке");
        this.caveHomeGuide = this.домойПоКнопке && nbt.getBoolean("CaveHomeGuide");
        this.caveSurfaceReached = this.уДома && nbt.getBoolean("CaveSurfaceReached");
        this.домойРазошлись = nbt.getBoolean("ДомойРазошлись");
        this.поздороваться = nbt.getBoolean("Поздороваться");
        this.здоровался = nbt.getBoolean("Здоровался");
        this.былРядом = nbt.getBoolean("БылРядом");
        this.заМнойДалеко = nbt.getBoolean("ЗаМнойДалеко");
        this.пешкомПослеСмерти = nbt.getBoolean("ПешкомПослеСмерти");
        this.твоихСмертей = nbt.contains("ТвоихСмертей") ? nbt.getInt("ТвоихСмертей") : -1;
        this.шахта.load(nbt);
        this.свояШахта.load(nbt, this.getWorld().getTime());
        discardForeignOwnerWork();
        this.разлука.load(nbt);
        this.долгийБег.load(nbt);
        this.подЗемлёй.load(nbt);
        this.кирка.load(nbt);
        this.постройки.load(nbt);
        this.другойМир.load(nbt);
        this.изЗаписи = true;
        this.голод.load(nbt, this.getWorld().getTime());
        this.постройка.load(nbt);
        this.дроваОтказ = nbt.getString("ДроваОтказ");
        this.switches.replaceAll((name, value) -> false);
        if (nbt.contains("Выключатели", net.minecraft.nbt.NbtElement.COMPOUND_TYPE)) {
            NbtCompound mine = nbt.getCompound("Выключатели");
            for (String name : this.switches.keySet()) {
                if (!mine.contains(name)) continue;
                this.switches.put(name, mine.getBoolean(name));
            }
        }
    }

    private static List<BlockPos> readShelterPositions(NbtCompound nbt, String key) {
        long[] values = nbt.getLongArray(key);
        java.util.LinkedHashSet<BlockPos> positions = new java.util.LinkedHashSet<>();
        for (int i = 0; i < Math.min(values.length,64); i++) positions.add(BlockPos.fromLong(values[i]));
        return List.copyOf(positions);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (offlineSnapshotId != null) nbt.putUuid("OfflineSnapshotV1", offlineSnapshotId);
        if (this.хозяин != null) nbt.putString("OwnerLanguage", dialogueLanguage());
        nbt.putBoolean("VisualOffhandV2", true);
        this.цветы.save(nbt);
        this.рыба.save(nbt);
        this.meters.save(nbt);
        this.усталость.save(nbt);
        nbt.putBoolean("Обморок", this.вОбмороке() || this.обморокСохранён);
        nbt.putBoolean("Погиб", this.погиб);
        attention.write(nbt, age);
        progress.write(nbt);
        relationships.write(nbt);
        reunion.write(nbt);
        if (this.хозяин != null) {
            nbt.putUuid("Хозяин", this.хозяин);
        }
        foodRequest.write(nbt);
        nbt.putInt("Проводы", this.проводить.ordinal());
        nbt.putBoolean("ПроводыОтказ", this.отказалиПроводить);
        nbt.putBoolean("ПроводыБросили", this.бросили);
        if (this.замуровал != null) {
            nbt.putLong("Замуровал", this.замуровал.asLong());
        }
        if (this.замуровалКто != null) {
            nbt.putUuid("ЗамуровалКто", this.замуровалКто);
        }
        this.снаряжение.сохранить(nbt);
        this.снаряжение.saveReturns(this, nbt);
        this.tasks.find(net.donila.friend.task.Замурован.class).saveDeparture(this, nbt);
        this.запасБлоков.сохранить(nbt);
        this.tasks.find(net.donila.friend.task.CraterRepair.class).save(nbt);
        this.стройки.save(nbt);
        this.заказДобычи.save(nbt);
        this.craftOrder.save(nbt);
        this.запасДерева.сохранить(nbt);
        this.запасЖелеза.сохранить(nbt);
        this.роща.сохранить(nbt);
        if (this.заМнойМесто != null) {
            nbt.putLong("ЗаМнойМесто", this.заМнойМесто.asLong());
        }
        nbt.putLong("ЗаМнойС", this.заМнойС);
        sleepMemory.write(nbt);
        grievances.write(nbt);
        nbt.putLongArray("НораОткрыть", this.нораОткрыть.stream().mapToLong(BlockPos::asLong).toArray());
        nbt.putBoolean("НораСтоя", this.нораСтоя);
        nbt.putLongArray("НораВход", this.нораВход.stream().mapToLong(BlockPos::asLong).toArray());
        this.shelterMemory.save(nbt, this.getWorld());
        nbt.put("WorkshopBlocksV1", this.workshopBlocks.save());
        this.notes.save(nbt);
        this.diary.save(nbt);
        this.дом.save(nbt);
        this.кровать.save(nbt);
        this.событияДома.save(nbt);
        this.met.save(nbt);
        this.said.save(nbt);
        if (this.дрова != null) {
            nbt.put("Дрова", (NbtElement)this.дрова.save());
        }
        nbt.put("Инвентарь", (NbtElement)this.инвентарь.save());
        nbt.putBoolean("УДома", this.уДома);
        nbt.putBoolean("ДомойПоКнопке", this.домойПоКнопке);
        nbt.putBoolean("CaveHomeGuide", this.caveHomeGuide);
        nbt.putBoolean("CaveSurfaceReached", this.caveSurfaceReached);
        nbt.putBoolean("ДомойРазошлись", this.домойРазошлись);
        nbt.putBoolean("Поздороваться", this.поздороваться);
        nbt.putBoolean("Здоровался", this.здоровался);
        nbt.putBoolean("БылРядом", this.былРядом);
        nbt.putBoolean("ЗаМнойДалеко", this.заМнойДалеко);
        nbt.putBoolean("ПешкомПослеСмерти", this.пешкомПослеСмерти);
        nbt.putInt("ТвоихСмертей", this.твоихСмертей);
        this.шахта.save(nbt);
        this.свояШахта.save(nbt);
        this.разлука.save(nbt);
        this.долгийБег.save(nbt);
        this.подЗемлёй.save(nbt);
        this.кирка.save(nbt);
        this.постройки.save(nbt);
        this.другойМир.save(nbt);
        this.голод.save(nbt);
        this.постройка.save(nbt);
        nbt.putString("ДроваОтказ", this.дроваОтказ);
        NbtCompound mine = new NbtCompound();
        for (Map.Entry<String, Boolean> one : this.switches.entrySet()) {
            mine.putBoolean(one.getKey(), one.getValue().booleanValue());
        }
        nbt.put("Выключатели", (NbtElement)mine);
        netherMemory.write(nbt, getWorld(), this.другойМир.netherJourney().enteringNether());
    }

    static {
        Diary.класс(СКАЗАЛ, Diary.Класс.ТЫ_И_ОН);
        Diary.класс(СКАЗАЛ_ЗВЕРЮ_ИГРОКА, Diary.Класс.ТЫ_И_ОН);
        Diary.класс(СКАЗАЛ_ЗВЕРЮ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(СКАЗАЛ_ПРО_НЕБО, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(БРОСИЛ_РАЗГОВОР, Diary.Класс.ОПАСНОСТЬ);
        Diary.класс(СКАЗАЛ_ПРО_ГРОХОТ, Diary.Класс.ОПАСНОСТЬ);
        Diary.класс(ВЗДРОГНУЛ, Diary.Класс.ОПАСНОСТЬ);
        Diary.класс(ДИНАМИТ_ИГРОКА, Diary.Класс.ТЫ_И_ОН);
        Diary.класс(ПОГИБ, Diary.Класс.ОПАСНОСТЬ);
        УДАР_НЕ_СБИВАЕТ_ДОМОЙ = true;
    }

    public static enum Проводить {
        НЕТ,
        ПРОСИТ,
        ПРОВОЖАЮТ;

    }

    public record Подобрал(ItemStack что, PlayerEntity от, long когда, long брошено, UUID entityId) {
        public Подобрал(ItemStack что, PlayerEntity от, long когда, long брошено) {
            this(что, от, когда, брошено, null);
        }
    }

    public record Хочет(Predicate<ItemEntity> что, long до) {
    }
}

