/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Zones;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

final class Tell
implements Task {
    static final int RANK = 1;
    static final double БЛИЗКО = 2.5;
    static final double БЛИЗКО_ЗАПАС = 1.0;
    static final double ИЗ_СЕРЕДИНЫ = 8.0;
    static final int INNER = 1;
    static final int OUTER = 2;
    static final int DOWN = 4;
    static final int UP = 3;
    static final int ОТ_СТЕНЫ = 2;
    static final int ДО_ПОСТРОЙКИ = 3;
    static final int ПОЛ_НИЖЕ = 3;
    static final double ДОШЁЛ = 0.6;
    static final double ПОЧТИ_ДОШЁЛ = 2.5;
    static final int БЛОКОВ_ДО = 4096;
    static final double REAIM = 2.0;
    static final int CHECK = 10;
    static final int GIVE_UP = 600;
    static final int REST = 40;
    static final int ДЕРЖАТЬ = 20;
    static final int ДОВЕРНУТЬСЯ = 30;
    static final int ВЕЩЕЙ = 10;
    static final int ВЗГЛЯДОВ = 4;
    private static final double[] ПОДЪЁМ = new double[]{0.15, -0.1, 0.25, 0.0};
    static final double КОМНАТА = 12.0;
    static final double ВДАЛЬ = 6.0;
    static final int ИСКАТЬ_ВИДНЫЙ = 16;
    static final int ПОСЛЕ_ВЗГЛЯДА = 10;
    private Шаг шаг = Шаг.ЗАЙТИ;
    private PlayerEntity player;
    private BlockPos aim;
    private Vec3d aimedFrom;
    private int trip = -1;
    private boolean walking;
    private int walked;
    private int rest;
    private int nextCheck;
    private int nextLook;
    private BlockPos место;
    private boolean вКомнате;
    private Set<BlockPos> комната = Set.of();
    private List<BlockPos> блоки = List.of();
    private HomeEvents.Сказано готово;
    private List<Взгляд> взгляды = List.of();
    private int номер;
    private int едет;
    private int держит;
    private boolean осмотрелся;
    private boolean изДома;
    private boolean сказал;
    private HomeEvents.Сказано сказано;
    private boolean глаза;

    Tell() {
    }

    @Override
    public String name() {
        return "сказать тебе";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        return switch (this.шаг.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> {
                if (this.вКомнате) {
                    yield "идёт в дом";
                }
                yield "идёт к постройке";
            }
            case 1 -> "осматривается";
            case 2 -> {
                if (this.rest > 0) {
                    yield "пережидает";
                }
                if (this.walking) {
                    yield "идёт к тебе";
                }
                yield "рядом";
            }
            case 3 -> "поворачивается к тебе";
            case 4 -> "говорит тебе";
            case 5 -> "не дойти, ждёт минуту";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        HomeEvents события = who.событияДома();
        if (!события.ждёт() || события.отложена(who.getWorld().getTime())) {
            return false;
        }
        if (who.злится()) {
            return false;
        }
        if (!(!who.погода().снаружиДождь() && !who.погода().вСухомУДождя() || who.погода().вУкрытии() && Tell.вДоме(who, события))) {
            return false;
        }
        this.look(who);
        return this.player != null && события.тыУПостройки(this.player) && !who.bubble().говорит() && !who.шахта().нельзяЗаТобой();
    }

    private static boolean вДоме(BoryaEntity who, HomeEvents события) {
        Zones.Зона з = события.зона();
        return з != null && who.getY() >= (double)(з.низ() - 1) && who.getY() <= (double)(з.верх() + 1) && HomeGuess.внутри(з, who.getX(), who.getZ());
    }

    @Override
    public void begin(BoryaEntity who) {
        this.шаг = Шаг.ЗАЙТИ;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walking = false;
        this.walked = 0;
        this.rest = 0;
        this.nextCheck = 0;
        this.готово = null;
        this.взгляды = List.of();
        this.номер = 0;
        this.осмотрелся = false;
        this.изДома = false;
        this.сказал = false;
        this.сказано = null;
        this.глаза = false;
        this.гдеВстать(who);
        if (this.место == null) {
            McFriend.LOGGER.info("Боря: иду сказать тебе — у постройки встать негде, осмотрюсь у тебя; ты в {} бл", String.format("%.0f", Float.valueOf(who.distanceTo((Entity)this.player))));
            this.шаг = Шаг.К_ТЕБЕ;
            return;
        }
        McFriend.LOGGER.info("Боря: иду сказать тебе — сперва {} {}; ты в {} бл", new Object[]{this.вКомнате ? "в дом, в середину, мест в комнате " + this.комната.size() + ", —" : "к постройке, комнаты нет, —", this.место.toShortString(), String.format("%.0f", Float.valueOf(who.distanceTo((Entity)this.player)))});
        if (this.дошёл(who, false)) {
            this.осмотреться(who);
            return;
        }
        who.безЛопаты(true);
        who.hurry(true);
        who.вплавь(true);
        if (!who.WalkTo(this.место)) {
            this.отложить(who, "дороги нет");
            return;
        }
        this.trip = who.trip();
        this.walking = true;
        this.walked = 0;
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.шаг == Шаг.ОТЛОЖИЛ || !validPlayer(who)) {
            return true;
        }
        if (this.шаг == Шаг.ГОВОРИТ) {
            return !this.сказал || !who.bubble().моя(this);
        }
        return this.player == null || !who.событияДома().ждёт() || !who.событияДома().тыУПостройки(this.player);
    }

    @Override
    public void end(BoryaEntity who) {
        this.спугнули(who);
        who.событияДома().договорил();
        if (this.mine(who)) {
            who.stop();
        }
        who.hurry(false);
        who.вплавь(false);
        who.безЛопаты(false);
        this.отпуститьГлаза(who);
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walking = false;
        this.player = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!validPlayer(who)) {
            this.player = null;
        }
        this.look(who);
        if (this.player == null) {
            return;
        }
        switch (this.шаг.ordinal()) {
            case 0: {
                this.заходит(who);
                break;
            }
            case 1: {
                this.осматривает(who);
                break;
            }
            case 2: {
                this.кТебе(who);
                break;
            }
            case 3: {
                this.поворачивается(who);
                break;
            }
        }
    }

    private void гдеВстать(BoryaEntity who) {
        World world;
        this.место = null;
        this.вКомнате = false;
        this.комната = Set.of();
        this.блоки = List.of();
        Zones.Зона з = who.событияДома().зона();
        if (з == null || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        List<BlockPos> места = HomeGuess.места(мир, з, who.getHeight());
        if (!места.isEmpty()) {
            this.вКомнате = true;
            this.комната = new HashSet<BlockPos>(места);
            this.место = Tell.середина(места, this.player);
            return;
        }
        this.блоки = Tell.блоки(мир, з);
        this.место = this.уПостройки(who, мир, з);
    }

    private static BlockPos середина(List<BlockPos> места, PlayerEntity ты) {
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (BlockPos p : места) {
            x += (double)p.getX() + 0.5;
            y += (double)p.getY();
            z += (double)p.getZ() + 0.5;
        }
        x /= (double)места.size();
        y /= (double)места.size();
        z /= (double)места.size();
        BlockPos твоя = ты == null ? null : ты.getBlockPos();
        BlockPos лучше = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos p : места) {
            double dz;
            double dy;
            double dx;
            double даль;
            if (p.equals(твоя) || !((даль = (dx = (double)p.getX() + 0.5 - x) * dx + (dy = (double)p.getY() - y) * dy + (dz = (double)p.getZ() + 0.5 - z) * dz) < ближе)) continue;
            ближе = даль;
            лучше = p;
        }
        return лучше;
    }

    private BlockPos уПостройки(BoryaEntity who, ServerWorld мир, Zones.Зона з) {
        if (this.блоки.isEmpty()) {
            return null;
        }
        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;
        ArrayList<BlockPos> стены = new ArrayList<BlockPos>();
        for (BlockPos p : this.блоки) {
            x0 = Math.min(x0, p.getX());
            x1 = Math.max(x1, p.getX());
            z0 = Math.min(z0, p.getZ());
            z1 = Math.max(z1, p.getZ());
            if (!Tell.стена(мир, p)) continue;
            стены.add(p);
        }
        Vec3d с = Tell.центр(this.блоки);
        Spots.Columns колонны = Spots.of((World)мир);
        BlockPos твоя = this.player == null ? null : this.player.getBlockPos();
        BlockPos лучше = null;
        double ближе = Double.MAX_VALUE;
        double кБоре = Double.MAX_VALUE;
        for (int x = x0 - 3; x <= x1 + 3; ++x) {
            for (int z = z0 - 3; z <= z1 + 3; ++z) {
                BlockPos ноги;
                if (!колонны.loaded(x, z) || (ноги = Spots.ground((BlockView)мир, x, z, з.низ(), 3, 1, who.getHeight())) == null || ноги.equals(твоя) || Tell.до(стены, ноги, true) < 2 || Tell.до(this.блоки, ноги, false) > 3) continue;
                double dx = (double)x + 0.5 - с.x;
                double dz = (double)z + 0.5 - с.z;
                double даль = dx * dx + dz * dz;
                double боря = ноги.getSquaredDistance((Vec3i)who.getBlockPos());
                if (!(даль < ближе - 1.0E-6) && (!(даль < ближе + 1.0E-6) || !(боря < кБоре))) continue;
                лучше = ноги;
                ближе = даль;
                кБоре = боря;
            }
        }
        return лучше;
    }

    private static int до(List<BlockPos> блоки, BlockPos ноги, boolean вРост) {
        int ближе = Integer.MAX_VALUE;
        for (BlockPos p : блоки) {
            if (вРост && (p.getY() < ноги.getY() || p.getY() > ноги.getY() + 1)) continue;
            ближе = Math.min(ближе, Math.max(Math.abs(p.getX() - ноги.getX()), Math.abs(p.getZ() - ноги.getZ())));
        }
        return ближе;
    }

    private static boolean стена(ServerWorld мир, BlockPos p) {
        BlockState s = мир.getBlockState(p);
        if (HomeGuess.мебель(s) || s.getBlock() instanceof DoorBlock || s.getLuminance() > 0) {
            return false;
        }
        VoxelShape форма = s.getCollisionShape((BlockView)мир, p);
        return !форма.isEmpty() && форма.getMax(Direction.Axis.Y) > 0.5;
    }

    private static List<BlockPos> блоки(ServerWorld мир, Zones.Зона з) {
        Placed отметки = Placed.of(мир);
        ArrayList<BlockPos> блоки = new ArrayList<BlockPos>();
        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;
        for (int i = 0; i < з.x().length; ++i) {
            x0 = Math.min(x0, (int)Math.floor(з.x()[i]));
            x1 = Math.max(x1, (int)Math.ceil(з.x()[i]));
            z0 = Math.min(z0, (int)Math.floor(з.z()[i]));
            z1 = Math.max(z1, (int)Math.ceil(з.z()[i]));
        }
        for (int y = з.низ(); y < з.верх(); ++y) {
            for (int x = x0; x < x1; ++x) {
                for (int z = z0; z < z1; ++z) {
                    BlockPos p;
                    if (!HomeGuess.внутри(з, (double)x + 0.5, (double)z + 0.5) || !отметки.есть(p = new BlockPos(x, y, z))) continue;
                    блоки.add(p);
                    if (блоки.size() < 4096) continue;
                    return блоки;
                }
            }
        }
        return блоки;
    }

    private void заходит(BoryaEntity who) {
        if (this.дошёл(who, false)) {
            if (this.mine(who)) {
                who.stop();
            }
            this.walking = false;
            this.осмотреться(who);
            return;
        }
        if (!this.mine(who)) {
            this.walking = false;
            if (this.дошёл(who, true)) {
                this.осмотреться(who);
            } else {
                this.отложить(who, String.format("ноги встали в %.0f бл от места", Math.sqrt(who.getBlockPos().getSquaredDistance((Vec3i)this.место))));
            }
            return;
        }
        if (++this.walked > 600) {
            this.отложить(who, "за 30 с не дошёл");
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private boolean дошёл(BoryaEntity who, boolean почти) {
        if (this.место == null) {
            return false;
        }
        BlockPos тут = who.getBlockPos();
        if (this.вКомнате) {
            if (!this.комната.contains(тут)) {
                return false;
            }
            if (почти) {
                return true;
            }
        }
        double dx = who.getX() - ((double)this.место.getX() + 0.5);
        double dz = who.getZ() - ((double)this.место.getZ() + 0.5);
        if (Math.abs(тут.getY() - this.место.getY()) > 1) return false;
        double d = Math.hypot(dx, dz);
        double d2 = почти ? 2.5 : 0.6;
        if (!(d <= d2)) return false;
        return true;
    }

    private void отложить(BoryaEntity who, String почему) {
        if (this.mine(who)) {
            who.stop();
        }
        this.walking = false;
        this.шаг = Шаг.ОТЛОЖИЛ;
        who.событияДома().отложить(who.getWorld().getTime());
        McFriend.LOGGER.info("Боря: {} — {}; реплика подождёт минуту", (this.вКомнате ? "в дом не пройти" : "к постройке не подойти"), почему);
    }

    private void осмотреться(BoryaEntity who) {
        this.шаг = Шаг.ОСМОТР;
        this.готово = who.событияДома().приготовить(who);
        if (this.готово == null) {
            return;
        }
        ArrayList<Взгляд> взгляды = new ArrayList<Взгляд>();
        if (this.готово.фраза().наВещи()) {
            for (HomeEvents.Вещь вещь : this.какиеВещи(who)) {
                взгляды.add(new Взгляд(вещь.где(), вещь));
            }
            McFriend.LOGGER.info("Боря: осматриваю новые вещи — {} из {}", взгляды.size(), this.готово.вещи().size());
        }
        if (взгляды.isEmpty()) {
            List<Vec3d> точки = this.вКомнате ? this.комнату(who) : this.постройку(who);
            for (Vec3d точка : точки) {
                взгляды.add(new Взгляд(точка, null));
            }
            McFriend.LOGGER.info("Боря: оглядываю {} — взглядов {}", (this.вКомнате ? "комнату" : "постройку"), точки.size());
        }
        Vec3d глаза = who.getEyePos();
        Круг круг = this.круг(who);
        взгляды.sort(Comparator.comparingDouble(в -> круг.где(глаза, в.где())));
        this.взгляды = взгляды;
        this.глаза = true;
        this.смотретьНа(who, 0);
    }

    private List<HomeEvents.Вещь> какиеВещи(BoryaEntity who) {
        ArrayList<HomeEvents.Вещь> видно = new ArrayList<HomeEvents.Вещь>();
        for (HomeEvents.Вещь вещь : this.готово.вещи()) {
            if (!Tell.видна(who, вещь)) continue;
            видно.add(вещь);
            if (видно.size() < 10) continue;
            break;
        }
        return видно;
    }

    private static boolean видна(BoryaEntity who, HomeEvents.Вещь вещь) {
        for (long клетка : вещь.клетки()) {
            if (!Sights.видноВКлетке((Entity)who, BlockPos.fromLong((long)клетка))) continue;
            return true;
        }
        return false;
    }

    private List<Vec3d> комнату(BoryaEntity who) {
        Vec3d глаза = who.getEyePos();
        double кТебе = Math.atan2(this.player.getZ() - глаза.z, this.player.getX() - глаза.x);
        ArrayList<Vec3d> точки = new ArrayList<Vec3d>();
        for (int i = 1; i <= 4; ++i) {
            double угол = кТебе + (double)i * 2.0 * Math.PI / 5.0;
            Vec3d куда = new Vec3d(Math.cos(угол), ПОДЪЁМ[(i - 1) % ПОДЪЁМ.length], Math.sin(угол)).normalize();
            BlockHitResult стена = who.getWorld().raycast(new RaycastContext(глаза, глаза.add(куда.multiply(12.0)), RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, (Entity)who));
            точки.add(стена.getType() == HitResult.Type.MISS ? глаза.add(куда.multiply(6.0)) : стена.getPos());
        }
        return точки;
    }

    private List<Vec3d> постройку(BoryaEntity who) {
        World world;
        if (this.блоки.isEmpty() && who.событияДома().зона() != null && (world = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            this.блоки = Tell.блоки(мир, who.событияДома().зона());
        }
        if (this.блоки.isEmpty()) {
            return List.of();
        }
        Vec3d глаза = who.getEyePos();
        Круг круг = this.круг(who);
        ArrayList<BlockPos> поКругу = new ArrayList<BlockPos>(this.блоки);
        поКругу.sort(Comparator.comparingDouble(p -> круг.где(глаза, Vec3d.ofCenter((Vec3i)p))));
        ArrayList<Vec3d> точки = new ArrayList<Vec3d>();
        int n = поКругу.size();
        for (int i = 0; i < 4; ++i) {
            int k = n == 1 ? 0 : (int)Math.round((double)(i * (n - 1)) / 3.0);
            Vec3d точка = Tell.видный(who, поКругу, k);
            if (точка == null || точки.contains(точка)) continue;
            точки.add(точка);
        }
        return точки;
    }

    private static Vec3d видный(BoryaEntity who, List<BlockPos> поКругу, int k) {
        for (int шаг = 0; шаг <= 16; ++шаг) {
            for (int i : new int[]{k + шаг, k - шаг}) {
                if (i < 0 || i >= поКругу.size() || !Sights.видноВКлетке((Entity)who, поКругу.get(i))) continue;
                return Vec3d.ofCenter((Vec3i)((Vec3i)поКругу.get(i)));
            }
        }
        return null;
    }

    private Круг круг(BoryaEntity who) {
        Vec3d глаза = who.getEyePos();
        Zones.Зона з = who.событияДома().зона();
        boolean внутри = this.вКомнате || this.блоки.isEmpty() || з != null && HomeGuess.внутри(з, who.getX(), who.getZ());
        return new Круг(Tell.угол(глаза, внутри ? this.player.getPos() : Tell.центр(this.блоки)), внутри);
    }

    private void смотретьНа(BoryaEntity who, int номер) {
        this.номер = номер;
        this.едет = 0;
        this.держит = -1;
        if (номер < this.взгляды.size()) {
            who.eyes().смотреть(this.взгляды.get(номер).где(), false);
        }
    }

    private void осматривает(BoryaEntity who) {
        if (this.готово == null) {
            return;
        }
        if (this.номер >= this.взгляды.size()) {
            this.осмотрелся = true;
            this.послеОсмотра(who);
            return;
        }
        if (this.держит < 0) {
            if (who.eyes().наЦели() || ++this.едет >= 30) {
                this.держит = 0;
            }
            return;
        }
        if (++this.держит < 20) {
            return;
        }
        Взгляд в = this.взгляды.get(this.номер);
        if (в.вещь() != null) {
            this.готово.осмотрел(в.вещь());
        }
        this.смотретьНа(who, this.номер + 1);
    }

    private void послеОсмотра(BoryaEntity who) {
        if (this.рядом(who, 0.0)) {
            this.повернуться(who, false);
            return;
        }
        if (this.изДома(who)) {
            this.повернуться(who, true);
            return;
        }
        McFriend.LOGGER.info("Боря: осмотрелся — иду к тебе, ты в {} бл{}", String.format("%.1f", Float.valueOf(who.distanceTo((Entity)this.player))), (who.событияДома().тыВДоме(this.player) ? "" : ", не в доме"));
        this.шаг = Шаг.К_ТЕБЕ;
        this.отпуститьГлаза(who);
        who.безЛопаты(false);
    }

    private boolean рядом(BoryaEntity who, double запас) {
        return (double)who.distanceTo((Entity)this.player) <= 2.5 + запас && Sights.видно((Entity)who, (Entity)this.player);
    }

    private boolean изДома(BoryaEntity who) {
        boolean вДоме = who.событияДома().тыВДоме(this.player) || this.комната.contains(this.player.getBlockPos());
        return вДоме && (double)who.distanceTo((Entity)this.player) <= 8.0 && Sights.видно((Entity)who, (Entity)this.player);
    }

    private void повернуться(BoryaEntity who, boolean изДома) {
        this.шаг = Шаг.ПОВОРОТ;
        this.изДома = изДома;
        this.глаза = true;
        this.едет = 0;
        this.держит = -1;
        who.eyes().смотреть((Entity)this.player);
    }

    private void поворачивается(BoryaEntity who) {
        if (this.изДома ? !this.изДома(who) : !this.рядом(who, 1.0)) {
            this.шаг = Шаг.К_ТЕБЕ;
            this.отпуститьГлаза(who);
            who.безЛопаты(false);
            return;
        }
        who.eyes().смотреть((Entity)this.player);
        if (this.держит < 0) {
            if (who.eyes().наЦели() || ++this.едет >= 30) {
                this.держит = 0;
            }
            return;
        }
        if (++this.держит >= 10) {
            this.сказать(who);
        }
    }

    private void сказать(BoryaEntity who) {
        McFriend.LOGGER.info("Боря: {} — {} бл, говорю", (this.изДома ? "говорю из дома" : "дошёл до тебя"), String.format("%.1f", Float.valueOf(who.distanceTo((Entity)this.player))));
        this.сказано = who.событияДома().сказатьТебе(who, this);
        this.сказал = this.сказано != null;
        this.шаг = Шаг.ГОВОРИТ;
        if (this.сказано != null) {
            who.событияДома().говорит(this.сказано);
        }
    }

    private void спугнули(BoryaEntity who) {
        Task кто = who.tasks().вытесняет();
        if (!(кто instanceof Fear) && !(кто instanceof Boom) && !(кто instanceof Foe) || this.шаг == Шаг.ОТЛОЖИЛ) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        if (this.шаг == Шаг.ГОВОРИТ) {
            if (this.сказано != null) {
                this.сказано.несказано(сейчас);
                McFriend.LOGGER.info("Боря: спугнули на полуслове («{}») — через минуту скажу то же", кто.name());
            }
            return;
        }
        if (who.событияДома().ждёт()) {
            who.событияДома().отложить(сейчас);
            McFriend.LOGGER.info("Боря: спугнули («{}») — скажу через минуту", кто.name());
        }
    }

    private void кТебе(BoryaEntity who) {
        Gaze.глазами(who, (Entity)this.player);
        this.глаза = true;
        if (this.rest > 0) {
            --this.rest;
            return;
        }
        if (this.рядом(who, 0.0)) {
            if (this.mine(who)) {
                who.stop();
            }
            who.hurry(false);
            this.walking = false;
            this.aim = null;
            if (this.осмотрелся) {
                this.повернуться(who, false);
            } else {
                this.осмотреться(who);
            }
            return;
        }
        if (this.walking && this.mine(who)) {
            this.onTheWay(who);
            return;
        }
        this.aimAt(who);
    }

    private void onTheWay(BoryaEntity who) {
        if (++this.walked > 600) {
            McFriend.LOGGER.info("Боря: до тебя не дойти, пережду");
            this.pause(who);
            return;
        }
        if (who.age < this.nextCheck) {
            return;
        }
        this.nextCheck = who.age + 10;
        if (this.aimedFrom != null && this.player.getPos().squaredDistanceTo(this.aimedFrom) > 4.0) {
            this.aimAt(who);
        }
    }

    private void aimAt(BoryaEntity who) {
        PlayerEntity ты = this.player;
        Spots.Columns колонны = Spots.of(who.getWorld());
        BlockPos spot = Spots.near((BlockView)who.getWorld(), колонны, ты.getBlockPos(), 1, 2, 4, 3, who.getBlockPos(), who.getHeight(), место -> Sights.видноОттуда((Entity)who, место, (Entity)ты));
        if (spot == null) {
            spot = Spots.near((BlockView)who.getWorld(), колонны, ты.getBlockPos(), 1, 2, 4, 3, who.getBlockPos(), who.getHeight());
        }
        if (spot == null || spot.equals(who.getBlockPos())) {
            this.pause(who);
            return;
        }
        who.hurry(true);
        who.вплавь(true);
        if (!who.WalkTo(spot)) {
            this.pause(who);
            return;
        }
        this.aim = spot;
        this.aimedFrom = ты.getPos();
        this.trip = who.trip();
        this.walking = true;
        this.walked = 0;
        this.nextCheck = who.age + 10;
    }

    private void pause(BoryaEntity who) {
        if (this.mine(who)) {
            who.stop();
        }
        who.hurry(false);
        this.walking = false;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.rest = 40;
    }

    private boolean mine(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void отпуститьГлаза(BoryaEntity who) {
        if (this.глаза) {
            who.eyes().отпустить();
            this.глаза = false;
        }
    }

    private static double угол(Vec3d от, Vec3d до) {
        return Math.toDegrees(Math.atan2(до.z - от.z, до.x - от.x));
    }

    private static Vec3d центр(List<BlockPos> блоки) {
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (BlockPos p : блоки) {
            x += (double)p.getX() + 0.5;
            y += (double)p.getY() + 0.5;
            z += (double)p.getZ() + 0.5;
        }
        return new Vec3d(x / (double)блоки.size(), y / (double)блоки.size(), z / (double)блоки.size());
    }

    private boolean validPlayer(BoryaEntity who) {
        return this.player != null && this.player.isAlive() && !this.player.isSpectator()
                && this.player.getWorld() == who.getWorld() && who.squaredDistanceTo(this.player) <= 64.0 * 64.0;
    }

    private void look(BoryaEntity who) {
        if (who.age - this.nextLook < 0 && validPlayer(who)) {
            return;
        }
        this.nextLook = who.age + 10;
        this.player = who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, entity -> EntityPredicates.EXCEPT_SPECTATOR.test(entity) && entity.isAlive());
    }

    private static enum Шаг {
        ЗАЙТИ,
        ОСМОТР,
        К_ТЕБЕ,
        ПОВОРОТ,
        ГОВОРИТ,
        ОТЛОЖИЛ;

    }

    private record Взгляд(Vec3d где, HomeEvents.Вещь вещь) {
    }

    private record Круг(double опора, boolean кругом) {
        double где(Vec3d глаза, Vec3d точка) {
            double у = MathHelper.wrapDegrees((double)(Tell.угол(глаза, точка) - this.опора));
            return this.кругом && у < 0.0 ? у + 360.0 : у;
        }
    }
}

