/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Ashore;
import net.donila.friend.task.BedCarry;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Fallen;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Hide;
import net.donila.friend.task.Shelter;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Tell;
import net.donila.friend.task.Water;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class RainTalk {
    static final int МЕЖДУ = 80;
    static final double БЕЖАТЬ_ЕЩЁ = 5.0;
    static final int ПЕРЕЖДАТЬ_ОТ = 2400;
    static final int ПЕРЕЖДАТЬ_ДО = 3600;
    static final int ЖДАТЬ_СКАЗАТЬ = 160;
    static final int ЖДАТЬ_ВЫСОХ = 400;
    static final int ЖДАТЬ_НАЧАЛО = 100;
    static final int НОВЫЙ_ДОЖДЬ = 600;
    static final int ГЛЯДЕТЬ = 20;
    static final int ДОВЕСТИ = 20;
    static final int ИСКАТЬ_УЛИЦУ = 8;
    static final double ТЫ_РЯДОМ = 16.0;
    public static final String ПРО_ПОГОДУ = "сказал про погоду";
    private static final AtomicInteger СБРОС;
    private int сброшено = СБРОС.get();
    private boolean дождь;
    private long дождьБыл = -1L;
    private boolean началоГотово;
    private long началоЖдётС = -1L;
    private boolean бегСказан;
    private boolean прятался;
    private Shelter.Вид добежалДо;
    private long добежалКогда = -1L;
    private long пережидатьС = -1L;
    private boolean негдеСказано;
    private long негдеС = -1L;
    private boolean высохСказано;
    private long высохЖдётС = -1L;
    private boolean мокВЭтотДождь;
    private long конецЖдётС = -1L;
    private long снегБыл = -1L;
    private boolean снегЖдёт;
    private Сценка сценка;
    private Vec3d смотрелНаТочку;
    private PlayerEntity смотрелНаТебя;
    private long последняя = -1L;
    private Lines.Фраза говорит;
    private int кусок = -1;
    private int взгляд = Integer.MIN_VALUE;
    private final List<Identifier> история = new ArrayList<Identifier>();
    private Lines.Фраза последняяФраза;

    public static void сброс() {
        СБРОС.incrementAndGet();
    }

    public void tick(BoryaEntity who) {
        Weather погода;
        boolean снаружи;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        long сейчас = мир.getTime();
        if (this.сброшено != СБРОС.get()) {
            this.сброшено = СБРОС.get();
            this.сбросить(who, сейчас);
        }
        this.лицоПоКуску(who);
        if (who.bubble().моя(this)) {
            this.последняя = сейчас;
        }
        boolean наНём = (снаружи = (погода = who.погода()).снаружиДождь()) && погода.сейчас().где() == Weather.Где.НА_НЁМ;
        boolean прячется = who.tasks().current() instanceof Hide;
        if (снаружи) {
            if (!this.дождь || сейчас - this.дождьБыл > 600L) {
                this.новыйДождь();
            }
            this.дождь = true;
            this.дождьБыл = сейчас;
        } else if (this.дождь && !мир.isRaining()) {
            this.дождь = false;
            this.кончился(who, сейчас);
        }
        this.сценка(who, сейчас, прячется);
        if (this.дождь) {
            this.началоИБег(who, сейчас, наНём, прячется);
            this.добежал(who, сейчас);
            this.высох(who, сейчас, прячется);
            this.пережидает(who, сейчас, прячется);
            this.негде(who, сейчас, наНём, прячется);
        } else {
            this.конец(who, сейчас);
        }
        this.снег(who, сейчас);
        this.прятался = прячется;
    }

    private void новыйДождь() {
        this.началоГотово = false;
        this.началоЖдётС = -1L;
        this.пережидатьС = -1L;
        this.негдеСказано = false;
        this.негдеС = -1L;
        this.высохСказано = false;
        this.высохЖдётС = -1L;
        this.мокВЭтотДождь = false;
        this.конецЖдётС = -1L;
    }

    private void началоИБег(BoryaEntity who, long сейчас, boolean наНём, boolean прячется) {
        if (!this.началоГотово && наНём) {
            if (this.началоЖдётС < 0L) {
                this.началоЖдётС = сейчас;
            }
            if (!who.said().можно(Lines.ДОЖДЬ_НАЧАЛСЯ, сейчас) || сейчас - this.началоЖдётС > 100L) {
                this.началоГотово = true;
            } else if (this.можно(who, сейчас) && this.сразу(who, Lines.ДОЖДЬ_НАЧАЛСЯ, "первые капли", сейчас)) {
                this.началоГотово = true;
            }
        }
        if (прячется && !this.прятался) {
            this.бегСказан = false;
        }
        if (!прячется || this.бегСказан || !who.said().можно(Lines.ДОЖДЬ_БЕЖИТ, сейчас)) {
            return;
        }
        Shelter.Место м = who.укрытие().место();
        if (м != null && Math.sqrt(who.getBlockPos().getSquaredDistance((Vec3i)м.где())) > 5.0 && this.можно(who, сейчас)) {
            this.бегСказан = this.сразу(who, Lines.ДОЖДЬ_БЕЖИТ, "бежит в укрытие: " + м.словами(), сейчас);
        }
    }

    void спрятался(BoryaEntity who, Shelter.Вид вид) {
        this.добежалДо = вид;
        this.добежалКогда = who.getWorld().getTime();
    }

    private void добежал(BoryaEntity who, long сейчас) {
        Identifier вид;
        if (this.добежалДо == null) {
            return;
        }
        if (сейчас - this.добежалКогда > 160L) {
            this.добежалДо = null;
            return;
        }
        if (!this.можно(who, сейчас)) {
            return;
        }
        boolean дом = this.добежалДо == Shelter.Вид.ДОМ || this.добежалДо == Shelter.Вид.ДОМ_У_ПЕЧКИ;
        Identifier identifier = вид = дом ? Lines.ДОЖДЬ_ДОМА : Lines.ДОЖДЬ_УКРЫЛСЯ;
        if (who.said().можно(вид, сейчас)) {
            this.глядя(who, вид, Set.of(), "спрятался: " + this.добежалДо.слово, false, сейчас);
        }
        this.добежалДо = null;
        this.пережидатьС = сейчас + (long)this.через(who);
    }

    private void высох(BoryaEntity who, long сейчас, boolean прячется) {
        int уровень = who.вода().уровень();
        if (уровень > 0) {
            this.мокВЭтотДождь = true;
        }
        if (!this.высохСказано && this.высохЖдётС < 0L && this.мокВЭтотДождь && уровень == 0 && who.погода().вСухомУДождя() && !прячется) {
            this.высохЖдётС = сейчас;
            this.мокВЭтотДождь = false;
            this.добежалДо = null;
        }
        if (this.высохЖдётС < 0L) {
            return;
        }
        if (сейчас - this.высохЖдётС > 400L || !who.погода().вСухомУДождя()) {
            this.высохЖдётС = -1L;
            return;
        }
        if (this.можно(who, сейчас)) {
            Identifier вид = Shelter.дома(who) ? Lines.ДОЖДЬ_ДОМА : Lines.ДОЖДЬ_УКРЫЛСЯ;
            this.глядя(who, вид, Set.of("сухой"), "высох в укрытии", false, сейчас);
            this.высохСказано = true;
            this.высохЖдётС = -1L;
        }
    }

    private void пережидает(BoryaEntity who, long сейчас, boolean прячется) {
        if (!who.погода().вСухомУДождя() || прячется) {
            return;
        }
        if (this.пережидатьС < 0L) {
            this.пережидатьС = сейчас + (long)this.через(who);
            return;
        }
        if (сейчас >= this.пережидатьС && this.можно(who, сейчас) && who.said().можно(Lines.ДОЖДЬ_ЖДЁТ, сейчас)) {
            this.глядя(who, Lines.ДОЖДЬ_ЖДЁТ, Set.of(), "пережидает дождь", false, сейчас);
            this.пережидатьС = сейчас + (long)this.через(who);
        }
    }

    private void негде(BoryaEntity who, long сейчас, boolean наНём, boolean прячется) {
        boolean пора;
        if (!наНём || прячется || !who.укрытие().нет()) {
            return;
        }
        boolean bl = пора = !this.негдеСказано || сейчас >= this.негдеС;
        if (пора && this.можно(who, сейчас) && who.said().можно(Lines.ДОЖДЬ_НЕГДЕ, сейчас)) {
            this.сразу(who, Lines.ДОЖДЬ_НЕГДЕ, "укрытия нет", сейчас);
            this.негдеСказано = true;
            this.негдеС = сейчас + (long)this.через(who);
        }
    }

    private void кончился(BoryaEntity who, long сейчас) {
        this.добежалДо = null;
        this.высохЖдётС = -1L;
        if (this.сценка != null && this.сценка.шаг != Шаг.ГОВОРИТ) {
            this.бросить(who);
        }
        if (who.said().можно(Lines.ДОЖДЬ_КОНЧИЛСЯ, сейчас)) {
            this.конецЖдётС = сейчас;
        }
    }

    private void конец(BoryaEntity who, long сейчас) {
        if (this.конецЖдётС < 0L) {
            return;
        }
        if (сейчас - this.конецЖдётС > 160L) {
            this.конецЖдётС = -1L;
            return;
        }
        if (this.можно(who, сейчас)) {
            this.конецЖдётС = -1L;
            this.глядя(who, Lines.ДОЖДЬ_КОНЧИЛСЯ, Set.of(), "дождь кончился", true, сейчас);
        }
    }

    private void снег(BoryaEntity who, long сейчас) {
        boolean наНём;
        Weather.Сводка с = who.погода().сейчас();
        boolean bl = наНём = с.что() == Weather.Осадки.СНЕГ && с.где() == Weather.Где.НА_НЁМ;
        if (наНём) {
            if (this.снегБыл < 0L || сейчас - this.снегБыл > 600L) {
                this.снегЖдёт = true;
            }
            this.снегБыл = сейчас;
        }
        if (!this.снегЖдёт) {
            return;
        }
        if (!наНём || !who.said().можно(Lines.СНЕГ, сейчас)) {
            this.снегЖдёт = false;
            return;
        }
        if (this.можно(who, сейчас)) {
            this.сразу(who, Lines.СНЕГ, "пошёл снег", сейчас);
            this.снегЖдёт = false;
        }
    }

    private boolean сразу(BoryaEntity who, Identifier вид, String почему, long сейчас) {
        Lines.Фраза ф = Lines.про(вид, (Entity)who, who.met(), who.getRandom(), this.есть(who));
        if (ф.пусто()) {
            return false;
        }
        Сценка с = new Сценка(вид, ф, почему);
        с.ты = ф.тебе() ? this.ты(who) : null;
        this.говорить(who, с, сейчас);
        return true;
    }

    private void глядя(BoryaEntity who, Identifier вид, Set<String> нужно, String почему, boolean поглядеть, long сейчас) {
        Lines.Фраза ф = Lines.про(вид, (Entity)who, who.met(), who.getRandom(), this.есть(who), нужно);
        if (ф.пусто()) {
            return;
        }
        Сценка с = new Сценка(вид, ф, почему);
        PlayerEntity ты = this.ты(who);
        Vec3d улица = RainTalk.улица(who);
        if (поглядеть && улица != null) {
            с.шаг = Шаг.УЛИЦА;
            с.точка = улица;
            с.ты = ф.тебе() ? ты : null;
        } else {
            с.шаг = Шаг.ПОВОРОТ;
            if (ф.тебе() && ты != null) {
                с.ты = ты;
            } else if (улица != null) {
                с.точка = улица;
            } else {
                с.ты = ты;
            }
        }
        if (!с.естьКуда()) {
            this.говорить(who, с, сейчас);
            return;
        }
        с.с = сейчас;
        this.сценка = с;
        this.смотреть(who, с);
    }

    private void сценка(BoryaEntity who, long сейчас, boolean прячется) {
        Сценка с = this.сценка;
        if (с == null) {
            return;
        }
        Task дело = who.tasks().current();
        if (дело instanceof Boom || дело instanceof Fear || дело instanceof Foe || дело instanceof Fallen || who.ordered() || прячется || RainTalk.занятКроватью(дело) || who.ворчитНа() != null) {
            this.бросить(who);
            return;
        }
        long прошло = сейчас - с.с;
        switch (с.шаг.ordinal()) {
            case 0: {
                this.смотреть(who, с);
                if (!(who.eyes().наЦели() && прошло >= 20L || прошло >= 40L)) {
                    return;
                }
                if (с.ты != null) {
                    с.точка = null;
                    с.шаг = Шаг.ПОВОРОТ;
                    с.с = сейчас;
                    this.смотреть(who, с);
                    return;
                }
                this.говоритьВСценке(who, с, сейчас);
                break;
            }
            case 1: {
                this.смотреть(who, с);
                if (!who.eyes().наЦели() && прошло < 20L) break;
                this.говоритьВСценке(who, с, сейчас);
                break;
            }
            case 2: {
                if (who.bubble().моя(this)) {
                    this.смотреть(who, с);
                    return;
                }
                this.бросить(who);
            }
        }
    }

    private void говоритьВСценке(BoryaEntity who, Сценка с, long сейчас) {
        if (who.bubble().говорит()) {
            if (сейчас - с.с > 160L) {
                this.бросить(who);
            }
            return;
        }
        this.говорить(who, с, сейчас);
    }

    private void смотреть(BoryaEntity who, Сценка с) {
        if (с.шаг == Шаг.УЛИЦА && с.точка != null) {
            who.eyes().смотреть(с.точка, false);
        } else if (с.ты != null) {
            who.eyes().смотреть((Entity)с.ты);
        } else if (с.точка != null) {
            who.eyes().смотреть(с.точка, false);
        }
    }

    private void бросить(BoryaEntity who) {
        boolean наш;
        Сценка с = this.сценка;
        this.сценка = null;
        if (с == null) {
            return;
        }
        boolean bl = наш = с.ты != null && who.eyes().кто() == с.ты || с.точка != null && who.eyes().точка() == с.точка;
        if (наш) {
            who.eyes().отпустить();
        }
    }

    public boolean держитВзгляд() {
        return this.сценка != null && this.сценка.естьКуда();
    }

    private boolean можно(BoryaEntity who, long сейчас) {
        if (this.сценка != null || who.bubble().говорит() || this.последняя >= 0L && сейчас - this.последняя < 80L) {
            return false;
        }
        Water вода = who.вода();
        if (вода.вВоде() || вода.мнётся() || !"НЕТ".equals(вода.наБерегу())) {
            return false;
        }
        Task дело = who.tasks().current();
        return !(дело instanceof Boom) && !(дело instanceof Fear) && !(дело instanceof Foe) && !(дело instanceof Fallen) && !(дело instanceof Tell) && !(дело instanceof Ashore) && !RainTalk.занятКроватью(дело) && who.ворчитНа() == null;
    }

    private static boolean занятКроватью(Task дело) {
        Sleep сон;
        return дело instanceof BedCarry || дело instanceof Sleep && (сон = (Sleep)дело).занятКроватью();
    }

    private void говорить(BoryaEntity who, Сценка с, long сейчас) {
        Lines.Фраза ф = с.ф;
        who.bubble().сказать(ф, this);
        who.said().сказал(с.вид, сейчас);
        who.met().встретил(с.вид);
        this.говорит = ф;
        this.кусок = -1;
        this.взгляд = Integer.MIN_VALUE;
        this.последняя = сейчас;
        this.история.add(с.вид);
        this.последняяФраза = ф;
        this.смотрелНаТочку = с.ты == null ? с.точка : null;
        this.смотрелНаТебя = с.ты;
        if (с.естьКуда()) {
            с.шаг = Шаг.ГОВОРИТ;
            с.с = сейчас;
            this.сценка = с;
            this.смотреть(who, с);
        }
        who.diary().write(сейчас, ф.тебе() ? "сказал игроку" : ПРО_ПОГОДУ, "«" + ф.текст() + "»", "", 1, who.ordered() ? "приказ человека" : who.tasks().now(), с.почему);
        McFriend.LOGGER.info("Боря: погода — «{}» ({}, {}; глядя {})", new Object[]{ф.текст(), с.вид.getPath(), с.почему, с.ты != null ? "на тебя" : (с.точка != null ? "на улицу" : "как есть")});
    }

    private Set<String> есть(BoryaEntity who) {
        Weather.Крыша чем;
        BlockPos печка;
        HashSet<String> есть = new HashSet<String>();
        ServerWorld мир = (ServerWorld)who.getWorld();
        if (who.вода().уровень() == 0 && !who.вода().вВоде()) {
            есть.add("сухой");
        } else {
            есть.add("мокрый");
        }
        PlayerEntity ты = this.ты(who);
        if (ты != null && (мир.hasRain(ты.getBlockPos()) || мир.hasRain(BlockPos.ofFloored((double)ты.getX(), (double)ты.getBoundingBox().maxY, (double)ты.getZ())))) {
            есть.add("ты под дождём");
        }
        if (!Shelter.дома(who)) {
            есть.add("не дома");
        }
        if ((печка = Shelter.печкаДома(who)) != null) {
            есть.add("есть печка");
            BlockState блок = мир.getBlockState(печка);
            if (блок.contains(Properties.LIT) && ((Boolean)блок.get(Properties.LIT)).booleanValue()) {
                есть.add("печка горит");
            }
        }
        if ((чем = who.погода().сейчас().чем()) == Weather.Крыша.ЛИСТВА) {
            есть.add("под деревом");
        } else if (чем == Weather.Крыша.КРЫША || чем == Weather.Крыша.ВОДА) {
            есть.add("не под деревом");
        }
        return есть;
    }

    private PlayerEntity ты(BoryaEntity who) {
        return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
    }

    private int через(BoryaEntity who) {
        return 2400 + who.getRandom().nextInt(1201);
    }

    static Vec3d улица(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        Vec3d глаза = who.getEyePos();
        BlockPos ноги = who.getBlockPos();
        if (!Shelter.подКрышей(мир, ноги)) {
            return глаза.add(Vec3d.fromPolar((float)-45.0f, (float)who.getHeadYaw()).multiply(6.0));
        }
        ArrayList<BlockPos> открытые = new ArrayList<BlockPos>();
        for (int dx = -8; dx <= 8; ++dx) {
            for (int dz = -8; dz <= 8; ++dz) {
                int z;
                int x;
                if (dx == 0 && dz == 0 || мир.getTopY(Heightmap.Type.MOTION_BLOCKING, x = ноги.getX() + dx, z = ноги.getZ() + dz) > ноги.getY() + 1) continue;
                открытые.add(new BlockPos(x, ноги.getY(), z));
            }
        }
        открытые.sort(Comparator.comparingDouble(к -> к.getSquaredDistance((Vec3i)ноги)));
        for (BlockPos к2 : открытые) {
            Vec3d цель = new Vec3d((double)к2.getX() + 0.5, глаза.y, (double)к2.getZ() + 0.5);
            BlockHitResult удар = мир.raycast(new RaycastContext(глаза, цель, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, (Entity)who));
            if (удар.getType() != HitResult.Type.MISS) continue;
            return цель.add(цель.subtract(глаза).normalize().multiply(2.0));
        }
        return null;
    }

    private void сбросить(BoryaEntity who, long сейчас) {
        who.said().забыть();
        this.последняя = -1L;
        this.началоГотово = false;
        this.началоЖдётС = -1L;
        this.высохСказано = false;
        this.негдеСказано = false;
        this.снегЖдёт = this.снегБыл >= 0L;
        this.пережидатьС = сейчас + 100L;
        this.негдеС = сейчас + 100L;
        McFriend.LOGGER.info("Боря: молчание сброшено — из окна");
    }

    private void лицоПоКуску(BoryaEntity who) {
        int лицо;
        if (this.говорит == null) {
            return;
        }
        if (who.bubble().чья() != this) {
            this.говорит = null;
            return;
        }
        int сейчас = who.bubble().кусок();
        if (сейчас < 0 || сейчас == this.кусок) {
            return;
        }
        this.кусок = сейчас;
        if (сейчас < this.говорит.куски().size() && this.говорит.куски().get(сейчас).моргнуть()) {
            who.eyes().моргнутьСейчас();
        }
        if ((лицо = this.говорит.взглядКуска(сейчас)) != this.взгляд) {
            this.взгляд = лицо;
            if (лицо != 0) {
                float секунд = this.говорит.держать(сейчас);
                if (who.eyes().выходкаСейчас() == лицо) {
                    who.eyes().продлить(лицо, секунд);
                } else {
                    who.eyes().выходка(лицо, секунд);
                }
            }
        }
    }

    public List<Identifier> история() {
        return this.история;
    }

    public Vec3d улицаСейчас() {
        Сценка с = this.сценка;
        if (с == null) {
            return null;
        }
        return с.шаг == Шаг.УЛИЦА || с.ты == null ? с.точка : null;
    }

    public Lines.Фраза последняяФраза() {
        return this.последняяФраза;
    }

    public Vec3d смотрелНаТочку() {
        return this.смотрелНаТочку;
    }

    public PlayerEntity смотрелНаТебя() {
        return this.смотрелНаТебя;
    }

    static {
        Diary.класс(ПРО_ПОГОДУ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        СБРОС = new AtomicInteger();
    }

    private static final class Сценка {
        final Identifier вид;
        final Lines.Фраза ф;
        final String почему;
        Шаг шаг;
        long с;
        Vec3d точка;
        PlayerEntity ты;

        Сценка(Identifier вид, Lines.Фраза ф, String почему) {
            this.вид = вид;
            this.ф = ф;
            this.почему = почему;
        }

        boolean естьКуда() {
            return this.точка != null || this.ты != null;
        }
    }

    private static enum Шаг {
        УЛИЦА,
        ПОВОРОТ,
        ГОВОРИТ;

    }
}

