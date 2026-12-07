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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "homePrep")
    public void preparationAndHullPreserveConnectedBorder(TestContext context) {
        Placed marks = new Placed();
        BlockPos center = new BlockPos(-17,64,-17);
        for (int x=-3;x<=3;x++) for (int z=-3;z<=3;z++) marks.отметить(center.add(x,0,z));
        marks.отметить(center.add(4,0,0)); marks.отметить(center.add(5,0,0));
        marks.отметить(center.add(12,0,12));
        HomeCellScan scan = new HomeCellScan(center,3);
        int slices=0;
        while(!scan.advance(marks) && ++slices<100) {}
        context.assertTrue(slices>1 && slices<100 && scan.result().size()==51,"border connection lost or unrelated marks included");
        var zones=Zones.зоны(scan.result());
        context.assertTrue(zones.size()==1 && zones.get(0).клеток()==51,"group count changed");
        var zone=zones.get(0);
        context.assertTrue(HomeGuess.мин(zone.x())==center.getX()-4 && HomeGuess.макс(zone.x())==center.getX()+7
                && HomeGuess.мин(zone.z())==center.getZ()-4 && HomeGuess.макс(zone.z())==center.getZ()+5,"column hull changed");
        context.complete();
    }
}
