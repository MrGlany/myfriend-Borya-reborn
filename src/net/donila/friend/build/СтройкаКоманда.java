package net.donila.friend.build;

import java.util.Map;
import java.util.UUID;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Команда заказа постройки: /боря строй ферма|ферму|фарма|дом|торг, /боря строй стоп. */
public final class СтройкаКоманда {
    private СтройкаКоманда() {
    }

    public static void register() {
        // Вид постройки — литералы, а не StringArgumentType.word(): Brigadier
        // читает word() только из [0-9A-Za-z_.+-], поэтому кириллическое
        // «/боря строй дом» падало с «Ожидался пробел, разделяющий аргументы».
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
            net.donila.friend.debug.BoryaCommand.registerBranch(dispatcher, CommandManager.literal("строй")
                .then(CommandManager.literal("дом")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "дом")))
                .then(CommandManager.literal("торг")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "торг")))
                .then(CommandManager.literal("фарма")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "фарма")))
                .then(CommandManager.literal("ферма")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "фарма")))
                .then(CommandManager.literal("ферму")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "фарма")))
                .then(CommandManager.literal("стоп")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "стоп")))));
    }

    private static int заказать(ServerCommandSource источник, String слово) {
        ServerWorld мир = источник.getWorld();
        PlayerEntity игрок = источник.getPlayer();
        if (игрок == null || игрок.isSpectator() || !игрок.isAlive()) {
            источник.sendMessage(Text.translatable("mcfriend.command.player_only"));
            return 0;
        }
        if ("стоп".equalsIgnoreCase(слово)) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && б.хозяин() != null && б.хозяин().equals(игрок.getUuid()))) {
                боря.стройки().clear();
                if (боря.tasks().current() instanceof net.donila.friend.task.Строит) {
                    боря.tasks().прервать(боря, "стройка отменена");
                }
            }
            источник.sendMessage(Text.translatable("mcfriend.command.build.stopped"));
            return 1;
        }
        Чертёж.Вид вид = Чертёж.Вид.из(слово);
        if (вид == null) {
            источник.sendMessage(Text.translatable("mcfriend.command.build.unknown", "ферма, дом, торг"));
            return 0;
        }
        BoryaEntity боря = СтройкаКоманда.свой(мир, игрок.getUuid());
        if (боря == null) {
            источник.sendMessage(Text.translatable("mcfriend.command.build.no_companion"));
            return 0;
        }
        if (!BuildSkills.unlocked(боря)) {
            источник.sendMessage(Text.translatable("mcfriend.command.build.locked"));
            return 0;
        }
        if (!BuildSkills.buildings(боря)) {
            источник.sendMessage(Text.translatable("mcfriend.command.build.level_required"));
            return 0;
        }
        if (боря.стройки().первый() != null) {
            источник.sendMessage(Text.translatable("mcfriend.command.build.busy", "/боря строй стоп"));
            return 0;
        }
        Чертёж чертёж = Чертёж.of(вид);
        BlockPos сундук = selectedStorage(мир, игрок);
        if (сундук == null) {
            источник.sendMessage(Text.translatable("mcfriend.command.build.select_storage", blueprintName(вид), СтройкаКоманда.материалы(чертёж)));
            return 0;
        }
        // Без .up(): чертёж начинается с уровня ног игрока. Раньше вся
        // постройка уезжала на один блок вверх — это и видел репортёр.
        // Площадку ищем рядом: сундук с материалами часто стоит прямо в
        // будущей постройке, и старая проверка «в лоб» отвечала «место
        // занято» даже посреди чистого поля (issue #5).
        BlockPos место = СтройкаКоманда.площадка(мир, игрок, чертёж);
        if (место == null) {
            источник.sendMessage(Text.translatable("mcfriend.command.build.no_space"));
            return 0;
        }
        // Снимаем прежний приказ «встань туда»: иначе Боря остаётся ordered
        // и вообще не берётся за задачи, пока приказ не закончится.
        if (боря.ordered()) боря.stop();
        Проект проект = new Проект(вид, место, сундук, игрок.getUuid(), мир.getRegistryKey().getValue().toString());
        if (!проект.authorizeStorage(мир) || !боря.стройки().tryOrder(проект)) return 0;
        источник.sendMessage(Text.translatable("mcfriend.command.build.started", blueprintName(вид), СтройкаКоманда.материалы(чертёж)));
        return 1;
    }

    public static Text blueprintName(Чертёж.Вид kind) {
        return Text.translatable(switch (kind) {
            case ФАРМА -> "mcfriend.command.build.farm";
            case ДОМ -> "mcfriend.command.build.house";
            case ТОРГ -> "mcfriend.command.build.trade";
        });
    }

    /** Keep item names as Text so the receiving client resolves vanilla and mod translations. */
    private static Text материалы(Чертёж чертёж) {
        var list = Text.empty();
        boolean first = true;
        for (Map.Entry<Item, Integer> entry : чертёж.цена().entrySet()) {
            if (!first) list.append(", ");
            list.append(entry.getKey().getName()).append(" ×").append(String.valueOf(entry.getValue()));
            first = false;
        }
        return first ? Text.translatable("mcfriend.command.build.nothing") : list;
    }

    /** Ищет рядом с игроком площадку, где чертёж не заденет дом или сундук. */
    private static BlockPos площадка(ServerWorld мир, PlayerEntity игрок, Чертёж чертёж) {
        BlockPos ноги = игрок.getBlockPos();
        Direction лицом = игрок.getHorizontalFacing();
        Direction[] стороны = {лицом, лицом.rotateYCounterclockwise(), лицом.rotateYClockwise(), лицом.getOpposite()};
        for (int даль = 4; даль <= 10; ++даль) {
            for (Direction сторона : стороны) {
                BlockPos центр = ноги.offset(сторона, даль);
                if (СтройкаКоманда.свободно(мир, игрок, центр, чертёж)) {
                    return центр;
                }
            }
        }
        return null;
    }

    private static boolean свободно(ServerWorld мир, PlayerEntity игрок, BlockPos центр, Чертёж чертёж) {
        if (!мир.isChunkLoaded(центр.getX() >> 4, центр.getZ() >> 4) || !мир.getBlockState(центр.down()).isSolidBlock(мир, центр.down())) {
            return false;
        }
        for (Чертёж.Элемент э : чертёж.элементы()) {
            BlockPos где = центр.add(э.смещение());
            if (!net.donila.friend.net.BoryaAccess.canPlace(мир, игрок.getUuid(), где)) return false;
            // Every ground-level footprint cell must be supported. A single
            // supported centre is not enough on a cliff or over a pit.
            if (э.y()==0 && (!мир.isChunkLoaded(где.getX() >> 4, где.getZ() >> 4)
                    || !мир.getBlockState(где.down()).isSideSolidFullSquare(мир,где.down(),Direction.UP))) return false;
            BlockState состояние = мир.getBlockState(где);
            if (состояние.hasBlockEntity() || net.donila.friend.home.Placed.of(мир).есть(где)) return false;
            if (состояние.isAir() || состояние.isReplaceable()) {
                continue;
            }
            // Нижний слой — пол/грядки: он может заменить природную землю,
            // иначе /боря строй отказывался работать на обычном лугу.
            if (э.y() == 0 && !net.donila.friend.home.Placed.of(мир).есть(где) && природное(состояние)) {
                continue;
            }
            return false;
        }
        return true;
    }

    public static boolean природное(BlockState состояние) {
        return состояние.isOf(Blocks.DIRT)
            || состояние.isOf(Blocks.GRASS_BLOCK)
            || состояние.isOf(Blocks.COARSE_DIRT)
            || состояние.isOf(Blocks.PODZOL)
            || состояние.isOf(Blocks.MYCELIUM)
            || состояние.isOf(Blocks.STONE)
            || состояние.isOf(Blocks.SAND)
            || состояние.isOf(Blocks.GRAVEL)
            || состояние.isOf(Blocks.CLAY)
            || состояние.isOf(Blocks.SNOW_BLOCK)
            || состояние.isOf(Blocks.FARMLAND)
            || состояние.isOf(Blocks.DIRT_PATH);
    }

    private static BoryaEntity свой(ServerWorld мир, UUID ids) {
        for (BoryaEntity б : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && ids.equals(б.хозяин()))) {
            return б;
        }
        return null;
    }

    /** Explicit selection replaces the unsafe search of neighboring inventories. */
    private static BlockPos selectedStorage(ServerWorld world, PlayerEntity player) {
        var hit = player.raycast(5.0, 1.0f, false);
        if (!(hit instanceof net.minecraft.util.hit.BlockHitResult block)
                || hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK) return null;
        BlockPos pos = block.getBlockPos();
        return Box.authorizedAt(world, pos, player.getUuid()) != null ? pos.toImmutable() : null;
    }
}
