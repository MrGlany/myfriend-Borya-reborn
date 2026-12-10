/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Теснота;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionTypes;

public final class ДругойМир {
    static final double ДОГНАЛ = 10.0;
    static final double ДОШЁЛ = 5.0;
    static final int ДЕРЖАТЬ = 1;
    private boolean домойПешком;
    private final NetherJourney netherJourney = new NetherJourney();
    public NetherJourney netherJourney() { return netherJourney; }

    /** Cancel only the obsolete dimension-return task, not combat or other work. */
    public void cancelLegacyReturn(BoryaEntity who) {
        if (!домойПешком) return;
        домойПешком = false;
        тыВернулся = false;
        куда = null;
        if (who.tasks().current() instanceof ДомойПешком) who.tasks().прервать(who, "владелец позвал за собой");
    }
    private BlockPos куда;
    private boolean тыВернулся;
    // Historical coordinates are retained for administrators. Vanilla forced chunks
    // have no owner; removing one automatically could remove another mod/admin's ticket.
    private final Set<Long> legacyForced = new HashSet<>();
    private boolean legacyReported;
    private Мир pendingDestination;
    private UUID pendingOwner;
    private boolean драконПобеждён;
    public static boolean ТЫ_ВНЕ_ДЛЯ_СТЕНДА;

    public void clearOwnerEvents() {
        netherJourney.clear();
        pendingDestination = null;
        pendingOwner = null;
        this.домойПешком = false;
        this.куда = null;
        this.тыВернулся = false;
        this.драконПобеждён = false;
    }

    public boolean домойПешком() {
        return this.домойПешком;
    }

    public BlockPos куда() {
        return this.куда;
    }

    public static boolean верхний(World мир) {
        return Мир.какой(мир) == Мир.ВЕРХ;
    }

    public static void подключить() {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((ты, откуда, куда) -> {
            for (ServerWorld мир : ты.server.getWorlds()) {
                if (!ДругойМир.верхний((World)мир) && !мир.getRegistryKey().equals(World.NETHER)) continue;
                for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && ты.getUuid().equals(б.хозяин()))) {
                    боря.другойМир().netherJourney.confirm(боря, ты, откуда, куда);
                    if (ДругойМир.верхний((World)мир)) боря.другойМир().тыПерешёл(боря, Мир.какой((World)откуда), Мир.какой((World)куда));
                }
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((кто, край) -> {
            if (!(кто instanceof EnderDragonEntity) || кто.getRemovalReason() != Entity.RemovalReason.KILLED || Мир.какой((World)край) != Мир.КРАЙ || край.getPlayers().isEmpty()) {
                return;
            }
            for (ServerWorld мир : край.getServer().getWorlds()) {
                if (!ДругойМир.верхний((World)мир)) continue;
                for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive())) {
                    if (боря.хозяин() == null || край.getPlayers().stream().noneMatch(p -> p.getUuid().equals(боря.хозяин()))) continue;
                    if (боря.met().встреч(Lines.ШАХТА_ДРАКОН) != 0) continue;
                    боря.другойМир().драконПобеждён = true;
                    McFriend.LOGGER.info("Боря: дракон в Крае убит, пока ты там — при встрече порадуюсь");
                }
            }
        });
    }

    public void тыПерешёл(BoryaEntity who, Мир откуда, Мир куда) {
        if (куда == Мир.ВЕРХ) {
            pendingDestination = null;
            pendingOwner = null;
            if (this.домойПешком && откуда != Мир.ВЕРХ) {
                cancelLegacyReturn(who);
                who.flip("ходить за мной", true);
            }
            return;
        }
        if (откуда != Мир.ВЕРХ && pendingDestination == null) return;
        if (who.хозяин() == null) return;
        pendingDestination = куда;
        pendingOwner = who.хозяин();
    }

    private boolean mayTransition(BoryaEntity who) {
        return !who.ordered() && !who.fleeing() && !who.выбирается()
                && who.isAlive() && !who.погиб() && !who.isSleeping() && !who.вОбмороке()
                && (FollowMovement.followTask(who) || who.tasks().current() instanceof ДомойПешком
                    || who.tasks().current() instanceof Оффлайн);
    }

    private void applyPending(ServerWorld world, BoryaEntity who) {
        if (pendingDestination == null) return;
        if (pendingOwner == null || !pendingOwner.equals(who.хозяин())) {
            pendingDestination = null;
            pendingOwner = null;
            return;
        }
        if (pendingOwner != null) {
            ServerPlayerEntity owner = world.getServer().getPlayerManager().getPlayer(pendingOwner);
            if (owner == null) return;
            if (!owner.isAlive() || owner.isRemoved() || owner.isSpectator() || Мир.какой(owner.getWorld()) != pendingDestination) {
                pendingDestination = null;
                pendingOwner = null;
                return;
            }
        }
        if (!mayTransition(who)) return;
        Мир куда = pendingDestination;
        pendingDestination = null;
        pendingOwner = null;
        перейти(who, куда);
    }

    private void перейти(BoryaEntity who, Мир куда) {
        if (куда == Мир.АД) {
            // A confirmed real portal journey is handled by Follow, otherwise stay here.
            return;
        }
        boolean провожали;
        boolean кнопка = who.switched("ходить за мной");
        boolean вместеВШахте = who.шахта().заперта();
        boolean bl = провожали = who.проводить() != BoryaEntity.Проводить.НЕТ && Теснота.подЗемлёй(who.getWorld(), who.getBlockPos());
        if (кнопка) {
            who.flip("ходить за мной", false);
        }
        BlockPos домой = this.домой(who);
        if (куда == Мир.КРАЙ) {
            this.домойПешком = false;
            this.тыВернулся = false;
            boolean перенёс = Teleport.вМир(who, домой, "ты ушёл в Край — сразу " + (who.дом().дом() != null ? "домой" : "к точке появления мира"));
            McFriend.LOGGER.info("Боря: ты в Крае — кнопка {}, {}", (кнопка ? "погасла" : "не была"), (перенёс ? "перенёсся" : "перенестись не вышло"));
            if (перенёс) {
                who.tasks().прервать(who, "владелец ушёл в Край");
            } else {
                this.домойПешком = true;
                this.куда = домой;
            }
            return;
        }
        if (кнопка || вместеВШахте || провожали) {
            this.домойПешком = true;
            this.куда = домой;
            this.тыВернулся = false;
            who.проводить(BoryaEntity.Проводить.НЕТ);
            who.tasks().прервать(who, "владелец ушёл в ад");
            who.stop();
            McFriend.LOGGER.info("Боря: ты ушёл в ад ({}) — иду {} пешком, {}", new Object[]{кнопка ? "с кнопкой" : (вместеВШахте ? "шахта вместе" : "проводы"), who.дом().дом() != null ? "домой" : "к точке появления", домой.toShortString()});
        } else {
            McFriend.LOGGER.info("Боря: ты ушёл в ад — живу, как жил");
        }
    }

    private BlockPos домой(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null) {
            return BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z());
        }
        return who.getWorld().getSpawnPos();
    }

    public void tick(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (!legacyReported && !legacyForced.isEmpty()) {
            legacyReported = true;
            McFriend.LOGGER.warn("Боря {}: {} исторических forced chunks; автоматическое снятие небезопасно, проверьте /forceload query", who.getUuid(), legacyForced.size());
        }
        applyPending(мир, who);
        if (who.age % 10 == 0 && this.домойПешком) {
            this.дорогаДомой(мир, who);
        }
        if (who.age % 20 == 0) {
            this.радоватьсяПобеде(мир, who);
        }
    }

    private void радоватьсяПобеде(ServerWorld мир, BoryaEntity who) {
        if (!this.драконПобеждён) {
            return;
        }
        if (who.met().встреч(Lines.ШАХТА_ДРАКОН) > 0) {
            this.драконПобеждён = false;
            return;
        }
        if (who.isSleeping() || who.вОбмороке() || who.погиб() || who.ordered() || who.fleeing() || who.выбирается()) {
            return;
        }
        PlayerEntity ты = Threat.companionPlayer(who, 10.0);
        if (ты == null || ты.isSpectator() || !ты.isAlive() || !who.canSee((Entity)ты)) {
            return;
        }
        if (Remark.сказать(who, Lines.ШАХТА_ДРАКОН, null)) {
            who.met().встретил(Lines.ШАХТА_ДРАКОН);
            this.драконПобеждён = false;
            McFriend.LOGGER.info("Боря: ты вернулся из Края с победой — радуюсь");
        }
    }

    private void дорогаДомой(ServerWorld мир, BoryaEntity who) {
        if (who.ordered() || who.fleeing() || who.выбирается() || !(who.tasks().current() instanceof ДомойПешком)) return;
        double dz;
        if (this.куда == null) {
            this.домойПешком = false;
            return;
        }
        double dx = (double)this.куда.getX() + 0.5 - who.getX();
        if (Math.sqrt(dx * dx + (dz = (double)this.куда.getZ() + 0.5 - who.getZ()) * dz) <= 5.0) {
            this.домойПешком = false;
            this.тыВернулся = false;
            who.stop();
            McFriend.LOGGER.info("Боря: дошёл {} пешком", (who.дом().дом() != null ? "домой" : "до точки появления"));
            return;
        }
        if (!this.тыВернулся) {
            return;
        }
        PlayerEntity ты = Threat.companionPlayer(who, 10.0);
        if (ты == null || ты.isSpectator() || !ты.isAlive() || !who.canSee((Entity)ты)) {
            return;
        }
        this.домойПешком = false;
        this.тыВернулся = false;
        who.stop();
        who.flip("ходить за мной", true);
        who.заМнойОтсюда(ты.getBlockPos(), мир.getTime());
        boolean сказал = Remark.сказать(who, Lines.ШАХТА_ВЕРНУЛСЯ, null);
        McFriend.LOGGER.info("Боря: ты догнал меня по дороге домой — снова «иди за мной»{}", (сказал ? ", рад" : ""));
    }

    /** No second loader: OwnLoading already keeps every companion active. */
    public int держим() {
        return 0;
    }

    /** Retained for compatibility with callers from the old loading mechanism. */
    public void отпустить(BoryaEntity who) {
        // Never mutate vanilla's shared forced chunk set.
    }

    public void save(NbtCompound tag) {
        NbtCompound моё = new NbtCompound();
        моё.putBoolean("домойПешком", this.домойПешком);
        моё.putBoolean("тыВернулся", this.тыВернулся);
        моё.putBoolean("драконПобеждён", this.драконПобеждён);
        if (this.куда != null) {
            моё.putLong("куда", this.куда.asLong());
        }
        моё.putLongArray("держу", legacyForced.stream().mapToLong(Long::longValue).toArray());
        if (pendingDestination != null) {
            моё.putString("pendingDestination", pendingDestination.name());
            if (pendingOwner != null) моё.putUuid("pendingOwner", pendingOwner);
        }
        tag.put("mcfriend_другой_мир", (NbtElement)моё);
    }

    public void load(NbtCompound tag) {
        clearOwnerEvents();
        legacyForced.clear();
        legacyReported = false;
        if (!tag.contains("mcfriend_другой_мир", NbtElement.COMPOUND_TYPE)) {
            return;
        }
        NbtCompound моё = tag.getCompound("mcfriend_другой_мир");
        this.домойПешком = моё.getBoolean("домойПешком");
        this.тыВернулся = моё.getBoolean("тыВернулся");
        this.драконПобеждён = моё.getBoolean("драконПобеждён");
        this.куда = моё.contains("куда") ? BlockPos.fromLong((long)моё.getLong("куда")) : null;
        legacyForced.clear();
        for (long к : моё.getLongArray("держу")) legacyForced.add(к);
        pendingDestination = null;
        pendingOwner = null;
        if (моё.contains("pendingDestination")) {
            try {
                Мир saved = Мир.valueOf(моё.getString("pendingDestination"));
                if (saved != Мир.ВЕРХ) pendingDestination = saved;
            } catch (IllegalArgumentException ignored) { }
        }
        if (pendingDestination != null && моё.containsUuid("pendingOwner")) {
            pendingOwner = моё.getUuid("pendingOwner");
        }
        if (pendingOwner == null) pendingDestination = null;
        if (this.куда == null) { this.домойПешком = false; this.тыВернулся = false; }
    }

    public static enum Мир {
        ВЕРХ,
        АД,
        КРАЙ;


        public static Мир какой(World мир) {
            return мир.getDimensionEntry().matchesKey(DimensionTypes.THE_NETHER) ? АД : (мир.getDimensionEntry().matchesKey(DimensionTypes.THE_END) ? КРАЙ : ВЕРХ);
        }
    }
}

