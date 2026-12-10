/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class SkillsCommand {
    private SkillsCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            LiteralArgumentBuilder<ServerCommandSource> навыки = CommandManager.literal("навыки")
                .requires(кто -> кто.hasPermissionLevel(2));

            // «/боря навыки уровень» исторически качал только Бой, хотя по названию
            // выглядел общим. Оставляем как синоним Боя, но теперь у каждой
            // ветки есть своя форма, и подсказка говорит, что именно изменилось.
            навыки.then(SkillsCommand.бойУровни());

            LiteralArgumentBuilder<ServerCommandSource> бой = CommandManager.literal("бой");
            бой.then(SkillsCommand.бойУровни());
            навыки.then(бой);

            for (String[] ветка : new String[][]{
                {"сад", "garden"}, {"садовничество", "garden"},
                {"стадо", "herd"}, {"животноводство", "herd"},
                {"дружба", "friend"}, {"стройка", "build"}, {"строительство", "build"}}) {
                LiteralArgumentBuilder<ServerCommandSource> узел = CommandManager.literal(ветка[0]);
                SkillsCommand.уровниВетки(узел, ветка[1]);
                навыки.then(узел);
            }

            LiteralArgumentBuilder<ServerCommandSource> шахта = CommandManager.literal("шахта");
            LiteralArgumentBuilder<ServerCommandSource> шахтаУровень = CommandManager.literal("уровень");
            шахтаУровень.executes(c -> SkillsCommand.уровниШахты(c.getSource(), 1));
            RequiredArgumentBuilder<ServerCommandSource, Integer> сколькоШахты =
                CommandManager.argument("сколько", IntegerArgumentType.integer(1, 100));
            сколькоШахты.executes(c -> SkillsCommand.уровниШахты(c.getSource(), IntegerArgumentType.getInteger(c, "сколько")));
            шахтаУровень.then(сколькоШахты);
            шахта.then(шахтаУровень);

            LiteralArgumentBuilder<ServerCommandSource> шахтаОпыт = CommandManager.literal("опыт");
            RequiredArgumentBuilder<ServerCommandSource, Integer> сколькоОпыта =
                CommandManager.argument("сколько", IntegerArgumentType.integer(1, 100000));
            сколькоОпыта.executes(c -> SkillsCommand.под(c.getSource(), () -> {
                MineProgress.добавитьОпыт(IntegerArgumentType.getInteger(c, "сколько"));
                return SkillsCommand.сказатьШахта(c.getSource());
            }));
            шахтаОпыт.then(сколькоОпыта);
            шахта.then(шахтаОпыт);
            шахта.then(CommandManager.literal("сброс").executes(c -> SkillsCommand.под(c.getSource(), () -> {
                MineProgress.сброс();
                return SkillsCommand.сказатьШахта(c.getSource());
            })));
            навыки.then(шахта);

            навыки.then(CommandManager.literal("сброс").executes(c -> SkillsCommand.под(c.getSource(), () -> {
                FightProgress.сброс();
                return SkillsCommand.сказать(c.getSource());
            })));
            BoryaCommand.registerBranch(dispatcher, навыки);
        });
    }

    /** Ветка «Бой»: уровень + необязательное количество. */
    private static LiteralArgumentBuilder<ServerCommandSource> бойУровни() {
        LiteralArgumentBuilder<ServerCommandSource> уровень = CommandManager.literal("уровень");
        уровень.executes(c -> SkillsCommand.уровни(c.getSource(), 1));
        RequiredArgumentBuilder<ServerCommandSource, Integer> сколько =
            CommandManager.argument("сколько", IntegerArgumentType.integer(1, 100));
        сколько.executes(c -> SkillsCommand.уровни(c.getSource(), IntegerArgumentType.getInteger(c, "сколько")));
        уровень.then(сколько);
        return уровень;
    }

    /**
     * Добавляет узлы ветки. Для сада/стада/дружбы/стройки это очки ветки,
     * потому что у них отдельный кошелёк.
     */
    private static void уровниВетки(LiteralArgumentBuilder<ServerCommandSource> родитель, String ветка) {
        LiteralArgumentBuilder<ServerCommandSource> уровень = CommandManager.literal("уровень");
        уровень.executes(c -> SkillsCommand.очкиВетки(c.getSource(), ветка, 1));
        RequiredArgumentBuilder<ServerCommandSource, Integer> сколько =
            CommandManager.argument("сколько", IntegerArgumentType.integer(1, 100));
        сколько.executes(c -> SkillsCommand.очкиВетки(c.getSource(), ветка, IntegerArgumentType.getInteger(c, "сколько")));
        уровень.then(сколько);
        родитель.then(уровень);
        родитель.then(CommandManager.literal("сброс").executes(c -> SkillsCommand.под(c.getSource(), () -> {
            OpenSkills.закрытьВетку(ветка);
            return SkillsCommand.сказатьВетку(c.getSource(), ветка);
        })));
    }

    private static int уровни(ServerCommandSource откуда, int сколько) {
        return SkillsCommand.под(откуда, () -> {
            for (int i = 0; i < сколько; ++i) {
                FightProgress.плюсУровень();
            }
            return SkillsCommand.сказать(откуда);
        });
    }

    private static int сказать(ServerCommandSource откуда) {
        откуда.sendFeedback(() -> Text.literal(net.donila.friend.talk.Язык.т("Бой: уровень ") + FightProgress.уровень() + net.donila.friend.talk.Язык.т(", очков ") + FightProgress.очки()), false);
        return 1;
    }

    private static int очкиВетки(ServerCommandSource откуда, String ветка, int сколько) {
        return SkillsCommand.под(откуда, () -> {
            BranchPoints.заработать(ветка, сколько);
            return SkillsCommand.сказатьВетку(откуда, ветка);
        });
    }

    private static int сказатьВетку(ServerCommandSource откуда, String ветка) {
        String имя = BranchPoints.название(ветка);
        откуда.sendFeedback(() -> Text.literal(net.donila.friend.talk.Язык.т(имя) + net.donila.friend.talk.Язык.т(": очков ") + BranchPoints.очки(ветка)
            + net.donila.friend.talk.Язык.т(", заработано ") + BranchPoints.заработано(ветка) + net.donila.friend.talk.Язык.т(" из 5")), false);
        return 1;
    }

    private static int уровниШахты(ServerCommandSource откуда, int сколько) {
        return SkillsCommand.под(откуда, () -> {
            for (int i = 0; i < сколько; ++i) {
                MineProgress.плюсУровень();
            }
            return SkillsCommand.сказатьШахта(откуда);
        });
    }

    /**
     * Очки навыков у каждого хозяина свои (issue #11). Команда меняет профиль
     * Бори, ближайшей к тому, кто её ввёл; если Бори рядом нет — профиль
     * самого игрока.
     */
    private static int под(ServerCommandSource откуда, java.util.function.IntSupplier дело) {
        WorldSkills.под(SkillsCommand.владелец(откуда));
        try (var language = net.donila.friend.talk.Язык.scope(net.donila.friend.talk.Язык.для(откуда.getPlayer()))) {
            return дело.getAsInt();
        }
        finally {
            WorldSkills.назад();
        }
    }

    private static java.util.UUID владелец(ServerCommandSource откуда) {
        ServerPlayerEntity игрок = откуда.getPlayer();
        if (игрок == null) {
            return null;
        }
        BoryaEntity ближе = null;
        for (BoryaEntity б : откуда.getWorld().getEntitiesByType(ModEntities.BORYA,
                кто -> кто.isAlive() && игрок.getUuid().equals(кто.хозяин()))) {
            if (ближе == null || б.squaredDistanceTo(игрок) < ближе.squaredDistanceTo(игрок)) {
                ближе = б;
            }
        }
        return ближе != null ? ближе.хозяин() : игрок.getUuid();
    }

    private static int сказатьШахта(ServerCommandSource откуда) {
        откуда.sendFeedback(() -> Text.literal(net.donila.friend.talk.Язык.т("Шахта: уровень ") + MineProgress.уровень() + net.donila.friend.talk.Язык.т(", очков ") + MineProgress.очки()
            + net.donila.friend.talk.Язык.т(", опыт ") + MineProgress.опыт() + net.donila.friend.talk.Язык.т(" из ") + MineProgress.нужноОпыта()), false);
        return 1;
    }
}
