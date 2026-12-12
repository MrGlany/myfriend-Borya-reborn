/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import java.util.List;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class SkillBranches {
    private static final String[] УРОЖАЙ = new String[]{"wheat_seeds", "wheat", "carrot", "potato", "beetroot", "beetroot_seeds", "melon_slice", "melon_seeds", "pumpkin_seeds", "sweet_berries", "glow_berries", "cocoa_beans", "sugar_cane", "bamboo", "apple", "kelp", "torchflower_seeds", "pitcher_pod"};
    public static final List<Ветка> ВСЕ = List.of(new Ветка("borya", "entity.mcfriend.borya", 16769357, 0, 2, 0.45f, 2, List.of(SkillBranches.картинка("face_1", false, 0.0f, 1.5f), SkillBranches.картинка("face_2", false, 0.0f, -1.0f), SkillBranches.картинка("face_3", false, 0.0f, -1.0f), SkillBranches.картинка("face_4", false, 0.0f, -1.0f), SkillBranches.картинка("face_5", true, 0.0f, -1.0f))), new Ветка("mine", "mcfriend.branch.name.mine", 5430502, -51, 3, 0.6f, 1, List.of(SkillBranches.предмет("wooden_pickaxe", -1.0f, -2.0f, SkillBranches.доли("coal", 40, "flint", 25, "raw_copper", 20, "raw_iron", 10, "iron_nugget", 8)), SkillBranches.предмет("stone_pickaxe", -1.0f, -2.0f, SkillBranches.доли("coal", 30, "raw_iron", 25, "raw_copper", 20, "flint", 10, "redstone", 8, "lapis_lazuli", 5, "raw_gold", 3)), SkillBranches.предмет("iron_pickaxe", -1.0f, -2.0f, SkillBranches.доли("coal", 30, "raw_iron", 22, "raw_copper", 18, "flint", 10, "redstone", 10, "lapis_lazuli", 8, "raw_gold", 7, "amethyst_shard", 5, "emerald", 2, "diamond", 2)), SkillBranches.предмет("diamond_pickaxe", -1.0f, -2.0f, SkillBranches.доли("coal", 12, "raw_iron", 15, "raw_gold", 12, "redstone", 12, "lapis_lazuli", 10, "amethyst_shard", 8, "emerald", 6, "diamond", 8)), SkillBranches.сБлеском("diamond_pickaxe", "diamond_pickaxe", -1.0f, -2.0f, SkillBranches.доли("amethyst_shard", 22, "diamond", 14, "emerald", 10, "lapis_lazuli", 10, "raw_gold", 9, "redstone", 8, "raw_iron", 7, "gold_nugget", 6)))), new Ветка("herd", "mcfriend.text.animal_husbandry", 15451722, 51, 1, 0.2f, 0, List.of(SkillBranches.предмет("wheat_seeds", 0.0f, -1.0f, SkillBranches.доли("feather", 30, "egg", 30, "chicken", 25, "шерсть", 8, "leather", 7)), SkillBranches.предмет("wheat", 0.0f, -1.0f, SkillBranches.доли("шерсть", 25, "leather", 18, "beef", 15, "mutton", 12, "milk_bucket", 10, "feather", 8, "egg", 8, "chicken", 4)), SkillBranches.предмет("carrot", 0.0f, -1.0f, SkillBranches.доли("шерсть", 16, "leather", 14, "porkchop", 14, "beef", 10, "rabbit_hide", 10, "rabbit", 9, "mutton", 8, "milk_bucket", 7, "feather", 6, "egg", 6)), SkillBranches.предмет("golden_carrot", 0.0f, -1.0f, SkillBranches.доли("leather", 18, "шерсть", 14, "rabbit_hide", 10, "rabbit_foot", 8, "milk_bucket", 8, "beef", 8, "porkchop", 8, "mutton", 7, "egg", 7, "feather", 6)), SkillBranches.предмет("enchanted_golden_apple", 0.0f, -1.0f, SkillBranches.доли("name_tag", 12, "lead", 12, "saddle", 10, "golden_apple", 10, "honeycomb", 10, "rabbit_foot", 6)))), new Ветка("garden", "mcfriend.branch.name.garden", 9163349, -103, 0, 0.7f, 0, List.of(SkillBranches.предмет("wooden_hoe", 0.0f, -3.0f, SkillBranches.доли("wheat_seeds", 35, "wheat", 30, "beetroot_seeds", 20, "beetroot", 15)), SkillBranches.предмет("stone_hoe", 0.0f, -3.0f, SkillBranches.доли("wheat_seeds", 20, "wheat", 18, "carrot", 15, "potato", 15, "beetroot", 12, "pumpkin_seeds", 10, "sugar_cane", 10)), SkillBranches.предмет("iron_hoe", 0.0f, -3.0f, SkillBranches.урожай(10.0, new Object[0])), SkillBranches.предмет("diamond_hoe", 0.0f, -3.0f, SkillBranches.урожай(6.0, "glow_berries", 8, "apple", 8, "golden_carrot", 6, "glistering_melon_slice", 5)), SkillBranches.сБлеском("netherite_hoe", "netherite_hoe", 0.0f, -3.0f, SkillBranches.доли("diamond", 8, "netherite_scrap", 4, "emerald", 6)))), new Ветка("fight", "mcfriend.branch.name.fight", 15749183, 103, 2, 0.35f, 0, List.of(SkillBranches.меч("wooden_sword", false, "weak", false), SkillBranches.меч("stone_sword", false, "strong", false), SkillBranches.меч("iron_sword", false, "sweep", false), SkillBranches.меч("diamond_sword", false, "sweep", false), SkillBranches.меч("netherite_sword", true, "sweep", true))), new Ветка("friend", "mcfriend.branch.name.friend", 16093882, 154, 2, 0.5f, 0, List.of(SkillBranches.картинка("heart_1", false, 0.5f, 0.5f), SkillBranches.картинка("heart_2", false, 0.5f, 0.5f), SkillBranches.картинка("heart_3", false, 0.5f, 0.5f), SkillBranches.картинка("heart_4", false, 0.5f, 0.5f), SkillBranches.картинка("heart_5", true, 0.5f, 0.5f))), new Ветка("build", "mcfriend.text.building", 11809856, -154, 1, 0.4f, 0, List.of(new Ступень("oak_log", false, "dirt", false, false, 0.0f, -2.0f, SkillBranches.доли("dirt", 30, "flint", 25, "stick", 20, "brick", 15, "charcoal", 10), null, false), SkillBranches.предмет("bricks", 0.0f, -2.0f, SkillBranches.доли("brick", 40, "clay_ball", 25, "stick", 15, "iron_nugget", 15, "flint", 10)), new Ступень("iron_pickaxe", false, "oak_log", false, false, 0.0f, -2.0f, SkillBranches.доли("raw_iron", 25, "coal", 25, "flint", 20, "stick", 15, "raw_copper", 15), null, false), new Ступень("chest", false, "iron_pickaxe", false, false, 0.0f, -2.0f, SkillBranches.доли("paper", 30, "stick", 25, "iron_ingot", 15, "string", 15, "gold_nugget", 15), null, false), SkillBranches.сБлеском("diamond_block", "emerald", 0.0f, -2.0f, SkillBranches.доли("emerald", 35, "paper", 25, "gold_nugget", 15, "iron_ingot", 15, "book", 10)))));

    private SkillBranches() {
    }

    private static Ступень предмет(String id, float dx, float dy, List<Доля> лут) {
        return new Ступень(id, false, id, false, false, dx, dy, лут, null, false);
    }

    private static Ступень сБлеском(String id, String текстура, float dx, float dy, List<Доля> лут) {
        return new Ступень(id, false, текстура, true, false, dx, dy, лут, null, false);
    }

    private static Ступень меч(String id, boolean блеск, String звук, boolean крит) {
        return new Ступень(id, false, id, блеск, false, 0.0f, 0.0f, List.of(), звук, крит);
    }

    private static Ступень картинка(String имя, boolean золото, float dx, float dy) {
        return new Ступень(имя, true, null, золото, золото, dx, dy, List.of(), null, false);
    }

    private static List<Доля> доли(Object ... пары) {
        Доля[] д = new Доля[пары.length / 2];
        for (int i = 0; i < д.length; ++i) {
            д[i] = new Доля((String)пары[2 * i], ((Number)пары[2 * i + 1]).doubleValue());
        }
        return List.of(д);
    }

    private static List<Доля> урожай(double вес, Object ... ещё) {
        Object[] пары = new Object[2 * УРОЖАЙ.length + ещё.length];
        for (int i = 0; i < УРОЖАЙ.length; ++i) {
            пары[2 * i] = УРОЖАЙ[i];
            пары[2 * i + 1] = вес;
        }
        System.arraycopy(ещё, 0, пары, 2 * УРОЖАЙ.length, ещё.length);
        return SkillBranches.доли(пары);
    }

    public static int ступень(String id) {
        return SkillTiers.ступень(id);
    }

    @Environment(value=EnvType.CLIENT)
    public record Ступень(String значок, boolean спрайт, String текстура, boolean блеск, boolean золото, float dx, float dy, List<Доля> лут, String звукМеча, boolean крит) {
    }

    @Environment(value=EnvType.CLIENT)
    public record Доля(String что, double вес) {
    }

    @Environment(value=EnvType.CLIENT)
    public record Ветка(String id, String название, int цвет, int угол, int уровень, float опыт, int очки, List<Ступень> ступени) {
        public String название() {
            return net.donila.friend.talk.Язык.т(this.название);
        }
    }
}

