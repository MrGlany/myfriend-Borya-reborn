package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Advisory warehouse classification. Decisions use observations; writes use an opened visit. */
final class StockSorting {
    private StockSorting() {}
    static String namespace(ItemStack s) { return Registries.ITEM.getId(s.getItem()).getNamespace(); }
    private static boolean tagged(ItemStack s,String... paths) {
        for(String path:paths) if(s.isIn(TagKey.of(RegistryKeys.ITEM,Identifier.of("c",path)))) return true;
        return false;
    }
    private static boolean word(String p,String... names) {
        String padded="_"+p+"_";
        for(String name:names) if(padded.contains("_"+name+"_"))return true;
        return false;
    }
    static String group(ItemStack s) {
        String p=Registries.ITEM.getId(s.getItem()).getPath();
        if(s.isIn(ItemTags.PICKAXES)||s.isIn(ItemTags.AXES)||s.isIn(ItemTags.SHOVELS)
                ||word(p,"sword","hoe","helmet","chestplate","leggings","boots","bow","crossbow","shield","trident","shears","fishing_rod","wrench","hammer","knife","tool"))return "equipment";
        if(s.contains(DataComponentTypes.FOOD)||s.isIn(ItemTags.SAPLINGS)||s.isIn(ItemTags.VILLAGER_PLANTABLE_SEEDS)
                ||tagged(s,"foods","crops","seeds","fruits","vegetables","mushrooms")
                ||word(p,"hay","seed","seeds","wheat","carrot","potato","beetroot","crop","apple","bread","melon","pumpkin","berry","berries","mushroom","fungus","sapling","leaves","flower","herb","mint","catnip","reed","cane","cactus","kelp","bamboo","nether_wart","cocoa_beans","egg","honey","meat","fish"))return "garden_food";
        if(tagged(s,"ores","raw_materials","ingots","nuggets","gems","dusts","storage_blocks","plates")
                ||word(p,"ore","raw","ingot","nugget","gem","diamond","emerald","iron","gold","copper","tin","silver","lead","zinc","osmium","lapis","redstone","coal","charcoal","quartz","amethyst","netherite","ancient_debris","scrap","dust","crystal","alloy"))return "minerals";
        if(s.isIn(ItemTags.LOGS)||s.isIn(ItemTags.PLANKS)||word(p,"log","wood","planks","plank","stick","chest","barrel","fence","door","trapdoor","sign"))return "wood";
        if(word(p,"stone","cobblestone","deepslate","andesite","diorite","granite","tuff","calcite","basalt","blackstone","netherrack","sand","sandstone","gravel","dirt","mud","clay","terracotta","brick","bricks","concrete","glass","obsidian","end_stone","prismarine"))return "building";
        if(word(p,"bone","leather","feather","string","rotten_flesh","spider_eye","gunpowder","slime_ball","ender_pearl","blaze","ghast_tear","phantom_membrane","wool","ink_sac","rabbit_hide"))return "mob_drops";
        if(word(p,"book","paper","map","enchanted_book","name_tag","music_disc","banner_pattern","smithing_template"))return "treasure";
        if(word(p,"rail","piston","repeater","comparator","observer","dispenser","dropper","hopper","lever","button","pressure_plate","gear","cogwheel","shaft","machine","motor","circuit","wire"))return "mechanics";
        if(word(p,"dye","carpet","banner","painting","lantern","torch","candle","pot","bed","decor"))return "decoration";
        if(word(p,"potion","bottle","brewing","cauldron"))return "alchemy";
        return "other:"+namespace(s)+":"+p;
    }
    static final class Profile {
        final List<ItemStack> contents=new ArrayList<>();
        final Set<String> mods=new HashSet<>();
        final Map<String,Integer> groups=new HashMap<>();
        boolean vanilla;
        Profile(Inventory inv) {
            for(int i=0;i<inv.size();i++){
                ItemStack s=inv.getStack(i);
                if(s.isEmpty())continue;
                contents.add(s);
                String ns=namespace(s);
                if(ns.equals("minecraft"))vanilla=true;else mods.add(ns);
                groups.merge(group(s),1,Integer::sum);
            }
        }
        boolean empty(){return contents.isEmpty();}
        int affinity(ItemStack s) {
            if(s.isEmpty())return 0;
            if(empty())return 100;
            for(ItemStack there:contents)if(ItemStack.areItemsAndComponentsEqual(there,s))return 1000;
            for(ItemStack there:contents)if(there.isOf(s.getItem()))return 900;
            String ns=namespace(s);
            // A chest entirely belonging to one or more mods is a dedicated mod store.
            if(!vanilla&&!mods.isEmpty())return mods.contains(ns)?750:0;
            int matching=groups.getOrDefault(group(s),0);
            if(matching>0 && matching*2>=contents.size())return 400+100*matching/contents.size();
            return 0;
        }
    }
    static boolean room(Inventory inv,ItemStack s) {
        for(int i=0;i<inv.size();i++){
            ItemStack there=inv.getStack(i);
            if(inv.isValid(i,s)&&(there.isEmpty()||ItemStack.areItemsAndComponentsEqual(there,s)
                    &&there.getCount()<Math.min(there.getMaxCount(),inv.getMaxCountPerStack())))return true;
        }
        return false;
    }
    static List<ItemStack> bag(BoryaEntity who,Predicate<ItemStack> filter) {
        return bag(who,filter,who.bag().size());
    }
    static List<ItemStack> bag(BoryaEntity who,Predicate<ItemStack> filter,int slots) {
        List<ItemStack> out=new ArrayList<>();
        for(int i=0;i<Math.min(slots,who.bag().size());i++){
            ItemStack s=who.bag().getStack(i);
            if(!s.isEmpty()&&filter.test(s))out.add(s.copy());
        }
        return out;
    }
    private record Store(BlockPos pos,Inventory inventory,Profile profile,double distance) {}
    private record Choice(Store store,int score) {}
    private static List<Store> stores(BoryaEntity who,ServerWorld world,double range,BlockPos current,Inventory live) {
        List<Store> out=new ArrayList<>();
        Set<BlockPos> seen=new HashSet<>();
        for(BlockPos p:ДеревянныеВещи.складыДома(who,world)){
            if(!seen.add(p))continue;
            BlockPos other=Box.otherHalf(world,p);
            if(other!=null)seen.add(other);
            double distance=who.squaredDistanceTo(Vec3d.ofCenter(p));
            if(distance>range*range||!who.tasks().chestKnowledge().mayRetry(who,world,p))continue;
            boolean same=current!=null&&(current.equals(p)||current.equals(other));
            Inventory inv=same?live:ChestKnowledge.remembered(who,world,p);
            if(inv!=null)out.add(new Store(same?current:p,inv,new Profile(inv),distance));
        }
        if(current!=null&&live!=null&&out.stream().noneMatch(s->s.pos.equals(current)))
            out.add(new Store(current,live,new Profile(live),who.squaredDistanceTo(Vec3d.ofCenter(current))));
        return out;
    }
    private static Choice best(BoryaEntity who,ServerWorld world,List<Store> stores,ItemStack item) {
        Choice best=null;
        BlockPos origin=who.tasks().chestKnowledge().origin(who,world,item);
        for(Store s:stores){
            int score=s.profile.affinity(item);
            if(score==0||!room(s.inventory,item))continue;
            if(origin!=null&&(origin.equals(s.pos)||origin.equals(Box.otherHalf(world,s.pos))))score+=2000;
            if(best==null||score>best.score||score==best.score&&s.distance<best.store.distance)best=new Choice(s,score);
        }
        return best;
    }
    static BlockPos choose(BoryaEntity who,ServerWorld world,double range,List<ItemStack> offered) {
        if(offered.isEmpty())return null;
        List<Store> stores=stores(who,world,range,null,null);
        Choice winner=null;
        for(ItemStack item:offered){
            Choice c=best(who,world,stores,item);
            if(c!=null&&(winner==null||c.score>winner.score||c.score==winner.score&&c.store.distance<winner.store.distance))winner=c;
        }
        return winner==null?null:winner.store.pos;
    }
    /** For an empty store one anchor defines the theme for the entire visit. */
    static boolean sameTheme(ItemStack anchor,ItemStack item) {
        return !namespace(anchor).equals("minecraft")?namespace(anchor).equals(namespace(item)):group(anchor).equals(group(item));
    }
    static Predicate<ItemStack> accepted(Inventory inv,List<ItemStack> offered) {
        Profile p=new Profile(inv);
        if(!p.empty())return s->p.affinity(s)>0;
        ItemStack anchor=null;int weight=-1;
        for(ItemStack item:offered){
            if(!room(inv,item))continue;
            int n=0;for(ItemStack s:offered)if(sameTheme(item,s))n++;
            if(n>weight){anchor=item;weight=n;}
        }
        ItemStack chosen=anchor;
        return s->chosen!=null&&sameTheme(chosen,s);
    }
    static Predicate<ItemStack> accepted(BoryaEntity who,ContainerVisit visit,List<ItemStack> offered) {
        return accepted(who,visit,offered,64);
    }
    static Predicate<ItemStack> accepted(BoryaEntity who,ContainerVisit visit,List<ItemStack> offered,double range) {
        Inventory inv=visit.observation(who);
        if(inv==null||!(who.getWorld() instanceof ServerWorld world))return s->false;
        BlockPos target=visit.position();
        List<Store> stores=stores(who,world,range,target,inv);
        List<ItemStack> matching=new ArrayList<>();
        ItemStack returning=null;
        // Re-evaluate the live contents and prefer an exact or original store elsewhere.
        for(ItemStack s:offered){
            Choice c=best(who,world,stores,s);
            if(c!=null&&(target.equals(c.store.pos)||target.equals(Box.otherHalf(world,c.store.pos)))){
                matching.add(s);
                if(c.score>=2000&&returning==null)returning=s;
            }
        }
        // A closer chest of the same rank may appear while walking: never empty into unrelated storage.
        if(matching.isEmpty())return s->false;
        ItemStack originAnchor=returning;
        Predicate<ItemStack> theme=new Profile(inv).empty()&&originAnchor!=null?s->sameTheme(originAnchor,s):accepted(inv,matching);
        return s->theme.test(s)&&matching.stream().anyMatch(a->ItemStack.areItemsAndComponentsEqual(a,s));
    }
}
