package net.donila.friend.okno;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.donila.friend.net.SophisticatedLidVisual;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;

/** Visual state only: never serialize inventories or arbitrary block entity NBT. */
public record WindowBlockVisuals(int entity, int syncId, List<Long> openChests) implements CustomPayload {
    public static final Id<WindowBlockVisuals> TYPE = new Id<>(McFriend.id("window_block_visuals"));
    public static final PacketCodec<RegistryByteBuf, WindowBlockVisuals> CODEC =
            PacketCodec.ofStatic(WindowBlockVisuals::write, WindowBlockVisuals::read);
    private static final int MAX_OPEN = 128;
    private static final int MAX_TRACKED = 2048;
    private static final Map<BlockEntity, Boolean> OPEN = new WeakHashMap<>();

    public static void lid(ChestBlockEntity chest, boolean open) {
        if (!(chest.getWorld() instanceof ServerWorld)) return;
        if (!open) { OPEN.remove(chest); return; }
        if (OPEN.size() >= MAX_TRACKED && !OPEN.containsKey(chest)) return;
        OPEN.put(chest, Boolean.TRUE);
    }

    public static void nativeLid(BlockEntity chest) {
        if (SophisticatedLidVisual.supported(chest)
                && (OPEN.size()<MAX_TRACKED || OPEN.containsKey(chest))) OPEN.put(chest,Boolean.TRUE);
    }

    static void clear() { OPEN.clear(); }

    public static WindowBlockVisuals snapshot(BoryaEntity who, int syncId) {
        List<Long> positions = new ArrayList<>();
        if (who.getWorld() instanceof ServerWorld world) {
            OPEN.keySet().removeIf(chest -> chest == null || chest.isRemoved() || chest.getWorld() == null
                    || SophisticatedLidVisual.supported(chest) && !SophisticatedLidVisual.active(chest));
            for (BlockEntity chest : OPEN.keySet()) {
                if (chest == null || chest.getWorld() != world) continue;
                BlockPos pos = chest.getPos();
                if (pos.getSquaredDistance(who.getBlockPos()) > 900
                        || !МирВокругБори.visibleBlock(who,pos)
                        || world.getBlockEntity(pos) != chest) continue;
                positions.add(pos.asLong());
                if (positions.size() >= MAX_OPEN) break;
            }
        }
        positions.sort(Long::compare);
        return new WindowBlockVisuals(who.getId(), syncId, List.copyOf(positions));
    }

    /** Ambient furnace effects are normally generated only by the local client's random display ticks. */
    static void furnaceParticles(ServerPlayerEntity viewer, BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld world) || viewer.getWorld() != world
                || world.getTime() % 10 != 0) return;
        int checked = 0, emitted = 0;
        for (int dx=-1; dx<=1; dx++) for (int dz=-1; dz<=1; dz++) {
            var chunk = world.getChunkManager().getWorldChunk((who.getBlockX() >> 4)+dx,(who.getBlockZ() >> 4)+dz);
            if (chunk == null) continue;
            for (var entry : chunk.getBlockEntities().entrySet()) {
                if (++checked > 512 || emitted >= 8) return;
                BlockPos pos = entry.getKey();
                if (pos.getSquaredDistance(who.getBlockPos()) > 144
                        || viewer.squaredDistanceTo(pos.toCenterPos()) <= 1024) continue;
                var state = world.getBlockState(pos);
                if (!(state.getBlock() instanceof AbstractFurnaceBlock) || !state.get(Properties.LIT)
                        || !МирВокругБори.visibleBlock(who,pos)) continue;
                var front = state.get(Properties.HORIZONTAL_FACING);
                double x = pos.getX()+0.5+front.getOffsetX()*0.52;
                double z = pos.getZ()+0.5+front.getOffsetZ()*0.52;
                double y = pos.getY()+0.25;
                viewer.networkHandler.sendPacket(new ParticleS2CPacket(ParticleTypes.SMOKE,true,x,y,z,0.02f,0.02f,0.02f,0.0f,1));
                viewer.networkHandler.sendPacket(new ParticleS2CPacket(ParticleTypes.FLAME,true,x,y,z,0.02f,0.02f,0.02f,0.0f,1));
                emitted++;
            }
        }
    }

    private static void write(RegistryByteBuf buf, WindowBlockVisuals value) {
        buf.writeVarInt(value.entity);
        buf.writeVarInt(value.syncId);
        buf.writeVarInt(value.openChests.size());
        for (long pos : value.openChests) buf.writeLong(pos);
    }

    private static WindowBlockVisuals read(RegistryByteBuf buf) {
        int entity = buf.readVarInt(), syncId = buf.readVarInt();
        int count = WindowPacketValidation.count(buf.readVarInt(),MAX_OPEN,"open chests");
        if (buf.readableBytes() < count*8) throw new IllegalArgumentException("Truncated chest state");
        List<Long> positions = new ArrayList<>(count);
        var seen = new HashSet<Long>();
        for(int i=0;i<count;i++) {
            long pos = buf.readLong();
            if (!seen.add(pos)) throw new IllegalArgumentException("Duplicate chest position");
            positions.add(pos);
        }
        return new WindowBlockVisuals(entity,syncId,List.copyOf(positions));
    }

    @Override public Id<? extends CustomPayload> getId() { return TYPE; }
}
