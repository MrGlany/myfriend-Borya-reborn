package net.donila.friend.client;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.BagOpen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.hit.EntityHitResult;

/** Optional dedicated key. The default sneak + use is the vanilla rebindable chord,
 * so it must not register a duplicate mouse binding that steals ordinary use. */
final class BagKey {
    private BagKey() {}

    static void register() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mcfriend.bag",
                InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), "category.mcfriend"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) {
                if (client.currentScreen != null || client.player == null || client.player.isSpectator()
                        || !ClientPlayNetworking.canSend(BagOpen.TYPE)
                        || !(client.crosshairTarget instanceof EntityHitResult hit)
                        || !(hit.getEntity() instanceof BoryaEntity borya)) continue;
                ClientPlayNetworking.send(new BagOpen(borya.getId()));
            }
        });
    }
}
