package net.donila.friend.home;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.net.BoryaAccess;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class StockPawSync {
    private record Sent(ServerWorld world,long[] positions){}
    private static final Map<UUID,Sent> sent=new HashMap<>();
    private StockPawSync(){}
    public static void register(){
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.UNLOAD.register((server,world)->sent.values().removeIf(s->s.world==world));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server->sent.clear());
    }
    public static void forget(ServerPlayerEntity player){sent.remove(player.getUuid());}
    public static void tick(MinecraftServer server){
        if(server.getTicks()%20!=0)return;
        for(var world:server.getWorlds())for(var player:world.getPlayers())refresh(player);
    }
    public static void refresh(ServerPlayerEntity player){
        if(!ServerPlayNetworking.canSend(player,StockPaws.TYPE))return;
        var world=player.getServerWorld();
        long[] positions=visible(world,player);
        Sent previous=sent.get(player.getUuid());
        if(previous!=null&&previous.world==world&&Arrays.equals(previous.positions,positions))return;
        ServerPlayNetworking.send(player,new StockPaws(world.getRegistryKey().getValue(),positions));
        sent.put(player.getUuid(),new Sent(world,positions));
    }
    private static long[] visible(ServerWorld world,ServerPlayerEntity player){
        if(world.getEntitiesByType(ModEntities.BORYA,b->BoryaAccess.owns(player,b)).isEmpty())return new long[0];
        BlockPos at=player.getBlockPos();
        var positions=new ArrayList<BlockPos>();
        for(int x=(at.getX()-48)>>4;x<=(at.getX()+48)>>4;x++)
            for(int z=(at.getZ()-48)>>4;z<=(at.getZ()+48)>>4;z++){
                var chunk=world.getChunkManager().getWorldChunk(x,z,false);
                if(chunk==null)continue;
                for(var be:chunk.getBlockEntities().values()){
                    BlockPos p=be.getPos();
                    if(player.squaredDistanceTo(Vec3d.ofCenter(p))<=48*48
                            &&player.getUuid().equals(Placed.of(world).stockOwner(p))
                            &&StockAccess.marked(world,p,player.getUuid()))positions.add(p.toImmutable());
                }
            }
        return positions.stream().sorted(Comparator.comparingDouble(p->player.squaredDistanceTo(Vec3d.ofCenter(p))))
                .limit(512).mapToLong(BlockPos::asLong).sorted().distinct().toArray();
    }
}
