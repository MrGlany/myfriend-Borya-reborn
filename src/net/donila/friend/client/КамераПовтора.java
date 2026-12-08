/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

@Environment(value=EnvType.CLIENT)
public final class КамераПовтора {
    private static boolean вкл;
    private static double даль;

    private КамераПовтора() {
    }

    public static void init() {
        ClientCommandRegistrationCallback.EVENT.register((команды, среда) -> команды.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal((String)"камера").executes(с -> {
            вкл = !вкл;
            ((FabricClientCommandSource)с.getSource()).sendFeedback((Text)Text.literal((String)(вкл ? "Камера за Ходоком: вкл, " + (int)даль + " бл. Режим наблюдателя: /gamemode spectator" : "Камера за Ходоком: выкл")));
            return 1;
        })).then(ClientCommandManager.argument((String)"даль", (ArgumentType)DoubleArgumentType.doubleArg((double)2.0, (double)40.0)).executes(с -> {
            даль = DoubleArgumentType.getDouble((CommandContext)с, (String)"даль");
            вкл = true;
            ((FabricClientCommandSource)с.getSource()).sendFeedback((Text)Text.literal((String)("Камера за Ходоком: вкл, " + (int)даль + " бл")));
            return 1;
        }))));
        ClientTickEvents.END_CLIENT_TICK.register(КамераПовтора::тик);
    }

    public static void reset() { вкл = false; }

    private static void тик(MinecraftClient mc) {
        if (!вкл || mc.player == null || mc.world == null || !mc.player.isSpectator()) {
            return;
        }
        Entity актёр = null;
        double ближе = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            double д;
            if (!(e instanceof WalkerEntity) || e instanceof BoryaEntity || !((д = e.squaredDistanceTo((Entity)mc.player)) < ближе)) continue;
            ближе = д;
            актёр = e;
        }
        if (актёр == null) {
            return;
        }
        Vec3d середина = актёр.getPos().add(0.0, (double)актёр.getHeight() * 0.8, 0.0);
        Vec3d глаза = середина.subtract(mc.player.getRotationVector().multiply(даль));
        mc.player.setPosition(глаза.x, глаза.y - (double)mc.player.getStandingEyeHeight(), глаза.z);
        mc.player.setVelocity(Vec3d.ZERO);
    }

    static {
        даль = 6.0;
    }
}

