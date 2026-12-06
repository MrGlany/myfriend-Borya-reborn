/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Sounds;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.minecraft.block.BedBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.event.GameEvent;

public final class Boom
implements Task {
    static final int RANK = 50;
    static final double РЯДОМ = 6.0;
    static final int МОЛНИЯ_ЗАДЕРЖКА = 3;
    static final double ПРЫЖОК_ПРОЧЬ = 0.28;
    static final double ПРЫЖОК_ВВЕРХ = 0.32;
    static final double ПРЫЖОК_ДАЛЬ = 1.6;
    static final double ФИТИЛЬ_ДАЛЬ = 8.0;
    static final double ПОДАЛЬШЕ = 15.0;
    static final double БЕЖАТЬ_ДО = 20.0;
    static final double ХОТЬ_ПОДАЛЬШЕ = 9.0;
    static final double ХОТЬ_ДО = 13.0;
    static final int ЗАМЕТИЛ = 2;
    static final int ЩУРИТСЯ = 40;
    static final int ВЗДРОГНУТЬ = 12;
    static final int ПОВЕРНУТЬСЯ = 24;
    static final int ХРАБРИТСЯ_СМОТРИТ = 60;
    static final int ХРАБРИТСЯ_МОЛЧИТ = 20;
    static final int ПРЯЧЕТСЯ_СИДИТ = 600;
    static final double ПОДОШЁЛ = 3.5;
    static final int ПОСМОТРЕЛ = 15;
    static final int НА_ТЕБЯ_НЕ_ПОЗЖЕ = 40;
    static final int КРОВАТЬ_ДАЛЬ = 12;
    static final int РЕКА_ДАЛЬ = 16;
    static final int ПОСЛЕ_СМОТРИТ = 30;
    static final int КРИПЕР_СМОТРИТ = 60;
    static final int ДОВЕРНУТЬСЯ = 30;
    static final int БЕЖАТЬ_ТИКОВ = 120;
    static final int ДОСТОЯТЬ = 30;
    private static final int ПОПЫТОК = 24;
    private Ход ход = Ход.ГОТОВО;
    private Identifier вид;
    private Vec3d где;
    private Lines.Фраза фраза;
    private String почему = "";
    private int кусок = -1;
    private int взгляд = 0;
    private int ждать;
    private int говорит;
    private boolean наТебя;
    private int trip = -1;
    private BlockPos кровать;
    private BlockPos укрытие;
    private TntEntity динамит;
    private long заметилВ;
    private PlayerEntity поджёг;

    @Override
    public String name() {
        return "грохот";
    }

    @Override
    public int rank() {
        return 50;
    }

    @Override
    public String doing() {
        return this.ход.словами;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        return who.уши().есть(сейчас, з -> Boom.грохнуло(з, сейчас) || Boom.нашФитиль(who, з) != null);
    }

    @Override
    public void begin(BoryaEntity who) {
        TntEntity динамит;
        this.сброс();
        long сейчас = who.getWorld().getTime();
        Ears.Звук шипит = who.уши().взять(сейчас, з -> Boom.нашФитиль(who, з) != null);
        if (шипит != null && (динамит = Boom.нашФитиль(who, шипит)) != null) {
            this.фитиль(who, динамит, (PlayerEntity)шипит.кто());
            return;
        }
        Ears.Звук грохот = who.уши().взять(сейчас, з -> Boom.грохнуло(з, сейчас));
        if (грохот == null) {
            this.ход = Ход.ГОТОВО;
            return;
        }
        this.грохнуло(who, грохот.это((RegistryEntry.Reference<GameEvent>)GameEvent.EXPLODE) ? Lines.ВЗРЫВ : Lines.МОЛНИЯ, грохот.где(), грохот.кто());
    }

    @Override
    public void tick(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        boolean liveFuse = this.динамит != null && this.динамит.isAlive()
                && !this.динамит.isRemoved() && this.динамит.getWorld() == who.getWorld();
        if (liveFuse) this.где = this.динамит.getPos();
        switch (this.ход.ordinal()) {
            case 8: 
            case 9: 
            case 10: 
            case 11: 
            case 12: {
                if (this.бах(who, сейчас)) return;
                // A fuse may disappear without emitting EXPLODE (discard, unload,
                // or another dimension). Do not stare at the wall forever.
                if (!liveFuse) {
                    if (this.идёт(who)) who.stop();
                    this.стать(who);
                    this.динамит = null;
                    this.поджёг = null;
                    this.ход = Ход.ДОСТОЯТЬ;
                    this.ждать = 30;
                    return;
                }
                break;
            }
            default: {
                this.ещёГрохнуло(who, сейчас);
            }
        }
        switch (this.ход.ordinal()) {
            case 0: {
                this.говорит(who);
                break;
            }
            case 1: {
                if (--this.ждать > 0) break;
                PlayerEntity ты = Boom.игрок(who);
                if (ты != null) {
                    who.eyes().смотреть((Entity)ты);
                }
                this.ход = Ход.ХРАБРИТСЯ_К_ТЕБЕ;
                this.ждать = 50;
                break;
            }
            case 2: {
                if (this.ждать > 20 && (who.eyes().наЦели() || this.ждать == 21)) {
                    this.ждать = 21;
                    who.eyes().выходка(10, 1.0f + this.фраза.прогон(0));
                    this.взгляд = 10;
                }
                if (--this.ждать > 0) break;
                this.сказать(who, this.фраза, this.почему);
                break;
            }
            case 3: {
                if (this.идёт(who) && --this.ждать > 0) break;
                this.стать(who);
                who.крадётся(true);
                this.ход = Ход.ПРЯЧЕТСЯ_СИДИТ;
                this.ждать = 600;
                break;
            }
            case 4: {
                PlayerEntity ты = Boom.игрок(who);
                if (ты != null && (double)ты.distanceTo((Entity)who) <= 3.5) {
                    who.eyes().смотреть((Entity)ты);
                    this.ход = Ход.ПРЯЧЕТСЯ_НАШЁЛ;
                    this.ждать = 45;
                    return;
                }
                if (--this.ждать > 0) break;
                who.крадётся(false);
                this.ход = Ход.ГОТОВО;
                break;
            }
            case 5: {
                if (this.ждать > 15 && (who.eyes().наЦели() || this.ждать == 16)) {
                    this.ждать = 16;
                }
                if (--this.ждать > 0) break;
                who.крадётся(false);
                this.досказать(who, Lines.СПРЯТАЛСЯ, "спрятался от молнии, а ты подошёл");
                break;
            }
            case 6: {
                if (this.идёт(who) && --this.ждать > 0) break;
                this.стать(who);
                who.eyes().смотреть(Vec3d.ofCenter((Vec3i)this.кровать), false);
                who.eyes().выходка(3, 3.0f);
                this.взгляд = 3;
                this.ход = Ход.У_КРОВАТИ;
                this.ждать = 30;
                break;
            }
            case 7: {
                if (!who.eyes().наЦели() && --this.ждать > 0) break;
                this.досказать(who, Lines.КРОВАТЬ, "хотел спрятаться под кровать от молнии");
                break;
            }
            case 8: {
                if (!who.eyes().наЦели() && --this.ждать > 0) break;
                if (this.видит(who)) {
                    this.заметил(who);
                    break;
                }
                this.ход = Ход.ФИТИЛЬ_ЗА_СТЕНОЙ;
                break;
            }
            case 9: {
                who.eyes().смотреть(this.где, false);
                if (who.age % 40 == 0) {
                    who.eyes().выходка(8, 2.5f);
                }
                if (!this.видит(who)) break;
                this.заметил(who);
                break;
            }
            case 10: {
                who.eyes().смотреть(this.где, false);
                if (сейчас - this.заметилВ < 2L) break;
                this.увидел(who);
                break;
            }
            case 11: {
                if (this.идёт(who) && --this.ждать > 0) break;
                this.стать(who);
                this.ход = Ход.ФИТИЛЬ_ЖДЁТ;
                break;
            }
            case 12: {
                who.eyes().смотреть(this.где, false);
                if (this.динамит != null && !this.динамит.isRemoved()) break;
                this.ход = Ход.ДОСТОЯТЬ;
                this.ждать = 30;
                break;
            }
            case 13: {
                if (--this.ждать > 0) break;
                if (this.поджёг != null && this.поджёг.isAlive()) {
                    who.eyes().смотреть((Entity)this.поджёг);
                }
                this.ход = Ход.ПОСЛЕ_К_ТЕБЕ;
                this.ждать = 30;
                break;
            }
            case 14: {
                if (!who.eyes().наЦели() && --this.ждать > 0) break;
                this.после(who, сейчас);
                break;
            }
            case 16: {
                if (--this.ждать > 0) break;
                this.ход = Ход.ГОТОВО;
                break;
            }
            case 15: {
                if (--this.ждать > 0 && !Boom.опасноРядом(who)) break;
                this.ход = Ход.ГОТОВО;
                break;
            }
        }
    }

    static boolean опасноРядом(BoryaEntity who) {
        Enemies враги = who.враги();
        PlayerEntity ты = who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
        return враги.нацелился(who) != null || ты != null && враги.злыеУ(ты);
    }

    public static boolean смотритНаВзрыв(BoryaEntity who) {
        Task task = who.tasks().current();
        if (task instanceof Boom) {
            Boom дело = (Boom)task;
            if (дело.ход == Ход.КРИПЕР_РВАНУЛ) {
                return true;
            }
        }
        return who.уши().есть(who.getWorld().getTime(), з -> з.это((RegistryEntry.Reference<GameEvent>)GameEvent.EXPLODE));
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.идёт(who)) {
            who.stop();
        }
        who.удирает(false);
        who.безЛопаты(false);
        who.крадётся(false);
        who.eyes().отпустить();
        if (this.взгляд != 0) {
            who.eyes().погасить(this.взгляд);
        }
        this.сброс();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ход == Ход.ГОТОВО;
    }

    private void сброс() {
        this.ход = Ход.ГОТОВО;
        this.вид = null;
        this.где = null;
        this.фраза = null;
        this.почему = "";
        this.кусок = -1;
        this.взгляд = 0;
        this.ждать = 0;
        this.говорит = 0;
        this.наТебя = false;
        this.trip = -1;
        this.кровать = null;
        this.укрытие = null;
        this.динамит = null;
        this.поджёг = null;
    }

    private static boolean грохнуло(Ears.Звук з, long сейчас) {
        return з.это((RegistryEntry.Reference<GameEvent>)GameEvent.EXPLODE) && !Fight.ждалВзрыва(з.кто(), з.когда()) || з.это((RegistryEntry.Reference<GameEvent>)GameEvent.LIGHTNING_STRIKE) && сейчас - з.когда() >= 3L;
    }

    private void грохнуло(BoryaEntity who, Identifier вид, Vec3d где, Entity кто) {
        long сейчас = who.getWorld().getTime();
        this.вид = вид;
        this.где = где;
        Set<String> есть = this.обстановка(who, вид, где);
        boolean ждал = кто instanceof CreeperEntity && who.враги().помнит(кто.getUuid());
        this.почему = (Lines.ВЗРЫВ.equals(вид) ? "рядом взорвалось" : "рядом ударила молния") + (ждал ? ", крипер, которого видел" : "") + (есть.contains("рядом") ? ", совсем близко" : "") + (есть.contains("видел") ? ", прямо перед глазами" : "");
        Lines.Фраза фраза = null;
        if (!ждал && who.said().можно(вид, сейчас) && (фраза = Lines.про(вид, (Entity)who, who.met(), who.getRandom(), есть)).пусто()) {
            фраза = null;
        }
        this.вздрогнуть(who, где, фраза);
        if (Lines.МОЛНИЯ.equals(вид) && Boom.близко(who, где)) {
            this.отпрыгнуть(who, где);
        }
        if (фраза == null) {
            who.diary().write(сейчас, "вздрогнул", Lines.ВЗРЫВ.equals(вид) ? "от взрыва" : "от молнии", "", 1, this.name(), this.почему);
            who.eyes().смотреть(где, false);
            this.ход = ждал ? Ход.КРИПЕР_РВАНУЛ : Ход.ДОСТОЯТЬ;
            this.ждать = ждал ? 60 : 30;
            McFriend.LOGGER.info("Боря: грохот — {} — вздрогнул молча{}", вид.getPath(), (ждал ? ", смотрю, где рванул крипер" : ""));
            return;
        }
        who.said().сказал(вид, сейчас);
        who.met().встретил(вид);
        who.eyes().смотреть(где, false);
        if (фраза.храбрится()) {
            this.фраза = фраза;
            who.eyes().выходка(5, 3.0f);
            this.взгляд = 5;
            this.ход = Ход.ХРАБРИТСЯ_СМОТРИТ;
            this.ждать = 60;
            return;
        }
        this.сказать(who, фраза, this.почему);
    }

    private void вздрогнуть(BoryaEntity who, Vec3d где, Lines.Фраза фраза) {
        boolean айВРеплике;
        who.eyes().вздрогнуть(где, 12);
        who.eyes().выходка(5, 1.0f);
        this.взгляд = 5;
        boolean bl = айВРеплике = фраза != null && !фраза.куски().isEmpty() && фраза.куски().get(0).пауза() == 0 && "урон".equals(фраза.куски().get(0).голос());
        if (!айВРеплике) {
            Sounds.ай((Entity)who);
        }
    }

    static void вздрогнутьВБою(BoryaEntity who, Vec3d где) {
        who.eyes().вздрогнуть(где, 12);
        who.eyes().выходка(5, 1.0f);
        Sounds.ай((Entity)who);
        who.diary().write(who.getWorld().getTime(), "вздрогнул", "от взрыва", "", 1, "враг атакует", "рядом взорвалось, в бою");
    }

    private void отпрыгнуть(BoryaEntity who, Vec3d от) {
        double прочьZ;
        if (!who.isOnGround() || who.isTouchingWater() || who.isInLava()) {
            return;
        }
        double прочьX = who.getX() - от.x;
        double длина = Math.hypot(прочьX, прочьZ = who.getZ() - от.z);
        if (длина < 0.01) {
            Vec3d взгляд = who.getRotationVec(1.0f);
            прочьX = -взгляд.x;
            прочьZ = -взгляд.z;
            длина = Math.max(0.01, Math.hypot(прочьX, прочьZ));
        }
        int x = MathHelper.floor((double)(who.getX() + (прочьX /= длина) * 1.6));
        int z = MathHelper.floor((double)(who.getZ() + (прочьZ /= длина) * 1.6));
        if (Spots.ground((BlockView)who.getWorld(), x, z, who.getBlockY(), 1, 1, who.getHeight()) == null) {
            McFriend.LOGGER.info("Боря: грохот — отпрыгнуть некуда");
            return;
        }
        who.setVelocity(прочьX * 0.28, 0.32, прочьZ * 0.28);
        who.velocityDirty = true;
    }

    private void ещёГрохнуло(BoryaEntity who, long сейчас) {
        Ears.Звук ещё = who.уши().взять(сейчас, з -> Boom.грохнуло(з, сейчас));
        if (ещё == null) {
            return;
        }
        who.eyes().вздрогнуть(ещё.где(), 12);
        Sounds.ай((Entity)who);
        if (!who.bubble().говорит()) {
            who.eyes().выходка(5, 1.0f);
            this.взгляд = 5;
        }
        if (ещё.это((RegistryEntry.Reference<GameEvent>)GameEvent.LIGHTNING_STRIKE) && Boom.близко(who, ещё.где()) && this.стоит()) {
            this.отпрыгнуть(who, ещё.где());
        }
    }

    private static boolean близко(BoryaEntity who, Vec3d где) {
        return who.getPos().distanceTo(где) <= 16.0;
    }

    private boolean стоит() {
        return switch (this.ход.ordinal()) {
            case 0, 1, 2, 7, 13, 14, 15, 16 -> true;
            default -> false;
        };
    }

    private Set<String> обстановка(BoryaEntity who, Identifier вид, Vec3d где) {
        HashSet<String> есть = new HashSet<String>();
        if (who.getPos().distanceTo(где) <= 16.0) {
            есть.add("близко");
        }
        if (Lines.МОЛНИЯ.equals(вид)) {
            if (who.getPos().distanceTo(где) <= 6.0) {
                есть.add("рядом");
            }
            if (Sights.видитТочку((Entity)who, где)) {
                есть.add("видел");
            }
        }
        if (Boom.уРеки(who)) {
            есть.add("у реки");
        }
        this.кровать = Boom.кровать(who);
        есть.add(this.кровать != null ? "есть кровать" : "нет кровати");
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            есть.add(Where.подКрышей(мир, who.getBlockPos()) ? "под крышей" : "не под крышей");
        }
        if (Lines.МОЛНИЯ.equals(вид)) {
            this.укрытие = this.найтиУкрытие(who);
            if (this.укрытие != null) {
                есть.add("есть укрытие");
            }
        }
        return есть;
    }

    private static boolean уРеки(BoryaEntity who) {
        World мир = who.getWorld();
        BlockPos.Mutable клетка = new BlockPos.Mutable();
        for (int dx = -16; dx <= 16; dx += 2) {
            for (int dz = -16; dz <= 16; dz += 2) {
                int z;
                int x = who.getBlockX() + dx;
                if (!мир.isChunkLoaded(x >> 4, (z = who.getBlockZ() + dz) >> 4)) continue;
                клетка.set(x, мир.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1, z);
                if (!мир.getFluidState((BlockPos)клетка).isIn(FluidTags.WATER) || !мир.getBiome((BlockPos)клетка).isIn(BiomeTags.IS_RIVER)) continue;
                return true;
            }
        }
        return false;
    }

    private static BlockPos кровать(BoryaEntity who) {
        BlockPos где = who.getBlockPos();
        BlockPos ближняя = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos клетка : BlockPos.iterate((BlockPos)где.add(-12, -3, -12), (BlockPos)где.add(12, 3, 12))) {
            double даль;
            if (!(who.getWorld().getBlockState(клетка).getBlock() instanceof BedBlock) || !((даль = клетка.getSquaredDistance((Vec3i)где)) < ближе)) continue;
            ближе = даль;
            ближняя = клетка.toImmutable();
        }
        return ближняя;
    }

    private void сказать(BoryaEntity who, Lines.Фраза фраза, String почему) {
        long сейчас = who.getWorld().getTime();
        this.фраза = фраза;
        this.кусок = -1;
        this.говорит = 0;
        this.наТебя = false;
        this.ход = Ход.ГОВОРИТ;
        who.bubble().сказать(фраза, this);
        this.лицоНаВсю(who, фраза, 0);
        who.diary().write(сейчас, фраза.тебе() ? "сказал игроку" : "сказал про грохот", "«" + фраза.текст() + "»", "", 1, this.name(), почему);
        McFriend.LOGGER.info("Боря: грохот — «{}» ({})", фраза.текст(), почему);
    }

    private void досказать(BoryaEntity who, Identifier что, String почему) {
        long сейчас = who.getWorld().getTime();
        Lines.Фраза фраза = Lines.про(что, (Entity)who, who.met(), who.getRandom());
        if (фраза.пусто()) {
            this.ход = Ход.ДОСТОЯТЬ;
            this.ждать = 30;
            return;
        }
        who.said().сказал(что, сейчас);
        who.met().встретил(что);
        this.сказать(who, фраза, почему);
        this.фраза = new Lines.Фраза(фраза.куски(), фраза.взгляд(), фраза.голос());
    }

    private void говорит(BoryaEntity who) {
        ++this.говорит;
        this.лицоПоКуску(who);
        if (!this.наТебя && this.фраза.тебе() && this.поджёг == null && this.говорит >= 12 && (who.eyes().наЦели() || this.говорит >= 40)) {
            PlayerEntity ты = Boom.игрок(who);
            if (ты != null) {
                who.eyes().смотреть((Entity)ты);
            }
            this.наТебя = true;
        }
        if (who.bubble().говорит()) {
            return;
        }
        if (this.фраза.прячется()) {
            this.прятаться(who);
        } else if (this.фраза.подКровать() && this.кровать != null) {
            this.кКровати(who);
        } else {
            this.ход = Ход.ДОСТОЯТЬ;
            this.ждать = 30;
        }
    }

    private void лицоПоКуску(BoryaEntity who) {
        int сейчас;
        int n = сейчас = who.bubble().чья() == this ? who.bubble().кусок() : -1;
        if (this.фраза == null || сейчас < 0 || сейчас == this.кусок) {
            return;
        }
        this.кусок = сейчас;
        if (сейчас < this.фраза.куски().size() && this.фраза.куски().get(сейчас).моргнуть()) {
            who.eyes().моргнутьСейчас();
        }
        if (this.фраза.взглядКуска(сейчас) == this.взгляд) {
            return;
        }
        this.лицоНаВсю(who, this.фраза, сейчас);
    }

    private void лицоНаВсю(BoryaEntity who, Lines.Фраза фраза, int с) {
        int лицо = фраза.взглядКуска(с);
        if (лицо == 0) {
            this.взгляд = лицо;
            return;
        }
        if (who.eyes().выходкаСейчас() == лицо) {
            who.eyes().продлить(лицо, фраза.держать(с));
        } else {
            who.eyes().выходка(лицо, фраза.держать(с));
        }
        this.взгляд = лицо;
    }

    private void прятаться(BoryaEntity who) {
        BlockPos куда = this.найтиУкрытие(who);
        if (куда == null) {
            куда = this.укрытие;
        }
        this.ход = Ход.ПРЯЧЕТСЯ_БЕЖИТ;
        this.ждать = 120;
        if (куда == null) {
            this.trip = -1;
            return;
        }
        who.безЛопаты(true);
        who.удирает(true);
        who.eyes().отпустить();
        this.trip = who.WalkTo(куда) ? who.trip() : -1;
    }

    private BlockPos найтиУкрытие(BoryaEntity who) {
        Spots.Columns колонны = Spots.of(who.getWorld());
        PlayerEntity ты = Boom.игрок(who);
        if (ты == null) {
            return null;
        }
        double отТебя = Math.atan2(who.getZ() - ты.getZ(), who.getX() - ты.getX());
        for (int даль = 2; даль <= 10; ++даль) {
            for (int шаг = 0; шаг < 24; ++шаг) {
                BlockPos клетка;
                int z;
                double угол = отТебя + Math.toRadians(15.0 * (double)((шаг + 1) / 2) * (double)(шаг % 2 == 0 ? 1 : -1));
                int x = MathHelper.floor((double)(who.getX() + Math.cos(угол) * (double)даль));
                if (!колонны.loaded(x, z = MathHelper.floor((double)(who.getZ() + Math.sin(угол) * (double)даль))) || (клетка = Spots.ground((BlockView)who.getWorld(), x, z, who.getBlockY(), 3, 3, who.getHeight())) == null || Sights.видноОттуда((Entity)who, клетка, (Entity)ты) || Boom.подДождём(who, клетка)) continue;
                return клетка;
            }
        }
        return null;
    }

    private static boolean подДождём(BoryaEntity who, BlockPos клетка) {
        World мир = who.getWorld();
        return Weather.падает(мир, клетка) == Biome.Precipitation.RAIN || Weather.падает(мир, клетка.up()) == Biome.Precipitation.RAIN;
    }

    private void кКровати(BoryaEntity who) {
        this.ход = Ход.К_КРОВАТИ;
        this.ждать = 120;
        BlockPos рядом = null;
        for (Direction сторона : Direction.Type.HORIZONTAL) {
            BlockPos клетка = Spots.ground((BlockView)who.getWorld(), this.кровать.getX() + сторона.getOffsetX(), this.кровать.getZ() + сторона.getOffsetZ(), this.кровать.getY(), 2, 2, who.getHeight());
            if (клетка == null) continue;
            рядом = клетка;
            break;
        }
        if (рядом == null) {
            this.trip = -1;
            return;
        }
        who.удирает(true);
        this.trip = who.WalkTo(рядом) ? who.trip() : -1;
    }

    private static TntEntity нашФитиль(BoryaEntity who, Ears.Звук з) {
        Entity entity;
        if (!з.это((RegistryEntry.Reference<GameEvent>)GameEvent.PRIME_FUSE) || !((entity = з.кто()) instanceof PlayerEntity)) {
            return null;
        }
        PlayerEntity игрок = (PlayerEntity)entity;
        List<TntEntity> рядом = who.getWorld().getEntitiesByClass(TntEntity.class, new Box(BlockPos.ofFloored((Position)з.где())).expand(1.5), динамит -> динамит.isAlive() && динамит.getOwner() == игрок);
        for (TntEntity динамит2 : рядом) {
            if (!((double)динамит2.distanceTo((Entity)who) <= 8.0)) continue;
            return динамит2;
        }
        return null;
    }

    void фитиль(BoryaEntity who, TntEntity динамит, PlayerEntity поджёг) {
        this.динамит = динамит;
        this.поджёг = поджёг;
        this.где = динамит.getPos();
        this.вид = Lines.ФИТИЛЬ;
        if (this.видит(who)) {
            this.заметил(who);
            return;
        }
        who.eyes().вздрогнуть(this.где, 24);
        who.eyes().смотреть(this.где, false);
        who.eyes().выходка(8, 2.5f);
        this.взгляд = 8;
        this.ход = Ход.ФИТИЛЬ_СЛЫШИТ;
        this.ждать = 24;
        McFriend.LOGGER.info("Боря: грохот — шипит за спиной, поворачиваюсь");
    }

    private boolean видит(BoryaEntity who) {
        return this.динамит != null && this.динамит.isAlive() && !this.динамит.isRemoved()
                && this.динамит.getWorld() == who.getWorld() && Sights.видитЧасть((Entity)who, (Entity)this.динамит);
    }

    private void заметил(BoryaEntity who) {
        who.eyes().смотреть(this.где, false);
        this.ход = Ход.ФИТИЛЬ_ЗАМЕТИЛ;
        this.заметилВ = who.getWorld().getTime();
    }

    private void увидел(BoryaEntity who) {
        Lines.Фраза крик;
        long сейчас = who.getWorld().getTime();
        this.почему = "игрок поджёг динамит рядом со мной";
        Sounds.ай((Entity)who);
        who.eyes().вздрогнуть(this.где, 6);
        who.eyes().выходка(5, 2.0f);
        this.взгляд = 5;
        who.diary().write(сейчас, "игрок поджёг динамит", "увидел горящий динамит и убежал", "", 1, this.name(), this.почему);
        if (who.said().можно(Lines.ФИТИЛЬ, сейчас) && !(крик = Lines.про(Lines.ФИТИЛЬ, (Entity)who, who.met(), who.getRandom())).пусто()) {
            who.said().сказал(Lines.ФИТИЛЬ, сейчас);
            who.met().встретил(Lines.ФИТИЛЬ);
            who.bubble().сказать(крик, this);
            this.лицоНаВсю(who, крик, 0);
            who.diary().write(сейчас, крик.тебе() ? "сказал игроку" : "сказал про грохот", "«" + крик.текст() + "»", "", 1, this.name(), this.почему);
            McFriend.LOGGER.info("Боря: грохот — динамит! «{}»", крик.текст());
        }
        BlockPos куда = this.прочь(who);
        this.ждать = 120;
        if (куда == null) {
            McFriend.LOGGER.info("Боря: грохот — бежать от динамита некуда");
            this.ход = Ход.ФИТИЛЬ_ЖДЁТ;
            return;
        }
        who.безЛопаты(true);
        who.удирает(true);
        who.eyes().отпустить();
        this.trip = who.WalkTo(куда) ? who.trip() : -1;
        this.ход = Ход.ФИТИЛЬ_БЕЖИТ;
    }

    private BlockPos прочь(BoryaEntity who) {
        BlockPos куда = this.прочь(who, 15.0, 20.0);
        return куда != null ? куда : this.прочь(who, 9.0, 13.0);
    }

    private BlockPos прочь(BoryaEntity who, double отДинамита, double доДинамита) {
        double прочьZ;
        Random жребий = who.getRandom();
        Spots.Columns колонны = Spots.of(who.getWorld());
        double прочьX = who.getX() - this.где.x;
        double прочь = Math.hypot(прочьX, прочьZ = who.getZ() - this.где.z) < 0.01 ? жребий.nextDouble() * Math.PI * 2.0 : Math.atan2(прочьZ, прочьX);
        BlockPos лучшая = null;
        double лучше = 0.0;
        for (int попытка = 0; попытка < 24; ++попытка) {
            double оттуда;
            BlockPos клетка;
            int z;
            double угол = прочь + (жребий.nextDouble() - 0.5) * Math.PI;
            double даль = отДинамита + жребий.nextDouble() * (доДинамита - отДинамита);
            int x = MathHelper.floor((double)(this.где.x + Math.cos(угол) * даль));
            if (!колонны.loaded(x, z = MathHelper.floor((double)(this.где.z + Math.sin(угол) * даль))) || (клетка = Spots.ground((BlockView)who.getWorld(), x, z, who.getBlockY(), 3, 3, who.getHeight())) == null || !((оттуда = Vec3d.ofBottomCenter((Vec3i)клетка).distanceTo(this.где)) >= отДинамита)) continue;
            double путь = клетка.getSquaredDistance((Position)who.getPos());
            if (лучшая != null && !(путь < лучше)) continue;
            лучшая = клетка;
            лучше = путь;
        }
        return лучшая;
    }

    private boolean бах(BoryaEntity who, long сейчас) {
        Ears.Звук бах = who.уши().взять(сейчас, з -> з.это((RegistryEntry.Reference<GameEvent>)GameEvent.EXPLODE) && з.где().distanceTo(this.где) < 3.0);
        if (бах == null) {
            return false;
        }
        if (this.ход == Ход.ФИТИЛЬ_СЛЫШИТ || this.ход == Ход.ФИТИЛЬ_ЗА_СТЕНОЙ || this.ход == Ход.ФИТИЛЬ_ЗАМЕТИЛ) {
            this.динамит = null;
            this.поджёг = null;
            this.грохнуло(who, Lines.ВЗРЫВ, бах.где(), null);
            return true;
        }
        if (this.идёт(who)) {
            who.stop();
        }
        this.стать(who);
        Sounds.ай((Entity)who);
        who.eyes().вздрогнуть(бах.где(), 12);
        who.eyes().выходка(5, 1.0f);
        who.eyes().смотреть(бах.где(), false);
        this.взгляд = 5;
        this.где = бах.где();
        this.ход = Ход.ПОСЛЕ_ВЗРЫВА;
        this.ждать = 30;
        return true;
    }

    private void после(BoryaEntity who, long сейчас) {
        if (!who.said().можно(Lines.ПОСЛЕ_ФИТИЛЯ, сейчас)) {
            this.прищуриться(who);
            return;
        }
        Lines.Фраза фраза = Lines.про(Lines.ПОСЛЕ_ФИТИЛЯ, (Entity)who, who.met(), who.getRandom());
        if (фраза.пусто()) {
            this.прищуриться(who);
            return;
        }
        who.said().сказал(Lines.ПОСЛЕ_ФИТИЛЯ, сейчас);
        who.met().встретил(Lines.ПОСЛЕ_ФИТИЛЯ);
        this.сказать(who, фраза, "игрок поджёг динамит рядом со мной");
    }

    private void прищуриться(BoryaEntity who) {
        who.eyes().выходка(3, 2.0f);
        this.взгляд = 3;
        Sounds.голосом((Entity)who, "злой");
        this.ход = Ход.ДОСТОЯТЬ;
        this.ждать = 40;
        McFriend.LOGGER.info("Боря: грохот — молча щурится на тебя");
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void стать(BoryaEntity who) {
        this.trip = -1;
        who.удирает(false);
        who.безЛопаты(false);
    }

    static PlayerEntity игрок(BoryaEntity who) {
        return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
    }

    public String ход() {
        return this.ход.name();
    }

    public Lines.Фраза фраза() {
        return this.фраза;
    }

    public Identifier вид() {
        return this.вид;
    }

    static boolean горит(Entity кто) {
        TntEntity динамит;
        return кто instanceof TntEntity && (динамит = (TntEntity)кто).isAlive();
    }

    private static enum Ход {
        ГОВОРИТ("говорит"),
        ХРАБРИТСЯ_СМОТРИТ("смотрит на место взрыва"),
        ХРАБРИТСЯ_К_ТЕБЕ("храбрится"),
        ПРЯЧЕТСЯ_БЕЖИТ("бежит прятаться"),
        ПРЯЧЕТСЯ_СИДИТ("прячется"),
        ПРЯЧЕТСЯ_НАШЁЛ("его нашли — смотрит на тебя"),
        К_КРОВАТИ("бежит к кровати"),
        У_КРОВАТИ("смотрит на кровать"),
        ФИТИЛЬ_СЛЫШИТ("слышит шипение"),
        ФИТИЛЬ_ЗА_СТЕНОЙ("смотрит, что шипит"),
        ФИТИЛЬ_ЗАМЕТИЛ("заметил динамит"),
        ФИТИЛЬ_БЕЖИТ("бежит от динамита"),
        ФИТИЛЬ_ЖДЁТ("ждёт взрыва"),
        ПОСЛЕ_ВЗРЫВА("смотрит на место взрыва"),
        ПОСЛЕ_К_ТЕБЕ("поворачивается к тебе"),
        КРИПЕР_РВАНУЛ("смотрит, где рванул крипер"),
        ДОСТОЯТЬ("стоит"),
        ГОТОВО("");

        final String словами;

        private Ход(String словами) {
            this.словами = словами;
        }
    }
}

