package net.donila.friend.client.skills;

import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ConstructionSceneTest {
    @Test void allFivePlansFitTheirOwnBayWithoutOverlappingNodesOrEachOther() {
        for (int col = 1; col <= ConstructionScene.COLUMNS; col++) {
            var tiles = ConstructionScene.plan(col);
            assertFalse(tiles.isEmpty());
            assertEquals(45 + (col - 1) * 70, ConstructionScene.center(col));
            var cells = new HashSet<String>();
            for (var tile : tiles) {
                assertTrue(tile.x() >= -30 && tile.x() + ConstructionScene.TILE <= 30);
                assertTrue(tile.y() >= 140 && tile.y() + ConstructionScene.TILE <= ConstructionScene.PLATFORM_Y);
                assertTrue(cells.add(tile.x() + ":" + tile.y()), "Duplicate block cell");
                assertTrue(tile.material().texture.endsWith(".png"));
            }
            assertEquals(0.0, ConstructionScene.placed(col, -1));
            assertEquals(0.0, ConstructionScene.placed(col, Double.NaN));
            assertEquals(tiles.size(), ConstructionScene.placed(col, 1.5));
            assertEquals(tiles.size() / 2.0, ConstructionScene.placed(col, 0.5));
        }
    }

    @Test void purchaseAnimationBuildsOnlyTheConfirmedScene() {
        var animation = new BranchAnimation();
        animation.start(1000);
        animation.purchased(3, 2000);
        int size = ConstructionScene.plan(3).size();
        assertEquals(0.0, ConstructionScene.placed(3, animation.reveal(3, true, 2000)));
        assertEquals(size / 2.0, ConstructionScene.placed(3, animation.reveal(3, true, 2350)), 0.001);
        assertEquals(0.0, ConstructionScene.placed(3, animation.reveal(3, false, 2350)));
        assertEquals(size, ConstructionScene.placed(3, animation.reveal(3, true, 2700)));
        assertEquals(ConstructionScene.plan(2).size(), ConstructionScene.placed(2, animation.reveal(2, true, 2350)));
    }

    @Test void plansRepresentDistinctStages() {
        assertTrue(ConstructionScene.plan(1).stream().anyMatch(t -> t.material() == ConstructionScene.Material.GRASS));
        assertTrue(ConstructionScene.plan(2).stream().anyMatch(t -> t.material() == ConstructionScene.Material.SCAFFOLD));
        assertTrue(ConstructionScene.plan(3).stream().anyMatch(t -> t.material() == ConstructionScene.Material.DOOR));
        assertTrue(ConstructionScene.plan(4).stream().anyMatch(t -> t.material() == ConstructionScene.Material.CRAFTING));
        assertTrue(ConstructionScene.plan(5).stream().anyMatch(t -> t.material() == ConstructionScene.Material.EMERALD));
    }
}
