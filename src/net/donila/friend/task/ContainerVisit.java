package net.donila.friend.task;

import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** A delayed interaction must still refer to the same container, including both chest halves. */
final class ContainerVisit {
    private final ServerWorld world;
    private final BlockPos pos;
    private final BlockState state;
    private final BlockEntity entity;
    private final BlockPos other;
    private final BlockState otherState;
    private final BlockEntity otherEntity;
    private boolean opened;

    private ContainerVisit(ServerWorld world, BlockPos pos, BlockState state, BlockEntity entity,
                           BlockPos other, BlockState otherState, BlockEntity otherEntity) {
        this.world = world;
        this.pos = pos.toImmutable();
        this.state = state;
        this.entity = entity;
        this.other = other;
        this.otherState = otherState;
        this.otherEntity = otherEntity;
    }

    static ContainerVisit open(ServerWorld world, BlockPos pos, BoryaEntity who) {
        ContainerVisit visit = capture(world, pos, who);
        return visit != null && visit.open(who) ? visit : null;
    }

    static ContainerVisit capture(ServerWorld world, BlockPos pos, BoryaEntity who) {
        if (Box.autonomousAt(who, world, pos) == null) return null;
        BlockState state = world.getBlockState(pos);
        BlockEntity entity = world.getBlockEntity(pos);
        if (entity == null || entity.isRemoved()) return null;
        BlockPos other = null;
        BlockState otherState = null;
        BlockEntity otherEntity = null;
        if (state.getBlock() instanceof ChestBlock && state.get(Properties.CHEST_TYPE) != ChestType.SINGLE) {
            other = pos.offset(ChestBlock.getFacing(state));
            if (!BehaviorMining.canChange(world, other)) return null;
            otherState = world.getBlockState(other);
            otherEntity = world.getBlockEntity(other);
            if (otherEntity == null || otherEntity.isRemoved()) return null;
        }
        if (Box.at(world, pos) == null) return null;
        return new ContainerVisit(world, pos, state, entity, other, otherState, otherEntity);
    }

    private boolean same(BlockPos at, BlockState expected, BlockEntity original) {
        return BehaviorMining.canChange(world, at) && !original.isRemoved()
                && world.getBlockState(at).equals(expected) && world.getBlockEntity(at) == original;
    }

    private boolean intact() {
        return same(pos, state, entity) && (other == null || same(other, otherState, otherEntity));
    }

    boolean open(BoryaEntity who) {
        if (inventory(who) == null) return false;
        Box.open(world, pos);
        opened = true;
        return true;
    }

    Inventory inventory(BoryaEntity who) {
        if (who.getWorld() != world || !who.isAlive() || who.getPos().squaredDistanceTo(Vec3d.ofCenter(pos)) > 16.0
                || !intact()) return null;
        return Box.autonomousAt(who, world, pos);
    }

    void close() {
        if (opened && intact()) Box.close(world, pos);
        opened = false;
    }
}
