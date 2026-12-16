package net.donila.friend.compat;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meters;
import net.donila.friend.okno.ДелоСтрокой;
import net.donila.friend.okno.WindowStatusText;
import net.donila.friend.talk.Язык;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Read-only snapshot for both optional HUD APIs. Never serialize the entity or its inventory. */
public final class CompanionTooltip {
    public static final String SNAPSHOT_TAG="mcfriend:companion";
    private CompanionTooltip(){}
    public static NbtCompound snapshot(BoryaEntity who,PlayerEntity viewer){
        var result=new NbtCompound();
        if(!(viewer instanceof ServerPlayerEntity player)||who.getWorld().isClient||who.getWorld()!=player.getWorld()
                ||!who.isAlive()||!player.isAlive()||player.squaredDistanceTo(who)>64)return result;
        result.putUuid("entity",who.getUuid());
        result.putString("state",who.погиб()?"mcfriend.tooltip.unconscious":who.вОбмороке()?"mcfriend.tooltip.fainted":who.isSleeping()?"mcfriend.tooltip.sleeping":"mcfriend.tooltip.companion");
        // Only the authenticated requesting owner receives detailed task or meters.
        if(!player.getUuid().equals(who.хозяин()))return result;
        var own=new NbtCompound();
        try(var scope=Язык.scope(Язык.для(player))){
            String action=WindowStatusText.translate(ДелоСтрокой.из(who).строка());
            if(action.length()>120)action=action.substring(0,120);
            own.putString("action",action);
        }
        own.putInt("satiety",percent(who,Meters.СЫТОСТЬ));
        own.putInt("energy",percent(who,Meters.ЭНЕРГИЯ));
        own.putInt("relationship",percent(who,Meters.ОТНОШЕНИЯ));
        result.put("owner",own);
        result.putUuid("viewer",player.getUuid());
        return result;
    }
    private static int percent(BoryaEntity who,String name){
        return Math.max(0,Math.min(100,(int)Math.round(who.meters().value(name)*10)));
    }
    public static void write(NbtCompound data,BoryaEntity who,PlayerEntity viewer){
        data.remove(SNAPSHOT_TAG);
        NbtCompound snap=snapshot(who,viewer);
        if(!snap.isEmpty())data.put(SNAPSHOT_TAG,snap);
    }
    public static List<Text> lines(NbtCompound data,BoryaEntity who,PlayerEntity viewer,boolean details){
        if(!data.contains(SNAPSHOT_TAG,NbtElement.COMPOUND_TYPE))return List.of();
        NbtCompound snap=data.getCompound(SNAPSHOT_TAG);
        if(!snap.containsUuid("entity")||!who.getUuid().equals(snap.getUuid("entity")))return List.of();
        var result=new ArrayList<Text>();
        String state=snap.getString("state");
        if(java.util.Set.of("mcfriend.tooltip.companion","mcfriend.tooltip.sleeping","mcfriend.tooltip.fainted","mcfriend.tooltip.unconscious").contains(state))
            result.add(Text.translatable(state).formatted(Formatting.GRAY));
        if(viewer==null||!snap.containsUuid("viewer")||!viewer.getUuid().equals(snap.getUuid("viewer"))||!snap.contains("owner",NbtElement.COMPOUND_TYPE))return result;
        NbtCompound own=snap.getCompound("owner");
        result.add(Text.translatable("mcfriend.tooltip.action",own.getString("action")));
        result.add(Text.translatable("mcfriend.tooltip.satiety",own.getInt("satiety")).formatted(Formatting.GOLD));
        result.add(Text.translatable("mcfriend.tooltip.energy",own.getInt("energy")).formatted(Formatting.AQUA));
        if(details)result.add(Text.translatable("mcfriend.tooltip.relationship",own.getInt("relationship")).formatted(Formatting.LIGHT_PURPLE));
        return result;
    }
}
