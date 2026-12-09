/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.Random;
import net.donila.friend.debug.HomePlots;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class CavePlots {
    public static final int РЯД = 6;
    private static final int X0 = 4;
    private static final int X1 = 16;
    private static final int Z0 = 1;
    private static final int СКЛОН = 11;
    private static final int ВЫСОТА = 6;
    private static final int ВХОД = 10;
    private static final Вид[] ЯКОРЯ = new Вид[]{Вид.НОРА_ДВЕРЬ, Вид.НОРА_ПРОЁМ, Вид.ОТКРЫТАЯ, Вид.ШАХТА, Вид.ЗАМУРОВАНА, Вид.ПОЛУ_ВРЫТЫЙ};
    private static final Object[][] ОСТАЛЬНЫЕ = new Object[][]{{Вид.НОРА_ДВЕРЬ, 7}, {Вид.НОРА_ПРОЁМ, 5}, {Вид.НОРА_СТЕНА, 4}, {Вид.ПОЛУ_ВРЫТЫЙ, 3}, {Вид.ОТКРЫТАЯ, 3}, {Вид.ШАХТА, 2}, {Вид.КАРМАН, 3}, {Вид.ЗАМУРОВАНА, 1}, {Вид.ЛЮК, 2}};

    private CavePlots() {
    }

    public static Вид вид(long зерно, int номер) {
        if (номер <= ЯКОРЯ.length) {
            return ЯКОРЯ[номер - 1];
        }
        ArrayList<Вид> все = new ArrayList<Вид>();
        for (Object[] сколько : ОСТАЛЬНЫЕ) {
            for (int i = 0; i < (Integer)сколько[1]; ++i) {
                все.add((Вид)(сколько[0]));
            }
        }
        Collections.shuffle(все, new Random(зерно * 7919L + 17L));
        return (Вид)(все.get((номер - ЯКОРЯ.length - 1) % все.size()));
    }

    public static HomePlots.Участок построить(ServerWorld мир, BlockPos угол, int номер, long зерно) {
        Random r = new Random(зерно * 1000033L + (long)номер * 31L);
        Вид вид = CavePlots.вид(зерно, номер);
        HomePlots.Стройка с = new HomePlots.Стройка(мир, угол);
        HomePlots.Проект п = CavePlots.обстановка(r, номер);
        boolean земля = r.nextDouble() < 0.25;
        CavePlots.холм(мир, угол, земля ? Blocks.DIRT : Blocks.STONE);
        String порода = земля ? "в земле" : "в камне";
        String что = switch (вид.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0, 1, 2, 3, 4, 5 -> CavePlots.нора(мир, с, п, r, вид, порода);
            case 6 -> CavePlots.открытая(мир, с, п, порода);
            case 7 -> CavePlots.шахта(мир, с, п, порода);
            case 8 -> CavePlots.полуврытый(мир, с, п, r, порода);
        };
        HomePlots.сомкнуть(мир, с.свои);
        for (BlockPos p : с.свои) {
            if (!мир.getBlockState(p).isAir()) continue;
            ++с.неВстало;
        }
        String обстановка = String.join((CharSequence)", ", с.обстановка);
        return new HomePlots.Участок(номер, с.свои.size(), с.неВстало, что + (String)(обстановка.isEmpty() ? "" : "; " + обстановка));
    }

    private static HomePlots.Проект обстановка(Random r, int номер) {
        HomePlots.Проект п = new HomePlots.Проект();
        п.цвет = r.nextInt(6);
        п.фонарь = r.nextBoolean();
        switch (номер) {
            case 1: {
                п.кровать = true;
                п.сундук = 1;
                п.свет = true;
                break;
            }
            case 2: 
            case 5: {
                п.кровать = true;
                break;
            }
            case 3: {
                п.кровать = true;
                п.сундук = 1;
                break;
            }
            case 4: {
                п.сундук = 1;
                break;
            }
            case 6: {
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                break;
            }
            default: {
                п.кровать = r.nextDouble() < 0.6;
                double сн = r.nextDouble();
                п.сундук = сн < 0.35 ? -1 : (сн < 0.55 ? 0 : 1);
                п.верстак = r.nextDouble() < 0.35;
                п.печь = r.nextDouble() < 0.3;
                п.свет = r.nextDouble() < 0.65;
                п.ковры = r.nextDouble() < 0.25;
                п.горшки = r.nextDouble() < 0.15;
                п.полки = r.nextDouble() < 0.1;
                п.свечи = r.nextDouble() < 0.1;
                п.пол = r.nextDouble() < 0.2 ? Blocks.OAK_PLANKS : null;
            }
        }
        return п;
    }

    private static void холм(ServerWorld мир, BlockPos угол, Block порода) {
        for (int x = 4; x <= 16; ++x) {
            for (int z = 1; z <= 11; ++z) {
                for (int y = 0; y < 6; ++y) {
                    CavePlots.природа(мир, угол, x, y, z, y == 5 ? Blocks.GRASS_BLOCK : порода);
                }
            }
        }
    }

    private static String нора(ServerWorld мир, HomePlots.Стройка с, HomePlots.Проект п, Random r, Вид вид, String порода) {
        int ш = вид == Вид.КАРМАН ? 2 : (вид == Вид.НОРА_СТЕНА || r.nextBoolean() ? 5 : 3);
        int г = вид == Вид.КАРМАН ? 2 : (r.nextBoolean() ? 3 : 2);
        int в = вид == Вид.КАРМАН ? 2 : (r.nextBoolean() ? 3 : 2);
        int x0 = 10 - ш / 2;
        int x1 = x0 + ш - 1;
        int z1 = 10;
        int z0 = z1 - г + 1;
        CavePlots.вырыть(мир, с.угол, x0, x1, 0, в - 1, z0, z1);
        if (п.пол != null) {
            for (int x = x0; x <= x1; ++x) {
                for (int z = z0; z <= z1; ++z) {
                    с.блок(x, -1, z, п.пол.getDefaultState());
                }
            }
        }
        String вход = switch (вид.ordinal()) {
            case 0 -> {
                CavePlots.вырыть(мир, с.угол, 10, 10, 0, 1, 11, 11);
                HomePlots.дверь(с, 10, 11, Blocks.OAK_DOOR);
                yield "дверь";
            }
            case 2 -> {
                int y;
                CavePlots.вырыть(мир, с.угол, 9, 11, 0, 1, 11, 11);
                for (y = 0; y <= 1; ++y) {
                    с.блок(9, y, 11, Blocks.OAK_PLANKS.getDefaultState());
                    с.блок(11, y, 11, Blocks.OAK_PLANKS.getDefaultState());
                }
                HomePlots.дверь(с, 10, 11, Blocks.OAK_DOOR);
                yield "стена из досок с дверью";
            }
            case 3 -> {
                CavePlots.вырыть(мир, с.угол, 10, 10, 0, 1, 11, 11);
                с.блок(10, 0, 11, Blocks.COBBLESTONE.getDefaultState());
                с.блок(10, 1, 11, Blocks.COBBLESTONE.getDefaultState());
                yield "заложен булыжником";
            }
            case 4 -> {
                int y;
                CavePlots.вырыть(мир, с.угол, x0, x0, в, 4, z0, z0);
                for (y = 0; y <= 4; ++y) {
                    с.блок(x0, y, z0, (BlockState)Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.SOUTH));
                }
                с.блок(x0, 5, z0, Blocks.OAK_TRAPDOOR.getDefaultState());
                с.занять(x0, z0);
                yield "люк сверху";
            }
            default -> {
                CavePlots.вырыть(мир, с.угол, 10, 10, 0, 1, 11, 11);
                yield "проём";
            }
        };
        if (вид != Вид.ЗАМУРОВАНА && вид != Вид.ЛЮК) {
            с.проход(10, z1);
        }
        HomePlots.обставить(с, п, x0, z0, x1, z1);
        return String.format(Locale.ROOT, "%s %s %d×%d×%d; вход: %s%s", вид == Вид.КАРМАН ? "карман" : "нора", порода, ш, г, в, вход, п.пол == null ? "" : "; пол " + HomePlots.имя(п.пол));
    }

    private static String открытая(ServerWorld мир, HomePlots.Стройка с, HomePlots.Проект п, String порода) {
        CavePlots.вырыть(мир, с.угол, 5, 15, 0, 2, 4, 10);
        CavePlots.вырыть(мир, с.угол, 5, 15, 0, 2, 11, 11);
        HomePlots.обставить(с, п, 9, 6, 11, 8);
        return "большая пещера " + порода + " 11×7×3, открыта на юг во всю ширину";
    }

    private static String шахта(ServerWorld мир, HomePlots.Стройка с, HomePlots.Проект п, String порода) {
        CavePlots.вырыть(мир, с.угол, 10, 10, 0, 1, 2, 11);
        for (int z = 3; z <= 9; z += 3) {
            с.блок(10, 1, z, (BlockState)Blocks.WALL_TORCH.getDefaultState().with(WallTorchBlock.FACING, Direction.EAST));
        }
        if (п.сундук >= 0) {
            HomePlots.сундук(с, 10, 2, п.сундук > 0);
        }
        return "шахта " + порода + ": ход 1×2 длиной 10, факелы на стене";
    }

    private static String полуврытый(ServerWorld мир, HomePlots.Стройка с, HomePlots.Проект п, Random r, String порода) {
        int z;
        int x0 = 7;
        int x1 = 13;
        CavePlots.вырыть(мир, с.угол, x0, x1, 0, 2, 9, 11);
        for (int y = 0; y <= 2; ++y) {
            for (z = 11; z <= 14; ++z) {
                с.блок(x0 - 1, y, z, Blocks.OAK_PLANKS.getDefaultState());
                с.блок(x1 + 1, y, z, Blocks.OAK_PLANKS.getDefaultState());
            }
            for (int x = x0; x <= x1; ++x) {
                if (x == 10 && y <= 1) continue;
                с.блок(x, y, 14, Blocks.OAK_PLANKS.getDefaultState());
            }
        }
        HomePlots.дверь(с, 10, 14, Blocks.OAK_DOOR);
        for (int x = x0 - 1; x <= x1 + 1; ++x) {
            for (z = 11; z <= 14; ++z) {
                с.блок(x, 3, z, Blocks.OAK_PLANKS.getDefaultState());
            }
        }
        с.проход(10, 13);
        HomePlots.обставить(с, п, x0, 9, x1, 13);
        return "дом наполовину " + порода + ": сзади вырыто, спереди доски, дверь";
    }

    private static void природа(ServerWorld мир, BlockPos угол, int x, int y, int z, Block б) {
        BlockState state = б.getDefaultState();
        мир.setBlockState(угол.add(x, y, z), state, 18);
    }

    private static void вырыть(ServerWorld мир, BlockPos угол, int x0, int x1, int y0, int y1, int z0, int z1) {
        for (int x = x0; x <= x1; ++x) {
            for (int y = y0; y <= y1; ++y) {
                for (int z = z0; z <= z1; ++z) {
                    мир.setBlockState(угол.add(x, y, z), Blocks.AIR.getDefaultState(), 18);
                }
            }
        }
    }

    public static enum Вид {
        НОРА_ДВЕРЬ,
        НОРА_ПРОЁМ,
        НОРА_СТЕНА,
        ЗАМУРОВАНА,
        ЛЮК,
        КАРМАН,
        ОТКРЫТАЯ,
        ШАХТА,
        ПОЛУ_ВРЫТЫЙ;

    }
}

