package net.donila.friend.task;

import java.util.EnumMap;
import net.donila.friend.McFriend;

/** Independent background stages must not prevent the scheduler or later stages from running. */
public final class BehaviorTicks {
    public enum Stage {
        HUNGER, TIREDNESS, SHAFT, OWN_SHAFT, FOOD_REACTIONS, TELEPORT, LONG_RUN,
        EQUIPMENT, BLOCKS, WOOD, IRON, GROVE, BUILDINGS, UNDERGROUND, PICKAXE,
        DIMENSION, WATER, REPAIR_WEATHER, RAIN_TALK, TIRED_TALK, NETHER_REMARKS
    }

    private final EnumMap<Stage, Long> retries = new EnumMap<>(Stage.class);
    private long tick;

    public void advance() {
        tick++;
    }

    public void run(Stage stage, Runnable action) {
        Long until = retries.get(stage);
        if (until != null && tick < until) return;
        try {
            action.run();
            retries.remove(stage);
        } catch (RuntimeException failure) {
            retries.put(stage, tick + 20);
            McFriend.LOGGER.error("Боря: сбой подсистемы {}, повтор через 20 тиков", stage, failure);
        }
    }
}
