/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.ПодЗемлёй;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CaveVines;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.block.enums.Thickness;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Разглядывает
implements Task {
    static final int RANK = 11;
    static final int ПЕРВАЯ_НЕ_МЕНЬШЕ = 40;
    static final int ДОЛЬШЕ = 240;
    static final double ПОДОЙТИ = 2.5;
    static final double ТЫ_ПОШЁЛ = 0.6;
    static final int ОГЛЯДЫВАЕТ = 30;
    private ПодЗемлёй.Встреча встреча;
    private PlayerEntity ты;
    private Vec3d тыГде;
    private int с;
    private boolean сказал;
    private boolean досказал;
    private boolean звучала;
    private boolean кончил;
    private int trip = -1;
    private Vec3d смотрит;
    private int оглядитсяВ;
    private List<Vec3d> цели = List.of();
    private int цель;
    static final int ЦЕЛИ_ДАЛЬ = 10;
    static final int ЦЕЛЕЙ = 4;
    static final double ТЫ_БЛИЖЕ = 8.0;
    static final int ПЕРВАЯ_СИДИТ = 60;
    private int присел = -1;

    @Override
    public String name() {
        return "разглядывает";
    }

    @Override
    public String doing() {
        if (this.встреча == null) {
            return "";
        }
        return switch (this.встреча.как()) {
            default -> throw new MatchException(null, null);
            case ПодЗемлёй.Как.ПЕРВАЯ -> "видит впервые";
            case ПодЗемлёй.Как.СТОЯ -> "разглядывает";
            case ПодЗемлёй.Как.ВСПОМИНАЕТ -> "вспоминает";
        };
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        }
        PlayerEntity ты = ПодЗемлёй.ты(who);
        return who.подЗемлёй().встреча() != null && ПодЗемлёй.свободен(who) && ты != null && (double)who.distanceTo((Entity)ты) <= 8.0 && !who.bubble().говорит();
    }

    @Override
    public void begin(BoryaEntity who) {
        Lines.Фраза фраза;
        this.встреча = who.подЗемлёй().взятьВстречу();
        this.ты = ПодЗемлёй.ты(who);
        this.с = who.age;
        this.сказал = false;
        this.досказал = false;
        this.звучала = false;
        this.trip = -1;
        this.смотрит = null;
        this.оглядитсяВ = 0;
        this.цели = List.of();
        this.цель = 0;
        boolean bl = this.кончил = this.встреча == null || this.ты == null;
        if (this.кончил) {
            return;
        }
        this.тыГде = this.ты.getPos();
        this.присел = -1;
        if (this.встреча.как() != ПодЗемлёй.Как.СТОЯ && this.встреча.моб() == null) {
            who.stop();
        }
        if ((фраза = this.фраза(who)) == null || фраза.пусто()) {
            this.засчитать(who);
            this.кончил = true;
            return;
        }
        if (this.встреча.как() == ПодЗемлёй.Как.ВСПОМИНАЕТ) {
            who.said().сказал(Lines.ШАХТА_ВСПОМНИЛ, who.getWorld().getTime());
            who.met().встретил(Lines.ШАХТА_ВСПОМНИЛ);
        } else {
            who.said().сказал(this.встреча.вид(), who.getWorld().getTime());
        }
        if (this.встреча.как() == ПодЗемлёй.Как.СТОЯ) {
            who.met().встретил(this.встреча.вид());
        }
        if (this.встреча.моб() != null) {
            who.смотретьПокаГоворит(this.встреча.моб().getEyePos(), this);
        } else if (this.встреча.как() == ПодЗемлёй.Как.ПЕРВАЯ) {
            World world;
            this.цели = Разглядывает.целиВПещере(who, this.встреча.вид());
            if (фраза.наРельсы() && (world = who.getWorld()) instanceof ServerWorld) {
                ServerWorld мир = (ServerWorld)world;
                List<Vec3d> рельсы = who.постройки().рельсы(мир, who);
                if (!рельсы.isEmpty()) {
                    this.цели = рельсы;
                }
            }
            McFriend.LOGGER.info("Боря: под землёй — {} впервые, гляжу: {}", this.встреча.вид().getPath(), this.цели.isEmpty() ? "не на что, оглядываюсь" : this.цели.size() + ", ближний " + BlockPos.ofFloored((Position)((Position)this.цели.get(0))).toShortString());
            if (!this.цели.isEmpty()) {
                this.смотрит = this.цели.get(0);
                this.цель = 1;
                this.оглядитсяВ = who.age + 30;
                who.eyes().разглядывать(this.смотрит, 2);
            }
        }
        who.bubble().сказатьСЛицом(фраза, this, this.встреча.вид().getPath());
        this.сказал = true;
        who.постройки().начато(who, this.встреча);
        McFriend.LOGGER.info("Боря: под землёй {} — {}: «{}»", new Object[]{this.doing(), this.встреча.вид().getPath(), фраза.текст()});
    }

    private Lines.Фраза фраза(BoryaEntity who) {
        return switch (this.встреча.как()) {
            default -> throw new MatchException(null, null);
            case ПодЗемлёй.Как.ПЕРВАЯ, ПодЗемлёй.Как.СТОЯ -> {
                if (this.встреча.моб() != null && this.встреча.вид().equals(Lines.имя(this.встреча.моб()))) {
                    yield Lines.про(this.встреча.моб(), who.met(), who.getRandom());
                }
                yield Lines.про(this.встреча.вид(), (Entity)who, who.met(), who.getRandom(), this.встреча.есть(), this.встреча.нужно());
            }
            case ПодЗемлёй.Как.ВСПОМИНАЕТ -> Lines.про(Lines.ШАХТА_ВСПОМНИЛ, (Entity)who, who.met(), who.getRandom(), Set.of(this.встреча.метка()), Set.of(this.встреча.метка()));
        };
    }

    private void засчитать(BoryaEntity who) {
        Identifier вид = this.встреча.вид();
        if (this.встреча.как() != ПодЗемлёй.Как.СТОЯ && !who.постройки().засчитать(who, вид)) {
            who.met().встретил(вид);
        }
        who.подЗемлёй().состоялась(вид);
    }

    @Override
    public void tick(BoryaEntity who) {
        boolean тыПошёл;
        if (this.кончил || this.ты == null) {
            return;
        }
        if (this.ты.getWorld() != who.getWorld()) {
            McFriend.LOGGER.info("Боря: под землёй — ты в другом мире, разглядывать бросаю");
            this.кончил = true;
            return;
        }
        Entity моб = this.встреча.моб();
        boolean bl = тыПошёл = this.ты.getPos().distanceTo(this.тыГде) > 0.6;
        if (who.bubble().чья() == this) {
            this.звучала = true;
        }
        if (this.сказал && !this.досказал && !who.bubble().моя(this)) {
            if (!this.звучала) {
                McFriend.LOGGER.info("Боря: под землёй — фразу ({}) не сказал, встреча не считается", this.встреча.вид().getPath());
                this.кончил = true;
                return;
            }
            this.досказал = true;
            if (this.встреча.как() != ПодЗемлёй.Как.СТОЯ) {
                this.засчитать(who);
            }
        }
        if ((double)who.distanceTo((Entity)this.ты) > 8.0 && (!this.звучала || this.досказал)) {
            McFriend.LOGGER.info("Боря: под землёй — ты в {} бл, бросаю разглядывать, иду к тебе", String.format(Locale.ROOT, "%.0f", Float.valueOf(who.distanceTo((Entity)this.ты))));
            this.кончил = true;
            return;
        }
        switch (this.встреча.как()) {
            case ПЕРВАЯ: {
                boolean нагляделся;
                if (моб != null && моб.isAlive()) {
                    Gaze.at((MobEntity)who, моб.getEyePos());
                    if (this.подойти(who, моб) && this.присел < 0) {
                        this.присел = who.age;
                    }
                } else {
                    this.оглядываться(who);
                }
                нагляделся = моб == null ? who.age - this.с >= 40 : (this.присел >= 0 && who.age - this.присел >= 60);
                if (!this.досказал || !нагляделся) break;
                this.кончил = true;
                break;
            }
            case СТОЯ: {
                if (тыПошёл || моб == null || !моб.isAlive()) {
                    this.кончил = true;
                    return;
                }
                Gaze.at((MobEntity)who, моб.getEyePos());
                this.подойти(who, моб);
                break;
            }
            case ВСПОМИНАЕТ: {
                if (!this.досказал) break;
                this.кончил = true;
            }
        }
    }

    private boolean подойти(BoryaEntity who, Entity моб) {
        if ((double)who.distanceTo(моб) > 2.5) {
            if (this.trip < 0 || who.trip() != this.trip) {
                BlockPos к = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), моб.getBlockPos(), 1, 2, 3, 2, who.getBlockPos(), who.getHeight());
                if (к == null) {
                    who.присесть(true);
                    return true;
                }
                who.присесть(false);
                this.trip = who.WalkTo(к) ? who.trip() : -1;
            }
            return false;
        }
        who.stop();
        who.присесть(true);
        return true;
    }

    private void оглядываться(BoryaEntity who) {
        if (who.age >= this.оглядитсяВ) {
            this.оглядитсяВ = who.age + 30;
            if (!this.цели.isEmpty()) {
                this.смотрит = this.цели.get(this.цель % this.цели.size());
                ++this.цель;
            } else {
                float поворот = who.getYaw() + (who.getRandom().nextFloat() - 0.5f) * 200.0f;
                double вверх = (double)who.getRandom().nextFloat() * 0.8;
                Vec3d куда = Vec3d.fromPolar((float)0.0f, (float)поворот).add(0.0, вверх, 0.0).normalize().multiply(6.0);
                this.смотрит = who.getEyePos().add(куда);
            }
        }
        if (this.смотрит == null) {
            return;
        }
        if (!this.цели.isEmpty()) {
            who.eyes().разглядывать(this.смотрит, 2);
        } else {
            Gaze.at((MobEntity)who, this.смотрит);
        }
    }

    public static List<Vec3d> целиВПещере(BoryaEntity who, Identifier вид) {
        boolean карст = Lines.ШАХТА_КАРСТОВАЯ.equals(вид);
        if (!карст && !Lines.ШАХТА_ПЫШНАЯ.equals(вид)) {
            List<Vec3d> list;
            World world = who.getWorld();
            if (world instanceof ServerWorld) {
                ServerWorld мир = (ServerWorld)world;
                list = who.постройки().цели(мир, who, вид);
            } else {
                list = List.of();
            }
            return list;
        }
        World мир = who.getWorld();
        Vec3d глаза = who.getEyePos();
        BlockPos ц = BlockPos.ofFloored((Position)глаза);
        ArrayList<BlockPos> найдено = new ArrayList<BlockPos>();
        BlockPos.Mutable к = new BlockPos.Mutable();
        for (int dx = -10; dx <= 10; ++dx) {
            for (int dy = -10; dy <= 10; ++dy) {
                for (int dz = -10; dz <= 10; ++dz) {
                    if (dx * dx + dy * dy + dz * dz > 100) continue;
                    к.set(ц.getX() + dx, ц.getY() + dy, ц.getZ() + dz);
                    BlockState что = мир.getBlockState((BlockPos)к);
                    if (!(карст ? Разглядывает.сталактит(что) : Разглядывает.цветёт(что)) || !Разглядывает.видно(мир, (Entity)who, глаза, (BlockPos)к)) continue;
                    найдено.add(к.toImmutable());
                }
            }
        }
        найдено.sort(Comparator.comparingDouble(р -> Vec3d.ofCenter((Vec3i)р).squaredDistanceTo(глаза)));
        ArrayList<Vec3d> точки = new ArrayList<Vec3d>();
        for (BlockPos р2 : найдено.subList(0, Math.min(4, найдено.size()))) {
            точки.add(Vec3d.ofCenter((Vec3i)р2).add(0.0, карст ? -0.3 : 0.0, 0.0));
        }
        return List.copyOf(точки);
    }

    public static boolean сталактит(BlockState что) {
        return что.isOf(Blocks.POINTED_DRIPSTONE) && что.get((Property)PointedDripstoneBlock.VERTICAL_DIRECTION) == Direction.DOWN && что.get((Property)PointedDripstoneBlock.THICKNESS) == Thickness.TIP;
    }

    public static boolean цветёт(BlockState что) {
        return (что.isOf(Blocks.CAVE_VINES) || что.isOf(Blocks.CAVE_VINES_PLANT)) && (Boolean)что.get((Property)CaveVines.BERRIES) != false || что.isOf(Blocks.SPORE_BLOSSOM) || что.isOf(Blocks.FLOWERING_AZALEA) || что.isOf(Blocks.AZALEA);
    }

    static boolean видно(World мир, Entity who, Vec3d глаза, BlockPos к) {
        BlockHitResult удар = мир.raycast(new RaycastContext(глаза, Vec3d.ofCenter((Vec3i)к), RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, who));
        return удар.getType() == HitResult.Type.MISS || удар.getBlockPos().equals(к);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || this.ты == null || !this.ты.isAlive() || who.age - this.с > 240;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.встреча != null && this.сказал && !this.досказал && !this.звучала) {
            who.bubble().оборвать(this);
        } else if (this.встреча != null && this.встреча.как() == ПодЗемлёй.Как.ПЕРВАЯ && this.сказал && !this.досказал) {
            who.подЗемлёй().прервана(this.встреча.вид(), this.встреча.метка());
        }
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        who.присесть(false);
        if (this.встреча != null && this.встреча.моб() != null) {
            Gaze.отпустить(who, this.встреча.моб().getEyePos());
        }
        if (this.смотрит != null) {
            Gaze.отпустить(who, this.смотрит);
        }
        this.встреча = null;
        this.ты = null;
        this.смотрит = null;
        this.trip = -1;
    }
}

