/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.TraceMode;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class Recorder
extends Item {
    private static final Set<UUID> RECORDING = new HashSet<>();

    static boolean forget(UUID id) { return RECORDING.remove(id); }
    static void clearAll() { RECORDING.clear(); }

    public Recorder(Item.Settings properties) {
        super(properties);
    }

    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack held = user.getStackInHand(hand);
        if (!world.isClient && (!user.hasPermissionLevel(2) || user.isSpectator())) return TypedActionResult.fail(held);
        if (!world.isClient) {
            Recorder.toggle(user);
        }
        return TypedActionResult.success(held);
    }

    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!context.getWorld().isClient && (context.getPlayer() == null
                || !context.getPlayer().hasPermissionLevel(2) || context.getPlayer().isSpectator())) return ActionResult.FAIL;
        PlayerEntity player = context.getPlayer();
        if (!context.getWorld().isClient && player != null) {
            Recorder.toggle(player);
        }
        return ActionResult.SUCCESS;
    }

    private static void toggle(PlayerEntity player) {
        boolean writing = RECORDING.add(player.getUuid());
        if (!writing) RECORDING.remove(player.getUuid());
        String line = writing ? "самописец: пишу каждый тик — иди и прыгай" : "самописец: остановлен, итог в логе";
        McFriend.LOGGER.info(line);
        player.sendMessage((Text)Text.literal((String)line), true);
        if (player instanceof ServerPlayerEntity) {
            ServerPlayerEntity server = (ServerPlayerEntity)player;
            ServerPlayNetworking.send((ServerPlayerEntity)server, (CustomPayload)new TraceMode(writing));
        }
    }
}

