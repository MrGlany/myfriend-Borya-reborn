/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.nbt.NbtElement;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

public final class Уход
extends PersistentState {
    public static final boolean ВКЛЮЧЁН = true;
    static final int ЧАСТИЦ = 320;
    private static final String ИМЯ = "mcfriend_borya_left";
    private static final PersistentState.Type<Уход> FACTORY = new PersistentState.Type<>(Уход::new, Уход::load, null);
    private boolean ушёл; // Historical world-wide flag, never set by new departures.
    private final Set<UUID> departedOwners = new HashSet<>();
    private final Set<UUID> departedCompanions = new HashSet<>();
    private final java.util.Map<UUID, NbtCompound> returnProfiles = new java.util.HashMap<>();
    private final java.util.Map<UUID, Scent> scents = new java.util.HashMap<>();
    private record Scent(UUID item, long since) {}
    private static final int MINT_COUNT = 10;
    private static final int SCENT_TICKS = 400;

    Уход() {
    }

    static Уход load(NbtCompound тег, RegistryWrapper.WrapperLookup реестры) {
        Уход у = new Уход();
        у.ушёл = тег.getBoolean("ушёл");
        readIds(тег, "departedOwners", у.departedOwners);
        readIds(тег, "departedCompanions", у.departedCompanions);
        NbtCompound profiles = тег.getCompound("ReturnProfilesV1");
        for (UUID owner : у.departedOwners) {
            if (profiles.contains(owner.toString(), NbtElement.COMPOUND_TYPE))
                у.returnProfiles.put(owner, profiles.getCompound(owner.toString()).copy());
        }
        return у;
    }

    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.putBoolean("ушёл", this.ушёл);
        writeIds(nbt, "departedOwners", departedOwners);
        writeIds(nbt, "departedCompanions", departedCompanions);
        NbtCompound profiles = new NbtCompound();
        returnProfiles.forEach((owner, profile) -> profiles.put(owner.toString(), profile.copy()));
        nbt.put("ReturnProfilesV1", profiles);
        return nbt;
    }

    private static void readIds(NbtCompound tag, String field, Set<UUID> into) {
        NbtList list = tag.getList(field, NbtElement.STRING_TYPE);
        for (int i = 0; i < list.size(); i++) {
            try { into.add(UUID.fromString(list.getString(i))); }
            catch (IllegalArgumentException ignored) { /* invalid legacy entry */ }
        }
    }

    private static void writeIds(NbtCompound tag, String field, Set<UUID> ids) {
        NbtList list = new NbtList();
        ids.stream().sorted().forEach(id -> list.add(NbtString.of(id.toString())));
        tag.put(field, list);
    }

    void recordDeparture(UUID companion, UUID owner) {
        if (companion == null) return;
        departedCompanions.add(companion);
        if (owner != null) departedOwners.add(owner);
        markDirty();
    }

    boolean blocksOwner(UUID owner) { return ушёл || owner != null && departedOwners.contains(owner); }
    boolean departed(UUID companion) { return departedCompanions.contains(companion); }

    public static boolean ушёл(World world, UUID owner) {
        return world instanceof ServerWorld server && of(server.getServer()).blocksOwner(owner);
    }

    private static Уход of(MinecraftServer сервер) {
        return (Уход)сервер.getOverworld().getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean ушёл(World мир) {
        if (!(мир instanceof ServerWorld)) return false;
        ServerWorld с = (ServerWorld)мир;
        if (!Уход.of((MinecraftServer)с.getServer()).ушёл) return false;
        return true;
    }

    public static void забытьДляПроверки(ServerWorld мир) {
        Уход у = Уход.of(мир.getServer());
        у.ушёл = false;
        у.departedOwners.clear();
        у.departedCompanions.clear();
        у.returnProfiles.clear();
        у.scents.clear();
        у.markDirty();
    }

    public static void register() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 == 0) of(server).scentTick(server);
        });
        ServerEntityEvents.ENTITY_LOAD.register((сущность, мир) -> {
            if (сущность instanceof BoryaEntity && of(мир.getServer()).departed(сущность.getUuid())) {
                McFriend.LOGGER.info("Боря: он ушёл из этого мира навсегда — не появляется");
                сущность.discard();
            }
        });
    }

    public static boolean departedId(MinecraftServer server, UUID id) {
        return of(server).departed(id);
    }

    private boolean returnable(UUID owner) {
        // A world-wide legacy flag has no safe owner attribution.
        return !ушёл && departedOwners.contains(owner);
    }

    public static boolean eligible(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator()
                && player.getWorld().getRegistryKey().equals(World.OVERWORLD)
                && of(player.getServer()).returnable(player.getUuid());
    }

    public static boolean validBait(net.minecraft.entity.ItemEntity item, UUID owner) {
        return item != null && item.isAlive() && item.getOwner() instanceof PlayerEntity player
                && player.getUuid().equals(owner)
                && item.getStack().isOf(net.donila.friend.item.ModItems.CATNIP)
                && item.getStack().getCount() >= MINT_COUNT
                && (item.isOnGround() || item.getVelocity().lengthSquared() < 0.01);
    }

    private void scentTick(MinecraftServer server) {
        scents.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null || !returnable(id));
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID owner = player.getUuid();
            if (!eligible(player) || !net.donila.friend.entity.Появление.canReunite(player, null)) {
                scents.remove(owner);
                continue;
            }
            ServerWorld world = player.getServerWorld();
            var items = world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,
                    player.getBoundingBox().expand(20));
            var bait = items.stream().filter(item -> validBait(item,owner))
                    .min(java.util.Comparator.comparingDouble(item -> player.squaredDistanceTo(item))).orElse(null);
            if (bait == null || bait.getItemAge() > 5600) {
                scents.remove(owner);
                continue;
            }
            NbtCompound profile = returnProfiles.get(owner);
            if (profile != null && profile.contains("ReturnHomeX", NbtElement.NUMBER_TYPE)
                    && Math.hypot(bait.getX()-profile.getDouble("ReturnHomeX"),
                        bait.getZ()-profile.getDouble("ReturnHomeZ")) > 32) {
                scents.remove(owner);
                continue;
            }
            long now = world.getTime();
            Scent old = scents.get(owner);
            if (old == null || !old.item().equals(bait.getUuid()) || now < old.since()) {
                scents.put(owner, new Scent(bait.getUuid(), now));
                player.sendMessage(Text.translatable("mcfriend.reunion.scent"), false);
                continue;
            }
            if (now-old.since() < SCENT_TICKS) continue;
            net.minecraft.util.math.BlockPos spawn = hiddenSpawn(world, bait.getBlockPos());
            if (spawn == null) continue;
            if (net.donila.friend.entity.Появление.spawnReturning(player, spawn, bait.getUuid(),
                    profile == null ? new NbtCompound() : profile.copy()) != null) {
                scents.remove(owner);
                player.sendMessage(Text.translatable("mcfriend.reunion.nearby"), false);
            }
        }
    }

    private static net.minecraft.util.math.BlockPos hiddenSpawn(ServerWorld world, net.minecraft.util.math.BlockPos bait) {
        for (int attempt=0;attempt<48;attempt++) {
            double angle=world.getRandom().nextDouble()*Math.PI*2;
            int radius=24+world.getRandom().nextInt(13);
            int x=bait.getX()+(int)Math.round(Math.cos(angle)*radius);
            int z=bait.getZ()+(int)Math.round(Math.sin(angle)*radius);
            if (!world.isChunkLoaded(x>>4,z>>4)) continue;
            int y=world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z);
            var pos=new net.minecraft.util.math.BlockPos(x,y,z);
            if (Math.abs(y-bait.getY())>6 || !world.getWorldBorder().contains(pos)
                    || !world.getBlockState(pos).isAir() || !world.getBlockState(pos.up()).isAir()
                    || !world.getBlockState(pos.down()).isSolidBlock(world,pos.down())
                    || !world.getFluidState(pos).isEmpty()
                    || !world.getFluidState(pos.down()).isEmpty()) continue;
            Vec3d center=Vec3d.ofBottomCenter(pos).add(0,0.8,0);
            boolean hidden=true;
            for (ServerPlayerEntity viewer:world.getPlayers()) {
                if (viewer.isSpectator()) continue;
                Vec3d delta=center.subtract(viewer.getEyePos());
                double d=delta.lengthSquared();
                if (d<16*16) { hidden=false; break; }
                if (d>64*64) continue;
                if (viewer.getRotationVec(1).dotProduct(delta.normalize())<0.15) continue;
                var hit=world.raycast(new net.minecraft.world.RaycastContext(viewer.getEyePos(),center,
                        net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                        net.minecraft.world.RaycastContext.FluidHandling.NONE,viewer));
                if (hit.getType()==net.minecraft.util.hit.HitResult.Type.MISS) { hidden=false; break; }
            }
            if (hidden) return pos;
        }
        return null;
    }

    public static boolean acceptBait(BoryaEntity who, ServerPlayerEntity owner, net.minecraft.entity.ItemEntity item) {
        if (!eligible(owner) || !who.reunionApproaching() || !owner.getUuid().equals(who.хозяин())
                || who.getWorld()!=owner.getWorld() || item.getWorld()!=who.getWorld()
                || !item.getUuid().equals(who.reunion().bait()) || !validBait(item,owner.getUuid())
                || !net.donila.friend.drop.Drops.availableTo(who,item)
                || who.squaredDistanceTo(item)>4 || owner.squaredDistanceTo(item)<9 || !who.canSee(item)
                || !net.donila.friend.entity.Появление.canReunite(owner,who)) return false;
        Уход data=of(owner.getServer());
        net.donila.friend.entity.Появление.закрепить(who,owner);
        data.departedOwners.remove(owner.getUuid());
        data.returnProfiles.remove(owner.getUuid());
        data.scents.remove(owner.getUuid());
        data.markDirty();
        item.getStack().decrement(MINT_COUNT);
        if (item.getStack().isEmpty()) item.discard();
        else item.setStack(item.getStack().copy());
        who.reunion().reached();
        return true;
    }

    public static void cancelReturn(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld world) || !who.reunionApproaching()) return;
        Уход data=of(world.getServer());
        data.departedCompanions.add(who.getUuid());
        data.markDirty();
        var owner=who.хозяин()==null?null:world.getServer().getPlayerManager().getPlayer(who.хозяин());
        if (owner!=null) owner.sendMessage(Text.translatable("mcfriend.reunion.lost_scent"),false);
        who.discard();
    }

    static void предупредить(BoryaEntity who, PlayerEntity ты) {
        McFriend.LOGGER.info("Боря: замуровал — ты снова заложил проход: предупреждаю");
        who.bubble().замолчать();
        if (ты != null) {
            who.ворчать(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ, Set.of(), ты);
            ты.sendMessage((Text)Text.translatable((String)"mcfriend.walled.warn").formatted(Formatting.RED));
        } else {
            who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ);
        }
    }

    static void сказатьПрощай(BoryaEntity who, PlayerEntity ты) {
        who.bubble().замолчать();
        if (ты != null) {
            who.ворчать(Lines.ЗАМУРОВАН_УХОЖУ, Set.of(), ты);
        } else {
            who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_УХОЖУ);
        }
    }

    static void уйти(BoryaEntity who, ServerWorld мир) {
        if (who.isRemoved()) {
            return;
        }
        Vec3d где = who.getPos();
        мир.spawnParticles((ParticleEffect)ParticleTypes.PORTAL, где.x, где.y + (double)who.getHeight() * 0.5, где.z, 320, 0.6, (double)who.getHeight() * 0.5, 0.6, 0.8);
        мир.playSound(null, где.x, где.y, где.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.NEUTRAL, 1.0f, 1.0f);
        LightningEntity молния = (LightningEntity)EntityType.LIGHTNING_BOLT.create((World)мир);
        if (молния != null) {
            молния.refreshPositionAfterTeleport(где.x, где.y, где.z);
            молния.setCosmetic(true);
            мир.spawnEntity(молния);
        }
        for (ServerPlayerEntity игрок : мир.getServer().getPlayerManager().getPlayerList()) {
            if (игрок.getUuid().equals(who.хозяин())) {
                игрок.sendMessage(Text.translatable("mcfriend.walled.left").formatted(Formatting.RED));
            } else if (игрок.getWorld() == мир && игрок.squaredDistanceTo(who) <= 64 * 64) {
                игрок.sendMessage(Text.translatable("mcfriend.walled.left_witness").formatted(Formatting.RED));
            }
        }
        Уход у = Уход.of(мир.getServer());
        у.recordDeparture(who.getUuid(), who.хозяин());
        if (who.хозяин() != null) {
            у.returnProfiles.put(who.хозяин(), who.reunionSnapshot());
            у.markDirty();
        }
        McFriend.LOGGER.info("Боря: ушёл из этого мира навсегда, у {} {} {}", new Object[]{Math.round(где.x), Math.round(где.y), Math.round(где.z)});
        who.discard();
    }
}

