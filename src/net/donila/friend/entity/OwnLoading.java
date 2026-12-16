package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.NavigationCorridor;
import net.donila.friend.move.NavigationProfile;
import net.donila.friend.skills.WorldSkills;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;

/** Permanent per-Borya ticket, bounded rolling corridor and paced startup recovery. */
public final class OwnLoading extends PersistentState {
    private static final String ИМЯ = "mcfriend_own_loading";
    private static final int БУДИТЬ = 1200, CORRIDOR_RADIUS = 2, CORRIDOR_INTERVAL = 20;
    public static final PersistentState.Type<OwnLoading> FACTORY = new PersistentState.Type<>(OwnLoading::new, OwnLoading::load, null);
    public static final ChunkTicketType<UUID> БИЛЕТ = ChunkTicketType.create("mcfriend_borya", Comparator.<UUID>naturalOrder());
    public static final ChunkTicketType<UUID> БУДИЛЬНИК = ChunkTicketType.create("mcfriend_borya_wake", Comparator.<UUID>naturalOrder(), БУДИТЬ);
    private static final ChunkTicketType<UUID> CORRIDOR = ChunkTicketType.create("mcfriend_route", Comparator.<UUID>naturalOrder());
    private static MinecraftServer running;
    private static final Set<UUID> offlineOwners = new HashSet<>();
    private final Map<UUID, Long> где = new HashMap<>();
    private final Map<UUID, Set<ChunkPos>> corridors = new HashMap<>();
    private final Map<UUID, Long> corridorAt = new HashMap<>();
    private final Map<UUID, Long> waiting = new LinkedHashMap<>();
    private final Map<UUID, Wake> waking = new HashMap<>();
    // Only current-session timeouts qualify for manual recovery. Never infer absence
    // of an entity merely from a loaded terrain chunk.
    private final Set<UUID> timedOut = new HashSet<>();
    // Positive entity-storage read, not a terrain-chunk or elapsed-time test.
    private final Map<UUID,Long> verifiedAbsent = new HashMap<>();
    // An entity unloaded into a player's save (e.g. Carry On) is not in the
    // chunk's entity storage. Keep this reservation across disconnect/restart.
    private final Set<UUID> storedWithPlayer = new HashSet<>();
    private final Map<UUID, NbtCompound> dormant = new HashMap<>();
    private record Wake(ChunkPos pos, int radius, int deadline) {}

    public static OwnLoading of(ServerWorld level) {
        return level.getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            running = server;
            offlineOwners.clear();
            if (server.isDedicated()) offlineOwners.addAll(Появление.knownOwners(server));
            for (ServerWorld world : server.getWorlds()) {
                OwnLoading data = of(world);
                for (NbtCompound tag : data.dormant.values()) offlineOwners.add(tag.getUuid("Хозяин"));
            }
            for (ServerWorld world : server.getWorlds()) {
                OwnLoading data = of(world);
                data.waiting.putAll(data.где);
                data.waiting.keySet().removeAll(data.storedWithPlayer);
                data.waiting.keySet().removeIf(id -> data.offline(server,id));
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof BoryaEntity borya && borya.isAlive()) держать(borya);
        });
        ServerTickEvents.END_WORLD_TICK.register(OwnLoading::wakeTick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (server.isDedicated() && running == server) suspendOwned(server, handler.getPlayer().getUuid());
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> resumeOwned(server,handler.getPlayer().getUuid()));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            running = null;
            offlineOwners.clear();
            for (ServerWorld world : server.getWorlds()) {
                OwnLoading data = of(world);
                for (UUID id : new ArrayList<>(data.corridors.keySet())) data.clearCorridor(world, id);
                for (UUID id : new ArrayList<>(data.waking.keySet())) data.finishWake(world, id);
                data.waiting.clear();
                data.timedOut.clear();
                data.verifiedAbsent.clear();
            }
        });
    }

    public static boolean ownerOffline(MinecraftServer server, UUID owner) {
        return server == running && owner != null && offlineOwners.contains(owner);
    }

    private boolean offline(MinecraftServer server, UUID id) {
        NbtCompound tag = dormant.get(id);
        UUID owner = tag == null ? Появление.ownerForCompanion(server,id) : tag.getUuid("Хозяин");
        return ownerOffline(server,owner);
    }

    /** Actual disconnect, not a dimension change or a death/respawn. */
    public static void suspendOwned(MinecraftServer server, UUID owner) {
        if (running != server || owner == null) return;
        offlineOwners.add(owner);
        for (ServerWorld world : server.getWorlds()) {
            OwnLoading data = of(world);
            for (UUID id : new ArrayList<>(data.waking.keySet()))
                if (data.offline(server,id)) data.finishWake(world,id);
            data.waiting.keySet().removeIf(id -> data.offline(server,id));
            for (BoryaEntity who : new ArrayList<>(world.getEntitiesByType(ModEntities.BORYA,
                    b -> b.isAlive() && owner.equals(b.хозяин())))) suspendIfOffline(who);
        }
    }

    public static void resumeOwned(MinecraftServer server, UUID owner) {
        if (running != server || owner == null) return;
        offlineOwners.remove(owner);
        for (ServerWorld world : server.getWorlds()) {
            OwnLoading data = of(world);
            for (UUID id : new ArrayList<>(data.где.keySet())) {
                NbtCompound tag = data.dormant.get(id);
                UUID recorded = tag == null ? Появление.ownerForCompanion(server,id) : tag.getUuid("Хозяин");
                if (owner.equals(recorded)) requestWake(server,id);
            }
        }
    }

    /** Store full entity NBT before removing the live entity, even in shared loaded chunks.
     * The owner association and saved chunk remain reserved. */
    static boolean suspendIfOffline(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld world) || !who.isAlive()
                || !ownerOffline(world.getServer(),who.хозяин())) return false;
        OwnLoading data = of(world);
        UUID id = who.getUuid();
        NbtCompound previous = data.dormant.get(id);
        if (previous != null && !previous.getUuid("OfflineSnapshotV1").equals(who.offlineSnapshotId)) {
            // A stale native entity after a crash cannot overwrite the durable snapshot.
            who.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            return true;
        }
        try {
            WorldSkills.под(who.хозяин());
            try {
                who.tasks().прервать(who,"владелец отключился");
                if (who.isSleeping()) who.wakeUp();
                who.stop();
                who.stopRiding();
                who.removeAllPassengers();
                who.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                NbtCompound saved = who.writeNbt(new NbtCompound());
                saved.putUuid("OfflineSnapshotV1",UUID.randomUUID());
                data.dormant.put(id,saved);
                data.где.put(id,who.getChunkPos().toLong());
                data.markDirty();
                // Commit the snapshot before letting native chunk storage forget this entity.
                world.getPersistentStateManager().save();
                who.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            } finally { WorldSkills.назад(); }
        } catch (RuntimeException failure) {
            McFriend.LOGGER.error("Could not suspend offline Borya {}",id,failure);
            data.releaseTickets(world,who);
        }
        return true;
    }

    private void releaseTickets(ServerWorld world, BoryaEntity who) {
        UUID id = who.getUuid();
        clearCorridor(world,id);
        finishWake(world,id);
        if (who.билетГде != null) {
            world.getChunkManager().removeTicket(БИЛЕТ,who.билетГде,who.билетРадиус,id);
            who.билетГде = null;
        }
    }

    private boolean restoreDormant(ServerWorld world, UUID id, Wake wake) {
        NbtCompound saved = dormant.get(id);
        if (saved == null || offline(world.getServer(),id)) return false;
        if (!entityManager(world).isLoaded(wake.pos.toLong())) return false;
        for (ServerWorld other : world.getServer().getWorlds())
            if (other != world && entityManager(other).has(id)) return false;
        Entity present = world.getEntity(id);
        if (present != null && (!(present instanceof BoryaEntity borya)
                || !saved.getUuid("Хозяин").equals(borya.хозяин()))) return false;
        try {
            if (present instanceof BoryaEntity stale
                    && !saved.getUuid("OfflineSnapshotV1").equals(stale.offlineSnapshotId)) {
                stale.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                present = null;
            }
            if (present == null) {
                if (entityManager(world).has(id)) return false;
                BoryaEntity restored = ModEntities.BORYA.create(world);
                if (restored == null) return false;
                restored.readNbt(saved.copy());
                if (!id.equals(restored.getUuid()) || !saved.getUuid("Хозяин").equals(restored.хозяин())
                        || !restored.getChunkPos().equals(wake.pos) || !restored.isAlive()
                        || !world.spawnEntity(restored)) return false;
            }
            // Native entity data must be durable before the offline reservation is erased.
            entityManager(world).flush();
            dormant.remove(id);
            markDirty();
            world.getPersistentStateManager().save();
            finishWake(world,id);
            return true;
        } catch (RuntimeException failure) {
            McFriend.LOGGER.error("Could not restore offline Borya {}",id,failure);
            return false;
        }
    }

    private static void wakeTick(ServerWorld world) {
        if (running != world.getServer()) return;
        OwnLoading data = of(world);
        int now = running.getTicks();
        // Keep startup bounded even when many companions were saved in different chunks.
        int count = 0;
        var it = data.waiting.entrySet().iterator();
        while (it.hasNext() && count < 2 && data.waking.size() < 8) {
            var entry = it.next();
            UUID id = entry.getKey();
            ChunkPos pos = new ChunkPos(entry.getValue());
            it.remove();
            count++;
            if (data.storedWithPlayer.contains(id) || data.offline(running,id)) continue;
            if (!data.dormant.containsKey(id) && world.getEntity(id) instanceof BoryaEntity borya && borya.isAlive()) {
                // Already loaded; the normal entity tick owns its ticket.
                continue;
            }
            int radius = Settings.get().ownLoading();
            world.getChunkManager().addTicket(БУДИЛЬНИК, pos, radius, id);
            data.waking.put(id, new Wake(pos, radius, now + БУДИТЬ));
        }
        for (var entry : new ArrayList<>(data.waking.entrySet())) {
            UUID id = entry.getKey();
            Wake wake = entry.getValue();
            if (storedWithPlayer(world.getServer(),id) || data.offline(running,id)) {
                data.finishWake(world,id);
                continue;
            }
            if (data.dormant.containsKey(id)) {
                if (data.restoreDormant(world,id,wake)) continue;
                if (now - wake.deadline >= 0) data.finishWake(world,id);
                continue;
            }
            var manager = entityManager(world);
            if (manager.isLoaded(wake.pos.toLong()) && !manager.has(id)
                    && java.util.Objects.equals(data.где.get(id), wake.pos.toLong())) {
                // All entity records in this exact chunk have been read. Keep
                // the saved location until an owner explicitly confirms replacement.
                data.verifiedAbsent.put(id, wake.pos.toLong());
                data.finishWake(world,id);
                Появление.offerRecoveryEgg(running,id);
                continue;
            }
            if (now - wake.deadline < 0) continue;
            data.finishWake(world, id);
            data.timedOut.add(id);
            // Terrain being loaded does not prove that the entity storage has finished loading.
            // Only explicit removal may erase this location; a reconnect can request another wake.
            McFriend.LOGGER.warn("Borya {} wake timed out in {}; saved location retained", id, world.getRegistryKey().getValue());
        }
    }

    /** A recorded companion may still be waiting for entity storage, even if terrain is loaded. */
    public static boolean requestWake(MinecraftServer server, UUID id) {
        if (storedWithPlayer(server,id)) return true;
        boolean recorded = false;
        for (ServerWorld world : server.getWorlds()) {
            OwnLoading data = of(world);
            Long pos = data.где.get(id);
            if (pos == null) continue;
            recorded = true;
            if (java.util.Objects.equals(data.verifiedAbsent.get(id),pos)) continue;
            if (data.offline(server,id)) continue;
            if ((world.getEntity(id) == null || data.dormant.containsKey(id)) && !data.waking.containsKey(id)
                    && data.waiting.putIfAbsent(id, pos) == null) {
                data.timedOut.remove(id);
            }
        }
        return recorded;
    }

    /** Exact UUID reservation; a loaded entity clears it in держать.
     * Also recognize an online Carry On payload written before this version.
     */
    static boolean storedWithPlayer(MinecraftServer server, UUID id) {
        for (ServerWorld world : server.getWorlds())
            if (of(world).storedWithPlayer.contains(id)) return true;
        if (!CarryOnPresence.contains(server,id)) return false;
        // Preserve the verified carry reservation even if the carrier logs out.
        for (ServerWorld world : server.getWorlds()) {
            OwnLoading data=of(world);
            if (!data.где.containsKey(id)) continue;
            if (data.storedWithPlayer.add(id)) data.markDirty();
            data.finishWake(world,id);
            data.verifiedAbsent.remove(id);
            data.timedOut.remove(id);
        }
        return true;
    }

    private static net.minecraft.server.world.ServerEntityManager<Entity> entityManager(ServerWorld world) {
        return ((net.donila.friend.mixin.ServerEntityManagerAccess)world).mcfriend$entityManager();
    }

    /** At least one saved location, all recorded locations positively read,
     * and no UUID present even in non-tracked entity sections of any dimension.
     * This is not a scan of all region files: replacement requires explicit consent. */
    static boolean verifiedMissing(MinecraftServer server,UUID id) {
        if (storedWithPlayer(server,id)) return false;
        boolean recorded=false;
        for(ServerWorld world:server.getWorlds()){
            var manager=entityManager(world);
            if(manager.has(id)||world.getEntity(id)!=null)return false;
            OwnLoading data=of(world);
            if(data.dormant.containsKey(id))return false;
            Long pos=data.где.get(id);
            if(pos==null)continue;
            recorded=true;
            if(!java.util.Objects.equals(data.verifiedAbsent.get(id),pos)&&!manager.isLoaded(pos))return false;
        }
        return recorded;
    }

    static boolean clearVerifiedMissing(MinecraftServer server,UUID id){
        if(!verifiedMissing(server,id))return false;
        for(ServerWorld world:server.getWorlds()){
            OwnLoading data=of(world);
            data.finishWake(world,id);
            data.timedOut.remove(id);
            data.verifiedAbsent.remove(id);
            data.clearCorridor(world,id);
            if(data.где.remove(id)!=null)data.markDirty();
        }
        return true;
    }

    /** Read-only diagnostics; deliberately does not load or generate a chunk. */
    public static java.util.List<String> recoveryStatus(MinecraftServer server, UUID id) {
        java.util.List<String> result = new ArrayList<>();
        for (ServerWorld world : server.getWorlds()) {
            OwnLoading data = of(world);
            Long saved = data.где.get(id);
            Entity entity = world.getEntity(id);
            if (saved == null && entity == null) continue;
            String state = entity != null ? "loaded"
                    : data.dormant.containsKey(id) ? "owner offline; saved entity"
                    : data.storedWithPlayer.contains(id) ? "stored with player; not missing"
                    : data.waking.containsKey(id) ? "waking"
                    : data.waiting.containsKey(id) ? "queued"
                    : data.verifiedAbsent.containsKey(id) ? "recorded entity chunk read; replacement requires confirmation"
                    : data.timedOut.contains(id) ? "timed out (not proof of absence)" : "recorded";
            result.add(world.getRegistryKey().getValue() + ": " + state
                    + (saved == null ? "" : ", chunk " + new ChunkPos(saved)));
        }
        return java.util.List.copyOf(result);
    }

    /** Operator-confirmed repair only, after storage has been checked offline.
     * Refuse if ANY dimension still has a loaded entity or an unfinished recovery.
     * A timeout alone cannot prove that the entity is absent from region storage.
     */
    static boolean mayForgetMissing(MinecraftServer server, UUID id) {
        if (storedWithPlayer(server,id)) return false;
        for (ServerWorld world : server.getWorlds()) {
            OwnLoading data = of(world);
            if (data.dormant.containsKey(id) || entityManager(world).has(id) || world.getEntity(id) != null || data.waiting.containsKey(id) || data.waking.containsKey(id)
                    || data.где.containsKey(id) && !data.timedOut.contains(id) && !data.verifiedAbsent.containsKey(id)) return false;
        }
        return true;
    }

    static boolean forgetMissing(MinecraftServer server, UUID id) {
        if (!mayForgetMissing(server, id)) return false;
        boolean changed = false;
        for (ServerWorld world : server.getWorlds()) {
            OwnLoading data = of(world);
            data.timedOut.remove(id);
            data.verifiedAbsent.remove(id);
            data.clearCorridor(world, id);
            if (data.где.remove(id) != null) {
                data.markDirty();
                changed = true;
            }
        }
        return changed;
    }

    private void finishWake(ServerWorld world, UUID id) {
        Wake wake = waking.remove(id);
        if (wake != null) world.getChunkManager().removeTicket(БУДИЛЬНИК, wake.pos, wake.radius, id);
        waiting.remove(id);
    }

    static void держать(BoryaEntity borya) {
        if (!(borya.getWorld() instanceof ServerWorld world) || !borya.isAlive() || borya.isRemoved()) return;
        ChunkPos here = borya.getChunkPos();
        int radius = Settings.get().ownLoading();
        UUID id = borya.getUuid();
        OwnLoading data = of(world);
        if (ownerOffline(world.getServer(),borya.хозяин())) {
            data.releaseTickets(world,borya);
            if (!data.dormant.containsKey(id) && !java.util.Objects.equals(data.где.put(id,here.toLong()),here.toLong()))
                data.markDirty();
            return;
        }
        if (borya.билетГде == null) {
            // Carry On restores the same UUID, possibly in another dimension.
            // Retire only old player-storage reservations, never an unrelated
            // unloaded companion's records.
            for (ServerWorld previous : world.getServer().getWorlds()) {
                OwnLoading old=of(previous);
                if (!old.storedWithPlayer.remove(id)) continue;
                old.finishWake(previous,id);
                old.verifiedAbsent.remove(id);
                old.timedOut.remove(id);
                if (previous!=world) old.где.remove(id);
                old.markDirty();
            }
        }
        if (!here.equals(borya.билетГде) || radius != borya.билетРадиус) {
            world.getChunkManager().addTicket(БИЛЕТ, here, radius, id);
            if (borya.билетГде != null)
                world.getChunkManager().removeTicket(БИЛЕТ, borya.билетГде, borya.билетРадиус, id);
            borya.билетГде = here;
            borya.билетРадиус = radius;
            Long old = data.где.put(id, here.toLong());
            if (old == null || old != here.toLong()) data.markDirty();
        }
        data.finishWake(world, id);
        data.timedOut.remove(id);
        data.verifiedAbsent.remove(id);
        if (running == world.getServer()) data.updateCorridor(world, borya, here, radius);
    }

    private void updateCorridor(ServerWorld world, BoryaEntity borya, ChunkPos here, int radius) {
        UUID id = borya.getUuid();
        BlockPos target = borya.цельХода();
        if (target == null || borya.fleeing() || borya.выбирается() || borya.isSleeping() || borya.вОбмороке()) {
            clearCorridor(world, id);
            return;
        }
        long now = world.getTime();
        if (now < corridorAt.getOrDefault(id, Long.MIN_VALUE)) return;
        corridorAt.put(id, now + CORRIDOR_INTERVAL);
        // Follow the computed segment rather than preloading a straight line through a known detour.
        var route = borya.plan();
        if (borya.planStep() < route.size()) {
            BlockPos endpoint = route.target(route.size() - 1);
            if (!new ChunkPos(endpoint).equals(here)) target = endpoint;
        }
        ChunkPos goal = new ChunkPos(target);
        NavigationProfile profile = NavigationProfile.parse(Settings.get().navigationProfile);
        int maximum = profile == NavigationProfile.ECONOMIC ? 1 : profile == NavigationProfile.MAXIMUM ? 3 : 2;
        Set<ChunkPos> old = corridors.computeIfAbsent(id, ignored -> new HashSet<>());
        Set<ChunkPos> wanted = new java.util.LinkedHashSet<>();
        for (var cell : NavigationCorridor.plan(here.x, here.z, goal.x, goal.z, radius, maximum)) {
            ChunkPos pos = new ChunkPos(cell.x(), cell.z());
            if (world.getWorldBorder().contains(new BlockPos(pos.x * 16 + 8, borya.getBlockY(), pos.z * 16 + 8))) wanted.add(pos);
        }
        // One new center per interval, so a moving goal cannot start a generation storm.
        for (ChunkPos pos : new ArrayList<>(old)) {
            if (wanted.contains(pos)) continue;
            world.getChunkManager().removeTicket(CORRIDOR, pos, CORRIDOR_RADIUS, id);
            old.remove(pos);
        }
        for (ChunkPos pos : wanted) {
            if (!old.add(pos)) continue;
            world.getChunkManager().addTicket(CORRIDOR, pos, CORRIDOR_RADIUS, id);
            break;
        }
        if (old.isEmpty()) corridors.remove(id);
    }

    private void clearCorridor(ServerWorld world, UUID id) {
        Set<ChunkPos> old = corridors.remove(id);
        if (old != null) for (ChunkPos pos : old) world.getChunkManager().removeTicket(CORRIDOR, pos, CORRIDOR_RADIUS, id);
        corridorAt.remove(id);
    }

    static void отпустить(BoryaEntity borya, Entity.RemovalReason reason) {
        if (!(borya.getWorld() instanceof ServerWorld world)) return;
        UUID id = borya.getUuid();
        OwnLoading data = of(world);
        data.clearCorridor(world, id);
        data.finishWake(world, id);
        data.timedOut.remove(id);
        data.verifiedAbsent.remove(id);
        if (borya.билетГде != null) {
            world.getChunkManager().removeTicket(БИЛЕТ, borya.билетГде, borya.билетРадиус, id);
            borya.билетГде = null;
        }
        if (reason == Entity.RemovalReason.UNLOADED_WITH_PLAYER) {
            // The UUID is serialized in the carrier's player data, not a
            // normal chunk unload. No wake ticket or recovery egg is warranted.
            data.где.put(id,borya.getChunkPos().toLong());
            data.storedWithPlayer.add(id);
            data.markDirty();
            return;
        }
        if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
            if (running == world.getServer() && data.где.containsKey(id)
                    && !data.dormant.containsKey(id) && !ownerOffline(running,borya.хозяин()))
                data.waiting.put(id, data.где.get(id));
            return;
        }
        if (data.dormant.remove(id) != null) data.markDirty();
        if (data.где.remove(id) != null) data.markDirty();
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound all = new NbtCompound();
        где.forEach((id, pos) -> all.putLong(id.toString(), pos));
        nbt.put("borya", all);
        NbtCompound carried = new NbtCompound();
        storedWithPlayer.forEach(id -> carried.putBoolean(id.toString(),true));
        nbt.put("StoredWithPlayerV1",carried);
        NbtCompound sleeping = new NbtCompound();
        dormant.forEach((id,tag) -> sleeping.put(id.toString(),tag.copy()));
        nbt.put("OfflineCompanionsV1",sleeping);
        return nbt;
    }

    public static OwnLoading load(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        OwnLoading data = new OwnLoading();
        NbtCompound all = tag.getCompound("borya");
        for (String key : all.getKeys()) {
            try {
                if (all.contains(key, net.minecraft.nbt.NbtElement.LONG_TYPE)) {
                    data.где.put(UUID.fromString(key), all.getLong(key));
                }
            }
            catch (IllegalArgumentException ignored) {}
        }
        NbtCompound carried=tag.getCompound("StoredWithPlayerV1");
        for (UUID id:data.где.keySet())
            if (carried.getBoolean(id.toString())) data.storedWithPlayer.add(id);
        NbtCompound sleeping = tag.getCompound("OfflineCompanionsV1");
        for (UUID id : data.где.keySet()) {
            NbtCompound saved = sleeping.getCompound(id.toString());
            if (saved.containsUuid("UUID") && id.equals(saved.getUuid("UUID"))
                    && saved.containsUuid("Хозяин") && saved.containsUuid("OfflineSnapshotV1"))
                data.dormant.put(id,saved.copy());
        }
        return data;
    }
}
