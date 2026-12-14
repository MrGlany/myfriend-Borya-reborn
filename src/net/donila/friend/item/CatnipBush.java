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
            if (world.setBlockState(pos,withAge(2),Block.NOTIFY_ALL)) {
                Block.dropStack(world,pos,new ItemStack(ModItems.CATNIP,3+world.getRandom().nextInt(2)));
                if (world.getRandom().nextFloat()<0.35f) Block.dropStack(world,pos,new ItemStack(ModItems.CATNIP_SEEDS));
            }
        }
        return ActionResult.success(world.isClient);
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
