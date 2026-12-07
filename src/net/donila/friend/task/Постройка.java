/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Постройка {
    static final int ПОМНИТ = 512;
    private final List<BlockPos> блоки = new ArrayList<BlockPos>();
    private final WorkBlockMemory confirmed = new WorkBlockMemory();

    public void положил(net.minecraft.server.world.ServerWorld world, BlockPos pos) {
        положил(pos);
        confirmed.record(world, pos);
    }

    boolean matches(net.minecraft.server.world.ServerWorld world, BlockPos pos) {
        return confirmed.matches(world, pos);
    }

    public void положил(BlockPos где) {
        this.блоки.remove(где);
        this.блоки.add(где.toImmutable());
        while (this.блоки.size() > 512) {
            confirmed.forget(this.блоки.remove(0));
        }
    }

    public List<BlockPos> блоки() {
        return Collections.unmodifiableList(this.блоки);
    }

    void забыть(BlockPos где) {
        this.блоки.remove(где);
        confirmed.forget(где);
    }

    static boolean стоит(World мир, BlockPos где) {
        BlockState s = мир.getBlockState(где);
        return s.isOf(Blocks.COBBLESTONE) || s.isOf(Blocks.DIRT);
    }

    public void save(NbtCompound tag) {
        long[] всё = new long[this.блоки.size()];
        for (int i = 0; i < всё.length; ++i) {
            всё[i] = this.блоки.get(i).asLong();
        }
        tag.putLongArray("Постройка", всё);
        tag.put("WorkBlocksV2", confirmed.save());
    }

    public void load(NbtCompound tag) {
        this.блоки.clear();
        confirmed.load(tag.getCompound("WorkBlocksV2"));
        long[] saved = tag.getLongArray("Постройка");
        for (int i = Math.max(0, saved.length - ПОМНИТ); i < saved.length; i++) {
            this.блоки.add(BlockPos.fromLong(saved[i]));
        }
    }
}

