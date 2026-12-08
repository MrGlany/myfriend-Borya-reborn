package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.donila.friend.net.WorldAccess;

/** Select and pay for both animals together; no changes during selection. */
final class AnimalPairFeeding {
    private AnimalPairFeeding() {}

    record Pair(AnimalEntity first, AnimalEntity second, int firstSlot, int secondSlot) {}

    static boolean eligible(AnimalEntity animal) {
        if (!animal.isAlive() || animal.isRemoved() || animal.getBreedingAge() != 0
                || animal.isInLove() || !animal.canEat()) return false;
        if (animal instanceof TameableEntity pet && !pet.isTamed()) return false;
        if (animal instanceof AbstractHorseEntity horse && (!horse.isTame()
                || horse.getHealth() < horse.getMaxHealth() || horse.hasPassengers()
                || horse.hasVehicle())) return false;
        return true;
    }

    private static boolean compatible(AnimalEntity first, AnimalEntity second) {
        // Vanilla canBreedWith requires the animals to already be in love.
        // Before feeding, check readiness and the same species instead.
        return first != second && first.getWorld() == second.getWorld()
                && first.getType() == second.getType() && eligible(first) && eligible(second)
                && first.squaredDistanceTo(second) <= 16.0;
    }

    static Pair find(BoryaEntity who, List<AnimalEntity> animals) {
        // Compute compatible food once per animal, not once per candidate pair.
        // Two distinct slots are sufficient: either the first pair of slots differs,
        // one stack has two items, or one animal has an alternative slot.
        record Candidate(AnimalEntity animal, int first, int alternate) {}
        var candidates = new java.util.ArrayList<Candidate>();
        for (AnimalEntity animal : animals) {
            if (!eligible(animal) || animal.getWorld() != who.getWorld()) continue;
            int first = -1, alternate = -1;
            for (int slot = 0; slot < who.bag().size(); slot++) {
                ItemStack stack = who.bag().getStack(slot);
                if (stack.isEmpty() || !animal.isBreedingItem(stack)) continue;
                if (first < 0) first = slot;
                else { alternate = slot; break; }
            }
            if (first >= 0) candidates.add(new Candidate(animal, first, alternate));
        }
        candidates.sort(java.util.Comparator.comparingDouble(c -> who.squaredDistanceTo(c.animal())));
        for (int i = 0; i < candidates.size(); i++) {
            Candidate a = candidates.get(i);
            for (int j = i + 1; j < candidates.size(); j++) {
                Candidate b = candidates.get(j);
                if (!compatible(a.animal(), b.animal())) continue;
                if (a.first() != b.first() || who.bag().getStack(a.first()).getCount() >= 2)
                    return new Pair(a.animal(), b.animal(), a.first(), b.first());
                if (b.alternate() >= 0) return new Pair(a.animal(), b.animal(), a.first(), b.alternate());
                if (a.alternate() >= 0) return new Pair(a.animal(), b.animal(), a.alternate(), b.first());
            }
        }
        return null;
    }

    static Vec3d point(AnimalEntity animal) {
        return animal.getBoundingBox().getCenter();
    }

    static boolean valid(BoryaEntity who, Pair pair) {
        if (pair == null || !compatible(pair.first(), pair.second())
                || pair.first().getWorld() != who.getWorld()) return false;
        ItemStack a = who.bag().getStack(pair.firstSlot());
        ItemStack b = who.bag().getStack(pair.secondSlot());
        if (a.isEmpty() || b.isEmpty() || !pair.first().isBreedingItem(a)
                || !pair.second().isBreedingItem(b)
                || (pair.firstSlot() == pair.secondSlot() && a.getCount() < 2)) return false;
        return true;
    }

    static boolean feed(BoryaEntity who, Pair pair, PlayerEntity player) {
        if (!valid(who, pair) || !(who.getWorld() instanceof ServerWorld world)
                || !FarmApproach.reachable(who, world, point(pair.first()), null)
                || !FarmApproach.reachable(who, world, point(pair.second()), null)
                || !WorldAccess.autonomous(who, world, pair.first().getBlockPos(), WorldAccess.Action.INTERACT)
                || !WorldAccess.autonomous(who, world, pair.second().getBlockPos(), WorldAccess.Action.INTERACT)) return false;
        if (pair.firstSlot() == pair.secondSlot()) {
            who.bag().removeStack(pair.firstSlot(), 2);
        } else {
            who.bag().removeStack(pair.firstSlot(), 1);
            who.bag().removeStack(pair.secondSlot(), 1);
        }
        pair.first().lovePlayer(player);
        pair.second().lovePlayer(player);
        return true;
    }
}
