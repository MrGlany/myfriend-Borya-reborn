package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Навык «Ночной дозор»: Боря ходит кругами у дома и следит за злыми. */
public final class Дозор implements Task {
    static final int RANK = 2;
    private BlockPos центр;
    private int шаг;
    private int конец;
    private boolean тревога;
    private ServerWorld patrolWorld;
    private int trip = -1;
    private int nextMove;
    private int nextWatch;

    @Override
    public String name() {
        return "стоит на страже";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!BoryaSkills.есть(BoryaSkills.ДОЗОР) || !who.уДома() || who.isSleeping() || who.вОбмороке()) {
            return false;
        }
        World world = who.getWorld();
        if (!(world instanceof ServerWorld) || !world.isNight()) {
            return false;
        }
        Task дело = who.tasks().current();
        return !(дело instanceof Fight || дело instanceof Foe || дело instanceof Sleep || дело instanceof Faint);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.patrolWorld = who.getWorld() instanceof ServerWorld world ? world : null;
        this.trip = -1;
        this.nextMove = who.age;
        this.nextWatch = who.age;
        this.центр = who.getBlockPos();
        this.шаг = 0;
        this.конец = who.age + 2400;
        this.тревога = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (patrolWorld == null || who.getWorld() != patrolWorld) return;
        ServerWorld мир = patrolWorld;
        if (!тревога && who.age - nextWatch >= 0) {
            nextWatch = who.age + 10;
            boolean enemy = !мир.getEntitiesByClass(MobEntity.class,
                    who.getBoundingBox().expand(12.0), м -> м.isAlive() && Enemies.злой(м)).isEmpty();
            if (enemy) тревога = Remark.сказать(who, Lines.ДОЗОР, this);
        }
        // Never replace a live trip (ours or somebody else's) just to advance the circle.
        if (who.age - nextMove < 0 || who.цельХода() != null) return;
        nextMove = who.age + 80;
        double угол = (double)this.шаг * 0.9;
        int x = this.центр.getX() + (int)Math.round(Math.cos(угол) * 6.0);
        int z = this.центр.getZ() + (int)Math.round(Math.sin(угол) * 6.0);
        ++this.шаг;
        for (int dy : new int[]{0, 1, -1, 2, -2}) {
            BlockPos feet = new BlockPos(x, центр.getY()+dy, z);
            if (!net.donila.friend.net.WorldAccess.available(мир, feet)
                    || !net.donila.friend.net.WorldAccess.available(мир, feet.down())
                    || !net.donila.friend.move.Terrain.standable(мир, feet, who.getHeight())) continue;
            if (who.WalkTo(feet)) trip = who.trip();
            break;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return who.age - конец >= 0 || who.getWorld() != patrolWorld || !who.getWorld().isNight()
                || !who.isAlive() || who.isSleeping() || who.вОбмороке();
    }

    @Override
    public void end(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip && who.цельХода() != null) who.stop();
        trip = -1;
        patrolWorld = null;
        McFriend.LOGGER.info("Боря: закончил дозор, тревога {}", this.тревога);
    }
}
