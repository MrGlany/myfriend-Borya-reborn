package net.donila.friend.debug;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.server.world.ServerWorld;

/**
 * `/боря баг <текст>` — собирает диагностику, прячет секреты и открывает
 * готовый GitHub Issue в браузере. Копию body сохраняет в config/.
 */
public final class BugReport {
    private static final String РЕПО = "https://github.com/MrGlany/myfriend-Borya-reborn/issues/new";

    private BugReport() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, окружение) ->
            net.donila.friend.debug.BoryaCommand.registerBranch(dispatcher, CommandManager.literal("баг")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.argument("текст", StringArgumentType.greedyString())
                    .executes(c -> BugReport.создать(c.getSource(), StringArgumentType.getString(c, "текст"))))));
    }

    private static String спрятать(String s) {
        String r = s.replaceAll("sk-[A-Za-z0-9_-]+", "sk-***");
        r = r.replaceAll("(?i)(\"apiKey\"\\s*:\\s*\")[^\"]*(\")", "$1***$2");
        r = r.replaceAll("(?i)(accessToken[=:]\\s*)[A-Za-z0-9._-]+", "$1***");
        return r;
    }

    private static String хвостЛога(Path gameDir) {
        return хвостЛога(gameDir, 60);
    }

    private static String хвостЛога(Path gameDir, int сколько) {
        Path log = gameDir.resolve("logs/latest.log");
        if (!Files.exists(log)) {
            return "(latest.log не найден)";
        }
        try {
            long size = Files.size(log);
            // Bound synchronous diagnostics: read only the last 64 KiB.
            byte[] tail;
            try (var in = Files.newInputStream(log)) {
                in.skipNBytes(Math.max(0, size - 65536));
                tail = in.readNBytes(65536);
            }
            List<String> строки = new String(tail, StandardCharsets.UTF_8).lines().toList();
            int от = Math.max(0, строки.size() - сколько);
            StringBuilder out = new StringBuilder();
            for (int i = от; i < строки.size(); ++i) {
                out.append(спрятать(строки.get(i))).append('\n');
            }
            return out.toString();
        } catch (IOException e) {
            return "(не удалось прочитать лог: " + e.getMessage() + ")";
        }
    }

    private static String конфиг(Path gameDir) {
        Path file = gameDir.resolve("config/mcfriend.json");
        if (!Files.exists(file)) {
            return "(конфиг не найден)";
        }
        try {
            // Whitelist settings by parsing the current Settings schema, never copy raw legacy secrets.
            return new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(net.donila.friend.mind.Settings.get());
        } catch (RuntimeException e) {
            return "(не удалось прочитать конфиг)";
        }
    }

    private static String состояние(ServerCommandSource источник) {
        StringBuilder out = new StringBuilder();
        for (ServerWorld мир : источник.getServer().getWorlds()) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, b -> b.isAlive())) {
                out.append("- ").append(мир.getRegistryKey().getValue())
                   .append(" ").append(боря.getBlockPos().toShortString())
                   .append(", дело: ").append(боря.tasks().now())
                   .append(", hp: ").append(String.format("%.1f/%.1f", боря.getHealth(), боря.getMaxHealth()))
                   .append(", скука: ").append(String.format("%.0f", боря.скука()))
                   .append(", отношение: ").append(String.format("%.1f", боря.отношение()))
                   .append(", хозяин: ").append(боря.хозяин())
                   .append('\n');
            }
        }
        return out.length() == 0 ? "(Боря не найден)" : out.toString();
    }

    /** Версия из fabric.mod.json, чтобы отчёт не врал после каждого релиза. */
    private static String версия() {
        return FabricLoader.getInstance().getModContainer("mcfriend")
            .map(контейнер -> контейнер.getMetadata().getVersion().getFriendlyString())
            .orElse("неизвестно");
    }

    private static int создать(ServerCommandSource источник, String текст) {
        Path gameDir = FabricLoader.getInstance().getGameDir();
        String версия = BugReport.версия();
        if (текст.length() > 2048) return 0;
        String состояние = BugReport.состояние(источник);
        String полный = BugReport.тело(спрятать(текст), версия, состояние, BugReport.конфиг(gameDir),
            BugReport.хвостЛога(gameDir), true);

        try {
            Files.createDirectories(gameDir.resolve("config"));
            Files.writeString(gameDir.resolve("config/mcfriend-last-bugreport.md"), полный, StandardCharsets.UTF_8);
        } catch (IOException e) {
            источник.sendFeedback(() -> Text.literal(net.donila.friend.talk.Язык.т("Не смог сохранить копию отчёта: ") + e.getMessage()), false);
        }
        // На выделенном сервере браузера нет: не пытаемся открыть URL на
        // хосте (это ещё и небезопасно), а просто оставляем файл отчёта.
        if (источник.getServer().isDedicated()) {
            источник.sendFeedback(() -> Text.literal(net.donila.friend.talk.Язык.т("Отчёт сохранён: config/mcfriend-last-bugreport.md (сервер без браузера)")), false);
            return 1;
        }
        // Do not put logs, UUIDs, coordinates or user text into an external URL.
        String url = РЕПО;
        try {
            Util.getOperatingSystem().open(URI.create(url));
            источник.sendFeedback(() -> Text.literal(
                "Открыл форму GitHub. Проверь локальный отчёт перед публикацией: config/mcfriend-last-bugreport.md, "
                    + "прикладывай только проверенные данные."), false);
        } catch (Exception e) {
            источник.sendFeedback(() -> Text.literal(net.donila.friend.talk.Язык.т("Не смог открыть браузер: ") + e.getMessage() + net.donila.friend.talk.Язык.т(" — скопируй файл вручную")), false);
        }
        return 1;
    }

    /** Полный отчёт для файла и короткий — для ссылки. */
    private static String тело(String текст, String версия, String состояние, String конфиг, String лог, boolean полный) {
        StringBuilder body = new StringBuilder();
        body.append("## Что не так\n\n").append(текст).append("\n\n");
        body.append("## Окружение\n\n")
            .append("- Мод: Боря ").append(версия).append(" (mcfriend)\n")
            .append("- Minecraft: 1.21.1, Java: ").append(System.getProperty("java.version")).append('\n')
            .append("- ОС: ").append(System.getProperty("os.name")).append(' ')
            .append(System.getProperty("os.version")).append('\n')
            .append("- Загрузчик: Fabric\n\n");
        body.append("## Состояние Бори\n\n").append(состояние).append('\n');
        if (полный) {
            body.append("## Конфиг (секреты скрыты)\n\n```json\n").append(конфиг).append("\n```\n\n");
        }
        if (лог != null && !лог.isEmpty()) {
            body.append("## Последние строки latest.log (секреты скрыты)\n\n```\n")
                .append(лог).append("\n```\n\n");
        } else {
            body.append("## Лог\n\nПриложи `logs/latest.log` к issue (перетащи файл в окно).\n\n");
        }
        body.append("Полный отчёт: `config/mcfriend-last-bugreport.md` — приложи его к issue.\n");
        return body.toString();
    }

}
