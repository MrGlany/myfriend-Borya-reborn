/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import com.mojang.datafixers.util.Pair;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.okno.ОкноБори;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.BlockItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public final class BoryaBag
extends ScreenHandler {
    public static final ScreenHandlerType<BoryaBag> ТИП = (ScreenHandlerType)Registry.register((Registry)Registries.SCREEN_HANDLER, (Identifier)McFriend.id("borya_bag"), new ScreenHandlerType(BoryaBag::new, FeatureFlags.VANILLA_FEATURES));
    static final int МЕШОК = 27;
    public static final int РУКА = 27;
    public static final int БРОНЯ = 28;
    public static final int ЯЧЕЙКИ = 32;
    public static final int БОРИНЫХ = 42 + МешокБори.ЗАПАСНЫЕ.length;
    public static final int РУКА_X = -30;
    public static final int РУКА_Y = 18;
    public static final int БРОНЯ_Y = 48;
    public static final int РЯДОВ = 5;
    private final Inventory мешок;
    private final BoryaEntity чей;
    private static final Identifier[] СИЛУЭТ_БРОНИ = new Identifier[]{PlayerScreenHandler.EMPTY_HELMET_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_CHESTPLATE_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_LEGGINGS_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_BOOTS_SLOT_TEXTURE};

    public static void register() {
        AttackEntityCallback.EVENT.register((игрок, мир, рука, кто, попал) -> {
            if (кто instanceof BoryaEntity && BoryaBag.можно(игрок) && !миромКлиент(мир) && net.donila.friend.net.BoryaAccess.near(игрок, (BoryaEntity)кто)) {
                BoryaBag.открыть(игрок, (BoryaEntity)кто);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
        // Shift + ПКМ по Боре — окно заказа добычи (обычный ПКМ — диалог/ followers).
        UseEntityCallback.EVENT.register((игрок, мир, рука, кто, удар) -> {
            if (!(кто instanceof BoryaEntity) || !игрок.isSneaking() || игрок.isSpectator()) {
                return ActionResult.PASS;
            }
            if (!миромКлиент(мир)) {
                if (!net.donila.friend.net.BoryaAccess.near(игрок, (BoryaEntity)кто)) return ActionResult.PASS;
                игрок.openHandledScreen(new net.minecraft.screen.SimpleNamedScreenHandlerFactory(
                    (id, твой, игрок2) -> new ЗаказДобычиМеню(id, твой, (BoryaEntity)кто),
                    Text.literal(net.donila.friend.talk.Язык.т("Заказ добычи Боре"))));
            }
            return ActionResult.SUCCESS;
        });
    }

    private static boolean миромКлиент(net.minecraft.world.World мир) {
        return мир.isClient;
    }

    public static boolean можно(PlayerEntity игрок) {
        // Раньше мешок открывался только в креативе. Теперь Shift+ЛКМ
        // работает и в выживании — distance проверяется в canUse().
        return игрок.isSneaking() && !игрок.isSpectator();
    }

    public static void открыть(PlayerEntity игрок, BoryaEntity боря) {
        if (!net.donila.friend.net.BoryaAccess.near(игрок, боря)) return;
        игрок.openHandledScreen((NamedScreenHandlerFactory)new SimpleNamedScreenHandlerFactory((id, твой, кто) -> new BoryaBag(id, твой, боря), (Text)Text.literal((String)"Мешок Бори")));
    }

    public BoryaBag(int id, PlayerInventory твой) {
        this(id, твой, (Inventory)new МешокБори(), (Inventory)new SimpleInventory(1), new ОкноБори.Броня(null), null);
    }

    public BoryaBag(int id, PlayerInventory твой, BoryaEntity боря) {
        this(id, твой, боря.bag(), new Рука(боря), new ОкноБори.Броня(боря), боря);
    }

    private BoryaBag(int id, PlayerInventory твой, Inventory мешок, Inventory рука, Inventory броня, BoryaEntity боря) {
        super(ТИП, id);
        int i;
        int i2;
        this.мешок = мешок;
        this.чей = боря;
        мешок.onOpen(твой.player);
        for (int ряд = 0; ряд < 3; ++ряд) {
            for (i2 = 0; i2 < 9; ++i2) {
                this.addSlot(new Slot(мешок, i2 + ряд * 9, 8 + i2 * 18, 18 + ряд * 18));
            }
        }
        this.addSlot(new Slot(рука, 0, -30, 18));
        for (i = 0; i < 4; ++i) {
            this.addSlot(new Своё(броня, i, -30, 48 + i * 18, СИЛУЭТ_БРОНИ[i]));
        }
        for (i = 0; i < МешокБори.В_ОКНЕ.length; ++i) {
            this.addSlot(new Своё(мешок, МешокБори.В_ОКНЕ[i], 8 + i * 18, 72, МешокБори.контур(МешокБори.В_ОКНЕ[i])));
        }
        this.addSlot(new Своё(мешок, 35, 8, 90, МешокБори.контур(35)));
        this.addSlot(new Своё(мешок, 36, 26, 90, МешокБори.контур(36)));
        for (i = 0; i < МешокБори.ЗАПАСНЫЕ.length; ++i) {
            this.addSlot(new Своё(мешок, МешокБори.ЗАПАСНЫЕ[i], 8 + (2 + i) * 18, 90, МешокБори.контур(МешокБори.ЗАПАСНЫЕ[i])));
        }
        int вниз = 18;
        for (int ряд = 0; ряд < 3; ++ряд) {
            for (int i3 = 0; i3 < 9; ++i3) {
                this.addSlot(new Slot((Inventory)твой, i3 + ряд * 9 + 9, 8 + i3 * 18, 103 + вниз + ряд * 18));
            }
        }
        for (i2 = 0; i2 < 9; ++i2) {
            this.addSlot(new Slot((Inventory)твой, i2, 8 + i2 * 18, 161 + вниз));
        }
    }

    @Override
    public void onSlotClick(int slot, int button, net.minecraft.screen.slot.SlotActionType action, PlayerEntity player) {
        if (canUse(player)) super.onSlotClick(slot, button, action, player);
    }

    public ItemStack quickMove(PlayerEntity player, int slot) {
        if (!canUse(player) || slot < 0 || slot >= this.slots.size()) return ItemStack.EMPTY;
        Slot slot2 = (Slot)this.slots.get(slot);
        if (slot2 == null || !slot2.hasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack s = slot2.getStack();
        ItemStack было = s.copy();
        if (slot < БОРИНЫХ ? !this.insertItem(s, БОРИНЫХ, this.slots.size(), true) : !this.insertItem(s, 0, 27, false)) {
            return ItemStack.EMPTY;
        }
        if (s.isEmpty()) {
            slot2.setStack(ItemStack.EMPTY);
        } else {
            slot2.markDirty();
        }
        return было;
    }

    public boolean canUse(PlayerEntity player) {
        return player.getWorld().isClient || net.donila.friend.net.BoryaAccess.near(player, this.чей);
    }

    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.мешок.onClose(player);
    }

    private static final class Рука
    implements Inventory {
        private final BoryaEntity боря;

        Рука(BoryaEntity боря) {
            this.боря = боря;
        }

        public int size() {
            return 1;
        }

        public boolean isEmpty() {
            return this.боря.getMainHandStack().isEmpty();
        }

        public ItemStack getStack(int slot) {
            return this.боря.getMainHandStack();
        }

        public ItemStack removeStack(int slot, int amount) {
            ItemStack вРуке = this.боря.getMainHandStack();
            if (вРуке.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack взял = вРуке.split(amount);
            if (вРуке.isEmpty()) {
                this.боря.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            }
            return взял;
        }

        public ItemStack removeStack(int slot) {
            ItemStack вРуке = this.боря.getMainHandStack();
            this.боря.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            return вРуке;
        }

        public void setStack(int slot, ItemStack stack) {
            this.боря.setStackInHand(Hand.MAIN_HAND, stack);
            this.боря.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0f);
        }

        public void markDirty() {
        }

        public boolean canPlayerUse(PlayerEntity player) {
            return true;
        }

        public void clear() {
            this.боря.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    private static final class Своё
    extends Slot {
        private final Identifier контур;

        Своё(Inventory ящик, int место, int x, int y, Identifier контур) {
            super(ящик, место, x, y);
            this.контур = контур;
        }

        public boolean canInsert(ItemStack stack) {
            return this.inventory.isValid(this.getIndex(), stack);
        }

        public Pair<Identifier, Identifier> getBackgroundSprite() {
            return this.контур == null ? null : Pair.of(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, this.контур);
        }
    }
}

