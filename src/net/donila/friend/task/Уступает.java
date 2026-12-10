/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Escape;
import net.donila.friend.move.Route;
import net.donila.friend.move.Стройка;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class Уступает
implements Task {
    static final int RANK = 11;
    public static final int БЛИЖЕ = 2;
    static final int ВНИЗ = 2;
    static final int ВВЕРХ = 1;
    static final int ОТОЙТИ = 3;
    static final long ПОМНИТ = 200L;
    static final int ОБЗОР = 16;
    static final double ПОВЕРНУЛСЯ = 30.0;
    static final int ГЛЯДИТ_ТИКОВ = 20;
    static final int ПЯТИТСЯ_ТИКОВ = 80;
    static final long СЧЁТ_ПОМНИТ = 1200L;
    static final int РАЗ_ОТ = 3;
    static final int РАЗ_ДО = 5;
    static final int ПОДАЛЬШЕ = 8;
    static final int ИДЁТ_ТИКОВ = 200;
    private Шаг шаг = Шаг.ГЛЯДИТ;
    private boolean кончил;
    private int тиков;
    private Vec3d точка;
    private BlockPos новый;
    private boolean целился;
    private BlockPos клетка;
    private long смотрелВ;
    private int раз;
    private long разВ;
    private int нужноРаз;
    private int поход = -1;
    private ServerWorld eventWorld;
    private long revision = -1;
    private long eventAt;
    private long lastAim = Long.MIN_VALUE;
    private long lastBreak = Long.MIN_VALUE;
    private long placementCursor;
    private boolean started;

    @Override
    public String name() {
        return "уступает";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.шаг.словами;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !done(who);
        if (!(who.getWorld() instanceof ServerWorld мир)) return false;
        long сейчас = мир.getTime();
        if (eventWorld != мир || revision != who.interactionRevision() || сейчас < смотрелВ) {
            eventWorld = мир;
            revision = who.interactionRevision();
            смотрелВ = сейчас;
            lastAim = lastBreak = Long.MIN_VALUE;
            placementCursor = Placed.of(мир).placementCursor();
            раз = нужноРаз = 0;
            разВ = сейчас;
            return false;
        }
        if (!eligible(who) || !who.tasks().безДела()) {
            смотрелВ = сейчас;
            placementCursor = Placed.of(мир).placementCursor();
            return false;
        }
        long сЧего = Math.max(смотрелВ, сейчас - ПОМНИТ);
        смотрелВ = сейчас;
        if (who.целишьсяКогда() != lastAim && fresh(who, who.целишьсяВ(), who.целишьсяКогда(), сЧего, сейчас)) {
            клетка = новый = who.целишьсяВ();
            eventAt = lastAim = who.целишьсяКогда();
            целился = true;
            return true;
        }
        if (who.тесно()) return false;
        if (who.сломалКогда() != lastBreak && fresh(who, who.сломалГде(), who.сломалКогда(), сЧего, сейчас)) {
            клетка = новый = who.сломалГде();
            eventAt = lastBreak = who.сломалКогда();
            целился = false;
            return true;
        }
        var placed = Placed.of(мир);
        var event = placed.recentPlacement(who.getBlockPos(), БЛИЖЕ, сЧего, сейчас, placementCursor);
        placementCursor = placed.placementCursor();
        if (event == null) return false;
        новый = event.pos();
        eventAt = event.tick();
        клетка = null;
        целился = false;
        return true;
    }

    private static boolean eligible(BoryaEntity who) {
        return who.isAlive() && !who.isSleeping() && !who.вОбмороке() && !who.ordered()
                && !who.fleeing() && !who.выбирается();
    }

    static boolean fresh(BoryaEntity who, BlockPos pos, long at, long since, long now) {
        return pos != null && at >= since && at <= now && now - at <= ПОМНИТ
                && Math.abs(pos.getX() - who.getBlockX()) <= БЛИЖЕ
                && Math.abs(pos.getZ() - who.getBlockZ()) <= БЛИЖЕ && наЕгоВысоте(who, pos);
    }

    private boolean valid(BoryaEntity who) {
        return eventWorld != null && who.getWorld() == eventWorld && revision == who.interactionRevision()
                && eligible(who) && новый != null && eventWorld.getTime() >= eventAt
                && eventWorld.getTime() - eventAt <= ПОМНИТ
                && (клетка != null || Placed.of(eventWorld).есть(новый));
    }

    static boolean наЕгоВысоте(BoryaEntity who, BlockPos блок) {
        int выше = блок.getY() - who.getBlockY();
        return выше >= -2 && выше <= 1;
    }

    @Override
    public void begin(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        this.кончил = false;
        this.шаг = Шаг.ГЛЯДИТ;
        this.тиков = 0;
        this.поход = -1;
        started = false;
        if (!valid(who) || who.цельХода() != null) { кончил = true; return; }
        started = true;
        who.крадётся(true);
        PlayerEntity ты = this.целился ? Threat.companionPlayer(who, 8.0) : null;
        this.точка = ты != null ? ты.getEyePos() : Vec3d.ofCenter((Vec3i)this.новый);
        who.eyes().смотреть(this.точка, false);
        if (this.нужноРаз == 0 || сейчас - this.разВ > 1200L) {
            this.раз = 0;
            this.нужноРаз = 3 + who.getRandom().nextInt(3);
        }
        ++this.раз;
        this.разВ = сейчас;
        McFriend.LOGGER.info("Боря: мешаю строить — {} {}, пятюсь, {}-й раз из {}", new Object[]{this.целился ? "ты целишься в мою клетку" : (this.клетка != null ? "ты сломал блок" : "твой блок"), this.новый.toShortString(), this.раз, this.нужноРаз});
    }

    @Override
    public void tick(BoryaEntity who) {
        World world = who.getWorld();
        if (done(who) || !(world instanceof ServerWorld)) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        ++this.тиков;
        switch (this.шаг.ordinal()) {
            case 0: {
                who.eyes().смотреть(this.точка, false);
                if (!(Gaze.вбокДо((MobEntity)who, this.точка) <= 30.0) && this.тиков < 20) break;
                this.шаг = Шаг.ПЯТИТСЯ;
                this.тиков = 0;
                break;
            }
            case 1: {
                Стройка стройка = this.стройка(мир, who);
                if (стройка.body(who.getBlockPos()) >= 3) {
                    this.отошёл(who, мир, стройка);
                    break;
                }
                if (this.тиков <= 80 && Fear.шагНазад(who, this.точка) || this.пойти(who, мир, стройка, 3, Шаг.ОБХОДИТ)) break;
                this.кончил = true;
                break;
            }
            case 2: {
                if (who.trip() == this.поход && this.тиков <= 200) break;
                this.отошёл(who, мир, this.стройка(мир, who));
                break;
            }
            case 3: {
                if (who.trip() == this.поход && this.тиков <= 200) break;
                this.кончил = true;
            }
        }
    }

    private void отошёл(BoryaEntity who, ServerWorld мир, Стройка стройка) {
        if (this.раз >= this.нужноРаз && !who.switched("ходить за мной") && !who.тесно() && this.пойти(who, мир, стройка, 8, Шаг.ПОДАЛЬШЕ)) {
            McFriend.LOGGER.info("Боря: мешаю строить — пятился {} раз, ухожу подальше", this.раз);
            this.раз = 0;
            this.нужноРаз = 0;
            return;
        }
        this.кончил = true;
    }

    private boolean пойти(BoryaEntity who, ServerWorld мир, Стройка стройка, int докуда, Шаг какой) {
        Route куда = Escape.find((BlockView)мир, who.getBlockPos(), who.body(), стройка, докуда);
        if (куда.moves().isEmpty()) {
            return false;
        }
        BlockPos конец = куда.moves().get(куда.moves().size() - 1).to();
        if (стройка.body(конец) < докуда || !who.WalkTo(конец)) {
            return false;
        }
        who.крадётся(false);
        who.eyes().отпустить();
        this.шаг = какой;
        this.тиков = 0;
        this.поход = who.trip();
        return true;
    }

    private Стройка стройка(ServerWorld мир, BoryaEntity who) {
        ArrayList<BlockPos> блоки = new ArrayList<BlockPos>(Placed.of(мир).свежие(who.getBlockPos(), 16, мир.getTime() - 200L));
        блоки.removeIf(блок -> !Уступает.наЕгоВысоте(who, блок));
        if (this.клетка != null) {
            блоки.add(this.клетка);
        }
        return new Стройка(блоки);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.поход >= 0 && who.trip() == this.поход) {
            who.stop();
        }
        if (started) {
            who.крадётся(false);
            who.eyes().отпустить();
        }
        started = false;
        this.кончил = false;
        this.поход = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || !valid(who) || (who.цельХода() != null && who.trip() != поход);
    }

    private static enum Шаг {
        ГЛЯДИТ("глядит, что там"),
        ПЯТИТСЯ("пятится"),
        ОБХОДИТ("обходит"),
        ПОДАЛЬШЕ("уходит подальше");

        final String словами;

        private Шаг(String словами) {
            this.словами = словами;
        }
    }
}

