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
    public static void partial(BoryaEntity who,PlayerEntity owner,int got,int count,String reason,boolean waiting) {
        boolean en=Язык.normalize(who.dialogueLanguage()).equals("en_us");
        String explanation=reason(reason,en);
        if(waiting) explanation += en ? ". I'll finish once I get another pickaxe" : ". Продолжу, когда получу другую кирку";
        notify(who,owner,"partial","partial_reason",Map.of("got",Integer.toString(got),"count",Integer.toString(count),"reason",explanation),got,count,explanation);
    }
    public static void resume(BoryaEntity who,PlayerEntity owner,int left) {
        if(owner==null || !owner.isAlive() || owner.isSpectator() || !owner.getUuid().equals(who.хозяин()))return;
        // Reuse the ordinary mine departure dialogue rather than duplicate its voice assets.
        if(owner.getWorld()==who.getWorld() && owner.squaredDistanceTo(who)<=256
                && who.ответить(Lines.САМ_В_ШАХТУ_ИДУ,owner))return;
        owner.sendMessage(Text.translatable("mcfriend.requests.resume",left),false);
    }
    static String reason(String reason,boolean en) {
        return switch(reason == null ? "" : reason) {
            case "нет кирки" -> en ? "my pickaxe broke or I have no suitable one" : "сломалась кирка или нет подходящей";
            case "устал" -> en ? "I'm exhausted" : "я устал";
            case "голоден" -> en ? "I'm hungry and have no food" : "я проголодался, а еды нет";
            case "мало здоровья" -> en ? "my health is low" : "у меня мало здоровья";
            case "20 минут" -> en ? "it's taking too long" : "слишком долго не получается закончить";
            case "застрял" -> en ? "I can't find a safe route" : "не получается найти безопасный путь";
            case "злые" -> en ? "hostile mobs are nearby" : "рядом опасные мобы";
            case "нет места" -> en ? "I couldn't find a suitable mine location" : "не нашёл подходящего места для шахты";
            case "до шахты не дойти" -> en ? "I can't reach the mine" : "не могу добраться до шахты";
            case "лестницу завалило" -> en ? "the staircase is blocked" : "лестница завалена";
            case "нет блоков" -> en ? "I lack blocks to make a safe passage" : "не хватает блоков для безопасного прохода";
            case "мешок полон" -> en ? "my bag is full" : "мешок заполнен";
            case "ты уходишь" -> en ? "you're moving too far away" : "ты уходишь слишком далеко";
            case "other" -> en ? "I can't safely continue mining" : "не получается безопасно продолжить добычу";
            default -> en ? "I can't safely continue mining" : "не получается безопасно продолжить добычу";
        };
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
