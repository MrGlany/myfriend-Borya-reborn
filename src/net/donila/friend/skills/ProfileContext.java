package net.donila.friend.skills;

import java.util.ArrayDeque;

/** Nested per-thread selection, invalidated whenever the loaded world root changes. */
final class ProfileContext<T> {
    private static final class State<T> {
        final T root;
        T selected;
        final ArrayDeque<T> stack = new ArrayDeque<>();

        State(T root) {
            this.root = root;
            selected = root;
        }
    }

    private final ThreadLocal<State<T>> local = new ThreadLocal<>();

    private State<T> state(T root, boolean create) {
        State<T> state = local.get();
        if (state != null && state.root != root) {
            local.remove();
            state = null;
        }
        if (state == null && create) {
            state = new State<>(root);
            local.set(state);
        }
        return state;
    }

    T current(T root) {
        State<T> state = state(root, false);
        return state == null ? root : state.selected;
    }

    void push(T root, T selected) {
        State<T> state = state(root, true);
        state.stack.push(state.selected);
        state.selected = selected;
    }

    void pop(T root) {
        State<T> state = state(root, false);
        if (state == null) return;
        state.selected = state.stack.isEmpty() ? root : state.stack.pop();
        if (state.stack.isEmpty() && state.selected == root) local.remove();
    }

    void select(T root, T selected) {
        State<T> state = state(root, true);
        state.selected = selected;
        if (state.stack.isEmpty() && selected == root) local.remove();
    }

    void clear() {
        local.remove();
    }
}
