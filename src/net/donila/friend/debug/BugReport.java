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
 * `/баг <текст>` — собирает диагностику, прячет секреты и открывает
 * готовый GitHub Issue в браузере. Копию body сохраняет в config/.
 */
public final class BugReport {
    private static final String РЕПО = "https://github.com/MrGlany/myfriend-Borya-reborn/issues/new";
    // GitHub не принимает issue-ссылку с гигантским body: браузер отдаёт 404.
    // Полный отчёт остаётся в config/, а в ссылку кладём только короткую шапку.
    private static final int МАКС_ССЫЛКА = 7000;

    private BugReport() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, окружение) ->
            dispatcher.register(CommandManager.literal("баг")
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
            List<String> строки = Files.readAllLines(log, StandardCharsets.UTF_8);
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
            return спрятать(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            return "(не удалось прочитать конфиг: " + e.getMessage() + ")";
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
                    + "лог: logs/latest.log — перетащи оба файла в issue."), false);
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

    /**
     * Ссылка на новую issue. Если она длиннее лимита GitHub, постепенно
     * убираем хвост лога и сокращаем описание, пока адрес не влезет.
     */
    private static String ссылка(String текст, String версия, String состояние, Path gameDir) {
        String лог = спрятать(BugReport.хвостЛога(gameDir, 12));
        String описание = текст;
        while (true) {
            String заголовок = BugReport.заголовок(описание);
            String url = РЕПО + "?title=" + кодировать("[Баг " + версия + "] " + заголовок)
                + "&body=" + кодировать(тело(описание, версия, состояние, "", лог, false));
            if (url.length() <= МАКС_ССЫЛКА) {
                return url;
            }
            if (!лог.isEmpty()) {
                лог = "";
                continue;
            }
            if (описание.length() > 30) {
                int короче = Math.max(30, описание.length() * 2 / 3);
                if (короче + 1 < описание.length()) {
                    описание = описание.substring(0, короче) + "…";
                    continue;
                }
            }
            // Даже пустое тело не влезло — открываем хотя бы заголовок.
            return РЕПО + "?title=" + кодировать("[Баг " + версия + "] " + заголовок);
        }
    }

    private static String заголовок(String текст) {
        String одна = текст.replace('\n', ' ').replace('\r', ' ').trim();
        return одна.length() > 80 ? одна.substring(0, 80) + "…" : одна;
    }

    private static String кодировать(String s) {
        StringBuilder out = new StringBuilder();
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xFF;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-' || c == '_' || c == '.' || c == '~') {
                out.append((char)c);
            } else if (c == ' ') {
                out.append('+');
            } else {
                out.append('%').append(String.format("%02X", c));
            }
        }
        return out.toString();
    }
}
