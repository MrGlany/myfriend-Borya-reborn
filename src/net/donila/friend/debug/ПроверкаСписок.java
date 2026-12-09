/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.util.List;
import net.donila.friend.debug.Проверка;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.task.Foe;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class ПроверкаСписок {
    public static final String ДОМ_ПО_ДОРОГЕ = "Проводы: дом появился по дороге";
    public static final String ДОМ_СЛОМАЛИ = "Проводы: дом сломали по дороге";
    public static final String ТЫ_ЛЁГ = "Проводы: дома нет, ты лёг";
    public static final String КРОВАТЬ_ДАЛЕКО = "Проводы: своя кровать далеко";
    public static final String НОРА_ДОМ_БЛИЗКО = "Нора: дом близко, бежит сам";
    public static final String ПРОВОДЫ_ЗЛОЙ = "Проводы: злой рядом";
    public static final String ЖИВЕЕ_СТОИТ = "Живее: стоит и осматривается";
    public static final String ЖИВЕЕ_СТЕНА = "Живее: лицом к стене";
    private static final String СВОЙ_ЗЛОЙ = "mcfriend_сцена_злой";
    private static final int X = 4700;
    private static final int Z = -3600;
    private static final int ДОМ1_X = 4696;
    private static final int ДОМ1_Z = -3609;
    private static final int ДОМ2_X = 4672;
    private static final int ДОМ2_Z = -3604;
    private static final double ДОМ_САМ_ИГРЫ = Foe.домСам;
    private static final double ДОМ_САМ_ПРОВОДЫ_ИГРЫ = Foe.домСамПроводы;
    private static final String НОРА = "Он в норе, в каменной глыбе перед тобой. Подойди к глыбе: вылезет и ";
    public static final List<Проверка.Пункт> ПУНКТЫ = List.of(new Проверка.Пункт("Проводы: дом появился по дороге", "Ночь, дома у Бори нет. Он в норе, в каменной глыбе перед тобой. Подойди к глыбе: вылезет и попросится с тобой. Пока он ждёт ответа, открой колесо R и посмотри на «Иди за мной» и просьбы. Потом выбери «Пошли», ещё раз открой колесо и стой на месте, крути головой. Через 10 секунд справа появится домик с кроватью Бори.", "Пока он просит, «Иди за мной» и просьбы серые: «Сначала ответь Боре». Когда пошли, «Иди за мной» серая: «Боря и так рядом», просьбы серые: «Сначала проводи Борю». Ты стоишь и крутишь головой, а он стоит рядом и не ходит вокруг тебя. Домом домик Боря признаёт сам, на это уходит 10–20 секунд. До домика меньше 30 блоков, поэтому Боря говорит фразу «дальше я сам», например «Спасибо, что проводил! Дальше я сам.», бежит в домик и ложится. Завёл его в домик раньше: «спасибо, что проводил».", ПроверкаСписок::домПоДороге), new Проверка.Пункт("Проводы: дом сломали по дороге", "Ночь, у Бори есть дом: домик впереди, за глыбой. Он в норе, в каменной глыбе перед тобой. Подойди к глыбе: вылезет и попросит проводить. В игре он просит так, только если дом дальше 100 блоков, а ближе бежит сам; тут для проверки дом близко. Нажми R, «Провожу» и иди к домику. По дороге домик исчезнет, будто его сломали. Дойди до места, где он стоял, и постой там.", "Боря идёт с тобой дальше. У развалин не говорит «спасибо, что проводил» и не уходит: дома больше нет, и он держится рядом с тобой до утра. Проводы кончатся, если ляжешь или уйдёшь дальше 24 блоков.", ПроверкаСписок::домСломали), new Проверка.Пункт("Проводы: дома нет, ты лёг", "Ночь, дома у Бори нет. Он в норе, в каменной глыбе перед тобой. Подойди к глыбе: вылезет и попросится с тобой. Нажми R, «Пошли». Слева от тебя две кровати: подойди к ним с Борей и ляг в любую.", "Ты лёг, и проводы кончаются. Через несколько секунд Боря ложится во вторую кровать, рядом с тобой, и говорит тебе фразу на ночь: кровати стоят вплотную, как двойная, поэтому фраза про соседа. Потом ночь проходит.", с -> ПроверкаСписок.тыЛёг(с, false)), new Проверка.Пункт("Проводы: своя кровать далеко", "Ночь, дома у Бори нет, а своя кровать есть, но далеко: в 60 блоках, высоко над тобой. Он в норе, в каменной глыбе перед тобой. Подойди к глыбе: вылезет и попросится с тобой. Нажми R, «Пошли». Слева от тебя две кровати: подойди к ним с Борей и ляг в любую.", "К своей далёкой кровати Боря не идёт. Ты лёг, и через несколько секунд он ложится во вторую кровать, рядом с тобой, и говорит тебе фразу на ночь.", с -> ПроверкаСписок.тыЛёг(с, true)), new Проверка.Пункт("Нора: дом близко, бежит сам", "Ночь, у Бори есть дом: домик впереди, за глыбой, ближе 100 блоков. Он в норе, в каменной глыбе перед тобой. Подойди к глыбе и смотри на Борю.", "Проводить не просит: дом близко. Выкапывается, говорит тебе, что сам добежит, например «Спасибо, что пришёл! Я домой, тут недалеко.», и бежит в домик. Не «спасибо, что проводил»: ты его не провожал.", ПроверкаСписок::домБлизкоСам), new Проверка.Пункт("Проводы: злой рядом", "Ночь, дома у Бори нет. Он в норе, в каменной глыбе перед тобой. Подойди к глыбе: вылезет и попросится с тобой. Нажми R, «Пошли» и иди. Через 10 секунд сзади на тебя пойдёт зомби. Можешь его убить или ждать.", "Зомби рядом, и Боря ведёт себя, как в драке без проводов: есть навык «Бой» и он осилит, дерётся; нет, прячется у тебя за спиной или пятится. Зомби не стало: Боря снова идёт рядом с тобой, проводы не кончились. Не стоит столбом и не убегает зарываться.", ПроверкаСписок::проводыЗлой), new Проверка.Пункт("Живее: стоит и осматривается", "День, ровное поле. Боря в 5 блоках перед тобой, ему нечем заняться. Стой и смотри на него минуту. Смотри чуть мимо, ему на плечо: если смотреть прямо в глаза, он глядит в ответ.", "Пока стоит, голова держит сторону от 2 до 5 секунд: то вправо, то влево от тела, иногда чуть выше или ниже. Поворачивается плавно: трогается мягко и у цели замедляется. Глаза в это время бегают. Тело стоит на месте.", ПроверкаСписок::живееСтоит), new Проверка.Пункт("Живее: лицом к стене", "Ты в каменной комнате у стены. Боря у дальней стены, стоит к ней лицом вплотную. Смотри на него. Потом постой минуты две: он будет гулять по комнате и вставать где придётся.", "Сперва отворачивается от стены туда, где открыто: голова первой, тело за ней. Потом стоит и осматривается. Так и дальше: встал лицом к стене вплотную, через пару секунд отвернулся. Головой в стену вплотную не смотрит.", ПроверкаСписок::живееСтена));

    private ПроверкаСписок() {
    }

    static void вернуть() {
        Foe.домСам = ДОМ_САМ_ИГРЫ;
        Foe.домСамПроводы = ДОМ_САМ_ПРОВОДЫ_ИГРЫ;
    }

    private static void домПоДороге(Проверка.Сцена с) {
        int[] y = new int[]{0};
        с.ночью().поле(4700, -3600, 6).потом(боря -> {
            y[0] = ПроверкаСписок.вНору(с, боря);
        });
        ПроверкаСписок.безЗлых(с);
        int[] проводов = new int[]{0};
        с.когда(боря -> боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ && (проводов[0] = проводов[0] + 1) > 200, боря -> {
            ПроверкаСписок.домик(с, 4696, y[0], -3609, Direction.SOUTH);
            боря.кровать().назначить((BoryaEntity)боря, ПроверкаСписок.кровать(с, 4697, y[0], -3610));
        });
    }

    private static void домСломали(Проверка.Сцена с) {
        int[] y = new int[]{0};
        с.ночью().поле(4700, -3600, 6).потом(боря -> {
            y[0] = ПроверкаСписок.вНору(с, боря);
            Foe.домСам = 15.0;
            Foe.домСамПроводы = 10.0;
            ПроверкаСписок.домик(с, 4672, y[0], -3604, Direction.EAST);
            боря.дом().поставить(new HomeMemory.Дом(4672.5, -3603.5, y[0], y[0] + 3, new float[]{4670.0f, 4675.0f, 4675.0f, 4670.0f}, new float[]{-3606.0f, -3606.0f, -3601.0f, -3601.0f}, HomeGuess.Ступень.ДОМ, 0.9, false, 0L, с.ты.getUuid()));
        });
        ПроверкаСписок.безЗлых(с);
        с.когда(боря -> боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ, боря -> {
            Foe.домСам = ДОМ_САМ_ИГРЫ;
        });
        с.когда(боря -> боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ && Math.hypot(боря.getX() - 4672.5, боря.getZ() - -3603.5) < 15.0, боря -> ПроверкаСписок.сломать(с, 4672, y[0], -3604));
    }

    private static void тыЛёг(Проверка.Сцена с, boolean своя) {
        с.ночью().поле(4700, -3600, 6).потом(боря -> {
            int y = ПроверкаСписок.вНору(с, боря);
            ПроверкаСписок.кровать(с, 4698, y, -3596);
            ПроверкаСписок.кровать(с, 4699, y, -3596);
            if (своя) {
                for (int x = 4697; x <= 4700; ++x) {
                    for (int z = -3601; z <= -3599; ++z) {
                        с.мир.setBlockState(new BlockPos(x, y + 59, z), Blocks.STONE.getDefaultState(), 2);
                    }
                }
                боря.кровать().назначить((BoryaEntity)боря, ПроверкаСписок.кровать(с, 4699, y + 60, -3600));
            }
        });
        ПроверкаСписок.безЗлых(с);
    }

    private static int площадка(Проверка.Сцена с) {
        int h;
        int z;
        int x;
        int y = с.ты.getBlockY();
        for (x = 4666; x <= 4704; ++x) {
            for (z = -3614; z <= -3593; ++z) {
                for (h = y - 4; h <= y - 2; ++h) {
                    с.мир.setBlockState(new BlockPos(x, h, z), Blocks.DIRT.getDefaultState(), 2);
                }
                с.мир.setBlockState(new BlockPos(x, y - 1, z), Blocks.GRASS_BLOCK.getDefaultState(), 2);
                for (h = y; h <= y + 16; ++h) {
                    с.мир.setBlockState(new BlockPos(x, h, z), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        for (x = 4696; x <= 4701; ++x) {
            for (z = -3602; z <= -3598; ++z) {
                for (h = y + 59; h <= y + 61; ++h) {
                    с.мир.setBlockState(new BlockPos(x, h, z), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        return y;
    }

    private static int вНору(Проверка.Сцена с, BoryaEntity боря) {
        int h;
        int x;
        int y = ПроверкаСписок.площадка(с);
        for (x = 4691; x <= 4694; ++x) {
            for (h = 0; h <= 2; ++h) {
                for (int z = -3601; z <= -3599; ++z) {
                    с.мир.setBlockState(new BlockPos(x, y + h, z), Blocks.STONE.getDefaultState(), 2);
                }
            }
        }
        for (x = 4692; x <= 4693; ++x) {
            for (h = 0; h <= 1; ++h) {
                с.мир.setBlockState(new BlockPos(x, y + h, -3600), Blocks.AIR.getDefaultState(), 2);
            }
        }
        BlockPos лаз = new BlockPos(4694, y, -3600);
        с.мир.setBlockState(лаз, Blocks.DIRT.getDefaultState(), 2);
        с.мир.setBlockState(лаз.up(), Blocks.DIRT.getDefaultState(), 2);
        боря.requestTeleport(4693.5, y, -3599.5);
        боря.setPose(EntityPose.SLEEPING);
        боря.нораОткрыть(List.of(лаз, лаз.up()));
        боря.tasks().прервать(боря, "проверка: в нору");
        return y;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void домик(Проверка.Сцена с, int cx, int y, int cz, Direction куда) {
        Placed.ставитНачал();
        try {
            ПроверкаСписок.стройДомик(с, cx, y, cz, куда);
        }
        finally {
            Placed.ставитКончил();
        }
    }

    private static void стройДомик(Проверка.Сцена с, int cx, int y, int cz, Direction куда) {
        BlockState доска = Blocks.OAK_PLANKS.getDefaultState();
        for (int dx = -3; dx <= 3; ++dx) {
            for (int dz = -3; dz <= 3; ++dz) {
                boolean стена = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                for (int h = 0; h <= 2; ++h) {
                    с.мир.setBlockState(new BlockPos(cx + dx, y + h, cz + dz), стена ? доска : Blocks.AIR.getDefaultState(), 2);
                }
                с.мир.setBlockState(new BlockPos(cx + dx, y + 3, cz + dz), доска, 2);
            }
        }
        BlockPos проём = new BlockPos(cx + 3 * куда.getOffsetX(), y, cz + 3 * куда.getOffsetZ());
        BlockState дверь = (BlockState)Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, куда);
        с.мир.setBlockState(проём, (BlockState)дверь.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
        с.мир.setBlockState(проём.up(), (BlockState)дверь.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
        с.мир.setBlockState(проём.offset(куда).offset(куда.rotateYClockwise()), Blocks.TORCH.getDefaultState(), 2);
        с.мир.setBlockState(new BlockPos(cx - 2, y, cz - 2), Blocks.FURNACE.getDefaultState(), 2);
        с.мир.setBlockState(new BlockPos(cx + 2, y, cz - 2), Blocks.CHEST.getDefaultState(), 2);
        с.мир.setBlockState(new BlockPos(cx + 2, y, cz + 2), Blocks.CRAFTING_TABLE.getDefaultState(), 2);
        с.мир.setBlockState(new BlockPos(cx - 2, y, cz + 2), Blocks.TORCH.getDefaultState(), 2);
    }

    private static void сломать(Проверка.Сцена с, int cx, int y, int cz) {
        for (int dx = -3; dx <= 3; ++dx) {
            for (int dz = -3; dz <= 3; ++dz) {
                for (int h = 0; h <= 3; ++h) {
                    с.мир.setBlockState(new BlockPos(cx + dx, y + h, cz + dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static BlockPos кровать(Проверка.Сцена с, int x, int y, int z) {
        BlockState кровать = (BlockState)Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH);
        BlockPos голова = new BlockPos(x, y, z);
        Placed.ставитНачал();
        try {
            с.мир.setBlockState(голова.south(), (BlockState)кровать.with(BedBlock.PART, BedPart.FOOT), 2);
            с.мир.setBlockState(голова, (BlockState)кровать.with(BedBlock.PART, BedPart.HEAD), 2);
        }
        finally {
            Placed.ставитКончил();
        }
        return голова;
    }

    private static void домБлизкоСам(Проверка.Сцена с) {
        int[] y = new int[]{0};
        с.ночью().поле(4700, -3600, 6).потом(боря -> {
            y[0] = ПроверкаСписок.вНору(с, боря);
            ПроверкаСписок.домик(с, 4672, y[0], -3604, Direction.EAST);
            боря.дом().поставить(new HomeMemory.Дом(4672.5, -3603.5, y[0], y[0] + 3, new float[]{4670.0f, 4675.0f, 4675.0f, 4670.0f}, new float[]{-3606.0f, -3606.0f, -3601.0f, -3601.0f}, HomeGuess.Ступень.ДОМ, 0.9, false, 0L, с.ты.getUuid()));
        });
        ПроверкаСписок.безЗлых(с);
    }

    private static void проводыЗлой(Проверка.Сцена с) {
        с.ночью().поле(4700, -3600, 6).потом(боря -> ПроверкаСписок.вНору(с, боря));
        ПроверкаСписок.безЗлых(с);
        int[] проводов = new int[]{0};
        с.когда(боря -> боря.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ && (проводов[0] = проводов[0] + 1) > 200, боря -> {
            ZombieEntity зомби = (ZombieEntity)EntityType.ZOMBIE.create((World)с.мир);
            if (зомби == null) {
                return;
            }
            double x = с.ты.getX() - с.ты.getRotationVector().x * 14.0;
            double z = с.ты.getZ() - с.ты.getRotationVector().z * 14.0;
            int верх = с.мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MathHelper.floor((double)x), MathHelper.floor((double)z));
            зомби.refreshPositionAndAngles(x, (double)верх, z, 0.0f, 0.0f);
            зомби.addCommandTag(СВОЙ_ЗЛОЙ);
            зомби.setPersistent();
            с.мир.spawnEntity((Entity)зомби);
            зомби.setTarget((LivingEntity)с.ты);
        });
    }

    private static void живееСтоит(Проверка.Сцена с) {
        с.поле(4700, -3600, 5).потом(боря -> {
            int y = ПроверкаСписок.площадка(с);
            боря.requestTeleport(4695.5, y, -3599.5);
        });
        ПроверкаСписок.безЗлых(с);
    }

    private static void живееСтена(Проверка.Сцена с) {
        с.поле(4700, -3600, 8).потом(боря -> {
            int y = ПроверкаСписок.площадка(с);
            for (int x = 4691; x <= 4701; ++x) {
                for (int z = -3605; z <= -3595; ++z) {
                    if (x != 4691 && x != 4701 && z != -3605 && z != -3595) continue;
                    for (int h = 0; h <= 3; ++h) {
                        с.мир.setBlockState(new BlockPos(x, y + h, z), Blocks.STONE.getDefaultState(), 2);
                    }
                }
            }
            боря.refreshPositionAndAngles(4692.5, y, -3599.5, 90.0f, 0.0f);
            боря.setHeadYaw(90.0f);
            боря.prevHeadYaw = 90.0f;
            боря.bodyYaw = 90.0f;
            боря.prevBodyYaw = 90.0f;
        });
        ПроверкаСписок.безЗлых(с);
    }

    private static void безЗлых(Проверка.Сцена с) {
        с.когда(боря -> {
            if (боря.getWorld().getTime() % 20L == 0L) {
                for (MobEntity злой : с.мир.getEntitiesByClass(MobEntity.class, с.ты.getBoundingBox().expand(48.0), м -> м instanceof Monster && !м.getCommandTags().contains(СВОЙ_ЗЛОЙ))) {
                    злой.discard();
                }
            }
            return false;
        }, боря -> {});
    }
}

