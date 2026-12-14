/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Task;
import net.donila.friend.task.Поесть;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

public final class Голод {
    static final long ПРОСИТ_НЕ_ЧАЩЕ = 6000L;
    static final long ЖДАЛ_ДОЛЬШЕ = 2400L;
    public static final String ЖДАЛ_БЫСТРО = "голод_ждал_быстро";
    static final long ЖДАЛ_БЫСТРО_ТИКОВ = 400L;
    public static final String ПРОСИТ_БЫСТРО = "голод_просит_быстро";
    static final long ПРОСИТ_БЫСТРО_ТИКОВ = 500L;
    private long безТебяС = -1L;
    private boolean ждалТебя;
    public static final double СОВСЕМ = 2.0;
    static final int ТЕРЯЕТ_КАЖДЫЕ = 80;
    public static final String БЕЗ_ОБХОДА = "голод_без_обхода";
    public static final String БЕЗ_ЖРЕБИЯ = "голод_без_жребия";
    private long просилВ = -1L;
    private boolean сообщил;
    private boolean голоден;
    private boolean сразуПросит;
    private boolean ушёлСКнопки;
    private boolean поелСКнопки;
    private long обошёлВ = -1L;
    static final long ОБХОД_НЕ_ЧАЩЕ = 6000L;
    static final double ПОЕЛ_РЯДОМ = 8.0;
    private boolean некуда;
    private UUID ждётОт;
    private boolean ответилНет;
    private UUID кусочекОт;
    private long кусочекВ = -4611686018427387904L;
    private BoryaEntity.Подобрал кусочекДали;
    static final long КУСОЧЕК_ЖДЁТ = 600L;
    static final long КУСОЧЕК_НЕ_ЧАЩЕ = 1200L;
    private long виделДо = Long.MIN_VALUE;
    static final double ПОЛОСКА = 10.0;

    public void clearPendingRequests() {
        неЖдать();
        this.кусочекОт = null;
        this.кусочекДали = null;
    }

    public void tick(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (this.кусочекОт != null && (!кусочекЖдёт(мир.getTime())
                || !Threat.validCompanionRecipient(who, мир.getPlayerByUuid(this.кусочекОт), -1.0))) this.кусочекОт = null;
        if (this.кусочекДали != null && (!Threat.validCompanionRecipient(who, this.кусочекДали.от(), -1.0)
                || мир.getTime() < this.кусочекДали.когда() || мир.getTime() - this.кусочекДали.когда() > КУСОЧЕК_ЖДЁТ)) this.кусочекДали = null;
        BoryaEntity.Подобрал подобрал = who.подобрал();
        if (подобрал != null && подобрал.когда() > this.виделДо) {
            ArrayList<BoryaEntity.Подобрал> новое = new ArrayList<BoryaEntity.Подобрал>();
            for (BoryaEntity.Подобрал п : who.подобрано()) {
                if (п.когда() <= this.виделДо) continue;
                новое.add(п);
            }
            this.виделДо = подобрал.когда();
            this.дали(who, новое, мир.getTime());
        }
        double сыт = who.meters().value("сытость");
        Meter сытость = who.meters().get("сытость");
        if (сытость != null) {
            double выносливость = 1.0 - 0.07 * (double)who.уровеньЕды();
            сытость.speed((who.isSleeping() ? 0.5 : 1.0) * Math.max(0.3, выносливость));
        }
        if (сыт < 5.0) {
            if (!this.голоден) {
                this.голоден = true;
                this.сразуПросит = !who.getCommandTags().contains(БЕЗ_ЖРЕБИЯ) && who.getRandom().nextInt(10) == 0;
                this.поелСКнопки = false;
            }
            if (who.age % 20 == 0) {
                this.безТебя(who, мир);
            }
        } else {
            this.голоден = false;
            this.сразуПросит = false;
            this.обошёлВ = -1L;
            this.некуда = false;
            this.безТебяС = -1L;
            this.ждалТебя = false;
        }
        if (сыт >= 2.0) {
            this.сообщил = false;
        } else if (!this.сообщил && this.некуда && !who.погиб() && Поесть.выбрать(who, сыт).isEmpty() && !(who.tasks().current() instanceof Поесть)) {
            ServerPlayerEntity recipient = who.хозяин() == null
                    ? (Threat.companionPlayer(who, 64) instanceof ServerPlayerEntity p ? p : null)
                    : мир.getServer().getPlayerManager().getPlayer(who.хозяин());
            if (recipient != null && recipient.isAlive() && !recipient.isSpectator()
                    && net.donila.friend.net.RequestGuard.connected(recipient)) {
                recipient.sendMessage(Text.translatable("mcfriend.hungry").formatted(Formatting.RED), false);
                this.сообщил = true;
                McFriend.LOGGER.info("Боря: голоден, еды не достать — уведомил {}", recipient.getUuid());
            }
        }
        if (сыт <= 0.0 && who.isAlive() && !who.погиб() && !who.isSleeping() && who.getHealth() > 1.0f && who.age % 80 == 0) {
            who.damage(who.getDamageSources().starve(), Math.min(1.0f, who.getHealth() - 1.0f));
        }
        if (this.поелСКнопки && !(who.tasks().current() instanceof Поесть)) {
            if (!who.switched("ходить за мной")) {
                this.поелСКнопки = false;
            } else {
                PlayerEntity ты = Threat.companionPlayer(who, 8.0);
                if (ты != null && who.canSee((Entity)ты)) {
                    this.поелСКнопки = false;
                    Remark.сказать(who, Lines.ЕДА_ПОЕЛ, null);
                }
            }
        }
    }

    private void дали(BoryaEntity who, List<BoryaEntity.Подобрал> новое, long сейчас) {
        // A batch can include unrelated gifts from several people. Prefer the
        // outstanding snack request, then the owner, then an ordinary donor.
        java.util.Map<UUID, ArrayList<BoryaEntity.Подобрал>> groups = new java.util.LinkedHashMap<>();
        for (BoryaEntity.Подобрал подобрал : новое) {
            if (!Threat.present(who, подобрал.от()) || подобрал.от().isSpectator()
                    || !Поесть.можноИзРук(подобрал.что()) || подобрал.когда() > сейчас) continue;
            if (who.рыба().дело(подобрал)) {
                McFriend.LOGGER.info("Боря: {} — рыба в минуту после «сколько дашь рыбы», про еду молчу", подобрал.что().getName().getString());
                continue;
            }
            groups.computeIfAbsent(подобрал.от().getUuid(), ignored -> new ArrayList<>()).add(подобрал);
        }
        // An unsolicited owner gift of catnip is a treat, even when Borya is full.
        // Use the existing single pending snack slot; never consume a whole thrown stack.
        if (this.кусочекДали == null && !who.reunionApproaching() && !who.reunionSitting()) {
            var ownerGifts = groups.get(who.хозяин());
            if (ownerGifts != null) {
                var mint = ownerGifts.stream().filter(p -> p.что().isOf(net.donila.friend.item.ModItems.CATNIP))
                        .findFirst().orElse(null);
                if (mint != null) {
                    this.кусочекОт = null;
                    this.кусочекДали = mint;
                    return;
                }
            }
        }
        if (groups.isEmpty() || this.ждётОт != null
                || who.tasks().current() instanceof Поесть food && food.просит()) return;
        if (this.кусочекОт != null && (who.хозяин() == null || who.хозяин().equals(this.кусочекОт))) {
            var snacks = groups.get(this.кусочекОт);
            if (snacks != null) {
                var match = snacks.stream().filter(p -> snackMatches(this.кусочекВ, p.когда(), сейчас)).findFirst().orElse(null);
                if (match != null) {
                    this.кусочекОт = null;
                    this.кусочекДали = match;
                    McFriend.LOGGER.info("Боря: получил запрошенный кусочек {}", match.что().getName().getString());
                    return;
                }
            }
        }
        var еда = groups.getOrDefault(who.хозяин(), groups.values().iterator().next());
        PlayerEntity от = еда.get(0).от();
        double addedAll = groups.values().stream().flatMap(List::stream)
                .filter(p -> Поесть.можноСамому(p.что())).mapToDouble(p -> Food.restores(p.что()) * p.что().getCount()).sum();
        StringBuilder stringBuilder = new StringBuilder();
        for (BoryaEntity.Подобрал подобрал : еда) {
            stringBuilder.append(stringBuilder.isEmpty() ? "" : ", ").append(подобрал.что().getCount()).append(' ').append(подобрал.что().getName().getString());

        }
        if (who.злится() || who.isSleeping() || who.вОбмороке() || Foe.рядомОпасно(who)) {
            McFriend.LOGGER.info("Боря: ты дал {} без просьбы — не до того, молча", stringBuilder);
            return;
        }
        double было = Math.max(0, Поесть.запас(who) - addedAll);
        if (было < 10.0) {
            who.ответить(Lines.ЕДА_БЕЗ_ПРОСЬБЫ, от);
        } else if (было >= 30.0) {
            who.ответить(Lines.ЕДА_БЕЗ_ПРОСЬБЫ_МНОГО, от);
        }
        McFriend.LOGGER.info("Боря: ты дал {} без просьбы, еды у меня было на {} — {}", new Object[]{stringBuilder, String.format(Locale.ROOT, "%.1f", было), было < 10.0 ? "спасибо" : (было >= 30.0 ? "и так много" : "молча")});
    }

    static boolean snackMatches(long requested, long picked, long now) {
        return requested >= 0 && picked >= requested && picked <= now
                && now >= requested && now - requested <= КУСОЧЕК_ЖДЁТ;
    }

    boolean кусочекЖдёт(long сейчас) {
        return this.кусочекОт != null && snackMatches(this.кусочекВ, сейчас, сейчас);
    }

    boolean можноКусочек(long сейчас) {
        return сейчас - this.кусочекВ >= 1200L;
    }

    void кусочек(UUID кому, long сейчас) {
        this.кусочекОт = кому;
        this.кусочекВ = сейчас;
    }

    BoryaEntity.Подобрал кусочекДали() {
        return this.кусочекДали;
    }

    BoryaEntity.Подобрал взятьКусочек() {
        BoryaEntity.Подобрал п = this.кусочекДали;
        this.кусочекДали = null;
        return п;
    }

    boolean можноПросить(BoryaEntity who, long сейчас) {
        return this.просилВ < 0L || сейчас - this.просилВ >= (who.getCommandTags().contains(ПРОСИТ_БЫСТРО) ? 500L : 6000L);
    }

    private void безТебя(BoryaEntity who, ServerWorld мир) {
        long сейчас = мир.getTime();
        if (Поесть.рядом(who, мир) == null) {
            if (this.безТебяС < 0L) {
                this.безТебяС = сейчас;
            }
            return;
        }
        if (this.ждалБы(who, сейчас)) {
            this.ждалТебя = true;
            McFriend.LOGGER.info("Боря: голоден, тебя не было {} с, ты вернулся — попрошу «наконец-то!»", ((сейчас - this.безТебяС) / 20L));
            Голод.безВышел(who);
        }
        this.безТебяС = -1L;
    }

    private static void безВышел(BoryaEntity who) {
        if (Lines.ШАХТА_ВЫШЕЛ.equals(who.скажуКогдаПодойдёшь())) {
            who.скажуКогдаПодойдёшь(null, null, 0L);
        }
    }

    boolean ждалБы(BoryaEntity who, long сейчас) {
        return this.голоден && this.безТебяС >= 0L && сейчас - this.безТебяС >= (who.getCommandTags().contains(ЖДАЛ_БЫСТРО) ? 400L : 2400L);
    }

    boolean ждалТебя() {
        return this.ждалТебя;
    }

    void дождался(BoryaEntity who) {
        this.ждалТебя = false;
        this.безТебяС = -1L;
        Голод.безВышел(who);
    }

    void непросил() {
        this.просилВ = -1L;
    }

    void попросил(long сейчас) {
        this.просилВ = сейчас;
    }

    boolean сразуПросит() {
        return this.сразуПросит;
    }

    void некуда(boolean некуда) {
        this.некуда = некуда;
    }

    public boolean ждётОтвета() {
        return this.ждётОт != null;
    }

    public void ответНет(PlayerEntity ты) {
        if (this.ждётОт != null && this.ждётОт.equals(ты.getUuid())) {
            this.ответилНет = true;
        }
    }

    void ждать(UUID кого) {
        this.ждётОт = кого;
        this.ответилНет = false;
    }

    void неЖдать() {
        this.ждётОт = null;
        this.ответилНет = false;
    }

    boolean ответилНет() {
        return this.ответилНет;
    }

    boolean ушёлСКнопки() {
        return this.ушёлСКнопки;
    }

    void ушёлСКнопки(boolean ушёл) {
        this.ушёлСКнопки = ушёл;
    }

    void поелСКнопки(boolean поел) {
        this.поелСКнопки = поел;
    }

    boolean обошёлНедавно(long сейчас) {
        return this.обошёлВ >= 0L && сейчас - this.обошёлВ < 6000L;
    }

    void обошёл(long сейчас) {
        this.обошёлВ = сейчас;
    }

    public void save(NbtCompound tag) {
        tag.putLong("ГолодПросилВ", this.просилВ);
        tag.putBoolean("ГолодСообщил", this.сообщил);
        tag.putLong("ГолодБезТебяС", this.безТебяС);
        tag.putBoolean("ГолодЖдалТебя", this.ждалТебя);
    }

    public void load(NbtCompound tag, long сейчас) {
        clearPendingRequests();
        this.виделДо = Long.MIN_VALUE;
        this.просилВ = tag.contains("ГолодПросилВ") ? Math.min(tag.getLong("ГолодПросилВ"), сейчас) : -1L;
        this.сообщил = tag.getBoolean("ГолодСообщил");
        this.безТебяС = tag.contains("ГолодБезТебяС") && tag.getLong("ГолодБезТебяС") >= 0L ? Math.min(tag.getLong("ГолодБезТебяС"), сейчас) : -1L;
        this.ждалТебя = tag.getBoolean("ГолодЖдалТебя");
    }
}

