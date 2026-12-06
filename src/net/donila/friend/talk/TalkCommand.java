/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.talk;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Talk;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.entity.Entity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class TalkCommand {
    private static final double NEAR = 32.0;

    private TalkCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            LiteralArgumentBuilder<ServerCommandSource> ответ = CommandManager.literal("answer")
                // Без аргументов — промолчать в текущем разговоре.
                .executes(c -> TalkCommand.новейший(c, -1));

            // Один аргумент — номер ответа в текущем разговоре.
            RequiredArgumentBuilder<ServerCommandSource, Integer> индекс =
                CommandManager.argument("index", (ArgumentType)IntegerArgumentType.integer(-1));
            индекс.executes(c -> TalkCommand.новейший(c, IntegerArgumentType.getInteger(c, "index")));
            ответ.then(индекс);

            // Старая форма с внутренним номером строки — для старых кнопок в чате.
            RequiredArgumentBuilder<ServerCommandSource, Long> строка =
                CommandManager.argument("line", (ArgumentType)LongArgumentType.longArg(1L));
            RequiredArgumentBuilder<ServerCommandSource, Integer> старыйИндекс =
                CommandManager.argument("index", (ArgumentType)IntegerArgumentType.integer(-1));
            старыйИндекс.executes(TalkCommand::answer);
            строка.then(старыйИндекс);
            ответ.then(строка);
            ответ.then(CommandManager.literal("line")
                    .then(CommandManager.argument("line", LongArgumentType.longArg(1L))
                            .then(CommandManager.argument("index", IntegerArgumentType.integer(-1))
                                    .executes(TalkCommand::answer))));

            LiteralArgumentBuilder<ServerCommandSource> корень = CommandManager.literal("mcfriend");
            корень.then(ответ);
            корень.then(CommandManager.literal("talk").requires(src -> src.hasPermissionLevel(2)).executes(TalkCommand::test));
            dispatcher.register(корень);
        });
    }

    private static int новейший(CommandContext<ServerCommandSource> context, int index) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Talk.Reply reply = Talk.answerNewest(index, player);
        player.sendMessage(Text.literal(reply.taken() ? "→ " + reply.text() : "(" + reply.text() + ")").formatted(Formatting.GRAY));
        return reply.taken() ? 1 : 0;
    }

    private static int answer(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = ((ServerCommandSource)context.getSource()).getPlayerOrThrow();
        Talk.Reply reply = Talk.answer(LongArgumentType.getLong(context, (String)"line"), IntegerArgumentType.getInteger(context, (String)"index"), player);
        player.sendMessage((Text)Text.literal((String)(reply.taken() ? "→ " + reply.text() : "(" + reply.text() + ")")).formatted(Formatting.GRAY));
        return reply.taken() ? 1 : 0;
    }

    private static int test(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = ((ServerCommandSource)context.getSource()).getPlayerOrThrow();
        BoryaEntity who = null;
        double best = 1024.0;
        for (BoryaEntity one : player.getServerWorld().getNonSpectatingEntities(BoryaEntity.class, player.getBoundingBox().expand(32.0))) {
            if (!net.donila.friend.net.BoryaAccess.owns(player, one)) continue;
            double distance = one.squaredDistanceTo((Entity)player);
            if (!(distance < best)) continue;
            best = distance;
            who = one;
        }
        if (who == null) {
            player.sendMessage((Text)Text.literal((String)"(Бори рядом нет)").formatted(Formatting.GRAY));
            return 0;
        }
        BoryaEntity speaker = who;
        Talk.Line line = Talk.begin(speaker, player, "проверка", "Проверка разговора. Выбери ответ или промолчи.", List.of("да", "нет", "не знаю"), true, 20, false, null);
        line.then = answer -> player.sendMessage((Text)Text.literal((String)("<" + speaker.getName().getString() + "> понял: «" + answer + "»")));
        return 1;
    }
}

