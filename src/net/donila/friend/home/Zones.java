/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class Zones {
    public static final double ПОЛЕ = 1.0;
    private static final double ЩЕЛЬ = 1.0E-9;

    private Zones() {
    }

    public static List<Зона> зоны(LongOpenHashSet cells) {
        Scan scan = new Scan(cells);
        while (!scan.advance()) { /* explicit synchronous API */ }
        return scan.result();
    }

    static final class Scan {
        private final LongOpenHashSet remaining;
        private final List<Зона> zones = new ArrayList<>();
        private final List<Bounds> bounds = new ArrayList<>();
        private LongArrayList group;
        private ColumnExtents extents;
        private int groupCursor, first, second = 1;
        private boolean done;

        Scan(LongOpenHashSet cells) { remaining = new LongOpenHashSet(cells); }

        boolean advance() {
            if (done) return true;
            if (group != null || !remaining.isEmpty()) {
                for (int budget = 0; budget < 512; budget++) {
                    if (group == null) {
                        if (remaining.isEmpty()) break;
                        long start = remaining.iterator().nextLong();
                        remaining.remove(start);
                        group = new LongArrayList();
                        extents = new ColumnExtents();
                        group.add(start);
                        groupCursor = 0;
                    }
                    long cell = group.getLong(groupCursor++);
                    int x = BlockPos.unpackLongX(cell), y = BlockPos.unpackLongY(cell), z = BlockPos.unpackLongZ(cell);
                    extents.add(x,y,z);
                    for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                        long neighbor = BlockPos.asLong(x + dx, y + dy, z + dz);
                        if (remaining.remove(neighbor)) group.add(neighbor);
                    }
                    if (groupCursor == group.size()) {
                        Зона next = extents.zone(group.size());
                        zones.add(next);
                        bounds.add(Bounds.of(next));
                        group = null;
                        extents = null;
                    }
                }
                return false;
            }
            for (int budget = 0; budget < 512; budget++) {
                if (first >= zones.size() - 1) { done = true; return true; }
                if (second >= zones.size()) { second = ++first + 1; continue; }
                Зона a = zones.get(first), b = zones.get(second);
                if (bounds.get(first).overlaps(bounds.get(second)) && пересекаются(a, b)) {
                    Зона merged = слить(a,b);
                    zones.set(first, merged);
                    bounds.set(first, Bounds.of(merged));
                    zones.remove(second);
                    bounds.remove(second);
                    first = 0; second = 1;
                } else second++;
            }
            return false;
        }

        List<Зона> result() {
            if (!done) throw new IllegalStateException("Zone scan incomplete");
            return List.copyOf(zones);
        }
    }

    private record Bounds(double minX, double maxX, double minZ, double maxZ, int bottom, int top) {
        static Bounds of(Зона z) { return new Bounds(HomeGuess.мин(z.x()), HomeGuess.макс(z.x()),
                HomeGuess.мин(z.z()), HomeGuess.макс(z.z()), z.низ(), z.верх()); }
        boolean overlaps(Bounds b) {
            return bottom <= b.top && b.bottom <= top && maxX >= b.minX - ЩЕЛЬ && b.maxX >= minX - ЩЕЛЬ
                    && maxZ >= b.minZ - ЩЕЛЬ && b.maxZ >= minZ - ЩЕЛЬ;
        }
    }

    /** Interior columns on a common X cannot be convex hull vertices. Accumulate extremes during BFS. */
    private static final class ColumnExtents {
        private final java.util.TreeMap<Integer, int[]> columns = new java.util.TreeMap<>();
        private int bottom = Integer.MAX_VALUE, top = Integer.MIN_VALUE;
        void add(int x,int y,int z) {
            bottom = Math.min(bottom,y);
            top = Math.max(top,y+1);
            int[] range = columns.computeIfAbsent(x, ignored -> new int[]{z,z});
            range[0] = Math.min(range[0],z);
            range[1] = Math.max(range[1],z);
        }
        Зона zone(int count) {
            double[][] points = new double[columns.size()*4][];
            int i=0;
            for (var entry : columns.entrySet()) {
                double x = entry.getKey();
                int[] range = entry.getValue();
                points[i++] = new double[]{x-ПОЛЕ, range[0]-ПОЛЕ};
                points[i++] = new double[]{x+1+ПОЛЕ, range[0]-ПОЛЕ};
                points[i++] = new double[]{x+1+ПОЛЕ, range[1]+1+ПОЛЕ};
                points[i++] = new double[]{x-ПОЛЕ, range[1]+1+ПОЛЕ};
            }
            return изТочек(оболочка(points), bottom, top, count);
        }
    }

    private static Зона слить(Зона а, Зона б) {
        int i;
        double[][] точки = new double[а.x().length + б.x().length][];
        int n = 0;
        for (i = 0; i < а.x().length; ++i) {
            точки[n++] = new double[]{а.x()[i], а.z()[i]};
        }
        for (i = 0; i < б.x().length; ++i) {
            точки[n++] = new double[]{б.x()[i], б.z()[i]};
        }
        return Zones.изТочек(Zones.оболочка(точки), Math.min(а.низ(), б.низ()), Math.max(а.верх(), б.верх()), а.клеток() + б.клеток());
    }

    private static Зона изТочек(double[][] оболочка, int низ, int верх, int клеток) {
        double[] xs = new double[оболочка.length];
        double[] zs = new double[оболочка.length];
        for (int i = 0; i < оболочка.length; ++i) {
            xs[i] = оболочка[i][0];
            zs[i] = оболочка[i][1];
        }
        return new Зона(xs, zs, низ, верх, клеток);
    }

    static boolean пересекаются(Зона а, Зона б) {
        if (а.низ() > б.верх() || б.низ() > а.верх()) {
            return false;
        }
        if (HomeGuess.макс(а.x()) < HomeGuess.мин(б.x()) - ЩЕЛЬ
                || HomeGuess.макс(б.x()) < HomeGuess.мин(а.x()) - ЩЕЛЬ
                || HomeGuess.макс(а.z()) < HomeGuess.мин(б.z()) - ЩЕЛЬ
                || HomeGuess.макс(б.z()) < HomeGuess.мин(а.z()) - ЩЕЛЬ) return false;
        return !Zones.разделены(а, б) && !Zones.разделены(б, а);
    }

    private static boolean разделены(Зона а, Зона б) {
        int n = а.x().length;
        for (int i = 0; i < n; ++i) {
            double p;
            int k;
            int j = (i + 1) % n;
            double nx = а.z()[j] - а.z()[i];
            double nz = а.x()[i] - а.x()[j];
            double аМин = Double.MAX_VALUE;
            double аМакс = -Double.MAX_VALUE;
            double бМин = Double.MAX_VALUE;
            double бМакс = -Double.MAX_VALUE;
            for (k = 0; k < n; ++k) {
                p = а.x()[k] * nx + а.z()[k] * nz;
                аМин = Math.min(аМин, p);
                аМакс = Math.max(аМакс, p);
            }
            for (k = 0; k < б.x().length; ++k) {
                p = б.x()[k] * nx + б.z()[k] * nz;
                бМин = Math.min(бМин, p);
                бМакс = Math.max(бМакс, p);
            }
            if (!(аМакс < бМин - 1.0E-9) && !(бМакс < аМин - 1.0E-9)) continue;
            return true;
        }
        return false;
    }

    static double[][] оболочка(double[][] точки) {
        double[][] p = точки.clone();
        Arrays.sort(p, (a, b) -> a[0] != b[0] ? Double.compare(a[0], b[0]) : Double.compare(a[1], b[1]));
        double[][] out = new double[p.length * 2][];
        int k = 0;
        for (double[] q : p) {
            while (k >= 2 && Zones.поворот(out[k - 2], out[k - 1], q) <= 0.0) {
                --k;
            }
            out[k++] = q;
        }
        int низ = k + 1;
        for (int i = p.length - 2; i >= 0; --i) {
            double[] q = p[i];
            while (k >= низ && Zones.поворот(out[k - 2], out[k - 1], q) <= 0.0) {
                --k;
            }
            out[k++] = q;
        }
        return Arrays.copyOf(out, Math.max(0, k - 1));
    }

    private static double поворот(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }

    public record Зона(double[] x, double[] z, int низ, int верх, int клеток) {
        /** Hull coordinates are deterministically ordered by оболочка; cell count is not geometry. */
        public boolean sameGeometry(Зона other) {
            return other != null && низ == other.низ && верх == other.верх
                    && Arrays.equals(x, other.x) && Arrays.equals(z, other.z);
        }
    }
}

