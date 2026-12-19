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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditHomeLocale")
    public void preparedHomeRemarkUsesCurrentOwnerLanguage(TestContext context) {
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(0, 1, 0));
        var owner = net.donila.friend.test.ConnectedTestPlayer.create(context);
        var stranger = net.donila.friend.test.ConnectedTestPlayer.create(context);
        var who = net.donila.friend.entity.ModEntities.BORYA.create(world);
        try {
            who.хозяин(owner.getUuid());
            who.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
            owner.refreshPositionAndAngles(pos.getX()+2.5,pos.getY(),pos.getZ()+0.5,0,0);
            stranger.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
            locale(owner, "ru_ru");
            locale(stranger, "en_us");
            context.assertTrue(HomeMemory.recipient(who,64)==owner, "nearer stranger stole the home recipient");
            context.assertTrue(HomeMemory.recipient(who,1)==null, "stranger replaced out-of-range owner");
            var point = new net.minecraft.nbt.NbtCompound();
            point.putDouble("x",pos.getX()+1); point.putDouble("z",pos.getZ()+1);
            var tags = new net.minecraft.nbt.NbtList();
            tags.add(net.minecraft.nbt.NbtString.of("строит сам"));
            point.put("метки",tags);
            point.putByteArray("положен",new byte[]{1,0,0});
            point.putLongArray("сказан",new long[]{-1,-1,-1});
            var points = new net.minecraft.nbt.NbtList(); points.add(point);
            var saved = new net.minecraft.nbt.NbtCompound(); saved.put("места",points);
            var root = new net.minecraft.nbt.NbtCompound(); root.put("СобытияДома",saved);
            var events = who.событияДома();
            events.load(root, world.getTime());
            double x=pos.getX(),z=pos.getZ();
            var zone = new Zones.Зона(new double[]{x,x+4,x+4,x},new double[]{z,z,z+4,z+4},pos.getY(),pos.getY()+3,16);
            var assessment = new HomeGuess.Оценка(zone,new HomeGuess.Признаки(0,new float[0],16,0,0,0),0.4);
            var nearby = java.util.List.of(assessment);
            events.проверить(who,stranger,nearby);
            context.assertFalse(events.ждёт(),"foreign assessment created pending speech");
            events.проверить(who,owner,nearby);
            String outer = net.donila.friend.talk.Язык.код();
            var russian = events.приготовить(who);
            context.assertTrue(russian!=null && russian.фраза().текст().matches("(?s).*\\p{IsCyrillic}.*"),"Russian home remark missing");
            context.assertTrue(events.приготовить(who).фраза()==russian.фраза(),"same locale rerolled prepared speech");
            locale(owner,"en_us");
            var english = events.сказатьТебе(who,events);
            context.assertTrue(english!=null && !english.фраза().пусто() && !english.фраза().текст().matches("(?s).*\\p{IsCyrillic}.*"),"prepared Russian phrase spoken after locale changed");
            english.несказано(world.getTime());
            who.bubble().замолчать();
            events.проверить(who,owner,nearby);
            context.assertTrue(events.приготовить(who).фраза()==english.фраза(),"unchanged-language retry lost original phrase");
            locale(owner,"ru_ru");
            var retry = events.приготовить(who);
            context.assertTrue(retry.фраза().текст().matches("(?s).*\\p{IsCyrillic}.*"),"interrupted English phrase leaked into Russian retry");
            context.assertTrue(net.donila.friend.talk.Язык.код().equals(outer),"home dialogue leaked thread locale");
            events.проверить(who,owner,java.util.List.of());
            context.assertFalse(events.ждёт(),"missing house assessment retained stale visit");
            events.проверить(who,owner,nearby);
            context.assertTrue(events.ждёт(),"lost persistent milestone after stale visit cleared");
            who.хозяин(stranger.getUuid());
            context.assertFalse(events.ждёт(),"new owner inherited pending home visit");
            context.assertTrue(HomeMemory.recipient(who,64)==stranger,"recipient not updated for new owner");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(stranger);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    private static void locale(net.minecraft.server.network.ServerPlayerEntity player,String language) {
        var old=player.getClientOptions();
        player.setClientOptions(new net.minecraft.network.packet.c2s.common.SyncedClientOptions(
                language,old.viewDistance(),old.chatVisibility(),old.chatColorsEnabled(),
                old.playerModelParts(),old.mainArm(),old.filtersText(),old.allowsServerListing()));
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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditHomeMove")
    public void newRespawnBedWinsAfterTwoAssessments(TestContext context){
        var world=context.getWorld();
        var at=context.getAbsolutePos(new BlockPos(2,1,2));
        var owner=net.donila.friend.test.ConnectedTestPlayer.create(context);
        var who=net.donila.friend.entity.ModEntities.BORYA.create(world);
        try{
            who.хозяин(owner.getUuid());
            owner.refreshPositionAndAngles(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
            world.setBlockState(at,Blocks.RED_BED.getDefaultState(),net.minecraft.block.Block.FORCE_STATE);
            owner.setSpawnPoint(world.getRegistryKey(),at,0,false,false);
            var memory=who.дом();
            double x=at.getX(),z=at.getZ();
            var old=new HomeMemory.Дом(x-80,z,at.getY(),at.getY()+3,new float[0],new float[0],
                    HomeGuess.Ступень.ПОЧТИ_ДОМ,.98,true,0,owner.getUuid());
            memory.поставить(old);
            var zone=new Zones.Зона(new double[]{x-2,x+2,x+2,x-2},new double[]{z-2,z-2,z+2,z+2},at.getY(),at.getY()+3,16);
            var assessment=new HomeGuess.Оценка(zone,new HomeGuess.Признаки(HomeGuess.Улика.НОЧУЕТ.бит(),new float[0],16,0,0,0),.7);
            memory.applyAssessment(who,owner,java.util.List.of(assessment));
            context.assertTrue(memory.дом()==old,"single scan moved home");
            memory.applyAssessment(who,owner,java.util.List.of(assessment));
            context.assertTrue(Math.abs(memory.дом().x()-x)<3,"new bed did not win");
            context.complete();
        }finally{
            who.discard();
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditStockNbt")
    public void stockPermissionNbtListsAreBounded(TestContext context) {
        int limit = 16384;
        java.util.UUID owner = java.util.UUID.randomUUID();
        var root = new net.minecraft.nbt.NbtCompound();
        var stock = new net.minecraft.nbt.NbtList();
        for (int i = 0; i < limit + 8; i++) {
            var entry = new net.minecraft.nbt.NbtCompound();
            entry.putLong("pos", BlockPos.asLong(i, 64, 0));
            entry.putUuid("owner", owner);
            stock.add(entry);
        }
        long[] denied = new long[limit + 8];
        java.util.Arrays.fill(denied, BlockPos.asLong(0, 100, 100));
        denied[limit - 1] = BlockPos.asLong(limit - 1, 64, 0);
        denied[limit + 2] = BlockPos.asLong(0, 64, 0);
        root.put("stockOwnersV1", stock);
        root.put("stockDeniedV1", new net.minecraft.nbt.NbtLongArray(denied));
        Placed placed = Placed.load(root, null);
        context.assertTrue(owner.equals(placed.stockOwner(new BlockPos(0, 64, 0))), "valid stock owner lost");
        context.assertTrue(placed.stockPermitted(new BlockPos(0, 64, 0), owner),
                "denial beyond stored list limit was applied");
        context.assertTrue(owner.equals(placed.stockOwner(new BlockPos(limit - 1, 64, 0)))
                && !placed.stockPermitted(new BlockPos(limit - 1, 64, 0), owner),
                "last bounded stock entry lost");
        context.assertTrue(placed.stockOwner(new BlockPos(limit, 64, 0)) == null,
                "oversized stock owner list was not bounded");
        context.complete();
    }
}
