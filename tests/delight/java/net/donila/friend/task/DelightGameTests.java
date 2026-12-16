package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.food.Food;
import net.donila.friend.home.Placed;
import net.donila.friend.meter.Meters;
import net.donila.friend.test.ConnectedTestPlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class DelightGameTests implements FabricGameTest {
    private static BlockPos base(TestContext c){
        var at=c.getAbsolutePos(new BlockPos(2,7,2));
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
            c.getWorld().setBlockState(at.add(x,-1,z),Blocks.STONE.getDefaultState(),18);
            for(int y=0;y<3;y++)c.getWorld().setBlockState(at.add(x,y,z),Blocks.AIR.getDefaultState(),18);
        }
        return at;
    }
    private static BoryaEntity companion(TestContext c,ServerPlayerEntity owner,BlockPos at){
        var who=ModEntities.BORYA.create(c.getWorld());
        c.assertTrue(who!=null,"missing Borya");
        who.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+0.5,0,0);
        who.setOnGround(true);who.meters().set(Meters.СЫТОСТЬ,10);who.meters().set(Meters.ЭНЕРГИЯ,10);
        who.хозяин(owner.getUuid());return who;
    }
    private static Block block(String id){return Registries.BLOCK.get(Identifier.of("farmersdelight",id));}
    private static Item item(String id){return Registries.ITEM.get(Identifier.of("farmersdelight",id));}
    private static BlockEntity station(TestContext c,ServerPlayerEntity owner,BlockPos pos,String id){
        var w=c.getWorld();var block=block(id);
        c.assertTrue(block!=Blocks.AIR,"missing native block "+id);
        c.assertTrue(Placed.duringPlacement(w,owner.getUuid(),()->w.setBlockState(pos,block.getDefaultState(),18)),"native placement refused");
        return w.getBlockEntity(pos);
    }
    private static int count(BoryaEntity who,Item item){return Box.count(who.bag(),s->s.isOf(item));}
    private static Object inv(BlockEntity be){
        try{return be.getClass().getMethod("getInventory").invoke(be);}catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private static ItemStack slot(BlockEntity be,int slot){
        try{return DelightKitchen.slot(inv(be),slot);}catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private static void run(TestContext c,BoryaEntity who,DelightKitchen task,int ticks,Runnable complete){
        for(int i=1;i<=ticks;i++){
            int t=i;c.runAtTick(t,()->{
                who.age++;if(!task.done(who))task.tick(who);
                if(t==ticks)complete.run();
            });
        }
    }
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="delightCrops")
    public void nativeCrops(TestContext c){
        var at=base(c);var w=c.getWorld();var owner=ConnectedTestPlayer.create(c);var other=ConnectedTestPlayer.create(c);
        var who=companion(c,owner,at);
        try{
            var bed=at.east().down();w.setBlockState(bed,Blocks.FARMLAND.getDefaultState(),18);
            who.bag().setStack(0,new ItemStack(item("cabbage_seeds"),2));
            c.assertTrue(Земледелие.посадить(w,who,bed,0,true),"native cabbage planting refused");
            c.assertTrue(w.getBlockState(bed.up()).isOf(block("cabbages"))&&count(who,item("cabbage_seeds"))==1,"wrong cabbage or seed count");
            w.setBlockState(bed.up(),Blocks.AIR.getDefaultState(),18);
            who.bag().setStack(0,new ItemStack(item("tomato_seeds"),2));
            c.assertTrue(Земледелие.посадить(w,who,bed,0,true),"native tomato planting refused");
            c.assertTrue(count(who,item("tomato_seeds"))==1,"tomato seed not consumed once");
            var tomato=(CropBlock)block("tomatoes");
            w.setBlockState(bed.up(),tomato.withAge(tomato.getMaxAge()),18);
            var loot=new ArrayList<ItemStack>();
            c.assertTrue(DelightCrops.harvest(who,w,bed.up(),w.getBlockState(bed.up()),loot::add),"native ripe tomato refused");
            c.assertTrue(w.getBlockState(bed.up()).isOf(tomato)&&!tomato.isMature(w.getBlockState(bed.up())),"tomato plant destroyed or failed to reset");
            c.assertTrue(loot.stream().filter(s->s.isOf(item("tomato"))).mapToInt(ItemStack::getCount).sum()>=1,"native tomato drops missing");
            c.assertTrue(!DelightCrops.harvest(who,w,bed.up(),w.getBlockState(bed.up()),s->{}),"immature tomato harvested");
            w.setBlockState(bed.up(),Blocks.AIR.getDefaultState(),18);
            Placed.duringPlacement(w,other.getUuid(),()->w.setBlockState(bed.up(),tomato.withAge(tomato.getMaxAge()),18));
            c.assertTrue(!DelightCrops.harvest(who,w,bed.up(),w.getBlockState(bed.up()),s->{}),"other owner's tomato harvested");
            c.complete();
        }finally{who.discard();w.getServer().getPlayerManager().remove(owner);w.getServer().getPlayerManager().remove(other);}
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="delightRice")
    public void riceKeepsRoot(TestContext c){
        var at=base(c);var w=c.getWorld();var owner=ConnectedTestPlayer.create(c);var who=companion(c,owner,at);
        try{
            var rice=block("rice");var upper=(CropBlock)block("rice_panicles");
            var root=at.east().down();w.setBlockState(root.down(),Blocks.DIRT.getDefaultState(),18);
            Placed.duringPlacement(w,owner.getUuid(),()->w.setBlockState(root,rice.getDefaultState(),18));
            w.setBlockState(root.up(),upper.withAge(upper.getMaxAge()),18);
            var loot=new ArrayList<ItemStack>();
            c.assertTrue(DelightCrops.harvest(who,w,root.up(),w.getBlockState(root.up()),loot::add),"native rice harvest refused");
            c.assertTrue(w.getBlockState(root).isOf(rice)&&w.getBlockState(root.up()).isAir(),"rice base destroyed");
            c.assertTrue(loot.stream().anyMatch(s->s.isOf(item("rice_panicle"))),"native panicle missing");
            c.complete();
        }finally{who.discard();w.getServer().getPlayerManager().remove(owner);}
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="delightCutting",tickLimit=180)
    public void nativeCuttingAndOwnership(TestContext c){
        var at=base(c);var w=c.getWorld();var pos=at.east();var owner=ConnectedTestPlayer.create(c);var other=ConnectedTestPlayer.create(c);
        var who=companion(c,owner,at);var stranger=companion(c,other,at);
        var be=station(c,owner,pos,"cutting_board");var task=who.tasks().find(DelightKitchen.class);
        who.bag().setStack(0,new ItemStack(item("cabbage"),2));who.bag().setStack(1,new ItemStack(item("iron_knife")));
        c.assertTrue(!stranger.tasks().find(DelightKitchen.class).prepareAt(stranger,w,pos),"foreign board accepted");
        c.assertTrue(task.prepareAt(who,w,pos),"native cutting recipe missing");
        task.begin(who);
        run(c,who,task,150,()->{
            try{
                c.assertTrue(count(who,item("cabbage"))==1,"board did not consume exactly one cabbage");
                c.assertTrue(who.bag().getStack(1).getDamage()==1,"native knife wear missing");
                int drops=w.getEntitiesByClass(ItemEntity.class,new net.minecraft.util.math.Box(pos).expand(4),e->e.getStack().isOf(item("cabbage_leaf"))).stream().mapToInt(e->e.getStack().getCount()).sum();
                c.assertTrue(drops+count(who,item("cabbage_leaf"))==2,"native cutting lost/duplicated output");
                c.assertTrue(slot(be,0).isEmpty(),"board still has input");
                c.complete();
            }finally{task.end(who);who.discard();stranger.discard();w.getServer().getPlayerManager().remove(owner);w.getServer().getPlayerManager().remove(other);}
        });
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="delightPot",tickLimit=420)
    public void nativeCookingAndBowl(TestContext c){
        var at=base(c);var w=c.getWorld();var pos=at.east();var owner=ConnectedTestPlayer.create(c);var who=companion(c,owner,at);
        w.setBlockState(pos.down(),Blocks.CAMPFIRE.getDefaultState(),18);
        var be=station(c,owner,pos,"cooking_pot");var task=who.tasks().find(DelightKitchen.class);
        // One ingredient remains in the pantry, one goes into the dish, one stays as seed.
        var chestPos=at.north();var chest=Blocks.CHEST;
        c.assertTrue(Placed.duringPlacement(w,owner.getUuid(),()->w.setBlockState(chestPos,chest.getDefaultState(),18)),"pantry placement refused");
        var stock=(net.minecraft.inventory.Inventory)w.getBlockEntity(chestPos);
        stock.setStack(0,new ItemStack(item("rice"),3));stock.setStack(1,new ItemStack(Items.BOWL,2));stock.markDirty();
        who.tasks().chestKnowledge().remember(who,w,chestPos,stock);
        c.assertTrue(task.prepareAt(who,w,pos,List.of(chestPos)),"heated pot recipe not selected from pantry");
        task.begin(who);
        run(c,who,task,380,()->{
            try{
                c.assertTrue(count(who,item("cooked_rice"))==1,"native pot did not deliver one cooked rice");
                c.assertTrue(count(who,item("rice"))==1&&count(who,Items.BOWL)==0,"incorrect native ingredients or container count");
                c.assertTrue(stock.getStack(0).getCount()==1&&stock.getStack(1).getCount()==1,"pantry overdrawn");
                for(int i=0;i<9;i++)c.assertTrue(slot(be,i).isEmpty(),"native pot not empty after collection");
                ItemStack meal=ItemStack.EMPTY;
                for(int i=0;i<who.bag().size();i++)if(who.bag().getStack(i).isOf(item("cooked_rice"))){meal=who.bag().getStack(i);break;}
                c.assertTrue(Food.eat(who,meal)>0&&count(who,Items.BOWL)==1,"eating meal did not return bowl");
                c.complete();
            }finally{task.end(who);who.discard();w.getServer().getPlayerManager().remove(owner);}
        });
    }
}
