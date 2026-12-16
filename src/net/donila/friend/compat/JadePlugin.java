package net.donila.friend.compat;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Discovered only by Jade. No Jade classes are referenced by McFriend's main entrypoint. */
public final class JadePlugin implements IWailaPlugin {
    private static final Identifier ID=Identifier.of("mcfriend","companion");
    @Override public void register(IWailaCommonRegistration registration){
        registration.registerEntityDataProvider(Server.INSTANCE,BoryaEntity.class);
    }
    @Override public void registerClient(IWailaClientRegistration registration){
        registration.registerEntityComponent(Client.INSTANCE,BoryaEntity.class);
    }
    private enum Server implements IServerDataProvider<EntityAccessor>{
        INSTANCE;
        public Identifier getUid(){return ID;}
        public void appendServerData(NbtCompound data,EntityAccessor accessor){
            if(accessor.getEntity() instanceof BoryaEntity who)CompanionTooltip.write(data,who,accessor.getPlayer());
        }
    }
    private enum Client implements IEntityComponentProvider{
        INSTANCE;
        public Identifier getUid(){return ID;}
        public void appendTooltip(ITooltip tooltip,EntityAccessor accessor,IPluginConfig config){
            if(accessor.getEntity() instanceof BoryaEntity who)
                CompanionTooltip.lines(accessor.getServerData(),who,accessor.getPlayer(),accessor.showDetails()).forEach(tooltip::add);
        }
    }
}
