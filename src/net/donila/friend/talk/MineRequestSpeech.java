package net.donila.friend.talk;

import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

/** Owner-facing notices follow the companion's usual speech/voice path nearby.
 * Far away (or if dialogue is suppressed), only the requesting player gets chat. */
public final class MineRequestSpeech {
    private MineRequestSpeech() {}
    public static void accept(BoryaEntity who,PlayerEntity owner,Block block,int count) {
        notify(who,owner,"accept","accepted",Map.of("count",Integer.toString(count)),block.getName(),count);
    }
    public static void cancel(BoryaEntity who,PlayerEntity owner) {
        notify(who,owner,"cancel","cancelled",Map.of());
    }
    public static void partial(BoryaEntity who,PlayerEntity owner,int got,int count) {
        notify(who,owner,"partial","partial",Map.of("got",Integer.toString(got),"count",Integer.toString(count)),got,count);
    }
    public static void complete(BoryaEntity who,PlayerEntity owner) {
        notify(who,owner,"complete","complete",Map.of());
    }
    private static void notify(BoryaEntity who,PlayerEntity owner,String line,String chat,Map<String,String> words,Object... args) {
        if(owner==null || !owner.isAlive() || owner.isSpectator() || !owner.getUuid().equals(who.хозяин()))return;
        if(owner.getWorld()==who.getWorld() && owner.squaredDistanceTo(who)<=256
                && who.ответить(McFriend.id("mine_request_"+line),owner,Set.of(),words))return;
        owner.sendMessage(Text.translatable("mcfriend.requests."+chat,args),false);
    }
}
