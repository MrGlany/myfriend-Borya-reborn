/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Route;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Survey;
import net.donila.friend.task.Task;
import net.donila.friend.task.Teleport;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class УВхода
implements Task {
    static final int RANK = 0;
    static final double ВОКРУГ = 12.0;
    private static final double ДОШЁЛ = 6.0;
    private static final int СТОЯТЬ_ОТ = 100;
    private static final int СТОЯТЬ_ДО = 400;
    private final Survey осмотр = new Survey();
    private int trip = -1;
    private long стоитДо;
    private long идтиНеРаньше;
    private int неВышло;
    private String делает = "";
    public static volatile boolean БЕЗ_СТРОЙКИ;
    static final double ОБХОД_В = 2.5;
    static final double ОБХОД_ЕЩЁ = 12.0;
    private boolean строю;
    private boolean смерил;
    private ServerWorld entranceWorld;
    private BlockPos entrance;
    private long revision;

    @Override
    public String name() {
        return "ждёт у входа";
    }

    @Override
    public int rank() {
        return 0;
    }

    @Override
    public String doing() {
        return this.делает;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.getWorld() instanceof ServerWorld && who.isAlive() && !who.ordered()
                && !who.fleeing() && !who.выбирается() && who.шахта().ждётУВхода(who)
                && !who.isSleeping() && !who.вОбмороке();
    }

    @Override
    public void begin(BoryaEntity who) {
        entranceWorld = who.getWorld() instanceof ServerWorld world ? world : null;
        entrance = who.шахта().вход();
        revision = who.interactionRevision();
        this.trip = -1;
        this.стоитДо = 0L;
        this.идтиНеРаньше = 0L;
        this.неВышло = 0;
        this.делает = "";
        this.строю = false;
        this.смерил = false;
        McFriend.LOGGER.info("Боря: ты внизу — жду у входа {}", entrance == null ? "—" : entrance.toShortString());
    }

    @Override
    public void tick(BoryaEntity who) {
        World world;
        BlockPos вход = entrance;
        if (done(who) || вход == null || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        boolean идёт = this.trip >= 0 && who.trip() == this.trip && who.цельХода() != null;
        if (who.цельХода() != null && !идёт) return;
        double отВхода = Math.hypot(who.getX() - (double)вход.getX() - 0.5, who.getZ() - (double)вход.getZ() - 0.5);
        if (отВхода > 6.0 || Where.вШахте(мир, who.getBlockPos())) {
            if (мир.getTime() % 20L == 0L && this.неВышло > 1 && Where.вШахте(мир, who.getBlockPos()) && Teleport.наверх(who, вход)) {
                this.trip = -1;
                this.неВышло = 0;
                return;
            }
            if (!идёт && мир.getTime() >= this.идтиНеРаньше) {
                if (this.trip >= 0) {
                    ++this.неВышло;
                }
                who.hurry(true);
                who.вплавь(!Tiredness.устал(who));
                who.строить(this.строю && who.естьЧемСтроить());
                this.trip = who.WalkTo(вход) ? who.trip() : -1;
                this.смерил = false;
                if (this.trip < 0) {
                    ++this.неВышло;
                }
                this.идтиНеРаньше = мир.getTime() + (long)(this.неВышло > 1 ? 200 : 40);
                this.делает = this.неВышло > 1 ? "не может дойти ко входу" : "идёт ко входу";
            } else if (!(!идёт || this.смерил || this.строю || БЕЗ_СТРОЙКИ || who.ищетДорогу())) {
                this.смерить(who, вход);
            }
            return;
        }
        this.неВышло = 0;
        this.строю = false;
        if (идёт) {
            return;
        }
        this.делает = "ждёт";
        this.осмотр.tick(who);
        if (мир.getTime() < this.стоитДо) {
            return;
        }
        who.hurry(false);
        who.вплавь(false);
        who.строить(false);
        BlockPos куда = Spots.wander((BlockView)мир, Spots.of((World)мир), (Entity)who, Vec3d.ofBottomCenter((Vec3i)вход), 4.0, 12.0, 12.0, 16, 6);
        if (куда != null && мир.getTime() >= this.идтиНеРаньше && !Where.вШахте(мир, куда) && who.WalkTo(куда)) {
            this.trip = who.trip();
            this.осмотр.сброс(who);
            this.делает = "бродит у входа";
            this.идтиНеРаньше = мир.getTime() + 40L;
        }
        this.стоитДо = мир.getTime() + 100L + (long)who.getRandom().nextInt(300);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        who.hurry(false);
        who.вплавь(false);
        who.строить(false);
        this.осмотр.сброс(who);
        this.trip = -1;
        entranceWorld = null;
        entrance = null;
    }

    private void смерить(BoryaEntity who, BlockPos вход) {
        double прямо;
        Route дорога = who.getRoute();
        if (дорога == null || дорога.isEmpty()) {
            return;
        }
        this.смерил = true;
        if (!who.естьЧемСтроить()) {
            return;
        }
        List<BlockPos> клетки = дорога.positions();
        double пешком = 0.0;
        for (int i = 1; i < клетки.size(); ++i) {
            пешком += Math.sqrt(клетки.get(i).getSquaredDistance((Vec3i)клетки.get(i - 1)));
        }
        if ((пешком += Math.sqrt(клетки.get(клетки.size() - 1).getSquaredDistance((Vec3i)вход))) <= (прямо = Math.sqrt(who.getBlockPos().getSquaredDistance((Vec3i)вход))) * 2.5 + 12.0) {
            return;
        }
        this.строю = true;
        who.строить(true);
        this.trip = who.WalkTo(вход) ? who.trip() : -1;
        McFriend.LOGGER.info("Боря: ко входу {} пешком {} бл в обход, по прямой {} — лезу напрямик, блоки ставлю, как за тобой; я в {}", new Object[]{вход.toShortString(), Math.round(пешком), Math.round(прямо), who.getBlockPos().toShortString()});
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !this.claims(who) || entranceWorld != who.getWorld() || revision != who.interactionRevision()
                || entrance == null || !entrance.equals(who.шахта().вход());
    }
}

