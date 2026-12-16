package net.donila.friend.item;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Per-block growth is saved by the vanilla crop age property; harvest resets it, not the bush. */
public final class CatnipBush extends CropBlock {
    public CatnipBush(Settings settings) { super(settings); }
    @Override protected ItemConvertible getSeedsItem() { return ModItems.CATNIP_SEEDS; }
    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!isMature(state)) return ActionResult.PASS;
        if (!world.isClient) {
            if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player,pos)) return ActionResult.FAIL;
            harvest((net.minecraft.server.world.ServerWorld)world,pos,state,loot->true,
                    ()->world.setBlockState(pos,state.with(getAgeProperty(),2),Block.NOTIFY_ALL),
                    stack->Block.dropStack(world,pos,stack));
        }
        return ActionResult.success(world.isClient);
    }
    /** One shared yield and regrowth rule for player and companion. Caller supplies authorization,
     * capacity and a confirmed state transition; the bush is never broken by harvesting. */
    public boolean harvest(net.minecraft.server.world.ServerWorld world,BlockPos pos,BlockState expected,
                           java.util.function.Predicate<java.util.List<ItemStack>> fits,
                           java.util.function.BooleanSupplier reset,
                           java.util.function.Consumer<ItemStack> emit){
        if(!expected.isOf(this)||!isMature(expected)||!world.getBlockState(pos).equals(expected)
                ||!world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_TILE_DROPS))return false;
        var loot=new java.util.ArrayList<ItemStack>();
        loot.add(new ItemStack(ModItems.CATNIP,3+world.getRandom().nextInt(2)));
        if(world.getRandom().nextFloat()<0.35f)loot.add(new ItemStack(ModItems.CATNIP_SEEDS));
        if(!fits.test(loot)||!reset.getAsBoolean()||!world.getBlockState(pos).equals(expected.with(getAgeProperty(),2)))return false;
        loot.forEach(emit);return true;
    }
    static void registerLoot() {
        LootTableEvents.MODIFY.register((key,table,source,registries)-> {
            if (!source.isBuiltin()) return;
            String id=key.getValue().toString();
            if (!id.equals("minecraft:blocks/short_grass") && !id.equals("minecraft:blocks/tall_grass")
                    && !id.equals("minecraft:blocks/fern")) return;
            table.pool(LootPool.builder().rolls(ConstantLootNumberProvider.create(1))
                    .with(ItemEntry.builder(ModItems.CATNIP_SEEDS))
                    .conditionally(RandomChanceLootCondition.builder(0.055f)));
        });
    }
}
