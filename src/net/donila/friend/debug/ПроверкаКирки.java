/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Проверка;
import net.donila.friend.debug.ПроверкаГолод;
import net.donila.friend.debug.ПроверкаДомИд;
import net.donila.friend.debug.ПроверкаПостройки;
import net.donila.friend.debug.ПроверкаШахта;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Foe;
import net.donila.friend.task.ПодЗемлёй;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.UnbreakableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

public final class ПроверкаКирки {
    static final List<BlockPos> СТЕНА = List.of(ПроверкаКирки.б(4414, 44, -3097), ПроверкаКирки.б(4415, 44, -3097), ПроверкаКирки.б(4416, 44, -3097), ПроверкаКирки.б(4417, 44, -3097), ПроверкаКирки.б(4418, 44, -3097), ПроверкаКирки.б(4416, 44, -3098), ПроверкаКирки.б(4417, 44, -3098), ПроверкаКирки.б(4418, 44, -3098), ПроверкаКирки.б(4414, 45, -3097), ПроверкаКирки.б(4415, 45, -3097), ПроверкаКирки.б(4416, 45, -3097), ПроверкаКирки.б(4415, 43, -3097), ПроверкаКирки.б(4416, 43, -3097), ПроверкаКирки.б(4417, 43, -3097), ПроверкаКирки.б(4418, 43, -3097), ПроверкаКирки.б(4415, 43, -3098), ПроверкаКирки.б(4416, 43, -3098), ПроверкаКирки.б(4417, 43, -3098), ПроверкаКирки.б(4418, 43, -3098));
    static final List<BlockPos> ВЫСОКО = List.of(ПроверкаКирки.б(4390, 34, -3117), ПроверкаКирки.б(4388, 34, -3116), ПроверкаКирки.б(4390, 34, -3116), ПроверкаКирки.б(4389, 35, -3118), ПроверкаКирки.б(4388, 35, -3117), ПроверкаКирки.б(4389, 35, -3117), ПроверкаКирки.б(4390, 35, -3117), ПроверкаКирки.б(4389, 35, -3116), ПроверкаКирки.б(4390, 35, -3116));
    static final BlockPos ЛАВА_УГОЛЬ = ПроверкаКирки.б(4275, 16, -3167);
    static final BlockPos ЗА_КАМНЕМ_УГОЛЬ = ПроверкаКирки.б(4392, 25, -3064);
    static final BlockPos ВОДА_УГОЛЬ = ПроверкаКирки.б(4172, 29, -3150);
    static final BlockPos ГЛУБОКО = ПроверкаКирки.б(4401, 29, -3103);
    static final List<BlockPos> ЖЕЛЕЗО = List.of(ПроверкаКирки.б(4397, 26, -3097), ПроверкаКирки.б(4397, 26, -3096), ПроверкаКирки.б(4397, 27, -3097), ПроверкаКирки.б(4397, 27, -3096));
    static final List<BlockPos> ЛАЗУРИТ = List.of(ПроверкаКирки.б(4364, 28, -3137), ПроверкаКирки.б(4365, 28, -3137));
    static final BlockPos ЛАЗУРИТ_ТЫ = ПроверкаКирки.б(4366, 24, -3135);
    static final BlockPos ЛАЗУРИТ_БОРЯ = ПроверкаКирки.б(4365, 26, -3141);
    static final List<BlockPos> ЗОЛОТО = List.of(ПроверкаКирки.б(4404, 8, -3092), ПроверкаКирки.б(4403, 8, -3092), ПроверкаКирки.б(4403, 8, -3091), ПроверкаКирки.б(4404, 8, -3091), ПроверкаКирки.б(4404, 9, -3091));
    static final BlockPos КРАСНАЯ_ГЛУБИННАЯ = ПроверкаКирки.б(4401, 7, -3093);
    static final BlockPos КРАСНАЯ = ПроверкаКирки.б(4402, 7, -3093);
    static final BlockPos ЗОЛОТО_ТЫ = ПроверкаКирки.б(4404, 7, -3097);
    static final BlockPos ЗОЛОТО_БОРЯ = ПроверкаКирки.б(4405, 8, -3094);
    static final BlockPos КРАСНАЯ_БОРЯ = ПроверкаКирки.б(4400, 7, -3095);
    static final List<BlockPos> АЛМАЗЫ = List.of(ПроверкаКирки.б(4440, -14, -3079), ПроверкаКирки.б(4440, -14, -3078), ПроверкаКирки.б(4439, -14, -3078));
    static final BlockPos АЛМАЗЫ_ТЫ = ПроверкаКирки.б(4442, -12, -3082);
    static final BlockPos АЛМАЗЫ_БОРЯ = ПроверкаКирки.б(4439, -12, -3080);
    static final BlockPos ИЗУМРУД = ПроверкаКирки.б(4249, 0, -3089);
    static final BlockPos ИЗУМРУД_ТЫ = ПроверкаКирки.б(4249, -2, -3084);
    static final BlockPos ИЗУМРУД_БОРЯ = ПроверкаКирки.б(4249, -3, -3086);
    static final BlockPos ВЫСОКО_ТЫ = ПроверкаКирки.б(4386, 27, -3117);
    static final BlockPos ЛАВА_ТЫ = ПроверкаКирки.б(4280, 16, -3167);
    static final BlockPos ДОМИК = ПроверкаКирки.б(4423, 0, -3103);
    static final List<BlockPos> УГОЛ_НИША = List.of(ПроверкаКирки.б(4418, 44, -3097), ПроверкаКирки.б(4418, 43, -3097));
    static final BlockPos НИША_ТЫ = ПроверкаКирки.б(4412, 43, -3101);
    static final BlockPos НИША_БОРЯ = ПроверкаКирки.б(4414, 43, -3099);
    private static final String[] НИША = new String[]{"#######", "#######", "##.####", "#######", "#######", "..#####", "...##.#", "##.##C.", "#######", "#######", "....###", "......#", "...##C#", "#..####", "#######", "....###", "...####", ".....##", "#.#####", "#######", "....###", "..###?#", "#######", "#######", "#######"};
    static final BlockPos КОМНАТА = ПроверкаКирки.б(4401, 40, -3145);
    static final BlockPos КОМНАТА_ТЫ = КОМНАТА.add(21, 1, 2);
    static final BlockPos КОМНАТА_БОРЯ = КОМНАТА.add(7, 1, 2);
    static final BlockPos КОМНАТА_СТЕНКА = КОМНАТА.add(10, 2, 2);
    private static final String[] КОМНАТА_ПЛАН = new String[]{"########################", "#.........W............#", "#.........W............#", "#.........W............#", "#.###########.##########", "#.###########.##########", "#.###########.##########", "#.###########.##########", "#.###########.##########", "#.###########.##########", "#.###########.##########", "#.............##########", "########################"};
    static final BlockPos КОМНАТА_РУДА = КОМНАТА.add(13, 2, 0);
    static final BlockPos КОМНАТА_ТЫ_У_РУДЫ = КОМНАТА.add(19, 1, 2);
    static final BlockPos КОМНАТА_БОРЯ_У_РУДЫ = КОМНАТА.add(13, 1, 2);
    static final List<BlockPos> НАД_СТЕНОЙ_УГОЛЬ = List.of(ПроверкаКирки.б(4415, 52, -3100), ПроверкаКирки.б(4414, 51, -3101), ПроверкаКирки.б(4415, 51, -3100));
    static final BlockPos НАД_СТЕНОЙ_ТЫ = ПроверкаКирки.б(4424, 45, -3109);
    static final BlockPos НАД_СТЕНОЙ_БОРЯ = ПроверкаКирки.б(4421, 44, -3109);
    private static final String[] НАД_СТЕНОЙ = new String[]{".........", ".........", ".........", ".........", ".........", "........#", ".......##", "...######", "....CC.##", ".........", ".........", ".........", ".........", ".........", ".........", "........#", ".....####", ".......##", ".........", ".........", ".........", ".........", ".........", ".........", "........#", ".....####", "....#####", ".........", ".........", ".........", ".........", ".........", ".........", "........#", ".....####", "...###M##", ".........", ".........", ".........", ".........", ".........", ".........", "#.......#", ".########", "ii###MMM#", ".........", ".........", ".........", ".........", ".........", "........#", "ii.....##", "ii#######", "iii###MM#", "........#", ".........", ".........", ".........", "........d", ".......#d", "iii#####d", "iii######", "iii######", ".......#a", ".......#a", ".......##", ".......##", "......##d", "..i#####d", "iii#####d", "iii######", "iii######", "......aaa", "......aaa", "......aaa", ".....aa##", "..#..####", "iiC..####", "ii#C#####", "iii###aaa", "iii###aaa", "...aaaaaa", "...aaaaaa", "...aaaaaa", "..aa.aaaa", "##a..aaa#", "i##..####", "i##C#aaaa", "ii###aaaa", "ii###aaaa", ".ddaaaaaa", ".ddaaaaaa", "dd.aaaaaa", "ddaaaaaaa", "daaaaaaa#", "d#aaaaaaa", "#####aaaa", "d###aaaaa", "i###aaaaa"};
    static final BlockPos ДОЖДЬ_ДЕРЕВО = new BlockPos(4590, 66, -3095);
    static final int СТРЕЛА_X = 4650;
    static final int СТРЕЛА_Z = -3082;
    private static SkeletonEntity стрелок;
    static final int БЕГ_X = 4712;
    static final int БЕГ_Z = -3169;
    static final BlockPos БЕГ_ДОМ;
    static final BlockPos БЕГ_КРОВАТЬ;
    static final BlockPos СВОД_РУДА;
    static final BlockPos СВОД_КАРМАН;
    static final int УСТУП_X = 4653;
    static final int УСТУП_Z = -3094;
    static final List<BlockPos> ЛАВА_ЖИЛА;
    static final BlockPos ЛАВА_ЯМКА;
    static final BlockPos КАПЛИ_ЛАВА;
    public static final List<Проверка.Пункт> ПУНКТЫ;

    private ПроверкаКирки() {
    }

    static BlockPos б(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    static void уголь(ServerWorld мир, List<BlockPos> жила) {
        int поставил = 0;
        for (BlockPos к : жила) {
            for (BlockPos л : BlockPos.iterate((BlockPos)к.add(-2, -2, -2), (BlockPos)к.add(2, 2, 2))) {
                if (!мир.getFluidState(л).isIn(FluidTags.LAVA)) continue;
                мир.setBlockState(л, Blocks.STONE.getDefaultState(), 2);
            }
        }
        for (BlockPos к : жила) {
            if (мир.getBlockState(к).isOf(Blocks.COAL_ORE)) continue;
            мир.setBlockState(к, Blocks.COAL_ORE.getDefaultState(), 2);
            ++поставил;
        }
        int снял = ПроверкаКирки.неТвоё(мир, жила);
        McFriend.LOGGER.info("ПРОВЕРКА | кирки: жила {} блоков, вернул углём {}, снял «твоё» {}", new Object[]{жила.size(), поставил, снял});
    }

    static int неТвоё(ServerWorld мир, List<BlockPos> откуда) {
        Placed отметки = Placed.of(мир);
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        HashSet<BlockPos> были = new HashSet<BlockPos>();
        int снял = 0;
        for (BlockPos к : откуда) {
            if (!были.add(к.toImmutable())) continue;
            очередь.add(к.toImmutable());
        }
        while (!очередь.isEmpty()) {
            BlockPos к = (BlockPos)очередь.poll();
            if (отметки.есть(к)) {
                отметки.снять(к);
                ++снял;
            }
            for (Direction d : Direction.values()) {
                BlockPos н = к.offset(d);
                if (были.size() >= 64 || !мир.getBlockState(н).isIn(BlockTags.COAL_ORES) || !были.add(н)) continue;
                очередь.add(н);
            }
        }
        return снял;
    }

    static Проверка.Сцена уРудыТут(Проверка.Сцена с, BlockPos руда, BlockPos тыТут, BlockPos боряТут, Consumer<BoryaEntity> ещё) {
        ПроверкаШахта.прогрузить(с.мир, руда);
        ПроверкаКирки.безКроватей(с.мир, руда);
        float лицом = (float)(Math.atan2(руда.getZ() - тыТут.getZ(), руда.getX() - тыТут.getX()) * 180.0 / Math.PI) - 90.0f;
        return ПроверкаШахта.встать(с, тыТут, лицом).заТобой().потом(б -> {
            ПроверкаШахта.боря(б, боряТут, с.ты.getYaw());
            б.flip("ходить за мной", true);
            б.шахта().позвал((BoryaEntity)б);
            ещё.accept((BoryaEntity)б);
        });
    }

    static void ниша(ServerWorld мир) {
        Placed отметки = Placed.of(мир);
        int i = 0;
        for (int y = 42; y <= 46; ++y) {
            for (int z = -3099; z <= -3095; ++z) {
                String ряд = НИША[i++];
                for (int dx = 0; dx < ряд.length(); ++dx) {
                    BlockPos к = new BlockPos(4413 + dx, y, z);
                    BlockState что = switch (ряд.charAt(dx)) {
                        case '.' -> Blocks.AIR.getDefaultState();
                        case '#' -> Blocks.STONE.getDefaultState();
                        case 'C' -> Blocks.COAL_ORE.getDefaultState();
                        default -> null;
                    };
                    if (что != null && !мир.getBlockState(к).equals(что)) {
                        мир.setBlockState(к, что, 2);
                    }
                    отметки.снять(к);
                }
            }
        }
        McFriend.LOGGER.info("ПРОВЕРКА | кирки: стена у ниши");
    }

    static void комната(ServerWorld мир, Стенка стенка) {
        int ряд;
        Placed отметки = Placed.of(мир);
        int x0 = КОМНАТА.getX();
        int пол = КОМНАТА.getY();
        int z0 = КОМНАТА.getZ();
        for (ряд = 0; ряд < КОМНАТА_ПЛАН.length; ++ряд) {
            for (int dx = 0; dx < КОМНАТА_ПЛАН[ряд].length(); ++dx) {
                char что = КОМНАТА_ПЛАН[ряд].charAt(dx);
                for (int dy = 0; dy <= 4; ++dy) {
                    BlockPos к = new BlockPos(x0 + dx, пол + dy, z0 + ряд);
                    BlockState s = Blocks.STONE.getDefaultState();
                    if (dy >= 1 && dy <= 3 && что == '.') {
                        s = Blocks.AIR.getDefaultState();
                    } else if (dy >= 1 && dy <= 3 && что == 'W') {
                        s = switch (стенка.ordinal()) {
                            default -> throw new MatchException(null, null);
                            case 0 -> Blocks.STONE.getDefaultState();
                            case 1 -> {
                                if (ряд == 1) {
                                    yield Blocks.AIR.getDefaultState();
                                }
                                yield Blocks.STONE.getDefaultState();
                            }
                            case 2 -> Blocks.COBBLESTONE.getDefaultState();
                            case 3 -> Blocks.DIRT.getDefaultState();
                            case 4 -> Blocks.AIR.getDefaultState();
                        };
                    } else if (dy == 4 && что == '.' && (dx + ряд) % 4 == 0) {
                        s = Blocks.GLOWSTONE.getDefaultState();
                    }
                    if (!мир.getBlockState(к).equals(s)) {
                        мир.setBlockState(к, s, 2);
                    }
                    отметки.снять(к);
                }
            }
        }
        if (стенка == Стенка.ТВОЯ) {
            for (ряд = 0; ряд <= 6; ++ряд) {
                for (int dy = 0; dy <= 4; ++dy) {
                    BlockPos к = new BlockPos(x0 + 10, пол + dy, z0 + ряд);
                    мир.setBlockState(к, Blocks.COBBLESTONE.getDefaultState(), 2);
                    отметки.отметить(к);
                }
            }
        }
        for (ItemEntity в : мир.getNonSpectatingEntities(ItemEntity.class, new Box((double)x0, (double)пол, (double)z0, (double)(x0 + 24), (double)(пол + 5), (double)(z0 + 13)))) {
            в.discard();
        }
        McFriend.LOGGER.info("ПРОВЕРКА | кирки: комната для копания, стенка {}", стенка);
    }

    static Проверка.Сцена вКомнате(Проверка.Сцена с, Стенка стенка, Consumer<BoryaEntity> ещё) {
        ПроверкаШахта.прогрузить(с.мир, КОМНАТА_СТЕНКА);
        ПроверкаКирки.комната(с.мир, стенка);
        return ПроверкаКирки.уРудыТут(с, КОМНАТА_СТЕНКА, КОМНАТА_ТЫ, КОМНАТА_БОРЯ, ещё);
    }

    static Проверка.Сцена вКомнатеРуда(Проверка.Сцена с, Map<BlockPos, Block> руда, Consumer<BoryaEntity> ещё) {
        ПроверкаШахта.прогрузить(с.мир, КОМНАТА_РУДА);
        ПроверкаКирки.комната(с.мир, Стенка.НЕТ);
        руда.forEach((где, что) -> с.мир.setBlockState(где, что.getDefaultState(), 2));
        return ПроверкаКирки.уРудыТут(с, КОМНАТА_РУДА, КОМНАТА_ТЫ_У_РУДЫ, КОМНАТА_БОРЯ_У_РУДЫ, ещё);
    }

    static void каменная(boolean взята) {
        if (MineProgress.взят("к2") != взята) {
            OpenSkills.переключить("mine", "к2");
        }
    }

    static void умеетКаменной(boolean первоеЖелезоБыло, boolean первыйЛазуритБыл) {
        ПроверкаКирки.умеет(true);
        ПроверкаКирки.каменная(true);
        MineProgress.первыеРуды(первоеЖелезоБыло, первыйЛазуритБыл);
    }

    static void взяты(String ... навыки) {
        for (String id : навыки) {
            if (MineProgress.взят(id)) continue;
            OpenSkills.переключить("mine", id);
        }
    }

    static void умеетЖелезной(String ... первыеБыли) {
        ПроверкаКирки.умеетКаменной(true, true);
        ПроверкаКирки.взяты("к3");
        MineProgress.первыеБыли(List.of(первыеБыли));
    }

    static void красная(ServerWorld мир) {
        ПроверкаКирки.жила(мир, List.of(КРАСНАЯ_ГЛУБИННАЯ), Blocks.DEEPSLATE_REDSTONE_ORE);
        ПроверкаКирки.жила(мир, List.of(КРАСНАЯ), Blocks.REDSTONE_ORE);
    }

    static void надСтеной(ServerWorld мир) {
        Placed отметки = Placed.of(мир);
        int i = 0;
        int сменил = 0;
        for (int y = 43; y <= 53; ++y) {
            for (int z = -3106; z <= -3098; ++z) {
                String ряд = НАД_СТЕНОЙ[i++];
                for (int dx = 0; dx < ряд.length(); ++dx) {
                    BlockPos к = new BlockPos(4413 + dx, y, z);
                    Block что = switch (ряд.charAt(dx)) {
                        case '.' -> Blocks.AIR;
                        case '#' -> Blocks.STONE;
                        case 'C' -> Blocks.COAL_ORE;
                        default -> Blocks.AIR;
                    };
                    if (!мир.getBlockState(к).isOf(что)) {
                        мир.setBlockState(к, что.getDefaultState(), 2);
                        ++сменил;
                    }
                    отметки.снять(к);
                }
            }
        }
        for (BlockPos к : СТЕНА) {
            if (!мир.getBlockState(к).isOf(Blocks.COAL_ORE)) continue;
            мир.setBlockState(к, Blocks.AIR.getDefaultState(), 2);
        }
        for (ItemEntity в : мир.getNonSpectatingEntities(ItemEntity.class, new Box(4410.0, 41.0, -3108.0, 4422.0, 55.0, -3096.0))) {
            в.discard();
        }
        McFriend.LOGGER.info("ПРОВЕРКА | кирки: место над стеной с углём, сменил блоков {}", сменил);
    }

    static void надСтенойБезУгля(ServerWorld мир) {
        ПроверкаКирки.надСтеной(мир);
        for (BlockPos к : НАД_СТЕНОЙ_УГОЛЬ) {
            мир.setBlockState(к, Blocks.STONE.getDefaultState(), 2);
        }
    }

    static void дождь(Проверка.Сцена с) {
        с.мир.getServer().getOverworld().setWeather(0, 6000, true, false);
        Проверка.погодаТебе(с.мир.getServer(), true);
    }

    static int земля(ServerWorld мир, int x, int z) {
        return мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    static void безКоробок(ServerWorld мир) {
        for (int x = 4610; x <= 4652; ++x) {
            for (int z = -3085; z <= -3079; ++z) {
                BlockPos где;
                int y = мир.getChunkManager().getChunkGenerator().getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, (HeightLimitView)мир, мир.getChunkManager().getNoiseConfig());
                for (int выше = 0; выше <= 4; ++выше) {
                    где = new BlockPos(x, y + выше, z);
                    if (!мир.getBlockState(где).isOf(Blocks.DIRT)) continue;
                    мир.setBlockState(где, Blocks.AIR.getDefaultState(), 3);
                }
                for (int ниже = 1; ниже <= 5; ++ниже) {
                    где = new BlockPos(x, y - ниже, z);
                    if (!мир.getBlockState(где).isAir()) continue;
                    мир.setBlockState(где, (ниже == 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).getDefaultState(), 3);
                }
            }
        }
    }

    static void безБоя() {
        if (OpenSkills.открыт("borya", "бой")) {
            OpenSkills.переключить("borya", "бой");
        }
        OpenSkills.закрытьВетку("fight");
    }

    static void подСтрелы(BoryaEntity б) {
        if (стрелок != null) {
            стрелок.discard();
        }
        ServerWorld мир = (ServerWorld)б.getWorld();
        int x = б.getBlockX() - 12;
        int z = б.getBlockZ();
        SkeletonEntity скелет = (SkeletonEntity)EntityType.SKELETON.create((World)мир);
        скелет.refreshPositionAndAngles((double)x + 0.5, (double)ПроверкаКирки.земля(мир, x, z), (double)z + 0.5, -90.0f, 0.0f);
        скелет.initialize((ServerWorldAccess)мир, мир.getLocalDifficulty(скелет.getBlockPos()), SpawnReason.COMMAND, null);
        скелет.equipStack(EquipmentSlot.MAINHAND, new ItemStack((ItemConvertible)Items.BOW));
        ItemStack каска = new ItemStack((ItemConvertible)Items.LEATHER_HELMET);
        каска.set(DataComponentTypes.UNBREAKABLE, new UnbreakableComponent(false));
        скелет.equipStack(EquipmentSlot.HEAD, каска);
        скелет.setEquipmentDropChance(EquipmentSlot.HEAD, 0.0f);
        скелет.setPersistent();
        скелет.setAiDisabled(true);
        скелет.setTarget((LivingEntity)б);
        мир.spawnEntity((Entity)скелет);
        стрелок = скелет;
        McFriend.LOGGER.info("ПРОВЕРКА | стрела: Боря в {}, скелет в {}", б.getBlockPos().toShortString(), скелет.getBlockPos().toShortString());
    }

    static void стрела(BoryaEntity б) {
        World world;
        if (стрелок == null || !стрелок.isAlive() || !((world = б.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        Vec3d куда = б.getPos().subtract(стрелок.getPos()).multiply(1.0, 0.0, 1.0).normalize();
        ArrowEntity стрела = new ArrowEntity((World)мир, (LivingEntity)стрелок, new ItemStack((ItemConvertible)Items.ARROW), new ItemStack((ItemConvertible)Items.BOW));
        стрела.setPosition(б.getX() - куда.x * 2.0, б.getY() + (double)б.getHeight() * 0.6, б.getZ() - куда.z * 2.0);
        стрела.setVelocity(куда.x, 0.0, куда.z, 2.0f, 0.0f);
        мир.spawnEntity((Entity)стрела);
        McFriend.LOGGER.info("ПРОВЕРКА | стрела: пущена в Борю на бегу, он в {}", б.getBlockPos().toShortString());
    }

    static void бегСчёт(BoryaEntity б, int секундБега, int секундНеВСчёт, boolean второй) {
        б.долгийБег().поставить((long)секундБега * 20L, (long)секундНеВСчёт * 20L, второй);
        McFriend.LOGGER.info("ПРОВЕРКА | долгий бег: в счёт {} с бега, подряд не в счёт {} с, {}", new Object[]{секундБега, секундНеВСчёт, второй ? "первая фраза уже была" : "первой фразы ещё не было"});
    }

    static void безСледовНаПолосе(ServerWorld мир) {
        мир.getChunk(БЕГ_КРОВАТЬ.getX() >> 4, БЕГ_КРОВАТЬ.getZ() >> 4);
        for (int y = 55; y <= 75; ++y) {
            for (int dz = 0; dz >= -1; --dz) {
                BlockPos p = new BlockPos(БЕГ_КРОВАТЬ.getX(), y, БЕГ_КРОВАТЬ.getZ() + dz);
                if (!(мир.getBlockState(p).getBlock() instanceof BedBlock)) continue;
                мир.setBlockState(p, Blocks.AIR.getDefaultState(), 18);
            }
        }
        int x = БЕГ_ДОМ.getX();
        int z = БЕГ_ДОМ.getZ();
        мир.getChunk(x >> 4, z >> 4);
        int y = мир.getChunkManager().getChunkGenerator().getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, (HeightLimitView)мир, мир.getChunkManager().getNoiseConfig());
        if (!мир.getBlockState(new BlockPos(x - 2, y, z - 2)).isOf(Blocks.OAK_PLANKS)) {
            return;
        }
        for (int dx = -3; dx <= 3; ++dx) {
            for (int dz = -3; dz <= 4; ++dz) {
                for (int h = 0; h <= 10; ++h) {
                    мир.setBlockState(new BlockPos(x + dx, y + h, z + dz), Blocks.AIR.getDefaultState(), 2);
                }
                мир.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.GRASS_BLOCK.getDefaultState(), 2);
            }
        }
        McFriend.LOGGER.info("ПРОВЕРКА | домик сцены «Долгий бег: у дома» у полосы убран");
    }

    static void бегКровать(ServerWorld мир) {
        int x = БЕГ_КРОВАТЬ.getX();
        int z = БЕГ_КРОВАТЬ.getZ();
        int y = ПроверкаКирки.земля(мир, x, z);
        BlockState кровать = (BlockState)Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH);
        мир.setBlockState(new BlockPos(x, y, z), (BlockState)кровать.with(BedBlock.PART, BedPart.FOOT), 2);
        мир.setBlockState(new BlockPos(x, y, z - 1), (BlockState)кровать.with(BedBlock.PART, BedPart.HEAD), 2);
    }

    static void долгийБег(Проверка.Сцена с, int вперёд, double позади, int секундБега, int секундНеВСчёт, boolean второй, boolean уДома) {
        int x = 4712 + вперёд;
        int z = -3169;
        с.мир.getChunk(x >> 4, z >> 4);
        ПроверкаКирки.безСледовНаПолосе(с.мир);
        с.домик(уДома ? БЕГ_ДОМ : ПроверкаДомИд.ДОМИК);
        с.наМесте(new BlockPos(x, ПроверкаКирки.земля(с.мир, x, z), z), -90.0f).заТобой().потом(б -> {
            int бx = (int)Math.floor((double)x + 0.5 - позади);
            б.requestTeleport((double)x + 0.5 - позади, ПроверкаКирки.земля(с.мир, бx, z), (double)z + 0.5);
            MineProgress.сброс();
            ПроверкаКирки.мешок(б, 0, 10.0);
            ПроверкаКирки.бегСчёт(б, секундБега, секундНеВСчёт, второй);
        });
    }

    static Проверка.Сцена уСвода(Проверка.Сцена с, boolean заТобой, Consumer<BoryaEntity> ещё) {
        ПроверкаШахта.прогрузить(с.мир, СВОД_РУДА);
        ПроверкаКирки.безКроватей(с.мир, СВОД_РУДА);
        ПроверкаКирки.надСтенойБезУгля(с.мир);
        Проверка.Сцена сц = ПроверкаШахта.встать(с, СВОД_КАРМАН, 90.0f);
        return (заТобой ? сц.заТобой() : сц).потом(б -> {
            ПроверкаКирки.надСтенойБезУгля(с.мир);
            ПроверкаШахта.боря(б, НАД_СТЕНОЙ_БОРЯ, 90.0f);
            б.flip("ходить за мной", заТобой);
            if (заТобой) {
                б.шахта().позвал((BoryaEntity)б);
            }
            ПроверкаКирки.умеетЖелезной("золото", "красная", "алмаз", "изумруд");
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(27, new ItemStack((ItemConvertible)Items.IRON_PICKAXE));
            ещё.accept((BoryaEntity)б);
        });
    }

    static void уступ(ServerWorld мир) {
        Placed отметки = Placed.of(мир);
        int сменил = 0;
        for (int z = -3104; z <= -3084; ++z) {
            for (int x = 4646; x <= 4661; ++x) {
                int верх = x <= 4653 ? 61 : 63;
                for (int y = 57; y <= 70; ++y) {
                    BlockPos к = new BlockPos(x, y, z);
                    BlockState что = (y < верх ? Blocks.DIRT : (y == верх ? Blocks.GRASS_BLOCK : Blocks.AIR)).getDefaultState();
                    if (!мир.getBlockState(к).equals(что)) {
                        мир.setBlockState(к, что, 2);
                        ++сменил;
                    }
                    отметки.снять(к);
                }
            }
        }
        for (ItemEntity в : мир.getNonSpectatingEntities(ItemEntity.class, new Box(4643.0, 55.0, -3106.0, 4663.0, 72.0, -3082.0))) {
            в.discard();
        }
        McFriend.LOGGER.info("ПРОВЕРКА | уступ в 2 блока у {}, {}: сменил блоков {}", new Object[]{4653, -3094, сменил});
    }

    static void ступенька(Проверка.Сцена с, int земли) {
        с.мир.getChunk(290, -194);
        ПроверкаКирки.уступ(с.мир);
        с.мир.getServer().getOverworld().setTimeOfDay(121500L);
        BoryaProgress.часыСдвинули(с.мир.getServer().getOverworld());
        с.домик(ПроверкаДомИд.ДОМИК);
        с.наМесте(new BlockPos(4658, 64, -3094), 90.0f).заТобой().потом(б -> {
            б.requestTeleport(4650.5, 62.0, -3093.5);
            MineProgress.сброс();
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(35, new ItemStack((ItemConvertible)Items.DIRT, земли));
        });
    }

    static Проверка.Сцена проситсяДнём(Проверка.Сцена с, int даль, Consumer<BoryaEntity> ещё) {
        return с.поле(4650, -3082, даль).через(1, б -> {
            MineProgress.сброс();
            ПроверкаКирки.безБоя();
            ПроверкаКирки.шахтаУБори(true);
            ПроверкаКирки.мешок(б, 0, 10.0);
            ПроверкаКирки.безКоробок(с.мир);
            б.шахта().сам().жребий((BoryaEntity)б, true);
            ещё.accept((BoryaEntity)б);
        });
    }

    static Проверка.Сцена проситсяНочью(Проверка.Сцена с, Consumer<BoryaEntity> ещё, String ... навыки) {
        FightProgress.сброс();
        OpenSkills.открыть("borya", "бой");
        for (String навык : навыки) {
            OpenSkills.открыть("fight", навык);
        }
        ServerWorld верх = с.мир.getServer().getOverworld();
        long сейчас = верх.getTimeOfDay();
        верх.setTimeOfDay(сейчас - Math.floorMod(сейчас, 24000L) + 12400L);
        BoryaProgress.часыСдвинули(верх);
        return с.домик(ПроверкаДомИд.ДОМИК).кровати().через(1, б -> {
            MineProgress.сброс();
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.шахта().сам().жребийНочи((BoryaEntity)б, true);
            ещё.accept((BoryaEntity)б);
        }).через(142, б -> {
            long час = верх.getTimeOfDay();
            верх.setTimeOfDay(час - Math.floorMod(час, 24000L) + 12600L);
            BoryaProgress.часыСдвинули(верх);
        });
    }

    static void зомбиУДвери(Проверка.Сцена с) {
        int x = ПроверкаДомИд.ДОМИК.getX();
        int z = ПроверкаДомИд.ДОМИК.getZ() + 11;
        ZombieEntity зомби = (ZombieEntity)EntityType.ZOMBIE.create((World)с.мир);
        зомби.refreshPositionAndAngles((double)x + 0.5, (double)ПроверкаКирки.земля(с.мир, x, z), (double)z + 0.5, 180.0f, 0.0f);
        зомби.setPersistent();
        зомби.setHealth(6.0f);
        зомби.setTarget((LivingEntity)с.ты);
        с.мир.spawnEntity((Entity)зомби);
        McFriend.LOGGER.info("ПРОВЕРКА | ночная просьба: зомби у двери, {}", зомби.getBlockPos().toShortString());
    }

    static void голоден(BoryaEntity б) {
        б.addCommandTag("голод_без_жребия");
        ПроверкаГолод.сытость(б, 4.0);
    }

    static void сТопором(BoryaEntity б) {
        б.bag().setStack(0, new ItemStack((ItemConvertible)Items.WOODEN_AXE));
    }

    static Проверка.Сцена подКрышей(Проверка.Сцена с, boolean земляная, Consumer<BoryaEntity> ещё) {
        BlockPos где = ПроверкаДомИд.ДОМИК;
        int x = где.getX();
        int z = где.getZ();
        с.домик(где).кровати().деревоНаЗемле(x, z + 14);
        if (земляная) {
            int y = с.мир.getChunkManager().getChunkGenerator().getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, (HeightLimitView)с.мир, с.мир.getChunkManager().getNoiseConfig());
            for (int dx = -2; dx <= 2; ++dx) {
                for (int dz = -2; dz <= 2; ++dz) {
                    с.мир.setBlockState(new BlockPos(x + dx, y + 4, z + dz), Blocks.DIRT.getDefaultState(), 2);
                    for (int h = 0; h < 4 && (Math.abs(dx) == 2 || Math.abs(dz) == 2); ++h) {
                        BlockPos стена = new BlockPos(x + dx, y + h, z + dz);
                        if (с.мир.getBlockState(стена).getBlock() instanceof DoorBlock) continue;
                        с.мир.setBlockState(стена, Blocks.DIRT.getDefaultState(), 2);
                    }
                }
            }
        }
        return с.через(1, б -> {
            MineProgress.сброс();
            ПроверкаКирки.мешок(б, 0, 10.0);
            ещё.accept((BoryaEntity)б);
        });
    }

    static Проверка.Сцена вКолодце(Проверка.Сцена с, Consumer<BoryaEntity> ещё) {
        return с.поле(4650, -3082, 6).через(1, б -> {
            MineProgress.сброс();
            ПроверкаКирки.безКоробок(с.мир);
            ПроверкаКирки.мешок(б, 0, 10.0);
            int x = 4644;
            int z = -3082;
            int верх = ПроверкаКирки.земля(с.мир, x, z);
            for (int y = верх - 4; y < верх + 3; ++y) {
                с.мир.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState(), 3);
            }
            б.requestTeleport((double)x + 0.5, верх - 4, (double)z + 0.5);
            McFriend.LOGGER.info("ПРОВЕРКА | колодец: дно {} {} {}, земля наверху на {}", new Object[]{x, верх - 4, z, верх});
            ещё.accept((BoryaEntity)б);
        });
    }

    static void уСтеныСКирками(ServerWorld мир, BoryaEntity б, String[] ещёВзяты, Item ... кирки) {
        ПроверкаКирки.уголь(мир, СТЕНА);
        ПроверкаКирки.умеетЖелезной("золото", "красная", "алмаз", "изумруд");
        ПроверкаКирки.взяты(ещёВзяты);
        ПроверкаКирки.мешок(б, 0, 10.0);
        for (Item кирка : кирки) {
            ((SimpleInventory)б.bag()).addStack(new ItemStack((ItemConvertible)кирка));
        }
    }

    static void угольКак(ServerWorld мир, List<BlockPos> жила) {
        for (BlockPos к : жила) {
            if (мир.getBlockState(к).isOf(Blocks.COAL_ORE)) continue;
            мир.setBlockState(к, Blocks.COAL_ORE.getDefaultState(), 2);
        }
    }

    static void ямкаЛавы(ServerWorld мир, BlockPos к) {
        for (Direction d : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos р = к.offset(d);
            if (мир.getBlockState(р).isFullCube((BlockView)мир, р)) continue;
            мир.setBlockState(р, Blocks.STONE.getDefaultState(), 2);
        }
        мир.setBlockState(к, Blocks.LAVA.getDefaultState(), 2);
        McFriend.LOGGER.info("ПРОВЕРКА | кирки: ямка лавы в {}", к.toShortString());
    }

    static BlockPos лаваВплотную(ServerWorld мир, BlockPos руда, BlockPos ты) {
        ArrayList<Direction> стороны = new ArrayList<Direction>(List.of(Direction.values()));
        double дx = руда.getX() - ты.getX();
        double дz = руда.getZ() - ты.getZ();
        стороны.sort(Comparator.comparingDouble(d -> d.getAxis().isVertical() ? 10.0 : -((double)d.getOffsetX() * дx + (double)d.getOffsetZ() * дz)));
        for (Direction d2 : стороны) {
            BlockPos к = руда.offset(d2);
            if (!мир.getBlockState(к).isIn(BlockTags.BASE_STONE_OVERWORLD)) continue;
            boolean закрыта = true;
            for (Direction е : Direction.values()) {
                BlockPos р = к.offset(е);
                if (р.equals(руда) || мир.getBlockState(р).isFullCube((BlockView)мир, р)) continue;
                закрыта = false;
                break;
            }
            if (!закрыта) continue;
            мир.setBlockState(к, Blocks.LAVA.getDefaultState(), 2);
            McFriend.LOGGER.info("ПРОВЕРКА | кирки: лава вплотную за углём {} — в {}", руда.toShortString(), к.toShortString());
            return к.toImmutable();
        }
        McFriend.LOGGER.info("ПРОВЕРКА | кирки: за углём {} места для лавы нет", руда.toShortString());
        return null;
    }

    static BlockPos ямкаУГлубокой(ServerWorld мир) {
        for (int r = 3; r <= 4; ++r) {
            for (int dx = -r; dx <= r; ++dx) {
                for (int dz = -r; dz <= r; ++dz) {
                    BlockPos пол;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !мир.getBlockState(пол = ГЛУБОКО.add(dx, -1, dz)).isFullCube((BlockView)мир, пол) || !мир.getBlockState(пол.up()).isAir() || !мир.getBlockState(пол.up(2)).isAir()) continue;
                    ПроверкаКирки.ямкаЛавы(мир, пол);
                    return пол;
                }
            }
        }
        return null;
    }

    static BlockPos угольУЯмки(ServerWorld мир) {
        for (int r = 3; r <= 4; ++r) {
            for (int dx = -r; dx <= r; ++dx) {
                for (int dz = -r; dz <= r; ++dz) {
                    BlockPos пол;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !ПроверкаКирки.открытыйПол(мир, пол = ГЛУБОКО.add(dx, -1, dz))) continue;
                    for (Direction d : Direction.Type.HORIZONTAL) {
                        BlockPos ям = пол.offset(d);
                        if (!ПроверкаКирки.открытыйПол(мир, ям) || Math.max(Math.abs(ям.getX() - ГЛУБОКО.getX()), Math.abs(ям.getZ() - ГЛУБОКО.getZ())) < 3) continue;
                        мир.setBlockState(пол, Blocks.COAL_ORE.getDefaultState(), 2);
                        ПроверкаКирки.ямкаЛавы(мир, ям);
                        McFriend.LOGGER.info("ПРОВЕРКА | кирки: уголь в полу {}, ямка лавы вплотную {}", пол.toShortString(), ям.toShortString());
                        return пол;
                    }
                }
            }
        }
        return null;
    }

    static boolean открытыйПол(ServerWorld мир, BlockPos пол) {
        return мир.getBlockState(пол).isFullCube((BlockView)мир, пол) && мир.getBlockState(пол.up()).isAir() && мир.getBlockState(пол.up(2)).isAir();
    }

    static void безЛавыУГлубокой(ServerWorld мир) {
        if (мир.getFluidState(КАПЛИ_ЛАВА).isIn(FluidTags.LAVA)) {
            мир.setBlockState(КАПЛИ_ЛАВА, Blocks.STONE.getDefaultState(), 2);
        }
        for (BlockPos к : BlockPos.iterate((BlockPos)ГЛУБОКО.add(-5, -1, -5), (BlockPos)ГЛУБОКО.add(5, -1, 5))) {
            if (!мир.getFluidState(к).isIn(FluidTags.LAVA) && !мир.getBlockState(к).isOf(Blocks.COAL_ORE)) continue;
            мир.setBlockState(к, Blocks.STONE.getDefaultState(), 2);
        }
    }

    static void шахтаУБори(boolean открыта) {
        if (OpenSkills.шахта() != открыта) {
            OpenSkills.переключить("borya", "шахта");
        }
    }

    static Проверка.Сцена подарокКирки(Проверка.Сцена с, Item что, Consumer<BoryaEntity> ещё) {
        return с.поле(ДОМИК.getX() + 1, ДОМИК.getZ() + 4, 2).через(1, б -> {
            ПроверкаКирки.мешок(б, 40, 10.0);
            ещё.accept((BoryaEntity)б);
            с.ты.getInventory().insertStack(new ItemStack((ItemConvertible)что));
        });
    }

    static Проверка.Сцена уРуды(Проверка.Сцена с, BlockPos руда, double от, double до, Consumer<BoryaEntity> ещё) {
        ПроверкаШахта.прогрузить(с.мир, руда);
        ПроверкаКирки.безКроватей(с.мир, руда);
        BlockPos ты = ПроверкаПостройки.рядом(с.мир, руда, от, до);
        if (ты == null) {
            McFriend.LOGGER.warn("ПРОВЕРКА | кирки: у руды {} негде встать", руда.toShortString());
            return с;
        }
        float лицом = (float)(Math.atan2(руда.getZ() - ты.getZ(), руда.getX() - ты.getX()) * 180.0 / Math.PI) - 90.0f;
        return ПроверкаШахта.встать(с, ты, лицом).заТобой().потом(б -> {
            BlockPos к = ПроверкаПостройки.рядом(с.мир, с.ты.getBlockPos(), 1.0, 3.0);
            if (к != null) {
                ПроверкаШахта.боря(б, к, с.ты.getYaw());
            }
            б.flip("ходить за мной", true);
            б.шахта().позвал((BoryaEntity)б);
            ещё.accept((BoryaEntity)б);
        });
    }

    static void безКроватей(ServerWorld мир, BlockPos центр) {
        int убрал = 0;
        for (BlockPos к : BlockPos.iterate((BlockPos)центр.add(-16, -6, -16), (BlockPos)центр.add(16, 6, 16))) {
            if (!(мир.getBlockState(к).getBlock() instanceof BedBlock)) continue;
            мир.setBlockState(к, Blocks.AIR.getDefaultState(), 18);
            ++убрал;
        }
        if (убрал > 0) {
            McFriend.LOGGER.info("ПРОВЕРКА | кирки: убрал кроватей прошлых проб {}", (убрал / 2));
        }
    }

    static Проверка.Сцена тут(Проверка.Сцена с, BlockPos ты, BlockPos руда, Consumer<BoryaEntity> ещё) {
        ПроверкаШахта.прогрузить(с.мир, ты);
        ПроверкаКирки.шахтаУБори(true);
        ПроверкаКирки.безКроватей(с.мир, ты);
        float лицом = (float)(Math.atan2(руда.getZ() - ты.getZ(), руда.getX() - ты.getX()) * 180.0 / Math.PI) - 90.0f;
        return ПроверкаШахта.встать(с, ты, лицом).заТобой().потом(б -> {
            BlockPos к = ПроверкаПостройки.рядом(с.мир, с.ты.getBlockPos(), 1.0, 3.0);
            if (к != null) {
                ПроверкаШахта.боря(б, к, с.ты.getYaw());
            }
            б.flip("ходить за мной", true);
            б.шахта().позвал((BoryaEntity)б);
            ещё.accept((BoryaEntity)б);
        });
    }

    static Проверка.Сцена вГлубокой(Проверка.Сцена с, Consumer<BoryaEntity> ещё) {
        ПроверкаКирки.безЛавыУГлубокой(с.мир);
        return ПроверкаКирки.тут(с, ГЛУБОКО, ЖЕЛЕЗО.get(0), ещё);
    }

    static void жила(ServerWorld мир, List<BlockPos> где, Block руда) {
        Placed отметки = Placed.of(мир);
        int поставил = 0;
        for (BlockPos к : где) {
            if (!мир.getBlockState(к).isOf(руда)) {
                мир.setBlockState(к, руда.getDefaultState(), 2);
                ++поставил;
            }
            отметки.снять(к);
        }
        McFriend.LOGGER.info("ПРОВЕРКА | кирки: жила {} блоков ({}), вернул {}", new Object[]{где.size(), руда.getName().getString(), поставил});
    }

    static void толькоНуВот(BoryaEntity б) {
        Set<String> колода = б.met().колода(Lines.ШАХТА_НЕ_ВЗЯТЬ);
        for (Lines.Фраза фраза : Lines.все(Lines.ШАХТА_НЕ_ВЗЯТЬ)) {
            if (фраза.текст().startsWith("Ну вот,")) continue;
            колода.add(фраза.текст());
        }
    }

    static void железо(ServerWorld мир) {
        for (BlockPos к : ЖЕЛЕЗО) {
            if (мир.getBlockState(к).isOf(Blocks.IRON_ORE)) continue;
            мир.setBlockState(к, Blocks.IRON_ORE.getDefaultState(), 2);
        }
    }

    static void неУмеет() {
        MineProgress.сброс();
    }

    static void умеет(boolean первыйУгольБыл) {
        MineProgress.сброс();
        ПроверкаКирки.каменная(false);
        ПодЗемлёй.намёкСейчас = false;
        MineProgress.плюсУровень();
        MineProgress.показатьКирку();
        if (первыйУгольБыл) {
            MineProgress.первыйУгольСказан();
        }
    }

    static void мешок(BoryaEntity б, int блоковВКирке, double сил) {
        for (int i = 0; i < б.bag().size(); ++i) {
            б.bag().setStack(i, ItemStack.EMPTY);
        }
        б.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        if (блоковВКирке > 0) {
            ItemStack кирка = КиркаХозяйки.новая();
            кирка.setDamage(Math.max(0, кирка.getMaxDamage() - блоковВКирке));
            б.bag().setStack(27, кирка);
        }
        б.bag().setStack(35, new ItemStack((ItemConvertible)Items.DIRT, 64));
        б.meters().set("энергия", сил);
        ПроверкаГолод.сытость(б, 10.0);
    }

    static void кровать(ServerWorld мир, BlockPos ноги, Direction куда) {
        BlockState к = (BlockState)Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, куда);
        мир.setBlockState(ноги, (BlockState)к.with(BedBlock.PART, BedPart.FOOT), 3);
        мир.setBlockState(ноги.offset(куда), (BlockState)к.with(BedBlock.PART, BedPart.HEAD), 3);
    }

    static BlockPos подКровать(ServerWorld мир, BlockPos ты, Direction куда) {
        for (int r = 3; r <= 7; ++r) {
            for (BlockPos к : BlockPos.iterate((BlockPos)ты.add(-r, -2, -r), (BlockPos)ты.add(r, 2, r))) {
                if (к.getManhattanDistance((Vec3i)ты) < 3 || !Terrain.standable((BlockView)мир, к, 2.0) || !Terrain.standable((BlockView)мир, к.offset(куда), 2.0) || к.offset(куда).getY() != к.getY()) continue;
                return к.toImmutable();
            }
        }
        return null;
    }

    static BlockPos лаваЗаКамнем(ServerWorld мир, BlockPos руда) {
        for (BlockPos к : BlockPos.iterate((BlockPos)руда.add(-2, -2, -2), (BlockPos)руда.add(2, 2, 2))) {
            if (к.equals(руда) || !мир.getBlockState(к).isIn(BlockTags.BASE_STONE_OVERWORLD) && !мир.getFluidState(к).isIn(FluidTags.LAVA)) continue;
            boolean закрыта = true;
            for (Direction d : Direction.values()) {
                BlockState рядом = мир.getBlockState(к.offset(d));
                if (рядом.isIn(BlockTags.BASE_STONE_OVERWORLD) && !к.offset(d).equals(руда)) continue;
                закрыта = false;
                break;
            }
            if (!закрыта) continue;
            мир.setBlockState(к, Blocks.LAVA.getDefaultState(), 2);
            McFriend.LOGGER.info("ПРОВЕРКА | кирки: лава за камнем у угля {} — в {}", руда.toShortString(), к.toShortString());
            return к.toImmutable();
        }
        McFriend.LOGGER.warn("ПРОВЕРКА | кирки: за углём {} не нашлось камня под лаву", руда.toShortString());
        return null;
    }

    static void день(Проверка.Сцена с) {
        ServerWorld верх = с.мир.getServer().getOverworld();
        long сейчас = верх.getTimeOfDay();
        верх.setTimeOfDay(сейчас - Math.floorMod(сейчас, 24000L) + 1000L);
    }

    static void ночь(Проверка.Сцена с) {
        ServerWorld верх = с.мир.getServer().getOverworld();
        long сейчас = верх.getTimeOfDay();
        верх.setTimeOfDay(сейчас - Math.floorMod(сейчас, 24000L) + 14000L);
    }

    static void досилы(Проверка.Сцена с, BoryaEntity б, double сил) {
        Проверка.ждать(кто -> кто.isSleeping(), кто -> Проверка.через(400, б2 -> {
            if (б2.isSleeping()) {
                б2.meters().set("энергия", сил);
                McFriend.LOGGER.info("ПРОВЕРКА | кирки: спит 20 с — сил {}", сил);
            }
        }));
    }

    static void унести(Проверка.Сцена с, BoryaEntity б) {
        Проверка.ждать(кто -> кто.isSleeping(), кто -> Проверка.через(200, б2 -> {
            int x = с.ты.getBlockX() - 80;
            int z = с.ты.getBlockZ();
            ПроверкаШахта.прогрузить(с.мир, new BlockPos(x, 0, z));
            int y = с.мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            с.ты.teleport(с.мир, (double)x + 0.5, (double)y, (double)z + 0.5, 0.0f, 0.0f);
            McFriend.LOGGER.info("ПРОВЕРКА | кирки: ты унесён наверх, {} {} {}", new Object[]{x, y, z});
        }));
    }

    static void сундукиДома(BoryaEntity б) {
        ServerWorld мир = (ServerWorld)б.getWorld();
        HomeMemory.Дом дом = б.дом().дом();
        if (дом == null) {
            return;
        }
        BlockPos дальний = new BlockPos(ДОМИК.getX() + 1, дом.низ(), ДОМИК.getZ() - 1);
        BlockPos уДвери = new BlockPos(ДОМИК.getX() - 1, дом.низ(), ДОМИК.getZ() + 1);
        мир.setBlockState(дальний, Blocks.CHEST.getDefaultState(), 3);
        мир.setBlockState(уДвери, Blocks.CHEST.getDefaultState(), 3);
        Inventory а = net.donila.friend.box.Box.at((World)мир, дальний);
        Inventory в = net.donila.friend.box.Box.at((World)мир, уДвери);
        if (а != null) {
            а.clear();
            а.setStack(0, new ItemStack((ItemConvertible)Items.COAL, 3));
        }
        if (в != null) {
            в.clear();
        }
    }

    static {
        БЕГ_ДОМ = ПроверкаКирки.б(4718, 0, -3162);
        БЕГ_КРОВАТЬ = ПроверкаКирки.б(4712, 0, -3166);
        СВОД_РУДА = ПроверкаКирки.б(4414, 51, -3101);
        СВОД_КАРМАН = ПроверкаКирки.б(4415, 51, -3101);
        ЛАВА_ЖИЛА = List.of(ПроверкаКирки.б(4275, 16, -3167), ПроверкаКирки.б(4274, 17, -3166), ПроверкаКирки.б(4275, 17, -3166), ПроверкаКирки.б(4275, 17, -3165), ПроверкаКирки.б(4275, 18, -3167), ПроверкаКирки.б(4274, 18, -3166), ПроверкаКирки.б(4275, 18, -3166), ПроверкаКирки.б(4274, 18, -3165), ПроверкаКирки.б(4275, 18, -3165), ПроверкаКирки.б(4275, 18, -3164));
        ЛАВА_ЯМКА = ПроверкаКирки.б(4276, 16, -3167);
        КАПЛИ_ЛАВА = ПроверкаКирки.б(4402, 34, -3103);
        ПУНКТЫ = List.of(new Проверка.Пункт("Кирки: кирка хозяйки в мешке", "Ты у домика, Боря рядом, у него мешок, как у нового Бори. Нажми Shift и правую кнопку по Боре: откроется его мешок. Наведи на кирку в ячейке кирки.", "Там деревянная кирка «Кирка прежней хозяйки», под названием серым: «Досталась Боре от прежней хозяйки. Совсем старая.». Полоска прочности на двух третях.", с -> с.поле(ДОМИК.getX() + 1, ДОМИК.getZ() + 4, 2).через(1, б -> {
            ПроверкаКирки.неУмеет();
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: учёба, миг", "Ты и Боря в глубокой пещере, «Иди за мной» включена. Боря ещё не умеет копать, но почти научился: осталось 10 секунд вместе. Стой рядом и смотри на него.", "Боря останавливается, рукой перед собой держит старую кирку и глядит на неё, говорит про кирку (например «Кажется, я понял, как это делается!»). Вокруг него зелёные искры и звук, как при новом уровне, над панелью «Боря: уровень шахты 1», в чате зелёным «У Бори открылся навык владения киркой». Договорил: у тебя само открывается окно шахты, «Деревянная кирка» вспыхивает и берётся сама, за ней на глазах открывается цепь. Пока окно открыто, Боря не копает. Закрой окно: тогда он идёт к углю на стене, встаёт к нему близко и копает.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.неУмеет();
            MineProgress.вместеСтало(11800L);
            MineProgress.плюсРуда("уголь");
            MineProgress.плюсРуда("железо");
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: учёба, руда, что он показал", "Ты и Боря в глубокой пещере у стены с железом. Боря ещё не умеет копать; вместе в шахте вы уже 11 минут, одну руду (уголь) он тебе уже показывал, а ты добыл. У тебя каменная кирка. Стой и смотри: он покажет железо на стене перед тобой. Тогда сам добудь это железо.", "Боря говорит про железо на стене. Ты добыл железо, и тут же Боря учится: стоп, кирка хозяйки перед собой, фраза, в чате надпись, окно шахты само.", с -> ПроверкаКирки.уРуды(с, ЖЕЛЕЗО.get(0), 3.0, 6.0, б -> {
            ПроверкаКирки.железо(с.мир);
            ПроверкаКирки.неУмеет();
            MineProgress.вместеСтало(13200L);
            MineProgress.плюсРуда("уголь");
            ПроверкаКирки.мешок(б, 40, 10.0);
            с.ты.getInventory().insertStack(new ItemStack((ItemConvertible)Items.STONE_PICKAXE));
        })), new Проверка.Пункт("Кирки: учёба, 30 минут", "Ты и Боря в глубокой пещере. Боря не умеет копать, руды ты при нём не добывал, но вместе в шахте вы уже почти 30 минут. Стой рядом 10 секунд.", "Боря учится сам, без руды: стоп, кирка хозяйки перед собой, фраза, в чате надпись, окно шахты.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.неУмеет();
            MineProgress.вместеСтало(35800L);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: окно шахты, «Скоро»", "Ты у домика. Боря умеет копать, у него второй уровень шахты и одно очко. Нажми K и открой «Шахту». Наведи на «Находки», потом нажми на них.", "В подсказке внизу серым: «Скоро». Нажал: глухой звук, навык не берётся, очко осталось. «Деревянная кирка» взята.", с -> с.поле(ДОМИК.getX() + 1, ДОМИК.getZ() + 4, 2).через(1, б -> {
            ПроверкаКирки.умеет(true);
            MineProgress.плюсУровень();
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: первый уголь", "Ты и Боря в глубокой пещере, на стене перед вами уголь. Боря умеет копать, но угля сам ещё ни разу не добывал. Стой и смотри.", "Боря идёт к углю и бьёт его киркой хозяйки, как бил бы ты деревянной: замах, стук, крошка, трещины. Уголь пропал и сразу у Бори. После первого блока берёт уголь рукой перед собой, глядит на него и радуется («У меня получилось!» или похоже). Договорил: копает дальше. У угля встаёт близко, как встал бы ты.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(false);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: жила до конца, ты ушёл", "Ты и Боря в глубокой пещере, на стене большая жила угля. Боря умеет копать. Когда он начнёт бить уголь, уйди от Бори дальше 25 блоков (по пещере или наверх) и жди там.", "Боря копает жилу, хотя ты ушёл; на тебя не оглядывается, молчит. С мига, как ты ушёл дальше 24 блоков, у него ещё 30 секунд. Жила кончилась или 30 секунд прошли: бросает её, что жила кончилась, не говорит. Дальше идёт к тебе; есть рядом с тобой другой уголь, может взять и его.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: уголь высоко", "Ты и Боря в глубокой пещере, уголь в потолке, высоко над полом. Боря умеет копать, у него земля. Стой и смотри.", "Боря сам строит к углю: ставит блоки мостиком и столбиком, как когда идёт за тобой, и бьёт уголь, как только достал. Берёт все девять блоков. Потом спускается к тебе. Отдельного столбика под углём он больше не ставит и не разбирает.", с -> ПроверкаКирки.тут(с, ВЫСОКО_ТЫ, ВЫСОКО.get(0), б -> {
            ПроверкаКирки.уголь(с.мир, ВЫСОКО);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: уголь у лавы", "Ты и Боря в глубокой пещере. В полу уголь, а вплотную к нему ямка с лавой, её видно. Боря умеет копать. Стой и смотри, в ямку не наступай.", "Уголь Боря не трогает. Поворачивается к нему и говорит, что там лава и он не станет рисковать. «Над лавой» не говорит: лава сбоку.", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.угольУЯмки(с.мир);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: большая жила, ты рядом", "Ты и Боря в глубокой пещере у стены с большой жилой угля. Боря умеет копать. Стой рядом и смотри минуту.", "Боря выкапывает жилу целиком: пока ты рядом, через 30 секунд её не бросает.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: уголь за нишей", "Ты и Боря в глубокой пещере у стены. В углу стены два угля, а вплотную к ним только узкая ниша: вход в неё высотой в 1 блок. Боря умеет копать. Стой рядом и смотри.", "Верхний уголь Боря сразу выкапывает с того места, откуда достаёт, в нишу за ним не лезет. Нижний достать можно только из ниши: к нему Боря прокапывает ход и выкапывает. По 12 секунд на месте не стоит.", с -> {
            ПроверкаШахта.прогрузить(с.мир, УГОЛ_НИША.get(0));
            ПроверкаКирки.надСтенойБезУгля(с.мир);
            ПроверкаКирки.ниша(с.мир);
            ПроверкаКирки.уРудыТут(с, УГОЛ_НИША.get(0), НИША_ТЫ, НИША_БОРЯ, б -> {
                ПроверкаКирки.умеет(true);
                ПроверкаКирки.мешок(б, 40, 10.0);
            });
        }), new Проверка.Пункт("Кирки: кирка хозяйки ломается посреди жилы", "Ты и Боря в глубокой пещере у стены с большой жилой угля. Боря умеет копать, в кирке хозяйки осталось 15 блоков, есть запасная деревянная. Стой рядом и смотри минуту.", "Посреди жилы кирка хозяйки ломается. Боря стоит не меньше 3 секунд и грустит, потом копает запасной и выкапывает жилу до конца. Новую кирку у тебя не просит.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 15, 10.0);
            б.bag().setStack(37, new ItemStack((ItemConvertible)Items.WOODEN_PICKAXE));
        })), new Проверка.Пункт("Кирки: за тобой сквозь стенку", "Ты и Боря в каменной комнате под землёй, между вами каменная стенка в 1 блок. Обход есть, но длинный: коридор вокруг, 34 шага. У Бори кирка хозяйки, «Иди за мной» включена. Стой и смотри на стенку.", "Боря подходит к стенке, пробивает в ней проход киркой, проходит к тебе и встаёт блоках в шести. На всё секунд 5. В обход не бежит.", с -> ПроверкаКирки.вКомнате(с, Стенка.КАМЕНЬ, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: стенка с проходом", "Та же комната, но в стенке сбоку есть проход. У Бори кирка хозяйки, «Иди за мной» включена. Стой и смотри.", "Боря идёт к тебе через проход и встаёт блоках в шести. Стенку не ломает: пешком тут быстрее.", с -> ПроверкаКирки.вКомнате(с, Стенка.ПРОХОД, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: стенка из твоих блоков", "Та же комната, но стенка из булыжника, который поставил ты. У Бори кирка хозяйки, «Иди за мной» включена. Стой и смотри: Боря появится из коридора слева впереди.", "Твою стенку Боря не трогает и камень рядом не роет. Бежит в обход по коридору и выходит из него слева впереди, секунд через 7.", с -> ПроверкаКирки.вКомнате(с, Стенка.ТВОЯ, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: без кирки, стенка из камня", "Та же комната, стенка каменная, а кирки у Бори нет. «Иди за мной» включена. Стой и смотри: Боря появится из коридора слева впереди.", "Камень рукой Боря не ломает. Бежит в обход по коридору и выходит из него слева впереди, секунд через 7.", с -> ПроверкаКирки.вКомнате(с, Стенка.КАМЕНЬ, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 0, 10.0);
        })), new Проверка.Пункт("Кирки: без кирки, стенка из земли", "Та же комната, стенка из земли, а кирки у Бори нет. «Иди за мной» включена. Стой и смотри на стенку.", "Землю Боря прокапывает рукой, проходит сквозь стенку к тебе и встаёт блоках в шести. На всё секунд 5. В обход не бежит.", с -> ПроверкаКирки.вКомнате(с, Стенка.ЗЕМЛЯ, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 0, 10.0);
        })), new Проверка.Пункт("Кирки: каменная кирка в окне", "Ты у домика. Боря умеет копать, у него второй уровень шахты и одно очко. Нажми K и открой «Шахту». Нажми на «Каменная и золотая кирка».", "Навык берётся: загорается, очко потрачено.", с -> с.поле(ДОМИК.getX() + 1, ДОМИК.getZ() + 4, 2).через(1, б -> {
            ПроверкаКирки.умеет(true);
            MineProgress.плюсУровень();
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: уголь старой киркой, железо каменной", "Ты и Боря в каменной комнате. В стене перед Борей два угля и два железа. Навык «Каменная и золотая кирка» взят, у Бори кирка хозяйки и каменная кирка. Стой и смотри, какая кирка у него в руке.", "Уголь Боря бьёт старой киркой хозяйки, железо каменной: кирка в руке меняется. Выкапывает всё, 2 угля и 2 железа.", с -> ПроверкаКирки.вКомнатеРуда(с, Map.of(КОМНАТА.add(11, 2, 0), Blocks.COAL_ORE, КОМНАТА.add(12, 2, 0), Blocks.COAL_ORE, КОМНАТА.add(14, 2, 0), Blocks.IRON_ORE, КОМНАТА.add(15, 2, 0), Blocks.IRON_ORE), б -> {
            ПроверкаКирки.умеетКаменной(true, true);
            ПроверкаКирки.мешок(б, 40, 10.0);
            б.bag().setStack(37, new ItemStack((ItemConvertible)Items.STONE_PICKAXE));
        })), new Проверка.Пункт("Кирки: первое железо", "Ты и Боря в глубокой пещере, на стене перед вами железо: настоящая жила. Боря умеет каменной киркой, она у него есть, но железа он сам ещё ни разу не добывал. Стой и смотри.", "Боря выкапывает первый блок железа, берёт кусок в левую руку, смотрит на него и говорит одну фразу, например «Железо! Настоящее!». Договорил: кусок из левой руки пропал, в правой снова кирка, и он докапывает жилу. В конце левая рука пустая, в правой кирка.", с -> ПроверкаКирки.уРуды(с, ЖЕЛЕЗО.get(0), 3.0, 6.0, б -> {
            ПроверкаКирки.жила(с.мир, ЖЕЛЕЗО, Blocks.IRON_ORE);
            ПроверкаКирки.умеетКаменной(false, true);
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(27, new ItemStack((ItemConvertible)Items.STONE_PICKAXE));
        })), new Проверка.Пункт("Кирки: первый лазурит", "Ты и Боря в настоящей пещере: ты внизу, Боря выше, на уступе перед тобой. Лазурит наверху, в своде между вами: два блока, подними взгляд. Боря умеет каменной киркой, она у него есть, но лазурита он сам ещё ни разу не добывал. Стой и смотри.", "Боря подходит под лазурит, выкапывает первый блок, берёт лазурит в левую руку, смотрит на него и говорит одну фразу, например «Синий! Смотри, какой синий!». Договорил: лазурит из левой руки пропал, в правой снова кирка, и он докапывает второй блок. Левая рука пустая. Потом Боря может взять железо и уголь рядом: это уже не проверка.", с -> ПроверкаКирки.уРудыТут(с, ЛАЗУРИТ.get(0), ЛАЗУРИТ_ТЫ, ЛАЗУРИТ_БОРЯ, б -> {
            ПроверкаКирки.жила(с.мир, ЛАЗУРИТ, Blocks.LAPIS_ORE);
            ПроверкаКирки.умеетКаменной(true, false);
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(27, new ItemStack((ItemConvertible)Items.STONE_PICKAXE));
        })), new Проверка.Пункт("Кирки: золото каменной не взять", "Ты и Боря в каменной комнате, в стене перед Борей золото. Боря умеет каменной киркой, она у него есть. Стой и смотри полминуты.", "Золото Боря не копает: каменная кирка его не берёт. Смотрит на него и говорит тебе про золото.", с -> ПроверкаКирки.вКомнатеРуда(с, Map.of(КОМНАТА_РУДА, Blocks.GOLD_ORE), б -> {
            ПроверкаКирки.умеетКаменной(true, true);
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(27, new ItemStack((ItemConvertible)Items.STONE_PICKAXE));
        })), new Проверка.Пункт("Кирки: навык есть, каменной кирки нет", "Ты и Боря в глубокой пещере, на стене перед вами железо. Навык «Каменная и золотая кирка» взят, но у Бори только кирка хозяйки. Стой и смотри полминуты.", "Железо Боря не копает. Смотрит на него и говорит: «Ну вот, железо на стене. И где каменная кирка, когда она нужна?» В сцене звучит именно эта фраза, исправленная; в игре она одна из пятнадцати.", с -> ПроверкаКирки.уРуды(с, ЖЕЛЕЗО.get(0), 3.0, 6.0, б -> {
            ПроверкаКирки.жила(с.мир, ЖЕЛЕЗО, Blocks.IRON_ORE);
            ПроверкаКирки.умеетКаменной(true, true);
            ПодЗемлёй.намёкСейчас = true;
            ПроверкаКирки.мешок(б, 40, 10.0);
            ПроверкаКирки.толькоНуВот(б);
        })), new Проверка.Пункт("Кирки: железная кирка и удача в окне", "Ты у домика. Боря умеет копать, «Каменная и золотая кирка» взята, у тебя 4 очка шахты. Нажми K и открой «Шахту». Возьми «Железную кирку», потом «Удачу I», потом «Алмазную кирку» и «Удачу II».", "«Железная кирка» и «Удача I» берутся. После них ломается замок стенки, и берутся «Алмазная кирка» и «Удача II». «Незеритовая кирка» и «Удача III» за следующей стенкой: «Откроется позже». На «Находках»: «Скоро».", с -> с.поле(ДОМИК.getX() + 1, ДОМИК.getZ() + 4, 2).через(1, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.каменная(true);
            for (int i = 0; i < 4; ++i) {
                MineProgress.плюсУровень();
            }
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: первое золото", "Ты и Боря в глубокой пещере, в стене перед вами золото: настоящая жила. Боря умеет железной киркой, она у него есть, но золота он сам ещё ни разу не добывал. Стой и смотри.", "Боря выкапывает первый блок золота, берёт кусок в левую руку, смотрит на него и говорит одну фразу, например «Золото! Настоящее золото!». Договорил: кусок из левой руки пропал, и он докапывает жилу. Потом может взять и красную руду рядом: это уже не проверка.", с -> ПроверкаКирки.уРудыТут(с, ЗОЛОТО.get(0), ЗОЛОТО_ТЫ, ЗОЛОТО_БОРЯ, б -> {
            ПроверкаКирки.жила(с.мир, ЗОЛОТО, Blocks.GOLD_ORE);
            ПроверкаКирки.красная(с.мир);
            ПроверкаКирки.умеетЖелезной("красная", "алмаз", "изумруд");
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(27, new ItemStack((ItemConvertible)Items.IRON_PICKAXE));
        })), new Проверка.Пункт("Кирки: первая красная пыль", "Ты и Боря в глубокой пещере, у пола перед Борей красная руда (редстоун): настоящая жила. Боря умеет железной киркой, она у него есть, но красную руду он сам ещё ни разу не добывал. Стой и смотри.", "Боря бьёт красную руду, и она загорается и сыплет красные искры, как под твоей киркой. Выкопал первый блок: берёт красную пыль в левую руку, смотрит на неё и говорит одну фразу, например «Руда светилась, пока я копал!». Договорил: пыль из руки пропала, и он докапывает второй блок. Потом может взять и золото рядом: это уже не проверка.", с -> ПроверкаКирки.уРудыТут(с, КРАСНАЯ, ЗОЛОТО_ТЫ, КРАСНАЯ_БОРЯ, б -> {
            ПроверкаКирки.жила(с.мир, ЗОЛОТО, Blocks.GOLD_ORE);
            ПроверкаКирки.красная(с.мир);
            ПроверкаКирки.умеетЖелезной("золото", "алмаз", "изумруд");
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(27, new ItemStack((ItemConvertible)Items.IRON_PICKAXE));
        })), new Проверка.Пункт("Кирки: первый алмаз", "Ты и Боря в глубокой пещере. Алмазы в полу перед Борей: настоящая жила, сверху виден один блок. Боря умеет железной киркой, она у него есть, но алмазов он сам ещё ни разу не добывал. Стой и смотри.", "Боря выкапывает первый блок алмазной руды, берёт алмаз в левую руку, смотрит на него и говорит одну фразу, например «Алмаз! Настоящий алмаз!». Договорил: алмаз из руки пропал, и он докапывает жилу: ещё два блока. Потом может уйти к другой руде неподалёку: это уже не проверка.", с -> ПроверкаКирки.уРудыТут(с, АЛМАЗЫ.get(0), АЛМАЗЫ_ТЫ, АЛМАЗЫ_БОРЯ, б -> {
            ПроверкаКирки.жила(с.мир, АЛМАЗЫ, Blocks.DEEPSLATE_DIAMOND_ORE);
            ПроверкаКирки.умеетЖелезной("золото", "красная", "изумруд");
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(27, new ItemStack((ItemConvertible)Items.IRON_PICKAXE));
        })), new Проверка.Пункт("Кирки: первый изумруд", "Ты и Боря в глубокой пещере. В стене перед Борей, чуть выше головы, изумрудная руда: настоящая, один блок. Боря умеет железной киркой, она у него есть, но изумрудов он сам ещё ни разу не добывал. Стой и смотри.", "Боря выкапывает изумрудную руду, берёт изумруд в левую руку, смотрит на него и говорит одну фразу, например «Изумруд! Настоящий!». Договорил: изумруд из руки пропал. Потом может уйти к другой руде неподалёку: это уже не проверка.", с -> ПроверкаКирки.уРудыТут(с, ИЗУМРУД, ИЗУМРУД_ТЫ, ИЗУМРУД_БОРЯ, б -> {
            ПроверкаКирки.жила(с.мир, List.of(ИЗУМРУД), Blocks.DEEPSLATE_EMERALD_ORE);
            ПроверкаКирки.умеетЖелезной("золото", "красная", "алмаз");
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(27, new ItemStack((ItemConvertible)Items.IRON_PICKAXE));
        })), new Проверка.Пункт("Кирки: алмазная кирка, навык взят", "Ты и Боря в глубокой пещере у стены с углём. Навык «Алмазная кирка» взят. У Бори в инвентаре железная и алмазная кирки. Стой и смотри.", "Боря копает уголь алмазной киркой: она быстрее железной. Алмазная у него в правой руке; у железной полоска прочности полная.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> ПроверкаКирки.уСтеныСКирками(с.мир, б, new String[]{"к4"}, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE))), new Проверка.Пункт("Кирки: алмазная кирка, навыка нет", "Ты и Боря в глубокой пещере у стены с углём. Взята только «Железная кирка», «Алмазной» нет. У Бори в инвентаре железная и алмазная кирки. Стой и смотри.", "Боря копает уголь железной киркой. Алмазной не копает: навыка нет, у неё полоска прочности полная.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> ПроверкаКирки.уСтеныСКирками(с.мир, б, new String[0], Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE))), new Проверка.Пункт("Кирки: незеритовая кирка, навык взят", "Ты и Боря в глубокой пещере у стены с углём. Навыки «Алмазная кирка» и «Незеритовая кирка» взяты. У Бори в инвентаре железная, алмазная и незеритовая кирки. Стой и смотри.", "Боря копает уголь незеритовой киркой: она самая быстрая. Незеритовая у него в правой руке; у железной и алмазной полоски прочности полные.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> ПроверкаКирки.уСтеныСКирками(с.мир, б, new String[]{"к4", "к5"}, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE))), new Проверка.Пункт("Кирки: удача I", "Ты и Боря в глубокой пещере у стены с большой жилой угля: 19 блоков. Боря умеет железной киркой, взята «Удача I». Стой рядом и смотри, пока он не выкопает жилу.", "Иногда над выбитым блоком вспыхивают зелёные искры: с этого блока выпала двойная добыча. При «Удаче I» так примерно с каждым четвёртым блоком. Звука нет. В конце открой его инвентарь: угля больше 19.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> ПроверкаКирки.уСтеныСКирками(с.мир, б, new String[]{"удача1"}, Items.IRON_PICKAXE))), new Проверка.Пункт("Кирки: удача II", "Ты и Боря в глубокой пещере у стены с большой жилой угля: 19 блоков. Боря умеет железной киркой, взята «Удача II». Стой рядом и смотри, пока он не выкопает жилу.", "Зелёные искры над выбитым блоком чаще: при «Удаче II» двойная добыча примерно с каждого третьего блока. Звука нет. В конце открой его инвентарь: угля больше 19.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> ПроверкаКирки.уСтеныСКирками(с.мир, б, new String[]{"удача1", "удача2"}, Items.IRON_PICKAXE))), new Проверка.Пункт("Кирки: удача III", "Ты и Боря в глубокой пещере у стены с большой жилой угля: 19 блоков. Боря умеет железной киркой, взята «Удача III». Стой рядом и смотри, пока он не выкопает жилу.", "Зелёные искры ещё чаще: при «Удаче III» двойная добыча примерно с каждого второго блока. Звука нет. В конце открой его инвентарь: угля намного больше 19.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> ПроверкаКирки.уСтеныСКирками(с.мир, б, new String[]{"удача1", "удача2", "удача3"}, Items.IRON_PICKAXE))), new Проверка.Пункт("Кирки: уголь над головой, столб", "Ты в большой пещере, Боря рядом с тобой, в трёх блоках. Впереди в своде, в 12 блоках от тебя и в 8 блоках над полом, три блока угля: достать можно только со столбика. У Бори алмазная кирка и навык к ней. Стой и смотри.", "Боря идёт под свод. Ставит под собой столбик из земли, блок за блоком, без остановок: шесть-семь блоков. Поднявшись, выкапывает все три блока угля. На месте не прыгает. Первый уголь выбит секунд через десять от начала сцены, все три секунд через двенадцать. Потом спускается и подходит к тебе. Столбик остаётся стоять.", с -> ПроверкаКирки.уРудыТут(с, НАД_СТЕНОЙ_УГОЛЬ.get(0), НАД_СТЕНОЙ_ТЫ, НАД_СТЕНОЙ_БОРЯ, б -> {
            ПроверкаКирки.надСтеной(с.мир);
            ПроверкаКирки.умеетЖелезной("золото", "красная", "алмаз", "изумруд");
            ПроверкаКирки.взяты("к4");
            ПроверкаКирки.мешок(б, 0, 10.0);
            б.bag().setStack(27, new ItemStack((ItemConvertible)Items.DIAMOND_PICKAXE));
        })), new Проверка.Пункт("Дождь: ты в пещере, крадёшься прочь", "Ты в пещере, Боря рядом, «Иди за мной» включена. Наверху идёт дождь. Постой 6 секунд. Потом зажми Shift и уйди от Бори крадучись на 15 блоков вглубь пещеры.", "Боря идёт за тобой и не отстаёт дальше 8 блоков. На месте ждать дождь не остаётся.", с -> ПроверкаШахта.встать(с, НАД_СТЕНОЙ_ТЫ, 60.0f).заТобой().потом(б -> {
            ПроверкаШахта.боря(б, НАД_СТЕНОЙ_БОРЯ, с.ты.getYaw());
            б.flip("ходить за мной", true);
            б.шахта().позвал((BoryaEntity)б);
            ПроверкаКирки.надСтенойБезУгля(с.мир);
            MineProgress.сброс();
            ПроверкаКирки.мешок(б, 0, 10.0);
            ПроверкаКирки.дождь(с);
        })), new Проверка.Пункт("Дождь: Боря спрятался в пещере, ты идёшь вглубь", "Идёт дождь, «Иди за мной» включена. Ты у входа в пещеру снаружи, под дождём, Боря рядом. Постой 10 секунд: Боря уйдёт прятаться в пещеру. Потом зайди в пещеру мимо него и иди вглубь не спеша, блоков на 15.", "Пока ты стоишь под дождём, Боря ждёт в пещере у входа. Ты ушёл вглубь: он идёт за тобой и не отстаёт дальше 8 блоков. У входа ждать дождь не остаётся.", с -> ПроверкаШахта.встать(с, ПроверкаШахта.ВХОД, 90.0f).заТобой().потом(б -> {
            int x = ПроверкаШахта.ВХОД.getX() + 2;
            int z = ПроверкаШахта.ВХОД.getZ();
            ПроверкаШахта.боря(б, new BlockPos(x, ПроверкаКирки.земля(с.мир, x, z), z), 90.0f);
            б.flip("ходить за мной", true);
            б.шахта().позвал((BoryaEntity)б);
            MineProgress.сброс();
            ПроверкаКирки.мешок(б, 0, 10.0);
            ПроверкаКирки.дождь(с);
        })), new Проверка.Пункт("Дождь: ты уходишь от укрытия крадучись", "Идёт дождь, «Иди за мной» включена. Ты и Боря в поле у одинокого дерева, дом далеко. Постой 10 секунд: Боря уйдёт под дерево. Потом повернись к дереву спиной, зажми Shift и уйди крадучись на 30 блоков прямо.", "Пока ты ближе 24 блоков к Боре, он стоит под листвой. Ты отошёл дальше 24 блоков: он выходит под дождь и идёт к тебе.", с -> {
            int x = ДОЖДЬ_ДЕРЕВО.getX();
            int z = ДОЖДЬ_ДЕРЕВО.getZ() + 6;
            с.домик(ПроверкаДомИд.ДОМИК).дерево(ДОЖДЬ_ДЕРЕВО);
            с.наМесте(new BlockPos(x, ПроверкаКирки.земля(с.мир, x, z), z), 180.0f).заТобой().потом(б -> {
                б.requestTeleport((double)x - 2.5, ПроверкаКирки.земля(с.мир, x - 3, z), (double)z + 0.5);
                MineProgress.сброс();
                ПроверкаКирки.мешок(б, 0, 10.0);
            }).через(1, б -> ПроверкаКирки.дождь(с));
        }), new Проверка.Пункт("Дождь: ты под деревом, Боря приходит под листву", "Идёт дождь, «Иди за мной» включена. Ты стоишь под одиноким деревом у ствола, Боря в 5 блоках от тебя под дождём. Стой.", "Секунд через 6–10 Боря уходит под листву рядом с тобой и стоит там. Под дождём в двух шагах от тебя не мокнет.", с -> {
            int x = ДОЖДЬ_ДЕРЕВО.getX() + 1;
            int z = ДОЖДЬ_ДЕРЕВО.getZ();
            с.домик(ПроверкаДомИд.ДОМИК).дерево(ДОЖДЬ_ДЕРЕВО);
            с.наМесте(new BlockPos(x, ПроверкаКирки.земля(с.мир, x, z), z), -90.0f).заТобой().потом(б -> {
                б.requestTeleport((double)x + 5.5, ПроверкаКирки.земля(с.мир, x + 5, z), (double)z + 0.5);
                MineProgress.сброс();
                ПроверкаКирки.мешок(б, 0, 10.0);
            }).через(1, б -> ПроверкаКирки.дождь(с));
        }), new Проверка.Пункт("Стрела: ты далеко, Боря окапывается", "Поле. Боря в 26 блоках перед тобой, у него земля. За ним скелет с луком, целится в него. Боря побежит к тебе, и на бегу в него попадёт стрела. Стой и смотри.", "После стрелы Боря дальше к тебе не бежит. Он окапывается там, где его ранило: ставит вокруг себя блоки земли и сидит внутри.", с -> с.поле(4650, -3082, 26).через(1, б -> {
            MineProgress.сброс();
            ПроверкаКирки.безБоя();
            ПроверкаКирки.мешок(б, 0, 10.0);
            ПроверкаКирки.безКоробок(с.мир);
            ПроверкаКирки.подСтрелы(б);
        }).когда(б -> Foe.бежитКТебе(б) && (double)б.distanceTo((Entity)с.ты) < 21.0 && (double)б.distanceTo((Entity)с.ты) > 12.0, ПроверкаКирки::стрела)), new Проверка.Пункт("Бег: ты убегаешь, Боря держится позади", "Ровное поле, «Иди за мной» включена, Боря у тебя за спиной. Беги прямо вперёд с прыжками и не оглядывайся, секунд 20, до воды. Потом оглянись.", "Боря позади тебя, не дальше 30 блоков. Как он переносится, ты не видишь. Раньше за 20 секунд он отставал почти на 60 блоков.", с -> {
            int x = 4712;
            int z = -3169;
            с.мир.getChunk(x >> 4, z >> 4);
            ПроверкаКирки.безСледовНаПолосе(с.мир);
            с.домик(ПроверкаДомИд.ДОМИК);
            с.наМесте(new BlockPos(x, ПроверкаКирки.земля(с.мир, x, z), z), -90.0f).заТобой().потом(б -> {
                б.requestTeleport((double)x - 2.5, ПроверкаКирки.земля(с.мир, x - 3, z), (double)z + 0.5);
                MineProgress.сброс();
                ПроверкаКирки.мешок(б, 0, 10.0);
            });
        }), new Проверка.Пункт("Бег без кнопки: Боря держится позади", "Ровное поле, «Иди за мной» выключена, Боря у тебя за спиной и живёт сам. Беги прямо вперёд с прыжками и не оглядывайся, секунд 20, до воды. Потом оглянись.", "Боря позади тебя, не дальше 30 блоков. Как он переносится, ты не видишь. Раньше он отставал на 60 блоков.", с -> {
            int x = 4712;
            int z = -3169;
            с.мир.getChunk(x >> 4, z >> 4);
            ПроверкаКирки.безСледовНаПолосе(с.мир);
            с.наМесте(new BlockPos(x, ПроверкаКирки.земля(с.мир, x, z), z), -90.0f).потом(б -> {
                б.requestTeleport((double)x - 2.5, ПроверкаКирки.земля(с.мир, x - 3, z), (double)z + 0.5);
                б.flip("ходить за мной", false);
                MineProgress.сброс();
                ПроверкаКирки.мешок(б, 0, 10.0);
            });
        }), new Проверка.Пункт("Долгий бег: две минуты бега вместе", "Ровное поле, «Иди за мной» включена, Боря у тебя за спиной, счёт с нуля. Бегай по полю туда и обратно 2,5 минуты.", "Около 2-й минуты бега Боря один раз спрашивает, куда вы так долго бежите. В этот миг он не дальше 10 блоков от тебя.", с -> ПроверкаКирки.долгийБег(с, 0, 3.0, 0, 0, false, false)), new Проверка.Пункт("Долгий бег: спросит через 20 секунд бега", "Ровное поле, «Иди за мной» включена, Боря у тебя за спиной. Вы уже набежали 1 минуту 50 секунд. Беги прямо вперёд, на восток, и не оглядывайся, секунд 25.", "Секунд через 20 Боря спрашивает, куда вы так долго бежите. Голос слышно близко, сзади. Оглянись: он не дальше 10 блоков от тебя.", с -> ПроверкаКирки.долгийБег(с, 0, 3.0, 110, 0, false, false)), new Проверка.Пункт("Долгий бег: бег на месте не в счёт", "Ровное поле, «Иди за мной» включена. Вы уже набежали 1 минуту 50 секунд. Побегай кругами рядом, шагов на 6 от места, секунд 30. Потом беги прямо на восток секунд 25.", "Пока бегаешь кругами, Боря молчит. Побежал прямо: секунд через 15 спрашивает, куда вы так долго бежите.", с -> ПроверкаКирки.долгийБег(с, 0, 3.0, 110, 0, false, false)), new Проверка.Пункт("Долгий бег: шагом не в счёт", "Ровное поле, «Иди за мной» включена. Вы уже набежали 1 минуту 55 секунд. Иди прямо на восток шагом, без бега, секунд 20. Потом побеги дальше.", "Пока идёшь шагом, Боря молчит. Побежал: секунд через 5–10 спрашивает, куда вы так долго бежите.", с -> ПроверкаКирки.долгийБег(с, 0, 3.0, 115, 0, false, false)), new Проверка.Пункт("Долгий бег: Боря отстал на 15 блоков", "Ровное поле, «Иди за мной» включена, Боря в 15 блоках позади. Вы уже набежали 1 минуту 58 секунд. Беги прямо на восток и не оглядывайся, секунд 20.", "Секунд через 12 Боря спрашивает, куда вы бежите, и голос слышно близко: перед фразой он незаметно перенёсся ближе 10 блоков. Оглянись: он рядом.", с -> ПроверкаКирки.долгийБег(с, 16, 15.0, 118, 0, false, false)), new Проверка.Пункт("Долгий бег: снова через 3 минуты", "Ровное поле, «Иди за мной» включена. Боря уже спрашивал, и после этого вы набежали 2 минуты 45 секунд. Беги прямо на восток секунд 30.", "Боря спрашивает не сразу, а секунд через 25: второй раз он ждёт 3 минуты бега, а не 2.", с -> ПроверкаКирки.долгийБег(с, 0, 3.0, 165, 0, true, false)), new Проверка.Пункт("Долгий бег: 3 минуты не бежали, счёт с нуля", "Ровное поле, «Иди за мной» включена. Вы набежали 1 минуту 50 секунд, но уже 2 минуты 50 секунд не бежите. Постой на месте секунд 15. Потом беги прямо на восток секунд 25.", "Боря не спрашивает: пока ты стоял, набралось 3 минуты без бега, и счёт начался заново.", с -> ПроверкаКирки.долгийБег(с, 0, 3.0, 110, 170, false, false)), new Проверка.Пункт("Долгий бег: у дома счёт с нуля", "Ровное поле, рядом ваш с Борей домик. «Иди за мной» включена, вы уже набежали 1 минуту 50 секунд. Постой тут секунды 3, потом беги прямо на восток секунд 25.", "Боря не спрашивает: у дома счёт начался заново.", с -> ПроверкаКирки.долгийБег(с, 0, 3.0, 110, 0, false, true)), new Проверка.Пункт("Долгий бег: ты лёг, счёт с нуля", "Вечер, ровное поле, рядом кровать. «Иди за мной» включена, вы уже набежали 1 минуту 50 секунд. Ляг в кровать и проспи ночь. Утром встань и беги прямо на восток секунд 25.", "Боря не спрашивает: ты поспал, и счёт начался заново.", с -> {
            ПроверкаКирки.долгийБег(с, 0, 3.0, 110, 0, false, false);
            с.мир.getServer().getOverworld().setTimeOfDay(108600L);
            BoryaProgress.часыСдвинули(с.мир.getServer().getOverworld());
            ПроверкаКирки.бегКровать(с.мир);
        }), new Проверка.Пункт("Пересыл: «Отдай мне руду», ты у свода", "Ты наверху у свода, в кармане над пещерой, Боря внизу. У него пять угля, что он добыл сам. Открой колесо (R) и нажми «Отдай мне руду». Стой наверху.", "Боря ставит под сводом столбик, блок за блоком, без остановок, поднимается к тебе и отдаёт уголь секунд за десять.", с -> ПроверкаКирки.уСвода(с, false, б -> {
            б.bag().setStack(0, new ItemStack((ItemConvertible)Items.COAL, 5));
            б.кирка().добыл(Items.COAL, 5);
        })), new Проверка.Пункт("Блоки: ступенька, 40 земли", "Утро, равнина, «Иди за мной» включена. Ты наверху уступа в 2 блока, Боря внизу, у него 40 земли. Стой на месте.", "Боря ставит ступеньку, поднимается к тебе и стоит рядом. Землю не копает: блоков у него хватает.", с -> ПроверкаКирки.ступенька(с, 40)), new Проверка.Пункт("Блоки: ступенька, 10 земли", "То же, но у Бори 10 земли.", "Боря ставит ступеньку, поднимается к тебе и копает землю рядом с тобой: блоков у него мало.", с -> ПроверкаКирки.ступенька(с, 10)), new Проверка.Пункт("Просьба в шахту: подходит и просит", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Боря в 6 блоках перед тобой, без дела, «Иди за мной» выключена. Стой и смотри.", "Боря подходит к тебе на 4 блока и просится в шахту. Над предметами «нажми R», в колесе «Пошли» и «Нет».", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> {})), new Проверка.Пункт("Просьба в шахту: «Пошли»", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Боря в 6 блоках перед тобой. Когда он попросится, открой колесо (R) и нажми «Пошли».", "Боря радуется вслух. «Иди за мной» включилась: он идёт за тобой.", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> {})), new Проверка.Пункт("Просьба в шахту: «Нет»", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Боря в 6 блоках перед тобой. Когда он попросится, открой колесо (R) и нажми «Нет». Потом постой 20 секунд.", "Боря грустит вслух. «Пошли» и «Нет» из колеса пропали. Больше он сегодня не подходит и не просится.", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> {})), new Проверка.Пункт("Просьба в шахту: ты молчишь", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Боря в 6 блоках перед тобой. Когда он попросится, не отвечай и стой рядом 20 секунд.", "Пока ждёт, стоит и смотрит на тебя. Через 20 секунд говорит грустную фразу, как на «Нет», и «Пошли» и «Нет» из колеса пропадают.", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> {})), new Проверка.Пункт("Просьба в шахту: ты ушёл", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Боря в 6 блоках перед тобой. Когда он попросится, не отвечай и уйди от него на 25 блоков.", "Пока ждёт, стоит на месте. Ты ушёл дальше 24 блоков: «Пошли» и «Нет» из колеса пропали, Боря молчит.", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> {})), new Проверка.Пункт("Просьба в шахту: с кнопкой тоже", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. «Иди за мной» включена, Боря стоит рядом с тобой. Стой и смотри.", "Через пару секунд Боря просится в шахту, как и без кнопки: над предметами «нажми R», в колесе «Пошли» и «Нет».", с -> ПроверкаКирки.проситсяДнём(с, 3, б -> {}).заТобой()), new Проверка.Пункт("Просьба в шахту: в дождь не просится", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Идёт дождь. Боря в 6 блоках перед тобой. Стой 15 секунд.", "Боря в шахту не просится: над предметами нет «нажми R».", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> ПроверкаКирки.дождь(с))), new Проверка.Пункт("Просьба в шахту: голодный не просится", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Боря голоден. Он в 6 блоках перед тобой. Стой 15 секунд.", "Боря в шахту не просится: над предметами нет «нажми R» про шахту, в колесе нет «Пошли».", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> {
            б.addCommandTag("голод_без_жребия");
            ПроверкаГолод.сытость(б, 4.0);
        })), new Проверка.Пункт("Просьба в шахту: уставший не просится", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Боря устал: сил 2 из 10. Он в 6 блоках перед тобой. Стой 15 секунд.", "Боря в шахту не просится: в колесе нет «Пошли».", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> б.meters().set("энергия", 2.0))), new Проверка.Пункт("Просьба в шахту: вчера ходили, не просится", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Вчера вы вместе были в шахте. Боря в 6 блоках перед тобой. Стой 15 секунд.", "Боря в шахту не просится: над предметами нет «нажми R».", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> б.шахта().сам().вчераВШахте((BoryaEntity)б))), new Проверка.Пункт("Просьба в шахту: жребий не выпал", "День, ровное поле, вы наверху. У Бори навык «Шахта», сам ходить в шахту он ещё не умеет. Сегодня жребий не выпал (шанс 1 из 2). Боря в 6 блоках перед тобой. Стой 15 секунд.", "Боря в шахту не просится: над предметами нет «нажми R».", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> б.шахта().сам().жребий((BoryaEntity)б, false))), new Проверка.Пункт("Просьба в шахту: без навыка не просится", "День, ровное поле, вы наверху. Навыка «Шахта» у Бори нет. Он в 6 блоках перед тобой. Стой 15 секунд.", "Боря в шахту не просится: над предметами нет «нажми R».", с -> ПроверкаКирки.проситсяДнём(с, 6, б -> ПроверкаКирки.шахтаУБори(false))), new Проверка.Пункт("Ночная просьба: зовёт драться", "Вечер, домик, две кровати: твоя слева, Борина справа. У Бори открыт навык боя, железным мечом он ещё не умеет. Через 7 секунд стемнеет. Стой и смотри 20 секунд.", "Стемнело: Боря подходит и зовёт тренироваться драться. Над предметами нет «нажми R», ответа он не ждёт. К кровати сам не идёт, стоит рядом.", с -> ПроверкаКирки.проситсяНочью(с, б -> {}, "м1")), new Проверка.Пункт("Ночная просьба: ты вышел, Боря рядом", "Вечер, домик, две кровати: твоя слева, Борина справа. У Бори открыт навык боя, железным мечом он ещё не умеет. Через 7 секунд стемнеет. Когда Боря позовёт драться, выйди из домика и отойди шагом на 20 блоков. «Иди за мной» не нажимай.", "Боря выходит за тобой сам, без кнопки, и держится не дальше 10 блоков. Спать не уходит.", с -> ПроверкаКирки.проситсяНочью(с, б -> {}, "м1")), new Проверка.Пункт("Ночная просьба: ты лёг, Боря у кровати", "Вечер, домик, две кровати: твоя слева, Борина справа. У Бори открыт навык боя, железным мечом он ещё не умеет. Через 7 секунд стемнеет. Когда Боря позовёт драться, ляг в свою кровать (левая).", "Боря подходит к своей кровати и говорит, что очень хотел научиться драться. Потом ложится.", с -> ПроверкаКирки.проситсяНочью(с, б -> {}, "м1")), new Проверка.Пункт("Ночная просьба: подрались, спокойной ночи", "Вечер, вы у двери домика снаружи, внутри две кровати: твоя слева. У Бори навык боя и деревянный меч. Через 7 секунд стемнеет, и Боря позовёт драться. Ещё через 3 секунды в 6 блоках перед тобой появится слабый зомби. Дай Боре побить его. Потом зайди в домик и ляг в свою кровать.", "Боря бьёт зомби. Ты лёг: у своей кровати он желает спокойной ночи, а про драку не вздыхает.", с -> ПроверкаКирки.проситсяНочью(с, б -> {
            б.bag().setStack(0, new ItemStack((ItemConvertible)Items.WOODEN_SWORD));
            int x = ПроверкаДомИд.ДОМИК.getX();
            int z = ПроверкаДомИд.ДОМИК.getZ();
            double y = с.ты.getY();
            с.ты.teleport(с.мир, (double)x + 0.5, y, (double)z + 4.5, 0.0f, 0.0f);
            б.requestTeleport((double)x + 1.5, y, (double)z + 3.5);
        }, "м1").когда(б -> б.шахта().сам().тренировочнаяНочь((BoryaEntity)б), б -> Проверка.через(60, б2 -> ПроверкаКирки.зомбиУДвери(с)))), new Проверка.Пункт("Ночная просьба: сильно устал, ложится сам", "Вечер, домик, две кровати: твоя слева, Борина справа. У Бори открыт навык боя, железным мечом он ещё не умеет. Через 7 секунд стемнеет. Через 10 секунд после просьбы у Бори кончатся силы: останется 2 из 10. Стой и смотри, сам не ложись.", "Боря зовёт драться и стоит рядом. Силы упали: сам идёт к своей кровати и ложится.", с -> ПроверкаКирки.проситсяНочью(с, б -> {}, "м1").когда(б -> б.шахта().сам().тренировочнаяНочь((BoryaEntity)б), б -> Проверка.через(200, б2 -> б2.meters().set("энергия", 2.0)))), new Проверка.Пункт("Ночная просьба: жребий не выпал", "Вечер, домик, две кровати: твоя слева, Борина справа. У Бори открыт навык боя, железным мечом он ещё не умеет. Через 7 секунд стемнеет. Этой ночью жребий не выпал (шанс 1 из 2). Стой и смотри 20 секунд.", "Стемнело: Боря драться не зовёт. Идёт к своей кровати и ложится, как обычно.", с -> ПроверкаКирки.проситсяНочью(с, б -> б.шахта().сам().жребийНочи((BoryaEntity)б, false), "м1")), new Проверка.Пункт("Ночная просьба: железный меч умеет, не просится", "Вечер, домик, две кровати. У Бори открыт навык боя, железным мечом он уже умеет. Через 7 секунд стемнеет. Стой и смотри 20 секунд.", "Стемнело: Боря драться не зовёт. Идёт к своей кровати и ложится, как обычно.", с -> ПроверкаКирки.проситсяНочью(с, б -> {}, "м1", "м2", "м3")), new Проверка.Пункт("Ночная просьба: без навыка боя не просится", "Вечер, домик, две кровати. Навыка боя у Бори нет. Через 7 секунд стемнеет. Стой и смотри 20 секунд.", "Стемнело: Боря драться не зовёт. Идёт к своей кровати и ложится, как обычно.", с -> ПроверкаКирки.проситсяНочью(с, б -> ПроверкаКирки.безБоя(), new String[0])), new Проверка.Пункт("Ночная просьба: прошлой ночью дрались, не просится", "Вечер, домик, две кровати: твоя слева, Борина справа. У Бори открыт навык боя, железным мечом он ещё не умеет. Через 7 секунд стемнеет. Прошлой ночью вы дрались вместе. Стой и смотри 20 секунд.", "Стемнело: Боря драться не зовёт. Идёт к своей кровати и ложится, как обычно.", с -> ПроверкаКирки.проситсяНочью(с, б -> б.шахта().сам().прошлойНочьюДрались((BoryaEntity)б), "м1")), new Проверка.Пункт("Ночная просьба: голодный не просится", "Вечер, домик, две кровати: твоя слева, Борина справа. У Бори открыт навык боя, железным мечом он ещё не умеет. Через 7 секунд стемнеет. Боря голоден. Стой и смотри 20 секунд.", "Стемнело: Боря драться не зовёт.", с -> ПроверкаКирки.проситсяНочью(с, б -> {
            б.addCommandTag("голод_без_жребия");
            ПроверкаГолод.сытость(б, 4.0);
        }, "м1")), new Проверка.Пункт("Ночная просьба: сильно устал, не просится", "Вечер, домик, две кровати: твоя слева, Борина справа. У Бори открыт навык боя, железным мечом он ещё не умеет. Через 7 секунд стемнеет. Боря сильно устал: сил 2 из 10. Стой и смотри 20 секунд.", "Боря драться не зовёт. Идёт к своей кровати и ложится.", с -> ПроверкаКирки.проситсяНочью(с, б -> б.meters().set("энергия", 2.0), "м1")), new Проверка.Пункт("Крыша: голодный в домике", "Утро, домик из досок с крышей, ты у двери внутри, Боря посередине. Боря голоден, еды у него нет. Стой и смотри 20 секунд.", "Боря выходит в дверь и идёт искать еду по земле. На крышу не лезет, столбик у двери не ставит.", с -> ПроверкаКирки.подКрышей(с, false, ПроверкаКирки::голоден)), new Проверка.Пункт("Крыша: Добудь дерева в домике", "Утро, домик из досок с крышей, ты у двери внутри, Боря посередине. У Бори топор. За дверью, в 12 блоках на холме, дуб. Нажми R, «Попросить…», «Добудь дерева».", "Боря выходит в дверь и идёт к дубу. На крышу не лезет, столбик у двери не ставит.", с -> ПроверкаКирки.подКрышей(с, false, ПроверкаКирки::сТопором)), new Проверка.Пункт("Крыша: голодный в землянке", "Утро, землянка: домик со стенами и крышей из земли, ты у двери внутри, Боря посередине. Боря голоден, еды у него нет. Стой и смотри 20 секунд.", "Боря выходит в дверь и идёт искать еду по земле. На крышу не лезет, стены и крышу не копает.", с -> ПроверкаКирки.подКрышей(с, true, ПроверкаКирки::голоден)), new Проверка.Пункт("Крыша: Добудь дерева в землянке", "Утро, землянка: домик со стенами и крышей из земли, ты у двери внутри, Боря посередине. У Бори топор. За дверью, в 12 блоках на холме, дуб. Нажми R, «Попросить…», «Добудь дерева».", "Боря выходит в дверь и идёт к дубу. На крышу не лезет, стены и крышу не копает.", с -> ПроверкаКирки.подКрышей(с, true, ПроверкаКирки::сТопором)), new Проверка.Пункт("Крыша: дыра в крыше над головой", "Утро, домик из досок с крышей, ты у двери внутри, Боря посередине. Над Борей в крыше дыра в один блок. Боря голоден, еды у него нет. Стой и смотри 20 секунд.", "Боря выходит в дверь и идёт искать еду по земле. На крышу не лезет.", с -> ПроверкаКирки.подКрышей(с, false, ПроверкаКирки::голоден).через(1, б -> {
            BlockPos над = б.getBlockPos().up(4);
            с.мир.setBlockState(над, Blocks.AIR.getDefaultState(), 3);
            McFriend.LOGGER.info("ПРОВЕРКА | крыша: дыра над головой в {}", над.toShortString());
        })), new Проверка.Пункт("Колодец: голодный на дне", "Утро, поле. Боря в 6 блоках перед тобой на дне своего колодца в 4 блока глубиной, над ним небо. Он голоден, еды нет, в мешке земля. Стой и смотри.", "Боря сперва вылезает из колодца: ставит под себя блоки. Потом идёт искать еду.", с -> ПроверкаКирки.вКолодце(с, ПроверкаКирки::голоден)), new Проверка.Пункт("Колодец: Добудь дерева на дне", "Утро, поле. Боря в 6 блоках перед тобой на дне своего колодца в 4 блока глубиной, над ним небо. У него топор и земля. Рядом дуб. Нажми R, «Попросить…», «Добудь дерева».", "Боря сперва вылезает из колодца: ставит под себя блоки. Потом идёт к дубу.", с -> ПроверкаКирки.вКолодце(с, ПроверкаКирки::сТопором).деревоНаЗемле(4634, -3076)), new Проверка.Пункт("Пещера: дыра в небо над головой", "Ты и Боря в настоящей пещере в 12 блоках под землёй. Над головой Бори дыра в один блок до самого неба. Боря голоден, еды нет. Стой и смотри.", "Боря сперва выбирается наверх. В глубь пещеры за едой не уходит.", с -> {
            ПроверкаПостройки.пещера(с, ПроверкаПостройки.ПОД_ПОЛЕМ, false, false);
            с.через(1, б -> {
                б.flip("ходить за мной", false);
                BlockPos ноги = б.getBlockPos();
                int верх = ПроверкаКирки.земля(с.мир, ноги.getX(), ноги.getZ());
                for (int y = ноги.getY() + 2; y < верх; ++y) {
                    с.мир.setBlockState(new BlockPos(ноги.getX(), y, ноги.getZ()), Blocks.AIR.getDefaultState(), 3);
                }
                McFriend.LOGGER.info("ПРОВЕРКА | пещера: дыра в небо над {} до {}", ноги.toShortString(), верх);
                ПроверкаКирки.голоден(б);
            });
        }), new Проверка.Пункт("Взгляд: чего смотришь, когда идёт за тобой", "Ты и Боря в каменной комнате, «Иди за мной» включена. Боря подойдёт и встанет блоках в шести. Стой на месте и смотри ему в лицо, не отводя взгляд, секунд 10.", "Боря смотрит в ответ, а секунд через 6 говорит «Че?», «чего смотришь?» или похожее. Смотришь дальше: ближайшую минуту про взгляд молчит.", с -> ПроверкаКирки.вКомнате(с, Стенка.НЕТ, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: уголь недалеко от лавы", "Ты и Боря в пещере у лавового озерца. Уголь в двух блоках от лавы наискосок, лава его не касается. Боря умеет копать. Стой и смотри.", "Боря копает этот уголь и про лаву молчит: лава угля не касается.", с -> ПроверкаКирки.тут(с, ЛАВА_ТЫ, ЛАВА_УГОЛЬ, б -> {
            ПроверкаКирки.угольКак(с.мир, ЛАВА_ЖИЛА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: уголь, лава за камнем", "Ты и Боря в глубокой пещере, на стене уголь, а вплотную за ним в камне спрятана лава, тебе её не видно. Боря умеет копать. Стой и смотри.", "Уголь Боря не трогает. Говорит, что за камнем лава, он её чует. Хочешь убедиться: сломай издали уголь, на который он глядел, и отойди, лава прямо за ним и потечёт.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.лаваВплотную(с.мир, СТЕНА.get(4), с.ты.getBlockPos());
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: уголь у воды", "Ты и Боря в пещере, в полу уголь, прямо у него вода. Боря умеет копать. Стой и смотри полминуты.", "Этот уголь Боря не трогает и про него молчит.", с -> ПроверкаКирки.уРуды(с, ВОДА_УГОЛЬ, 3.0, 7.0, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: ты копаешь уголь", "Ты и Боря в глубокой пещере, на стене уголь. Боря умеет копать. У тебя каменная кирка: сразу подойди к углю и копай его.", "К этой жиле Боря не подходит и копать её не начинает, пока ты её копаешь.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
            с.ты.getInventory().insertStack(new ItemStack((ItemConvertible)Items.STONE_PICKAXE));
        })), new Проверка.Пункт("Кирки: кирка хозяйки трещит", "Ты и Боря в глубокой пещере, на стене уголь. Боря умеет копать, в кирке хозяйки осталось 6 блоков. Стой и смотри.", "Выкопал первый блок: в кирке осталось 5. Боря берёт кирку рукой перед собой, глядит на неё и говорит тебе, что кирка хозяйки вот-вот сломается. Кирка у него одна, в левой руке. Договорил: кирка снова в правой, копает дальше.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 6, 10.0);
        })), new Проверка.Пункт("Кирки: кирка хозяйки сломалась", "Ты и Боря в глубокой пещере, на стене уголь. Боря умеет копать, в кирке хозяйки остался 1 блок. Смотри, потом постой рядом ещё минуту.", "Выкопал блок: кирка ломается (звук). Боря грустит, что сломалась кирка хозяйки. Копать дальше нечем: идёт к тебе. Через минуту один раз просит новую («Подойдёт деревянная кирка...» или похоже).", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 1, 10.0);
        })), new Проверка.Пункт("Кирки: другая кирка сломалась", "Ты и Боря в глубокой пещере, на стене уголь. Боря умеет копать, но кирки хозяйки у него нет: обычная деревянная, в ней 1 блок. Смотри.", "Выкопал блок: кирка ломается. Боря с досадой говорит, что кирка сломалась (не про хозяйку).", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 0, 10.0);
            ItemStack кирка = new ItemStack((ItemConvertible)Items.WOODEN_PICKAXE);
            кирка.setDamage(кирка.getMaxDamage() - 1);
            б.bag().setStack(27, кирка);
        })), new Проверка.Пункт("Кирки: устал посреди жилы", "Ты и Боря в глубокой пещере, на стене большая жила угля. Боря умеет копать, но сил у него чуть больше 3. Смотри.", "Копает, силы падают ниже 3: Боря бросает жилу и говорит тебе, что устал. Новый уголь больше не берёт.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 3.04);
        })), new Проверка.Пункт("Кирки: отдай мне руду", "Ты и Боря в глубокой пещере. Боря умеет копать, у него 5 угля, который он добыл сам. Нажми R. Сразу за первой кнопкой будет «Отдай мне руду»: нажми её.", "Боря подходит и кидает тебе под ноги 5 угля, говорит одно слово («Держи!» или похоже).", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
            б.bag().setStack(0, new ItemStack((ItemConvertible)Items.COAL, 5));
            б.кирка().добыл(Items.COAL, 5);
        })), new Проверка.Пункт("Кирки: отдай мне руду, руды нет", "Ты и Боря в глубокой пещере. Боря умеет копать, своей руды у него нет. Нажми R.", "Сразу за первой кнопкой «Отдай мне руду», она серая, подпись «У Бори нет руды».", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })), new Проверка.Пункт("Кирки: руда дома в сундук", "Ты и Боря у домика. Боря умеет копать, у него 5 своего угля. В домике два сундука: у двери пустой, у дальней стены с углём. Стой и смотри.", "Боря идёт в домик и кладёт свой уголь в сундук у дальней стены, где уже лежит уголь, а не в пустой у двери.", с -> с.домик(ДОМИК).поле(ДОМИК.getX() + 1, ДОМИК.getZ() + 4, 2).через(1, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
            б.bag().setStack(0, new ItemStack((ItemConvertible)Items.COAL, 5));
            б.кирка().добыл(Items.COAL, 5);
            ПроверкаКирки.сундукиДома(б);
        })), new Проверка.Пункт("Кирки: без сил, кровать рядом", "Ты и Боря в глубокой пещере, день. Боря без сил (1). В нескольких блоках стоит свободная кровать. Стой рядом.", "Боря идёт к кровати и ложится сам, хоть и день. Через 20 секунд сцена добавит ему сил почти до 7: просыпается; ты рядом, поэтому кровать оставляет и говорит, что выспался.", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.день(с);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 1.0);
            BlockPos к = ПроверкаКирки.подКровать(с.мир, с.ты.getBlockPos(), Direction.NORTH);
            if (к != null) {
                ПроверкаКирки.кровать(с.мир, к, Direction.NORTH);
            }
            ПроверкаКирки.досилы(с, б, 6.95);
        })), new Проверка.Пункт("Кирки: устал, ты поставил кровать", "Ты и Боря в глубокой пещере, день. Боря устал (сил 2,5). У тебя кровать: поставь её рядом с Борей.", "Боря сразу идёт и ложится, хоть и день, говорит «спасибо» (например «Ой, кровать! Спасибо!»). Через 20 секунд сцена добавит сил: просыпается; ты рядом, поэтому кровать оставляет и говорит, что выспался.", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.день(с);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 2.5);
            с.ты.getInventory().insertStack(new ItemStack((ItemConvertible)Items.RED_BED));
            ПроверкаКирки.досилы(с, б, 6.95);
        })), new Проверка.Пункт("Кирки: проснулся, ты недалеко", "Ты и Боря в глубокой пещере, день. Боря устал. У тебя кровать: поставь её рядом с Борей. Когда он ляжет, отойди блоков на 10 по пещере и жди.", "Через 20 секунд после того, как он лёг, Боря просыпается: ломает кровать, идёт к тебе с ней, кидает её тебе под ноги и говорит, что выспался.", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.день(с);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 2.5);
            с.ты.getInventory().insertStack(new ItemStack((ItemConvertible)Items.RED_BED));
            ПроверкаКирки.досилы(с, б, 6.95);
        })), new Проверка.Пункт("Кирки: проснулся, ты далеко", "Ты и Боря в глубокой пещере, день. Боря устал. У тебя кровать: поставь её рядом с Борей. Когда он ляжет, через 10 секунд сцена перенесёт тебя на 80 блоков, наверх.", "Боря просыпается: кровать пропала. Он незаметно появляется рядом с тобой, говорит «выспался, но меня одного в пещере не бросай» (лицо сперва довольное, потом недовольное) и кидает тебе кровать.", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.день(с);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 2.5);
            с.ты.getInventory().insertStack(new ItemStack((ItemConvertible)Items.RED_BED));
            ПроверкаКирки.досилы(с, б, 6.95);
            ПроверкаКирки.унести(с, б);
        })), new Проверка.Пункт("Кирки: ты лёг, второй кровати нет", "Ты и Боря в глубокой пещере, ночь. У тебя одна кровать: поставь её и ляг.", "Боря говорит, что второй кровати нет, в чате предупреждение, что Боря не может найти кровать.", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.ночь(с);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 6.0);
            с.ты.getInventory().insertStack(new ItemStack((ItemConvertible)Items.RED_BED));
        })), new Проверка.Пункт("Кирки: без сил, кровати нет", "Ты и Боря в глубокой пещере, день. Боря без сил (1), кроватей рядом нет. Стой рядом.", "Боря идёт за тобой шагом и просит выйти наверх, домой спать («Пойдём наверх, а? Мне бы поспать...» или похоже).", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.день(с);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 1.0);
        })), new Проверка.Пункт("Кирки: подарок, «Шахта» закрыта", "Ты у домика, Боря рядом. Он ещё не учился копать, навыка «Шахта» у него нет. У тебя деревянная кирка: в первую минуту кинь её Боре (Q, глядя на него).", "Боря поднимает кирку, держит её рукой перед собой и говорит, что пока не умеет (например «Даже деревянной пока не умею, представляешь? Держи.»). На «Держи» кидает её тебе. В чате серым: «Боря пока не умеет копать киркой. Нужен навык «Шахта» в окне Бори (K).» Через минуту сцена вернёт Боре «Шахту».", с -> ПроверкаКирки.подарокКирки(с, Items.WOODEN_PICKAXE, б -> {
            ПроверкаКирки.неУмеет();
            ПроверкаКирки.шахтаУБори(false);
            Проверка.через(1200, б2 -> ПроверкаКирки.шахтаУБори(true));
        })), new Проверка.Пункт("Кирки: подарок, ещё не учился", "Ты у домика, Боря рядом. Навык «Шахта» у него есть, но копать он ещё не учился. У тебя деревянная кирка: кинь её Боре.", "Боря держит кирку рукой перед собой, говорит, что пока не умеет, и на «Держи» кидает её тебе. В чате серым: «Боря пока не умеет копать киркой. Возьми его с собой в шахту.»", с -> ПроверкаКирки.подарокКирки(с, Items.WOODEN_PICKAXE, б -> {
            ПроверкаКирки.неУмеет();
            ПроверкаКирки.шахтаУБори(true);
        })), new Проверка.Пункт("Кирки: подарок, каменная", "Ты у домика, Боря рядом. Он умеет копать только деревянной киркой. У тебя каменная кирка: кинь её Боре.", "Боря держит кирку рукой перед собой, говорит про каменную (например «Каменная? Я до неё ещё не дорос. Держи.») и на «Держи» кидает её тебе. В чате серым: «Боря пока не умеет этой киркой. Нужен навык в окне шахты (K).»", с -> ПроверкаКирки.подарокКирки(с, Items.STONE_PICKAXE, б -> {
            ПроверкаКирки.шахтаУБори(true);
            ПроверкаКирки.умеет(true);
        })), new Проверка.Пункт("Кирки: кирку хозяйки не отдаёт", "Ты у домика, Боря рядом, навык «Каменная и золотая кирка» взят. У Бори кирка хозяйки и запасная простая деревянная. У тебя каменная кирка: кинь её Боре. Потом открой его инвентарь (Shift и правая кнопка по Боре).", "Каменную Боря оставляет себе, а тебе кидает простую деревянную. Кирка хозяйки осталась у него, хотя она слабее всех.", с -> ПроверкаКирки.подарокКирки(с, Items.STONE_PICKAXE, б -> {
            ПроверкаКирки.шахтаУБори(true);
            ПроверкаКирки.умеетКаменной(true, true);
            б.bag().setStack(37, new ItemStack((ItemConvertible)Items.WOODEN_PICKAXE));
        })), new Проверка.Пункт("Кирки: копает киркой хозяйки", "Ты и Боря в глубокой пещере у стены с углём. Боря умеет копать, у него кирка хозяйки, а в руке простая деревянная. Подожди, пока он выкопает пару блоков угля, потом открой его инвентарь.", "Копает Боря киркой хозяйки: у неё полоска прочности стала короче, а у простой деревянной полная.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
            б.setStackInHand(Hand.MAIN_HAND, new ItemStack((ItemConvertible)Items.WOODEN_PICKAXE));
        })), new Проверка.Пункт("Кирки: кирка хозяйки сломалась, есть запасная", "Ты и Боря в глубокой пещере у стены с углём. Боря умеет копать, в кирке хозяйки остался 1 блок, есть запасная деревянная. Смотри, потом постой рядом ещё минуту.", "Выкопал блок: кирка хозяйки ломается. Боря останавливается, стоит не меньше 3 секунд, глядит на пустую руку и грустно говорит про кирку хозяйки. Потом копает дальше запасной деревянной. Новую кирку у тебя не просит.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 1, 10.0);
            б.bag().setStack(37, new ItemStack((ItemConvertible)Items.WOODEN_PICKAXE));
        })), new Проверка.Пункт("Кирки: капли лавы, лаву видно", "Ты и Боря в глубокой пещере. Рядом с потолка капает лава, а в полу ямка с лавой, её видно. В ямку не наступай. Стой минуту рядом с Борей.", "Про капли Боря молчит: «Видишь капли? Там лава.» не звучит.", с -> ПроверкаКирки.вГлубокой(с, б -> {
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
            с.мир.setBlockState(КАПЛИ_ЛАВА, Blocks.LAVA.getDefaultState(), 2);
            ПроверкаКирки.ямкаУГлубокой(с.мир);
        })), new Проверка.Пункт("Кирки: своя жила", "Ты и Боря в глубокой пещере у стены с углём. Боря умеет копать: он начнёт копать жилу и через полминуты бросит. Когда бросит, сломай камень вплотную к углю, который он не докопал.", "Про этот уголь Боря молчит: «Уголь!» не говорит, это его жила.", с -> ПроверкаКирки.уРуды(с, СТЕНА.get(0), 5.0, 8.0, б -> {
            ПроверкаКирки.уголь(с.мир, СТЕНА);
            ПроверкаКирки.умеет(true);
            ПроверкаКирки.мешок(б, 40, 10.0);
        })));
    }

    static enum Стенка {
        КАМЕНЬ,
        ПРОХОД,
        ТВОЯ,
        ЗЕМЛЯ,
        НЕТ;

    }
}

