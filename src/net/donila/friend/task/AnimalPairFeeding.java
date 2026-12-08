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
        animals = new java.util.ArrayList<>(animals);
        animals.sort(java.util.Comparator.comparingDouble(animal -> who.squaredDistanceTo(animal)));
        for (int i = 0; i < animals.size(); i++) {
            AnimalEntity first = animals.get(i);
            if (!eligible(first)) continue;
            for (int j = i + 1; j < animals.size(); j++) {
                AnimalEntity second = animals.get(j);
                if (!compatible(first, second)) continue;
                for (int a = 0; a < who.bag().size(); a++) {
                    ItemStack stack = who.bag().getStack(a);
                    if (stack.isEmpty() || !first.isBreedingItem(stack)) continue;
                    for (int b = 0; b < who.bag().size(); b++) {
                        ItemStack other = who.bag().getStack(b);
                        if (!other.isEmpty() && second.isBreedingItem(other)
                                && (a != b || stack.getCount() >= 2)) {
                            return new Pair(first, second, a, b);
                        }
                    }
                }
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
