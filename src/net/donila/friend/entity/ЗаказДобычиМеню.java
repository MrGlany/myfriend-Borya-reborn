package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.donila.friend.net.ЗаказДобычиПакет;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Меню заказа: один слот, в который кладётся блок-образец, и число. */
public final class ЗаказДобычиМеню extends ScreenHandler {
    public static final ScreenHandlerType<ЗаказДобычиМеню> ТИП = (ScreenHandlerType<ЗаказДобычиМеню>)net.minecraft.registry.Registry.register(
        (net.minecraft.registry.Registry<ScreenHandlerType<?>>)Registries.SCREEN_HANDLER,
        McFriend.id("mine_order"), new ScreenHandlerType<>(ЗаказДобычиМеню::new, net.minecraft.resource.featuretoggle.FeatureFlags.VANILLA_FEATURES));

    private final net.minecraft.inventory.SimpleInventory образец = new net.minecraft.inventory.SimpleInventory(1);
    private final BoryaEntity боря;
    private final PlayerEntity viewer;
    private final net.minecraft.world.World openingWorld;
    private final long revision;
    private boolean orderConsumed;

    public ЗаказДобычиМеню(int id, PlayerInventory твой) {
        this(id, твой, null);
    }

    public ЗаказДобычиМеню(int id, PlayerInventory твой, BoryaEntity боря) {
        super(ТИП, id);
        this.боря = боря;
        this.viewer = твой.player;
        this.openingWorld = viewer.getWorld();
        this.revision = боря == null ? -1 : боря.interactionRevision();
        this.addSlot(new net.minecraft.screen.slot.Slot(this.образец, 0, 148, 35) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.getItem() instanceof BlockItem;
            }
        });
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new net.minecraft.screen.slot.Slot(твой, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new net.minecraft.screen.slot.Slot(твой, i, 8 + i * 18, 142));
        }
        // Дуп-эксплойт (issue #5): раньше сюда копировался блок из главной руки
        // не снимая его — каждое открытие окна давало +1 предмет. Больше не копируем;
        // образец кладётся в слот вручную.
    }

    public boolean естьОбразец() {
        ItemStack s = this.образец.getStack(0);
        return !s.isEmpty() && s.getItem() instanceof BlockItem;
    }

    public String блок() {
        ItemStack s = this.образец.getStack(0);
        if (s.isEmpty() || !(s.getItem() instanceof BlockItem)) {
            return "stone";
        }
        return Registries.BLOCK.getId(((BlockItem)s.getItem()).getBlock()).toString();
    }

    @Override
    public boolean canUse(PlayerEntity игрок) {
        return игрок == viewer && игрок.getWorld() == openingWorld && (openingWorld.isClient
                || this.боря != null && this.боря.interactionRevision() == revision
                && net.donila.friend.net.BoryaAccess.near(игрок, this.боря));
    }

    public BoryaEntity target() { return this.боря; }

    public boolean consumeOrderRequest() {
        if (orderConsumed) return false;
        orderConsumed = true;
        return true;
    }

    @Override
    public void onSlotClick(int slot, int button, net.minecraft.screen.slot.SlotActionType action, PlayerEntity player) {
        if (canUse(player)) super.onSlotClick(slot, button, action, player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity игрок, int индекс) {
        return ItemStack.EMPTY;
    }

    @Override
    public void onClosed(PlayerEntity игрок) {
        if (!игрок.getWorld().isClient && !this.образец.getStack(0).isEmpty()) {
            игрок.getInventory().offerOrDrop(this.образец.removeStack(0));
        }
        super.onClosed(игрок);
    }

    public static void заказать(ServerPlayerEntity игрок, BoryaEntity боря, String блок, int надо, boolean отмена) {
        if (!net.donila.friend.net.BoryaAccess.near(игрок, боря)) return;
        if (отмена) {
            боря.заказДобычи().сбросить();
        } else {
            боря.заказДобычи().начать(игрок.getUuid(), блок, надо);
        }
    }

    public static void register() {
        // Регистрация типа меню уже выполнена статическим полем ТИП.
    }
}
