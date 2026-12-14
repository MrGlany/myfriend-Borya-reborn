package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.drop.Drops;
import net.donila.friend.task.Цветы;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

/** Persistent, owner-bound reunion stages. The approach is provisional until the bait is reached. */
public final class ReunionMemory {
    private int phase, remaining, giftCooldown;
    private UUID bait, boundOwner;
    private boolean noticed, apologyQueued;
    public int phase() { return phase; }
    public UUID bait() { return bait; }
    public boolean restricted() { return phase!=0; }
    void begin(UUID item, UUID owner) { phase=1; remaining=1800; bait=item; boundOwner=owner; noticed=false; apologyQueued=false; giftCooldown=0; }
    public void reached() { if (phase==1) { phase=2; remaining=CatnipScene.DURATION; bait=null; } }
    public int sceneTick() { return phase==2 ? CatnipScene.DURATION-remaining+1 : 0; }
    public void chew() { if (phase==2 && --remaining<=0) { phase=apologyQueued?4:3; remaining=apologyQueued?6000:0; } }
    private static ServerPlayerEntity owner(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld world) || who.хозяин()==null) return null;
        var p=world.getServer().getPlayerManager().getPlayer(who.хозяин());
        return p!=null && p.isAlive() && !p.isSpectator() && p.getWorld()==world ? p:null;
    }
    public boolean canApologize(BoryaEntity who, ServerPlayerEntity player) {
        return (phase==3 || phase==2 && !apologyQueued) && noticed && player==owner(who) && who.isAlive()
                && !who.вОбмороке() && !who.isSleeping() && who.squaredDistanceTo(player)<=36;
    }
    public boolean apologize(BoryaEntity who, ServerPlayerEntity player) {
        if (!canApologize(who,player)) return false;
        if (phase==2) apologyQueued=true;
        else { phase=4; remaining=6000; }
        giftCooldown=0;
        who.reunionForgive(1.0f);
        who.reunionSay("mcfriend.reunion.apology_line");
        return true;
    }
    void tick(BoryaEntity who) {
        if (phase==0) return;
        if (boundOwner==null || !boundOwner.equals(who.хозяин())) {
            if (phase==1) net.donila.friend.task.Уход.cancelReturn(who);
            else { phase=0; who.reunionClearAnger(); }
            return;
        }
        if (phase==1) {
            if (--remaining<=0) net.donila.friend.task.Уход.cancelReturn(who);
            return;
        }
        var p=owner(who);
        if (phase==2 || phase==3) {
            if (!noticed && p!=null && who.squaredDistanceTo(p)<=36 && who.isAlive() && !who.вОбмороке()) {
                noticed=true;
                who.reunionAnger();
                who.reunionSay("mcfriend.reunion.angry_line");
                p.sendMessage(Text.translatable("mcfriend.reunion.apology_hint"),true);
            }
            if (noticed && who.age%20==0) who.reunionAnger();
            return;
        }
        if (giftCooldown>0) giftCooldown--;
        if (p==null || who.squaredDistanceTo(p)>32*32 || who.вОбмороке()) return;
        if (who.age%20==0) who.reunionAnger();
        if (--remaining<=0) {
            phase=0; noticed=false;
            who.reunionForgive(4.0f);
            who.reunionClearAnger();
            who.reunionSay("mcfriend.reunion.forgiven");
        }
    }
    void gift(BoryaEntity who,Drops.Taken taken) {
        if (phase!=4 || giftCooldown>0 || taken.from()!=owner(who) || taken.from()==null) return;
        if (Цветы.вид(taken.what())==null && taken.what().get(DataComponentTypes.FOOD)==null) return;
        giftCooldown=600;
        remaining=Math.max(1,remaining-1200);
        who.reunionForgive(0.5f);
        taken.from().sendMessage(Text.translatable("mcfriend.reunion.gift"),true);
    }
    void read(NbtCompound nbt) {
        phase=Math.max(0,Math.min(4,nbt.getInt("ReunionPhaseV1")));
        int max=phase==1?1800:phase==2?CatnipScene.DURATION:phase==4?6000:0;
        remaining=Math.max(phase==1||phase==2||phase==4?1:0,Math.min(max,nbt.getInt("ReunionRemainingV1")));
        bait=nbt.containsUuid("ReunionBaitV1")?nbt.getUuid("ReunionBaitV1"):null;
        if (phase==1 && bait==null) remaining=1;
        noticed=nbt.getBoolean("ReunionNoticedV1");
        apologyQueued=nbt.getBoolean("ReunionApologyV1");
        boundOwner=nbt.containsUuid("ReunionOwnerV1")?nbt.getUuid("ReunionOwnerV1"):null;
        giftCooldown=Math.max(0,Math.min(600,nbt.getInt("ReunionGiftCooldownV1")));
    }
    void write(NbtCompound nbt) {
        if (phase==0) return;
        nbt.putInt("ReunionPhaseV1",phase);
        nbt.putInt("ReunionRemainingV1",remaining);
        nbt.putBoolean("ReunionNoticedV1",noticed);
        nbt.putBoolean("ReunionApologyV1",apologyQueued);
        if (boundOwner!=null) nbt.putUuid("ReunionOwnerV1",boundOwner);
        nbt.putInt("ReunionGiftCooldownV1",giftCooldown);
        if (bait!=null) nbt.putUuid("ReunionBaitV1",bait);
    }
}
