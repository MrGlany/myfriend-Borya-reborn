package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.net.MineRequests;
import net.donila.friend.test.ConnectedTestPlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class MineRequestGameTests implements FabricGameTest {
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="requestLedger")
    public void requestTripAndCatalog(TestContext context) {
        UUID owner=UUID.randomUUID();
        var shaft=new СвояШахта();
        var trip=shaft.начать(owner,31,8,false);
        var order=new ЗаказДобычи();
        order.начать(owner,"minecraft:stone",16);
        order.bindExpedition(trip.начат);
        order.добыл(5);
        var root=new NbtCompound();
        order.save(root);
        var loaded=new ЗаказДобычи();
        loaded.load(root);
        context.assertTrue(loaded.активен() && loaded.matchesTrip(trip) && loaded.добыто()==5
                && loaded.requested(trip,Blocks.STONE) && !loaded.requested(trip,Blocks.DIAMOND_ORE),"request NBT or target lost");
        var other=new СвояШахта().начать(UUID.randomUUID(),31,8,false);
        context.assertFalse(loaded.matchesTrip(other),"another owner's trip accepted");
        loaded.finish();
        context.assertTrue(!loaded.активен() && loaded.matchesTrip(trip) && loaded.добыто()==5,"partial result lost");
        loaded.detachExpedition();
        context.assertFalse(loaded.matchesTrip(trip),"detached order still controls trip");
        context.assertTrue(MineRequests.catalog(Blocks.STONE) && MineRequests.catalog(Blocks.DIAMOND_ORE)
                && MineRequests.isOre(TestLootFixture.ORE) && !MineRequests.catalog(Blocks.CHEST)
                && !MineRequests.catalog(Blocks.NETHER_QUARTZ_ORE),"catalog policy rejected natural resources or admitted unsafe target");
        context.complete();
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="requestCobblestone")
    public void cobblestoneFromNaturalStone(TestContext context) {
        var world=context.getWorld();
        var at=context.getAbsolutePos(new BlockPos(1,1,1));
        var target=context.getAbsolutePos(new BlockPos(2,1,1));
        var who=ModEntities.BORYA.create(world);
        context.assertTrue(who!=null,"missing companion");
        var owner=ConnectedTestPlayer.createWithGameMode(context);
        try {
            who.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+0.5,0,0);
            owner.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+1.5,0,0);
            who.хозяин(owner.getUuid());
            context.assertTrue(world.spawnEntity(who),"companion spawn rejected");
            var trip=who.свояШахта().начать(owner.getUuid(),world.getTime(),8,false);
            var order=who.заказДобычи();
            order.начать(owner.getUuid(),"minecraft:cobblestone",2);
            order.bindExpedition(trip.начат);
            context.assertTrue(order.requested(trip,Blocks.STONE) && !order.requested(trip,Blocks.DEEPSLATE),"wrong natural source");
            context.assertTrue(ЗаказДобычи.matchesSource(Blocks.COBBLED_DEEPSLATE,Blocks.DEEPSLATE),"deepslate alias missing");
            context.assertFalse(order.acceptsLoot(Blocks.STONE,java.util.List.of(new net.minecraft.item.ItemStack(Items.STONE))),"silk touch credited as cobble");
            who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new net.minecraft.item.ItemStack(Items.IRON_PICKAXE));
            var state=Blocks.STONE.getDefaultState();
            world.setBlockState(target,state,3);
            context.assertTrue(OrderHarvest.harvestRequested(who,world,target,state),"stone did not fulfill cobble request");
            context.assertTrue(order.добыто()==1 && world.getBlockState(target).isAir(),"progress not linked to physical break");
            var loot=who.снаряжение().returns().snapshot();
            context.assertTrue(loot.stream().filter(e->owner.getUuid().equals(e.recipient()) && e.stack().isOf(Items.COBBLESTONE)).mapToInt(e->e.stack().getCount()).sum()==1,"real cobblestone missing");
            context.assertFalse(OrderHarvest.harvestRequested(who,world,target,state),"duplicate break credited");
            context.assertTrue(order.добыто()==1,"duplicate progress");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="requestPause")
    public void brokenPickaxePreservesRemainingOrder(TestContext context) {
        var owner=UUID.randomUUID();
        var shaft=new СвояШахта();
        var trip=shaft.начать(owner,31,8,false);
        var order=new ЗаказДобычи();
        order.начать(owner,"minecraft:cobblestone",128);
        order.bindExpedition(trip.начат);
        order.добыл(90);
        order.pauseForPickaxe();
        context.assertTrue(order.waitingForPickaxe() && !order.активен() && order.matchesTrip(trip),"tool pause lost return state");
        context.assertFalse(order.resumeExpedition(100),"resumed underground before return");
        order.endTrip();
        var root=new NbtCompound();
        order.save(root);
        var loaded=new ЗаказДобычи();
        loaded.load(root);
        context.assertTrue(loaded.waitingForPickaxe() && !loaded.expedition() && loaded.добыто()==90,"paused request lost after reload");
        var next=shaft.начать(owner,100,8,false);
        context.assertTrue(loaded.resumeExpedition(next.начат) && loaded.matchesTrip(next),"replacement tool cannot resume");
        loaded.добыл(38);
        context.assertTrue(!loaded.активен() && loaded.добыто()==128,"resume reset or exceeded quantity");
        order.finish();
        context.assertFalse(order.resumeExpedition(101),"cancelled paused order resumed");
        context.complete();
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="requestPriority")
    public void explicitTripOutranksChoresButNotSurvival(TestContext context) {
        var who=ModEntities.BORYA.create(context.getWorld());
        context.assertTrue(who!=null,"missing companion");
        var tasks=who.tasks();
        var mining=tasks.find(СамВШахту.class);
        var food=tasks.find(Поесть.class);
        var owner=UUID.randomUUID();
        who.хозяин(owner);
        who.meters().set(net.donila.friend.meter.Meters.ЭНЕРГИЯ,10);
        who.meters().set(net.donila.friend.meter.Meters.СЫТОСТЬ,10);
        var trip=who.свояШахта().начать(owner,context.getWorld().getTime(),8,false);
        context.assertTrue(mining.rank(who)==2,"ordinary trip priority changed");
        var order=who.заказДобычи();
        order.начать(owner,"minecraft:stone",16);
        order.bindExpedition(trip.начат);
        context.assertTrue(mining.rank(who)>tasks.find(Земледелие.class).rank(who)
                && mining.rank(who)>tasks.find(CraterRepair.class).rank(who)
                && mining.rank(who)>tasks.find(StockSurvey.class).rank(who),"chores outrank request");
        context.assertTrue(tasks.find(Fight.class).rank(who)>mining.rank(who),"request outranks combat");
        who.meters().set(net.donila.friend.meter.Meters.СЫТОСТЬ,1);
        who.bag().setStack(0,new net.minecraft.item.ItemStack(Items.BREAD,3));
        context.assertTrue(food.rank(who)>mining.rank(who) && food.claims(who),"urgent meal blocked");
        order.finish();
        trip.шаг=СвояШахта.Шаг.НАВЕРХ;
        context.assertTrue(mining.rank(who)>tasks.find(CraterRepair.class).rank(who),"return interrupted by repairs");
        order.detachExpedition();
        context.assertTrue(mining.rank(who)==2,"old request still changes priority");
        context.complete();
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="requestActualHarvest")
    public void requestLootAndOwnerIsolation(TestContext context) {
        var world=context.getWorld();
        var at=context.getAbsolutePos(new BlockPos(1,1,1));
        var target=context.getAbsolutePos(new BlockPos(2,1,1));
        var who=ModEntities.BORYA.create(world);
        context.assertTrue(who!=null,"missing companion");
        var owner=ConnectedTestPlayer.createWithGameMode(context);
        var guest=ConnectedTestPlayer.createWithGameMode(context);
        try {
            who.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+0.5,0,0);
            owner.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+1.5,0,0);
            guest.refreshPositionAndAngles(at.getX()+1.5,at.getY(),at.getZ()+0.5,0,0);
            who.хозяин(owner.getUuid());
            context.assertTrue(world.spawnEntity(who),"companion spawn rejected");
            var trip=who.свояШахта().начать(owner.getUuid(),world.getTime(),8,false);
            var order=who.заказДобычи();
            order.начать(owner.getUuid(),"mcfriend_gametest:fixture_ore",2);
            order.bindExpedition(trip.начат);
            var query=new MineRequests.Request(MineRequests.QUERY,"",0);
            var own=MineRequests.receive(owner,query);
            var foreign=MineRequests.receive(guest,query);
            context.assertTrue(own!=null && own.status()==MineRequests.WORKING && own.count()==2,
                    "owner did not see own request");
            context.assertTrue(foreign!=null && foreign.status()==MineRequests.ABSENT && foreign.block().isEmpty(),
                    "foreign user saw private request");
            context.assertFalse(who.tasks().find(ДобычаПоЗаказу.class).claims(who),"legacy task competed with expedition");
            var state=TestLootFixture.ORE.getDefaultState();
            world.setBlockState(target,state,3);
            context.assertTrue(BehaviorMining.breakOre(who,world,target,state)==BehaviorMining.OreResult.BROKEN,
                    "requested external ore harvest failed");
            context.assertTrue(order.добыто()==1 && world.getBlockState(target).isAir(),"progress did not track actual break");
            var entries=who.снаряжение().returns().snapshot();
            context.assertTrue(entries.size()==2 && entries.stream().allMatch(e->owner.getUuid().equals(e.recipient())),
                    "request loot assigned to wrong recipient");
            context.assertTrue(entries.stream().filter(e->e.stack().isOf(Items.AMETHYST_SHARD)).mapToInt(e->e.stack().getCount()).sum()==3,
                    "custom loot table not preserved");
            context.assertTrue(BehaviorMining.breakOre(who,world,target,state)==BehaviorMining.OreResult.FAILED
                    && order.добыто()==1,"repeated break duplicated progress");
            MineRequests.receive(guest,new MineRequests.Request(MineRequests.CANCEL,"",0));
            context.assertTrue(order.активен(),"foreign cancellation succeeded");
            MineRequests.receive(owner,new MineRequests.Request(MineRequests.CANCEL,"",0));
            context.assertTrue(!order.активен() && order.добыто()==1 && order.matchesTrip(trip)
                    && who.снаряжение().returns().hasOrderFor(owner.getUuid()),"cancellation lost return state or items");
            context.complete();
        } finally {
            who.discard();
            world.getServer().getPlayerManager().remove(guest);
            world.getServer().getPlayerManager().remove(owner);
        }
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="craftRequest")
    public void craftRequestAndRecipeChain(TestContext context) {
        var world=context.getWorld();
        var who=ModEntities.BORYA.create(world);
        context.assertTrue(who!=null,"missing companion");
        var owner=UUID.randomUUID();
        var order=who.craftOrder();
        context.assertTrue(order.start(owner,Items.STICK,8),"order rejected");
        context.assertFalse(order.start(UUID.randomUUID(),Items.DIAMOND,1),"active order overwritten");
        order.credit(4);
        var root=new NbtCompound();order.save(root);
        var loaded=new CraftOrder();loaded.load(root);
        context.assertTrue(loaded.active()&&loaded.done()==4&&loaded.item()==Items.STICK&&owner.equals(loaded.owner()),"order NBT lost");
        who.bag().setStack(0,new net.minecraft.item.ItemStack(Items.OAK_LOG,1));
        var exhausted=new java.util.HashSet<net.minecraft.item.Item>(java.util.List.of(Items.STICK,Items.OAK_PLANKS));
        var step=new CraftRecipePlanner(world,who.bag(),exhausted,java.util.Set.of(),java.util.Set.of(),true,true,true).next(Items.STICK,4);
        context.assertTrue(step.kind()==CraftRecipePlanner.Kind.CRAFT&&step.item()==Items.OAK_PLANKS,"missing intermediate recipe");
        context.assertTrue(CraftRecipePlanner.craft(who,world,step),"real plank recipe failed");
        step=new CraftRecipePlanner(world,who.bag(),exhausted,java.util.Set.of(),java.util.Set.of(),true,true,true).next(Items.STICK,4);
        context.assertTrue(step.kind()==CraftRecipePlanner.Kind.CRAFT&&step.item()==Items.STICK,"stick recipe not planned");
        context.assertTrue(CraftRecipePlanner.craft(who,world,step)&&ConstructionRecipes.count(who.bag(),Items.STICK)==4,"actual recipe yield incorrect");
        loaded.cancel();context.assertFalse(loaded.active(),"cancel did not stop order");
        context.complete();
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="craftGraph")
    public void manufacturePistonThroughLiveRecipes(TestContext context) {
        var world=context.getWorld();
        var who=ModEntities.BORYA.create(world);
        context.assertTrue(who!=null,"missing companion");
        who.bag().setStack(0,new net.minecraft.item.ItemStack(Items.OAK_LOG,2));
        who.bag().setStack(1,new net.minecraft.item.ItemStack(Items.COBBLESTONE,4));
        who.bag().setStack(2,new net.minecraft.item.ItemStack(Items.IRON_INGOT,1));
        who.bag().setStack(3,new net.minecraft.item.ItemStack(Items.REDSTONE,1));
        var exhausted=new java.util.HashSet<net.minecraft.item.Item>();
        for(var item:net.minecraft.registry.Registries.ITEM)exhausted.add(item);
        for(int i=0;i<8&&ConstructionRecipes.count(who.bag(),Items.PISTON)==0;i++){
            var step=new CraftRecipePlanner(world,who.bag(),exhausted,java.util.Set.of(),java.util.Set.of(),true,true,true).next(Items.PISTON,1);
            context.assertTrue(step.kind()==CraftRecipePlanner.Kind.CRAFT,"available piston chain stopped at "+step.kind()+" "+step.item());
            context.assertTrue(CraftRecipePlanner.craft(who,world,step),"real piston chain recipe did not match");
        }
        context.assertTrue(ConstructionRecipes.count(who.bag(),Items.PISTON)==1,"piston was not produced");
        context.assertTrue(ConstructionRecipes.count(who.bag(),Items.COBBLESTONE)==0,"incorrect ingredient consumption");
        // With uninspected supplies the next action is a real stock search, not a
        // request for the final product or an exhausted recursive recipe budget.
        var stock=new CraftRecipePlanner(world,who.bag(),java.util.Set.of(Items.PISTON),java.util.Set.of(),java.util.Set.of(),true,true,true).next(Items.PISTON,2);
        context.assertTrue(stock.kind()==CraftRecipePlanner.Kind.STOCK&&stock.item()!=Items.PISTON,"missing ingredient did not schedule stock search");
        context.complete();
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="craftSupplyMining")
    public void manufactureKeepsActualMiningLoot(TestContext context) {
        var world=context.getWorld();
        var at=context.getAbsolutePos(new BlockPos(1,1,1));
        var target=context.getAbsolutePos(new BlockPos(2,1,1));
        var who=ModEntities.BORYA.create(world);
        context.assertTrue(who!=null,"missing companion");
        var owner=ConnectedTestPlayer.createWithGameMode(context);
        try {
            who.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+0.5,0,0);
            owner.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+1.5,0,0);
            who.хозяин(owner.getUuid());
            context.assertTrue(world.spawnEntity(who),"companion spawn rejected");
            var trip=who.свояШахта().начать(owner.getUuid(),world.getTime(),8,false);
            var order=who.заказДобычи();
            order.начать(owner.getUuid(),"minecraft:cobblestone",2);order.retainForCraft();order.bindExpedition(trip.начат);
            who.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new net.minecraft.item.ItemStack(Items.IRON_PICKAXE));
            var state=Blocks.STONE.getDefaultState();world.setBlockState(target,state,3);
            int before=ConstructionRecipes.count(who.bag(),Items.COBBLESTONE);
            context.assertTrue(OrderHarvest.harvestRequested(who,world,target,state),"craft supply did not harvest");
            context.assertTrue(order.добыто()==1&&ConstructionRecipes.count(who.bag(),Items.COBBLESTONE)==before+1,
                "manufacturing ingredient not retained in bag");
            context.assertFalse(who.снаряжение().returns().hasOrderFor(owner.getUuid()),"ingredient was sent to player prematurely");
            var nbt=new NbtCompound();order.save(nbt);var loaded=new ЗаказДобычи();loaded.load(nbt);
            context.assertTrue(loaded.craftSupply()&&loaded.matchesTrip(trip),"internal mining state lost");
            context.complete();
        } finally {
            who.discard();world.getServer().getPlayerManager().remove(owner);
        }
    }
}

