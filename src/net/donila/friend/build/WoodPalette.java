package net.donila.friend.build;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** One family per order, including all visible wooden components. */
public enum WoodPalette {
    OAK(Items.OAK_LOG,Items.OAK_PLANKS,Items.OAK_SLAB,Items.OAK_FENCE,Items.OAK_FENCE_GATE,Items.OAK_DOOR),
    SPRUCE(Items.SPRUCE_LOG,Items.SPRUCE_PLANKS,Items.SPRUCE_SLAB,Items.SPRUCE_FENCE,Items.SPRUCE_FENCE_GATE,Items.SPRUCE_DOOR),
    BIRCH(Items.BIRCH_LOG,Items.BIRCH_PLANKS,Items.BIRCH_SLAB,Items.BIRCH_FENCE,Items.BIRCH_FENCE_GATE,Items.BIRCH_DOOR),
    JUNGLE(Items.JUNGLE_LOG,Items.JUNGLE_PLANKS,Items.JUNGLE_SLAB,Items.JUNGLE_FENCE,Items.JUNGLE_FENCE_GATE,Items.JUNGLE_DOOR),
    ACACIA(Items.ACACIA_LOG,Items.ACACIA_PLANKS,Items.ACACIA_SLAB,Items.ACACIA_FENCE,Items.ACACIA_FENCE_GATE,Items.ACACIA_DOOR),
    DARK_OAK(Items.DARK_OAK_LOG,Items.DARK_OAK_PLANKS,Items.DARK_OAK_SLAB,Items.DARK_OAK_FENCE,Items.DARK_OAK_FENCE_GATE,Items.DARK_OAK_DOOR),
    MANGROVE(Items.MANGROVE_LOG,Items.MANGROVE_PLANKS,Items.MANGROVE_SLAB,Items.MANGROVE_FENCE,Items.MANGROVE_FENCE_GATE,Items.MANGROVE_DOOR),
    CHERRY(Items.CHERRY_LOG,Items.CHERRY_PLANKS,Items.CHERRY_SLAB,Items.CHERRY_FENCE,Items.CHERRY_FENCE_GATE,Items.CHERRY_DOOR);
    public final Item log,planks,slab,fence,gate,door;
    WoodPalette(Item log,Item planks,Item slab,Item fence,Item gate,Item door) {
        this.log=log;this.planks=planks;this.slab=slab;this.fence=fence;this.gate=gate;this.door=door;
    }
    public static WoodPalette forLog(Item item) {
        for(var wood:values())if(item==wood.log)return wood;
        return null;
    }
    public static WoodPalette forItem(Item item) {
        for(var wood:values())if(item==wood.log||item==wood.planks||item==wood.slab
                ||item==wood.fence||item==wood.gate||item==wood.door)return wood;
        return null;
    }
    public static WoodPalette best(Inventory inventory) {
        int[] scores=new int[values().length];
        for(int i=0;i<inventory.size();i++){
            ItemStack stack=inventory.getStack(i);
            if(stack.isEmpty()||!ItemStack.areItemsAndComponentsEqual(stack,new ItemStack(stack.getItem())))continue;
            var wood=forItem(stack.getItem());
            if(wood!=null)scores[wood.ordinal()]+=stack.getCount()*(stack.isOf(wood.log)?4:1);
        }
        WoodPalette best=null;int score=0;
        for(var wood:values())if(scores[wood.ordinal()]>score){score=scores[wood.ordinal()];best=wood;}
        return best;
    }
    public static boolean material(ItemStack stack) {
        return !stack.isEmpty()&&forItem(stack.getItem())!=null
            &&ItemStack.areItemsAndComponentsEqual(stack,new ItemStack(stack.getItem()));
    }
    private Item substitute(Item original) {
        if(original==Items.OAK_LOG)return log;
        if(original==Items.OAK_PLANKS)return planks;
        if(original==Items.OAK_SLAB)return slab;
        if(original==Items.OAK_FENCE)return fence;
        if(original==Items.OAK_FENCE_GATE)return gate;
        if(original==Items.OAK_DOOR)return door;
        return original;
    }
    public List<Чертёж.Элемент> elements(Чертёж.Вид kind) {
        return elements(Чертёж.of(kind));
    }
    List<Чертёж.Элемент> elements(Чертёж blueprint) {
        var original=blueprint.элементы();
        if(this==OAK)return original;
        List<Чертёж.Элемент> result=new ArrayList<>(original.size());
        for(var e:original){
            var state=e.состояние();
            Item replacement=substitute(state.getBlock().asItem());
            if(replacement!=state.getBlock().asItem()){
                var next=Block.getBlockFromItem(replacement).getDefaultState();
                if(state.getBlock() instanceof DoorBlock) next=next.with(DoorBlock.HALF,state.get(DoorBlock.HALF))
                        .with(DoorBlock.FACING,state.get(DoorBlock.FACING));
                if(state.getBlock() instanceof FenceGateBlock)next=next.with(FenceGateBlock.FACING,state.get(FenceGateBlock.FACING));
                if(state.getBlock() instanceof PillarBlock)next=next.with(PillarBlock.AXIS,state.get(PillarBlock.AXIS));
                state=next;
            }
            result.add(new Чертёж.Элемент(e.x(),e.y(),e.z(),state,substitute(e.ресурс())));
        }
        return List.copyOf(result);
    }
}
