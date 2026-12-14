package net.donila.friend.entity;

import net.minecraft.nbt.NbtCompound;

/** Relationship values belong to one companion; persistence keeps legacy names. */
final class BoryaRelationships {
    private float resentment;
    private float respect = 5.0f;
    private float trust = 5.0f;

    float resentment() { return resentment; }
    float respect() { return respect; }
    float trust() { return trust; }

    float score() {
        return Math.max(0.0f, Math.min(10.0f, 5.0f + respect * 0.3f + trust * 0.3f - resentment * 0.6f));
    }

    private static float increase(float value, float amount) {
        return Float.isFinite(amount) ? Math.min(10.0f, value + Math.max(0.0f, amount)) : value;
    }

    void reunionStart() { resentment=5.0f; respect=4.0f; trust=2.0f; }
    void forgive(float amount) { if (Float.isFinite(amount) && amount>0) { resentment=Math.max(0,resentment-amount); trust=increase(trust,amount*0.6f); } }
    void offend(float amount) { resentment = increase(resentment, amount); }
    void respect(float amount) { respect = increase(respect, amount); }
    void trust(float amount) { trust = increase(trust, amount); }

    void read(NbtCompound nbt) {
        resentment = EntityNbtValues.boundedFloat(nbt, "Обида", 10.0f, 0.0f);
        respect = EntityNbtValues.boundedFloat(nbt, "Уважение", 10.0f, 5.0f);
        trust = EntityNbtValues.boundedFloat(nbt, "Доверие", 10.0f, 5.0f);
    }

    void write(NbtCompound nbt) {
        nbt.putFloat("Обида", resentment);
        nbt.putFloat("Уважение", respect);
        nbt.putFloat("Доверие", trust);
    }
}
