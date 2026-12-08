package net.donila.friend.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Physical input state for screen toggle/release guards, including mouse bindings. */
public final class BoundKeyState {
    private BoundKeyState() {}
    public static boolean pressed(MinecraftClient client, KeyBinding binding) {
        if (binding == null || client == null) return false;
        InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(binding);
        int code = key.getCode();
        if (code < 0) return false;
        long window = client.getWindow().getHandle();
        if (key.getCategory() == InputUtil.Type.MOUSE)
            return GLFW.glfwGetMouseButton(window, code) == GLFW.GLFW_PRESS;
        if (key.getCategory() == InputUtil.Type.KEYSYM)
            return InputUtil.isKeyPressed(window, code);
        // Scancodes are matched by the actual key callbacks, not passed to glfwGetKey.
        return binding.isPressed();
    }
}
