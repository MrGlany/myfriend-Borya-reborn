package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class HomeScanGameTests implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "homeScan")
    public void manyDisconnectedZonesAreNotDiscarded(TestContext context) {
        LongOpenHashSet marks = new LongOpenHashSet();
        for (int i = 0; i < 160; i++) marks.add(BlockPos.asLong(i * 5, 64, 0));
        Zones.Scan scan = new Zones.Scan(marks);
        int slices = 0;
        while (!scan.advance() && ++slices < 1000) {}
        context.assertTrue(slices > 1 && slices < 1000 && scan.result().size() == 160, "disconnected zones lost or unbounded");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "homeScan")
    public void largeEvidenceScanCompletesWithoutVolumeArray(TestContext context) {
        BlockPos at = context.getAbsolutePos(new BlockPos(0, 1, 0));
        int x = at.getX(), y = at.getY(), z = at.getZ();
        // 130*130*4 exceeds the previous 65536 volume guard; no full-volume seed queue.
        Zones.Зона zone = new Zones.Зона(new double[]{x,x+130,x+130,x}, new double[]{z,z,z+130,z+130}, y,y+4,1);
        LongOpenHashSet marks = new LongOpenHashSet();
        marks.add(at.asLong());
        context.getWorld().setBlockState(at, Blocks.CRAFTING_TABLE.getDefaultState());
        HomeEvidenceScan scan = new HomeEvidenceScan(zone, marks);
        int slices = 0;
        while (!scan.advance(context.getWorld(), null) && ++slices < 20000) {}
        context.assertTrue(slices > 1 && slices < 20000, "large assessment did not finish");
        context.assertTrue(scan.result().есть(HomeGuess.Улика.ВЕРСТАК), "evidence lost");
        context.complete();
    }
}
