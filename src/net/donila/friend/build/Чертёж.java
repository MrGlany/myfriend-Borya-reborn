package net.donila.friend.build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

/**
 * Встроенный чертёж постройки Бори. В отличие от item/Stamp и debug/Cut,
 * не читает файлы с диска: все три проекта описаны прямо здесь и работают
 * и на сервере, и на клиенте.
 */
public final class Чертёж {
    public enum Вид {
        ФАРМА("ферма"),
        ДОМ("дом"),
        ТОРГ("торг");

        public final String ключ;

        Вид(String ключ) {
            this.ключ = ключ;
        }

        public static Вид из(String ключ) {
            // «фарма» и «ферму» оставлены синонимами, чтобы старые команды
            // и подсказки продолжали работать.
            String слово = "ферму".equalsIgnoreCase(ключ) || "фарма".equalsIgnoreCase(ключ) ? "ферма" : ключ;
            for (Вид в : values()) {
                if (в.ключ.equalsIgnoreCase(слово)) {
                    return в;
                }
            }
            return null;
        }
    }

    /** Один блок чертежа: смещение от точки постройки, состояние и цена в сундуке. */
    public record Элемент(int x, int y, int z, BlockState состояние, Item ресурс) {
        public BlockPos смещение() {
            return new BlockPos(this.x, this.y, this.z);
        }
    }

    public static final int ORDER_VERSION = 5;
    private final Вид вид;
    private final List<Элемент> элементы;
    private final Map<Item, Integer> цена;

    private Чертёж(Вид вид, List<Элемент> элементы) {
        this.вид = вид;
        // Deduplicate corners and build bottom-up. Roof grows inward from
        // supported perimeter; attached details follow their backing blocks.
        Map<BlockPos, Элемент> unique = new LinkedHashMap<>();
        for (Элемент e : элементы) unique.put(e.смещение(), e);
        var ordered = new ArrayList<>(unique.values());
        ordered.sort(java.util.Comparator.comparingInt(Элемент::y)
                .thenComparingInt(e -> phase(вид,e))
                .thenComparingInt(Элемент::x).thenComparingInt(Элемент::z));
        this.элементы = List.copyOf(ordered);
        Map<Item, Integer> сбор = new LinkedHashMap<Item, Integer>();
        java.util.Set<BlockPos> counted = new java.util.HashSet<>();
        for (Элемент э : this.элементы) {
            if (э.ресурс() != null && counted.add(э.смещение())) {
                сбор.merge(э.ресурс(), Integer.valueOf(1), Integer::sum);
            }
        }
        this.цена = Collections.unmodifiableMap(new LinkedHashMap<Item, Integer>(сбор));
    }

    private static int phase(Вид kind, Элемент e) {
        if (kind == Вид.ДОМ && e.y()==4)
            return 2-Math.max(Math.abs(e.x()),Math.abs(e.z()));
        if (kind == Вид.ФАРМА && e.y()==0) {
            if (e.состояние().isOf(Blocks.OAK_FENCE) || e.состояние().isOf(Blocks.OAK_FENCE_GATE)) return 0;
            if (e.состояние().isOf(Blocks.WATER)) return 2;
            if (e.состояние().isOf(Blocks.FARMLAND)) {
                if (Math.abs(e.x())+Math.abs(e.z()-1)==1 || Math.abs(e.x())+Math.abs(e.z()+1)==1) return 1;
                return 3;
            }
        }
        if (kind == Вид.ФАРМА && e.y()==1 && e.состояние().isOf(Blocks.WHEAT)) return 1;
        if (kind==Вид.ТОРГ && e.y()==1 && (e.состояние().isOf(Blocks.OAK_FENCE)
                ||e.состояние().isOf(Blocks.OAK_FENCE_GATE))) return 1;
        if (e.состояние().getBlock() instanceof net.minecraft.block.WallTorchBlock) return 1;
        return 0;
    }

    public Вид вид() {
        return this.вид;
    }

    public List<Элемент> элементы() {
        return this.элементы;
    }

    public Map<Item, Integer> цена() {
        return this.цена;
    }

    private static final class Cache {
        static final Map<Вид, Чертёж> BLUEPRINTS = Map.of(
                Вид.ФАРМА, new Чертёж(Вид.ФАРМА, фарма(true)),
                Вид.ДОМ, new Чертёж(Вид.ДОМ, дом()),
                Вид.ТОРГ, new Чертёж(Вид.ТОРГ, торг(true)));
    }

    // Only unfinished orders saved with the previous footprint need this layout.
    private static final class LegacyFarm {
        static final Чертёж BLUEPRINT = new Чертёж(Вид.ФАРМА, фарма(false));
    }

    static Чертёж legacyFarm() { return LegacyFarm.BLUEPRINT; }

    private static final class LegacyTrade {
        static final Чертёж BLUEPRINT = new Чертёж(Вид.ТОРГ, торг(false));
    }

    static Чертёж legacyTrade() { return LegacyTrade.BLUEPRINT; }

    public static Чертёж of(Вид вид) {
        return Cache.BLUEPRINTS.get(вид);
    }

    private static void добавить(List<Элемент> list, int x, int y, int z, BlockState состояние, Item ресурс) {
        list.add(new Элемент(x, y, z, состояние, ресурс));
    }

    private static List<Элемент> фарма(boolean raisedFence) {
        ArrayList<Элемент> list = new ArrayList<Элемент>();
        // New farms have a continuous 32-block dirt rim at the soil level.
        // Fences and both gates sit on top, not inside the ground.
        int fenceY=raisedFence?1:0;
        for (int x=-4;x<=4;x++) for (int z=-4;z<=4;z++) {
            if(Math.abs(x)!=4&&Math.abs(z)!=4)continue;
            if(raisedFence)добавить(list,x,0,z,Blocks.DIRT.getDefaultState(),Items.DIRT);
            boolean gate=x==0&&Math.abs(z)==4;
            добавить(list,x,fenceY,z,gate?Blocks.OAK_FENCE_GATE.getDefaultState():Blocks.OAK_FENCE.getDefaultState(),
                    gate?Items.OAK_FENCE_GATE:Items.OAK_FENCE);
        }
        // Земля и вода — до пшеницы. Два ведра вместо семи: два блока в
        // центре грядки увлажняют все 7×7 (радиус 4). Раньше в чертеже было
        // семь водяных блоков подряд — семь вёдер, и игрок справедливо
        // ругался на цену (issue #5).
        for (int x = -3; x <= 3; ++x) {
            for (int z = -3; z <= 3; ++z) {
                if (Чертёж.вода(x, z)) {
                    Чертёж.добавить(list, x, 0, z, Blocks.WATER.getDefaultState(), Items.WATER_BUCKET);
                    continue;
                }
                Чертёж.добавить(list, x, 0, z, Blocks.FARMLAND.getDefaultState().with(net.minecraft.block.FarmlandBlock.MOISTURE,7), Items.DIRT);
            }
        }
        // Пшеницу сажаем последней: пока Боря ходит по грядкам, она ещё
        // не посажена и не ломается.
        for (int x = -3; x <= 3; ++x) {
            for (int z = -3; z <= 3; ++z) {
                if (Чертёж.вода(x, z)) {
                    continue;
                }
                Чертёж.добавить(list, x, 1, z, Blocks.WHEAT.getDefaultState(), Items.WHEAT_SEEDS);
            }
        }
        return list;
    }

    private static boolean вода(int x, int z) {
        return x == 0 && (z == -1 || z == 1);
    }

    private static List<Элемент> дом() {
        ArrayList<Элемент> list = new ArrayList<Элемент>();
        // Пол — первым. Раньше пол и крыша чередовались по столбцам: крыша
        // появлялась раньше стен, Боря забирался на неё и ломал стены,
        // которые сам только что поставил (issue #5).
        for (int x = -2; x <= 2; ++x) {
            for (int z = -2; z <= 2; ++z) {
                Чертёж.добавить(list, x, 0, z, Blocks.OAK_PLANKS.getDefaultState(), Items.OAK_PLANKS);
            }
        }
        // Стены снизу вверх.
        for (int y = 1; y <= 3; ++y) {
            for (int i = -2; i <= 2; ++i) {
                Чертёж.добавить(list, i, y, -2, Blocks.OAK_LOG.getDefaultState(), Items.OAK_LOG);
                Чертёж.добавить(list, i, y, 2, Blocks.OAK_LOG.getDefaultState(), Items.OAK_LOG);
                Чертёж.добавить(list, -2, y, i, Blocks.OAK_LOG.getDefaultState(), Items.OAK_LOG);
                Чертёж.добавить(list, 2, y, i, Blocks.OAK_LOG.getDefaultState(), Items.OAK_LOG);
            }
        }
        list.removeIf(э -> э.y() == 2 && ((э.x() == -1 && э.z() == -2) || (э.x() == 1 && э.z() == -2) || (э.x() == -2 && э.z() == 0) || (э.x() == 2 && э.z() == 0)));
        Чертёж.добавить(list, -1, 2, -2, Blocks.GLASS.getDefaultState(), Items.GLASS);
        Чертёж.добавить(list, 1, 2, -2, Blocks.GLASS.getDefaultState(), Items.GLASS);
        Чертёж.добавить(list, -2, 2, 0, Blocks.GLASS.getDefaultState(), Items.GLASS);
        Чертёж.добавить(list, 2, 2, 0, Blocks.GLASS.getDefaultState(), Items.GLASS);
        // Дверь занимает два блока. Раньше верхнюю половину не убирали, и
        // в проёме оставалось бревно — «дверь внутри блока бревна».
        list.removeIf(э -> э.x() == 0 && э.z() == -2 && (э.y() == 1 || э.y() == 2));
        Чертёж.добавить(list, 0, 1, -2,
            Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.HALF, DoubleBlockHalf.LOWER), Items.OAK_DOOR);
        Чертёж.добавить(list, 0, 2, -2,
            Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.HALF, DoubleBlockHalf.UPPER), null);
        Чертёж.добавить(list, -1, 3, 1, Blocks.WALL_TORCH.getDefaultState().with(net.minecraft.block.WallTorchBlock.FACING, net.minecraft.util.math.Direction.NORTH), Items.TORCH);
        Чертёж.добавить(list, 1, 3, 1, Blocks.WALL_TORCH.getDefaultState().with(net.minecraft.block.WallTorchBlock.FACING, net.minecraft.util.math.Direction.NORTH), Items.TORCH);
        // Крыша — последней, когда стены уже стоят.
        for (int x = -2; x <= 2; ++x) {
            for (int z = -2; z <= 2; ++z) {
                Чертёж.добавить(list, x, 4, z, Blocks.OAK_PLANKS.getDefaultState(), Items.OAK_PLANKS);
            }
        }
        return list;
    }

    private static List<Элемент> торг(boolean raisedFence) {
        ArrayList<Элемент> list = new ArrayList<>();
        int floorRadius=raisedFence?4:3;
        for(int x=-floorRadius;x<=floorRadius;x++)for(int z=-floorRadius;z<=floorRadius;z++)
            добавить(list,x,0,z,Blocks.OAK_PLANKS.getDefaultState(),Items.OAK_PLANKS);
        int fenceY=raisedFence?1:0;
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++) {
            if(Math.abs(x)!=4&&Math.abs(z)!=4)continue;
            boolean gate=x==0&&Math.abs(z)==4;
            добавить(list,x,fenceY,z,gate?Blocks.OAK_FENCE_GATE.getDefaultState():Blocks.OAK_FENCE.getDefaultState(),
                    gate?Items.OAK_FENCE_GATE:Items.OAK_FENCE);
        }
        Чертёж.добавить(list, -2, 1, 0, Blocks.CHEST.getDefaultState(), Items.CHEST);
        Чертёж.добавить(list, 2, 1, 0, Blocks.BARREL.getDefaultState(), Items.BARREL);
        Чертёж.добавить(list, -2, 1, 1, Blocks.LANTERN.getDefaultState(), Items.LANTERN);
        Чертёж.добавить(list, 2, 1, 1, Blocks.LANTERN.getDefaultState(), Items.LANTERN);
        Чертёж.добавить(list, -2, 1, -2, Blocks.RED_CARPET.getDefaultState(), Items.RED_CARPET);
        Чертёж.добавить(list, 2, 1, -2, Blocks.BLUE_CARPET.getDefaultState(), Items.BLUE_CARPET);
        return list;
    }
}
