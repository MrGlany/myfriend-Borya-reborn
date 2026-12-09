/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.wood;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Trees;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

public final class Chops {
    static final int ПОМНИТ = 5;
    public static final long ПЕРЕРЫВ = 600L;
    private static volatile Помнит сейчас = new Помнит();

    private Chops() {
    }

    public static void register() {
        ServerWorldEvents.LOAD.register((сервер, мир) -> {
            if (мир.getRegistryKey() == World.OVERWORLD) {
                сейчас = Помнит.of(мир);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(сервер -> {
            сейчас = new Помнит();
        });
        PlayerBlockBreakEvents.AFTER.register((мир, игрок, где, что, блок) -> {
            ServerWorld сервер;
            ServerPlayerEntity кто;
            block5: {
                block4: {
                    if (!(игрок instanceof ServerPlayerEntity)) break block4;
                    кто = (ServerPlayerEntity)игрок;
                    if (!(мир instanceof ServerWorld)) break block4;
                    сервер = (ServerWorld)мир;
                    if (Trees.бревно(что)) break block5;
                }
                return;
            }
            if (!Chops.листваРядом(сервер, где)) {
                return;
            }
            Помнит.of(сервер).рубка(кто.getUuid(), new Рубка(сервер.getTime(), где.toImmutable(), что.getBlock(), Axes.ступень(кто.getMainHandStack())));
        });
    }

    static boolean листваРядом(ServerWorld мир, BlockPos где) {
        for (BlockPos p : BlockPos.iterate((BlockPos)где.add(-2, -1, -2), (BlockPos)где.add(2, 3, 2))) {
            if (!Trees.живаяЛиства(мир.getBlockState(p))) continue;
            return true;
        }
        return false;
    }

    public static Set<Block> породы(ServerWorld мир, UUID кто) {
        Object object;
        LinkedHashSet<Block> породы = new LinkedHashSet<Block>(Помнит.of(мир).породы(кто));
        if (кто != null && (object = мир.getPlayerByUuid(кто)) instanceof ServerPlayerEntity) {
            ServerPlayerEntity игрок = (ServerPlayerEntity)object;
            for (ItemStack s : игрок.getInventory().main) {
                Item item;
                if (!s.isIn(ItemTags.LOGS) || !((item = s.getItem()) instanceof BlockItem)) continue;
                BlockItem б = (BlockItem)item;
                породы.add(б.getBlock());
            }
        }
        return породы;
    }

    public static long серия(UUID кто) {
        return сейчас.серия(кто);
    }

    public static void забыть(UUID кто) {
        сейчас.забыть(кто);
    }

    public static void рубил(ServerPlayerEntity кто, BlockPos где, Block порода, int топор) {
        Помнит.of(кто.getServerWorld()).рубка(кто.getUuid(), new Рубка(кто.getServerWorld().getTime(), где.toImmutable(), порода, топор));
    }

    public static Рубка последняя(UUID кто) {
        return сейчас.последняя(кто);
    }

    public static final class Помнит
    extends PersistentState {
        static final PersistentState.Type<Помнит> FACTORY = new PersistentState.Type<>(Помнит::new, Помнит::load, null);
        static final String ИМЯ = "mcfriend_chops";
        private final Map<UUID, Deque<Identifier>> породы = new HashMap<UUID, Deque<Identifier>>();
        private final Map<UUID, Deque<Рубка>> рубки = new HashMap<UUID, Deque<Рубка>>();
        private final Map<UUID, Long> серии = new HashMap<UUID, Long>();
        static final String РУБКИ = "рубки";
        static final String СЕРИИ = "серии";

        public static Помнит of(ServerWorld мир) {
            return (Помнит)мир.getServer().getOverworld().getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
        }

        void рубка(UUID кто, Рубка р) {
            Deque<Рубка> мои = this.рубки.computeIfAbsent(кто, к -> new ArrayDeque<>());
            if (мои.isEmpty() || р.когда() - мои.peekFirst().когда() > 600L) {
                this.серии.put(кто, р.когда());
            }
            мои.addFirst(р);
            while (мои.size() > 40) {
                мои.removeLast();
            }
            this.срубил(кто, р.порода());
            this.markDirty();
        }

        Рубка последняя(UUID кто) {
            Deque<Рубка> мои = this.рубки.get(кто);
            return мои == null || мои.isEmpty() ? null : мои.peekFirst();
        }

        long серия(UUID кто) {
            return this.серии.getOrDefault(кто, -1L);
        }

        void забыть(UUID кто) {
            boolean было = this.рубки.remove(кто) != null;
            if (было |= this.серии.remove(кто) != null) {
                this.markDirty();
            }
        }

        void срубил(UUID кто, Block порода) {
            Deque<Identifier> мои;
            Identifier имя = Registries.BLOCK.getId(порода);
            if (имя.equals((мои = this.породы.computeIfAbsent(кто, к -> new ArrayDeque<>())).peekFirst())) {
                return;
            }
            мои.remove(имя);
            мои.addFirst(имя);
            while (мои.size() > 5) {
                мои.removeLast();
            }
            this.markDirty();
        }

        public List<Block> породы(UUID кто) {
            ArrayList<Block> всё = new ArrayList<Block>();
            for (Identifier имя : (Deque<Identifier>)this.породы.getOrDefault(кто, new ArrayDeque<Identifier>())) {
                Registries.BLOCK.getOrEmpty(имя).ifPresent(всё::add);
            }
            return всё;
        }

        public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
            for (Map.Entry<UUID, Deque<Identifier>> entry : this.породы.entrySet()) {
                NbtList nbtList = new NbtList();
                for (Identifier имя : entry.getValue()) {
                    nbtList.add(NbtString.of((String)имя.toString()));
                }
                nbt.put(entry.getKey().toString(), (NbtElement)nbtList);
            }
            NbtCompound рубки = new NbtCompound();
            for (Map.Entry<UUID, Deque<Рубка>> entry : this.рубки.entrySet()) {
                NbtList список = new NbtList();
                for (Рубка р : entry.getValue()) {
                    NbtCompound одна = new NbtCompound();
                    одна.putLong("когда", р.когда());
                    одна.putLong("где", р.где().asLong());
                    одна.putString("порода", Registries.BLOCK.getId(р.порода()).toString());
                    одна.putInt("топор", р.топор());
                    список.add(одна);
                }
                рубки.put(entry.getKey().toString(), (NbtElement)список);
            }
            nbt.put(РУБКИ, (NbtElement)рубки);
            NbtCompound nbtCompound = new NbtCompound();
            this.серии.forEach((кто, с) -> nbtCompound.putLong(кто.toString(), с.longValue()));
            nbt.put(СЕРИИ, (NbtElement)nbtCompound);
            return nbt;
        }

        public static Помнит load(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
            Identifier имя;
            Помнит п = new Помнит();
            NbtCompound рубки = tag.getCompound(РУБКИ);
            for (String кто : рубки.getKeys()) {
                try {
                    ArrayDeque<Рубка> мои = new ArrayDeque<Рубка>();
                    for (NbtElement т : рубки.getList(кто, 10)) {
                        NbtCompound одна = (NbtCompound)т;
                        имя = Identifier.tryParse((String)одна.getString("порода"));
                        Block порода = имя == null ? null : (Block)Registries.BLOCK.getOrEmpty(имя).orElse(null);
                        if (порода == null) continue;
                        мои.addLast(new Рубка(одна.getLong("когда"), BlockPos.fromLong((long)одна.getLong("где")), порода, одна.getInt("топор")));
                    }
                    п.рубки.put(UUID.fromString(кто), мои);
                }
                catch (IllegalArgumentException мои) {}
            }
            NbtCompound серии = tag.getCompound(СЕРИИ);
            for (String кто : серии.getKeys()) {
                try {
                    п.серии.put(UUID.fromString(кто), серии.getLong(кто));
                }
                catch (IllegalArgumentException illegalArgumentException) {}
            }
            for (String кто : tag.getKeys()) {
                try {
                    ArrayDeque<Identifier> мои = new ArrayDeque<Identifier>();
                    for (NbtElement т : tag.getList(кто, 8)) {
                        имя = Identifier.tryParse((String)т.asString());
                        if (имя == null) continue;
                        мои.addLast(имя);
                    }
                    п.породы.put(UUID.fromString(кто), мои);
                }
                catch (IllegalArgumentException illegalArgumentException) {}
            }
            return п;
        }
    }

    public record Рубка(long когда, BlockPos где, Block порода, int топор) {
    }
}

