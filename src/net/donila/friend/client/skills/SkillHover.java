/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.donila.friend.client.skills.SkillArt;
import net.donila.friend.client.skills.SkillBranches;
import net.donila.friend.client.skills.SkillClip;
import net.donila.friend.client.skills.SkillSounds;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

@Environment(value=EnvType.CLIENT)
final class SkillHover {
    static final long НЕТ = Long.MIN_VALUE;
    final SkillBranches.Ветка ветка;
    final Настр н;
    final boolean мордочка;
    final boolean добыча;
    final boolean удар;
    final boolean корм;
    final boolean урожай;
    final boolean бой;
    final boolean дружба;
    final boolean строительство;
    private long buildHover = НЕТ;
    private boolean buildPlaced;
    static final double ВХОД = 160.0;
    static final double ВЫХОД = 120.0;
    double нав;
    boolean былНад;
    private long былоКадр = Long.MIN_VALUE;
    final List<Частица> частицы = new ArrayList<Частица>();
    final List<Сердце> сердца = new ArrayList<Сердце>();
    final List<Звезда> звёзды = new ArrayList<Звезда>();
    long конецВсплеска;
    boolean естьАлмаз;
    boolean естьКурица;
    long ударНачало = Long.MIN_VALUE;
    long тряскаДо;
    boolean ударБыл;
    long кормНачало = Long.MIN_VALUE;
    long добычаС;
    long следСердце;
    boolean кормБыл;
    long биениеНачало = Long.MIN_VALUE;
    long мурНачало;
    long моргНачало = Long.MIN_VALUE;
    int ударовСердца;
    double мышьX;
    double мышьY;
    long внизДо;
    long следВниз;
    long следМорг;
    long моргС = Long.MIN_VALUE;
    long голосБыл = Long.MIN_VALUE;
    long мордаБыло = Long.MIN_VALUE;
    final double[][] мзр = new double[2][2];
    double уголКирки;
    long значокБыло = Long.MIN_VALUE;
    long клипНачало = Long.MIN_VALUE;
    long эффектКадр = Long.MIN_VALUE;
    double клипНазадT0;
    double клипНазадОт;
    boolean клипНазад;
    boolean клипДоиграть;
    double[] клипТочки;
    SkillClip.Разбор клипУходОт;
    SkillClip.Разбор клипСмесьОт;
    long клипУходT0;
    long клипСмесьT0;
    boolean клипУход;
    boolean клипСмесь;
    boolean клипСмесьНаведение;
    boolean клипЖдёт;
    double клипУходПрозр;
    double клипПрозр = 1.0;
    Замок замок = Замок.НЕТ;
    boolean сам;
    boolean слеш = true;
    long дёрг = Long.MIN_VALUE;
    long сломан = Long.MIN_VALUE;
    private static final Set<String> КУРИНОЕ = Set.of("chicken", "feather", "egg");
    static final Set<String> САМОЦВЕТЫ = Set.of("diamond", "emerald", "amethyst_shard", "lapis_lazuli");
    private static final List<SkillBranches.Доля> ШЕРСТЬ = List.of(new SkillBranches.Доля("white_wool", 81.836), new SkillBranches.Доля("light_gray_wool", 5.0), new SkillBranches.Доля("gray_wool", 5.0), new SkillBranches.Доля("black_wool", 5.0), new SkillBranches.Доля("brown_wool", 3.0), new SkillBranches.Доля("pink_wool", 0.164));
    private static final double КУРИЦА_ШАНС = 0.25;
    static final long КОРМ_ЖДАТЬ = 120L;
    static final long КОРМ_ВПЕРЁД = 130L;
    static final long КОРМ_НАЗАД = 260L;
    static final long КОРМ_ДОБЫЧА = 250L;
    static final long БИЕНИЕ_МС = 860L;
    static final double РУКОЯТЬ_X = -10.0;
    static final double РУКОЯТЬ_Y = 13.0;
    private static final double ЗАМАХ_МС = 140.0;
    private static final double УДАР_МС = 70.0;
    static final long МОРДА_ЖДЁТ = 1000L;
    private static final double МОРДА_СКОРОСТЬ = 9.0;
    private static final double[][] МОРДА_ГЛАЗА = new double[][]{{1.375, 5.0}, {6.625, 5.0}};
    private static final double[][] МОРДА_ХОД = new double[][]{{-1.04, 0.4}, {-0.4, 1.04}};
    private static final long БЛИК = 233L;
    private static final double НАЗАД_БЫСТРЕЕ = 1.5;
    static final long УХОД_МС = 150L;
    static final long ТРЕСК_МС = 690L;
    static final long ПОЯВЛ_МС = 420L;
    static final long ХВОСТ_МС = 300L;
    private static final double ГРОМКОСТЬ_РАЙЗЕРА = 0.15;
    Повышение пов;
    final List<Осколок> осколки = new ArrayList<Осколок>();
    private final List<Отложенный> отложено = new ArrayList<Отложенный>();

    private static Настр настр(String id) {
        return switch (id) {
            case "garden" -> new Настр(false, 200.0, 1.0, 0.5, 0.0, 1.0, 0.0, 0.5, 0.25);
            case "mine" -> new Настр(true, 200.0, 0.6, 0.5, 35.0, 0.75, 0.0, 0.25, 0.35);
            case "herd" -> new Настр(false, 200.0, 0.6, 0.5, 0.0, 1.0, 0.29, 0.55, 0.4);
            case "fight" -> new Настр(false, 200.0, 0.6, 0.5, 40.0, 0.9, 0.0, 0.3, 0.35);
            case "build" -> new Настр(false, 260.0, 0.55, 0.55, 0.0, 1.0, 0.22, 0.35, 0.4);
            case "friend" -> new Настр(false, 200.0, 0.4, 0.5, 0.0, 1.0, 0.0, 0.0, 0.2);
            default -> new Настр(false, 200.0, 0.4, 0.5, 0.0, 1.0, 0.0, 0.4, 0.5);
        };
    }

    SkillHover(SkillBranches.Ветка ветка) {
        this.ветка = ветка;
        this.н = SkillHover.настр(ветка.id());
        String id = ветка.id();
        this.мордочка = id.equals("borya");
        this.добыча = this.удар = id.equals("mine");
        this.корм = id.equals("herd");
        this.урожай = id.equals("garden");
        this.бой = id.equals("fight");
        this.дружба = id.equals("friend");
        this.строительство = id.equals("build");
    }

    int видимая() {
        if (this.пов != null) {
            return this.пов.разбит ? this.пов.в : this.пов.старая;
        }
        return SkillTiers.показано(this.ветка.id());
    }

    SkillBranches.Ступень ступень() {
        return this.ветка.ступени().get(this.видимая() - 1);
    }

    static double сПерелётом(double t) {
        double c1 = 1.70158;
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    static double шум(double t, double зерно) {
        double[] r = new double[7];
        for (int n = 1; n <= 6; ++n) {
            double v = StrictMath.sin(зерно * 12.9898 + (double)n * 78.233) * 43758.5453;
            r[n] = v - Math.floor(v);
        }
        return 0.5 * Math.sin(t * (1.5 + r[1]) * 2.0 + r[2] * 6.283) + 0.3 * Math.sin(t * (2.6 + r[3]) * 2.0 + r[4] * 6.283) + 0.2 * Math.sin(t * (4.1 + r[5]) * 2.0 + r[6] * 6.283);
    }

    double f(boolean над) {
        return над ? SkillHover.сПерелётом(this.нав) : SkillHover.плавно(this.нав);
    }

    int рост(boolean над) {
        return (int)Math.min(2.0, Math.max(0.0, Math.floor(2.0 * this.f(над) + 0.5)));
    }

    void кадр(boolean над, long now, SkillClip клип) {
        Iterator<Отложенный> it = this.отложено.iterator();
        while (it.hasNext()) {
            Отложенный о = it.next();
            if (now < о.когда()) continue;
            SkillSounds.звук(о.з(), о.громкость(), о.высота());
            it.remove();
        }
        long dt = Math.min(100L, this.былоКадр == Long.MIN_VALUE ? 0L : now - this.былоКадр);
        this.былоКадр = now;
        this.нав = Math.max(0.0, Math.min(1.0, this.нав + (над ? (double)dt / 160.0 : (double)(-dt) / 120.0)));
        if (над && !this.былНад) {
            SkillHover.тикНаведения();
        }
        if (над != this.былНад) {
            this.навёл(над, now, клип);
        }
        this.былНад = над;
        if (строительство && над && buildHover != НЕТ && !buildPlaced && now - buildHover >= 180L) {
            buildPlaced = true;
            if (!SkillsScreen.заперта("build")) {
                this.всплеск(now);
                SkillSounds.звук(SoundEvents.BLOCK_WOOD_PLACE, 0.8 * this.н.громкостьЗначка(), 0.95);
                this.тряскаДо = now + 90L;
            }
        }
        if (this.удар && над && this.ударНачало != Long.MIN_VALUE && !this.ударБыл && (double)now >= (double)this.ударНачало + this.моментУдара()) {
            this.ударБыл = true;
            this.всплеск(now);
            SkillSounds.звук(SoundEvents.BLOCK_STONE_BREAK, 1.0 * this.н.громкостьЗначка(), SkillSounds.случ(0.75, 0.85));
            this.тряскаДо = now + 120L;
        }
        if (this.корм && над && this.кормНачало != Long.MIN_VALUE && !this.кормБыл && now >= this.кормНачало + 130L) {
            this.кормБыл = true;
            this.всплеск(now + 250L);
            SkillSounds.звук(SoundEvents.ENTITY_GENERIC_EAT, (0.5 + 0.5 * SkillSounds.СЛУЧАЙ.nextDouble()) * this.н.громкостьЗначка(), (double)SkillSounds.разброс() * 0.2 + 1.0);
            this.добычаС = now + 250L;
            long t = 0L;
            int i = 0;
            while (i < 5) {
                this.сердце(now + t);
                ++i;
                t += (long)SkillSounds.случ(40.0, 90.0);
            }
            this.следСердце = now + (long)SkillSounds.случ(700.0, 1300.0);
        }
        if (this.корм && над && this.кормБыл && now >= this.следСердце) {
            this.сердце(now);
            this.следСердце = now + (long)SkillSounds.случ(700.0, 1300.0);
        }
        if (this.дружба && над && this.биениеНачало != Long.MIN_VALUE) {
            int стук = (int)((now - this.биениеНачало) / 860L);
            if (стук >= this.ударовСердца) {
                this.ударовСердца = стук + 1;
                SkillSounds.звук(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 0.7 * this.н.громкостьЗначка(), 1.35);
            }
            if (now - this.мурНачало >= 2800L) {
                this.мурНачало = now;
                this.мур();
            }
        }
        if (this.бой && клип != null && this.пов != null) {
            if (this.клипНачало != Long.MIN_VALUE || this.клипНазад || this.клипТочки != null) {
                this.клипНачало = Long.MIN_VALUE;
                this.клипНазад = false;
                this.клипДоиграть = false;
                this.клипТочки = null;
                this.клипУход = false;
                this.клипСмесь = false;
                this.сам = false;
            }
            if (над) {
                this.клипЖдёт = true;
            }
        } else if (this.бой && клип != null && this.клипЖдёт) {
            this.клипЖдёт = false;
            if (над) {
                this.клипНавёл(now, клип);
            }
        }
        if (this.бой && клип != null && (над || this.сам) && this.клипНачало != Long.MIN_VALUE && !this.ударБыл && this.кадрКлипа(now, клип) >= клип.удар) {
            this.ударБыл = true;
            this.ударПоЗамку(now);
        }
    }

    private void ударПоЗамку(long now) {
        switch (this.замок.ordinal()) {
            case 1: {
                this.слеш = false;
                this.дёрг = now;
                SkillSounds.звук((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.35, 0.7);
                break;
            }
            case 2: {
                this.сломан = now;
                this.ударМеча(now);
                SkillSounds.звук(SoundEvents.ENTITY_ITEM_BREAK, 0.3, 1.0);
                SkillSounds.звук(SoundEvents.BLOCK_SMITHING_TABLE_USE, 0.4, 1.0);
                this.отложено.add(new Отложенный(now + 30L, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.22, 1.1));
                break;
            }
            default: {
                this.ударМеча(now);
                this.тряскаДо = now + 120L;
            }
        }
    }

    void клипСам(long now) {
        this.сам = true;
        this.клипНазад = false;
        this.клипДоиграть = false;
        this.клипУход = false;
        this.клипСмесь = false;
        this.ударБыл = false;
        this.слеш = true;
        this.клипНачало = now;
    }

    private void навёл(boolean над, long now, SkillClip клип) {
        if (над) {
            this.конецВсплеска = 0L;
            this.естьАлмаз = false;
            if (this.удар || this.бой) {
                this.ударНачало = now;
                if (!this.сам) {
                    this.ударБыл = false;
                }
                if (this.бой && клип != null && !this.сам) {
                    this.клипНавёл(now, клип);
                }
            } else if (this.строительство) {
                this.buildHover = now;
                this.buildPlaced = false;
            } else if (this.корм) {
                this.кормНачало = now + 120L;
                this.кормБыл = false;
                this.естьКурица = false;
            } else if (this.дружба) {
                this.биениеНачало = now;
                this.ударовСердца = 0;
                this.мурНачало = now;
                this.моргНачало = now + 450L;
                this.мур();
            } else if (this.мордочка) {
                this.внизДо = 0L;
                this.следВниз = now + 1000L;
                this.следМорг = now + (long)SkillSounds.случ(900.0, 2200.0);
                if (this.голосБыл == Long.MIN_VALUE || now - this.голосБыл < 0L || now - this.голосБыл >= 2000L) {
                    this.голосБыл = now;
                    SkillSounds.звук(SoundEvents.ENTITY_CAT_PURREOW, 3.0 * this.н.громкостьЗначка(), (double)SkillSounds.разброс() * 0.2 + 1.0);
                }
            } else {
                this.всплеск(now);
                SkillSounds.звук(SoundEvents.ITEM_HOE_TILL, 0.8 * this.н.громкостьЗначка(), 1.0);
            }
        } else {
            this.отпустить(now);
            this.ударНачало = Long.MIN_VALUE;
            this.кормНачало = Long.MIN_VALUE;
            this.биениеНачало = Long.MIN_VALUE;
            this.buildHover = НЕТ;
            if (this.бой && клип != null && (!this.сам || this.ударБыл)) {
                this.клипУшла(now, клип);
            }
        }
    }

    private static void тикНаведения() {
        SkillSounds.звук((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.15, 1.6 * ((double)SkillSounds.разброс() * 0.05 + 1.0));
    }

    private void мур() {
        SkillSounds.звук(SkillSounds.МУРЧАНИЕ, 0.8 * this.н.громкостьЗначка(), (double)SkillSounds.разброс() * 0.1 + 1.0);
    }

    private static List<String> сВесом(List<SkillBranches.Доля> список, int n) {
        ArrayList<SkillBranches.Доля> остаток = new ArrayList<SkillBranches.Доля>(список);
        ArrayList<String> out = new ArrayList<String>();
        while (out.size() < n && !остаток.isEmpty()) {
            double всего = 0.0;
            for (SkillBranches.Доля д : остаток) {
                всего += д.вес();
            }
            double r = SkillSounds.СЛУЧАЙ.nextDouble() * всего;
            int i = 0;
            while (true) {
                r -= ((SkillBranches.Доля)остаток.get(i)).вес();
                if (!(r > 0.0) || i >= остаток.size() - 1) break;
                ++i;
            }
            out.add(((SkillBranches.Доля)остаток.remove(i)).что());
        }
        return out;
    }

    private List<String> наборСкота(List<SkillBranches.Доля> список, int n) {
        ArrayList<SkillBranches.Доля> не = new ArrayList<SkillBranches.Доля>();
        ArrayList<SkillBranches.Доля> кур = new ArrayList<SkillBranches.Доля>();
        for (SkillBranches.Доля д : список) {
            (КУРИНОЕ.contains(д.что()) ? кур : не).add(д);
        }
        List<String> набор = SkillHover.сВесом(не, n);
        if (!кур.isEmpty() && SkillSounds.СЛУЧАЙ.nextDouble() < 0.25) {
            String к = SkillHover.сВесом(кур, 1).get(0);
            if (набор.size() >= n) {
                набор.set(SkillSounds.СЛУЧАЙ.nextInt(набор.size()), к);
            } else {
                набор.add(SkillSounds.СЛУЧАЙ.nextInt(набор.size() + 1), к);
            }
        }
        return набор;
    }

    void всплеск(long now) {
        double[] dArray;
        List<String> набор;
        int n = 5 + SkillSounds.СЛУЧАЙ.nextInt(3);
        List<SkillBranches.Доля> список = this.ступень().лут();
        List<String> list = набор = this.корм ? this.наборСкота(список, n) : SkillHover.сВесом(список, n);
        if (this.урожай && !набор.isEmpty() && список.stream().anyMatch(д -> д.что().equals("potato")) && SkillSounds.СЛУЧАЙ.nextDouble() < 0.08) {
            набор.set(0, "poisonous_potato");
        }
        for (int i = 0; i < набор.size(); ++i) {
            if (!набор.get(i).equals("шерсть")) continue;
            набор.set(i, SkillHover.сВесом(ШЕРСТЬ, 1).get(0));
        }
        this.естьАлмаз = набор.contains("diamond");
        this.естьКурица = набор.stream().anyMatch(КУРИНОЕ::contains);
        ArrayList<Double> углы = new ArrayList<Double>();
        for (int i = 0; i < набор.size(); ++i) {
            углы.add(Math.toRadians(-105.0 + 210.0 * ((double)i + 0.5) / (double)набор.size() + (double)SkillSounds.случ(-14.0, 14.0)));
        }
        Collections.shuffle(углы);
        double к = this.н.времяПолёта() / 490.0;
        if (this.удар) {
            double[] dArray2 = new double[2];
            dArray2[0] = 15.0;
            dArray = dArray2;
            dArray2[1] = 60.0;
        } else {
            double[] dArray3 = new double[2];
            dArray3[0] = 45.0;
            dArray = dArray3;
            dArray3[1] = 160.0;
        }
        double[] щель = dArray;
        double t = (double)now + (double)SkillSounds.случ(0.0, this.удар ? 15.0 : 50.0) * к;
        for (int i = 0; i < набор.size(); ++i) {
            this.частицы.add(new Частица(набор.get(i), (long)t, this.н.времяПолёта() * (double)SkillSounds.случ(0.85, 1.15), (Double)углы.get(i)));
            t += (double)SkillSounds.случ(щель[0], щель[1]) * к;
        }
        long конец = 0L;
        for (Частица ч : this.частицы) {
            if (ч.уход != null) continue;
            конец = Math.max(конец, ч.t0 + (long)ч.полёт);
        }
        this.конецВсплеска = конец;
    }

    private void отпустить(long now) {
        double к = this.н.времяПолёта() / 490.0;
        ArrayList<Частица> мои = new ArrayList<Частица>();
        for (Частица ч : this.частицы) {
            if (ч.уход != null) continue;
            мои.add(ч);
        }
        Collections.shuffle(мои);
        double t = now;
        for (Частица ч : мои) {
            if (ч.t0 > now) {
                ч.мёртвая = true;
                continue;
            }
            ч.уход = new Уход(this.н.падают(), (long)t, к, this.н.времяПолёта() * (double)SkillSounds.случ(0.85, 1.15));
            t += (double)SkillSounds.случ(20.0, 110.0) * к;
        }
    }

    double[] гдеЧастица(Частица ч, long now) {
        if (ч.уход == null || now < ч.уход.t0) {
            double[] п = SkillHover.полёт(ч, now);
            return new double[]{п[0], п[1], 1.0, 0.0};
        }
        Уход у = ч.уход;
        if (у.из == null) {
            у.из = SkillHover.полёт(ч, у.t0);
        }
        double fx = у.из[0];
        double fy = у.из[1];
        if (у.падают) {
            double d = (double)(now - у.t0) / 1000.0 / у.к;
            return new double[]{fx + у.vx * d, fy + у.vy * d + 450.0 * d * d / 2.0, 1.0 - d / 0.6, 0.0};
        }
        double q = Math.max(0.0, Math.min(1.0, (double)(now - у.t0) / у.dur));
        double e = q * q;
        return new double[]{fx - fx * e, fy - fy * e, q > 0.6 ? 1.0 - (q - 0.6) / 0.4 : 1.0, q >= 1.0 ? 1.0 : 0.0};
    }

    private static double[] полёт(Частица ч, long вр) {
        double p = Math.max(0.0, Math.min(1.0, (double)(вр - ч.t0) / ч.полёт));
        double e = 1.0 - Math.pow(1.0 - p, 3.0);
        double bx = Math.sin((double)вр / 1000.0 * ч.ω + ч.фаза) * ч.амп * e;
        double by = Math.cos((double)вр / 1000.0 * ч.ω * 0.8 + ч.фаза2) * ч.амп * 0.7 * e;
        return new double[]{Math.sin(ч.a) * ч.даль * e + bx, -Math.cos(ч.a) * ч.даль * e + by};
    }

    List<Видна> частицыКадр(long now) {
        ArrayList<Видна> out = new ArrayList<Видна>();
        for (int k = this.частицы.size() - 1; k >= 0; --k) {
            Частица ч = this.частицы.get(k);
            if (ч.мёртвая) {
                this.частицы.remove(k);
                continue;
            }
            if (now < ч.t0) continue;
            double[] п = this.гдеЧастица(ч, now);
            if (ч.уход != null && now >= ч.уход.t0 && !ч.уход.звук && (ч.уход.падают || п[3] == 1.0)) {
                ч.уход.звук = true;
                this.звукУхода();
            }
            if (п[2] <= 0.0 || п[3] == 1.0) {
                this.частицы.remove(k);
                continue;
            }
            if (!ч.чпок) {
                ч.чпок = true;
                this.звукПоявления(ч);
            }
            out.add(new Видна(ч, п[0], п[1], Math.min(1.0, п[2])));
        }
        return out;
    }

    List<double[]> сердцаКадр(long now) {
        ArrayList<double[]> out = new ArrayList<double[]>();
        for (int k = this.сердца.size() - 1; k >= 0; --k) {
            Сердце с = this.сердца.get(k);
            double t = now - с.t0();
            if (t > с.жизнь()) {
                this.сердца.remove(k);
                continue;
            }
            if (t < 0.0) continue;
            double p = t / с.жизнь();
            double e = 1.0 - (1.0 - p) * (1.0 - p);
            out.add(new double[]{с.x() + Math.sin(t / 180.0 + с.кач()) * 0.8, с.y() - с.подъём() * e, p > 0.7 ? (1.0 - p) / 0.3 : 1.0});
        }
        return out;
    }

    List<double[]> звёздыКадр(long now) {
        ArrayList<double[]> out = new ArrayList<double[]>();
        for (int k = this.звёзды.size() - 1; k >= 0; --k) {
            Звезда з = this.звёзды.get(k);
            double t = now - з.t0();
            if (t >= з.жизнь()) {
                this.звёзды.remove(k);
                continue;
            }
            if (t < 0.0) continue;
            double сек = t / 1000.0;
            double тор = (1.0 - Math.exp(-4.0 * сек)) / 4.0;
            out.add(new double[]{12.0 + з.vx() * тор, -12.0 + з.vy() * тор + 40.0 * сек * сек, з.серый() * (1.0 - t / з.жизнь())});
        }
        return out;
    }

    void звукПоявления(Частица ч) {
        if (this.добыча && САМОЦВЕТЫ.contains(ч.имя)) {
            SkillSounds.звук(SkillSounds.АМЕТИСТ, 0.5 * this.н.громкостьЛута(), SkillSounds.случ(0.9, 1.3));
        } else {
            SkillSounds.звук(SoundEvents.ENTITY_ITEM_PICKUP, 0.2 * this.н.громкостьЛута(), ((double)SkillSounds.разброс() * 0.7 + 1.0) * 2.0);
        }
        if (this.корм && КУРИНОЕ.contains(ч.имя)) {
            SkillSounds.звук(SoundEvents.ENTITY_CHICKEN_AMBIENT, 1.6 * this.н.громкостьЗначка(), (double)SkillSounds.разброс() * 0.2 + 1.0);
        }
    }

    void звукУхода() {
        SkillSounds.звук(SoundEvents.ENTITY_ITEM_PICKUP, 0.2 * this.н.громкостьЛута(), ((double)SkillSounds.разброс() * 0.4 + 1.0) * 1.1);
    }

    private void сердце(long t0) {
        this.сердца.add(new Сердце(t0, SkillSounds.случ(-13.0, 13.0), SkillSounds.случ(-16.0, -8.0), SkillSounds.случ(12.0, 20.0), SkillSounds.случ(700.0, 950.0), SkillSounds.случ(0.0, 6.283)));
    }

    private void ударМеча(long now) {
        SkillBranches.Ступень с = this.ступень();
        SkillSounds.звук(switch (с.звукМеча() == null ? "weak" : с.звукМеча()) {
            case "strong" -> SoundEvents.ENTITY_PLAYER_ATTACK_STRONG;
            case "sweep" -> SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP;
            default -> SoundEvents.ENTITY_PLAYER_ATTACK_WEAK;
        }, this.н.громкостьЗначка(), 1.0);
        if (с.крит()) {
            SkillSounds.звук(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, this.н.громкостьЗначка(), 1.0);
            for (int i = 0; i < 14; ++i) {
                double a = SkillSounds.случ(0.0, 6.283);
                double v = SkillSounds.случ(30.0, 80.0);
                this.звёзды.add(new Звезда(now + (long)SkillSounds.случ(0.0, 40.0), Math.cos(a) * v, Math.sin(a) * v - 15.0, SkillSounds.случ(300.0, 500.0), SkillSounds.случ(0.7, 1.0)));
            }
        }
    }

    double протяжка(boolean над, long now) {
        if (строительство && над && buildHover != НЕТ && !SkillsScreen.заперта("build")) {
            long t = now - buildHover;
            if (t < 180L) return -SkillHover.плавно(Math.max(0.0, t / 180.0));
            if (t < 380L) return SkillHover.сПерелётом((t - 180L) / 200.0) - 1.0;
            return 0.0;
        }
        if (!this.корм || !над || this.кормНачало == Long.MIN_VALUE) {
            return 0.0;
        }
        long t = now - this.кормНачало;
        if (t < 0L) {
            return 0.0;
        }
        if (t < 130L) {
            return SkillHover.плавно((double)t / 130.0);
        }
        if (t < 390L) {
            return 1.0 - SkillHover.сПерелётом((double)(t - 130L) / 260.0);
        }
        return 0.0;
    }

    double биение(boolean над, long now) {
        if (!this.дружба) {
            return 0.0;
        }
        if (над && this.биениеНачало != Long.MIN_VALUE) {
            return SkillHover.толчок((now - this.биениеНачало) % 860L);
        }
        if (this.ступень().блеск()) {
            return 0.35 * SkillHover.толчок(now % 1100L);
        }
        return 0.0;
    }

    private static double толчок(long t) {
        return t >= 0L && t < 110L ? Math.sin(Math.PI * (double)t / 110.0) : 0.0;
    }

    private double моментУдара() {
        return 210.0 / this.н.скоростьУдара();
    }

    double уголУдара(long now) {
        if (!this.удар || this.ударНачало == Long.MIN_VALUE) {
            return 0.0;
        }
        double ск = this.н.скоростьУдара();
        double A = Math.toRadians(this.н.замах());
        double t = now - this.ударНачало;
        double T1 = 140.0 / ск;
        double T2 = 70.0 / ск;
        if (t < T1) {
            return -A * (1.0 - Math.pow(1.0 - t / T1, 2.0));
        }
        if (t < T1 + T2) {
            double q = (t - T1) / T2;
            return -A + A * 1.35 * q * q;
        }
        double τ = (t - T1 - T2) / 1000.0 * ск;
        return A * 0.35 * Math.exp(-9.0 * τ) * Math.cos(30.0 * τ);
    }

    private static double промежуток(double среднее) {
        double пол = Math.max(1.0, Math.floor(среднее * 20.0 * 0.25 + 0.5));
        double тиков = Math.floor(Math.min(-Math.log(1.0 - SkillSounds.СЛУЧАЙ.nextDouble()) * среднее * 20.0, среднее * 20.0 * 5.0) + 0.5);
        return Math.max(пол, тиков) / 20.0;
    }

    private static double кЦели(double от, double к, double шаг) {
        return Math.abs(к - от) <= шаг ? к : от + Math.signum(к - от) * шаг;
    }

    double живаяМордочка(boolean над, double мx, double мy, double cx, double cy, double f, long now) {
        double dt = Math.min(0.1, (double)Math.max(0L, this.мордаБыло == Long.MIN_VALUE ? 0L : now - this.мордаБыло) / 1000.0);
        this.мордаБыло = now;
        double[][] цели = new double[2][2];
        if (над) {
            if (мx != this.мышьX || мy != this.мышьY) {
                this.мышьX = мx;
                this.мышьY = мy;
                this.внизДо = 0L;
                this.следВниз = now + 1000L;
            }
            if (now >= this.внизДо && now >= this.следВниз) {
                this.внизДо = now + (long)SkillSounds.случ(1000.0, 1400.0);
                this.следВниз = this.внизДо + (long)SkillSounds.случ(2500.0, 4500.0);
            }
            if (now >= this.внизДо) {
                double рост = 1.0 + 0.3 * f;
                double клетка = 2.5 * рост;
                double u = 4.0 + (мx + 0.5 - cx) / клетка;
                double v = 4.0 + (мy + 0.5 - (cy - 1.5 * f - 1.5 * рост)) / клетка;
                for (int e = 0; e < 2; ++e) {
                    цели[e][0] = (u - МОРДА_ГЛАЗА[e][0]) / 2.4;
                    цели[e][1] = (v - МОРДА_ГЛАЗА[e][1]) / 2.4;
                }
            } else {
                цели[1][1] = 0.75;
                цели[0][1] = 0.75;
            }
            if (this.моргС == Long.MIN_VALUE && now >= this.следМорг) {
                this.моргС = now;
                this.следМорг = now + 233L + (long)(SkillHover.промежуток(3.0) * 1000.0);
            }
        }
        for (int e = 0; e < 2; ++e) {
            this.мзр[e][0] = SkillHover.кЦели(this.мзр[e][0], Math.max(МОРДА_ХОД[e][0], Math.min(МОРДА_ХОД[e][1], цели[e][0])), 9.0 * dt);
            this.мзр[e][1] = SkillHover.кЦели(this.мзр[e][1], Math.max(-0.85, Math.min(0.75, цели[e][1])), 9.0 * dt);
        }
        double веко = 0.0;
        if (this.моргС != Long.MIN_VALUE) {
            double t = (double)(now - this.моргС) / 233.0;
            if (t >= 1.0 || t < 0.0) {
                this.моргС = Long.MIN_VALUE;
            } else {
                веко = t < 0.4 ? t / 0.4 : (1.0 - t) / 0.6;
            }
        }
        return веко;
    }

    int кадрКлипа(long now, SkillClip клип) {
        return (int)Math.floor((double)((now - this.клипНачало) * (long)клип.fps) / 1000.0 + 0.5);
    }

    private double кадрНазад(long now, SkillClip клип) {
        return this.клипНазадОт - ((double)now - this.клипНазадT0) * (double)клип.fps / 1000.0 * 1.5;
    }

    private void клипНавёл(long now, SkillClip клип) {
        if (this.пов != null) {
            this.клипЖдёт = true;
            return;
        }
        if (this.клипНачало != Long.MIN_VALUE) {
            this.клипДоиграть = false;
            return;
        }
        double f = this.клипНазад ? Math.max(0.0, this.кадрНазад(now, клип)) : 0.0;
        this.клипСмесь = false;
        if (!this.клипНазад) {
            if (this.клипТочки != null) {
                this.клипСмесь = true;
                this.клипСмесьНаведение = false;
                this.клипСмесьОт = SkillClip.разобрать(this.клипТочки);
                this.клипСмесьT0 = now;
            } else if (this.нав > 0.5) {
                this.клипСмесь = true;
                this.клипСмесьНаведение = true;
                this.клипСмесьT0 = now;
            }
        }
        this.клипНазад = false;
        this.клипДоиграть = false;
        this.ударБыл = false;
        this.слеш = true;
        this.клипУход = false;
        this.клипНачало = now - (long)(f * 1000.0 / (double)клип.fps);
    }

    private void клипУшла(long now, SkillClip клип) {
        this.клипЖдёт = false;
        if (this.клипНачало == Long.MIN_VALUE) {
            return;
        }
        int f = Math.max(0, Math.min(клип.кадров - 1, this.кадрКлипа(now, клип)));
        if (!this.ударБыл && f < клип.удар) {
            this.клипНазад = true;
            this.клипНазадT0 = now;
            this.клипНазадОт = f;
            this.клипНачало = Long.MIN_VALUE;
        } else {
            if (!this.ударБыл) {
                this.ударБыл = true;
                this.ударПоЗамку(now);
            }
            this.клипДоиграть = true;
        }
    }

    int клипКадр(boolean над, long now, SkillClip клип) {
        if (this.клипНазад) {
            double f = this.кадрНазад(now, клип);
            if (f <= 0.0) {
                this.клипНазад = false;
                this.клипТочки = null;
                return -1;
            }
            return (int)Math.max(0.0, Math.min((double)(клип.кадров - 1), Math.floor(f + 0.5)));
        }
        if (this.клипНачало == Long.MIN_VALUE) {
            return -1;
        }
        int i = this.кадрКлипа(now, клип);
        if (!над && i >= клип.замер) {
            this.клипНачало = Long.MIN_VALUE;
            this.клипДоиграть = false;
            this.сам = false;
            return -1;
        }
        return Math.max(0, Math.min(клип.кадров - 1, i));
    }

    private static double[] точкиКадра(SkillClip клип, int k, double mx, double my) {
        float[] к = клип.меч[k];
        return new double[]{mx + (double)к[0], my + (double)к[1], mx + (double)к[2], my + (double)к[3], mx + (double)к[4], my + (double)к[5]};
    }

    МечКадр мечКадр(boolean над, long now, SkillClip клип, double mx, double my, double[] покой) {
        double[] т;
        double q = 0.0;
        int i = this.клипКадр(над, now, клип);
        if (i >= 0) {
            т = SkillHover.точкиКадра(клип, i, mx, my);
            if (this.клипСмесь) {
                double q0 = Math.max(0.0, Math.min(1.0, (double)(now - this.клипСмесьT0) / 120.0));
                if (q0 >= 1.0) {
                    this.клипСмесь = false;
                } else {
                    SkillClip.Разбор от = this.клипСмесьНаведение ? SkillClip.разобрать(SkillHover.точкиКадра(клип, клип.кадров - 1, mx, my)) : this.клипСмесьОт;
                    т = SkillClip.собрать(SkillClip.смешать(от, SkillClip.разобрать(т), SkillHover.плавно(q0)));
                }
            }
            this.клипПрозр = клип.меч[i][6];
            this.клипТочки = т;
            this.клипУход = false;
        } else if (this.клипТочки != null) {
            if (!this.клипУход) {
                this.клипУход = true;
                this.клипУходT0 = now;
                this.клипУходОт = SkillClip.разобрать(this.клипТочки);
                this.клипУходПрозр = this.клипПрозр;
            }
            if ((q = Math.max(0.0, Math.min(1.0, (double)(now - this.клипУходT0) / 150.0))) >= 1.0) {
                this.клипТочки = null;
                this.клипУход = false;
                return null;
            }
            double e = 1.0 - Math.pow(1.0 - q, 3.0);
            т = SkillClip.собрать(SkillClip.смешать(this.клипУходОт, SkillClip.разобрать(покой), e));
            this.клипПрозр = this.клипУходПрозр + (1.0 - this.клипУходПрозр) * e;
        } else {
            return null;
        }
        double tн = i >= 0 ? Math.max(0.0, Math.min(1.0, (double)i * 1000.0 / (double)клип.fps / 160.0)) : 1.0 - q;
        return new МечКадр(т, this.клипПрозр, tн);
    }

    void начатьПовышение(long now) {
        int старая = SkillTiers.показано(this.ветка.id());
        this.пов = new Повышение(старая, старая + 1, now);
        SkillSounds.звук(SkillSounds.РАЙЗЕР, 0.3, 1.0);
        int[] стадии = new int[]{1, 3, 5, 7, 9};
        for (int k = 0; k < стадии.length; ++k) {
            long когда = now + Math.round((double)(690L * (long)стадии[k]) / 10.0);
            this.отложено.add(this.урожай ? new Отложенный(когда, SoundEvents.ITEM_HOE_TILL, (0.9 + 0.3 * (double)k) * 0.15, 0.8 + 0.1 * (double)k) : new Отложенный(когда, SkillSounds.СТУК, (0.6 + 0.15 * (double)k) * 0.15, 0.5 + 0.08 * (double)k));
        }
    }

    void разбить(long now, SkillArt.Картинка старый) {
        this.пов.разбит = true;
        if (старый != null) {
            int w = старый.w();
            double мз = 32.0 / (double)w;
            double доля = this.мордочка ? 0.22 : 0.45 * Math.pow(16.0 / (double)w, 2.0);
            SkillBranches.Ступень с = this.ветка.ступени().get(this.пов.старая - 1);
            for (int y = 0; y < старый.h(); ++y) {
                for (int x = 0; x < w; ++x) {
                    int c = старый.p()[y * w + x];
                    if (c >>> 24 == 0 || SkillSounds.СЛУЧАЙ.nextDouble() > доля) continue;
                    double ox = ((double)x + 0.5 - (double)w / 2.0) * мз + (double)с.dx();
                    double oy = ((double)y + 0.5 - (double)w / 2.0) * мз + (double)с.dy();
                    double d = Math.hypot(ox, oy);
                    double сила = SkillSounds.случ(50.0, 150.0);
                    d = d == 0.0 ? 1.0 : d;
                    this.осколки.add(new Осколок(now, ox, oy, ox / d * сила + (double)SkillSounds.случ(-30.0, 30.0), oy / d * сила - (double)SkillSounds.случ(40.0, 110.0), SkillSounds.случ(450.0, 800.0), 0xFF000000 | c & 0xFFFFFF));
                }
            }
        }
        SkillSounds.звук(SoundEvents.ENTITY_ITEM_BREAK, 0.8 * this.н.громкостьЗначка(), SkillSounds.случ(0.8, 1.2));
        SkillSounds.звук(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.6 * this.н.громкостьЗначка(), 1.0);
    }

    boolean доиграло(long now) {
        return this.пов != null && now - this.пов.t0 > 1410L;
    }

    void снятьПовышение() {
        this.пов = null;
        this.отложено.clear();
    }

    List<double[]> осколкиКадр(long now) {
        ArrayList<double[]> out = new ArrayList<double[]>();
        for (int k = this.осколки.size() - 1; k >= 0; --k) {
            Осколок о = this.осколки.get(k);
            double d = (double)(now - о.t0()) / 1000.0;
            if (d * 1000.0 > о.жизнь()) {
                this.осколки.remove(k);
                continue;
            }
            if (d < 0.0) continue;
            out.add(new double[]{о.x() + о.vx() * d, о.y() + о.vy() * d + 600.0 * d * d / 2.0, 1.0 - d * 1000.0 / о.жизнь(), о.цвет()});
        }
        return out;
    }

    @Environment(value=EnvType.CLIENT)
    record Настр(boolean падают, double времяПолёта, double силаВигла, double скоростьВигла, double замах, double скоростьУдара, double протяжка, double громкостьЛута, double громкостьЗначка) {
    }

    @Environment(value=EnvType.CLIENT)
    static enum Замок {
        НЕТ,
        ЗАПЕРТ,
        ЛОМАЕТСЯ;

    }

    @Environment(value=EnvType.CLIENT)
    static final class Повышение {
        final int старая;
        final int в;
        final long t0;
        boolean разбит;

        Повышение(int старая, int в, long t0) {
            this.старая = старая;
            this.в = в;
            this.t0 = t0;
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record Отложенный(long когда, SoundEvent з, double громкость, double высота) {
    }

    @Environment(value=EnvType.CLIENT)
    static final class Частица {
        final String имя;
        final boolean куб;
        final long t0;
        final double полёт;
        final double a;
        final double даль;
        final double фаза;
        final double фаза2;
        final double ω;
        final double амп;
        Уход уход;
        boolean чпок;
        boolean мёртвая;

        Частица(String имя, long t0, double полёт, double a) {
            this.имя = имя;
            this.куб = имя.endsWith("_wool");
            this.t0 = t0;
            this.полёт = полёт;
            this.a = a;
            this.даль = SkillSounds.случ(24.0, 38.0);
            this.фаза = SkillSounds.случ(0.0, 6.283);
            this.фаза2 = SkillSounds.случ(0.0, 6.283);
            this.ω = SkillSounds.случ(1.8, 3.4);
            this.амп = SkillSounds.случ(1.0, 2.2);
        }
    }

    @Environment(value=EnvType.CLIENT)
    static final class Уход {
        final boolean падают;
        final long t0;
        final double к;
        final double vx;
        final double vy;
        final double dur;
        double[] из;
        boolean звук;

        Уход(boolean падают, long t0, double к, double dur) {
            this.падают = падают;
            this.t0 = t0;
            this.к = к;
            this.vx = SkillSounds.случ(-25.0, 25.0);
            this.vy = SkillSounds.случ(-70.0, -30.0);
            this.dur = dur;
        }
    }

    @Environment(value=EnvType.CLIENT)
    record Видна(Частица ч, double x, double y, double a) {
    }

    @Environment(value=EnvType.CLIENT)
    record Сердце(long t0, double x, double y, double подъём, double жизнь, double кач) {
    }

    @Environment(value=EnvType.CLIENT)
    record Звезда(long t0, double vx, double vy, double жизнь, double серый) {
    }

    @Environment(value=EnvType.CLIENT)
    record МечКадр(double[] т, double прозр, double tн) {
    }

    @Environment(value=EnvType.CLIENT)
    record Осколок(long t0, double x, double y, double vx, double vy, double жизнь, int цвет) {
    }
}

