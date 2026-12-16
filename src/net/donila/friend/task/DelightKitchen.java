package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.donila.friend.skills.BranchPerks;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Optional native kitchen task: one real recipe, owner-attributed idle workstation,
 * actual bag ingredients, native heat/timer/tool wear; never creates a fake player. */
public final class DelightKitchen implements Task {
    private static final String MOD="farmersdelight";
    private static final int SCAN_INTERVAL=100, REST=600, MAX_WAIT=1600, MAX_STATIONS=24;
    private static boolean logged;
    private final FarmApproach approach=new FarmApproach(600);
    private record Plan(RecipeEntry<?> recipe,List<ItemStack> inputs,ItemStack container,ItemStack result,int tool,int ticks){}
    private ServerWorld world;
    private BlockPos target;
    private BlockEntity station;
    private Plan plan;
    private UUID owner;
    private long revision,next,started,actionAt;
    private boolean done,loaded,cutting;
    private BlockPos pantry;
    private List<ItemStack> supplies=List.of();
    private final ДоСундука pantryVisit=new ДоСундука();
    private ItemStack boardInput=ItemStack.EMPTY;
    private long cutAt;
    private final java.util.Set<UUID> cutDrops=new java.util.HashSet<>();
    private final NearbyDropPickup pickup=new NearbyDropPickup(e->cutDrops.contains(e.getUuid()));

    @Override public String name(){return net.donila.friend.talk.Язык.uiRussian("mcfriend.text.delight_kitchen");}
    @Override public String doing(){return net.donila.friend.talk.Язык.uiRussian(cutting?"mcfriend.text.delight_cutting":loaded?"mcfriend.text.delight_cooking":"mcfriend.text.delight_approach");}
    public String statusKey(){return pantry!=null?"mcfriend.status.delight_pantry":!loaded&&boardInput.isEmpty()?"mcfriend.status.delight_approach":cutting?"mcfriend.status.delight_cutting":"mcfriend.status.delight_cooking";}
    public net.minecraft.item.Item statusItem(){
        if(pantry!=null)return net.minecraft.item.Items.CHEST;
        var item=Registries.ITEM.get(id(cutting?"cutting_board":"cooking_pot"));
        return item==net.minecraft.item.Items.AIR?net.minecraft.item.Items.BOWL:item;
    }
    @Override public int rank(){return 10;}

    static boolean installed(){return FabricLoader.getInstance().isModLoaded(MOD);}
    private static Identifier id(String path){return Identifier.of(MOD,path);}
    private static boolean stationType(BlockEntity be,String path){
        return be!=null&&!be.isRemoved()&&Registries.BLOCK_ENTITY_TYPE.getId(be.getType()).equals(id(path));
    }
    private static boolean permitted(BoryaEntity who,ServerWorld world,BlockPos pos){
        return who.хозяин()!=null&&WorldAccess.available(world,pos)
                &&who.хозяин().equals(Placed.of(world).containerOwner(pos))
                &&WorldAccess.explicit(world,who.хозяин(),pos,WorldAccess.Action.CONTAINER)
                &&WorldAccess.autonomous(who,world,pos,WorldAccess.Action.CONTAINER);
    }
    private static Object call(Object object,String method,Class<?>[] types,Object... args) throws ReflectiveOperationException{
        var m=object.getClass().getMethod(method,types);
        if(!m.canAccess(object)&&!m.trySetAccessible())throw new IllegalAccessException(method);
        return m.invoke(object,args);
    }
    private static Object call(Object object,String method)throws ReflectiveOperationException{return call(object,method,new Class<?>[0]);}
    static ItemStack slot(Object inv,int index)throws ReflectiveOperationException{
        return (ItemStack)call(inv,"getStackInSlot",new Class<?>[]{int.class},index);
    }
    private static ItemStack insert(Object inv,int slot,ItemStack stack,boolean simulate)throws ReflectiveOperationException{
        return (ItemStack)call(inv,"insertItem",new Class<?>[]{int.class,ItemStack.class,boolean.class},slot,stack,simulate);
    }
    private static ItemStack extract(Object inv,int slot,int count,boolean simulate)throws ReflectiveOperationException{
        return (ItemStack)call(inv,"extractItem",new Class<?>[]{int.class,int.class,boolean.class},slot,count,simulate);
    }
    private static void warn(Throwable failure){if(!logged){logged=true;McFriend.LOGGER.warn("Farmer's Delight kitchen API refused",failure);}}
    private static boolean empty(Object inv,int slots)throws ReflectiveOperationException{
        for(int i=0;i<slots;i++)if(!slot(inv,i).isEmpty())return false;return true;
    }

    private static boolean plain(ItemStack stack){
        return !stack.isEmpty()&&ItemStack.areItemsAndComponentsEqual(stack,new ItemStack(stack.getItem()));
    }
    private static boolean same(ItemStack a,ItemStack b){return ItemStack.areItemsAndComponentsEqual(a,b);}
    private static int total(Inventory bag,ItemStack stack){
        int n=0;for(int i=0;i<limit(bag);i++)if(same(bag.getStack(i),stack))n+=bag.getStack(i).getCount();return n;
    }

    private static int limit(Inventory bag){return bag instanceof МешокБори?Math.min(27,bag.size()):bag.size();}
    private static int seedReserve(ItemStack stack){return Земледелие.культура(stack)!=null||DelightCrops.riceSeed(stack)?1:0;}

    /** Backtracking is bounded by the six native ingredient slots and a fixed search budget.
     * Reserve at least one plantable item of each species. No named/enchanted inputs. */
    static List<ItemStack> ingredients(Inventory bag,List<Ingredient> ingredients,ItemStack container,int portions){
        if(ingredients.isEmpty()||ingredients.size()>6||portions<1||portions>16)return null;
        var options=new ArrayList<ItemStack>();
        var counts=new ArrayList<Integer>();
        for(int i=0;i<limit(bag);i++){
            ItemStack s=bag.getStack(i);
            if(!plain(s)||options.stream().anyMatch(x->same(x,s)))continue;
            int count=total(bag,s)-seedReserve(s);
            if(!container.isEmpty()&&same(s,container))count-=portions;
            if(count>0){options.add(s.copyWithCount(1));counts.add(count);}
        }
        if(!container.isEmpty()&&(!plain(container)||total(bag,container)<portions))return null;
        var result=new ArrayList<ItemStack>();
        return assign(ingredients,0,options,counts,result,new int[]{1500})?List.copyOf(result):null;
    }
    private static boolean assign(List<Ingredient> ingredients,int at,List<ItemStack> options,List<Integer> counts,List<ItemStack> out,int[] budget){
        if(at==ingredients.size())return true;
        if(--budget[0]<0)return false;
        for(int i=0;i<options.size();i++){
            if(counts.get(i)<=0||!ingredients.get(at).test(options.get(i)))continue;
            counts.set(i,counts.get(i)-1);out.add(options.get(i));
            if(assign(ingredients,at+1,options,counts,out,budget))return true;
            out.removeLast();counts.set(i,counts.get(i)+1);
        }
        return false;
    }

    @SuppressWarnings({"rawtypes","unchecked"})
    private static List<RecipeEntry<?>> recipes(ServerWorld world,String type){
        RecipeType<?> t=Registries.RECIPE_TYPE.get(id(type));
        if(t==null)return List.of();
        return (List)world.getRecipeManager().listAllOfType((RecipeType)t);
    }

    private static Plan cooking(BoryaEntity who,ServerWorld world,Inventory available)throws ReflectiveOperationException{
        Plan best=null;double score=0;
        for(var entry:recipes(world,"cooking").stream().limit(256).toList()){
            Recipe<?> recipe=entry.value();
            ItemStack result=recipe.getResult(world.getRegistryManager());
            if(!Поесть.можноСамому(result)||result.getCount()>16||!plain(result))continue;
            int ticks=(Integer)call(recipe,"getCookTime");
            if(ticks<1||ticks>1200)continue;
            ItemStack container=(ItemStack)call(recipe,"getOutputContainer");
            var inputs=ingredients(available,recipe.getIngredients(),container,result.getCount());
            if(inputs==null)continue;
            // Prefer a nutritious meal; don't convert more edible nutrition into less.
            double gain=Food.restores(result)*result.getCount()-inputs.stream().filter(Поесть::можноСамому).mapToDouble(Food::restores).sum();
            double quality=Food.restores(result)*result.getCount()+gain*2;
            if(gain<0||quality<=score||!((МешокБори)who.bag()).canFitAll(List.of(result)))continue;
            best=new Plan(entry,inputs,container.copyWithCount(container.isEmpty()?0:result.getCount()),result.copy(),-1,ticks);
            score=quality;
        }
        return best;
    }

    private static Plan cutting(BoryaEntity who,ServerWorld world,Inventory available)throws ReflectiveOperationException{
        for(var entry:recipes(world,"cutting").stream().limit(256).toList()){
            var recipe=entry.value();var result=recipe.getResult(world.getRegistryManager());
            if((!Поесть.можноСамому(result)&&!DelightCrops.riceSeed(result))||!plain(result)||recipe.getIngredients().size()!=1)continue;
            var input=ingredients(available,recipe.getIngredients(),ItemStack.EMPTY,1);
            if(input==null)continue;
            ItemStack source=input.getFirst();
            String path=Registries.ITEM.getId(source.getItem()).getPath();
            // Kitchen ingredients only; never strip logs, salvage equipment or slice a player's valuables.
            if(!(Готовит.сырое(source)||java.util.Set.of("cabbage","rice_panicle","cooked_beef","cooked_porkchop","cooked_chicken","cooked_mutton","cooked_cod","cooked_salmon","bread").contains(path)))continue;
            if(Food.restores(result)*result.getCount()<Food.restores(source)&&!Готовит.сырое(source)&&!path.equals("rice_panicle"))continue;
            Ingredient tool=(Ingredient)call(recipe,"getTool");
            for(int i=0;i<who.bag().size();i++){
                ItemStack stack=who.bag().getStack(i);var toolId=Registries.ITEM.getId(stack.getItem());
                if(stack.isEmpty()||!toolId.getNamespace().equals(MOD)||!toolId.getPath().endsWith("_knife")||!tool.test(stack))continue;
                if(!((МешокБори)who.bag()).canFitAll(List.of(result)))continue;
                return new Plan(entry,input,ItemStack.EMPTY,result.copy(),i,20);
            }
        }
        return null;
    }

    private static List<BlockEntity> nearby(BoryaEntity who,ServerWorld world){
        var home=who.дом().дом();if(home==null)return List.of();
        var result=new ArrayList<BlockEntity>();
        var center=who.getBlockPos();
        for(int x=(center.getX()-16)>>4;x<=(center.getX()+16)>>4;x++)for(int z=(center.getZ()-16)>>4;z<=(center.getZ()+16)>>4;z++){
            var chunk=world.getChunkManager().getWorldChunk(x,z,false);
            if(chunk==null)continue;
            for(var be:chunk.getBlockEntities().values()){
                BlockPos p=be.getPos();
                if(p.getSquaredDistance(center)>256||!BoryaBed.вДоме(home,p)||!permitted(who,world,p))continue;
                if(stationType(be,"cooking_pot")||stationType(be,"cutting_board"))result.add(be);
            }
        }
        return result.stream().sorted(Comparator.comparingDouble(b->b.getPos().getSquaredDistance(center))).limit(MAX_STATIONS).toList();
    }

    private static boolean pantryAllowed(BoryaEntity who,ServerWorld w,BlockPos pos){
        if(!permitted(who,w,pos))return false;
        BlockPos other=net.donila.friend.box.Box.otherHalf(w,pos);
        return (other==null||permitted(who,w,other))
                &&(net.donila.friend.box.Box.autonomousAt(who,w,pos)!=null||SophisticatedStock.candidate(who,w,pos));
    }
    private static Inventory combine(Inventory bag,Inventory known){
        var combined=new net.minecraft.inventory.SimpleInventory(limit(bag)+Math.min(128,known.size()));
        for(int i=0;i<limit(bag);i++)combined.setStack(i,bag.getStack(i).copy());
        for(int i=0;i<Math.min(128,known.size());i++)combined.setStack(limit(bag)+i,known.getStack(i).copy());
        return combined;
    }
    private static List<ItemStack> missing(Inventory bag,Plan plan){
        var required=new java.util.LinkedHashMap<net.minecraft.item.Item,Integer>();
        for(ItemStack item:plan.inputs())required.merge(item.getItem(),1,Integer::sum);
        if(!plan.container().isEmpty())required.merge(plan.container().getItem(),plan.container().getCount(),Integer::sum);
        var result=new ArrayList<ItemStack>();
        for(var e:required.entrySet()){
            ItemStack stack=new ItemStack(e.getKey());
            int count=e.getValue()+seedReserve(stack)-total(bag,stack);
            if(count>0)result.add(stack.copyWithCount(count));
        }
        return result;
    }
    private Plan fromPantry(BoryaEntity who,ServerWorld w,boolean cut,List<BlockPos> positions)throws ReflectiveOperationException{
        for(BlockPos pos:positions.stream().limit(8).toList()){
            if(!pantryAllowed(who,w,pos))continue;
            Inventory known=ChestKnowledge.remembered(who,w,pos);
            if(known==null)continue;
            Inventory available=combine(who.bag(),known);
            Plan candidate=cut?cutting(who,w,available):cooking(who,w,available);
            if(candidate==null)continue;
            List<ItemStack> need=missing(who.bag(),candidate);
            if(need.isEmpty()||!((МешокБори)who.bag()).canFitAll(need))continue;
            if(need.stream().anyMatch(stack->total(known,stack)<stack.getCount()))continue;
            pantry=pos.toImmutable();supplies=List.copyOf(need);return candidate;
        }
        return null;
    }
    @Override public boolean claims(BoryaEntity who){
        if(who.tasks().current()==this)return !done;
        if(!installed()||!(who.getWorld() instanceof ServerWorld w)||who.ordered()||who.isSleeping()||who.вОбмороке()
                ||who.isTouchingWater()||who.fleeing()||who.isOnFire()||who.хозяин()==null||!who.уДома()
                ||!BranchPerks.есть("garden","wooden_hoe")||Поесть.запас(who)>24)return false;
        if(world!=w){world=w;next=0;}
        if(w.getTime()<next)return false;next=w.getTime()+SCAN_INTERVAL;
        try{
            var stations=nearby(who,w);
            if(stations.isEmpty())return false;
            Plan cook=null,cut=null;
            pantry=null;supplies=List.of();
            boolean triedCook=false,triedCut=false;
            var stores=ДеревянныеВещи.складыДома(who,w);
            for(var be:stations){
                if(stationType(be,"cooking_pot")&&Boolean.TRUE.equals(call(be,"isHeated"))&&empty(call(be,"getInventory"),9)){
                    if(!triedCook){triedCook=true;cook=cooking(who,w,who.bag());if(cook==null)cook=fromPantry(who,w,false,stores);}
                    if(cook!=null){select(be,cook,false);return true;}
                }
            }
            for(var be:stations){
                if(stationType(be,"cutting_board")&&Boolean.TRUE.equals(call(be,"isEmpty"))){
                    if(!triedCut){triedCut=true;cut=cutting(who,w,who.bag());if(cut==null)cut=fromPantry(who,w,true,stores);}
                    if(cut!=null){select(be,cut,true);return true;}
                }
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError failure){warn(failure);}
        return false;
    }
    /** Same native recipe/station selection used by the scheduler and production GameTests. */
    boolean prepareAt(BoryaEntity who,ServerWorld w,BlockPos pos){
        return prepareAt(who,w,pos,List.of());
    }
    boolean prepareAt(BoryaEntity who,ServerWorld w,BlockPos pos,List<BlockPos> stores){
        if(!installed()||!permitted(who,w,pos))return false;
        pantry=null;supplies=List.of();
        try{
            var be=w.getBlockEntity(pos);Plan selected=null;boolean cut=false;
            if(stationType(be,"cooking_pot")&&Boolean.TRUE.equals(call(be,"isHeated"))&&empty(call(be,"getInventory"),9)){
                selected=cooking(who,w,who.bag());if(selected==null)selected=fromPantry(who,w,false,stores);
            }else if(stationType(be,"cutting_board")&&Boolean.TRUE.equals(call(be,"isEmpty"))){
                cut=true;selected=cutting(who,w,who.bag());if(selected==null)selected=fromPantry(who,w,true,stores);
            }
            if(selected==null)return false;
            world=w;select(be,selected,cut);return true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError failure){warn(failure);return false;}
    }
    private void select(BlockEntity be,Plan p,boolean cut){station=be;target=be.getPos().toImmutable();plan=p;cutting=cut;}
    @Override public void begin(BoryaEntity who){
        owner=who.хозяин();revision=who.interactionRevision();done=false;loaded=false;cutDrops.clear();boardInput=ItemStack.EMPTY;
        started=world.getTime();actionAt=started;if(pantry!=null)pantryVisit.начатьДом(who,pantry);else approach.begin(who);
    }
    private boolean valid(BoryaEntity who){
        return station!=null&&target!=null&&who.getWorld()==world&&owner!=null&&owner.equals(who.хозяин())
                &&revision==who.interactionRevision()&&permitted(who,world,target)&&world.getBlockEntity(target)==station
                &&stationType(station,cutting?"cutting_board":"cooking_pot");
    }
    private boolean reachable(BoryaEntity who){return valid(who)&&FarmApproach.reachable(who,world,Vec3d.ofCenter(target),target);}

    private static ItemStack take(Inventory bag,ItemStack want){
        for(int i=0;i<27&&i<bag.size();i++)if(same(bag.getStack(i),want))return bag.removeStack(i,1);
        return ItemStack.EMPTY;
    }
    private static void returnBag(BoryaEntity who,ItemStack stack){
        if(stack.isEmpty())return;
        ItemStack left=who.stow(stack);
        if(!left.isEmpty()&&who.getWorld() instanceof ServerWorld w)
            net.donila.friend.drop.DeathReturns.of(w).retain(who.getBlockPos(),left,who.хозяин());
    }

    /** Recheck every ingredient and container before loading; if native insertion fails,
     * only roll back slots this visit filled. No other inventory is touched. */
    private boolean loadPot(BoryaEntity who,Object inv)throws ReflectiveOperationException{
        if(!reachable(who)||!empty(inv,9)||!Boolean.TRUE.equals(call(station,"isHeated")))return false;
        var recipe=plan.recipe().value();
        var fresh=ingredients(who.bag(),recipe.getIngredients(),plan.container(),plan.result().getCount());
        if(fresh==null)return false;
        for(int i=0;i<fresh.size();i++)if(!insert(inv,i,fresh.get(i),true).isEmpty())return false;
        if(!plan.container().isEmpty()&&!insert(inv,7,plan.container(),true).isEmpty())return false;
        var filled=new ArrayList<Integer>();
        try{
            for(int i=0;i<fresh.size();i++){
                ItemStack removed=take(who.bag(),fresh.get(i));if(removed.isEmpty())return false;
                ItemStack rem=insert(inv,i,removed,false);
                if(!rem.isEmpty()){returnBag(who,rem);return false;}filled.add(i);
            }
            if(!plan.container().isEmpty())for(int i=0;i<plan.container().getCount();i++){
                ItemStack removed=take(who.bag(),plan.container());if(removed.isEmpty())return false;
                ItemStack rem=insert(inv,7,removed,false);
                if(!rem.isEmpty()){returnBag(who,rem);return false;}
                if(!filled.contains(7))filled.add(7);
            }
            loaded=true;return true;
        }finally{
            if(!loaded&&reachable(who))for(int slot:filled){
                ItemStack in=slot(inv,slot);
                if(!in.isEmpty())returnBag(who,extract(inv,slot,in.getCount(),false));
            }
        }
    }

    private boolean prepareBoard(BoryaEntity who)throws ReflectiveOperationException{
        if(!reachable(who)||!Boolean.TRUE.equals(call(station,"isEmpty")))return false;
        var fresh=ingredients(who.bag(),plan.recipe().value().getIngredients(),ItemStack.EMPTY,1);
        if(fresh==null||plan.tool()<0||plan.tool()>=who.bag().size())return false;
        ItemStack knife=who.bag().getStack(plan.tool());
        if(knife.isEmpty()||!((Ingredient)call(plan.recipe().value(),"getTool")).test(knife))return false;
        if(!Boolean.TRUE.equals(call(station,"canAddItem",new Class<?>[]{ItemStack.class},fresh.getFirst())))return false;
        ItemStack input=take(who.bag(),fresh.getFirst());if(input.isEmpty())return false;
        ItemStack rem=(ItemStack)call(station,"addItem",new Class<?>[]{ItemStack.class},input);
        if(!rem.isEmpty()){returnBag(who,rem);return false;}
        boardInput=input.copy();cutAt=world.getTime()+12;
        who.showOffhand(this,knife.copyWithCount(1));who.swingHand(Hand.MAIN_HAND);return true;
    }
    private boolean cut(BoryaEntity who)throws ReflectiveOperationException{
        if(!reachable(who)||boardInput.isEmpty()||!same((ItemStack)call(station,"getStoredItem"),boardInput)
                ||((ItemStack)call(station,"getStoredItem")).getCount()!=1)return false;
        ItemStack knife=who.bag().getStack(plan.tool());
        if(knife.isEmpty()||!((Ingredient)call(plan.recipe().value(),"getTool")).test(knife))return false;
        var bounds=new Box(target).expand(2);
        var before=world.getEntitiesByClass(ItemEntity.class,bounds,e->true).stream().map(ItemEntity::getUuid).collect(java.util.stream.Collectors.toSet());
        who.showOffhand(this,knife.copyWithCount(1));
        boolean success=Boolean.TRUE.equals(call(station,"processStoredItemUsingTool",new Class<?>[]{ItemStack.class,PlayerEntity.class},knife,null));
        if(knife.isEmpty())who.bag().setStack(plan.tool(),ItemStack.EMPTY);
        who.bag().markDirty();
        if(!success){
            // End() returns only the exact, still present, one-item board input.
            return false;
        }
        for(ItemEntity e:world.getEntitiesByClass(ItemEntity.class,bounds,item->!before.contains(item.getUuid())))cutDrops.add(e.getUuid());
        boardInput=ItemStack.EMPTY;pickup.scanNow();who.swingHand(Hand.MAIN_HAND);return true;
    }

    @Override public void tick(BoryaEntity who){
        if(done||!valid(who)||world.getTime()-started>MAX_WAIT||who.ordered()||who.fleeing()||who.isOnFire()){done=true;return;}
        try{
            if(pantry!=null){
                if(!pantryAllowed(who,world,pantry)){done=true;return;}
                var result=pantryVisit.тикДом(world,who,visit->{
                    if(!pantryAllowed(who,world,pantry))return;
                    for(ItemStack need:supplies){
                        int still=missing(who.bag(),plan).stream().filter(x->same(x,need)).mapToInt(ItemStack::getCount).sum();
                        if(still>0)visit.moveToBag(who,x->same(x,need),Math.min(still,need.getCount()));
                    }
                });
                if(result==ДоСундука.Итог.ИДЁТ)return;
                pantryVisit.закрыть(world);pantryVisit.стоп(who);pantry=null;supplies=List.of();
                if(result!=ДоСундука.Итог.ГОТОВО||!missing(who.bag(),plan).isEmpty()){done=true;return;}
                approach.begin(who);return;
            }
            if(cutting&&loaded){
                if(cutDrops.isEmpty()||world.getTime()-actionAt>20&&!pickup.hasNearby(who,world)&&!pickup.active()){done=true;return;}
                if(world.getTime()-actionAt>100){done=true;return;}
                pickup.tick(who,world,()->approach.stop(who));return;
            }
            if(!loaded){
                if(approach.expired(who)){done=true;return;}
                if(!approach.ready(who,world,Vec3d.ofCenter(target).add(0,cutting?-0.25:0,0),target,null,null))return;
                if(!reachable(who)){done=true;return;}
                if(cutting){
                    if(boardInput.isEmpty()){if(!prepareBoard(who))done=true;return;}
                    if(world.getTime()<cutAt)return;
                    loaded=cut(who);done=!loaded;actionAt=world.getTime();return;
                }
                if(!loadPot(who,call(station,"getInventory"))){done=true;return;}
                who.swingHand(Hand.MAIN_HAND);actionAt=world.getTime();return;
            }
            if(!reachable(who)){done=true;return;}
            if((world.getTime()-actionAt)%20!=0)return;
            who.eyes().workAt(Vec3d.ofCenter(target),8,false);
            Object inv=call(station,"getInventory");ItemStack out=slot(inv,8);
            if(!out.isEmpty()){
                // Only collect the one planned batch, never a pre-existing or different meal.
                if(!same(out,plan.result())||out.getCount()!=plan.result().getCount()){done=true;return;}
                for(int i=0;i<8;i++)if(!slot(inv,i).isEmpty()){done=true;return;}
                ItemStack simulated=extract(inv,8,out.getCount(),true);
                if(!((МешокБори)who.bag()).canFitAll(List.of(simulated))){done=true;return;}
                ItemStack taken=extract(inv,8,out.getCount(),false);returnBag(who,taken);
                if(!taken.isEmpty())who.swingHand(Hand.MAIN_HAND);
                done=true;
            }else if(world.getTime()-actionAt>plan.ticks()+200||!Boolean.TRUE.equals(call(station,"isHeated")))done=true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError failure){warn(failure);done=true;}
    }
    @Override public boolean done(BoryaEntity who){return done||who.getWorld()!=world;}
    @Override public void end(BoryaEntity who){
        if(cutting&&!boardInput.isEmpty()&&reachable(who))try{
            ItemStack stored=(ItemStack)call(station,"getStoredItem");
            if(stored.getCount()==1&&same(stored,boardInput))returnBag(who,(ItemStack)call(station,"removeItem"));
        }catch(ReflectiveOperationException|RuntimeException|LinkageError failure){warn(failure);}
        boardInput=ItemStack.EMPTY;
        if(world!=null)pantryVisit.закрыть(world);
        pantryVisit.стоп(who);pantry=null;supplies=List.of();
        approach.stop(who);pickup.clear(who);who.clearOffhand(this);cutDrops.clear();
        // An interrupted pot remains a normal owner-owned cooking pot. Never reclaim a stale batch
        // after another task, a restart or a changed owner.
        next=world==null?0:world.getTime()+REST;station=null;target=null;plan=null;loaded=false;
    }
}
