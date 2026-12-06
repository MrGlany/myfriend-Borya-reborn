package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Transient teleport history owned by one Borya instance; deliberately not persisted. */
public final class TeleportMemory {
    record Sample(long tick, UUID player, Vec3d position) {}

    private World world;
    private UUID owner;
    final ArrayDeque<Sample> samples = new ArrayDeque<>();
    String refusal;
    Long refusalTick;
    Long runningTeleportTick;

    TeleportMemory forContext(World currentWorld, UUID currentOwner) {
        if (world != currentWorld || !Objects.equals(owner, currentOwner)) {
            samples.clear();
            refusal = null;
            refusalTick = null;
            runningTeleportTick = null;
            world = currentWorld;
            owner = currentOwner;
        }
        return this;
    }
}
