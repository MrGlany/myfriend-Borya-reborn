/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Pillar;
import net.donila.friend.task.Task;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.Посылка;
import net.donila.friend.task.Теснота;
import net.minecraft.block.BlockState;
import net.minecraft.block.CaveVines;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Ягоды
implements Task {
    static final int RANK = 11;
    static final int ЛОЗА_ДАЛЬ = 8;
    static final double ДОТЯНЕТСЯ = 2.6;
    static final int ДОЛЬШЕ = 800;
    static final int ПОТОМ_РАЗ_ИЗ = 3;
    static final int СТОЛБ_ДО = 6;
    static final long НЕ_ДОСТАТЬ_ТИКОВ = 1200L;
    private final Map<BlockPos, Long> недоступные = new HashMap<>();
    private World rememberedWorld;
    private java.util.UUID rememberedOwner;
    private int nearbyAt = Integer.MIN_VALUE;
    private boolean nearby;
    private Шаг шаг = Шаг.ИДЁТ;
    private BlockPos лоза;
    private PlayerEntity ты;
    private int с;
    private final Посылка посылка = new Посылка();
    private int trip = -1;
    private boolean впервые;
    private boolean спросил;
    private boolean засвечусь;
    private boolean съел;
    private boolean кончил;
    private Pillar столб;
    private BlockPos низ;
    private int съедено;
    private boolean ест;
    private int наВерху;
    static final int НА_ВЕРХУ = 15;
    static final int ПОДНЯТЬ_ТИКОВ = 160;
    static final double ПОДНЯТЬ_ДАЛЬ = 6.0;
    static final String ХОЧУ = "ягоды";
    private long сбилВ = -1L;
    private long поднимаетС = -1L;
    private boolean ягодаВнизу;
    private ItemStack вМешке = ItemStack.EMPTY;
    private ItemStack костюм = ItemStack.EMPTY;
    private boolean вРуке;
    private int ждал;
    private int пауза;
    private int жевал;
    private int жевать;
    private int искалВ = -1073741824;
    private boolean нашёл;

    @Override
    public String name() {
        return "рвёт ягоды";
    }

    @Override
    public String doing() {
        return switch (this.шаг.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> "идёт к ягодам";
            case 1 -> "строит столб к ягодам";
            case 2 -> {
                if (this.съел) {
                    yield "съел ягоду";
                }
                yield "рвёт";
            }
            case 3 -> "поднимает ягоду";
            case 4 -> "жуёт ягоду";
            case 5 -> "разбирает столб";
        };
    }

    @Override
    public int rank() {
        return 11;
    }

    static boolean впервые(BoryaEntity who) {
        return who.met().встреч(Lines.ШАХТА_ЯГОДЫ_ЧТО) == 0;
    }

    static boolean голоден(BoryaEntity who) {
        double сыт = Поесть.сытость(who);
        return сыт < 5.0 && Поесть.выбрать(who, сыт).isEmpty();
    }

    static boolean голодКЯгодам(BoryaEntity who, ServerWorld мир) {
        if (!Ягоды.голоден(who) || !Теснота.подЗемлёй((World)мир, who.getBlockPos())) {
            return false;
        }
        Ягоды task = who.tasks().find(Ягоды.class);
        task.checkContext(who);
        if ((long)who.age - task.nearbyAt < 10L && who.age >= task.nearbyAt) return task.nearby;
        task.nearby = Ягоды.лоза(мир, who) != null;
        task.nearbyAt = who.age;
        return task.nearby;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        checkContext(who);
        boolean попробовать;
        ServerWorld мир;
        if (who.tasks().current() == this) {
            return !this.кончил;
        }
        World world = who.getWorld();
        if (!(world instanceof ServerWorld && Теснота.подЗемлёй((World)(мир = (ServerWorld)world), who.getBlockPos()) && ПодЗемлёй.свободен(who))) {
            return false;
        }
        if (Lines.ШАХТА_ПЫШНАЯ.equals(ПодЗемлёй.пещера((World)мир, who.getBlockPos())) && who.met().встреч(Lines.ШАХТА_ПЫШНАЯ) == 0) {
            return false;
        }
        PlayerEntity ты = ПодЗемлёй.ты(who);
        boolean bl = попробовать = Ягоды.впервые(who) && ты != null && (double)who.distanceTo((Entity)ты) <= 8.0;
        if (!попробовать && !Ягоды.голоден(who)) {
            return false;
        }
        if (who.age - this.искалВ >= 10 || who.age < this.искалВ) {
            this.искалВ = who.age;
            this.нашёл = Ягоды.лоза(мир, who) != null;
        }
        return this.нашёл;
    }

    private void checkContext(BoryaEntity who) {
        if (rememberedWorld != who.getWorld() || !java.util.Objects.equals(rememberedOwner, who.хозяин())) {
            rememberedWorld = who.getWorld();
            rememberedOwner = who.хозяин();
            недоступные.clear();
            nearbyAt = Integer.MIN_VALUE;
            искалВ = -1073741824;
            нашёл = false;
        }
    }

    static BlockPos лоза(ServerWorld мир, BoryaEntity who) {
        Ягоды task = who.tasks().find(Ягоды.class);
        task.checkContext(who);
        long сейчас = мир.getTime();
        task.недоступные.values().removeIf(до -> до <= сейчас || до > сейчас + НЕ_ДОСТАТЬ_ТИКОВ);
        BlockPos я = who.getBlockPos();
        Vec3d глаза = who.getEyePos();
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos к : BlockPos.iterate((BlockPos)я.add(-8, -2, -8), (BlockPos)я.add(8, 9, 8))) {
            Vec3d ягода;
            double даль;
            BlockState что = мир.getBlockState(к);
            if (!(что.getBlock() instanceof CaveVines) || !CaveVines.hasBerries((BlockState)что) || task.недоступные.containsKey(к) || (даль = (ягода = Vec3d.ofCenter((Vec3i)к)).squaredDistanceTo(глаза)) >= ближе || мир.raycast(new RaycastContext(глаза, ягода, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who)).getType() != HitResult.Type.MISS) continue;
            ближе = даль;
            лучшая = к.toImmutable();
        }
        return лучшая;
    }

    @Override
    public void begin(BoryaEntity who) {
        BlockPos blockPos;
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            blockPos = Ягоды.лоза(мир, who);
        } else {
            blockPos = null;
        }
        this.лоза = blockPos;
        this.ты = ПодЗемлёй.ты(who);
        this.с = who.age;
        this.впервые = Ягоды.впервые(who);
        this.ест = Ягоды.голоден(who);
        this.съедено = 0;
        this.кончил = this.лоза == null;
        this.кЛозе();
        if (this.кончил) {
            this.нашёл = false;
            this.искалВ = who.age;
        }
        if (!this.кончил) {
            who.строить(true);
            who.копатьЗаБлоками(true);
            McFriend.LOGGER.info("Боря: под землёй {} — рву светящиеся ягоды, {}", (this.впервые ? "впервые вижу" : "голоден"), this.лоза.toShortString());
        }
    }

    private void кЛозе() {
        this.шаг = Шаг.ИДЁТ;
        this.посылка.сброс();
        this.trip = -1;
        this.спросил = false;
        this.засвечусь = false;
        this.съел = false;
        this.низ = null;
        this.наВерху = 0;
        this.сбилВ = -1L;
        this.поднимаетС = -1L;
        this.ягодаВнизу = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        BlockPos к;
        World world;
        if (this.кончил || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (who.age - this.с > 800 && this.шаг != Шаг.РАЗБИРАЕТ) {
            this.ест = false;
            if (this.столб != null) {
                this.шаг = Шаг.РАЗБИРАЕТ;
            } else {
                this.кончил = true;
            }
            return;
        }
        if (this.шаг == Шаг.РАЗБИРАЕТ) {
            if (this.столб == null || this.столб.разобрать(who, мир)) {
                boolean abandoned = this.столб != null && this.столб.abandoned();
                this.столб = null;
                if (abandoned) { this.кончил = true; return; }
                if (this.ягодаВнизу) {
                    this.ягодаВнизу = false;
                    this.шаг = Шаг.ПОДБИРАЕТ;
                    this.поднимаетС = мир.getTime();
                    return;
                }
                this.дальше(who, мир);
            }
            return;
        }
        if (this.съел) {
            if (!who.bubble().моя(this)) {
                this.слезтьИли(who, мир);
            }
            return;
        }
        if (this.шаг == Шаг.ПОДБИРАЕТ) {
            this.подбирать(who, мир);
            return;
        }
        if (this.шаг == Шаг.ЖУЁТ) {
            this.жевать(who, мир);
            return;
        }
        if (this.впервые && this.ты != null && (double)who.distanceTo((Entity)this.ты) > 8.0 && !who.bubble().моя(this)) {
            McFriend.LOGGER.info("Боря: ягоды впервые — ты в {} бл, бросаю, иду к тебе", String.format(Locale.ROOT, "%.0f", Float.valueOf(who.distanceTo((Entity)this.ты))));
            this.бросить(who, мир);
            return;
        }
        if (!BehaviorMining.canChange(мир, this.лоза)) { this.бросить(who, мир); return; }
        BlockState что = мир.getBlockState(this.лоза);
        if (!(что.getBlock() instanceof CaveVines) || !CaveVines.hasBerries((BlockState)что)) {
            this.слезтьИли(who, мир);
            return;
        }
        Vec3d ягода = Vec3d.ofCenter((Vec3i)this.лоза);
        Gaze.глазами(who, ягода);
        if (who.getEyePos().distanceTo(ягода) <= 2.6 && (this.шаг != Шаг.СТРОИТ || who.isOnGround())) {
            this.рвать(who, мир, что);
            return;
        }
        if (this.шаг == Шаг.СТРОИТ) {
            if (this.столб.готов()) {
                this.столб.держать(who);
                if (++this.наВерху > 15) {
                    this.недостать(who, мир, "достроил столб, а не дотянуться");
                }
            } else if (!this.столб.строить(who, мир)) {
                this.недостать(who, мир, "столб не строится");
            }
            return;
        }
        if (!this.посылка.пора(who, ягода, 1.5)) {
            return;
        }
        this.посылка.отметить(who);
        BlockPos blockPos = к = this.низ == null ? this.гдеВстать(мир, who) : null;
        if (к != null && who.WalkTo(к)) {
            this.trip = who.trip();
            this.посылка.послал(who, ягода);
            return;
        }
        if (this.низ == null) {
            this.низ = this.подЛозой(мир, who);
            if (this.низ == null) {
                this.недостать(who, мир, "под лозой встать негде");
                return;
            }
        }
        if (who.getBlockPos().equals(this.низ) && who.isOnGround()) {
            int высота = MathHelper.ceil((double)((double)this.лоза.getY() + 0.5 - 2.3000000000000003 - (double)((float)this.низ.getY() + who.getStandingEyeHeight())));
            Pillar pillar = this.столб = высота > 6 ? null : Pillar.вверх(who, мир, Math.max(1, высота));
            if (this.столб == null) {
                this.недостать(who, мир, (String)(высота > 6 ? "высоко, столб в " + высота : "столб не поставить"));
                return;
            }
            who.stop();
            this.шаг = Шаг.СТРОИТ;
            McFriend.LOGGER.info("Боря: ягоды высоко — строю столб в {} под лозой, {}", высота, this.низ.toShortString());
            return;
        }
        if (!who.WalkTo(this.низ)) {
            this.недостать(who, мир, "под лозу не дойти");
            return;
        }
        this.trip = who.trip();
        this.посылка.послал(who, ягода);
    }

    private void рвать(BoryaEntity who, ServerWorld мир, BlockState что) {
        if (this.шаг != Шаг.СТРОИТ || this.столб == null) {
            who.stop();
        } else {
            this.столб.держать(who);
        }
        if (!this.спросил) {
            this.спросил = true;
            if (Ягоды.впервые(who)) {
                Set<String> метки;
                this.засвечусь = who.getRandom().nextInt(6) == 0;
                Set<String> set = метки = this.засвечусь ? Set.of("засвечусь") : Set.of();
                if (Remark.сказать(who, Lines.ШАХТА_ЯГОДЫ_ЧТО, this, метки, метки)) {
                    return;
                }
                this.засвечусь = false;
            }
        }
        if (who.bubble().моя(this)) {
            return;
        }
        this.сбить(мир, who, что);
    }

    private void слезтьИли(BoryaEntity who, ServerWorld мир) {
        if (this.столб != null) {
            this.шаг = Шаг.РАЗБИРАЕТ;
            return;
        }
        this.дальше(who, мир);
    }

    private void дальше(BoryaEntity who, ServerWorld мир) {
        BlockPos следующая;
        double сыт = Поесть.сытость(who);
        boolean ещё = this.ест && сыт < 7.0 && Поесть.выбрать(who, сыт).isEmpty() && who.age - this.с < 800;
        BlockPos blockPos = следующая = ещё ? Ягоды.лоза(мир, who) : null;
        if (следующая == null) {
            this.кончил = true;
            return;
        }
        this.лоза = следующая;
        this.впервые = false;
        this.кЛозе();
    }

    private void бросить(BoryaEntity who, ServerWorld мир) {
        this.впервые = false;
        this.ест = false;
        if (this.столб != null) {
            this.шаг = Шаг.РАЗБИРАЕТ;
            return;
        }
        this.кончил = true;
    }

    private void недостать(BoryaEntity who, ServerWorld мир, String почему) {
        checkContext(who);
        недоступные.put(this.лоза.toImmutable(), мир.getTime() + НЕ_ДОСТАТЬ_ТИКОВ);
        McFriend.LOGGER.info("Боря: до ягод в {} не достать — {}", this.лоза.toShortString(), почему);
        if (this.столб != null && !this.столб.блоки.isEmpty()) {
            this.шаг = Шаг.РАЗБИРАЕТ;
            return;
        }
        this.столб = null;
        this.дальше(who, мир);
    }

    private BlockPos гдеВстать(ServerWorld мир, BoryaEntity who) {
        BlockPos лучшая = null;
        for (BlockPos к : BlockPos.iterate((BlockPos)this.лоза.add(-2, -4, -2), (BlockPos)this.лоза.add(2, 0, 2))) {
            if (!Terrain.standable((BlockView)мир, к, who.getHeight()) || Vec3d.ofBottomCenter((Vec3i)к).add(0.0, (double)who.getStandingEyeHeight(), 0.0).distanceTo(Vec3d.ofCenter((Vec3i)this.лоза)) > 2.4 || лучшая != null && !(к.getSquaredDistance((Vec3i)who.getBlockPos()) < лучшая.getSquaredDistance((Vec3i)who.getBlockPos()))) continue;
            лучшая = к.toImmutable();
        }
        return лучшая;
    }

    private BlockPos подЛозой(ServerWorld мир, BoryaEntity who) {
        for (int dy = 1; dy <= 12; ++dy) {
            BlockPos к = this.лоза.down(dy);
            if (Terrain.standable((BlockView)мир, к, who.getHeight())) {
                return к.toImmutable();
            }
            if (мир.getBlockState(к).getCollisionShape((BlockView)мир, к).isEmpty()) continue;
            return null;
        }
        return null;
    }

    private void сбить(ServerWorld мир, BoryaEntity who, BlockState что) {
        if (!BehaviorMining.canChange(мир, this.лоза) || !мир.getBlockState(this.лоза).equals(что)
                || !CaveVines.hasBerries(что)) { this.бросить(who, мир); return; }
        who.swingHand(Hand.MAIN_HAND);
        CaveVines.pickBerries((Entity)who, (BlockState)что, (World)мир, (BlockPos)this.лоза);
        if (CaveVines.hasBerries(мир.getBlockState(this.лоза))) { this.недостать(who, мир, "ягода не снята"); return; }
        this.поднимаетС = this.сбилВ = мир.getTime();
        this.ягодаВнизу = false;
        this.шаг = Шаг.ПОДБИРАЕТ;
        Vec3d откуда = Vec3d.ofCenter((Vec3i)this.лоза);
        who.хочу(ХОЧУ, лежит -> лежит.getStack().isOf(Items.GLOW_BERRIES) && лежит.getPos().distanceTo(откуда) <= 6.0, this.сбилВ + 800L);
        McFriend.LOGGER.info("Боря: сбил светящуюся ягоду с лозы {} — подниму и съем", this.лоза.toShortString());
    }

    private ItemEntity упавшая(ServerWorld мир, BoryaEntity who) {
        Vec3d откуда = Vec3d.ofCenter((Vec3i)this.лоза);
        ItemEntity лучшая = null;
        for (ItemEntity лежит : мир.getEntitiesByClass(ItemEntity.class, new Box(this.лоза).expand(6.0), л -> л.isAlive() && л.getStack().isOf(Items.GLOW_BERRIES) && л.getPos().distanceTo(откуда) <= 6.0)) {
            if (лучшая != null && !(лежит.squaredDistanceTo((Entity)who) < лучшая.squaredDistanceTo((Entity)who))) continue;
            лучшая = лежит;
        }
        return лучшая;
    }

    private void подбирать(BoryaEntity who, ServerWorld мир) {
        BoryaEntity.Подобрал п;
        if (this.столб != null) {
            this.столб.держать(who);
        }
        if ((п = who.подобрал()) != null && п.что().isOf(Items.GLOW_BERRIES) && п.когда() >= this.сбилВ) {
            who.неХочу(ХОЧУ);
            this.начатьЖевать(who, мир);
            return;
        }
        ItemEntity лежит = this.упавшая(мир, who);
        long ждёт = мир.getTime() - this.поднимаетС;
        if (лежит == null && ждёт > 20L || ждёт > 160L) {
            who.неХочу(ХОЧУ);
            McFriend.LOGGER.info("Боря: сбитую ягоду не поднял — {}", лежит == null ? "её нет" : "не достать, в " + лежит.getBlockPos().toShortString());
            this.слезтьИли(who, мир);
            return;
        }
        if (лежит == null) {
            return;
        }
        Gaze.глазами(who, (Entity)лежит);
        if (!лежит.isOnGround()) {
            return;
        }
        if (this.столб != null) {
            if (лежит.getY() < who.getY() - 0.6) {
                McFriend.LOGGER.info("Боря: ягода упала мимо столба — слезаю за ней");
                this.ягодаВнизу = true;
                this.шаг = Шаг.РАЗБИРАЕТ;
            }
            return;
        }
        if ((double)who.distanceTo((Entity)лежит) > 1.2 && this.посылка.пора(who, лежит.getPos(), 1.5)) {
            this.посылка.отметить(who);
            if (who.WalkTo(лежит.getBlockPos())) {
                this.trip = who.trip();
                this.посылка.послал(who, лежит.getPos());
            }
        }
    }

    private void начатьЖевать(BoryaEntity who, ServerWorld мир) {
        ItemStack неВлезло;
        this.вМешке = ItemStack.EMPTY;
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            if (!мешок.getStack(i).isOf(Items.GLOW_BERRIES)) continue;
            this.вМешке = мешок.getStack(i);
            break;
        }
        if (this.вМешке.isEmpty()) {
            McFriend.LOGGER.info("Боря: поднятой ягоды в мешке нет — без неё");
            this.слезтьИли(who, мир);
            return;
        }
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
            this.trip = -1;
        }
        this.шаг = Шаг.ЖУЁТ;
        this.вРуке = false;
        this.костюм = ItemStack.EMPTY;
        ItemStack держал = who.getMainHandStack();
        ItemStack itemStack = неВлезло = держал.isEmpty() ? ItemStack.EMPTY : who.stow(держал);
        if (неВлезло.isEmpty()) {
            this.костюм = this.вМешке.copyWithCount(1);
            who.setStackInHand(Hand.MAIN_HAND, this.костюм);
            who.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0f);
            this.вРуке = true;
        } else {
            who.setStackInHand(Hand.MAIN_HAND, неВлезло);
        }
        this.пауза = Settings.get().eatPause();
        this.ждал = 0;
        this.жевал = 0;
        this.жевать = Math.max(1, Food.chewTicks(this.вМешке) - 1);
        McFriend.LOGGER.info("Боря: поднял светящуюся ягоду — жую");
    }

    private void жевать(BoryaEntity who, ServerWorld мир) {
        boolean послеВопроса;
        if (this.столб != null) {
            this.столб.держать(who);
        }
        if (this.ждал < this.пауза) {
            ++this.ждал;
            if (this.ждал == this.пауза && this.вРуке) {
                who.setCurrentHand(Hand.MAIN_HAND);
            }
            return;
        }
        if (++this.жевал < this.жевать) {
            return;
        }
        if (this.вРуке && (!who.isUsingItem() || who.getMainHandStack() != this.костюм)) {
            this.снятьКостюм(who);
            this.съел = true;
            this.шаг = Шаг.РВЁТ;
            return;
        }
        if (this.вРуке) {
            who.clearActiveItem();
        }
        double даёт = Food.eat(who.bag(), this.вМешке);
        if (даёт <= 0) {
            this.снятьКостюм(who);
            this.слезтьИли(who, мир);
            return;
        }
        Meter сытость = who.meters().get("сытость");
        if (сытость != null) {
            сытость.add(даёт);
        }
        who.отметитьЕду();
        who.усталость().поел(who);
        мир.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.ENTITY_PLAYER_BURP, SoundCategory.NEUTRAL, 0.4f, 1.0f);
        this.снятьКостюм(who);
        this.съел = true;
        ++this.съедено;
        this.шаг = Шаг.РВЁТ;
        McFriend.LOGGER.info("Боря: съел светящуюся ягоду — сытости прибыло {}, стало {}", String.format(Locale.ROOT, "%.1f", даёт), String.format(Locale.ROOT, "%.1f", Поесть.сытость(who)));
        boolean bl = послеВопроса = who.met().встреч(Lines.ШАХТА_ЯГОДЫ_СЪЕЛ) == 0 || this.засвечусь;
        if (послеВопроса || who.getRandom().nextInt(3) == 0) {
            Set<String> метки = this.засвечусь ? Set.of("засвечусь") : Set.of();
            Remark.сказать(who, Lines.ШАХТА_ЯГОДЫ_СЪЕЛ, this, метки, метки);
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || who.age - this.с > 800 && this.столб == null;
    }

    private void снятьКостюм(BoryaEntity who) {
        this.вМешке = ItemStack.EMPTY;
        if (!this.вРуке) {
            return;
        }
        this.вРуке = false;
        if (who.isUsingItem()) {
            who.clearActiveItem();
        }
        if (who.getMainHandStack() == this.костюм) {
            who.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            who.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0f);
        } else {
            Inventory мешок = who.bag();
            for (int i = 0; i < мешок.size(); ++i) {
                if (мешок.getStack(i) != this.костюм) continue;
                мешок.setStack(i, ItemStack.EMPTY);
                break;
            }
        }
        this.костюм = ItemStack.EMPTY;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        who.неХочу(ХОЧУ);
        this.снятьКостюм(who);
        who.строить(false);
        who.копатьЗаБлоками(false);
        if (this.лоза != null) {
            Gaze.отпустить(who, Vec3d.ofCenter((Vec3i)this.лоза));
        }
        this.лоза = null;
        this.ты = null;
        this.trip = -1;
        this.столб = null;
        this.низ = null;
    }

    private static enum Шаг {
        ИДЁТ,
        СТРОИТ,
        РВЁТ,
        ПОДБИРАЕТ,
        ЖУЁТ,
        РАЗБИРАЕТ;

    }
}

