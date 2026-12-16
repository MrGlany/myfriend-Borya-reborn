package net.donila.friend.net;

import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestLidAnimator;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;

/** Visual-only bridge: no player simulation, menu, inventory or opener count changes. */
public record SophisticatedLidVisual(BlockPos pos) implements CustomPayload {
    public static final Id<SophisticatedLidVisual> TYPE = new Id<>(McFriend.id("sophisticated_lid"));
    public static final PacketCodec<RegistryByteBuf, SophisticatedLidVisual> CODEC =
            PacketCodec.ofStatic((buf, value) -> buf.writeBlockPos(value.pos),
                    buf -> new SophisticatedLidVisual(buf.readBlockPos()));
    public static final int TICKS = 20;
    private static final Map<BlockEntity,Long> OPEN = new WeakHashMap<>();
    private static boolean warned;

    @Override public Id<? extends CustomPayload> getId() { return TYPE; }

    public static boolean supported(BlockEntity be) {
        return be != null && Registries.BLOCK_ENTITY_TYPE.getId(be.getType()).toString()
                .equals("sophisticatedstorage:chest");
    }

    public static ChestLidAnimator animator(BlockEntity be) {
        if (!supported(be)) return null;
        try {
            Object value = be.getClass().getMethod("getChestLidController").invoke(be);
            return value instanceof ChestLidAnimator lid ? lid : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            warn(failure); return null;
        }
    }

    public static boolean nativeOpen(BlockEntity be) {
        try {
            return Boolean.TRUE.equals(be.getClass().getMethod("isOpen").invoke(be));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            warn(failure); return true;
        }
    }

    public static boolean active(BlockEntity be) {
        return be != null && be.getWorld() instanceof ServerWorld world
                && OPEN.getOrDefault(be,Long.MIN_VALUE) > world.getTime();
    }

    public static void pulse(ServerWorld world, BlockEntity be, boolean sound) {
        try {
            if (!supported(be) || be.isRemoved() || be.getWorld()!=world
                    || !WorldAccess.available(world,be.getPos())
                    || world.getBlockEntity(be.getPos())!=be || animator(be)==null) return;
            long now=world.getTime();
            OPEN.entrySet().removeIf(e -> e.getKey()==null || e.getKey().isRemoved()
                    || e.getKey().getWorld() instanceof ServerWorld w && e.getValue()<=w.getTime());
            long previous=OPEN.getOrDefault(be,Long.MIN_VALUE);
            if (previous>now+TICKS-5 || OPEN.size()>=2048 && !OPEN.containsKey(be)) return;
            OPEN.put(be,now+TICKS);
            WindowBlockVisualsBridge.track(be);
            if (sound && previous<=now) world.playSound(null,be.getPos(),SoundEvents.BLOCK_CHEST_OPEN,
                    SoundCategory.BLOCKS,0.5f,1.0f);
            for (var player:PlayerLookup.tracking(world,be.getPos()))
                if (ServerPlayNetworking.canSend(player,TYPE))
                    ServerPlayNetworking.send(player,new SophisticatedLidVisual(be.getPos()));
        } catch (RuntimeException | LinkageError failure) { warn(failure); }
    }

    private static void warn(Throwable failure) {
        if (!warned) { warned=true; McFriend.LOGGER.warn("Sophisticated chest visual unavailable",failure); }
    }

    private static final class WindowBlockVisualsBridge {
        private static void track(BlockEntity be) {
            net.donila.friend.okno.WindowBlockVisuals.nativeLid(be);
        }
    }
}
