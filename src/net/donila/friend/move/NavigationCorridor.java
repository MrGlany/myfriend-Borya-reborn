package net.donila.friend.move;

import java.util.ArrayList;
import java.util.List;

/** A small moving look-ahead in chunk coordinates, never the entire route. */
public final class NavigationCorridor {
    private NavigationCorridor() {}
    public record Cell(int x, int z) {}

    public static List<Cell> plan(int x, int z, int targetX, int targetZ, int radius, int maxCenters) {
        long dx = (long)targetX - x, dz = (long)targetZ - z;
        long distance = Math.max(Math.abs(dx), Math.abs(dz));
        if (distance <= radius || maxCenters <= 0) return List.of();
        ArrayList<Cell> result = new ArrayList<>();
        int count = Math.min(3, maxCenters);
        for (long step = radius + 1L; step <= distance && result.size() < count; step++) {
            Cell cell = new Cell(x + (int)Math.round(dx * (double)step / distance),
                    z + (int)Math.round(dz * (double)step / distance));
            if (result.isEmpty() || !result.get(result.size() - 1).equals(cell)) result.add(cell);
        }
        return List.copyOf(result);
    }
}
