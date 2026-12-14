package net.donila.friend.entity;

import java.lang.reflect.Method;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;

/** Optional read-only lookup of online Carry On 1.21.1 payloads.
 * The persistent UNLOADED_WITH_PLAYER reservation remains the primary path.
 * Never instantiate or deserialize a second entity merely to inspect it.
 */
final class CarryOnPresence {
    private static final boolean INSTALLED=FabricLoader.getInstance().isModLoaded("carryon");
    private static Method getCarryData;
    private static Method getContentNbt;
    private static boolean unavailable;

    private CarryOnPresence() {}

    static boolean contains(MinecraftServer server, UUID id) {
        if (!INSTALLED || unavailable) return false;
        try {
            if (getCarryData==null) {
                var manager=Class.forName("tschipp.carryon.common.carry.CarryOnDataManager");
                var data=Class.forName("tschipp.carryon.common.carry.CarryOnData");
                getCarryData=manager.getMethod("getCarryData",PlayerEntity.class);
                getContentNbt=data.getMethod("getContentNbt");
            }
            String type=Registries.ENTITY_TYPE.getId(ModEntities.BORYA).toString();
            for (var player:server.getPlayerManager().getPlayerList()) {
                Object data=getCarryData.invoke(null,player);
                if (data!=null && getContentNbt.invoke(data) instanceof NbtCompound nbt
                        && type.equals(nbt.getString("id")) && nbt.containsUuid("UUID")
                        && id.equals(nbt.getUuid("UUID"))) return true;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            unavailable=true;
            McFriend.LOGGER.warn("Carry On legacy payload lookup unavailable; player-storage lifecycle protection remains active",error);
        }
        return false;
    }
}
