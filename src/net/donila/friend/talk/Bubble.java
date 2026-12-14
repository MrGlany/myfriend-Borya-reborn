/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.talk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.debug.Откуда;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3d;

public final class Bubble {
    private final MobEntity who;
    private final TrackedData<NbtCompound> КЛЮЧ;
    private final Deque<Lines.Кусок> очередь = new ArrayDeque<Lines.Кусок>();
    private int осталось;
    private int номер;
    private String настроение = "спокойно";
    private int кусок = -1;
    private Object чья;
    private boolean лицоВедёт;
    private Lines.Фраза фразаСейчас;
    private int лицоСейчас = 0;
    private int лицоЖдёт = 0;
    private long лицоЖдётДо;
    private final Deque<Ждёт> ждут = new ArrayDeque<Ждёт>();
    static final int МЕЖДУ = 10;
    private boolean между;
    private String откуда;
    private String место;
    private Ждёт тебеЖдёт;
    private long тебеЖдётДо;
    static final int ТЕБЕ_ЖДАТЬ = 100;
    // Очередь реплик не должна жить вечно: иначе фраза из старой задачи
    // выскакивает через минуту и Боря «говорит невпопад».
    private static final long ЖДАТЬ_МАКСИМУМ = 200L;
    private static final int ЖДАТЬ_ПРЕДЕЛ = 4;
    private final Map<Object, Место> места = new IdentityHashMap<Object, Место>();
    private boolean спит;
    private static final long НЕ_ЗНАЕМ = Long.MIN_VALUE;
    private long звучалоВ = Long.MIN_VALUE;
    private final ArrayDeque<Прозвучала> прозвучали = new ArrayDeque<>();
    static final int МУРЧАТЬ = 70;
    private String текст = "";
    private String russian;
    private String english;
    private String какСейчас = "спокойно";
    private int номерСейчас;

    public Bubble(MobEntity who, TrackedData<NbtCompound> ключ) {
        this.who = who;
        this.КЛЮЧ = ключ;
    }

    public static NbtCompound начало() {
        return Bubble.сложить("", "спокойно", 0);
    }

    public void сказать(Lines.Фраза фраза, Object чья) {
        this.сказать(фраза, чья, false);
    }

    public void сказатьСЛицом(Lines.Фраза фраза, Object чья) {
        this.сказать(фраза, чья, true, null);
    }

    public void сказатьСЛицом(Lines.Фраза фраза, Object чья, String место) {
        this.сказать(фраза, чья, true, место);
    }

    public String откуда() {
        return this.откуда;
    }

    private boolean ставитьЛицо(BoryaEntity боря, float секунд) {
        if (!боря.eyes().охотится()) {
            return true;
        }
        if (!Lines.БОЙ_СЗАДИ.getPath().equals(this.место)) {
            return false;
        }
        боря.eyes().обязательное(секунд);
        return true;
    }

    private void сказать(Lines.Фраза фраза, Object чья, boolean лицо) {
        this.сказать(фраза, чья, лицо, null);
    }

    private void сказать(Lines.Фраза фраза, Object чья, boolean лицо, String место) {
        BoryaEntity тихий;
        BoryaEntity боря;
        MobEntity mobEntity;
        if (this.спит || фраза.куски().isEmpty()) {
            return;
        }
        String откуда = null;
        if (ActionLog.пишет()) {
            String где = Откуда.где();
            String string = место == null ? где : (откуда = где == null || где.isEmpty() ? место : где + " · " + место);
        }
        if ((mobEntity = this.who) instanceof BoryaEntity && (боря = (BoryaEntity)mobEntity).злитсяМолчит(чья)) {
            return;
        }
        mobEntity = this.who;
        if (mobEntity instanceof BoryaEntity && (тихий = (BoryaEntity)mobEntity).молчитБезТебя()) {
            this.вЛог("не сказана: дома, тебя рядом нет", фраза, чья, место);
            return;
        }
        if (this.говорит()) {
            this.ждут.add(new Ждёт(фраза, чья, лицо, откуда, место, this.who.getWorld().getTime()));
            trimWaiting(this.who.getWorld().getTime());
            this.вЛог("ждёт очереди", фраза, чья, место);
            return;
        }
        this.начать(фраза, чья, лицо, откуда, место);
    }

    private void вЛог(String что, Lines.Фраза фраза, Object чья, String место) {
        if (!(this.who instanceof BoryaEntity) || фраза == null) {
            return;
        }
        McFriend.LOGGER.info("Боря: фраза {} — «{}» ({}{}, {})", new Object[]{что, фраза.текст(), место == null ? "" : место + ", ", фраза.тебе() ? "тебе" : "в пространство", чья == null ? "ничья" : чья.getClass().getSimpleName()});
    }

    public void неДальше(Object чья, Vec3d точка, double блоков) {
        if (чья != null) {
            this.места.put(чья, new Место(точка, блоков));
        }
    }

    public void безМеста(Object чья) {
        this.места.remove(чья);
    }

    private void начать(Lines.Фраза фраза, Object чья, boolean лицо, String откуда, String место) {
        BoryaEntity вТьме;
        Место место0;
        BoryaEntity боря;
        BoryaEntity тихий;
        MobEntity mobEntity = this.who;
        if (this.спит || mobEntity instanceof BoryaEntity borya && borya.злитсяМолчит(чья)) {
            this.тебеЖдёт = null;
            this.места.remove(чья);
            this.паузаПередСледующей();
            return;
        }
        if (mobEntity instanceof BoryaEntity && (тихий = (BoryaEntity)mobEntity).молчитБезТебя()) {
            this.вЛог("не сказана: дома, тебя рядом нет", фраза, чья, место);
            this.тебеЖдёт = null;
            if (чья != null) {
                this.места.remove(чья);
            }
            this.паузаПередСледующей();
            return;
        }
        if (фраза.тебе() && (mobEntity = this.who) instanceof BoryaEntity && (боря = (BoryaEntity)mobEntity).тебяНеВидит(чья)) {
            if (this.тебеЖдёт == null || this.тебеЖдёт.фраза() != фраза) {
                this.тебеЖдёт = new Ждёт(фраза, чья, лицо, откуда, место, this.who.getWorld().getTime());
                this.тебеЖдётДо = this.who.getWorld().getTime() + 100L;
                this.вЛог("ждёт, пока увидит тебя", фраза, чья, место);
            }
            return;
        }
        Место место2 = место0 = чья == null ? null : this.места.remove(чья);
        if (место0 != null && this.who.getPos().distanceTo(место0.точка()) > место0.блоков()) {
            McFriend.LOGGER.info("Боря: фраза не сказана — отошёл от места на {} бл, а говорить её не дальше {}", String.format(Locale.ROOT, "%.1f", this.who.getPos().distanceTo(место0.точка())), место0.блоков());
            this.тебеЖдёт = null;
            this.паузаПередСледующей();
            return;
        }
        this.тебеЖдёт = null;
        MobEntity mobEntity2 = this.who;
        if (mobEntity2 instanceof BoryaEntity && (вТьме = (BoryaEntity)mobEntity2).постройки().тьма()) {
            фраза = фраза.тон("страх", null);
        }
        this.откуда = откуда;
        this.место = место;
        this.очередь.clear();
        this.чья = чья;
        this.кусок = -1;
        this.между = false;
        this.лицоВедёт = лицо;
        this.фразаСейчас = фраза;
        this.лицоСейчас = 0;
        this.вЛог("говорит", фраза, чья, место);
        this.прозвучали.addFirst(new Прозвучала(фраза.текст(), this.who.getWorld().getTime(), место));
        while (this.прозвучали.size() > 3) {
            this.прозвучали.removeLast();
        }
        if (фраза.вена() && (mobEntity2 = this.who) instanceof BoryaEntity) {
            BoryaEntity злой = (BoryaEntity)mobEntity2;
            злой.вена(фраза.длится());
        }
        if (лицо && фраза.неМоргает() && (mobEntity2 = this.who) instanceof BoryaEntity) {
            BoryaEntity боря2 = (BoryaEntity)mobEntity2;
            боря2.eyes().неМоргать(Math.round(фраза.длится() * 20.0f) + 10);
        }
        this.очередь.addAll(фраза.куски());
        if (фраза.тебе() && (mobEntity2 = this.who) instanceof BoryaEntity) {
            BoryaEntity тебеБоря = (BoryaEntity)mobEntity2;
            тебеБоря.тебеЗазвучала(фраза, чья);
        }
        this.осталось = 0;
        this.дальше();
    }

    public void сказать(String фраза, String настроение, Object чья) {
        String как = настроение == null || настроение.isBlank() ? "спокойно" : настроение;
        ArrayList<Lines.Кусок> куски = new ArrayList<Lines.Кусок>();
        for (String кусок : Bubble.нарезать(фраза)) {
            куски.add(new Lines.Кусок(кусок, 0, как));
        }
        this.сказать(new Lines.Фраза(куски, 0, как), чья);
    }

    public void сказать(String фраза, String настроение) {
        this.сказать(фраза, настроение, null);
    }

    public void сказать(String фраза) {
        this.сказать(фраза, "спокойно", null);
    }

    public static float секунд(String фраза) {
        int тиков = 0;
        for (String кусок : Bubble.нарезать(фраза)) {
            тиков += Bubble.висеть(кусок);
        }
        return (float)тиков / 20.0f;
    }

    public Lines.Фраза фразаСейчас() {
        return this.фразаСейчас;
    }

    public boolean говорит() {
        return this.осталось > 0 || !this.очередь.isEmpty() || !this.ждут.isEmpty() || this.тебеЖдёт != null;
    }

    private boolean звучит() {
        return !this.между && (this.осталось > 0 || !this.очередь.isEmpty());
    }

    public Object чья() {
        return this.звучит() ? this.чья : null;
    }

    public boolean моя(Object чья) {
        if (чья == null) {
            return false;
        }
        if (this.звучит() && this.чья == чья || this.тебеЖдёт != null && this.тебеЖдёт.чья() == чья) {
            return true;
        }
        for (Ждёт ж : this.ждут) {
            if (ж.чья() != чья) continue;
            return true;
        }
        return false;
    }

    public int кусок() {
        return this.звучит() ? this.кусок : -1;
    }

    public void спит(boolean спит) {
        this.спит(спит, false);
    }

    public void спит(boolean спит, boolean досказать) {
        this.спит = спит;
        if (спит) {
            if (досказать) {
                this.ждут.clear();
                this.тебеЖдёт = null;
                this.места.clear();
            } else {
                this.замолчать();
            }
        }
    }

    public void замолчать() {
        if (this.фразаСейчас != null) {
            this.вЛог("оборвана (замолчал)", this.фразаСейчас, this.чья, this.место);
        }
        for (Ждёт ж : this.ждут) {
            this.вЛог("выброшена из очереди (замолчал)", ж.фраза(), ж.чья(), ж.место());
        }
        if (this.тебеЖдёт != null) {
            this.вЛог("выброшена, ждала тебя (замолчал)", this.тебеЖдёт.фраза(), this.тебеЖдёт.чья(), this.тебеЖдёт.место());
        }
        this.ждут.clear();
        this.тебеЖдёт = null;
        this.места.clear();
        this.стихнуть();
    }

    private void стихнуть() {
        MobEntity mobEntity;
        if (this.лицоВедёт && this.лицоСейчас != 0 && (mobEntity = this.who) instanceof BoryaEntity) {
            BoryaEntity боря = (BoryaEntity)mobEntity;
            боря.eyes().погасить(this.лицоСейчас);
        }
        this.лицоВедёт = false;
        this.фразаСейчас = null;
        this.лицоСейчас = 0;
        this.лицоЖдёт = 0;
        this.очередь.clear();
        this.осталось = 0;
        this.чья = null;
        this.кусок = -1;
        this.между = false;
        this.положить("");
    }

    public void оборвать(Object чья) {
        if (чья == null) {
            return;
        }
        for (Ждёт ж2 : this.ждут) {
            if (ж2.чья() != чья) continue;
            this.вЛог("выброшена из очереди (дело кончилось)", ж2.фраза(), ж2.чья(), ж2.место());
        }
        this.ждут.removeIf(ж -> ж.чья() == чья);
        this.места.remove(чья);
        if (this.тебеЖдёт != null && this.тебеЖдёт.чья() == чья) {
            this.вЛог("выброшена, ждала тебя (дело кончилось)", this.тебеЖдёт.фраза(), чья, this.тебеЖдёт.место());
            this.тебеЖдёт = null;
            this.паузаПередСледующей();
        }
        if (this.звучит() && this.чья == чья) {
            this.вЛог("оборвана (дело кончилось)", this.фразаСейчас, чья, this.место);
            this.стихнуть();
            this.паузаПередСледующей();
        }
    }

    public long молчит() {
        long сейчас = this.who.getWorld().getTime();
        if (this.звучалоВ == Long.MIN_VALUE || this.звучалоВ > сейчас) {
            this.звучалоВ = сейчас;
        }
        return this.звучит() ? 0L : сейчас - this.звучалоВ;
    }

    public void молчитДляПроверки(long тиков) {
        this.звучалоВ = this.who.getWorld().getTime() - тиков;
    }

    public List<Прозвучала> прозвучали() {
        return List.copyOf(this.прозвучали);
    }

    public void tick() {
        BoryaEntity боря;
        MobEntity mobEntity;
        if (this.who.getWorld().isClient) {
            return;
        }
        long сейчас = this.who.getWorld().getTime();
        trimWaiting(сейчас);
        if (this.звучит() || this.звучалоВ == Long.MIN_VALUE) {
            this.звучалоВ = this.who.getWorld().getTime();
        }
        if (this.лицоЖдёт != 0 && (mobEntity = this.who) instanceof BoryaEntity && !(боря = (BoryaEntity)mobEntity).eyes().испугИграет()) {
            long осталосьТиков = this.лицоЖдётДо - this.who.getWorld().getTime();
            if (осталосьТиков > 10L && this.ставитьЛицо(боря, (float)осталосьТиков / 20.0f)) {
                боря.eyes().откудаЛица(this.откуда == null ? null : "фраза: " + this.откуда);
                боря.eyes().лицоРеплики(this.лицоЖдёт, (float)осталосьТиков / 20.0f);
            }
            this.лицоЖдёт = 0;
        }
        if (this.тебеЖдёт != null) {
            BoryaEntity боря2;
            Ждёт ж = this.тебеЖдёт;
            MobEntity mobEntity2 = this.who;
            if (!(mobEntity2 instanceof BoryaEntity) || !(боря2 = (BoryaEntity)mobEntity2).тебяНеВидит(ж.чья())) {
                this.тебеЖдёт = null;
                this.начать(ж.фраза(), ж.чья(), ж.лицо(), ж.откуда(), ж.место());
            } else if (this.who.getWorld().getTime() >= this.тебеЖдётДо) {
                this.тебеЖдёт = null;
                this.места.remove(ж.чья());
                McFriend.LOGGER.info("Боря: фраза тебе не сказана — 5 с не видел тебя");
                this.паузаПередСледующей();
            }
            return;
        }
        if (this.осталось <= 0) {
            return;
        }
        if (--this.осталось <= 0) {
            this.дальше();
        }
    }

    private void trimWaiting(long now) {
        var iterator = ждут.iterator();
        while (iterator.hasNext()) {
            Ждёт entry = iterator.next();
            if (now < entry.когда() || now - entry.когда() > ЖДАТЬ_МАКСИМУМ) {
                iterator.remove();
                if (ждут.stream().noneMatch(other -> other.чья() == entry.чья())) места.remove(entry.чья());
            }
        }
        while (ждут.size() > ЖДАТЬ_ПРЕДЕЛ) {
            Ждёт entry = ждут.removeFirst();
            if (ждут.stream().noneMatch(other -> other.чья() == entry.чья())) места.remove(entry.чья());
            this.вЛог("выброшена из очереди (слишком много)", entry.фраза(), entry.чья(), entry.место());
        }
    }

    private void паузаПередСледующей() {
        if (!this.ждут.isEmpty()) {
            this.между = true;
            this.осталось = 10;
        }
    }

    private void дальше() {
        if (this.между) {
            this.между = false;
            Ждёт следующая = this.ждут.poll();
            if (следующая != null) {
                this.начать(следующая.фраза(), следующая.чья(), следующая.лицо(), следующая.откуда(), следующая.место());
            }
            return;
        }
        Lines.Кусок часть = this.очередь.poll();
        if (часть != null && часть.пауза() > 0) {
            // Pure pause chunks must not emit a blank subtitle or another meow.
            if (!часть.текст().isEmpty() || часть.мурчит()) {
                this.очередь.addFirst(new Lines.Кусок(часть.текст(), часть.взгляд(), часть.голос(), 0, часть.моргнуть(), часть.russian(), часть.english()));
            }
            this.осталось = часть.пауза();
            return;
        }
        if (часть == null) {
            this.чья = null;
            this.кусок = -1;
            this.лицоВедёт = false;
            this.фразаСейчас = null;
            this.лицоСейчас = 0;
            this.лицоЖдёт = 0;
            this.положить("");
            this.паузаПередСледующей();
            return;
        }
        String кусок = часть.текст();
        this.настроение = часть.голос() == null || часть.голос().isBlank() ? "спокойно" : часть.голос();
        this.осталось = Bubble.висеть(часть);
        ++this.номер;
        ++this.кусок;
        this.положить(кусок, часть);
        if (this.лицоВедёт) {
            this.лицоКуска(часть);
        }
    }

    private void лицоКуска(Lines.Кусок часть) {
        int лицо;
        BoryaEntity боря;
        block13: {
            block12: {
                MobEntity mobEntity = this.who;
                if (!(mobEntity instanceof BoryaEntity)) break block12;
                боря = (BoryaEntity)mobEntity;
                if (this.фразаСейчас != null) break block13;
            }
            return;
        }
        if (часть.моргнуть()) {
            боря.eyes().моргнутьСейчас();
        }
        if ((лицо = часть.взгляд()) == this.лицоСейчас && (лицо == 0 || this.лицоЖдёт != 0 || боря.eyes().выходкаСейчас() == лицо)) {
            return;
        }
        this.лицоЖдёт = 0;
        if (лицо != 0 && лицо != 5 && боря.eyes().испугИграет()) {
            this.лицоЖдёт = лицо;
            this.лицоЖдётДо = this.who.getWorld().getTime() + (long)Math.round(this.фразаСейчас.держать(this.кусок) * 20.0f);
            this.лицоСейчас = лицо;
            return;
        }
        if (лицо != 0) {
            float секунд = this.фразаСейчас.держать(this.кусок);
            if (!this.ставитьЛицо(боря, секунд)) {
                this.лицоСейчас = 0;
                return;
            }
            боря.eyes().откудаЛица(this.откуда == null ? null : "фраза: " + this.откуда);
            if (боря.eyes().выходкаСейчас() == лицо) {
                боря.eyes().продлитьРеплики(лицо, секунд);
            } else {
                боря.eyes().лицоРеплики(лицо, секунд);
            }
        } else if (this.лицоСейчас != 0) {
            боря.eyes().погасить(this.лицоСейчас);
        }
        this.лицоСейчас = лицо;
    }

    public int лицоРеплики() {
        return this.лицоВедёт && this.звучит() ? this.лицоСейчас : 0;
    }

    // Preserve authored capitalization, including emphasis, names and continuations.
    private void положить(String текст) {
        положить(текст, null);
    }

    private void положить(String текст, Lines.Кусок part) {
        NbtCompound data = Bubble.сложить(текст, this.настроение, this.номер);
        if (part != null) {
            if (part.russian() != null) data.putString("ru", part.russian());
            if (part.english() != null) data.putString("en", part.english());
        }
        this.who.getDataTracker().set(this.КЛЮЧ, data);
    }

    static int висеть(String кусок) {
        int тиков = 10 + Math.round((float)кусок.length() * 3.2f);
        return Math.max(24, Math.min(240, тиков));
    }

    static int висеть(Lines.Кусок кусок) {
        return кусок.мурчит() ? 70 : кусок.текст().isEmpty() ? 0 : Bubble.висеть(кусок.текст());
    }

    static List<String> нарезать(String фраза) {
        ArrayList<String> куски = new ArrayList<String>();
        if (фраза == null) {
            return куски;
        }
        StringBuilder кусок = new StringBuilder();
        boolean inTag = false;
        for (int i = 0; i < фраза.length(); ++i) {
            char з = фраза.charAt(i);
            кусок.append(з);
            if (з == '[') inTag = true;
            if (з == ']') { inTag = false; continue; }
            if (inTag) continue;
            if (з != '.' && з != '!' && з != '?' && з != '…') continue;
            while (i + 1 < фраза.length() && ".!?…".indexOf(фраза.charAt(i + 1)) >= 0) {
                кусок.append(фраза.charAt(++i));
            }
            Bubble.добавить(куски, кусок);
        }
        Bubble.добавить(куски, кусок);
        return куски;
    }

    private static void добавить(List<String> куски, StringBuilder кусок) {
        String готово = кусок.toString().trim();
        if (!готово.isEmpty() && готово.chars().anyMatch(Character::isLetterOrDigit)) {
            куски.add(готово);
        }
        кусок.setLength(0);
    }

    private static NbtCompound сложить(String текст, String настроение, int номер) {
        NbtCompound свёрток = new NbtCompound();
        свёрток.putString("т", текст);
        свёрток.putString("как", настроение);
        свёрток.putInt("н", номер);
        return свёрток;
    }

    public void число(TrackedData<?> ключ) {
        if (this.КЛЮЧ.equals(ключ)) {
            this.разобрать();
        }
    }

    public void числа(List<DataTracker.SerializedEntry<?>> список) {
        for (DataTracker.SerializedEntry<?> ч : список) {
            if (ч.id() != this.КЛЮЧ.id()) continue;
            this.разобрать();
            return;
        }
    }

    private void разобрать() {
        NbtCompound свёрток = (NbtCompound)this.who.getDataTracker().get(this.КЛЮЧ);
        this.текст = свёрток.getString("т");
        this.russian = свёрток.contains("ru", 8) ? свёрток.getString("ru") : null;
        this.english = свёрток.contains("en", 8) ? свёрток.getString("en") : null;
        this.какСейчас = свёрток.getString("как");
        this.номерСейчас = свёрток.getInt("н");
    }

    public String текст() {
        return this.who.getWorld().isClient ? текстДля(Язык.код()) : this.текст;
    }

    public String текстДля(String locale) {
        String localized = "en_us".equals(Язык.normalize(locale)) ? english : russian;
        return localized == null ? this.текст : localized;
    }

    public String настроение() {
        return this.какСейчас;
    }

    public int номер() {
        return this.номерСейчас;
    }

    private record Ждёт(Lines.Фраза фраза, Object чья, boolean лицо, String откуда, String место, long когда) {
    }

    private record Место(Vec3d точка, double блоков) {
    }

    public record Прозвучала(String текст, long когда, String место) {
    }
}

