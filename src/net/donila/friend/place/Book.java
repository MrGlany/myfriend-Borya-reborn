/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.place;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.PersistentState;

public final class Book
extends PersistentState {
    private static final String FILE = "mcfriend_места";
    private static final PersistentState.Type<Book> FACTORY = new PersistentState.Type<>(Book::new, (tag, lookup) -> {
        Book book = new Book();
        book.load((NbtCompound)tag);
        return book;
    }, DataFixTypes.SAVED_DATA_MAP_DATA);
    public static final long FRESH = 6000L;
    public static final int LIMIT = 2000;
    private final Map<BlockPos, Note> notes = new HashMap<BlockPos, Note>();
    private long tidied = Long.MIN_VALUE;
    private static final long TIDY_EVERY = 20L;

    public static Book of(ServerWorld level) {
        return (Book)level.getPersistentStateManager().getOrCreate(FACTORY, FILE);
    }

    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        this.save(nbt);
        return nbt;
    }

    public void own(BlockPos where, Whose whose) {
        if (whose == Whose.UNKNOWN) {
            Note note = this.notes.get(where);
            if (note != null) {
                if (note.whose != Whose.UNKNOWN) {
                    note.whose = Whose.UNKNOWN;
                    this.markDirty();
                }
                if (note.empty()) this.notes.remove(where);
            }
            return;
        }
        Note note = this.at(where);
        if (note.whose != whose) {
            note.whose = whose;
            this.markDirty();
        }
    }

    /** Block identity changed: invalidate both persistent classification and observed contents. */
    public void forget(BlockPos where) {
        Note removed = notes.remove(where);
        if (removed != null && removed.whose != Whose.UNKNOWN) markDirty();
    }

    public BlockPos nearestOwn(BlockPos from, double radius, Predicate<BlockPos> fits) {
        BlockPos best = null;
        double closest = radius * radius;
        for (Map.Entry<BlockPos, Note> one : this.notes.entrySet()) {
            double away;
            if (one.getValue().whose != Whose.OWN || (away = one.getKey().getSquaredDistance((Vec3i)from)) > closest || fits != null && !fits.test(one.getKey())) continue;
            closest = away;
            best = one.getKey();
        }
        return best;
    }

    public Whose whose(BlockPos where) {
        Note note = this.notes.get(where);
        return note == null ? Whose.UNKNOWN : note.whose;
    }

    public void looked(BlockPos where, Set<String> found, long now) {
        Note note = this.at(where);
        note.lookedAt = now;
        note.found = found == null || found.isEmpty() ? Set.of() : Set.copyOf(found);
        this.maybeTidy(now);
    }

    public long since(BlockPos where, long now) {
        Note note = this.notes.get(where);
        if (note == null || note.lookedAt < 0L || now < note.lookedAt || now - note.lookedAt > FRESH) {
            return -1L;
        }
        return now - note.lookedAt;
    }

    public boolean found(BlockPos where, String mark, long now) {
        if (this.since(where, now) < 0L) {
            return false;
        }
        return this.notes.get(where).found.contains(mark);
    }

    public BlockPos nearest(BlockPos from, String mark, long now) {
        BlockPos best = null;
        double closest = Double.MAX_VALUE;
        for (Map.Entry<BlockPos, Note> one : this.notes.entrySet()) {
            double away;
            if (!one.getValue().found.contains(mark) || this.since(one.getKey(), now) < 0L || !((away = one.getKey().getSquaredDistance((Vec3i)from)) < closest)) continue;
            closest = away;
            best = one.getKey();
        }
        return best;
    }

    private void maybeTidy(long now) {
        if (this.tidied == Long.MIN_VALUE || now < this.tidied || now - this.tidied >= TIDY_EVERY) {
            this.tidy(now);
        }
    }

    public void tidy(long now) {
        this.tidied = now;
        Iterator<Map.Entry<BlockPos, Note>> walk = this.notes.entrySet().iterator();
        int shortOnes = 0;
        while (walk.hasNext()) {
            Note note = walk.next().getValue();
            if (note.lookedAt >= 0L && (now < note.lookedAt || now - note.lookedAt > FRESH)) {
                note.lookedAt = -1L;
                note.found = Set.of();
            }
            if (note.empty()) {
                walk.remove();
                continue;
            }
            if (note.lookedAt < 0L) continue;
            ++shortOnes;
        }
        if (shortOnes <= 2000) {
            return;
        }
        this.notes.entrySet().stream().filter(one -> ((Note)one.getValue()).lookedAt >= 0L).sorted((a, b) -> Long.compare(((Note)a.getValue()).lookedAt, ((Note)b.getValue()).lookedAt)).limit(shortOnes - 2000).toList().forEach(one -> {
            ((Note)one.getValue()).lookedAt = -1L;
            ((Note)one.getValue()).found = Set.of();
            if (((Note)one.getValue()).empty()) {
                this.notes.remove(one.getKey());
            }
        });
    }

    public int size() {
        return this.notes.size();
    }

    public void save(NbtCompound tag) {
        NbtList list = new NbtList();
        for (Map.Entry<BlockPos, Note> one : this.notes.entrySet()) {
            if (one.getValue().whose == Whose.UNKNOWN) continue;
            NbtCompound note = new NbtCompound();
            note.putInt("х", one.getKey().getX());
            note.putInt("у", one.getKey().getY());
            note.putInt("з", one.getKey().getZ());
            note.putString("чьё", one.getValue().whose.name());
            list.add(note);
        }
        tag.put("Места", (NbtElement)list);
    }

    public void load(NbtCompound tag) {
        this.notes.clear();
        this.tidied = Long.MIN_VALUE;
        NbtList list = tag.getList("Места", 10);
        for (int i = 0; i < list.size(); ++i) {
            Whose whose;
            NbtCompound note = list.getCompound(i);
            if (!note.contains("х", NbtElement.NUMBER_TYPE) || !note.contains("у", NbtElement.NUMBER_TYPE)
                    || !note.contains("з", NbtElement.NUMBER_TYPE)) continue;
            try {
                whose = Whose.valueOf(note.getString("чьё"));
            }
            catch (IllegalArgumentException unknown) {
                continue;
            }
            if (whose == Whose.UNKNOWN) continue;
            this.at((BlockPos)new BlockPos((int)note.getInt((String)"х"), (int)note.getInt((String)"у"), (int)note.getInt((String)"з"))).whose = whose;
        }
    }

    private Note at(BlockPos where) {
        return this.notes.computeIfAbsent(where.toImmutable(), any -> new Note());
    }

    public String say(BlockPos where, long now) {
        Note note = this.notes.get(where);
        if (note == null) {
            return "ничего не знаю";
        }
        StringBuilder out = new StringBuilder();
        out.append(switch (note.whose.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> "твой";
            case 1 -> "чужой";
            case 2 -> "чей — не знаю";
        });
        long since = this.since(where, now);
        if (since < 0L) {
            return out.append(", не заглядывал").toString();
        }
        out.append(", заглядывал ").append(since / 20L).append(" с назад");
        if (!note.found.isEmpty()) {
            out.append(", видел: ").append(String.join((CharSequence)", ", new HashSet<String>(note.found)));
        } else {
            out.append(", пусто");
        }
        return out.toString();
    }

    public static enum Whose {
        OWN,
        FOREIGN,
        UNKNOWN;

    }

    private static final class Note {
        Whose whose = Whose.UNKNOWN;
        long lookedAt = -1L;
        Set<String> found = Set.of();

        private Note() {
        }

        boolean empty() {
            return this.whose == Whose.UNKNOWN && this.lookedAt < 0L;
        }
    }
}

