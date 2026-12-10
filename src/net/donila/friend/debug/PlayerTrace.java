/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;

public final class PlayerTrace {
    private static final DateTimeFormatter ИМЯ = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final DateTimeFormatter ЧАСЫ = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Map<UUID, BufferedWriter> ПИШЕМ = new HashMap<UUID, BufferedWriter>();

    private PlayerTrace() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> net.donila.friend.debug.BoryaCommand.registerBranch(dispatcher, CommandManager.literal((String)"запись").requires(src -> src.hasPermissionLevel(2)).executes(c -> {
            ServerPlayerEntity кто = ((ServerCommandSource)c.getSource()).getPlayerOrThrow();
            ((ServerCommandSource)c.getSource()).sendFeedback(() -> Text.literal((String)PlayerTrace.переключить(кто)), false);
            return 1;
        })));
        ServerTickEvents.END_SERVER_TICK.register(PlayerTrace::тик);
        ServerLifecycleEvents.SERVER_STOPPING.register(сервер -> PlayerTrace.закрытьВсё());
        // Автозапись при входе убрана: раньше она включалась для каждого
        // игрока без спроса и писала координаты на диск 10 раз в секунду
        // (flush в главном потоке). Теперь запись — только по /боря запись.
        ServerPlayConnectionEvents.DISCONNECT.register((связь, сервер) -> {
            BufferedWriter был = ПИШЕМ.remove(связь.getPlayer().getUuid());
            if (был != null) {
                PlayerTrace.закрыть(был);
            }
        });
        PlayerBlockBreakEvents.AFTER.register((мир, игрок, где, что, блок) -> {
            if (игрок instanceof ServerPlayerEntity) {
                ServerPlayerEntity кто = (ServerPlayerEntity)игрок;
                if (!ПИШЕМ.containsKey(кто.getUuid())) return;
                PlayerTrace.строка(кто, String.format(Locale.ROOT, "ломает %d %d %d %d %s", кто.getServerWorld().getTime(), где.getX(), где.getY(), где.getZ(), PlayerTrace.имя(что.getBlock())));
            }
        });
        UseBlockCallback.EVENT.register((игрок, мир, рука, удар) -> {
            if (!мир.isClient && игрок instanceof ServerPlayerEntity) {
                ServerPlayerEntity кто = (ServerPlayerEntity)игрок;
                if (!ПИШЕМ.containsKey(кто.getUuid())) return ActionResult.PASS;
                BlockPos где = удар.getBlockPos();
                PlayerTrace.строка(кто, String.format(Locale.ROOT, "ставит %d %s | нажал %d %d %d %s | там %s", кто.getServerWorld().getTime(), PlayerTrace.предмет(игрок.getStackInHand(рука)), где.getX(), где.getY(), где.getZ(), удар.getSide().getName(), PlayerTrace.имя(мир.getBlockState(где).getBlock())));
            }
            return ActionResult.PASS;
        });
        UseItemCallback.EVENT.register((игрок, мир, рука) -> {
            if (!мир.isClient && игрок instanceof ServerPlayerEntity) {
                ServerPlayerEntity кто = (ServerPlayerEntity)игрок;
                if (!ПИШЕМ.containsKey(кто.getUuid())) return TypedActionResult.pass(игрок.getStackInHand(рука));
                PlayerTrace.строка(кто, String.format(Locale.ROOT, "жмёт %d %s", кто.getServerWorld().getTime(), PlayerTrace.предмет(игрок.getStackInHand(рука))));
            }
            return TypedActionResult.pass(игрок.getStackInHand(рука));
        });
    }

    private static String переключить(ServerPlayerEntity кто) {
        BufferedWriter был = ПИШЕМ.remove(кто.getUuid());
        if (был != null) {
            PlayerTrace.закрыть(был);
            return "Запись выключена.";
        }
        String файл = PlayerTrace.начать(кто);
        return файл.startsWith("Не вышло") ? файл : "Запись включена: " + файл + ". Выключить — /боря запись.";
    }

    private static String начать(ServerPlayerEntity кто) {
        try {
            Path папка = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("игрок");
            var opened = TraceFiles.open(папка, LocalDateTime.now().format(ИМЯ) + "-" + кто.getUuid(),
                    "# запись игрока " + кто.getName().getString() + ", мир " + кто.getServerWorld().getRegistryKey().getValue()
                            + ", начало " + LocalDateTime.now() + "\n");
            Path файл = opened.path();
            ПИШЕМ.put(кто.getUuid(), opened.writer());
            McFriend.LOGGER.info("Запись игрока: {}", файл);
            return файл.getFileName().toString();
        }
        catch (IOException ошибка) {
            return "Не вышло завести файл записи: " + ошибка.getMessage();
        }
    }

    private static void тик(MinecraftServer сервер) {
        if (ПИШЕМ.isEmpty() || сервер.getTicks() % 2 != 0) {
            return;
        }
        if (сервер.getTicks() % 20 == 0) {
            var entries = ПИШЕМ.entrySet().iterator();
            while (entries.hasNext()) {
                var entry = entries.next();
                try { entry.getValue().flush(); }
                catch (IOException ошибка) {
                    McFriend.LOGGER.warn("Player trace flush failed for {}", entry.getKey(), ошибка);
                    PlayerTrace.закрыть(entry.getValue());
                    entries.remove();
                }
            }
        }
        for (ServerPlayerEntity кто : сервер.getPlayerManager().getPlayerList()) {
            if (!ПИШЕМ.containsKey(кто.getUuid())) continue;
            PlayerTrace.строка(кто, String.format(Locale.ROOT, "т %d %.2f %.2f %.2f %.0f %.0f | вода %s голова %s воздух %d земля %s крадётся %s бежит %s плывёт %s | хп %.1f | %s", кто.getServerWorld().getTime(), кто.getX(), кто.getY(), кто.getZ(), Float.valueOf(кто.getYaw()), Float.valueOf(кто.getPitch()), PlayerTrace.да(кто.isTouchingWater()), PlayerTrace.да(кто.isSubmergedIn(FluidTags.WATER)), кто.getAir(), PlayerTrace.да(кто.isOnGround()), PlayerTrace.да(кто.isSneaking()), PlayerTrace.да(кто.isSprinting()), PlayerTrace.да(кто.isSwimming()), Float.valueOf(кто.getHealth()), PlayerTrace.предмет(кто.getMainHandStack())));
        }
    }

    private static void строка(ServerPlayerEntity кто, String текст) {
        BufferedWriter в = ПИШЕМ.get(кто.getUuid());
        if (в == null) {
            return;
        }
        try {
            в.write(LocalTime.now().format(ЧАСЫ));
            в.write(32);
            в.write(текст);
            в.write(10);
        }
        catch (IOException ошибка) {
            ПИШЕМ.remove(кто.getUuid());
            McFriend.LOGGER.warn("Player trace write failed for {}", кто.getUuid(), ошибка);
            PlayerTrace.закрыть(в);
        }
    }

    private static void закрытьВсё() {
        for (BufferedWriter в : ПИШЕМ.values()) {
            PlayerTrace.закрыть(в);
        }
        ПИШЕМ.clear();
    }

    private static void закрыть(BufferedWriter в) {
        try {
            в.close();
        }
        catch (IOException error) {
            McFriend.LOGGER.warn("Player trace close failed", error);
        }
    }

    private static String да(boolean б) {
        return б ? "да" : "нет";
    }

    private static String имя(Block блок) {
        return Registries.BLOCK.getId(блок).getPath();
    }

    private static String предмет(ItemStack что) {
        return что.isEmpty() ? "пусто" : Registries.ITEM.getId(что.getItem()).getPath() + "×" + что.getCount();
    }
}

