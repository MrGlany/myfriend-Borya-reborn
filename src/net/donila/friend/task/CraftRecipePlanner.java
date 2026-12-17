package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.ArrayDeque;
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

/** The live recipe registry is the source of truth. A stock-aware dependency graph chooses
 * a next operation; the bag is re-read after every operation, not a fictional ledger. */
final class CraftRecipePlanner {
    enum Kind { STOCK, CRAFT, SMELT, GATHER, ASK, BLOCKED, UNSUPPORTED }
    record Step(Kind kind, Item item, int amount, RecipeEntry<CraftingRecipe> recipe, List<Item> grid, int width, int height, Item raw) {}
    private record Choice(int cost, Step step) {}
    private static final int IMPOSSIBLE=1_000_000, ASK_COST=10_000;
    private record Pattern(RecipeEntry<CraftingRecipe> craft, Item output, List<Ingredient> ingredients, int width,int height, boolean smelt) {}
    private final Map<Item,List<Pattern>> recipes=new HashMap<>();
    private final Map<Pattern,List<List<Item>>> alternatives=new java.util.IdentityHashMap<>();
    private final Map<Item,Integer> counts=new HashMap<>();
    private final Set<Item> stocks, unavailable;
    
    private final boolean table, furnace, fuel;
    record IdentifierKey(net.minecraft.util.Identifier id) {}
    CraftRecipePlanner(ServerWorld world, Inventory bag, Set<Item> stocks, Set<Item> unavailable,Set<IdentifierKey> rejected,boolean table,boolean furnace,boolean fuel){
        this.stocks=stocks;this.unavailable=unavailable;this.table=table;this.furnace=furnace;this.fuel=fuel;
        for(int i=0;i<bag.size();i++){var s=bag.getStack(i);if(!s.isEmpty()&&ConstructionRecipes.plain(s,s.getItem()))counts.merge(s.getItem(),s.getCount(),Integer::sum);}
        for(var e:world.getRecipeManager().listAllOfType(RecipeType.CRAFTING)){
            var r=e.value();var out=r.getResult(world.getRegistryManager());var ing=r.getIngredients();
            if(out.isEmpty()||ing.isEmpty()||ing.size()>9||!ConstructionRecipes.plain(out,out.getItem())||rejected.contains(new IdentifierKey(e.id())))continue;
            int w=r instanceof ShapedRecipe shape?shape.getWidth():Math.min(3,ing.size());
            int h=r instanceof ShapedRecipe shape?shape.getHeight():(ing.size()+w-1)/w;
            if(!(r instanceof ShapedRecipe)){
                int area=10;
                for(int rw=1;rw<=3;rw++)for(int rh=1;rh<=3;rh++)
                    if(rw*rh>=ing.size()&&rw*rh<area&&r.fits(rw,rh)){w=rw;h=rh;area=w*h;}
                if(area==10)continue;
            }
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
    private List<List<Item>> options(Pattern pattern) {
        return alternatives.computeIfAbsent(pattern,p->p.ingredients.stream().map(ingredient -> ingredient.isEmpty()?List.of(Items.AIR):
            Arrays.stream(ingredient.getMatchingStacks()).map(ItemStack::getItem).distinct()
                .sorted(Comparator.comparing(i->net.minecraft.registry.Registries.ITEM.getId(i).toString())).toList()).toList());
    }

    /** Stock probes are terminal operations, not speculative searches through every
     * possible recipe of an uninspected ingredient. Once a stock probe fails, expand
     * that item in the graph. Positive costs and relaxation handle reversible recipes
     * (blocks/ingots/nuggets, mod conversions) without recursive search or cycle budgets. */
    Step next(Item target,int amount){
        if(!stocks.contains(target))return basic(Kind.STOCK,target,Math.max(1,amount-have(target)));
        if(!recipes.containsKey(target)&&!CraftWork.canGather(target))return basic(Kind.UNSUPPORTED,target,amount);
        var pending=new ArrayDeque<Item>();
        var nodes=new LinkedHashMap<Item,Choice>();
        pending.add(target);
        while(!pending.isEmpty()){
            Item item=pending.removeFirst();
            if(nodes.containsKey(item))continue;
            Choice base=leaf(item,target);
            nodes.put(item,base);
            if(!stocks.contains(item))continue;
            for(var p:recipes.getOrDefault(item,List.of())){
                if(p.smelt&&unavailable.contains(item))continue;
                for(var choices:options(p))for(Item i:choices)if(i!=Items.AIR&&!nodes.containsKey(i))pending.add(i);
                if(!p.smelt&&(p.width>2||p.height>2)&&!table)pending.add(Items.CRAFTING_TABLE);
                if(p.smelt&&!furnace)pending.add(Items.FURNACE);
                if(p.smelt&&!fuel){pending.add(Items.COAL);pending.add(Items.CHARCOAL);}
            }
        }
        // Each pass fixes another level of dependencies. Only exhausted stock items
        // are expanded; catalog size and tag alternatives do not consume a DFS budget.
        for(int pass=0;pass<Math.min(nodes.size(),64);pass++){
            boolean changed=false;
            for(var entry:nodes.entrySet()){
                Item item=entry.getKey();
                if(!stocks.contains(item))continue;
                Choice best=entry.getValue();
                for(var p:recipes.getOrDefault(item,List.of())){
                    if(p.smelt&&unavailable.contains(item))continue;
                    Choice candidate=evaluate(p,nodes,target);
                    if(candidate.cost<best.cost)best=candidate;
                }
                if(best.cost<entry.getValue().cost){entry.setValue(best);changed=true;}
            }
            if(!changed)break;
        }
        var selected=nodes.get(target).step;
        if(selected.kind==Kind.GATHER||selected.kind==Kind.STOCK)
            return basic(selected.kind,selected.item,selected.item==target?Math.max(1,amount-have(target)):selected.amount);
        return selected;
    }
    private Choice leaf(Item item,Item target){
        if(!stocks.contains(item))return new Choice(8,basic(Kind.STOCK,item,1));
        if(CraftWork.canGather(item)&&!unavailable.contains(item))return new Choice(12,basic(Kind.GATHER,item,1));
        boolean hasRecipe=recipes.getOrDefault(item,List.of()).stream().anyMatch(p->!p.smelt||!unavailable.contains(item));
        return item==target||hasRecipe?new Choice(IMPOSSIBLE,basic(Kind.BLOCKED,item,1)):
            new Choice(ASK_COST,basic(Kind.ASK,item,1));
    }
    private Choice evaluate(Pattern p,Map<Item,Choice> nodes,Item target){
        var used=new LinkedHashMap<Item,Integer>();var grid=new ArrayList<Item>();
        int cost=1;
        for(var options:options(p)){
            Item selected=null;int lowest=IMPOSSIBLE;
            for(Item option:options){
                if(option==Items.AIR){selected=option;lowest=0;break;}
                if(option==p.output||option==target)continue;
                int next=used.getOrDefault(option,0)+1;
                Choice c=nodes.get(option);
                int price=have(option)>=next?0:c==null?IMPOSSIBLE:c.cost;
                if(price<lowest){selected=option;lowest=price;if(price==0)break;}
            }
            if(selected==null||cost+lowest>=IMPOSSIBLE)return impossible(p.output);
            grid.add(selected);if(selected!=Items.AIR)used.merge(selected,1,Integer::sum);cost+=lowest;
        }
        if(!p.smelt&&(p.width>2||p.height>2)&&!table)used.merge(Items.CRAFTING_TABLE,1,Integer::sum);
        if(p.smelt&&!furnace)used.merge(Items.FURNACE,1,Integer::sum);
        if(p.smelt&&!fuel){
            Item f=nodes.get(Items.COAL).cost<=nodes.get(Items.CHARCOAL).cost?Items.COAL:Items.CHARCOAL;
            used.merge(f,1,Integer::sum);
        }
        // Recompute total cost including tool/station dependencies and quantities.
        cost=1;Step first=null;int firstCost=IMPOSSIBLE;
        for(var need:used.entrySet()){
            Item item=need.getKey();int missing=need.getValue()-have(item);
            if(missing<=0)continue;
            if(item==p.output||item==target)return impossible(p.output);
            Choice c=nodes.get(item);
            if(c==null||c.cost>=IMPOSSIBLE||cost+(long)c.cost*missing>=IMPOSSIBLE)return impossible(p.output);
            cost+=c.cost*missing;
            // Prefer a concrete stock/gather/craft operation to asking the player.
            if(c.cost<firstCost){
                Step s=c.step;
                first=(s.item==item&&(s.kind==Kind.STOCK||s.kind==Kind.GATHER||s.kind==Kind.ASK))?basic(s.kind,item,missing):s;
                firstCost=c.cost;
            }
        }
        Step step=first!=null?first:p.smelt?new Step(Kind.SMELT,p.output,1,null,List.of(),0,0,grid.get(0)):
            new Step(Kind.CRAFT,p.output,1,p.craft,List.copyOf(grid),p.width,p.height,Items.AIR);
        return new Choice(cost,step);
    }
    private static Choice impossible(Item item){return new Choice(IMPOSSIBLE,basic(Kind.BLOCKED,item,1));}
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

