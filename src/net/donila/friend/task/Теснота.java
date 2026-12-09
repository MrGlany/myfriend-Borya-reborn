/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.diary.Where;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class Теснота {
    static final int ПРОХОДОВ = 3;
    static final int ПОТОЛОК = 4;
    static final int СТАЛАКТИТ_ВЫШЕ = 12;

    private Теснота() {
    }

    public static boolean узко(World мир, BlockPos ноги) {
        int проходов = 0;
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                BlockPos к;
                if (dx == 0 && dz == 0 || !Terrain.passable((BlockView)мир, к = ноги.add(dx, 0, dz)) || !Terrain.passable((BlockView)мир, к.up()) || ++проходов <= 3) continue;
                return false;
            }
        }
        for (int h = 2; h <= 4; ++h) {
            if (Terrain.passable((BlockView)мир, ноги.up(h))) continue;
            return true;
        }
        return false;
    }

    public static boolean подСталактитом(World мир, BlockPos ноги) {
        for (int h = 2; h <= 12; ++h) {
            BlockState что = мир.getBlockState(ноги.up(h));
            if (что.isAir()) continue;
            return что.isOf(Blocks.POINTED_DRIPSTONE) && что.get(PointedDripstoneBlock.VERTICAL_DIRECTION) == Direction.DOWN;
        }
        return false;
    }

    public static boolean подЗемлёй(World мир, BlockPos ноги) {
        ServerWorld сервер;
        if (!OpenSkills.шахта()) {
            return false;
        }
        return мир instanceof ServerWorld && Where.подЗемлёй(сервер = (ServerWorld)мир, ноги);
    }
}

