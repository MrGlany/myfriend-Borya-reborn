/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Comparator;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestTypes;

public final class VillagerInBed {
    private static final double БОРЯ_БЛИЖЕ = 64.0;
    private static final double ПРИЦЕЛ = 6.0;

    private VillagerInBed() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"житель").requires(кто -> кто.hasPermissionLevel(2))).executes(c -> VillagerInBed.положить((ServerCommandSource)c.getSource()))));
    }

    private static int положить(ServerCommandSource откуда) throws CommandSyntaxException {
        BlockState s;
        boolean смотришь;
        ServerPlayerEntity ты = откуда.getPlayerOrThrow();
        ServerWorld мир = ты.getServerWorld();
        BlockPos кровать = VillagerInBed.подПрицелом(мир, ты);
        boolean bl = смотришь = кровать != null;
        if (кровать == null) {
            BoryaEntity боря = мир.getEntitiesByClass(BoryaEntity.class, ты.getBoundingBox().expand(64.0), LivingEntity::isAlive).stream().min(Comparator.comparingDouble(arg_0 -> ((ServerPlayerEntity)ты).squaredDistanceTo(arg_0))).orElse(null);
            if (боря == null) {
                откуда.sendError((Text)Text.literal((String)"Бори рядом нет (или посмотри на кровать)"));
                return 0;
            }
            кровать = боря.кровать().где();
            if (кровать == null) {
                откуда.sendError((Text)Text.literal((String)"У Бори нет своей кровати — назначь колесом «Это твоя кровать» или посмотри на кровать"));
                return 0;
            }
        }
        if (!((s = мир.getBlockState(кровать)).getBlock() instanceof BedBlock) || ((Boolean)s.get(BedBlock.OCCUPIED)).booleanValue()) {
            откуда.sendError((Text)Text.literal((String)(смотришь ? "Эта кровать занята" : "Кровать Бори занята или её нет")));
            return 0;
        }
        VillagerEntity житель = (VillagerEntity)EntityType.VILLAGER.create((World)мир);
        if (житель == null) {
            return 0;
        }
        житель.refreshPositionAndAngles((double)кровать.getX() + 0.5, (double)кровать.getY(), (double)кровать.getZ() + 0.5, 0.0f, 0.0f);
        мир.spawnEntity((Entity)житель);
        BlockPos место = кровать;
        мир.getPointOfInterestStorage().getPosition(тип -> тип.matchesKey(PointOfInterestTypes.HOME), (тип, где) -> где.equals(место), место, 1);
        житель.getBrain().remember(MemoryModuleType.HOME, GlobalPos.create((RegistryKey)мир.getRegistryKey(), (BlockPos)кровать));
        житель.sleep(кровать);
        McFriend.LOGGER.info("Боря: /житель — житель лёг в {} {}", (смотришь ? "кровать под прицелом" : "кровать Бори"), кровать.toShortString());
        откуда.sendFeedback(() -> Text.literal((String)(смотришь ? "Житель лёг в эту кровать." : "Житель лёг в кровать Бори. Ночью Боря придёт и прогонит его.")), false);
        return 1;
    }

    private static BlockPos подПрицелом(ServerWorld мир, ServerPlayerEntity ты) {
        BlockHitResult попал;
        HitResult hitResult = ты.raycast(6.0, 1.0f, false);
        if (!(hitResult instanceof BlockHitResult) || (попал = (BlockHitResult)hitResult).getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockPos где = попал.getBlockPos();
        BlockState s = мир.getBlockState(где);
        if (!(s.getBlock() instanceof BedBlock)) {
            return null;
        }
        return s.get(BedBlock.PART) == BedPart.HEAD ? где : где.offset((Direction)s.get(BedBlock.FACING));
    }
}

