/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Spots;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.RegistryEntryReferenceArgumentType;
import net.minecraft.command.suggestion.SuggestionProviders;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.UnbreakableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.command.SummonCommand;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;

public final class BoryaCommand {
    private static final int ДАЛЬ_НЕ_БОЛЬШЕ = 64;
    private static final double WAKE_RANGE = 25.0;
    private static final int ПО_ВЫСОТЕ = 12;
    private static final float РАЗБРОС_ГРАДУСОВ = 30.0f;
    private static final int РАЗБРОС_БЛОКОВ = 3;
    private static final int ЖРЕБИЕВ = 24;
    private static final double НЕ_ВПЛОТНУЮ = 1.5;

    private BoryaCommand() {
    }

    /** Every public or administrative branch shares the same root.
     * Permissions belong to the branch, never to the shared root. */
    public static void registerBranch(com.mojang.brigadier.CommandDispatcher<ServerCommandSource> dispatcher,
                                      LiteralArgumentBuilder<ServerCommandSource> branch) {
        dispatcher.register(CommandManager.literal("боря").then(branch));
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(((CommandManager.literal((String)"боря")).then(CommandManager.literal((String)"очнись").executes(c -> BoryaCommand.очнись((ServerCommandSource)c.getSource())))).then((CommandManager.literal((String)"моб").requires(кто -> кто.hasPermissionLevel(2))).then((BoryaCommand.места(CommandManager.argument((String)"кто", RegistryEntryReferenceArgumentType.registryEntry((CommandRegistryAccess)registry, RegistryKeys.ENTITY_TYPE)).suggests(SuggestionProviders.SUMMONABLE_ENTITIES), false).then(BoryaCommand.слово("дома", false, Где.ДОМА))).then(BoryaCommand.места(CommandManager.argument((String)"блоков", IntegerArgumentType.integer((int)1, (int)64)), true))))));
        registerRecovery();
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
                dispatcher.register(CommandManager.literal("боря")
                        .then(CommandManager.literal("recovery").requires(source -> source.hasPermissionLevel(2)).then(CommandManager.literal("unlink")
                                .then(CommandManager.argument("owner", net.minecraft.command.argument.UuidArgumentType.uuid())
                                        .then(CommandManager.argument("companion", net.minecraft.command.argument.UuidArgumentType.uuid())
                                                .then(CommandManager.literal("confirm").executes(context -> {
                                                    var source = context.getSource();
                                                    var owner = net.minecraft.command.argument.UuidArgumentType.getUuid(context, "owner");
                                                    var companion = net.minecraft.command.argument.UuidArgumentType.getUuid(context, "companion");
                                                    if (!net.donila.friend.entity.Появление.unlinkForeign(source.getServer(), owner, companion)) {
                                                        source.sendError(Text.translatable("mcfriend.command.recovery.unlink_refused"));
                                                        return 0;
                                                    }
                                                    source.sendFeedback(() -> Text.translatable("mcfriend.command.recovery.unlink_success"), true);
                                                    return 1;
                                                }))))))));
    }

    /** Explicit operator recovery. A timeout is not proof of missing entity data. */
    private static void registerRecovery() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
                dispatcher.register(CommandManager.literal("боря")
                        .then(CommandManager.literal("recovery").requires(source -> source.hasPermissionLevel(2))
                                .then(CommandManager.literal("status")
                                        .then(CommandManager.argument("uuid", net.minecraft.command.argument.UuidArgumentType.uuid())
                                                .executes(context -> recovery(context, "status"))))
                                .then(CommandManager.literal("retry")
                                        .then(CommandManager.argument("uuid", net.minecraft.command.argument.UuidArgumentType.uuid())
                                                .executes(context -> recovery(context, "retry"))))
                                .then(CommandManager.literal("forget")
                                        .then(CommandManager.argument("uuid", net.minecraft.command.argument.UuidArgumentType.uuid())
                                                .then(CommandManager.literal("confirm").executes(context -> recovery(context, "forget"))))))));
    }

    private static int recovery(CommandContext<ServerCommandSource> context, String action) {
        ServerCommandSource source = context.getSource();
        java.util.UUID id = net.minecraft.command.argument.UuidArgumentType.getUuid(context, "uuid");
        var server = source.getServer();
        if ("status".equals(action)) {
            var lines = net.donila.friend.entity.Появление.recoveryStatus(server, id);
            source.sendFeedback(() -> lines.isEmpty() ? Text.translatable("mcfriend.command.recovery.no_record", id.toString()) : Text.literal(String.join("\n", lines)), false);
            return lines.size();
        }
        if ("retry".equals(action)) {
            boolean found = net.donila.friend.entity.OwnLoading.requestWake(server, id);
            source.sendFeedback(() -> found ? Text.translatable("mcfriend.command.recovery.retry")
                    : Text.translatable("mcfriend.command.recovery.no_chunk", id.toString()), false);
            return found ? 1 : 0;
        }
        if (!net.donila.friend.entity.Появление.forgetMissing(server, id)) {
            source.sendError(Text.translatable("mcfriend.command.recovery.refused"));
            return 0;
        }
        source.sendFeedback(() -> Text.translatable("mcfriend.command.recovery.removed", id.toString()), true);
        return 1;
    }

    private static <T extends ArgumentBuilder<ServerCommandSource, T>> T места(T узел, boolean сЧислом) {
        return (T)узел.executes(c -> BoryaCommand.моб((CommandContext<ServerCommandSource>)c, сЧислом, Где.ПЕРЕД, false)).then(CommandManager.literal((String)"шлем").executes(c -> BoryaCommand.моб((CommandContext<ServerCommandSource>)c, сЧислом, Где.ПЕРЕД, true))).then(BoryaCommand.слово("сзади", сЧислом, Где.СЗАДИ)).then(CommandManager.literal((String)"от").then(BoryaCommand.слово("тебя", сЧислом, Где.ОТ_ТЕБЯ))).then(CommandManager.literal((String)"за").then(BoryaCommand.слово("тобой", сЧислом, Где.ЗА_ТОБОЙ))).then(CommandManager.literal((String)"у").then(BoryaCommand.слово("тебя", сЧислом, Где.У_ТЕБЯ)));
    }

    private static LiteralArgumentBuilder<ServerCommandSource> слово(String слово, boolean сЧислом, Где где) {
        return (CommandManager.literal((String)слово).executes(c -> BoryaCommand.моб((CommandContext<ServerCommandSource>)c, сЧислом, где, false))).then(CommandManager.literal((String)"шлем").executes(c -> BoryaCommand.моб((CommandContext<ServerCommandSource>)c, сЧислом, где, true)));
    }

    /** Ordinary survival interaction; never wake other players' companions. */
    private static int очнись(ServerCommandSource source) {
        var player = source.getPlayer();
        if (player == null || !player.isAlive() || player.isRemoved() || player.isSpectator()) {
            source.sendError(Text.translatable("mcfriend.command.player_only"));
            return 0;
        }
        var world = player.getServerWorld();
        BoryaEntity nearest = null;
        double best = WAKE_RANGE * WAKE_RANGE;
        for (BoryaEntity who : world.getNonSpectatingEntities(BoryaEntity.class, player.getBoundingBox().expand(WAKE_RANGE)).stream()
                .filter(borya -> net.donila.friend.net.BoryaAccess.owns(player, borya)).toList()) {
            double distance = player.squaredDistanceTo(who);
            if (distance > best || (nearest != null && distance == best)) continue;
            nearest = who;
            best = distance;
        }
        if (nearest == null) {
            source.sendError(Text.translatable("mcfriend.command.wake.no_companion"));
            return 0;
        }
        if (!nearest.погиб()) {
            source.sendFeedback(() -> Text.translatable("mcfriend.command.wake.already_awake"), false);
            return 0;
        }
        nearest.очнуться();
        source.sendFeedback(() -> Text.translatable("mcfriend.command.wake.success"), false);
        return 1;
    }

    private static int моб(CommandContext<ServerCommandSource> c, boolean сЧислом, Где где, boolean шлем) throws CommandSyntaxException {
        boolean вШлеме;
        BlockPos ноги;
        ServerCommandSource откуда = (ServerCommandSource)c.getSource();
        RegistryEntry.Reference<EntityType<?>> кто = RegistryEntryReferenceArgumentType.getSummonableEntityType(c, (String)"кто");
        int блоков = сЧислом ? IntegerArgumentType.getInteger(c, (String)"блоков") : где.даль;
        ServerWorld мир = откуда.getWorld();
        Vec3d я = откуда.getPosition();
        BoryaEntity боря = null;
        for (BoryaEntity любой : мир.getEntitiesByType(ModEntities.BORYA, всякий -> true)) {
            if (боря != null && !(любой.squaredDistanceTo(я) < боря.squaredDistanceTo(я))) continue;
            боря = любой;
        }
        if (боря == null) {
            откуда.sendError(Text.translatable("mcfriend.command.mob.no_companion"));
            return 0;
        }
        if (где == Где.ДОМА && боря.дом().дом() == null) {
            откуда.sendError(Text.translatable("mcfriend.command.mob.no_home"));
            return 0;
        }
        double рост = ((EntityType)кто.value()).getDimensions().height();
        Random жребий = мир.getRandom();
        BlockPos blockPos = ноги = где == Где.ДОМА ? BoryaCommand.вДоме(мир, боря, рост, жребий) : BoryaCommand.снаружи(откуда, боря, где, блоков, рост, жребий);
        if (ноги == null) {
            откуда.sendError(Text.translatable(где == Где.ДОМА ? "mcfriend.command.mob.no_space_home" : "mcfriend.command.mob.no_space"));
            return 0;
        }
        Entity моб = SummonCommand.summon((ServerCommandSource)откуда, кто, (Vec3d)Vec3d.ofBottomCenter((Vec3i)ноги), (NbtCompound)new NbtCompound(), (boolean)true);
        boolean bl = вШлеме = шлем && моб instanceof MobEntity;
        if (вШлеме) {
            ItemStack каска = new ItemStack((ItemConvertible)Items.LEATHER_HELMET);
            каска.set(DataComponentTypes.UNBREAKABLE, new UnbreakableComponent(false));
            ((MobEntity)моб).equipStack(EquipmentSlot.HEAD, каска);
            ((MobEntity)моб).setEquipmentDropChance(EquipmentSlot.HEAD, 0.0f);
        }
        Vec3d от = где.отТебя() ? я : боря.getPos();
        long вышло = Math.round(Math.hypot(моб.getX() - от.x, моб.getZ() - от.z));
        откуда.sendFeedback(() -> Text.translatable("mcfriend.command.mob.spawned", моб.getDisplayName(),
                где == Где.ДОМА ? Text.literal(", ") : Text.translatable("mcfriend.command.mob.distance", вышло),
                Text.translatable(где.словами), вШлеме ? Text.translatable("mcfriend.command.mob.helmet") : Text.empty()), false);
        return 1;
    }

    private static BlockPos снаружи(ServerCommandSource откуда, BoryaEntity боря, Где где, int блоков, double рост, Random жребий) {
        ServerWorld мир = откуда.getWorld();
        Vec3d я = откуда.getPosition();
        Vec3d середина = где.отТебя() ? я : боря.getPos();
        float курс = switch (где.ordinal()) {
            case 1 -> боря.bodyYaw + 180.0f;
            case 2 -> {
                if (Math.hypot(боря.getX() - я.x, боря.getZ() - я.z) < 0.5) {
                    yield боря.bodyYaw;
                }
                yield (float)Math.toDegrees(Math.atan2(-(боря.getX() - я.x), боря.getZ() - я.z));
            }
            case 3 -> откуда.getRotation().y + 180.0f;
            case 4 -> жребий.nextFloat() * 360.0f;
            default -> боря.bodyYaw;
        };
        int разброс = Math.min(3, блоков / 3);
        for (int раз = 0; раз < 24; ++раз) {
            int даль;
            float угол = где == Где.У_ТЕБЯ ? жребий.nextFloat() * 360.0f : курс + (жребий.nextFloat() * 2.0f - 1.0f) * 30.0f;
            BlockPos ноги = BoryaCommand.встать(мир, середина, угол, даль = Math.max(1, блоков + жребий.nextInt(2 * разброс + 1) - разброс), рост);
            if (ноги == null || !BoryaCommand.неВплотную(ноги, боря, я)) continue;
            return ноги;
        }
        for (int даль = блоков - 1; даль >= Math.max(1, (блоков + 1) / 2); --даль) {
            BlockPos ноги = BoryaCommand.встать(мир, середина, курс, даль, рост);
            if (ноги == null || !BoryaCommand.неВплотную(ноги, боря, я)) continue;
            return ноги;
        }
        return null;
    }

    private static BlockPos встать(ServerWorld мир, Vec3d середина, float курс, int даль, double рост) {
        float угол = курс * ((float)Math.PI / 180);
        return Spots.ground((BlockView)мир, MathHelper.floor((double)(середина.x - (double)(MathHelper.sin((float)угол) * (float)даль))), MathHelper.floor((double)(середина.z + (double)(MathHelper.cos((float)угол) * (float)даль))), MathHelper.floor((double)середина.y), 12, 12, рост);
    }

    private static boolean неВплотную(BlockPos ноги, BoryaEntity боря, Vec3d я) {
        Vec3d тут = Vec3d.ofBottomCenter((Vec3i)ноги);
        return Math.hypot(тут.x - боря.getX(), тут.z - боря.getZ()) >= 1.5 && Math.hypot(тут.x - я.x, тут.z - я.z) >= 1.5;
    }

    private static BlockPos вДоме(ServerWorld мир, BoryaEntity боря, double рост, Random жребий) {
        ArrayList<BlockPos> места = new ArrayList<BlockPos>(Burrow.местаДома(боря, мир, Double.MAX_VALUE));
        места.removeIf(p -> Math.hypot((double)p.getX() + 0.5 - боря.getX(), (double)p.getZ() + 0.5 - боря.getZ()) < 1.5 || Spots.ground((BlockView)мир, p.getX(), p.getZ(), p.getY(), 0, 0, рост) == null);
        return места.isEmpty() ? null : (BlockPos)места.get(жребий.nextInt(места.size()));
    }

    private static enum Где {
        ПЕРЕД("mcfriend.command.mob.position.front", 20),
        СЗАДИ("mcfriend.command.mob.position.back", 20),
        ОТ_ТЕБЯ("mcfriend.command.mob.position.far", 10),
        ЗА_ТОБОЙ("mcfriend.command.mob.position.behind_player", 10),
        У_ТЕБЯ("mcfriend.command.mob.position.near_player", 3),
        ДОМА("mcfriend.command.mob.position.home", 0);

        final String словами;
        final int даль;

        private Где(String словами, int даль) {
            this.словами = словами;
            this.даль = даль;
        }

        boolean отТебя() {
            return this == ЗА_ТОБОЙ || this == У_ТЕБЯ;
        }
    }
}

