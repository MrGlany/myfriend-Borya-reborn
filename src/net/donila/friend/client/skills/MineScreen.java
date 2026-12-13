/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.mind.Settings;
import net.donila.friend.client.skills.FightScreen;
import net.donila.friend.client.skills.SkillSounds;
import net.donila.friend.client.skills.SkillsScreen;
import net.donila.friend.skills.MineProgress;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.GuiAtlasManager;
import net.minecraft.client.texture.Scaling;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(value=EnvType.CLIENT)
public class MineScreen
extends Screen {
    static final int ОШ = 376;
    static final int ОВ = 250;
    static final int F = 12;
    static final int ШП = 40;
    static final int КОЛ = 70;
    static final int ШАГ = 46;
    static final int IW = 352;
    static final int IH = 226;
    static final int ЗАПАС = 128;
    static final int ВЕРХ = 52;
    static final int ДХ = 13;
    static final int НИЗ = 238;
    static final int ТАБЛ_Ш = 144;
    static final int ТАБЛ_В = 26;
    static final int УГОЛОК = 30;
    static final int СЖАТО = 14;
    static final int ЦЕПЬ_ПОДНЯТА = 16;
    static final int СКОБА = 7;
    static final int ВЫСТУП_ВЕРХ = 6;
    static final int ПОЛКА = 25;
    static final int РЕЛЬСЫ_СВЕРХУ = 4;
    static final int РЕЛЬСЫ_ПОЛЕ = 4;
    static final int РЕЛЬСЫ_ОТ_КРАЯ = 74;
    static final double РЕЛЬСЫ_ТЕНЬ_ДХ = 1.0;
    static final float CX = 188.0f;
    static final float CY = 125.0f;
    private static final Map<String, Identifier> КАРТИНКИ = new HashMap<String, Identifier>();
    static final Identifier РАМКА = MineScreen.т("frame");
    static final Identifier РАМКА_ШИРЕ = MineScreen.т("frame_wide");
    static final Identifier ТАБЛ = MineScreen.т("plaque");
    static final Identifier ТАБЛ_БУКВЫ = MineScreen.т("plaque_letters");
    static final Identifier ТАБЛ_БУКВЫ_EN = MineScreen.т("plaque_letters_en");
    static final Identifier ТАБЛ_ТЕНЬ = MineScreen.т("plaque_shadow");
    static final Identifier ШАПКА = MineScreen.т("header");
    static final Identifier СТУПЕНИ = MineScreen.т("steps");
    static final Identifier ТЕНЬ_ОКНА = MineScreen.т("window_shadow");
    static final Identifier СКОБА_СТОЙКА = MineScreen.т("bracket_post");
    static final Identifier СКОБА_БАЛКА = MineScreen.т("bracket_beam");
    static final Identifier РЕЛЬСЫ_Л = MineScreen.т("rails_left");
    static final Identifier РЕЛЬСЫ_П = MineScreen.т("rails_right");
    static final Identifier ТЕНЬ_РЕЛЬСОВ_Л = MineScreen.т("rails_shadow_left");
    static final Identifier ТЕНЬ_РЕЛЬСОВ_П = MineScreen.т("rails_shadow_right");
    static final Identifier ВЫСТУП_НИЗ = MineScreen.т("ledge_low");
    static final Identifier ВЫСТУП_ДОСКА = MineScreen.т("ledge_top");
    static final Identifier ФОНАРЬ = MineScreen.т("lantern");
    static final Identifier РУЧКА = MineScreen.т("lantern_handle");
    static final Identifier КОРПУС = MineScreen.т("lantern_body");
    static final Identifier КРЮК_Л = MineScreen.т("hook_left");
    static final Identifier КРЮК_П = MineScreen.т("hook_right");
    static final Identifier ЗВЕНО = MineScreen.т("chain_link");
    static final Identifier РЕБРО = MineScreen.т("chain_edge");
    static final Identifier СВЕТ = MineScreen.т("lantern_light");
    static final Identifier ЯДРО = MineScreen.т("lantern_core");
    static final Identifier ЦЕПЬ = MineScreen.бой("chain");
    static final Identifier ТРОЛЛЬ = MineScreen.бой("troll");
    static final Identifier ЗАТЕМНЕНИЕ = MineScreen.бой("backdrop");
    static final Identifier ЗАМОК_НОЛЬ = MineScreen.бой("lock_wall_0");
    private static final Identifier[] УГОЛКИ = new Identifier[]{MineScreen.т("corner_tl"), MineScreen.т("corner_tr"), MineScreen.т("corner_bl"), MineScreen.т("corner_br")};
    private static final Identifier ЗАМОК = Identifier.ofVanilla((String)"container/cartography_table/locked");
    private static final Identifier ТЕНЬ_КРУЖКА = McFriend.id("skills/branch_shadow");
    private static final Identifier ОПЫТ_ФОН = Identifier.ofVanilla((String)"hud/experience_bar_background");
    private static final Identifier ОПЫТ = Identifier.ofVanilla((String)"hud/experience_bar_progress");
    private static final int ТЕНЬ_Ш = 832;
    private static final int ТЕНЬ_В = 580;
    static final List<Узел> УЗЛЫ = List.of(MineScreen.кирка("к1", 1, "wooden_pickaxe", List.of(), "mcfriend.skill_text.wooden_pickaxe", "mcfriend.skill_text.the_witch_s_old_pickaxe_sat_unused_with_borya_he_watched_you_dig_and_dec", "mcfriend.skill_text.borya_will_learn_to_use_a_wooden_pickaxe"), MineScreen.кирка("к2", 2, "stone_pickaxe", List.of(new Веер("golden_pickaxe", -32.0f)), "mcfriend.skill_text.stone_and_golden_pickaxe", "mcfriend.skill_text.the_stone_pickaxe_is_sturdier_than_the_old_one_and_can_mine_iron_gold_mi", "mcfriend.skill_text.borya_will_learn_to_use_stone_and_golden_pickaxes"), MineScreen.кирка("к3", 3, "iron_pickaxe", List.of(), "mcfriend.skill_text.iron_pickaxe", "mcfriend.skill_text.a_true_miner_s_pickaxe_with_it_borya_can_handle_gold_and_diamonds_just_t", "mcfriend.skill_text.borya_will_learn_to_use_an_iron_pickaxe"), MineScreen.кирка("к4", 4, "diamond_pickaxe", List.of(), "mcfriend.skill_text.diamond_pickaxe", "mcfriend.skill_text.a_pickaxe_made_of_diamonds_to_mine_diamonds_borya_never_quite_figured_ou", "mcfriend.skill_text.borya_will_learn_to_use_a_diamond_pickaxe"), MineScreen.кирка("к5", 5, "netherite_pickaxe", List.of(), "mcfriend.skill_text.netherite_pickaxe", "mcfriend.skill_text.the_toughest_pickaxe_in_the_world_lava_can_t_even_touch_it_borya_could_n", "mcfriend.skill_text.borya_will_learn_to_use_a_netherite_pickaxe"), MineScreen.вещь("сам", 2, 3, "lantern", "к3", "mcfriend.skill_text.goes_mining_on_his_own", "mcfriend.skill_text.borya_is_no_longer_afraid_of_the_dark_now_he_goes_mining_on_his_own_when", "mcfriend.skill_text.borya_will_learn_to_go_mining_without_you_on_his_own_or_at_your_request"), MineScreen.вещь("удача1", 0, 3, "rabbit_foot", "mcfriend.skill_text.luck_i", "mcfriend.skill_text.the_fortune_enchantment_doesn_t_work_on_borya_for_some_reason_but_borya_", "mcfriend.skill_text.borya_will_learn_to_sometimes_get_more_ore_from_a_block"), MineScreen.вещь("удача2", 0, 4, "rabbit_foot", "mcfriend.skill_text.luck_ii", "mcfriend.skill_text.borya_s_luck_is_growing_ore_practically_jumps_into_his_paws", "mcfriend.skill_text.borya_will_get_more_ore_from_a_block_more_often"), MineScreen.вещь("удача3", 0, 5, "rabbit_foot", "mcfriend.skill_text.luck_iii", "mcfriend.skill_text.the_luckiest_cat_in_the_whole_mine_ore_drops_double_so_often_borya_stopp", "mcfriend.skill_text.borya_will_get_more_ore_from_a_block_even_more_often"), MineScreen.вещь("удача4", 3, 5, "rabbit_foot", "удача3", "mcfriend.skill_text.luck_iv", "mcfriend.skill_text.borya_s_luck_has_become_legendary_ore_drops_double_so_often_he_stopped_b", "mcfriend.skill_text.borya_will_get_more_ore_from_a_block_even_more_often"), MineScreen.вещь("находки", 2, 4, "enchanted_book", "mcfriend.skill_text.finds", "mcfriend.skill_text.all_cats_bring_gifts_to_friends_but_borya_drags_something_far_more_inter", "mcfriend.skill_text.borya_will_learn_to_bring_finds_from_the_mine_enchanted_books_golden_app"));
    private static final Set<Integer> БЕЗ_СВЯЗЕЙ = Set.of(Integer.valueOf(3));
    private final Set<Integer> показСтенки = new HashSet<Integer>();
    private final Set<String> показУзлы = new HashSet<String>();
    private boolean киркаВспышка;
    private static final double ФОН_МС = 300.0;
    private static final double УГОЛКИ_МС = 320.0;
    private static final double ПЕРЕЛЁТ = 1.4;
    private static final double ТАБЛ_С = 250.0;
    private static final double ТАБЛ_МС = 420.0;
    private static final double СТУП_С = 330.0;
    private static final double СТУП_МЕЖДУ = 70.0;
    private static final double СТУП_МС = 180.0;
    private static final double КРУЖКИ_С = 420.0;
    private static final double КРУЖКИ_МЕЖДУ = 80.0;
    private static final double РЯДЫ_МЕЖДУ = 30.0;
    private static final double КРУЖКИ_МС = 600.0;
    private static final double УПРУГОСТЬ = 1.25;
    private static final double ПЕРИОД = 0.8;
    private static final double ГРОМ_УГОЛКИ = 0.25;
    private static final double ГРОМ_ТАБЛ = 0.25;
    private static final double ГРОМ_КРУЖКИ = 0.1;
    private static final double ГРОМ_ЗАМОК = 0.25;
    private static final double ТРЯСКА_МС = 450.0;
    private static final double ТРЯСКА_СИЛА = 1.5;
    private static final double ЛОМКА_МС = 900.0;
    private static final double ПОДЪЁМ_МС = 900.0;
    private static final double ЦЕПЬ_РАЗГОН = 0.45;
    private static final double ЦЕПЬ_УПРУГОСТЬ = 1.0;
    private static final double ЦЕПЬ_ПЕРИОД = 0.45;
    private static final double СВЕТЛЕЕТ_МС = 400.0;
    private static final double ПОДЪЁМ_С = 530.0;
    private static final double СВЕТ_С = 750.0;
    private static final double УЗЛЫ_С = 1150.0;
    private static final double ТРЯСКА_УЗЛА = 250.0;
    private static final double МЕЖДУ_ЗАМКАМИ = 300.0;
    private static final double МЕЖДУ_ВЗЯТЫМ = 150.0;
    private static final double ТЯЖЕСТЬ = 900.0;
    private static final double[] ТЕМНЕЕ = new double[]{0.0, 0.45, 0.65, 0.8, 0.9};
    private static final double ВСПЫШКА_МС = 760.0;
    private static final String[] ЗАМОК_КЛЕТКИ = new String[]{".###.", "#####", "##.##", "#####", "#####", "#####", "#####"};
    private static final List<List<Осколок>> ОСКОЛКИ_СТЕНОК = new ArrayList<List<Осколок>>();
    private static final List<List<Осколок>> ОСКОЛКИ_УЗЛА = new ArrayList<List<Осколок>>();
    private final SkillsScreen родитель;
    private static final long НАЧАТЬ = Long.MIN_VALUE;
    private long откр = Long.MIN_VALUE;
    private final Set<String> былоОткр = new HashSet<String>();
    private boolean назад;
    private Отпир отпир;
    private Взятие взятие;
    private float k = 1.0f;
    private float x0;
    private float y0;
    private double п = 1.0;
    private double мышьX = -1.0;
    private double мышьY = -1.0;
    private static final int ВЫЕЗД = 160;
    private static final int ВОЗВРАТ = 120;
    private static final int ПОДСКАЗКА_МС = 160;
    private final Map<String, Ход> ход = new HashMap<String, Ход>();
    private Узел под;
    private long подсказкаС = -1L;
    private SimpleFramebuffer резкий;
    private static final double ВНУТРЬ = 0.015625;
    private final Deque<int[]> ножницы = new ArrayDeque<int[]>();
    private static List<Связь> связиВсе;
    private static final double РОСТ_ЗНАЧКА = 0.12;
    private static final Звено[] ЗВЕНЬЯ_ВЕРХ;
    private static final Звено[] ЗВЕНЬЯ_БОК;
    private static final double ФОНАРЬ_У_УГЛА = 36.0;
    private static final double ФОНАРЬ_G = 1000.0;
    private static final double ФОНАРЬ_ЗАТУХ = 1.4;
    private static final double ФОНАРЬ_ОТ_ОКНА = 0.12;
    private static final int ФОНАРЬ_ПРОХОДОВ = 12;
    private static final double РУКА_ПРЕДЕЛ = 1.7453292519943295;
    private static final double БРОСОК_ПРЕДЕЛ = 2.0943951023931953;
    private static final double ХВОСТ_ОТ = 1.5;
    private static final double ХВОСТ_ЗАТУХ = 7.0;
    private final Фонарь[] фонари = new Фонарь[]{new Фонарь(), new Фонарь(), new Фонарь(), new Фонарь()};
    private long фонариT = -1L;
    private int хват = -1;
    private static final int ПЕРЕНОС = 190;

    private static Identifier т(String имя) {
        return КАРТИНКИ.computeIfAbsent(имя, и -> McFriend.id("textures/gui/skills/mine/" + и + ".png"));
    }

    private static Identifier бой(String имя) {
        return McFriend.id("textures/gui/skills/fight/" + имя + ".png");
    }

    private static Узел кирка(String id, int ст, String значок, List<Веер> веер, String имя, String шутка, String даёт) {
        return new Узел(id, 1, ст, значок, -1, -2, -11.0f, 13.0f, веер, null, имя, шутка, даёт);
    }

    private static Узел вещь(String id, int ряд, int ст, String значок, String имя, String шутка, String даёт) {
        return MineScreen.вещь(id, ряд, ст, значок, null, имя, шутка, даёт);
    }

    private static Узел вещь(String id, int ряд, int ст, String значок, String нужен, String имя, String шутка, String даёт) {
        return new Узел(id, ряд, ст, значок, 0, 0, 0.0f, 13.0f, List.of(), нужен, имя, шутка, даёт);
    }

    private static boolean кирка(Узел n) {
        return "к1".equals(n.id());
    }

    private static Узел узел(String id) {
        for (Узел n : УЗЛЫ) {
            if (!n.id().equals(id)) continue;
            return n;
        }
        return null;
    }

    private static Узел предыдущий(Узел n) {
        if (n.нужен() != null) {
            return MineScreen.узел(n.нужен());
        }
        if (БЕЗ_СВЯЗЕЙ.contains(n.ряд())) {
            return null;
        }
        for (Узел m : УЗЛЫ) {
            if (m.ряд() != n.ряд() || m.ст() != n.ст() - 1) continue;
            return m;
        }
        return null;
    }

    private static boolean толькоСтенка(Узел n) {
        Узел п = MineScreen.предыдущий(n);
        return п == null || MineProgress.взят(п.id());
    }

    private static int взятоДо(int ст) {
        int k = 0;
        for (Узел n : УЗЛЫ) {
            if (n.ст() > ст || !MineProgress.взят(n.id())) continue;
            ++k;
        }
        return k;
    }

    private static int осталось(int после) {
        return Math.max(0, MineProgress.НУЖНО[после - 1] - MineScreen.взятоДо(после));
    }

    private static boolean стенкаОткрыта(int после) {
        return MineScreen.осталось(после) == 0;
    }

    private static boolean доступен(Узел n) {
        if (MineProgress.взят(n.id())) {
            return false;
        }
        for (int с = 1; с < n.ст(); ++с) {
            if (MineScreen.стенкаОткрыта(с)) continue;
            return false;
        }
        return MineScreen.толькоСтенка(n);
    }

    private boolean закрыта(int после) {
        return !this.показСтенки.contains(после);
    }

    private boolean заСтенкой(int ст) {
        for (int с = 1; с < ст; ++с) {
            if (!this.закрыта(с)) continue;
            return true;
        }
        return false;
    }

    private Вид вид(Узел n) {
        if (this.взятие != null && this.взятие.n == n && !this.взятие.вспыхнул) {
            return Вид.МОЖНО;
        }
        if (this.киркаВспышка && MineScreen.кирка(n)) {
            return Вид.МОЖНО;
        }
        if (MineProgress.взят(n.id())) {
            return Вид.ЕСТЬ;
        }
        return this.показУзлы.contains(n.id()) ? Вид.МОЖНО : Вид.НЕТ;
    }

    private boolean открыт(Узел n) {
        return this.вид(n) != Вид.НЕТ;
    }

    private void запомнитьПоказ() {
        MineProgress.показать(new ArrayList<Integer>(this.показСтенки), new ArrayList<String>(this.показУзлы));
    }

    private static double зажать(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    private static double сПерелётом(double t, double c1) {
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    private static double сПерелётом(double t) {
        return MineScreen.сПерелётом(t, 1.70158);
    }

    private static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static double упруго(double t, double a, double п) {
        if (t <= 0.0) {
            return 0.0;
        }
        if (t >= 1.0) {
            return 1.0;
        }
        a = Math.max(1.0, a);
        double s = п / (Math.PI * 2) * Math.asin(1.0 / a);
        return a * Math.pow(2.0, -10.0 * t) * Math.sin((t - s) * 2.0 * Math.PI / п) + 1.0;
    }

    private static double ход(double t, double t0, double t1) {
        double p = MineScreen.зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
        return p >= 1.0 ? 1.0 : MineScreen.сПерелётом(p, 1.4);
    }

    private static double[] размерОкна(double t) {
        double ex = MineScreen.ход(t, 0.0, 192.0);
        double ey = MineScreen.ход(t, 128.0, 320.0);
        return new double[]{14.0 + 174.0 * ex, 14.0 + 111.0 * ey};
    }

    private static double началоКружка(int ст, int ряд) {
        return 420.0 + (double)(ст - 1) * 80.0 + (double)ряд * 30.0;
    }

    private static double конецОткрытия() {
        double t = Math.max(Math.max(300.0, 320.0), Math.max(670.0, 790.0));
        t = Math.max(t, 530.0);
        for (Узел n : УЗЛЫ) {
            t = Math.max(t, MineScreen.началоКружка(n.ст(), n.ряд()) + 600.0);
        }
        return t;
    }

    private static double цепьХод(double p) {
        if (p <= 0.0) {
            return 0.0;
        }
        if (p >= 1.0) {
            return 1.0;
        }
        double a = MineScreen.зажать(0.45, 0.05, 0.95);
        if (p < a) {
            double q = p / a;
            return q * q;
        }
        double τ = (p - a) / (1.0 - a);
        double ω = Math.PI * 2 / Math.max(0.05, 0.45);
        double v0 = 2.0 * (1.0 - a) / a;
        return 1.0 + 1.0 * v0 / ω * Math.exp(-5.0 * τ) * Math.sin(ω * τ);
    }

    private static List<Осколок> осколки(int кус, long зерно) {
        FightScreen.Случай с = new FightScreen.Случай(зерно);
        ArrayList<Осколок> out = new ArrayList<Осколок>();
        double Ш = 5 * кус;
        double В = 7 * кус;
        for (int j = 0; j < ЗАМОК_КЛЕТКИ.length; ++j) {
            for (int i = 0; i < 5; ++i) {
                if (ЗАМОК_КЛЕТКИ[j].charAt(i) != '#') continue;
                double xx = i * кус;
                double dx = xx + (double)кус / 2.0 - Ш / 2.0;
                double y = j * кус;
                double dy = y + (double)кус / 2.0 - В / 2.0;
                double дл = Math.hypot(dx, dy);
                if (дл == 0.0) {
                    дл = 1.0;
                }
                double ск = (double)(кус == 4 ? 45 : 35) + 50.0 * с.next();
                out.add(new Осколок(i * кус, j * кус, xx - Ш / 2.0, y - В / 2.0, dx / дл * ск + (с.next() - 0.5) * 30.0, dy / дл * ск * 0.5 - 90.0 - 60.0 * с.next()));
            }
        }
        return out;
    }

    private static List<Искра> искры(Узел n) {
        double h = 7.0;
        for (char c : n.id().toCharArray()) {
            h = (h * 31.0 + (double)c) % 2.147483647E9;
        }
        FightScreen.Случай с = new FightScreen.Случай(h);
        int[] ЦВ = new int[]{-1, -7859, -3168};
        ArrayList<Искра> out = new ArrayList<Искра>();
        for (int i = 0; i < 12; ++i) {
            double у = (-200.0 + 220.0 * ((double)i + с.next()) / 12.0) * Math.PI / 180.0;
            double ск = 55.0 + 50.0 * с.next();
            out.add(new Искра(13.0 * Math.cos(у), 13.0 * Math.sin(у), Math.cos(у) * ск, Math.sin(у) * ск - 50.0 - 60.0 * с.next(), 520.0 + 240.0 * с.next(), с.next() < 0.7 ? 2 : 1, ЦВ[i % 3]));
        }
        return out;
    }

    public MineScreen(SkillsScreen родитель) {
        super((Text)Text.literal((String)net.donila.friend.talk.Язык.ui("mcfriend.ui.mine")));
        this.родитель = родитель;
        List<Integer> с = MineProgress.показСтенки();
        List<String> у = MineProgress.показУзлы();
        if (с == null || у == null) {
            for (int i = 1; i <= 4; ++i) {
                if (!MineScreen.стенкаОткрыта(i)) continue;
                this.показСтенки.add(i);
            }
            for (Узел n : УЗЛЫ) {
                if (!MineScreen.доступен(n)) continue;
                this.показУзлы.add(n.id());
            }
            this.запомнитьПоказ();
        } else {
            this.показСтенки.addAll(с);
            this.показУзлы.addAll(у);
        }
        this.киркаВспышка = MineProgress.взят("к1") && !MineProgress.киркаПоказана();
        if (MinecraftClient.getInstance().getServer()!=null) MineProgress.окноШахтыОткрылось();
    }

    public void resize(MinecraftClient client, int width, int height) {
        this.родитель.resize(client, width, height);
        super.resize(client, width, height);
    }

    public void close() {
        this.назад = true;
        this.client.setScreen((Screen)this.родитель);
    }

    public void removed() {
        this.засчитатьВсё();
        if (this.резкий != null) {
            this.резкий.delete();
            this.резкий = null;
        }
        if (!this.назад) {
            this.родитель.отпустить();
        }
    }

    public boolean shouldPause() {
        return false;
    }

    private void засчитатьВсё() {
        for (int i = 1; i <= 4; ++i) {
            if (!MineScreen.стенкаОткрыта(i)) continue;
            this.показСтенки.add(i);
        }
        for (Узел n : УЗЛЫ) {
            if (!MineScreen.доступен(n) && !MineProgress.взят(n.id())) continue;
            this.показУзлы.add(n.id());
        }
        this.отпир = null;
        this.запомнитьПоказ();
        if (MineProgress.взят("к1")) {
            MineProgress.показатьКирку();
            this.киркаВспышка = false;
        }
    }

    private void раскладка() {
        Window окно = this.client.getWindow();
        int p = FightScreen.пикселейНаТочку(окно, 376, 250);
        double gs = окно.getScaleFactor();
        this.k = (float)((double)p / gs);
        this.x0 = (float)(Math.floor((double)(окно.getFramebufferWidth() - 376 * p) / 2.0) / gs);
        this.y0 = (float)(Math.floor((double)(окно.getFramebufferHeight() - 250 * p) / 2.0 + (double)(3 * p)) / gs);
        this.п = p;
    }

    private double пкс(double v) {
        return (double)Math.round(v * this.п) / this.п;
    }

    private Ход ход(Узел n) {
        return this.ход.computeIfAbsent(n.id(), id -> new Ход());
    }

    private static int рост(double v) {
        return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
    }

    private void навести(Узел над, long now) {
        for (Узел n : УЗЛЫ) {
            Ход х = this.ход(n);
            int цель = n == над ? 1 : 0;
            if (х.цель == цель) continue;
            х.цель = цель;
            х.от = х.v;
            х.t0 = now;
            х.идёт = true;
        }
    }

    private void шаг(long now) {
        for (Ход х : this.ход.values()) {
            if (!х.идёт) continue;
            double t = Math.min(1.0, (double)(now - х.t0) / (double)(х.цель == 1 ? 160 : 120));
            х.v = х.цель == 1 ? х.от + (1.0 - х.от) * MineScreen.сПерелётом(t) : х.от * (1.0 - MineScreen.плавно(t));
            х.идёт = t < 1.0;
        }
    }

    private Узел найти() {
        if (this.откр != -1L || this.отпир != null || this.хват >= 0) {
            return null;
        }
        if (this.под != null && Math.hypot(this.мышьX + 0.5 - (double)this.под.cx(), this.мышьY + 0.5 - (double)this.под.cy()) <= 19.0) {
            return this.под;
        }
        for (Узел n : УЗЛЫ) {
            if (!(Math.hypot(this.мышьX + 0.5 - (double)n.cx(), this.мышьY + 0.5 - (double)n.cy()) <= 16.0)) continue;
            return n;
        }
        return null;
    }

    private void мышь(double mouseX, double mouseY) {
        this.раскладка();
        this.мышьX = Math.floor((mouseX - (double)this.x0) / (double)this.k);
        this.мышьY = Math.floor((mouseY - (double)this.y0) / (double)this.k);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int i;
            this.мышь(mouseX, mouseY);
            if (this.откр == -1L && this.отпир == null && (i = this.фонарьПодМышью()) >= 0) {
                this.хват = i;
                this.под = null;
                this.навести(null, Util.getMeasuringTimeMs());
                return true;
            }
            Узел n = this.найти();
            if (n != null) {
                this.взять(n);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.хват >= 0) {
            this.мышь(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.хват >= 0) {
            this.хват = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void взять(Узел n) {
        if (this.откр != -1L || this.отпир != null || this.взятие != null || this.вид(n) != Вид.МОЖНО) {
            return;
        }
        if (MineScreen.кирка(n)) return;
        ClientSkillSync.purchase("mine", n.id(), accepted -> {
            if (!accepted) {
                MineScreen.з((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.35, 0.7);
                return;
            }
            this.взятие = new Взятие(n, Util.getMeasuringTimeMs());
        });
    }

    private void следующее() {
        if (this.откр != -1L || this.отпир != null) {
            return;
        }
        int с = 0;
        for (int i = 1; i <= 4; ++i) {
            if (!this.закрыта(i) || !MineScreen.стенкаОткрыта(i)) continue;
            с = i;
            break;
        }
        ArrayList<Узел> кто = new ArrayList<Узел>();
        for (Узел n : УЗЛЫ) {
            if (this.показУзлы.contains(n.id())) continue;
            кто.add(n);
        }
        if (с > 0) {
            кто.sort(Comparator.comparingInt(Узел::ряд));
        } else {
            if (кто.isEmpty()) {
                return;
            }
            // Иначе отперто() не добавит эти узлы в показУзлы, и следующее()
            // пересоздаст отпир — анимация замочков будет идти вечно.
            кто.removeIf(n -> !MineScreen.доступен(n) && !MineProgress.взят(n.id()));
            if (кто.isEmpty()) {
                return;
            }
            кто.sort(Comparator.comparingInt(Узел::ст).thenComparingInt(Узел::ряд));
        }
        ArrayList<Ломается> ломаются = new ArrayList<Ломается>();
        for (int j = 0; j < кто.size(); ++j) {
            ломаются.add(new Ломается((Узел)кто.get(j), (с > 0 ? 1150.0 : 150.0) + (double)j * 300.0));
        }
        this.под = null;
        this.навести(null, Util.getMeasuringTimeMs());
        this.отпир = new Отпир(с, ломаются);
    }

    private double конецОтпирания() {
        double t = this.отпир.с > 0 ? Math.max(1350.0, Math.max(1430.0, 1150.0)) : 0.0;
        for (Ломается л : this.отпир.ломаются) {
            t = Math.max(t, л.t() + 250.0 + 900.0);
        }
        return t;
    }

    private void отперто() {
        Отпир о = this.отпир;
        this.отпир = null;
        if (о.с > 0 && MineScreen.стенкаОткрыта(о.с)) {
            this.показСтенки.add(о.с);
        }
        for (Ломается л : о.ломаются) {
            if (!MineScreen.доступен(л.n()) && !MineProgress.взят(л.n().id())) continue;
            this.показУзлы.add(л.n().id());
        }
        this.запомнитьПоказ();
        this.следующее();
    }

    private static void раз(Set<String> было, String ключ, double когда, double t, Runnable что) {
        if (t >= когда && было.add(ключ)) {
            что.run();
        }
    }

    private static void з(SoundEvent з, double громкость, double высота) {
        SkillSounds.звук(з, громкость, высота);
    }

    private static double разброс(double k) {
        return 1.0 + (double)SkillSounds.разброс() * k;
    }

    private void звукЗахода() {
        MineScreen.з((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.15, 1.6 * MineScreen.разброс(0.05));
    }

    private void звукиОткрытия(double t) {
        MineScreen.раз(this.былоОткр, "уголки", 0.0, t, () -> MineScreen.з(SoundEvents.BLOCK_VAULT_OPEN_SHUTTER, 0.25, 1.0));
        MineScreen.раз(this.былоОткр, "табличка", 250.0, t, () -> MineScreen.з(SoundEvents.ENTITY_ITEM_PICKUP, 0.15, 0.8));
        for (int i = 0; i < 5; ++i) {
            int ii = i;
            MineScreen.раз(this.былоОткр, "кружки" + i, 420.0 + (double)i * 80.0, t, () -> MineScreen.з(SoundEvents.ENTITY_ITEM_PICKUP, 0.05, 1.0 + 0.1 * (double)ii));
        }
    }

    private void звукиОтпирания(double тз) {
        Отпир о = this.отпир;
        if (о.с > 0) {
            MineScreen.раз(о.было, "тряска", 0.0, тз, () -> MineScreen.з((SoundEvent)SoundEvents.ITEM_ARMOR_EQUIP_CHAIN.value(), 0.25, MineScreen.разброс(0.05)));
            MineScreen.раз(о.было, "поломка", 450.0, тз, () -> MineScreen.з(SoundEvents.ENTITY_ITEM_BREAK, 0.25, 0.9));
            MineScreen.раз(о.было, "цепь", 530.0, тз, () -> MineScreen.з(SoundEvents.BLOCK_VAULT_OPEN_SHUTTER, 0.25, 1.0));
        }
        for (int j = 0; j < о.ломаются.size(); ++j) {
            Ломается л = о.ломаются.get(j);
            int jj = j;
            MineScreen.раз(о.было, "узел-тряска" + j, л.t(), тз, () -> MineScreen.з((SoundEvent)SoundEvents.ITEM_ARMOR_EQUIP_CHAIN.value(), 0.125, 1.25));
            MineScreen.раз(о.было, "узел-ломка" + j, л.t() + 250.0, тз, () -> MineScreen.з(SoundEvents.ENTITY_ITEM_BREAK, 0.15, 1.15 + 0.1 * (double)jj));
        }
    }

    private void звукиВзятия(double т) {
        Взятие в = this.взятие;
        MineScreen.раз(в.было, "взял", 0.0, т, () -> MineScreen.з(SoundEvents.BLOCK_SMITHING_TABLE_USE, 0.4, MineScreen.разброс(0.05)));
        MineScreen.раз(в.было, "очко", 30.0, т, () -> MineScreen.з(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.22, 1.1));
    }

    private void часы(long now) {
        if (this.откр == Long.MIN_VALUE) {
            this.откр = now;
        }
        if (this.откр != -1L) {
            double t = now - this.откр;
            this.звукиОткрытия(t);
            if (t >= MineScreen.конецОткрытия()) {
                this.откр = -1L;
                if (this.киркаВспышка) {
                    this.киркаВспышка = false;
                    MineProgress.показатьКирку();
                    this.взятие = new Взятие(MineScreen.узел("к1"), now);
                } else {
                    this.следующее();
                }
            }
        } else if (this.взятие != null) {
            double т = now - this.взятие.t0;
            this.звукиВзятия(т);
            this.взятие.вспыхнул = true;
            if (т >= 760.0) {
                this.взятие = null;
                this.следующее();
            }
        } else if (this.отпир != null) {
            if (this.отпир.t0 < 0L) {
                this.отпир.t0 = now;
            }
            double тз = now - this.отпир.t0;
            this.звукиОтпирания(тз);
            if (тз >= this.конецОтпирания()) {
                this.отперто();
            }
        }
        Узел н = this.найти();
        if (н != this.под) {
            this.под = н;
            this.навести(н, now);
            if (н != null) {
                this.звукЗахода();
                this.подсказкаС = now;
            }
        }
        this.шаг(now);
    }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        this.раскладка();
        if (this.хват < 0) {
            this.мышьX = Math.floor(((float)mouseX - this.x0) / this.k);
            this.мышьY = Math.floor(((float)mouseY - this.y0) / this.k);
        }
        this.часы(now);
        this.фонариШаг(now);
        double t = this.откр == -1L ? Double.POSITIVE_INFINITY : (double)(now - this.откр);
        double тз = this.отпир != null && this.отпир.t0 >= 0L ? (double)(now - this.отпир.t0) : -1.0;
        double аф = Double.isInfinite(t) ? 1.0 : MineScreen.плавно(MineScreen.зажать(t / 300.0, 0.0, 1.0));
        this.фон(context, delta, аф);
        MatrixStack pose = context.getMatrices();
        pose.push();
        pose.translate(this.x0, this.y0, 0.0f);
        pose.scale(this.k, this.k, 1.0f);
        this.сцена(context, t, тз, now);
        if (Double.isInfinite(t) && this.отпир == null && this.под != null) {
            this.подсказка(context, this.под, now, ((float)this.width - this.x0) / this.k, -this.y0 / this.k);
        }
        pose.pop();
        MineScreen.сброситьЦвет();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private void фон(DrawContext g, float partialTick, double аф) {
        if (Settings.get().lowGraphics) {
            this.renderBackground(g, 0, 0, partialTick);
            return;
        }
        boolean таять;
        super.renderBackground(g, 0, 0, partialTick);
        g.draw();
        Framebuffer мир = this.client.getFramebuffer();
        boolean bl = таять = аф < 1.0;
        if (таять) {
            if (this.резкий == null || this.резкий.textureWidth != мир.textureWidth || this.резкий.textureHeight != мир.textureHeight) {
                if (this.резкий != null) {
                    this.резкий.delete();
                }
                this.резкий = new SimpleFramebuffer(мир.textureWidth, мир.textureHeight, false, MinecraftClient.IS_SYSTEM_MAC);
            }
            GlStateManager._glBindFramebuffer((int)36008, (int)мир.fbo);
            GlStateManager._glBindFramebuffer((int)36009, (int)this.резкий.fbo);
            GlStateManager._glBlitFrameBuffer((int)0, (int)0, (int)мир.textureWidth, (int)мир.textureHeight, (int)0, (int)0, (int)мир.textureWidth, (int)мир.textureHeight, (int)16384, (int)9728);
            this.резкий.beginWrite(false);
            RenderSystem.colorMask((boolean)false, (boolean)false, (boolean)false, (boolean)true);
            RenderSystem.clearColor((float)0.0f, (float)0.0f, (float)0.0f, (float)1.0f);
            RenderSystem.clear((int)16384, (boolean)MinecraftClient.IS_SYSTEM_MAC);
            RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
        } else if (this.резкий != null) {
            this.резкий.delete();
            this.резкий = null;
        }
        this.client.gameRenderer.renderBlur(partialTick);
        мир.beginWrite(false);
        MineScreen.картинка(g, ЗАТЕМНЕНИЕ, 0.0, 0.0, this.width, this.height, 0, 0, 512, 288, 512, 288);
        if (таять) {
            MineScreen.смешать();
            RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
            RenderSystem.setShaderTexture((int)0, (int)this.резкий.getColorAttachment());
            Matrix4f м = g.getMatrices().peek().getPositionMatrix();
            float a = (float)(1.0 - аф);
            BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            bb.vertex(м, 0.0f, 0.0f, 0.0f).texture(0.0f, 1.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.vertex(м, 0.0f, (float)this.height, 0.0f).texture(0.0f, 0.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.vertex(м, (float)this.width, (float)this.height, 0.0f).texture(1.0f, 0.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.vertex(м, (float)this.width, 0.0f, 0.0f).texture(1.0f, 1.0f).color(1.0f, 1.0f, 1.0f, a);
            BufferRenderer.drawWithGlobalProgram((BuiltBuffer)bb.end());
        }
    }

    private static void смешать() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void кусок(DrawContext g, Identifier tex, double x0, double y0, double x1, double y1, double u0, double v0, double u1, double v1, int tw, int th) {
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        MineScreen.смешать();
        RenderSystem.setShaderTexture((int)0, (Identifier)tex);
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        MineScreen.квадрат(g, x0, y0, x1, y1, (float)(u0 / (double)tw), (float)(v0 / (double)th), (float)(u1 / (double)tw), (float)(v1 / (double)th));
    }

    private static void квадрат(DrawContext g, double x0, double y0, double x1, double y1, float a0, float b0, float a1, float b1) {
        Matrix4f м = g.getMatrices().peek().getPositionMatrix();
        BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        bb.vertex(м, (float)x0, (float)y0, 0.0f).texture(a0, b0);
        bb.vertex(м, (float)x0, (float)y1, 0.0f).texture(a0, b1);
        bb.vertex(м, (float)x1, (float)y1, 0.0f).texture(a1, b1);
        bb.vertex(м, (float)x1, (float)y0, 0.0f).texture(a1, b0);
        BufferRenderer.drawWithGlobalProgram((BuiltBuffer)bb.end());
    }

    private static void картинка(DrawContext g, Identifier tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
        MineScreen.кусок(g, tex, x, y, x + w, y + h, u, v, u + uw, v + vh, tw, th);
    }

    private static void целиком(DrawContext g, Identifier tex, double x, double y, int w, int h) {
        MineScreen.картинка(g, tex, x, y, w, h, 0, 0, w, h, w, h);
    }

    private static void свет(DrawContext g, Identifier tex, double x0, double y0, double x1, double y1) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderTexture((int)0, (Identifier)tex);
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.blendFuncSeparate((GlStateManager.SrcFactor)GlStateManager.SrcFactor.ONE, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR, (GlStateManager.SrcFactor)GlStateManager.SrcFactor.ZERO, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE);
        MineScreen.квадрат(g, x0, y0, x1, y1, 0.0f, 0.0f, 1.0f, 1.0f);
        RenderSystem.defaultBlendFunc();
    }

    private static void спрайт(DrawContext g, Identifier s, int x, int y, int w, int h) {
        Sprite sp;
        GuiAtlasManager атлас = MinecraftClient.getInstance().getGuiAtlasManager();
        if (!(атлас.getScaling(sp = атлас.getSprite(s)) instanceof Scaling.Stretch)) {
            MineScreen.смешать();
            g.drawGuiTexture(s, x, y, w, h);
            return;
        }
        double du = (double)((sp.getMaxU() - sp.getMinU()) / (float)sp.getContents().getWidth()) * 0.015625;
        double dv = (double)((sp.getMaxV() - sp.getMinV()) / (float)sp.getContents().getHeight()) * 0.015625;
        MineScreen.кусок(g, sp.getAtlasId(), x, y, x + w, y + h, (double)sp.getMinU() + du, (double)sp.getMinV() + dv, (double)sp.getMaxU() - du, (double)sp.getMaxV() - dv, 1, 1);
    }

    private static void спрайтСлева(DrawContext g, Identifier s, int x, int y, int w, int h, int часть) {
        Sprite sp = MinecraftClient.getInstance().getGuiAtlasManager().getSprite(s);
        double du = (double)((sp.getMaxU() - sp.getMinU()) / (float)sp.getContents().getWidth()) * 0.015625;
        double dv = (double)((sp.getMaxV() - sp.getMinV()) / (float)sp.getContents().getHeight()) * 0.015625;
        double u1 = часть >= w ? (double)sp.getMaxU() - du : (double)(sp.getMinU() + (sp.getMaxU() - sp.getMinU()) * (float)часть / (float)w);
        MineScreen.кусок(g, sp.getAtlasId(), x, y, x + Math.min(часть, w), y + h, (double)sp.getMinU() + du, (double)sp.getMinV() + dv, u1, (double)sp.getMaxV() - dv, 1, 1);
    }

    private static void заливка(DrawContext g, double x0, double y0, double x1, double y1, int argb) {
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(x0, y0, 0.0);
        pose.scale((float)(x1 - x0), (float)(y1 - y0), 1.0f);
        g.fill(0, 0, 1, 1, argb);
        pose.pop();
    }

    private static int сАльфой(int argb, double a) {
        int aa = (int)Math.round((double)(argb >>> 24 & 0xFF) * MineScreen.зажать(a, 0.0, 1.0));
        return aa << 24 | argb & 0xFFFFFF;
    }

    private static void цвет(double r, double gg, double b, double a) {
        RenderSystem.setShaderColor((float)((float)r), (float)((float)gg), (float)((float)b), (float)((float)a));
    }

    private static void сброситьЦвет() {
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private void ножницы(DrawContext g, double x0, double y0, double x1, double y1) {
        g.draw();
        Matrix4f м = g.getMatrices().peek().getPositionMatrix();
        Vector3f a = м.transformPosition((float)x0, (float)y0, 0.0f, new Vector3f());
        Vector3f b = м.transformPosition((float)x1, (float)y1, 0.0f, new Vector3f());
        double s = this.client.getWindow().getScaleFactor();
        int[] r = new int[]{(int)Math.round((double)Math.min(a.x, b.x) * s), (int)Math.round((double)Math.min(a.y, b.y) * s), (int)Math.round((double)Math.max(a.x, b.x) * s), (int)Math.round((double)Math.max(a.y, b.y) * s)};
        int[] над = this.ножницы.peek();
        if (над != null) {
            r = new int[]{Math.max(r[0], над[0]), Math.max(r[1], над[1]), Math.min(r[2], над[2]), Math.min(r[3], над[3])};
        }
        this.ножницы.push(r);
        this.ножницы(r);
    }

    private void безНожниц(DrawContext g) {
        g.draw();
        this.ножницы.pop();
        int[] над = this.ножницы.peek();
        if (над == null) {
            RenderSystem.disableScissor();
        } else {
            this.ножницы(над);
        }
    }

    private void ножницы(int[] r) {
        int H = this.client.getWindow().getFramebufferHeight();
        RenderSystem.enableScissor((int)r[0], (int)(H - r[3]), (int)Math.max(0, r[2] - r[0]), (int)Math.max(0, r[3] - r[1]));
    }

    private void текст(DrawContext g, String s, double x, double y, int argb, boolean тень) {
        if (argb >>> 24 < 4) {
            return;
        }
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(x, y, 0.0);
        g.drawText(this.textRenderer, s, 0, 0, argb, тень);
        pose.pop();
    }

    private void обвести(DrawContext g, String s, double x, double y, int argb, double a) {
        int чёрный = MineScreen.сАльфой(-16777216, a);
        this.текст(g, s, x + 1.0, y, чёрный, false);
        this.текст(g, s, x - 1.0, y, чёрный, false);
        this.текст(g, s, x, y + 1.0, чёрный, false);
        this.текст(g, s, x, y - 1.0, чёрный, false);
        this.текст(g, s, x, y, MineScreen.сАльфой(argb, a), false);
    }

    /*
     * WARNING - void declaration
     */
    private void сцена(DrawContext g, double t, double тз, long now) {
        double pt;
        double м;
        double d;
        double[] dArray;
        boolean открыто = Double.isInfinite(t);
        if (открыто) {
            double[] dArray2 = new double[2];
            dArray2[0] = 188.0;
            dArray = dArray2;
            dArray2[1] = 125.0;
        } else {
            dArray = MineScreen.размерОкна(t);
        }
        double[] пол = dArray;
        double X = 188.0 - пол[0];
        double Y = 125.0 - пол[1];
        double w = 2.0 * пол[0];
        double h = 2.0 * пол[1];
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(188.0f, 125.0f, 0.0f);
        pose.scale((float)(пол[0] / 188.0), (float)(пол[1] / 125.0), 1.0f);
        MineScreen.картинка(g, ТЕНЬ_ОКНА, -208.0, -145.0, 416.0, 290.0, 0, 0, 832, 580, 832, 580);
        pose.pop();
        double вx = X + 12.0;
        double вy = Y + 12.0;
        double вw = w - 24.0;
        double вh = h - 24.0;
        if (вw > 0.0 && вh > 0.0) {
            MineScreen.заливка(g, this.пкс(вx), this.пкс(вy), this.пкс(вx + вw), this.пкс(вy + вh), -15856624);
            this.ножницы(g, вx, вy, вx + вw, вy + вh);
            MineScreen.картинка(g, ШАПКА, -116.0, this.пкс(вy), 608.0, 40.0, 0, 0, 608, 40, 608, 40);
            this.рельсыВШапке(g, X, w, вx, вy, вw, Math.min(вh, 40.0));
            this.выступыШапки(g, вy);
            for (int i = 0; i < 5; ++i) {
                double а = MineScreen.плавно(MineScreen.зажать((t - 330.0 - (double)i * 70.0) / 180.0, 0.0, 1.0));
                if (а <= 0.0) continue;
                int xa = i == 0 ? 0 : 1 + i * 70;
                int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
                MineScreen.цвет(1.0, 1.0, 1.0, а);
                MineScreen.картинка(g, СТУПЕНИ, 12 + xa, 52.0, xb - xa, 186.0, xa * 4, 0, (xb - xa) * 4, 744, 1408, 744);
                MineScreen.сброситьЦвет();
            }
            this.безНожниц(g);
        }
        if (w == 376.0 && h == 250.0) {
            MineScreen.картинка(g, РАМКА, this.пкс(X - 2.0), this.пкс(Y - 2.0), 380.0, 254.0, 0, 0, 380, 254, 380, 254);
        } else {
            double РШ = 632.0;
            double РВ = 506.0;
            double Б = 14.0;
            d = Б + 2.0;
            double дw = Math.min(w + 2.0, РШ + 2.0);
            double дh = Math.min(h + 2.0, РВ + 2.0);
            this.полоса(g, 1.0, 2.0 + РВ / 2.0 - дh / 2.0, d, дh, X - 1.0, 125.0 - дh / 2.0);
            this.полоса(g, 2.0 + РШ - 12.0 - 1.0, 2.0 + РВ / 2.0 - дh / 2.0, Б, дh, X + w - 12.0 - 1.0, 125.0 - дh / 2.0);
            this.полоса(g, 2.0 + РШ / 2.0 - дw / 2.0, 1.0, дw, d, 188.0 - дw / 2.0, Y - 1.0);
            this.полоса(g, 2.0 + РШ / 2.0 - дw / 2.0, 2.0 + РВ - 12.0 - 1.0, дw, Б, 188.0 - дw / 2.0, Y + h - 12.0 - 1.0);
        }
        this.скобы(g, X, Y, w, h);
        this.уголок(g, 0, X - 2.0, Y - 2.0);
        this.уголок(g, 1, X + w + 2.0 - 30.0, Y - 2.0);
        this.уголок(g, 2, X - 2.0, Y + h + 2.0 - 30.0);
        this.уголок(g, 3, X + w + 2.0 - 30.0, Y + h + 2.0 - 30.0);
        double ао = MineScreen.плавно(MineScreen.зажать((t - 330.0) / 200.0, 0.0, 1.0));
        if (ао > 0.0) {
            this.опыт(g, ао);
        }
        this.связи(g, t);
        ArrayList<Узел> видны = new ArrayList<Узел>();
        HashMap<Узел, double[]> мера = new HashMap<Узел, double[]>();
        for (Узел узел : УЗЛЫ) {
            double м2;
            double d2 = d = 1.0;
            м2 = d <= 0.0 ? 0.0 : (d >= 1.0 ? 1.0 : MineScreen.упруго(d, 1.25, 0.8));
            if (Math.abs(м2 - 1.0) < 0.005) {
                м2 = 1.0;
            }
            if (!(м2 > 0.001)) continue;
            видны.add(узел);
            мера.put(узел, new double[]{м2, MineScreen.зажать(d * 4.0, 0.0, 1.0)});
        }
        Узел берётся = this.взятие != null && открыто ? this.взятие.n : null;
        for (Узел узел : видны) {
            if (узел == берётся) continue;
            double[] ма = (double[])мера.get(узел);
            pose.push();
            pose.translate(узел.cx(), узел.cy() + 2.0f, 0.0f);
            pose.scale((float)ма[0], (float)ма[0], 1.0f);
            MineScreen.цвет(1.0, 1.0, 1.0, ма[1]);
            MineScreen.спрайт(g, ТЕНЬ_КРУЖКА, -26, -26, 52, 52);
            MineScreen.сброситьЦвет();
            pose.pop();
        }
        for (Узел узел : видны) {
            if (узел == берётся) continue;
            double м3 = ((double[])мера.get(узел))[0];
            pose.push();
            pose.translate(узел.cx(), узел.cy(), 0.0f);
            pose.scale((float)м3, (float)м3, 1.0f);
            MineScreen.спрайт(g, this.кольцо(узел, открыто ? MineScreen.рост(this.ход((Узел)узел).v) : 0, false), -24, -24, 48, 48);
            pose.pop();
        }
        ArrayList<Узел> arrayList = new ArrayList<Узел>(видны);
        arrayList.sort(Comparator.comparingDouble(n -> this.ход((Узел)n).v));
        int var33_31 = -1;
        for (Узел n5 : arrayList) {
            pose.push();
            pose.translate(0.0f, 0.0f, (float)(30 + 30 * ++var33_31));
            м = ((double[])мера.get(n5))[0];
            if (n5 == берётся) {
                this.взятиеКадр(g, n5, now);
            } else if (м < 1.0) {
                pose.push();
                pose.translate(n5.cx(), n5.cy(), 0.0f);
                pose.scale((float)м, (float)м, 1.0f);
                pose.translate(-n5.cx(), -n5.cy(), 0.0f);
                this.значокВПокое(g, n5);
                this.замок(g, n5, тз);
                pose.pop();
            } else {
                this.инструменты(g, n5, открыто ? this.ход((Узел)n5).v : 0.0);
                this.замок(g, n5, тз);
            }
            pose.pop();
        }
        pose.push();
        pose.translate(0.0f, 0.0f, 600.0f);
        this.завеса(g, t, тз, X, Y, w, h);
        g.draw();
        this.рисоватьФонари(g, X, Y, w, h);
        double d4 = pt = открыто ? 1.0 : (t - 250.0) / 420.0;
        if (pt > 0.0) {
            double d5 = м = pt >= 1.0 ? 1.0 : MineScreen.упруго(pt, 1.25, 0.8);
            if (Math.abs(м - 1.0) < 0.005) {
                м = 1.0;
            }
            double тx = 116.0;
            double тy = Y - 7.0;
            if (м == 1.0) {
                this.табличка(g, this.пкс(тx), this.пкс(тy));
            } else if (м > 0.001) {
                pose.push();
                pose.translate(тx + 72.0, тy + 13.0, 0.0);
                pose.scale((float)м, (float)м, 1.0f);
                this.табличка(g, -72.0, -13.0);
                pose.pop();
            }
        }
        if (тз >= 0.0) {
            this.осколкиЗамка(g, тз);
        }
        pose.pop();
    }

    private void полоса(DrawContext g, double sx, double sy, double sw, double sh, double dx, double dy) {
        if (sw > 0.0 && sh > 0.0) {
            MineScreen.кусок(g, РАМКА_ШИРЕ, this.пкс(dx), this.пкс(dy), this.пкс(dx + sw), this.пкс(dy + sh), sx, sy, sx + sw, sy + sh, 636, 510);
        }
    }

    private void уголок(DrawContext g, int i, double x, double y) {
        MineScreen.картинка(g, УГОЛКИ[i], this.пкс(x), this.пкс(y), 30.0, 30.0, 0, 0, 30, 30, 30, 30);
    }

    private void скобы(DrawContext g, double X, double Y, double w, double h) {
        int пол = 3;
        for (double sy : new double[]{Y + 12.0 + 40.0 - (double)пол, Y + 12.0 + 40.0 + Math.floor((h - 24.0 - 40.0) / 2.0) - (double)пол}) {
            if (!(sy > Y + 30.0) || !(sy + 7.0 < Y + h - 30.0)) continue;
            MineScreen.целиком(g, СКОБА_СТОЙКА, this.пкс(X - 2.0), this.пкс(sy - 1.0), 16, 9);
            MineScreen.целиком(g, СКОБА_СТОЙКА, this.пкс(X + w - 12.0 - 2.0), this.пкс(sy - 1.0), 16, 9);
        }
        for (double sx : new double[]{X + Math.floor(w / 4.0) - (double)пол, X + Math.floor(3.0 * w / 4.0) - (double)пол}) {
            if (!(sx > X + 30.0) || !(sx + 7.0 < X + w - 30.0)) continue;
            MineScreen.целиком(g, СКОБА_БАЛКА, this.пкс(sx - 1.0), this.пкс(Y - 2.0), 9, 16);
            MineScreen.целиком(g, СКОБА_БАЛКА, this.пкс(sx - 1.0), this.пкс(Y + h - 12.0 - 2.0), 9, 16);
        }
    }

    private void рельсыВШапке(DrawContext g, double X, double w, double вx, double вy, double вw, double шh) {
        if (шh <= 0.0) {
            return;
        }
        this.ножницы(g, вx, вy, вx + вw, вy + шh);
        double тw = 64.0;
        double тh = 34.0;
        double y = вy + 4.0;
        for (int сторона = 0; сторона < 2; ++сторона) {
            double cx = сторона == 0 ? X + 74.0 : X + w - 74.0;
            double x = Math.round(cx - 28.0);
            double тx = сторона == 0 ? x - 4.0 : x - 4.0 + 2.0;
            MineScreen.картинка(g, сторона == 0 ? ТЕНЬ_РЕЛЬСОВ_Л : ТЕНЬ_РЕЛЬСОВ_П, тx, y - 4.0, тw, тh, 0, 0, 256, 136, 256, 136);
            MineScreen.целиком(g, сторона == 0 ? РЕЛЬСЫ_Л : РЕЛЬСЫ_П, this.пкс(x), this.пкс(y), 56, 26);
        }
        this.безНожниц(g);
    }

    private void выступыШапки(DrawContext g, double вy) {
        MineScreen.картинка(g, ВЫСТУП_НИЗ, -116.0, this.пкс(вy + 25.0), 608.0, 13.0, 0, 0, 608, 13, 608, 13);
        MineScreen.картинка(g, ВЫСТУП_ДОСКА, -116.0, this.пкс(вy), 608.0, 9.0, 0, 0, 608, 9, 608, 9);
    }

    private void табличка(DrawContext g, double x, double y) {
        MineScreen.картинка(g, ТАБЛ, x, y, 144.0, 26.0, 0, 0, 144, 26, 144, 26);
        MineScreen.картинка(g, ТАБЛ_ТЕНЬ, x, y, 144.0, 26.0, 0, 0, 576, 104, 576, 104);
        MineScreen.картинка(g, net.donila.friend.talk.Язык.английский()?ТАБЛ_БУКВЫ_EN:ТАБЛ_БУКВЫ,
                x, y, 144.0, 26.0, 0, 0, 144, 26, 144, 26);
    }

    private void опыт(DrawContext g, double а) {
        int ox = 188;
        int oy = 43;
        MineScreen.цвет(1.0, 1.0, 1.0, а);
        MineScreen.спрайт(g, ОПЫТ_ФОН, ox - 91, oy, 182, 5);
        int пw = (int)Math.floor(182.0f * MineProgress.доля());
        if (пw > 0) {
            MineScreen.спрайтСлева(g, ОПЫТ, ox - 91, oy, 182, 5, пw);
        }
        MineScreen.сброситьЦвет();
        String ур = String.valueOf(MineProgress.уровень());
        this.обвести(g, ур, ox - this.textRenderer.getWidth(ур) / 2 + 1, oy - 9, -8323296, а);
        int очки = MineProgress.очки();
        if (очки > 0) {
            String тк = net.donila.friend.talk.Язык.ui("mcfriend.ui.points") + очки;
            this.текст(g, тк, 356 - this.textRenderer.getWidth(тк), oy - 2, MineScreen.сАльфой(-8323296, а), true);
        }
    }

    private static List<int[]> точкиПути(int[][] p) {
        ArrayList<int[]> out = new ArrayList<int[]>();
        for (int k = 1; k < p.length; ++k) {
            int i;
            int x0 = p[k - 1][0];
            int y0 = p[k - 1][1];
            int x1 = p[k][0];
            int y1 = p[k][1];
            int dx = Integer.signum(x1 - x0);
            int dy = Integer.signum(y1 - y0);
            int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
            int n2 = i = k == 1 ? 0 : 1;
            while (i <= n) {
                out.add(new int[]{x0 + dx * i, y0 + dy * i});
                ++i;
            }
        }
        return out;
    }

    private static List<Связь> связи() {
        if (связиВсе != null) {
            return связиВсе;
        }
        ArrayList<Связь> все = new ArrayList<Связь>();
        for (int r = 0; r < 4; ++r) {
            if (БЕЗ_СВЯЗЕЙ.contains(r)) continue;
            ArrayList<Узел> ряд = new ArrayList<Узел>();
            for (Узел n : УЗЛЫ) {
                if (n.ряд() != r) continue;
                ряд.add(n);
            }
            ряд.sort(Comparator.comparingInt(Узел::ст));
            for (int k = 1; k < ряд.size(); ++k) {
                Узел a = (Узел)ряд.get(k - 1);
                Узел b = (Узел)ряд.get(k);
                все.add(new Связь(a, b, MineScreen.точкиПути(new int[][]{{(int)a.cx(), (int)a.cy()}, {(int)b.cx(), (int)b.cy()}})));
            }
        }
        for (Узел n : УЗЛЫ) {
            if (n.нужен() == null) continue;
            Узел a = MineScreen.узел(n.нужен());
            int ax = (int)a.cx();
            int ay = (int)a.cy();
            int bx = (int)n.cx();
            int by = (int)n.cy();
            int d = 4;
            int x = ax - 26;
            int вн = by == ay ? 1 : Integer.signum(by - ay);
            все.add(new Связь(a, n, MineScreen.точкиПути(new int[][]{{ax, ay}, {x + d, ay}, {x, ay + вн * d}, {x, by - вн * d}, {x + d, by}, {bx, by}})));
        }
        связиВсе = все;
        return связиВсе;
    }

    private void связи(DrawContext g, double t) {
        boolean открыто = Double.isInfinite(t);
        List<Связь> все = MineScreen.связи();
        int[] сколько = new int[все.size()];
        for (int i = 0; i < все.size(); ++i) {
            Связь с = все.get(i);
            double доля = 1.0;
            if (!открыто) {
                double t0 = MineScreen.началоКружка(с.a().ст(), с.a().ряд()) + 150.0;
                double t1 = MineScreen.началоКружка(с.b().ст(), с.b().ряд()) + 150.0;
                доля = MineScreen.зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
            }
            сколько[i] = (int)Math.ceil((double)с.точки().size() * доля);
        }
        SkillLinkBatch.draw(g, batch -> {
            int i;
            for (i = 0; i < все.size(); ++i) {
                for (int j = 0; j < сколько[i]; ++j) {
                    int[] p = ((Связь)все.get(i)).точки().get(j);
                    batch.fill(p[0] - 1, p[1] - 1, p[0] + 2, p[1] + 2, -956301312);
                }
            }
            for (i = 0; i < все.size(); ++i) {
                Связь с = (Связь)все.get(i);
                int c = this.открыт(с.a()) && this.открыт(с.b()) ? -1 : -8224120;
                for (int j = 0; j < сколько[i]; ++j) {
                    int[] p = с.точки().get(j);
                    batch.fill(p[0], p[1], p[0] + 1, p[1] + 1, c);
                }
            }
        });
    }

    private Identifier кольцо(Узел n, int рост, boolean белое) {
        return McFriend.id("skills/fight/ring_" + n.ст() + "_" + рост + (белое ? "_white" : (this.вид(n) == Вид.ЕСТЬ ? "" : "_dark")));
    }

    private void предмет(DrawContext g, String имя, float рукX, float рукY, double x, double y, double мас, double угол, boolean тёмный, double тень, double a) {
        if (a <= 0.001) {
            return;
        }
        MatrixStack pose = g.getMatrices();
        pose.push();
        double px = (double)рукX * мас;
        double py = (double)рукY * мас;
        pose.translate(x + px, y + py, 0.0);
        if (угол != 0.0) {
            pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)угол));
        }
        pose.translate(-16.0 * мас - px, -16.0 * мас - py, 0.0);
        Identifier tex = MineScreen.т("icon_" + имя + (тёмный && тень <= 0.0 ? "_dark" : ""));
        if (тень > 0.0) {
            MineScreen.цвет(0.0, 0.0, 0.0, тень * a);
        } else {
            MineScreen.цвет(1.0, 1.0, 1.0, a);
        }
        MineScreen.картинка(g, tex, 0.0, 0.0, 32.0 * мас, 32.0 * мас, 0, 0, 128, 128, 128, 128);
        MineScreen.сброситьЦвет();
        pose.pop();
    }

    private void значокВПокое(DrawContext g, Узел n) {
        boolean тёмный = this.вид(n) != Вид.ЕСТЬ;
        double x = n.cx() + (float)n.sx();
        double y = n.cy() + (float)n.sy();
        this.предмет(g, n.значок(), n.рукX(), n.рукY(), x, y + 2.0, 1.0, 0.0, false, 0.6, 1.0);
        this.предмет(g, n.значок(), n.рукX(), n.рукY(), x, y, 1.0, 0.0, тёмный, 0.0, 1.0);
    }

    private void инструменты(DrawContext g, Узел n, double f) {
        double угол;
        if (f <= 0.001) {
            this.значокВПокое(g, n);
            return;
        }
        Вид в = this.вид(n);
        boolean тёмный = в != Вид.ЕСТЬ;
        double свет = в == Вид.МОЖНО ? Math.min(1.0, Math.max(0.0, f)) : 0.0;
        double cx = n.cx() + (float)n.sx();
        double cy = (double)(n.cy() + (float)n.sy()) - f;
        double к = 1.0 + 0.12 * f;
        double кт = 1.0 + 0.04 * f;
        double сдв = 2.0 + f;
        double ал = Math.min(1.0, Math.max(0.0, f * 4.0));
        double тень = 0.6 - 0.1 * f;
        boolean пара = n.веер().size() == 1;
        double своё = пара ? (double)(-n.веер().get(0).угол() / 2.0f) : 0.0;
        for (Веер вр : n.веер()) {
            угол = (double)(пара ? вр.угол() / 2.0f : вр.угол()) * f;
            this.предмет(g, вр.значок(), n.рукX(), n.рукY(), cx, cy + сдв, кт, угол, false, тень, ал);
        }
        this.предмет(g, n.значок(), n.рукX(), n.рукY(), cx, cy + сдв, кт, своё * f, false, тень, 1.0);
        for (Веер вр : n.веер()) {
            угол = (double)(пара ? вр.угол() / 2.0f : вр.угол()) * f;
            this.предмет(g, вр.значок(), n.рукX(), n.рукY(), cx, cy, к, угол, тёмный, 0.0, ал);
            if (!(свет > 0.0)) continue;
            this.предмет(g, вр.значок(), n.рукX(), n.рукY(), cx, cy, к, угол, false, 0.0, ал * свет);
        }
        this.предмет(g, n.значок(), n.рукX(), n.рукY(), cx, cy, к, своё * f, тёмный, 0.0, 1.0);
        if (свет > 0.0) {
            this.предмет(g, n.значок(), n.рукX(), n.рукY(), cx, cy, к, своё * f, false, 0.0, свет);
        }
    }

    private void замок(DrawContext g, Узел n, double тз) {
        if (this.вид(n) != Вид.НЕТ) {
            return;
        }
        double dx = 0.0;
        double dy = 0.0;
        if (this.отпир != null && тз >= 0.0) {
            for (Ломается л : this.отпир.ломаются) {
                if (л.n() != n) continue;
                if (тз >= л.t() + 250.0) {
                    return;
                }
                if (!(тз >= л.t())) continue;
                double τ = тз - л.t();
                dx = 0.8 * Math.sin(τ / 40.0 * 2.0 * Math.PI);
                dy = 0.3 * Math.sin(τ / 33.0 * 2.0 * Math.PI);
            }
        }
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate((double)(n.cx() - 5.0f) + dx, (double)(n.cy() - 7.0f) + dy, 0.0);
        MineScreen.цвет(0.0, 0.0, 0.0, 0.7);
        MineScreen.спрайт(g, ЗАМОК, 1, 1, 10, 14);
        MineScreen.сброситьЦвет();
        MineScreen.спрайт(g, ЗАМОК, 0, 0, 10, 14);
        pose.pop();
    }

    private double тусклость(int ст, double тз) {
        int k = 0;
        boolean сОтпиром = false;
        for (int с = 1; с < ст; ++с) {
            if (!this.закрыта(с)) continue;
            ++k;
            if (this.отпир == null || this.отпир.с != с) continue;
            сОтпиром = true;
        }
        if (k == 0) {
            return 0.0;
        }
        if (сОтпиром && тз >= 0.0) {
            double p = MineScreen.плавно(MineScreen.зажать((тз - 750.0) / 400.0, 0.0, 1.0));
            return ТЕМНЕЕ[k] + (ТЕМНЕЕ[k - 1] - ТЕМНЕЕ[k]) * p;
        }
        return ТЕМНЕЕ[k];
    }

    private void завеса(DrawContext g, double t, double тз, double X, double Y, double w, double h) {
        boolean открыто = Double.isInfinite(t);
        double x0 = 12.0;
        double y0 = 12.0;
        double x1 = 364.0;
        double y1 = 238.0;
        if (!открыто) {
            x0 = Math.max(x0, X + 12.0);
            x1 = Math.max(x0, Math.min(x1, X + w - 12.0));
            y0 = Math.max(y0, Y + 12.0);
            y1 = Math.max(y0, Math.min(y1, Y + h - 12.0));
        }
        this.ножницы(g, x0, y0, x1, y1);
        for (int i = 1; i < 5; ++i) {
            double а;
            double тс = this.тусклость(i + 1, тз);
            if (тс <= 0.0) continue;
            double d = а = открыто ? 1.0 : MineScreen.плавно(MineScreen.зажать((t - 330.0 - (double)i * 70.0) / 180.0, 0.0, 1.0));
            if (а <= 0.0) continue;
            int xa = 1 + i * 70;
            int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
            g.fill(12 + xa, 52, 12 + xb, 238, MineScreen.сАльфой(-16251382, тс));
        }
        this.стенки(g, t, тз);
        this.безНожниц(g);
        this.замкиСтенок(g, t, тз);
    }

    private void стенки(DrawContext g, double t, double тз) {
        boolean открыто = Double.isInfinite(t);
        int поднята = 68;
        int вц = (int)Math.ceil(19.5) * 12;
        for (int с = 1; с <= 4; ++с) {
            double вид;
            double конец;
            double а;
            double d = а = открыто ? 1.0 : MineScreen.плавно(MineScreen.зажать((t - 330.0 - (double)с * 70.0) / 180.0, 0.0, 1.0));
            if (а <= 0.0) continue;
            double d2 = конец = this.закрыта(с) ? 238.0 : (double)поднята;
            if (this.отпир != null && тз >= 0.0 && this.отпир.с == с) {
                конец = 238.0 - (double)(238 - поднята) * MineScreen.цепьХод((тз - 530.0) / 900.0);
            }
            if ((вид = конец - 52.0) <= 0.0) continue;
            int шов = 13 + с * 70;
            double ys = 52.0 - ((double)вц - вид) % 12.0;
            for (int тень = 1; тень >= 0; --тень) {
                this.ножницы(g, шов - 3 + тень, 52 + тень, шов + 3 + тень, (double)(52 + тень) + вид);
                if (тень == 1) {
                    MineScreen.цвет(0.0, 0.0, 0.0, 0.5 * а);
                } else {
                    MineScreen.цвет(1.0, 1.0, 1.0, а);
                }
                for (double y = ys; y < 52.0 + вид; y += 12.0) {
                    MineScreen.картинка(g, ЦЕПЬ, шов - 3 + тень, y + (double)тень, 6.0, 12.0, 0, 0, 6, 12, 6, 12);
                }
                MineScreen.сброситьЦвет();
                this.безНожниц(g);
            }
        }
    }

    private void замкиСтенок(DrawContext g, double t, double тз) {
        boolean открыто = Double.isInfinite(t);
        double сер = 145.0;
        MatrixStack pose = g.getMatrices();
        for (int с = 1; с <= 4; ++с) {
            double м;
            double q;
            boolean отпир;
            boolean bl = отпир = this.отпир != null && тз >= 0.0 && this.отпир.с == с;
            if (!this.закрыта(с) && !отпир || отпир && тз >= 450.0) continue;
            double d = q = открыто ? 1.0 : (t - MineScreen.началоКружка(с + 1, 0)) / 600.0;
            м = q <= 0.0 ? 0.0 : (q >= 1.0 ? 1.0 : MineScreen.упруго(q, 1.25, 0.8));
            if (Math.abs(м - 1.0) < 0.005) {
                м = 1.0;
            }
            if (м <= 0.001) continue;
            double dx = 0.0;
            double dy = 0.0;
            if (отпир) {
                double сила = 1.5 * Math.min(1.0, 0.35 + тз / 450.0);
                dx = сила * Math.sin(тз / 45.0 * 2.0 * Math.PI);
                dy = 0.35 * сила * Math.sin(тз / 37.0 * 2.0 * Math.PI);
            }
            String число = String.valueOf(отпир ? 0 : MineScreen.осталось(с));
            pose.push();
            pose.translate((double)(13 + с * 70) + dx, сер + dy, 0.0);
            pose.scale((float)м, (float)м, 1.0f);
            pose.translate(-10.0f, -14.0f, 0.0f);
            pose.push();
            pose.scale(2.0f, 2.0f, 1.0f);
            MineScreen.цвет(0.0, 0.0, 0.0, 0.48999999999999994);
            MineScreen.спрайт(g, ЗАМОК, 1, 1, 10, 14);
            MineScreen.сброситьЦвет();
            MineScreen.спрайт(g, ЗАМОК, 0, 0, 10, 14);
            pose.pop();
            this.обвести(g, число, Math.round(10.0 - (double)(this.textRenderer.getWidth(число) - 1) / 2.0), 17.0, -1, 1.0);
            pose.pop();
        }
    }

    private void осколкиЗамка(DrawContext g, double тз) {
        if (this.отпир == null) {
            return;
        }
        double T = 0.9;
        this.ножницы(g, 12.0, 12.0, 364.0, 238.0);
        if (this.отпир.с > 0) {
            this.груда(g, ОСКОЛКИ_СТЕНОК.get(this.отпир.с - 1), 13 + this.отпир.с * 70, 145.0, (тз - 450.0) / 1000.0, 4, T);
        }
        for (int j = 0; j < this.отпир.ломаются.size(); ++j) {
            Ломается л = this.отпир.ломаются.get(j);
            this.груда(g, ОСКОЛКИ_УЗЛА.get(j % ОСКОЛКИ_УЗЛА.size()), л.n().cx(), л.n().cy(), (тз - л.t() - 250.0) / 1000.0, 2, T);
        }
        this.безНожниц(g);
    }

    private void груда(DrawContext g, List<Осколок> куски, double x0, double y0, double τ, int кус, double T) {
        if (τ < 0.0 || τ > T) {
            return;
        }
        double а = τ < T * 0.66 ? 1.0 : Math.max(0.0, 1.0 - (τ - T * 0.66) / (T * 0.34));
        MatrixStack pose = g.getMatrices();
        MineScreen.цвет(1.0, 1.0, 1.0, а);
        for (Осколок о : куски) {
            double x = this.пкс(x0 + о.x0() + о.vx() * τ);
            double y = this.пкс(y0 + о.y0() + о.vy() * τ + 450.0 * τ * τ);
            if (кус == 4) {
                MineScreen.картинка(g, ЗАМОК_НОЛЬ, x, y, 4.0, 4.0, о.u(), о.v(), 4, 4, 20, 28);
                continue;
            }
            pose.push();
            pose.translate(x, y, 0.0);
            MineScreen.смешать();
            g.drawGuiTexture(ЗАМОК, 10, 14, о.u(), о.v(), 0, 0, 2, 2);
            pose.pop();
        }
        MineScreen.сброситьЦвет();
    }

    private void взятиеКадр(DrawContext g, Узел n, long now) {
        double s;
        double т = now - this.взятие.t0;
        double d = s = т < 70.0 ? 1.0 + 0.16 * (1.0 - Math.pow(1.0 - т / 70.0, 2.0)) : 1.0 + FightScreen.качание((т - 70.0) / 1000.0, 0.16, 9.0, 24.1660973353061);
        if (Math.abs(s - 1.0) < 0.004) {
            s = 1.0;
        }
        double бел = т < 260.0 ? 0.9 * Math.pow(1.0 - т / 260.0, 2.0) : 0.0;
        double f = this.ход((Узел)n).v;
        int р = MineScreen.рост(f);
        float cx = n.cx();
        float cy = n.cy();
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(cx, cy, 0.0f);
        pose.scale((float)s, (float)s, 1.0f);
        pose.translate(-cx, -cy, 0.0f);
        MineScreen.спрайт(g, ТЕНЬ_КРУЖКА, (int)cx - 26, (int)cy - 24, 52, 52);
        MineScreen.спрайт(g, this.кольцо(n, р, false), (int)cx - 24, (int)cy - 24, 48, 48);
        if (бел > 0.0) {
            MineScreen.цвет(1.0, 1.0, 1.0, бел);
            MineScreen.спрайт(g, this.кольцо(n, р, true), (int)cx - 24, (int)cy - 24, 48, 48);
            MineScreen.сброситьЦвет();
        }
        this.инструменты(g, n, f);
        pose.pop();
        this.ножницы(g, 12.0, 12.0, 364.0, 238.0);
        for (Искра и : this.взятие.искры) {
            if (т > и.жизнь()) continue;
            double τ = т / 1000.0;
            double q = т / и.жизнь();
            double x = this.пкс((double)cx + и.x0() + и.vx() * τ);
            double y = this.пкс((double)cy + и.y0() + и.vy() * τ + 450.0 * τ * τ);
            double а = q < 0.7 ? 1.0 : Math.max(0.0, 1.0 - (q - 0.7) / 0.3);
            MineScreen.заливка(g, x, y, x + (double)и.р(), y + (double)и.р(), MineScreen.сАльфой(и.цв(), а));
        }
        this.безНожниц(g);
    }

    private static Место[] местаФонарей(double X, double Y, double w, double h) {
        double sy;
        Место[] все = new Место[4];
        int пол = 3;
        if (w >= 104.0 && h >= 64.0) {
            double пy = Y + 12.0 + 1.0 + 6.0;
            все[0] = new Место(X + 36.0, пy, 0, ЗВЕНЬЯ_ВЕРХ, 1, null, 0.0, 0.0);
            все[1] = new Место(X + w - 36.0, пy, 0, ЗВЕНЬЯ_ВЕРХ, 1, null, 0.0, 0.0);
        }
        if ((sy = Y + 12.0 + 40.0 + Math.floor((h - 24.0 - 40.0) / 2.0) - (double)пол) > Y + 30.0 && sy + 50.0 < Y + h - 30.0) {
            int цепь = 12;
            все[2] = new Место(X + 12.0 + 7.0, sy + 7.0, цепь, ЗВЕНЬЯ_БОК, 2, КРЮК_Л, X + 12.0 - 1.0, sy);
            все[3] = new Место(X + w - 12.0 - 8.0, sy + 7.0, цепь, ЗВЕНЬЯ_БОК, 2, КРЮК_П, X + w - 12.0 - 10.0, sy);
        }
        return все;
    }

    private static double длина(Место м) {
        double s = 0.0;
        for (Звено з : м.звенья()) {
            s += з.L();
        }
        return s;
    }

    private static double[][] точкиФонаря(Место м, double[] углы) {
        int n = м.звенья().length;
        double[] xs = new double[n];
        double[] ys = new double[n];
        double x = м.px();
        double y = м.py();
        for (int k = 0; k < n; ++k) {
            double а = углы != null ? углы[k] : 0.0;
            xs[k] = x += м.звенья()[k].L() * Math.sin(а);
            ys[k] = y += м.звенья()[k].L() * Math.cos(а);
        }
        return new double[][]{xs, ys};
    }

    private static double[] углыФонаря(Место м, Фонарь ф) {
        int n = м.звенья().length;
        double[] out = new double[n];
        double x = м.px();
        double y = м.py();
        for (int k = 0; k < n; ++k) {
            out[k] = Math.atan2(ф.x[k] - x, ф.y[k] - y);
            x = ф.x[k];
            y = ф.y[k];
        }
        return out;
    }

    private static double[] стеклоФонаря(Место м, Фонарь ф) {
        double[][] т = ф != null && ф.x != null && ф.x.length == м.звенья().length ? MineScreen.точкиФонаря(м, MineScreen.углыФонаря(м, ф)) : MineScreen.точкиФонаря(м, null);
        int n = т[0].length;
        return new double[]{т[0][n - 1], т[1][n - 1]};
    }

    private double[] цельРуки(Место м, Фонарь ф) {
        double R = 0.0;
        for (int k = 0; k <= м.хватЗа(); ++k) {
            R += м.звенья()[k].L();
        }
        double смX = ф.смещение ? ф.смX : 0.0;
        double смY = ф.смещение ? ф.смY : 0.0;
        double x = this.мышьX + 0.5 + смX - м.px();
        double y = this.мышьY + 0.5 + смY - м.py();
        double а = Math.max(-1.7453292519943295, Math.min(1.7453292519943295, Math.atan2(x, y)));
        double r = Math.max(3.0, Math.min(R - 0.05, Math.hypot(x, y)));
        return new double[]{м.px() + r * Math.sin(а), м.py() + r * Math.cos(а)};
    }

    private double[] окноСейчас(long now) {
        if (this.откр != -1L && this.откр != Long.MIN_VALUE) {
            double[] пол = MineScreen.размерОкна(now - this.откр);
            return new double[]{188.0 - пол[0], 125.0 - пол[1], 2.0 * пол[0], 2.0 * пол[1]};
        }
        return new double[]{0.0, 0.0, 376.0, 250.0};
    }

    private void фонариШаг(long now) {
        double dt = this.фонариT < 0L ? 0.0 : Math.min((double)(now - this.фонариT) / 1000.0, 0.03333333333333333);
        this.фонариT = now;
        double[] о = this.окноСейчас(now);
        Место[] места = MineScreen.местаФонарей(о[0], о[1], о[2], о[3]);
        for (int i = 0; i < 4; ++i) {
            boolean схвачен;
            Место м = места[i];
            Фонарь ф = this.фонари[i];
            if (м == null) {
                ф.x = null;
                continue;
            }
            Звено[] зв = м.звенья();
            int n = зв.length;
            int с = n - 1;
            double R = MineScreen.длина(м);
            boolean bl = схвачен = this.хват == i;
            if (ф.x == null || ф.x.length != n) {
                double[][] т = MineScreen.точкиФонаря(м, null);
                ф.x = т[0];
                ф.y = т[1];
                ф.хп = (double[])т[0].clone();
                ф.уп = (double[])т[1].clone();
                ф.x0 = м.px();
                ф.y0 = м.py();
                ф.покой = true;
                ф.держали = false;
                ф.размах = 0.0;
                if (this.откр != -1L && м.крюк() != null) {
                    for (int k = 0; k < n; ++k) {
                        double д = (ф.y[k] - м.py()) / R;
                        int n2 = k;
                        ф.хп[n2] = ф.хп[n2] + (double)(i == 2 ? 1 : -1) * 0.8 * д * д;
                    }
                    ф.покой = false;
                }
            }
            if (ф.покой && !схвачен && м.px() == ф.x0 && м.py() == ф.y0) continue;
            double нос = 0.88;
            double dx = (м.px() - ф.x0) * нос;
            double dy = (м.py() - ф.y0) * нос;
            ф.x0 = м.px();
            ф.y0 = м.py();
            int k = 0;
            while (k < n) {
                int n3 = k;
                ф.x[n3] = ф.x[n3] + dx;
                int n4 = k;
                ф.y[n4] = ф.y[n4] + dy;
                int n5 = k;
                ф.хп[n5] = ф.хп[n5] + dx;
                int n6 = k++;
                ф.уп[n6] = ф.уп[n6] + dy;
            }
            if (dt > 0.0) {
                int k2;
                if (ф.держали && !схвачен) {
                    double запас = Math.max(0.0, ф.y[с] - (м.py() + R * Math.cos(2.0943951023931953)));
                    double можно = dt * Math.sqrt(2000.0 * запас);
                    double v = Math.hypot(ф.x[с] - ф.хп[с], ф.y[с] - ф.уп[с]);
                    if (v > можно) {
                        double к = можно / v;
                        for (k2 = 0; k2 < n; ++k2) {
                            ф.хп[k2] = ф.x[k2] - (ф.x[k2] - ф.хп[k2]) * к;
                            ф.уп[k2] = ф.y[k2] - (ф.y[k2] - ф.уп[k2]) * к;
                        }
                    }
                }
                double хвост = !схвачен && this.откр == -1L ? Math.max(0.0, 1.0 - ф.размах / 1.5) : 0.0;
                double зат = Math.exp(-(1.4 + 7.0 * хвост) * dt);
                double gg = 1000.0 * dt * dt;
                int k3 = 0;
                while (k3 < n) {
                    double vx = (ф.x[k3] - ф.хп[k3]) * зат;
                    double vy = (ф.y[k3] - ф.уп[k3]) * зат;
                    ф.хп[k3] = ф.x[k3];
                    ф.уп[k3] = ф.y[k3];
                    int n7 = k3;
                    ф.x[n7] = ф.x[n7] + vx;
                    int n8 = k3++;
                    ф.y[n8] = ф.y[n8] + (vy + gg);
                }
                int h = м.хватЗа();
                if (схвачен && !ф.держали) {
                    double[][] по = MineScreen.точкиФонаря(м, MineScreen.углыФонаря(м, ф));
                    boolean bl2 = ф.смещение = h != n - 1;
                    if (ф.смещение) {
                        ф.смX = по[0][h] - this.мышьX - 0.5;
                        ф.смY = по[1][h] - this.мышьY - 0.5;
                    }
                }
                if (схвачен) {
                    double[] р = this.цельРуки(м, ф);
                    ф.x[h] = р[0];
                    ф.y[h] = р[1];
                }
                double[] обр = new double[n];
                for (k2 = 0; k2 < n; ++k2) {
                    обр[k2] = схвачен && k2 == h ? 0.0 : 1.0 / зв[k2].m();
                }
                for (int проход = 0; проход < 12; ++проход) {
                    for (int j = 0; j < n; ++j) {
                        double wb;
                        int k4 = проход % 2 == 1 ? n - 1 - j : j;
                        double ax = k4 > 0 ? ф.x[k4 - 1] : м.px();
                        double ay = k4 > 0 ? ф.y[k4 - 1] : м.py();
                        double wa = k4 > 0 ? обр[k4 - 1] : 0.0;
                        if (wa + (wb = обр[k4]) == 0.0) continue;
                        double ex = ф.x[k4] - ax;
                        double ey = ф.y[k4] - ay;
                        double d = Math.hypot(ex, ey);
                        if (d == 0.0) {
                            d = 1.0E-6;
                        }
                        double разн = (d - зв[k4].L()) / d / (wa + wb);
                        if (k4 > 0) {
                            int n9 = k4 - 1;
                            ф.x[n9] = ф.x[n9] + ex * разн * wa;
                            int n10 = k4 - 1;
                            ф.y[n10] = ф.y[n10] + ey * разн * wa;
                        }
                        int n11 = k4;
                        ф.x[n11] = ф.x[n11] - ex * разн * wb;
                        int n12 = k4;
                        ф.y[n12] = ф.y[n12] - ey * разн * wb;
                    }
                }
            }
            double[][] т = MineScreen.точкиФонаря(м, null);
            double[][] по = MineScreen.точкиФонаря(м, MineScreen.углыФонаря(м, ф));
            double откл = 0.0;
            double скор = 0.0;
            for (int k5 = 0; k5 < n; ++k5) {
                откл = Math.max(откл, Math.hypot(по[0][k5] - т[0][k5], по[1][k5] - т[1][k5]));
                скор = Math.max(скор, Math.hypot(ф.x[k5] - ф.хп[k5], ф.y[k5] - ф.уп[k5]));
            }
            ф.держали = схвачен;
            if (!схвачен && откл < 0.1 && скор < 0.02) {
                ф.x = т[0];
                ф.y = т[1];
                ф.хп = (double[])т[0].clone();
                ф.уп = (double[])т[1].clone();
                ф.покой = true;
                ф.размах = 0.0;
                continue;
            }
            ф.покой = false;
            if (!(dt > 0.0)) continue;
            double v = Math.hypot(ф.x[с] - ф.хп[с], ф.y[с] - ф.уп[с]) / dt;
            double H = Math.max(0.0, т[1][с] - ф.y[с]) + v * v / 2000.0;
            ф.размах = Math.sqrt(2.0 * R * H);
        }
    }

    private void рисоватьФонари(DrawContext g, double X, double Y, double w, double h) {
        Место[] места = MineScreen.местаФонарей(X, Y, w, h);
        for (int i = 0; i < 4; ++i) {
            Место м = места[i];
            if (м == null) continue;
            double[] с = MineScreen.стеклоФонаря(м, this.фонари[i]);
            MineScreen.свет(g, СВЕТ, с[0] - 26.0, с[1] - 26.0, с[0] + 26.0, с[1] + 26.0);
            MineScreen.свет(g, ЯДРО, с[0] - 9.0, с[1] - 9.0, с[0] + 9.0, с[1] + 9.0);
        }
        MatrixStack pose = g.getMatrices();
        for (int i = 0; i < 4; ++i) {
            Место м = места[i];
            if (м == null) continue;
            Фонарь ф = this.фонари[i];
            if (м.крюк() != null) {
                MineScreen.целиком(g, м.крюк(), this.пкс(м.кx()), this.пкс(м.кy()), 11, 8);
            }
            if (ф.x == null || ф.покой || ф.x.length != м.звенья().length) {
                if (м.цепь() > 0) {
                    MineScreen.целиком(g, ЦЕПЬ, this.пкс(м.px() - 3.0), this.пкс(м.py()), 6, 12);
                }
                MineScreen.целиком(g, ФОНАРЬ, this.пкс(м.px() - 16.0), this.пкс(м.py() + (double)м.цепь() - 2.0), 32, 32);
                continue;
            }
            double[] углы = MineScreen.углыФонаря(м, ф);
            double x = м.px();
            double y = м.py();
            for (int k = 0; k < м.звенья().length; ++k) {
                Звено з = м.звенья()[k];
                pose.push();
                pose.translate(x, y, 0.0);
                pose.multiply(RotationAxis.POSITIVE_Z.rotation((float)(-углы[k])));
                MineScreen.картинка(g, з.tex(), з.ox(), з.oy(), з.w(), з.h(), 0, 0, з.w(), з.h(), з.w(), з.h());
                pose.pop();
                x += з.L() * Math.sin(углы[k]);
                y += з.L() * Math.cos(углы[k]);
            }
        }
    }

    private int фонарьПодМышью() {
        if (this.откр != -1L || this.отпир != null) {
            return -1;
        }
        Место[] места = MineScreen.местаФонарей(0.0, 0.0, 376.0, 250.0);
        for (int i = 0; i < 4; ++i) {
            double[] с;
            Место м = места[i];
            if (м == null || !(Math.hypot(this.мышьX + 0.5 - (с = MineScreen.стеклоФонаря(м, this.фонари[i]))[0], this.мышьY + 0.5 - с[1]) <= 11.0)) continue;
            return i;
        }
        return -1;
    }

    private List<String> перенос(String текст) {
        ArrayList<String> вышло = new ArrayList<String>();
        String т = "";
        for (String слово : текст.split(" ")) {
            String н;
            String string = н = т.isEmpty() ? слово : т + " " + слово;
            if (т.isEmpty() || this.textRenderer.getWidth(н) <= 190) {
                т = н;
                continue;
            }
            вышло.add(т);
            т = слово;
        }
        if (!т.isEmpty()) {
            вышло.add(т);
        }
        return вышло;
    }

    private List<FightScreen.Строка> строки(Узел n) {
        Вид в;
        ArrayList<FightScreen.Строка> стр = new ArrayList<FightScreen.Строка>();
        стр.add(new FightScreen.Строка(n.имя(), 0xFFFFFF));
        for (String string : this.перенос(n.шутка())) {
            стр.add(new FightScreen.Строка(string, 0xAAAAAA));
        }
        for (String string : this.перенос(n.даёт())) {
            стр.add(new FightScreen.Строка(string, 0x55FFFF));
        }
        if ((в = this.вид(n)) == Вид.ЕСТЬ || this.взятие != null && this.взятие.n == n) {
            стр.add(new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.taken"), 0x55FF55));
        } else if (MineScreen.кирка(n)) {
            стр.add(new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.opens_on_its_own_in_the_mine_with_you"), 0x8A8A8A));
        } else if (MineProgress.скоро(n.id())) {
            стр.add(new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.soon"), 0x8A8A8A));
        } else if (в == Вид.МОЖНО) {
            FightScreen.Строка строка = new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.can_take_need_a_point"), 0xFFAA00);
            строка.хвост = "твое";
            строка.хвост2 = ". Нагибайся";
            стр.add(строка);
        } else {
            Узел узел;
            if (this.заСтенкой(n.ст())) {
                стр.add(new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.unlocks_later"), 0x8A8A8A));
            }
            if ((узел = MineScreen.предыдущий(n)) != null && !MineProgress.взят(узел.id())) {
                стр.add(new FightScreen.Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.skill_required") + узел.имя() + net.donila.friend.talk.Язык.т("»"), 0x8A8A8A));
            }
        }
        return стр;
    }

    private int ширина(FightScreen.Строка s) {
        int w = this.textRenderer.getWidth(s.t);
        if (s.хвост != null && s.шире > 0.0) {
            w += (int)Math.round((double)(4 + this.textRenderer.getWidth(s.хвост)) * s.шире);
        }
        if (s.хвост2 != null && s.шире2 > 0.0) {
            w += (int)Math.round((double)(this.textRenderer.getWidth(s.хвост2) + 4 + FightScreen.КАРТИНКА_Ш) * s.шире2);
        }
        return w;
    }

    private void подсказка(DrawContext g, Узел n, long now, float справа, float сверху) {
        List<FightScreen.Строка> строки = this.строки(n);
        double τ = this.подсказкаС < 0L ? -1.0 : (double)(now - this.подсказкаС) - 6000.0;
        for (FightScreen.Строка строка : строки) {
            if (строка.хвост == null) continue;
            строка.шире = MineScreen.зажать(τ / 300.0, 0.0, 1.0);
            строка.хвостА = MineScreen.плавно(MineScreen.зажать((τ - 300.0) / 2500.0, 0.0, 1.0));
            double τ2 = τ - 7800.0;
            строка.шире2 = MineScreen.зажать(τ2 / 300.0, 0.0, 1.0);
            строка.хвост2А = MineScreen.плавно(MineScreen.зажать((τ2 - 300.0) / 2500.0, 0.0, 1.0));
        }
        int w = 0;
        for (FightScreen.Строка s : строки) {
            w = Math.max(w, this.ширина(s));
        }
        int n2 = строки.size() == 1 ? 8 : строки.size() * 10;
        int cx = (int)n.cx();
        int cy = (int)n.cy();
        boolean вниз = (float)(cy - 12 - n2 - 4) < сверху + 4.0f;
        int ay = вниз ? cy + 12 : cy - 12;
        boolean вправо = (float)(cx + 12 + w + 8) <= справа;
        int ox = вправо ? cx + 12 : cx - 12;
        int x = вправо ? ox + 4 : ox - w - 4;
        int y = вниз ? ay + 4 : ay - n2 - 4;
        double p = Math.min(1.0, (double)(now - this.подсказкаС) / 160.0);
        double м = Math.max(0.0, MineScreen.сПерелётом(p));
        if (м <= 0.01) {
            return;
        }
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate((float)ox, (float)ay, 700.0f);
        pose.scale((float)м, (float)м, 1.0f);
        pose.translate((float)(-ox), (float)(-ay), 0.0f);
        FightScreen.skillTooltipPanel(g, x, y, w, n2 + 2);
        int yy = y;
        for (int i = 0; i < строки.size(); ++i) {
            FightScreen.Строка s = строки.get(i);
            int c = 0xFF000000 | s.c;
            this.текст(g, s.t, x, yy, c, true);
            if (s.хвост != null) {
                this.текст(g, s.хвост, x + this.textRenderer.getWidth(s.t) + 4, yy, MineScreen.сАльфой(c, s.хвостА), true);
            }
            if (s.хвост2 != null && s.хвост2А > 0.0) {
                int x2 = x + this.textRenderer.getWidth(s.t) + 4 + this.textRenderer.getWidth(s.хвост);
                this.текст(g, s.хвост2, x2, yy, MineScreen.сАльфой(c, s.хвост2А), true);
                MineScreen.цвет(1.0, 1.0, 1.0, s.хвост2А);
                MineScreen.картинка(g, ТРОЛЛЬ, x2 + this.textRenderer.getWidth(s.хвост2) + 4, (double)(yy + 4) - 6.0, FightScreen.КАРТИНКА_Ш, 12.0, 0, 0, 68, 64, 68, 64);
                MineScreen.сброситьЦвет();
            }
            yy += 10 + (i == 0 ? 2 : 0);
        }
        pose.pop();
    }

    static {
        for (int i = 0; i < 4; ++i) {
            ОСКОЛКИ_СТЕНОК.add(MineScreen.осколки(4, 7 + 13 * i));
            ОСКОЛКИ_УЗЛА.add(MineScreen.осколки(2, 101 + 17 * i));
        }
        ЗВЕНЬЯ_ВЕРХ = new Звено[]{new Звено(8.0, 1.0, РУЧКА, 32, 10, -16, -2), new Звено(10.0, 4.0, КОРПУС, 32, 22, -16, 0)};
        ЗВЕНЬЯ_БОК = new Звено[]{new Звено(8.0, 1.0, ЗВЕНО, 6, 8, -3, 0), new Звено(4.0, 1.0, РЕБРО, 6, 4, -3, 0), new Звено(8.0, 1.0, РУЧКА, 32, 10, -16, -2), new Звено(10.0, 2.0, КОРПУС, 32, 22, -16, 0)};
    }

    @Environment(value=EnvType.CLIENT)
    record Узел(String id, int ряд, int ст, String значок, int sx, int sy, float рукX, float рукY, List<Веер> веер, String нужен, String имя, String шутка, String даёт) {
        public String имя() {
            return net.donila.friend.talk.Язык.т(this.имя);
        }

        public String шутка() {
            return net.donila.friend.talk.Язык.т(this.шутка);
        }

        public String даёт() {
            return net.donila.friend.talk.Язык.т(this.даёт);
        }

        float cx() {
            return (float)(13 + this.ст * 70) - 35.0f;
        }

        float cy() {
            return 75.0f + (float)(this.ряд * 46);
        }
    }

    @Environment(value=EnvType.CLIENT)
    private static final class Взятие {
        final Узел n;
        final long t0;
        boolean вспыхнул;
        final Set<String> было = new HashSet<String>();
        final List<Искра> искры;

        Взятие(Узел n, long t0) {
            this.n = n;
            this.t0 = t0;
            this.искры = MineScreen.искры(n);
        }
    }

    @Environment(value=EnvType.CLIENT)
    static enum Вид {
        ЕСТЬ,
        МОЖНО,
        НЕТ;

    }

    @Environment(value=EnvType.CLIENT)
    private record Осколок(int u, int v, double x0, double y0, double vx, double vy) {
    }

    @Environment(value=EnvType.CLIENT)
    private record Искра(double x0, double y0, double vx, double vy, double жизнь, int р, int цв) {
    }

    @Environment(value=EnvType.CLIENT)
    private static final class Фонарь {
        double[] x;
        double[] y;
        double[] хп;
        double[] уп;
        double x0;
        double y0;
        double размах;
        double смX;
        double смY;
        boolean покой = true;
        boolean держали;
        boolean смещение;

        private Фонарь() {
        }
    }

    @Environment(value=EnvType.CLIENT)
    private static final class Отпир {
        final int с;
        final List<Ломается> ломаются;
        long t0 = -1L;
        final Set<String> было = new HashSet<String>();

        Отпир(int с, List<Ломается> ломаются) {
            this.с = с;
            this.ломаются = ломаются;
        }
    }

    @Environment(value=EnvType.CLIENT)
    private static final class Ход {
        int цель;
        double от;
        double v;
        long t0;
        boolean идёт;

        private Ход() {
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record Ломается(Узел n, double t) {
    }

    @Environment(value=EnvType.CLIENT)
    private record Связь(Узел a, Узел b, List<int[]> точки) {
    }

    @Environment(value=EnvType.CLIENT)
    record Веер(String значок, float угол) {
    }

    @Environment(value=EnvType.CLIENT)
    private record Место(double px, double py, int цепь, Звено[] звенья, int хватЗа, Identifier крюк, double кx, double кy) {
    }

    @Environment(value=EnvType.CLIENT)
    private record Звено(double L, double m, Identifier tex, int w, int h, int ox, int oy) {
    }
}

