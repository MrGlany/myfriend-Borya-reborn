package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.server.world.ServerWorld;
import net.donila.friend.entity.BoryaEntity;

/** The live recipe registry is the source of truth. Bounded tree search chooses
 * a next operation; the bag is re-read after every operation, not a fictional ledger. */
final class CraftRecipePlanner {
    enum Kind { STOCK, CRAFT, SMELT, GATHER, ASK, BLOCKED }
    record Step(Kind kind, Item item, int amount, RecipeEntry<CraftingRecipe> recipe, List<Item> grid, int width, int height, Item raw) {}
    record Choice(int cost, Step step) {}
    private record Pattern(RecipeEntry<CraftingRecipe> craft, Item output, List<Ingredient> ingredients, int width,int height, boolean smelt) {}
    private final Map<Item,List<Pattern>> recipes=new HashMap<>();
    private final Map<Item,Integer> counts=new HashMap<>();
    private final Set<Item> stocks, unavailable;
    private final Set<IdentifierKey> rejected;
    private int budget=1500;
    private final boolean table, furnace, fuel;
    record IdentifierKey(net.minecraft.util.Identifier id) {}
    CraftRecipePlanner(ServerWorld world, Inventory bag, Set<Item> stocks, Set<Item> unavailable,Set<IdentifierKey> rejected,boolean table,boolean furnace,boolean fuel){
        this.stocks=stocks;this.unavailable=unavailable;this.rejected=rejected;this.table=table;this.furnace=furnace;this.fuel=fuel;
        for(int i=0;i<bag.size();i++){var s=bag.getStack(i);if(!s.isEmpty()&&ConstructionRecipes.plain(s,s.getItem()))counts.merge(s.getItem(),s.getCount(),Integer::sum);}
        for(var e:world.getRecipeManager().listAllOfType(RecipeType.CRAFTING)){
            var r=e.value();var out=r.getResult(world.getRegistryManager());var ing=r.getIngredients();
            if(out.isEmpty()||ing.isEmpty()||ing.size()>9||!ConstructionRecipes.plain(out,out.getItem())||rejected.contains(new IdentifierKey(e.id())))continue;
            int w=r instanceof ShapedRecipe shape?shape.getWidth():Math.min(3,ing.size());
            int h=r instanceof ShapedRecipe shape?shape.getHeight():(ing.size()+w-1)/w;
            if(w<1||h<1||w>3||h>3||ing.size()>w*h)continue;
            add(new Pattern(e,out.getItem(),List.copyOf(ing),w,h,false));
        }
        for(var e:world.getRecipeManager().listAllOfType(RecipeType.SMELTING)){
            var r=e.value();var out=r.getResult(world.getRegistryManager());var ing=r.getIngredients();
            if(!out.isEmpty()&&ing.size()==1&&ConstructionRecipes.plain(out,out.getItem()))add(new Pattern(null,out.getItem(),List.copyOf(ing),1,1,true));
        }
        // Registry iteration is not guaranteed ordered; prefer deterministic recipes.
        for(var list:recipes.values())list.sort(Comparator.comparing(p->p.smelt?"":p.craft.id().toString()));
    }
    private void add(Pattern p){recipes.computeIfAbsent(p.output,k->new ArrayList<>()).add(p);}
    private static Step basic(Kind kind,Item item,int amount){return new Step(kind,item,amount,null,List.of(),0,0,Items.AIR);}
    private int have(Item item){return counts.getOrDefault(item,0);}
    Step next(Item target,int amount){Choice c=choose(target,amount,new HashSet<>(),0); return c.step.kind()==Kind.ASK&&c.step.item()==target ? basic(Kind.BLOCKED,target,amount) : c.step;}
    private Choice choose(Item item,int amount,Set<Item> path,int depth){
        int need=Math.max(1,amount-have(item));
        if(depth>=12||--budget<0||!path.add(item))return new Choice(20000,basic(Kind.BLOCKED,item,need));
        Choice best=null;
        if(CraftWork.canGather(item)&&!unavailable.contains(item))best=new Choice(12,basic(Kind.GATHER,item,need));
        for(Pattern pattern:recipes.getOrDefault(item,List.of())){
            if(budget<=0)break;
            if(pattern.smelt&&unavailable.contains(item))continue;
            var used=new HashMap<Item,Integer>();var grid=new ArrayList<Item>();
            Choice first=null;int cost=1;boolean invalid=false;
            for(Ingredient ingredient:pattern.ingredients){
                if(ingredient.isEmpty()){grid.add(Items.AIR);continue;}
                Item selected=null;Choice selectedChoice=null;int lowest=Integer.MAX_VALUE;
                // Prefer physical inventory; otherwise consider ingredient alternatives (tags).
                var options=Arrays.stream(ingredient.getMatchingStacks()).map(ItemStack::getItem).distinct()
                    .sorted(Comparator.comparingInt((Item i)->have(i)-used.getOrDefault(i,0)>0?0:CraftWork.canGather(i)?1:2)
                    .thenComparing(i->net.minecraft.registry.Registries.ITEM.getId(i).toString())).limit(32).toList();
                for(Item option:options){
                    if(budget<=0)break;
                    int required=used.getOrDefault(option,0)+1;
                    Choice c=have(option)>=required?new Choice(0,null):choose(option,required,path,depth+1);
                    if(c.cost<lowest){lowest=c.cost;selected=option;selectedChoice=c;if(lowest<=1)break;}
                }
                if(selected==null||lowest>=20000){invalid=true;break;}
                used.merge(selected,1,Integer::sum);grid.add(selected);cost+=lowest;
                if(first==null&&selectedChoice.step!=null)first=selectedChoice;
                if(cost>=20000){invalid=true;break;}
            }
            if(invalid)continue;
            if(!pattern.smelt&&(pattern.width>2||pattern.height>2)&&!table){
                Choice c=choose(Items.CRAFTING_TABLE,1,path,depth+1);
                if(c.cost>=20000)continue;
                cost+=c.cost;if(first==null)first=c;
            }
            if(pattern.smelt){
                if(!furnace){
                    Choice c=choose(Items.FURNACE,1,path,depth+1);
                    if(c.cost>=20000)continue;
                    cost+=c.cost;if(first==null)first=c;
                }
                if(!fuel){
                    Choice c=choose(Items.COAL,1,path,depth+1);
                    if(c.cost>=20000)continue;
                    cost+=c.cost;if(first==null)first=c;
                }
            }
            Step step=first!=null?first.step:pattern.smelt
                ?new Step(Kind.SMELT,item,1,null,List.of(),0,0,grid.get(0))
                :new Step(Kind.CRAFT,item,1,pattern.craft,List.copyOf(grid),pattern.width,pattern.height,Items.AIR);
            if(best==null||cost<best.cost)best=new Choice(cost,step);
        }
        path.remove(item);
        if(best==null)best=budget<=0 ? new Choice(20000,basic(Kind.BLOCKED,item,need)) : new Choice(1000,basic(Kind.ASK,item,need));
        if(!stocks.contains(item))return new Choice(Math.min(best.cost, 8),basic(Kind.STOCK,item,need));
        return best;
    }
    static boolean craft(BoryaEntity who, ServerWorld world,Step step){
        if(step.recipe==null||who.getWorld()!=world)return false;
        var bag=who.bag();var used=new LinkedHashMap<Integer,Integer>();var grid=new ArrayList<ItemStack>();
        for(Item item:step.grid){
            if(item==Items.AIR){grid.add(ItemStack.EMPTY);continue;}
            int slot=-1;
            for(int i=0;i<bag.size();i++)if(ConstructionRecipes.plain(bag.getStack(i),item)&&bag.getStack(i).getCount()>used.getOrDefault(i,0)){slot=i;break;}
            if(slot<0)return false;
            used.merge(slot,1,Integer::sum);grid.add(bag.getStack(slot).copyWithCount(1));
        }
        while(grid.size()<step.width*step.height)grid.add(ItemStack.EMPTY);
        var input=CraftingRecipeInput.create(step.width,step.height,grid);
        var match=world.getRecipeManager().get(step.recipe.id());
        if(match.isEmpty()||match.get().value()!=step.recipe.value()||!step.recipe.value().matches(input,world))return false;
        var recipe=step.recipe.value();
        var out=recipe.craft(input,world.getRegistryManager());
        if(!ConstructionRecipes.plain(out,step.item))return false;
        var results=new ArrayList<ItemStack>();results.add(out);
        for(var rest:recipe.getRemainder(input))if(!rest.isEmpty())results.add(rest);
        var pending=who.снаряжение().returns();
        if(!pending.hasRoom(results.size()))return false;
        var reserved=new ArrayList<PendingReturns.Entry>();
        for(var result:results){
            var entry=pending.accept(result,null,who.age);
            if(entry==null){reserved.forEach(pending::discard);return false;}reserved.add(entry);
        }
        used.forEach((slot,n)->bag.removeStack(slot,n));bag.markDirty();
        reserved.forEach(e->pending.stowReserved(who,e));
        return true;
    }
}
