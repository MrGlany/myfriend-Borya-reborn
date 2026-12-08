package net.donila.friend.client.mixin;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Show the real vanilla chord without binding a second action to the use button. */
@Mixin(KeyBinding.class)
abstract class BagBindingText {
    @Inject(method = "getBoundKeyLocalizedText", at = @At("HEAD"), cancellable = true)
    private void mcfriend$bagChord(CallbackInfoReturnable<Text> cir) {
        KeyBinding self = (KeyBinding)(Object)this;
        if (!"key.mcfriend.bag".equals(self.getTranslationKey()) || !self.isUnbound()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.options == null) return;
        KeyBinding sneak = client.options.sneakKey;
        KeyBinding use = client.options.useKey;
        InputUtil.Key sneakKey = KeyBindingHelper.getBoundKeyOf(sneak);
        InputUtil.Key useKey = KeyBindingHelper.getBoundKeyOf(use);
        Text left = sneakKey.getCategory() == InputUtil.Type.KEYSYM && sneakKey.getCode() == GLFW.GLFW_KEY_LEFT_SHIFT
                ? Text.literal("SHIFT") : sneak.getBoundKeyLocalizedText();
        Text right = useKey.getCategory() == InputUtil.Type.MOUSE && useKey.getCode() == GLFW.GLFW_MOUSE_BUTTON_RIGHT
                ? Text.translatable("key.mcfriend.bag.right_mouse") : use.getBoundKeyLocalizedText();
        cir.setReturnValue(Text.empty().append(left).append(" + ").append(right));
    }
}
