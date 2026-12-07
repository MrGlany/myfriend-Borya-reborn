package net.donila.friend.entity;

import net.minecraft.nbt.NbtCompound;

/** Per-companion experience. Reports level changes; entity owns reactions and attributes. */
final class CompanionExperience {
    private static final int MAX_LEVEL = 10;
    private static final float COMBAT_THRESHOLD = 600.0f;
    private static final float ENDURANCE_THRESHOLD = 1200.0f;
    private static final float FOOD_THRESHOLD = 300.0f;
    private static final float RANGED_THRESHOLD = 20.0f;
    private float combat, endurance, food, ranged;
    private int healthLevel, enduranceLevel, foodLevel, rangedLevel;

    int healthLevel() { return healthLevel; }
    int enduranceLevel() { return enduranceLevel; }
    int foodLevel() { return foodLevel; }
    int rangedLevel() { return rangedLevel; }
    float rangedExperience() { return ranged; }
    float healthFraction() { return Math.min(1.0f, combat / COMBAT_THRESHOLD); }
    float enduranceFraction() { return Math.min(1.0f, endurance / ENDURANCE_THRESHOLD); }
    float foodFraction() { return Math.min(1.0f, food / FOOD_THRESHOLD); }

    boolean combatTick() {
        if (++combat < COMBAT_THRESHOLD) return false;
        combat = 0.0f;
        if (healthLevel >= MAX_LEVEL) return false;
        healthLevel++;
        return true;
    }

    boolean enduranceTick(boolean moving, boolean chopping) {
        if (moving) endurance += 1.0f;
        if (chopping) endurance += 2.0f;
        if (endurance < ENDURANCE_THRESHOLD) return false;
        endurance = 0.0f;
        if (enduranceLevel >= MAX_LEVEL) return false;
        enduranceLevel++;
        return true;
    }

    boolean ate() {
        if (++food < FOOD_THRESHOLD) return false;
        food = 0.0f;
        if (foodLevel >= MAX_LEVEL) return false;
        foodLevel++;
        return true;
    }

    boolean shot() {
        if (++ranged < RANGED_THRESHOLD) return false;
        ranged = 0.0f;
        if (rangedLevel >= MAX_LEVEL) return false;
        rangedLevel++;
        return true;
    }

    void read(NbtCompound nbt) {
        combat = EntityNbtValues.boundedFloat(nbt, "БойОпыт", COMBAT_THRESHOLD, combat);
        healthLevel = EntityNbtValues.boundedLevel(nbt, "УровеньХп", healthLevel);
        endurance = EntityNbtValues.boundedFloat(nbt, "ВынОпыт", ENDURANCE_THRESHOLD, endurance);
        enduranceLevel = EntityNbtValues.boundedLevel(nbt, "УровеньВын", enduranceLevel);
        food = EntityNbtValues.boundedFloat(nbt, "ЕдаОпыт", FOOD_THRESHOLD, food);
        foodLevel = EntityNbtValues.boundedLevel(nbt, "УровеньЕды", foodLevel);
        ranged = EntityNbtValues.boundedFloat(nbt, "ДальнийОпыт", RANGED_THRESHOLD, ranged);
        rangedLevel = EntityNbtValues.boundedLevel(nbt, "ДальнийУровень", rangedLevel);
    }

    void write(NbtCompound nbt) {
        nbt.putFloat("БойОпыт", combat);
        nbt.putInt("УровеньХп", healthLevel);
        nbt.putFloat("ВынОпыт", endurance);
        nbt.putInt("УровеньВын", enduranceLevel);
        nbt.putFloat("ЕдаОпыт", food);
        nbt.putInt("УровеньЕды", foodLevel);
        nbt.putFloat("ДальнийОпыт", ranged);
        nbt.putInt("ДальнийУровень", rangedLevel);
    }
}
