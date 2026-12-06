/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.place;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.place.Book;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public final class Watch {
    private static final List<Pending> waiting = new ArrayList<Pending>();

    private Watch() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            BlockItem item;
            if (level.isClient || !(level instanceof ServerWorld)) {
                return ActionResult.PASS;
            }
            ServerWorld server = (ServerWorld)level;
            ItemStack held = player.getStackInHand(hand);
            Item patt0$temp = held.getItem();
            if (!(patt0$temp instanceof BlockItem) || !((item = (BlockItem)patt0$temp).getBlock() instanceof BlockEntityProvider)) {
                return ActionResult.PASS;
            }
            Watch.watch(server, hit.getBlockPos(), player);
            Watch.watch(server, hit.getBlockPos().offset(hit.getSide()), player);
            return ActionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> Watch.look());
        ServerWorldEvents.UNLOAD.register((server, world) -> waiting.removeIf(p -> p.level() == world));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> waiting.clear());
    }

    private static void watch(ServerWorld level, BlockPos where, PlayerEntity who) {
        if (Watch.box(level, where) != null) {
            return;
        }
        waiting.add(new Pending(level, where.toImmutable(), who.getName().getString()));
    }

    private static void look() {
        if (waiting.isEmpty()) {
            return;
        }
        List<Pending> batch = List.copyOf(waiting);
        waiting.clear();
        for (Pending one : batch) {
            if (Watch.box(one.level(), one.where()) == null) continue;
            Book.of(one.level()).own(one.where(), Book.Whose.OWN);
            McFriend.LOGGER.info("Места: {} поставил ящик в {} — теперь он хозяйский", one.who(), one.where().toShortString());
        }
    }

    private static Inventory box(ServerWorld level, BlockPos where) {
        Inventory container;
        BlockEntity blockEntity = level.getBlockEntity(where);
        return blockEntity instanceof Inventory ? (container = (Inventory)blockEntity) : null;
    }

    private record Pending(ServerWorld level, BlockPos where, String who) {
    }
}

