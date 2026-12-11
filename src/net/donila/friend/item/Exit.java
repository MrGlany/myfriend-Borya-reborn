/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;

import java.util.Comparator;
import java.util.List;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.CaveExitSearch;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class Exit
extends Item {
    private static final double SEARCH = 256.0;

    public Exit(Item.Settings properties) {
        super(properties);
    }

    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack held = user.getStackInHand(hand);
        if (world.isClient) {
            return TypedActionResult.success(held);
        }
        if (!user.hasPermissionLevel(2) || user.isSpectator()) return TypedActionResult.fail(held);
        List<WalkerEntity> walkers = world.getNonSpectatingEntities(WalkerEntity.class, user.getBoundingBox().expand(256.0));
        if (walkers.isEmpty()) {
            Exit.say(user, "Ходока рядом нет");
            return TypedActionResult.fail(held);
        }
        walkers.sort(Comparator.comparingDouble(arg_0 -> ((PlayerEntity)user).squaredDistanceTo(arg_0)));
        WalkerEntity walker = (WalkerEntity)(walkers.get(0));
        BlockPos where = walker.getBlockPos();
        if (CaveExitSearch.openAir((ServerWorld)world,where,walker.getHeight())
                && WalkerEntity.выбрался(world,where)) {
            Exit.say(user, "Он и так под открытым небом");
            return TypedActionResult.fail(held);
        }
        if (!walker.выбратьсяНаверх(user)) {
            Exit.say(user, "Маршрут не принят: цель недоступна или Ходок занят");
            return TypedActionResult.fail(held);
        }
        Exit.say(user, "Ищу связный выход наверх");
        return TypedActionResult.success(held);
    }

    private static void say(PlayerEntity player, String text) {
        player.sendMessage((Text)Text.literal((String)("[выход] " + text)), true);
    }
}

