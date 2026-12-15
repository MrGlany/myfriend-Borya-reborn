package net.donila.friend.task;

import java.util.ArrayList;
import net.donila.friend.box.Box;
import net.donila.friend.box.LootrCompatibility;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.meter.Meters;
import net.donila.friend.test.ConnectedTestPlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class LootrGameTests implements FabricGameTest {
    private static BlockPos base(TestContext c) {
        BlockPos at=c.getAbsolutePos(new BlockPos(2,7,2));
        for(int x=-4;x<=4;x++) for(int z=-4;z<=4;z++) {
            c.getWorld().setBlockState(at.add(x,-1,z),Blocks.STONE.getDefaultState(),18);
            for(int y=0;y<3;y++)c.getWorld().setBlockState(at.add(x,y,z),Blocks.AIR.getDefaultState(),18);
        }
        return at;
    }

    private static ServerPlayerEntity owner(TestContext c,BlockPos at) {
        var p=ConnectedTestPlayer.create(c);
        p.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+0.5,0,0);
        return p;
    }

    private static BoryaEntity companion(TestContext c,ServerPlayerEntity owner,BlockPos at) {
        var who=ModEntities.BORYA.create(c.getWorld());
        c.assertTrue(who!=null,"missing Borya");
        who.refreshPositionAndAngles(at.getX()+0.5,at.getY(),at.getZ()+0.5,0,0);
        who.setOnGround(true);
        who.meters().set(Meters.СЫТОСТЬ,10);
        who.meters().set(Meters.ЭНЕРГИЯ,10);
        who.хозяин(owner.getUuid());
        return who;
    }

    private static void place(TestContext c,BlockPos pos,String name) {
        var world=c.getWorld();
        var block=Registries.BLOCK.get(Identifier.of("lootr",name));
        c.assertTrue(block!=Blocks.AIR,"missing native Lootr block "+name);
        world.setBlockState(pos,block.getDefaultState(),18);
        var be=world.getBlockEntity(pos);
        c.assertTrue(be instanceof LootableInventory,"missing Lootr lootable block entity");
        ((LootableInventory)be).setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE,
                Identifier.of("mcfriend_lootrtest","chests/fixture")),12345L);
        be.markDirty();
    }

    private static Inventory open(TestContext c,BoryaEntity who,ServerPlayerEntity owner,BlockPos pos) {
        return LootrCompatibility.openForOwner(who,c.getWorld(),pos,c.getWorld().getBlockEntity(pos),owner);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "realLootrIsolation")
    public void twoOwnersKeepIndependentSavedLoot(TestContext c) {
        c.assertTrue(FabricLoader.getInstance().isModLoaded("lootr"),"real Lootr required");
        var at=base(c);var pos=at.east();
        var first=owner(c,at.north());var second=owner(c,at.south());
        var a=companion(c,first,at);var b=companion(c,second,at);
        try {
            place(c,pos,"lootr_chest");
            c.assertTrue(Box.at(c.getWorld(),pos)==null,"personal chest exposed as shared storage");
            c.assertTrue(open(c,a,second,pos)==null,"wrong owner obtained personal inventory");
            var screen=first.currentScreenHandler;
            Inventory one=open(c,a,first,pos);
            c.assertTrue(one!=null && Box.count(one,s->s.isOf(Items.DIAMOND))==32,"owner loot unavailable");
            c.assertTrue(first.currentScreenHandler==screen,"owner screen hijacked");
            Inventory two=open(c,b,second,pos);
            c.assertTrue(two!=null && two!=one && Box.count(two,s->s.isOf(Items.DIAMOND))==32,"second owner's loot missing or shared");
            var entries=new ArrayList<PendingReturns.Entry>();
            var queue=a.снаряжение().returns();
            c.assertTrue(ЛутаетДанж.take(one,queue,first.getUuid(),a.age+100,entries)==53,"exact owner loot not collected");
            for(var entry:entries)queue.release(a,entry);
            c.assertTrue(Box.count(first.getInventory(),s->s.isOf(Items.DIAMOND))==32,"owner did not receive diamonds");
            c.assertTrue(Box.count(second.getInventory(),s->s.isOf(Items.DIAMOND))==0,"other player received owner's diamonds");
            c.assertTrue(Box.count(two,s->s.isOf(Items.DIAMOND))==32,"other saved inventory changed");
            c.assertTrue(open(c,a,first,pos).isEmpty(),"reopening regenerated removed loot");
            c.complete();
        } finally {
            a.discard();b.discard();
            c.getWorld().getServer().getPlayerManager().remove(first);
            c.getWorld().getServer().getPlayerManager().remove(second);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "realLootrDungeon")
    public void dungeonOrderVisitsChestAndBarrel(TestContext c) {
        var at=base(c);var first=owner(c,at.south());
        var who=companion(c,first,at);
        var world=c.getWorld();var chest=at.east();var barrel=at.west();
        var task=who.tasks().find(ЛутаетДанж.class);
        try {
            place(c,chest,"lootr_chest");place(c,barrel,"lootr_barrel");
            c.assertTrue(ЛутаетДанж.nearbyLoot(world,first.getBlockPos()),"modded dungeon button context missing");
            who.попроситьЛутать();
            c.assertTrue(task.claims(who),"owner order not accepted");
            task.begin(who);
            for(int i=0;i<400 && !task.done(who);i++) {who.age++;task.tick(who);}
            c.assertTrue(task.done(who),"multi-container order stalled");
            task.end(who);
            c.assertTrue(Box.count(first.getInventory(),s->s.isOf(Items.DIAMOND))==64,"only one container looted or wrong delivery");
            c.assertTrue(Box.count(first.getInventory(),s->s.isOf(Items.BREAD))==42,"loot count truncated");
            c.assertTrue(open(c,who,first,chest).isEmpty() && open(c,who,first,barrel).isEmpty(),"remaining personal loot duplicated");
            c.complete();
        } finally {who.discard();world.getServer().getPlayerManager().remove(first);}
    }
}
