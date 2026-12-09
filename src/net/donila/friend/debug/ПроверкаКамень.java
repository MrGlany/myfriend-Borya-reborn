/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.io.IOException;
import java.lang.invoke.CallSite;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Проверка;
import net.donila.friend.debug.ПроверкаДерево;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.КопаетКамень;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

final class ПроверкаКамень {
    static final BlockPos ДОМ = ПроверкаДерево.ДОМ;
    static final int R = 3;
    static final int ПОЛЕ_X = 4491;
    static final int ПОЛЕ_Z = -3002;
    private static final Map<BlockPos, BlockState> ВЫКОПАЛ = new LinkedHashMap<BlockPos, BlockState>();
    private static final String[][] ВСЕ = new String[][]{{"borya", "добыча"}, {"borya", "и1"}, {"borya", "и2"}, {"fight", "м1"}, {"fight", "м2"}, {"mine", "к1"}, {"mine", "к2"}, {"mine", "к3"}, {"mine", "к4"}, {"mine", "к5"}};
    static final List<Проверка.Пункт> ПУНКТЫ = List.of(new Проверка.Пункт("Камень: из сундука", "Ты в домике у входа. Открой H. Все навыки на каменные открыты, у Бори все пять деревянных, в сундуке булыжник. Стой и смотри.", "В H «Берёт булыжник из сундука», потом у верстака делает каменные меч, кирку, топор, лопату, мотыгу, в H значок каменной вещи. «Сделал» говорит один раз. Деревянные остаются у него в инвентаре, в запасных ячейках.", с -> ПроверкаКамень.дома(ПроверкаКамень.основа(с, "добыча", "и1", "и2", "м1", "м2", "к1", "к2"), 8, 16, ПроверкаКамень.вещь(Items.WOODEN_SWORD), ПроверкаКамень.вещь(Items.WOODEN_PICKAXE), ПроверкаКамень.вещь(Items.WOODEN_AXE), ПроверкаКамень.вещь(Items.WOODEN_SHOVEL), ПроверкаКамень.вещь(Items.WOODEN_HOE))), new Проверка.Пункт("Камень: инструменты есть, кирки и боя нет", "Ты в домике у входа, в руке 6 булыжников. Открой H. Открыты «Добыча» и каменные инструменты, кирки и боя нет. Когда Боря попросит булыжник, кинь ему все (Ctrl+Q).", "Делает деревянные топор, лопату и мотыгу. Кирку и меч не делает, в H их значков нет. Просит булыжник один раз. Ты кинул: говорит спасибо и делает каменные топор, лопату, мотыгу.", с -> ПроверкаКамень.дома(ПроверкаКамень.основа(с, "добыча", "и1", "и2"), 8, 0, new ItemStack[0]).через(1, б -> с.ты.getInventory().setStack(с.ты.getInventory().selectedSlot, new ItemStack((ItemConvertible)Items.COBBLESTONE, 6)))), new Проверка.Пункт("Камень: копает сам", "Ты в домике у входа. Открой H. У Бори деревянные кирка, топор, лопата, мотыга; в сундуке камня нет. Стой, потом выйди и смотри, куда он ушёл.", "Уходит, уже на бегу говорит, что идёт за камнем. В H «Идёт за камнем», потом «Копает себе камень»: на своём месте за домом копает лесенку вниз до камня, неглубоко. Возвращается и делает каменные топор, лопату, мотыгу.", с -> ПроверкаКамень.дома(ПроверкаКамень.основа(с, "добыча", "и1", "и2", "к1"), 8, 0, ПроверкаКамень.вещь(Items.WOODEN_PICKAXE), ПроверкаКамень.вещь(Items.WOODEN_AXE), ПроверкаКамень.вещь(Items.WOODEN_SHOVEL), ПроверкаКамень.вещь(Items.WOODEN_HOE))), new Проверка.Пункт("Камень: без дома, рядом с тобой", "Дома нет, «Иди за мной» нажата. У Бори деревянные кирка, топор, лопата, мотыга и 8 брёвен. Стой рядом. Когда он начнёт копать, походи рядом с ямой и подойди к ней посмотреть. Потом отойди на 15 блоков и снова стой.", "Постоял ты: говорит, что накопает камня, копает рядом лесенку вниз. Ходишь рядом, подходишь к яме: копает дальше. Ты ушёл на 15: бросает, говорит своё и идёт за тобой, ямка остаётся. Ты встал: копает снова рядом, потом ставит верстак, делает каменные вещи и забирает верстак.", с -> {
        ПроверкаКамень.основа(с, "добыча", "и1", "и2", "к1");
        int y = ПроверкаКамень.земля(с.мир, 4491, -3002);
        с.наМесте(new BlockPos(4491, y, -3002), 0.0f);
        с.заТобой();
        с.потом(б -> {
            ПроверкаКамень.инвентарь(б, ПроверкаКамень.вещь(Items.WOODEN_PICKAXE), ПроверкаКамень.вещь(Items.WOODEN_AXE), ПроверкаКамень.вещь(Items.WOODEN_SHOVEL), ПроверкаКамень.вещь(Items.WOODEN_HOE), new ItemStack((ItemConvertible)Items.OAK_LOG, 8));
            б.requestTeleport(4493.5, ПроверкаКамень.земля(с.мир, 4493, -3002), -3001.5);
        });
    }), new Проверка.Пункт("Камень: кирка сломалась", "У Бори деревянная кирка, ей осталось 5 ударов, верстак и палки с собой, камня нет, навык «Шахта» открыт. Открой H, иди за ним и стой у его лесенки, пока он копает камень.", "Пятый камень ломает кирку. Ставит верстак рядом, говорит про кирку, делает новую каменную, верстак забирает и копает дальше. Ты стоишь у лесенки: он копает, к тебе туда-сюда не ходит. Потом дома делает каменные топор, лопату, мотыгу.", с -> {
        ПроверкаКамень.дома(ПроверкаКамень.основа(с, "добыча", "и1", "и2", "к1", "к2"), 8, 0, ПроверкаКамень.кирка(Items.WOODEN_PICKAXE, 5), ПроверкаКамень.вещь(Items.WOODEN_AXE), ПроверкаКамень.вещь(Items.WOODEN_SHOVEL), ПроверкаКамень.вещь(Items.WOODEN_HOE), ПроверкаКамень.вещь(Items.CRAFTING_TABLE), new ItemStack((ItemConvertible)Items.STICK, 2));
        ПроверкаКамень.открытьЕщё(с.мир, "borya", "шахта");
    }), new Проверка.Пункт("Камень: с нуля", "Ты в домике у входа. Открой H. Все навыки на каменные открыты, у Бори нет ни одной вещи, сундук пуст. Иди за ним и смотри.", "Уходит в рощу и рубит руками, топор там не делает. Дома делает одну деревянную кирку. Уходит за камнем, копает его и дома делает каменные меч, кирку, топор, лопату, мотыгу. Деревянных меча, топора, лопаты и мотыги не делает. Сделал каменную кирку: в H в ячейке кирки сразу она, не деревянная.", с -> {
        for (int[] д : ПроверкаДерево.РОЩА) {
            с.деревоНаЗемле(д[0], д[1]);
        }
        ПроверкаКамень.дома(ПроверкаКамень.основа(с, "добыча", "и1", "и2", "м1", "м2", "к1", "к2"), 0, 0, new ItemStack[0]);
    }));

    private ПроверкаКамень() {
    }

    static void безСледов(ServerWorld мир) {
        Path файл = ПроверкаКамень.файлНавыков(мир);
        if (Files.exists(файл, new LinkOption[0])) {
            try {
                for (String string : Files.readAllLines(файл)) {
                    String[] stringArray = string.strip().split(" ");
                    if (stringArray.length != 2 || !OpenSkills.открыт(stringArray[0], stringArray[1])) continue;
                    OpenSkills.переключить(stringArray[0], stringArray[1]);
                }
                Files.delete(файл);
            }
            catch (IOException e) {
                McFriend.LOGGER.warn("ПРОВЕРКА | камень: навыки не вернул", (Throwable)e);
            }
        }
        КопаетКамень.копнул = null;
        ArrayList<Map.Entry<BlockPos, BlockState>> было = new ArrayList<Map.Entry<BlockPos, BlockState>>(ВЫКОПАЛ.entrySet());
        Collections.reverse(было);
        for (Map.Entry entry : было) {
            мир.getChunk((BlockPos)entry.getKey());
            мир.setBlockState((BlockPos)entry.getKey(), (BlockState)entry.getValue(), 18);
        }
        for (BlockPos blockPos : ВЫКОПАЛ.keySet()) {
            for (ItemEntity e : мир.getNonSpectatingEntities(ItemEntity.class, new Box(blockPos).expand(4.0))) {
                e.discard();
            }
            for (BlockPos в : BlockPos.iterate((BlockPos)blockPos.add(-3, -2, -3), (BlockPos)blockPos.add(3, 3, 3))) {
                if (!мир.getBlockState(в).isOf(Blocks.CRAFTING_TABLE)) continue;
                мир.setBlockState(в, Blocks.AIR.getDefaultState(), 2);
            }
        }
        if (!ВЫКОПАЛ.isEmpty()) {
            McFriend.LOGGER.info("ПРОВЕРКА | камень: засыпал {} клеток лесенки", ВЫКОПАЛ.size());
        }
        ВЫКОПАЛ.clear();
        int n = ПроверкаДерево.рельеф(мир, 4491, -3002);
        for (BlockPos p : BlockPos.iterate((int)4467, (int)(n - 4), (int)-3026, (int)4515, (int)(n + 10), (int)-2978)) {
            if (!мир.getBlockState(p).isOf(Blocks.CRAFTING_TABLE)) continue;
            мир.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
        }
        for (ItemEntity e : мир.getNonSpectatingEntities(ItemEntity.class, new Box(4465.0, (double)(n - 8), -3028.0, 4517.0, (double)(n + 20), -2976.0))) {
            e.discard();
        }
    }

    private static Path файлНавыков(ServerWorld мир) {
        return мир.getServer().getSavePath(WorldSavePath.ROOT).resolve("камень-навыки.txt");
    }

    private static void открытьЕщё(ServerWorld мир, String ветка, String узел) {
        if (OpenSkills.открыт(ветка, узел)) {
            return;
        }
        OpenSkills.открыть(ветка, узел);
        try {
            Files.write(ПроверкаКамень.файлНавыков(мир), List.of(ветка + " " + узел), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        catch (IOException e) {
            McFriend.LOGGER.warn("ПРОВЕРКА | камень: навык {} не записал", узел, e);
        }
    }

    private static void навыки(ServerWorld мир, String ... ид) {
        ArrayList<String> открыл = new ArrayList<String>();
        List<String> нужны = List.of(ид);
        for (String[] вк : ВСЕ) {
            boolean нужен = нужны.contains(вк[1]);
            if (нужен && !OpenSkills.открыт(вк[0], вк[1])) {
                OpenSkills.открыть(вк[0], вк[1]);
                открыл.add(((вк[0] + " " + вк[1])));
                continue;
            }
            if (нужен || !OpenSkills.открыт(вк[0], вк[1])) continue;
            OpenSkills.переключить(вк[0], вк[1]);
        }
        try {
            Files.write(ПроверкаКамень.файлНавыков(мир), открыл, new OpenOption[0]);
        }
        catch (IOException e) {
            McFriend.LOGGER.warn("ПРОВЕРКА | камень: список навыков не записал", (Throwable)e);
        }
    }

    private static int земля(ServerWorld мир, int x, int z) {
        мир.getChunk(x >> 4, z >> 4);
        return мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static Проверка.Сцена основа(Проверка.Сцена с, String ... навыки) {
        ПроверкаКамень.навыки(с.мир, навыки);
        КопаетКамень.копнул = (где, что) -> ВЫКОПАЛ.putIfAbsent((BlockPos)где, (BlockState)что);
        return с;
    }

    private static void инвентарь(BoryaEntity б, ItemStack ... вещи) {
        б.bag().clear();
        б.bag().setStack(35, new ItemStack((ItemConvertible)Items.DIRT, 64));
        б.bag().setStack(36, new ItemStack((ItemConvertible)Items.DIRT, 64));
        for (ItemStack s : вещи) {
            ItemStack остаток = б.stow(s);
            if (остаток.isEmpty()) continue;
            McFriend.LOGGER.warn("ПРОВЕРКА | камень: в инвентарь не влезло {}", остаток);
        }
        б.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        б.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        б.flip("ходить за мной", false);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static Проверка.Сцена дома(Проверка.Сцена с, int брёвен, int камня, ItemStack ... вещи) {
        ServerWorld мир = с.мир;
        int x = ДОМ.getX();
        int z = ДОМ.getZ();
        int y = ПроверкаДерево.рельеф(мир, x, z);
        BlockPos сундук = new BlockPos(x + 2, y, z - 2);
        Placed.ставитНачал();
        try {
            с.домик(ДОМ, 3, true);
            мир.setBlockState(new BlockPos(x, y + 1, z + 3), Blocks.GLASS.getDefaultState(), 2);
            мир.setBlockState(new BlockPos(x, y, z + 3), Blocks.OAK_PLANKS.getDefaultState(), 2);
            мир.setBlockState(new BlockPos(x - 3, y + 1, z), Blocks.AIR.getDefaultState(), 2);
            мир.setBlockState(new BlockPos(x - 3, y, z), Blocks.AIR.getDefaultState(), 2);
            BlockState кровать = (BlockState)Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH);
            мир.setBlockState(new BlockPos(x - 2, y, z - 1), (BlockState)кровать.with(BedBlock.PART, BedPart.FOOT), 2);
            мир.setBlockState(new BlockPos(x - 2, y, z - 2), (BlockState)кровать.with(BedBlock.PART, BedPart.HEAD), 2);
            мир.setBlockState(сундук, Blocks.CHEST.getDefaultState(), 2);
            мир.setBlockState(new BlockPos(x + 2, y, z + 2), Blocks.CRAFTING_TABLE.getDefaultState(), 2);
        }
        finally {
            Placed.ставитКончил();
        }
        Inventory ящик = net.donila.friend.box.Box.at((World)мир, сундук);
        if (ящик != null) {
            if (брёвен > 0) {
                ящик.setStack(0, new ItemStack((ItemConvertible)Items.OAK_LOG, брёвен));
            }
            if (камня > 0) {
                ящик.setStack(1, new ItemStack((ItemConvertible)Items.COBBLESTONE, камня));
            }
        }
        с.наМесте(new BlockPos(x - 1, y, z + 1), -135.0f);
        BlockPos кроватьБори = new BlockPos(x - 2, y, z - 2);
        return с.потом(б -> {
            ПроверкаКамень.инвентарь(б, вещи);
            б.requestTeleport((double)x + 0.5, y, (double)z + 0.5);
            б.кровать().назначить((BoryaEntity)б, кроватьБори);
        });
    }

    private static ItemStack вещь(Item что) {
        return new ItemStack((ItemConvertible)что);
    }

    private static ItemStack кирка(Item какая, int ударов) {
        ItemStack к = new ItemStack((ItemConvertible)какая);
        к.setDamage(к.getMaxDamage() - ударов);
        return к;
    }
}

