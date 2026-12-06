/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.okno;

import java.util.Iterator;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.okno.МирВокругБори;
import net.donila.friend.okno.ОкноБори;
import net.donila.friend.okno.ОкноБориМир;
import net.donila.friend.okno.ОкноБориОткрыть;
import net.donila.friend.okno.ОкноБориСостояние;
import net.donila.friend.okno.ОкноБориСущества;
import net.donila.friend.okno.ОкноБориФигура;
import net.donila.friend.task.Task;
import net.donila.friend.task.Вернуть;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.Получил;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Items;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.World;

public final class ОкноБориСервер {
    static final int ЧАСТО = 10;
    static final int МИР = 5;

    private ОкноБориСервер() {
    }

    public static void register() {
        ОкноБори.ТИП.getClass();
        PayloadTypeRegistry.playC2S().register(ОкноБориОткрыть.TYPE, ОкноБориОткрыть.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориСостояние.TYPE, ОкноБориСостояние.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориФигура.TYPE, ОкноБориФигура.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориМир.TYPE, ОкноБориМир.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориСущества.TYPE, ОкноБориСущества.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ОкноБориОткрыть.TYPE, (просьба, context) -> ОкноБориСервер.открыть(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(ОкноБориСервер::тик);
    }

    public static BoryaEntity чей(ServerPlayerEntity игрок) {
        BoryaEntity nearby = игрок.getServerWorld().getEntitiesByType(ModEntities.BORYA,
                b -> net.donila.friend.net.BoryaAccess.owns(игрок, b)).stream()
                .min(Comparator.comparingDouble(игрок::squaredDistanceTo)).orElse(null);
        if (nearby != null) return nearby;
        for (ServerWorld world : игрок.getServer().getWorlds()) {
            if (world == игрок.getServerWorld()) continue;
            BoryaEntity owned = world.getEntitiesByType(ModEntities.BORYA,
                    b -> net.donila.friend.net.BoryaAccess.owns(игрок, b)).stream().findFirst().orElse(null);
            if (owned != null) return owned;
        }
        return null;
    }

    static void открыть(ServerPlayerEntity игрок) {
        if (!net.donila.friend.net.RequestGuard.allow(игрок, net.donila.friend.net.RequestGuard.Action.REMOTE_WINDOW)) return;
        BoryaEntity боря = ОкноБориСервер.чей(игрок);
        if (!net.donila.friend.net.BoryaAccess.owns(игрок, боря)) {
            игрок.sendMessage((Text)Text.literal((String)"Бори в этом мире нет"), true);
            return;
        }
        игрок.openHandledScreen((NamedScreenHandlerFactory)new SimpleNamedScreenHandlerFactory((id, твой, кто) -> new ОкноБори(id, твой, боря), (Text)Text.literal((String)"Боря")));
        if (!(игрок.currentScreenHandler instanceof ОкноБори opened)
                || opened.чей() != боря || !opened.canUse(игрок)) return;
        ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)ОкноБориСостояние.из(боря));
        ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)ОкноБориФигура.из(боря));
        ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)ОкноБориСущества.из(боря));
        ScreenHandler screenHandler = игрок.currentScreenHandler;
        if (screenHandler instanceof ОкноБори) {
            ОкноБори окно = (ОкноБори)screenHandler;
            ОкноБориСервер.послатьМир(игрок, окно);
        }
    }

    static void послатьМир(ServerPlayerEntity игрок, ОкноБори окно) {
        if (!окно.canUse(игрок)) return;
        ОкноБориМир мир;
        ОкноБориМир окноБориМир = мир = окно.чей() == null ? null : МирВокругБори.что(окно.мир, окно.чей());
        if (мир != null) {
            ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)мир);
        }
    }

    static Set<Integer> вРуках(BoryaEntity боря) {
        HashSet<Integer> заняты = new HashSet<Integer>();
        int правая = МешокБори.своя(боря.getMainHandStack());
        if (правая >= 0 && правая != 35) {
            заняты.add(правая);
        }
        Task дело = боря.tasks().current();
        if (боря.getOffHandStack().isOf(Items.SHIELD) && !(дело instanceof Получил) && !(дело instanceof Вернуть)) {
            заняты.add(34);
        }
        return заняты;
    }

    static void тик(MinecraftServer сервер) {
        Object окно;
        ScreenHandler screenHandler;
        for (ServerPlayerEntity игрок : сервер.getPlayerManager().getPlayerList()) {
            screenHandler = игрок.currentScreenHandler;
            if (!(screenHandler instanceof ОкноБори)) continue;
            окно = (ОкноБори)screenHandler;
            if (!((ОкноБори)окно).canUse(игрок)) { игрок.closeHandledScreen(); continue; }
            ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)ОкноБориФигура.из(((ОкноБори)(окно)).чей()));
            ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)ОкноБориСущества.из(((ОкноБори)(окно)).чей()));
        }
        if (сервер.getTicks() % 5 == 0) {
            for (ServerPlayerEntity игрок : сервер.getPlayerManager().getPlayerList()) {
                screenHandler = игрок.currentScreenHandler;
                if (!(screenHandler instanceof ОкноБори)) continue;
                окно = (ОкноБори)screenHandler;
                ОкноБориСервер.послатьМир(игрок, (ОкноБори)(окно));
            }
        }
        if (сервер.getTicks() % 10 != 0) {
            return;
        }
        for (ServerWorld мир : сервер.getWorlds()) {
            Iterator<? extends BoryaEntity> iterator = мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive()).iterator();
            while (iterator.hasNext()) {
                BoryaEntity боря = iterator.next();
                Inventory inventory = боря.bag();
                if (!(inventory instanceof МешокБори)) continue;
                МешокБори мешок = (МешокБори)inventory;
                мешок.прибрать(ОкноБориСервер.вРуках(боря));
            }
        }
        for (ServerPlayerEntity игрок : сервер.getPlayerManager().getPlayerList()) {
            screenHandler = игрок.currentScreenHandler;
            if (!(screenHandler instanceof ОкноБори)) continue;
            окно = (ОкноБори)screenHandler;
            if (!((ОкноБори)окно).canUse(игрок)) { игрок.closeHandledScreen(); continue; }
            ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)ОкноБориСостояние.из(((ОкноБори)(окно)).чей()));
        }
    }
}

