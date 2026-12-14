/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.okno;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.okno.МирВокругБори;
import net.donila.friend.okno.ОкноБори;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class ЧастицыОкну {
    static final double У_БОРИ = 30.0;
    static final double ИГРА_ЧАСТИЦЫ = 32.0;
    static final double ИГРА_СОБЫТИЯ = 64.0;

    private ЧастицыОкну() {
    }

    public static <T extends ParticleEffect> void частицы(ServerWorld мир, T что, double x, double y, double z, int сколько, double dx, double dy, double dz, double скорость) {
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (!ЧастицыОкну.смотрит(игрок, мир, x, y, z, 32.0)) continue;
            игрок.networkHandler.sendPacket((Packet)new ParticleS2CPacket(что, true, x, y, z, (float)dx, (float)dy, (float)dz, (float)скорость, сколько));
        }
    }

    /** Entity status is sent only to tracking clients, unlike a world particle.
     * The preview may show an animal whose real entity was never spawned for its viewer. */
    public static void сердечки(ServerWorld мир, net.minecraft.entity.Entity animal) {
        double x = animal.getX(), y = animal.getBodyY(0.7), z = animal.getZ();
        var tracking = net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(animal);
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (!смотрит(игрок, мир, x, y, z, 0.0)) continue;
            // Do not rely on an entity-status packet for a preview-only entity;
            // an extra small burst also survives the real camera's particle culling.
            int count = tracking.contains(игрок) && игрок.squaredDistanceTo(x,y,z) <= ИГРА_ЧАСТИЦЫ*ИГРА_ЧАСТИЦЫ ? 3 : 7;
            игрок.networkHandler.sendPacket(new ParticleS2CPacket(net.minecraft.particle.ParticleTypes.HEART,
                    true, x, y, z, 0.35f, 0.25f, 0.35f, 0.02f, count));
        }
    }

    public static void событие(ServerWorld мир, int вид, BlockPos где, int данные) {
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (!ЧастицыОкну.смотрит(игрок, мир, (double)где.getX() + 0.5, (double)где.getY() + 0.5, (double)где.getZ() + 0.5, 64.0)) continue;
            игрок.networkHandler.sendPacket((Packet)new WorldEventS2CPacket(вид, где, данные, false));
        }
    }

    private static boolean смотрит(ServerPlayerEntity игрок, ServerWorld мир, double x, double y, double z, double играШлёт) {
        var handler = игрок.currentScreenHandler;
        if (!(handler instanceof ОкноБори window) || !window.canUse(игрок)) {
            return false;
        }
        BoryaEntity боря = ((ОкноБори)handler).чей();
        if (боря == null || боря.getWorld() != мир) {
            return false;
        }
        return боря.squaredDistanceTo(x, y, z) <= 900.0 && игрок.squaredDistanceTo(x, y, z) > играШлёт * играШлёт && МирВокругБори.видноБоре(боря, x, y, z);
    }
}

