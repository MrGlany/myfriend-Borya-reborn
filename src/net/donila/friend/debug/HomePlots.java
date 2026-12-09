/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import net.donila.friend.debug.CavePlots;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.command.CommandSource;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.structure.StructureStart;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.WorldAccess;

public final class HomePlots {
    public static final int ШАГ = 20;
    public static final int РЯД = 10;
    public static final int СЕРЕДИНА = 10;
    public static final int БЕТОН = 2;
    private static final int ЯКОРЕЙ = 15;
    static final int ТИХО = 18;
    private static final int ВЫСОТА = 12;
    private static final Block[][] МАТЕРИАЛЫ = new Block[][]{{Blocks.DIRT, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.NETHERRACK}, {Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLED_DEEPSLATE, Blocks.MOSSY_COBBLESTONE}, {Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.OAK_LOG, Blocks.SPRUCE_LOG}, {Blocks.STONE_BRICKS, Blocks.BRICKS, Blocks.WHITE_WOOL, Blocks.WHITE_CONCRETE, Blocks.TERRACOTTA, Blocks.QUARTZ_BLOCK, Blocks.POLISHED_ANDESITE, Blocks.SANDSTONE, Blocks.DEEPSLATE_BRICKS, Blocks.MUD_BRICKS}};
    private static final Block[] КРЫШИ = new Block[]{Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.OAK_SLAB, Blocks.SPRUCE_SLAB, Blocks.DIRT};
    private static final Block[] КРОВАТИ = new Block[]{Blocks.RED_BED, Blocks.BLUE_BED, Blocks.GREEN_BED, Blocks.YELLOW_BED, Blocks.WHITE_BED, Blocks.BROWN_BED};
    private static final Block[] КОВРЫ = new Block[]{Blocks.RED_CARPET, Blocks.BLUE_CARPET, Blocks.GREEN_CARPET, Blocks.YELLOW_CARPET, Blocks.WHITE_CARPET, Blocks.BROWN_CARPET};
    private static final Block[] ГОРШКИ = new Block[]{Blocks.POTTED_POPPY, Blocks.POTTED_DANDELION, Blocks.POTTED_FERN, Blocks.POTTED_OAK_SAPLING};
    private static final String[] ДОМА = new String[]{"поле.txt", "участки.tsv", "итог.tsv"};
    private static final String[] ПЕЩЕРЫ = new String[]{"пещеры.txt", "пещеры-участки.tsv", "итог-пещеры.tsv"};

    private HomePlots() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
            return;
        }
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"калибровка").requires(кто -> кто.hasPermissionLevel(2))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"строить").executes(c -> HomePlots.строить((ServerCommandSource)c.getSource(), 1L))).then(CommandManager.argument((String)"зерно", (ArgumentType)LongArgumentType.longArg()).executes(c -> HomePlots.строить((ServerCommandSource)c.getSource(), LongArgumentType.getLong((CommandContext)c, (String)"зерно")))))).then(((LiteralArgumentBuilder)CommandManager.literal((String)"пещеры").executes(c -> HomePlots.пещеры((ServerCommandSource)c.getSource(), 1L))).then(CommandManager.argument((String)"зерно", (ArgumentType)LongArgumentType.longArg()).executes(c -> HomePlots.пещеры((ServerCommandSource)c.getSource(), LongArgumentType.getLong((CommandContext)c, (String)"зерно")))))).then(CommandManager.literal((String)"итог").executes(c -> HomePlots.итог((ServerCommandSource)c.getSource())))).then(CommandManager.literal((String)"сброс").executes(c -> HomePlots.сброс((ServerCommandSource)c.getSource())))).then(CommandManager.literal((String)"постройка").then(CommandManager.argument((String)"имя", (ArgumentType)StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(Structures.имена(), (SuggestionsBuilder)b)).executes(c -> HomePlots.постройка((ServerCommandSource)c.getSource(), StringArgumentType.getString((CommandContext)c, (String)"имя")))))));
    }

    private static int сброс(ServerCommandSource кто) throws CommandSyntaxException {
        ServerPlayerEntity игрок = кто.getPlayerOrThrow();
        List<BoryaEntity> бори = игрок.getServerWorld().getNonSpectatingEntities(BoryaEntity.class, игрок.getBoundingBox().expand(64.0));
        for (BoryaEntity боря : бори) {
            боря.событияДома().сбросить();
            боря.дом().забыть();
        }
        int сколько = бори.size();
        кто.sendFeedback(() -> Text.literal((String)(сколько == 0 ? "[калибровка] Бори рядом нет — сбрасывать некому" : "[калибровка] события дома и Борин дом сброшены — можно проверять заново")), false);
        return сколько;
    }

    private static int постройка(ServerCommandSource кто, String имя) throws CommandSyntaxException {
        ServerPlayerEntity игрок = кто.getPlayerOrThrow();
        BlockPos где = игрок.getBlockPos().add(8, 0, 8);
        StructureStart начало = Structures.поставить(игрок.getServerWorld(), Identifier.ofVanilla((String)имя), где);
        if (начало == null) {
            кто.sendError((Text)Text.literal((String)("[калибровка] не встала: " + имя)));
            return 0;
        }
        BlockBox рамка = начало.getBoundingBox();
        кто.sendFeedback(() -> Text.literal((String)String.format(Locale.ROOT, "[калибровка] %s: от %d %d %d до %d %d %d", имя, рамка.getMinX(), рамка.getMinY(), рамка.getMinZ(), рамка.getMaxX(), рамка.getMaxY(), рамка.getMaxZ())), false);
        return 1;
    }

    private static int строить(ServerCommandSource кто, long зерно) throws CommandSyntaxException {
        ServerPlayerEntity игрок = кто.getPlayerOrThrow();
        ServerWorld мир = игрок.getServerWorld();
        BlockPos начало = HomePlots.прежнее(мир, ДОМА[0]);
        if (начало == null) {
            int x = игрок.getBlockX() + 3;
            int z = игрок.getBlockZ() + 3;
            начало = new BlockPos(x, мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        }
        int плохо = HomePlots.записать(кто, мир, ДОМА, начало, зерно, HomePlots.поле(мир, начало, 10, 10, зерно));
        BlockPos н = начало;
        кто.sendFeedback(() -> Text.literal((String)String.format(Locale.ROOT, "[калибровка] 100 участков от %d %d %d%s. На белый бетон у таблички — шерсть: зелёная — дом, красная — не дом, жёлтая — не знаю. F9 лучше выключить. Потом /калибровка итог", н.getX(), н.getY(), н.getZ(), плохо == 0 ? "" : ", не встало блоков: " + плохо)), false);
        return 1;
    }

    private static int пещеры(ServerCommandSource кто, long зерно) throws CommandSyntaxException {
        ServerPlayerEntity игрок = кто.getPlayerOrThrow();
        ServerWorld мир = игрок.getServerWorld();
        BlockPos начало = HomePlots.прежнее(мир, ПЕЩЕРЫ[0]);
        BlockPos дома = HomePlots.прежнее(мир, ДОМА[0]);
        if (начало == null && дома != null) {
            начало = дома.add(0, 0, -130);
        }
        if (начало == null) {
            int x = игрок.getBlockX() + 3;
            int z = игрок.getBlockZ() + 3;
            начало = new BlockPos(x, мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        }
        int плохо = HomePlots.записать(кто, мир, ПЕЩЕРЫ, начало, зерно, HomePlots.поле(мир, начало, 6, 6, (угол, номер) -> CavePlots.построить(мир, угол, номер, зерно)));
        BlockPos н = начало;
        кто.sendFeedback(() -> Text.literal((String)String.format(Locale.ROOT, "[калибровка] %d пещерных участков от %d %d %d%s. Шерсть — так же. В этот раз можно заглядывать в сундуки. Потом /калибровка итог", 36, н.getX(), н.getY(), н.getZ(), плохо == 0 ? "" : ", не встало блоков: " + плохо)), false);
        return 1;
    }

    private static int записать(ServerCommandSource кто, ServerWorld мир, String[] файлы, BlockPos начало, long зерно, List<Участок> участки) {
        int неВстало = 0;
        StringBuilder опись = new StringBuilder("номер\tописание\n");
        for (Участок у : участки) {
            неВстало += у.неВстало();
            опись.append(у.номер()).append('\t').append(у.описание()).append('\n');
        }
        try {
            Path папка = HomePlots.папка();
            Files.writeString(папка.resolve(файлы[0]), (CharSequence)String.format(Locale.ROOT, "%s\n%d\n%d %d %d\n%d\n", мир.getServer().getSaveProperties().getLevelName(), мир.getSeed(), начало.getX(), начало.getY(), начало.getZ(), зерно), StandardCharsets.UTF_8, new OpenOption[0]);
            Files.writeString(папка.resolve(файлы[1]), (CharSequence)опись.toString(), StandardCharsets.UTF_8, new OpenOption[0]);
        }
        catch (IOException e) {
            кто.sendError((Text)Text.literal((String)("[калибровка] не записать: " + e.getMessage())));
        }
        return неВстало;
    }

    private static int итог(ServerCommandSource кто) {
        ServerWorld мир = кто.getWorld();
        BlockPos дома = HomePlots.прежнее(мир, ДОМА[0]);
        BlockPos пещеры = HomePlots.прежнее(мир, ПЕЩЕРЫ[0]);
        if (дома == null && пещеры == null) {
            кто.sendError((Text)Text.literal((String)"[калибровка] полей в этом мире нет — сперва /калибровка строить"));
            return 0;
        }
        if (дома != null) {
            HomePlots.итог(кто, мир, ДОМА, дома, 10);
        }
        if (пещеры != null) {
            HomePlots.итог(кто, мир, ПЕЩЕРЫ, пещеры, 6);
        }
        return 1;
    }

    private static void итог(ServerCommandSource кто, ServerWorld мир, String[] файлы, BlockPos начало, int ряд) {
        List<Строка> строки = HomePlots.итог(мир, начало, ряд, ряд);
        HashMap<Integer, String> описания = new HashMap<Integer, String>();
        int да = 0;
        int нет = 0;
        int незнаю = 0;
        try {
            Path папка = HomePlots.папка();
            Path опись = папка.resolve(файлы[1]);
            if (Files.exists(опись, new LinkOption[0])) {
                for (String s : Files.readAllLines(опись, StandardCharsets.UTF_8)) {
                    String[] ч = s.split("\t", 2);
                    if (ч.length != 2 || !ч[0].matches("\\d+")) continue;
                    описания.put(Integer.parseInt(ч[0]), ч[1]);
                }
            }
            StringBuilder s = new StringBuilder(HomePlots.шапка()).append('\n');
            for (Строка с : строки) {
                s.append(HomePlots.строка(с, (String)описания.get(с.номер()))).append('\n');
                if (с.ответ() == null) continue;
                if (с.ответ() == 1.0) {
                    ++да;
                    continue;
                }
                if (с.ответ() == 0.0) {
                    ++нет;
                    continue;
                }
                ++незнаю;
            }
            Files.writeString(папка.resolve(файлы[2]), (CharSequence)s.toString(), StandardCharsets.UTF_8, new OpenOption[0]);
        }
        catch (IOException e) {
            кто.sendError((Text)Text.literal((String)("[калибровка] не записать: " + e.getMessage())));
            return;
        }
        int зелёных = да;
        int красных = нет;
        int жёлтых = незнаю;
        кто.sendFeedback(() -> Text.literal((String)String.format(Locale.ROOT, "[калибровка] %s: дом — %d, не дом — %d, не знаю — %d, без ответа — %d. Записано в run/mcfriend/калибровка/%s", файлы == ПЕЩЕРЫ ? "пещеры" : "дома", зелёных, красных, жёлтых, строки.size() - зелёных - красных - жёлтых, файлы[2])), false);
    }

    private static BlockPos прежнее(ServerWorld мир, String имя) {
        try {
            Path файл = HomePlots.папка().resolve(имя);
            if (!Files.exists(файл, new LinkOption[0])) {
                return null;
            }
            List<String> s = Files.readAllLines(файл, StandardCharsets.UTF_8);
            if (s.size() < 3 || !s.get(0).equals(мир.getServer().getSaveProperties().getLevelName()) || !s.get(1).trim().equals(Long.toString(мир.getSeed()))) {
                return null;
            }
            String[] ч = s.get(2).trim().split(" ");
            return new BlockPos(Integer.parseInt(ч[0]), Integer.parseInt(ч[1]), Integer.parseInt(ч[2]));
        }
        catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static Path папка() throws IOException {
        Path папка = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("калибровка");
        Files.createDirectories(папка, new FileAttribute[0]);
        return папка;
    }

    public static List<Участок> поле(ServerWorld мир, BlockPos начало, int столбцов, int строк, long зерно) {
        return HomePlots.поле(мир, начало, столбцов, строк, (угол, номер) -> HomePlots.построить(мир, угол, номер, HomePlots.проект(зерно, номер)));
    }

    public static List<Участок> поле(ServerWorld мир, BlockPos начало, int столбцов, int строк, Строитель строитель) {
        int ширина = столбцов * 20;
        int глубина = строк * 20;
        HomePlots.очистить(мир, начало, ширина + 1, глубина + 1);
        ArrayList<BlockPos> забор = new ArrayList<BlockPos>();
        for (int x = 0; x <= ширина; ++x) {
            for (int z = 0; z <= глубина; ++z) {
                if (x % 20 != 0 && z % 20 != 0) continue;
                BlockPos p = начало.add(x, 0, z);
                мир.setBlockState(p, Blocks.OAK_FENCE.getDefaultState(), 18);
                забор.add(p);
            }
        }
        HomePlots.сомкнуть(мир, забор);
        ArrayList<Участок> участки = new ArrayList<Участок>();
        for (int j = 0; j < строк; ++j) {
            for (int i = 0; i < столбцов; ++i) {
                int номер = j * столбцов + i + 1;
                BlockPos угол = начало.add(i * 20, 0, j * 20);
                HomePlots.подставка(мир, угол, номер);
                участки.add(строитель.построить(угол, номер));
            }
        }
        return участки;
    }

    public static List<Строка> итог(ServerWorld мир, BlockPos начало, int столбцов, int строк) {
        Placed отметки = Placed.of(мир);
        ArrayList<Строка> строки = new ArrayList<Строка>();
        for (int j = 0; j < строк; ++j) {
            for (int i = 0; i < столбцов; ++i) {
                int номер = j * столбцов + i + 1;
                BlockPos угол = начало.add(i * 20, 0, j * 20);
                for (int cx = угол.getX() >> 4; cx <= угол.getX() + 20 >> 4; ++cx) {
                    for (int cz = угол.getZ() >> 4; cz <= угол.getZ() + 20 >> 4; ++cz) {
                        мир.getChunk(cx, cz);
                    }
                }
                BlockPos шерсть = угол.add(2, 1, 2);
                BlockState s = мир.getBlockState(шерсть);
                Double ответ = s.isOf(Blocks.GREEN_WOOL) || s.isOf(Blocks.LIME_WOOL) ? Double.valueOf(1.0) : (s.isOf(Blocks.RED_WOOL) ? Double.valueOf(0.0) : (s.isOf(Blocks.YELLOW_WOOL) ? Double.valueOf(0.5) : null));
                boolean отмечена = отметки.есть(шерсть);
                if (отмечена) {
                    отметки.снять(шерсть);
                }
                BlockPos центр = угол.add(10, 0, 10);
                List<HomeGuess.Оценка> все = HomeGuess.оценить(мир, центр, 9);
                if (отмечена) {
                    отметки.отметить(шерсть);
                }
                HomeGuess.Оценка своя = все.isEmpty() ? null : все.get(0);
                for (HomeGuess.Оценка о : все) {
                    if (!HomeGuess.внутри(о.зона(), (double)центр.getX() + 0.5, (double)центр.getZ() + 0.5)) continue;
                    своя = о;
                    break;
                }
                строки.add(new Строка(номер, ответ, все.size(), своя));
            }
        }
        return строки;
    }

    public static String шапка() {
        StringBuilder s = new StringBuilder("номер\tответ\tзон\tвероятность");
        for (HomeGuess.Улика улика : HomeGuess.Улика.values()) {
            if (улика == HomeGuess.Улика.СТЕНЫ) continue;
            s.append('\t').append(улика.name());
        }
        for (Enum enum_ : HomeGuess.Материал.values()) {
            s.append('\t').append(enum_.name());
        }
        return s.append("\tПРИРОДНЫЕ\tплощадь\tописание").toString();
    }

    public static String строка(Строка с, String описание) {
        HomeGuess.Оценка о = с.оценка();
        StringBuilder s = new StringBuilder();
        s.append(с.номер()).append('\t').append(с.ответ() == null ? "-" : (с.ответ() == 1.0 ? "1" : (с.ответ() == 0.0 ? "0" : "0.5"))).append('\t').append(с.зон());
        s.append('\t').append(о == null ? "-" : String.format(Locale.ROOT, "%.3f", о.вероятность()));
        for (HomeGuess.Улика улика : HomeGuess.Улика.values()) {
            if (улика == HomeGuess.Улика.СТЕНЫ) continue;
            s.append('\t').append(о != null && о.есть(улика) ? 1 : 0);
        }
        for (Enum enum_ : HomeGuess.Материал.values()) {
            s.append('\t').append(о == null ? "0" : String.format(Locale.ROOT, "%.3f", Float.valueOf(о.признаки().доля((HomeGuess.Материал)enum_))));
        }
        s.append('\t').append(о == null ? "0" : String.format(Locale.ROOT, "%.3f", Float.valueOf(о.признаки().природные())));
        s.append('\t').append(о == null ? 0 : о.признаки().площадь());
        return s.append('\t').append(описание == null ? "" : описание).toString();
    }

    public static void очистить(ServerWorld мир, BlockPos начало, int ширина, int глубина) {
        BlockState воздух = Blocks.AIR.getDefaultState();
        BlockState трава = Blocks.GRASS_BLOCK.getDefaultState();
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int x = 0; x < ширина; ++x) {
            for (int z = 0; z < глубина; ++z) {
                p.set(начало.getX() + x, начало.getY() - 1, начало.getZ() + z);
                if (!мир.getBlockState((BlockPos)p).isOf(Blocks.GRASS_BLOCK)) {
                    мир.setBlockState((BlockPos)p, трава, 18);
                }
                for (int y = 0; y <= 12; ++y) {
                    p.setY(начало.getY() + y);
                    if (мир.getBlockState((BlockPos)p).isAir()) continue;
                    мир.setBlockState((BlockPos)p, воздух, 18);
                }
            }
        }
    }

    private static void подставка(ServerWorld мир, BlockPos угол, int номер) {
        мир.setBlockState(угол.add(2, 0, 2), Blocks.WHITE_CONCRETE.getDefaultState(), 18);
        BlockPos знак = угол.add(2, 0, 3);
        мир.setBlockState(знак, Blocks.OAK_SIGN.getDefaultState(), 18);
        BlockEntity blockEntity = мир.getBlockEntity(знак);
        if (blockEntity instanceof SignBlockEntity) {
            SignBlockEntity табличка = (SignBlockEntity)blockEntity;
            табличка.setText(табличка.getFrontText().withMessage(0, (Text)Text.literal((String)("участок " + номер))).withMessage(1, (Text)Text.literal((String)"зелёная — дом")).withMessage(2, (Text)Text.literal((String)"красная — нет")).withMessage(3, (Text)Text.literal((String)"жёлтая — не знаю")), true);
        }
    }

    static void сомкнуть(ServerWorld мир, List<BlockPos> где) {
        for (BlockPos p : где) {
            BlockState было = мир.getBlockState(p);
            BlockState стало = Block.postProcessState((BlockState)было, (WorldAccess)мир, (BlockPos)p);
            if (стало == было) continue;
            мир.setBlockState(p, стало, 18);
        }
    }

    public static Проект проект(long зерно, int номер) {
        if (номер <= 15) {
            return HomePlots.якорь(номер);
        }
        Random r = new Random(зерно * 1000003L + (long)номер);
        Проект п = new Проект();
        п.цвет = r.nextInt(КОВРЫ.length);
        п.фонарь = r.nextBoolean();
        п.стена = HomePlots.материал(r, r.nextInt(МАТЕРИАЛЫ.length));
        double к = r.nextDouble();
        п.вид = к < 0.68 ? Вид.ДОМ : (к < 0.74 ? Вид.НАВЕС : (к < 0.78 ? Вид.СТЕНА : (к < 0.81 ? Вид.УГОЛ : (к < 0.84 ? Вид.ЗАГОН : (к < 0.86 ? Вид.СТОЛБ : (к < 0.91 ? Вид.ПЛОЩАДКА : (к < 0.94 ? Вид.БАШНЯ : (к < 0.97 ? Вид.СУНДУКИ : Вид.КРОВАТЬ))))))));
        switch (п.вид.ordinal()) {
            case 0: {
                double кр;
                int[] nArray;
                double р = r.nextDouble();
                if (р < 0.07) {
                    int[] nArray2 = new int[2];
                    nArray2[0] = 1;
                    nArray = nArray2;
                    nArray2[1] = 2;
                } else if (р < 0.32) {
                    int[] nArray3 = new int[2];
                    nArray3[0] = 3;
                    nArray = nArray3;
                    nArray3[1] = 3;
                } else if (р < 0.4) {
                    int[] nArray4 = new int[2];
                    nArray4[0] = 3;
                    nArray = nArray4;
                    nArray4[1] = 5;
                } else if (р < 0.47) {
                    int[] nArray5 = new int[2];
                    nArray5[0] = 5;
                    nArray = nArray5;
                    nArray5[1] = 3;
                } else if (р < 0.8) {
                    int[] nArray6 = new int[2];
                    nArray6[0] = 5;
                    nArray = nArray6;
                    nArray6[1] = 5;
                } else if (р < 0.92) {
                    int[] nArray7 = new int[2];
                    nArray7[0] = 7;
                    nArray = nArray7;
                    nArray7[1] = 5;
                } else {
                    int[] nArray8 = new int[2];
                    nArray8[0] = 7;
                    nArray = nArray8;
                    nArray8[1] = 7;
                }
                int[] размер = nArray;
                п.ш = размер[0];
                п.г = размер[1];
                double h = r.nextDouble();
                int n = h < 0.3 ? 2 : (п.в = h < 0.85 ? 3 : 4);
                if (r.nextDouble() < 0.25) {
                    if (r.nextBoolean()) {
                        п.углы = r.nextBoolean() ? Blocks.OAK_LOG : Blocks.SPRUCE_LOG;
                    } else {
                        Block block = п.низ = r.nextBoolean() ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS;
                    }
                }
                п.крыша = (кр = r.nextDouble()) < 0.2 ? null : (кр < 0.65 ? п.стена : (кр < 0.9 ? КРЫШИ[r.nextInt(КРЫШИ.length)] : Blocks.GLASS));
                double вх = r.nextDouble();
                п.вход = вх < 0.1 ? Вход.НЕТ : (вх < 0.4 ? Вход.ПРОЁМ : (вх < 0.9 ? Вход.ДВЕРЬ : Вход.ЖЕЛЕЗНАЯ));
                double ок = r.nextDouble();
                п.окна = ок < 0.5 ? Окна.НЕТ : (ок < 0.75 ? Окна.СТЕКЛО : Окна.ПАНЕЛИ);
                double пл = r.nextDouble();
                п.пол = пл < 0.6 ? null : (пл < 0.8 ? Blocks.OAK_PLANKS : (пл < 0.9 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS));
                п.кровать = r.nextDouble() < 0.5;
                double сн = r.nextDouble();
                п.сундук = сн < 0.45 ? -1 : (сн < 0.65 ? 0 : 1);
                п.верстак = r.nextDouble() < 0.35;
                п.печь = r.nextDouble() < 0.3;
                п.свет = r.nextDouble() < 0.55;
                п.ковры = r.nextDouble() < 0.25;
                п.горшки = r.nextDouble() < 0.2;
                п.полки = r.nextDouble() < 0.15;
                п.знамя = r.nextDouble() < 0.1;
                п.свечи = r.nextDouble() < 0.1;
                break;
            }
            case 1: {
                п.ш = r.nextBoolean() ? 3 : 5;
                п.г = 3;
                п.в = 2 + r.nextInt(2);
                п.крыша = п.стена;
                п.кровать = r.nextDouble() < 0.5;
                п.сундук = r.nextDouble() < 0.5 ? r.nextInt(2) : -1;
                п.свет = r.nextDouble() < 0.4;
                break;
            }
            case 2: {
                п.ш = 5 + r.nextInt(5);
                п.в = 2 + r.nextInt(3);
                break;
            }
            case 3: {
                п.в = 2 + r.nextInt(2);
                п.кровать = r.nextDouble() < 0.4;
                п.сундук = r.nextDouble() < 0.4 ? 1 : -1;
                п.свет = r.nextDouble() < 0.3;
                break;
            }
            case 4: {
                п.стена = Blocks.OAK_FENCE;
                break;
            }
            case 5: {
                п.стена = HomePlots.материал(r, r.nextInt(2));
                п.в = 4 + r.nextInt(5);
                break;
            }
            case 6: {
                п.ш = 5;
                п.г = 5;
                double пл = r.nextDouble();
                п.пол = пл < 0.3 ? null : (пл < 0.65 ? Blocks.OAK_PLANKS : (пл < 0.85 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS));
                п.кровать = r.nextDouble() < 0.7;
                п.сундук = r.nextDouble() < 0.6 ? r.nextInt(2) : -1;
                п.верстак = r.nextDouble() < 0.5;
                п.печь = r.nextDouble() < 0.3;
                п.свет = r.nextDouble() < 0.5;
                break;
            }
            case 7: {
                п.ш = 3;
                п.г = 3;
                п.в = 6 + r.nextInt(3);
                п.крыша = п.стена;
                п.окна = r.nextDouble() < 0.6 ? Окна.СТЕКЛО : Окна.НЕТ;
                п.кровать = r.nextDouble() < 0.4;
                п.сундук = r.nextDouble() < 0.4 ? 1 : -1;
                п.свет = r.nextDouble() < 0.5;
                break;
            }
            case 8: {
                п.сундук = r.nextDouble() < 0.7 ? 1 : 0;
                break;
            }
            case 9: {
                п.кровать = true;
                п.свет = r.nextBoolean();
            }
        }
        return п;
    }

    private static Block материал(Random r, int группа) {
        Block[] ряд = МАТЕРИАЛЫ[группа];
        return ряд[r.nextInt(ряд.length)];
    }

    private static Проект якорь(int номер) {
        Проект п = new Проект();
        switch (номер) {
            case 1: {
                п.вид = Вид.СТЕНА;
                п.ш = 7;
                break;
            }
            case 2: {
                HomePlots.коробка(п, 5, 5, 3, Blocks.OAK_PLANKS, null, Вход.ПРОЁМ, Окна.НЕТ);
                п.сундук = 0;
                break;
            }
            case 3: {
                HomePlots.коробка(п, 5, 5, 3, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Вход.ДВЕРЬ, Окна.СТЕКЛО);
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                п.печь = true;
                п.свет = true;
                п.ковры = true;
                п.горшки = true;
                break;
            }
            case 4: {
                HomePlots.коробка(п, 3, 3, 2, Blocks.DIRT, null, Вход.НЕТ, Окна.НЕТ);
                п.кровать = true;
                п.сундук = 1;
                break;
            }
            case 5: {
                HomePlots.коробка(п, 3, 3, 3, Blocks.DIRT, Blocks.DIRT, Вход.ДВЕРЬ, Окна.НЕТ);
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                п.свет = true;
                break;
            }
            case 6: {
                HomePlots.коробка(п, 3, 3, 3, Blocks.COBBLESTONE, Blocks.COBBLESTONE, Вход.ДВЕРЬ, Окна.НЕТ);
                п.кровать = true;
                break;
            }
            case 7: {
                HomePlots.коробка(п, 5, 5, 3, Blocks.COBBLESTONE, Blocks.COBBLESTONE, Вход.ДВЕРЬ, Окна.ПАНЕЛИ);
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                п.печь = true;
                п.свет = true;
                п.ковры = true;
                break;
            }
            case 8: {
                HomePlots.коробка(п, 5, 5, 3, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Вход.ДВЕРЬ, Окна.СТЕКЛО);
                break;
            }
            case 9: {
                HomePlots.коробка(п, 3, 3, 3, Blocks.GLASS, Blocks.GLASS, Вход.ДВЕРЬ, Окна.НЕТ);
                п.кровать = true;
                break;
            }
            case 10: {
                HomePlots.коробка(п, 3, 3, 3, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Вход.ДВЕРЬ, Окна.НЕТ);
                п.кровать = true;
                break;
            }
            case 11: {
                HomePlots.коробка(п, 1, 2, 2, Blocks.DIRT, Blocks.DIRT, Вход.НЕТ, Окна.НЕТ);
                п.кровать = true;
                break;
            }
            case 12: {
                HomePlots.коробка(п, 3, 3, 3, Blocks.NETHERRACK, Blocks.NETHERRACK, Вход.ПРОЁМ, Окна.НЕТ);
                п.кровать = true;
                п.сундук = 1;
                break;
            }
            case 13: {
                HomePlots.коробка(п, 5, 5, 3, Blocks.OAK_LOG, Blocks.OAK_PLANKS, Вход.ДВЕРЬ, Окна.СТЕКЛО);
                п.кровать = true;
                п.сундук = 1;
                break;
            }
            case 14: {
                HomePlots.коробка(п, 5, 5, 3, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Вход.ДВЕРЬ, Окна.СТЕКЛО);
                п.сундук = 1;
                п.верстак = true;
                п.печь = true;
                п.свет = true;
                п.ковры = true;
                п.полки = true;
                break;
            }
            default: {
                п.вид = Вид.ПЛОЩАДКА;
                п.ш = 5;
                п.г = 5;
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                п.свет = true;
            }
        }
        return п;
    }

    private static void коробка(Проект п, int ш, int г, int в, Block стена, Block крыша, Вход вход, Окна окна) {
        п.вид = Вид.ДОМ;
        п.ш = ш;
        п.г = г;
        п.в = в;
        п.стена = стена;
        п.крыша = крыша;
        п.вход = вход;
        п.окна = окна;
    }

    public static Участок построить(ServerWorld мир, BlockPos угол, int номер, Проект п) {
        Стройка с = new Стройка(мир, угол);
        String что = switch (п.вид.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> HomePlots.стены(с, п, false, false);
            case 1 -> HomePlots.стены(с, п, true, false);
            case 7 -> HomePlots.стены(с, п, false, true);
            case 2 -> HomePlots.стена(с, п);
            case 3 -> HomePlots.угол(с, п);
            case 4 -> HomePlots.загон(с);
            case 5 -> HomePlots.столб(с, п);
            case 6 -> HomePlots.площадка(с, п);
            case 8 -> HomePlots.сундуки(с, п);
            case 9 -> HomePlots.кровать(с, п);
        };
        HomePlots.сомкнуть(мир, с.свои);
        for (BlockPos p : с.свои) {
            if (!мир.getBlockState(p).isAir()) continue;
            ++с.неВстало;
        }
        String обстановка = String.join((CharSequence)", ", с.обстановка);
        return new Участок(номер, с.свои.size(), с.неВстало, что + (String)(обстановка.isEmpty() ? "" : "; " + обстановка));
    }

    private static String стены(Стройка с, Проект п, boolean безЮга, boolean лестница) {
        int y;
        int z;
        int x;
        boolean вход;
        int ix0 = 10 - п.ш / 2;
        int iz0 = 10 - п.г / 2;
        int ix1 = ix0 + п.ш - 1;
        int iz1 = iz0 + п.г - 1;
        int дверьX = ix0 + п.ш / 2;
        boolean bl = вход = !безЮга && п.вход != Вход.НЕТ;
        if (п.пол != null) {
            for (x = ix0; x <= ix1; ++x) {
                for (z = iz0; z <= iz1; ++z) {
                    с.блок(x, -1, z, п.пол.getDefaultState());
                }
            }
        }
        for (y = 0; y < п.в; ++y) {
            for (int x2 = ix0 - 1; x2 <= ix1 + 1; ++x2) {
                for (int z2 = iz0 - 1; z2 <= iz1 + 1; ++z2) {
                    boolean окно;
                    boolean угол;
                    boolean юг;
                    boolean запад = x2 == ix0 - 1;
                    boolean восток = x2 == ix1 + 1;
                    boolean север = z2 == iz0 - 1;
                    boolean bl2 = юг = z2 == iz1 + 1;
                    if (!запад && !восток && !север && !юг) continue;
                    boolean bl3 = угол = !(!запад && !восток || !север && !юг);
                    if (юг && !угол && (безЮга || вход && x2 == дверьX && y <= 1)) continue;
                    boolean bl4 = окно = п.окна != Окна.НЕТ && !угол && (y == 1 || y == 4 && п.в >= 6) && (север && x2 == дверьX && п.ш >= 3 || (запад || восток) && z2 == iz0 + п.г / 2 && п.г >= 3);
                    Block б = окно ? (п.окна == Окна.СТЕКЛО ? Blocks.GLASS : Blocks.GLASS_PANE) : (угол && п.углы != null ? п.углы : (y == 0 && п.низ != null ? п.низ : п.стена));
                    с.блок(x2, y, z2, б.getDefaultState());
                }
            }
        }
        if (вход && п.вход != Вход.ПРОЁМ) {
            HomePlots.дверь(с, дверьX, iz1 + 1, п.вход == Вход.ЖЕЛЕЗНАЯ ? Blocks.IRON_DOOR : Blocks.OAK_DOOR);
        }
        if (п.крыша != null) {
            for (x = ix0 - 1; x <= ix1 + 1; ++x) {
                for (z = iz0 - 1; z <= iz1 + 1; ++z) {
                    с.блок(x, п.в, z, п.крыша.getDefaultState());
                }
            }
        }
        if (лестница) {
            for (y = 0; y < п.в; ++y) {
                с.блок(ix0, y, iz0, (BlockState)Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.SOUTH));
            }
            с.занять(ix0, iz0);
        }
        if (вход) {
            с.проход(дверьX, iz1);
        }
        HomePlots.обставить(с, п, ix0, iz0, ix1, iz1);
        String вид = безЮга ? "навес, юг открыт" : (лестница ? "башня" : "дом");
        StringBuilder s = new StringBuilder(String.format(Locale.ROOT, "%s %d×%d×%d; стены %s", вид, п.ш, п.г, п.в, HomePlots.имя(п.стена)));
        if (п.углы != null) {
            s.append(" + углы ").append(HomePlots.имя(п.углы));
        }
        if (п.низ != null) {
            s.append(" + низ ").append(HomePlots.имя(п.низ));
        }
        s.append("; крыша ").append(п.крыша == null ? "нет" : HomePlots.имя(п.крыша));
        if (!безЮга) {
            StringBuilder stringBuilder = s.append("; вход ");
            stringBuilder.append(switch (п.вход.ordinal()) {
                default -> throw new MatchException(null, null);
                case 0 -> "нет";
                case 1 -> "проём";
                case 2 -> "дверь";
                case 3 -> "железная дверь";
            });
        }
        StringBuilder stringBuilder = s.append("; окна ");
        stringBuilder.append(switch (п.окна.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> "нет";
            case 1 -> "стекло";
            case 2 -> "панели";
        });
        if (п.пол != null) {
            s.append("; пол ").append(HomePlots.имя(п.пол));
        }
        if (лестница) {
            s.append("; лестница");
        }
        return s.toString();
    }

    private static String стена(Стройка с, Проект п) {
        int x0 = 10 - п.ш / 2;
        for (int y = 0; y < п.в; ++y) {
            for (int x = x0; x < x0 + п.ш; ++x) {
                с.блок(x, y, 10, п.стена.getDefaultState());
            }
        }
        return String.format(Locale.ROOT, "стена %d в длину, %d в высоту; %s", п.ш, п.в, HomePlots.имя(п.стена));
    }

    private static String угол(Стройка с, Проект п) {
        for (int y = 0; y < п.в; ++y) {
            for (int i = 7; i <= 13; ++i) {
                с.блок(i, y, 7, п.стена.getDefaultState());
                if (i <= 7) continue;
                с.блок(7, y, i, п.стена.getDefaultState());
            }
        }
        HomePlots.обставить(с, п, 8, 8, 10, 10);
        return String.format(Locale.ROOT, "угол из двух стен по 7, высота %d; %s", п.в, HomePlots.имя(п.стена));
    }

    private static String загон(Стройка с) {
        for (int x = 7; x <= 13; ++x) {
            for (int z = 7; z <= 13; ++z) {
                boolean край;
                boolean bl = край = x == 7 || x == 13 || z == 7 || z == 13;
                if (!край) continue;
                if (x == 10 && z == 13) {
                    с.блок(x, 0, z, (BlockState)Blocks.OAK_FENCE_GATE.getDefaultState().with(FenceGateBlock.FACING, Direction.SOUTH));
                    continue;
                }
                с.блок(x, 0, z, Blocks.OAK_FENCE.getDefaultState());
            }
        }
        return "загон 7×7 из забора с калиткой";
    }

    private static String столб(Стройка с, Проект п) {
        for (int y = 0; y < п.в; ++y) {
            с.блок(10, y, 10, п.стена.getDefaultState());
        }
        return String.format(Locale.ROOT, "столб высотой %d; %s", п.в, HomePlots.имя(п.стена));
    }

    private static String площадка(Стройка с, Проект п) {
        if (п.пол != null) {
            for (int x = 8; x <= 12; ++x) {
                for (int z = 8; z <= 12; ++z) {
                    с.блок(x, -1, z, п.пол.getDefaultState());
                }
            }
        }
        int край = п.пол == null ? 1 : 2;
        HomePlots.обставить(с, п, 10 - край, 10 - край, 10 + край, 10 + край);
        return "под открытым небом, пол " + (п.пол == null ? "трава" : HomePlots.имя(п.пол));
    }

    private static String сундуки(Стройка с, Проект п) {
        for (int x = 7; x <= 11; x += 2) {
            HomePlots.сундук(с, x, 10, п.сундук > 0);
        }
        с.обстановка.clear();
        return п.сундук > 0 ? "три сундука с вещами в поле" : "три пустых сундука в поле";
    }

    private static String кровать(Стройка с, Проект п) {
        HomePlots.кровать(с, 10, 10, КРОВАТИ[п.цвет]);
        if (п.свет) {
            с.блок(12, 0, 10, Blocks.TORCH.getDefaultState());
        }
        return п.свет ? "кровать в поле, рядом факел" : "кровать в поле";
    }

    static void обставить(Стройка с, Проект п, int ix0, int iz0, int ix1, int iz1) {
        int[] к;
        if (п.кровать && iz1 > iz0) {
            for (int x : new int[]{ix0, ix1}) {
                if (!с.свободно(x, iz0) || !с.свободно(x, iz0 + 1)) continue;
                HomePlots.кровать(с, x, iz0, КРОВАТИ[п.цвет]);
                с.обстановка.add("кровать");
                break;
            }
        }
        if (п.сундук >= 0 && (к = с.место(ix0, iz0, ix1, iz1, ix1, iz0)) != null) {
            HomePlots.сундук(с, к[0], к[1], п.сундук > 0);
        }
        HomePlots.мебель(с, п.верстак, Blocks.CRAFTING_TABLE, "верстак", ix0, iz0, ix1, iz1, ix1, iz0 + 1);
        HomePlots.мебель(с, п.печь, Blocks.FURNACE, "печь", ix0, iz0, ix1, iz1, ix1 - 1, iz0);
        if (п.полки) {
            HomePlots.мебель(с, true, Blocks.BOOKSHELF, "книжные полки", ix0, iz0, ix1, iz1, ix0 + 1, iz0);
            HomePlots.мебель(с, true, Blocks.BOOKSHELF, null, ix0, iz0, ix1, iz1, ix0 + 2, iz0);
        }
        HomePlots.мебель(с, п.свет, п.фонарь ? Blocks.LANTERN : Blocks.TORCH, п.фонарь ? "фонарь" : "факел", ix0, iz0, ix1, iz1, ix0, iz1);
        HomePlots.мебель(с, п.горшки, ГОРШКИ[п.цвет % ГОРШКИ.length], "горшок с цветком", ix0, iz0, ix1, iz1, ix1, iz1);
        HomePlots.мебель(с, п.знамя, Blocks.WHITE_BANNER, "знамя", ix0, iz0, ix1, iz1, ix0 + 1, iz1);
        HomePlots.мебель(с, п.свечи, Blocks.CANDLE, "свеча", ix0, iz0, ix1, iz1, ix1 - 1, iz1);
        if (п.ковры) {
            int ковров = 0;
            for (int x = ix0; x <= ix1; ++x) {
                for (int z = iz0; z <= iz1; ++z) {
                    if (с.стоит(x, z)) continue;
                    с.блок(x, 0, z, КОВРЫ[п.цвет].getDefaultState());
                    с.занять(x, z);
                    ++ковров;
                }
            }
            if (ковров > 0) {
                с.обстановка.add("ковры");
            }
        }
    }

    private static void мебель(Стройка с, boolean надо, Block б, String слово, int ix0, int iz0, int ix1, int iz1, int x, int z) {
        if (!надо) {
            return;
        }
        int[] к = с.место(ix0, iz0, ix1, iz1, x, z);
        if (к == null) {
            return;
        }
        с.блок(к[0], 0, к[1], б.getDefaultState());
        if (слово != null) {
            с.обстановка.add(слово);
        }
    }

    static void сундук(Стройка с, int x, int z, boolean вещи) {
        BlockEntity blockEntity;
        с.блок(x, 0, z, Blocks.CHEST.getDefaultState());
        с.занять(x, z);
        if (вещи && (blockEntity = с.мир.getBlockEntity(с.угол.add(x, 0, z))) instanceof ChestBlockEntity) {
            ChestBlockEntity ящик = (ChestBlockEntity)blockEntity;
            ящик.setStack(0, new ItemStack((ItemConvertible)Items.BREAD, 6));
            ящик.setStack(1, new ItemStack((ItemConvertible)Items.COBBLESTONE, 32));
        }
        с.обстановка.add(вещи ? "сундук с вещами" : "пустой сундук");
    }

    static void кровать(Стройка с, int x, int z, Block кровать) {
        BlockState голова = (BlockState)((BlockState)кровать.getDefaultState().with(BedBlock.FACING, Direction.NORTH)).with(BedBlock.PART, BedPart.HEAD);
        с.блок(x, 0, z, голова);
        с.блок(x, 0, z + 1, (BlockState)голова.with(BedBlock.PART, BedPart.FOOT));
        с.занять(x, z);
        с.занять(x, z + 1);
    }

    static void дверь(Стройка с, int x, int z, Block дверь) {
        BlockState низ = (BlockState)((BlockState)дверь.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)).with(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        с.блок(x, 0, z, низ);
        с.блок(x, 1, z, (BlockState)низ.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    static String имя(Block б) {
        return б.getName().getString();
    }

    public static interface Строитель {
        public Участок построить(BlockPos var1, int var2);
    }

    public record Участок(int номер, int блоков, int неВстало, String описание) {
    }

    public record Строка(int номер, Double ответ, int зон, HomeGuess.Оценка оценка) {
    }

    public static final class Проект {
        public Вид вид = Вид.ДОМ;
        public int ш = 3;
        public int г = 3;
        public int в = 3;
        public Block стена = Blocks.OAK_PLANKS;
        public Block углы;
        public Block низ;
        public Block крыша;
        public Block пол;
        public Вход вход = Вход.ДВЕРЬ;
        public Окна окна = Окна.НЕТ;
        public boolean кровать;
        public int сундук = -1;
        public boolean верстак;
        public boolean печь;
        public boolean свет;
        public boolean фонарь;
        public boolean ковры;
        public boolean горшки;
        public boolean полки;
        public boolean знамя;
        public boolean свечи;
        public int цвет;
    }

    public static enum Вид {
        ДОМ,
        НАВЕС,
        СТЕНА,
        УГОЛ,
        ЗАГОН,
        СТОЛБ,
        ПЛОЩАДКА,
        БАШНЯ,
        СУНДУКИ,
        КРОВАТЬ;

    }

    public static enum Вход {
        НЕТ,
        ПРОЁМ,
        ДВЕРЬ,
        ЖЕЛЕЗНАЯ;

    }

    public static enum Окна {
        НЕТ,
        СТЕКЛО,
        ПАНЕЛИ;

    }

    static final class Стройка {
        final ServerWorld мир;
        final BlockPos угол;
        final Placed отметки;
        final List<BlockPos> свои = new ArrayList<BlockPos>();
        final List<String> обстановка = new ArrayList<String>();
        private final Set<Integer> занято = new HashSet<Integer>();
        private final Set<Integer> проход = new HashSet<Integer>();
        int неВстало;

        Стройка(ServerWorld мир, BlockPos угол) {
            this.мир = мир;
            this.угол = угол;
            this.отметки = Placed.of(мир);
        }

        void блок(int x, int y, int z, BlockState state) {
            BlockPos p = this.угол.add(x, y, z);
            this.мир.setBlockState(p, state, 18);
            if (this.мир.getBlockState(p).isOf(state.getBlock())) {
                this.отметки.отметить(p);
                this.свои.add(p);
            } else {
                ++this.неВстало;
            }
        }

        void занять(int x, int z) {
            this.занято.add(x * 64 + z);
        }

        void проход(int x, int z) {
            this.проход.add(x * 64 + z);
        }

        boolean стоит(int x, int z) {
            return this.занято.contains(x * 64 + z);
        }

        boolean свободно(int x, int z) {
            return !this.стоит(x, z) && !this.проход.contains(x * 64 + z);
        }

        int[] место(int ix0, int iz0, int ix1, int iz1, int x, int z) {
            if (x >= ix0 && x <= ix1 && z >= iz0 && z <= iz1 && this.свободно(x, z)) {
                this.занять(x, z);
                return new int[]{x, z};
            }
            for (int zz = iz0; zz <= iz1; ++zz) {
                for (int xx = ix0; xx <= ix1; ++xx) {
                    if (!this.свободно(xx, zz)) continue;
                    this.занять(xx, zz);
                    return new int[]{xx, zz};
                }
            }
            return null;
        }
    }
}

