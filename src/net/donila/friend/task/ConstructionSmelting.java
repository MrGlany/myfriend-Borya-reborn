package net.donila.friend.task;

import net.donila.friend.build.BuildSkills;
import net.donila.friend.build.Проект;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** A physical furnace operation of the construction task, using actual vanilla cooking.
 * Unfinished or externally changed contents are left in the furnace, never fabricated. */
final class ConstructionSmelting {
    private final FarmApproach approach=new FarmApproach(1200);
    private BlockPos target;
    private FurnaceVisit visit;
    private Проект order;
    private ServerWorld dimension;
    private Item source, result;
    private int outputCount;
    private long deadline;
    private boolean cooking, suspended;
    static Item input(BoryaEntity who,Item output) {
        if(output==Items.GLASS)return Items.SAND;
        if(output==Items.IRON_INGOT) {
            if(ConstructionRecipes.count(who.bag(),Items.IRON_ORE)>0)return Items.IRON_ORE;
            if(ConstructionRecipes.count(who.bag(),Items.DEEPSLATE_IRON_ORE)>0)return Items.DEEPSLATE_IRON_ORE;
            return Items.RAW_IRON;
        }
        return null;
    }
    static boolean hasFuel(BoryaEntity who) {
        for(int i=0;i<who.bag().size();i++) {
            var s=who.bag().getStack(i);
            if(AbstractFurnaceBlockEntity.createFuelTimeMap().getOrDefault(s.getItem(),0)>=200)return true;
        }
        return false;
    }
    static BlockPos find(BoryaEntity who,ServerWorld world) {
        var home=who.дом().дом();
        if(home!=null) {
            BlockPos p=Печка.свободнаяРядом(who,world,BlockPos.ofFloored(home.x(),home.низ(),home.z()),who.запасЖелеза().плавит());
            if(p!=null)return p;
        }
        return Печка.свободнаяРядом(who,world,who.getBlockPos(),who.запасЖелеза().плавит());
    }
    boolean active(){return cooking;}
    void suspend(BoryaEntity who){approach.stop(who);suspended=true;if(!cooking){target=null;visit=null;}}
    private void reset(BoryaEntity who){approach.stop(who);target=null;visit=null;order=null;dimension=null;cooking=false;suspended=false;}
    boolean resume(BoryaEntity who,ServerWorld world,Проект project) {
        if(!cooking)return false;
        if(order!=project||dimension!=world||!BuildSkills.procurement(who)||!java.util.Objects.equals(project.хозяин(),who.хозяин())
                ||world.getTime()>deadline){reset(who);return false;}
        if(suspended){approach.begin(who);suspended=false;}
        var furnace=visit.resolve(who,false);
        if(furnace==null||!noHoppers(world,target)||approach.expired(who)){reset(who);return false;}
        var in=furnace.getStack(0);var out=furnace.getStack(2);
        if(!in.isEmpty()&&(!ConstructionRecipes.plain(in,source)||in.getCount()!=1)
                ||!out.isEmpty()&&(!ConstructionRecipes.plain(out,result)||out.getCount()!=outputCount)
                ||in.isEmpty()&&out.isEmpty()){reset(who);return false;}
        if(out.isEmpty())return true;
        if(!approach.ready(who,world,Vec3d.ofCenter(target),target,null,null))return true;
        furnace=visit.resolve(who,true);
        if(furnace==null){reset(who);return false;}
        out=furnace.getStack(2);
        if(!furnace.getStack(0).isEmpty()||!ConstructionRecipes.plain(out,result)||out.getCount()!=outputCount){reset(who);return false;}
        var left=who.stow(out.copy());
        int moved=out.getCount()-left.getCount();
        if(moved>0){out.decrement(moved);furnace.markDirty();}
        reset(who);return false;
    }
    private static boolean noHoppers(ServerWorld world,BlockPos p) {
        for(var d:net.minecraft.util.math.Direction.values())if(!WorldAccess.available(world,p.offset(d))||world.getBlockState(p.offset(d)).isOf(Blocks.HOPPER))return false;
        return true;
    }
    boolean tick(BoryaEntity who,ServerWorld world,Проект project,Item output) {
        if(cooking)return resume(who,world,project);
        Item raw=input(who,output);
        if(raw==null||!BuildSkills.procurement(who)||ConstructionRecipes.count(who.bag(),raw)==0)return false;
        if(order!=project||dimension!=world||result!=output){reset(who);order=project;dimension=world;result=output;}
        if(target==null){
            target=find(who,world);
            if(target==null&&ConstructionRecipes.count(who.bag(),Items.FURNACE)>0) {
                for(var p:BlockPos.iterateOutwards(who.getBlockPos(),12,3,12)) {
                    if(Math.abs(p.getX()-project.место().getX())<=6&&Math.abs(p.getZ()-project.место().getZ())<=6)continue;
                    if(!WorldAccess.available(world,p)||!WorldAccess.available(world,p.down())||!noHoppers(world,p)
                            ||!ДеревянныеВещи.можноПоставить(world,who,p)||!world.getOtherEntities(who,new net.minecraft.util.math.Box(p)).isEmpty())continue;
                    target=p.toImmutable();break;
                }
            }
            if(target==null){reset(who);return false;}
            approach.begin(who);return true;
        }
        if(approach.expired(who)){reset(who);return false;}
        if(!approach.ready(who,world,Vec3d.ofCenter(target),target,null,null))return true;
        if(Печка.тут(world,target)==null) {
            if(!noHoppers(world,target)||!Печка.поставить(who,world,target)){reset(who);return false;}
        }
        visit=FurnaceVisit.open(world,target,false);
        var furnace=visit==null?null:visit.resolve(who,true);
        if(furnace==null||!noHoppers(world,target)||!visit.inspectFree(who)||!furnace.getStack(1).isEmpty()){
            if(furnace!=null)who.tasks().chestKnowledge().furnaceBusy(who,world,target);
            reset(who);return true;
        }
        var recipeInput=new SingleStackRecipeInput(new ItemStack(raw));
        var match=world.getRecipeManager().getFirstMatch(RecipeType.SMELTING,recipeInput,world);
        if(match.isEmpty()){reset(who);return false;}
        var recipe=match.get().value();
        var actual=recipe.craft(recipeInput,world.getRegistryManager());
        if(!ConstructionRecipes.plain(actual,output)||!NearbyDropPickup.fits(who.bag(),actual)){reset(who);return false;}
        var bag=who.bag();int in=-1,fuel=-1,neededFuel=0;
        int cook=recipe.getCookingTime();
        int remaining=Math.max(0,cook-Печка.горит(world,furnace));
        var fuels=AbstractFurnaceBlockEntity.createFuelTimeMap();
        for(int i=0;i<bag.size();i++){
            var s=bag.getStack(i);
            if(ConstructionRecipes.plain(s,raw))in=i;
            int burn=fuels.getOrDefault(s.getItem(),0);
            if(burn>0&&i!=in&&ConstructionRecipes.plain(s,s.getItem())&&remaining>0){
                int n=(remaining+burn-1)/burn;
                if(s.getCount()>=n&&n<=s.getMaxCount()){fuel=i;neededFuel=n;}
            }
        }
        if(in<0||remaining>0&&(fuel<0||fuel==in)){reset(who);return false;}
        if(remaining>0)furnace.setStack(1,bag.removeStack(fuel,neededFuel));
        furnace.setStack(0,bag.removeStack(in,1));bag.markDirty();furnace.markDirty();
        source=raw;outputCount=actual.getCount();cooking=true;deadline=world.getTime()+Math.max(1200,cook+600);
        approach.begin(who);return true;
    }
}
