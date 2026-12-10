/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;

public final class Grumble
implements Task {
    static final int RANK = 1;
    private PlayerEntity кто;
    private final Посылка route = new Посылка();
    private net.minecraft.world.World world;
    private long revision;
    private boolean hurrying;

    private static PlayerEntity target(BoryaEntity who) {
        PlayerEntity player=who.ворчитНа()!=null ? who.ворчитНа() : who.сдачиКому();
        return Threat.present(who,player) && !player.isSpectator() && player.squaredDistanceTo(who)<=256 ? player : null;
    }

    @Override
    public String name() {
        return "ворчит на тебя";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return target(who)!=null && !who.isSleeping() && !who.вОбмороке();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кто=target(who);
        this.world=who.getWorld();
        this.revision=who.interactionRevision();
        route.сброс();
        hurrying=false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if(done(who))return;
        if(!who.canSee(кто)){стоп(who);Gaze.отпустить(who,кто);return;}
        Gaze.глазами(who,кто);
        if(who.сдачиДогоняет() && who.сдачиКому()==кто && !who.шахта().нельзяЗаТобой()) {
            if(who.цельХода()!=null && !route.идёт(who))return;
            route.кТебе(who,кто.getBlockPos(),кто.getPos(),1.5);
            if(route.идёт(who)){who.hurry(true);hurrying=true;}
        } else стоп(who);
    }

    private void стоп(BoryaEntity who) {
        if(route.идёт(who))who.stop();
        if(hurrying)who.hurry(false);
        hurrying=false;route.сброс();
    }

    @Override
    public void end(BoryaEntity who) {
        стоп(who);
        Gaze.отпустить(who,кто);
        кто=null;world=null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return world!=who.getWorld() || revision!=who.interactionRevision()
                || кто==null || target(who)!=кто || who.isSleeping() || who.вОбмороке();
    }
}

