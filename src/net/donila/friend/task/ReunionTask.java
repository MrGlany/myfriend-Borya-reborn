package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.CatnipScene;
import net.donila.friend.item.ModItems;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;

/** Uses the existing task scheduler and physical walker, never teleports to the bait. */
public final class ReunionTask implements Task {
    private int trip=-1;
    private long retryAt;
    @Override public String name() { return "возвращение бори"; }
    @Override public String doing() { return ""; }
    @Override public int rank() { return 35; }
    @Override public boolean claims(BoryaEntity who) {
        int phase=who.reunion().phase();
        return (phase==1 || phase==2) && who.isAlive() && !who.вОбмороке() && !who.isSleeping();
    }
    @Override public void begin(BoryaEntity who) { trip=-1; retryAt=0; }
    @Override public boolean done(BoryaEntity who) { return !claims(who); }
    @Override public void tick(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld world)) return;
        if (who.reunion().phase()==2) {
            if (trip>=0 && who.trip()==trip) who.stop();
            trip=-1;
            int tick=who.reunion().sceneTick();
            who.catnipScene(this,tick);
            if (CatnipScene.showsLeaf(tick)) {
                if (who.shownOffhand().isEmpty()) who.showOffhand(this,new ItemStack(ModItems.CATNIP));
            } else who.clearOffhand(this);
            if (CatnipScene.chewing(tick) && tick%9==0)
                world.playSound(null,who.getX(),who.getY(),who.getZ(),SoundEvents.ENTITY_GENERIC_EAT,net.minecraft.sound.SoundCategory.NEUTRAL,0.6f,1.1f);
            if (CatnipScene.bite(tick)) {
                var satiety=who.meters().get("сытость");
                if (satiety!=null) satiety.add(3.0);
                who.catnipEnjoyed();
            }
            who.reunion().chew();
            return;
        }
        var owner=world.getServer().getPlayerManager().getPlayer(who.хозяин());
        if (owner==null || owner.getWorld()!=world || who.reunion().bait()==null) return;
        if (!(world.getEntity(who.reunion().bait()) instanceof ItemEntity item) || !Уход.validBait(item,owner.getUuid())) {
            Уход.cancelReturn(who);
            return;
        }
        if (who.squaredDistanceTo(item)<=2.25 && who.canSee(item)) {
            if (owner.squaredDistanceTo(item)<9) {
                if (trip>=0 && who.trip()==trip) who.stop();
                trip=-1;
                return;
            }
            if (Уход.acceptBait(who,owner,item)) {
                if (trip>=0 && who.trip()==trip) who.stop();
                trip=-1;
            }
            return;
        }
        if (world.getTime()<retryAt || trip>=0 && who.trip()==trip && who.цельХода()!=null) return;
        BlockPos target=item.getBlockPos();
        var from=who.getPos();
        var delta=item.getPos().subtract(from);
        double length=delta.lengthSquared();
        if (length>36) {
            double t=owner.getPos().subtract(from).dotProduct(delta)/length;
            if (t>0 && t<0.9 && from.add(delta.multiply(t)).squaredDistanceTo(owner.getPos())<25) {
                double d=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
                if (d>1) target=BlockPos.ofFloored(owner.getX()-delta.z/d*6,owner.getY(),owner.getZ()+delta.x/d*6);
            }
        }
        retryAt=world.getTime()+40;
        if (who.WalkTo(target)) trip=who.trip();
    }
    @Override public void end(BoryaEntity who) {
        if (trip>=0 && who.trip()==trip) who.stop();
        trip=-1;
        who.clearCatnipScene(this);
        who.clearOffhand(this);
    }
}
