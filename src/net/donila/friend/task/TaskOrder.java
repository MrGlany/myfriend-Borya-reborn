package net.donila.friend.task;

import java.util.List;
import java.util.function.ToIntFunction;

/** Keeps authored rank precedence; rotates only completed tasks among equal-rank peers. */
final class TaskOrder {
    private TaskOrder() {}

    static <T> void refresh(List<T> ordered, ToIntFunction<T> rank) {
        for (int i = 1; i < ordered.size(); i++) {
            if (rank.applyAsInt(ordered.get(i - 1)) < rank.applyAsInt(ordered.get(i))) {
                ordered.sort(java.util.Comparator.comparingInt(rank).reversed());
                return;
            }
        }
    }

    static <T> void completed(List<T> ordered, T task, ToIntFunction<T> rank) {
        refresh(ordered, rank);
        int index = -1;
        for (int i = 0; i < ordered.size(); i++) {
            if (ordered.get(i) == task) {
                index = i;
                break;
            }
        }
        if (index < 0) return;
        int last = index;
        int priority = rank.applyAsInt(task);
        while (last + 1 < ordered.size() && rank.applyAsInt(ordered.get(last + 1)) == priority) {
            last++;
        }
        if (last != index) {
            ordered.remove(index);
            ordered.add(last, task);
        }
    }
}
