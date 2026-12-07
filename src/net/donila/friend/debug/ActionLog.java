package net.donila.friend.debug;

import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.face.Eyes;
import net.donila.friend.face.Trick;
import net.donila.friend.move.Move;
import net.donila.friend.move.Route;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class ActionLog {
    private static final int ХРАНИТЬ = 10;
    private static final int ПУЛЬС = 100;
    private static final float ДРОЖЬ = 0.3f;
    private static final double ШАГ = 0.02;
    private static final int НА_ХОДУ = 10;
    private static final DateTimeFormatter ЧАСЫ = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String LEVEL = System.getProperty("mcfriend.actionlog", "off").toLowerCase(Locale.ROOT);
    private static final boolean TRACE = LEVEL.equals("trace") || LEVEL.equals("true");
    private static final boolean ВЫКЛЮЧЕН = !TRACE && !LEVEL.equals("events");
    private static AsyncActionWriter писатель;
    private static final Map<Integer, Было> БЫЛО;
    private static final int ДОЛГО_ИЩЕТ = 10;
    private static AsyncActionWriter писательКлиента;
    private static final Map<Integer, float[]> БЫЛО_КЛИЕНТ;
    private static final Map<Integer, Vec3d> ГДЕ_КЛИЕНТ;
    private static final DateTimeFormatter ЧАСЫ_МС;

    private ActionLog() {
    }

    public static boolean пишет() {
        return !ВЫКЛЮЧЕН && (писатель == null || !писатель.failed());
    }

    private static String откуда(String где) {
        return где == null || где.isEmpty() ? "" : "   ← " + где;
    }

    public static void тик(BoryaEntity who) {
        boolean двигались;
        boolean ищет;
        Lines.Фраза фраза;
        int лицо;
        boolean голова;
        Entity стережёт;
        String почему;
        String дело;
        if (ВЫКЛЮЧЕН || (писатель != null && писатель.failed()) || who.getWorld().isClient || who.getCommandTags().contains("mcfriend_povtor")) {
            return;
        }
        Было было = БЫЛО.computeIfAbsent(who.getId(), id -> new Было());
        long сейчас = who.getWorld().getTime();
        if (было.тик0 < 0L) {
            было.тик0 = сейчас;
            было.где = who.getPos();
            было.поворот = who.getHeadYaw();
            было.тело = who.bodyYaw;
            было.наклон = who.getPitch();
            было.пульс = сейчас;
            ActionLog.писать(who, было, сейчас, "НАЧАЛО", "Боря в " + ActionLog.где(who));
        }
        if (!(дело = who.tasks().now()).equals(было.дело)) {
            было.дело = дело;
            ActionLog.писать(who, было, сейчас, "ДЕЛО", дело + ActionLog.откуда(who.tasks().откуда()));
        }
        Object цель = who.eyes().кто() != null ? who.eyes().кто() : who.eyes().точка();
        boolean глазами = who.eyes().глазами();
        if (цель != было.цель || глазами != было.глазами) {
            было.цель = цель;
            было.глазами = глазами;
            ActionLog.писать(who, было, сейчас, "ВЗГЛЯД", ActionLog.взгляд(who, цель, глазами) + ActionLog.откуда(who.eyes().откудаВзгляда()));
        }
        String string = почему = (стережёт = who.eyes().стережёт()) != null ? "" : who.враги().почемуНеСтережёт(who);
        if (стережёт != было.стережёт || !почему.equals(было.почему)) {
            было.стережёт = стережёт;
            было.почему = почему;
            ActionLog.писать(who, было, сейчас, "СЛЕДИТ", (String)(стережёт != null ? ActionLog.следит(who, стережёт) : "никого" + (String)(почему.isEmpty() ? "" : " — " + почему)));
        }
        if ((голова = who.eyes().ведётГолову()) != было.голова) {
            было.голова = голова;
            ActionLog.писать(who, было, сейчас, "ГОЛОВА", голова ? "пошла" : "встала");
        }
        if ((лицо = Math.abs(who.eyes().face().trick())) != было.лицо) {
            было.лицо = лицо;
            ActionLog.писать(who, было, сейчас, "ЛИЦО", ActionLog.имяЛица(лицо) + (лицо == 0 ? "" : ActionLog.откуда(who.eyes().откудаЛица())));
        }
        if ((фраза = who.bubble().фразаСейчас()) != null && фраза != было.фраза) {
            ActionLog.писать(who, было, сейчас, "ГОВОРИТ", "«" + фраза.текст() + "»" + ActionLog.откуда(who.bubble().откуда()));
        }
        было.фраза = фраза;
        было.говорит = who.bubble().говорит();
        Vec3d где = who.getPos();
        boolean идёт = где.squaredDistanceTo(было.где) > 4.0E-4;
        было.где = где;
        if (идёт != было.идёт) {
            было.идёт = идёт;
            ActionLog.писать(who, было, сейчас, идёт ? "ИДЁТ" : "СТОИТ", "");
        }
        boolean щит = who.щитПоднят();
        boolean держит = who.isBlocking();
        if (щит != было.щит) {
            было.щит = щит;
            if (щит) {
                было.щитС = сейчас;
                ActionLog.писать(who, было, сейчас, "ЩИТ", "поднял" + ActionLog.откуда(who.щитГде()));
            } else {
                было.щитОпущенВ = сейчас;
                ActionLog.писать(who, было, сейчас, "ЩИТ", "опустил, был поднят " + (сейчас - было.щитС) + " тиков" + ActionLog.откуда(who.щитГде()));
            }
        }
        if (держит != было.держит) {
            было.держит = держит;
            if (держит) {
                ActionLog.писать(who, было, сейчас, "ЩИТ", "держит: поднят " + (сейчас - было.щитС) + " тиков");
            }
        }
        if ((ищет = who.ищетДорогу()) && !было.ищет) {
            было.ищет = true;
            было.ищетС = сейчас;
            было.долго = false;
        } else if (ищет && !было.долго && сейчас - было.ищетС >= 10L) {
            было.долго = true;
            ActionLog.писать(who, было, сейчас, "ДОРОГА", "ищет уже " + (сейчас - было.ищетС) + " тиков, стоит" + ActionLog.до(who.цельХода()));
        } else if (!ищет && было.ищет) {
            было.ищет = false;
            if (было.долго && !who.getRoute().isEmpty()) {
                ActionLog.писать(who, было, сейчас, "ДОРОГА", "нашёл за " + (сейчас - было.ищетС) + " тиков" + ActionLog.до(who.цельХода()));
            }
        }
        Weather.Сводка погода = who.погода().сейчас();
        if (было.погода == null || !погода.тоЖе(было.погода)) {
            было.погода = погода;
            ActionLog.писать(who, было, сейчас, "ПОГОДА", погода.словами());
        }
        float поворот = who.getHeadYaw();
        float тело = who.bodyYaw;
        float наклон = who.getPitch();
        float дПоворот = MathHelper.wrapDegrees((float)(поворот - было.поворот));
        float дТело = MathHelper.wrapDegrees((float)(тело - было.тело));
        float дНаклон = наклон - было.наклон;
        boolean bl = двигались = Math.abs(дПоворот) > 0.3f || Math.abs(дТело) > 0.3f || Math.abs(дНаклон) > 0.3f;
        if (TRACE && (двигались || идёт)) {
            ActionLog.писать(who, было, сейчас, "ТИК", ActionLog.тик(who, поворот, дПоворот, тело, дТело, наклон, дНаклон, где, было.гдеТик));
        
        }
        было.гдеТик = где;
        было.поворот = поворот;
        было.тело = тело;
        было.наклон = наклон;
        if (TRACE && сейчас - было.пульс >= 100L) {
            было.пульс = сейчас;
            ActionLog.писать(who, было, сейчас, "ПУЛЬС", String.format(Locale.ROOT, "голова %.1f тело %.1f наклон %.1f · %s", Float.valueOf(поворот), Float.valueOf(тело), Float.valueOf(наклон), ActionLog.где(who)));
        }
    }

    private static String тик(BoryaEntity who, float голова, float дГолова, float тело, float дТело, float наклон, float дНаклон, Vec3d где, Vec3d был) {
        StringBuilder с = new StringBuilder(String.format(Locale.ROOT, "голова %.1f (%+.1f) наклон %.1f (%+.1f) тело %.1f (%+.1f) ход %.1f", Float.valueOf(MathHelper.wrapDegrees((float)голова)), Float.valueOf(дГолова), Float.valueOf(наклон), Float.valueOf(дНаклон), Float.valueOf(MathHelper.wrapDegrees((float)тело)), Float.valueOf(дТело), Float.valueOf(MathHelper.wrapDegrees((float)who.getYaw()))));
        if (был != null) {
            double dx = где.x - был.x;
            double dz = где.z - был.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            с.append(d > 0.005 ? String.format(Locale.ROOT, " | сдвиг %.0f° %.3f бл, вверх %+.2f", Float.valueOf(MathHelper.wrapDegrees((float)((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0)))), d, где.y - был.y) : " | на месте");
        }
        с.append(who.isOnGround() ? ", земля" : ", воздух");
        Vec3d цель = who.eyes().итогЦель();
        if (цель != null) {
            Vec3d глаза = who.getEyePos();
            double dx = цель.x - глаза.x;
            double dy = цель.y - глаза.y;
            double dz = цель.z - глаза.z;
            double гор = Math.sqrt(dx * dx + dz * dz);
            float вбок = MathHelper.wrapDegrees((float)((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0) - голова));
            float вниз = (float)(-Math.toDegrees(Math.atan2(dy, гор))) - наклон;
            String мимо = who.eyes().итогМимо();
            с.append(String.format(Locale.ROOT, " | глаза: %s%s, %.1f бл, от головы вбок %+.0f°, %s %.0f°", who.eyes().итогЧей(), мимо.isEmpty() ? "" : " (" + мимо + ")", Math.sqrt(dx * dx + dy * dy + dz * dz), Float.valueOf(вбок), вниз >= 0.0f ? "вниз" : "вверх", Float.valueOf(Math.abs(вниз))));
        } else {
            с.append(" | глаза: никуда");
        }
        Route маршрут = who.getRoute();
        if (!маршрут.isEmpty()) {
            int ход = who.ходМаршрута();
            с.append(String.format(Locale.ROOT, " | маршрут %d/%d", ход, маршрут.size()));
            if (ход >= 0 && ход < маршрут.size()) {
                Move м = маршрут.move(ход);
                с.append(' ').append(м.kind()).append(" → ").append(м.to().toShortString());
            }
        }
        if (who.вПрыжке()) {
            с.append(" | прыжок, в воздухе ").append(who.тиковВВоздухе()).append(" т");
        }
        if (who.бегом()) {
            с.append(" | бегом");
        }
        return с.toString();
    }

    public static void поНему(BoryaEntity who, DamageSource откуда, float было, boolean щит, int щитТиков, boolean держит, boolean вЩит, double толчок) {
        String удар;
        Было б;
        Было было2 = б = ВЫКЛЮЧЕН || (писатель != null && писатель.failed()) ? null : БЫЛО.get(who.getId());
        if (б == null) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        Entity кто = откуда.getAttacker();
        Entity чем = откуда.getSource();
        String имя = чем != null && чем != кто ? чем.getName().getString() + (String)(кто != null ? " от " + кто.getName().getString() : "") : кто.getName().getString();
        String string = удар = вЩит ? "в щит, урона нет" : String.format(Locale.ROOT, "урон %.1f, здоровье %.1f → %.1f", Float.valueOf(было - who.getHealth()), Float.valueOf(было), Float.valueOf(who.getHealth()));
        Object щитом = щит ? "щит поднят " + щитТиков + " тиков, " + (держит ? "держит" : "ещё не держит") : (б.щитОпущенВ >= 0L && сейчас - б.щитОпущенВ <= 40L ? "щит опущен " + (сейчас - б.щитОпущенВ) + " тиков назад" + ActionLog.откуда(who.щитГде()) : (who.getOffHandStack().isOf(Items.SHIELD) ? "щит в руке, опущен" : "щита в руке нет"));
        Vec3d точка = откуда.getPosition();
        String сторона = "";
        if (точка != null) {
            float туда = (float)Math.toDegrees(Math.atan2(точка.z - who.getZ(), точка.x - who.getX())) - 90.0f;
            float вбок = MathHelper.wrapDegrees((float)(туда - who.getHeadYaw()));
            сторона = String.format(Locale.ROOT, " · %s, вбок %+.0f° от головы%s", Math.abs(вбок) < 90.0f ? "спереди" : (Math.abs(вбок) < 135.0f ? "сбоку" : "сзади"), Float.valueOf(вбок), кто != null ? String.format(Locale.ROOT, ", %s в %.1f бл", кто.getName().getString(), Float.valueOf(кто.distanceTo((Entity)who))) : "");
        }
        ActionLog.писать(who, б, сейчас, "ПО НЕМУ", имя + " · " + удар + String.format(Locale.ROOT, ", толчок %.2f", толчок) + " · " + (String)щитом + сторона);
    }

    public static void дорогиНет(BoryaEntity who, BlockPos куда) {
        Было б;
        Было было = б = ВЫКЛЮЧЕН || (писатель != null && писатель.failed()) ? null : БЫЛО.get(who.getId());
        if (б == null) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        ActionLog.писать(who, б, сейчас, "ДОРОГА", "нет" + ActionLog.до(куда) + (String)(б.ищет ? ", искал " + (сейчас - б.ищетС) + " тиков" : ""));
    }

    public static void отскок(BoryaEntity who, Entity от, BlockPos куда) {
        String string;
        Было б;
        Было было = б = ВЫКЛЮЧЕН || (писатель != null && писатель.failed()) ? null : БЫЛО.get(who.getId());
        if (б == null) {
            return;
        }
        if (от instanceof CreeperEntity) {
            CreeperEntity крипер = (CreeperEntity)от;
            string = String.format(Locale.ROOT, ", раздут %.2f%s", Float.valueOf(крипер.getClientFuseTime(1.0f)), крипер.getFuseSpeed() > 0 || крипер.isIgnited() ? ", шипит" : "");
        } else {
            string = "";
        }
        String раздут = string;
        ActionLog.писать(who, б, who.getWorld().getTime(), "ОТСКОК", String.format(Locale.ROOT, "от %s в %.1f бл%s: бегом%s", от.getName().getString(), Float.valueOf(от.distanceTo((Entity)who)), раздут, ActionLog.до(куда)));
    }

    public static void вбок(BoryaEntity who, Entity стрелок, int натягивал, String куда) {
        Было б;
        Было было = б = ВЫКЛЮЧЕН || (писатель != null && писатель.failed()) ? null : БЫЛО.get(who.getId());
        if (б == null) {
            return;
        }
        ActionLog.писать(who, б, who.getWorld().getTime(), "ВБОК", String.format(Locale.ROOT, "от %s в %.1f бл, натягивает %d тиков: %s", стрелок.getName().getString(), Float.valueOf(стрелок.distanceTo((Entity)who)), натягивал, куда));
    }

    private static String до(BlockPos куда) {
        return куда == null ? "" : " до " + куда.getX() + " " + куда.getY() + " " + куда.getZ();
    }

    public static void бьёт(BoryaEntity who, Entity кого, boolean попал, float было, float стало, boolean вПрыжке) {
        Было б;
        Было было2 = б = ВЫКЛЮЧЕН || (писатель != null && писатель.failed()) ? null : БЫЛО.get(who.getId());
        if (б == null) {
            return;
        }
        String чем = who.getMainHandStack().isEmpty() ? "кулаком" : who.getMainHandStack().getName().getString();
        ActionLog.писать(who, б, who.getWorld().getTime(), "БЬЁТ", кого.getName().getString() + " · " + чем + (вПрыжке ? " · в прыжке" : "") + " · " + (попал ? String.format(Locale.ROOT, "здоровье %.1f → %.1f", Float.valueOf(было), Float.valueOf(стало)) : "не прошёл"));
    }

    private static String взгляд(BoryaEntity who, Object цель, boolean глазами) {
        String object;
        Vec3d vec3d;
        if (цель == null) {
            return "никуда — прямо перед собой";
        }
        if (цель instanceof Entity) {
            Entity кто = (Entity)цель;
            vec3d = кто.getEyePos();
        } else {
            vec3d = (Vec3d)цель;
        }
        Vec3d точка = vec3d;
        Vec3d глаза = who.getEyePos();
        double dx = точка.x - глаза.x;
        double dy = точка.y - глаза.y;
        double dz = точка.z - глаза.z;
        double вбокДаль = Math.sqrt(dx * dx + dz * dz);
        float туда = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float вбок = MathHelper.wrapDegrees((float)(туда - who.getHeadYaw()));
        float вверх = (float)Math.toDegrees(Math.atan2(dy, вбокДаль)) + who.getPitch();
        if (цель instanceof Entity) {
            Entity кто = (Entity)цель;
            object = "на " + кто.getName().getString();
        } else {
            object = String.format(Locale.ROOT, "в точку %.1f %.1f %.1f", точка.x, точка.y, точка.z);
        }
        String что = object;
        return String.format(Locale.ROOT, "%s — вбок %+.0f°, %s %.0f°, %.1f бл · %s", что, Float.valueOf(вбок), вверх >= 0.0f ? "вверх" : "вниз", Float.valueOf(Math.abs(вверх)), Math.sqrt(вбокДаль * вбокДаль + dy * dy), глазами ? "одними глазами" : "с головой");
    }

    private static String следит(BoryaEntity who, Entity кого) {
        String взгляд = ActionLog.взгляд(who, кого, false);
        return взгляд.substring(0, взгляд.lastIndexOf(" · "));
    }

    private static String имяЛица(int лицо) {
        return Trick.имя(лицо);
    }

    private static String где(BoryaEntity who) {
        return String.format(Locale.ROOT, "%.1f %.1f %.1f", who.getX(), who.getY(), who.getZ());
    }

    public static void тикКлиента(BoryaEntity who) {
        if (ВЫКЛЮЧЕН || !TRACE || (писательКлиента != null && писательКлиента.failed()) || !who.getWorld().isClient) {
            return;
        }
        float голова = who.getHeadYaw();
        float тело = who.bodyYaw;
        float наклон = who.getPitch();
        float[] было = БЫЛО_КЛИЕНТ.put(who.getId(), new float[]{голова, тело, наклон});
        Vec3d где = who.getPos();
        Vec3d был = ГДЕ_КЛИЕНТ.put(who.getId(), где);
        if (было == null || был == null) {
            return;
        }
        float дГ = MathHelper.wrapDegrees((float)(голова - было[0]));
        float дТ = MathHelper.wrapDegrees((float)(тело - было[1]));
        float дН = наклон - было[2];
        double dx = где.x - был.x;
        double dz = где.z - был.z;
        double d = Math.sqrt(dx * dx + dz * dz);
        if (Math.abs(дГ) <= 0.3f && Math.abs(дТ) <= 0.3f && Math.abs(дН) <= 0.3f && d <= 0.02) {
            return;
        }
        AsyncActionWriter куда = ActionLog.писательКлиента();
        if (куда == null) {
            return;
        }
        Eyes глаза = who.eyes();
        куда.offer(String.format(Locale.ROOT, "%s т=%-7d КЛИЕНТ голова %.1f (%+.1f) наклон %.1f (%+.1f) тело %.1f (%+.1f) | %s | зрачки Л %+.2f %+.2f П %+.2f %+.2f%n", LocalTime.now().format(ЧАСЫ_МС), who.age, Float.valueOf(MathHelper.wrapDegrees((float)голова)), Float.valueOf(дГ), Float.valueOf(наклон), Float.valueOf(дН), Float.valueOf(MathHelper.wrapDegrees((float)тело)), Float.valueOf(дТ), d > 0.005 ? String.format(Locale.ROOT, "сдвиг %.0f° %.3f бл", Float.valueOf(MathHelper.wrapDegrees((float)((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0)))), d) : "на месте", Float.valueOf(глаза.зрачокХ(true)), Float.valueOf(глаза.зрачокУ(true)), Float.valueOf(глаза.зрачокХ(false)), Float.valueOf(глаза.зрачокУ(false))));
    }

    private static AsyncActionWriter писательКлиента() {
        if (писательКлиента == null) писательКлиента = open("клиент");
        return писательКлиента;
    }

    private static AsyncActionWriter open(String side) {
        Path directory = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("действия").resolve(side);
        return new AsyncActionWriter(directory, message -> McFriend.LOGGER.warn("{}", message));
    }

    private static void писать(BoryaEntity who, Было было, long сейчас, String что, String подробно) {
        if (писатель == null) писатель = open("сервер");
        писатель.offer(String.format(Locale.ROOT, "%s т=%-7d #%d %-8s %s%n",
                LocalTime.now().format(ЧАСЫ), сейчас - было.тик0, who.getId(), что, подробно));
    }

    public static void forget(BoryaEntity who) {
        if (who.getWorld().isClient) {
            БЫЛО_КЛИЕНТ.remove(who.getId());
            ГДЕ_КЛИЕНТ.remove(who.getId());
        } else {
            БЫЛО.remove(who.getId());
        }
    }

    public static void stopServer() {
        БЫЛО.clear();
        if (писатель != null) { писатель.close(); писатель = null; }
    }

    public static void stopClient() {
        БЫЛО_КЛИЕНТ.clear();
        ГДЕ_КЛИЕНТ.clear();
        if (писательКлиента != null) { писательКлиента.close(); писательКлиента = null; }
    }

    static {
        БЫЛО = new HashMap<Integer, Было>();
        БЫЛО_КЛИЕНТ = new HashMap<Integer, float[]>();
        ГДЕ_КЛИЕНТ = new HashMap<Integer, Vec3d>();
        ЧАСЫ_МС = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    }

    private static final class Было {
        long тик0 = -1L;
        String дело = "";
        Object цель;
        boolean глазами;
        Entity стережёт;
        String почему = "";
        boolean голова;
        int лицо;
        boolean говорит;
        Lines.Фраза фраза;
        boolean идёт;
        float поворот;
        float тело;
        float наклон;
        Vec3d где;
        long пульс;
        Weather.Сводка погода;
        boolean щит;
        boolean держит;
        long щитС = -1L;
        long щитОпущенВ = -1L;
        boolean ищет;
        long ищетС;
        boolean долго;
        Vec3d гдеТик;

        private Было() {
        }
    }
}

