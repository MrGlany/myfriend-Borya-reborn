package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.Block;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Recent harvested beds and actual loot types. Bounded and per companion/world.
 * Spatial matching also handles vanilla merging of compatible item entities. */
final class GardenMemory {
    private static final int MAX_BEDS = 64;
    private static final int DROP_MEMORY = 6000;
    private static final int SEED_PREFERENCE = 200;
    private record Bed(Block crop, Set<Item> loot, long when) {}
    private final LinkedHashMap<BlockPos, Bed> beds = new LinkedHashMap<>();
    private ServerWorld world;

    void update(ServerWorld current) {
        if (world != current) { beds.clear(); world = current; }
        long now = current.getTime();
        beds.values().removeIf(bed -> now < bed.when || now - bed.when >= DROP_MEMORY);
    }

    void harvested(ServerWorld world, BlockPos crop, Block type, Set<Item> loot) {
        update(world);
        beds.remove(crop.down());
        beds.put(crop.down().toImmutable(), new Bed(type, Set.copyOf(loot), world.getTime()));
        while (beds.size() > MAX_BEDS) beds.remove(beds.keySet().iterator().next());
    }

    Block preferred(BlockPos farmland) {
        Bed bed = beds.get(farmland);
        return bed == null ? null : bed.crop;
    }

    boolean waitingForSeed(BlockPos farmland) {
        Bed bed = beds.get(farmland);
        return bed != null && world != null && world.getTime() - bed.when < SEED_PREFERENCE;
    }

    BlockPos nearestReplant(BoryaEntity who, ServerWorld world, BlockPos center, int radius,
                            java.util.function.Predicate<BlockPos> available) {
        update(world);
        BlockPos best = null;
        double distance = Double.MAX_VALUE;
        for (var entry : beds.entrySet()) {
            BlockPos bed = entry.getKey();
            if (Math.abs(bed.getX()-center.getX()) > radius || Math.abs(bed.getZ()-center.getZ()) > radius
                    || !world.isChunkLoaded(bed) || !world.getBlockState(bed).isOf(net.minecraft.block.Blocks.FARMLAND)
                    || !world.getBlockState(bed.up()).isAir() || !available.test(bed)) continue;
            double d = who.squaredDistanceTo(Vec3d.ofCenter(bed));
            if (d < distance) { distance = d; best = bed; }
        }
        return best;
    }

    boolean matches(ItemEntity item) {
        if (world == null || item.getWorld() != world) return false;
        for (var entry : beds.entrySet()) {
            if (entry.getValue().loot.contains(item.getStack().getItem())
                    && entry.getKey().up().getSquaredDistance(item.getBlockPos()) <= 16) return true;
        }
        return false;
    }

    boolean nearby(BoryaEntity who, ServerWorld current) {
        update(current);
        if (beds.isEmpty()) return false;
        return !current.getNonSpectatingEntities(ItemEntity.class, who.getBoundingBox().expand(NearbyDropPickup.RADIUS, 4, NearbyDropPickup.RADIUS))
                .stream().filter(item -> Drops.availableTo(who, item) && item.getOwner() == null && matches(item)
                        && NearbyDropPickup.fits(who.bag(), item.getStack())).toList().isEmpty();
    }
}
