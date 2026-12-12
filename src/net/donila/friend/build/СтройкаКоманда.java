package net.donila.friend.build;

import java.util.Map;
import java.util.UUID;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.donila.friend.net.RequestGuard;
import net.donila.friend.McFriend;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Server-owned blueprint orders, no public chat command. */
public final class СтройкаКоманда {
    private СтройкаКоманда() {}

    public static final int FARM=0,HOUSE=1,TRADE=2,CANCEL=3;
    public record Request(int action) implements CustomPayload {
        public static final Id<Request> TYPE=new Id<>(McFriend.id("build_order"));
        public static final PacketCodec<PacketByteBuf,Request> CODEC=CustomPayload.codecOf(
                (p,b)->b.writeVarInt(p.action),b->new Request(b.readVarInt()));
        @Override public Id<? extends CustomPayload> getId(){return TYPE;}
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(Request.TYPE,Request.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(packet,context)->handle(context.player(),packet));
    }

    public static int handle(ServerPlayerEntity игрок,Request request) {
        if(request.action()<FARM || request.action()>CANCEL
                || !RequestGuard.allow(игрок,RequestGuard.Action.BUILD_ORDER)) return 0;
        ServerWorld мир=игрок.getServerWorld();
        if (request.action()==CANCEL) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> net.donila.friend.net.BoryaAccess.owns(игрок,б))) {
                боря.стройки().clear();
                if (боря.tasks().current() instanceof net.donila.friend.task.Строит)
                    боря.tasks().прервать(боря,"стройка отменена");
            }
            игрок.sendMessage(Text.translatable("mcfriend.command.build.stopped"),false);
            return 1;
        }
        if(!игрок.canModifyBlocks()) return 0;
        Чертёж.Вид вид=switch(request.action()){
            case FARM -> Чертёж.Вид.ФАРМА;
            case HOUSE -> Чертёж.Вид.ДОМ;
            case TRADE -> Чертёж.Вид.ТОРГ;
            default -> throw new IllegalStateException();
        };
        BoryaEntity боря = СтройкаКоманда.свой(мир, игрок);
        if (боря == null) {
            игрок.sendMessage(Text.translatable("mcfriend.command.build.no_companion"),false);
            return 0;
        }
        if (!BuildSkills.unlocked(боря)) {
            игрок.sendMessage(Text.translatable("mcfriend.command.build.locked"),false);
            return 0;
        }
        if (!BuildSkills.buildings(боря)) {
            игрок.sendMessage(Text.translatable("mcfriend.command.build.level_required"),false);
            return 0;
        }
        if (боря.стройки().первый() != null) {
            игрок.sendMessage(Text.translatable("mcfriend.command.build.busy"),false);
            return 0;
        }
        Чертёж чертёж = Чертёж.of(вид);
        BlockPos сундук = selectedStorage(мир, игрок);
        if (сундук == null) {
            игрок.sendMessage(Text.translatable("mcfriend.command.build.select_storage", blueprintName(вид), СтройкаКоманда.материалы(чертёж)),false);
            return 0;
        }
        // Без .up(): чертёж начинается с уровня ног игрока. Раньше вся
        // постройка уезжала на один блок вверх — это и видел репортёр.
        // Площадку ищем рядом: сундук с материалами часто стоит прямо в
        // будущей постройке, и старая проверка «в лоб» отвечала «место
        // занято» даже посреди чистого поля (issue #5).
        BlockPos место = СтройкаКоманда.площадка(мир, игрок, чертёж);
        if (место == null) {
            игрок.sendMessage(Text.translatable("mcfriend.command.build.no_space"),false);
            return 0;
        }
        // Снимаем прежний приказ «встань туда»: иначе Боря остаётся ordered
        // и вообще не берётся за задачи, пока приказ не закончится.
        Проект проект = new Проект(вид, место, сундук, игрок.getUuid(), мир.getRegistryKey().getValue().toString());
        if (!проект.authorizeStorage(мир) || !боря.стройки().tryOrder(проект)) return 0;
        if (боря.ordered()) боря.stop();
        игрок.sendMessage(Text.translatable("mcfriend.command.build.started", blueprintName(вид), СтройкаКоманда.материалы(чертёж)),false);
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
            // иначе заказ отказывался работать на обычном лугу.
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

    private static BoryaEntity свой(ServerWorld мир, PlayerEntity player) {
        return мир.getEntitiesByType(ModEntities.BORYA, б -> net.donila.friend.net.BoryaAccess.owns(player,б)
                && player.squaredDistanceTo(б)<=25*25).stream()
                .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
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
