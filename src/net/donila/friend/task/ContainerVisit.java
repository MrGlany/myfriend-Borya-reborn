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
    private SophisticatedStock mod;
    private boolean transferAttempted, transferred;
    private BoryaEntity visitor;
    private long revision;
    private java.util.function.Supplier<Inventory> authorized;
    private java.util.List<net.minecraft.item.ItemStack> bagBefore, stockBefore;
    BlockPos position(){return pos;}

    private static java.util.List<net.minecraft.item.ItemStack> copy(Inventory inv){
        var list=new java.util.ArrayList<net.minecraft.item.ItemStack>();
        for(int i=0;i<inv.size();i++)if(!inv.getStack(i).isEmpty())list.add(inv.getStack(i).copy());
        return list;
    }
    private void startOrigin(BoryaEntity who,Inventory inv){
        if(inv==null||authorized!=null||who.дом().дом()==null||!net.donila.friend.home.BoryaBed.вДоме(who.дом().дом(),pos))return;
        bagBefore=copy(who.bag());stockBefore=copy(inv);
    }
    private static long count(java.util.List<net.minecraft.item.ItemStack> list,net.minecraft.item.ItemStack sample){
        return list.stream().filter(s->net.minecraft.item.ItemStack.areItemsAndComponentsEqual(s,sample)).mapToLong(net.minecraft.item.ItemStack::getCount).sum();
    }
    private void finishOrigin(Inventory inv){
        if(inv!=null&&bagBefore!=null&&stockBefore!=null){
            var after=copy(visitor.bag());var stockAfter=copy(inv);
            for(var stack:after)if(count(after,stack)>count(bagBefore,stack)&&count(stockBefore,stack)>count(stockAfter,stack))
                visitor.tasks().chestKnowledge().rememberOrigin(visitor,world,pos,stack);
        }
        bagBefore=null;stockBefore=null;
    }
    int depositBag(BoryaEntity who,int slot,int limit){
        if(limit<=0)return 0;
        if(modded())return (int)deposit(who,slot,limit);
        Inventory inv=inventory(who);if(inv==null)return 0;
        var stack=who.bag().getStack(slot);int n=Math.min(limit,stack.getCount());if(n<=0)return 0;
        int moved=n-Box.insert(inv,stack.copyWithCount(n)).getCount();
        if(moved>0){stack.decrement(moved);if(stack.isEmpty())who.bag().setStack(slot,net.minecraft.item.ItemStack.EMPTY);who.bag().markDirty();}
        return moved;
    }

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

    static ContainerVisit captureHome(ServerWorld world,BlockPos pos,BoryaEntity who) {
        if(!net.donila.friend.net.WorldAccess.available(world,pos))return null;
        if(!SophisticatedStock.nativeBlock(world.getBlockState(pos)))return capture(world,pos,who);
        if(!SophisticatedStock.candidate(who,world,pos))return null;
        var stock=new SophisticatedStock();
        if(!stock.capture(who,world,pos))return null;
        var visit=new ContainerVisit(world,pos,world.getBlockState(pos),world.getBlockEntity(pos),null,null,null);
        visit.visitor=who;visit.revision=who.interactionRevision();visit.mod=stock;
        return visit;
    }

    static ContainerVisit openHome(ServerWorld world,BlockPos pos,BoryaEntity who) {
        var visit=captureHome(world,pos,who);
        return visit!=null && visit.open(who)?visit:null;
    }

    boolean modded(){return mod!=null;}

    long take(BoryaEntity who,java.util.function.Predicate<net.minecraft.item.ItemStack> wanted,int limit) {
        if(!opened||mod==null||who!=visitor||limit<=0)return 0;
        transferAttempted=true;long moved=mod.take(who,world,wanted,limit);transferred|=moved>0;return moved;
    }

    long deposit(BoryaEntity who,int slot,int limit) {
        if(!opened||mod==null||who!=visitor||limit<=0)return 0;
        transferAttempted=true;long moved=mod.deposit(who,world,slot,limit);transferred|=moved>0;return moved;
    }

    int moveFromBag(BoryaEntity who,java.util.function.Predicate<net.minecraft.item.ItemStack> wanted,int limit) {
        if(limit<=0)return 0;
        if(!modded()){Inventory inv=inventory(who);return inv==null?0:Box.move(who.bag(),inv,wanted,limit);}
        int moved=0;
        for(int i=0;i<who.bag().size() && moved<limit;i++){
            var stack=who.bag().getStack(i);
            if(!stack.isEmpty()&&wanted.test(stack))moved+=(int)deposit(who,i,Math.min(stack.getCount(),limit-moved));
        }
        return moved;
    }

    int moveToBag(BoryaEntity who,java.util.function.Predicate<net.minecraft.item.ItemStack> wanted,int limit) {
        if(limit<=0)return 0;
        if(modded())return (int)take(who,wanted,limit);
        Inventory inv=inventory(who);return inv==null?0:Box.move(inv,who.bag(),wanted,limit);
    }

    Inventory observation(BoryaEntity who) {
        if(mod==null)return inventory(who);
        if(!opened||who!=visitor)return null;
        Inventory snapshot=mod.snapshot(who,world);
        if(snapshot!=null)who.tasks().chestKnowledge().remember(who,world,pos,snapshot);
        return snapshot;
    }

    static ContainerVisit capture(ServerWorld world, BlockPos pos, BoryaEntity who) {
        return capture(world,pos,who,null);
    }

    static ContainerVisit capture(ServerWorld world, BlockPos pos, BoryaEntity who, java.util.function.Supplier<Inventory> authorized) {
        if ((authorized == null ? Box.autonomousAt(who, world, pos) : authorized.get()) == null) return null;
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
        var visit=new ContainerVisit(world, pos, state, entity, other, otherState, otherEntity);
        visit.visitor=who;
        visit.revision=who.interactionRevision();
        visit.authorized=authorized;
        return visit;
    }

    private boolean same(BlockPos at, BlockState expected, BlockEntity original) {
        return BehaviorMining.canChange(world, at) && !original.isRemoved()
                && world.getBlockState(at).equals(expected) && world.getBlockEntity(at) == original;
    }

    private boolean intact() {
        return same(pos, state, entity) && (other == null || same(other, otherState, otherEntity));
    }

    boolean open(BoryaEntity who) {
        if(!net.donila.friend.home.StockAccess.routePermitted(world,pos,who.хозяин()))return false;
        if (mod!=null) {
            if(who!=visitor)return false;
            Inventory before=mod.snapshot(who,world);if(before==null)return false;
            net.donila.friend.home.StockAccess.observed(who,world,pos);
            startOrigin(who,before);
            who.eyes().workAction(Vec3d.ofCenter(pos),false);mod.visualize(who,world);opened=true;return true;
        }
        Inventory before=resolve(who);if(before==null)return false;
        net.donila.friend.home.StockAccess.observed(who,world,pos);
        startOrigin(who,before);
        who.eyes().workAction(Vec3d.ofCenter(pos), false);
        Box.open(world, pos);
        opened = true;
        return true;
    }

    private Inventory resolve(BoryaEntity who) {
        if (who != visitor || who.interactionRevision()!=revision || who.getWorld() != world || !who.isAlive()
                || !FarmApproach.reachable(who,world,Vec3d.ofCenter(pos),pos) || !intact()
                || !net.donila.friend.home.StockAccess.routePermitted(world,pos,who.хозяин())) return null;
        return authorized == null ? Box.autonomousAt(who, world, pos) : authorized.get();
    }

    Inventory inventory(BoryaEntity who) {
        Inventory inv = opened && mod==null ? resolve(who) : null;
        if(inv!=null) { who.eyes().workAction(Vec3d.ofCenter(pos), false); who.tasks().chestKnowledge().remember(who,world,pos,inv); }
        return inv;
    }

    void close() {
        if(mod!=null){
            if(opened){
                Inventory after=observation(visitor);finishOrigin(after);
                if(after!=null && transferAttempted&&!transferred)
                    visitor.tasks().chestKnowledge().refused(visitor,world,pos);
            }
            opened=false;return;
        }
        if (opened && intact()) {
            Inventory inv=resolve(visitor);
            finishOrigin(inv);
            if(inv!=null) visitor.tasks().chestKnowledge().remember(visitor,world,pos,inv);
            Box.close(world, pos);
        }
        opened = false;
    }
}
