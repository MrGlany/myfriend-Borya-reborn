package net.donila.friend.net;

import net.donila.friend.McFriend;
import net.donila.friend.entity.ЗаказДобычиМеню;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/** Игрок → сервер: «добыть N блоков», «отменить» или «закрыть окно» без заказа. */
public record ЗаказДобычиПакет(String блок, int надо, boolean отмена, int syncId) implements CustomPayload {
    public static final CustomPayload.Id<ЗаказДобычиПакет> TYPE = new CustomPayload.Id(McFriend.id("mine_order"));
    public static final PacketCodec<PacketByteBuf, ЗаказДобычиПакет> CODEC = CustomPayload.codecOf(ЗаказДобычиПакет::write, ЗаказДобычиПакет::read);

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }

    private void write(PacketByteBuf buf) {
        buf.writeString(this.блок);
        buf.writeVarInt(this.надо);
        buf.writeBoolean(this.отмена);
        buf.writeVarInt(this.syncId);
    }

    private static ЗаказДобычиПакет read(PacketByteBuf buf) {
        return new ЗаказДобычиПакет(buf.readString(256), buf.readVarInt(), buf.readBoolean(), buf.readVarInt());
    }

    public static void принять(ЗаказДобычиПакет пакет, ServerPlayerEntity игрок) {
        if (!RequestGuard.allow(игрок, RequestGuard.Action.MINING_ORDER)) return;
        if (!(игрок.currentScreenHandler instanceof ЗаказДобычиМеню menu) || menu.syncId != пакет.syncId() || !menu.canUse(игрок)) return;
        var боря = menu.target();
        if (!BoryaAccess.near(игрок, боря)) return;
        if (!menu.consumeOrderRequest()) return;
        if (пакет.отмена()) {
            боря.заказДобычи().сбросить();
            return;
        }
        if (пакет.надо() < 1 || пакет.надо() > 128) return;
        String raw = menu.естьОбразец() ? menu.блок() : пакет.блок();
        if (raw == null || raw.isBlank() || raw.length() > 256) return;
        Identifier id = Identifier.tryParse(raw);
        if (id == null || !Registries.BLOCK.containsId(id) || Registries.BLOCK.get(id) == Blocks.AIR) return;
        // Не позволяем новым пакетам перезаписать незавершённый заказ.
        if (боря.заказДобычи().активен()) return;
        боря.заказДобычи().начать(игрок.getUuid(), id.toString(), пакет.надо());
    }
}
