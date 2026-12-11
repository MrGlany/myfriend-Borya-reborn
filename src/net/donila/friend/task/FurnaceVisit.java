package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** A furnace may change LIT state but may not silently change identity or dimension. */
final class FurnaceVisit {
    private final ServerWorld world;
    private final BlockPos pos;
    private final AbstractFurnaceBlockEntity furnace;
    private final boolean food;
    private BoryaEntity visitor;
    private long revision;

    private FurnaceVisit(ServerWorld world, BlockPos pos, AbstractFurnaceBlockEntity furnace, boolean food) {
        this.world = world;
        this.pos = pos.toImmutable();
        this.furnace = furnace;
        this.food = food;
    }

    static FurnaceVisit open(ServerWorld world, BlockPos pos, boolean food) {
        if (pos == null) return null;
        AbstractFurnaceBlockEntity furnace = food ? Печка.тутЕда(world, pos) : Печка.тут(world, pos);
        return furnace == null || furnace.isRemoved() ? null : new FurnaceVisit(world, pos, furnace, food);
    }

    boolean inspectFree(BoryaEntity who) {
        if(resolve(who,true)==null)return false;
        who.eyes().workAction(Vec3d.ofCenter(pos),false);
        boolean free=food?Печка.свободнаЕда(world,pos):Печка.свободна(world,pos);
        if(!free)who.tasks().chestKnowledge().furnaceBusy(who,world,pos);
        return free;
    }

    AbstractFurnaceBlockEntity resolve(BoryaEntity who, boolean requireNear) {
        if(visitor==null){visitor=who;revision=who.interactionRevision();}
        if (visitor!=who || revision!=who.interactionRevision() || !who.isAlive() || who.getWorld() != world || furnace.isRemoved()
                || requireNear && !FarmApproach.reachable(who,world,Vec3d.ofCenter(pos),pos)) return null;
        AbstractFurnaceBlockEntity current = food ? Печка.тутЕда(world, pos) : Печка.тут(world, pos);
        return current == furnace && net.donila.friend.net.WorldAccess.autonomous(who, world, pos, net.donila.friend.net.WorldAccess.Action.CONTAINER)
                && net.donila.friend.net.WorldAccess.containerAllowed(world, pos, who.хозяин()) ? furnace : null;
    }
}
