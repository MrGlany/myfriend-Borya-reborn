package net.donila.friend.client.skills;

import java.util.UUID;
import java.util.function.Consumer;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.SkillNetwork;
import net.donila.friend.skills.SkillPurchaseRules;
import net.donila.friend.skills.WorldSkills;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Integrated worlds keep their existing local profile; remote worlds use detached server snapshots. */
public final class ClientSkillSync {
    private record Pending(int sequence,Screen screen,Consumer<Boolean> result,long deadline,net.donila.friend.client.ClientSession session) {
        boolean live(MinecraftClient client){return client.currentScreen==screen && session.live(client.player,client.world,client.getNetworkHandler());}
    }
    private static ClientPlayNetworkHandler connection;
    private static UUID owner;
    private static WorldSkills view;
    private static boolean received;
    private static int nextSequence;
    private static int nextQuery;
    private static int ticks;
    private static Pending pending;
    private static boolean mineWasOpen;
    private ClientSkillSync() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(SkillNetwork.Snapshot.TYPE,(packet,context)->{
            MinecraftClient client=context.client();
            if(client.player==null || client.getServer()!=null || client.getNetworkHandler()!=connection
                    || !client.player.getUuid().equals(owner)) return;
            view=WorldSkills.remoteView(owner,packet.profile(),received?view:null);
            received=true;
            WorldSkills.selectRemote(view);
            if(pending!=null && pending.sequence==packet.sequence()) {
                Pending done=pending;
                pending=null;
                if(done.live(client)) done.result.accept(packet.purchased());
            }
        });
    }

    public static void reset() {
        connection=null;owner=null;view=null;received=false;pending=null;mineWasOpen=false;
        nextQuery=ticks=0;
        WorldSkills.держать(null);
    }

    private static boolean channel() {
        return ClientPlayNetworking.canSend(SkillNetwork.Request.TYPE);
    }

    private static boolean skillScreen(Screen screen) {
        return screen instanceof SkillsScreen || screen instanceof BranchScreen
                || screen instanceof FightScreen || screen instanceof MineScreen || screen instanceof BuildOrderScreen;
    }

    public static void tick(MinecraftClient client) {
        if(client.player==null || client.world==null) return;
        if(client.getServer()!=null) {
            if(connection!=null) reset();
            WorldSkills.держать(client.player.getUuid());
            return;
        }
        if(connection!=client.getNetworkHandler() || !client.player.getUuid().equals(owner)) {
            reset();
            connection=client.getNetworkHandler();
            owner=client.player.getUuid();
            view=WorldSkills.remoteView(owner,null,null);
        }
        WorldSkills.selectRemote(view);
        ticks++;
        if(channel() && (!received || skillScreen(client.currentScreen)) && ticks-nextQuery>=0) {
            nextQuery=ticks+40;
            ClientPlayNetworking.send(new SkillNetwork.Request(SkillNetwork.QUERY,0,"",""));
        }
        if(pending!=null && !pending.session.live(client.player,client.world,client.getNetworkHandler()))pending=null;
        if(pending!=null && Util.getMeasuringTimeMs()>=pending.deadline) {
            Pending expired=pending;
            pending=null;
            if(expired.live(client)) expired.result.accept(false);
        }
        boolean mine=client.currentScreen instanceof MineScreen;
        if(channel() && mine && !mineWasOpen)
            ClientPlayNetworking.send(new SkillNetwork.Request(SkillNetwork.MINE_OPEN,0,"",""));
        if(channel() && mineWasOpen && !mine)
            ClientPlayNetworking.send(new SkillNetwork.Request(SkillNetwork.MINE_RETURN,0,"",""));
        mineWasOpen=mine;
    }

    public static boolean canOpen(MinecraftClient client) {
        if(client.player==null || client.world==null) return false;
        if(client.getServer()!=null || channel()) return true;
        client.player.sendMessage(Text.translatable("mcfriend.skills.server_required"),true);
        return false;
    }

    public static void purchase(String branch,String node,Consumer<Boolean> result) {
        MinecraftClient client=MinecraftClient.getInstance();
        if(client.player==null || client.world==null) {result.accept(false);return;}
        if(client.getServer()!=null) {
            result.accept(SkillPurchaseRules.purchase(branch,node));
            return;
        }
        if(!received || !channel() || pending!=null || connection!=client.getNetworkHandler() || !client.player.getUuid().equals(owner)) {result.accept(false);return;}
        if(++nextSequence<=0) nextSequence=1;
        pending=new Pending(nextSequence,client.currentScreen,result,Util.getMeasuringTimeMs()+5000,
                new net.donila.friend.client.ClientSession(client.player,client.world,client.getNetworkHandler()));
        ClientPlayNetworking.send(new SkillNetwork.Request(SkillNetwork.BUY,nextSequence,branch,node));
    }
}
