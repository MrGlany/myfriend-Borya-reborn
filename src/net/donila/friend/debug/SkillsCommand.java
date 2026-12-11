/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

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

            for (String branch : net.donila.friend.skills.SkillTiers.ВЕТКИ) {
                var node=CommandManager.literal(BranchPoints.название(branch).toLowerCase(java.util.Locale.ROOT));
                node.then(CommandManager.literal("очки")
                        .executes(c -> grant(c.getSource(),branch,1))
                        .then(CommandManager.argument("сколько",IntegerArgumentType.integer(1,100))
                                .executes(c -> grant(c.getSource(),branch,IntegerArgumentType.getInteger(c,"сколько")))));
                switch (branch) {
                    case "fight" -> {
                        node.then(бойУровни());
                        node.then(CommandManager.literal("сброс").executes(c -> под(c.getSource(), () -> {
                            FightProgress.сброс();
                            return сказать(c.getSource());
                        })));
                    }
                    case "mine" -> {
                        node.then(CommandManager.literal("уровень")
                                .executes(c -> уровниШахты(c.getSource(),1))
                                .then(CommandManager.argument("сколько",IntegerArgumentType.integer(1,100))
                                        .executes(c -> уровниШахты(c.getSource(),IntegerArgumentType.getInteger(c,"сколько")))));
                        node.then(CommandManager.literal("опыт")
                                .then(CommandManager.argument("сколько",IntegerArgumentType.integer(1,100000))
                                        .executes(c -> под(c.getSource(), () -> {
                                            net.donila.friend.skills.DebugSkillPoints.unlock("mine");
                                            MineProgress.добавитьОпыт(IntegerArgumentType.getInteger(c,"сколько"));
                                            return сказатьШахта(c.getSource());
                                        }))));
                        node.then(CommandManager.literal("сброс").executes(c -> под(c.getSource(), () -> {
                            MineProgress.сброс();
                            return сказатьШахта(c.getSource());
                        })));
                    }
                    case "borya" -> { }
                    default -> node.then(CommandManager.literal("сброс").executes(c -> под(c.getSource(), () -> {
                        OpenSkills.закрытьВетку(branch);
                        return сказатьВетку(c.getSource(),branch);
                    })));
                }
                навыки.then(node);
            }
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

    private static int уровни(ServerCommandSource откуда, int сколько) {
        return SkillsCommand.под(откуда, () -> {
            net.donila.friend.skills.DebugSkillPoints.unlock("fight");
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

    private static int grant(ServerCommandSource откуда, String branch, int amount) {
        return под(откуда, () -> {
            net.donila.friend.skills.DebugSkillPoints.grant(branch,amount);
            return switch (branch) {
                case "fight" -> сказать(откуда);
                case "mine" -> сказатьШахта(откуда);
                case "borya" -> {
                    откуда.sendFeedback(() -> Text.translatable("mcfriend.branch.name.borya")
                            .append(net.donila.friend.talk.Язык.т(": очков "))
                            .append(String.valueOf(net.donila.friend.skills.BoryaProgress.очки())),false);
                    yield 1;
                }
                default -> сказатьВетку(откуда,branch);
            };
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
            net.donila.friend.skills.DebugSkillPoints.unlock("mine");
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
