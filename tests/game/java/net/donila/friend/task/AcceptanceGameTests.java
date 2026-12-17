package net.donila.friend.task;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.meter.Meters;
import net.donila.friend.move.Router;
import net.donila.friend.move.CaveExitSearch;
import net.donila.friend.move.Thinker;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** Integration-level acceptance scenarios; mock server players are not network clients. */
public final class AcceptanceGameTests implements FabricGameTest {
    private static BoryaEntity companion(TestContext c, BlockPos pos) {
        BoryaEntity who = ModEntities.BORYA.create(c.getWorld());
        c.assertTrue(who != null, "companion creation");
        who.refreshPositionAndAngles(pos.getX()+0.5, pos.getY(), pos.getZ()+0.5, 0, 0);
        who.meters().set(Meters.ЭНЕРГИЯ, 10);
        who.meters().set(Meters.СЫТОСТЬ, 10);
        who.setOnGround(true);
        return who;
    }
    private static BlockPos base(TestContext c) { return c.getAbsolutePos(new BlockPos(2, 1, 2)); }
    private static void floor(TestContext c, BlockPos base, int xMin, int xMax, int zMin, int zMax) {
        for (int x=xMin;x<=xMax;x++) for (int z=zMin;z<=zMax;z++) {
            c.getWorld().setBlockState(base.add(x,-1,z), Blocks.STONE.getDefaultState(), 18);
            for (int y=0;y<3;y++) c.getWorld().setBlockState(base.add(x,y,z), Blocks.AIR.getDefaultState(), 18);
        }
    }
    @SuppressWarnings("removal")
    private static ServerPlayerEntity player(TestContext c, BlockPos pos) {
        var p = c.createMockCreativeServerPlayerInWorld();
        p.refreshPositionAndAngles(pos.getX()+0.5, pos.getY(), pos.getZ()+0.5, 0, 0);
        c.assertTrue(c.getWorld().getServer().getPlayerManager().getPlayer(p.getUuid()) == p, "mock player not registered");
        return p;
    }
    private static void removePlayer(TestContext c, ServerPlayerEntity p) {
        c.getWorld().getServer().getPlayerManager().remove(p);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shovelSlotProfile")
    public void shovelSlotDoesNotDependOnViewerSkillProfile(TestContext c) {
        var low=java.util.UUID.randomUUID();
        var high=java.util.UUID.randomUUID();
        var bag=new net.donila.friend.entity.МешокБори();
        var stone=new ItemStack(Items.STONE_SHOVEL);
        var iron=new ItemStack(Items.IRON_SHOVEL);
        int slot=net.donila.friend.entity.МешокБори.ЛОПАТА;
        net.donila.friend.skills.WorldSkills.под(low);
        try {
            c.assertFalse(net.donila.friend.entity.МешокБори.поСилам(iron),"untrained profile can use iron shovel");
            c.assertTrue(bag.isValid(slot,iron),"viewer profile blocks shovel slot");
            bag.setStack(slot,iron.copy());
            c.assertTrue(bag.getStack(slot).isOf(Items.IRON_SHOVEL),"synced shovel moved to storage");
            bag.setStack(0,stone.copy());
            net.donila.friend.skills.WorldSkills.под(high);
            try {
                net.donila.friend.skills.OpenSkills.открыть("borya","и2");
                c.assertTrue(net.donila.friend.entity.МешокБори.поСилам(stone),"trained owner cannot use stone shovel");
                bag.прибрать();
                c.assertTrue(bag.getStack(slot).isOf(Items.STONE_SHOVEL),"usable shovel not preferred");
                c.assertTrue(bag.getStack(net.donila.friend.entity.МешокБори.ЗАПАС_ЛОПАТА).isOf(Items.IRON_SHOVEL),"reserved shovel lost");
            } finally { net.donila.friend.skills.WorldSkills.назад(); }
            c.assertFalse(net.donila.friend.entity.МешокБори.поСилам(stone),"owner profile leaked");
            c.assertTrue(bag.isValid(slot,stone),"remote viewer cannot accept synchronized stone shovel");
            c.complete();
        } finally { net.donila.friend.skills.WorldSkills.назад(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenPreservesExpedition")
    public void requestedMineExpeditionDefersPendingGardenRepair(TestContext c) {
        var pos=base(c).up(8);var world=c.getWorld();
        floor(c,pos,-2,2,-2,2);
        var who=companion(c,pos);var owner=player(c,pos.north());
        float rain=world.getRainGradient(1);
        try {
            world.setRainGradient(0);
            who.хозяин(owner.getUuid());
            var bed=pos.east().down();
            var repair=who.tasks().find(GardenRepair.class);
            world.setBlockState(bed,Blocks.FARMLAND.getDefaultState(),18);
            repair.beforeLanding(world,bed,Blocks.CARROTS);
            world.setBlockState(bed,Blocks.DIRT.getDefaultState(),18);
            repair.afterLanding(world,bed);
            c.assertTrue(repair.claims(who),"repair fixture was not eligible");
            repair.begin(who);
            who.свояШахта().начать(owner.getUuid(),world.getTime(),24,false);
            c.assertTrue(repair.done(who),"ongoing repair did not release mine order");
            repair.end(who);
            for(int i=0;i<10;i++)c.assertFalse(repair.claims(who),"repair interrupted pending mine expedition");
            c.assertTrue(repair.pending(world,bed),"repair forgotten during expedition");
            who.свояШахта().кончить(false);
            c.assertTrue(repair.claims(who),"repair did not resume after expedition");
            c.complete();
        } finally { world.setRainGradient(rain);who.discard();removePlayer(c,owner); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "blueprintSoftPlant")
    public void blueprintCanPlaceThroughGrassButNotSolidBlocks(TestContext c) {
        var target=base(c).up(8);var world=c.getWorld();
        var who=companion(c,target.up(2));
        try {
            world.setBlockState(target.down(),Blocks.DIRT.getDefaultState(),18);
            world.setBlockState(target,Blocks.SHORT_GRASS.getDefaultState(),18);
            var element=new net.donila.friend.build.Чертёж.Элемент(0,1,0,Blocks.OAK_PLANKS.getDefaultState(),Items.OAK_PLANKS);
            var eye=net.minecraft.util.math.Vec3d.ofCenter(target.up(2));
            c.assertTrue(BlueprintWork.aim(who,world,eye,target,element)!=null," grass prevented blueprint aim");
            world.setBlockState(target.up(),Blocks.GLASS.getDefaultState(),18);
            c.assertTrue(BlueprintWork.aim(who,world,eye,target,element)==null,"solid glass was ignored");
            world.setBlockState(target.up(),Blocks.AIR.getDefaultState(),18);
            who.bag().setStack(0,new ItemStack(Items.OAK_PLANKS));
            c.assertTrue(Строит.placeElement(world,target,element,who.bag()),"plant replacement failed");
            c.assertTrue(world.getBlockState(target).isOf(Blocks.OAK_PLANKS)&&who.bag().getStack(0).isEmpty(),"placement not paid");
            c.complete();
        } finally { who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "dungeonExactLoot")
    public void dungeonTransfersActualStacksOnlyToRequester(TestContext c) {
        var source=new net.minecraft.inventory.SimpleInventory(3);
        source.setStack(0,new ItemStack(Items.DIAMOND,32));
        source.setStack(1,new ItemStack(Items.BREAD,21));
        var queue=new PendingReturns();
        var entries=new java.util.ArrayList<PendingReturns.Entry>();
        var owner=UUID.randomUUID();
        c.assertTrue(ЛутаетДанж.take(source,queue,owner,100,entries)==53,"dungeon truncated loot");
        c.assertTrue(source.isEmpty() && entries.size()==2 && entries.stream().allMatch(e->owner.equals(e.recipient())),
                "wrong recipient or duplicate source loot");
        c.assertTrue(ЛутаетДанж.take(source,queue,owner,100,entries)==0 && entries.size()==2,"second visit duplicated loot");
        for(int i=0;i<126;i++) queue.acceptOrderLoot(new ItemStack(Items.COBBLESTONE),owner,100);
        source.setStack(2,new ItemStack(Items.GOLD_INGOT,18));
        c.assertTrue(ЛутаетДанж.take(source,queue,owner,100,entries)==0 && source.getStack(2).getCount()==18,
                "full queue consumed source");
        c.assertTrue(ЛутаетДанж.within(base(c),base(c).east(24))
                && !ЛутаетДанж.within(base(c),base(c).east(25))
                && !ЛутаетДанж.within(base(c),base(c).up(13)),"dungeon search escaped bounds");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "inventoryCapacityWarning")
    public void inventoryWarningRequiresActuallyFullGeneralBag(TestContext c) {
        var pos=base(c).up(6);
        floor(c,pos,-2,2,-2,2);
        var owner=player(c,pos.north());
        var who=companion(c,pos);
        try {
            who.хозяин(owner.getUuid());
            who.flip("ходить за мной",true);
            var bag=who.bag();
            bag.setStack(0,new ItemStack(Items.WHEAT,3));
            bag.setStack(1,new ItemStack(Items.CARROT,7));
            bag.setStack(2,new ItemStack(Items.COBBLESTONE));
            bag.setStack(35,new ItemStack(Items.COBBLESTONE,64));
            bag.setStack(36,new ItemStack(Items.COBBLESTONE,64));
            var inv=who.инвентарь();
            var box=new net.minecraft.util.math.Box(pos).expand(1);
            inv.подбор(who,box,e->false);
            c.assertFalse(inv.save().getBoolean("Предупредил"),"partially empty bag warned about capacity");
            c.assertFalse(who.bubble().прозвучали().stream().anyMatch(line->"inv_follow_full".equals(line.место())),
                    "false full-bag dialogue");
            for(int i=0;i<27;i++) bag.setStack(i,new ItemStack(Items.COBBLESTONE,64));
            c.assertTrue(Лишнее.забит(who),"fixture not full");
            inv.подбор(who,box,e->false);
            c.assertTrue(inv.save().getBoolean("Предупредил"),"actual full bag did not warn");
            c.assertTrue(who.bubble().прозвучали().stream().anyMatch(line->"inv_follow_full".equals(line.место())),
                    "missing genuine full-bag dialogue");
            var item=new net.minecraft.entity.ItemEntity(c.getWorld(),who.getX(),who.getY(),who.getZ(),new ItemStack(Items.RAW_IRON));
            var request=new Инвентарь.Запрос(item,c.getWorld().getTime(),32,true);
            c.assertTrue(Инвентарь.актуален(who,request,c.getWorld().getTime()),"blocked item ignored");
            bag.setStack(26,ItemStack.EMPTY);
            c.assertFalse(Инвентарь.актуален(who,request,c.getWorld().getTime()),"stale request survived free slot");
            inv.подбор(who,box,e->false);
            c.assertFalse(inv.save().getBoolean("Предупредил"),"warning latch survived free slot");
            item.discard();
            c.complete();
        } finally { who.discard();removePlayer(c,owner); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "escortOreRecall")
    public void escortOreRecallAndArrivalFollowOwner(TestContext c) {
        var pos=base(c).up(6);
        var owner=player(c,pos.north(3));
        var who=companion(c,pos);
        try {
            who.хозяин(owner.getUuid());
            who.flip("ходить за мной",true);
            c.assertTrue(FollowMovement.mayStartOre(who),"nearby owner prevented mining");
            c.assertTrue(FollowMovement.oreTargetAllowed(who,pos),"nearby ore excluded");
            c.assertFalse(FollowMovement.oreTargetAllowed(who,pos.east(42)),"remote ore selected beyond 40-block escort radius");
            who.попроситьРуду();
            c.assertTrue(FollowMovement.oreTargetAllowed(who,pos.east(12)),"explicit ore target excluded");
            who.закончитьРуду();
            owner.refreshPositionAndAngles(pos.getX()+30.5,pos.getY(),pos.getZ()+0.5,0,0);
            c.assertTrue(FollowMovement.mayStartOre(who),"new ore stopped inside 40 blocks");
            c.assertFalse(FollowMovement.mayResumeOre(who,true),"distance-return loop inside outer radius");
            c.assertTrue(FollowMovement.mayResumeOre(who,false),"ordinary start blocked by return hysteresis");
            c.assertFalse(FollowMovement.mustLeaveOre(who,true),"safe current strike interrupted");
            c.assertFalse(FollowMovement.mustLeaveOre(who,false),"new strike blocked inside 40 blocks");
            who.попроситьРуду();
            c.assertTrue(FollowMovement.mayStartOre(who),"explicit nearby ore request ignored");
            c.assertTrue(FollowMovement.mayResumeOre(who,true),"explicit request did not override return hysteresis");
            owner.refreshPositionAndAngles(pos.getX()+41.5,pos.getY(),pos.getZ()+0.5,0,0);
            c.assertTrue(FollowMovement.mustLeaveOre(who,true),"explicit request exceeded escort leash");
            owner.refreshPositionAndAngles(pos.getX()+3.5,pos.getY(),pos.getZ()+0.5,0,0);
            who.попроситьИдти(pos);
            var walk=who.tasks().find(КБлоку.class);
            walk.begin(who);walk.tick(who);
            c.assertFalse(walk.done(who),"arrival ended immediately");
            c.assertTrue(walk.doing().contains("ждёт"),"arrival status missing");
            var menu=net.donila.friend.wheel.Wheel.ответы(owner,who,null,null);
            c.assertTrue(menu.stream().anyMatch(a->a.id().equals(net.donila.friend.wheel.Wheel.ИДИ)&&a.можно()),"recall absent during arrival");
            owner.refreshPositionAndAngles(pos.getX()+12.5,pos.getY(),pos.getZ()+0.5,0,0);
            c.assertTrue(walk.done(who),"arrival held after owner left");
            walk.end(who);
            c.assertTrue(who.идтиК()==null && who.отозванКСебе(),"arrival did not release for following");
            owner.refreshPositionAndAngles(pos.getX()+3.5,pos.getY(),pos.getZ()+0.5,0,0);
            c.assertFalse(FollowMovement.mayStartOre(who),"recall immediately restarted mining");
            who.попроситьРуду();
            c.assertTrue(FollowMovement.mayStartOre(who),"new explicit ore request did not override recall");
            who.отозватьКСебе();
            c.assertTrue(!who.рудуПросили() && FollowMovement.mustLeaveOre(who,true),"manual recall did not interrupt");
            c.complete();
        } finally { who.discard();removePlayer(c,owner); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "homeCancelsOldVein")
    public void homeCommandDiscardsOldVeinAndOreRequest(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(10);
        floor(c,pos,-3,8,-3,3);
        var owner=player(c,pos.north(2));
        var who=companion(c,pos);
        who.хозяин(owner.getUuid());
        net.donila.friend.skills.WorldSkills.под(owner.getUuid());
        try {
            net.donila.friend.skills.OpenSkills.открыть("borya","шахта");
            net.donila.friend.skills.OpenSkills.открыть("mine","к1");
            who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));
            var ore=pos.east(3);
            world.setBlockState(ore,Blocks.COAL_ORE.getDefaultState(),18);
            c.assertTrue(who.кирка().начать(world,who,ore),"old vein fixture");
            who.попроситьРуду();
            c.assertTrue(who.рудуПросили(),"ore request fixture");
            who.домой();
            c.assertTrue(who.кирка().жила==null && !who.рудуПросили(),"home command kept stale mining work");
            c.assertTrue(world.getBlockState(ore).isOf(Blocks.COAL_ORE),"home command mutated ore");
            c.assertTrue(who.кирка().начать(world,who,ore),"stale surface vein fixture");
            c.assertFalse(who.кирка().докопать(world,who),"surface companion resumed underground work");
            c.assertTrue(who.кирка().найти(world,who)==null,"surface scan reused old target");
            c.complete();
        } finally {
            net.donila.friend.skills.WorldSkills.назад();
            who.discard();removePlayer(c,owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "miningFindCustody")
    public void miningFindKeepsBookAndRetriesAfterBagFrees(TestContext c) {
        var pos=base(c).up(6);
        floor(c,pos,-2,2,-2,6);
        var who=companion(c,pos);
        var world=c.getWorld();
        var sweep=new MiningDropSweep();
        try {
            var book=MiningFinds.enchantedBook(world,who.getRandom());
            var target=pos.south(4);
            c.assertTrue(MiningFinds.collect(who,world,target,book),"find not spawned");
            c.assertTrue(who.howMany(Items.ENCHANTED_BOOK)==0,"find teleported into bag");
            var item=world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,new net.minecraft.util.math.Box(target).expand(1)).stream()
                    .filter(e->net.donila.friend.drop.Drops.ownMiningDrop(who,e)).findFirst().orElseThrow();
            item.setVelocity(0,0,0);item.setPickupDelay(0);
            for(int k=0;k<27;k++) who.bag().setStack(k,new ItemStack(Items.COBBLESTONE,64));
            who.refreshPositionAndAngles(target.getX()+0.5,target.getY(),target.getZ()+0.5,0,0);
            c.assertFalse(who.притянуть(item),"full bag consumed find");
            c.assertTrue(item.isAlive() && ItemStack.areItemsAndComponentsEqual(item.getStack(),book),"full bag lost enchantments");
            who.bag().setStack(26,ItemStack.EMPTY);
            who.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
            sweep.begin(who);who.age+=12;
            c.assertTrue(sweep.tick(who,world) && item.isAlive() && who.цельХода()!=null,"find not approached physically");
            who.refreshPositionAndAngles(item.getX(),target.getY(),item.getZ(),0,0);who.age++;
            for(int k=0;k<8 && item.isAlive();k++,who.age++) sweep.tick(who,world);
            c.assertFalse(item.isAlive(),"find not picked up at reachable position: reach="+Pickup.достаёт(who,item)+", visible="+Sights.видноТочку(who,who.getEyePos(),item.getBoundingBox().getCenter())+", slot="+who.bag().getStack(26));
            // The inventory is allowed to reorganize while routing; verify the entire
            // bag and exact stored components/count, rather than a particular slot.
            int exact=0, books=0;
            for(int k=0;k<who.bag().size();k++) {
                var stored=who.bag().getStack(k);
                if(stored.isOf(book.getItem())) books+=stored.getCount();
                if(ItemStack.areItemsAndComponentsEqual(stored,book)) exact+=stored.getCount();
            }
            c.assertTrue(exact==book.getCount() && books==book.getCount(),
                    "collected find changed or duplicated: expected="+book.encode(world.getRegistryManager())
                    +", matching="+exact+", same item="+books+", slot26="+who.bag().getStack(26));
            c.assertTrue(who.кирка().своя(who,Items.ENCHANTED_BOOK)==0,"book credited as ore");
            c.complete();
        } finally { sweep.clear(who);who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "loosePickup")
    public void loosePickupRoutesToVisibleUnownedItems(TestContext c) {
        var pos=base(c).up(6);
        floor(c,pos,-2,2,-2,6);
        var who=companion(c,pos);
        var target=pos.south(4);
        var world=c.getWorld();
        var drop=new net.minecraft.entity.ItemEntity(world,target.getX()+0.5,target.getY()+0.1,target.getZ()+0.5,new ItemStack(Items.APPLE,2));
        var reserved=new net.minecraft.entity.ItemEntity(world,target.getX()+0.5,target.getY()+0.1,target.getZ()+0.5,new ItemStack(Items.DIAMOND));
        try {
            drop.setVelocity(0,0,0);drop.setPickupDelay(0);
            reserved.setVelocity(0,0,0);reserved.setPickupDelay(0);reserved.setOwner(UUID.randomUUID());
            c.assertTrue(world.spawnEntity(drop)&&world.spawnEntity(reserved),"drop fixture");
            var task=who.tasks().find(Pickup.class);
            c.assertTrue(task.claims(who),"visible loose item not selected");
            task.begin(who);task.tick(who);
            c.assertTrue(who.цельХода()!=null && drop.isAlive(),"loose pickup did not route");
            who.refreshPositionAndAngles(target.getX()+0.5,target.getY(),target.getZ()+0.5,0,0);who.age++;
            task.tick(who);
            c.assertTrue(!drop.isAlive() && who.howMany(Items.APPLE)==2 && reserved.isAlive(),"loose pickup lost or stole stack");
            task.end(who);
            c.complete();
        } finally { if(drop.isAlive())drop.discard();if(reserved.isAlive())reserved.discard();who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "caveHomeGuide")
    public void caveHomeCommandReleasesFollowAndUsesRealExit(TestContext c) {
        var pos=base(c).up(6);
        floor(c,pos,-3,6,-3,3);
        var who=companion(c,pos);
        var owner=player(c,pos.west());
        var world=c.getWorld();
        try {
            who.хозяин(owner.getUuid());
            who.flip("ходить за мной",true);
            var exit=pos.east(4).up(5);
            var shaft=new net.minecraft.nbt.NbtCompound();
            shaft.putBoolean("ШахтаВместе",true);
            shaft.putLong("ШахтаВход",exit.asLong());
            who.шахта().load(shaft);
            var home=new net.donila.friend.home.HomeMemory.Дом(pos.getX()+0.5,pos.getZ()+0.5,pos.getY()+12,pos.getY()+15,
                    new float[0],new float[0],net.donila.friend.home.HomeGuess.Ступень.ДОМ,1.0,true,world.getTime(),owner.getUuid());
            who.дом().поставить(home);
            who.попроситьРуду();
            var menu=net.donila.friend.wheel.Wheel.ответы(owner,who,null,null);
            c.assertTrue(menu.stream().anyMatch(a->a.id().equals(net.donila.friend.wheel.Wheel.ДОМОЙ)&&a.можно()),"home command locked in cave");
            who.flip("ходить за мной",false);who.закончитьРуду();who.проводиДомойИзШахты();
            var task=who.tasks().find(HomeIdle.class);
            c.assertTrue(!who.шахта().заперта() && who.ведётДомойИзШахты() && task.claims(who) && task.rank(who)>11,"guide cannot override mining/follow");
            c.assertFalse(HomeIdle.reachedHome(who,home),"horizontal-only arrival below home");
            owner.refreshPositionAndAngles(pos.getX()-24.5,pos.getY(),pos.getZ()+0.5,0,0);
            task.begin(who); task.tick(who);
            c.assertFalse(task.doing().contains("ждёт"),"home order waited for a distant owner");
            task.end(who);
            c.assertFalse(Teleport.выбраться(who,home),"guide teleported away");
            who.flip("ходить за мной",true);
            c.assertFalse(who.ведётДомойИзШахты() || who.вПутиДомой(),"recall did not cancel guide");
            c.complete();
        } finally { who.discard();removePlayer(c,owner); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "caveGuideFood")
    public void caveGuideStopsForFoodAndResumes(TestContext c) {
        var pos=base(c).up(6);
        floor(c,pos,-3,6,-3,3);
        var who=companion(c,pos);
        var owner=player(c,pos.west());
        var world=c.getWorld();
        who.хозяин(owner.getUuid());
        var home=new net.donila.friend.home.HomeMemory.Дом(pos.getX()+4.5,pos.getZ()+0.5,pos.getY()+12,pos.getY()+15,
                new float[0],new float[0],net.donila.friend.home.HomeGuess.Ступень.ДОМ,1.0,true,world.getTime(),owner.getUuid());
        who.дом().поставить(home); who.проводиДомойИзШахты();
        var meal=who.tasks().find(Поесть.class);
        var guide=who.tasks().find(HomeIdle.class);
        who.meters().set(Meters.СЫТОСТЬ,1.0);
        who.bag().setStack(0,new ItemStack(Items.BREAD,3));
        c.assertTrue(meal.claims(who) && meal.rank(who)>guide.rank(who),"home guide blocked hunger");
        c.assertTrue(world.spawnEntity(who),"guide spawn failed");
        c.runAtTick(100,()->{
            try {
                c.assertTrue(who.meters().value(Meters.СЫТОСТЬ)>2.0,"guide did not eat carried bread");
                c.assertTrue(who.ведётДомойИзШахты(),"meal cancelled guide request");
                c.complete();
            } finally { who.discard();removePlayer(c,owner); }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "caveGuideConnectedExit")
    public void caveSearchFindsConnectedExitWithoutMining(TestContext c) {
        var pos=base(c).up(8);
        var world=c.getWorld();
        floor(c,pos,-2,7,-2,2);
        // Roof and walls of a small corridor. The only reachable open air
        // lies at the east end; sky over nearby solid walls is not an exit.
        for(int x=-2;x<=4;x++) for(int z=-2;z<=2;z++) {
            world.setBlockState(pos.add(x,2,z),Blocks.STONE.getDefaultState(),18);
            if(z!=0 || x==-2) for(int y=0;y<2;y++)
                world.setBlockState(pos.add(x,y,z),Blocks.STONE.getDefaultState(),18);
        }
        var scan=new net.donila.friend.move.CaveExitSearch(world,pos,WalkerEntity.defaultBody(),Set.of());
        for(int i=0;i<200 && !scan.finished();i++) scan.advance();
        c.assertTrue(scan.finished() && scan.exit()!=null && scan.exit().getX()>=pos.getX()+5,
                "connected cave exit not found");
        c.assertTrue(!scan.path().isEmpty() && scan.path().getLast().equals(scan.exit()),"connected route discarded");
        c.assertTrue(scan.route().reached() && scan.route().positions().getFirst().equals(pos),"actual moves not retained");
        c.assertTrue(scan.route().moves().stream().allMatch(m->m.breaks().isEmpty() && net.donila.friend.move.Moves.placed(m)==null),"natural exit contains destructive moves");
        var prev=pos;
        for(var step:scan.path()) {
            c.assertTrue(step.getSquaredDistance(prev)<=16,"disconnected cave route");
            prev=step;
        }
        c.assertTrue(world.getBlockState(pos.up(2)).isOf(Blocks.STONE),"search modified the roof");
        var moves=new java.util.ArrayList<net.donila.friend.move.Move>();
        net.donila.friend.move.Moves.from(world,pos,WalkerEntity.defaultBody().digging(net.donila.friend.move.Moves.Digging.NO).laying(net.donila.friend.move.Moves.Laying.NO).afraidOfWater(),moves);
        var bans=new java.util.HashSet<net.donila.friend.move.Router.Leap>();
        for (var move:moves) bans.add(new net.donila.friend.move.Router.Leap(pos,move.to()));
        var blocked=new net.donila.friend.move.CaveExitSearch(world,pos,WalkerEntity.defaultBody(),Set.of(),bans,Set.of());
        blocked.advance();
        c.assertTrue(blocked.finished() && blocked.exit()==null && blocked.expanded()==1,"connected search ignored walker edge bans");
        world.setBlockState(pos.east(4),Blocks.STONE.getDefaultState(),18);
        world.setBlockState(pos.east(4).up(),Blocks.STONE.getDefaultState(),18);
        var sealed=new net.donila.friend.move.CaveExitSearch(world,pos,WalkerEntity.defaultBody(),Set.of());
        for(int i=0;i<200 && !sealed.finished();i++) sealed.advance();
        c.assertTrue(sealed.finished() && sealed.exit()==null,"sealed cave reported a connected exit");
        c.assertTrue(sealed.expanded()>0 && sealed.slices()<=net.donila.friend.move.CaveExitSearch.MAX_SLICES,
                "cave scan exceeded active tick budget");
        c.assertTrue(!sealed.limited() && sealed.ascent()==null && sealed.ascentPath().isEmpty(),
                "exhausted sealed search reported partial ascent");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "surfaceHomeRoute")
    public void surfaceHomeRouteRejectsDeepTunnel(TestContext c) {
        var world=c.getWorld(); var pos=base(c).up(12);
        floor(c,pos,-2,10,-3,3);
        // Natural roof over a deep tunnel; the surface and a shallow shelter remain legal.
        var deep=pos.east(3).down(9); var shallow=pos.east(4).down(3);
        world.setBlockState(deep.up(8),Blocks.STONE.getDefaultState(),18);
        world.setBlockState(shallow.up(2),Blocks.STONE.getDefaultState(),18);
        c.assertFalse(net.donila.friend.move.Router.surfacePassage(world,deep),"deep tunnel accepted for surface return");
        c.assertFalse(net.donila.friend.move.Router.surfacePassage(world,shallow),"shallow natural tunnel accepted for surface return");
        world.setBlockState(shallow.up(2),Blocks.OAK_PLANKS.getDefaultState(),18);
        c.assertTrue(net.donila.friend.move.Router.surfacePassage(world,shallow),"constructed shelter rejected");
        c.assertTrue(net.donila.friend.move.Router.surfacePassage(world,pos),"open surface rejected");
        var who=companion(c,pos); who.caveSurfaceReached(true);
        var task=who.tasks().find(HomeIdle.class); task.end(who);
        c.assertTrue(who.caveSurfaceReached(),"task interruption lost surface phase");
        who.домой(); c.assertFalse(who.caveSurfaceReached(),"new home command kept stale phase");
        who.discard(); c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 500, batchId = "sharedSurfaceRoute")
    public void ordinaryRouteUsesConnectedExitWithoutHomeTask(TestContext c) {
        var pos=base(c).up(12);var world=c.getWorld();
        floor(c,pos,-2,14,-2,2);
        for(int x=-2;x<=4;x++) for(int z=-2;z<=2;z++) {
            world.setBlockState(pos.add(x,2,z),Blocks.STONE.getDefaultState(),18);
            for(int y=3;y<=8;y++)world.setBlockState(pos.add(x,y,z),Blocks.STONE.getDefaultState(),18);
            if(z!=0 || x==-2)for(int y=0;y<2;y++)world.setBlockState(pos.add(x,y,z),Blocks.STONE.getDefaultState(),18);
        }
        var who=companion(c,pos);var owner=player(c,pos.east(12));
        who.хозяин(owner.getUuid());
        c.assertTrue(world.spawnEntity(who),"ordinary route companion spawn");
        var target=pos.east(12);
        c.assertTrue(who.sendTo(target,owner),"ordinary surface request rejected");
        int trip=who.trip();
        c.assertTrue(who.surfaceNavigationActivity().equals("ищет естественный выход") && target.equals(who.цельХода()),"ordinary request bypassed shared search or lost destination");
        // Observe the actual completion of the ordered route, not the
        // companion's unrelated autonomous wandering hundreds of ticks later.
        // On this raised finite fixture idle wandering can walk off the edge.
        var finished=new java.util.concurrent.atomic.AtomicBoolean();
        var sawSurfaceLeg=new java.util.concurrent.atomic.AtomicBoolean();
        for(int tick=1;tick<=400;tick++){
            final boolean deadline=tick==400;
            c.runAtTick(tick,()->{
                if(finished.get())return;
                try {
                    if(who.цельХода()!=null && who.ordered()){
                        c.assertTrue(who.trip()==trip && target.equals(who.цельХода()),"exit changed final trip/goal");
                        if(who.surfaceNavigationActive() && who.surfaceNavigationActivity().isEmpty())
                            sawSurfaceLeg.set(true);
                    }
                    boolean arrived=who.isAlive() && who.getBlockPos().getSquaredDistance(target)<=4
                            && who.цельХода()==null && !who.surfaceNavigationActive();
                    if(arrived || deadline){
                        c.assertTrue(arrived,"ordinary route did not continue from exit to original destination: "+who.getBlockPos());
                        c.assertTrue(sawSurfaceLeg.get(),"ordinary route did not enter the shared surface leg");
                        c.assertTrue(world.getBlockState(pos.up(2)).isOf(Blocks.STONE),"finished route mined roof");
                        finished.set(true);
                        c.complete();
                    }
                } catch(RuntimeException | AssertionError failure){
                    finished.set(true);
                    throw failure;
                } finally {
                    if(finished.get()){who.discard();removePlayer(c,owner);}
                }
            });
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 800, batchId = "surfaceDeadEnd")
    public void caveExitRejectsOpenShaftWithoutSurfaceContinuation(TestContext c) {
        var world=c.getWorld();var pos=base(c).up(12);
        floor(c,pos,-3,14,-1,1);
        // The closest sky-visible cell is a blind shaft west of the tunnel.
        // The only non-destructive surface route to the goal is east.
        for(int x=-3;x<=14;x++)for(int z:new int[]{-1,1})for(int y=0;y<=3;y++)
            world.setBlockState(pos.add(x,y,z),Blocks.OBSIDIAN.getDefaultState(),18);
        for(int y=0;y<=3;y++)world.setBlockState(pos.add(-3,y,0),Blocks.OBSIDIAN.getDefaultState(),18);
        for(int x=-1;x<=4;x++)world.setBlockState(pos.add(x,2,0),Blocks.STONE.getDefaultState(),18);
        var target=pos.east(10);var blind=pos.west(2);
        c.assertTrue(CaveExitSearch.openAir(world,blind,WalkerEntity.defaultBody().height()),"blind shaft fixture is not open air");
        c.assertFalse(Router.surfacePassage(world,pos),"shallow roof must block surface traversal");
        // Exercise the synchronous loaded-only wrapper as well as the actual
        // detached worker below. Both must apply the same surface restriction.
        var normal=Router.begin(world,blind,target,WalkerEntity.defaultBody());
        normal.grind();
        c.assertTrue(normal.route().reached(),"fixture is not a connected ordinary tunnel");
        var surface=Router.begin(world,blind,target,WalkerEntity.defaultBody()).surfaceOnly(true);
        surface.grind();
        c.assertFalse(surface.route().reached(),"synchronous surface search re-entered shallow cave");
        var who=companion(c,pos);var owner=player(c,target);
        who.хозяин(owner.getUuid());
        c.assertTrue(world.spawnEntity(who),"cave companion spawn");
        c.assertTrue(who.sendTo(target,owner),"cave route rejected");
        int trip=who.trip();
        var finished=new java.util.concurrent.atomic.AtomicBoolean();
        var sawBlind=new java.util.concurrent.atomic.AtomicBoolean();
        var sawSurface=new java.util.concurrent.atomic.AtomicBoolean();
        for(int tick=1;tick<=700;tick++){
            final boolean deadline=tick==700;
            c.runAtTick(tick,()->{
                if(finished.get())return;
                try{
                    var at=who.getBlockPos();
                    if(at.equals(blind))sawBlind.set(true);
                    if(who.цельХода()!=null && who.ordered()){
                        c.assertTrue(who.trip()==trip && target.equals(who.цельХода()),"exit changed final trip");
                        if(who.surfaceNavigationActive() && who.surfaceNavigationActivity().isEmpty()){
                            sawSurface.set(true);
                            c.assertTrue(at.getX()>=pos.getX()+5,"blind shaft or cave was reported as surface: "+at);
                        }
                    }
                    boolean arrived=who.isAlive() && at.getSquaredDistance(target)<=4 && who.цельХода()==null;
                    if(arrived || deadline){
                        c.assertTrue(arrived && !sawBlind.get() && sawSurface.get(),"did not avoid blind exit and reach goal directly: "+at);
                        c.assertTrue(world.getBlockState(pos.up(2)).isOf(Blocks.STONE),"escape destroyed shallow roof");
                        finished.set(true);c.complete();
                    }
                }catch(RuntimeException | AssertionError failure){finished.set(true);throw failure;}
                finally{if(finished.get()){who.discard();removePlayer(c,owner);}}
            });
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 500, batchId = "surfaceExitCost")
    public void caveWorkerChoosesCheaperCompleteRoute(TestContext c) {
        var world=c.getWorld();var pos=base(c).up(12);
        floor(c,pos,-5,14,-5,5);
        // Both openings lead outside. The west entrance is closer underground,
        // but reaching the eastern destination from there requires a detour.
        for(int x=-1;x<=4;x++){
            world.setBlockState(pos.add(x,2,0),Blocks.STONE.getDefaultState(),18);
            for(int z:new int[]{-1,1})for(int y=0;y<=3;y++)
                world.setBlockState(pos.add(x,y,z),Blocks.OBSIDIAN.getDefaultState(),18);
        }
        var body=WalkerEntity.defaultBody();
        var near=pos.west(2);var far=pos.east(5);var target=pos.east(10);
        var west=Router.begin(world,near,target,body).surfaceOnly(true);west.grind();
        var east=Router.begin(world,far,target,body).surfaceOnly(true);east.grind();
        c.assertTrue(west.route().reached() && east.route().reached(),"both exits must have surface routes");
        c.assertTrue(west.route().cost()+2*body.walkCost()>east.route().cost()+5*body.walkCost(),"fixture does not make the farther exit cheaper");
        var request=Thinker.startCave(world,pos,target,body,Set.of(),Set.of(),Set.of());
        c.runAtTick(400,()->{
            try{
                c.assertTrue(request.ready() && !request.deferred(),"goal-aware worker did not finish");
                var result=request.caveResult();
                c.assertTrue(result!=null && result.surfaceVerified() && result.probedExits()>=2,"worker did not compare confirmed surface routes");
                c.assertTrue(result.exit().equals(far),"worker chose more expensive exit: "+result.exit());
                c.assertTrue(result.route().positions().getFirst().equals(pos) && result.route().positions().getLast().equals(far),"selected underground route is not connected");
                c.complete();
            }finally{request.drop();}
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 700, batchId = "surfaceRiverCrossing")
    public void homeRouteAfterCaveCanCrossRiver(TestContext c) {
        var pos=base(c).up(12);var world=c.getWorld();
        floor(c,pos,-3,23,-3,3);
        // Two banks separated by eight water columns. A solid bed and side
        // walls prevent a walking detour or a single parkour jump.
        for(int x=5;x<=12;x++)for(int z=-3;z<=3;z++){
            world.setBlockState(pos.add(x,-3,z),Blocks.OBSIDIAN.getDefaultState(),18);
            for(int y=-2;y<=0;y++)
                world.setBlockState(pos.add(x,y,z),Blocks.WATER.getDefaultState(),18);
        }
        for(int x=-3;x<=23;x++)for(int z:new int[]{-3,3})for(int y=-2;y<=4;y++)
            world.setBlockState(pos.add(x,y,z),Blocks.OBSIDIAN.getDefaultState(),18);
        for(int x:new int[]{-4,24})for(int z=-3;z<=3;z++)for(int y=-3;y<=4;y++)
            world.setBlockState(pos.add(x,y,z),Blocks.OBSIDIAN.getDefaultState(),18);
        var target=pos.east(20);
        var who=companion(c,pos);var owner=player(c,target);
        who.хозяин(owner.getUuid());
        var home=new net.donila.friend.home.HomeMemory.Дом(target.getX()+0.5,target.getZ()+0.5,target.getY(),target.getY()+3,
                new float[0],new float[0],net.donila.friend.home.HomeGuess.Ступень.ДОМ,1.0,true,world.getTime(),owner.getUuid());
        who.дом().поставить(home);who.проводиДомойИзШахты();who.caveSurfaceReached(true);
        var task=who.tasks().find(HomeIdle.class);
        task.begin(who);task.tick(who);
        c.assertTrue(who.surfaceNavigationActive() && !who.body().fearsWater(),"surface home route still forbids entering water");
        var search=Router.begin(world,pos,target,who.body()).surfaceOnly(true);
        search.grind();
        var route=search.route();
        c.assertTrue(route.reached() && route.moves().stream().anyMatch(m->world.getFluidState(m.to()).isIn(net.minecraft.registry.tag.FluidTags.WATER)),"surface planner cannot cross river: "+route.why());
        c.assertTrue(route.moves().stream().allMatch(m->m.breaks().isEmpty() && net.donila.friend.move.Moves.placed(m)==null),"river crossing modified terrain");
        who.meters().set(Meters.ЭНЕРГИЯ,2);
        c.assertTrue(who.body().fearsWater(),"tired companion lost water caution");
        who.meters().set(Meters.ЭНЕРГИЯ,10);
        who.stop();task.end(who);
        c.assertTrue(world.spawnEntity(who),"home river companion spawn");
        var enteredWater=new java.util.concurrent.atomic.AtomicBoolean();
        for(int tick=1;tick<600;tick+=2)c.runAtTick(tick,()->{
            if(who.isTouchingWater())enteredWater.set(true);
        });
        c.runAtTick(600,()->{
            try{
                c.assertTrue(enteredWater.get(),"companion never entered river");
                c.assertTrue(who.getBlockX()>=pos.getX()+14 && HomeIdle.reachedHome(who,home),"companion did not reach home bank: "+who.getBlockPos());
                c.complete();
            }finally{who.discard();removePlayer(c,owner);}
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 400, batchId = "caveWorker")
    public void caveSearchUsesSharedBackgroundWorker(TestContext c) {
        var pos=base(c).up(8); var world=c.getWorld();
        floor(c,pos,-2,7,-2,2);
        for(int x=-2;x<=4;x++) for(int z=-2;z<=2;z++) {
            world.setBlockState(pos.add(x,2,z),Blocks.STONE.getDefaultState(),18);
            if(z!=0 || x==-2) for(int y=0;y<2;y++) world.setBlockState(pos.add(x,y,z),Blocks.STONE.getDefaultState(),18);
        }
        var request=Thinker.startCave(world,pos,WalkerEntity.defaultBody(),Set.of(),Set.of(),Set.of());
        c.assertFalse(request.ready(),"cave search did not enter capture queue");
        c.runAtTick(300,()->{
            try {
                c.assertTrue(request.ready() && !request.deferred(),"cave worker did not complete");
                var result=request.caveResult();
                c.assertTrue(result!=null && result.exit()!=null && result.exit().getX()>=pos.getX()+5,
                        "worker did not find connected exit");
                c.assertTrue(request.freshCave(world,pos),"unchanged cave worker result rejected");
                world.setBlockState(pos.up(),Blocks.STONE.getDefaultState(),18);
                c.assertFalse(request.freshCave(world,pos),"stale cave worker result accepted");
                c.complete();
            } finally { request.drop(); }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "animalPenRoute")
    public void carpetPenUsesExistingCrossingWithoutBuilding(TestContext c) {
        var world = c.getWorld();
        var center = base(c).up(8);
        floor(c, center, -6, 6, -6, 6);
        for (int x=-3;x<=3;x++) for (int z=-3;z<=3;z++) {
            if (Math.abs(x)==3 || Math.abs(z)==3)
                world.setBlockState(center.add(x,0,z), Blocks.OAK_FENCE.getDefaultState(), 3);
        }
        var crossing = center.east(3).up();
        world.setBlockState(crossing, Blocks.WHITE_CARPET.getDefaultState(), 3);
        c.assertTrue(net.donila.friend.move.Terrain.carpetCrossing(world,crossing), "carpet crossing not recognized");
        c.assertTrue(net.donila.friend.move.Terrain.penWorkProtected(world,center)
                && net.donila.friend.move.Terrain.penWorkProtected(world,center.down())
                && net.donila.friend.move.Terrain.penWorkProtected(world,crossing), "pen ground or rim unprotected");
        c.assertFalse(net.donila.friend.move.Terrain.penWorkProtected(world,center.east(6)), "unrelated outside ground protected");
        var body = WalkerEntity.defaultBody();
        var outside = center.east(5);
        var route = Router.find(world,center,outside,body);
        c.assertTrue(route.reached() && route.positions().contains(crossing), "no route through carpet exit: "+route.why());
        for (int i=0;i<route.size();i++) {
            var move = route.move(i);
            c.assertTrue(net.donila.friend.move.Moves.placed(move)==null && move.breaks().isEmpty(), "pen exit modifies blocks");
        }
        var reverse = Router.find(world,outside,center,body);
        c.assertTrue(reverse.reached() && reverse.positions().contains(crossing), "carpet crossing is not bidirectional");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceVillageStairs")
    public void fractionalVillagePathReachesRaisedStairsAndDoor(TestContext c) {
        var world=c.getWorld();
        var start=base(c).up(8);
        floor(c,start,-2,7,-3,3);
        for(int x=-2;x<=7;x++) for(int z=-3;z<=3;z++)
            for(int y=3;y<=5;y++) world.setBlockState(start.add(x,y,z),Blocks.AIR.getDefaultState(),18);
        world.setBlockState(start,Blocks.DIRT_PATH.getDefaultState(),18);
        var stair=start.east().up();
        var landing=stair.up();
        var door=landing.east();
        var goal=door.east(2);
        world.setBlockState(stair.down(),Blocks.COBBLESTONE.getDefaultState(),18);
        world.setBlockState(stair,Blocks.COBBLESTONE_STAIRS.getDefaultState()
                .with(net.minecraft.block.StairsBlock.FACING,net.minecraft.util.math.Direction.EAST),18);
        for(int x=2;x<=5;x++) world.setBlockState(start.add(x,1,0),Blocks.COBBLESTONE.getDefaultState(),18);
        // Narrow porch with walls and roof; no side shortcut to the interior.
        for(int x=1;x<=5;x++) {
            for(int y=0;y<=4;y++) for(int z:new int[]{-1,1})
                world.setBlockState(start.add(x,y,z),Blocks.COBBLESTONE.getDefaultState(),18);
            world.setBlockState(start.add(x,4,0),Blocks.OAK_PLANKS.getDefaultState(),18);
        }
        var body=WalkerEntity.defaultBody();
        c.assertTrue(net.donila.friend.move.Terrain.standable(world,start,body.height()),"path footing missing");
        c.assertTrue(net.donila.friend.move.Terrain.standable(world,landing,body.height()),"stair landing missing");
        double rise=net.donila.friend.move.Terrain.footHeight(world,landing)
                -net.donila.friend.move.Terrain.footHeight(world,start);
        c.assertTrue(landing.getY()-start.getY()==2 && rise>1 && rise<1.25,"fixture lost fractional step");
        var candidates=new java.util.ArrayList<net.donila.friend.move.Move>();
        net.donila.friend.move.Moves.from(world,start,body,candidates);
        c.assertTrue(candidates.stream().anyMatch(m -> m.to().equals(landing) && m.breaks().isEmpty()),
                "fractional path cannot reach the stair: "+candidates);
        for(boolean open:new boolean[]{false,true}) {
            var state=Blocks.OAK_DOOR.getDefaultState()
                    .with(net.minecraft.block.DoorBlock.FACING,net.minecraft.util.math.Direction.EAST)
                    .with(net.minecraft.block.DoorBlock.OPEN,open);
            world.setBlockState(door,state.with(net.minecraft.block.DoorBlock.HALF,
                    net.minecraft.block.enums.DoubleBlockHalf.LOWER),18);
            world.setBlockState(door.up(),state.with(net.minecraft.block.DoorBlock.HALF,
                    net.minecraft.block.enums.DoubleBlockHalf.UPPER),18);
            var view=net.donila.friend.move.Snapshot.around(world,start,16);
            var route=Router.find(view,start,goal,body);
            c.assertTrue(route.reached() && route.positions().contains(door),
                    "village porch route failed, open="+open+": "+route.why()+" "+route.positions());
            c.assertTrue(route.moves().stream().allMatch(m -> m.breaks().isEmpty()
                    && net.donila.friend.move.Moves.placed(m)==null),"porch route modified blocks");
        }
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceRaisedDoor")
    public void raisedWoodenDoorUsesOrdinaryStepAndDoesNotBecomeFloor(TestContext c) {
        var world=c.getWorld();
        var start=base(c).up(8);
        var door=start.east().up();
        // Clear all four blocks of jump headroom explicitly; the empty structure
        // template does not guarantee air in the world outside its own bounds.
        floor(c,start,-2,3,-2,2);
        for(int x=-2;x<=3;x++) for(int z=-2;z<=2;z++)
            world.setBlockState(start.add(x,3,z),Blocks.AIR.getDefaultState(),18);
        world.setBlockState(start.down(),Blocks.STONE.getDefaultState(),18);
        world.setBlockState(door.down(),Blocks.COBBLESTONE.getDefaultState(),18);
        var state=Blocks.OAK_DOOR.getDefaultState()
                .with(net.minecraft.block.DoorBlock.FACING,net.minecraft.util.math.Direction.EAST);
        world.setBlockState(door,state.with(net.minecraft.block.DoorBlock.HALF,
                net.minecraft.block.enums.DoubleBlockHalf.LOWER),18);
        world.setBlockState(door.up(),state.with(net.minecraft.block.DoorBlock.HALF,
                net.minecraft.block.enums.DoubleBlockHalf.UPPER),18);
        var body=WalkerEntity.defaultBody();
        c.assertTrue(net.donila.friend.move.Terrain.standable(world,start,body.height()),"starting floor missing");
        c.assertTrue(net.donila.friend.move.Terrain.fits(world,start.up(),body.height()),"jump headroom blocked");
        c.assertTrue(net.donila.friend.move.Terrain.standable(world,door,body.height()),"doorway floor missing");
        c.assertFalse(net.donila.friend.move.Terrain.standable(world,door.up(),body.height()),"door leaf became a fake floor");
        for(var from:List.of(start,door)) {
            var to=from.equals(start)?door:start;
            var moves=new java.util.ArrayList<net.donila.friend.move.Move>();
            net.donila.friend.move.Moves.from(world,from,body,moves);
            c.assertTrue(moves.stream().anyMatch(m -> m.to().equals(to)
                    && m.kind()==net.donila.friend.move.Move.Kind.DOOR && m.breaks().isEmpty()),
                    "raised door transition missing: "+from+" -> "+to+"; moves="+moves);
        }
        c.assertTrue(Router.find(world,start,door,body).reached(),"router rejected the raised doorway");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceRouteWall")
    public void actualRouterFindsDetourAroundSolidWall(TestContext c) {
        var start=base(c).up(8);
        var goal=start.east(8);
        floor(c,start,-2,10,-4,4);
        for (int z=-1;z<=1;z++) for (int y=0;y<3;y++)
            c.getWorld().setBlockState(start.add(4,y,z), Blocks.OBSIDIAN.getDefaultState(),18);
        var route=Router.find(c.getWorld(),start,goal,WalkerEntity.defaultBody());
        c.assertTrue(route.reached() && !route.isEmpty(), "router failed solid wall detour: "+route.why());
        c.assertTrue(route.target(route.size()-1).equals(goal), "detour ended at wrong target");
        c.assertTrue(route.positions().stream().anyMatch(p -> Math.abs(p.getZ()-start.getZ())>=2), "route did not bypass wall");
        for (int i=0;i<route.size();i++) c.assertTrue(!c.getWorld().getBlockState(route.target(i)).isOf(Blocks.OBSIDIAN), "route entered wall");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceLongFollow")
    public void longFollowSelectsDistantOwnerAndRespectsOrders(TestContext c) {
        var start=base(c);
        var far=start.east(76);
        var p=player(c,far);
        var stranger=player(c,start.west());
        var who=companion(c,start);
        try {
            who.хозяин(p.getUuid());
            who.flip("ходить за мной",true);
            who.пешкомКТебе();
            var task=who.tasks().find(Маршрут.class);
            c.assertTrue(who.distanceTo(p)>74 && FollowMovement.target(who)==p,"far owner replaced by nearby stranger");
            c.assertTrue(task.claims(who),"long-distance route did not claim");
            p.refreshPositionAndAngles(far.getX()+16.5,far.getY(),far.getZ()+0.5,0,0);
            c.assertTrue(task.claims(who),"moving distant owner lost");
            who.заказДобычи().начать(p.getUuid(),"minecraft:stone",2);
            c.assertFalse(task.claims(who),"long follow interrupted an active order");
            c.assertTrue(task.done(who),"long follow did not release for active order");
            who.заказДобычи().сбросить();
            c.assertTrue(task.claims(who),"long follow did not resume after cancellation");
            who.хозяин(stranger.getUuid());
            c.assertTrue(task.done(who) && FollowMovement.target(who)==stranger,"owner change retained old long route");
            c.complete();
        } finally { who.discard(); removePlayer(c,stranger); removePlayer(c,p); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceTwoTickets")
    public void twoCompanionsInSameChunkHaveIndependentTicketLifecycles(TestContext c) {
        var pos=base(c);
        floor(c,pos,-2,2,-2,2);
        var a=companion(c,pos);
        var b=companion(c,pos.east());
        var server=c.getWorld().getServer();
        c.assertTrue(c.getWorld().spawnEntity(a) && c.getWorld().spawnEntity(b),"spawn failed");
        try {
            c.assertTrue(OwnLoading.requestWake(server,a.getUuid()) && OwnLoading.requestWake(server,b.getUuid()), "two companions not independently recorded");
            a.discard();
            c.assertFalse(OwnLoading.requestWake(server,a.getUuid()),"removed companion retained record");
            c.assertTrue(OwnLoading.requestWake(server,b.getUuid()) && c.getWorld().getEntity(b.getUuid())==b, "removal affected surviving companion");
        } finally { a.discard(); b.discard(); }
        c.assertFalse(OwnLoading.requestWake(server,b.getUuid()),"second removal retained record");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceOwnerSleep")
    public void markedBedRemainsAvailableWhenOwnerSleepsAtFullEnergy(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(6);
        floor(c,pos,-5,7,-4,4);
        var head=pos.east(4);
        var ownerHead=pos.east(4).south(2);
        var state=Blocks.RED_BED.getDefaultState().with(net.minecraft.block.BedBlock.FACING,net.minecraft.util.math.Direction.EAST);
        for (var bed:List.of(head,ownerHead)) {
            world.setBlockState(bed.west(),state.with(net.minecraft.block.BedBlock.PART,net.minecraft.block.enums.BedPart.FOOT));
            world.setBlockState(bed,state.with(net.minecraft.block.BedBlock.PART,net.minecraft.block.enums.BedPart.HEAD));
        }
        var p=player(c,ownerHead);
        var who=companion(c,pos);
        long oldTime=world.getTimeOfDay();
        try {
            world.setTimeOfDay(18000);
            who.хозяин(p.getUuid());
            who.кровать().назначить(who,head);
            who.flip("ходить за мной",true);
            p.sleep(ownerHead);
            c.assertTrue(p.isSleeping(),"fixture owner did not sleep");
            who.age=20;
            var sleep=who.tasks().find(Sleep.class);
            c.assertTrue(sleep.rank(who)>=15,"owner sleep did not raise ordinary work priority");
            c.assertTrue(Sleep.hasKnownBed(who) && head.equals(Sleep.кудаЛечь(world,who)),"marked bed not selected");
            c.assertTrue(Sleep.пораПоВремени(world,who) && Sleep.пораЛечь(world,who),"owner sleep rejected by time gate");
            c.assertTrue(sleep.claims(who),"full energy follower refused owner sleep: ordered="+who.ordered()+", goingHome="+who.вПутиДомой()+", hurt="+who.hurtTime+", angryUntil="+who.обиделсяДо()+", now="+world.getTime()+", day="+world.isDay());
            c.complete();
        } finally {
            if (p.isSleeping()) p.wakeUp();
            who.discard();removePlayer(c,p);world.setTimeOfDay(oldTime);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 450, batchId = "acceptanceAutonomousSleep")
    public void exhaustedCompanionFindsBedAndEntersSleepTask(TestContext c) {
        var pos=base(c).up(6);
        floor(c,pos,-5,7,-4,4);
        var head=pos.east(4);
        var state=Blocks.RED_BED.getDefaultState().with(net.minecraft.block.BedBlock.FACING, net.minecraft.util.math.Direction.EAST);
        c.getWorld().setBlockState(head.west(),state.with(net.minecraft.block.BedBlock.PART,net.minecraft.block.enums.BedPart.FOOT));
        c.getWorld().setBlockState(head,state.with(net.minecraft.block.BedBlock.PART,net.minecraft.block.enums.BedPart.HEAD));
        // Bedroom wall with one open doorway away from the straight line to the bed.
        for(int z=-3;z<=3;z++) if(z!=2) for(int y=0;y<3;y++)
            c.getWorld().setBlockState(pos.east(1).south(z).up(y),Blocks.STONE.getDefaultState());
        var who=companion(c,pos.west());
        var world=c.getWorld();
        long oldTime=world.getTimeOfDay();
        world.setTimeOfDay(1000);
        who.кровать().назначить(who,head);
        who.кровать().недоступна(head,world);
        var retryBed=new net.donila.friend.home.BoryaBed();
        retryBed.недоступна(head,world);
        c.runAtTick(205,()->c.assertTrue(retryBed.доступна(head,world),"temporary bed failure lasted the entire night"));
        c.assertTrue(Sleep.hasKnownBed(who),"temporarily unavailable bed reported missing");
        c.assertFalse(who.кровать().доступна(head,world),"missing bed retry cooldown");
        who.кровать().назначить(who,head);
        c.assertTrue(who.кровать().доступна(head,world),"reassigned bed retained stale failure");
        who.bag().setStack(0,new net.minecraft.item.ItemStack(net.minecraft.item.Items.COBBLESTONE,32));
        who.строить(true);
        who.meters().set(Meters.ЭНЕРГИЯ,0.8);
        who.age=19;
        c.assertTrue(world.spawnEntity(who),"sleep companion spawn");
        boolean[] selected={false},slept={false};
        double[] travelled={0};
        for(int i=1;i<=360;i++) c.runAtTick(i,()->{
            selected[0]|=who.tasks().current() instanceof Sleep;
            if (who.tasks().current() instanceof Sleep && !who.isSleeping())
                c.assertFalse(who.body().laying().allowed(),"ordinary bed approach may build blocks");
            travelled[0]=Math.max(travelled[0],who.getX()-(pos.getX()-0.5));
            if(!slept[0] && who.isSleeping()){
                c.assertTrue(who.getSleepingPosition().orElseThrow().equals(head),"sleep entered wrong bed");
                slept[0]=true;
                who.meters().set(Meters.ЭНЕРГИЯ,6);
            }
        });
        c.runAtTick(370,()->{
            try {
                c.assertTrue(selected[0] && slept[0] && travelled[0]>=2,"sleep task did not physically approach and enter bed: selected="+selected[0]+", slept="+slept[0]+", movement="+travelled[0]+", task="+who.tasks().now());
                c.assertFalse(who.isSleeping(),"rested companion remained asleep");
                c.assertTrue(who.howMany(net.minecraft.item.Items.COBBLESTONE)==32,"ordinary bed approach consumed construction blocks");
                c.assertTrue(Sleep.свободна(world,head),"bed still occupied");
                c.complete();
            } finally { if(who.isSleeping())who.wakeUp();who.discard();world.setTimeOfDay(oldTime); }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceGarden")
    public void gardenTaskHarvestsAndPlantsWithoutLosingSeeds(TestContext c) {
        var pos=base(c).up(5);
        floor(c,pos,-2,2,-2,2);
        var world=c.getWorld();
        var p=player(c,pos);
        var who=companion(c,pos);
        try {
            who.хозяин(p.getUuid());
            var field=pos.east().down();
            world.setBlockState(field,Blocks.FARMLAND.getDefaultState());
            world.setBlockState(field.up(),Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE,7));
            var garden=who.tasks().find(Земледелие.class);
            c.assertTrue(garden.claims(who),"mature crop not discovered");
            // The crop is east; begin facing west, with the head and torso turned away.
            who.setYaw(90);who.setBodyYaw(90);who.setHeadYaw(90);
            garden.begin(who);
            for(int i=0;i<6;i++) {who.age++;garden.tick(who);}
            c.assertTrue(world.getBlockState(field.up()).isOf(Blocks.WHEAT),
                    "garden harvested before turning toward the crop");
            for(int i=0;i<24 && !world.getBlockState(field.up()).isAir();i++) {who.age++;garden.tick(who);}
            c.assertTrue(Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(who.bodyYaw+90))<=12,
                    "garden harvested facing away from the crop");
            c.assertTrue(Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(who.getHeadYaw()+90))<=12,
                    "garden harvested without looking at the crop");
            c.assertTrue(world.getBlockState(field.up()).isAir(),"garden task failed to harvest crop");
            c.assertTrue(who.howMany(Items.WHEAT) == 0, "harvest teleported into companion bag");
            var drops = world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                    new net.minecraft.util.math.Box(field.up()).expand(2), e -> true);
            c.assertTrue(drops.stream().anyMatch(e -> e.getStack().isOf(Items.WHEAT)), "no physical wheat drop");
            for (var item : drops) { item.setPickupDelay(0); item.setVelocity(0,0,0); }
            who.age += 5;
            garden.tick(who);
            c.assertTrue(who.howMany(Items.WHEAT) == 1, "garden did not pick up nearby physical wheat");
            c.assertTrue(drops.stream().noneMatch(net.minecraft.entity.Entity::isAlive), "picked crop duplicated");
            garden.end(who);
            who.bag().clear();
            who.bag().setStack(0,new ItemStack(Items.BEETROOT_SEEDS,2));
            // Fresh task instance tests the planting entry independently of the harvest cooldown.
            var planting=new Земледелие();
            c.assertTrue(planting.claims(who),"empty farmland not discovered");
            planting.begin(who);for(int i=0;i<30 && world.getBlockState(field.up()).isAir();i++){who.age++;planting.tick(who);}planting.end(who);
            c.assertTrue(world.getBlockState(field.up()).isOf(Blocks.BEETROOTS) && who.bag().getStack(0).getCount()==1,"garden task did not plant exact seed");
            c.complete();
        } finally { who.discard();removePlayer(c,p); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditLongRunMemory")
    public void longRunMemoryRejectsOverflowAndNegativeCounters(TestContext c) {
        var memory=new ДолгийБег();
        var nbt=new net.minecraft.nbt.NbtCompound();
        nbt.putLong("ДолгийБег",Long.MAX_VALUE);
        nbt.putLong("ДолгийБегСтоим",Long.MIN_VALUE);
        memory.load(nbt);
        c.assertTrue(memory.бег()==ДолгийБег.СНОВА && memory.стоим()==0,"saved run counters not bounded");
        memory.поставить(-1,Long.MAX_VALUE,true);
        c.assertTrue(memory.бег()==0 && memory.стоим()==ДолгийБег.СТОЯЛИ && memory.второй(),"manual counters not bounded");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditFishingWater")
    public void fishingChoosesNearestExposedWater(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-8,8,-8,8);
        var world=c.getWorld();
        var blocked=pos.east();
        var near=pos.south(2);
        var far=pos.west(6);
        for(var water:List.of(blocked,near,far))
            world.setBlockState(water,Blocks.WATER.getDefaultState(),18);
        world.setBlockState(blocked.up(),Blocks.STONE.getDefaultState(),18);
        c.assertTrue(near.equals(Рыбалка.найтиВоду(world,pos)),"fishing did not prefer closest exposed water");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditPatrolRoute")
    public void patrolDoesNotReplaceOrStopAnUnownedTrip(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-8,8,-8,8);
        var who=companion(c,pos);
        var patrol=who.tasks().find(Дозор.class);
        try {
            patrol.begin(who);
            patrol.tick(who);
            c.assertTrue(who.цельХода()!=null, "patrol did not request a route");
            int original=who.trip();
            who.age+=80;
            patrol.tick(who);
            c.assertTrue(who.trip()==original, "patrol replaced its active route");
            who.stop();
            c.assertTrue(who.WalkTo(pos.south(5)), "foreign route fixture");
            int foreign=who.trip();
            who.age+=80;
            patrol.tick(who);
            patrol.end(who);
            c.assertTrue(who.trip()==foreign && who.цельХода()!=null, "patrol canceled foreign route");
        } finally {who.stop();who.discard();}
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditHerdFood")
    public void herdFindsTwoSingleItemSlotsWithoutConsumingFood(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-2,2,-2,2);
        var who=companion(c,pos);
        var first=EntityType.COW.create(c.getWorld());
        var second=EntityType.COW.create(c.getWorld());
        try {
            first.refreshPositionAndAngles(pos.getX()+1.5,pos.getY(),pos.getZ()+0.5,0,0);
            second.refreshPositionAndAngles(pos.getX()-0.5,pos.getY(),pos.getZ()+0.5,0,0);
            first.setBreedingAge(0);second.setBreedingAge(0);
            who.bag().setStack(0,new ItemStack(Items.WHEAT,1));
            c.assertTrue(AnimalPairFeeding.find(who,List.of(first,second))==null,"one item selected for two animals");
            who.bag().setStack(1,new ItemStack(Items.WHEAT,1));
            var pair=AnimalPairFeeding.find(who,List.of(first,second));
            c.assertTrue(pair!=null && pair.firstSlot()!=pair.secondSlot(),"split food not selected");
            c.assertTrue(who.howMany(Items.WHEAT)==2 && !first.isInLove() && !second.isInLove(),"selection mutated state");
        } finally {first.discard();second.discard();who.discard();}
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceHerd")
    public void herdTaskFeedsExactlyOnePairAndCompletes(TestContext c) {
        var pos=base(c);
        floor(c,pos,-2,2,-2,2);
        var p=player(c,pos);
        var who=companion(c,pos);
        var a=EntityType.COW.create(c.getWorld());
        var b=EntityType.COW.create(c.getWorld());
        c.assertTrue(a!=null && b!=null,"cow creation");
        try {
            who.хозяин(p.getUuid());
            a.refreshPositionAndAngles(pos.getX()+1.5,pos.getY(),pos.getZ()+0.5,0,0);
            b.refreshPositionAndAngles(pos.getX()-0.5,pos.getY(),pos.getZ()+0.5,0,0);
            a.setBreedingAge(0);b.setBreedingAge(0);
            c.assertTrue(c.getWorld().spawnEntity(a) && c.getWorld().spawnEntity(b),"cow spawn");
            who.bag().setStack(0,new ItemStack(Items.WHEAT,2));
            var herd=who.tasks().find(Животноводство.class);
            c.assertTrue(herd.claims(who),"pair not found by herd task");
            herd.begin(who);for(int i=0;i<30 && !herd.done(who);i++){who.age++;herd.tick(who);}
            c.assertTrue(a.isInLove() && b.isInLove() && who.bag().getStack(0).isEmpty(),"herd task did not feed pair exactly");
            c.assertTrue(herd.done(who),"completed pair did not finish herd task");
            herd.end(who);
            c.complete();
        } finally {a.discard();b.discard();who.discard();removePlayer(c,p);}
    }



    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenLoot")
    public void gardenCollectsActualLootAndLeavesCropWhenBagIsFull(TestContext c) {
        var pos = base(c).up(5);
        floor(c,pos,-2,2,-2,2);
        var world = c.getWorld();
        var who = companion(c,pos);
        var crop = pos.east();
        world.setBlockState(crop.down(), Blocks.FARMLAND.getDefaultState());
        var mature = Blocks.CARROTS.getDefaultState().with(net.minecraft.block.CropBlock.AGE,7);
        world.setBlockState(crop,mature);
        for (int i = 0; i < 27; i++) who.bag().setStack(i,new ItemStack(Items.COBBLESTONE,64));
        var area = new net.minecraft.util.math.Box(crop).expand(3);
        int before = world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,area,e -> true).size();
        c.assertFalse(BehaviorMining.harvestCrop(who,world,crop,mature),"full bag destroyed crop");
        c.assertTrue(world.getBlockState(crop).equals(mature),"full bag changed crop");
        c.assertTrue(who.howMany(Items.CARROT)==0,"full bag fabricated crop loot");
        who.bag().setStack(0,ItemStack.EMPTY);
        who.bag().setStack(1,ItemStack.EMPTY);
        c.assertTrue(BehaviorMining.harvestCrop(who,world,crop,mature),"harvest refused after space freed");
        c.assertTrue(who.howMany(Items.CARROT)==0 && world.getBlockState(crop).isAir(),"crop teleported to bag");
        var drops=world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,area,e -> e.getStack().isOf(Items.CARROT));
        int carrots=drops.stream().mapToInt(e -> e.getStack().getCount()).sum();
        c.assertTrue(carrots>=2 && carrots<=5 && world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,area,e -> true).size()>before,
                "harvest did not produce physical drops");
        c.assertFalse(BehaviorMining.harvestCrop(who,world,crop,mature),"same crop harvested twice");
        c.assertTrue(world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,area,e -> e.getStack().isOf(Items.CARROT))
                .stream().mapToInt(e -> e.getStack().getCount()).sum()==carrots,"stale crop duplicated loot");
        drops.forEach(net.minecraft.entity.Entity::discard);
        c.assertTrue(who.снаряжение().returns().snapshot().isEmpty(),"harvest left unneeded pending loot");
        who.discard();
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenVanillaYield")
    public void matureCropYieldAndReplantingPreserveEveryItem(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-3,3,-3,3);
        var world=c.getWorld();
        var who=companion(c,pos);
        var crop=pos.east();
        var area=new net.minecraft.util.math.Box(crop).expand(1);
        record Case(net.minecraft.block.CropBlock block, net.minecraft.item.Item produce,
                    net.minecraft.item.Item seed, int min, int max) {}
        var cases=List.of(new Case((net.minecraft.block.CropBlock)Blocks.CARROTS,Items.CARROT,Items.CARROT,2,5),
                new Case((net.minecraft.block.CropBlock)Blocks.POTATOES,Items.POTATO,Items.POTATO,2,5),
                new Case((net.minecraft.block.CropBlock)Blocks.WHEAT,Items.WHEAT,Items.WHEAT_SEEDS,1,1),
                new Case((net.minecraft.block.CropBlock)Blocks.BEETROOTS,Items.BEETROOT,Items.BEETROOT_SEEDS,1,1));
        try {
            who.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            for (var test:cases) for(int round=0;round<8;round++) {
                who.bag().clear();
                world.setBlockState(crop.down(),Blocks.FARMLAND.getDefaultState(),18);
                var mature=test.block.withAge(test.block.getMaxAge());
                world.setBlockState(crop,mature,18);
                var reported=new java.util.HashMap<net.minecraft.item.Item,Integer>();
                c.assertTrue(BehaviorMining.harvestCrop(who,world,crop,mature,
                        stack->reported.merge(stack.getItem(),stack.getCount(),Integer::sum)),"harvest refused: "+test.block);
                var loot=world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,area,e->true);
                var actual=new java.util.HashMap<net.minecraft.item.Item,Integer>();
                for(var item:loot) actual.merge(item.getStack().getItem(),item.getStack().getCount(),Integer::sum);
                c.assertTrue(actual.equals(reported),"physical stacks differ from full loot table result: "+actual+" vs "+reported);
                int produce=actual.getOrDefault(test.produce,0);
                int seeds=actual.getOrDefault(test.seed,0);
                c.assertTrue(produce>=test.min && produce<=test.max,"incorrect mature yield: "+test.block+" "+actual);
                if(test.seed!=test.produce)c.assertTrue(seeds>=1 && seeds<=4,"incorrect seed yield: "+actual);
                c.assertTrue(who.howMany(test.produce)==0,"crop teleported into inventory");
                for(var item:loot){item.setPickupDelay(0);c.assertTrue(who.притянуть(item),"physical pickup failed");}
                c.assertTrue(who.howMany(test.produce)==produce && who.howMany(test.seed)==seeds,"pickup lost items");
                int slot=-1;
                for(int i=0;i<who.bag().size();i++)if(who.bag().getStack(i).isOf(test.seed)){slot=i;break;}
                c.assertTrue(Земледелие.посадить(world,who,crop.down(),slot,true),"replant failed");
                c.assertTrue(world.getBlockState(crop).isOf(test.block)
                        && !test.block.isMature(world.getBlockState(crop)),"replant created mature crop");
                c.assertTrue(who.howMany(test.seed)==seeds-1,"replant used more than one seed");
                c.assertFalse(BehaviorMining.harvestCrop(who,world,crop,world.getBlockState(crop)),"immature crop harvested");
                c.assertTrue(who.howMany(test.produce)==produce-(test.seed==test.produce?1:0),"wrong net yield");
                world.setBlockState(crop,Blocks.AIR.getDefaultState(),18);
            }
            c.complete();
        } finally {world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,area,e->true).forEach(net.minecraft.entity.Entity::discard);who.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 200, batchId = "gardenSessionRest")
    public void stalledGardenUsesShortContinuationInsteadOfFullRest(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-3,3,-3,3);
        var world=c.getWorld();
        var p=player(c,pos);
        var who=companion(c,pos);
        try {
            who.хозяин(p.getUuid());
            var crop=pos.east();
            world.setBlockState(crop.down(),Blocks.FARMLAND.getDefaultState(),18);
            world.setBlockState(crop,Blocks.CARROTS.getDefaultState().with(net.minecraft.block.CropBlock.AGE,7),18);
            var task=who.tasks().find(Земледелие.class);
            c.assertTrue(task.claims(who),"mature crop not found");
            task.begin(who);
            who.age+=1200;
            c.assertTrue(task.done(who),"garden session did not end");
            task.end(who);
            c.assertFalse(task.claims(who),"garden immediately monopolized next session");
            c.assertFalse(task.surveyAllowed(world.getTime()+599),"partial rest ended early");
            c.assertTrue(task.surveyAllowed(world.getTime()+600),"partial plot must retry after 30 seconds");
            c.waitAndRun(101,()->{
                try {
                    world.setBlockState(crop.down(),Blocks.FARMLAND.getDefaultState(),18);
                    world.setBlockState(crop,Blocks.CARROTS.getDefaultState().with(net.minecraft.block.CropBlock.AGE,7),18);
                    c.assertFalse(task.claims(who),"garden resumed after old five-second rest");
                    c.complete();
                } finally {who.discard();removePlayer(c,p);}
            });
        } catch(RuntimeException | AssertionError failure){who.discard();removePlayer(c,p);throw failure;}
    }



    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenProductiveSession")
    public void productiveGardenContinuesBeyondOldMinute(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-3,3,-3,3);
        var world=c.getWorld();
        var p=player(c,pos);
        var who=companion(c,pos);
        float rain=world.getRainGradient(1);
        try {
            world.setRainGradient(0);
            who.хозяин(p.getUuid());
            var crop=pos.east();
            var other=pos.west();
            for(var cell:List.of(crop,other)) {
                world.setBlockState(cell.down(),Blocks.FARMLAND.getDefaultState(),18);
                world.setBlockState(cell,Blocks.CARROTS.getDefaultState().with(net.minecraft.block.CropBlock.AGE,7),18);
            }
            var task=who.tasks().find(Земледелие.class);
            c.assertTrue(task.claims(who),"mature field not found");
            int start=who.age;
            task.begin(who);
            who.age+=1185;
            for(int i=0;i<60 && world.getBlockState(crop).isOf(Blocks.CARROTS)
                    && world.getBlockState(other).isOf(Blocks.CARROTS);i++){who.age++;task.tick(who);}
            c.assertTrue(world.getBlockState(crop).isAir() || world.getBlockState(other).isAir(),"productive action missing");
            who.age=Math.max(who.age,start+1200);
            c.assertFalse(task.done(who),"productive garden stopped at old one minute");
            who.age=start+6000;
            c.assertTrue(task.done(who),"hard session cap missing");
            task.end(who);
            c.assertTrue(task.surveyAllowed(world.getTime()+600),"unfinished plot received full cooldown");
            c.complete();
        } finally {world.setRainGradient(rain);who.discard();removePlayer(c,p);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenRepairBeforeSleep")
    public void trampledCropIsRestoredBeforeOrdinarySleep(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-3,8,-3,3);
        var world=c.getWorld();
        var who=companion(c,pos);
        var p=player(c,pos.north(2));
        float rain=world.getRainGradient(1);
        long oldTime=world.getTimeOfDay();
        net.donila.friend.skills.WorldSkills.под(p.getUuid());
        try {
            world.setRainGradient(0);
            who.хозяин(p.getUuid());
            net.donila.friend.skills.OpenSkills.открыть("borya","и1");
            world.setTimeOfDay(18000);
            var head=pos.east(7);
            var state=Blocks.RED_BED.getDefaultState().with(net.minecraft.block.BedBlock.FACING,net.minecraft.util.math.Direction.EAST);
            world.setBlockState(head.west(),state.with(net.minecraft.block.BedBlock.PART,net.minecraft.block.enums.BedPart.FOOT));
            world.setBlockState(head,state.with(net.minecraft.block.BedBlock.PART,net.minecraft.block.enums.BedPart.HEAD));
            who.кровать().назначить(who,head);
            who.meters().set(Meters.ЭНЕРГИЯ,2.5);
            who.age=20;
            who.tasks().tick(who);
            c.assertTrue(who.tasks().current() instanceof Sleep && !who.tasks().find(Sleep.class).done(who) && !who.isSleeping(),"active sleep route was not started: "+who.tasks().now());
            var bed=pos.east().down();
            world.setBlockState(bed,Blocks.FARMLAND.getDefaultState(),18);
            world.setBlockState(bed.up(),Blocks.CARROTS.getDefaultState(),18);
            var repair=who.tasks().find(GardenRepair.class);
            var sleep=who.tasks().find(Sleep.class);
            // Also cover a harvested bed: the plant is already gone but its crop is remembered.
            world.setBlockState(bed.up(),Blocks.AIR.getDefaultState(),18);
            repair.beforeLanding(world,bed,Blocks.CARROTS);
            world.setBlockState(bed,Blocks.DIRT.getDefaultState(),18);
            repair.afterLanding(world,bed);
            who.meters().set(Meters.ЭНЕРГИЯ,2.5);
            c.assertTrue(repair.rank(who)>sleep.rank(who),"ordinary sleep outranked local repair");
            who.meters().set(Meters.ЭНЕРГИЯ,1);
            c.assertTrue(repair.rank(who)<sleep.rank(who),"repair blocked critical rest");
            who.meters().set(Meters.ЭНЕРГИЯ,2.5);
            who.bag().setStack(0,new ItemStack(Items.WOODEN_HOE));
            who.bag().setStack(1,new ItemStack(Items.CARROT,2));
            c.assertTrue(repair.claims(who),"confirmed trample not claimed");
            who.age++;
            who.tasks().tick(who);
            c.assertTrue(who.tasks().current()==repair,"repair did not interrupt sleep route: "+who.tasks().now());
            for(int i=0;i<100 && !repair.done(who);i++){who.age++;who.tasks().tick(who);}
            c.assertTrue(world.getBlockState(bed).isOf(Blocks.FARMLAND),"repair did not till");
            c.assertTrue(world.getBlockState(bed.up()).isOf(Blocks.CARROTS),"repair did not replant original crop");
            c.assertFalse(repair.pending(world,bed),"finished bed still pending");
            c.assertTrue(who.howMany(Items.CARROT)==1,"repair seed consumption");
            c.assertTrue(repair.rank(who)<sleep.rank(who),"sleep not released after repair");
            for(int i=0;i<20 && who.tasks().current()!=sleep;i++){who.age++;who.tasks().tick(who);}
            c.assertTrue(who.tasks().current()==sleep,"sleep route did not resume: "+who.tasks().now());
            c.complete();
        } finally {net.donila.friend.skills.WorldSkills.назад();world.setTimeOfDay(oldTime);world.setRainGradient(rain);who.discard();removePlayer(c,p);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenGridRepair")
    public void visibleMissingBedIsRepairedWithoutPloughingPaths(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(8);
        floor(c,pos,-5,7,-5,5);
        var who=companion(c,pos);
        var owner=player(c,pos.north(2));
        float rain=world.getRainGradient(1);
        net.donila.friend.skills.WorldSkills.под(owner.getUuid());
        try {
            world.setRainGradient(0);
            who.хозяин(owner.getUuid());
            var hole=pos.east().down();
            world.setBlockState(hole,Blocks.DIRT.getDefaultState(),18);
            for(var p:List.of(hole.north(),hole.south(),hole.south(2),hole.east())){
                world.setBlockState(p,Blocks.FARMLAND.getDefaultState(),18);
                world.setBlockState(p.up(),Blocks.CARROTS.getDefaultState(),18);
            }
            // An intentional one-block dirt path between two planted rows.
            var path=pos.west(3).down();
            for(int z=-2;z<=2;z++){
                var cell=path.south(z);
                world.setBlockState(cell,Blocks.DIRT.getDefaultState(),18);
                for(var side:List.of(cell.east(),cell.west())){
                    world.setBlockState(side,Blocks.FARMLAND.getDefaultState(),18);
                    world.setBlockState(side.up(),Blocks.WHEAT.getDefaultState(),18);
                }
            }
            var randomDirt=pos.south(4).down();
            world.setBlockState(randomDirt,Blocks.DIRT.getDefaultState(),18);
            c.assertTrue(GardenLayout.gap(world,hole),"missing bed not recognized");
            c.assertFalse(GardenLayout.gap(world,path),"walking path treated as damaged bed");
            c.assertFalse(GardenLayout.gap(world,randomDirt),"isolated dirt treated as bed");
            who.bag().setStack(0,new ItemStack(Items.WOODEN_HOE));
            who.bag().setStack(1,new ItemStack(Items.CARROT,2));
            var repair=who.tasks().find(GardenRepair.class);
            // No beforeLanding/afterLanding notification: damage predates observation.
            c.assertTrue(repair.claims(who) && repair.pending(world,hole),"visual scan did not enqueue missing cell");
            c.assertFalse(repair.pending(world,path),"path enqueued");
            repair.begin(who);
            repair.tick(who);
            c.assertTrue(repair.done(who)&&repair.pending(world,hole)&&world.getBlockState(hole).isOf(Blocks.DIRT)
                &&who.bag().getStack(0).getDamage()==0,"locked repair used hoe or lost pending bed");
            repair.end(who);
            net.donila.friend.skills.OpenSkills.открыть("borya","и1");
            repair.begin(who);
            for(int i=0;i<100 && !repair.done(who);i++){who.age++;repair.tick(who);}
            c.assertTrue(world.getBlockState(hole).isOf(Blocks.FARMLAND),"missing cell not tilled");
            c.assertTrue(world.getBlockState(hole.up()).isOf(Blocks.CARROTS),"adjacent crop not restored");
            c.assertTrue(who.howMany(Items.CARROT)==1 && who.bag().getStack(0).getDamage()==1,"repair did not spend real seed and hoe durability");
            c.assertTrue(world.getBlockState(path).isOf(Blocks.DIRT) && world.getBlockState(randomDirt).isOf(Blocks.DIRT),"repair expanded farmland");
            repair.end(who);
            c.complete();
        } finally {net.donila.friend.skills.WorldSkills.назад();world.setRainGradient(rain);who.discard();removePlayer(c,owner);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craterDetection")
    public void creeperExplosionRemembersOnlyLostNaturalTerrain(TestContext c) {
        var pos = base(c).up(10);
        var world = c.getWorld();
        floor(c,pos,-3,4,-3,3);
        var player = player(c,pos.north(2));
        var who = companion(c,pos);
        var top = pos.east(2);
        var deep = top.down();
        var existingAir = top.east();
        var unrelated = top.south();
        var creeper = EntityType.CREEPER.create(world);
        try {
            who.хозяин(player.getUuid());
            c.assertTrue(world.spawnEntity(who), "witness spawn failed");
            world.setBlockState(top,Blocks.GRASS_BLOCK.getDefaultState(),3);
            world.setBlockState(deep,Blocks.STONE.getDefaultState(),3);
            world.setBlockState(existingAir,Blocks.AIR.getDefaultState(),3);
            world.setBlockState(unrelated,Blocks.DIRT.getDefaultState(),3);
            c.assertTrue(creeper != null,"creeper fixture");
            creeper.setPosition(top.getX()+0.5,top.getY()+1,top.getZ()+0.5);
            // Real Explosion.affectWorld, deterministic affected set; no entity damage phase.
            var explosion = new net.minecraft.world.explosion.Explosion(world,creeper,
                    top.getX()+0.5,top.getY()+1,top.getZ()+0.5,3f,false,
                    net.minecraft.world.explosion.Explosion.DestructionType.DESTROY,List.of(top,deep,existingAir));
            explosion.affectWorld(false);
            c.assertTrue(world.getBlockState(top).isAir() && world.getBlockState(deep).isAir(),"explosion did not remove fixture terrain");
            var repair = who.tasks().find(CraterRepair.class);
            var nbt = new net.minecraft.nbt.NbtCompound();
            repair.save(nbt);
            var site = CraterSite.read(nbt.getCompound("CraterRepairV1"));
            c.assertTrue(site != null && site.cells.size()==2 && site.cells.stream().anyMatch(cell -> cell.pos().equals(top) && cell.surface()),
                    "actual creeper explosion not captured");
            c.assertTrue(site.cells.stream().noneMatch(cell -> cell.pos().equals(existingAir) || cell.pos().equals(unrelated)),
                    "repair invented missing terrain");
            c.assertFalse(net.donila.friend.build.BuildSkills.unlocked(who),"explosion alone unlocked building");
            c.assertFalse(repair.waiting(who,player),"answer became available before offer");
            c.assertFalse(net.donila.friend.wheel.Wheel.ждётОтвета(who),"HUD reminder before question");
            repair.begin(who);for(int i=0;i<20 && !repair.done(who);i++){who.age++;repair.tick(who);}repair.end(who);
            c.assertTrue(repair.waiting(who,player),"crater offer not presented to owner");
            c.assertTrue(net.donila.friend.wheel.Wheel.ждётОтвета(who),"native HUD reminder missing after crater offer");
            c.assertTrue(net.donila.friend.wheel.Wheel.selectForScenario(player,repair.noId()),"refusal rejected");
            c.assertFalse(repair.waiting(who,player),"declined offer remained pending");
            c.assertFalse(net.donila.friend.wheel.Wheel.ждётОтвета(who),"HUD reminder remained after refusal");
            c.assertTrue(world.getBlockState(top).isAir(),"refusal changed terrain");
            c.complete();
        } finally {
            if (creeper != null) creeper.discard();
            who.discard();removePlayer(c,player);
            for (var item : world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,new net.minecraft.util.math.Box(top).expand(3))) item.discard();
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craterForest")
    public void craterUnderCanopyRememberedEvenWithObstructedWitness(TestContext c) {
        var pos=base(c).up(10);
        var world=c.getWorld();
        floor(c,pos,-5,7,-4,4);
        var player=player(c,pos.north(2));
        var who=companion(c,pos.west(2));
        var top=pos.east(3).down();
        var deep=top.down();
        var creeper=EntityType.CREEPER.create(world);
        try {
            who.хозяин(player.getUuid());
            c.assertTrue(world.spawnEntity(who),"witness spawn failed");
            world.setBlockState(top,Blocks.GRASS_BLOCK.getDefaultState(),3);
            world.setBlockState(deep,Blocks.STONE.getDefaultState(),3);
            for (int y=1;y<=10;y++) world.setBlockState(top.up(y),Blocks.OAK_LOG.getDefaultState(),3);
            for (int z=-3;z<=3;z++) for (int y=0;y<4;y++)
                world.setBlockState(pos.add(0,y,z),Blocks.OBSIDIAN.getDefaultState(),3);
            c.assertTrue(CraterSite.terrainSurface(world,top.getX(),top.getZ())==top.getY(),"tree incorrectly counted as terrain surface");
            c.assertTrue(creeper!=null,"creeper fixture");
            creeper.setPosition(top.getX()+0.5,top.getY()+1,top.getZ()+0.5);
            // Real explosion hook; preserve the obstructing wall and canopy for this regression.
            var explosion=new net.minecraft.world.explosion.Explosion(world,creeper,
                    top.getX()+0.5,top.getY()+1,top.getZ()+0.5,3f,false,
                    net.minecraft.world.explosion.Explosion.DestructionType.DESTROY,List.of(top,deep,top.up()));
            explosion.affectWorld(false);
            var repair=who.tasks().find(CraterRepair.class);
            var saved=new net.minecraft.nbt.NbtCompound();
            repair.save(saved);
            var site=CraterSite.read(saved.getCompound("CraterRepairV1"));
            c.assertTrue(site!=null && site.cells.size()==2 && site.cells.stream().anyMatch(cell->cell.surface()&&cell.pos().equals(top)),
                    "forest explosion lost its ground footprint");
            c.assertTrue(CraterSite.inspectionTarget(who,world,site.cells)==null,"fixture did not obstruct view");
            c.assertFalse(repair.waiting(who,player),"offered before inspecting");
            // Move to the rim after the explosion, then use the real claims gate.
            who.refreshPositionAndAngles(top.getX()-0.5,top.getY()+1,top.getZ()+0.5,0,0);
            player.refreshPositionAndAngles(top.getX()-1.5,top.getY()+1,top.getZ()+0.5,0,0);
            c.assertTrue(repair.claims(who),"remembered crater never became eligible after approaching");
            repair.begin(who);
            for(int i=0;i<25&&!repair.done(who);i++){who.age++;repair.tick(who);}
            repair.end(who);
            c.assertTrue(repair.waiting(who,player),"deferred inspection did not produce offer");
            c.assertTrue(net.donila.friend.wheel.Wheel.selectForScenario(player,repair.noId()),"refusal failed");
            c.assertTrue(world.getBlockState(top).isAir(),"unapproved repair changed terrain");
            c.complete();
        } finally {
            if(creeper!=null)creeper.discard();
            who.discard();removePlayer(c,player);
            for(var item:world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,new net.minecraft.util.math.Box(top).expand(4)))item.discard();
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craterCompletion")
    public void craterConsentPickupFillAndUnlockSurviveSave(TestContext c) {
        var pos = base(c).up(10);
        var world = c.getWorld();
        floor(c,pos,-3,4,-3,3);
        var player = player(c,pos.north(2));
        var stranger = player(c,pos.south(2));
        var who = companion(c,pos);
        var top = pos.east();
        var deep = top.down();
        var untouched = top.east();
        var loot = new net.minecraft.entity.ItemEntity(world,top.getX()+0.05,top.getY()+0.05,top.getZ()+0.5,new ItemStack(Items.DIRT));
        try {
            who.хозяин(player.getUuid());
            c.assertTrue(world.spawnEntity(who),"companion spawn");
            world.setBlockState(deep,Blocks.AIR.getDefaultState(),3);
            world.setBlockState(top,Blocks.AIR.getDefaultState(),3);
            who.bag().setStack(0,new ItemStack(Items.COBBLESTONE));
            var repair = who.tasks().find(CraterRepair.class);
            c.assertTrue(repair.remember(who,world,top,List.of(new CraterSite.Cell(top,true),new CraterSite.Cell(deep,false))),"site registration");
            repair.begin(who);for(int i=0;i<20 && !repair.done(who);i++){who.age++;repair.tick(who);}repair.end(who);
            c.assertTrue(repair.waiting(who,player),"offer missing");
            c.assertTrue(net.donila.friend.wheel.Wheel.ждётОтвета(who),"HUD reminder missing before consent");
            c.assertFalse(repair.answer(who,stranger,repair.yesId()),"stranger accepted repair");
            c.assertTrue(net.donila.friend.wheel.Wheel.ждётОтвета(who),"unauthorized answer cleared reminder");
            c.assertFalse(repair.answer(who,player,"crater_yes_stale"),"stale site accepted");
            c.assertFalse(net.donila.friend.build.BuildSkills.unlocked(who),"building initially unlocked");
            net.donila.friend.skills.WorldSkills.под(player.getUuid());
            try {
                c.assertFalse(net.donila.friend.skills.SkillPurchaseRules.canPurchase("build","oak_log"),"intro skill purchasable");
            } finally { net.donila.friend.skills.WorldSkills.назад(); }
            c.assertTrue(net.donila.friend.wheel.Wheel.selectForScenario(player,repair.yesId()),"owner wheel consent failed");
            c.assertFalse(net.donila.friend.wheel.Wheel.ждётОтвета(who),"HUD reminder remained after consent");
            var saved = new net.minecraft.nbt.NbtCompound();
            repair.save(saved);repair.load(saved);
            c.assertTrue(repair.activeFor(who,player),"accepted plan lost on NBT roundtrip");
            c.assertFalse(repair.answer(who,player,repair.yesId()),"consent replay accepted");
            loot.setPickupDelay(0);loot.setVelocity(0,0,0);
            c.assertTrue(world.spawnEntity(loot),"drop spawn");
            repair.begin(who);
            for (int i=0;i<100 && !repair.done(who);i++) {
                who.age++;repair.tick(who);
                if (loot.isAlive()) c.assertTrue(world.getBlockState(deep).isAir(),"buried outstanding drop");
                if (world.getBlockState(top).isAir()) c.assertFalse(net.donila.friend.build.BuildSkills.unlocked(who),"partial work unlocked building");
            }
            c.assertFalse(loot.isAlive(),"crater drop not picked up");
            c.assertTrue(world.getBlockState(deep).isOf(Blocks.COBBLESTONE) && world.getBlockState(top).isOf(Blocks.DIRT),
                    "mixed fill failed: "+repair.doing());
            c.assertTrue(world.getBlockState(untouched).isAir(),"repair filled unrelated air");
            c.assertTrue(who.howMany(Items.DIRT)==0 && who.howMany(Items.COBBLESTONE)==0,"repair duplicated or failed to consume materials");
            c.assertTrue(net.donila.friend.build.BuildSkills.unlocked(who),"completed repair did not unlock construction");
            c.assertFalse(net.donila.friend.build.BuildSkills.completedRepair(who),"duplicate first reward");
            repair.end(who);
            c.complete();
        } finally { if(loot.isAlive())loot.discard();who.discard();removePlayer(c,stranger);removePlayer(c,player); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "largeCraterMerge")
    public void adjacentBlastsMergeWithoutInventingCells(TestContext c) {
        var p=base(c);
        var first=List.of(new CraterSite.Cell(p,true),new CraterSite.Cell(p.down(),false));
        var second=List.of(new CraterSite.Cell(p.down(),true),new CraterSite.Cell(p.east(),true));
        var merged=CraterSite.mergeBlastCells(p,first,second);
        c.assertTrue(merged.size()==3,"merged footprint must contain exactly the union");
        c.assertTrue(merged.stream().anyMatch(cell->cell.pos().equals(p.down())&&!cell.surface()),"old deepest cell must remain below surface");
        c.assertTrue(CraterSite.mergeBlastCells(p,first,List.of(new CraterSite.Cell(p.east(8),true))).isEmpty(),"unrelated blast merged");
        c.assertTrue(CraterSite.mergeBlastCells(p,first,List.of(new CraterSite.Cell(p.east(),true),new CraterSite.Cell(p.east(13),true))).isEmpty(),"out-of-bounds footprint merged");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "largeManualPit")
    public void surveyLargeBoundedPit(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(10);
        floor(c,pos,-5,5,-5,5);
        var who=companion(c,pos.north(5));
        try {
            for(int x=-5;x<=5;x++) for(int z=-5;z<=5;z++) for(int y=-5;y<=-1;y++)
                world.setBlockState(pos.add(x,y,z),(Math.abs(x)==5||Math.abs(z)==5||y==-5?Blocks.STONE:Blocks.AIR).getDefaultState(),18);
            var cells=PitSurvey.plan(who,world,pos.down(5));
            c.assertTrue(cells.size()==324,"expected 324 bounded cells, got "+cells.size());
            c.assertTrue(cells.stream().filter(CraterSite.Cell::surface).count()==81,"surface count");
            c.complete();
        } finally { who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craterMaterial")
    public void craterMaterialBudgetAndRaisedBankProtection(TestContext c) {
        c.assertTrue(CraterRepair.fillMaterial(true,3,1,1,2)==Items.DIRT,"surface not reserved for dirt");
        c.assertTrue(CraterRepair.fillMaterial(false,3,1,1,2)==Items.COBBLESTONE,"depth did not use stone");
        c.assertTrue(CraterRepair.fillMaterial(false,3,1,3,0)==Items.DIRT,"all-dirt option rejected");
        c.assertTrue(CraterRepair.fillMaterial(false,3,1,1,0)==null,"reserved surface dirt consumed below ground");
        c.assertTrue(CraterRepair.batchMaterial(false,1,0)==Items.DIRT,"partial dirt batch rejected");
        c.assertTrue(CraterRepair.batchMaterial(false,1,1)==Items.COBBLESTONE,"stone must be preferred at depth");
        c.assertTrue(CraterRepair.batchMaterial(true,0,10)==null,"stone used at the surface");
        var pos = base(c).up(10);
        var world = c.getWorld();
        var who = companion(c,pos);
        // Keep the fixture local; use a logical crater center 30 blocks west.
        var source = pos.east();
        var center = source.west(30);
        try {
            for (int x=-1;x<=1;x++) for (int z=-1;z<=1;z++) {
                var cell=source.add(x,0,z);
                world.setBlockState(cell.down(),Blocks.STONE.getDefaultState(),3);
                world.setBlockState(cell,Blocks.DIRT.getDefaultState(),3);
                world.setBlockState(cell.up(),Blocks.AIR.getDefaultState(),3);
            }
            c.assertFalse(CraterMaterialSearch.safe(who,world,center,source,Items.DIRT),"flat field would become a pit");
            world.setBlockState(source.east(),Blocks.AIR.getDefaultState(),3);
            c.assertTrue(CraterMaterialSearch.safe(who,world,center,source,Items.DIRT),"raised exposed bank rejected");
            c.assertFalse(CraterMaterialSearch.safe(who,world,source.west(4),source,Items.DIRT),"quarried near crater");
            world.setBlockState(source.up(),Blocks.OAK_LOG.getDefaultState(),3);
            c.assertFalse(CraterMaterialSearch.safe(who,world,center,source,Items.DIRT),"quarried under a structure or tree");
            c.complete();
        } finally { who.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "manualPit")
    public void manualPitOrderUsesLandscapingTierAndRewardsCompletion(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(10);
        floor(c,pos,-7,8,-7,7);
        var player=player(c,pos.north(2));
        var who=companion(c,pos);
        var top=pos.east().down();
        var bottom=top.down(2);
        var repair=who.tasks().find(CraterRepair.class);
        try {
            who.хозяин(player.getUuid());
            c.assertTrue(world.spawnEntity(who),"companion spawn");
            world.setBlockState(bottom,Blocks.STONE.getDefaultState(),3);
            // Natural walls surround a two-block-deep hole; no lower tunnel.
            for(var side:net.minecraft.util.math.Direction.Type.HORIZONTAL)
                world.setBlockState(bottom.up().offset(side),Blocks.STONE.getDefaultState(),3);
            world.setBlockState(top,Blocks.AIR.getDefaultState(),3);
            world.setBlockState(top.down(),Blocks.AIR.getDefaultState(),3);
            var cells=PitSurvey.plan(who,world,bottom);
            c.assertTrue(cells.size()==2 && cells.stream().anyMatch(cell->cell.surface()&&cell.pos().equals(top)),
                    "wrong basin footprint");
            c.assertTrue(PitSurvey.plan(who,world,pos.west().down()).isEmpty(),"flat ground accepted as a hole");
            c.assertFalse(net.donila.friend.wheel.Wheel.selectForScenario(player,net.donila.friend.wheel.Wheel.ЗАСЫПЬ_ЯМУ,bottom),"locked landscaping accepted");
            c.assertTrue(net.donila.friend.build.BuildSkills.completedRepair(who),"fixture first crater unlock");
            c.assertFalse(net.donila.friend.build.BuildSkills.buildings(who),"first tier permits blueprints");
            c.assertTrue(net.donila.friend.build.BuildSkills.placementTicks(who)==8,"wrong base cadence");
            net.donila.friend.skills.WorldSkills.под(player.getUuid());
            try { net.donila.friend.skills.OpenSkills.открыть("build","bricks"); }
            finally { net.donila.friend.skills.WorldSkills.назад(); }
            c.assertFalse(net.donila.friend.build.BuildSkills.buildings(who),"second tier permits blueprints");
            c.assertTrue(net.donila.friend.build.BuildSkills.placementTicks(who)==4,"speed upgrade not applied");
            int before;
            net.donila.friend.skills.WorldSkills.под(player.getUuid());
            try { before=net.donila.friend.skills.BranchPoints.очки("build"); }
            finally { net.donila.friend.skills.WorldSkills.назад(); }
            who.bag().setStack(0,new ItemStack(Items.DIRT));
            who.bag().setStack(1,new ItemStack(Items.COBBLESTONE));
            c.assertTrue(net.donila.friend.wheel.Wheel.selectForScenario(player,net.donila.friend.wheel.Wheel.ЗАСЫПЬ_ЯМУ,bottom),"manual order not accepted");
            c.assertTrue(repair.activeFor(who,player),"order not recorded");
            c.assertFalse(who.bubble().прозвучали().stream().anyMatch(line->"pit_accept".equals(line.место())),
                    "pit reported inspection before approach");
            var nbt=new net.minecraft.nbt.NbtCompound();
            repair.save(nbt);repair.load(nbt);
            c.assertTrue(repair.activeFor(who,player),"manual order lost after reload");
            repair.begin(who);
            for(int i=0;i<160&&!repair.done(who);i++){who.age++;repair.tick(who);}
            c.assertTrue(world.getBlockState(top).isOf(Blocks.DIRT)&&world.getBlockState(top.down()).isOf(Blocks.COBBLESTONE),"manual mixed fill failed: "+repair.doing()+"; top="+world.getBlockState(top)+" deep="+world.getBlockState(top.down())+"; position="+who.getPos()+"; reach="+FarmApproach.reachablePlacement(who,world,top.down()));
            c.assertFalse(repair.activeFor(who,player),"completed order not cleared");
            c.assertTrue(who.howMany(Items.DIRT)==0&&who.howMany(Items.COBBLESTONE)==0,"manual repair did not consume blocks");
            net.donila.friend.skills.WorldSkills.под(player.getUuid());
            try {
                c.assertTrue(net.donila.friend.skills.BranchPoints.очки("build")==before+1,"manual repair reward missing");
                net.donila.friend.skills.OpenSkills.открыть("build","iron_pickaxe");
            } finally { net.donila.friend.skills.WorldSkills.назад(); }
            c.assertTrue(net.donila.friend.build.BuildSkills.buildings(who),"third tier did not permit blueprints");
            c.assertFalse(net.donila.friend.build.BuildSkills.procurement(who),"third tier incorrectly enables procurement");
            c.assertFalse(net.donila.friend.build.BuildSkills.repairProcurement(who,true),"manual repair bypasses tier four");
            net.donila.friend.skills.WorldSkills.под(player.getUuid());
            try { net.donila.friend.skills.OpenSkills.открыть("build","chest"); }
            finally { net.donila.friend.skills.WorldSkills.назад(); }
            c.assertTrue(net.donila.friend.build.BuildSkills.procurement(who),"fourth tier did not enable procurement");
            c.assertTrue(net.donila.friend.build.BuildSkills.repairProcurement(who,true),"fourth tier did not enable repair procurement");
            who.bag().setStack(0,new ItemStack(Items.OAK_LOG,2));
            c.assertTrue(ConstructionRecipes.craft(who,world,Items.OAK_PLANKS),"actual plank recipe failed");
            c.assertTrue(who.howMany(Items.OAK_LOG)==1 && who.howMany(Items.OAK_PLANKS)==4,"plank recipe did not conserve ingredients");
            c.assertTrue(ConstructionRecipes.craft(who,world,Items.CRAFTING_TABLE),"table recipe failed");
            c.assertTrue(who.howMany(Items.OAK_PLANKS)==0 && who.howMany(Items.CRAFTING_TABLE)==1,"table recipe did not conserve ingredients");
            c.assertFalse(ConstructionRecipes.craft(who,world,Items.OAK_FENCE),"crafted fence without ingredients");
            c.assertTrue(who.stow(new ItemStack(Items.OAK_PLANKS,4)).isEmpty(),"fixture planks");
            c.assertTrue(who.stow(new ItemStack(Items.STICK,2)).isEmpty(),"fixture sticks");
            c.assertTrue(ConstructionRecipes.craft(who,world,Items.OAK_FENCE),"actual fence recipe failed");
            c.assertTrue(who.howMany(Items.OAK_PLANKS)==0 && who.howMany(Items.STICK)==0
                    && who.howMany(Items.OAK_FENCE)==3,"fence recipe did not conserve ingredients");
            repair.end(who);
            c.complete();
        } finally { who.discard();removePlayer(c,player); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 500, batchId = "craterRouteRepair")
    public void craterNavigationPillarBecomesPermanentFill(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(10);
        floor(c,pos,-5,5,-5,5);
        var player=player(c,pos.north(3));
        var top=pos.down();
        var bottom=top.down(2);
        world.setBlockState(bottom,Blocks.STONE.getDefaultState(),3);
        for (var side:net.minecraft.util.math.Direction.Type.HORIZONTAL)
            world.setBlockState(bottom.up().offset(side),Blocks.STONE.getDefaultState(),3);
        world.setBlockState(top,Blocks.AIR.getDefaultState(),3);
        world.setBlockState(top.down(),Blocks.AIR.getDefaultState(),3);
        var who=companion(c,bottom.up());
        var repair=who.tasks().find(CraterRepair.class);
        try {
            who.хозяин(player.getUuid());
            who.bag().setStack(0,new ItemStack(Items.DIRT));
            who.bag().setStack(1,new ItemStack(Items.COBBLESTONE));
            c.assertTrue(net.donila.friend.build.BuildSkills.completedRepair(who),"fixture unlock");
            c.assertTrue(repair.request(who,player,bottom),"pit order not accepted");
            c.assertTrue(repair.escapeCells(who,world).contains(top.down()),"escape footprint excludes feet");
            c.assertFalse(repair.escapeCells(who,world).contains(pos.north()),"escape can build outside repair");
            c.assertTrue(repair.routeFillMaterial(who,world,top.down())==Items.COBBLESTONE,"deep pillar wasted reserved dirt");
            c.assertTrue(repair.routeFillMaterial(who,world,top)==Items.DIRT,"surface pillar not dirt");
            // Exercise the same placement-credit/adoption paths used by the original walker.
            world.setBlockState(top.down(),Blocks.COBBLESTONE.getDefaultState(),3);
            who.постройка().положил(world,top.down());
            c.assertTrue(repair.adoptNavigationFill(who,world,top.down()),"temporary escape not adopted");
            c.assertFalse(who.постройка().блоки().contains(top.down()),"repair block still scheduled for demolition");
            c.assertFalse(repair.adoptNavigationFill(who,world,top.down()),"duplicate route credit");
            c.assertFalse(repair.creditNavigationFill(who,world,pos.north()),"outside block credited");
            var nbt=new net.minecraft.nbt.NbtCompound();
            repair.save(nbt);repair.load(nbt);
            c.assertTrue(repair.activeFor(who,player),"repair lost after save");
            c.assertTrue(repair.routeFillMaterial(who,world,top)==Items.DIRT,"remaining surface plan lost");
            c.complete();
        } finally { who.discard();removePlayer(c,player); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pitBesideHouse")
    public void manualPitBesideHouseWallAndOverhang(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(10);
        floor(c,pos,-8,8,-8,8);
        var player=player(c,pos.north(3));
        var who=companion(c,pos.north(2));
        var top=pos.down();
        var bottom=top.down(2);
        var adjacent=top.east();
        try {
            who.хозяин(player.getUuid());
            // Two columns: one exposed, one beneath a wooden overhang.
            for(var column:List.of(top,adjacent)) {
                world.setBlockState(column.down(2),Blocks.DIRT.getDefaultState(),3);
                world.setBlockState(column.down(),Blocks.AIR.getDefaultState(),3);
                world.setBlockState(column,Blocks.AIR.getDefaultState(),3);
                for(var dir:net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                    var side=column.offset(dir);
                    if(!side.equals(top)&&!side.equals(adjacent))
                        world.setBlockState(side.down(),Blocks.STONE.getDefaultState(),3);
                }
            }
            var wall=top.west();
            world.setBlockState(wall,Blocks.OAK_PLANKS.getDefaultState(),3);
            world.setBlockState(wall.down(),Blocks.OAK_PLANKS.getDefaultState(),3);
            world.setBlockState(wall.up(),Blocks.OAK_PLANKS.getDefaultState(),3);
            world.setBlockState(adjacent.up(),Blocks.OAK_PLANKS.getDefaultState(),3);
            var cells=PitSurvey.plan(who,world,bottom);
            c.assertTrue(cells.size()==4 && cells.stream().anyMatch(cell->cell.surface()&&cell.pos().equals(adjacent)),
                    "pit beside wooden wall / under overhang rejected: "+cells);
            c.assertFalse(cells.stream().anyMatch(cell->cell.pos().equals(wall)||cell.pos().equals(adjacent.up())),
                    "survey included house blocks");
            c.assertTrue(net.donila.friend.build.BuildSkills.completedRepair(who),"fixture unlock");
            var repair=who.tasks().find(CraterRepair.class);
            c.assertTrue(repair.request(who,player,bottom) && repair.activeFor(who,player),"manual request rejected beside house");
            c.assertFalse(who.bubble().прозвучали().stream().anyMatch(line->"pit_accept".equals(line.место())),
                    "pit acceptance spoke before physical inspection");
            // Fully roofed and open-side basins must not be accepted.
            world.setBlockState(top.up(),Blocks.OAK_PLANKS.getDefaultState(),3);
            c.assertTrue(PitSurvey.plan(who,world,bottom).isEmpty(),"fully roofed pit accepted");
            world.setBlockState(top.up(),Blocks.AIR.getDefaultState(),3);
            world.setBlockState(top.north().down(),Blocks.AIR.getDefaultState(),3);
            c.assertTrue(PitSurvey.plan(who,world,bottom).isEmpty(),"open tunnel accepted");
            c.complete();
        } finally { who.discard();removePlayer(c,player); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "homeCraterRepair")
    public void homeBlastRemembersFloorAndGroundWithOriginalState(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(10);
        floor(c,pos,-5,5,-5,5);
        var player=player(c,pos.north(3));
        var who=companion(c,pos.north(2));
        var top=pos.down();
        var deep=top.down();
        var plank=top.east();
        var roof=pos.up(2);
        try {
            who.хозяин(player.getUuid());
            who.дом().поставить(new net.donila.friend.home.HomeMemory.Дом(pos.getX(),pos.getZ(),pos.getY(),pos.getY()+3,
                    new float[]{pos.getX()-5,pos.getX()+5,pos.getX()+5,pos.getX()-5},
                    new float[]{pos.getZ()-5,pos.getZ()-5,pos.getZ()+5,pos.getZ()+5},
                    net.donila.friend.home.HomeGuess.Ступень.ДОМ,1.0,true,world.getTime(),player.getUuid()));
            c.assertTrue(net.donila.friend.build.BuildSkills.completedRepair(who),"fixture unlock");
            world.setBlockState(top,Blocks.DIRT.getDefaultState(),3);
            world.setBlockState(deep,Blocks.DIRT.getDefaultState(),3);
            world.setBlockState(plank,Blocks.OAK_PLANKS.getDefaultState(),3);
            world.setBlockState(roof,Blocks.OAK_PLANKS.getDefaultState(),3);
            var before=HomeDamage.capture(who,world,top,List.of(top,deep,plank));
            c.assertTrue(before.size()==3 && before.stream().anyMatch(cell->cell.structure()&&cell.pos().equals(plank)),"home floor not remembered");
            world.setBlockState(top,Blocks.AIR.getDefaultState(),3);
            world.setBlockState(deep,Blocks.AIR.getDefaultState(),3);
            world.setBlockState(plank,Blocks.AIR.getDefaultState(),3);
            var repair=who.tasks().find(CraterRepair.class);
            c.assertTrue(repair.rememberHome(who,world,top,before) && repair.activeFor(who,player),"home repair did not auto accept");
            var tag=new net.minecraft.nbt.NbtCompound();
            repair.save(tag);repair.load(tag);
            var restored=CraterSite.read(tag.getCompound("CraterRepairV1"));
            c.assertTrue(restored!=null && restored.homeRepair && restored.cells.stream().anyMatch(cell->cell.structure()&&cell.original().isOf(Blocks.OAK_PLANKS)),"original state lost in save");
            c.assertFalse(repair.routeFillMaterial(who,world,plank)!=null,"navigation can replace original floor with dirt");
            var exact=restored.cells.stream().filter(CraterSite.Cell::structure).findFirst().orElseThrow();
            c.assertFalse(CraterRepair.placeStructure(who,world,exact),"repaired without a real item");
            who.bag().setStack(0,new ItemStack(Items.OAK_PLANKS,2));
            c.assertTrue(CraterRepair.placeStructure(who,world,exact),"physical placement of original floor failed");
            c.assertTrue(world.getBlockState(plank).equals(exact.original()) && who.howMany(Items.OAK_PLANKS)==1,"incorrect floor or material consumption");
            c.assertFalse(CraterRepair.placeStructure(who,world,exact),"overwrote repaired floor");
            c.assertTrue(who.howMany(Items.OAK_PLANKS)==1,"consumed item without placement");
            c.complete();
        } finally { who.discard();removePlayer(c,player); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "homeRepairFallback")
    public void homeRepairUsesPlanksForMissingDecorativeWall(TestContext c) {
        var world=c.getWorld();var pos=base(c).up(10);
        floor(c,pos,-5,5,-5,5);
        var player=player(c,pos.north(3));var who=companion(c,pos.north(2));
        var wall=pos.north().up();
        try{
            who.хозяин(player.getUuid());
            who.дом().поставить(new net.donila.friend.home.HomeMemory.Дом(pos.getX(),pos.getZ(),pos.getY(),pos.getY()+4,
                    new float[]{pos.getX()-5,pos.getX()+5,pos.getX()+5,pos.getX()-5},
                    new float[]{pos.getZ()-5,pos.getZ()-5,pos.getZ()+5,pos.getZ()+5},
                    net.donila.friend.home.HomeGuess.Ступень.ДОМ,1.0,true,world.getTime(),player.getUuid()));
            world.setBlockState(wall,Blocks.CHISELED_STONE_BRICKS.getDefaultState(),3);
            var before=HomeDamage.capture(who,world,wall,List.of(wall));
            c.assertTrue(before.size()==1&&before.getFirst().structure(),"unmarked decorative wall not captured");
            var cell=before.getFirst();
            world.setBlockState(wall,Blocks.AIR.getDefaultState(),3);
            who.bag().setStack(0,new ItemStack(Items.BIRCH_PLANKS,3));
            c.assertTrue(CraterRepair.fallbackInBag(who,world,cell)==Items.BIRCH_PLANKS,"available planks not selected");
            c.assertFalse(CraterRepair.placeStructure(who,world,cell,Items.DIRT),"dirt accepted as wall substitute");
            c.assertTrue(CraterRepair.placeStructure(who,world,cell,Items.BIRCH_PLANKS),"plank fallback failed");
            c.assertTrue(world.getBlockState(wall).isOf(Blocks.BIRCH_PLANKS)&&who.howMany(Items.BIRCH_PLANKS)==2,"fallback did not consume real plank");
            c.assertFalse(CraterRepair.placeStructure(who,world,cell,Items.BIRCH_PLANKS),"fallback overwrote repaired wall");
            c.complete();
        }finally{who.discard();removePlayer(c,player);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "homeRepairBlockedTerrain")
    public void homeRepairContinuesDespiteBlockedTerrain(TestContext c) {
        var world=c.getWorld();var pos=base(c).up(10);
        floor(c,pos,-5,5,-5,5);
        var player=player(c,pos.north(3));var who=companion(c,pos.north(2));
        var wall=pos.north().up();var blocked=pos.south().down();
        try{
            who.хозяин(player.getUuid());
            who.дом().поставить(new net.donila.friend.home.HomeMemory.Дом(pos.getX(),pos.getZ(),pos.getY(),pos.getY()+4,
                    new float[]{pos.getX()-5,pos.getX()+5,pos.getX()+5,pos.getX()-5},
                    new float[]{pos.getZ()-5,pos.getZ()-5,pos.getZ()+5,pos.getZ()+5},
                    net.donila.friend.home.HomeGuess.Ступень.ДОМ,1.0,true,world.getTime(),player.getUuid()));
            c.assertTrue(net.donila.friend.build.BuildSkills.completedRepair(who),"fixture unlock");
            world.setBlockState(blocked,Blocks.WATER.getDefaultState(),3);
            world.setBlockState(wall,Blocks.AIR.getDefaultState(),3);
            who.bag().setStack(0,new ItemStack(Items.BIRCH_PLANKS,3));
            var repair=who.tasks().find(CraterRepair.class);
            c.assertTrue(repair.rememberHome(who,world,wall,List.of(new CraterSite.Cell(blocked,true),
                    new CraterSite.Cell(wall,false,Blocks.CHISELED_STONE_BRICKS.getDefaultState()))),"repair not remembered");
            repair.begin(who);
            for(int i=0;i<20&&!repair.done(who)&&!repair.doing().equals("восстанавливает дом");i++){who.age++;repair.tick(who);}
            c.assertTrue(repair.doing().equals("восстанавливает дом")&&!repair.done(who),"blocked ground prevented wall repair");
            repair.end(who);
            var nbt=new net.minecraft.nbt.NbtCompound();repair.save(nbt);
            var saved=CraterSite.read(nbt.getCompound("CraterRepairV1"));
            c.assertTrue(saved!=null&&saved.cells.size()==2,"unfinished terrain or wall forgotten");
            c.complete();
        }finally{who.discard();removePlayer(c,player);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pitUnderHouse")
    public void manualPitBelowRoofAndBedNeverFillsRoom(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(10);
        floor(c,pos,-5,5,-5,5);
        var player=player(c,pos.north(3));
        var who=companion(c,pos.north(2));
        var top=pos.down();
        var adjacent=top.east();
        var bottom=top.down(2);
        try {
            who.хозяин(player.getUuid());
            who.дом().поставить(new net.donila.friend.home.HomeMemory.Дом(pos.getX(),pos.getZ(),pos.getY(),pos.getY()+4,
                    new float[]{pos.getX()-5,pos.getX()+5,pos.getX()+5,pos.getX()-5},
                    new float[]{pos.getZ()-5,pos.getZ()-5,pos.getZ()+5,pos.getZ()+5},
                    net.donila.friend.home.HomeGuess.Ступень.ДОМ,1.0,true,world.getTime(),player.getUuid()));
            for(int x=-4;x<=4;x++) for(int z=-4;z<=4;z++) {
                world.setBlockState(pos.add(x,3,z),Blocks.OAK_PLANKS.getDefaultState(),3);
                if(Math.abs(x)==4 || Math.abs(z)==4) for(int y=0;y<3;y++)
                    world.setBlockState(pos.add(x,y,z),Blocks.OAK_PLANKS.getDefaultState(),3);
            }
            for(var column:List.of(top,adjacent)) {
                world.setBlockState(column.down(2),Blocks.DIRT.getDefaultState(),3);
                net.donila.friend.home.Placed.of(world).отметить(column.down(2));
                world.setBlockState(column.down(),Blocks.AIR.getDefaultState(),3);
                world.setBlockState(column,Blocks.AIR.getDefaultState(),3);
                for(var dir:net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                    var side=column.offset(dir);
                    if(!side.equals(top)&&!side.equals(adjacent))
                        world.setBlockState(side.down(),Blocks.STONE.getDefaultState(),3);
                }
            }
            // An overhang on the second column, while the first is the selected opening.
            world.setBlockState(adjacent.up(),Blocks.OAK_PLANKS.getDefaultState(),3);
            var cells=PitSurvey.plan(who,world,bottom);
            c.assertTrue(cells.size()==4 && cells.stream().anyMatch(cell->cell.pos().equals(adjacent)),
                    "covered cavity beside marked dirt refused: "+cells);
            c.assertFalse(cells.stream().anyMatch(cell->cell.pos().getY()>=pos.getY()),"manual plan filled living space");
            c.assertTrue(PitSurvey.plan(who,world,pos.west().down()).isEmpty(),"ordinary house floor accepted as a pit");
            c.complete();
        } finally { who.discard();removePlayer(c,player); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pocketEscapePolicy")
    public void exhaustivePocketAndLeafWhitelist(TestContext c) {
        var route = new net.donila.friend.move.Route(List.of(), false, 2, true, 0);
        c.assertTrue(route.tinyPocket(), "two-cell exhausted pocket ignored");
        c.assertFalse(new net.donila.friend.move.Route(List.of(), false, 2, false, 0).tinyPocket(), "timeout treated as confinement");
        c.assertFalse(new net.donila.friend.move.Route(List.of(), false, 2, true, 1).tinyPocket(), "clipped search treated as confinement");
        c.assertFalse(new net.donila.friend.move.Route(List.of(), false, 64, true, 0).tinyPocket(), "open area treated as confinement");
        var cell = new BlockPos(0, 0, 0);
        var dig = new net.donila.friend.move.Moves.Digging(true, ItemStack.EMPTY, 1, 1)
                .only(net.donila.friend.move.Moves.Only.LEAVES).own(java.util.Set.of(cell));
        c.assertTrue(dig.lets(cell, Blocks.OAK_LEAVES.getDefaultState()), "local leaves denied");
        c.assertFalse(dig.lets(cell.east(), Blocks.OAK_LEAVES.getDefaultState()), "distant leaves allowed");
        c.assertFalse(dig.lets(cell, Blocks.OAK_FENCE.getDefaultState()), "fence allowed");
        c.assertFalse(dig.lets(cell, Blocks.OAK_PLANKS.getDefaultState()), "house allowed");
        c.assertFalse(dig.чужое(java.util.Set.of(cell)).lets(cell, Blocks.OAK_LEAVES.getDefaultState()), "protected leaf allowed");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "repairSpeechAudio")
    public void repairDialoguesResolveToOriginalAudibleVoiceBanks(TestContext c) {
        var ids=List.of("idle_animal_baby","idle_animal_tame","idle_animal_near","idle_thought","idle_crop_ripe","idle_crop_growing","garden_repair_hoe","garden_repair_seed","crater_offer","crater_missing","crater_done","pit_accept","pit_refuse","pit_done","pit_busy","pit_changed","pit_need_dirt","pit_need_deep","pit_need_both","pit_rain_wait","home_repair_start","home_repair_done","home_repair_missing");
        for(String id:ids) {
            var phrases=net.donila.friend.talk.Lines.все(net.donila.friend.McFriend.id(id));
            c.assertFalse(phrases.isEmpty(),"missing repair speech: "+id);
            for(var phrase:phrases) for(var piece:phrase.куски()) {
                c.assertTrue(net.donila.friend.talk.Sounds.знаю(piece.голос()),"unknown voice: "+id);
                c.assertTrue(net.donila.friend.talk.Sounds.audible(piece.голос()),"empty voice bank: "+id);
            }
        }
        var done=net.donila.friend.talk.Lines.все(net.donila.friend.McFriend.id("home_repair_done"));
        c.assertTrue(done.stream().allMatch(f->f.куски().stream().allMatch(k->"радость".equals(k.голос())&&k.взгляд()==9)),"completion lost happy tone");
        var need=net.donila.friend.talk.Lines.все(net.donila.friend.McFriend.id("pit_need_dirt"));
        c.assertTrue(need.stream().anyMatch(f->f.куски().stream().anyMatch(k->"вопрос".equals(k.голос())&&k.взгляд()==8)),"request lost question tone");
        c.assertTrue(net.donila.friend.talk.Sounds.pitch("спокойно")==1.0f && net.donila.friend.talk.Sounds.pitch("ворчит")==1.0f,"recorded voice pitch changed");
        c.assertTrue(net.donila.friend.talk.Sounds.pitch("радость")>1.0f && net.donila.friend.talk.Sounds.pitch("злой")<1.0f,"fallback intonation missing");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenRest")
    public void emptyGardenWaitsSixAndHalfMinutesBeforeNextSurvey(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(10);
        floor(c,pos,-12,12,-12,12);
        var player=player(c,pos.north(2));
        var who=companion(c,pos);
        var garden=who.tasks().find(Земледелие.class);
        float rain=world.getRainGradient(1);
        try {
            who.хозяин(player.getUuid());
            world.setRainGradient(0);
            var bed=pos.east().down();
            world.setBlockState(bed,Blocks.FARMLAND.getDefaultState(),3);
            world.setBlockState(bed.up(),Blocks.WHEAT.getDefaultState(),3);
            long now=world.getTime();
            c.assertFalse(garden.claims(who),"unripe garden claimed");
            c.assertFalse(garden.surveyAllowed(now+7799),"garden rest ended early");
            c.assertTrue(garden.surveyAllowed(now+7800),"garden rest never expired");
            world.setBlockState(bed.up(),Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE,7),3);
            c.assertFalse(garden.claims(who),"garden immediately revisited during rest");
            // A visible empty bed is not a full harvest survey.
            who.bag().setStack(0,new ItemStack(Items.CARROT,2));
            world.setBlockState(bed.up(),Blocks.AIR.getDefaultState(),3);
            var neighbor=bed.south();
            world.setBlockState(neighbor,Blocks.FARMLAND.getDefaultState(),3);
            world.setBlockState(neighbor.up(),Blocks.CARROTS.getDefaultState(),3);
            c.assertTrue(garden.claims(who),"visible empty bed ignored during survey rest");
            garden.begin(who);
            for(int i=0;i<30 && world.getBlockState(bed.up()).isAir();i++){who.age++;garden.tick(who);}
            c.assertTrue(world.getBlockState(bed.up()).isOf(Blocks.CARROTS),"local empty bed was not planted");
            c.assertTrue(who.howMany(Items.CARROT)==1,"local planting consumed incorrect amount");
            garden.end(who);
            c.assertFalse(garden.surveyAllowed(now+7799),"local planting cancelled full survey rest");
            c.assertTrue(garden.surveyAllowed(now+7800),"local planting extended full survey rest");
            c.complete();
        } finally {world.setRainGradient(rain);who.discard();removePlayer(c,player);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenRain")
    public void rainInterruptsGardenAndPreventsRestartUnderRoof(TestContext c) {
        var world = c.getWorld();
        var pos = base(c).up(10);
        floor(c,pos,-3,4,-3,3);
        var player = player(c,pos.north(2));
        var who = companion(c,pos);
        float previousRain = world.getRainGradient(1.0f);
        var field = pos.east().down();
        var crop = field.up();
        var damaged = pos.west().down();
        var garden = who.tasks().find(Земледелие.class);
        var repair = who.tasks().find(GardenRepair.class);
        var hide = who.tasks().find(Hide.class);
        try {
            who.хозяин(player.getUuid());
            who.age = 200;
            world.setRainGradient(0);
            world.setBlockState(field,Blocks.FARMLAND.getDefaultState(),3);
            world.setBlockState(crop,Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE,7),3);
            world.setBlockState(damaged,Blocks.FARMLAND.getDefaultState(),3);
            repair.beforeLanding(world,damaged);
            world.setBlockState(damaged,Blocks.DIRT.getDefaultState(),3);
            repair.afterLanding(world,damaged);
            c.assertTrue(garden.claims(who) && repair.claims(who),"dry work not available");
            garden.begin(who);
            repair.begin(who);
            world.setRainGradient(1);
            c.assertTrue(net.donila.friend.perception.Weather.rainInArea(who),"rain fixture is not rainy");
            c.assertTrue(hide.rank(who)>garden.rank(who) && hide.rank(who)>repair.rank(who),"shelter not prioritized");
            c.assertTrue(garden.done(who) && repair.done(who),"rain did not interrupt work");
            for(int i=0;i<20;i++){who.age++;garden.tick(who);repair.tick(who);}
            c.assertTrue(world.getBlockState(crop).isOf(Blocks.WHEAT) && world.getBlockState(damaged).isOf(Blocks.DIRT),"wet work changed blocks");
            garden.end(who);repair.end(who);
            c.assertFalse(garden.claims(who) || repair.claims(who),"wet work restarted");
            // A real roof shields the companion but must not reset his aversion.
            world.setBlockState(pos.up(3),Blocks.OAK_PLANKS.getDefaultState(),3);
            c.assertFalse(world.hasRain(pos.up()),"roof does not shelter fixture");
            c.assertTrue(net.donila.friend.perception.Weather.rainInArea(who),"roof hid surrounding rain");
            c.assertFalse(garden.claims(who) || repair.claims(who),"left shelter for garden work");
            c.assertFalse(who.tasks().find(Животноводство.class).claims(who),"herd allowed during rain");
            world.setRainGradient(0);
            c.assertTrue(garden.claims(who) && repair.claims(who),"dry work did not resume or repair memory lost");
            c.assertTrue(hide.rank(who)<repair.rank(who),"rain priority remained after clearing");
            c.complete();
        } finally {
            world.setRainGradient(previousRain);
            who.discard();removePlayer(c,player);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenPhysicalDetour")
    public void gardenPursuesGroundDropsThenPrefersSameCrop(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-3,9,-3,3);
        var world=c.getWorld();
        var p=player(c,pos);
        var who=companion(c,pos);
        var field=pos.east().down();
        var crop=field.up();
        try {
            who.хозяин(p.getUuid());
            who.age=200;
            world.setBlockState(field,Blocks.FARMLAND.getDefaultState());
            world.setBlockState(crop,Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE,7));
            who.bag().setStack(0,new ItemStack(Items.BEETROOT_SEEDS,2));
            who.bag().setStack(1,new ItemStack(Items.WHEAT_SEEDS,2));
            var garden=who.tasks().find(Земледелие.class);
            garden.begin(who);
            for(int i=0;i<30 && !world.getBlockState(crop).isAir();i++) {who.age++;garden.tick(who);}
            c.assertTrue(world.getBlockState(crop).isAir() && who.howMany(Items.WHEAT)==0,"crop not physically harvested");
            var loot=world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                    new net.minecraft.util.math.Box(crop).expand(1),e -> true);
            var wheat=loot.stream().filter(e -> e.getStack().isOf(Items.WHEAT)).findFirst().orElseThrow();
            var far=pos.east(4);
            wheat.refreshPositionAndAngles(far.getX()+0.5,far.getY(),far.getZ()+0.5,0,0);
            for(var item:loot){item.setPickupDelay(0);item.setVelocity(0,0,0);}
            who.age+=5;garden.tick(who);
            c.assertTrue(wheat.isAlive() && who.цельХода()!=null && garden.doing().contains("подбирает"),"garden did not physically pursue dropped crop");
            who.refreshPositionAndAngles(far.getX()+0.5,far.getY(),far.getZ()+0.5,0,0);
            who.age++;garden.tick(who);
            c.assertFalse(wheat.isAlive(),"garden did not collect on arrival");
            c.assertTrue(who.howMany(Items.WHEAT)==1,"crop lost or duplicated");
            garden.end(who);
            // Retained bed preference should survive a temporary interruption.
            who.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
            c.waitAndRun(90,()->{
                try {
                    garden.begin(who);
                    for(int i=0;i<30 && world.getBlockState(crop).isAir();i++){who.age++;garden.tick(who);}
                    c.assertTrue(world.getBlockState(crop).isOf(Blocks.WHEAT),"harvested bed was not replanted with original crop");
                    c.assertTrue(who.howMany(Items.BEETROOT_SEEDS)==2,"wrong seeds consumed");
                    garden.end(who);
                    c.complete();
                } finally {loot.forEach(e->{if(e.isAlive())e.discard();});who.discard();removePlayer(c,p);}
            });
        } catch(RuntimeException | AssertionError failure){who.discard();removePlayer(c,p);throw failure;}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenFarmlandFooting")
    public void gardenPickupCanRouteOnDensePartialHeightFarmland(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-3,8,-3,3);
        var world=c.getWorld();
        for(int x=-3;x<=8;x++)for(int z=-3;z<=3;z++)
            world.setBlockState(pos.add(x,-1,z),Blocks.FARMLAND.getDefaultState(),18);
        var who=companion(c,pos);
        var field=pos.down();
        var near=FarmApproach.standingPosition(world,field);
        c.assertTrue(Math.abs(near.y-(field.getY()+15.0/16.0))<0.00001,"approach ignored farmland height");
        who.refreshPositionAndAngles(near.x,near.y,near.z,0,0);
        var far=FarmApproach.standingPosition(world,field.east(4));
        var drop=new net.minecraft.entity.ItemEntity(world,far.x,far.y+0.03,far.z,new ItemStack(Items.WHEAT,2));
        var pickup=new NearbyDropPickup(item->item==drop);
        try {
            drop.setVelocity(0,0,0);
            drop.setPickupDelay(0);
            c.assertTrue(world.spawnEntity(drop),"drop spawn");
            c.assertTrue(pickup.tick(who,world,()->{}) && who.цельХода()!=null && drop.isAlive(),
                    "partial-height field blocked physical pickup");
            who.refreshPositionAndAngles(far.x,far.y,far.z,0,0);
            who.age++;
            pickup.tick(who,world,()->{});
            c.assertTrue(!drop.isAlive() && who.howMany(Items.WHEAT)==2,"farmland pickup did not finish");
            c.complete();
        } finally {pickup.clear(who);if(drop.isAlive())drop.discard();who.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bagAccessKey")
    public void dedicatedBagKeyRejectsOtherPlayerAndOpensForOwner(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-2,2,-2,2);
        var who=companion(c,pos);
        var owner=player(c,pos.west());
        var stranger=player(c,pos.east());
        try {
            who.хозяин(owner.getUuid());
            c.assertTrue(c.getWorld().spawnEntity(who),"companion spawn");
            var request=new net.donila.friend.net.BagOpen(who.getId());
            net.donila.friend.net.BagOpen.receive(request,stranger);
            c.assertFalse(stranger.currentScreenHandler instanceof net.donila.friend.entity.BoryaBag,"stranger opened bag");
            net.donila.friend.net.BagOpen.receive(request,owner);
            c.assertTrue(owner.currentScreenHandler instanceof net.donila.friend.entity.BoryaBag,"owner could not open bag");
            owner.closeHandledScreen();
            net.donila.friend.net.RequestGuard.forget(owner);
            owner.refreshPositionAndAngles(pos.getX()+20.5,pos.getY(),pos.getZ()+0.5,0,0);
            net.donila.friend.net.BagOpen.receive(request,owner);
            c.assertFalse(owner.currentScreenHandler instanceof net.donila.friend.entity.BoryaBag,"remote key opened bag");
            c.complete();
        } finally {who.discard();removePlayer(c,stranger);removePlayer(c,owner);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenLootPersistence")
    public void gardenOverflowRetriesBagAfterSaveWithoutDropping(TestContext c) {
        var pos = base(c).up(5);
        var who = companion(c,pos);
        for (int i = 0; i < 27; i++) who.bag().setStack(i,new ItemStack(Items.COBBLESTONE,64));
        var pending = who.снаряжение().returns();
        var entry = pending.acceptGardenLoot(new ItemStack(Items.WHEAT,3),who.age);
        c.assertTrue(entry!=null,"garden reservation failed");
        pending.stowReserved(who,entry);
        c.assertTrue(pending.contains(entry),"full bag discarded harvest remainder");
        var saved = new net.minecraft.nbt.NbtCompound();
        who.writeCustomDataToNbt(saved);
        var loaded = companion(c,pos);
        loaded.readCustomDataFromNbt(saved);
        var queue = loaded.снаряжение().returns();
        c.assertTrue(queue.snapshot().size()==1,"garden reservation lost on save");
        loaded.age=0;
        var area = new net.minecraft.util.math.Box(pos).expand(3);
        int before=c.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class,area,e -> true).size();
        queue.tick(loaded);
        c.assertTrue(queue.snapshot().size()==1 && loaded.howMany(Items.WHEAT)==0,"full bag released reserved harvest");
        loaded.bag().setStack(0,ItemStack.EMPTY);
        queue.tick(loaded);
        c.assertTrue(queue.snapshot().isEmpty() && loaded.howMany(Items.WHEAT)==3,"reserved harvest not restored to bag");
        c.assertTrue(c.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class,area,e -> true).size()==before,
                "reserved harvest dropped on ground");
        loaded.discard(); who.discard();
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "gardenReach")
    public void gardenCannotWorkRemotelyOrThroughWall(TestContext c) {
        var pos = base(c).up(5);
        floor(c,pos,-1,7,-2,2);
        var world = c.getWorld();
        var who = companion(c,pos);
        var field = pos.east(5).down();
        world.setBlockState(field, Blocks.FARMLAND.getDefaultState());
        var crop = field.up();
        var wheat = Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE,7);
        world.setBlockState(crop,wheat);
        c.assertFalse(BehaviorMining.harvestCrop(who,world,crop,wheat),"remote harvest");
        c.assertTrue(world.getBlockState(crop).equals(wheat),"remote harvest changed crop");
        who.refreshPositionAndAngles(crop.getX()-1.5,crop.getY(),crop.getZ()+0.5,0,0);
        world.setBlockState(crop.west(),Blocks.STONE.getDefaultState());
        world.setBlockState(crop.west().up(),Blocks.STONE.getDefaultState());
        c.assertFalse(BehaviorMining.harvestCrop(who,world,crop,wheat),"harvest through solid wall");
        world.setBlockState(crop,Blocks.AIR.getDefaultState());
        who.bag().setStack(0,new ItemStack(Items.WHEAT_SEEDS,2));
        c.assertFalse(Земледелие.посадить(world,who,field,0,true),"plant through solid wall");
        c.assertTrue(who.bag().getStack(0).getCount()==2,"blocked planting consumed seed");
        world.setBlockState(crop.west(),Blocks.AIR.getDefaultState());
        world.setBlockState(crop.west().up(),Blocks.AIR.getDefaultState());
        c.assertTrue(Земледелие.посадить(world,who,field,0,true),"reachable planting refused");
        who.discard();
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "herdReach")
    public void herdCannotFeedRemotelyOrThroughWall(TestContext c) {
        var pos = base(c).up(5);
        floor(c,pos,-1,7,-2,2);
        var world = c.getWorld();
        var who = companion(c,pos);
        var first = EntityType.COW.create(world);
        var second = EntityType.COW.create(world);
        c.assertTrue(first!=null && second!=null,"cow creation");
        first.refreshPositionAndAngles(pos.getX()+5.5,pos.getY(),pos.getZ()+0.5,0,0);
        second.refreshPositionAndAngles(pos.getX()+5.5,pos.getY(),pos.getZ()+1.5,0,0);
        first.setBreedingAge(0); second.setBreedingAge(0);
        who.bag().setStack(0,new ItemStack(Items.WHEAT,2));
        var pair = AnimalPairFeeding.find(who,List.of(first,second));
        c.assertTrue(pair!=null,"pair selection");
        c.assertFalse(AnimalPairFeeding.feed(who,pair,null),"remote feeding");
        who.refreshPositionAndAngles(pos.getX()+3.5,pos.getY(),pos.getZ()+0.5,0,0);
        for(int z=0;z<=1;z++) for(int y=0;y<=1;y++)
            world.setBlockState(pos.add(4,y,z),Blocks.STONE.getDefaultState());
        c.assertFalse(AnimalPairFeeding.feed(who,pair,null),"feeding through wall");
        c.assertTrue(who.bag().getStack(0).getCount()==2 && !first.isInLove() && !second.isInLove(),"blocked feed changed resources");
        for(int z=0;z<=1;z++) for(int y=0;y<=1;y++)
            world.setBlockState(pos.add(4,y,z),Blocks.AIR.getDefaultState());
        c.assertTrue(AnimalPairFeeding.feed(who,pair,null),"reachable pair refused");
        first.discard(); second.discard(); who.discard();
        c.complete();
    }


    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "commonOreTags")
    public void commonTaggedOreIsRecognizedWithoutMixingVeins(TestContext c) {
        var world = c.getWorld();
        var pos = base(c).up(5);
        var fixture = TestLootFixture.ORE.getDefaultState();
        var quartz = Blocks.NETHER_QUARTZ_ORE.getDefaultState();
        c.assertTrue(ПодЗемлёй.руда(Blocks.COPPER_ORE.getDefaultState()) == ПодЗемлёй.Руда.МЕДЬ,
                "copper not recognized");
        c.assertTrue(ПодЗемлёй.руда(fixture) == ПодЗемлёй.Руда.ДРУГАЯ,
                "tagged external ore not recognized");
        c.assertTrue(ПодЗемлёй.руда(quartz) == ПодЗемлёй.Руда.ДРУГАЯ, "additional tag not recognized");
        c.assertTrue(ПодЗемлёй.руда(Blocks.STONE.getDefaultState()) == null, "stone considered ore");
        world.setBlockState(pos, fixture);
        world.setBlockState(pos.east(), quartz);
        world.setBlockState(pos.north(), fixture);
        var vein = ПодЗемлёй.жила(world, pos, ПодЗемлёй.Руда.ДРУГАЯ);
        c.assertTrue(vein.contains(pos) && vein.contains(pos.north()) && !vein.contains(pos.east()),
                "generic ore vein mixed distinct blocks");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "oreQuotaMigration")
    public void originalOreQuotaColumnsSurviveAdditionalOreCategories(TestContext c) {
        var trip = new СвояШахта.Поход();
        java.util.Arrays.fill(trip.добыто, 5);
        int[] old = new int[21];
        old[0] = 1;
        old[7] = 2;
        old[20] = 3;
        СвояШахта.restoreOreKinds(trip, old);
        int width = СвояШахта.ВИДОВ;
        c.assertTrue(trip.виды[0] == 1 && trip.виды[width] == 2 && trip.виды[2 * width + 6] == 3,
                "old tier indices shifted");
        c.assertTrue(trip.виды[7] == 0 && trip.виды[8] == 0, "new kinds not zero");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "oreLootOrigin")
    public void exactOreLootWithoutItemTagRemainsDeliverable(TestContext c) {
        var who = companion(c, base(c).up(5));
        var pending = who.снаряжение().returns();
        var entry = pending.acceptOreLoot(new ItemStack(Items.AMETHYST_SHARD, 2), who.age);
        c.assertTrue(entry != null, "ore loot reservation");
        pending.stowReserved(who, entry);
        c.assertTrue(who.кирка().своя(who, Items.AMETHYST_SHARD) == 2,
                "exact loot lost provenance without item tag");
        c.assertTrue(РудаВСундук.нести(who).getOrDefault(Items.AMETHYST_SHARD, 0) == 2,
                "untagged actual ore drop not deliverable to storage");
        who.discard();
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 400, batchId = "acceptancePerformance")
    public void sampleNavigationAndServerTicksWithOneTwoFourCompanions(TestContext c) {
        var pos=base(c).up(10);
        floor(c,pos,-3,10,-3,3);
        sample(c,pos,1,1);
        sample(c,pos,2,111);
        sample(c,pos,4,221);
        c.runAtTick(330,c::complete);
    }

    private static void sample(TestContext c,BlockPos pos,int count,int startTick) {
        var entities=new ArrayList<BoryaEntity>();
        var requests=new ArrayList<Thinker>();
        var samples=new double[80];
        long[] started={0},cpu={0},gc={0},heap={0};
        int[] peaks={0,0,0};
        Thinker.Diagnostics[] before={null};
        c.runAtTick(startTick,()->{
            before[0]=Thinker.diagnostics();
            started[0]=System.nanoTime();cpu[0]=cpuNanos();gc[0]=gcCount();heap[0]=heapUsed();
            for(int i=0;i<count;i++){
                var from=pos.add(0,0,i-2);
                var who=companion(c,from);
                c.assertTrue(c.getWorld().spawnEntity(who),"profile companion spawn");
                entities.add(who);
                requests.add(Thinker.start(c.getWorld(),from,from.east(8),who.body(),0,false));
            }
        });
        for(int i=0;i<samples.length;i++){
            int index=i;
            c.runAtTick(startTick+i+1,()->{
                samples[index]=TickMeter.lastTickMillis();
                var d=Thinker.diagnostics();
                peaks[0]=Math.max(peaks[0],d.captures());
                peaks[1]=Math.max(peaks[1],d.queued());
                peaks[2]=Math.max(peaks[2],d.running());
                c.assertTrue(d.captures()<=4 && d.queued()<=2 && d.running()<=4,"navigation queue budget exceeded");
            });
        }
        c.runAtTick(startTick+100,()->{
            try {
                var after=Thinker.diagnostics();
                long elapsed=System.nanoTime()-started[0];
                int ready=0,reached=0,deferred=0,visited=0;
                double workerMs=0;
                for(var t:requests){
                    if(t.ready())ready++;
                    if(t.deferred())deferred++;
                    if(t.answer().reached())reached++;
                    visited+=t.answer().visited();workerMs+=t.spent();
                }
                Arrays.sort(samples);
                double mean=Arrays.stream(samples).average().orElseThrow();
                c.assertTrue(Double.isFinite(mean) && mean>=0 && samples[79]>0,"invalid tick samples");
                c.assertTrue(ready>0 && reached>0,"no route completed during synthetic sample");
                McFriend.LOGGER.info("PERF fixture companions={} samples={} meanMSPT={} p95MSPT={} maxMSPT={} wallMs={} processCpuMs={} heapBeforeBytes={} heapAfterBytes={} gcDelta={} capturesPeak={} queuePeak={} workersPeak={} ready={} reached={} deferred={} routeNodes={} routeWorkerMs={} globalCompletedDelta={} globalNodesDelta={} globalWorkMs={}",
                    count,samples.length,mean,samples[75],samples[79],elapsed/1e6,(cpuNanos()-cpu[0])/1e6,heap[0],heapUsed(),gcCount()-gc[0],peaks[0],peaks[1],peaks[2],ready,reached,deferred,visited,workerMs,after.completed()-before[0].completed(),after.visited()-before[0].visited(),(after.workNanos()-before[0].workNanos())/1e6);
            } finally { requests.forEach(Thinker::drop);entities.forEach(BoryaEntity::discard); }
        });
    }
    private static long heapUsed(){return ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();}
    private static long gcCount(){return ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b->Math.max(0,b.getCollectionCount())).sum();}
    private static long cpuNanos(){var bean=ManagementFactory.getOperatingSystemMXBean();return bean instanceof com.sun.management.OperatingSystemMXBean os?os.getProcessCpuTime():0;}

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 1000, batchId = "acceptanceLongPhysical")
    public void distantOwnerIsReachedByActualWalkingWithRetarget(TestContext c) {
        var start=base(c).up(12);
        floor(c,start,-4,100,-4,4);
        var p=player(c,start.east(76));
        var who=companion(c,start);
        who.хозяин(p.getUuid());who.flip("ходить за мной",true);who.пешкомКТебе();
        c.assertTrue(c.getWorld().spawnEntity(who),"long-distance companion spawn");
        double[] previous={who.getX()},largestStep={0},maxWalked={0};
        boolean[] longTask={false},shortRange={false},unexpectedJump={false};
        for(int i=1;i<=800;i++){
            int tick=i;
            c.runAtTick(tick,()->{
                double dx=Math.abs(who.getX()-previous[0]);
                largestStep[0]=Math.max(largestStep[0],dx);
                if(!shortRange[0] && dx>8)unexpectedJump[0]=true;
                previous[0]=who.getX();
                maxWalked[0]=Math.max(maxWalked[0],who.getX()-(start.getX()+0.5));
                longTask[0]|=who.tasks().current() instanceof Маршрут;
                if(tick==100)p.refreshPositionAndAngles(start.getX()+90.5,start.getY(),start.getZ()+0.5,0,0);
                if(tick>100 && who.distanceTo(p)<=32)shortRange[0]=true;
            });
        }
        c.runAtTick(810,()->{
            try{
                McFriend.LOGGER.info("NAV physical long follow: walked={}, maxStep={}, distance={}, longTask={}, within32={}, jump={}",maxWalked[0],largestStep[0],who.distanceTo(p),longTask[0],shortRange[0],unexpectedJump[0]);
                c.assertTrue(longTask[0] && shortRange[0] && maxWalked[0]>=58 && !unexpectedJump[0],"long-distance walker did not reach moving owner's range without teleport");
                c.complete();
            }finally{who.discard();removePlayer(c,p);}
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceFear")
    public void fearReleasesMovementWhenNonHostileBeeDisappears(TestContext c) {
        var pos=base(c).up(5);
        floor(c,pos,-3,3,-3,3);
        var who=companion(c,pos);
        var bee=EntityType.BEE.create(c.getWorld());
        c.assertTrue(bee!=null,"bee creation");
        try {
            bee.refreshPositionAndAngles(pos.getX()+1.5,pos.getY(),pos.getZ()+0.5,0,0);
            bee.setAiDisabled(true);
            c.assertTrue(c.getWorld().spawnEntity(bee),"bee spawn");
            var fear=who.tasks().find(Fear.class);
            c.assertTrue(!Threat.угроза(bee) && Fear.страшный(who,3)==bee && fear.claims(who),"nonhostile bee did not trigger fear");
            fear.begin(who);
            c.assertFalse(fear.done(who),"fear ended before reaction");
            bee.discard();fear.tick(who);
            c.assertTrue(fear.done(who),"removed bee left fear stuck");
            fear.end(who);
            c.assertFalse(fear.claims(who),"missing bee reclaimed fear");
            c.complete();
        }finally{bee.discard();who.discard();}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceGift")
    public void interruptedGiftReturnReleasesExactlyOnceAndClearsPresentation(TestContext c) {
        var pos=base(c).up(5);
        floor(c,pos,-2,2,-2,2);
        var p=player(c,pos.east());
        var who=companion(c,pos);
        try {
            who.хозяин(p.getUuid());
            who.bag().setStack(0,new ItemStack(Items.ARROW,7));
            who.setStackInHand(net.minecraft.util.Hand.OFF_HAND,new ItemStack(Items.SHIELD));
            c.assertTrue(who.снаряжение().подержатьИВернуть(who,new ItemStack(Items.ARROW,3),p),"gift reservation rejected");
            var task=who.tasks().find(Вернуть.class);
            c.assertTrue(task.claims(who),"gift task did not claim");
            task.begin(who);
            c.assertTrue(who.shownOffhand().isOf(Items.ARROW) && who.getOffHandStack().isOf(Items.SHIELD),"gift preview changed actual equipment");
            task.end(who);task.end(who);
            c.assertTrue(who.shownOffhand().isEmpty() && who.getOffHandStack().isOf(Items.SHIELD) && who.bag().getStack(0).getCount()==4,"gift cleanup changed equipment or quantity");
            int delivered=0;
            for(var item:c.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class,new net.minecraft.util.math.Box(pos).expand(4),e->e.getStack().isOf(Items.ARROW))){
                delivered+=item.getStack().getCount();item.discard();
            }
            c.assertTrue(delivered==3 && who.снаряжение().returns().snapshot().isEmpty(),"gift interrupt lost or duplicated returned stack: "+delivered);
            c.complete();
        }finally{who.discard();removePlayer(c,p);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shallowFarmWater")
    public void irrigationCanalIsNotAFarmStandingPosition(TestContext c) {
        var water = base(c).up(8);
        var bank = water.east();
        var world = c.getWorld();
        world.setBlockState(water.down(), Blocks.STONE.getDefaultState(), 18);
        world.setBlockState(water, Blocks.WATER.getDefaultState(), 18);
        world.setBlockState(bank, Blocks.FARMLAND.getDefaultState(), 18);
        var body = WalkerEntity.defaultBody();
        c.assertFalse(FarmApproach.dryStanding(world, water, 1.8), "irrigation water selected as working footing");
        c.assertTrue(FarmApproach.dryStanding(world, bank, 1.8), "dry farmland rejected");
        double rise = FarmApproach.standingPosition(world, bank).y - water.getY();
        c.assertTrue(rise > 0.9 && rise < 1.0, "same-cell-Y bank fixture lost its fractional rise");
        var route = Router.find(world, water, bank, body);
        c.assertTrue(route.reached() && !route.moves().isEmpty(), "no route out of shallow canal");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceWaterRoute")
    public void actualRouterSwimsUpWaterColumn(TestContext c) {
        var start=base(c).up(8);
        var goal=start.up(2);
        var world=c.getWorld();
        world.setBlockState(start.down(),Blocks.OBSIDIAN.getDefaultState(),18);
        for(int y=0;y<=4;y++){
            var cell=start.up(y);
            world.setBlockState(cell,Blocks.WATER.getDefaultState(),18);
            for(var side:net.minecraft.util.math.Direction.Type.HORIZONTAL)
                world.setBlockState(cell.offset(side),Blocks.OBSIDIAN.getDefaultState(),18);
        }
        var route=Router.find(world,start,goal,WalkerEntity.defaultBody());
        c.assertTrue(route.reached() && route.moves().size()==2,"water column route failed: "+route.why());
        c.assertTrue(route.moves().stream().allMatch(m->m.kind()==net.donila.friend.move.Move.Kind.SWIM && m.breaks().isEmpty()),"water route used non-swimming or destructive moves");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceLadderRoute")
    public void actualRouterClimbsSupportedLadder(TestContext c) {
        var start=base(c).up(8);
        var goal=start.up(3);
        var world=c.getWorld();
        world.setBlockState(start.down(),Blocks.STONE.getDefaultState(),18);
        for(int y=0;y<=5;y++){
            world.setBlockState(start.up(y).west(),Blocks.STONE.getDefaultState(),18);
            world.setBlockState(start.up(y),Blocks.LADDER.getDefaultState().with(net.minecraft.block.LadderBlock.FACING,net.minecraft.util.math.Direction.EAST),18);
        }
        var route=Router.find(world,start,goal,WalkerEntity.defaultBody());
        c.assertTrue(route.reached() && route.moves().size()==3,"ladder route failed: "+route.why());
        c.assertTrue(route.moves().stream().allMatch(m->m.kind()==net.donila.friend.move.Move.Kind.LADDER && m.breaks().isEmpty()),"ladder route did not climb safely");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceTunnelRoute")
    public void actualRouterTraversesNarrowTunnelWithoutBreakingWalls(TestContext c) {
        var start=base(c).up(8);
        var goal=start.east(8);
        floor(c,start,-1,9,-2,2);
        var world=c.getWorld();
        for(int x=0;x<=8;x++){
            world.setBlockState(start.add(x,2,0),Blocks.OBSIDIAN.getDefaultState(),18);
            for(int y=0;y<=2;y++)for(int z:new int[]{-1,1})
                world.setBlockState(start.add(x,y,z),Blocks.OBSIDIAN.getDefaultState(),18);
        }
        var route=Router.find(world,start,goal,WalkerEntity.defaultBody());
        c.assertTrue(route.reached() && route.moves().size()==8,"tunnel route failed: "+route.why());
        c.assertTrue(route.moves().stream().allMatch(m->m.kind()==net.donila.friend.move.Move.Kind.WALK && m.to().getZ()==start.getZ() && m.to().getY()==start.getY() && m.breaks().isEmpty()),"tunnel route escaped or broke wall");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 450, batchId = "acceptanceHome")
    public void returnHomeUsesSavedLocationAndPhysicalMovement(TestContext c) {
        var start=base(c).up(8);
        var goal=start.east(18);
        floor(c,start,-4,24,-4,4);
        var who=companion(c,start);
        var world=c.getWorld();
        var tag=new net.minecraft.nbt.NbtCompound();
        var home=new net.minecraft.nbt.NbtCompound();
        home.putDouble("x",goal.getX()+0.5);
        home.putDouble("z",goal.getZ()+0.5);
        home.putInt("низ",goal.getY());
        home.putInt("верх",goal.getY()+3);
        home.putDouble("вероятность",1.0);
        home.putString("ступень","ПОСТРОЙКА");
        home.putLong("с",world.getTime());
        tag.put("Дом",home);
        who.дом().load(tag);
        who.хозяин(UUID.randomUUID());
        var offline=who.tasks().find(Оффлайн.class);
        c.assertTrue(offline.claims(who),"offline task unavailable before home command");
        offline.begin(who);
        who.домой();
        c.assertTrue(offline.done(who) && !offline.claims(who),"offline routine blocks the return home");
        offline.end(who);
        c.assertTrue(who.вПутиДомой() && who.tasks().find(HomeIdle.class).claims(who),"saved home not accepted");
        c.assertTrue(world.spawnEntity(who),"home companion spawn");
        boolean[] selected={false},arrived={false};
        double[] maxWalk={0},previous={who.getX()},maxStep={0};
        for(int i=1;i<=360;i++)c.runAtTick(i,()->{
            selected[0]|=who.tasks().current() instanceof HomeIdle;
            maxWalk[0]=Math.max(maxWalk[0],who.getX()-(start.getX()+0.5));
            maxStep[0]=Math.max(maxStep[0],Math.abs(who.getX()-previous[0]));
            previous[0]=who.getX();
            arrived[0]|=Math.hypot(who.getX()-(goal.getX()+0.5),who.getZ()-(goal.getZ()+0.5))<=6 && !who.вПутиДомой();
        });
        c.runAtTick(370,()->{
            try{
                c.assertTrue(selected[0] && arrived[0] && maxWalk[0]>=12 && maxStep[0]<2,"home return failed: selected="+selected[0]+", arrived="+arrived[0]+", walked="+maxWalk[0]+", maxStep="+maxStep[0]);
                c.complete();
            }finally{who.discard();}
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceMineAbort")
    public void mineTripWithoutPickaxeTerminatesWithoutInventedOre(TestContext c) {
        var pos=base(c).up(6);
        floor(c,pos,-2,2,-2,2);
        var p=player(c,pos.east());
        var who=companion(c,pos);
        try {
            who.хозяин(p.getUuid());
            var trip=who.свояШахта().начать(p.getUuid(),c.getWorld().getTime(),9,false);
            var task=who.tasks().find(СамВШахту.class);
            c.assertTrue(!who.естьКирка() && trip.шаг==СвояШахта.Шаг.МЕСТО && task.claims(who),"mine trip fixture not accepted");
            task.begin(who);
            task.tick(who);
            c.assertTrue(who.свояШахта().поход()==null && task.done(who),"missing pickaxe did not end mine trip");
            c.assertTrue(trip.всего()==0 && who.кирка().своя(who).isEmpty(),"empty trip fabricated ore");
            task.end(who);
            c.complete();
        }finally{who.discard();removePlayer(c,p);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceWoodHarvest")
    public void resumedWoodRequestHarvestsRealLogAndAdvancesExactlyOnce(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-3,3,-3,3);
        var world=c.getWorld();
        var p=player(c,pos.west());
        var who=companion(c,pos);
        var log=pos.east();
        try {
            who.хозяин(p.getUuid());
            who.age=200;
            world.setBlockState(log,Blocks.OAK_LOG.getDefaultState(),18);
            var request=new net.donila.friend.wood.Request(p.getUuid(),pos);
            request.сколько=1;
            request.руками=true;
            request.дерево=log;
            request.брёвнаДерева.add(log.asLong());
            request.шаг=net.donila.friend.wood.Request.Шаг.РУБИТЬ;
            request=net.donila.friend.wood.Request.load(request.save());
            who.дрова(request);
            var task=who.tasks().find(Wood.class);
            c.assertTrue(task.claims(who),"resumed wood request not accepted");
            task.begin(who);
            // Isolate actual harvesting phase after the route has arrived.
            request.шаг=net.donila.friend.wood.Request.Шаг.РУБИТЬ;
            for(int i=0;i<200 && request.нарублено==0;i++){who.age++;task.tick(who);}
            c.assertTrue(request.нарублено==1 && world.getBlockState(log).isAir(),"wood harvest did not remove and count log exactly once: "+request.нарублено);
            int logs=0;
            for(int i=0;i<who.bag().size();i++)if(who.bag().getStack(i).isOf(Items.OAK_LOG))logs+=who.bag().getStack(i).getCount();
            c.assertTrue(logs==1,"wood harvest did not retain actual log: "+logs);
            task.end(who);
            c.complete();
        }finally{who.discard();removePlayer(c,p);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceWoodDetour")
    public void woodDetoursToLateDropAndResumesSameTree(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-5,9,-4,4);
        var world=c.getWorld();
        var p=player(c,pos.west());
        var who=companion(c,pos);
        var log=pos.east();
        var dropPos=pos.east(6);
        var item=new net.minecraft.entity.ItemEntity(world,dropPos.getX()+0.5,dropPos.getY(),dropPos.getZ()+0.5,new ItemStack(Items.OAK_SAPLING,2));
        try {
            who.хозяин(p.getUuid());
            who.age=200;
            world.setBlockState(log,Blocks.OAK_LOG.getDefaultState(),18);
            var request=new net.donila.friend.wood.Request(p.getUuid(),pos);
            request.сколько=32;
            request.руками=true;
            request.дерево=log;
            request.брёвнаДерева.add(log.asLong());
            request.шаг=net.donila.friend.wood.Request.Шаг.РУБИТЬ;
            who.дрова(request);
            var task=who.tasks().find(Wood.class);
            task.begin(who);
            request.шаг=net.donila.friend.wood.Request.Шаг.РУБИТЬ;
            // Delayed appearance after the old five-second pickup window.
            who.age+=140;
            item.setVelocity(0,0,0);
            item.setPickupDelay(0);
            c.assertTrue(world.spawnEntity(item),"late item spawn failed");
            task.tick(who);
            c.assertTrue(item.isAlive() && who.цельХода()!=null && request.дерево.equals(log)
                    && request.шаг==net.donila.friend.wood.Request.Шаг.ИДТИ,
                    "wood did not request physical detour while preserving tree");
            c.assertTrue(task.doing().contains("подбирает"),"detour is not reported");
            // Simulate arrival only; actual router/movement is covered by separate GameTests.
            who.refreshPositionAndAngles(dropPos.getX()+0.5,dropPos.getY(),dropPos.getZ()+0.5,0,0);
            who.age++;
            task.tick(who);
            c.assertFalse(item.isAlive(),"late saplings not picked up at arrival");
            c.assertTrue(request.дерево.equals(log) && request.шаг==net.donila.friend.wood.Request.Шаг.ИДТИ,
                    "wood did not resume original tree");
            int count=0;
            for(int i=0;i<who.bag().size();i++)if(who.bag().getStack(i).isOf(Items.OAK_SAPLING))count+=who.bag().getStack(i).getCount();
            c.assertTrue(count==2,"wrong sapling count");
            task.end(who);
            c.complete();
        } finally { if(item.isAlive())item.discard();who.discard();removePlayer(c,p); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "acceptanceWoodCache")
    public void woodKeepsScannedCandidatesAcrossInterruption(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-4,14,-4,14);
        var world=c.getWorld();
        var p=player(c,pos.west());
        var who=companion(c,pos);
        int oldRadius=Wood.радиус;
        var roots=List.of(pos.east(2),pos.east(9),pos.south(9));
        try {
            Wood.радиус=12;
            who.хозяин(p.getUuid());
            who.age=200;
            for(var root:roots){
                world.setBlockState(root.down(),Blocks.DIRT.getDefaultState(),18);
                for(int y=0;y<3;y++)world.setBlockState(root.up(y),Blocks.OAK_LOG.getDefaultState(),18);
                for(var direction:net.minecraft.util.math.Direction.Type.HORIZONTAL)
                    world.setBlockState(root.up(2).offset(direction),Blocks.OAK_LEAVES.getDefaultState(),18);
            }
            var request=new net.donila.friend.wood.Request(p.getUuid(),pos);
            request.сколько=32;
            request.руками=true;
            request.шаг=net.donila.friend.wood.Request.Шаг.ИСКАТЬ;
            who.дрова(request);
            var task=who.tasks().find(Wood.class);
            task.begin(who);
            for(int i=0;i<500 && request.шаг==net.donila.friend.wood.Request.Шаг.ИСКАТЬ;i++){who.age++;task.tick(who);}
            c.assertTrue(request.шаг==net.donila.friend.wood.Request.Шаг.ИДТИ && roots.getFirst().equals(request.дерево),
                    "wood initial scan did not select closest fixture");
            int cached=task.cachedTreeCount();
            c.assertTrue(cached>=2,"wood did not retain both other trees");
            task.end(who);
            task.begin(who);
            c.assertTrue(task.cachedTreeCount()==cached,"temporary interruption erased candidate cache");
            // Simulate completion of the selected tree, not the movement/axe animation.
            for(int y=0;y<3;y++)world.setBlockState(roots.getFirst().up(y),Blocks.AIR.getDefaultState(),18);
            request.нарублено=3;
            task.tick(who);
            for(int i=0;i<8 && request.шаг==net.donila.friend.wood.Request.Шаг.ИСКАТЬ;i++){who.age++;task.tick(who);}
            c.assertTrue(request.шаг==net.donila.friend.wood.Request.Шаг.ИДТИ
                    && roots.subList(1,3).contains(request.дерево)
                    && task.cachedTreeCount()<cached,"next known tree was not selected after interruption");
            who.дрова(new net.donila.friend.wood.Request(p.getUuid(),pos));
            task.end(who);
            task.begin(who);
            c.assertTrue(task.cachedTreeCount()==0,"new request inherited stale tree list");
            task.end(who);
            c.complete();
        } finally {Wood.радиус=oldRadius;who.discard();removePlayer(c,p);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 300, batchId = "acceptanceCombat")
    public void combatReactsToRealMobAndStopsAfterVictory(TestContext c) {
        var pos=base(c).up(8);
        floor(c,pos,-5,5,-5,5);
        var world=c.getWorld();
        var who=companion(c,pos);
        var mob=EntityType.HUSK.create(world);
        c.assertTrue(mob!=null,"combat mob creation");
        boolean old=Fight.всегда;
        // Test an unlocked combat behavior, not progression prerequisites.
        // Never acquire a player from another GameTest as the companion's owner.
        who.хозяин(java.util.UUID.randomUUID());
        who.flip("ходить за мной",false);
        Fight.всегда=true;
        who.setHealth(who.getMaxHealth());
        who.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
        mob.refreshPositionAndAngles(pos.getX()+0.5,pos.getY(),pos.getZ()+2.0,180,0);
        mob.setAiDisabled(true);
        mob.setHealth(2);
        c.assertTrue(world.spawnEntity(who) && world.spawnEntity(mob),"combat entities spawn");
        mob.setTarget(who);
        boolean[] fought={false},victory={false};
        for(int i=1;i<=220;i++)c.runAtTick(i,()->{
            if(mob.isAlive())mob.setTarget(who);
            fought[0]|=who.tasks().current() instanceof Fight;
            victory[0]|=!mob.isAlive() && fought[0] && !(who.tasks().current() instanceof Fight);
        });
        c.runAtTick(230,()->{
            try{
                c.assertTrue(fought[0] && victory[0] && who.isAlive(),"combat did not select fight, defeat mob and release task: fought="+fought[0]+", dead="+!mob.isAlive()+", task="+who.tasks().now());
                c.complete();
            }finally{Fight.всегда=old;mob.discard();who.discard();}
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 200, batchId = "acceptanceHomeSeparation")
    public void homeCommandWaitsForOwnerToDepartThenAcceptsReturn(TestContext c) {
        var start=base(c).up(8);
        var goal=start.east(18);
        floor(c,start,-4,80,-4,4);
        var who=companion(c,start);
        var p=player(c,start.west());
        var world=c.getWorld();
        var tag=new net.minecraft.nbt.NbtCompound();
        var home=new net.minecraft.nbt.NbtCompound();
        home.putDouble("x",goal.getX()+0.5);
        home.putDouble("z",goal.getZ()+0.5);
        home.putInt("низ",goal.getY());
        home.putInt("верх",goal.getY()+3);
        home.putDouble("вероятность",1.0);
        home.putString("ступень","ПОСТРОЙКА");
        home.putLong("с",world.getTime());
        home.putUuid("чей",p.getUuid());
        tag.put("Дом",home);
        who.дом().load(tag);
        who.хозяин(p.getUuid());
        who.flip("ходить за мной", false);
        c.assertTrue(world.spawnEntity(who),"home companion spawn");
        var wheel = net.donila.friend.wheel.Wheel.ответы(p, who, null, null);
        c.assertTrue(wheel.stream().filter(a -> a.id().equals(net.donila.friend.wheel.Wheel.ДОМОЙ)).count() == 1
                && wheel.stream().anyMatch(a -> a.id().equals(net.donila.friend.wheel.Wheel.ДОМОЙ) && a.можно()),
                "home order missing when explicit follow is off");
        c.assertTrue(net.donila.friend.wheel.Wheel.selectForScenario(p, net.donila.friend.wheel.Wheel.ДОМОЙ),
                "owner could not order home from wheel");
        c.assertTrue(who.домойПоКнопке() && !Маршрут.canTravel(who), "home order did not suppress automatic long follow");
        boolean[] beforeDeparture={false},whileAway={false},afterReturn={false};
        c.runAtTick(10,()->{
            beforeDeparture[0]=who.домойПоКнопке() && who.уДома();
            if (who.tasks().current() instanceof HomeIdle && who.вПутиДомой()) {
                c.assertFalse("Дома".equals(net.donila.friend.talk.Язык.uiRussian(net.donila.friend.okno.ДелоСтрокой.из(who).строка())), "HUD said home during return");
            }
            p.refreshPositionAndAngles(start.getX()+76.5,start.getY(),start.getZ()+0.5,0,0);
        });
        c.runAtTick(30,()->{
            whileAway[0]=who.домойПоКнопке() && who.уДома();
            p.refreshPositionAndAngles(who.getX()+1,who.getY(),who.getZ(),0,0);
        });
        c.runAtTick(45,()->{
            afterReturn[0]=!who.домойПоКнопке() && !who.уДома();
            try{
                c.assertTrue(beforeDeparture[0] && whileAway[0] && afterReturn[0],
                    "home command separation/return failed: before="+beforeDeparture[0]+", away="+whileAway[0]+", returned="+afterReturn[0]);
                c.complete();
            }finally{who.discard();removePlayer(c,p);}
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditOwnerSeparation")
    public void separationUsesActualOwnerNotCloserStranger(TestContext c) {
        var pos = base(c).up(8);
        var who = companion(c, pos);
        var owner = player(c, pos.east(90));
        var stranger = player(c, pos.east(1));
        try {
            who.хозяин(owner.getUuid());
            who.age = 20;
            var memory = new Разлука();
            memory.врозь(100);
            memory.tick(who);
            c.assertTrue(memory.врозь() == 120, "nearby stranger erased separation from owner");
            memory.врозь(Long.MAX_VALUE - 1);
            memory.tick(who);
            c.assertTrue(memory.врозь() == Long.MAX_VALUE, "separation overflow");
            memory.врозь(100);
            owner.refreshPositionAndAngles(who.getX()+1,who.getY(),who.getZ(),0,0);
            memory.tick(who);
            c.assertTrue(memory.врозь() == 0, "return of actual owner did not reset short separation");
            var tag = new net.minecraft.nbt.NbtCompound();
            tag.putLong("РазлукаВрозь", -1);
            memory.load(tag);
            c.assertTrue(memory.врозь() == 0, "negative legacy separation");
            c.complete();
        } finally { who.discard(); removePlayer(c,stranger); removePlayer(c,owner); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "auditAttentionReload")
    public void thoughtPauseSavesRemainingDurationNotEntityAge(TestContext c) {
        var original = companion(c, base(c).up(8));
        var reloaded = companion(c, base(c).up(8));
        try {
            original.age = 100000;
            original.задуматься(100);
            original.age += 40;
            var saved = new net.minecraft.nbt.NbtCompound();
            original.writeCustomDataToNbt(saved);
            c.assertTrue(saved.getInt("ЗадумалсяОсталось") == 60, "remaining pause not saved");
            reloaded.age = 0;
            reloaded.readCustomDataFromNbt(saved);
            reloaded.age = 59;
            c.assertTrue(reloaded.задумался(), "pause ended early after load");
            reloaded.age = 60;
            c.assertFalse(reloaded.задумался(), "absolute entity age leaked into new session");
            saved.remove("ЗадумалсяОсталось");
            saved.putInt("ЗадумалсяДо", 100100);
            reloaded.age = 0;
            reloaded.readCustomDataFromNbt(saved);
            c.assertFalse(reloaded.задумался(), "legacy deadline prolonged idle state");
            c.complete();
        } finally { original.discard(); reloaded.discard(); }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "sharedOreReservation")
    public void onePlayerStrikeDoesNotBlacklistBothCompanionsVein(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(8);
        floor(c,pos,-3,6,-3,3);
        var p=player(c,pos.north(3));
        var other=player(c,pos.south(3));
        var first=companion(c,pos);
        var second=companion(c,pos.west());
        var ore=pos.east(2);
        var adjacent=pos.east(3);
        try {
            first.хозяин(p.getUuid());
            second.хозяин(other.getUuid());
            world.setBlockState(ore,Blocks.IRON_ORE.getDefaultState(),18);
            world.setBlockState(adjacent,Blocks.IRON_ORE.getDefaultState(),18);
            for (var who : java.util.List.of(first,second)) {
                c.assertTrue(who.кирка().начать(world,who,ore),"vein fixture");
                who.подЗемлёй().тыЛомаешь(who,ore);
                c.assertTrue(who.подЗемлёй().тыЛомалЖилу(ore),"struck block was not reserved");
                c.assertFalse(who.подЗемлёй().тыЛомалЖилу(adjacent),"other block was reserved");
                c.assertTrue(adjacent.equals(who.кирка().следующий(world,who,ore)),
                        "free exposed ore ignored after nearby player strike");
            }
            c.complete();
        } finally {first.discard();second.discard();removePlayer(c,other);removePlayer(c,p);}
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "blueprintSiteClearance")
    public void blueprintClearanceDistinguishesNaturalAndProtectedBlocks(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(8);
        floor(c,pos,-3,4,-3,3);
        for (var block : java.util.List.of(Blocks.DIRT,Blocks.GRASS_BLOCK,Blocks.SHORT_GRASS,Blocks.OAK_LEAVES,Blocks.DEAD_BUSH)) {
            world.setBlockState(pos,block.getDefaultState(),18);
            c.assertTrue(Строит.siteObstruction(world,pos,Blocks.OAK_PLANKS.getDefaultState()),
                    "natural obstruction rejected: "+block);
        }
        for (var block : java.util.List.of(Blocks.CHEST,Blocks.IRON_ORE,Blocks.OAK_LOG,Blocks.FARMLAND,Blocks.WATER)) {
            world.setBlockState(pos,block.getDefaultState(),18);
            c.assertFalse(Строит.siteObstruction(world,pos,Blocks.OAK_PLANKS.getDefaultState()),
                    "valuable or protected obstruction accepted: "+block);
        }
        world.setBlockState(pos,Blocks.DIRT.getDefaultState(),18);
        c.assertFalse(Строит.siteObstruction(world,pos,Blocks.FARMLAND.getDefaultState()),"soil for crops cleared");
        net.donila.friend.home.Placed.of(world).отметить(pos);
        c.assertFalse(Строит.siteObstruction(world,pos,Blocks.OAK_PLANKS.getDefaultState()),"player-placed dirt cleared");
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "orePartialFaceAndPhysicalStrike")
    public void visibleOreThroughPartialBlockIsActuallyMined(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(8);
        floor(c,pos,-3,4,-3,3);
        var owner=player(c,pos.north(3));
        var who=companion(c,pos);
        var ore=pos.east(2).up();
        var slab=ore.west();
        var k=who.кирка();
        who.хозяин(owner.getUuid());
        net.donila.friend.skills.WorldSkills.под(owner.getUuid());
        try {
            for(String skill:java.util.List.of("к1","к2","к3"))
                net.donila.friend.skills.OpenSkills.открыть("mine",skill);
            net.donila.friend.skills.OpenSkills.открыть("borya","шахта");
            who.age=200;
            who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));
            for(var side:net.minecraft.util.math.Direction.values())
                world.setBlockState(ore.offset(side),Blocks.STONE.getDefaultState(),18);
            world.setBlockState(ore,Blocks.IRON_ORE.getDefaultState(),18);
            c.assertFalse(ПодЗемлёй.видит(world,who,ore),"opaque enclosure exposed ore");
            c.assertFalse(Кирка.дотянется(world,who,who.getEyePos(),ore),"strike through opaque wall");
            world.setBlockState(slab,Blocks.STONE_SLAB.getDefaultState(),18);
            c.assertTrue(ПодЗемлёй.видит(world,who,ore),"visible upper face behind slab not detected");
            c.assertTrue(Кирка.дотянется(world,who,who.getEyePos(),ore),"visible face and strike disagree");
            c.assertTrue(Кирка.открыт(world,ore),"exposed partial face rejected");
            c.assertTrue(k.начать(world,who,ore) && ore.equals(k.следующий(world,who,null)),"visible entrance lost");
            var task=who.tasks().find(Добывает.class);
            task.begin(who);
            for(int i=0;i<100 && world.getBlockState(ore).isOf(Blocks.IRON_ORE);i++){
                who.age++; who.setOnGround(true); task.tick(who);
            }
            c.assertTrue(world.getBlockState(ore).isAir() && k.жила!=null && k.жила.добыто==1,
                    "physical mining did not break/count visible ore");
            c.assertTrue(world.getBlockState(slab).isOf(Blocks.STONE_SLAB),"unnecessary obstacle destruction");
            task.end(who);
            c.complete();
        } finally {
            net.donila.friend.skills.WorldSkills.назад();
            who.discard();removePlayer(c,owner);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 120, batchId = "oreUnfinishedRetry")
    public void unfinishedVeinIsRetriedWithoutLongBlacklist(TestContext c) {
        var world=c.getWorld();
        var pos=base(c).up(8);
        floor(c,pos,-3,4,-3,3);
        var owner=player(c,pos.north(3));
        var who=companion(c,pos);
        who.хозяин(owner.getUuid());
        var ore=pos.east(2);
        var k=who.кирка();
        world.setBlockState(ore,Blocks.IRON_ORE.getDefaultState(),18);
        c.assertTrue(k.начать(world,who,ore),"vein fixture");
        k.отложить(ore);
        c.assertTrue(k.следующий(world,who,null)==null && k.осталось(world)==1,"unreachable block was counted as mined");
        c.assertTrue(k.жила.причинаПаузы.contains("не найден подход=1"),"failure reason absent");
        k.докопал(world);
        c.assertTrue(k.жила==null && world.getBlockState(ore).isOf(Blocks.IRON_ORE),"pause mutated ore");
        c.assertTrue(k.начать(world,who,ore) && k.следующий(world,who,null)==null,"immediate retry loop");
        c.runAtTick(65,()->{
            try {
                c.assertTrue(ore.equals(k.следующий(world,who,null)),"temporarily unavailable vein stayed blacklisted");
                c.complete();
            }finally{who.discard();removePlayer(c,owner);}
        });
    }
}
