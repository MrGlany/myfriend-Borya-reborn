package net.donila.friend.entity;

import java.util.Objects;
import net.donila.friend.task.Task;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.item.ItemStack;

/** Visual item ownership, separate from actual equipment/inventory. */
final class OffhandPresentation {
    private Task owner;

    void show(Task task, ItemStack stack, DataTracker data, TrackedData<ItemStack> item, TrackedData<Boolean> showing) {
        Objects.requireNonNull(task, "presentation owner");
        Objects.requireNonNull(stack, "presentation stack");
        if (stack.isEmpty()) { clear(task, data, item, showing); return; }
        owner = task;
        data.set(item, stack.copyWithCount(1));
    }

    void clear(Task task, DataTracker data, TrackedData<ItemStack> item, TrackedData<Boolean> showing) {
        if (task != null && owner == task) reset(data, item, showing);
    }

    void reset(DataTracker data, TrackedData<ItemStack> item, TrackedData<Boolean> showing) {
        owner = null;
        data.set(item, ItemStack.EMPTY);
        data.set(showing, false);
    }
}
