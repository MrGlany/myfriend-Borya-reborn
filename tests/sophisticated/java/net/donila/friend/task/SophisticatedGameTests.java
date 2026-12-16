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

    private static void invoke(Object target,String method,Class<?> parameter,Object argument){
        try {
            if(parameter==null)target.getClass().getMethod(method).invoke(target);
            else target.getClass().getMethod(method,parameter).invoke(target,argument);
        } catch(ReflectiveOperationException failure){throw new AssertionError(method,failure);}
    }

    private static void seed(TestContext c,Storage<ItemVariant> store,ItemVariant variant,int amount){
        c.assertTrue(store!=null,"native storage missing");
        try(Transaction tx=Transaction.openOuter()){
            c.assertTrue(store.insert(variant,amount,tx)==amount,"native seed rejected");
            tx.commit();
        }
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="realModStockThemes")
    public void modNamespacesStayTogether(TestContext c) {
        var chest=Registries.ITEM.get(Identifier.of("sophisticatedstorage:chest"));
        var barrel=Registries.ITEM.get(Identifier.of("sophisticatedstorage:barrel"));
        var backpack=Registries.ITEM.get(Identifier.of("sophisticatedbackpacks:backpack"));
        c.assertTrue(chest!=Items.AIR&&barrel!=Items.AIR&&backpack!=Items.AIR,"missing mod items");
        var inv=new net.minecraft.inventory.SimpleInventory(4);
        inv.setStack(0,new ItemStack(chest));
        inv.setStack(1,new ItemStack(backpack));
        var profile=new StockSorting.Profile(inv);
        c.assertTrue(profile.affinity(new ItemStack(barrel))>0,"same mod rejected");
        c.assertTrue(profile.affinity(new ItemStack(Items.CHEST))==0,"vanilla polluted mod-only chest");
        c.assertTrue(profile.affinity(new ItemStack(net.donila.friend.item.ModItems.CATNIP))==0,"unrelated mod accepted");
        c.complete();
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="realSophisticatedLocked")
    public void fullBagAndLockedChest(TestContext c) {
        var at=base(c);var world=c.getWorld();var pos=at.east();var owner=ConnectedTestPlayer.create(c);
        var who=companion(c,owner,at);
        try{
            place(c,owner,pos,"sophisticatedstorage:chest");
            var nativeStore=ItemStorage.SIDED.find(world,pos,Direction.WEST);
            var diamond=ItemVariant.of(Items.DIAMOND);
            seed(c,nativeStore,diamond,20);
            who.bag().setStack(0,new ItemStack(Items.DIAMOND,60));
            for(int i=1;i<27;i++)who.bag().setStack(i,new ItemStack(Items.BREAD,64));
            var visit=ContainerVisit.openHome(world,pos,who);
            c.assertTrue(visit!=null,"native visit missing");
            c.assertTrue(visit.moveToBag(who,st->st.isOf(Items.DIAMOND),20)==4,
                    "partial bag capacity not respected");
            c.assertTrue(visit.moveToBag(who,st->st.isOf(Items.DIAMOND),20)==0
                    && count(nativeStore,diamond)==16 && who.bag().getStack(0).getCount()==64,
                    "full bag lost or duplicated native items");
            invoke(world.getBlockEntity(pos),"toggleLock",null,null);
            c.assertTrue(visit.deposit(who,1,16)==0 && who.bag().getStack(1).getCount()==64,
                    "locked native storage accepted a new item type or lost it");
            c.assertTrue(visit.deposit(who,0,3)==3 && who.bag().getStack(0).getCount()==61,
                    "locked native storage rejected existing item type");
            visit.close();
            var fresh=ItemStorage.SIDED.find(world,pos,Direction.WEST);
            c.assertTrue(count(fresh,diamond)==19 && count(fresh,ItemVariant.of(Items.BREAD))==0,
                    "native lock/quantity mismatch");
            c.complete();
        }finally{who.discard();world.getServer().getPlayerManager().remove(owner);}
    }

    private static void pair(TestContext c,ServerPlayerEntity owner,ServerPlayerEntity secondOwner,BlockPos main,BlockPos second) {
        var world=c.getWorld();
        place(c,owner,main,"sophisticatedstorage:chest");
        place(c,secondOwner,second,"sophisticatedstorage:chest");
        var type=net.minecraft.state.property.Properties.CHEST_TYPE;
        var facing=net.minecraft.state.property.Properties.HORIZONTAL_FACING;
        var right=net.minecraft.block.enums.ChestType.RIGHT;
        var left=net.minecraft.block.enums.ChestType.LEFT;
        // NORTH + LEFT connects east; explicitly use native join to initialize its shared wrapper.
        world.setBlockState(main,world.getBlockState(main).with(facing,Direction.NORTH).with(type,left),18);
        world.setBlockState(second,world.getBlockState(second).with(facing,Direction.NORTH).with(type,right),18);
        var m=world.getBlockEntity(main);var child=world.getBlockEntity(second);
        invoke(child,"joinWithChest",m.getClass(),m);
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="realSophisticatedDouble")
    public void doubleChestChecksBothOwnersAndLink(TestContext c){
        var at=base(c);var world=c.getWorld();var main=at.east();var other=main.east();
        var owner=ConnectedTestPlayer.create(c);var stranger=ConnectedTestPlayer.create(c);
        var who=companion(c,owner,at);var second=companion(c,stranger,at);
        try{
            pair(c,owner,stranger,main,other);
            c.assertTrue(!SophisticatedStock.candidate(who,world,main)&&!SophisticatedStock.candidate(second,world,other),
                    "mixed ownership double chest was accessible");
            // Remove both and create a fresh, entirely owner-attributed double.
            world.setBlockState(other,Blocks.AIR.getDefaultState(),18);
            world.setBlockState(main,Blocks.AIR.getDefaultState(),18);
            pair(c,owner,owner,main,other);
            var nativeStore=ItemStorage.SIDED.find(world,main,Direction.WEST);
            var diamond=ItemVariant.of(Items.DIAMOND);
            seed(c,nativeStore,diamond,12);
            var visit=ContainerVisit.openHome(world,main,who);
            c.assertTrue(visit!=null && visit.modded(),"owned double chest refused");
            var firstLid=net.donila.friend.net.SophisticatedLidVisual.animator(world.getBlockEntity(main));
            c.assertTrue(firstLid!=null && net.donila.friend.net.SophisticatedLidVisual.active(world.getBlockEntity(main))
                    && net.donila.friend.net.SophisticatedLidVisual.active(world.getBlockEntity(other)),
                    "native double chest did not publish both lid visuals");
            firstLid.setOpen(true);firstLid.step();
            c.assertTrue(firstLid.getProgress(1.0f)>0,"native animator did not open");
            firstLid.setOpen(false);firstLid.step();
            c.assertTrue(visit.moveToBag(who,st->st.isOf(Items.DIAMOND),5)==5
                    && count(nativeStore,diamond)==7,"double chest exact transfer failed");
            c.assertTrue(net.donila.friend.home.StockAccess.marked(world,main,owner.getUuid())
                    && !net.donila.friend.home.StockAccess.marked(world,other,owner.getUuid()),"double chest should have one owner paw");
            Placed.of(world).setStockAccess(other,owner.getUuid(),false);
            c.assertTrue(!SophisticatedStock.candidate(who,world,main)&&!SophisticatedStock.candidate(who,world,other)
                    && !net.donila.friend.home.StockAccess.marked(world,main,owner.getUuid())
                    && visit.moveToBag(who,st->true,1)==0,"secondary denial bypassed primary visit");
            Placed.of(world).setStockAccess(other,owner.getUuid(),true);
            c.assertTrue(SophisticatedStock.candidate(who,world,main),"double chest permission not restored");
            invoke(world.getBlockEntity(other),"setMainPos",BlockPos.class,at.west());
            c.assertTrue(visit.moveToBag(who,st->true,1)==0 && count(nativeStore,diamond)==7,
                    "invalid native link did not invalidate visit");
            visit.close();c.complete();
        }finally{
            who.discard();second.discard();world.getServer().getPlayerManager().remove(owner);world.getServer().getPlayerManager().remove(stranger);
        }
    }

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="realSophisticatedChest")
    public void chest(TestContext c){roundTrip(c,"sophisticatedstorage:chest");}

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="realSophisticatedBarrel")
    public void barrel(TestContext c){roundTrip(c,"sophisticatedstorage:barrel");}

    @GameTest(templateName=FabricGameTest.EMPTY_STRUCTURE,batchId="realSophisticatedBackpack")
    public void backpack(TestContext c){roundTrip(c,"sophisticatedbackpacks:backpack");}
}
