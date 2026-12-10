/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.okno;

import net.donila.friend.McFriend;
import net.donila.friend.client.okno.КамераБори;
import net.donila.friend.client.okno.МирКопия;
import net.donila.friend.client.okno.ОкноБориScreen;
import net.donila.friend.client.okno.СуществаВОкне;
import net.donila.friend.okno.ОкноБори;
import net.donila.friend.okno.ОкноБориМир;
import net.donila.friend.okno.ОкноБориОткрыть;
import net.donila.friend.okno.ОкноБориСостояние;
import net.donila.friend.okno.ОкноБориСущества;
import net.donila.friend.okno.ОкноБориФигура;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.packet.CustomPayload;

@Environment(value=EnvType.CLIENT)
public final class ОкноБориКлиент {
    static KeyBinding клавиша;
    static boolean зажатаБыла;

    private ОкноБориКлиент() {
    }

    static boolean зажата(MinecraftClient игра) {
        return net.donila.friend.client.BoundKeyState.pressed(игра, клавиша);
    }

    /** Capture the exact screen before dispatch, never look up a replacement in the callback. */
    private static void dispatch(MinecraftClient client, java.util.function.Consumer<ОкноБориScreen> action) {
        if (!(client.currentScreen instanceof ОкноБориScreen screen) || !screen.live(client)) return;
        client.execute(() -> {
            if (screen.live(client)) action.accept(screen);
        });
    }

    public static void register() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> net.donila.friend.debug.ActionLog.stopClient());
        HandledScreens.register(ОкноБори.ТИП, ОкноБориScreen::new);
        клавиша = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.mcfriend.borya_window", InputUtil.Type.KEYSYM, 72, "category.mcfriend"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean было = зажатаБыла;
            зажатаБыла = ОкноБориКлиент.зажата(client);
            boolean щёлкнули = false;
            while (клавиша.wasPressed()) {
                щёлкнули = true;
            }
            if (щёлкнули && !было && client.currentScreen == null && client.player != null
                    && ClientPlayNetworking.canSend(ОкноБориОткрыть.TYPE)) {
                ClientPlayNetworking.send((CustomPayload)new ОкноБориОткрыть());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(ОкноБориСостояние.TYPE, (состояние, context) -> dispatch(context.client(), screen -> screen.acceptState(состояние)));
        ClientPlayNetworking.registerGlobalReceiver(ОкноБориФигура.TYPE, (фигура, context) -> dispatch(context.client(), screen -> screen.acceptFigure(фигура)));
        ClientPlayNetworking.registerGlobalReceiver(net.donila.friend.okno.WindowBlockVisuals.TYPE,
                (value, context) -> dispatch(context.client(), screen -> screen.acceptBlockVisuals(value)));
        ClientPlayNetworking.registerGlobalReceiver(ОкноБориМир.TYPE, (мир, context) -> dispatch(context.client(), screen -> screen.acceptWorld(мир)));
        ClientPlayNetworking.registerGlobalReceiver(ОкноБориСущества.TYPE, (кто, context) -> dispatch(context.client(), screen -> screen.acceptEntities(кто)));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            зажатаБыла = false;
            ОкноБориScreen.resetPreview();
        });
        CoreShaderRegistrationCallback.EVENT.register(контекст -> контекст.register(McFriend.id("okno_mir"), VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL, шейдер -> {
            КамераБори.шейдер = шейдер;
        }));
    }
}

