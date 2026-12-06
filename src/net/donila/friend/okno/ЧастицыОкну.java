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

