/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import com.mojang.datafixers.util.Pair;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.okno.ОкноБори;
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
    public static final ScreenHandlerType<BoryaBag> ТИП = Registry.register(Registries.SCREEN_HANDLER, (Identifier)McFriend.id("borya_bag"), new ScreenHandlerType<BoryaBag>(BoryaBag::new, FeatureFlags.VANILLA_FEATURES));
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
    private final PlayerEntity viewer;
    private final net.minecraft.world.World openingWorld;
    private final long revision;
    private static final Identifier[] СИЛУЭТ_БРОНИ = new Identifier[]{PlayerScreenHandler.EMPTY_HELMET_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_CHESTPLATE_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_LEGGINGS_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_BOOTS_SLOT_TEXTURE};

    public static void register() {
        // The default gesture follows vanilla's rebindable sneak/use actions.
        // The obsolete mining-order screen has no gameplay entry point.
        UseEntityCallback.EVENT.register((игрок, мир, рука, кто, удар) -> {
            if (!(кто instanceof BoryaEntity боря) || !можно(игрок) || рука != Hand.MAIN_HAND) {
                return ActionResult.PASS;
            }
            if (!мир.isClient) {
                if (!net.donila.friend.net.BoryaAccess.near(игрок, боря)) return ActionResult.PASS;
                открыть(игрок, боря);
            }
            return ActionResult.SUCCESS;
        });
    }

    public static boolean можно(PlayerEntity игрок) {
        // Sneak + use, including survival. Ownership and distance are server checked.
        return игрок.isSneaking() && !игрок.isSpectator();
    }

    public static void открыть(PlayerEntity игрок, BoryaEntity боря) {
        if (!net.donila.friend.net.BoryaAccess.near(игрок, боря)) return;
        игрок.openHandledScreen((NamedScreenHandlerFactory)new SimpleNamedScreenHandlerFactory((id, твой, кто) -> new BoryaBag(id, твой, боря), (Text)Text.literal((String)"Мешок Бори")));
        if (игрок instanceof net.minecraft.server.network.ServerPlayerEntity server) боря.syncHandVisual(server);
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
        this.viewer = твой.player;
        this.openingWorld = viewer.getWorld();
        this.revision = боря == null ? -1 : боря.interactionRevision();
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
        if (!canUse(player)) return;
        if (чей == null || openingWorld.isClient) {
            super.onSlotClick(slot, button, action, player);
            return;
        }
        // Screen clicks run outside the companion's usual mob tick.
        net.donila.friend.skills.WorldSkills.под(чей.хозяин());
        try { super.onSlotClick(slot, button, action, player); }
        finally { net.donila.friend.skills.WorldSkills.назад(); }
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
        return player == viewer && player.getWorld() == openingWorld && (openingWorld.isClient
                || this.чей != null && this.чей.interactionRevision() == revision
                && net.donila.friend.net.BoryaAccess.near(player, this.чей));
    }

    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.мешок.onClose(player);
        if (this.чей != null && canUse(player) && player instanceof net.minecraft.server.network.ServerPlayerEntity server)
            this.чей.syncHandVisual(server);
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

