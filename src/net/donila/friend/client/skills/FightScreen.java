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
import net.donila.friend.client.skills.SkillSounds;
import net.donila.friend.client.skills.SkillsScreen;
import net.donila.friend.skills.FightProgress;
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
public class FightScreen
extends Screen {
    // Draw directly, not through the vanilla tooltip atlas (resource packs can remove it).
    static void skillTooltipPanel(DrawContext g, int x, int y, int w, int h) {
        int l = x - 5, t = y - 5, r = x + w + 5, b = y + h + 5;
        g.fill(l + 2, t + 2, r + 2, b + 2, 0x85000000);
        g.fill(l, t, r, b, 0xFF17171A);
        g.fill(l, t, r, t + 1, 0xFF77716A);
        g.fill(l, t, l + 1, b, 0xFF77716A);
        g.fill(l, b - 1, r, b, 0xFF373335);
        g.fill(r - 1, t, r, b, 0xFF373335);
        g.fill(l + 2, t + 2, r - 2, t + 3, 0xFF54483C);
        g.fill(l + 2, b - 3, r - 2, b - 2, 0xFF54483C);
        for (int cx : new int[]{l, r - 2}) for (int cy : new int[]{t, b - 2})
            g.fill(cx, cy, cx + 2, cy + 2, 0xFFB49B66);
        g.draw();
    }

    static final int ОШ = 370;
    static final int ОВ = FightSceneMotion.HEIGHT;
    static final int F = 9;
    static final int ШП = 40;
    static final int КОЛ = 70;
    static final int ШАГ = 46;
    static final int IW = 352;
    static final int IH = 226;
    static final int ЗАПАС = 128;
    static final int ВЕРХ = 49;
    static final int ДХ = 10;
    static final int НИЗ = 235;
    static final int ТАБЛ_Ш = 72;
    static final int ТАБЛ_В = 26;
    static final int УГОЛОК = 26;
    static final int СЖАТО = 14;
    static final int ЦЕПЬ_ПОДНЯТА = 16;
    static final float CX = 185.0f;
    static final float CY = 122.0f;
    private static final Map<String, Identifier> КАРТИНКИ = new HashMap<String, Identifier>();
    static final Identifier РАМКА = FightScreen.т("frame");
    static final Identifier РАМКА_ШИРЕ = FightScreen.т("frame_wide");
    static final Identifier ТАБЛ = FightScreen.т("plaque");
    static final Identifier ТАБЛ_БУКВЫ = FightScreen.т("plaque_letters");
    static final Identifier ТАБЛ_ТЕНЬ = FightScreen.т("plaque_shadow");
    static final Identifier ШАПКА = FightScreen.т("header");
    static final Identifier СТУПЕНИ = FightScreen.т("steps");
    static final Identifier ТЕНЬ_ОКНА = FightScreen.т("window_shadow");
    static final Identifier ЦЕПЬ = FightScreen.т("chain");
    static final Identifier ТРОЛЛЬ = FightScreen.т("troll");
    static final Identifier ЗАТЕМНЕНИЕ = FightScreen.т("backdrop");
    static final Identifier ЗАМОК_НОЛЬ = FightScreen.т("lock_wall_0");
    private static final Identifier[] УГОЛКИ = new Identifier[]{FightScreen.т("corner_tl"), FightScreen.т("corner_tr"), FightScreen.т("corner_bl"), FightScreen.т("corner_br")};
    private static final Identifier ЗАМОК = Identifier.ofVanilla((String)"container/cartography_table/locked");
    private static final Identifier ТЕНЬ_КРУЖКА = McFriend.id("skills/branch_shadow");
    private static final Identifier ОПЫТ_ФОН = Identifier.ofVanilla((String)"hud/experience_bar_background");
    private static final Identifier ОПЫТ = Identifier.ofVanilla((String)"hud/experience_bar_progress");
    static final List<Узел> УЗЛЫ = List.of(FightScreen.меч("м1", 1, "wooden_sword", List.of(), "mcfriend.skill_text.wooden_sword", "mcfriend.skill_text.borya_is_already_a_grown_cat_it_s_time_he_learned_to_use_a_sword_a_toy_o", "mcfriend.skill_text.borya_will_learn_to_use_a_wooden_sword"), FightScreen.меч("м2", 2, "stone_sword", List.of(), "mcfriend.skill_text.stone_sword", "mcfriend.skill_text.wooden_was_for_practice_stone_is_heavier_and_hits_harder_time_to_fight_f", "mcfriend.skill_text.borya_will_learn_to_use_a_stone_sword"), FightScreen.меч("м3", 3, "iron_sword", List.of(new Веер("golden_sword", -32.0f)), "mcfriend.skill_text.iron_and_gold_sword", "mcfriend.skill_text.real_weapons_iron_is_reliable_gold_is_pretty_but_breaks_fast_borya_will_", "mcfriend.skill_text.borya_will_learn_to_use_iron_and_gold_swords"), FightScreen.меч("м4", 4, "diamond_sword", List.of(), "mcfriend.skill_text.diamond_sword", "mcfriend.skill_text.sharp_durable_and_very_expensive_borya_will_polish_it_every_evening_to_m", "mcfriend.skill_text.borya_will_learn_to_use_a_diamond_sword"), FightScreen.меч("м5", 5, "netherite_sword", List.of(), "mcfriend.skill_text.netherite_sword", "mcfriend.skill_text.the_toughest_sword_in_the_world_even_lava_can_t_take_it_borya_could_neve", "mcfriend.skill_text.borya_will_learn_to_use_a_netherite_sword"), FightScreen.броня("б1", 1, "leather_chestplate", List.of(new Веер("chainmail_chestplate", 30.0f)), "mcfriend.skill_text.leather_and_chainmail_armor", "mcfriend.skill_text.borya_s_first_armor_leather_is_soft_and_warm_chainmail_jingles_with_ever", "mcfriend.skill_text.borya_will_learn_to_wear_leather_and_chainmail_armor"), FightScreen.броня("б2", 2, "iron_chestplate", List.of(new Веер("golden_chestplate", 30.0f)), "mcfriend.skill_text.iron_and_gold_armor", "mcfriend.skill_text.armor_fit_for_a_true_warrior_gold_is_mostly_for_show_though", "mcfriend.skill_text.borya_will_learn_to_wear_iron_and_gold_armor"), FightScreen.броня("б3", 3, "diamond_chestplate", List.of(), "mcfriend.skill_text.diamond_armor", "mcfriend.skill_text.tough_and_stylish_mobs_will_have_to_try_really_hard_to_hurt_borya_now", "mcfriend.skill_text.borya_will_learn_to_wear_diamond_armor"), FightScreen.броня("б4", 4, "netherite_chestplate", List.of(), "mcfriend.skill_text.netherite_armor", "mcfriend.skill_text.the_toughest_armor_in_the_world_borya_could_never_craft_this_himself_onl", "mcfriend.skill_text.borya_will_learn_to_wear_netherite_armor"), new Узел("лук", 2, 2, "bow", false, -1, -1, 0.0f, 13.0f, List.of(), 32, null, "mcfriend.skill_text.bow", "mcfriend.skill_text.strike_enemies_from_afar_without_getting_close_a_dream_come_true_for_bor", "mcfriend.skill_text.borya_will_learn_to_shoot_a_bow"), new Узел("скелеты", 2, 3, "skeleton", true, 0, 0, 0.0f, 13.0f, List.of(), 32, null, "mcfriend.skill_text.skeletons", "mcfriend.skill_text.skeletons_aim_all_night_but_can_t_hit_a_thing_borya_almost_feels_bad_for", "mcfriend.skill_text.borya_will_learn_to_dodge_arrows"), new Узел("крипер", 2, 4, "creeper", true, 0, 0, 0.0f, 13.0f, List.of(), 32, null, "mcfriend.skill_text.creeper", "mcfriend.skill_text.borya_still_fears_the_creeper_but_he_invented_his_own_technique_to_defea", "mcfriend.skill_text.borya_will_learn_to_defeat_creepers"), new Узел("арбалет", 2, 5, "bow", false, -1, -1, 0.0f, 13.0f, List.of(), 32, "лук", "mcfriend.skill_text.crossbow", "mcfriend.skill_text.borya_and_a_crossbow_it_s_almost_a_bow_just_clicky_give_him_a_crossbow_h", "mcfriend.skill_text.borya_will_learn_to_shoot_a_crossbow"), new Узел("меткость", 3, 5, "bow", false, -1, -1, 0.0f, 13.0f, List.of(), 32, "лук", "mcfriend.skill_text.accuracy", "mcfriend.skill_text.borya_aims_for_a_long_time_and_almost_never_misses_arrows_fly_farther_an", "mcfriend.skill_text.borya_will_deal_more_damage_with_bow_and_crossbow"), new Узел("размах", 3, 2, "sword_sweep", false, 0, 0, -11.0f, 13.0f, List.of(), 32, "м1", "mcfriend.skill_text.sweeping_edge", "mcfriend.skill_text.why_hit_one_by_one_when_you_can_hit_them_all_zombies_that_came_in_a_hord", "mcfriend.skill_text.borya_will_learn_to_cleave_hitting_all_nearby_mobs"), new Узел("щит", 3, 3, "shield", false, 0, 0, 0.0f, 13.0f, List.of(), 32, null, "mcfriend.skill_text.shield", "mcfriend.skill_text.arrows_and_zombie_hits_now_go_to_the_shield_and_borya_behind_it_is_safe_", "mcfriend.skill_text.borya_will_learn_to_block_with_a_shield"), new Узел("прыжок", 3, 4, "sword_jump", false, 0, 0, 0.0f, 13.0f, List.of(), 48, null, "mcfriend.skill_text.jump_attack", "mcfriend.skill_text.borya_s_secret_technique_jump_wind_up_and_strike_from_above_don_t_tell_a", "mcfriend.skill_text.borya_will_learn_to_attack_while_jumping_such_an_attack_is_stronger_than"), new Узел("булава", 1, 5, "mace", false, 0, 0, -11.0f, 13.0f, List.of(), 32, "м5", "mcfriend.skill_text.mace", "mcfriend.skill_text.hammer_sledgehammer_call_it_what_you_want_borya_will_swing_it_overhead_a", "mcfriend.skill_text.borya_will_learn_to_fight_with_a_mace_a_strike_from_height_deals_more_da"));
    private static final Set<Integer> БЕЗ_СВЯЗЕЙ = Set.of(Integer.valueOf(2), Integer.valueOf(3));
    private final Set<Integer> показСтенки = new HashSet<Integer>();
    private final Set<String> показУзлы = new HashSet<String>();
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
    static final double ДОЛЯ_Ш = 0.6;
    static final double ДОЛЯ_В = 0.75;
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
    static final String ПАСХАЛКА = "твое";
    static final String ПАСХАЛКА2 = ". Нагибайся";
    static final double ПАСХАЛКА_С = 6000.0;
    static final double ПАСХАЛКА_ШИРЕ = 300.0;
    static final double ПАСХАЛКА_МС = 2500.0;
    static final double ПАСХАЛКА2_С = 5000.0;
    static final double ПАСХАЛКА_НАЧАЛО2 = 7800.0;
    static final int КАРТИНКА_В = 12;
    static final int КАРТИНКА_Ш;
    private static final int ПЕРЕНОС = 190;

    private static Identifier т(String имя) {
        return КАРТИНКИ.computeIfAbsent(имя, и -> McFriend.id("textures/gui/skills/fight/" + и + ".png"));
    }

    private static Узел меч(String id, int ст, String значок, List<Веер> веер, String имя, String шутка, String даёт) {
        return new Узел(id, 0, ст, значок, false, 0, 0, -11.0f, 13.0f, веер, 32, null, имя, шутка, даёт);
    }

    private static Узел броня(String id, int ст, String значок, List<Веер> веер, String имя, String шутка, String даёт) {
        return new Узел(id, 1, ст, значок, false, 0, 0, 0.0f, 13.0f, веер, 32, null, имя, шутка, даёт);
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
            return FightScreen.узел(n.нужен());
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
        Узел п = FightScreen.предыдущий(n);
        return п == null || FightProgress.взят(п.id());
    }

    private static int взятоДо(int ст) {
        int k = 0;
        for (Узел n : УЗЛЫ) {
            if (n.ст() > ст || !FightProgress.взят(n.id())) continue;
            ++k;
        }
        return k;
    }

    private static int осталось(int после) {
        return Math.max(0, FightProgress.НУЖНО[после - 1] - FightScreen.взятоДо(после));
    }

    private static boolean стенкаОткрыта(int после) {
        return FightScreen.осталось(после) == 0;
    }

    private static boolean доступен(Узел n) {
        if (FightProgress.взят(n.id())) {
            return false;
        }
        for (int с = 1; с < n.ст(); ++с) {
            if (FightScreen.стенкаОткрыта(с)) continue;
            return false;
        }
        return FightScreen.толькоСтенка(n);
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
        if (FightProgress.взят(n.id())) {
            return Вид.ЕСТЬ;
        }
        return this.показУзлы.contains(n.id()) ? Вид.МОЖНО : Вид.НЕТ;
    }

    private boolean открыт(Узел n) {
        return this.вид(n) != Вид.НЕТ;
    }

    private void запомнитьПоказ() {
        FightProgress.показать(new ArrayList<Integer>(this.показСтенки), new ArrayList<String>(this.показУзлы));
    }

    static double зажать(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    private static double сПерелётом(double t, double c1) {
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    private static double сПерелётом(double t) {
        return FightScreen.сПерелётом(t, 1.70158);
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

    static double качание(double τ, double a, double k, double ω) {
        return a * Math.exp(-k * τ) * (Math.cos(ω * τ) + k / ω * Math.sin(ω * τ));
    }

    private static double ход(double t, double t0, double t1) {
        double p = FightScreen.зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
        return p >= 1.0 ? 1.0 : FightScreen.сПерелётом(p, 1.4);
    }

    private static double[] размерОкна(double t) {
        double ex = FightScreen.ход(t, 0.0, 192.0);
        double ey = FightScreen.ход(t, 128.0, 320.0);
        return new double[]{14.0 + 171.0 * ex, 14.0 + (ОВ / 2.0 - 14.0) * ey};
    }

    private static double началоКружка(int ст, int ряд) {
        return FightSceneMotion.nodeStart(ст, ряд);
    }

    private static double конецОткрытия() {
        double t = Math.max(Math.max(300.0, 320.0), Math.max(670.0, 790.0));
        t = Math.max(t, 530.0);
        for (Узел n : УЗЛЫ) {
            t = Math.max(t, FightScreen.началоКружка(n.ст(), n.ряд()) + 600.0);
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
        double a = FightScreen.зажать(0.45, 0.05, 0.95);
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
        Случай с = new Случай(зерно);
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
        Случай с = new Случай(h);
        int[] ЦВ = new int[]{-1, -7859, -3168};
        ArrayList<Искра> out = new ArrayList<Искра>();
        for (int i = 0; i < 12; ++i) {
            double у = (-200.0 + 220.0 * ((double)i + с.next()) / 12.0) * Math.PI / 180.0;
            double ск = 55.0 + 50.0 * с.next();
            out.add(new Искра(13.0 * Math.cos(у), 13.0 * Math.sin(у), Math.cos(у) * ск, Math.sin(у) * ск - 50.0 - 60.0 * с.next(), 520.0 + 240.0 * с.next(), с.next() < 0.7 ? 2 : 1, ЦВ[i % 3]));
        }
        return out;
    }

    public FightScreen(SkillsScreen родитель) {
        super((Text)Text.literal((String)net.donila.friend.talk.Язык.ui("mcfriend.ui.combat")));
        this.родитель = родитель;
        List<Integer> с = FightProgress.показСтенки();
        List<String> у = FightProgress.показУзлы();
        if (с == null || у == null) {
            for (int i = 1; i <= 4; ++i) {
                if (!FightScreen.стенкаОткрыта(i)) continue;
                this.показСтенки.add(i);
            }
            for (Узел n : УЗЛЫ) {
                if (!FightScreen.доступен(n)) continue;
                this.показУзлы.add(n.id());
            }
            this.запомнитьПоказ();
        } else {
            this.показСтенки.addAll(с);
            this.показУзлы.addAll(у);
        }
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
            if (!FightScreen.стенкаОткрыта(i)) continue;
            this.показСтенки.add(i);
        }
        for (Узел n : УЗЛЫ) {
            if (!FightScreen.доступен(n) && !FightProgress.взят(n.id())) continue;
            this.показУзлы.add(n.id());
        }
        this.отпир = null;
        this.запомнитьПоказ();
    }

    static int пикселейНаТочку(Window окно, int ш, int в) {
        return (int)Math.max(1.0, Math.floor(Math.min(0.6 * (double)окно.getFramebufferWidth() / (double)ш, 0.75 * (double)окно.getFramebufferHeight() / (double)в)));
    }

    private void раскладка() {
        Window окно = this.client.getWindow();
        double p = FightSceneMotion.pixelScale(окно.getFramebufferWidth(), окно.getFramebufferHeight());
        double gs = окно.getScaleFactor();
        this.k = (float)((double)p / gs);
        this.x0 = (float)(Math.floor((double)(окно.getFramebufferWidth() - 370 * p) / 2.0) / gs);
        this.y0 = (float)(Math.floor((double)(окно.getFramebufferHeight() - ОВ * p) / 2.0 + (double)(3 * p)) / gs);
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
            х.v = х.цель == 1 ? х.от + (1.0 - х.от) * FightScreen.сПерелётом(t) : х.от * (1.0 - FightScreen.плавно(t));
            х.идёт = t < 1.0;
        }
    }

    private Узел найти() {
        if (this.откр != -1L || this.отпир != null) {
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

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.раскладка();
            this.мышьX = Math.floor((mouseX - (double)this.x0) / (double)this.k);
            this.мышьY = Math.floor((mouseY - (double)this.y0) / (double)this.k);
            Узел n = this.найти();
            if (n != null) {
                this.взять(n);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void взять(Узел n) {
        if (this.откр != -1L || this.отпир != null || this.взятие != null || this.вид(n) != Вид.МОЖНО) {
            return;
        }
        ClientSkillSync.purchase("fight", n.id(), accepted -> {
            if (!accepted) {
                FightScreen.з((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.35, 0.7);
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
            if (!this.закрыта(i) || !FightScreen.стенкаОткрыта(i)) continue;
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
            // пересоздаст отпир — анимация открытия будет идти вечно.
            кто.removeIf(n -> !FightScreen.доступен(n) && !FightProgress.взят(n.id()));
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
        if (о.с > 0 && FightScreen.стенкаОткрыта(о.с)) {
            this.показСтенки.add(о.с);
        }
        for (Ломается л : о.ломаются) {
            if (!FightScreen.доступен(л.n()) && !FightProgress.взят(л.n().id())) continue;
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
        FightScreen.з((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.15, 1.6 * FightScreen.разброс(0.05));
    }

    private void звукиОткрытия(double t) {
        FightScreen.раз(this.былоОткр, "уголки", 0.0, t, () -> FightScreen.з(SoundEvents.BLOCK_VAULT_OPEN_SHUTTER, 0.25, 1.0));
        FightScreen.раз(this.былоОткр, "табличка", 250.0, t, () -> FightScreen.з(SoundEvents.ENTITY_ITEM_PICKUP, 0.15, 0.8));
        for (int i = 0; i < 5; ++i) {
            int ii = i;
            FightScreen.раз(this.былоОткр, "кружки" + i, 420.0 + (double)i * 80.0, t, () -> FightScreen.з(SoundEvents.ENTITY_ITEM_PICKUP, 0.05, 1.0 + 0.1 * (double)ii));
        }
    }

    private void звукиОтпирания(double тз) {
        Отпир о = this.отпир;
        if (о.с > 0) {
            FightScreen.раз(о.было, "тряска", 0.0, тз, () -> FightScreen.з((SoundEvent)SoundEvents.ITEM_ARMOR_EQUIP_CHAIN.value(), 0.25, FightScreen.разброс(0.05)));
            FightScreen.раз(о.было, "поломка", 450.0, тз, () -> FightScreen.з(SoundEvents.ENTITY_ITEM_BREAK, 0.25, 0.9));
            FightScreen.раз(о.было, "цепь", 530.0, тз, () -> FightScreen.з(SoundEvents.BLOCK_VAULT_OPEN_SHUTTER, 0.25, 1.0));
        }
        for (int j = 0; j < о.ломаются.size(); ++j) {
            Ломается л = о.ломаются.get(j);
            int jj = j;
            FightScreen.раз(о.было, "узел-тряска" + j, л.t(), тз, () -> FightScreen.з((SoundEvent)SoundEvents.ITEM_ARMOR_EQUIP_CHAIN.value(), 0.125, 1.25));
            FightScreen.раз(о.было, "узел-ломка" + j, л.t() + 250.0, тз, () -> FightScreen.з(SoundEvents.ENTITY_ITEM_BREAK, 0.15, 1.15 + 0.1 * (double)jj));
        }
    }

    private void звукиВзятия(double т) {
        Взятие в = this.взятие;
        FightScreen.раз(в.было, "взял", 0.0, т, () -> FightScreen.з(SoundEvents.BLOCK_SMITHING_TABLE_USE, 0.4, FightScreen.разброс(0.05)));
        FightScreen.раз(в.было, "очко", 30.0, т, () -> FightScreen.з(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.22, 1.1));
    }

    private void часы(long now) {
        if (this.откр == Long.MIN_VALUE) {
            this.откр = now;
        }
        if (this.откр != -1L) {
            double t = now - this.откр;
            this.звукиОткрытия(t);
            if (t >= FightScreen.конецОткрытия()) {
                this.откр = -1L;
                this.следующее();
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
        this.мышьX = Math.floor(((float)mouseX - this.x0) / this.k);
        this.мышьY = Math.floor(((float)mouseY - this.y0) / this.k);
        this.часы(now);
        double t = this.откр == -1L ? Double.POSITIVE_INFINITY : (double)(now - this.откр);
        double тз = this.отпир != null && this.отпир.t0 >= 0L ? (double)(now - this.отпир.t0) : -1.0;
        double аф = Double.isInfinite(t) ? 1.0 : FightScreen.плавно(FightScreen.зажать(t / 300.0, 0.0, 1.0));
        this.фон(context, delta, аф);
        MatrixStack pose = context.getMatrices();
        pose.push();
        pose.translate(this.x0, this.y0, 0.0f);
        pose.scale(this.k, this.k, 1.0f);
        this.сцена(context, t, тз, now);
        if (Double.isInfinite(t) && this.отпир == null && this.под != null) {
            this.подсказка(context, this.под, now, ((float)this.width - this.x0) / this.k);
        }
        pose.pop();
        FightScreen.сброситьЦвет();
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
        FightScreen.картинка(g, ЗАТЕМНЕНИЕ, 0.0, 0.0, this.width, this.height, 0, 0, 512, 288, 512, 288);
        if (таять) {
            FightScreen.смешать();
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
        FightScreen.смешать();
        RenderSystem.setShaderTexture((int)0, (Identifier)tex);
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        Matrix4f м = g.getMatrices().peek().getPositionMatrix();
        float a0 = (float)(u0 / (double)tw);
        float a1 = (float)(u1 / (double)tw);
        float b0 = (float)(v0 / (double)th);
        float b1 = (float)(v1 / (double)th);
        BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        bb.vertex(м, (float)x0, (float)y0, 0.0f).texture(a0, b0);
        bb.vertex(м, (float)x0, (float)y1, 0.0f).texture(a0, b1);
        bb.vertex(м, (float)x1, (float)y1, 0.0f).texture(a1, b1);
        bb.vertex(м, (float)x1, (float)y0, 0.0f).texture(a1, b0);
        BufferRenderer.drawWithGlobalProgram((BuiltBuffer)bb.end());
    }

    static void картинка(DrawContext g, Identifier tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
        FightScreen.кусок(g, tex, x, y, x + w, y + h, u, v, u + uw, v + vh, tw, th);
    }

    private static void спрайт(DrawContext g, Identifier s, int x, int y, int w, int h) {
        Sprite sp;
        GuiAtlasManager атлас = MinecraftClient.getInstance().getGuiAtlasManager();
        if (!(атлас.getScaling(sp = атлас.getSprite(s)) instanceof Scaling.Stretch)) {
            FightScreen.смешать();
            g.drawGuiTexture(s, x, y, w, h);
            return;
        }
        double du = (double)((sp.getMaxU() - sp.getMinU()) / (float)sp.getContents().getWidth()) * 0.015625;
        double dv = (double)((sp.getMaxV() - sp.getMinV()) / (float)sp.getContents().getHeight()) * 0.015625;
        FightScreen.кусок(g, sp.getAtlasId(), x, y, x + w, y + h, (double)sp.getMinU() + du, (double)sp.getMinV() + dv, (double)sp.getMaxU() - du, (double)sp.getMaxV() - dv, 1, 1);
    }

    private static void спрайтСлева(DrawContext g, Identifier s, int x, int y, int w, int h, int часть) {
        Sprite sp = MinecraftClient.getInstance().getGuiAtlasManager().getSprite(s);
        double du = (double)((sp.getMaxU() - sp.getMinU()) / (float)sp.getContents().getWidth()) * 0.015625;
        double dv = (double)((sp.getMaxV() - sp.getMinV()) / (float)sp.getContents().getHeight()) * 0.015625;
        double u1 = часть >= w ? (double)sp.getMaxU() - du : (double)(sp.getMinU() + (sp.getMaxU() - sp.getMinU()) * (float)часть / (float)w);
        FightScreen.кусок(g, sp.getAtlasId(), x, y, x + Math.min(часть, w), y + h, (double)sp.getMinU() + du, (double)sp.getMinV() + dv, u1, (double)sp.getMaxV() - dv, 1, 1);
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

    static int сАльфой(int argb, double a) {
        int aa = (int)Math.round((double)(argb >>> 24 & 0xFF) * FightScreen.зажать(a, 0.0, 1.0));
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
        int чёрный = FightScreen.сАльфой(-16777216, a);
        this.текст(g, s, x + 1.0, y, чёрный, false);
        this.текст(g, s, x - 1.0, y, чёрный, false);
        this.текст(g, s, x, y + 1.0, чёрный, false);
        this.текст(g, s, x, y - 1.0, чёрный, false);
        this.текст(g, s, x, y, FightScreen.сАльфой(argb, a), false);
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
            dArray2[0] = 185.0;
            dArray = dArray2;
            dArray2[1] = ОВ / 2.0;
        } else {
            dArray = FightScreen.размерОкна(t);
        }
        double[] пол = dArray;
        double X = 185.0 - пол[0];
        double Y = ОВ / 2.0 - пол[1];
        double w = 2.0 * пол[0];
        double h = 2.0 * пол[1];
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(185.0f, ОВ / 2.0f, 0.0f);
        pose.scale((float)(пол[0] / 185.0), (float)(пол[1] / (ОВ / 2.0)), 1.0f);
        FightScreen.картинка(g, ТЕНЬ_ОКНА, -205.0, -ОВ / 2.0 - 20, 410.0, ОВ + 40.0, 0, 0, 820, 568, 820, 568);
        pose.pop();
        double вx = X + 9.0;
        double вy = Y + 9.0;
        double вw = w - 18.0;
        double вh = h - 18.0;
        if (вw > 0.0 && вh > 0.0) {
            FightScreen.заливка(g, this.пкс(вx), this.пкс(вy), this.пкс(вx + вw), this.пкс(вy + вh), -15856624);
            this.ножницы(g, вx, вy, вx + вw, вy + вh);
            g.draw();
            FightWindowArt.header(g);
            FightWindowArt.treeBackdrop(g);
            FightWindowArt.arenaBackdrop(g, this.textRenderer, now);
            for (int col = 1; col <= 5; col++) {
                int owned = 0;
                int purchasing = -1;
                double purchase = 1;
                for (Узел n : УЗЛЫ) {
                    if (n.ст() != col || !FightProgress.взят(n.id())) continue;
                    owned |= 1 << n.ряд();
                    if (this.взятие != null && this.взятие.n == n) {
                        purchasing = n.ряд();
                        purchase = FightSceneMotion.purchaseProgress(now - this.взятие.t0);
                    }
                }
                double reveal = открыто ? 1 : FightScreen.плавно(FightScreen.зажать(
                        (t - 330.0 - (col - 1) * 70.0) / 400.0, 0.0, 1.0));
                if (reveal > 0) {
                    int cx = FightSceneMotion.center(col);
                    this.ножницы(g, cx - FightSceneMotion.HALF_STAGE, FightSceneMotion.SCENE_TOP,
                            cx + FightSceneMotion.HALF_STAGE, FightSceneMotion.CAPTION_TOP);
                    try {
                        FightWindowArt.stage(g, col, owned, purchasing, purchase, reveal, now);
                    } finally {
                        this.безНожниц(g);
                    }
                    FightWindowArt.caption(g, this.textRenderer, col, owned);
                }
            }
            g.draw();
            this.безНожниц(g);
        }
        FightWindowArt.frame(g, (int)Math.round(X), (int)Math.round(Y),
                (int)Math.round(X + w), (int)Math.round(Y + h));
        g.draw();
        double ао = FightScreen.плавно(FightScreen.зажать((t - 330.0) / 200.0, 0.0, 1.0));
        if (ао > 0.0) {
            this.опыт(g, ао);
        }
        this.связи(g, t);
        ArrayList<Узел> видны = new ArrayList<Узел>();
        HashMap<Узел, double[]> мера = new HashMap<Узел, double[]>();
        for (Узел узел : УЗЛЫ) {
            double м2;
            d = открыто ? 1.0 : FightSceneMotion.nodeProgress(t, узел.ст(), узел.ряд());
            м2 = d <= 0.0 ? 0.0 : (d >= 1.0 ? 1.0 : FightScreen.упруго(d, 1.25, 0.8));
            if (Math.abs(м2 - 1.0) < 0.005) {
                м2 = 1.0;
            }
            if (!(м2 > 0.001)) continue;
            видны.add(узел);
            мера.put(узел, new double[]{м2, FightScreen.зажать(d * 4.0, 0.0, 1.0)});
        }
        Узел берётся = this.взятие != null && открыто ? this.взятие.n : null;
        for (Узел узел : видны) {
            if (узел == берётся) continue;
            double[] ма = (double[])мера.get(узел);
            pose.push();
            pose.translate(узел.cx(), узел.cy() + 2.0f, 0.0f);
            pose.scale((float)ма[0], (float)ма[0], 1.0f);
            FightScreen.цвет(1.0, 1.0, 1.0, ма[1]);
            FightScreen.спрайт(g, ТЕНЬ_КРУЖКА, -26, -26, 52, 52);
            FightScreen.сброситьЦвет();
            pose.pop();
        }
        for (Узел узел : видны) {
            if (узел == берётся) continue;
            double м3 = ((double[])мера.get(узел))[0];
            pose.push();
            pose.translate(узел.cx(), узел.cy(), 0.0f);
            pose.scale((float)м3, (float)м3, 1.0f);
            FightScreen.спрайт(g, this.кольцо(узел, открыто ? FightScreen.рост(this.ход((Узел)узел).v) : 0, false), -24, -24, 48, 48);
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
            } else if (Math.abs(м - 1.0) > 0.005) {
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
        double d4 = pt = открыто ? 1.0 : (t - 250.0) / 420.0;
        if (pt > 0.0) {
            double d5 = м = pt >= 1.0 ? 1.0 : FightScreen.упруго(pt, 1.25, 0.8);
            if (Math.abs(м - 1.0) < 0.005) {
                м = 1.0;
            }
            double тx = 149.0;
            double тy = Y - 7.0;
            if (м == 1.0) {
                this.табличка(g, this.пкс(тx), this.пкс(тy));
            } else if (м > 0.001) {
                pose.push();
                pose.translate(тx + 36.0, тy + 13.0, 0.0);
                pose.scale((float)м, (float)м, 1.0f);
                this.табличка(g, -36.0, -13.0);
                pose.pop();
            }
        }
        if (тз >= 0.0) {
            this.осколкиЗамка(g, тз);
        }
        pose.pop();
    }

    private void табличка(DrawContext g, double x, double y) {
        var pose = g.getMatrices();
        pose.push();
        pose.translate(x, y, 0);
        FightWindowArt.title(g, this.textRenderer);
        pose.pop();
    }

    private void опыт(DrawContext g, double а) {
        int ox = 185;
        int oy = 40;
        FightScreen.цвет(1.0, 1.0, 1.0, а);
        FightScreen.спрайт(g, ОПЫТ_ФОН, ox - 91, oy, 182, 5);
        int пw = (int)Math.floor(182.0f * FightProgress.доля());
        if (пw > 0) {
            FightScreen.спрайтСлева(g, ОПЫТ, ox - 91, oy, 182, 5, пw);
        }
        FightScreen.сброситьЦвет();
        String ур = String.valueOf(FightProgress.уровень());
        this.обвести(g, ур, ox - this.textRenderer.getWidth(ур) / 2 + 1, oy - 9, -8323296, а);
        int очки = FightProgress.очки();
        if (очки > 0) {
            String тк = net.donila.friend.talk.Язык.ui("mcfriend.ui.points") + очки;
            // Separate right-aligned points area: never collide with the experience strip.
            float scale = Math.min(1f, 70f / Math.max(1, this.textRenderer.getWidth(тк)));
            var pose = g.getMatrices();
            pose.push();
            pose.translate(353, 31, 0);
            pose.scale(scale, scale, 1);
            this.текст(g, тк, -this.textRenderer.getWidth(тк), 0,
                    FightScreen.сАльфой(-8323296, а), true);
            pose.pop();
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
                if (b.нужен() != null) continue;
                все.add(new Связь(a, b, FightScreen.точкиПути(new int[][]{{(int)a.cx(), (int)a.cy()}, {(int)b.cx(), (int)b.cy()}})));
            }
        }
        for (Узел n : УЗЛЫ) {
            if (n.нужен() == null) continue;
            Узел a = FightScreen.узел(n.нужен());
            int ax = (int)a.cx();
            int ay = (int)a.cy();
            int bx = (int)n.cx();
            int by = (int)n.cy();
            if (ax == bx) {
                все.add(new Связь(a, n, FightScreen.точкиПути(new int[][]{{ax, ay}, {bx, by}})));
            } else {
                int d = 4;
                int x = ax - 26;
                int вн = by == ay ? 1 : Integer.signum(by - ay);
                все.add(new Связь(a, n, FightScreen.точкиПути(new int[][]{{ax, ay}, {x + d, ay}, {x, ay + вн * d}, {x, by - вн * d}, {x + d, by}, {bx, by}})));
            }
        }
        связиВсе = все;
        return связиВсе;
    }

    private void связи(DrawContext g, double t) {
        boolean открыто = Double.isInfinite(t);
        List<Связь> все = FightScreen.связи();
        int[] сколько = new int[все.size()];
        for (int i = 0; i < все.size(); ++i) {
            Связь с = все.get(i);
            double доля = 1.0;
            if (!открыто) {
                double t0 = FightScreen.началоКружка(с.a().ст(), с.a().ряд()) + 150.0;
                double t1 = FightScreen.началоКружка(с.b().ст(), с.b().ряд()) + 150.0;
                доля = FightScreen.зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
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
                int c = this.открыт(с.a()) && this.открыт(с.b()) ? 0xFFF0C482 : 0xFF917C63;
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

    private void предмет(DrawContext g, String имя, boolean объём, int поле, float рукX, float рукY, double x, double y, double мас, double угол, boolean тёмный, double тень, double a) {
        Identifier tex;
        int ш;
        String тусклый;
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
        pose.translate((double)(-поле) / 2.0 * мас - px, (double)(-поле) / 2.0 * мас - py, 0.0);
        String string = тусклый = тёмный && тень <= 0.0 ? "_dark" : "";
        if (объём) {
            int N = (int)Math.max(1L, Math.min(8L, Math.round(this.п * мас)));
            ш = 32 * N;
            tex = FightScreen.т("icon_" + имя + "_" + N + тусклый);
        } else if (тень > 0.0 && имя.equals("sword_jump")) {
            ш = 192;
            tex = FightScreen.т("icon_sword_jump_shadow");
        } else {
            ш = поле == 48 ? 192 : 128;
            tex = FightScreen.т("icon_" + имя + тусклый);
        }
        if (тень > 0.0 && имя.equals("sword_jump")) {
            FightScreen.цвет(1.0, 1.0, 1.0, тень / 0.6 * a);
        } else if (тень > 0.0) {
            FightScreen.цвет(0.0, 0.0, 0.0, тень * a);
        } else {
            FightScreen.цвет(1.0, 1.0, 1.0, a);
        }
        FightScreen.картинка(g, tex, 0.0, 0.0, (double)поле * мас, (double)поле * мас, 0, 0, ш, ш, ш, ш);
        FightScreen.сброситьЦвет();
        pose.pop();
    }

    private void значокВПокое(DrawContext g, Узел n) {
        boolean тёмный = this.вид(n) != Вид.ЕСТЬ;
        double x = n.cx() + (float)n.sx();
        double y = n.cy() + (float)n.sy();
        this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), x, y + 2.0, 1.0, 0.0, false, 0.6, 1.0);
        this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), x, y, 1.0, 0.0, тёмный, 0.0, 1.0);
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
            this.предмет(g, вр.значок(), false, 32, n.рукX(), n.рукY(), cx, cy + сдв, кт, угол, false, тень, ал);
        }
        this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), cx, cy + сдв, кт, своё * f, false, тень, 1.0);
        for (Веер вр : n.веер()) {
            угол = (double)(пара ? вр.угол() / 2.0f : вр.угол()) * f;
            this.предмет(g, вр.значок(), false, 32, n.рукX(), n.рукY(), cx, cy, к, угол, тёмный, 0.0, ал);
            if (!(свет > 0.0)) continue;
            this.предмет(g, вр.значок(), false, 32, n.рукX(), n.рукY(), cx, cy, к, угол, false, 0.0, ал * свет);
        }
        this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), cx, cy, к, своё * f, тёмный, 0.0, 1.0);
        if (свет > 0.0) {
            this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), cx, cy, к, своё * f, false, 0.0, свет);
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
        FightScreen.цвет(0.0, 0.0, 0.0, 0.7);
        FightScreen.спрайт(g, ЗАМОК, 1, 1, 10, 14);
        FightScreen.сброситьЦвет();
        FightScreen.спрайт(g, ЗАМОК, 0, 0, 10, 14);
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
            double p = FightScreen.плавно(FightScreen.зажать((тз - 750.0) / 400.0, 0.0, 1.0));
            return ТЕМНЕЕ[k] + (ТЕМНЕЕ[k - 1] - ТЕМНЕЕ[k]) * p;
        }
        return ТЕМНЕЕ[k];
    }

    private void завеса(DrawContext g, double t, double тз, double X, double Y, double w, double h) {
        boolean открыто = Double.isInfinite(t);
        double x0 = 9.0;
        double y0 = 9.0;
        double x1 = 361.0;
        double y1 = 235.0;
        if (!открыто) {
            x0 = Math.max(x0, X + 9.0);
            x1 = Math.max(x0, Math.min(x1, X + w - 9.0));
            y0 = Math.max(y0, Y + 9.0);
            y1 = Math.max(y0, Math.min(y1, Y + h - 9.0));
        }
        this.ножницы(g, x0, y0, x1, y1);
        for (int i = 1; i < 5; ++i) {
            double а;
            double тс = this.тусклость(i + 1, тз);
            if (тс <= 0.0) continue;
            double d = а = открыто ? 1.0 : FightScreen.плавно(FightScreen.зажать((t - 330.0 - (double)i * 70.0) / 180.0, 0.0, 1.0));
            if (а <= 0.0) continue;
            int xa = 1 + i * 70;
            int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
            g.fill(9 + xa, 49, 9 + xb, 235, FightScreen.сАльфой(-16251382, тс));
        }
        this.стенки(g, t, тз);
        this.безНожниц(g);
        this.замкиСтенок(g, t, тз);
    }

    private void стенки(DrawContext g, double t, double тз) {
        boolean открыто = Double.isInfinite(t);
        int поднята = 65;
        int вц = (int)Math.ceil(19.5) * 12;
        for (int с = 1; с <= 4; ++с) {
            double вид;
            double конец;
            double а;
            double d = а = открыто ? 1.0 : FightScreen.плавно(FightScreen.зажать((t - 330.0 - (double)с * 70.0) / 180.0, 0.0, 1.0));
            if (а <= 0.0) continue;
            double d2 = конец = this.закрыта(с) ? 235.0 : (double)поднята;
            if (this.отпир != null && тз >= 0.0 && this.отпир.с == с) {
                конец = 235.0 - (double)(235 - поднята) * FightScreen.цепьХод((тз - 530.0) / 900.0);
            }
            if ((вид = конец - 49.0) <= 0.0) continue;
            int шов = 10 + с * 70;
            double ys = 49.0 - ((double)вц - вид) % 12.0;
            for (int тень = 1; тень >= 0; --тень) {
                this.ножницы(g, шов - 3 + тень, 49 + тень, шов + 3 + тень, (double)(49 + тень) + вид);
                if (тень == 1) {
                    FightScreen.цвет(0.0, 0.0, 0.0, 0.5 * а);
                } else {
                    FightScreen.цвет(1.0, 1.0, 1.0, а);
                }
                for (double y = ys; y < 49.0 + вид; y += 12.0) {
                    FightScreen.картинка(g, ЦЕПЬ, шов - 3 + тень, y + (double)тень, 6.0, 12.0, 0, 0, 6, 12, 6, 12);
                }
                FightScreen.сброситьЦвет();
                this.безНожниц(g);
            }
        }
    }

    private void замкиСтенок(DrawContext g, double t, double тз) {
        boolean открыто = Double.isInfinite(t);
        double сер = 142.0;
        MatrixStack pose = g.getMatrices();
        for (int с = 1; с <= 4; ++с) {
            double м;
            double q;
            boolean отпир;
            boolean bl = отпир = this.отпир != null && тз >= 0.0 && this.отпир.с == с;
            if (!this.закрыта(с) && !отпир || отпир && тз >= 450.0) continue;
            double d = q = открыто ? 1.0 : (t - FightScreen.началоКружка(с + 1, 0)) / 600.0;
            м = q <= 0.0 ? 0.0 : (q >= 1.0 ? 1.0 : FightScreen.упруго(q, 1.25, 0.8));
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
            String число = String.valueOf(отпир ? 0 : FightScreen.осталось(с));
            pose.push();
            pose.translate((double)(10 + с * 70) + dx, сер + dy, 0.0);
            pose.scale((float)м, (float)м, 1.0f);
            pose.translate(-10.0f, -14.0f, 0.0f);
            pose.push();
            pose.scale(2.0f, 2.0f, 1.0f);
            FightScreen.цвет(0.0, 0.0, 0.0, 0.48999999999999994);
            FightScreen.спрайт(g, ЗАМОК, 1, 1, 10, 14);
            FightScreen.сброситьЦвет();
            FightScreen.спрайт(g, ЗАМОК, 0, 0, 10, 14);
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
        this.ножницы(g, 9.0, 9.0, 361.0, 235.0);
        if (this.отпир.с > 0) {
            this.груда(g, ОСКОЛКИ_СТЕНОК.get(this.отпир.с - 1), 10 + this.отпир.с * 70, 142.0, (тз - 450.0) / 1000.0, 4, T);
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
        FightScreen.цвет(1.0, 1.0, 1.0, а);
        for (Осколок о : куски) {
            double x = this.пкс(x0 + о.x0() + о.vx() * τ);
            double y = this.пкс(y0 + о.y0() + о.vy() * τ + 450.0 * τ * τ);
            if (кус == 4) {
                FightScreen.картинка(g, ЗАМОК_НОЛЬ, x, y, 4.0, 4.0, о.u(), о.v(), 4, 4, 20, 28);
                continue;
            }
            pose.push();
            pose.translate(x, y, 0.0);
            FightScreen.смешать();
            g.drawGuiTexture(ЗАМОК, 10, 14, о.u(), о.v(), 0, 0, 2, 2);
            pose.pop();
        }
        FightScreen.сброситьЦвет();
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
        int р = FightScreen.рост(f);
        float cx = n.cx();
        float cy = n.cy();
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(cx, cy, 0.0f);
        pose.scale((float)s, (float)s, 1.0f);
        pose.translate(-cx, -cy, 0.0f);
        FightScreen.спрайт(g, ТЕНЬ_КРУЖКА, (int)cx - 26, (int)cy - 24, 52, 52);
        FightScreen.спрайт(g, this.кольцо(n, р, false), (int)cx - 24, (int)cy - 24, 48, 48);
        if (бел > 0.0) {
            FightScreen.цвет(1.0, 1.0, 1.0, бел);
            FightScreen.спрайт(g, this.кольцо(n, р, true), (int)cx - 24, (int)cy - 24, 48, 48);
            FightScreen.сброситьЦвет();
        }
        this.инструменты(g, n, f);
        pose.pop();
        this.ножницы(g, 9.0, 9.0, 361.0, 235.0);
        for (Искра и : this.взятие.искры) {
            if (т > и.жизнь()) continue;
            double τ = т / 1000.0;
            double q = т / и.жизнь();
            double x = this.пкс((double)cx + и.x0() + и.vx() * τ);
            double y = this.пкс((double)cy + и.y0() + и.vy() * τ + 450.0 * τ * τ);
            double а = q < 0.7 ? 1.0 : Math.max(0.0, 1.0 - (q - 0.7) / 0.3);
            FightScreen.заливка(g, x, y, x + (double)и.р(), y + (double)и.р(), FightScreen.сАльфой(и.цв(), а));
        }
        this.безНожниц(g);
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

    private List<Строка> строки(Узел n) {
        ArrayList<Строка> стр = new ArrayList<Строка>();
        стр.add(new Строка(n.имя(), 0xFFFFFF));
        for (String string : this.перенос(n.шутка())) {
            стр.add(new Строка(string, 0xAAAAAA));
        }
        for (String string : this.перенос(n.даёт())) {
            стр.add(new Строка(string, 0x55FFFF));
        }
        Вид в = this.вид(n);
        if (в == Вид.ЕСТЬ || this.взятие != null && this.взятие.n == n) {
            стр.add(new Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.taken"), 0x55FF55));
        } else if (в == Вид.МОЖНО) {
            Строка строка = new Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.can_take_need_a_point"), 0xFFAA00);
            строка.хвост = net.donila.friend.talk.Язык.т(ПАСХАЛКА);
            строка.хвост2 = net.donila.friend.talk.Язык.т(ПАСХАЛКА2);
            стр.add(строка);
        } else {
            Узел узел;
            if (this.заСтенкой(n.ст())) {
                стр.add(new Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.unlocks_later"), 0x8A8A8A));
            }
            if ((узел = FightScreen.предыдущий(n)) != null && !FightProgress.взят(узел.id())) {
                стр.add(new Строка(net.donila.friend.talk.Язык.ui("mcfriend.ui.skill_required") + узел.имя() + net.donila.friend.talk.Язык.т("»"), 0x8A8A8A));
            }
        }
        return стр;
    }

    private int ширина(Строка s) {
        int w = this.textRenderer.getWidth(s.t);
        if (s.хвост != null && s.шире > 0.0) {
            w += (int)Math.round((double)(4 + this.textRenderer.getWidth(s.хвост)) * s.шире);
        }
        if (s.хвост2 != null && s.шире2 > 0.0) {
            w += (int)Math.round((double)(this.textRenderer.getWidth(s.хвост2) + 4 + КАРТИНКА_Ш) * s.шире2);
        }
        return w;
    }

    private void подсказка(DrawContext g, Узел n, long now, float справа) {
        List<Строка> строки = this.строки(n);
        double τ = this.подсказкаС < 0L ? -1.0 : (double)(now - this.подсказкаС) - 6000.0;
        for (Строка строка : строки) {
            if (строка.хвост == null) continue;
            строка.шире = FightScreen.зажать(τ / 300.0, 0.0, 1.0);
            строка.хвостА = FightScreen.плавно(FightScreen.зажать((τ - 300.0) / 2500.0, 0.0, 1.0));
            double τ2 = τ - 7800.0;
            строка.шире2 = FightScreen.зажать(τ2 / 300.0, 0.0, 1.0);
            строка.хвост2А = FightScreen.плавно(FightScreen.зажать((τ2 - 300.0) / 2500.0, 0.0, 1.0));
        }
        int w = 0;
        for (Строка s : строки) {
            w = Math.max(w, this.ширина(s));
        }
        int n2 = строки.size() == 1 ? 8 : строки.size() * 10;
        int cx = (int)n.cx();
        int cy = (int)n.cy();
        int ay = cy - 12;
        boolean вправо = (float)(cx + 12 + w + 8) <= справа;
        int ox = вправо ? cx + 12 : cx - 12;
        int x = вправо ? ox + 4 : ox - w - 4;
        int y = Math.max((int)Math.ceil(-this.y0 / this.k) + 8, ay - n2 - 4);
        double p = Math.min(1.0, (double)(now - this.подсказкаС) / 160.0);
        double м = Math.max(0.0, FightScreen.сПерелётом(p));
        if (м <= 0.01) {
            return;
        }
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate((float)ox, (float)ay, 700.0f);
        pose.scale((float)м, (float)м, 1.0f);
        pose.translate((float)(-ox), (float)(-ay), 0.0f);
        skillTooltipPanel(g, x, y, w, n2 + 2);
        int yy = y;
        for (int i = 0; i < строки.size(); ++i) {
            Строка s = строки.get(i);
            int c = 0xFF000000 | s.c;
            this.текст(g, s.t, x, yy, c, true);
            if (s.хвост != null) {
                this.текст(g, s.хвост, x + this.textRenderer.getWidth(s.t) + 4, yy, FightScreen.сАльфой(c, s.хвостА), true);
            }
            if (s.хвост2 != null && s.хвост2А > 0.0) {
                int x2 = x + this.textRenderer.getWidth(s.t) + 4 + this.textRenderer.getWidth(s.хвост);
                this.текст(g, s.хвост2, x2, yy, FightScreen.сАльфой(c, s.хвост2А), true);
                FightScreen.цвет(1.0, 1.0, 1.0, s.хвост2А);
                FightScreen.картинка(g, ТРОЛЛЬ, x2 + this.textRenderer.getWidth(s.хвост2) + 4, (double)(yy + 4) - 6.0, КАРТИНКА_Ш, 12.0, 0, 0, 68, 64, 68, 64);
                FightScreen.сброситьЦвет();
            }
            yy += 10 + (i == 0 ? 2 : 0);
        }
        pose.pop();
    }

    static {
        for (int i = 0; i < 4; ++i) {
            ОСКОЛКИ_СТЕНОК.add(FightScreen.осколки(4, 7 + 13 * i));
            ОСКОЛКИ_УЗЛА.add(FightScreen.осколки(2, 101 + 17 * i));
        }
        КАРТИНКА_Ш = Math.round(12.75f);
    }

    @Environment(value=EnvType.CLIENT)
    record Узел(String id, int ряд, int ст, String значок, boolean объём, int sx, int sy, float рукX, float рукY, List<Веер> веер, int поле, String нужен, String имя, String шутка, String даёт) {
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
            return (float)(10 + this.ст * 70) - 35.0f;
        }

        float cy() {
            return 72.0f + (float)(this.ряд * 46);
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
            this.искры = FightScreen.искры(n);
        }
    }

    @Environment(value=EnvType.CLIENT)
    static enum Вид {
        ЕСТЬ,
        МОЖНО,
        НЕТ;

    }

    @Environment(value=EnvType.CLIENT)
    static final class Случай {
        double сл;

        Случай(double зерно) {
            this.сл = зерно;
        }

        double next() {
            this.сл = (this.сл * 1.103515245E9 + 12345.0) % 2.147483648E9;
            return this.сл / 2.147483648E9;
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record Осколок(int u, int v, double x0, double y0, double vx, double vy) {
    }

    @Environment(value=EnvType.CLIENT)
    private record Искра(double x0, double y0, double vx, double vy, double жизнь, int р, int цв) {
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
    static final class Строка {
        final String t;
        final int c;
        String хвост;
        String хвост2;
        double шире;
        double хвостА;
        double шире2;
        double хвост2А;

        Строка(String t, int c) {
            this.t = net.donila.friend.talk.Язык.т(t);
            this.c = c;
        }
    }
}

