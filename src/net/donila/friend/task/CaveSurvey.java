package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

/** Loaded-only local cave landmark survey, amortized over several server ticks. */
final class CaveSurvey {
    static final int RADIUS = 10, CELLS_PER_TICK = 512;
    private static final List<BlockPos> OFFSETS = offsets();
    enum Kind { SPAWNER, RAIL, SUPPORT, WEB, BOOKS, FRAME, SHRIEKER, TRIAL, VAULT, CRYSTAL, AMETHYST, BONE, OBSIDIAN, SCULK, MOSS, HALL }
    private final RegistryKey<World> dimension;
    private final BlockPos center;
    private final EnumMap<Kind, List<BlockPos>> found = new EnumMap<>(Kind.class);
    private int cursor;
    private final List<BlockPos> dripstone=new ArrayList<>(), lush=new ArrayList<>();

    CaveSurvey(ServerWorld world, BlockPos center) {
        this.dimension = world.getRegistryKey();
        this.center = center.toImmutable();
        for (Kind kind : Kind.values()) found.put(kind, new ArrayList<>());
    }

    private static List<BlockPos> offsets() {
        List<BlockPos> result = new ArrayList<>();
        for (int x = -RADIUS; x <= RADIUS; x++) for (int y = -RADIUS; y <= RADIUS; y++)
            for (int z = -RADIUS; z <= RADIUS; z++) if (x*x+y*y+z*z <= RADIUS*RADIUS) result.add(new BlockPos(x,y,z));
        return List.copyOf(result);
    }

    boolean matches(ServerWorld world, BlockPos now) {
        return dimension.equals(world.getRegistryKey()) && center.getSquaredDistance(now) <= 36.0;
    }

    boolean advance(ServerWorld world) {
        if (!dimension.equals(world.getRegistryKey())) throw new IllegalStateException("Cave survey dimension changed");
        BlockPos.Mutable at = new BlockPos.Mutable();
        int limit = Math.min(OFFSETS.size(), cursor + CELLS_PER_TICK);
        for (; cursor < limit; cursor++) {
            BlockPos offset = OFFSETS.get(cursor);
            at.set(center.getX()+offset.getX(), center.getY()+offset.getY(), center.getZ()+offset.getZ());
            if (at.getY() < world.getBottomY() || at.getY() >= world.getTopY()) continue;
            WorldChunk chunk = world.getChunkManager().getWorldChunk(at.getX() >> 4, at.getZ() >> 4);
            if (chunk == null) continue;
            BlockState state=chunk.getBlockState(at);
            if(Разглядывает.сталактит(state))dripstone.add(at.toImmutable());
            if(Разглядывает.цветёт(state))lush.add(at.toImmutable());
            Kind kind = classify(state);
            if (kind != null) found.get(kind).add(at.toImmutable());
        }
        return cursor == OFFSETS.size();
    }

    List<BlockPos> caveDecor(boolean drip) {
        if(cursor!=OFFSETS.size())throw new IllegalStateException("Cave survey incomplete");
        return List.copyOf(drip?dripstone:lush);
    }

    BlockPos center() { return center; }
    int visited() { return cursor; }
    static int volume() { return OFFSETS.size(); }

    Постройки.Обзор result(Vec3d eye) {
        if (cursor != OFFSETS.size()) throw new IllegalStateException("Cave survey incomplete");
        Comparator<BlockPos> nearest = Comparator.comparingDouble(p -> Vec3d.ofCenter(p).squaredDistanceTo(eye));
        for (List<BlockPos> positions : found.values()) positions.sort(nearest);
        return new Постройки.Обзор(list(Kind.SPAWNER), list(Kind.RAIL), list(Kind.SUPPORT), list(Kind.WEB),
                list(Kind.BOOKS), list(Kind.FRAME), list(Kind.SHRIEKER), list(Kind.TRIAL), list(Kind.VAULT),
                list(Kind.CRYSTAL), list(Kind.AMETHYST), list(Kind.BONE), list(Kind.OBSIDIAN), list(Kind.SCULK),
                list(Kind.MOSS), list(Kind.HALL));
    }

    private List<BlockPos> list(Kind kind) { return List.copyOf(found.get(kind)); }

    static Kind classify(BlockState state) {
        if (state.isAir()) return null;
        if (state.isOf(Blocks.SPAWNER)) return Kind.SPAWNER;
        if (state.isIn(BlockTags.RAILS)) return Kind.RAIL;
        if (state.isIn(BlockTags.WOODEN_FENCES)) return Kind.SUPPORT;
        if (state.isOf(Blocks.COBWEB)) return Kind.WEB;
        if (state.isOf(Blocks.BOOKSHELF)) return Kind.BOOKS;
        if (state.isOf(Blocks.END_PORTAL_FRAME)) return Kind.FRAME;
        if (state.isOf(Blocks.SCULK_SHRIEKER)) return Kind.SHRIEKER;
        if (state.isOf(Blocks.TRIAL_SPAWNER)) return Kind.TRIAL;
        if (state.isOf(Blocks.VAULT)) return Kind.VAULT;
        if (Постройки.кристалл(state)) return Kind.CRYSTAL;
        if (state.isOf(Blocks.AMETHYST_BLOCK) || state.isOf(Blocks.BUDDING_AMETHYST)) return Kind.AMETHYST;
        if (state.isOf(Blocks.BONE_BLOCK)) return Kind.BONE;
        if (state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.CRYING_OBSIDIAN)) return Kind.OBSIDIAN;
        if (state.isOf(Blocks.SCULK) || state.isOf(Blocks.SCULK_SENSOR) || state.isOf(Blocks.SCULK_CATALYST)
                || state.isOf(Blocks.SCULK_VEIN)) return Kind.SCULK;
        if (state.isOf(Blocks.MOSSY_COBBLESTONE)) return Kind.MOSS;
        if (state.isOf(Blocks.DECORATED_POT) || state.isOf(Blocks.WAXED_COPPER_BULB)
                || state.isOf(Blocks.WAXED_OXIDIZED_COPPER_BULB) || state.isOf(Blocks.WAXED_CHISELED_COPPER)
                || state.isOf(Blocks.CHISELED_TUFF) || state.isOf(Blocks.CHISELED_TUFF_BRICKS)) return Kind.HALL;
        return null;
    }
}
