/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.util.HashMap;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ChiselMode;
import net.donila.friend.move.Breaking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class ChiselTest {
    private static final int LIMIT = 128;
    private static java.util.UUID measuring;
    private static final Map<String, Long> STARTED;
    private static final Item[] SAMPLE;

    private ChiselTest() {
    }

    public static boolean measuring() {
        return measuring != null;
    }

    public static boolean toggle(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity server) || !player.hasPermissionLevel(2) || player.isSpectator()) return false;
        if (measuring != null && !measuring.equals(player.getUuid())) {
            say(player, "Замер уже ведёт другой оператор");
            return false;
        }
        measuring = measuring == null ? player.getUuid() : null;
        STARTED.clear();
        boolean enabled = measuring != null;
        say(player, enabled ? "зубило: замер включён — бей блоки чем угодно" : "зубило: замер выключен");
        if (ServerPlayNetworking.canSend(server, ChiselMode.TYPE)) ServerPlayNetworking.send(server, new ChiselMode(enabled));
        return enabled;
    }

    public static void forget(PlayerEntity player) {
        if (player.getUuid().equals(measuring)) reset();
    }

    public static void reset() {
        measuring = null;
        STARTED.clear();
    }

    private static void tell(PlayerEntity player, String line) {
        McFriend.LOGGER.info(line);
        player.sendMessage((Text)Text.literal((String)line));
    }

    private static void say(PlayerEntity player, String text) {
        player.sendMessage((Text)Text.literal((String)("[" + text + "]")), true);
    }

    private static String key(PlayerEntity player, BlockPos pos) {
        return player.getWorld().getRegistryKey().getValue() + "@" + pos.asLong();
    }

    public static void began(PlayerEntity player, World level, BlockPos pos) {
        if (!player.getUuid().equals(measuring) || level.isClient || !player.hasPermissionLevel(2)) {
            return;
        }
        STARTED.put(ChiselTest.key(player, pos), level.getTime());
        while (STARTED.size() > LIMIT) STARTED.remove(STARTED.keySet().iterator().next());
    }

    public static void broke(PlayerEntity player, World level, BlockPos pos, BlockState state) {
        if (!player.getUuid().equals(measuring) || level.isClient || !player.hasPermissionLevel(2)) {
            return;
        }
        Long began = STARTED.remove(ChiselTest.key(player, pos));
        ItemStack tool = player.getMainHandStack();
        double hardness = state.getHardness((BlockView)level, pos);
        double speed = tool.isEmpty() ? 1.0 : (double)tool.getMiningSpeedMultiplier(state);
        boolean needs = state.isToolRequired();
        boolean fits = !needs || !tool.isEmpty() && tool.isSuitableFor(state);
        double predicted = Breaking.ticks((BlockView)level, pos, state, (LivingEntity)player);
        long actual = began == null ? -1L : level.getTime() - began;
        ChiselTest.tell(player, String.format("=== %s · %s ===", state.getBlock().getName().getString(), tool.isEmpty() ? "рукой" : tool.getName().getString()));
        double bonus = player.getAttributeValue(EntityAttributes.PLAYER_MINING_EFFICIENCY);
        ChiselTest.tell(player, String.format("прочность %.2f | скорость предмета %.1f%s | требует инструмент: %s | годится: %s", hardness, speed, bonus > 0.0 ? String.format(" + %.0f за чары", bonus) : "", needs ? "да" : "нет", fits ? "да" : "НЕТ, делитель штрафной"));
        if (predicted >= 1000000.0) {
            ChiselTest.tell(player, "ПРЕДСКАЗАНО: сломать нельзя");
        } else if (actual < 0L) {
            ChiselTest.tell(player, String.format("ПРЕДСКАЗАНО %.2f тиков | начало удара не поймано", predicted));
        } else {
            double off = (double)actual - predicted;
            ChiselTest.tell(player, String.format("ПРЕДСКАЗАНО %.2f | вышло %d | расхождение %+.2f (%s)", predicted, actual, off, predicted < 0.01 ? "мгновенный" : String.format("%+.0f%%", off / predicted * 100.0)));
        }
        ChiselTest.table(player, level, pos, state);
    }

    private static void table(PlayerEntity player, World level, BlockPos pos, BlockState state) {
        ChiselTest.tell(player, "--- чем ломать этот блок ---");
        for (Item item : SAMPLE) {
            ItemStack stack = item == null ? ItemStack.EMPTY : new ItemStack((ItemConvertible)item);
            double t = Breaking.ticks((BlockView)level, pos, state, stack);
            ChiselTest.tell(player, String.format("%-20s %s", item == null ? "рукой" : stack.getName().getString(), t >= 1000000.0 ? "нельзя" : String.format("%7.2f тика = %.2f сек", t, t / 20.0)));
        }
    }

    static {
        STARTED = new java.util.LinkedHashMap<>();
        SAMPLE = new Item[]{null, Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_AXE};
    }
}

