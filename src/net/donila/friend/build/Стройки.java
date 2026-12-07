package net.donila.friend.build;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

/** Активные заказы Бори. Хранятся в NBT сущности, как шахта и роща. */
public final class Стройки {
    private final List<Проект> проекты = new ArrayList<Проект>();

    public List<Проект> все() {
        return List.copyOf(this.проекты);
    }

    public Проект первый() {
        for (Проект п : this.проекты) {
            if (!п.готов()) {
                return п;
            }
        }
        return null;
    }

    public void заказать(Проект проект) {
        this.проекты.add(проект);
    }

    public void убрать(Проект проект) {
        this.проекты.remove(проект);
    }

    public void clear() {
        this.проекты.clear();
    }

    public void bindDimension(String dimension) {
        for (Проект project : проекты) project.bindDimension(dimension);
    }

    public void save(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (Проект п : this.проекты) {
            list.add((NbtElement)п.writeNbt());
        }
        nbt.put("Стройки", (NbtElement)list);
    }

    public void load(NbtCompound nbt) {
        this.проекты.clear();
        if (!nbt.contains("Стройки")) {
            return;
        }
        NbtList list = nbt.getList("Стройки", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); ++i) {
            Проект п = Проект.readNbt(list.getCompound(i));
            if (п != null) {
                this.проекты.add(п);
            }
        }
    }
}
