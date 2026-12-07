package net.donila.friend.entity;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;

/** Finite, bounded values for compatible entity save migration. */
final class EntityNbtValues {
    private EntityNbtValues() {}
    static float boundedFloat(NbtCompound nbt, String field, float max, float fallback) {
        if (!nbt.contains(field, net.minecraft.nbt.NbtElement.NUMBER_TYPE)) return fallback;
        float value = nbt.getFloat(field);
        return Float.isFinite(value) ? MathHelper.clamp(value, 0.0f, max) : fallback;
    }

    static int boundedLevel(NbtCompound nbt, String field, int fallback) {
        if (!nbt.contains(field, net.minecraft.nbt.NbtElement.NUMBER_TYPE)) return fallback;
        double value = nbt.getDouble(field);
        return Double.isFinite(value) ? (int)MathHelper.clamp(value, 0.0, 10.0) : fallback;
    }

}
