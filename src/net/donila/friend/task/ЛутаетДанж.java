package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.box.LootrCompatibility;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.donila.friend.net.WorldAccess;
import net.donila.friend.place.Book;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Explicit bounded sweep of nearby dungeon containers, for the bound player's real loot. */
public final class ЛутаетДанж implements Task {
    static final int RANK = 13;
    private static final int RADIUS=24, HEIGHT=12, MAX_TARGETS=64, TIMEOUT=6000;
    private final List<PendingReturns.Entry> loot = new ArrayList<>();
    private final List<BlockPos> targets = new ArrayList<>();
    private final Set<BlockPos> visited = new HashSet<>();
    private final FarmApproach approach = new FarmApproach(240);
    private final Посылка route = new Посылка();
    private ServerWorld world;
    private ServerPlayerEntity recipient;
    private long revision;
    private BlockPos center, chest;
    private BlockEntity expected, otherExpected;
    private BlockPos other;
    private BlockState state, otherState;
    private int deadline, scanX, scanZ, scanMaxX, scanMaxZ, found, skipped, items;
    private boolean said, scanning, returning, finished, lidOpen;
    private int lidUntil;

    @Override public String name() { return "обыскивает данж"; }
    @Override public int rank() { return RANK; }

    private static ServerPlayerEntity player(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld world) || who.хозяин()==null) return null;
        ServerPlayerEntity p=world.getServer().getPlayerManager().getPlayer(who.хозяин());
        return p!=null && p.getWorld()==world && p.isAlive() && !p.isSpectator() && who.мой(p) ? p:null;
    }

    @Override public boolean claims(BoryaEntity who) {
        if (!who.лутатьДанж() || who.isSleeping() || who.вОбмороке() || who.злится()
                || who.плохоОтносится() || Поесть.сытость(who)<2.0) return false;
        ServerPlayerEntity target=player(who);
        // Modded dungeon metadata is not necessarily a vanilla StructureStart.
        return target!=null && who.squaredDistanceTo(target)<=24*24;
    }

    @Override public void begin(BoryaEntity who) {
        loot.clear(); targets.clear(); visited.clear(); route.сброс();
        world=(ServerWorld)who.getWorld(); recipient=player(who); revision=who.interactionRevision();
        deadline=who.age+TIMEOUT; said=false; returning=false; lidOpen=false; finished=recipient==null;
        found=skipped=items=0; chest=null; expected=null; other=null; otherExpected=null;
        if(finished) return;
        center=recipient.getBlockPos().toImmutable();
        scanX=(center.getX()-RADIUS)>>4; scanZ=(center.getZ()-RADIUS)>>4;
        scanMaxX=(center.getX()+RADIUS)>>4; scanMaxZ=(center.getZ()+RADIUS)>>4;
        scanning=true;
    }

    private boolean validRecipient(BoryaEntity who) {
        return recipient!=null && player(who)==recipient && who.interactionRevision()==revision
                && who.getWorld()==world && recipient.squaredDistanceTo(Vec3d.ofCenter(center))<=48*48;
    }

    static boolean within(BlockPos center, BlockPos pos) {
        return Math.abs(pos.getY()-center.getY())<=HEIGHT
                && center.getSquaredDistance(pos)<=RADIUS*RADIUS;
    }

    private static boolean unowned(ServerWorld world,BlockPos pos) {
        return !Placed.of(world).есть(pos) && Placed.of(world).containerOwner(pos)==null
                && Book.of(world).whose(pos)==Book.Whose.UNKNOWN;
    }

    /** Discovery is metadata-only: no access to Inventory or Lootr generation from a scan. */
    static boolean candidate(ServerWorld world,BlockPos pos) {
        if (!WorldAccess.available(world,pos)) return false;
        BlockState state=world.getBlockState(pos);
        if (LootrCompatibility.personal(state))
            return LootrCompatibility.supported(state) && unowned(world,pos);
        if (!state.isOf(Blocks.CHEST) && !state.isOf(Blocks.BARREL)) return false;
        if (!unowned(world,pos) || !(world.getBlockEntity(pos) instanceof LootableInventory inv)) return false;
        // A genuine unopened vanilla loot table is sufficient. Already opened
        // ordinary chests are considered only in the existing dungeon context.
        return inv.getLootTable()!=null || Where.вШахте(world,pos) || Structures.какая(world,pos)!=null;
    }

    /** Menu fallback for modded ruins and surface loot containers without vanilla dungeon metadata. */
    public static boolean nearbyLoot(ServerWorld world, BlockPos center) {
        for(int x=(center.getX()-RADIUS)>>4;x<=(center.getX()+RADIUS)>>4;x++)
            for(int z=(center.getZ()-RADIUS)>>4;z<=(center.getZ()+RADIUS)>>4;z++) {
                var chunk=world.getChunkManager().getWorldChunk(x,z);
                if(chunk==null) continue;
                for(BlockPos pos:chunk.getBlockEntityPositions()) {
                    if(!within(center,pos) || !WorldAccess.available(world,pos)) continue;
                    var state=world.getBlockState(pos);
                    if(LootrCompatibility.supported(state) && unowned(world,pos)) return true;
                    if((state.isOf(Blocks.CHEST)||state.isOf(Blocks.BARREL)) && unowned(world,pos)
                            && world.getBlockEntity(pos) instanceof LootableInventory inv && inv.getLootTable()!=null) return true;
                }
            }
        return false;
    }

    private void scanOneChunk() {
        var chunk=world.getChunkManager().getWorldChunk(scanX,scanZ);
        if(chunk!=null) {
            for(BlockPos pos:chunk.getBlockEntityPositions()) {
                if(!within(center,pos) || targets.contains(pos) || !candidate(world,pos)) continue;
                targets.add(pos.toImmutable());
                targets.sort(Comparator.comparingDouble(center::getSquaredDistance));
                if(targets.size()>MAX_TARGETS) targets.removeLast();
            }
        }
        if(++scanZ>scanMaxZ) {scanZ=(center.getZ()-RADIUS)>>4;scanX++;}
        if(scanX>scanMaxX) scanning=false;
    }

    private boolean permission(BoryaEntity who,BlockPos pos) {
        return candidate(world,pos) && WorldAccess.explicit(world,recipient.getUuid(),pos,WorldAccess.Action.CONTAINER)
                && WorldAccess.autonomous(who,world,pos,WorldAccess.Action.CONTAINER);
    }

    private boolean choose(BoryaEntity who) {
        targets.sort(Comparator.comparingDouble(p->who.squaredDistanceTo(Vec3d.ofCenter(p))));
        while(!targets.isEmpty()) {
            chest=targets.removeFirst();
            if(!visited.add(chest)) continue;
            if(!permission(who,chest)) {skipped++;continue;}
            state=world.getBlockState(chest); expected=world.getBlockEntity(chest);
            other=null;otherExpected=null;otherState=null;
            if(expected==null||expected.isRemoved()) {skipped++;continue;}
            if(state.getBlock() instanceof ChestBlock && state.get(Properties.CHEST_TYPE)!=ChestType.SINGLE) {
                // Lootr native chests are single personal containers; do not infer a shared double inventory.
                if(LootrCompatibility.personal(state)) {skipped++;continue;}
                other=Box.otherHalf(world,chest);
                if(other==null || !permission(who,other)) {skipped++;continue;}
                visited.add(other);otherState=world.getBlockState(other);otherExpected=world.getBlockEntity(other);
                if(otherExpected==null) {skipped++;continue;}
            }
            approach.begin(who);return true;
        }
        chest=null;return false;
    }

    private boolean same(BlockPos pos,BlockEntity entity,BlockState old) {
        return WorldAccess.available(world,pos) && entity!=null && !entity.isRemoved()
                && world.getBlockEntity(pos)==entity && world.getBlockState(pos).equals(old);
    }

    private boolean validChest(BoryaEntity who) {
        return same(chest,expected,state) && permission(who,chest)
                && (other==null || same(other,otherExpected,otherState) && permission(who,other));
    }

    private Inventory open(BoryaEntity who) {
        if(!validRecipient(who) || !validChest(who)
                || !FarmApproach.reachable(who,world,Vec3d.ofCenter(chest),chest)) return null;
        if(state.getBlock() instanceof ChestBlock && (ChestBlock.isChestBlocked(world,chest)
                || other!=null && ChestBlock.isChestBlocked(world,other))) return null;
        if(LootrCompatibility.personal(state)) {
            // Owner-scoped API only, and never cache it as an ordinary stock inventory.
            return LootrCompatibility.openForOwner(who,world,chest,expected,recipient);
        }
        if(!WorldAccess.containerAllowed(world,chest,recipient.getUuid())
                || other!=null && !WorldAccess.containerAllowed(world,other,recipient.getUuid())) return null;
        if(expected instanceof LootableInventory inv) inv.generateLoot(recipient);
        if(otherExpected instanceof LootableInventory inv) inv.generateLoot(recipient);
        return Box.authorizedAt(world,chest,recipient.getUuid());
    }

    /** Reserve only physically removed items; partial removals retain the actual count/components. */
    static int take(Inventory source,PendingReturns queue,java.util.UUID owner,int readyAt,
                    List<PendingReturns.Entry> entries) {
        int count=0;
        for(int slot=0;slot<source.size() && queue.hasRoom();slot++) {
            ItemStack stack=source.getStack(slot);
            if(stack.isEmpty()) continue;
            ItemStack removed=source.removeStack(slot,stack.getCount());
            if(removed.isEmpty()) continue;
            PendingReturns.Entry entry=queue.acceptOrderLoot(removed,owner,readyAt);
            if(entry==null) {
                // Capacity checked on the same server thread; restore if a mod callback changed it.
                ItemStack rest=Box.insert(source,removed);
                if(!rest.isEmpty()) throw new IllegalStateException("Dungeon transfer could not restore reserved stack");
                break;
            }
            entries.add(entry);count+=removed.getCount();
        }
        source.markDirty();return count;
    }

    private void closeLid() {
        if(lidOpen && chest!=null && world!=null && same(chest,expected,state)) Box.close(world,chest);
        lidOpen=false;
    }

    @Override public void tick(BoryaEntity who) {
        if(finished || !validRecipient(who)) {finished=true;return;}
        if(!said) said=Remark.сказать(who,Lines.ДАНЖ_ЛУТ,this);
        if(scanning) {scanOneChunk();return;}
        if(lidOpen) {
            if(who.age-lidUntil<0 && same(chest,expected,state)) return;
            closeLid();approach.stop(who);chest=null;return;
        }
        PendingReturns queue=who.снаряжение().returns();
        if(returning) {
            if(who.squaredDistanceTo(recipient)>16) {
                route.кТебе(who,recipient.getBlockPos(),recipient.getPos(),2.0);return;
            }
            if(route.идёт(who)) who.stop();route.сброс();
            for(var entry:loot) queue.release(who,entry);
            loot.removeIf(entry->!queue.contains(entry));
            // Full owner inventory: stop collecting, keep exact undelivered items in the persistent queue.
            if(!loot.isEmpty() || targets.isEmpty()) {finished=true;return;}
            returning=false;return;
        }
        // Keep enough capacity for a normal chest where possible. Deliver before opening another.
        if(chest==null && (!queue.hasRoom(54) && !loot.isEmpty() || !queue.hasRoom())) {
            returning=true;return;
        }
        if(chest==null && !choose(who)) {returning=true;return;}
        if(!validChest(who) || approach.expired(who)) {
            approach.stop(who);skipped++;chest=null;return;
        }
        if(!approach.ready(who,world,Vec3d.ofCenter(chest),chest,null,null)) return;
        Inventory source=open(who);
        if(source==null) {skipped++;approach.stop(who);chest=null;return;}
        who.eyes().workAction(Vec3d.ofCenter(chest),false);
        Box.open(world,chest);lidOpen=true;lidUntil=who.age+10;
        try {
            int before=items;
            items+=take(source,queue,recipient.getUuid(),deadline,loot);
            if(items>before) found++;
            // If capacity ran out mid-chest, visit the same physical container again after delivery.
            if(!queue.hasRoom() && !source.isEmpty()) {
                visited.remove(chest);if(other!=null)visited.remove(other);
                targets.add(chest);
            }
        } catch(RuntimeException failure) {closeLid();throw failure;}
        // Leave the physical lid visible briefly rather than opening/closing in one tick.
    }

    @Override public boolean done(BoryaEntity who) {
        return finished || !who.лутатьДанж() || who.age-deadline>=0 || who.isSleeping()
                || who.вОбмороке() || Поесть.сытость(who)<2.0 || !validRecipient(who);
    }

    @Override public void end(BoryaEntity who) {
        closeLid();approach.stop(who);if(route.идёт(who))who.stop();route.сброс();
        PendingReturns queue=who.снаряжение().returns();
        for(var entry:loot)queue.release(who,entry);
        if(validRecipient(who)) {
            if(items>0) who.уважить(0.5f);
            recipient.sendMessage(Text.translatable("mcfriend.dungeon.summary",items,found,skipped),true);
        }
        McFriend.LOGGER.info("Боря: данж — {} предметов, {} сундуков с лутом, {} пропущено",items,found,skipped);
        loot.clear();targets.clear();visited.clear();recipient=null;world=null;center=null;chest=null;
        expected=null;other=null;otherExpected=null;state=null;otherState=null;
        who.закончитьЛутать();
    }
}
