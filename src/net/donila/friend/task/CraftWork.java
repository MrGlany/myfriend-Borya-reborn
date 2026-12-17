package net.donila.friend.task;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.MineRequests;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.wheel.Wheel;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** One normal scheduler task, sharing physical stock, material search and furnace operations. */
public final class CraftWork implements Task {
    private final ConstructionMaterialSearch supply=new ConstructionMaterialSearch();
    private final ConstructionSmelting smelting=new ConstructionSmelting();
    private final ДоСундука chest=new ДоСундука();
    private final SophisticatedStock modStock=new SophisticatedStock();
    private final Set<Item> exhausted=new HashSet<>(), unavailable=new HashSet<>();
    private final Set<CraftRecipePlanner.IdentifierKey> rejected=new HashSet<>();
    private final Map<Item,Set<BlockPos>> visited=new HashMap<>();
    private CraftRecipePlanner.Step step;
    private int revision=-1,nextTick,waitUntil,baseline,stockGoal;
    private boolean visiting,modVisit,mining;
    private BlockPos center,stockPosition;
    private ServerWorld dimension;
    private Item waitingItem=Items.AIR,toolGoal=Items.AIR;
    private int waitingCount;
    @Override public String name(){return "изготовление";}
    @Override public String doing(){return "craft_order";}
    @Override public int rank(){return 12;}
    private boolean eligible(BoryaEntity who){
        var order=who.craftOrder();
        if(!(who.getWorld() instanceof ServerWorld world)||!order.active()||!Objects.equals(order.owner(),who.хозяин())
                ||who.стройки().первый()!=null||who.ordered()||who.isSleeping()||who.вОбмороке()||Поесть.сытость(who)<2)return false;
        var player=world.getPlayerByUuid(order.owner());
        return player!=null&&player.isAlive()&&!player.isSpectator()&&player.canModifyBlocks();
    }
    @Override public boolean claims(BoryaEntity who){
        return eligible(who)&&who.свояШахта().поход()==null && !who.заказДобычи().waitingForPickaxe() && (revision!=who.craftOrder().revision()||who.age-waitUntil>=0||count(who,waitingItem)>=waitingCount);
    }
    @Override public boolean done(BoryaEntity who){return !eligible(who)||who.свояШахта().поход()!=null||who.age-waitUntil<0&&count(who,waitingItem)<waitingCount;}
    @Override public void begin(BoryaEntity who){
        if(revision!=who.craftOrder().revision()||dimension!=who.getWorld()){
            reset(who);revision=who.craftOrder().revision();dimension=(ServerWorld)who.getWorld();
            center=who.getBlockPos();mining=false;
        }
    }
    @Override public void end(BoryaEntity who){
        if(visiting&&step!=null&&stockPosition!=null){
            var tried=visited.get(step.item());if(tried!=null)tried.remove(stockPosition);
        }
        closeStock(who);supply.stop(who);smelting.suspend(who);
        if(!mining&&!smelting.active())step=null;
    }
    private void reset(BoryaEntity who){
        end(who);smelting.reset(who);supply.resetWood();exhausted.clear();unavailable.clear();rejected.clear();visited.clear();
        step=null;waitingItem=Items.AIR;toolGoal=Items.AIR;waitingCount=0;waitUntil=0;nextTick=0;
    }
    private static int count(BoryaEntity who,Item item){return ConstructionRecipes.count(who.bag(),item);}
    private static Block mineSource(Item item){
        if(item==Items.RAW_IRON)return Blocks.IRON_ORE;
        if(item==Items.RAW_COPPER)return Blocks.COPPER_ORE;
        if(item==Items.RAW_GOLD)return Blocks.GOLD_ORE;
        if(item==Items.COAL)return Blocks.COAL_ORE;
        if(item==Items.DIAMOND)return Blocks.DIAMOND_ORE;
        if(item==Items.EMERALD)return Blocks.EMERALD_ORE;
        if(item==Items.LAPIS_LAZULI)return Blocks.LAPIS_ORE;
        if(item==Items.REDSTONE)return Blocks.REDSTONE_ORE;
        if(item==Items.COBBLESTONE)return Blocks.COBBLESTONE;
        if(item==Items.COBBLED_DEEPSLATE)return Blocks.COBBLED_DEEPSLATE;
        // Common modded raw-metal convention, restricted to real registered mineable ores.
        // The expedition still uses actual loot and only a real bag increase counts as supply.
        var id=Registries.ITEM.getId(item);
        if(id.getPath().startsWith("raw_")){
            String metal=id.getPath().substring(4);
            for(String path:java.util.List.of(metal+"_ore","ore_"+metal,"deepslate_"+metal+"_ore")){
                var oreId=net.minecraft.util.Identifier.of(id.getNamespace(),path);
                if(!Registries.BLOCK.containsId(oreId))continue;
                Block ore=Registries.BLOCK.get(oreId);
                if(MineRequests.catalog(ore)&&MineRequests.isOre(ore))return ore;
            }
        }
        // Exact stone-like block sources only; ores drop different items without silk touch.
        var block=Block.getBlockFromItem(item);
        return MineRequests.catalog(block)&&!MineRequests.isOre(block)?block:null;
    }
    static boolean canGather(Item item){return ConstructionMaterialSearch.supported(item)||mineSource(item)!=null;}
    @Override public void tick(BoryaEntity who){
        if(!eligible(who)||!(who.getWorld() instanceof ServerWorld world))return;
        var order=who.craftOrder();
        if(revision!=order.revision()||dimension!=world){begin(who);return;}
        if(mining){
            if(who.свояШахта().поход()!=null)return;
            if(who.заказДобычи().waitingForPickaxe())return;
            mining=false;
            if(step!=null&&count(who,step.item())<=baseline)unavailable.add(step.item());
            step=null;
        }
        if(visiting){tickStock(who,world);return;}
        if(supply.finishPendingDrops(who,world))return;
        if(smelting.active()){
            if(smelting.resume(who,world,order,order.owner(),false))return;
            step=null;nextTick=who.age+8;return;
        }
        if(who.age-nextTick<0)return;
        if(waitUntil!=0){
            if(who.age-waitUntil<0&&count(who,waitingItem)<waitingCount)return;
            waitUntil=0;waitingItem=Items.AIR;waitingCount=0;
            exhausted.clear();unavailable.clear();visited.clear();rejected.clear();step=null;
        }
        if(deliver(who,order))return;
        if(toolGoal!=Items.AIR&&ConstructionToolRules.hasEquipment(who,toolGoal)){toolGoal=Items.AIR;step=null;}
        if(step==null){
            step=new CraftRecipePlanner(world,who.bag(),exhausted,unavailable,rejected,ConstructionRecipes.table(who,world),
                        count(who,Items.FURNACE)>0||ConstructionSmelting.find(who,world)!=null,ConstructionSmelting.hasFuel(who))
                    .next(toolGoal==Items.AIR?order.item():toolGoal,toolGoal==Items.AIR?Math.max(1,order.count()-order.done()):1);
            baseline=count(who,step.item());
            stockGoal=baseline+Math.max(1,step.amount());
        }
        order.phase(step.kind().name().toLowerCase(Locale.ROOT),step.item(),Math.max(1,stockGoal-count(who,step.item())));
        switch(step.kind()){
            case STOCK -> {
                if(count(who,step.item())>=stockGoal){step=null;break;}
                if(!startStock(who,world,step.item())){exhausted.add(step.item());step=null;}
            }
            case CRAFT -> {
                if(!who.снаряжение().returns().hasRoom()){nextTick=who.age+20;return;}
                if((step.width()>2||step.height()>2)&&!ConstructionRecipes.table(who,world)){step=null;break;}
                if(CraftRecipePlanner.craft(who,world,step)){who.swingHand(Hand.MAIN_HAND);nextTick=who.age+8;}
                else rejected.add(new CraftRecipePlanner.IdentifierKey(step.recipe().id()));
                step=null;
            }
            case SMELT -> {
                if(!ConstructionSmelting.hasFuel(who)){
                    ask(who,world,Items.COAL,1);break;
                }
                if(ConstructionSmelting.find(who,world)==null&&count(who,Items.FURNACE)==0){
                    ask(who,world,Items.FURNACE,1);break;
                }
                if(!smelting.tick(who,world,order,order.owner(),center,step.raw(),step.item(),false)){
                    unavailable.add(step.item());step=null;
                }
            }
            case GATHER -> {
                if(count(who,step.item())>baseline){if(!supply.finishWood(who,world))return;supply.stop(who);step=null;break;}
                Item raw=step.item();
                if(ConstructionMaterialSearch.supported(raw)
                        &&supply.tick(who,world,center,order.owner(),raw,false)==ConstructionMaterialSearch.Result.WORKING)return;
                supply.stop(who);
                Block source=mineSource(raw);
                if(source!=null&&startMine(who,world,source,Math.min(16,step.amount())))return;
                Item tool=ConstructionToolRules.missingForRaw(who,raw);
                if(tool==null&&source!=null&&!who.естьКирка())tool=Items.WOODEN_PICKAXE;
                if(tool!=null&&ConstructionToolRules.allows(who,tool)){
                    if(toolGoal==Items.AIR){toolGoal=tool;step=null;break;}
                    // A missing tool cannot be its own prerequisite.
                    ask(who,world,toolGoal,1);break;
                }
                unavailable.add(raw);step=null;
            }
            case ASK -> ask(who,world,step.item(),step.amount());
            case BLOCKED -> blocked(who,world,step.item(),false);
            case UNSUPPORTED -> blocked(who,world,step.item(),true);
        }
        nextTick=Math.max(nextTick,who.age+2);
    }
    private boolean deliver(BoryaEntity who,CraftOrder order){
        var bag=who.bag();var pending=who.снаряжение().returns();
        for(int i=0;i<bag.size();i++){
            var stack=bag.getStack(i);
            if(!ConstructionRecipes.plain(stack,order.item()))continue;
            int n=Math.min(stack.getCount(),order.count()-order.done());
            if(n<=0)return false;
            if(!pending.hasRoom()){nextTick=who.age+20;return true;}
            if(pending.acceptOrderLoot(stack.copyWithCount(n),order.owner(),who.age)==null)return false;
            bag.removeStack(i,n);bag.markDirty();order.credit(n);step=null;return true;
        }
        return false;
    }
    private boolean startStock(BoryaEntity who,ServerWorld world,Item item){
        var tried=visited.computeIfAbsent(item,k->new HashSet<>());
        var homes=ДеревянныеВещи.сундукиДома(who,world);
        var candidates=new LinkedHashSet<>(ChestKnowledge.candidates(who,world,homes,s->ConstructionRecipes.plain(s,item)));
        // Fresh observations of an empty/nonmatching chest need not be revisited for every ingredient.
        for(var pos:candidates){
            if(!tried.add(pos)||net.donila.friend.box.Box.autonomousAt(who,world,pos)==null)continue;
            chest.начать(who,pos);stockPosition=pos;modVisit=false;visiting=true;return true;
        }
        for(var pos:SophisticatedStock.nearHome(who,world)){
            if(!tried.add(pos)||!ChestKnowledge.possible(who,world,pos,s->ConstructionRecipes.plain(s,item))||!modStock.begin(who,world,pos))continue;
            stockPosition=pos;modVisit=true;visiting=true;return true;
        }
        return false;
    }
    private void tickStock(BoryaEntity who,ServerWorld world){
        Item item=step.item();int n=Math.max(0,stockGoal-count(who,item));
        if(modVisit){
            if(n==0||modStock.tick(who,world,s->ConstructionRecipes.plain(s,item),n,false))closeStock(who);
        }else if(chest.тик(world,who,inv->{if(n>0)net.donila.friend.box.Box.move(inv,who.bag(),s->ConstructionRecipes.plain(s,item),n);})!=ДоСундука.Итог.ИДЁТ)closeStock(who);
    }
    private void closeStock(BoryaEntity who){
        if(!visiting)return;
        if(modVisit)modStock.stop(who);
        else{chest.стоп(who);if(who.getWorld() instanceof ServerWorld world)chest.закрыть(world);}
        visiting=false;modVisit=false;stockPosition=null;
    }
    private boolean startMine(BoryaEntity who,ServerWorld world,Block source,int amount){
        var order=who.заказДобычи();
        if(!world.getRegistryKey().equals(World.OVERWORLD)||!MineRequests.catalog(source)||order.активен()||order.waitingForPickaxe())return false;
        WorldSkills.под(who.хозяин());
        try{
            if(!Wheel.вШахтуНельзя(who).isEmpty())return false;
            Wheel.вШахтуПойти(who,who.хозяин(),world.getTime());
            if(who.свояШахта().поход()==null)return false;
            order.начать(who.хозяин(),Registries.BLOCK.getId(source).toString(),Math.max(1,amount));
            order.retainForCraft();order.bindExpedition(who.свояШахта().поход().начат);
            mining=true;who.craftOrder().phase("mining",step.item(),amount);return true;
        }finally{WorldSkills.назад();}
    }
    private void blocked(BoryaEntity who,ServerWorld world,Item item,boolean unsupported){
        waitingItem=Items.AIR;waitingCount=1;waitUntil=who.age+600;
        who.craftOrder().phase(unsupported?"unsupported":"blocked",item,0);
        var owner=world.getPlayerByUuid(who.craftOrder().owner());
        if(owner!=null)owner.sendMessage(Text.translatable(unsupported?"mcfriend.craft.unsupported":"mcfriend.craft.blocked",new ItemStack(item).getName()),false);
        step=null;
    }
    private void ask(BoryaEntity who,ServerWorld world,Item item,int amount){
        if(item==who.craftOrder().item()){blocked(who,world,item,false);return;}
        waitingItem=item;waitingCount=count(who,item)+Math.max(1,amount);waitUntil=who.age+600;
        who.craftOrder().phase("ask",item,amount);
        var owner=world.getPlayerByUuid(who.craftOrder().owner());
        if(owner!=null)owner.sendMessage(Text.translatable("mcfriend.craft.ask",new ItemStack(item).getName(),amount),false);
        step=null;
    }
}

