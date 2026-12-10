package net.donila.friend.entity;

import net.minecraft.nbt.NbtCompound;

/** Boredom, deliberate pauses and gaze history for one companion. */
final class CompanionAttention {
    private static final int MAX_PAUSE = 1200;
    private float boredom;
    private long pauseUntil;
    private long observedAt;
    private float observedPitch;

    float boredom() { return boredom; }
    boolean paused(int age) { return age < pauseUntil; }
    void pause(int age, int ticks) { pauseUntil = Math.max(pauseUntil, (long)age + Math.max(20, ticks)); }
    void reduce(float target) {
        if (Float.isFinite(target)) boredom = Math.min(boredom, Math.max(0, target));
    }
    void tick(boolean ownerNearby, boolean idle) {
        float change = !ownerNearby ? -0.05f : idle ? 0.08f : -0.2f;
        boredom = Math.max(0.0f, Math.min(100.0f, boredom + change));
    }
    long observedAt() { return observedAt; }
    float observedPitch() { return observedPitch; }
    void observe(long time, float pitch) { observedAt = time; observedPitch = pitch; }

    void read(NbtCompound nbt, int age) {
        boredom = EntityNbtValues.boundedFloat(nbt, "Скука", 100.0f, 0.0f);
        // Entity.age restarts on load. The historical absolute deadline cannot
        // reveal its remaining duration, so expire that transient legacy pause.
        double remaining = nbt.getDouble("ЗадумалсяОсталось");
        pauseUntil = (long)age + (nbt.contains("ЗадумалсяОсталось", net.minecraft.nbt.NbtElement.NUMBER_TYPE)
                && Double.isFinite(remaining) ? (int)Math.max(0, Math.min(MAX_PAUSE, remaining)) : 0);
        observedAt = 0L;
        observedPitch = 0.0f;
    }
    void write(NbtCompound nbt, int age) {
        nbt.putFloat("Скука", boredom);
        int remaining = (int)Math.max(0L, Math.min(Integer.MAX_VALUE, pauseUntil - age));
        nbt.putInt("ЗадумалсяОсталось", remaining);
        nbt.putInt("ЗадумалсяДо", remaining); // backwards-compatible key for readers starting at age zero
    }
}
