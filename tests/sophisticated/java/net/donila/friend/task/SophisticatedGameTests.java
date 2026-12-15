package net.donila.friend.task;

import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.Placed;
import net.donila.friend.meter.Meters;
import net.donila.friend.test.ConnectedTestPlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class SophisticatedGameTests implements FabricGameTest {
    private static BlockPos base(TestContext c) {
        var at=c.getAbsolutePos(new BlockPos(2,7,2));
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
            c.getWorld().setBlockState(at.add(x,-1,z),Blocks.STONE.getDefaultState(),18);
            for(int y=0;y<3;y++)c.getWorld().setBlockState(at.add(x,y,z),Blocks.AIR.getDefaultState(),18);
        }
        return at;
    }

    private static BoryaEntity companion(TestContext c,ServerPlayerEntity player,BlockPos at) {
        var who=ModEntities.BORYA.create(c.getWorld());
        c.assertTrue(who!=null,"missing Borya");
        who.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+0.5,0,0);
        who.setOnGround(true);
        who.meters().set(Meters.СЫТОСТЬ,10);
        who.meters().set(Meters.ЭНЕРГИЯ,10);
        who.хозяин(player.getUuid());
        return who;
    }

    private static void place(TestContext c,ServerPlayerEntity player,BlockPos pos,String id) {
        var world=c.getWorld();
        var block=Registries.BLOCK.get(Identifier.of(id));
        c.assertTrue(block!=Blocks.AIR,"missing native block "+id);
        c.assertTrue(Placed.duringPlacement(world,player.getUuid(),()->world.setBlockState(pos,block.getDefaultState(),18)),
                "native block placement failed");
        c.assertTrue(player.getUuid().equals(Placed.of(world).containerOwner(pos)),"placement ownership not recorded");
        if(id.equals("sophisticatedbackpacks:backpack")){
            try {
                var be=world.getBlockEntity(pos);
                var item=Registries.ITEM.get(Identifier.of(id));
                c.assertTrue(item!=Items.AIR,"missing native backpack item");
                be.getClass().getMethod("setBackpack",ItemStack.class).invoke(be,new ItemStack(item));
            } catch(ReflectiveOperationException e){throw new AssertionError("native backpack initialization",e);}
        }
    }

    private static long count(Storage<ItemVariant> storage,ItemVariant variant){
        long n=0;for(var view:storage)if(variant.equals(view.getResource()))n+=view.getAmount();return n;
    }

    private static void roundTrip(TestContext c,String id) {
        var at=base(c);var world=c.getWorld();var pos=at.east();
        var owner=ConnectedTestPlayer.create(c);
        var other=ConnectedTestPlayer.create(c);
        var who=companion(c,owner,at);var stranger=companion(c,other,at);
        try {
            place(c,owner,pos,id);
            Storage<ItemVariant> nativeStore=ItemStorage.SIDED.find(world,pos,Direction.WEST);
            c.assertTrue(nativeStore!=null,"native sided storage missing: "+id);
            ItemStack named=new ItemStack(Items.DIAMOND);
            named.set(DataComponentTypes.CUSTOM_NAME,Text.literal("integration fixture"));
            ItemVariant variant=ItemVariant.of(named);
            try(Transaction tx=Transaction.openOuter()){
                c.assertTrue(nativeStore.insert(variant,20,tx)==20,"native fixture insert refused");
                tx.commit();
            }
            c.assertTrue(!SophisticatedStock.candidate(stranger,world,pos),"foreign storage accepted");
            var visit=ContainerVisit.openHome(world,pos,who);
            c.assertTrue(visit!=null&&visit.modded(),"owner native visit refused: "+id);
            c.assertTrue(visit.inventory(who)==null,"native inventory exposed to legacy writes");
            c.assertTrue(visit.moveToBag(who,s->ItemStack.areItemsAndComponentsEqual(s,named),7)==7,
                    "exact withdrawal failed: "+id);
            c.assertTrue(count(nativeStore,variant)==13 && Box.count(who.bag(),s->ItemStack.areItemsAndComponentsEqual(s,named))==7,
                    "component or quantity mismatch");
            int slot=-1;
            for(int i=0;i<who.bag().size();i++)if(ItemStack.areItemsAndComponentsEqual(who.bag().getStack(i),named)){slot=i;break;}
            c.assertTrue(slot>=0 && visit.deposit(who,slot,3)==3,"exact return failed");
            c.assertTrue(count(nativeStore,variant)==16 && Box.count(who.bag(),s->ItemStack.areItemsAndComponentsEqual(s,named))==4,
                    "deposit lost or duplicated items");
            who.хозяин(other.getUuid());
            c.assertTrue(visit.moveToBag(who,s->true,1)==0 && count(nativeStore,variant)==16,"stale ownership granted access");
            visit.close();
            c.complete();
        } finally {
            who.discard();stranger.discard();
            world.getServer().getPlayerManager().remove(owner);
            world.getServer().getPlayerManager().remove(other);
        }
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="realSophisticatedChest")
    public void chest(TestContext c){roundTrip(c,"sophisticatedstorage:chest");}

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="realSophisticatedBarrel")
    public void barrel(TestContext c){roundTrip(c,"sophisticatedstorage:barrel");}

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="realSophisticatedBackpack")
    public void backpack(TestContext c){roundTrip(c,"sophisticatedbackpacks:backpack");}
}
