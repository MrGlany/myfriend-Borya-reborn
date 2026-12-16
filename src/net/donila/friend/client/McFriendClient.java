/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import net.donila.friend.client.BedPawRenderer;
import net.donila.friend.client.BoryaBagScreen;
import net.donila.friend.client.BoryaRenderer;
import net.donila.friend.client.BoxRenderer;
import net.donila.friend.client.BubbleHud;
import net.donila.friend.client.Bubbles;
import net.donila.friend.client.ChiselRenderer;
import net.donila.friend.client.EyesDebugRenderer;
import net.donila.friend.client.FaceLayer;
import net.donila.friend.client.FrameMeter;
import net.donila.friend.client.FriendRenderer;
import net.donila.friend.client.MarkScreen;
import net.donila.friend.client.PathDebugRenderer;
import net.donila.friend.client.PeeperRenderer;
import net.donila.friend.client.PlacedRenderer;
import net.donila.friend.client.RouteDebugRenderer;
import net.donila.friend.client.Tracer;
import net.donila.friend.client.WalkerRenderer;
import net.donila.friend.client.WalkerWatch;
import net.donila.friend.client.okno.ОкноБориКлиент;
import net.donila.friend.client.skills.SkillsScreen;
import net.donila.friend.mind.Settings;
import net.donila.friend.client.wheel.WheelScreen;
import net.donila.friend.client.ВерстакПризрак;
import net.donila.friend.client.КамераПовтора;
import net.donila.friend.client.МирЗагруженКлиент;
import net.donila.friend.client.ПроверкаКлиент;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.ChiselMode;
import net.donila.friend.debug.HoldKeys;
import net.donila.friend.debug.PathReport;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.TraceMode;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.face.Peepers;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.SkillTiers;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.skills.ОкноШахты;
import net.donila.friend.task.ВерстакПоказ;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelShow;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

@Environment(value=EnvType.CLIENT)
public class McFriendClient
implements ClientModInitializer {
    private static KeyBinding toggleEyes;
    private static KeyBinding togglePaths;
    private static KeyBinding toggleRoute;
    private static KeyBinding togglePlaced;
    private static KeyBinding openSkills;
    private static KeyBinding openBuilding;
    private static KeyBinding openWheel;
    private static KeyBinding openMark;
    private static KeyBinding lowGraphicsKey;
    private static KeyBinding revealSkillsKey;
    private static ClientSession mineOpening;

    /** Do not dispatch queued packets from a former player/world/connection into its successor. */
    private static void dispatch(MinecraftClient client,Runnable action) {
        var session=new ClientSession(client.player,client.world,client.getNetworkHandler());
        client.execute(()->{if(session.live(client.player,client.world,client.getNetworkHandler()))action.run();});
    }

    /**
     * Раньше команда «/показать_навыки» и клавиша P открывали все ступени
     * Боя и Шахты, даже без очков — игрок думал, что навыки уже выданы.
     * Теперь она только синхронизирует окно с реально открытыми ступенями
     * и ничего не разблокирует.
     */
    public static void показатьНавыки(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        FightProgress.показатьСтупень(Math.max(1, Math.min(5, FightProgress.ступень())));
        MineProgress.показатьСтупень(Math.max(1, Math.min(5, MineProgress.ступень())));
        for (String ветка : new String[]{"borya", "garden", "herd", "friend", "build"}) {
            SkillTiers.показать(ветка, Math.max(1, Math.min(5, SkillTiers.ступень(ветка))));
        }
        System.out.println("[Боря] Окно навыков синхронизировано с открытыми ступенями");
        if (client.player != null) {
            client.player.sendMessage((Text)Text.literal(net.donila.friend.talk.Язык.ui("mcfriend.ui.only_unlocked_skills_are_shown_show_skills")), false);
        }
    }

    public void onInitializeClient() {
        NativeChestVisualClient.register();
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(net.donila.friend.item.ModItems.CATNIP_BUSH,net.minecraft.client.render.RenderLayer.getCutout());
        // Нельзя читать MinecraftClient.getInstance().options прямо здесь:
        // клиентский entrypoint вызывается из конструктора MinecraftClient,
        // когда поле options ещё null (краш 1.5.8). Ставим язык на первом тике.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.options != null) {
                net.donila.friend.talk.Язык.установить(client.options.language);
            }
        });
        EntityRendererRegistry.register(ModEntities.FRIEND, FriendRenderer::new);
        EntityRendererRegistry.register(ModEntities.WALKER, WalkerRenderer::new);
        EntityRendererRegistry.register(ModEntities.BORYA, BoryaRenderer::new);
        HandledScreens.register(BoryaBag.ТИП, BoryaBagScreen::new);
        BagKey.register();
        ClientTickEvents.END_CLIENT_TICK.register(ClientUpdateNotice::tick);
        net.donila.friend.client.skills.ClientSkillSync.register();
        net.donila.friend.client.skills.BuildGhost.register();
        HandledScreens.register(net.donila.friend.entity.ЗаказДобычиМеню.ТИП, ЗаказДобычиScreen::new);
        EntityRendererRegistry.register(Peepers.PEEPER, PeeperRenderer::new);
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            toggleEyes = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.mcfriend.toggle_eyes", InputUtil.Type.KEYSYM, 295, "category.mcfriend"));
            togglePaths = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.mcfriend.toggle_paths", InputUtil.Type.KEYSYM, 296, "category.mcfriend"));
            toggleRoute = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.mcfriend.toggle_route", InputUtil.Type.KEYSYM, 297, "category.mcfriend"));
            togglePlaced = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.mcfriend.toggle_placed", InputUtil.Type.KEYSYM, 298, "category.mcfriend"));
        }
        SkillsScreen.клавиша = openSkills = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.mcfriend.skills", InputUtil.Type.KEYSYM, 75, "category.mcfriend"));
        WheelScreen.клавиша = openWheel = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.mcfriend.wheel", InputUtil.Type.KEYSYM, 82, "category.mcfriend"));
        openBuilding = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mcfriend.building", InputUtil.Type.KEYSYM, 74, "category.mcfriend"));
        ПроверкаКлиент.register();
        openMark = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.mcfriend.mark", InputUtil.Type.KEYSYM, 66, "category.mcfriend"));
        lowGraphicsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mcfriend.low_graphics", InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), "category.mcfriend"));
        RequestScreen.register();
        revealSkillsKey = KeyBindingHelper.registerKeyBinding((KeyBinding)new KeyBinding("key.mcfriend.reveal_skills", InputUtil.Type.KEYSYM, 80, "category.mcfriend"));
        ОкноБориКлиент.register();
        RescueMarkerHud.register();
        ClientPlayNetworking.registerGlobalReceiver(ОкноШахты.TYPE, (payload, context) -> dispatch(context.client(), () -> {
            var client=context.client();
            mineOpening=new ClientSession(client.player,client.world,client.getNetworkHandler());
            SkillsScreen.шахтуСразу = true;
        }));
        ClientPlayNetworking.registerGlobalReceiver(WheelShow.TYPE, (payload, context) -> dispatch(context.client(), () -> {
            if (context.client().currentScreen == null) {
                context.client().setScreen((Screen)new WheelScreen((WheelShow)payload));
            }
        }));
        ClientPlayNetworking.registerGlobalReceiver(PathReport.TYPE, (payload, context) -> dispatch(context.client(), () -> PathDebugRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(RouteReport.TYPE, (payload, context) -> dispatch(context.client(), () -> RouteDebugRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(ChiselMode.TYPE, (payload, context) -> dispatch(context.client(), () -> ChiselRenderer.showing(payload.on())));
        ClientPlayNetworking.registerGlobalReceiver(TraceMode.TYPE, (payload, context) -> dispatch(context.client(), () -> Tracer.set(context.client(), payload.on())));
        ClientPlayNetworking.registerGlobalReceiver(BoxReport.TYPE, (payload, context) -> dispatch(context.client(), () -> BoxRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(PlacedMarks.TYPE, (payload, context) -> dispatch(context.client(), () -> PlacedRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(BoryaBeds.TYPE, (payload, context) -> dispatch(context.client(), () -> BedPawRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(net.donila.friend.home.StockPaws.TYPE,(payload,context)->dispatch(context.client(),()->StockPawRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(ВерстакПоказ.TYPE, (payload, context) -> dispatch(context.client(), () -> ВерстакПризрак.показ(payload.on(), payload.печка())));
        ClientPlayNetworking.registerGlobalReceiver(HomeZones.TYPE, (payload, context) -> dispatch(context.client(), () -> PlacedRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(HoldKeys.TYPE, (payload, context) -> dispatch(context.client(), () -> {
            MinecraftClient client = context.client();
            // A remote server must not force local input unless explicitly enabled for diagnostics.
            if (!client.isInSingleplayer() && !Boolean.getBoolean("mcfriend.debugControls")) return;
            client.options.forwardKey.setPressed(payload.forward());
            client.options.sprintKey.setPressed(payload.sprint());
            client.options.jumpKey.setPressed(payload.jump());
            if (client.player != null) {
                client.player.setSprinting(payload.sprint());
            }
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            PathDebugRenderer.forget();
            RouteDebugRenderer.forget();
            BoxRenderer.forget();
            PlacedRenderer.reset();
            BedPawRenderer.forget();
            StockPawRenderer.forget();
            WalkerWatch.reset();
            ChiselRenderer.showing(false);
            Tracer.set(client, false);
            КамераПовтора.reset();
            ВерстакПризрак.forget();
            mineOpening=null;
            SkillsScreen.resetInput();
            WheelScreen.resetInput();
            net.donila.friend.client.skills.ClientSkillSync.reset();
            client.options.forwardKey.setPressed(false);
            client.options.sprintKey.setPressed(false);
            client.options.jumpKey.setPressed(false);
        });
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((команды, среда) ->
            команды.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("показать_навыки")
                .executes(с -> {
                    McFriendClient.показатьНавыки(net.minecraft.client.MinecraftClient.getInstance());
                    return 1;
                })));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (revealSkillsKey != null && revealSkillsKey.wasPressed()) {
                McFriendClient.показатьНавыки(client);
            }
            if (lowGraphicsKey != null && lowGraphicsKey.wasPressed()) {
                Settings s = Settings.get();
                s.lowGraphics = !s.lowGraphics;
                s.save();
                if (client.player != null) {
                    client.player.sendMessage((Text)Text.literal(s.lowGraphics ? net.donila.friend.talk.Язык.ui("mcfriend.ui.low_graphics_on") : net.donila.friend.talk.Язык.ui("mcfriend.ui.low_graphics_off")), false);
                }
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(Bubbles::слушать);
        ClientTickEvents.END_CLIENT_TICK.register(МирЗагруженКлиент::тик);
        КамераПовтора.init();
        HudRenderCallback.EVENT.register((холст, доля) -> BubbleHud.draw(холст));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            net.donila.friend.client.skills.ClientSkillSync.tick(client);
            WalkerWatch.tick(client);
            Tracer.tick(client);
            boolean можно = SkillsScreen.можноОткрыть(client);
            while (openBuilding.wasPressed()) {
                if (client.currentScreen != null || client.player == null || client.world == null
                        || !net.donila.friend.client.skills.ClientSkillSync.canOpen(client)) continue;
                if (!ClientPlayNetworking.canSend(net.donila.friend.build.СтройкаКоманда.Request.TYPE)) {
                    client.player.sendMessage(Text.translatable("mcfriend.skills.server_required"),true);
                    continue;
                }
                client.setScreen(new net.donila.friend.client.skills.BuildOrderScreen(client));
            }
            while (openSkills.wasPressed()) {
                if (!можно || client.currentScreen != null || client.player == null || client.world == null
                        || !net.donila.friend.client.skills.ClientSkillSync.canOpen(client)) continue;
                client.setScreen((Screen)new SkillsScreen());
            }
            if (client.currentScreen == null && client.player != null && client.getServer()!=null) {
                MineProgress.вИгре();
            }
            if (SkillsScreen.шахтуСразу && (mineOpening==null || !mineOpening.live(client.player,client.world,client.getNetworkHandler()))) {
                SkillsScreen.шахтуСразу=false;
                mineOpening=null;
            }
            if (SkillsScreen.шахтуСразу && client.player != null) {
                if (!net.donila.friend.client.skills.ClientSkillSync.canOpen(client)) SkillsScreen.шахтуСразу=false;
            }
            if (SkillsScreen.шахтуСразу && client.player != null) {
                if (client.currentScreen == null) {
                    client.setScreen((Screen)new SkillsScreen());
                } else {
                    Screen patt0$temp = client.currentScreen;
                    if (patt0$temp instanceof SkillsScreen) {
                        SkillsScreen главный = (SkillsScreen)patt0$temp;
                        главный.шахтуЕслиМожно();
                    }
                }
            }
            while (openMark.wasPressed()) {
                if (client.currentScreen != null || client.player == null) continue;
                MarkScreen.открыть(client);
            }
            boolean колесоМожно = WheelScreen.можноОткрыть(client);
            while (openWheel.wasPressed()) {
                BlockHitResult блок;
                if (!колесоМожно || client.currentScreen != null || client.player == null
                        || !ClientPlayNetworking.canSend(WheelAsk.TYPE)) continue;
                HitResult patt0$temp = client.crosshairTarget;
                long смотрю = patt0$temp instanceof BlockHitResult && (блок = (BlockHitResult)patt0$temp).getType() == HitResult.Type.BLOCK ? блок.getBlockPos().asLong() : Long.MIN_VALUE;
                ClientPlayNetworking.send((CustomPayload)new WheelAsk(смотрю));
            }
            while (togglePlaced != null && togglePlaced.wasPressed()) {
                int режим = PlacedRenderer.toggle();
                if (client.player == null) continue;
                ClientPlayerEntity clientPlayerEntity = client.player;
                clientPlayerEntity.sendMessage((Text)Text.literal((String)(switch (режим) {
                    case 1 -> net.donila.friend.talk.Язык.ui("mcfriend.ui.home_player_placed");
                    case 2 -> net.donila.friend.talk.Язык.ui("mcfriend.ui.home_approximate_area");
                    default -> net.donila.friend.talk.Язык.ui("mcfriend.ui.home_hidden");
                })), true);
            }
            PlacedRenderer.tick(client);
            while (toggleRoute != null && toggleRoute.wasPressed()) {
                int mode = RouteDebugRenderer.cycle();
                FaceLayer.lasers(mode != 0);
                if (client.player == null) continue;
                ClientPlayerEntity clientPlayerEntity = client.player;
                clientPlayerEntity.sendMessage((Text)Text.literal((String)(switch (mode) {
                    case 1 -> net.donila.friend.talk.Язык.ui("mcfriend.ui.route_tiles");
                    case 2 -> net.donila.friend.talk.Язык.ui("mcfriend.ui.route_numbered_tiles");
                    default -> net.donila.friend.talk.Язык.ui("mcfriend.ui.route_off");
                })), true);
            }
            while (togglePaths != null && togglePaths.wasPressed()) {
                PathDebugRenderer.toggle();
                if (client.player == null) continue;
                client.player.sendMessage((Text)Text.literal((String)(PathDebugRenderer.isEnabled() ? net.donila.friend.talk.Язык.ui("mcfriend.ui.routes_display_on") : net.donila.friend.talk.Язык.ui("mcfriend.ui.routes_display_off"))), true);
            }
            while (toggleEyes != null && toggleEyes.wasPressed()) {
                EyesDebugRenderer.toggle();
                if (client.player == null) continue;
                client.player.sendMessage((Text)Text.literal((String)(EyesDebugRenderer.isEnabled() ? net.donila.friend.talk.Язык.ui("mcfriend.ui.eyes_filters_on") : net.donila.friend.talk.Язык.ui("mcfriend.ui.eyes_filters_off"))), true);
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(FrameMeter::frame);
        WorldRenderEvents.AFTER_ENTITIES.register(ChiselRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(EyesDebugRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(PathDebugRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(BoxRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(RouteDebugRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(PlacedRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(BedPawRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(StockPawRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(ВерстакПризрак::render);
        WorldRenderEvents.AFTER_ENTITIES.register(net.donila.friend.client.skills.BuildGhost::render);
    }
}

