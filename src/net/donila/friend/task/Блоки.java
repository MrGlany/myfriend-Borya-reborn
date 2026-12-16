/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.ЗапасБлоков;
import net.donila.friend.task.УВхода;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Блоки
implements Task {
    static final int RANK = 1;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
    static final int ИДТИ_ДОЛЬШЕ = 400;
    static final int ДОЙТИ_ДОЛЬШЕ = 1200;
    static final int МЕСТ = 3;
    static final double РУКА = 4.5;
    static final double ТЫ_УШЁЛ = 8.0;
    static final double ТЫ_ПРОПАЛ = 24.0;
    static final int У_СУНДУКА = 10;
    private Шаг шаг;
    private Шаг решено;
    private long смотрелВ = -20L;
    private boolean кончил;
    private PlayerEntity ты;
    private ЗапасБлоков.Яма яма;
    private BlockPos цель;
    private BlockPos стать;
    private int мест;
    private final Set<BlockPos> неСтать = new HashSet<BlockPos>();
    private int trip = -1;
    private BlockPos послан;
    private long идтиДо;
    private long шагС;
    private boolean пришёл;
    private BlockPos сундук;
    private ContainerVisit visit;
    private ServerWorld workWorld;
    private long workRevision;
    private boolean уСундука;
    private boolean переложил;
    private long паузаДо;
    private int выкопал;
    private long выкопалВ;
    static final int БЕЗ_ТОЛКУ = 600;
    private int дойти = 1200;
    private int неВышло;
    private double дальПослал = Double.MAX_VALUE;
    private long идтиНеРаньше;

    @Override
    public String name() {
        if (this.шаг == Шаг.ВЗЯТЬ) {
            return "берёт блоки из сундука";
        }
        return this.шаг == Шаг.ПОЛОЖИТЬ ? "кладёт лишние блоки в сундук" : "копает себе землю";
    }

    @Override
    public int rank() {
        return 1;
    }

    boolean chestTrip() {
        return !кончил && (шаг == Шаг.ВЗЯТЬ || шаг == Шаг.ПОЛОЖИТЬ);
    }

    @Override
    public String doing() {
        if (this.шаг == Шаг.КОПАТЬ && !this.пришёл) {
            return "идёт на своё место";
        }
        if (this.шаг == Шаг.ВХОД && !this.пришёл) {
            return "идёт к месту у входа";
        }
        return this.цель == null ? "" : "копает " + this.цель.toShortString() + ", выкопал " + this.выкопал;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean копаетРядомСТобой(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Блоки)) return false;
        Блоки б = (Блоки)task;
        if (б.шаг != Шаг.РЯДОМ) return false;
        if (б.ты == null) return false;
        return true;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean копаетТут(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Блоки)) return false;
        Блоки б = (Блоки)task;
        if (б.шаг != Шаг.РЯДОМ) return false;
        if (б.ты != null) return false;
        return true;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean тыУшёл(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Блоки)) return false;
        Блоки б = (Блоки)task;
        if (б.ты == null) return false;
        if (who.запасБлоков().отпущен()) return false;
        if (!((double)who.distanceTo((Entity)б.ты) > 8.0)) return false;
        return true;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world;
        if (ЗапасБлоков.выключен() || who.задумался() || who.ordered() || who.isSleeping() || who.isTouchingWater() || who.вОбмороке() || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        Task сейчас = who.tasks().current();
        if (!(сейчас == null || сейчас instanceof NothingToDo || сейчас instanceof HomeIdle || сейчас instanceof УВхода)) {
            return false;
        }
        ЗапасБлоков запас = who.запасБлоков();
        if (сейчас instanceof УВхода) {
            this.решено = запас.можноУВхода() ? Шаг.ВХОД : null;
            this.ты = null;
            return this.решено != null;
        }
        if (запас.можноРядом()) {
            this.решено = Шаг.РЯДОМ;
            this.ты = запас.тыБлизко();
            return Threat.validCompanionRecipient(who, this.ты, 8.0);
        }
        if (запас.можноТут()) {
            this.решено = Шаг.РЯДОМ;
            this.ты = null;
            return true;
        }
        long t = мир.getTime();
        if (t - this.смотрелВ < 20L) {
            return this.решено != null && this.решено != Шаг.РЯДОМ;
        }
        this.смотрелВ = t;
        this.решено = this.чтоДома(who, мир, запас);
        this.ты = null;
        return this.решено != null;
    }

    private Шаг чтоДома(BoryaEntity who, ServerWorld мир, ЗапасБлоков запас) {
        Inventory inventory;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !запас.уСвоегоДома(who) || !((inventory = who.bag()) instanceof МешокБори)) {
            return null;
        }
        МешокБори мешок = (МешокБори)inventory;
        int всего = ЗапасБлоков.всего(who);
        if (всего > 128 && мешок.блоковВМешке() >= 64 && Блоки.сундукДома(who, мир, дом, true) != null) {
            return Шаг.ПОЛОЖИТЬ;
        }
        if (всего < 128 && мешок.canInsert(new ItemStack((ItemConvertible)Items.DIRT)) && Блоки.сундукДома(who, мир, дом, false) != null) {
            return Шаг.ВЗЯТЬ;
        }
        if (!запас.нужда() || !ЗапасБлоков.днём(мир) || Sleep.тыЛёг(мир, who) || who.meters().value("энергия") < 5.0) {
            return null;
        }
        ЗапасБлоков.Яма место = запас.место(who, мир, дом);
        if (место == null || мир.isRaining() && мир.hasRain(место.центр.up(2))) {
            return null;
        }
        return Шаг.КОПАТЬ;
    }

    @Override
    public void begin(BoryaEntity who) {
        BlockPos куда;
        this.шаг = this.решено == null ? Шаг.КОПАТЬ : this.решено;
        this.решено = null;
        this.смотрелВ = -20L;
        this.кончил = false;
        this.новая();
        this.trip = -1;
        this.послан = null;
        this.пришёл = false;
        this.сундук = null;
        this.visit = null;
        this.workWorld = null;
        this.workRevision = who.interactionRevision();
        this.уСундука = false;
        this.переложил = false;
        this.выкопал = 0;
        this.выкопалВ = who.getWorld().getTime();
        this.яма = null;
        this.неВышло = 0;
        this.идтиНеРаньше = 0L;
        this.дойти = 1200;
        this.дальПослал = Double.MAX_VALUE;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        this.workWorld = мир;
        if (this.ты != null && !Threat.validCompanionRecipient(who, this.ты, 24.0)) { this.кончил = true; return; }
        who.строить(who.естьЧемСтроить());
        who.копатьЗаБлоками(true);
        this.шагС = мир.getTime();
        ЗапасБлоков запас = who.запасБлоков();
        HomeMemory.Дом дом = who.дом().дом();
        switch (this.шаг.ordinal()) {
            case 0: 
            case 1: {
                this.сундук = дом == null ? null : Блоки.сундукДома(who, мир, дом, this.шаг == Шаг.ПОЛОЖИТЬ);
                this.visit = this.сундук == null ? null : ContainerVisit.captureHome(мир, this.сундук, who);
                this.кончил = this.visit == null;
                McFriend.LOGGER.info("Боря: блоки — {} {}", (this.шаг == Шаг.ВЗЯТЬ ? "иду взять из сундука" : "несу лишнее в сундук"), (this.сундук == null ? "—" : this.сундук.toShortString()));
                break;
            }
            case 2: {
                this.яма = дом == null ? null : запас.место(who, мир, дом);
                boolean bl = this.кончил = this.яма == null;
                if (this.яма != null && !запас.сказалУход()) {
                    PlayerEntity ты = Threat.companionPlayer(who, 16.0);
                    if (ты != null && !ты.isSpectator() && who.canSee((Entity)ты)) {
                        who.ответить(запас.переехало() ? Lines.БЛОКИ_ПЕРЕЕХАЛ : Lines.БЛОКИ_ИДУ, ты);
                    }
                    запас.сказалУход(true);
                }
                McFriend.LOGGER.info("Боря: блоки — иду копать землю на своё место {}, блоков {}", (this.яма == null ? "—" : this.яма.центр.toShortString()), ЗапасБлоков.всего(who));
                break;
            }
            case 3: {
                BlockPos где = this.ты != null ? this.ты.getBlockPos() : (запас.тутГде() != null ? запас.тутГде() : who.getBlockPos());
                this.яма = ЗапасБлоков.Яма.рядом(мир, где);
                if (this.ты != null && запас.рядомСказать(мир.getTime())) {
                    who.ответить(Lines.БЛОКИ_РЯДОМ, this.ты);
                }
                McFriend.LOGGER.info("Боря: блоки — копаю рядом {}, блоков {}", (this.ты != null ? "с тобой" : "с собой: ты отпустил"), ЗапасБлоков.всего(who));
                break;
            }
            case 4: {
                this.яма = запас.ямаУВхода(мир, who);
                this.кончил = this.яма == null;
                McFriend.LOGGER.info("Боря: блоки — иду копать у входа в шахту {}, блоков {}", (this.яма == null ? "—" : this.яма.центр.toShortString()), ЗапасБлоков.всего(who));
            }
        }
        куда = this.сундук != null ? this.сундук : (this.яма != null ? this.яма.центр : null);
        if (куда != null) {
            this.дойти = Math.max(1200, (int)(Math.sqrt(who.squaredDistanceTo(Vec3d.ofCenter((Vec3i)куда))) * 10.0));
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        ServerWorld мир;
        block10: {
            block9: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block9;
                мир = (ServerWorld)world;
                if (!this.кончил && validContext(who)) break block10;
            }
            return;
        }
        long сейчас = мир.getTime();
        switch (this.шаг.ordinal()) {
            case 0: 
            case 1: {
                this.уСундука(who, мир, сейчас);
                break;
            }
            case 2: 
            case 4: {
                this.копатьНаМесте(who, мир, сейчас);
                break;
            }
            case 3: {
                this.копать(who, мир, сейчас, who.дом().дом());
                if (this.кончил && this.ты != null) {
                    who.запасБлоков().рядомПусто();
                    break;
                }
                if (!this.кончил) break;
                who.запасБлоков().тутПусто(who);
            }
        }
    }

    private boolean validContext(BoryaEntity who) {
        return workWorld != null && who.getWorld() == workWorld && workRevision == who.interactionRevision()
                && who.isAlive() && !who.ordered() && !who.fleeing() && !who.выбирается()
                && (ты == null || Threat.validCompanionRecipient(who, ты, 24.0));
    }

    @Override
    public boolean done(BoryaEntity who) {
        World world;
        if (this.кончил || !validContext(who) || !((world = who.getWorld()) instanceof ServerWorld)) {
            return true;
        }
        ServerWorld мир = (ServerWorld)world;
        if (this.шаг == Шаг.ВЗЯТЬ || this.шаг == Шаг.ПОЛОЖИТЬ) {
            return false;
        }
        if (ЗапасБлоков.всего(who) >= 128 || ЗапасБлоков.закат(мир) || Sleep.тыЛёг(мир, who) || who.meters().value("энергия") < 3.0) {
            return true;
        }
        if (this.шаг == Шаг.КОПАТЬ) {
            return this.яма != null && мир.isRaining() && мир.hasRain(this.яма.центр.up(2));
        }
        if (this.шаг == Шаг.ВХОД) {
            return !who.шахта().ждётУВхода(who) || this.яма != null && мир.isRaining() && мир.hasRain(this.яма.центр.up(2));
        }
        if (this.ты != null && who.запасБлоков().отпущен()) {
            if (who.запасБлоков().уСвоегоДома(who)) {
                return true;
            }
            this.ты = null;
            McFriend.LOGGER.info("Боря: блоки — ты отпустил, пока копал рядом с тобой: копаю тут же, молча");
        }
        if (this.ты == null) {
            return !who.запасБлоков().отпущен() || мир.isRaining() && мир.hasRain(who.getBlockPos().up());
        }
        return !this.ты.isAlive() || this.ты.isSpectator() || (double)who.distanceTo((Entity)this.ты) > 24.0 || мир.isRaining() && мир.hasRain(this.ты.getBlockPos().up());
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        if (this.цель != null && workWorld != null) {
            workWorld.setBlockBreakingInfo(who.getId(), this.цель, -1);
        }
        if (this.visit != null) {
            this.visit.close();
            this.visit = null;
        }
        if (validContext(who) && this.шаг == Шаг.РЯДОМ && this.ты != null && who.tasks().вытесняет() instanceof Follow) {
            who.ответить(Lines.БЛОКИ_УБЕЖАЛ, this.ты);
        }
        if (this.выкопал > 0) {
            McFriend.LOGGER.info("Боря: блоки — выкопал {}, блоков {}", this.выкопал, ЗапасБлоков.всего(who));
        }
        who.hurry(false);
        who.строить(false);
        who.копатьЗаБлоками(false);
        this.новая();
        this.trip = -1;
        this.ты = null;
        this.яма = null;
        this.workWorld = null;
        this.решено = null;
        this.смотрелВ = -20L;
    }

    static BlockPos сундукДома(BoryaEntity who,ServerWorld мир,HomeMemory.Дом дом,boolean положить) {
        if(положить)return StockSorting.choose(who,мир,64,StockSorting.bag(who,МешокБори::блок,27));
        BlockPos лучший=null;double ближе=4096.0;
        for(BlockPos p:ДеревянныеВещи.складыДома(who,мир)){
            double d=who.squaredDistanceTo(Vec3d.ofCenter(p));
            if(d>=ближе||!Box.has(ChestKnowledge.remembered(who,мир,p),МешокБори::блок))continue;
            лучший=p;ближе=d;
        }
        return лучший;
    }

    private static boolean местоЕсть(Inventory ящик) {
        for (int i = 0; i < ящик.size(); ++i) {
            ItemStack s = ящик.getStack(i);
            if (!s.isEmpty() && (!МешокБори.блок(s) || s.getCount() >= s.getMaxCount())) continue;
            return true;
        }
        return false;
    }

    private void уСундука(BoryaEntity who, ServerWorld мир, long сейчас) {
        if (this.сундук == null || this.visit == null || (Box.autonomousAt(who, мир, this.сундук) == null && !SophisticatedStock.candidate(who,мир,this.сундук))) {
            this.кончил = true;
            return;
        }
        if (!this.уСундука) {
            if (!this.подойти(who, this.сундук, 1.8)) {
                if (сейчас - this.шагС > (long)this.дойти || this.неВышло >= 3) {
                    McFriend.LOGGER.info("Боря: блоки — до сундука {} не дошёл", this.сундук.toShortString());
                    this.кончил = true;
                }
                return;
            }
            who.stop();
            this.trip = -1;
            if (!visit.open(who)) { this.кончил = true; return; }
            Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
            this.уСундука = true;
            this.паузаДо = сейчас + 10L;
            return;
        }
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
        if (сейчас < this.паузаДо) {
            return;
        }
        if (!this.переложил) {
            Inventory inventory;
            Inventory ящик = visit.observation(who);
            if (ящик == null) { this.кончил = true; return; }
            if (ящик != null && (inventory = who.bag()) instanceof МешокБори) {
                МешокБори мешок = (МешокБори)inventory;
                int сколько;
                if(this.шаг==Шаг.ВЗЯТЬ){
                    int need=128-ЗапасБлоков.всего(who);
                    сколько=visit.modded()?visit.moveToBag(who,МешокБори::блок,need):Блоки.взять(ящик,мешок,need);
                    if(visit.modded())мешок.добратьБлоки();
                } else {
                    int limit=ЗапасБлоков.всего(who)-128;
                    var allowed=StockSorting.accepted(who,visit,StockSorting.bag(who,МешокБори::блок,27));
                    сколько=0;
                    for(int i=0;i<27&&сколько<limit;i++){
                        var stack=мешок.getStack(i);
                        if(МешокБори.блок(stack)&&allowed.test(stack))
                            сколько+=visit.depositBag(who,i,Math.min(stack.getCount(),limit-сколько));
                    }
                }
                McFriend.LOGGER.info("Боря: блоки — {} {} шт., блоков {}", new Object[]{this.шаг == Шаг.ВЗЯТЬ ? "взял из сундука" : "положил в сундук", сколько, ЗапасБлоков.всего(who)});
            }
            who.swingHand(Hand.MAIN_HAND);
            this.переложил = true;
            this.паузаДо = сейчас + 10L;
            return;
        }
        visit.close();
        this.visit = null;
        this.кончил = true;
    }

    private static int взять(Inventory ящик, МешокБори мешок, int надо) {
        int взял = 0;
        for (int i = 0; i < ящик.size() && взял < надо; ++i) {
            ItemStack s = ящик.getStack(i);
            if (!МешокБори.блок(s)) continue;
            int n = Math.min(s.getCount(), надо - взял);
            ItemStack часть = s.copyWithCount(n);
            ItemStack ост = мешок.addStack(часть);
            int легло = n - ост.getCount();
            s.decrement(легло);
            взял += легло;
            if (s.isEmpty()) {
                ящик.setStack(i, ItemStack.EMPTY);
            }
            if (легло < n) break;
        }
        ящик.markDirty();
        мешок.добратьБлоки();
        return взял;
    }

    private static int положить(МешокБори мешок, Inventory ящик, int лишнее) {
        int положил = 0;
        for (int i = 0; i < 27 && положил < лишнее; ++i) {
            ItemStack s = мешок.getStack(i);
            if (!МешокБори.блок(s)) continue;
            int n = Math.min(s.getCount(), лишнее - положил);
            ItemStack часть = s.copyWithCount(n);
            int легло = n - Блоки.вЯщик(ящик, часть).getCount();
            s.decrement(легло);
            положил += легло;
            if (s.isEmpty()) {
                мешок.setStack(i, ItemStack.EMPTY);
            }
        }
        мешок.markDirty();
        ящик.markDirty();
        return положил;
    }

    private static ItemStack вЯщик(Inventory ящик, ItemStack s) {
        return Box.insert(ящик, s);
    }

    private void копатьНаМесте(BoryaEntity who, ServerWorld мир, long сейчас) {
        if (this.яма == null) {
            this.кончил = true;
            return;
        }
        if (!this.пришёл) {
            double до = Math.hypot(who.getX() - ((double)this.яма.центр.getX() + 0.5), who.getZ() - ((double)this.яма.центр.getZ() + 0.5));
            if (до > (double)this.яма.радиус + 3.0) {
                if (!(this.подойти(who, this.яма.центр.up(), (double)this.яма.радиус + 2.0) || сейчас - this.шагС <= (long)this.дойти && this.неВышло < 3)) {
                    this.плохое(who);
                    this.кончил = true;
                }
                return;
            }
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.trip = -1;
            this.пришёл = true;
            who.hurry(false);
            this.выкопалВ = сейчас;
        }
        this.копать(who, мир, сейчас, who.дом().дом());
    }

    private void копать(BoryaEntity who, ServerWorld мир, long сейчас, HomeMemory.Дом дом) {
        if (this.яма == null) {
            this.кончил = true;
            return;
        }
        if (this.цель != null && !ЗапасБлоков.Яма.можноКопать(мир, this.цель, дом, this.ты)) {
            мир.setBlockBreakingInfo(who.getId(), this.цель, -1);
            this.новая();
        }
        if (this.цель == null) {
            if (!who.isOnGround()) {
                return;
            }
            if (сейчас - this.выкопалВ > 600L) {
                McFriend.LOGGER.info("Боря: блоки — {} с ни одного блока, тут не выходит", 30);
                this.плохое(who);
                this.кончил = true;
                return;
            }
            this.цель = this.яма.следующая(мир, who, дом, this.ты);
            if (this.цель == null) {
                McFriend.LOGGER.info("Боря: блоки — тут копать больше нечего, {}", this.яма.центр.toShortString());
                this.кончил = true;
                return;
            }
        }
        BlockPos б = this.цель;
        if (who.isOnGround() && Блоки.достать(мир, who.getPos(), who.getEyePos(), б)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.trip = -1;
            who.копаетДелом();
            if (Burrow.выкопать(who, мир, б, this)) {
                ++this.выкопал;
                this.выкопалВ = сейчас;
                this.новая();
            }
            return;
        }
        if (this.trip >= 0 && who.trip() == this.trip && сейчас < this.идтиДо) {
            return;
        }
        if (this.стать != null) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.неСтать.add(this.стать);
            ++this.мест;
        }
        this.trip = -1;
        BlockPos blockPos = this.стать = this.мест < 3 ? this.место(мир, who, б) : null;
        if (this.стать == null) {
            this.яма.пропущено.add(б.asLong());
            this.новая();
            return;
        }
        who.строить(false);
        who.вплавь(false);
        who.hurry(false);
        if (who.WalkTo(this.стать)) {
            this.trip = who.trip();
        }
        this.идтиДо = сейчас + 400L;
    }

    private void плохое(BoryaEntity who) {
        if (this.шаг == Шаг.КОПАТЬ) {
            who.запасБлоков().плохоеМесто();
        } else if (this.шаг == Шаг.ВХОД) {
            who.запасБлоков().плохоеУВхода();
        }
    }

    private void новая() {
        this.цель = null;
        this.стать = null;
        this.мест = 0;
        this.неСтать.clear();
    }

    private boolean подойти(BoryaEntity who, BlockPos куда, double близко) {
        double dz;
        double dx = who.getX() - ((double)куда.getX() + 0.5);
        if (Math.hypot(dx, dz = who.getZ() - ((double)куда.getZ() + 0.5)) <= близко && Math.abs(who.getY() - (double)куда.getY()) < 2.5) {
            return true;
        }
        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        boolean ушла = this.послан == null || this.послан.getSquaredDistance((Vec3i)куда) > 9.0;
        long сейчас = who.getWorld().getTime();
        if ((!идёт || ушла) && сейчас >= this.идтиНеРаньше) {
            double даль = Math.hypot(dx, dz);
            if (!идёт && !ушла && this.trip >= 0 && даль > this.дальПослал - 1.0) {
                ++this.неВышло;
            }
            who.вплавь(true);
            who.строить(who.естьЧемСтроить());
            who.копатьЗаБлоками(true);
            who.hurry(даль > 16.0);
            if (who.WalkTo(куда)) {
                this.trip = who.trip();
                this.послан = куда.toImmutable();
            } else {
                ++this.неВышло;
            }
            this.дальПослал = даль;
            this.идтиНеРаньше = сейчас + 20L;
        }
        return false;
    }

    private BlockPos место(ServerWorld мир, BoryaEntity who, BlockPos б) {
        double рост = who.getHeight();
        double глаза = who.getStandingEyeHeight();
        BlockPos лучшее = null;
        double ближе = Double.MAX_VALUE;
        for (int dx = -4; dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
                for (int dy = -3; dy <= 2; ++dy) {
                    double д;
                    Vec3d ноги;
                    BlockPos м = б.add(dx, dy, dz);
                    if (this.неСтать.contains(м) || !мир.isChunkLoaded(м.getX() >> 4, м.getZ() >> 4) || Terrain.wet((BlockView)мир, м) || !Terrain.standable((BlockView)мир, м, рост) || !Блоки.достать(мир, ноги = Vec3d.ofBottomCenter((Vec3i)м), ноги.add(0.0, глаза, 0.0), б) || !((д = who.getPos().squaredDistanceTo(ноги)) < ближе)) continue;
                    ближе = д;
                    лучшее = м;
                }
            }
        }
        return лучшее;
    }

    static boolean достать(ServerWorld мир, Vec3d ноги, Vec3d глаза, BlockPos б) {
        if (глаза.distanceTo(Vec3d.ofCenter((Vec3i)б)) > 4.5) {
            return false;
        }
        if (BlockPos.ofFloored((double)ноги.x, (double)(ноги.y - 0.01), (double)ноги.z).equals(б)) {
            return true;
        }
        return Блоки.видно(мир, глаза, б);
    }

    private static boolean видно(ServerWorld мир, Vec3d глаза, BlockPos б) {
        double[] к;
        for (double x : к = new double[]{0.05, 0.5, 0.95}) {
            for (double y : к) {
                for (double z : к) {
                    Vec3d точка;
                    BlockHitResult луч;
                    if ((x == 0.5 ? 0 : 1) + (y == 0.5 ? 0 : 1) + (z == 0.5 ? 0 : 1) == 2 || (луч = мир.raycast(new RaycastContext(глаза, точка = new Vec3d((double)б.getX() + x, (double)б.getY() + y, (double)б.getZ() + z), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, ShapeContext.absent()))).getType() != HitResult.Type.MISS && !луч.getBlockPos().equals(б)) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private static enum Шаг {
        ВЗЯТЬ,
        ПОЛОЖИТЬ,
        КОПАТЬ,
        РЯДОМ,
        ВХОД;

    }
}

