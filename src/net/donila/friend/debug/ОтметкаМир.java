/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.nio.file.CopyOption;
import java.util.Iterator;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.EntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.ChunkSerializer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.WorldChunk;

public final class ОтметкаМир {
    static final int КУСКОВ = 2;
    private static final DateTimeFormatter КОГДА = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private ОтметкаМир() {
    }

    public static Path папка() {
        return FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("отметки");
    }

    public static void сохранить(MinecraftServer сервер, int номер) {
        long начал = System.nanoTime();
        try {
            long байт;
            Path куда = ОтметкаМир.папка().resolve(LocalDateTime.now().format(КОГДА) + "_" + номер);
            Files.createDirectories(куда, new FileAttribute[0]);
            LinkedHashMap<ServerWorld, Set<ChunkPos>> куски = new LinkedHashMap<ServerWorld, Set<ChunkPos>>();
            StringBuilder что = new StringBuilder();
            ServerWorld верх = сервер.getOverworld();
            что.append(String.format(Locale.ROOT, "отметка %d; мир «%s», зерно %d; игровое время %d, день %d, время дня %d, %s%n", номер, сервер.getSaveProperties().getLevelName(), верх.getSeed(), верх.getTime(), верх.getTimeOfDay() / 24000L, верх.getTimeOfDay() % 24000L, верх.isThundering() ? "гроза" : (верх.isRaining() ? "дождь" : "ясно")));
            for (ServerPlayerEntity игрок : сервер.getPlayerManager().getPlayerList()) {
                ОтметкаМир.вокруг(куски, игрок.getServerWorld(), игрок.getChunkPos());
                NbtIo.writeCompressed((NbtCompound)игрок.writeNbt(new NbtCompound()), (Path)куда.resolve("ты.nbt"));
                что.append(String.format(Locale.ROOT, "ты: %.2f %.2f %.2f, %s%n", игрок.getX(), игрок.getY(), игрок.getZ(), игрок.getServerWorld().getRegistryKey().getValue()));
            }
            int борь = 0;
            for (ServerWorld мир : сервер.getWorlds()) {
                for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, кто -> true)) {
                    ОтметкаМир.вокруг(куски, (ServerWorld)мир, боря.getChunkPos());
                    NbtCompound весь = боря.writeNbt(new NbtCompound());
                    весь.putString("id", EntityType.getId((EntityType)боря.getType()).toString());
                    NbtIo.writeCompressed((NbtCompound)весь, (Path)куда.resolve("боря-" + ++борь + ".nbt"));
                    что.append(String.format(Locale.ROOT, "Боря %d: %.2f %.2f %.2f, %s, дело «%s»%n", борь, боря.getX(), боря.getY(), боря.getZ(), мир.getRegistryKey().getValue(), боря.tasks().now()));
                }
            }
            int всего = 0;
            for (Map.Entry<ServerWorld, Set<ChunkPos>> entry : куски.entrySet()) {
                ServerWorld мир = (ServerWorld)entry.getKey();
                NbtList список = new NbtList();
                for (ChunkPos p : entry.getValue()) {
                    WorldChunk кусок = мир.getChunkManager().getWorldChunk(p.x, p.z);
                    if (кусок == null) continue;
                    список.add(ChunkSerializer.serialize((ServerWorld)мир, (Chunk)кусок));
                }
                NbtCompound всё = new NbtCompound();
                всё.putString("мир", мир.getRegistryKey().getValue().toString());
                всё.put("куски", (NbtElement)список);
                NbtIo.writeCompressed((NbtCompound)всё, (Path)куда.resolve("куски-" + ОтметкаМир.имяФайла(мир) + ".nbt"));
                всего += список.size();
                что.append(String.format(Locale.ROOT, "куски %s: %d из %d%n", мир.getRegistryKey().getValue(), список.size(), ((Set)entry.getValue()).size()));
            }
            верх.getPersistentStateManager().save();
            Path данные = сервер.getSavePath(WorldSavePath.ROOT).resolve("data");
            Path path = куда.resolve("данные");
            Files.createDirectories(path, new FileAttribute[0]);
            if (Files.isDirectory(данные, new LinkOption[0])) {
                try (Stream<Path> файлы = Files.list(данные);){
                    Iterator<Path> итератор = файлы.iterator();
                    while (итератор.hasNext()) {
                        Path ф2 = итератор.next();
                        if (!ф2.getFileName().toString().startsWith("mcfriend_")) continue;
                        Files.copy(ф2, path.resolve(ф2.getFileName()), new CopyOption[0]);
                    }
                }
            }
            Files.writeString(куда.resolve("что.txt"), (CharSequence)что.toString(), new OpenOption[0]);
            try (Stream<Path> все = Files.walk(куда, new FileVisitOption[0]);){
                байт = все.filter(x$0 -> Files.isRegularFile(x$0, new LinkOption[0])).mapToLong(ф -> ф.toFile().length()).sum();
            }
            McFriend.LOGGER.info("ОТМЕТКА {} | снимок мира: {} — кусков {}, Борь {}, {} КБ, {} мс", new Object[]{номер, куда.getFileName(), всего, борь, байт / 1024L, (System.nanoTime() - начал) / 1000000L});
        }
        catch (Exception беда) {
            McFriend.LOGGER.warn("ОТМЕТКА {} | снимок мира не сохранился: {}", номер, беда.toString());
        }
    }

    private static void вокруг(Map<ServerWorld, Set<ChunkPos>> куски, ServerWorld мир, ChunkPos середина) {
        Set<ChunkPos> свои = куски.computeIfAbsent(мир, м -> new LinkedHashSet<>());
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                свои.add(new ChunkPos(середина.x + dx, середина.z + dz));
            }
        }
    }

    private static String имяФайла(ServerWorld мир) {
        return мир.getRegistryKey().getValue().toString().replace(':', '_').replace('/', '_');
    }
}

