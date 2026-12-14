package net.donila.friend.okno;

import java.util.Iterator;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.task.Task;
import net.donila.friend.task.Вернуть;
import net.donila.friend.task.Получил;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Items;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

public final class ОкноБориСервер {
    static final int ЧАСТО = 10;
    static final int МИР = 5;
    private static int lastWorldViewer = Integer.MIN_VALUE;

    private ОкноБориСервер() {
    }

    public static void register() {
        ОкноБори.ТИП.getClass();
        PayloadTypeRegistry.playC2S().register(ОкноБориОткрыть.TYPE, ОкноБориОткрыть.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориСостояние.TYPE, ОкноБориСостояние.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориФигура.TYPE, ОкноБориФигура.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориМир.TYPE, ОкноБориМир.CODEC);
        PayloadTypeRegistry.playS2C().register(WindowBlockVisuals.TYPE, WindowBlockVisuals.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориСущества.TYPE, ОкноБориСущества.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ОкноБориОткрыть.TYPE, (просьба, context) -> ОкноБориСервер.открыть(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(ОкноБориСервер::тик);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> { lastWorldViewer = Integer.MIN_VALUE; WindowBlockVisuals.clear(); });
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
            игрок.sendMessage(Text.translatable(net.donila.friend.entity.Появление.storedWithPlayer(игрок)
                    ? "mcfriend.ui.borya_stored_with_player" : "mcfriend.ui.borya_isn_t_nearby"), true);
            return;
        }
        игрок.openHandledScreen((NamedScreenHandlerFactory)new SimpleNamedScreenHandlerFactory((id, твой, кто) -> new ОкноБори(id, твой, боря), (Text)Text.literal((String)"Боря")));
        if (!(игрок.currentScreenHandler instanceof ОкноБори opened)
                || opened.чей() != боря || !opened.canUse(игрок)) return;
        ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)ОкноБориСостояние.из(боря));
        ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)ОкноБориФигура.из(боря));
        // The global tick scheduler handles the first world/nearby-entity snapshot.
    }

    static void послатьМир(ServerPlayerEntity игрок, ОкноБори окно) {
        if (!окно.canUse(игрок)) return;
        ОкноБориМир мир = МирВокругБори.что(окно.мир, окно.чей());
        if (мир != null) ServerPlayNetworking.send(игрок, мир);
        окно.nearby.refresh(окно.чей(), окно.мир.visibilityReady());
        if (ServerPlayNetworking.canSend(игрок, WindowBlockVisuals.TYPE)) {
            var next = WindowBlockVisuals.snapshot(окно.чей(), окно.syncId);
            if (!next.equals(окно.blockVisuals)) {
                ServerPlayNetworking.send(игрок, next);
                окно.blockVisuals = next;
            }
            WindowBlockVisuals.furnaceParticles(игрок, окно.чей());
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
        int tick = сервер.getTicks();
        ServerPlayerEntity first = null, after = null;
        for (ServerPlayerEntity player : сервер.getPlayerManager().getPlayerList()) {
            if (!(player.currentScreenHandler instanceof ОкноБори window)) continue;
            if (!window.canUse(player)) {
                player.closeHandledScreen();
                continue;
            }
            if (window.worldDue(tick)) {
                if (first == null || player.getId() < first.getId()) first = player;
                if (player.getId() > lastWorldViewer && (after == null || player.getId() < after.getId())) after = player;
            }
            ServerPlayNetworking.send(player, ОкноБориФигура.из(window.чей()));
            ServerPlayNetworking.send(player, window.nearby.snapshot(window.чей()));
            if (tick % ЧАСТО == 0) ServerPlayNetworking.send(player, ОкноБориСостояние.из(window.чей()));
        }
        ServerPlayerEntity selected = after != null ? after : first;
        if (selected != null && selected.currentScreenHandler instanceof ОкноБори window && window.canUse(selected)) {
            lastWorldViewer = selected.getId();
            послатьМир(selected, window);
            window.worldServed(tick);
        }
        if (tick % ЧАСТО != 0) return;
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
    }
}
