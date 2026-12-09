/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Появление;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.mind.Settings;
import net.donila.friend.perception.Ears;
import net.donila.friend.talk.Hears;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Idle;
import net.donila.friend.task.Shelter;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Survey;
import net.donila.friend.task.Task;
import net.donila.friend.task.Threat;
import net.donila.friend.task.Watched;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Следит;
import net.donila.friend.task.Теснота;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

public class NothingToDo
implements Task {
    private final boolean дома;
    private Object хозяин = this;
    static final double LEASH = 32.0;
    static final double WANDER_MIN = 4.0;
    static final double WANDER_MAX = 28.0;
    static final double FAR = 64.0;
    static final double SHORT_MAX = 10.0;
    static final int CHECK_EVERY = 20;
    static final int ВОДА_ЖДАТЬ = 20;
    static final double ROOM = 24.0;
    static final double ROOM_ПОД_ЗЕМЛЁЙ = 6.0;
    private boolean тыПодЗемлёй;
    static final int WANDER_TRIES = 16;
    static final int WANDER_SPAN = 6;
    static final double NEAR = 2.5;
    static final int PAUSE_FIRST = 40;
    static final int PAUSE_MOST = 600;
    static final int WANDER_LIMIT = 900;
    static final int LOOK_LIMIT = 600;
    static final float INSPECT_CHANCE = 0.65f;
    static final int INSPECT_GAP = 300;
    static final int SEEN_FOR = 2400;
    static final int SIGHT_RADIUS = 12;
    static final int SIGHT_HEIGHT = 4;
    static final int SIGHT_TRIES = 4;
    static final double LOOK_REACH = 3.5;
    static final double СКВОЗЬ_СТЕКЛО = 6.0;
    static final int LOOK_MIN = 30;
    static final int LOOK_MAX = 50;
    static final int GLANCE_MIN = 40;
    static final int GLANCE_MAX = 60;
    static final int GLANCE_GAP = 400;
    static final float ПОГЛАЗЕТЬ = 0.5f;
    static final double ПОГЛЯДЫВАТЬ = 10.0;
    static final int ВЗГЛЯД_ОТ = 40;
    static final int ВЗГЛЯД_ДО = 80;
    static final int СМОТРИТ_ОТ = 30;
    static final int СМОТРИТ_ДО = 60;
    static final double ПЕРЕСТРОИТЬ = 2.5;
    static final int ПРОВЕРЯТЬ = 10;
    static final int ПОСМОТРЕЛ = 10;
    static final int ЖДАТЬ_ПРИЦЕЛ = 100;
    static final double ПРОСЬБА = 24.0;
    static final int НЕБО_ОТ = 1200;
    static final int НЕБО_ДО = 6000;
    static final int НА_НЕБО_ОТ = 60;
    static final int НА_НЕБО_ДО = 100;
    static final int НЕБО_СНОВА = 100;
    static final double НЕБО_НИЖЕ = 0.1;
    static final double ДО_НЕБА = 100.0;
    static final int НОВОЛУНИЕ = 4;
    static final float ПОВЕРНУЛСЯ = 15.0f;
    static final int ПОВОРОТ_ДОЛЬШЕ = 40;
    static final int ОГЛЯДЕТЬСЯ = 10;
    static final int УСТАВИЛСЯ_ОТ = 40;
    static final int УСТАВИЛСЯ_ДО = 60;
    static final int УСТАВИЛСЯ_ГОВОРИТ = 120;
    static final int ГЛЯНУЛ_И_ГОВОРИТ = 20;
    static final int ОТВЁЛ_ВЗГЛЯД = 20;
    static final int ГЛЯДЕТЬ_ДОЛЬШЕ = 200;
    static final int НЕ_ОТВЕЧАТЬ = 400;
    static final int НЕ_ОТВЕЧАТЬ_СРАЗУ = 40;
    static final int LOOK_INNER = 1;
    static final int LOOK_OUTER = 2;
    static final int LOOK_DOWN = 2;
    static final int LOOK_UP = 1;
    public static final long МЫСЛЬ_МОЛЧАТЬ = 900L;
    static final double МЫСЛЬ_ТЫ_БЛИЖЕ = 16.0;
    static final double МЫСЛЬ_ВДАЛЬ = 24.0;
    private int мысльНеРаньше;
    private Phase phase = Phase.REST;
    private boolean хочуСказать;
    private boolean сказал;
    private int прицел;
    private int ждёмПрицел;
    private boolean удивился;
    private int взгляд = 0;
    private int кусок = -1;
    private Entity глядитНа;
    private int глядеть;
    private int доВзгляда;
    private Vec3d зверьБыл;
    private int догоняем;
    private Lines.Фраза реплика;
    private Identifier animalSpeech;
    private int left;
    private final Idle idle = new Idle(false);
    private final NearbySurvey nearby = new NearbySurvey();
    private final Survey осмотр = new Survey(nearby);
    private final Следит следит = new Следит();
    private int trip = -1;
    private BlockPos target;
    private int walked;
    private int fails;
    private boolean company;
    private int nextCheck;
    private PlayerEntity player;
    private Sights.Thing sight;
    private boolean велели;
    private int nextInspect;
    private int nextGlance;
    private int nextSky;
    private Identifier небо;
    private BlockPos кудаИдти;
    private Phase зачемИдти;
    private int поворотТиков;
    private int огляделся;
    private int заметитЗа = 60;
    private int отвёл;
    private int вОтветТиков;
    private int неОтвечатьДо;
    private int неОглядыватьсяДо;
    private Vec3d тыСмотришь;
    private int тыСмотришьТиков;
    private int неТудаЖеДо;
    static final double СЛЫШИТ = 12.0;
    static final int ОГЛЯНУТЬСЯ = 30;
    static final int НЕ_ОГЛЯДЫВАТЬСЯ = 160;
    static final int ТЫ_УСТАВИЛСЯ = 40;
    static final int ТУДА_ЖЕ = 40;
    static final int НЕ_ТУДА_ЖЕ = 400;
    static final double ТА_ЖЕ = 1.5;
    static final int ТУДА_ЖЕ_КАЖДЫЕ = 5;
    static final double ТЫ_ДАЛЬ = 24.0;
    static final double ПРИМЕТНОЕ_ОТ = 3.0;
    static final double ПРИМЕТНОЕ_ДО = 12.0;
    static final double К_ПРИМЕТНОМУ = 0.4;
    static final int РАЗГЛЯДЫВАТЬ = 40;
    private Sights.Приметное кПримете;
    private final Map<Object, Integer> seen = new HashMap<Object, Integer>();
    private boolean ждётНочи;
    static final int ПОДАЛЬШЕ_ОТ = 3;
    static final int ПОДАЛЬШЕ_ДО = 4;
    static final int ПОДАЛЬШЕ_ВВЕРХ = 3;
    static final double ПОД_ДОЖДЁМ_ДАЛЬ = 4.0;
    static final int ПОД_ДОЖДЁМ_ПОПЫТОК = 6;

    public NothingToDo() {
        this(false);
    }

    NothingToDo(boolean дома) {
        this.дома = дома;
    }

    void хозяин(Object чей) {
        this.хозяин = чей;
    }

    private Vec3d якорь(BoryaEntity who) {
        if (this.дома) {
            HomeMemory.Дом дом = who.дом().дом();
            return дом == null ? null : new Vec3d(дом.x(), (double)дом.низ(), дом.z());
        }
        return this.player == null ? null : this.player.getPos();
    }

    boolean слышат(BoryaEntity who) {
        return !this.дома || !who.молчитБезТебя();
    }

    private double room() {
        return this.тыПодЗемлёй ? 6.0 : 24.0;
    }

    @Override
    public String name() {
        return "nothing to do";
    }

    @Override
    public int rank() {
        return 0;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        this.notice(who);
        return this.company;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.target = null;
        this.sight = null;
        this.fails = 0;
        who.hurry(false);
        this.rest(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        this.ждётНочи = who.ждётНочиУ() != null;
        this.notice(who);
        if (!this.company) {
            return;
        }
        nearby.tick(who, who.age, who.getRandom());
        Identifier велено = who.велено();
        if (велено != null) {
            this.поПросьбе(who, велено);
        }
        boolean глазаМои = this.phase == Phase.REST && this.глядитНа == null || this.phase == Phase.PAUSE || this.phase == Phase.GLANCE || this.phase == Phase.WANDER || this.phase == Phase.TURN || this.phase == Phase.LOOK_GO;
        this.следит.tick(who, this.player, глазаМои && this.phase != Phase.TURN && this.можноОтвлечься(who), глазаМои);
        if (this.следит.сел()) {
            if (this.walking(who)) {
                who.stop();
            }
            this.idle.halt();
            this.rest(who);
        }
        Watched взгляд = who.watched();
        boolean смотрит = взгляд.смотрит();
        if (взгляд.началось()) {
            this.заметитЗа = this.between(who, 40, 60);
        }
        if (this.phase != Phase.EYE && смотрит && this.player != null && взгляд.копилка() >= this.заметитЗа && who.age >= this.неОтвечатьДо && this.можноОтвлечься(who)) {
            this.вОтвет(who);
        }
        this.уши(who);
        this.тудаЖе(who, смотрит);
        this.мелочь(who);
        switch (this.phase.ordinal()) {
            case 0: {
                Identifier небо;
                boolean взглядЗанят;
                if (!this.следит.присел()) {
                    this.idle.tick(who, true);
                }
                if (!(взглядЗанят = who.оДожде().держитВзгляд())) {
                    this.поглядывать(who);
                }
                if (this.глядитНа == null && !взглядЗанят && !this.следит.занят()) {
                    this.осмотр.tick(who);
                }
                boolean вода = who.вода().занят(who);
                Identifier identifier = небо = this.idle.stepping() || вода || who.враги().настороже() ? null : this.пораНаНебо(who);
                if (!this.idle.stepping() && !вода && !взглядЗанят && this.пораДумать(who)) {
                    this.думать(who);
                    break;
                }
                if (небо != null) {
                    this.наНебо(who, небо);
                    break;
                }
                if (--this.left > 0 || this.idle.stepping()) break;
                if (вода) {
                    this.left = 20;
                    break;
                }
                this.afterRest(who);
                break;
            }
            case 1: {
                if (this.сталУгрозой(who)) {
                    return;
                }
                if (this.догнать(who)) {
                    return;
                }
                Walk walk = this.walk(who, 600);
                if (walk == Walk.ARRIVED) {
                    this.lookAt(who);
                    break;
                }
                if (walk != Walk.FAILED) break;
                this.pause(who, "не подошёл к " + this.sight.what());
                this.sight = null;
                who.eyes().отпустить();
                break;
            }
            case 2: {
                this.inspecting(who);
                break;
            }
            case 3: {
                this.glancing(who);
                break;
            }
            case 4: 
            case 5: {
                this.смотритНаНебо(who);
                break;
            }
            case 6: {
                this.думает(who);
                break;
            }
            case 7: {
                this.поворачивается(who);
                break;
            }
            case 8: {
                this.глядитВОтвет(who);
                break;
            }
            case 9: {
                if (!who.вода().занят(who) && !who.оДожде().держитВзгляд() && this.пораДумать(who)) {
                    this.думать(who);
                    break;
                }
                this.arrive(who, this.walk(who, 900));
                break;
            }
            case 10: {
                this.idle.tick(who, false);
                if (!who.оДожде().держитВзгляд() && !this.следит.занят()) {
                    this.осмотр.tick(who);
                }
                if (!who.вода().занят(who) && !who.оДожде().держитВзгляд() && this.пораДумать(who)) {
                    this.думать(who);
                    break;
                }
                if (--this.left > 0) break;
                this.roam(who);
            }
        }
        if (this.phase != Phase.REST && this.phase != Phase.PAUSE) {
            this.idle.halt();
            this.осмотр.сброс(who);
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.diary().сводка();
        if (this.walking(who)) {
            who.stop();
        }
        who.hurry(false);
        who.безЛопаты(false);
        if (!this.company) {
            McFriend.LOGGER.info("Боря: игрока нет ближе {} блоков — стою, жду", String.format("%.0f", 64.0));
        }
        this.idle.halt();
        this.осмотр.сброс(who);
        nearby.clear();
        this.следит.кончил();
        who.eyes().отпустить();
        who.присесть(false);
        if (this.phase == Phase.LOOK_AT && this.удивился) {
            who.eyes().погасить(this.взгляд);
        }
        if (this.phase == Phase.SKY || this.phase == Phase.MOON || this.phase == Phase.EYE) {
            who.eyes().погасить(this.взгляд);
        }
        this.trip = -1;
        this.target = null;
        this.sight = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !this.company;
    }

    @Override
    public String doing() {
        String занят = this.занят();
        return this.ждётНочи ? "ждёт ночи у кровати · " + занят : занят;
    }

    private String занят() {
        if (this.следит.занят()) {
            return this.следит.присел() ? "смотрит, как ты строишь" : "следит за тобой";
        }
        String что = this.осмотр.что();
        if (this.phase == Phase.REST && this.idle.stepping()) {
            return что.isEmpty() ? "переступает" : "переступает · " + что;
        }
        if (!(this.phase != Phase.REST && this.phase != Phase.PAUSE || что.isEmpty())) {
            return this.phase.label + " · " + что;
        }
        return this.phase.label;
    }

    private void rest(BoryaEntity who) {
        Settings settings = Settings.get();
        this.phase = Phase.REST;
        this.left = this.between(who, settings.idleStandMinTicks(), settings.idleStandMaxTicks());
        this.глядитНа = null;
        this.глядеть = 0;
        this.доВзгляда = this.between(who, 20, 40);
        this.idle.reset(who, this.columns(who));
    }

    private void afterRest(BoryaEntity who) {
        this.seen.values().removeIf(until -> until <= who.age);
        Visit молча;
        Visit зверь;
        this.неГлядеть(who);
        Vec3d якорь = this.якорь(who);
        Visit crop = якорь == null ? null : this.cropVisit(who, якорь);
        if (crop != null) {
            this.nextInspect = who.age + INSPECT_GAP;
            this.inspect(who, crop);
            return;
        }
        Visit visit = зверь = якорь == null ? null : this.зверьРядом(who, якорь);
        if (зверь != null) {
            this.nextInspect = who.age + INSPECT_GAP;
            this.inspect(who, зверь);
            return;
        }
        if (якорь != null && who.getRandom().nextFloat() < 0.5f && (молча = this.зверьПоглазеть(who, якорь)) != null) {
            this.inspect(who, молча);
            return;
        }
        if (who.age >= this.nextInspect && who.getRandom().nextFloat() < INSPECT_CHANCE) {
            Visit visit2;
            this.nextInspect = who.age + INSPECT_GAP;
            Visit visit3 = visit2 = якорь == null ? null : this.visit(who, якорь);
            if (visit2 != null) {
                this.inspect(who, visit2);
                return;
            }
        }
        this.afterLook(who);
    }

    private void inspect(BoryaEntity who, Visit visit) {
        this.неГлядеть(who);
        this.sight = visit.thing();
        this.велели = false;
        this.seen.put(this.sight.key(), who.age + SEEN_FOR);
        if (visit.spot() == null) {
            this.lookAt(who);
            return;
        }
        McFriend.LOGGER.info("Боря: пойду посмотрю — {} в {}", this.sight.what(), this.sight.where().toShortString());
        if (this.sight.animal() != null) {
            who.eyes().смотреть(this.sight.animal());
            this.зверьБыл = this.sight.animal().getPos();
            this.догоняем = 0;
        }
        this.go(who, visit.spot(), Phase.LOOK_GO);
    }

    private void lookAt(BoryaEntity who) {
        if (this.sight != null && this.sight.animal() != null && !this.visible(who, this.sight.animal())) {
            this.бросить(who, this.sight.what() + " — отсюда не видно");
            return;
        }
        this.phase = Phase.LOOK_AT;
        this.left = this.between(who, 30, 50);
        this.прицел = 0;
        this.ждёмПрицел = 0;
        this.сказал = false;
        this.удивился = false;
        this.кусок = -1;
        this.хочуСказать = this.сказатьМожно(who);
        if (this.sight.animal() != null) {
            who.eyes().смотреть(this.sight.animal());
            who.присесть(true);
        } else if (this.sight.cell() != null && this.sight.still(who, 4.5)
                && Sights.видноТочку(who, who.getEyePos(), this.sight.point())) {
            who.eyes().смотреть(this.sight.point(), false);
            if (who.getWorld().getBlockState(this.sight.cell()).getBlock() instanceof net.minecraft.block.CropBlock crop
                    && this.слышат(who) && !who.bubble().говорит() && who.bubble().молчит() >= 400) {
                Identifier line = McFriend.id(crop.isMature(who.getWorld().getBlockState(this.sight.cell())) ? "idle_crop_ripe" : "idle_crop_growing");
                net.donila.friend.talk.Remark.сказать(who, line, this.хозяин);
            }
        }
    }

    private void inspecting(BoryaEntity who) {
        if (this.сталУгрозой(who)) {
            return;
        }
        if (this.sight == null || !this.sight.still((Entity)who, 24.0)) {
            this.sight = null;
            who.eyes().отпустить();
            who.присесть(false);
            this.afterLook(who);
            return;
        }
        if (this.хочуСказать && !this.сказал) {
            this.выждатьИСказать(who);
            return;
        }
        if (who.bubble().говорит()) {
            this.лицоПоКуску(who);
            this.слушает(who);
            return;
        }
        if (--this.left <= 0) {
            this.sight = null;
            who.eyes().отпустить();
            who.присесть(false);
            this.afterLook(who);
        }
    }

    private void поглядывать(BoryaEntity who) {
        if (this.глядитНа != null) {
            boolean пропал;
            boolean bl = пропал = !this.глядитНа.isAlive() || (double)this.глядитНа.distanceTo((Entity)who) > 15.0 || Threat.угроза(this.глядитНа);
            if (--this.глядеть <= 0 || пропал) {
                this.неГлядеть(who);
            }
            return;
        }
        if (--this.доВзгляда > 0) {
            return;
        }
        this.доВзгляда = this.between(who, 40, 80);
        Entity зверь = this.ближайшийЗверь(who);
        if (зверь == null) {
            return;
        }
        this.глядитНа = зверь;
        this.глядеть = this.between(who, 30, 60);
        who.eyes().смотреть(зверь);
    }

    private void неГлядеть(BoryaEntity who) {
        if (this.глядитНа != null) {
            who.eyes().отпустить();
        }
        this.глядитНа = null;
        this.глядеть = 0;
    }

    private Entity ближайшийЗверь(BoryaEntity who) {
        ArrayList<Entity> видно = new ArrayList<Entity>();
        for (Entity рядом : who.getWorld().getOtherEntities((Entity)who, who.getBoundingBox().expand(10.0), Sights::живое)) {
            if (!this.visible(who, рядом)) continue;
            видно.add(рядом);
        }
        return видно.isEmpty() ? null : (Entity)видно.get(who.getRandom().nextInt(видно.size()));
    }

    private Visit зверьПоглазеть(BoryaEntity who, Vec3d якорь) {
        this.seen.values().removeIf(until -> until <= who.age);
        ArrayList<Sights.Thing> звери = new ArrayList<Sights.Thing>();
        for (Sights.Thing вещь : this.things(who)) {
            if (вещь.animal() == null || this.seen.containsKey(вещь.key()) || ПодЗемлёй.первуюОставить(who, вещь.animal()) || !(вещь.where().getSquaredDistance((Position)якорь) <= this.room() * this.room())) continue;
            звери.add(вещь);
        }
        while (!звери.isEmpty()) {
            Sights.Thing вещь = (Sights.Thing)звери.remove(who.getRandom().nextInt(звери.size()));
            if (this.отсюда(who, вещь)) {
                return new Visit(вещь, null);
            }
            BlockPos где = this.гдеВстать(who, вещь.where(), вещь.animal());
            if (где == null) continue;
            return new Visit(вещь, где);
        }
        return null;
    }

    private boolean догнать(BoryaEntity who) {
        if (this.sight == null || this.sight.animal() == null || this.зверьБыл == null) {
            return false;
        }
        if (++this.догоняем % 10 != 0) {
            return false;
        }
        Entity зверь = this.sight.animal();
        if (this.догоняем > 600) {
            this.бросить(who, "догонял " + this.sight.what() + " и не догнал");
            return true;
        }
        if (this.отсюда(who, this.sight)) {
            if (this.walking(who)) who.stop();
            this.trip = -1;
            this.lookAt(who);
            return true;
        }
        if (зверь.getPos().distanceTo(this.зверьБыл) <= 2.5) {
            return false;
        }
        BlockPos где = this.гдеВстать(who, зверь.getBlockPos(), зверь);
        if (где == null) {
            this.бросить(who, this.sight.what() + " ушла туда, где не встать рядом");
            return true;
        }
        McFriend.LOGGER.info("Боря: {} ушла — перестраиваю дорогу к {}", this.sight.what(), где.toShortString());
        this.зверьБыл = зверь.getPos();
        int сколько = this.догоняем;
        this.go(who, где, Phase.LOOK_GO);
        this.догоняем = сколько;
        return true;
    }

    private boolean отсюда(BoryaEntity who, Sights.Thing вещь) {
        double даль = вещь.point().distanceTo(who.getEyePos());
        Entity зверь = вещь.animal();
        if (даль <= 3.5) {
            if (зверь != null) return this.visible(who, зверь);
            return !(who.getWorld().getBlockState(вещь.cell()).getBlock() instanceof net.minecraft.block.CropBlock)
                    || Sights.видноТочку(who, who.getEyePos(), вещь.point());
        }
        return зверь != null && даль <= 6.0 && this.throughGlass(who, зверь);
    }

    private BlockPos гдеВстать(BoryaEntity who, BlockPos где, Entity зверь) {
        BlockPos вплотную;
        World world;
        Predicate<BlockPos> видно;
        boolean crop = зверь == null && who.getWorld().getBlockState(где).getBlock() instanceof net.minecraft.block.CropBlock;
        Predicate<BlockPos> predicate = видно = зверь == null ? клетка -> !crop || Sights.видноТочку(who, Vec3d.ofBottomCenter(клетка).add(0, who.getStandingEyeHeight(), 0), Vec3d.ofCenter(где)) : клетка -> this.visibleFrom(who, (BlockPos)клетка, зверь);
        if (who.погода().вСухомУДождя() && (world = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            Predicate<BlockPos> откуда = видно;
            видно = клетка -> Shelter.сухо(мир, клетка) && откуда.test((BlockPos)клетка);
        }
        if ((вплотную = Spots.near((BlockView)who.getWorld(), this.columns(who), где, 1, 2, 2, 1, who.getBlockPos(), who.getHeight(), видно)) != null || зверь == null) {
            return вплотную;
        }
        return Spots.near((BlockView)who.getWorld(), this.columns(who), где, 3, 4, 2, 3, who.getBlockPos(), who.getHeight(), видно);
    }

    private boolean сталУгрозой(BoryaEntity who) {
        if (this.sight == null || this.sight.animal() == null || !Threat.угроза(this.sight.animal())) {
            return false;
        }
        who.bubble().оборвать(this.хозяин);
        if (this.phase == Phase.LOOK_AT && this.удивился) {
            who.eyes().погасить(this.взгляд);
        }
        who.присесть(false);
        String кто = this.зовут(this.sight.animal());
        who.diary().write(who.getWorld().getTime(), "бросил разговор", "", "", 1, this.name(), кто + " злится на нас", кто);
        this.бросить(who, this.sight.what() + " злится на нас — разговор кончен");
        return true;
    }

    private void бросить(BoryaEntity who, String почему) {
        if (this.walking(who)) {
            who.stop();
        }
        this.trip = -1;
        this.pause(who, почему);
        this.sight = null;
        this.зверьБыл = null;
        who.eyes().отпустить();
    }

    private void выждатьИСказать(BoryaEntity who) {
        if (who.eyes().наЦели()) {
            if (!this.удивился) {
                if (animalSpeech == null || !this.visible(who, this.sight.animal())) {
                    this.хочуСказать = false;
                    return;
                }
                this.реплика = Lines.про(animalSpeech, this.sight.animal(), who.met(), who.getRandom());
                this.взгляд = this.реплика.взглядНачала();
                float держать = 0.5f + this.реплика.прогон(0);
                who.eyes().выходка(this.взгляд, держать);
                this.удивился = true;
            }
            if (++this.прицел >= 10) {
                this.сказатьПро(who, this.sight.animal(), this.реплика);
                this.сказал = true;
            }
            return;
        }
        this.прицел = 0;
        if (++this.ждёмПрицел > 100) {
            this.хочуСказать = false;
        }
    }

    private Identifier animalSpeechKind(BoryaEntity who, Entity animal) {
        if (animal == null || !Sights.живое(animal) || !слышат(who)) return null;
        long now = who.getWorld().getTime();
        Identifier original = Lines.имя(animal);
        if (Lines.знаем(animal) && who.said().можно(original, now)) return original;
        if (!(animal instanceof net.minecraft.entity.passive.AnimalEntity pet)) return null;
        Identifier kind = McFriend.id(pet.isBaby() ? "idle_animal_baby"
                : Lines.ручной(animal) ? "idle_animal_tame" : "idle_animal_near");
        return Lines.знаем(kind) && who.said().можно(kind, now) ? kind : null;
    }

    private boolean сказатьМожно(BoryaEntity who) {
        animalSpeech = animalSpeechKind(who, this.sight.animal());
        return animalSpeech != null && !who.bubble().говорит();
    }

    private void сказатьПро(BoryaEntity who, Entity зверь, Lines.Фраза реплика) {
        if (реплика == null || реплика.пусто()) {
            return;
        }
        boolean впервые = who.met().встреч(Lines.имя(зверь)) == 0;
        if (animalSpeech == null || !this.visible(who, зверь) || who.bubble().говорит()) return;
        who.said().сказал(animalSpeech, who.getWorld().getTime());
        who.met().встретил(animalSpeech);
        who.bubble().сказать(реплика, this.хозяин);
        this.началоФразы(who, реплика);
        this.вЖурнал(who, зверь, реплика, впервые);
        this.кусок = 0;
        this.слушает(who);
        McFriend.LOGGER.info("Боря: заметил {} — «{}»", Lines.имя(зверь), реплика.текст());
    }

    private void мелочь(BoryaEntity who) {
        String что;
        if (who.bubble().говорит()) {
            return;
        }
        String про = "";
        switch (this.phase.ordinal()) {
            case 0: 
            case 10: {
                if (this.глядитНа != null) {
                    что = "поглядывал на зверей";
                    про = this.зовут(this.глядитНа);
                    break;
                }
                что = "осматривался";
                String куда = this.осмотр.что();
                if (куда.startsWith("через плечо ")) {
                    куда = куда.substring("через плечо ".length());
                }
                про = куда.startsWith("на ") ? куда : "";
                break;
            }
            case 9: {
                что = "гулял";
                break;
            }
            case 7: {
                if (this.зачемИдти == Phase.LOOK_GO && this.sight != null) {
                    что = this.sight.animal() != null ? "подошёл к зверю" : "подошёл к вещи";
                    про = this.чтоЭто();
                    break;
                }
                что = "гулял";
                break;
            }
            case 1: {
                что = this.sight != null && this.sight.animal() != null ? "подошёл к зверю" : "подошёл к вещи";
                про = this.чтоЭто();
                break;
            }
            case 2: {
                что = this.sight != null && this.sight.animal() != null ? "разглядывал зверя" : "разглядывал вещь";
                про = this.чтоЭто();
                break;
            }
            case 3: {
                что = "поглядывал на тебя";
                break;
            }
            case 8: {
                что = "смотрел на тебя";
                break;
            }
            case 4: {
                что = "смотрел на солнце";
                break;
            }
            case 5: {
                что = "смотрел на луну";
                break;
            }
            default: {
                что = null;
            }
        }
        if (что != null) {
            who.diary().мелочь(who.getWorld().getTime(), что, про, this.name());
        }
    }

    private String чтоЭто() {
        if (this.sight == null) {
            return "";
        }
        return this.sight.animal() != null ? this.зовут(this.sight.animal()) : this.sight.what().toLowerCase(Locale.ROOT);
    }

    private String зовут(Entity зверь) {
        return (Lines.знаем(зверь) ? Lines.зовут(Lines.имя(зверь)) : зверь.getType().getName().getString()).toLowerCase(Locale.ROOT);
    }

    private void вЖурнал(BoryaEntity who, Entity зверь, Lines.Фраза реплика, boolean впервые) {
        boolean ручной = Lines.ручной(зверь);
        String кто = this.зовут(зверь) + (ручной ? " игрока" : "");
        String почему = this.велели ? "велели посмотреть из окна" : (впервые ? "первая встреча: " : "рядом ") + кто;
        String что = реплика.тебе() ? "сказал игроку" : (ручной ? "сказал зверю игрока" : "сказал зверю");
        who.diary().write(who.getWorld().getTime(), что, "«" + реплика.текст() + "»", "", 1, this.name(), почему, (String)(реплика.тебе() ? "" : кто));
    }

    private void слушает(BoryaEntity who) {
        Entity entity;
        if (this.sight != null && (entity = this.sight.animal()) instanceof Hears) {
            Hears зверь = (Hears)entity;
            зверь.mcfriend$слушать(who, who.getWorld().getTime() + 2L);
        }
    }

    private void лицоПоКуску(BoryaEntity who) {
        int надо;
        int сейчас;
        int n = сейчас = who.bubble().чья() == this.хозяин ? who.bubble().кусок() : -1;
        if (this.реплика == null || сейчас < 0 || сейчас == this.кусок) {
            return;
        }
        this.кусок = сейчас;
        if (сейчас < this.реплика.куски().size() && this.реплика.куски().get(сейчас).моргнуть()) {
            who.eyes().моргнутьСейчас();
        }
        if ((надо = this.реплика.взглядКуска(сейчас)) == this.взгляд) {
            return;
        }
        this.взгляд = надо;
        who.eyes().выходка(надо, this.реплика.прогон(сейчас));
    }

    private void afterLook(BoryaEntity who) {
        if (who.age >= this.nextGlance && this.player != null && this.visible(who, (Entity)this.player)) {
            this.nextGlance = who.age + 400;
            this.phase = Phase.GLANCE;
            this.left = this.between(who, 40, 60);
            return;
        }
        this.decide(who);
    }

    private void glancing(BoryaEntity who) {
        if (this.player == null || this.player.isRemoved()) {
            this.decide(who);
            return;
        }
        if (--this.left <= 0) {
            this.decide(who);
        }
    }

    private boolean можноОтвлечься(BoryaEntity who) {
        if (who.bubble().говорит()) {
            return false;
        }
        if (who.вода().занят(who)) {
            return false;
        }
        if (who.оДожде().держитВзгляд()) {
            return false;
        }
        return switch (this.phase.ordinal()) {
            case 0 -> {
                if (this.глядитНа == null) {
                    yield true;
                }
                yield false;
            }
            case 3, 9, 10 -> true;
            case 7 -> {
                if (this.зачемИдти == Phase.WANDER) {
                    yield true;
                }
                yield false;
            }
            default -> false;
        };
    }

    private void уши(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        Ears.Звук звук = who.уши().взять(сейчас, з -> NothingToDo.послышалось(who, з));
        if (звук == null || who.age < this.неОглядыватьсяДо || who.eyes().оглядывается() || this.phase == Phase.EYE || !this.можноОтвлечься(who)) {
            return;
        }
        who.eyes().оглянуться(звук.где(), 30);
        this.неОглядыватьсяДо = who.age + 160;
        McFriend.LOGGER.info("Боря: послышалось — {}, оглянулся", Ears.словами(звук.что()));
    }

    private static boolean послышалось(BoryaEntity who, Ears.Звук з) {
        if (з.кто() == who || з.где().distanceTo(who.getEyePos()) > 12.0) {
            return false;
        }
        return з.это((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_DESTROY) || з.это((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_PLACE) || з.это((RegistryEntry.Reference<GameEvent>)GameEvent.CONTAINER_OPEN) || з.это((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_OPEN) || з.это((RegistryEntry.Reference<GameEvent>)GameEvent.EAT);
    }

    private void тудаЖе(BoryaEntity who, boolean наМеня) {
        Vec3d куда;
        if (who.age % 5 != 0) {
            return;
        }
        Vec3d vec3d = куда = наМеня || this.player == null ? null : this.кудаСмотришь(who);
        if (куда == null) {
            this.тыСмотришь = null;
            this.тыСмотришьТиков = 0;
            return;
        }
        if (this.тыСмотришь == null || this.тыСмотришь.distanceTo(куда) > 1.5) {
            this.тыСмотришь = куда;
            this.тыСмотришьТиков = 0;
            return;
        }
        this.тыСмотришьТиков += 5;
        if (this.тыСмотришьТиков < 40 || who.age < this.неТудаЖеДо || who.eyes().оглядывается() || this.phase == Phase.EYE || !this.можноОтвлечься(who)) {
            return;
        }
        who.eyes().оглянуться(this.тыСмотришь, 40);
        this.неТудаЖеДо = who.age + 400;
        this.тыСмотришьТиков = 0;
        McFriend.LOGGER.info("Боря: ты куда-то смотришь — глянул туда же");
    }

    private Vec3d кудаСмотришь(BoryaEntity who) {
        Vec3d глаза = this.player.getEyePos();
        Vec3d туда = this.player.getRotationVec(1.0f).multiply(24.0);
        HitResult блок = this.player.raycast(24.0, 1.0f, false);
        double доБлока = блок.getType() == HitResult.Type.MISS ? 576.0 : блок.getPos().squaredDistanceTo(глаза);
        EntityHitResult кто = ProjectileUtil.raycast((Entity)this.player, (Vec3d)глаза, (Vec3d)глаза.add(туда), (Box)this.player.getBoundingBox().stretch(туда).expand(1.0), e -> e != who && e != this.player && e.canHit(), (double)доБлока);
        if (кто != null) {
            return кто.getEntity().getBoundingBox().getCenter();
        }
        if (блок.getType() == HitResult.Type.MISS) {
            // Раньше взгляд в небо давал MISS и Боря не поднимал голову.
            // При долгом взгляде вверх/вниз берём точку в той же стороне.
            float питч = this.player.getPitch();
            if (питч >= 40.0f || питч <= -40.0f) {
                return глаза.add(туда.normalize().multiply(100.0));
            }
            return null;
        }
        return блок.getPos();
    }

    private void вОтвет(BoryaEntity who) {
        this.неГлядеть(who);
        if (this.walking(who)) {
            who.stop();
        }
        this.trip = -1;
        who.hurry(false);
        who.присесть(false);
        this.phase = Phase.EYE;
        this.отвёл = 0;
        this.вОтветТиков = 0;
        this.сказал = false;
        this.кусок = -1;
        this.реплика = null;
        this.взгляд = 0;
        who.eyes().смотреть((Entity)this.player);
        McFriend.LOGGER.info("Боря: на меня смотрят — смотрю в ответ");
    }

    private void глядитВОтвет(BoryaEntity who) {
        ++this.вОтветТиков;
        if (who.bubble().говорит()) {
            this.лицоПоКуску(who);
            return;
        }
        if (who.watched().смотрит()) {
            this.отвёл = 0;
            if (this.вОтветТиков >= 200) {
                this.отвестиГлаза(who, 400);
                return;
            }
            if (!this.сказал && who.watched().копилка() >= 120 && this.вОтветТиков >= 20) {
                this.сказал = true;
                this.сказатьНаВзгляд(who);
            }
            return;
        }
        if (++this.отвёл >= 20) {
            this.отвестиГлаза(who, 40);
        }
    }

    private void отвестиГлаза(BoryaEntity who, int неОтвечать) {
        who.eyes().отпустить();
        if (this.взгляд != 0) {
            who.eyes().погасить(this.взгляд);
        }
        this.неОтвечатьДо = who.age + неОтвечать;
        this.rest(who);
    }

    private void сказатьНаВзгляд(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        if (!Lines.знаем(Lines.УСТАВИЛСЯ) || !who.said().можно(Lines.УСТАВИЛСЯ, сейчас)) {
            return;
        }
        Lines.Фраза фраза = Lines.про(Lines.УСТАВИЛСЯ, (Entity)who, who.met(), who.getRandom());
        if (фраза.пусто()) {
            return;
        }
        this.реплика = фраза;
        this.взгляд = фраза.взглядНачала();
        who.said().сказал(Lines.УСТАВИЛСЯ, сейчас);
        who.met().встретил(Lines.УСТАВИЛСЯ);
        who.eyes().выходка(this.взгляд, фраза.прогон(0));
        who.bubble().сказать(фраза, this.хозяин);
        who.рыба().сказал(who, фраза);
        who.diary().write(сейчас, "сказал игроку", "«" + фраза.текст() + "»", "", 1, this.name(), "игрок смотрел на меня долго не отрываясь");
        this.началоФразы(who, фраза);
        this.кусок = 0;
        McFriend.LOGGER.info("Боря: на меня уставились — «{}»", фраза.текст());
    }

    private void началоФразы(BoryaEntity who, Lines.Фраза фраза) {
        if (фраза.неМоргает()) {
            who.eyes().неМоргать(Math.round(фраза.длится() * 20.0f) + 10);
        }
        if (!фраза.куски().isEmpty() && фраза.куски().get(0).моргнуть()) {
            who.eyes().моргнутьСейчас();
        }
    }

    private PlayerEntity thoughtListener(BoryaEntity who) {
        return this.дома ? Threat.companionPlayer(who, 16.0) : this.player;
    }

    private boolean пораДумать(BoryaEntity who) {
        PlayerEntity listener = thoughtListener(who);
        if (listener == null || listener.isSpectator() || !this.слышат(who) || !Lines.знаем(Lines.МЫСЛЬ) || who.isSleeping() || who.злится() || who.враги().настороже() || who.bubble().говорит()) {
            return false;
        }
        return who.age >= this.мысльНеРаньше && who.bubble().молчит() >= МЫСЛЬ_МОЛЧАТЬ && (double)who.distanceTo((Entity)listener) <= 16.0 && Sights.видитТебя((Entity)who, (Entity)listener);
    }

    private void думать(BoryaEntity who) {
        Vec3d вдаль;
        PlayerEntity listener = thoughtListener(who);
        if (listener == null) return;
        this.мысльНеРаньше = who.age + this.between(who, 900, 1800);
        Identifier kind = who.getRandom().nextBoolean() ? McFriend.id("idle_thought") : Lines.МЫСЛЬ;
        Lines.Фраза фраза = Lines.про(kind, (Entity)who, who.met(), who.getRandom());
        if (фраза == null || фраза.пусто()) {
            return;
        }
        this.неГлядеть(who);
        if (this.walking(who)) {
            who.stop();
        }
        who.присесть(false);
        this.phase = Phase.THINK;
        this.sight = null;
        Vec3d кТебе = listener.getPos().subtract(who.getPos()).multiply(1.0, 0.0, 1.0);
        if (кТебе.lengthSquared() < 0.25) {
            float яв = who.bodyYaw * ((float)Math.PI / 180);
            вдаль = new Vec3d(-Math.sin(яв), 0.0, Math.cos(яв));
        } else {
            double угол = Math.toRadians(100.0 + who.getRandom().nextDouble() * 40.0) * (who.getRandom().nextBoolean() ? 1.0 : -1.0);
            вдаль = кТебе.normalize().rotateY((float)угол);
        }
        who.eyes().смотреть(who.getEyePos().add(вдаль.multiply(24.0)), false);
        who.bubble().сказатьСЛицом(фраза, this.хозяин, kind.getPath());
        this.началоФразы(who, фраза);
        who.said().сказал(kind, who.getWorld().getTime());
        who.met().встретил(kind);
        this.left = Math.round(фраза.длится() * 20.0f) + 60;
        McFriend.LOGGER.info("Боря: мысль вслух — «{}»", фраза.текст());
    }

    private void думает(BoryaEntity who) {
        if (who.bubble().моя(this.хозяин) && --this.left > 0) {
            return;
        }
        who.eyes().отпустить();
        this.afterLook(who);
    }

    private Identifier пораНаНебо(BoryaEntity who) {
        if (this.nextSky == 0) {
            this.nextSky = who.age + this.between(who, 1200, 6000);
        }
        if (who.age < this.nextSky) {
            return null;
        }
        Identifier что = NothingToDo.видноНебо(who);
        if (что == null) {
            this.nextSky = who.age + 100;
        }
        return что;
    }

    private void наНебо(BoryaEntity who, Identifier что) {
        this.неГлядеть(who);
        if (this.walking(who)) {
            who.stop();
        }
        who.присесть(false);
        boolean луна = Lines.ЛУНА.equals(что);
        this.phase = луна ? Phase.MOON : Phase.SKY;
        this.небо = что;
        this.sight = null;
        this.left = this.between(who, 60, 100);
        this.nextSky = who.age + this.between(who, 1200, 6000);
        this.прицел = 0;
        this.сказал = false;
        this.кусок = -1;
        long сейчас = who.getWorld().getTime();
        this.реплика = this.слышат(who) && Lines.знаем(что) && who.said().можно(что, сейчас) ? Lines.про(что, (Entity)who, who.met(), who.getRandom()) : null;
        this.хочуСказать = this.реплика != null && !this.реплика.пусто();
        Vec3d туда = луна ? NothingToDo.кЛуне(who.getWorld()) : NothingToDo.кСолнцу(who.getWorld());
        who.eyes().смотреть(who.getEyePos().add(туда.multiply(100.0)), false);
        float держать = (float)this.left / 20.0f;
        if (this.хочуСказать) {
            держать = Math.max(держать, 0.5f + this.реплика.длится());
        }
        this.взгляд = Lines.взгляд(что);
        if (this.хочуСказать) {
            who.eyes().выходка(this.взгляд, держать);
        } else {
            who.eyes().мимоходом(this.взгляд, держать);
        }
        McFriend.LOGGER.info("Боря: смотрит на {}{}", (луна ? "луну" : "солнце"), (this.хочуСказать ? " и скажет" : ""));
    }

    private void смотритНаНебо(BoryaEntity who) {
        --this.left;
        if (this.хочуСказать && !this.сказал) {
            if (++this.прицел >= 10 && who.eyes().стережёт() == null && !who.eyes().оглядывается()) {
                this.сказатьПроНебо(who);
            } else if (this.прицел >= 10 && this.left <= 0) {
                this.хочуСказать = false;
            }
            return;
        }
        if (who.bubble().говорит()) {
            this.лицоПоКуску(who);
            return;
        }
        if (this.left <= 0) {
            who.eyes().отпустить();
            who.eyes().погасить(this.взгляд);
            this.afterLook(who);
        }
    }

    private void сказатьПроНебо(BoryaEntity who) {
        who.said().сказал(this.небо, who.getWorld().getTime());
        who.met().встретил(this.небо);
        who.bubble().сказать(this.реплика, this.хозяин);
        this.началоФразы(who, this.реплика);
        who.diary().write(who.getWorld().getTime(), "сказал про небо", "«" + this.реплика.текст() + "»", "", 1, this.name(), Lines.ЛУНА.equals(this.небо) ? "посмотрел на луну" : "посмотрел на солнце");
        this.сказал = true;
        this.кусок = 0;
        McFriend.LOGGER.info("Боря: про {} — «{}»", this.небо.getPath(), this.реплика.текст());
    }

    static Vec3d кСолнцу(World мир) {
        double угол = мир.getSkyAngleRadians(1.0f);
        return new Vec3d(-Math.sin(угол), Math.cos(угол), 0.0);
    }

    static Vec3d кЛуне(World мир) {
        return NothingToDo.кСолнцу(мир).multiply(-1.0);
    }

    private static boolean небоОткрыто(World мир) {
        return мир.getDimension().hasSkyLight() && !мир.getDimension().hasCeiling() && !мир.isRaining();
    }

    static boolean солнцеВидно(BoryaEntity who) {
        World мир = who.getWorld();
        if (!NothingToDo.небоОткрыто(мир)) {
            return false;
        }
        Vec3d туда = NothingToDo.кСолнцу(мир);
        return туда.y >= 0.1 && Sights.небоВидно((Entity)who, туда);
    }

    static boolean лунаВидна(BoryaEntity who) {
        World мир = who.getWorld();
        if (!NothingToDo.небоОткрыто(мир) || мир.getMoonPhase() == 4) {
            return false;
        }
        Vec3d туда = NothingToDo.кЛуне(мир);
        return туда.y >= 0.1 && Sights.небоВидно((Entity)who, туда);
    }

    static Identifier видноНебо(BoryaEntity who) {
        if (NothingToDo.солнцеВидно(who)) {
            return Lines.СОЛНЦЕ;
        }
        return NothingToDo.лунаВидна(who) ? Lines.ЛУНА : null;
    }

    private void decide(BoryaEntity who) {
        if (who.getRandom().nextDouble() < Settings.get().idleStandAgainChance()) {
            this.rest(who);
            return;
        }
        this.roam(who);
    }

    private void roam(BoryaEntity who) {
        Vec3d якорь = this.якорь(who);
        if (якорь == null || this.следит.занят()) {
            this.rest(who);
            return;
        }
        this.кПримете = null;
        if (who.getRandom().nextDouble() < 0.4 && this.кПриметному(who)) {
            return;
        }
        boolean small = Появление.первыеДни(who.getWorld()) || who.шахта().сам().тренировочнаяНочь(who) || who.getRandom().nextDouble() < Settings.get().idleShortWalkChance();
        BlockPos spot = this.wanderSpot(who, якорь, small ? 4.0 : 10.0, small ? 10.0 : 28.0);
        if (spot == null) {
            spot = this.wanderSpot(who, якорь, 4.0, 28.0);
        }
        if (spot != null && !who.шахта().можноТуда(who, spot)) {
            spot = null;
        }
        if (spot == null) {
            this.pause(who, "некуда пойти");
            return;
        }
        McFriend.LOGGER.info("Боря: брожу — к {} ({} бл)", spot.toShortString(), String.format("%.0f", Math.sqrt(spot.getSquaredDistance((Position)who.getPos()))));
        this.go(who, spot, Phase.WANDER);
    }

    private boolean кПриметному(BoryaEntity who) {
        ArrayList<Sights.Приметное> рядом = new ArrayList<Sights.Приметное>();
        Vec3d уДома = this.дома ? this.якорь(who) : null;
        for (Sights.Приметное п : nearby.landmarks(who, true)) {
            if (п.вид() != Sights.Примета.ЦВЕТОК && п.вид() != Sights.Примета.СВЕТ && п.вид() != Sights.Примета.РУДА || !who.шахта().можноТуда(who, п.где()) || уДома != null && п.где().getSquaredDistance((Position)уДома) > this.room() * this.room() || this.тыПодЗемлёй && this.player != null && п.где().getSquaredDistance((Position)this.player.getPos()) > 36.0) continue;
            double даль = Math.hypot((double)п.где().getX() + 0.5 - who.getX(), (double)п.где().getZ() + 0.5 - who.getZ());
            Integer до = this.seen.get(п.где());
            if (даль < 3.0 || даль > 12.0 || до != null && who.age < до || !Sights.видноКлетку((Entity)who, п.где())) continue;
            рядом.add(п);
        }
        while (!рядом.isEmpty()) {
            Sights.Приметное п = (Sights.Приметное)рядом.remove(who.getRandom().nextInt(рядом.size()));
            BlockPos встать = this.стоятьУ(who, п.где());
            if (встать == null) continue;
            this.кПримете = п;
            this.seen.put(п.где(), who.age + 6000);
            McFriend.LOGGER.info("Боря: брожу — к приметному, {} у {}", п.вид().словами, п.где().toShortString());
            this.go(who, встать, Phase.WANDER);
            return true;
        }
        return false;
    }

    private BlockPos стоятьУ(BoryaEntity who, BlockPos где) {
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (Direction сторона : Direction.Type.HORIZONTAL) {
            double даль;
            BlockPos клетка = Spots.ground((BlockView)who.getWorld(), где.getX() + сторона.getOffsetX(), где.getZ() + сторона.getOffsetZ(), где.getY(), 2, 2, who.getHeight());
            if (клетка == null || !((даль = клетка.getSquaredDistance((Position)who.getPos())) < ближе)) continue;
            ближе = даль;
            лучшая = клетка;
        }
        return лучшая;
    }

    private void arrive(BoryaEntity who, Walk walk) {
        switch (walk.ordinal()) {
            case 1: {
                this.fails = 0;
                if (this.кПримете != null) {
                    who.eyes().оглянуться(Vec3d.ofCenter((Vec3i)this.кПримете.где()), 40);
                    this.кПримете = null;
                }
                this.rest(who);
                break;
            }
            case 2: {
                this.pause(who, "не дошёл до " + this.target.toShortString());
                break;
            }
        }
    }

    private void pause(BoryaEntity who, String why) {
        ++this.fails;
        this.phase = Phase.PAUSE;
        this.left = Math.min(600, 40 << Math.min(this.fails - 1, 10));
        this.idle.reset(who, this.columns(who));
        McFriend.LOGGER.info("Боря: {} — передышка {} с", why, (this.left / 20));
    }

    private void поПросьбе(BoryaEntity who, Identifier вид) {
        if (who.вода().занят(who)) {
            McFriend.LOGGER.info("Боря: просили посмотреть на {}, а он занят водой", вид.getPath());
            return;
        }
        if (Lines.СОЛНЦЕ.equals(вид) || Lines.ЛУНА.equals(вид)) {
            boolean видно;
            boolean bl = видно = Lines.ЛУНА.equals(вид) ? NothingToDo.лунаВидна(who) : NothingToDo.солнцеВидно(who);
            if (who.bubble().говорит()) {
                McFriend.LOGGER.info("Боря: просили посмотреть на {}, а он договаривает", вид.getPath());
            } else if (видно) {
                this.наНебо(who, вид);
            } else {
                McFriend.LOGGER.info("Боря: просили посмотреть на {}, а не видно", вид.getPath());
            }
            return;
        }
        Entity ближний = null;
        double ближе = 576.0;
        for (Entity рядом : who.getWorld().getOtherEntities((Entity)who, who.getBoundingBox().expand(24.0))) {
            double даль;
            if (!вид.equals(Lines.имя(рядом)) || !((даль = who.squaredDistanceTo(рядом)) < ближе)) continue;
            ближе = даль;
            ближний = рядом;
        }
        if (ближний == null) {
            McFriend.LOGGER.info("Боря: просили посмотреть на «{}», а рядом таких нет", вид);
            return;
        }
        Sights.Thing вещь = new Sights.Thing(ближний.getType().getName().getString(), null, ближний);
        if (this.отсюда(who, вещь)) {
            this.inspect(who, new Visit(вещь, null));
            this.велели = true;
            return;
        }
        BlockPos где = this.гдеВстать(who, вещь.where(), вещь.animal());
        if (где == null) {
            McFriend.LOGGER.info("Боря: к «{}» не подойти — встать негде", вид);
            return;
        }
        this.inspect(who, new Visit(вещь, где));
        this.велели = true;
    }

    private void go(BoryaEntity who, BlockPos spot, Phase then) {
        BlockPos кровать = who.ждётНочиУ();
        if (кровать != null && spot.getSquaredDistance((Vec3i)кровать) > 256.0) {
            this.pause(who, "жду ночи — от кровати дальше 16 блоков не иду");
            return;
        }
        if (!(then != Phase.WANDER && then != Phase.LOOK_GO || this.walking(who))) {
            this.повернуться(who, spot, then);
            return;
        }
        this.пойти(who, spot, then);
    }

    private void повернуться(BoryaEntity who, BlockPos spot, Phase then) {
        this.phase = Phase.TURN;
        this.кудаИдти = spot;
        this.зачемИдти = then;
        this.поворотТиков = 0;
        this.огляделся = -1;
        if (!this.идётКЗверю()) {
            who.eyes().смотреть(new Vec3d((double)spot.getX() + 0.5, who.getEyeY(), (double)spot.getZ() + 0.5), false);
        }
    }

    private boolean идётКЗверю() {
        return this.зачемИдти == Phase.LOOK_GO && this.sight != null && this.sight.animal() != null;
    }

    private void поворачивается(BoryaEntity who) {
        if (this.идётКЗверю() && this.сталУгрозой(who)) {
            return;
        }
        ++this.поворотТиков;
        if (this.огляделся < 0) {
            boolean повернулся;
            double dx = (double)this.кудаИдти.getX() + 0.5 - who.getX();
            double dz = (double)this.кудаИдти.getZ() + 0.5 - who.getZ();
            float туда = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
            boolean bl = повернулся = Math.abs(MathHelper.wrapDegrees((float)(туда - who.bodyYaw))) <= 15.0f;
            if (!повернулся && this.поворотТиков < 40) {
                return;
            }
            this.огляделся = 10;
            if (!this.идётКЗверю()) {
                who.eyes().глянуть(new Vec3d((double)this.кудаИдти.getX() + 0.5, (double)this.кудаИдти.getY() + 0.1, (double)this.кудаИдти.getZ() + 0.5));
            }
            return;
        }
        if (--this.огляделся > 0) {
            return;
        }
        if (!this.идётКЗверю()) {
            who.eyes().отпустить();
        }
        this.пойти(who, this.кудаИдти, this.зачемИдти);
    }

    private void пойти(BoryaEntity who, BlockPos spot, Phase then) {
        this.phase = then;
        this.target = spot;
        this.walked = 0;
        who.hurry(false);
        who.безЛопаты(then == Phase.LOOK_GO);
        this.trip = this.walkTo(who, spot) ? who.trip() : -1;
    }

    private boolean walking(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private Walk walk(BoryaEntity who, int limit) {
        if (this.walking(who)) {
            if (!who.hurrying() && who.isSprinting()) {
                McFriend.LOGGER.info("Боря: шагом до {} не дойти, а бегом незачем — бросаю", this.target.toShortString());
                return this.quit(who);
            }
            if (++this.walked <= limit) {
                return Walk.GOING;
            }
            McFriend.LOGGER.info("Боря: шёл {} с и не дошёл до {} — бросаю", (limit / 20), this.target.toShortString());
            return this.quit(who);
        }
        this.trip = -1;
        who.hurry(false);
        return this.reached(who, this.target) ? Walk.ARRIVED : Walk.FAILED;
    }

    private Walk quit(BoryaEntity who) {
        if (this.walking(who)) who.stop();
        who.hurry(false);
        this.trip = -1;
        return Walk.FAILED;
    }

    private boolean reached(BoryaEntity who, BlockPos spot) {
        if (spot == null) return false;
        double dz;
        double dx = who.getX() - ((double)spot.getX() + 0.5);
        return dx * dx + (dz = who.getZ() - ((double)spot.getZ() + 0.5)) * dz <= 6.25 && Math.abs(who.getY() - (double)spot.getY()) <= 2.0;
    }

    private void notice(BoryaEntity who) {
        boolean invalid = this.player != null && (!Threat.present(who, this.player)
                || this.player.isSpectator() || !who.мой(this.player)
                || this.player.squaredDistanceTo(who) > 4096);
        if (!invalid && who.age < this.nextCheck) return;
        this.nextCheck = who.age + 20;
        PlayerEntity previous = this.player;
        this.player = this.дома ? null : this.player(who);
        if (previous != this.player) this.следит.resetPlayer(who, who.tasks().current() == this);
        boolean bl = this.company = this.дома || this.player != null && !who.шахта().нельзяЗаТобой();
        if (!this.дома && who.уДома()) {
            this.company = false;
        }
        this.тыПодЗемлёй = this.player != null && Теснота.подЗемлёй(who.getWorld(), this.player.getBlockPos());
    }

    private int between(BoryaEntity who, int least, int most) {
        return least + who.getRandom().nextInt(most - least + 1);
    }

    private BlockPos wanderSpot(BoryaEntity who, Vec3d якорь, double least, double most) {
        World вокруг2;
        BlockPos кровать = who.ждётНочиУ();
        if (кровать != null) {
            boolean сухо = who.погода().вУкрытии() || who.погода().вСухомУДождя();
            for (int попытка = 0; попытка < 6; ++попытка) {
                ServerWorld мир;
                World world;
                BlockPos spot = Spots.wander((BlockView)who.getWorld(), this.columns(who), (Entity)who, Vec3d.ofBottomCenter((Vec3i)кровать), 1.0, Math.min(most, 16.0), 16.0, 16, 6);
                if (spot == null || сухо && (world = who.getWorld()) instanceof ServerWorld && !Shelter.сухо(мир = (ServerWorld)world, spot)) continue;
                return spot;
            }
            return null;
        }
        if (who.погода().вУкрытии()) {
            BlockPos место = who.укрытие().спрятался();
            Vec3d центр = место == null ? who.getPos() : Vec3d.ofBottomCenter((Vec3i)место);
            for (int попытка = 0; попытка < 6; ++попытка) {
                ServerWorld мир;
                World world;
                BlockPos spot = Spots.wander((BlockView)who.getWorld(), this.columns(who), (Entity)who, центр, 1.0, 4.0, 4.0, 16, 6);
                if (spot == null || !((world = who.getWorld()) instanceof ServerWorld) || !Shelter.сухо(мир = (ServerWorld)world, spot)) continue;
                return spot;
            }
            return null;
        }
        if (who.погода().вСухомУДождя() && (вокруг2 = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)вокруг2;
            for (int попытка = 0; попытка < 6; ++попытка) {
                BlockPos spot = Spots.wander((BlockView)who.getWorld(), this.columns(who), (Entity)who, якорь, least, most, this.room(), 16, 6);
                if (spot == null || !Shelter.сухо(мир, spot)) continue;
                return spot;
            }
            return null;
        }
        return Spots.wander((BlockView)who.getWorld(), this.columns(who), (Entity)who, якорь, least, most, this.room(), 16, 6);
    }

    private Visit cropVisit(BoryaEntity who, Vec3d anchor) {
        if (who.age < nextInspect || !слышат(who) || who.bubble().говорит()
                || who.bubble().молчит() < 400 || who.getRandom().nextFloat() >= 0.5f) return null;
        long now = who.getWorld().getTime();
        int attempts = 0;
        for (Sights.Thing thing : things(who)) {
            if (thing.animal() != null || thing.cell() == null || seen.getOrDefault(thing.key(), 0) > who.age
                    || thing.where().getSquaredDistance((Position)anchor) > room() * room()
                    || !thing.still(who, 12.0)) continue;
            var state = who.getWorld().getBlockState(thing.cell());
            if (!(state.getBlock() instanceof net.minecraft.block.CropBlock crop)) continue;
            Identifier line = McFriend.id(crop.isMature(state) ? "idle_crop_ripe" : "idle_crop_growing");
            if (!who.said().можно(line, now)) continue;
            if (отсюда(who, thing)) return new Visit(thing, null);
            if (++attempts > SIGHT_TRIES) break;
            BlockPos spot = гдеВстать(who, thing.cell(), null);
            if (spot != null) return new Visit(thing, spot);
        }
        return null;
    }

    private Visit зверьРядом(BoryaEntity who, Vec3d якорь) {
        if (!слышат(who) || who.bubble().говорит() || who.bubble().молчит() < 300) return null;
        Sights.Thing лучший = null;
        int важность = Integer.MIN_VALUE;
        double ближе = Double.MAX_VALUE;
        for (Sights.Thing вещь : this.things(who)) {
            Entity зверь = вещь.animal();
            if (зверь == null || seen.getOrDefault(вещь.key(), 0) > who.age || animalSpeechKind(who, зверь) == null || ПодЗемлёй.первуюОставить(who, зверь) || вещь.where().getSquaredDistance((Position)якорь) > this.room() * this.room()) continue;
            int его = Lines.приоритет(зверь);
            double даль = who.squaredDistanceTo(зверь);
            if (его <= важность && (его != важность || !(даль < ближе))) continue;
            лучший = вещь;
            важность = его;
            ближе = даль;
        }
        if (лучший == null) {
            return null;
        }
        if (this.отсюда(who, лучший)) {
            return new Visit(лучший, null);
        }
        BlockPos где = this.гдеВстать(who, лучший.where(), лучший.animal());
        return где == null ? null : new Visit(лучший, где);
    }

    private Visit visit(BoryaEntity who, Vec3d якорь) {
        this.seen.values().removeIf(until -> until <= who.age);
        List<Sights.Thing> found = this.things(who);
        found.removeIf(thing -> this.seen.containsKey(thing.key()) || thing.where().getSquaredDistance((Position)якорь) > this.room() * this.room() || ПодЗемлёй.первуюОставить(who, thing.animal()));
        Spots.Columns columns = this.columns(who);
        for (int tries = 0; tries < 4 && !found.isEmpty(); ++tries) {
            Sights.Thing thing2 = found.remove(who.getRandom().nextInt(found.size()));
            if (this.отсюда(who, thing2)) {
                return new Visit(thing2, null);
            }
            BlockPos spot = this.гдеВстать(who, thing2.where(), thing2.animal());
            if (spot == null) continue;
            return new Visit(thing2, spot);
        }
        return null;
    }

    PlayerEntity player(BoryaEntity who) {
        return Threat.companionPlayer(who, 64.0);
    }

    boolean visible(BoryaEntity who, Entity what) {
        return Sights.видно((Entity)who, what);
    }

    boolean throughGlass(BoryaEntity who, Entity what) {
        return Sights.видно((Entity)who, what) && !who.canSee(what);
    }

    boolean visibleFrom(BoryaEntity who, BlockPos where, Entity what) {
        return Sights.видноОттуда((Entity)who, where, what);
    }

    Spots.Columns columns(BoryaEntity who) {
        return Spots.of(who.getWorld());
    }

    List<Sights.Thing> things(BoryaEntity who) {
        return nearby.things(who);
    }

    boolean walkTo(BoryaEntity who, BlockPos spot) {
        return who.WalkTo(spot);
    }

    static enum Phase {
        REST("осматривается"),
        LOOK_GO("идёт осмотреть"),
        LOOK_AT("осматривает"),
        GLANCE("смотрит на игрока"),
        SKY("смотрит на солнце"),
        MOON("смотрит на луну"),
        THINK("думает вслух"),
        TURN("поворачивается"),
        EYE("смотрит в ответ"),
        WANDER("бродит"),
        PAUSE("передышка");

        final String label;

        private Phase(String label) {
            this.label = label;
        }
    }

    private static enum Walk {
        GOING,
        ARRIVED,
        FAILED;

    }

    record Visit(Sights.Thing thing, BlockPos spot) {
    }
}

