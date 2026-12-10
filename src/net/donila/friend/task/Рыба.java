/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Grumble;
import net.donila.friend.task.Task;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.Уступает;
import net.donila.friend.task.Цветы;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;

public final class Рыба {
    public static final long МИНУТА = 1200L;
    static final long ЖДЁТ = 300L;
    private long ждётДо = -1L;
    private Подарок подарок;
    private long взялаВ = Long.MIN_VALUE;
    private UUID взялаОт;

    public boolean дело(BoryaEntity.Подобрал п) {
        return Рыба.рыба(п.что()) && п.от() != null && п.от().getUuid().equals(this.взялаОт) && п.когда() >= this.взялаВ && п.когда() - this.взялаВ <= 1200L;
    }

    public static boolean рыба(ItemStack что) {
        return что.isOf(Items.COD) || что.isOf(Items.COOKED_COD) || что.isOf(Items.SALMON) || что.isOf(Items.COOKED_SALMON) || что.isOf(Items.TROPICAL_FISH);
    }

    public static boolean проРыбу(Lines.Фраза фраза) {
        return фраза != null && !фраза.пусто() && фраза.текст().toLowerCase(Locale.ROOT).contains("сколько дашь рыбы");
    }

    public void сказал(BoryaEntity who, Lines.Фраза фраза) {
        if (!Рыба.проРыбу(фраза)) {
            return;
        }
        this.ждётДо = who.getWorld().getTime() + (long)Math.round(фраза.длится() * 20.0f) + 1200L;
        this.подарок = null;
        McFriend.LOGGER.info("Боря: сказал про рыбу — минуту жду рыбу, до тика {}", this.ждётДо);
    }

    public boolean ждёт(long сейчас) {
        return this.ждётДо >= 0L && сейчас <= this.ждётДо && this.ждётДо - сейчас <= 2400L;
    }

    public void подобрал(BoryaEntity who, Drops.Taken взято) {
        Поесть еда;
        long сейчас = who.getWorld().getTime();
        if (!this.ждёт(сейчас) || !GiftReaction.ownerDonor(who, взято.from()) || !Рыба.рыба(взято.what())) {
            return;
        }
        this.ждётДо = -1L;
        this.взялаВ = сейчас;
        this.взялаОт = взято.from().getUuid();
        Task дело = who.tasks().current();
        if (дело instanceof Поесть && (еда = (Поесть)дело).просит()) {
            McFriend.LOGGER.info("Боря: рыба — ответ на просьбу еды, без «я в деле»");
            return;
        }
        if (Цветы.беда(who)) {
            McFriend.LOGGER.info("Боря: рыба молча, беда: {}", (дело == null ? "-" : дело.name()));
            return;
        }
        if (дело instanceof Follow && !Цветы.свободен(who)) {
            who.eyes().выходка(9, 1.5f);
            this.подарок = new Подарок(взято.what().copyWithCount(1), взято.from(), сейчас + 200L);
            McFriend.LOGGER.info("Боря: рыба на ходу: улыбка, встанете за 10 с — «я в деле»");
            return;
        }
        if (!(Цветы.свободен(who) || дело instanceof Grumble || дело instanceof Уступает)) {
            who.eyes().выходка(9, 1.5f);
            McFriend.LOGGER.info("Боря: рыба молча, занят: {}", (дело == null ? "-" : дело.name()));
            return;
        }
        this.подарок = new Подарок(взято.what().copyWithCount(1), взято.from(), сейчас + 300L);
        McFriend.LOGGER.info("Боря: рыба — сейчас «я в деле»");
    }

    boolean естьПодарок(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        if (this.подарок != null && (!GiftReaction.ownerDonor(who, this.подарок.от())
                || сейчас > this.подарок.до() || this.подарок.до() - сейчас > ЖДЁТ)) {
            this.подарок = null;
        }
        return this.подарок != null;
    }

    Подарок подарок() {
        return this.подарок;
    }

    void забыть() {
        this.подарок = null;
    }

    public void сброс() {
        this.ждётДо = -1L;
        this.подарок = null;
        this.взялаВ = Long.MIN_VALUE;
        this.взялаОт = null;
    }

    public void save(NbtCompound tag) {
        tag.putLong("РыбаДо", this.ждётДо);
    }

    public void load(NbtCompound tag) {
        сброс();
        this.ждётДо = tag.contains("РыбаДо", net.minecraft.nbt.NbtElement.LONG_TYPE) ? tag.getLong("РыбаДо") : -1L;
    }

    record Подарок(ItemStack что, PlayerEntity от, long до) {
    }
}

