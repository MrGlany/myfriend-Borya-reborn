/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Follow;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Task;
import net.donila.friend.task.Wood;
import net.donila.friend.task.СамПросится;
import net.donila.friend.task.Теснота;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Шахта {
    private static final int КАЖДЫЕ = 10;
    private static final int СПУСТИЛСЯ_ЧЕРЕЗ = 2;
    private static final int ВЫШЕЛ_ЧЕРЕЗ = 6;
    private static final long ПОДОЖДАТЬ = 600L;
    public static final int ГЛУБЖЕ = 15;
    public static final int ГЛУБЖЕ_ПРОСИТСЯ = 10;
    public static final int ГЛУБОКО = 20;
    private static final int ЗЕМЛЯ_НЕ_НИЖЕ = 3;
    private static final int ЗЕМЛЯ_НЕ_ВЫШЕ = 2;
    private static final double ОПОВЕСТИТЬ_БЛИЖЕ = 64.0;
    private static final double СКАЗАТЬ_БЛИЖЕ = 32.0;
    private static final long ОПОВЕЩАТЬ_НЕ_ЧАЩЕ = 1200L;
    private static final long ДОЛГО = 600L;
    private static final long ВСТРЕТИТЬ_ПОМНИТ = 24000L;
    private boolean внизу;
    private boolean онПодЗемлёй;
    private boolean онГлубоко;
    private int подряд;
    private BlockPos вход;
    private long спустилсяВ;
    private long ждатьДо = -1L;
    private boolean рядомПриСпуске;
    private boolean занятПриСпуске;
    private long прыгнутьДо = -1L;
    private long оповестилВ = -4611686018427387904L;
    private long встретитьДо = -1L;
    private boolean вместе;
    private boolean просится;
    private boolean ждётОтвета;
    private long непроситьДо = -1L;
    public static final long НЕ_ПРОСИТЬ = 6000L;
    private final СамПросится сам = new СамПросится();
    private long ждётОтветаС = -1L;
    static final long НЕ_ОТВЕТИЛ_ЗА = 400L;

    /** The entrance and underground lock describe the old owner's movements, not a new owner. */
    public void clearOwnerObservation() {
        выходПоПросьбе();
        this.онПодЗемлёй = false;
        this.онГлубоко = false;
        this.вход = null;
        this.рядомПриСпуске = false;
        this.занятПриСпуске = false;
        this.ждётОтветаС = -1L;
        this.сам.clearOwnerRequest();
    }

    static PlayerEntity observedPlayer(BoryaEntity who) {
        return Threat.companionPlayer(who, -1.0);
    }

    public СамПросится сам() {
        return this.сам;
    }

    /** An explicit request to leave is different from abandoning a companion underground. */
    public void выходПоПросьбе() {
        this.вместе = false;
        this.внизу = false;
        this.просится = false;
        this.ждётОтвета = false;
        this.подряд = 0;
        this.ждатьДо = this.встретитьДо = this.прыгнутьДо = -1L;
    }

    public void сноваВместе(BoryaEntity who) {
        var owner = Threat.companionPlayer(who, -1.0);
        if (owner != null && who.getWorld() instanceof ServerWorld world && OpenSkills.шахта()
                && Where.вШахте(world, owner.getBlockPos())) спустилсяВместе(owner);
    }

    public boolean заперта() {
        return this.вместе;
    }

    public boolean нельзяЗаТобой() {
        return this.внизу;
    }

    public boolean просится() {
        return this.просится && this.внизу && OpenSkills.шахта();
    }

    public boolean ждётОтвета() {
        return this.просится() && this.ждётОтвета || this.сам.ждётОтветаВШахту();
    }

    public void попросился() {
        this.ждётОтвета = true;
        this.ждётОтветаС = -1L;
    }

    public boolean ждётДолго(long сейчас) {
        if (!this.ждётОтвета) {
            return false;
        }
        if (this.ждётОтветаС < 0L) {
            this.ждётОтветаС = сейчас;
        }
        return сейчас - this.ждётОтветаС >= 400L;
    }

    public void проситьСнова() {
        this.ждётОтвета = false;
    }

    public boolean непросит(BoryaEntity who) {
        return who.getWorld().getTime() < this.непроситьДо;
    }

    public void недавноОтказал(BoryaEntity who) {
        this.непроситьДо = who.getWorld().getTime() + 6000L;
    }

    public void ответ(BoryaEntity who, boolean пошли) {
        if (this.сам.ждётОтветаВШахту()) {
            this.сам.ответ(who, пошли);
            return;
        }
        if (!this.ждётОтвета()) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        this.просится = false;
        this.ждётОтвета = false;
        if (пошли) {
            this.позвал(who);
            who.flip("ходить за мной", true);
            Remark.сказать(who, Lines.ШАХТА_ПОШЛИ, null);
            McFriend.LOGGER.info("Боря: колесо — «Пошли»: иду с тобой в шахту, кнопка заперта, пока оба не выйдем");
            return;
        }
        this.непроситьДо = сейчас + 6000L;
        this.ждатьДо = сейчас + 600L;
        Remark.сказать(who, Lines.ШАХТА_НЕ_ВЗЯЛ, null);
        McFriend.LOGGER.info("Боря: колесо — «Нет»: поднимаюсь, жду у входа; 5 минут не прошусь");
    }

    public void промолчал(BoryaEntity who) {
        if (!this.просится) {
            return;
        }
        boolean сказал = Remark.сказать(who, Lines.ШАХТА_НЕ_ВЗЯЛ, null);
        this.отказ(who, "не ответил за 20 секунд", сказал ? "фраза, как на «Нет»" : "фразу сказать не вышло");
    }

    public void неОтветил(BoryaEntity who, String почему) {
        this.отказ(who, почему, "молча");
    }

    private void отказ(BoryaEntity who, String почему, String как) {
        if (!this.просится) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        this.просится = false;
        this.ждётОтвета = false;
        this.непроситьДо = сейчас + 6000L;
        this.ждатьДо = сейчас + 600L;
        McFriend.LOGGER.info("Боря: просился — {}: как «Нет», {}; поднимаюсь, жду у входа; 5 минут не прошусь", почему, как);
    }

    public void позвал(BoryaEntity who) {
        if (!this.внизу || !OpenSkills.шахта()) {
            return;
        }
        this.внизу = false;
        this.вместе = true;
        this.просится = false;
        this.ждётОтвета = false;
        this.подряд = 0;
        this.ждатьДо = -1L;
        this.встретитьДо = -1L;
        this.прыгнутьДо = -1L;
        if (Lines.ШАХТА_ВЫШЕЛ.equals(who.скажуКогдаПодойдёшь())) {
            who.скажуКогдаПодойдёшь(null, null, 0L);
        }
        McFriend.LOGGER.info("Боря: ты позвал «Иди за мной», а ты уже под землёй — иду к тебе, кнопка заперта, пока оба не выйдем");
    }

    public boolean тыНедоступен() {
        return this.нельзяЗаТобой() && !this.онГлубоко;
    }

    public boolean можноТуда(BoryaEntity who, BlockPos куда) {
        ServerWorld мир;
        World world;
        if (Теснота.подЗемлёй(who.getWorld(), who.getBlockPos()) && Теснота.подСталактитом(who.getWorld(), куда)) {
            return false;
        }
        if (this.онГлубоко || !((world = who.getWorld()) instanceof ServerWorld) || !Where.вШахте(мир = (ServerWorld)world, куда)) {
            return true;
        }
        if (this.вместе || this.просится) {
            return true;
        }
        return this.онПодЗемлёй && !this.ниже(куда);
    }

    public boolean глубоко(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        BlockPos я = who.getBlockPos();
        if (!Where.вШахте(мир, я)) {
            return false;
        }
        return this.вход != null ? this.ниже(я, 20) : Where.нижеРельефа(мир, я) >= 20;
    }

    private boolean ниже(BlockPos где) {
        return this.ниже(где, 15);
    }

    private boolean ниже(BlockPos где, int порог) {
        return this.вход != null && this.вход.getY() - где.getY() >= порог;
    }

    private static boolean наЗемле(ServerWorld мир, PlayerEntity ты, BlockPos ноги) {
        int ниже = Where.нижеРельефа(мир, ноги);
        return ты.isOnGround() && ниже <= 3 && ниже >= -2 && !Where.подКрышей(мир, ноги);
    }

    public BlockPos вход() {
        return this.вход;
    }

    public boolean можноПрыгнуть(BoryaEntity who) {
        return this.прыгнутьДо >= 0L && !this.внизу && who.getWorld().getTime() <= this.прыгнутьДо;
    }

    public boolean онГлубоко() {
        return this.онГлубоко;
    }

    public boolean пораДомой(BoryaEntity who) {
        return this.нельзяЗаТобой() && who.getWorld().getTime() >= this.ждатьДо;
    }

    public boolean ждётУВхода(BoryaEntity who) {
        return this.нельзяЗаТобой() && this.вход != null && !who.уДома() && (who.дом().дом() == null || !this.пораДомой(who));
    }

    public boolean встретить(BoryaEntity who) {
        return this.встретитьДо >= 0L && !this.внизу && who.getWorld().getTime() <= this.встретитьДо;
    }

    public void tick(BoryaEntity who) {
        boolean другое;
        boolean глубоко;
        PlayerEntity ты;
        World world;
        if (who.age % 10 != 0 || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        this.сам.tick(who, this.вместе);
        if (!OpenSkills.шахта() && (this.вместе || this.просится)) {
            this.вместе = false;
            this.просится = false;
            this.ждётОтвета = false;
        }
        if ((ты = observedPlayer(who)) == null) {
            // Do not infer the owner's exit from a guest. Keep the physical cave state,
            // but a pending conversation cannot remain answerable while its owner is absent.
            this.подряд = 0;
            this.просится = false;
            this.ждётОтвета = false;
            this.ждётОтветаС = -1L;
            this.сам.clearPending();
            return;
        }
        BlockPos ноги = ты.getBlockPos();
        boolean подЗемлёй = Where.вШахте(мир, ноги) && !Шахта.вДоме(who, ноги);
        BlockPos я = who.getBlockPos();
        this.онПодЗемлёй = Where.вШахте(мир, я);
        boolean bl = this.онГлубоко = this.онПодЗемлёй && this.ниже(я);
        if (who.ведётДомойИзШахты()) return; // keep the remembered entrance, do not re-lock following
        if (!подЗемлёй && Шахта.наЗемле(мир, ты, ноги)) {
            this.вход = ноги;
        }
        if (this.вместе) {
            boolean оба;
            boolean bl2 = оба = !подЗемлёй && (!this.онПодЗемлёй || Шахта.вДоме(who, я));
            if (!оба) {
                this.подряд = 0;
            } else if (++this.подряд >= 6) {
                this.подряд = 0;
                this.вместе = false;
                who.заМнойОтсюда(ты.getBlockPos(), мир.getTime());
                McFriend.LOGGER.info("Боря: мы оба вышли из-под земли — «Иди за мной» снова можно выключить");
            }
            return;
        }
        boolean кнопка = Шахта.кнопка(who);
        int порог = OpenSkills.шахта() && !кнопка ? 10 : 15;
        boolean bl3 = глубоко = this.ниже(ноги, порог) || this.вход == null && Where.нижеРельефа(мир, ноги) >= 15 && (OpenSkills.шахта() && кнопка || !this.онПодЗемлёй);
        другое = this.внизу ? !подЗемлёй : подЗемлёй && глубоко;
        if (!другое) {
            this.подряд = 0;
        } else if (++this.подряд >= (this.внизу ? 6 : 2)) {
            this.подряд = 0;
            if (this.внизу) {
                this.вышел(who, мир, ты);
            } else if (OpenSkills.шахта() && кнопка) {
                this.спустилсяВместе(ты);
            } else {
                this.спустился(who, мир, ты);
            }
        }
        if (this.внизу && who.switched("ходить за мной")) {
            who.flip("ходить за мной", false);
        }
        if (this.встретитьДо >= 0L && (мир.getTime() > this.встретитьДо || (double)ты.distanceTo((Entity)who) <= 5.0)) {
            this.встретитьДо = -1L;
        }
        if (this.прыгнутьДо >= 0L && (мир.getTime() > this.прыгнутьДо || (double)ты.distanceTo((Entity)who) <= 60.0)) {
            this.прыгнутьДо = -1L;
        }
    }

    static boolean кнопка(BoryaEntity who) {
        return who.switched("ходить за мной") || who.дрова() != null && who.дрова().заМной || who.найдиЕды() != null && who.найдиЕдыЗаМной();
    }

    private static boolean вДоме(BoryaEntity who, BlockPos ноги) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || ноги.getY() < дом.низ() - 2 || ноги.getY() > дом.верх() + 2) {
            return false;
        }
        float[] х = дом.углыX();
        float[] з = дом.углыZ();
        if (х == null || з == null || х.length == 0 || з.length == 0) {
            return Math.hypot((double)ноги.getX() - дом.x(), (double)ноги.getZ() - дом.z()) <= 8.0;
        }
        float лево = Float.MAX_VALUE;
        float право = -3.4028235E38f;
        float низ = Float.MAX_VALUE;
        float верх = -3.4028235E38f;
        for (float к : х) {
            лево = Math.min(лево, к);
            право = Math.max(право, к);
        }
        for (float к : з) {
            низ = Math.min(низ, к);
            верх = Math.max(верх, к);
        }
        return (float)ноги.getX() >= лево - 2.0f && (float)ноги.getX() <= право + 2.0f && (float)ноги.getZ() >= низ - 2.0f && (float)ноги.getZ() <= верх + 2.0f;
    }

    private void спустилсяВместе(PlayerEntity ты) {
        this.вместе = true;
        this.встретитьДо = -1L;
        this.прыгнутьДо = -1L;
        McFriend.LOGGER.info("Боря: ты спустился под землю с «Иди за мной», {} — иду с тобой, кнопка заперта, пока оба не выйдем", ты.getBlockPos().toShortString());
    }

    private void спустился(BoryaEntity who, ServerWorld мир, PlayerEntity ты) {
        long сейчас = мир.getTime();
        double даль = ты.distanceTo((Entity)who);
        this.внизу = true;
        this.спустилсяВ = сейчас;
        this.встретитьДо = -1L;
        this.ждатьДо = даль <= 32.0 ? сейчас + 600L : -1L;
        this.рядомПриСпуске = даль <= 64.0;
        this.прыгнутьДо = -1L;
        if (Lines.ШАХТА_ВЫШЕЛ.equals(who.скажуКогдаПодойдёшь())) {
            who.скажуКогдаПодойдёшь(null, null, 0L);
        }
        boolean домЕсть = who.дом().дом() != null;
        Task дело = who.tasks().current();
        boolean свободен = дело == null || дело instanceof NothingToDo || дело instanceof Follow || дело instanceof HomeIdle;
        boolean bl = this.занятПриСпуске = !свободен;
        if (OpenSkills.шахта()) {
            who.flip("ходить за мной", false);
            if (свободен && даль <= 32.0 && !who.isSleeping() && !who.вОбмороке() && !Tiredness.безСил(who) && !who.злится() && сейчас >= this.непроситьДо) {
                this.просится = true;
                this.ждётОтвета = false;
                McFriend.LOGGER.info("Боря: ты спустился под землю, {}, ты в {} бл — навык шахты есть, кнопки нет: спускаюсь к тебе, попрошусь с тобой", ты.getBlockPos().toShortString(), String.format(Locale.ROOT, "%.0f", даль));
                return;
            }
            McFriend.LOGGER.info("Боря: ты спустился под землю, {}, ты в {} бл — навык шахты есть, кнопки нет: без тебя не иду, жду у входа {}", new Object[]{ты.getBlockPos().toShortString(), String.format(Locale.ROOT, "%.0f", даль), this.вход == null ? "?" : this.вход.toShortString()});
            return;
        }
        McFriend.LOGGER.info("Боря: ты спустился под землю, {}, ты в {} бл — навыка шахты нет, не лезу: {}", new Object[]{ты.getBlockPos().toShortString(), String.format(Locale.ROOT, "%.0f", даль), домЕсть ? "домой" : "жду у входа " + (this.вход == null ? "?" : this.вход.toShortString())});
        if (даль <= 64.0 && сейчас - this.оповестилВ >= 1200L) {
            this.оповестилВ = сейчас;
            ты.sendMessage((Text)Text.translatable((String)(Wood.отдастКогдаВылезешь(who) ? "mcfriend.follow.mine.wood" : "mcfriend.follow.mine")), false);
        }
        who.flip("ходить за мной", false);
        if (свободен && даль <= 32.0 && !who.isSleeping()) {
            Remark.сказать(who, домЕсть ? Lines.ШАХТА_ДОМОЙ : Lines.ШАХТА_НЕ_ПОЛЕЗУ, null);
        }
    }

    private void вышел(BoryaEntity who, ServerWorld мир, PlayerEntity ты) {
        long сейчас = мир.getTime();
        long пробыл = сейчас - this.спустилсяВ;
        this.внизу = false;
        long l = this.прыгнутьДо = this.рядомПриСпуске || this.занятПриСпуске ? сейчас + 24000L : -1L;
        if (this.просится) {
            this.просится = false;
            this.ждётОтвета = false;
            this.непроситьДо = сейчас + 6000L;
            McFriend.LOGGER.info("Боря: просился, а ты вышел, не ответив — как «Нет»; 5 минут не прошусь");
        }
        McFriend.LOGGER.info("Боря: ты вышел из-под земли, {}, был внизу {} с, ты в {} бл", new Object[]{ты.getBlockPos().toShortString(), пробыл / 20L, String.format(Locale.ROOT, "%.0f", Float.valueOf(ты.distanceTo((Entity)who)))});
        if (пробыл >= 600L) {
            this.встретитьДо = сейчас + 24000L;
            if (who.дрова() == null && !who.голод().ждалБы(who, сейчас)) {
                who.скажуКогдаПодойдёшь(Lines.ШАХТА_ВЫШЕЛ, ты, 24000L);
            }
        }
    }

    public void save(NbtCompound tag) {
        tag.putBoolean("ШахтаВнизу", this.внизу);
        tag.putLong("ШахтаСпустилсяВ", this.спустилсяВ);
        tag.putLong("ШахтаЖдатьДо", this.ждатьДо);
        tag.putBoolean("ШахтаРядомПриСпуске", this.рядомПриСпуске);
        tag.putBoolean("ШахтаЗанятПриСпуске", this.занятПриСпуске);
        tag.putLong("ШахтаПрыгнутьДо", this.прыгнутьДо);
        tag.putLong("ШахтаВстретитьДо", this.встретитьДо);
        tag.putBoolean("ШахтаВместе", this.вместе);
        tag.putBoolean("ШахтаПросится", this.просится);
        tag.putBoolean("ШахтаЖдётОтвета", this.ждётОтвета);
        tag.putLong("ШахтаНеПроситьДо", this.непроситьДо);
        this.сам.save(tag);
        if (this.вход != null) {
            tag.putLong("ШахтаВход", this.вход.asLong());
        }
    }

    public void load(NbtCompound tag) {
        this.подряд = 0;
        this.онПодЗемлёй = false;
        this.онГлубоко = false;
        this.ждётОтветаС = -1L;
        this.внизу = tag.getBoolean("ШахтаВнизу");
        this.спустилсяВ = tag.getLong("ШахтаСпустилсяВ");
        this.ждатьДо = tag.contains("ШахтаЖдатьДо") ? tag.getLong("ШахтаЖдатьДо") : -1L;
        this.рядомПриСпуске = tag.getBoolean("ШахтаРядомПриСпуске");
        this.занятПриСпуске = tag.getBoolean("ШахтаЗанятПриСпуске");
        this.прыгнутьДо = tag.contains("ШахтаПрыгнутьДо") ? tag.getLong("ШахтаПрыгнутьДо") : -1L;
        this.встретитьДо = tag.contains("ШахтаВстретитьДо") ? tag.getLong("ШахтаВстретитьДо") : -1L;
        this.вместе = tag.getBoolean("ШахтаВместе");
        this.просится = tag.getBoolean("ШахтаПросится");
        this.ждётОтвета = tag.getBoolean("ШахтаЖдётОтвета");
        this.непроситьДо = tag.contains("ШахтаНеПроситьДо") ? tag.getLong("ШахтаНеПроситьДо") : -1L;
        this.сам.load(tag);
        this.вход = tag.contains("ШахтаВход") ? BlockPos.fromLong((long)tag.getLong("ШахтаВход")) : null;
    }
}

