package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Per-companion short-term observations. Selection never reads live slots at a distance. */
public final class ChestKnowledge {
    private static final long FRESH = 1200L;
    private static final int LIMIT = 64;
    private record Seen(long at, BlockEntity entity, BlockPos other, BlockEntity otherEntity, List<ItemStack> slots) {}
    private final LinkedHashMap<BlockPos,Seen> seen = new LinkedHashMap<>();
    private final LinkedHashMap<BlockPos,Long> refused=new LinkedHashMap<>();
    private record Busy(long until, BlockEntity entity) {}
    private final LinkedHashMap<BlockPos,Busy> busyFurnaces = new LinkedHashMap<>();
    private record Origin(ItemStack stack, BlockPos pos, BlockEntity entity, long at) {}
    private final List<Origin> origins=new ArrayList<>();
    private ServerWorld world;
    private long revision = -1;

    private void scope(BoryaEntity who, ServerWorld current) {
        if (world != current || revision != who.interactionRevision()) {
            seen.clear(); refused.clear(); busyFurnaces.clear(); origins.clear(); world=current; revision=who.interactionRevision();
        }
    }

    public static void invalidate(BoryaEntity who,BlockPos pos){who.tasks().chestKnowledge().invalidate(pos);}
    private void invalidate(BlockPos pos){
        seen.remove(pos);seen.values().removeIf(note->pos.equals(note.other));
        refused.remove(pos);origins.removeIf(o->pos.equals(o.pos));
    }
    boolean mayRetry(BoryaEntity who,ServerWorld current,BlockPos pos){
        scope(who,current);
        Long until=refused.get(pos);
        if(until==null)return true;
        if(current.getTime()>=until){refused.remove(pos);return true;}
        return false;
    }

    void refused(BoryaEntity who,ServerWorld current,BlockPos pos){
        scope(who,current);
        refused.put(pos.toImmutable(),current.getTime()+200);
        while(refused.size()>LIMIT)refused.remove(refused.keySet().iterator().next());
    }

    void furnaceBusy(BoryaEntity who, ServerWorld current, BlockPos pos) {
        scope(who,current);
        if (!FarmApproach.reachable(who,current,net.minecraft.util.math.Vec3d.ofCenter(pos),pos)) return;
        var entity=current.getBlockEntity(pos);
        if(entity==null)return;
        busyFurnaces.put(pos.toImmutable(),new Busy(current.getTime()+600,entity));
        while(busyFurnaces.size()>32)busyFurnaces.remove(busyFurnaces.keySet().iterator().next());
    }

    boolean furnacePossible(BoryaEntity who,ServerWorld current,BlockPos pos) {
        scope(who,current);
        var note=busyFurnaces.get(pos);
        if(note==null)return true;
        if(current.getTime()>=note.until || note.entity.isRemoved() || current.getBlockEntity(pos)!=note.entity) {
            busyFurnaces.remove(pos);return true;
        }
        return false;
    }

    void remember(BoryaEntity who, ServerWorld current, BlockPos pos, Inventory inventory) {
        scope(who,current);
        if (who.getWorld()!=current || inventory==null) return;
        var entity=current.getBlockEntity(pos);
        if (entity==null || entity.isRemoved()) return;
        var other=Box.otherHalf(current,pos);
        var otherEntity=other==null?null:current.getBlockEntity(other);
        List<ItemStack> copy=new ArrayList<>(inventory.size());
        for(int i=0;i<inventory.size();i++) copy.add(inventory.getStack(i).copy());
        var note=new Seen(current.getTime(),entity,other,otherEntity,List.copyOf(copy));
        seen.remove(pos);
        seen.put(pos.toImmutable(),note);
        if(other!=null && otherEntity!=null) {
            seen.remove(other);
            seen.put(other.toImmutable(),new Seen(note.at,otherEntity,pos.toImmutable(),entity,note.slots));
        }
        while(seen.size()>LIMIT) seen.remove(seen.keySet().iterator().next());
    }

    Inventory known(BoryaEntity who, ServerWorld current, BlockPos pos) {
        scope(who,current);
        Seen note=seen.get(pos);
        if(note==null) return null;
        if(!BehaviorMining.canChange(current,pos) || current.getTime()<note.at || current.getTime()-note.at>FRESH
                || note.entity.isRemoved() || current.getBlockEntity(pos)!=note.entity
                || !java.util.Objects.equals(Box.otherHalf(current,pos),note.other)
                || note.other!=null && (!BehaviorMining.canChange(current,note.other)
                        || note.otherEntity==null || note.otherEntity.isRemoved()
                        || current.getBlockEntity(note.other)!=note.otherEntity)
                || (Box.autonomousAt(who,current,pos)==null && !SophisticatedStock.candidate(who,current,pos))) {
            seen.remove(pos); return null;
        }
        var copy=new SimpleInventory(note.slots.size());
        for(int i=0;i<note.slots.size();i++) copy.setStack(i,note.slots.get(i).copy());
        return copy;
    }

    void rememberOrigin(BoryaEntity who,ServerWorld current,BlockPos pos,ItemStack stack){
        scope(who,current);var entity=current.getBlockEntity(pos);if(entity==null)return;
        origins.removeIf(o->ItemStack.areItemsAndComponentsEqual(o.stack,stack));
        origins.add(new Origin(stack.copyWithCount(1),pos.toImmutable(),entity,current.getTime()));
        while(origins.size()>LIMIT)origins.removeFirst();
    }
    BlockPos origin(BoryaEntity who,ServerWorld current,ItemStack stack){
        scope(who,current);
        origins.removeIf(o->current.getTime()<o.at||current.getTime()-o.at>12000||o.entity.isRemoved());
        for(Origin o:origins)if(ItemStack.areItemsAndComponentsEqual(o.stack,stack)&&known(who,current,o.pos)!=null&&current.getBlockEntity(o.pos)==o.entity)return o.pos;
        return null;
    }

    static Inventory remembered(BoryaEntity who, ServerWorld world, BlockPos pos) {
        return who.tasks().chestKnowledge().known(who,world,pos);
    }

    static boolean possible(BoryaEntity who, ServerWorld world, BlockPos pos, Predicate<ItemStack> need) {
        if((Box.autonomousAt(who,world,pos)==null && !SophisticatedStock.candidate(who,world,pos))) return false; // permissions and identity only
        Inventory known=remembered(who,world,pos);
        return known==null || Box.has(known,need);
    }

    static List<BlockPos> candidates(BoryaEntity who, ServerWorld world, List<BlockPos> positions, Predicate<ItemStack> need) {
        return positions.stream().filter(p->possible(who,world,p,need))
                .sorted(java.util.Comparator.comparingInt(p->remembered(who,world,p)==null?1:0)).toList();
    }
}
