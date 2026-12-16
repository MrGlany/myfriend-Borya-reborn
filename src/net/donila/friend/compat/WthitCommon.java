package net.donila.friend.compat;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.Identifier;
import mcp.mobius.waila.api.ICommonRegistrar;
import mcp.mobius.waila.api.IDataProvider;
import mcp.mobius.waila.api.IWailaCommonPlugin;

public final class WthitCommon implements IWailaCommonPlugin {
    public static final Identifier ID=Identifier.of("mcfriend","companion");
    @Override public void register(ICommonRegistrar registrar){
        registrar.syncedConfig(ID,true,false);
        registrar.entityData((IDataProvider<BoryaEntity>)(data,accessor,config)->{
            CompanionTooltip.write(data.raw(),accessor.getTarget(),accessor.getPlayer());
        },BoryaEntity.class);
    }
}
