package net.donila.friend.item;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Появление;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Яйцо Бори: использовать, чтобы призвать Борю (или не использовать). */
public final class BoryaEggItem extends Item {
    public BoryaEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack egg = user.getStackInHand(hand);
        if (world.isClient) {
            return TypedActionResult.success(egg);
        }
        if (!(user instanceof ServerPlayerEntity) || !(world instanceof ServerWorld)) {
            return TypedActionResult.fail(egg);
        }
        ServerPlayerEntity игрок = (ServerPlayerEntity)user;

        if (Появление.storedWithPlayer(игрок)) {
            игрок.sendMessage(Text.translatable("mcfriend.ui.borya_stored_with_player"),true);
            return TypedActionResult.fail(egg);
        }

        BoryaEntity боря;
        if (Появление.missingForEgg(игрок)!=null) {
            if(!Появление.canConfirmEggRecovery(игрок)){
                Появление.promptEggRecovery(игрок);
                игрок.sendMessage(Text.translatable("mcfriend.ui.egg_recover_confirm"),false);
                return TypedActionResult.fail(egg);
            }
            боря=Появление.recoverWithEgg(игрок);
            if(боря==null)return TypedActionResult.fail(egg);
        } else {
            // A live or not-yet-read companion is never replaced by an egg.
            if (Появление.ужеЕсть(игрок)) {
                if(Появление.unresolvedForEgg(игрок))
                    игрок.sendMessage(Text.translatable("mcfriend.ui.egg_recover_pending"),false);
                else игрок.sendMessage((Text)Text.literal(net.donila.friend.talk.Язык.т("Боря уже с тобой.")),false);
                return TypedActionResult.fail(egg);
            }
            боря=Появление.появиться(игрок);
            if(боря==null)return TypedActionResult.fail(egg);
            Появление.закрепить(боря,игрок);
        }
        боря.поздороваться(true);
        egg.decrement(1);
        world.playSound(null, user.getX(), user.getY(), user.getZ(),
            SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.NEUTRAL, 0.5f, 1.0f);
        игрок.sendMessage((Text)Text.literal(net.donila.friend.talk.Язык.т("Боря: ну всё, я здесь!")), false);
        return TypedActionResult.success(egg);
    }
}
