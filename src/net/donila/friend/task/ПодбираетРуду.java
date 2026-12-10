/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.drop.Drops;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Task;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Посылка;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;

public final class ПодбираетРуду
implements Task {
    static final int RANK = 11;
    static final int ДОЛЬШЕ = 300;
    private ItemEntity что;
    private java.util.UUID recipient;
    private long revision;
    private net.minecraft.world.World sessionWorld;

    java.util.UUID recipient() { return recipient; }
    boolean matchesPickup(java.util.UUID entityId) { return что != null && что.getUuid().equals(entityId); }
    private int с;
    private final Посылка посылка = new Посылка();

    @Override
    public String name() {
        return "подбирает твою руду";
    }

    @Override
    public String doing() {
        return "идёт за рудой";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.идтиК() != null || !FollowMovement.mayStartOre(who)) return false;
        if (who.tasks().current() == this) {
            return Drops.availableTo(who, this.что);
        }
        return Drops.availableTo(who, who.подЗемлёй().обронил()) && ПодЗемлёй.свободен(who);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.что = who.подЗемлёй().обронил();
        this.recipient = who.подЗемлёй().candidateRecipient();
        revision=who.interactionRevision();sessionWorld=who.getWorld();
        this.с = who.age;
        this.посылка.сброс();
        if (!Drops.availableTo(who, this.что)) {
            this.что = null;
            return;
        }
        ItemEntity вещь = this.что;
        who.хочу("твоя руда", лежит -> лежит == вещь, who.getWorld().getTime() + 300L + 40L);
        McFriend.LOGGER.info("Боря: под землёй — ты обронил руду ({}), подберу: {}", вещь.getStack().getName().getString(), вещь.getBlockPos().toShortString());
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!valid(who) || !Drops.availableTo(who, this.что)) {
            return;
        }
        Gaze.глазами(who, (Entity)this.что);
        if (Pickup.достаёт(who, this.что)) {
            if (this.посылка.идёт(who)) who.stop();
            return;
        }
        this.посылка.к(who, this.что.getBlockPos(), this.что.getPos(), 1.5);
    }

    private boolean valid(BoryaEntity who){return sessionWorld==who.getWorld() && revision==who.interactionRevision();}

    @Override
    public boolean done(BoryaEntity who) {
        return !valid(who) || who.идтиК() != null || FollowMovement.mustLeaveOre(who, false)
                || !Drops.availableTo(who, this.что) || who.age - this.с > 300;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.посылка.идёт(who)) who.stop();
        this.посылка.сброс();
        who.неХочу("твоя руда");
        if (this.что != null) {
            Gaze.отпустить(who, this.что);
            if (valid(who) && this.что.isAlive() && who.age - this.с > 300) {
                who.подЗемлёй().недостал(this.что);
                McFriend.LOGGER.info("Боря: под землёй — твою руду не достать, оставляю: {}", this.что.getBlockPos().toShortString());
            }
        }
        this.что = null;
        this.recipient = null;
    }
}

