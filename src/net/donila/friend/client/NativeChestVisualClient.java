package net.donila.friend.client;

import java.util.HashMap;
import java.util.Map;
import net.donila.friend.net.SophisticatedLidVisual;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

/** Keep the native lid open for a short visible visit, without touching the actual inventory. */
final class NativeChestVisualClient {
    private static final Map<BlockPos,Visit> OPEN = new HashMap<>();
    private static ClientWorld world;
    private record Visit(BlockEntity chest,int remaining) {}

    private NativeChestVisualClient() {}

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(SophisticatedLidVisual.TYPE,(payload,context) ->
                context.client().execute(() -> accept(context.client().world,payload.pos())));
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client.world));
    }

    private static void reset(ClientWorld current) {
        if (world!=current) { OPEN.clear(); world=current; }
    }

    private static void accept(ClientWorld current,BlockPos pos) {
        reset(current);
        if (current==null || OPEN.size()>=1024 && !OPEN.containsKey(pos)) return;
        var be=current.getBlockEntity(pos);
        var lid=SophisticatedLidVisual.animator(be);
        if (lid==null) return;
        lid.setOpen(true);
        OPEN.put(pos,new Visit(be,SophisticatedLidVisual.TICKS));
    }

    private static void tick(ClientWorld current) {
        reset(current);
        if (current==null) return;
        var it=OPEN.entrySet().iterator();
        while (it.hasNext()) {
            var entry=it.next();
            var visit=entry.getValue();
            if (visit.chest.isRemoved() || current.getBlockEntity(entry.getKey())!=visit.chest) {
                it.remove(); continue;
            }
            var lid=SophisticatedLidVisual.animator(visit.chest);
            if (lid==null) { it.remove(); continue; }
            if (visit.remaining<=1) {
                lid.setOpen(SophisticatedLidVisual.nativeOpen(visit.chest));
                it.remove();
            } else {
                lid.setOpen(true);
                entry.setValue(new Visit(visit.chest,visit.remaining-1));
            }
        }
    }
}
