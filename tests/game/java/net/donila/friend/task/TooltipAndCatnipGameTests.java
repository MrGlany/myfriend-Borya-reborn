package net.donila.friend.task;

import java.util.ArrayList;
import net.donila.friend.compat.CompanionTooltip;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.Placed;
import net.donila.friend.item.ModItems;
import net.donila.friend.item.CatnipBush;
import net.donila.friend.meter.Meters;
import net.donila.friend.test.ConnectedTestPlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class TooltipAndCatnipGameTests implements FabricGameTest {
    private static BoryaEntity companion(TestContext c){
        for(int x=0;x<5;x++)for(int z=0;z<5;z++)c.setBlockState(x,0,z,Blocks.STONE);
        var p=c.getAbsolutePos(new BlockPos(1,1,1));
        var b=ModEntities.BORYA.create(c.getWorld());
        b.refreshPositionAndAngles(p.getX()+0.5,p.getY(),p.getZ()+0.5,0,0);
        b.setOnGround(true);return b;
    }
    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="catnipGarden")
    public void catnipReplantsAndRegrowsWithoutBreaking(TestContext c){
        var w=c.getWorld();var who=companion(c);var owner=ConnectedTestPlayer.create(c);var other=ConnectedTestPlayer.create(c);
        try{
            who.хозяин(owner.getUuid());
            var bed=c.getAbsolutePos(new BlockPos(2,0,2));var pos=bed.up();
            w.setBlockState(bed,Blocks.FARMLAND.getDefaultState());
            who.bag().setStack(0,new ItemStack(ModItems.CATNIP_SEEDS,2));
            c.assertTrue(Земледелие.посадить(w,who,bed,0,true),"catnip seed was not planted");
            c.assertTrue(w.getBlockState(pos).isOf(ModItems.CATNIP_BUSH)&&who.bag().getStack(0).getCount()==1,"incorrect seed consumption");
            c.assertTrue(owner.getUuid().equals(Placed.of(w).containerOwner(pos)),"plant ownership lost");
            var bush=(CatnipBush)ModItems.CATNIP_BUSH;
            var mature=bush.withAge(bush.getMaxAge());
            c.assertFalse(BehaviorMining.harvestCrop(who,w,pos,w.getBlockState(pos)),"immature catnip collected");
            w.setBlockState(pos,mature);
            var loot=new ArrayList<ItemStack>();
            c.assertTrue(BehaviorMining.harvestCrop(who,w,pos,mature,loot::add),"ripe catnip harvest refused");
            c.assertTrue(w.getBlockState(pos).equals(bush.withAge(2)),"bush destroyed or wrong regrowth age");
            int leaves=loot.stream().filter(s->s.isOf(ModItems.CATNIP)).mapToInt(ItemStack::getCount).sum();
            c.assertTrue(leaves>=3&&leaves<=4,"incorrect leaf count");
            c.assertFalse(BehaviorMining.harvestCrop(who,w,pos,mature),"stale ripe state harvested twice");
            w.setBlockState(pos,mature);
            who.хозяин(other.getUuid());
            c.assertFalse(BehaviorMining.harvestCrop(who,w,pos,mature),"foreign catnip harvested");
            who.хозяин(owner.getUuid());
            for(int i=0;i<27&&i<who.bag().size();i++)who.bag().setStack(i,new ItemStack(Items.COBBLESTONE,64));
            c.assertFalse(BehaviorMining.harvestCrop(who,w,pos,mature),"full bag harvested catnip");
            c.assertTrue(w.getBlockState(pos).equals(mature),"refused harvest changed bush");
            c.complete();
        }finally{who.discard();w.getServer().getPlayerManager().remove(owner);w.getServer().getPlayerManager().remove(other);}
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="tooltipPrivacy")
    public void tooltipOnlySendsPrivateMetersToCurrentOwner(TestContext c){
        var w=c.getWorld();var who=companion(c);var owner=ConnectedTestPlayer.create(c);var guest=ConnectedTestPlayer.create(c);
        try{
            owner.refreshPositionAndAngles(who.getX(),who.getY(),who.getZ(),0,0);
            guest.refreshPositionAndAngles(who.getX(),who.getY(),who.getZ(),0,0);
            who.хозяин(owner.getUuid());who.meters().set(Meters.СЫТОСТЬ,4.2);who.meters().set(Meters.ЭНЕРГИЯ,6);
            who.bag().setStack(0,new ItemStack(Items.DIAMOND,17));
            var nbt=new NbtCompound();CompanionTooltip.write(nbt,who,owner);
            var snap=nbt.getCompound(CompanionTooltip.SNAPSHOT_TAG);
            c.assertTrue(snap.getCompound("owner").getInt("satiety")==42&&snap.getCompound("owner").getInt("energy")==60,"owner snapshot incorrect");
            c.assertTrue(CompanionTooltip.lines(nbt,who,owner,false).size()==4,"owner lines missing");
            c.assertTrue(CompanionTooltip.lines(nbt,who,owner,true).size()==5,"detail line missing");
            c.assertTrue(CompanionTooltip.lines(nbt,who,guest,true).size()==1,"cached owner data visible to guest");
            c.assertFalse(nbt.toString().contains("diamond"),"inventory leaked into tooltip");
            CompanionTooltip.write(nbt,who,guest);
            snap=nbt.getCompound(CompanionTooltip.SNAPSHOT_TAG);
            c.assertTrue(!snap.contains("owner")&&!snap.contains("viewer")&&snap.getKeys().size()==2,"guest received private data");
            who.хозяин(guest.getUuid());
            CompanionTooltip.write(nbt,who,owner);
            c.assertFalse(nbt.getCompound(CompanionTooltip.SNAPSHOT_TAG).contains("owner"),"old owner retained access");
            owner.refreshPositionAndAngles(who.getX()+20,who.getY(),who.getZ(),0,0);
            CompanionTooltip.write(nbt,who,owner);
            c.assertFalse(nbt.contains(CompanionTooltip.SNAPSHOT_TAG),"remote request accepted");
            c.complete();
        }finally{who.discard();w.getServer().getPlayerManager().remove(owner);w.getServer().getPlayerManager().remove(guest);}
    }
}
