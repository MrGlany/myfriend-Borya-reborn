package net.donila.friend.task;

import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.world.World;

/** Store only home-world spatial state, never inventory, skills or relationship state. */
public final class NetherMemory {
    private static final String DIM = "JourneyDimensionV1", HOME = "JourneyHomeV1", AUTH = "JourneyAuthorizedV1";
    private static final String OVERWORLD = "minecraft:overworld", NETHER = "minecraft:the_nether";
    private static final Set<String> SPATIAL = Set.of(
        "ДомНочей","ДомДругойX","ДомДругойZ","ДомДень","Дом","Кровать","СобытияДома",
        "CraterRepairV1","Стройки","БлокиНужда","БлокиСказалУход","БлокиПереехало","БлокиОтпущен",
        "БлокиМесто","БлокиВерх","БлокиРадиус","ДеревоНетДо","ДеревоПросил","ДеревоУличныйВерстак",
        "КаменьНетДо","КаменьПросил","КаменьЛесенка","КаменьЛесенкаКуда","КаменьЛесенкаГлубже",
        "ЖелезоПросил","ЖелезоПросилНужно","ЖелезоПросилКамень","ЖелезоПечка","ЖелезоПечкаНаУлице",
        "ЖелезоПлавит","ЖелезоПоложил","ЖелезоЗабрал","ЖелезоЧужого","ЖелезоСказалУПечки",
        "ЖелезоСломана","ЖелезоСломанаСвоя","ЖелезоСЗемли","ЖелезоСЗемлиТоплива","ЖелезоСЗемлиБыло",
        "ЖелезоТопливо","ЖелезоСломалКто","РощаУгол","РощаВерх","РощаСажал","РощаДосадить",
        "РощаПлохие","РощаСрубленные","Дрова","ДроваОтказ","СвояШахта","mcfriend_постройки","Постройка","WorkBlocksV2",
        "WorkshopBlocksV1","НораОткрыть","НораСтоя","НораВход","ShelterBlocksV2","ШахтаТемнота","КиркаПоказал");
    private static final Set<String> TRANSIENT = Set.of(
        "ШахтаВнизу","ШахтаСпустилсяВ","ШахтаЖдатьДо","ШахтаРядомПриСпуске","ШахтаЗанятПриСпуске",
        "ШахтаПрыгнутьДо","ШахтаВстретитьДо","ШахтаВместе","ШахтаПросится","ШахтаЖдётОтвета",
        "ШахтаНеПроситьДо","ШахтаВход","КиркаКроватьСна","КиркаТыБылТут","КиркаПроснулся",
        "КиркаНесётКровать","КиркаКомуКровать","КиркаМирСна","КиркаТипКровати","КиркаГоловаКровати",
        "КиркаНогиКровати","Замуровал","ЗамуровалКто","ЗаМнойМесто","ЗаМнойС","УДома","ДомойПоКнопке",
        "CaveHomeGuide","ДомойРазошлись","ЗаМнойДалеко","ПешкомПослеСмерти","Проводы","ПроводыОтказ",
        "ПроводыБросили","РазбудилиВ","РазбудилиДоУтра","РазбудилиБезСил","УдаровВоСне","УдарыВоСнеС",
        "mcfriend_другой_мир");
    private boolean authorized;
    private NbtCompound home = new NbtCompound();
    public boolean authorized() { return authorized; }
    public NbtCompound read(NbtCompound original, World world) {
        return read(original, world.getRegistryKey().getValue().toString());
    }
    public NbtCompound read(NbtCompound original, String current) {
        authorized = false;
        home = new NbtCompound();
        String from = original.getString(DIM);
        if (!original.getBoolean(AUTH)) return original;
        if (NETHER.equals(current) && NETHER.equals(from)) {
            authorized = true;
            home = original.getCompound(HOME).copy();
            return original;
        }
        if (NETHER.equals(current) && OVERWORLD.equals(from)) {
            NbtCompound nbt = original.copy();
            for (String key : SPATIAL) {
                NbtElement value = nbt.get(key);
                if (value != null) home.put(key, value.copy());
                nbt.remove(key);
            }
            if (nbt.containsUuid("Хозяин")) home.putUuid("Хозяин",nbt.getUuid("Хозяин"));
            resetTransient(nbt);
            authorized = true;
            return nbt;
        }
        if (OVERWORLD.equals(current) && NETHER.equals(from)) {
            NbtCompound nbt = original.copy();
            SPATIAL.forEach(nbt::remove);
            resetTransient(nbt);
            NbtCompound saved = original.getCompound(HOME);
            boolean sameOwner = saved.containsUuid("Хозяин") == original.containsUuid("Хозяин")
                && (!saved.containsUuid("Хозяин") || saved.getUuid("Хозяин").equals(original.getUuid("Хозяин")));
            if (!sameOwner) return nbt;
            for (String key : SPATIAL) {
                NbtElement value = saved.get(key);
                if (value != null) nbt.put(key, value.copy());
            }
            return nbt;
        }
        return original;
    }
    private static void resetTransient(NbtCompound nbt) {
        NbtCompound old = nbt.getCompound("mcfriend_другой_мир");
        TRANSIENT.forEach(nbt::remove);
        NbtCompound keep = new NbtCompound();
        keep.putLongArray("держу",old.getLongArray("держу"));
        keep.putBoolean("драконПобеждён",old.getBoolean("драконПобеждён"));
        nbt.put("mcfriend_другой_мир",keep);
    }
    public void write(NbtCompound nbt, World world, boolean entering) {
        write(nbt, world.getRegistryKey().getValue().toString(), entering);
    }
    public void write(NbtCompound nbt, String dimension, boolean entering) {
        nbt.putString(DIM, dimension);
        nbt.putBoolean(AUTH, authorized || entering);
        if (authorized) nbt.put(HOME, home.copy());
    }
}
