/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.lang.reflect.Field;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Проверка;
import net.donila.friend.debug.ПроверкаВторой;
import net.donila.friend.debug.ПроверкаГолод;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.mind.Settings;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class ПроверкаДвенадцатое {
    static final int ПОЛЕ_X = 4780;
    static final int ПОЛЕ_Z = -3100;
    static final int СУША_X = 4604;
    static final int СУША_Z = -2876;
    static final int ДАЛЬ_X = 4366;
    static final int ДАЛЬ_Z = -2888;
    static final int У_МОРЯ_X = 1785;
    static final int У_МОРЯ_Z = -626;
    static final int ОЗЕРО_X = 4600;
    static final int ОЗЕРО_Z = -3150;
    static final BlockPos ДЕРЕВО = new BlockPos(1803, 70, -835);
    public static final List<Проверка.Пункт> ПУНКТЫ = List.of(new Проверка.Пункт("Проверка: еда от тебя, пока ищет зверя", "Боря голоден и ищет зверя, зверей вокруг нет. У тебя 4 жареные курицы. Подойди к Боре, пока он ищет, и кинь ему одну (Q), глядя на него, хоть на бегу.", "Бросает искать, идёт к курице и сразу берёт её, благодарит и ест. Пока ты не кинул, ходит по округе, ищет зверя.", с -> ПроверкаГолод.голодный(с, 4.0, б -> ПроверкаДвенадцатое.тебе(с, new ItemStack((ItemConvertible)Items.COOKED_CHICKEN, 4)))), new Проверка.Пункт("Проверка: долго шёл к тебе", "Боря в 70 блоках к западу от тебя и будто уже 10 минут идёт к тебе. «Иди за мной» включена. Стой на месте и жди, пока он дойдёт.", "Идёт к тебе (может незаметно появиться поближе). Подойдя, радостно говорит, что долго шёл, например «Наконец-то мы вместе! Я так скучал.». Один раз.", с -> с.поле(4780, -3100, 70).заТобой().через(5, б -> б.разлука().врозь(12040L))), new Проверка.Пункт("Проверка: под деревом после дождя", "Боря под тем самым деревом из игры, на острове. Ты на берегу в 210 блоках к югу. Идёт дождь, «Иди за мной» включена. Через 15 секунд дождь кончится. Открой окно на H и смотри.", "Кончился дождь, и Боря сразу выходит из-под дерева и идёт к тебе, дальше плывёт: в окне «Где он: в N блоках от тебя», и N становится меньше. На месте не стоит.", ПроверкаДвенадцатое::подДеревом), new Проверка.Пункт("Проверка: окно H, Боря издалека", "Боря в 240 блоках к западу и идёт к тебе, «Иди за мной» включена. Открой окно на H и смотри минуту.", "Боря в окне идёт ровно, без рывков. Голова смотрит туда, куда он идёт, а не в твою сторону. В рамке «Где он: в N блоках от тебя», N становится меньше.", с -> ПроверкаДвенадцатое.далеко(с).заТобой().через(3, ПроверкаДвенадцатое::неБылРядом)), new Проверка.Пункт("Проверка: окно H, Боря под водой", "Боря нырнул в озеро прямо у тебя. Сразу открой окно на H. Пока он глубоко, камера окна под водой; у поверхности опусти её мышью.", "Камера окна под водой: всё в синей дымке цвета воды, как в игре, видно ближе, неба нет. Сперва темнее и гуще, через несколько секунд светлее, как у тебя, когда ныряешь. Борю видно. Камера над водой: Борю видно сквозь воду, круглой дыры в воде нет.", с -> с.уОзера(4600, -3150).через(10, б -> {
        int y = ПроверкаДвенадцатое.рельеф(с.мир, 4600, -3150);
        б.requestTeleport(4600.5, y - 4, -3155.5);
    })), new Проверка.Пункт("Проверка: окно H, вещи рядом с Борей", "Боря рядом и ждёт. Вокруг него вещи на земле, стрела, лодка, вагонетка и шарики опыта. Открой окно на H, покрути камеру мышью.", "В окне видно и вещи на земле (крутятся), и стрелу, и лодку, и вагонетку, и шарики опыта. Мир в окне виден дальше, чем раньше: до 30 блоков от Бори, потом дымка.", с -> ПроверкаДвенадцатое.рядом(с, 6).подождиМеня().через(20, ПроверкаДвенадцатое::вещиВокруг)), new Проверка.Пункт("Проверка: окно H, вещи у Бори издалека", "Боря в 240 блоках к западу, ждёт на месте, вокруг него вещи на земле, стрела, лодка, вагонетка и шарики опыта. Открой окно на H.", "Всё то же видно и издалека: вещи на земле, стрела, лодка, вагонетка, шарики опыта; Боря стоит ровно, без рывков.", с -> ПроверкаДвенадцатое.далеко(с).подождиМеня().через(40, ПроверкаДвенадцатое::вещиВокруг)), new Проверка.Пункт("Проверка: окно H, частицы рядом", "Боря рядом и ждёт, в двух шагах от него горит костёр. В руке у тебя лопата. Открой окно на H, посмотри на дым, потом закрой окно, вскопай пару блоков земли рядом с Борей и снова открой окно.", "В окне виден дым костра. Когда копаешь рядом с Борей, в окне видно, как летят крошки земли (открой окно сразу после удара).", с -> ПроверкаДвенадцатое.рядом(с, 4).подождиМеня().вРуку(Items.IRON_SHOVEL).через(20, ПроверкаДвенадцатое::костёр)), new Проверка.Пункт("Проверка: окно H, частицы у Бори издалека", "Боря в 240 блоках к западу, ты будто отпустил его там кнопкой «Можешь не ходить за мной». У него мало земли, дома нет: он копает себе землю тут же. Открой окно на H и смотри, пока копает.", "Видно, как от его лопаты летят крошки земли, и они не чёрные. Пузыри и брызги в воде издалека пока не видны: их игра делает у себя, сервер про них не знает.", с -> ПроверкаДвенадцатое.рядом(с, 6).потом(б -> {
        ПроверкаДвенадцатое.вдаль(с.мир, б, 4366, -2888);
        ПроверкаВторой.блоки(б, 5);
        б.запасБлоков().отпустил();
        ПроверкаДвенадцатое.неБылРядом(б);
        б.запасБлоков().тик((BoryaEntity)б);
    })));

    private ПроверкаДвенадцатое() {
    }

    static void костёр(BoryaEntity б) {
        World world = б.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        BlockPos где = BlockPos.ofFloored((double)(б.getX() + 2.0), (double)б.getY(), (double)б.getZ());
        мир.setBlockState(где, Blocks.CAMPFIRE.getDefaultState(), 3);
    }

    private static Проверка.Сцена далеко(Проверка.Сцена с) {
        return ПроверкаДвенадцатое.рядом(с, 6).потом(б -> ПроверкаДвенадцатое.вдаль(с.мир, б, 4366, -2888));
    }

    private static Проверка.Сцена рядом(Проверка.Сцена с, int даль) {
        ПроверкаДвенадцатое.прибрать(с.мир, 4601, -2876);
        ПроверкаДвенадцатое.прибрать(с.мир, 4366, -2888);
        return с.поле(4604, -2876, даль);
    }

    static void прибрать(ServerWorld мир, int x, int z) {
        мир.getChunk(x >> 4, z >> 4);
        Box вокруг = new Box((double)(x - 12), (double)мир.getBottomY(), (double)(z - 12), (double)(x + 12), (double)мир.getTopY(), (double)(z + 12));
        for (Entity е2 : мир.getEntitiesByClass(Entity.class, вокруг, е -> е instanceof ItemEntity || е instanceof ArrowEntity || е instanceof BoatEntity || е instanceof AbstractMinecartEntity || е instanceof ExperienceOrbEntity)) {
            е2.discard();
        }
        for (int dx = -10; dx <= 10; ++dx) {
            for (int dz = -8; dz <= 8; ++dz) {
                int y;
                int cx = x + dx;
                int cz = z + dz;
                int было = мир.getChunkManager().getChunkGenerator().getHeight(cx, cz, Heightmap.Type.OCEAN_FLOOR_WG, (HeightLimitView)мир, мир.getChunkManager().getNoiseConfig());
                int стало = ПроверкаДвенадцатое.рельеф(мир, cx, cz);
                for (y = стало - 1; y <= стало + 1; ++y) {
                    BlockPos p = new BlockPos(cx, y, cz);
                    if (!мир.getBlockState(p).isOf(Blocks.CAMPFIRE)) continue;
                    мир.setBlockState(p, Blocks.AIR.getDefaultState(), 3);
                }
                for (y = ПроверкаДвенадцатое.рельеф(мир, cx, cz); y < было; ++y) {
                    мир.setBlockState(new BlockPos(cx, y, cz), y == было - 1 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.DIRT.getDefaultState(), 3);
                }
            }
        }
    }

    static void вдаль(ServerWorld мир, BoryaEntity б, int x, int z) {
        мир.getChunk(x >> 4, z >> 4);
        б.requestTeleport((double)x + 0.5, ПроверкаДвенадцатое.рельеф(мир, x, z), (double)z + 0.5);
        б.setVelocity(Vec3d.ZERO);
        ПроверкаДвенадцатое.разбудить(мир, б);
    }

    static void разбудить(ServerWorld мир, BoryaEntity б) {
        ChunkPos кусок = б.getChunkPos();
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                мир.getChunk(кусок.x + dx, кусок.z + dz);
            }
        }
        мир.getChunkManager().addTicket(OwnLoading.БУДИЛЬНИК, кусок, Settings.get().ownLoading(), б.getUuid());
    }

    private static void подДеревом(Проверка.Сцена с) {
        ServerWorld мир = с.мир;
        мир.getChunk(ДЕРЕВО.getX() >> 4, ДЕРЕВО.getZ() >> 4);
        мир.getChunk(111, -40);
        с.наМесте(new BlockPos(1785, ПроверкаДвенадцатое.рельеф(мир, 1785, -626), -626), 180.0f);
        мир.setWeather(0, 300, true, false);
        с.заТобой().потом(б -> {
            б.requestTeleport((double)ДЕРЕВО.getX() + 0.5, ДЕРЕВО.getY(), (double)ДЕРЕВО.getZ() + 0.5);
            ПроверкаДвенадцатое.неБылРядом(б);
            ПроверкаДвенадцатое.разбудить(мир, б);
        });
    }

    static void вещиВокруг(BoryaEntity б) {
        MinecartEntity вагонетка;
        World world = б.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        double x = б.getX();
        double z = б.getZ();
        int y = ПроверкаДвенадцатое.рельеф(мир, (int)Math.floor(x), (int)Math.floor(z));
        ItemStack[] вещи = new ItemStack[]{new ItemStack((ItemConvertible)Items.COOKED_BEEF, 3), new ItemStack((ItemConvertible)Items.IRON_INGOT, 2), new ItemStack((ItemConvertible)Items.ROTTEN_FLESH), new ItemStack((ItemConvertible)Items.BONE, 2)};
        for (int i = 0; i < вещи.length; ++i) {
            double угол = (double)i * Math.PI / 2.0;
            ItemEntity вещь = new ItemEntity((World)мир, x + 3.0 * Math.cos(угол), (double)y + 0.5, z + 3.0 * Math.sin(угол), вещи[i], 0.0, 0.1, 0.0);
            вещь.setPickupDelay(12000);
            мир.spawnEntity((Entity)вещь);
        }
        ArrowEntity стрела = new ArrowEntity(EntityType.ARROW, (World)мир);
        стрела.setPosition(x - 4.0, (double)y + 3.0, z + 1.0);
        стрела.setVelocity(0.0, -1.0, 0.0);
        мир.spawnEntity((Entity)стрела);
        BoatEntity лодка = (BoatEntity)EntityType.BOAT.create((World)мир);
        if (лодка != null) {
            лодка.refreshPositionAndAngles(x + 5.0, (double)y, z - 3.0, 30.0f, 0.0f);
            мир.spawnEntity((Entity)лодка);
        }
        if ((вагонетка = (MinecartEntity)EntityType.MINECART.create((World)мир)) != null) {
            вагонетка.refreshPositionAndAngles(x - 5.0, (double)y, z - 3.0, 0.0f, 0.0f);
            мир.spawnEntity((Entity)вагонетка);
        }
        for (int i = 0; i < 4; ++i) {
            мир.spawnEntity((Entity)new ExperienceOrbEntity((World)мир, x + 1.5 - (double)i, (double)y + 0.3, z + 4.0, 3 + i * 5));
        }
    }

    static void неБылРядом(BoryaEntity б) {
        try {
            Field поле = BoryaEntity.class.getDeclaredField("былРядом");
            поле.setAccessible(true);
            поле.setBoolean(б, false);
        }
        catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("ПРОВЕРКА | былРядом не снять: {}", e.toString());
        }
    }

    private static void тебе(Проверка.Сцена с, ItemStack что) {
        с.ты.getInventory().insertStack(что);
    }

    private static int рельеф(ServerWorld мир, int x, int z) {
        return мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
    }
}

