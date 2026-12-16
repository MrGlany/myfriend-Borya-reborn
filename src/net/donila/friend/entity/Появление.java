/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.МирЗагружен;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Язык;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Уход;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.PersistentState;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

public final class Появление
extends PersistentState {
    private static final String ИМЯ = "mcfriend_borya_appeared";
    private static final PersistentState.Type<Появление> FACTORY = new PersistentState.Type<>(Появление::new, Появление::load, null);
    private static final long ПЕРВЫЕ_ДНИ = 1L;
    public static boolean первыеДниНаСтенде;
    private static final boolean СТЕНД;
    private static final long НОВЫЙ_МИР = 1200L;
    private boolean решено;
    // Постоянный учёт: игрок -> UUID его Бори. Не зависит от загрузки чанков.
    private final Map<String, String> владельцы = new HashMap<String, String>();
    private final Map<String, Long> ждалБорю = new HashMap<String, Long>();
    private record RecoveryPrompt(UUID companion,long expires){}
    private final Map<UUID,RecoveryPrompt> recoveryPrompts=new HashMap<>();
    private static final Set<UUID> ЗАГРУЖЕНЫ;

    public static boolean первыеДни(World мир) {
        return (!СТЕНД || первыеДниНаСтенде) && мир.getTimeOfDay() / 24000L < 1L;
    }

    private Появление() {
    }

    private static Появление load(NbtCompound тег, RegistryWrapper.WrapperLookup реестры) {
        Появление память = new Появление();
        память.решено = тег.getBoolean("решено");
        if (тег.contains("Хозяева")) {
            NbtCompound карта = тег.getCompound("Хозяева");
            for (String ключ : карта.getKeys()) {
                try {
                    String owner = UUID.fromString(ключ).toString();
                    String companion = UUID.fromString(карта.getString(ключ)).toString();
                    память.владельцы.put(owner, companion);
                } catch (IllegalArgumentException invalid) {
                    McFriend.LOGGER.warn("Ignoring malformed companion association: {}", ключ);
                }
            }
        }
        if (тег.contains("ЖдалБорю")) {
            NbtCompound карта = тег.getCompound("ЖдалБорю");
            for (String ключ : карта.getKeys()) {
                if (память.владельцы.containsKey(ключ)
                        && карта.contains(ключ, net.minecraft.nbt.NbtElement.LONG_TYPE)) {
                    память.ждалБорю.put(ключ, карта.getLong(ключ));
                }
            }
        }
        return память;
    }

    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.putBoolean("решено", this.решено);
        NbtCompound карта = new NbtCompound();
        for (Map.Entry<String, String> e : this.владельцы.entrySet()) {
            карта.putString(e.getKey(), e.getValue());
        }
        nbt.put("Хозяева", карта);
        NbtCompound ждал = new NbtCompound();
        for (Map.Entry<String, Long> e : this.ждалБорю.entrySet()) {
            ждал.putLong(e.getKey(), e.getValue().longValue());
        }
        nbt.put("ЖдалБорю", ждал);
        return nbt;
    }

    public static void register() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> ЗАГРУЖЕНЫ.clear());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!(entity instanceof BoryaEntity боря) || боря.хозяин() == null || !боря.isAlive()
                    || боря.isRemoved() || Уход.ушёл(world, боря.хозяин())) return;
            Появление память = память(world.getServer());
            память.reconcileLoaded(world.getServer(), боря.хозяин(), боря);
        });
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> {
            Появление.вошёл(связь.getPlayer(), сервер);
            Появление.обновитьИмена(сервер);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((связь, сервер) -> {
            ЗАГРУЖЕНЫ.remove(связь.getPlayer().getUuid());
            память(сервер).recoveryPrompts.remove(связь.getPlayer().getUuid());
            Появление.обновитьИмена(сервер);
        });
        // Яйцо — обычный предмет и при смерти выпадает. Если игрок умер до
        // призыва Бори (особенно в лаве), он оставался без яйца до перезахода.
        // На респавне возвращаем яйцо, если Бори у игрока так и нет.
        ServerPlayerEvents.AFTER_RESPAWN.register((старый, новый, жив) -> {
            if (!жив && новый != null) {
                Появление.послеСмерти(новый);
            }
        });
        PayloadTypeRegistry.playC2S().register(МирЗагружен.TYPE, МирЗагружен.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(МирЗагружен.TYPE, (знак, context) -> Появление.загрузился(context.player()));
    }

    private static void послеСмерти(ServerPlayerEntity игрок) {
        MinecraftServer сервер = игрок.getServer();
        if (сервер == null || игрок.isSpectator() || !ДругойМир.верхний(игрок.getServerWorld())
                || Уход.ушёл(игрок.getServerWorld(), игрок.getUuid())) {
            return;
        }
        if (ужеЕсть(игрок)) return;
        ItemStack яйцо = new ItemStack((ItemConvertible)net.donila.friend.item.ModItems.BORYA_EGG);
        if (!игрок.getInventory().contains(яйцо)) {
            if (!игрок.getInventory().insertStack(яйцо)) return;
            игрок.sendMessage((net.minecraft.text.Text)net.minecraft.text.Text.translatable("mcfriend.ui.egg_returned"), false);
            McFriend.LOGGER.info("Боря: яйцо возвращено после смерти игроку {}", игрок.getName().getString());
        }
    }

    public static void загрузился(ServerPlayerEntity игрок) {
        if (net.donila.friend.net.RequestGuard.connected(игрок)) {
            ЗАГРУЖЕНЫ.add(игрок.getUuid());
        }
    }

    static boolean загружен(PlayerEntity игрок) {
        return ЗАГРУЖЕНЫ.contains(игрок.getUuid());
    }

    public static void поздороваться(BoryaEntity боря) {
        // Первую фразу говорим один раз за жизнь Бори, а не при каждом входе
        // в мир (issue #5). Флаг переживает перезапуск — хранится в NBT.
        if (боря.здоровался()) {
            боря.поздороваться(false);
            return;
        }
        if (!Lines.знаем(Lines.ПЕРВАЯ_ФРАЗА)) {
            боря.поздороваться(false);
            return;
        }
        for (PlayerEntity игрок : боря.getWorld().getPlayers()) {
            if (!боря.мой(игрок) || !игрок.isAlive() || игрок.isSpectator() || !Появление.загружен(игрок) || !Teleport.наЭкране(игрок, боря) || !Remark.сказать(боря, Lines.ПЕРВАЯ_ФРАЗА, null)) continue;
            боря.здоровался(true);
            боря.поздороваться(false);
            McFriend.LOGGER.info("Боря: новый мир — ты меня увидел, первая фраза");
            return;
        }
    }

    /**
     * Учёт хозяев должен быть общим для всех измерений, как и «Боря ушёл
     * навсегда» в {@link Уход}. Раньше состояние бралось из мира, в котором
     * игрок вошёл, поэтому реконнект в аду/Крае не видел Борю из верхнего мира
     * и разрешал создать второго.
     */
    private static Появление память(MinecraftServer сервер) {
        return (Появление)сервер.getOverworld().getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
    }

    static Set<UUID> knownOwners(MinecraftServer server) {
        return память(server).владельцы.keySet().stream().map(UUID::fromString)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    static UUID ownerForCompanion(MinecraftServer server, UUID id) {
        for (var entry : память(server).владельцы.entrySet())
            if (id.toString().equals(entry.getValue())) return UUID.fromString(entry.getKey());
        return null;
    }

    /** Ищет Борю по UUID во всех измерениях: его чанк может быть загружен не там, где игрок. */
    private static BoryaEntity найти(MinecraftServer сервер, String uuid) {
        final UUID id;
        try {
            id = UUID.fromString(uuid);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
        for (ServerWorld мир : сервер.getWorlds()) {
            if (мир.getEntity(id) instanceof BoryaEntity боря && боря.isAlive() && !боря.isRemoved()) return боря;
        }
        return null;
    }

    private static BoryaEntity найтиПоХозяину(MinecraftServer сервер, UUID хозяин) {
        for (ServerWorld мир : сервер.getWorlds()) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && хозяин.equals(б.хозяин()))) {
                return боря;
            }
        }
        return null;
    }

    /** Replace a provably wrong live association only with a unique, actually owned entity.
     * An unloaded UUID is never treated as proof of absence.
     */
    private void reconcileLoaded(MinecraftServer server, UUID owner, BoryaEntity loading) {
        String key = owner.toString();
        String saved = владельцы.get(key);
        BoryaEntity recorded = saved == null ? null : найти(server, saved);
        if (saved != null && (recorded == null || recorded.хозяин() == null
                || owner.equals(recorded.хозяин()))) return;
        BoryaEntity candidate = null;
        for (ServerWorld world : server.getWorlds()) {
            for (BoryaEntity entity : world.getEntitiesByType(ModEntities.BORYA,
                    b -> b.isAlive() && !b.isRemoved() && owner.equals(b.хозяин()))) {
                if (candidate != null && candidate != entity) return;
                candidate = entity;
            }
        }
        // ENTITY_LOAD can run before the entity is visible through a world query.
        if (loading != null && owner.equals(loading.хозяин())) {
            if (candidate != null && candidate != loading) return;
            candidate = loading;
        }
        if (candidate == null) return;
        владельцы.put(key, candidate.getUuid().toString());
        ждалБорю.remove(key);
        markDirty();
        if (saved != null) McFriend.LOGGER.warn("Repaired foreign Borya association for {}: {} -> {}", owner, saved, candidate.getUuid());
    }

    private boolean reservedForOther(UUID owner, BoryaEntity entity) {
        String id = entity.getUuid().toString();
        return владельцы.entrySet().stream().anyMatch(e -> id.equals(e.getValue()) && !owner.toString().equals(e.getKey()));
    }

    /** Explicitly remove one provably incorrect alias; never erase the actual companion or ticket. */
    public static boolean unlinkForeign(MinecraftServer server, UUID owner, UUID companion) {
        Появление data = память(server);
        String key = owner.toString(), id = companion.toString();
        if (!id.equals(data.владельцы.get(key))) return false;
        BoryaEntity actual = найти(server, id);
        if (actual == null || actual.хозяин() == null || owner.equals(actual.хозяин())) return false;
        data.reconcileLoaded(server, actual.хозяин(), actual);
        data.reconcileLoaded(server, owner, null);
        if (id.equals(data.владельцы.get(key))) {
            data.владельцы.remove(key);
            data.ждалБорю.remove(key);
            data.markDirty();
        }
        McFriend.LOGGER.warn("Operator repaired foreign association {} -> {}", owner, companion);
        return true;
    }

    /** Уже есть Боря — в любом измерении или в сохранении мира. Нужно яйцу, чтобы не спавнить копию. */
    public static boolean ужеЕсть(ServerPlayerEntity игрок) {
        MinecraftServer сервер = игрок.getServer();
        if (сервер == null) {
            return false;
        }
        Появление память = Появление.память(сервер);
        память.reconcileLoaded(сервер, игрок.getUuid(), null);
        String saved = память.владельцы.get(игрок.getUuid().toString());
        if (saved != null) {
            try { OwnLoading.requestWake(сервер, UUID.fromString(saved)); }
            catch (IllegalArgumentException invalid) { /* validated on load */ }
            return true;
        }
        return Появление.найтиПоХозяину(сервер, игрок.getUuid()) != null;
    }

    /** Does not alter state. Only the owner of the recorded UUID may request
     * replacement, and an ambiguous alias or a live owned entity blocks it. */
    public static UUID missingForEgg(ServerPlayerEntity player) {
        var server=player.getServer();
        if(server==null || !player.isAlive() || player.isSpectator()
                || !ДругойМир.верхний(player.getServerWorld())
                || Уход.ушёл(player.getServerWorld(),player.getUuid()))return null;
        var data=память(server);
        String owner=player.getUuid().toString(),saved=data.владельцы.get(owner);
        if(saved==null || найтиПоХозяину(server,player.getUuid())!=null)return null;
        if(data.владельцы.entrySet().stream().anyMatch(e->saved.equals(e.getValue())&&!owner.equals(e.getKey())))return null;
        UUID id=UUID.fromString(saved);
        return OwnLoading.verifiedMissing(server,id)?id:null;
    }

    /** Only the indexed owner receives the temporary carried status. */
    public static boolean storedWithPlayer(ServerPlayerEntity player) {
        var server=player.getServer();
        if (server==null) return false;
        String saved=память(server).владельцы.get(player.getUuid().toString());
        if (saved==null || найтиПоХозяину(server,player.getUuid())!=null) return false;
        return OwnLoading.storedWithPlayer(server,UUID.fromString(saved));
    }

    public static boolean unresolvedForEgg(ServerPlayerEntity player) {
        var server=player.getServer();
        if(server==null)return false;
        String saved=память(server).владельцы.get(player.getUuid().toString());
        return saved!=null && найти(server,saved)==null && найтиПоХозяину(server,player.getUuid())==null;
    }

    /** Issue a short-lived, UUID-bound confirmation after displaying the warning.
     * Even a first click while already sneaking cannot silently replace a companion. */
    public static boolean promptEggRecovery(ServerPlayerEntity player) {
        UUID id=missingForEgg(player);
        if(id==null)return false;
        var server=player.getServer();
        память(server).recoveryPrompts.put(player.getUuid(),new RecoveryPrompt(id,server.getOverworld().getTime()+1200));
        return true;
    }

    public static boolean canConfirmEggRecovery(ServerPlayerEntity player) {
        UUID id=missingForEgg(player);
        if(id==null || !player.isSneaking())return false;
        var server=player.getServer();
        var prompt=память(server).recoveryPrompts.get(player.getUuid());
        return prompt!=null && id.equals(prompt.companion()) && server.getOverworld().getTime()<=prompt.expires();
    }

    /** Give back a usable egg when a verified orphan is found in survival. */
    static void offerRecoveryEgg(MinecraftServer server,UUID companion){
        var data=память(server);
        for(var entry:data.владельцы.entrySet()){
            if(!companion.toString().equals(entry.getValue()))continue;
            var player=server.getPlayerManager().getPlayer(UUID.fromString(entry.getKey()));
            if(player==null || !companion.equals(missingForEgg(player)))continue;
            ItemStack egg=new ItemStack(net.donila.friend.item.ModItems.BORYA_EGG);
            if(!player.getInventory().contains(egg) && player.getInventory().insertStack(egg))
                player.sendMessage(net.minecraft.text.Text.translatable("mcfriend.ui.egg_recover_confirm"),false);
        }
    }

    /** Explicit sneak-use only. Do not lose the old association if the new
     * entity cannot be spawned. The old entity's inventory cannot be recreated. */
    public static BoryaEntity recoverWithEgg(ServerPlayerEntity player) {
        if(!canConfirmEggRecovery(player))return null;
        UUID old=missingForEgg(player);
        if(old==null)return null;
        var server=player.getServer();
        BoryaEntity replacement=spawnNew(player);
        if(replacement==null)return null;
        if(!OwnLoading.clearVerifiedMissing(server,old)){
            replacement.discard();
            return null;
        }
        память(server).recoveryPrompts.remove(player.getUuid());
        закрепить(replacement,player);
        McFriend.LOGGER.warn("Owner {} confirmed replacement of missing Borya {} -> {}",player.getUuid(),old,replacement.getUuid());
        return replacement;
    }

    private static void вошёл(ServerPlayerEntity игрок, MinecraftServer сервер) {
        ЗАГРУЖЕНЫ.remove(игрок.getUuid());
        if (System.getProperty("fabric-api.gametest") != null || игрок.isSpectator()) {
            return;
        }
        ServerWorld мир = игрок.getServerWorld();
        if (Уход.ушёл(мир, игрок.getUuid())) {
            return;
        }
        Появление память = Появление.память(сервер);
        String ключ = игрок.getUuid().toString();
        память.reconcileLoaded(сервер, игрок.getUuid(), null);
        String известный = память.владельцы.get(ключ);

        // У игрока уже есть Боря — даже если его чанк сейчас не загружен.
        // Раньше проверка смотрела только загруженные сущности и спавнила второго.
        if (известный != null) {
            UUID missing=missingForEgg(игрок);
            if(missing!=null){offerRecoveryEgg(сервер,missing);return;}
            BoryaEntity боря = Появление.найти(сервер, известный);
            if (боря != null && (игрок.getUuid().equals(боря.хозяин())
                    || боря.хозяин() == null && !память.reservedForOther(игрок.getUuid(), боря))) {
                боря.хозяин(игрок.getUuid());
                Появление.назвать(боря, игрок);
                if (боря.getWorld() == мир) {
                    боря.поздороваться(true);
                }
                память.ждалБорю.remove(ключ);
                память.markDirty();
                return;
            }
            // A recorded location is stronger evidence than a wall-clock timeout.
            // A stale association must never steal a companion already owned by someone else.
            if (боря == null) {
                try {
                    if (OwnLoading.requestWake(сервер, UUID.fromString(известный))) return;
                } catch (IllegalArgumentException ignored) {
                    // Invalid legacy UUID: use the existing recovery path below.
                }
            }
            // An old association without a ticket may still point to an unloaded
            // companion. Time spent online is not evidence that it vanished.
            if (память.ждалБорю.putIfAbsent(ключ, сервер.getOverworld().getTime()) == null) {
                память.markDirty();
                McFriend.LOGGER.warn("Unresolved Borya association: owner {}, companion {}. Use /боря recovery status {}.", ключ, известный, известный);
            }
            return;
        }

        // Старое сохранение без записи хозяина: ищем своего Борю во всех мирах.
        BoryaEntity свой = Появление.найтиПоХозяину(сервер, игрок.getUuid());
        if (свой != null) {
            память.владельцы.put(ключ, свой.getUuid().toString());
            память.ждалБорю.remove(ключ);
            память.markDirty();
            return;
        }

        // Подхватываем ничейного Борю рядом, только если он ещё никому не принадлежит.
        for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && !б.isRemoved() && б.хозяин() == null
                && !память.reservedForOther(игрок.getUuid(), б) && б.squaredDistanceTo((Entity)игрок) <= 4096.0)) {
            боря.хозяин(игрок.getUuid());
            память.владельцы.put(ключ, боря.getUuid().toString());
            память.ждалБорю.remove(ключ);
            память.markDirty();
            Появление.назвать(боря, игрок);
            боря.поздороваться(true);
            return;
        }

        // В аду и Крае Боря не живёт (см. BoryaEntity#canTeleportBetween).
        // Не выдаём там яйцо: иначе копия появится, пока настоящий Боря ждёт
        // в незагруженном чанке верхнего мира.
        if (!ДругойМир.верхний((World)мир)) {
            return;
        }

        // Вместо авто-спавна игрок получает яйцо и решает сам — нужен Боря или нет.
        ItemStack яйцо = new ItemStack((ItemConvertible)net.donila.friend.item.ModItems.BORYA_EGG);
        if (!игрок.getInventory().contains(яйцо)) {
            if (!игрок.getInventory().insertStack(яйцо)) return;
            игрок.sendMessage((net.minecraft.text.Text)net.minecraft.text.Text.translatable("mcfriend.ui.egg_invite"), false);
            McFriend.LOGGER.info("Боря: выдано яйцо игроку {}", игрок.getName().getString());
        }
    }

    /**
     * Боря погиб по-настоящему (например, /kill или падение в бездну). Снимаем
     * запись «у игрока есть Боря», иначе яйцо навсегда отвечает «Боря уже с
     * тобой», хотя сущности в мире нет, и нового Борю можно получить только
     * перезаходом в мир.
     */
    public static void забыть(BoryaEntity боря) {
        MinecraftServer сервер = боря.getServer();
        if (сервер == null) {
            return;
        }
        Появление память = Появление.память(сервер);
        String uuid = боря.getUuid().toString();
        boolean изменено = память.владельцы.entrySet().removeIf(запись -> {
            if (!uuid.equals(запись.getValue())) return false;
            память.ждалБорю.remove(запись.getKey());
            return true;
        });
        if (изменено) {
            память.markDirty();
            McFriend.LOGGER.info("Боря: погиб по-настоящему, запись хозяина снята ({})", uuid);
            Появление.обновитьИмена(сервер);
        }
    }

    public static java.util.List<String> recoveryStatus(MinecraftServer server, UUID id) {
        java.util.List<String> result = new java.util.ArrayList<>(OwnLoading.recoveryStatus(server, id));
        Появление память = память(server);
        память.владельцы.forEach((owner, companion) -> {
            if (id.toString().equals(companion)) result.add("indexed owner: " + owner);
        });
        BoryaEntity actual = найти(server, id.toString());
        if (actual != null) result.add("actual owner: " + actual.хозяин());
        return java.util.List.copyOf(result);
    }

    /** Called only by the explicit operator recovery command, not reconnect/spawn logic. */
    public static boolean forgetMissing(MinecraftServer server, UUID id) {
        if (!OwnLoading.mayForgetMissing(server, id)) return false;
        Появление память = память(server);
        boolean tickets = OwnLoading.forgetMissing(server, id);
        boolean owners = память.владельцы.entrySet().removeIf(entry -> {
            if (!id.toString().equals(entry.getValue())) return false;
            память.ждалБорю.remove(entry.getKey());
            return true;
        });
        if (owners) память.markDirty();
        if (tickets || owners) McFriend.LOGGER.warn("Operator recovery removed unresolved Borya record {}", id);
        return tickets || owners;
    }

    public static void закрепить(BoryaEntity боря, ServerPlayerEntity игрок) {
        боря.хозяин(игрок.getUuid());
        Появление память = Появление.память(игрок.getServer());
        память.владельцы.put(игрок.getUuid().toString(), боря.getUuid().toString());
        память.ждалБорю.remove(игрок.getUuid().toString());
        память.markDirty();
        Появление.назвать(боря, игрок);
        // Появился ещё один Боря — у остальных тоже может включиться ник.
        Появление.обновитьИмена(игрок.getServer());
    }

    static void назвать(BoryaEntity боря, ServerPlayerEntity игрок) {
        // В одиночке и на сервере с одним Борей ник хозяина не нужен:
        // надпись «Боря · ник» висит над котом без смысла (issue #7).
        if (!Появление.показыватьХозяина(игрок.getServer())) {
            боря.setCustomName(null);
            боря.setCustomNameVisible(false);
            return;
        }
        net.minecraft.util.Formatting[] цвета = new net.minecraft.util.Formatting[]{
            net.minecraft.util.Formatting.GOLD, net.minecraft.util.Formatting.YELLOW,
            net.minecraft.util.Formatting.GREEN, net.minecraft.util.Formatting.AQUA,
            net.minecraft.util.Formatting.LIGHT_PURPLE, net.minecraft.util.Formatting.RED,
            net.minecraft.util.Formatting.BLUE, net.minecraft.util.Formatting.DARK_GREEN};
        net.minecraft.util.Formatting цвет = цвета[Math.floorMod(игрок.getUuid().hashCode(), цвета.length)];
        net.minecraft.text.Text имя = net.minecraft.text.Text.translatable("mcfriend.ui.owner_name", игрок.getName())
            .copy().withColor(цвет.getColorValue().intValue());
        боря.setCustomName(имя);
        боря.setCustomNameVisible(true);
        McFriend.LOGGER.info("Боря: закреплён за {} ({})", игрок.getName().getString(), имя.getString());
    }

    private static boolean показыватьХозяина(MinecraftServer сервер) {
        if (сервер == null) {
            return false;
        }
        // На выделенном сервере Борь несколько и хозяин в надписи полезен.
        if (сервер.isDedicated()) {
            return true;
        }
        // В одиночке/на LAN — только если Боря не один.
        return Появление.память(сервер).владельцы.size() > 1;
    }

    /** Пересчитать надписи, когда игрок зашёл/вышел или появился ещё один Боря. */
    public static void обновитьИмена(MinecraftServer сервер) {
        if (сервер == null) {
            return;
        }
        for (ServerWorld мир : сервер.getWorlds()) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive())) {
                UUID хозяин = боря.хозяин();
                if (хозяин == null) {
                    continue;
                }
                ServerPlayerEntity игрок = сервер.getPlayerManager().getPlayer(хозяин);
                if (игрок != null) {
                    Появление.назвать(боря, игрок);
                }
            }
        }
    }

    /** Return is restricted to the departed owner's profile; live and ambiguous records block it. */
    public static boolean canReunite(ServerPlayerEntity owner, BoryaEntity allowed) {
        if (!Уход.eligible(owner)) return false;
        MinecraftServer server=owner.getServer();
        String saved=память(server).владельцы.get(owner.getUuid().toString());
        if (saved!=null) {
            UUID id;
            try { id=UUID.fromString(saved); } catch (IllegalArgumentException ex) { return false; }
            if ((allowed==null || !id.equals(allowed.getUuid())) && !Уход.departedId(server,id)) return false;
            if (память(server).владельцы.entrySet().stream().anyMatch(e ->
                    saved.equals(e.getValue()) && !owner.getUuid().toString().equals(e.getKey()))) return false;
        }
        for (ServerWorld world:server.getWorlds())
            for (BoryaEntity entity:world.getEntitiesByType(ModEntities.BORYA,b ->
                    b.isAlive() && !b.isRemoved() && owner.getUuid().equals(b.хозяин())))
                if (entity!=allowed) return false;
        return true;
    }

    public static BoryaEntity spawnReturning(ServerPlayerEntity owner, BlockPos pos, UUID bait, NbtCompound profile) {
        if (!canReunite(owner,null)) return null;
        ServerWorld world=owner.getServerWorld();
        BoryaEntity who=ModEntities.BORYA.create(world);
        if (who==null) return null;
        Vec3d at=Vec3d.ofBottomCenter(pos);
        who.refreshPositionAndAngles(at.x,at.y,at.z,0,0);
        if (!world.isSpaceEmpty(who)) return null;
        who.initialize(world,world.getLocalDifficulty(pos),SpawnReason.COMMAND,null);
        who.хозяин(owner.getUuid());
        who.restoreReunionSnapshot(profile);
        who.beginReunion(bait);
        if (!world.spawnEntity(who)) return null;
        // Reserve the provisional UUID before allowing another scent search, including after reload.
        var data=память(owner.getServer());
        data.владельцы.put(owner.getUuid().toString(),who.getUuid().toString());
        data.markDirty();
        return who;
    }

    public static BoryaEntity появиться(ServerPlayerEntity игрок) {
        ServerWorld мир = игрок.getServerWorld();
        if (!ДругойМир.верхний(мир) || игрок.isSpectator() || !игрок.isAlive() || ужеЕсть(игрок)) return null;
        if (Уход.ушёл(мир, игрок.getUuid())) {
            McFriend.LOGGER.info("Боря: ушёл из этого мира навсегда — не появляюсь");
            return null;
        }
        return spawnNew(игрок);
    }

    private static BoryaEntity spawnNew(ServerPlayerEntity игрок) {
        ServerWorld мир=игрок.getServerWorld();
        BoryaEntity боря = (BoryaEntity)ModEntities.BORYA.create((World)мир);
        if (боря == null) {
            return null;
        }
        // Раньше Боря появлялся с двумя стаками земли «на постройки». Игрок
        // видел бесплатные блоки в инвентаре и жаловался, что Боря строит
        // мосты из них на воде. Материалы он должен добывать/просить сам.
        боря.bag().setStack(27, КиркаХозяйки.новая());
        BlockPos я = игрок.getBlockPos();
        BlockPos место = Spots.near((BlockView)мир, Spots.of((World)мир), я, 2, 4, 4, 3, я, боря.getHeight());
        Vec3d где = Vec3d.ofBottomCenter((Vec3i)(место != null ? место : я));
        float поворот = (float)(Math.atan2(игрок.getZ() - где.z, игрок.getX() - где.x) * 180.0 / Math.PI) - 90.0f;
        боря.refreshPositionAndAngles(где.x, где.y, где.z, поворот, 0.0f);
        боря.setHeadYaw(поворот);
        боря.initialize((ServerWorldAccess)мир, мир.getLocalDifficulty(боря.getBlockPos()), SpawnReason.COMMAND, null);
        if (!мир.spawnEntity((Entity)боря)) return null;
        McFriend.LOGGER.info("Боря: новый мир — появился рядом с тобой, {}", боря.getBlockPos().toShortString());
        return боря;
    }

    static {
        СТЕНД = System.getProperty("fabric-api.gametest") != null;
        ЗАГРУЖЕНЫ = ConcurrentHashMap.newKeySet();
    }
}

