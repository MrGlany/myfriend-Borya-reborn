package net.donila.friend.client;

import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.mind.Settings;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class WalkerWatch {
    private static final double STALL = 0.45, LEAP = 1.8, MOVING = 0.02;
    private static final int MEMORY = 10;
    private static final double[] recent = new double[MEMORY];
    private static ClientWorld world;
    private static UUID walkerId;
    private static Vec3d previous;
    private static int filled, at, stalls, leaps;
    private static long windowBegan;

    private WalkerWatch() {}

    public static void reset() {
        world = null;
        walkerId = null;
        previous = null;
        filled = at = stalls = leaps = 0;
        windowBegan = 0;
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || !(Settings.get().panelOpen || Tracer.isOn()
                || FabricLoader.getInstance().isDevelopmentEnvironment())) {
            if (world != null) reset();
            return;
        }
        if (world != client.world) {
            reset();
            world = client.world;
        }
        WalkerEntity walker = null;
        for (Entity entity : world.getEntities()) {
            if (entity instanceof WalkerEntity found) {
                if (found.getUuid().equals(walkerId)) { walker = found; break; }
                if (walker == null) walker = found;
            }
        }
        if (walker == null) {
            reset();
            return;
        }
        if (!walker.getUuid().equals(walkerId)) {
            reset();
            world = client.world;
            walkerId = walker.getUuid();
        }
        Vec3d now = walker.getPos();
        long time = System.nanoTime();
        if (previous == null) {
            previous = now;
            windowBegan = time;
            return;
        }
        double step = Math.hypot(now.x - previous.x, now.z - previous.z);
        previous = now;
        double sum = 0;
        for (int i = 0; i < filled; i++) sum += recent[i];
        double average = filled == 0 ? 0 : sum / filled;
        if (average > MOVING && step > 0) {
            if (step < average * STALL) stalls++;
            else if (step > average * LEAP) leaps++;
        }
        recent[at] = step;
        at = (at + 1) % MEMORY;
        filled = Math.min(filled + 1, MEMORY);
        if (time - windowBegan >= 60_000_000_000L) {
            if (stalls + leaps > 0) McFriend.LOGGER.info("Клиентская диагностика за минуту: заминок {}, рывков {}", stalls, leaps);
            windowBegan = time;
            stalls = leaps = 0;
        }
    }
}
