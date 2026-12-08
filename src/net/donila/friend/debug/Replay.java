/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Move;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageSources;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3f;

public final class Replay {
    public static final String МЕТКА = "mcfriend_povtor";
    static final Path ПАПКА = Path.of(System.getProperty("mcfriend.replays", "Z:\\стенд-сервер\\отчёты\\повторы"), new String[0]);
    private static final int ДО_БЕДЫ = 400;
    private static final int ЧАСТИЦЫ_КАЖДЫЕ = 10;
    private static final int ФЛАГИ = 50;
    private static Показ идёт;
    private static final int КАНАЛ_ПОВТОРА = 3;

    private Replay() {
    }

    private static Запись прочитать(Path файл) throws IOException {
        Запись з = new Запись();
        RegistryWrapper.Impl реестр = Registries.BLOCK.getReadOnlyWrapper();
        try (ReplayInput input = ReplayInput.open(файл, false)) {
        String строка;
        while ((строка = input.readLine()) != null) {
            if (строка.isEmpty() || строка.startsWith("#")) continue;
            String[] ч = строка.split(" ");
            try {
                switch (ч[0]) {
                    case "поход": {
                        з.номер = Integer.parseInt(ч[1]);
                        break;
                    }
                    case "сид": {
                        з.сид = Long.parseLong(ч[1]);
                        break;
                    }
                    case "цель": {
                        з.цель = new BlockPos(Integer.parseInt(ч[1]), Integer.parseInt(ч[2]), Integer.parseInt(ч[3]));
                        break;
                    }
                    case "т": {
                        int тик = Integer.parseInt(ч[1]);
                        int index = ReplayInput.frameIndex(з.первый, з.кадры.size(), тик);
                        Кадр frame = new Кадр(ReplayInput.coordinate(ч[2]), ReplayInput.coordinate(ч[3]), ReplayInput.coordinate(ч[4]), ReplayInput.finiteFloat(ч[5]), ReplayInput.finiteFloat(ч[6]), ReplayInput.finiteFloat(ч[7]), ReplayInput.finiteFloat(ч[8]), ReplayInput.finiteFloat(ч[9]), Integer.parseInt(ч[10]), ч[11], Integer.parseInt(ч[12]));
                        if (з.первый < 0) з.первый = тик;
                        while (з.кадры.size() < index) з.кадры.add(з.кадры.getLast());
                        з.кадры.add(frame);
                        break;
                    }
                    case "б": {
                        з.блоки.add(new Блок(Integer.parseInt(ч[1]), new BlockPos(Integer.parseInt(ч[2]), Integer.parseInt(ч[3]), Integer.parseInt(ч[4])), BlockArgumentParser.block((RegistryWrapper)реестр, (String)ч[5], (boolean)false).blockState(), BlockArgumentParser.block((RegistryWrapper)реестр, (String)ч[6], (boolean)false).blockState()));
                        break;
                    }
                    case "п": {
                        ArrayList<BlockPos> куда = new ArrayList<BlockPos>();
                        ArrayList<String> виды = new ArrayList<String>();
                        if (!"-".equals(ч[3])) {
                            for (String ход : ч[3].split(";")) {
                                String[] к = ход.split(",");
                                куда.add(new BlockPos(Integer.parseInt(к[0]), Integer.parseInt(к[1]), Integer.parseInt(к[2])));
                                виды.add(к[3]);
                            }
                        }
                        з.пути.put(Integer.parseInt(ч[1]), new Путь(куда, виды));
                        break;
                    }
                    case "р": {
                        з.руки.put(Integer.parseInt(ч[1]), ч[2]);
                        break;
                    }
                    case "м": {
                        з.взмахи.add(Integer.parseInt(ч[1]));
                        break;
                    }
                    case "у": {
                        з.удары.put(Integer.parseInt(ч[1]), ч[2]);
                        break;
                    }
                    case "мб": {
                        з.злые.computeIfAbsent(Integer.parseInt(ч[1]), т -> new ArrayList<>()).add(new Злой(Integer.parseInt(ч[2]), ч[3], ReplayInput.coordinate(ч[4]), ReplayInput.coordinate(ч[5]), ReplayInput.coordinate(ч[6]), ReplayInput.finiteFloat(ч[7]), ReplayInput.finiteFloat(ч[8]), ReplayInput.finiteFloat(ч[9]), "1".equals(ч[10]), ч[11]));
                        break;
                    }
                    case "ты": {
                        з.ты.put(Integer.parseInt(ч[1]), new Игрок(ReplayInput.coordinate(ч[2]), ReplayInput.coordinate(ч[3]), ReplayInput.coordinate(ч[4]), ReplayInput.finiteFloat(ч[5]), "1".equals(ч[6])));
                        break;
                    }
                    case "д": {
                        з.дела.put(Integer.parseInt(ч[1]), ч.length > 2 ? ч[2].replace('_', ' ') : "");
                        break;
                    }
                    case "с": {
                        з.слова.put(Integer.parseInt(ч[1]), ч.length > 2 ? ч[2].replace('_', ' ') : "");
                        break;
                    }
                    case "итог": {
                        з.итог = ч[1].replace('_', ' ');
                        з.почему = ч[2].replace('_', ' ');
                        break;
                    }
                }
            }
            catch (CommandSyntaxException | RuntimeException плохо) {
                ++з.плохих;
            }
        }
        }
        з.блоки.sort(java.util.Comparator.comparingInt(Блок::тик));
        return з;
    }

    public static String начать(ServerWorld мир, int номер, ServerPlayerEntity кто) {
        Запись з;
        Path файл = ПАПКА.resolve("поход-" + номер + ".txt");
        if (!Files.exists(файл, new LinkOption[0])) {
            return "Нет записи " + String.valueOf(файл) + ". Прогони походы на стенде.";
        }
        try {
            з = Replay.прочитать(файл);
        }
        catch (IOException беда) {
            return "Запись не читается: " + беда.getMessage();
        }
        if (з.кадры.isEmpty()) {
            return "В записи нет ни одного кадра.";
        }
        Replay.стоп();
        идёт = new Показ(з, мир, кто == null ? null : кто.getUuid());
        StringBuilder ответ = new StringBuilder(String.format(Locale.ROOT, "Повтор похода %d: %s%s, %.0f с.", з.номер, з.итог, "-".equals(з.почему) ? "" : " (" + з.почему + ")", (double)з.кадры.size() / 20.0));
        Path мирФайл = ПАПКА.resolve("поход-" + номер + ".мир");
        if (Files.exists(мирФайл, new LinkOption[0])) {
            try {
                int поменяли = 0;
                for (Клетка к : Replay.вокруг(мирФайл)) {
                    BlockState было = идёт.access.read(к.где());
                    if (было != null && идёт.changes.apply(идёт.access, к.где(), было, к.как())) ++поменяли;
                }
                ответ.append(" Мир вокруг пути — как на стенде: поправлено блоков ").append(поменяли).append('.');
            }
            catch (CommandSyntaxException | IOException | RuntimeException беда) {
                ответ.append(" Мир вокруг пути не прочитался: ").append(беда.getMessage()).append('.');
            }
        } else {
            ответ.append(" Мира вокруг пути в записи нет — деревья и корни могут не совпасть.");
        }
        if (з.сид != Long.MIN_VALUE && мир.getSeed() != з.сид) {
            ответ.append(" ВНИМАНИЕ: у этого мира сид ").append(мир.getSeed()).append(", а у записи ").append(з.сид).append(" — рельеф не совпадёт.");
        }
        if (з.плохих > 0) {
            ответ.append(" Строк не прочитано: ").append(з.плохих).append('.');
        }
        if (кто != null) {
            Кадр к = з.кадры.get(0);
            кто.teleport(мир, к.x() - 4.0, к.y() + 3.0, к.z(), -90.0f, 25.0f);
        }
        return ответ.toString();
    }

    public static void стоп() {
        Показ п = идёт;
        if (п == null) {
            return;
        }
        идёт = null;
        int skipped = п.changes.restore(п.access);
        if (skipped > 0) McFriend.LOGGER.warn("Replay: {} cells not restored (external change or unavailable)", skipped);
        if (п.актёр != null && !п.актёр.isRemoved()) {
            п.актёр.discard();
        }
        п.куклы.values().forEach(Entity::discard);
        п.куклы.clear();
        if (п.ты != null) {
            п.ты.discard();
        }
    }

    private static List<Клетка> вокруг(Path файл) throws IOException, CommandSyntaxException {
        RegistryWrapper.Impl реестр = Registries.BLOCK.getReadOnlyWrapper();
        ArrayList<BlockState> палитра = new ArrayList<BlockState>();
        ArrayList<Клетка> клетки = new ArrayList<Клетка>();
        try (ReplayInput чтение = ReplayInput.open(файл, true)) {
            String строка;
            while ((строка = чтение.readLine()) != null) {
                String[] ч = строка.split(" ");
                if ("з".equals(ч[0])) {
                    палитра.add(BlockArgumentParser.block((RegistryWrapper)реестр, (String)ч[2], (boolean)false).blockState());
                    continue;
                }
                if (!"в".equals(ч[0])) continue;
                клетки.add(new Клетка(new BlockPos(Integer.parseInt(ч[1]), Integer.parseInt(ч[2]), Integer.parseInt(ч[3])), (BlockState)палитра.get(Integer.parseInt(ч[4]))));
            }
        }
        return клетки;
    }

    public static Entity актёр() {
        Показ п = идёт;
        return п == null ? null : п.актёр;
    }

    public static int тикПоказа() {
        Показ п = идёт;
        return п == null || п.актёр == null ? -1 : п.тик();
    }

    private static void тик(MinecraftServer сервер) {
        boolean конец;
        Показ п = идёт;
        if (п == null) {
            return;
        }
        ++п.тики;
        if (п.актёр == null || п.актёр.isRemoved()) {
            п.актёр = null;
            Кадр к = п.кадр();
            if (!п.мир.shouldTickEntity(BlockPos.ofFloored((double)к.x(), (double)к.y(), (double)к.z()))) {
                return;
            }
            if (п.тики % 20L != 1L) return;
            Replay.завестиАктёра(п);
            if (п.актёр == null) return;
            Replay.применитьДо(п, п.тик(), false);
            п.показан = п.тик();
        }
        if (!п.пауза) {
            п.позиция = Math.min((double)п.всего(), п.позиция + п.скорость);
        }
        int сейчас = п.тик();
        Replay.применитьДо(п, сейчас, true);
        for (int т = п.показан + 1; т <= сейчас; ++т) {
            String сказал;
            String чем;
            if (п.запись.взмахи.contains(т)) {
                п.актёр.swingHand(Hand.MAIN_HAND);
            }
            if ((чем = п.запись.удары.get(т)) != null) {
                п.мир.sendEntityDamage((Entity)п.актёр, Replay.удар((Entity)п.актёр, чем));
            }
            if ((сказал = п.запись.слова.get(т)) == null) continue;
            Replay.сказать(п, "Боря: «" + сказал + "»");
        }
        п.показан = Math.max(п.показан, сейчас);
        Replay.рука(п, false);
        Replay.поставить(п);
        Replay.вокруг(п);
        boolean bl = конец = п.позиция >= (double)п.всего();
        if (конец && "погиб".equals(п.запись.итог) && !п.умер) {
            п.мир.sendEntityStatus((Entity)п.актёр, (byte)3);
            п.умер = true;
        }
        if (конец && !п.сказалКонец) {
            п.сказалКонец = true;
            Replay.сказать(п, "Конец записи: " + п.запись.итог + (String)("-".equals(п.запись.почему) ? "" : " (" + п.запись.почему + ")") + ". Назад — /повтор беда или /повтор тик N, убрать — /повтор стоп.");
        }
        Replay.надписи(п);
    }

    private static void завестиАктёра(Показ п) {
        WalkerEntity актёр = (WalkerEntity)ModEntities.WALKER.create((World)п.мир);
        if (актёр == null) {
            return;
        }
        актёр.addCommandTag(МЕТКА);
        актёр.setAiDisabled(true);
        актёр.setNoGravity(true);
        актёр.setInvulnerable(true);
        Кадр к = п.кадр();
        актёр.refreshPositionAndAngles(к.x(), к.y(), к.z(), к.поворот(), к.наклон());
        актёр.setHeadYaw(к.голова());
        актёр.setBodyYaw(к.тело());
        п.актёр = актёр;
        п.умер = false;
        п.надпись = "";
        Replay.рука(п, true);
        if (!п.мир.spawnEntity(актёр)) {
            п.актёр = null;
            актёр.discard();
        }
    }

    private static void поставить(Показ п) {
        List<Кадр> кадры = п.запись.кадры;
        int i = MathHelper.clamp((int)((int)Math.floor(п.позиция)), (int)0, (int)(кадры.size() - 1));
        int j = Math.min(i + 1, кадры.size() - 1);
        float доля = (float)(п.позиция - Math.floor(п.позиция));
        Кадр а = кадры.get(i);
        Кадр б = кадры.get(j);
        п.актёр.setPosition(MathHelper.lerp((double)доля, (double)а.x(), (double)б.x()), MathHelper.lerp((double)доля, (double)а.y(), (double)б.y()), MathHelper.lerp((double)доля, (double)а.z(), (double)б.z()));
        п.актёр.setYaw(MathHelper.lerpAngleDegrees((float)доля, (float)а.поворот(), (float)б.поворот()));
        п.актёр.setBodyYaw(MathHelper.lerpAngleDegrees((float)доля, (float)а.тело(), (float)б.тело()));
        п.актёр.setHeadYaw(MathHelper.lerpAngleDegrees((float)доля, (float)а.голова(), (float)б.голова()));
        п.актёр.setPitch(MathHelper.lerp((float)доля, (float)а.наклон(), (float)б.наклон()));
        п.актёр.setVelocity(Vec3d.ZERO);
    }

    private static void вокруг(Показ п) {
        HashSet<Integer> есть = new HashSet<Integer>();
        for (Злой з : п.запись.злые.getOrDefault(п.тик(), List.of())) {
            MobEntity кукла = п.куклы.get(з.id());
            if (кукла == null || кукла.isRemoved()) {
                кукла = Replay.завестиКуклу(п, з);
            }
            if (кукла == null) continue;
            есть.add(з.id());
            кукла.setPosition(з.x(), з.y(), з.z());
            кукла.setYaw(з.поворот());
            кукла.setBodyYaw(з.тело());
            кукла.setHeadYaw(з.голова());
            кукла.setVelocity(Vec3d.ZERO);
        }
        п.куклы.entrySet().removeIf(е -> {
            if (есть.contains(е.getKey())) {
                return false;
            }
            ((MobEntity)е.getValue()).discard();
            return true;
        });
        Игрок ты = п.запись.ты.get(п.тик());
        if (ты == null) {
            if (п.ты != null) {
                п.ты.discard();
                п.ты = null;
            }
            return;
        }
        if (п.ты == null || п.ты.isRemoved()) {
            ArmorStandEntity стойка = (ArmorStandEntity)EntityType.ARMOR_STAND.create((World)п.мир);
            if (стойка == null) {
                return;
            }
            стойка.addCommandTag(МЕТКА);
            стойка.setNoGravity(true);
            стойка.setInvulnerable(true);
            стойка.refreshPositionAndAngles(ты.x(), ты.y(), ты.z(), ты.поворот(), 0.0f);
            п.ты = стойка;
            if (!п.мир.spawnEntity(стойка)) {
                п.ты = null;
                стойка.discard();
                return;
            }
        }
        п.ты.setPosition(ты.x(), ты.y(), ты.z());
        п.ты.setYaw(ты.поворот());
        п.ты.setCustomName(п.надписи ? Text.literal((String)(ты.наблюдатель() ? "ТЫ (наблюдатель)" : "ТЫ")) : null);
        п.ты.setCustomNameVisible(п.надписи);
    }

    private static MobEntity завестиКуклу(Показ п, Злой з) {
        Entity var3_2 = EntityType.get((String)з.тип()).map(т -> т.create((World)п.мир)).orElse(null);
        if (!(var3_2 instanceof MobEntity)) {
            return null;
        }
        MobEntity кукла = (MobEntity)var3_2;
        кукла.addCommandTag(МЕТКА);
        кукла.setAiDisabled(true);
        кукла.setNoGravity(true);
        кукла.setInvulnerable(true);
        кукла.setSilent(true);
        кукла.setBaby(з.ребёнок());
        кукла.equipStack(EquipmentSlot.MAINHAND, new ItemStack((ItemConvertible)Registries.ITEM.get(Identifier.of((String)з.рука()))));
        кукла.refreshPositionAndAngles(з.x(), з.y(), з.z(), з.поворот(), 0.0f);
        п.куклы.put(з.id(), кукла);
        if (!п.мир.spawnEntity(кукла)) {
            п.куклы.remove(з.id());
            кукла.discard();
            return null;
        }
        return кукла;
    }

    private static void применитьДо(Показ п, int тик, boolean живьём) {
        Блок б;
        List<Блок> блоки = п.запись.блоки;
        while (п.применено < блоки.size() && блоки.get(п.применено).тик() <= тик) {
            int index = п.применено++;
            б = блоки.get(index);
            if (!п.changes.apply(п.access, б.где(), б.было(), б.стало())) continue;
            п.applied.set(index);
            if (!живьём) continue;
            Replay.эффект(п.мир, б);
        }
        while (п.применено > 0 && блоки.get(п.применено - 1).тик() > тик) {
            int index = --п.применено;
            б = блоки.get(index);
            if (п.applied.get(index)) {
                п.changes.apply(п.access, б.где(), б.стало(), б.было());
                п.applied.clear(index);
            }
        }
    }

    private static boolean пусто(BlockState блок) {
        return блок.isAir() || блок.getBlock() instanceof FluidBlock;
    }

    private static void эффект(ServerWorld мир, Блок б) {
        if (!Replay.пусто(б.было()) && Replay.пусто(б.стало())) {
            мир.syncWorldEvent(2001, б.где(), Block.getRawIdFromState((BlockState)б.было()));
        } else if (Replay.пусто(б.было()) && !Replay.пусто(б.стало())) {
            BlockSoundGroup звук = б.стало().getSoundGroup();
            мир.playSound(null, б.где(), звук.getPlaceSound(), SoundCategory.BLOCKS, (звук.getVolume() + 1.0f) / 2.0f, звук.getPitch() * 0.8f);
        }
    }

    private static void рука(Показ п, boolean всегда) {
        Map.Entry<Integer, String> было = п.запись.руки.floorEntry(п.тик());
        String надо = было == null ? "minecraft:air" : было.getValue();
        String сейчас = Registries.ITEM.getId(п.актёр.getMainHandStack().getItem()).toString();
        if (всегда || !сейчас.equals(надо)) {
            Identifier id = Identifier.tryParse(надо);
            п.актёр.setStackInHand(Hand.MAIN_HAND, id == null ? ItemStack.EMPTY : new ItemStack(Registries.ITEM.get(id)));
        }
    }

    private static DamageSource удар(Entity кому, String чем) {
        DamageSources источники = кому.getDamageSources();
        return switch (чем) {
            case "drown" -> источники.drown();
            case "inWall" -> источники.inWall();
            case "lava" -> источники.lava();
            case "inFire" -> источники.inFire();
            case "onFire" -> источники.onFire();
            case "fall" -> источники.fall();
            default -> источники.generic();
        };
    }

    private static void перейти(Показ п, int тик) {
        п.позиция = MathHelper.clamp((int)(тик - п.запись.первый), (int)0, (int)п.всего());
        п.сказалКонец = false;
        if (п.умер && п.актёр != null) {
            п.актёр.discard();
            п.актёр = null;
        }
        if (п.актёр != null) {
            Replay.применитьДо(п, п.тик(), false);
            Replay.рука(п, true);
            Replay.поставить(п);
        }
        п.показан = п.тик();
    }

    private static void надписи(Показ п) {
        Кадр к = п.кадр();
        int пузыри = MathHelper.clamp((int)((int)Math.ceil((double)к.воздух() / 30.0)), (int)0, (int)10);
        Map.Entry<Integer, String> дело = п.запись.дела.floorEntry(п.тик());
        String надпись = (String)(дело == null ? "" : дело.getValue() + " · ") + Replay.ход(п, к) + " · воздух " + пузыри + "/10 · хп " + Math.round(к.хп());
        if (п.надписи) {
            if (!надпись.equals(п.надпись)) {
                п.актёр.setCustomName((Text)Text.literal((String)надпись));
            }
            п.актёр.setCustomNameVisible(true);
            п.надпись = надпись;
        } else if (!п.надпись.isEmpty()) {
            п.актёр.setCustomName(null);
            п.актёр.setCustomNameVisible(false);
            п.надпись = "";
        }
        ServerPlayerEntity кто = Replay.игрок(п);
        if (кто == null) {
            return;
        }
        if (п.тики % 4L == 0L) {
            кто.sendMessage((Text)Text.literal((String)String.format(Locale.ROOT, "повтор %d · %.1f с из %.1f · ×%s%s · %s", п.запись.номер, п.позиция / 20.0, (double)п.всего() / 20.0, Replay.скорость(п.скорость), п.пауза ? " · пауза" : "", надпись)), true);
        }
        if (п.тики % 10L == 0L) {
            Replay.линия(п, кто, к);
        }
    }

    private static void линия(Показ п, ServerPlayerEntity кто, Кадр к) {
        Map.Entry<Integer, Путь> e = п.запись.пути.floorEntry(п.тик());
        ArrayList<BlockPos> шаги = new ArrayList<BlockPos>();
        ArrayList<Integer> виды = new ArrayList<Integer>();
        int шаг = -1;
        if (п.надписи && e != null && !e.getValue().куда().isEmpty()) {
            Путь путь = e.getValue();
            шаги.add(п.актёр.getBlockPos());
            шаги.addAll(путь.куда());
            for (String вид : путь.виды()) {
                int номер = 0;
                try {
                    номер = Move.Kind.valueOf(вид).ordinal();
                }
                catch (IllegalArgumentException illegalArgumentException) {
                    // empty catch block
                }
                виды.add(номер);
            }
            шаг = Math.max(0, к.шаг());
        }
        if (ServerPlayNetworking.canSend(кто, RouteReport.TYPE)) {
            ServerPlayNetworking.send(кто, new RouteReport(п.актёр.getId(), шаги, виды, шаг, п.надписи ? п.запись.цель : null, 3));
        }
        if (п.надписи) {
            for (int h = 0; h < 4; ++h) {
                п.мир.spawnParticles(кто, (ParticleEffect)new DustParticleEffect(new Vector3f(0.6f, 0.3f, 1.0f), 2.0f), true, (double)п.запись.цель.getX() + 0.5, (double)п.запись.цель.getY() + 0.5 + (double)h, (double)п.запись.цель.getZ() + 0.5, 2, 0.1, 0.1, 0.1, 0.0);
            }
        }
    }

    private static String ход(Показ п, Кадр к) {
        Map.Entry<Integer, Путь> путь = п.запись.пути.floorEntry(п.тик());
        String ход = путь == null || к.шаг() < 0 || к.шаг() >= путь.getValue().виды().size() ? "стоит" : Replay.словом(путь.getValue().виды().get(к.шаг()));
        return к.флаги().contains("d") ? ход + " · думает" : ход;
    }

    private static String словом(String вид) {
        return switch (вид) {
            case "WALK" -> "шаг";
            case "DIAGONAL" -> "наискось";
            case "ASCEND" -> "вверх";
            case "DESCEND" -> "вниз";
            case "JUMP" -> "прыжок";
            case "DROP" -> "сход";
            case "DIG" -> "копает";
            case "DOOR" -> "дверь";
            case "SWIM" -> "плывёт";
            case "LADDER" -> "лестница";
            case "BRIDGE" -> "мост";
            case "PILLAR" -> "столб";
            default -> вид;
        };
    }

    private static String скорость(double скорость) {
        return скорость == Math.rint(скорость) ? String.valueOf((int)скорость) : String.format(Locale.ROOT, "%.2f", скорость).replaceAll("0+$", "");
    }

    private static ServerPlayerEntity игрок(Показ п) {
        return п.кто == null ? null : п.мир.getServer().getPlayerManager().getPlayer(п.кто);
    }

    private static void сказать(Показ п, String текст) {
        ServerPlayerEntity кто = Replay.игрок(п);
        if (кто != null) {
            кто.sendMessage((Text)Text.literal((String)текст));
        }
    }

    public static void register() {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
            return;
        }
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"повтор").requires(кто -> кто.hasPermissionLevel(2))).executes(c -> Replay.список((ServerCommandSource)c.getSource()))).then(CommandManager.argument((String)"номер", (ArgumentType)IntegerArgumentType.integer((int)1)).executes(c -> Replay.пуск((ServerCommandSource)c.getSource(), IntegerArgumentType.getInteger((CommandContext)c, (String)"номер"))))).then(CommandManager.literal((String)"пауза").executes(c -> Replay.сПоказом((ServerCommandSource)c.getSource(), п -> {
            п.пауза = !п.пауза;
            return п.пауза ? "Пауза. Ещё раз /повтор пауза — дальше." : "Дальше.";
        })))).then(CommandManager.literal((String)"скорость").then(CommandManager.argument((String)"во_сколько", (ArgumentType)DoubleArgumentType.doubleArg((double)0.05, (double)4.0)).executes(c -> Replay.сПоказом((ServerCommandSource)c.getSource(), п -> {
            п.скорость = DoubleArgumentType.getDouble((CommandContext)c, (String)"во_сколько");
            return "Скорость ×" + Replay.скорость(п.скорость) + ".";
        }))))).then(CommandManager.literal((String)"беда").executes(c -> Replay.сПоказом((ServerCommandSource)c.getSource(), п -> {
            Replay.перейти(п, п.запись.последний() - 400);
            п.пауза = false;
            return "За 20 секунд до конца записи.";
        })))).then(CommandManager.literal((String)"тик").then(CommandManager.argument((String)"n", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(c -> Replay.сПоказом((ServerCommandSource)c.getSource(), п -> {
            Replay.перейти(п, IntegerArgumentType.getInteger((CommandContext)c, (String)"n"));
            return "Тик " + п.тик() + " из " + п.запись.последний() + ".";
        }))))).then(CommandManager.literal((String)"надписи").executes(c -> Replay.сПоказом((ServerCommandSource)c.getSource(), п -> {
            п.надписи = !п.надписи;
            return п.надписи ? "Надписи и путь включены." : "Надписи и путь выключены — можно снимать.";
        })))).then(CommandManager.literal((String)"стоп").executes(c -> {
            boolean был = идёт != null;
            Replay.стоп();
            ((ServerCommandSource)c.getSource()).sendFeedback(() -> Text.literal((String)(был ? "Повтор убран, блоки вернул как было." : "Повтора нет.")), false);
            return 1;
        }))));
        ServerTickEvents.END_SERVER_TICK.register(Replay::тик);
        ServerLifecycleEvents.SERVER_STOPPING.register(сервер -> Replay.стоп());
        ServerEntityEvents.ENTITY_LOAD.register((сущность, мир) -> {
            Показ п = идёт;
            if (сущность.getCommandTags().contains(МЕТКА) && (п == null || п.актёр != сущность && п.ты != сущность && !п.куклы.containsValue(сущность))) {
                сущность.discard();
            }
        });
    }

    private static int пуск(ServerCommandSource кто, int номер) {
        String ответ = Replay.начать(кто.getServer().getOverworld(), номер, кто.getPlayer());
        кто.sendFeedback(() -> Text.literal((String)ответ), false);
        return 1;
    }

    private static int сПоказом(ServerCommandSource кто, Function<Показ, String> что) {
        Показ п = идёт;
        if (п == null) {
            кто.sendError((Text)Text.literal((String)"Повтора нет. Начать: /повтор <номер>."));
            return 0;
        }
        String ответ = что.apply(п);
        кто.sendFeedback(() -> Text.literal((String)ответ), false);
        return 1;
    }

    private static int список(ServerCommandSource кто) {
        TreeMap<Integer, String> всё = new TreeMap<Integer, String>();
        try (DirectoryStream<Path> файлы = Files.newDirectoryStream(ПАПКА, "поход-*.txt");){
            for (Path path : файлы) {
                String имя = path.getFileName().toString();
                int номер = Integer.parseInt(имя.substring("поход-".length(), имя.length() - ".txt".length()));
                Object итог = "не дописан";
                try (ReplayInput input = ReplayInput.open(path, false)) {
                String строка;
                while ((строка = input.readLine()) != null) {
                    if (!строка.startsWith("итог ")) continue;
                    String[] ч = строка.split(" ");
                    итог = ч[1].replace('_', ' ') + (String)("-".equals(ч[2]) ? "" : " (" + ч[2].replace('_', ' ') + ")") + String.format(Locale.ROOT, ", %.0f с", (double)Integer.parseInt(ч[3]) / 20.0);
                }
                }
                всё.put(номер, (String)итог);
            }
        }
        catch (IOException | RuntimeException беда) {
            кто.sendError((Text)Text.literal((String)("Записи не читаются: " + String.valueOf(ПАПКА) + " — " + беда.getMessage())));
            return 0;
        }
        if (всё.isEmpty()) {
            кто.sendError((Text)Text.literal((String)("Записей нет в " + String.valueOf(ПАПКА) + ". Прогони походы на стенде.")));
            return 0;
        }
        StringBuilder текст = new StringBuilder("Записи походов:");
        for (Map.Entry entry : всё.entrySet()) {
            текст.append("\n  ").append(entry.getKey()).append(" — ").append((String)entry.getValue());
        }
        текст.append("\nПоказать: /повтор <номер>.");
        кто.sendFeedback(() -> Text.literal((String)текст.toString()), false);
        return 1;
    }

    private static final class Запись {
        int номер;
        long сид = Long.MIN_VALUE;
        BlockPos цель = BlockPos.ORIGIN;
        String итог = "?";
        String почему = "-";
        int первый = -1;
        int плохих;
        final List<Кадр> кадры = new ArrayList<Кадр>();
        final List<Блок> блоки = new ArrayList<Блок>();
        final TreeMap<Integer, Путь> пути = new TreeMap<>();
        final TreeMap<Integer, String> руки = new TreeMap<>();
        final Set<Integer> взмахи = new HashSet<Integer>();
        final TreeMap<Integer, String> удары = new TreeMap<>();
        final Map<Integer, List<Злой>> злые = new HashMap<Integer, List<Злой>>();
        final Map<Integer, Игрок> ты = new HashMap<Integer, Игрок>();
        final TreeMap<Integer, String> дела = new TreeMap<>();
        final Map<Integer, String> слова = new HashMap<Integer, String>();

        private Запись() {
        }

        int последний() {
            return this.первый + this.кадры.size() - 1;
        }
    }

    private record Кадр(double x, double y, double z, float поворот, float тело, float голова, float наклон, float хп, int воздух, String флаги, int шаг) {
    }

    private record Блок(int тик, BlockPos где, BlockState было, BlockState стало) {
    }

    private record Путь(List<BlockPos> куда, List<String> виды) {
    }

    private record Злой(int id, String тип, double x, double y, double z, float поворот, float тело, float голова, boolean ребёнок, String рука) {
    }

    private record Игрок(double x, double y, double z, float поворот, boolean наблюдатель) {
    }

    private static final class Показ {
        final Запись запись;
        final ServerWorld мир;
        final UUID кто;
        WalkerEntity актёр;
        final Map<Integer, MobEntity> куклы = new HashMap<Integer, MobEntity>();
        ArmorStandEntity ты;
        double позиция;
        int применено;
        final ReplayChanges<BlockPos, BlockState> changes = new ReplayChanges<>();
        final java.util.BitSet applied = new java.util.BitSet();
        final ReplayChanges.Access<BlockPos, BlockState> access;
        int показан;
        double скорость = 1.0;
        boolean пауза;
        boolean надписи = true;
        boolean умер;
        boolean сказалКонец;
        String надпись = "";
        long тики;

        Показ(Запись запись, ServerWorld мир, UUID кто) {
            this.запись = запись;
            this.мир = мир;
            this.access = new ReplayChanges.Access<>() {
                @Override public BlockState read(BlockPos key) {
                    if (!net.donila.friend.net.WorldAccess.available(мир, key)) return null;
                    BlockState state = мир.getBlockState(key);
                    return net.donila.friend.net.WorldAccess.ordinaryBlock(state) ? state : null;
                }
                @Override public boolean write(BlockPos key, BlockState expected, BlockState next) {
                    return expected.equals(read(key))
                            && net.donila.friend.net.WorldAccess.ordinaryBlock(next)
                            && мир.setBlockState(key, next, 50)
                            && мир.getBlockState(key).equals(next);
                }
            };
            this.кто = кто;
            this.показан = запись.первый;
        }

        int тик() {
            return this.запись.первый + (int)Math.floor(this.позиция);
        }

        int всего() {
            return this.запись.кадры.size() - 1;
        }

        Кадр кадр() {
            return this.запись.кадры.get(MathHelper.clamp((int)((int)Math.floor(this.позиция)), (int)0, (int)this.всего()));
        }
    }

    private record Клетка(BlockPos где, BlockState как) {
    }
}

