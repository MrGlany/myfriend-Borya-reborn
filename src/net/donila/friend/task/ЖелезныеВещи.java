/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.Снаряжение;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShieldItem;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ЖелезныеВещи {
    public static final int БИТ_ДОСПЕХОВ = 15;
    private static final Object[] ПОРЯДОК = new Object[]{ДеревянныеВещи.Вещь.МЕЧ, ДеревянныеВещи.Вещь.КИРКА, ДеревянныеВещи.Вещь.ТОПОР, Доспех.НАГРУДНИК, Доспех.ПОНОЖИ, Доспех.БОТИНКИ, Доспех.ШЛЕМ, Доспех.ЩИТ, ДеревянныеВещи.Вещь.ЛОПАТА, ДеревянныеВещи.Вещь.МОТЫГА};
    public static final int ТИКОВ_НА_ШТУКУ = 200;

    private ЖелезныеВещи() {
    }

    public static boolean слиток(ItemStack s) {
        return s.isOf(Items.IRON_INGOT);
    }

    public static boolean сырьё(ItemStack s) {
        return s.isOf(Items.RAW_IRON) || s.isIn(ItemTags.IRON_ORES);
    }

    public static boolean железо(ItemStack s) {
        return ЖелезныеВещи.слиток(s) || ЖелезныеВещи.сырьё(s);
    }

    public static boolean уголь(ItemStack s) {
        return s.isOf(Items.COAL) || s.isOf(Items.CHARCOAL);
    }

    public static int слитковУНего(BoryaEntity who) {
        return Box.count(who.bag(), ЖелезныеВещи::слиток);
    }

    public static int сырьяУНего(BoryaEntity who) {
        return Box.count(who.bag(), ЖелезныеВещи::сырьё);
    }

    public static int угляУНего(BoryaEntity who) {
        return Box.count(who.bag(), ЖелезныеВещи::уголь);
    }

    public static int вСундуках(BoryaEntity who, ServerWorld мир) {
        int всего = 0;
        for (BlockPos p : ДеревянныеВещи.сундукиДома(who, мир)) {
            Inventory ящик = ChestKnowledge.remembered(who, мир, p);
            if (ящик == null) continue;
            всего += Box.count(ящик, ЖелезныеВещи::железо);
        }
        return всего;
    }

    public static boolean своё(BoryaEntity who, ItemStack s) {
        if (s.isOf(Items.FURNACE)) {
            return true;
        }
        return !(!ЖелезныеВещи.железо(s) && !ЖелезныеВещи.уголь(s) || !who.запасЖелеза().нужноЖелезное() && who.запасЖелеза().плавит() == null);
    }

    public static boolean делает() {
        return ДеревянныеВещи.добыча() && ДеревянныеВещи.железоКакВИгре();
    }

    public static boolean нужнаЖелезная(BoryaEntity who, ДеревянныеВещи.Вещь в) {
        if (!ДеревянныеВещи.умеет(в, ДеревянныеВещи.Ступень.ЖЕЛЕЗО)) {
            return false;
        }
        List<ItemStack> мои = ДеревянныеВещи.мои(who, в);
        return мои.isEmpty() || ДеревянныеВещи.хуже(в, мои, ДеревянныеВещи.Ступень.ЖЕЛЕЗО) || мои.stream().allMatch(ДеревянныеВещи::почтиСломана);
    }

    public static boolean нужен(BoryaEntity who, Доспех д) {
        if (!ДеревянныеВещи.железоКакВИгре()) {
            return false;
        }
        Inventory мешок = who.bag();
        if (д == Доспех.ЩИТ) {
            if (!Снаряжение.умеетЩит() || who.getOffHandStack().getItem() instanceof ShieldItem) {
                return false;
            }
            return !Box.has(мешок, s -> s.getItem() instanceof ShieldItem);
        }
        if (!Снаряжение.умеетЖелезнуюБроню() || Снаряжение.ступеньБрони(who.getEquippedStack(д.место)) >= 2) {
            return false;
        }
        for (int i = 0; i < мешок.size(); ++i) {
            ArmorItem броня;
            ItemStack s2 = мешок.getStack(i);
            Item item = s2.getItem();
            if (!(item instanceof ArmorItem) || (броня = (ArmorItem)item).getSlotType() != д.место || Снаряжение.ступеньБрони(s2) < 2) continue;
            return false;
        }
        return true;
    }

    static Расклад посчитать(BoryaEntity who, ServerWorld мир) {
        Расклад р = new Расклад();
        if (!ДеревянныеВещи.железоКакВИгре()) {
            return р;
        }
        р.слитков = ЖелезныеВещи.слитковУНего(who);
        р.сырья = ЖелезныеВещи.сырьяУНего(who);
        р.вПечке = who.запасЖелеза().моёВПечке();
        р.вСундуках = who.дом().дом() == null ? 0 : ЖелезныеВещи.вСундуках(who, мир);
        int есть = р.всего();
        int слитков = р.слитков;
        boolean хватает = true;
        for (Object о : ПОРЯДОК) {
            boolean сейчас;
            int надо;
            if (о instanceof ДеревянныеВещи.Вещь) {
                ДеревянныеВещи.Вещь в = (ДеревянныеВещи.Вещь)(о);
                if (!ЖелезныеВещи.нужнаЖелезная(who, в)) continue;
                надо = в.досок;
                р.нужныВсе.add(в);
            } else {
                Доспех д = (Доспех)о;
                if (!ЖелезныеВещи.нужен(who, д)) continue;
                надо = д.железа;
                р.доспехиВсе.add(д);
            }
            р.нужно += надо;
            if (!хватает || есть < надо) {
                хватает = false;
                continue;
            }
            есть -= надо;
            р.наЦель += надо;
            boolean bl = сейчас = слитков >= надо;
            if (!сейчас && р.первойЖдёт == 0) {
                р.первойЖдёт = надо;
                р.слитковПодНеё = слитков;
            }
            int n = слитков = сейчас ? слитков - надо : 0;
            if (о instanceof ДеревянныеВещи.Вещь) {
                ДеревянныеВещи.Вещь в = (ДеревянныеВещи.Вещь)(о);
                р.цель.add(в);
                if (!сейчас) continue;
                р.сейчас.add(в);
                continue;
            }
            р.доспехи.add((Доспех)о);
            if (!сейчас) continue;
            р.доспехиСейчас.add((Доспех)о);
        }
        return р;
    }

    public static boolean цель(BoryaEntity who, ДеревянныеВещи.Вещь в) {
        World world;
        if (!ДеревянныеВещи.железоКакВИгре() || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        return who.запасЖелеза().расклад((BoryaEntity)who, (ServerWorld)мир).цель.contains(в);
    }

    public static boolean сейчас(BoryaEntity who, ServerWorld мир, ДеревянныеВещи.Вещь в) {
        return who.запасЖелеза().расклад((BoryaEntity)who, (ServerWorld)мир).сейчас.contains(в);
    }

    public static int маска(Расклад р) {
        int маска = 0;
        for (ДеревянныеВещи.Вещь в : р.нужныВсе) {
            маска |= new ДеревянныеВещи.Заказ(в, ДеревянныеВещи.Ступень.ЖЕЛЕЗО).бит();
        }
        for (Доспех д : р.доспехиВсе) {
            маска |= д.бит();
        }
        return маска;
    }

    public static int угляНа(int руды) {
        return (руды + 7) / 8;
    }

    public static int досокНаПлавку(int руды) {
        return (руды * 2 + 2) / 3;
    }

    public static int оставитьСебе(BoryaEntity who, Map<Item, Integer> отдаёт) {
        ServerWorld мир;
        block5: {
            block4: {
                World world;
                if (!ЖелезныеВещи.делает() || !((world = who.getWorld()) instanceof ServerWorld)) break block4;
                мир = (ServerWorld)world;
                if (!отдаёт.isEmpty()) break block5;
            }
            return 0;
        }
        Расклад р = who.запасЖелеза().расклад(who, мир);
        int надоСырья = Math.max(0, р.нужно - р.слитков - р.вПечке);
        int оставил = 0;
        int сырьяОставил = 0;
        for (Map.Entry<Item, Integer> е : отдаёт.entrySet()) {
            if (надоСырья <= 0) break;
            if (!ЖелезныеВещи.сырьё(new ItemStack((ItemConvertible)е.getKey()))) continue;
            int n2 = Math.min(е.getValue(), надоСырья);
            е.setValue(е.getValue() - n2);
            надоСырья -= n2;
            сырьяОставил += n2;
            оставил += n2;
        }
        int сырьяВсего = Math.min(Math.max(0, р.нужно - р.слитков - р.вПечке), р.сырья);
        int угляНадо = сырьяОставил > 0 || сырьяВсего > 0 ? ЖелезныеВещи.угляНа(Math.max(сырьяОставил, сырьяВсего)) : 0;
        for (Map.Entry<Item, Integer> е : отдаёт.entrySet()) {
            if (угляНадо <= 0) break;
            if (!ЖелезныеВещи.уголь(new ItemStack((ItemConvertible)е.getKey()))) continue;
            int n3 = Math.min(е.getValue(), угляНадо);
            е.setValue(е.getValue() - n3);
            угляНадо -= n3;
            оставил += n3;
        }
        отдаёт.values().removeIf(n -> n <= 0);
        return оставил;
    }

    static boolean вынутьСлитки(BoryaEntity who, int сколько) {
        return ДеревянныеВещи.вынуть(who, ЖелезныеВещи::слиток, сколько);
    }

    public static ItemStack сделать(BoryaEntity who, ServerWorld мир, Доспех д) {
        if (!who.снаряжение().returns().hasRoom() || ЖелезныеВещи.слитковУНего(who) < д.железа) {
            return ItemStack.EMPTY;
        }
        if (д.досок > 0) {
            ДеревянныеВещи.вДоски(who, мир, д.досок);
            if (!who.снаряжение().returns().hasRoom()
                    || !ДеревянныеВещи.вынуть(who, ДеревянныеВещи::доска, д.досок)) {
                return ItemStack.EMPTY;
            }
        }
        if (!ЖелезныеВещи.вынутьСлитки(who, д.железа)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack((ItemConvertible)д.вещь);
    }

    public static enum Доспех implements ДеревянныеВещи.Изделие
    {
        НАГРУДНИК(Items.IRON_CHESTPLATE, EquipmentSlot.CHEST, 8, 0, "железный нагрудник", "делает нагрудник"),
        ПОНОЖИ(Items.IRON_LEGGINGS, EquipmentSlot.LEGS, 7, 0, "железные поножи", "делает поножи"),
        БОТИНКИ(Items.IRON_BOOTS, EquipmentSlot.FEET, 4, 0, "железные ботинки", "делает ботинки"),
        ШЛЕМ(Items.IRON_HELMET, EquipmentSlot.HEAD, 5, 0, "железный шлем", "делает шлем"),
        ЩИТ(Items.SHIELD, EquipmentSlot.OFFHAND, 1, 6, "щит", "делает щит");

        public final Item вещь;
        public final EquipmentSlot место;
        public final int железа;
        public final int досок;
        public final String имя;
        public final String дело;

        private Доспех(Item вещь, EquipmentSlot место, int железа, int досок, String имя, String дело) {
            this.вещь = вещь;
            this.место = место;
            this.железа = железа;
            this.досок = досок;
            this.имя = имя;
            this.дело = дело;
        }

        @Override
        public Item предмет() {
            return this.вещь;
        }

        @Override
        public String имя() {
            return this.имя;
        }

        @Override
        public String дело() {
            return this.дело;
        }

        @Override
        public ДеревянныеВещи.Ступень ступень() {
            return ДеревянныеВещи.Ступень.ЖЕЛЕЗО;
        }

        @Override
        public int железа() {
            return this.железа;
        }

        @Override
        public int досокСверх() {
            return this.досок;
        }

        public int бит() {
            return 1 << 15 + this.ordinal();
        }
    }

    public static final class Расклад {
        public final EnumSet<ДеревянныеВещи.Вещь> цель = EnumSet.noneOf(ДеревянныеВещи.Вещь.class);
        public final EnumSet<ДеревянныеВещи.Вещь> сейчас = EnumSet.noneOf(ДеревянныеВещи.Вещь.class);
        public final List<Доспех> доспехи = new ArrayList<Доспех>();
        public final List<Доспех> доспехиСейчас = new ArrayList<Доспех>();
        public final EnumSet<ДеревянныеВещи.Вещь> нужныВсе = EnumSet.noneOf(ДеревянныеВещи.Вещь.class);
        public final List<Доспех> доспехиВсе = new ArrayList<Доспех>();
        public int нужно;
        public int слитков;
        public int сырья;
        public int вПечке;
        public int вСундуках;
        public int первойЖдёт;
        public int слитковПодНеё;
        public int наЦель;

        public int всего() {
            return this.слитков + this.сырья + this.вПечке + this.вСундуках;
        }

        public int неХватает() {
            return Math.max(0, this.нужно - this.всего());
        }

        public boolean естьСейчас() {
            return !this.сейчас.isEmpty() || !this.доспехиСейчас.isEmpty();
        }

        public String toString() {
            return "нужно " + this.нужно + " (" + String.valueOf(this.нужныВсе) + String.valueOf(this.доспехиВсе) + "), слитков " + this.слитков + ", сырья " + this.сырья + ", в печке " + this.вПечке + ", в сундуках " + this.вСундуках + "; цель " + String.valueOf(this.цель) + String.valueOf(this.доспехи) + ", сейчас " + String.valueOf(this.сейчас) + String.valueOf(this.доспехиСейчас);
        }
    }
}

