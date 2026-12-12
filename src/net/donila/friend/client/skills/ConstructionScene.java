package net.donila.friend.client.skills;

import java.util.List;

/** Immutable miniature building plans, in window-local GUI units. Pure presentation. */
final class ConstructionScene {
    static final int TILE = 12;
    static final int COLUMNS = 5;
    static final int PLATFORM_Y = 208;

    enum Material {
        DIRT("block/dirt"), GRASS("block/grass_block_side"), STONE("block/cobblestone"),
        BRICK("block/bricks"), PLANK("block/oak_planks"), ROOF("block/spruce_planks"),
        LOG("block/oak_log"), LOG_TOP("block/oak_log_top"), SCAFFOLD("block/scaffolding_side"),
        DOOR("block/oak_door_bottom"), DOOR_TOP("block/oak_door_top"), GLASS("block/glass"),
        BARREL("block/barrel_side"), BARREL_TOP("block/barrel_top"),
        CRAFTING("block/crafting_table_front"), RED("block/red_wool"), WHITE("block/white_wool"),
        EMERALD("item/emerald");

        final String texture;
        Material(String texture) { this.texture = "textures/" + texture + ".png"; }
    }

    record Tile(int x, int y, Material material) {}
    private static Tile t(int x, int y, Material material) { return new Tile(x, y, material); }

    private static final List<List<Tile>> PLANS = List.of(
        // Repair the missing center of a grassy surface, from bottom to top.
        List.of(t(-18, 196, Material.DIRT), t(-6, 196, Material.DIRT), t(6, 196, Material.DIRT),
                t(-18, 184, Material.GRASS), t(-6, 184, Material.GRASS), t(6, 184, Material.GRASS)),
        // Faster placement: a small rising wall beside a scaffold.
        List.of(t(-24, 196, Material.BRICK), t(-12, 196, Material.BRICK), t(0, 196, Material.BRICK),
                t(12, 196, Material.SCAFFOLD), t(-24, 184, Material.BRICK), t(-12, 184, Material.BRICK),
                t(0, 184, Material.BRICK), t(12, 184, Material.SCAFFOLD),
                t(-24, 172, Material.BRICK), t(-12, 172, Material.BRICK),
                t(0, 172, Material.BRICK), t(12, 172, Material.SCAFFOLD)),
        // A little house: foundation, walls, door and roof.
        List.of(t(-18, 196, Material.STONE), t(-6, 196, Material.STONE), t(6, 196, Material.STONE),
                t(-18, 184, Material.PLANK), t(-6, 184, Material.DOOR), t(6, 184, Material.PLANK),
                t(-18, 172, Material.PLANK), t(-6, 172, Material.DOOR_TOP), t(6, 172, Material.GLASS),
                t(-24, 160, Material.ROOF), t(-12, 160, Material.ROOF), t(0, 160, Material.ROOF),
                t(12, 160, Material.ROOF), t(-6, 148, Material.ROOF)),
        // Independent supply: logs, bricks, a barrel and a crafting table.
        List.of(t(-24, 196, Material.LOG_TOP), t(-12, 196, Material.LOG_TOP),
                t(0, 196, Material.BARREL), t(12, 196, Material.CRAFTING),
                t(-24, 184, Material.LOG_TOP), t(-12, 184, Material.LOG_TOP),
                t(0, 184, Material.BARREL_TOP), t(-12, 172, Material.BRICK)),
        // Market: counter, timber supports, striped awning and an emerald.
        List.of(t(-18, 196, Material.PLANK), t(-6, 196, Material.PLANK), t(6, 196, Material.PLANK),
                t(-24, 196, Material.LOG), t(12, 196, Material.LOG),
                t(-24, 184, Material.LOG), t(12, 184, Material.LOG),
                t(-24, 172, Material.LOG), t(12, 172, Material.LOG),
                t(-24, 160, Material.RED), t(-12, 160, Material.WHITE),
                t(0, 160, Material.RED), t(12, 160, Material.WHITE),
                t(-6, 184, Material.EMERALD))
    );

    private ConstructionScene() {}

    static int center(int column) { return 45 + (column - 1) * 70; }

    static List<Tile> plan(int column) {
        return PLANS.get(column - 1);
    }

    static double placed(int column, double progress) {
        double bounded = Double.isFinite(progress) ? Math.max(0, Math.min(1, progress)) : 0;
        return plan(column).size() * bounded;
    }
}
