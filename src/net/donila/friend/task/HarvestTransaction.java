package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Breaking;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;

/** Exact source loot for explicit and autonomous work. No neighboring item scan
 * can credit another player's drop to the just-completed harvest. */
final class HarvestTransaction {
    private HarvestTransaction() {}

    static boolean singleBlock(BlockState state) {
        return WorldAccess.ordinaryBlock(state);
    }

    static boolean collect(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState expected,
                           UUID recipient, boolean ownOre, int rolls, boolean chargeTool) {
        return collectInternal(who, world, pos, expected, recipient, ownOre, rolls, chargeTool);
    }

    /** Roll once, break once, and produce real ground entities. A rejected spawn
     * is retained by the world's durable drop queue, never silently inserted. */
    static boolean collectCrop(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState expected,
                               java.util.function.Consumer<ItemStack> onLoot) {
        if (who.getWorld() != world || !WorldAccess.available(world, pos) || !singleBlock(expected)
                || !world.getBlockState(pos).equals(expected) || expected.isAir()
                || !world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS)) return false;
        ItemStack tool = who.getMainHandStack();
        if (!Breaking.сДобычей(expected, tool)) return false;
        List<ItemStack> loot = Block.getDroppedStacks(expected, world, pos, null, who, tool)
                .stream().filter(stack -> !stack.isEmpty()).toList();
        if (loot.isEmpty() || !(who.bag() instanceof net.donila.friend.entity.МешокБори bag)
                || !bag.canFitAll(loot)) return false;
        if (!WorldAccess.breakExpected(who, world, pos, expected, false)) return false;
        for (ItemStack stack : loot) {
            if (!net.donila.friend.drop.DeathReturns.spawn(world, pos, stack, null))
                net.donila.friend.drop.DeathReturns.of(world).retain(pos, stack, null);
            onLoot.accept(stack);
        }
        expected.onStacksDropped(world, pos, tool, true);
        return true;
    }

    /** Natural building loot uses the same physical transaction as mining,
     * but has separate provenance and never earns mining credit. */
    static boolean collectConstruction(BoryaEntity who,ServerWorld world,BlockPos pos,BlockState expected,boolean chargeTool) {
        if(who.getWorld()!=world||!WorldAccess.available(world,pos)||!singleBlock(expected)
                ||!world.getBlockState(pos).equals(expected)||expected.isAir())return false;
        ItemStack tool=who.getMainHandStack();
        if(!Breaking.сДобычей(expected,tool))return false;
        boolean drops=world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS);
        List<ItemStack> loot=drops?Block.getDroppedStacks(expected,world,pos,null,who,tool)
                .stream().filter(stack->!stack.isEmpty()).toList():List.of();
        return physical(who,world,pos,expected,loot,drops,chargeTool,true);
    }

    private static boolean physical(BoryaEntity who,ServerWorld world,BlockPos pos,BlockState expected,
                                    List<ItemStack> loot,boolean drops,boolean chargeTool,boolean construction) {
        ItemStack tool=who.getMainHandStack();
        if(!WorldAccess.breakExpected(who,world,pos,expected,false))return false;
        for(ItemStack stack:loot) {
            if(construction)net.donila.friend.drop.DeathReturns.construction(world,pos,stack,who.getUuid());
            else net.donila.friend.drop.DeathReturns.mining(world,pos,stack,who.getUuid(),true);
        }
        if(drops)expected.onStacksDropped(world,pos,tool,true);
        if(chargeTool&&tool.isDamageable()&&expected.getHardness(world,pos)>0)
            tool.damage(tool.getItem() instanceof SwordItem?2:1,who,EquipmentSlot.MAINHAND);
        return true;
    }

    private static boolean collectInternal(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState expected,
                                   UUID recipient, boolean ownOre, int rolls, boolean chargeTool) {
        if (who.getWorld() != world || !WorldAccess.available(world, pos) || !singleBlock(expected)
                || !world.getBlockState(pos).equals(expected) || expected.isAir()) return false;
        ItemStack tool = who.getMainHandStack();
        if (!Breaking.сДобычей(expected, tool)) return false;
        boolean drops = world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS);
        List<ItemStack> loot = new ArrayList<>();
        if (drops) for (int i = 0; i < rolls; i++) {
            for (ItemStack stack : Block.getDroppedStacks(expected, world, pos, null, who, tool)) {
                if (!stack.isEmpty()) loot.add(stack);
            }
        }
        // Autonomous mining must create physical drops; exact owner/source metadata
        // survives the world queue when a spawn is rejected. Explicit delivery orders
        // still use their separate transaction and recipient accounting.
        if (ownOre && recipient == null) {
            return physical(who,world,pos,expected,loot,drops,chargeTool,false);
        }
        var order = who.заказДобычи();
        if (recipient != null && order.expedition()
                && recipient.equals(order.хозяин()) && order.requested(who.свояШахта().поход(), expected.getBlock())
                && !order.acceptsLoot(expected.getBlock(), loot)) return false;
        if (recipient != null && order.expedition() && loot.isEmpty()) return false;
        boolean retain = recipient != null && order.craftSupply() && order.requested(who.свояШахта().поход(),expected.getBlock());
        UUID actualRecipient = retain ? null : recipient;
        PendingReturns pending = who.снаряжение().returns();
        if (!pending.hasRoom(loot.size())) return false;
        List<PendingReturns.Entry> reserved = new ArrayList<>(loot.size());
        for (ItemStack stack : loot) {
            var entry = ownOre ? pending.acceptOreLoot(stack, who.age) : pending.acceptOrderLoot(stack, actualRecipient, who.age);
            if (entry == null) {
                reserved.forEach(pending::discard);
                return false;
            }
            reserved.add(entry);
        }
        boolean broken = false;
        try {
            broken = WorldAccess.breakExpected(who, world, pos, expected, false);
        } finally {
            if (!broken) reserved.forEach(pending::discard);
        }
        if (!broken) return false;
        if (actualRecipient == null) reserved.forEach(entry -> pending.stowReserved(who, entry));
        if (drops) expected.onStacksDropped(world, pos, tool, true);
        if (chargeTool && tool.isDamageable() && expected.getHardness(world, pos) > 0) {
            tool.damage(tool.getItem() instanceof SwordItem ? 2 : 1, who, EquipmentSlot.MAINHAND);
        }
        return true;
    }
}

