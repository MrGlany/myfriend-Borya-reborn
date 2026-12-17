package net.donila.friend.build;

import java.util.Map;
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
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Server-owned blueprint orders, no public chat command. */
public final class СтройкаКоманда {
    private СтройкаКоманда() {}

    public static final int FARM=0,HOUSE=1,TRADE=2,CANCEL=3, PREVIEW=4, CLEAR=7;
    private static final int PREVIEW_TICKS=6000;
    private record Draft(ServerWorld world, BlockPos support, int kind, int expires) {}
    private static final java.util.Map<ServerPlayerEntity,Draft> DRAFTS=new java.util.WeakHashMap<>();
    public record Request(int action,BlockPos support) implements CustomPayload {
        public Request(int action){this(action,null);}
        public static final Id<Request> TYPE=new Id<>(McFriend.id("build_order"));
        public static final PacketCodec<PacketByteBuf,Request> CODEC=CustomPayload.codecOf(
                (p,b)->{b.writeVarInt(p.action);b.writeBoolean(p.support!=null);if(p.support!=null)b.writeBlockPos(p.support);},
                b->new Request(b.readVarInt(),b.readBoolean()?b.readBlockPos():null));
        @Override public Id<? extends CustomPayload> getId(){return TYPE;}
    }

    public record Result(int action,BlockPos support,boolean accepted) implements CustomPayload {
        public static final Id<Result> TYPE=new Id<>(McFriend.id("build_order_result"));
        public static final PacketCodec<PacketByteBuf,Result> CODEC=CustomPayload.codecOf(
                (p,b)->{b.writeVarInt(p.action);b.writeBoolean(p.support!=null);if(p.support!=null)b.writeBlockPos(p.support);b.writeBoolean(p.accepted);},
                b->new Result(b.readVarInt(),b.readBoolean()?b.readBlockPos():null,b.readBoolean()));
        @Override public Id<? extends CustomPayload> getId(){return TYPE;}
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(Request.TYPE,Request.CODEC);
        PayloadTypeRegistry.playS2C().register(Result.TYPE,Result.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(packet,context)->{
            var player=context.player();
            boolean accepted=handle(player,packet)==1;
            if(ServerPlayNetworking.canSend(player,Result.TYPE))
                ServerPlayNetworking.send(player,new Result(packet.action(),packet.support(),accepted));
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->DRAFTS.remove(handler.player));
    }

    public static int handle(ServerPlayerEntity игрок,Request request) {
        if(request.action()<FARM || request.action()>CLEAR
                || !RequestGuard.allow(игрок,RequestGuard.Action.BUILD_ORDER)) return 0;
        ServerWorld мир=игрок.getServerWorld();
        if (request.action()==CLEAR) {
            DRAFTS.remove(игрок);
            return 1;
        }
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
        boolean preview=request.action()>=PREVIEW;
        int kind=preview?request.action()-PREVIEW:request.action();
        Чертёж.Вид вид=switch(kind){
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
        if (боря.craftOrder().active() || боря.стройки().первый() != null) {
            игрок.sendMessage(Text.translatable("mcfriend.command.build.busy"),false);
            return 0;
        }
        Чертёж чертёж = Чертёж.of(вид);
        BlockPos support=request.support();
        if(preview) {
            if(support==null || !support.equals(targetSupport(игрок))) {
                игрок.sendMessage(Text.translatable("mcfriend.command.build.target_ground"),false);
                return 0;
            }
            // Staging is intentionally side-effect free: no order, resources or blocks.
            DRAFTS.put(игрок,new Draft(мир,support.toImmutable(),kind,игрок.getServer().getTicks()+PREVIEW_TICKS));
            return 1;
        }
        Draft draft=DRAFTS.get(игрок);
        if(draft==null || draft.world()!=мир || draft.kind()!=kind || !draft.support().equals(support)
                || игрок.getServer().getTicks()-draft.expires()>=0
                || игрок.squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(draft.support()))>25*25) {
            игрок.sendMessage(Text.translatable("mcfriend.ui.build_order.preview_expired"),false);
            return 0;
        }
        // The selected block supports the first layer; never relocate the order.
        BlockPos место=support.up();
        if (!свободно(мир,игрок,место,чертёж)) {
            игрок.sendMessage(Text.translatable("mcfriend.command.build.no_space"),false);
            return 0;
        }
        // Снимаем прежний приказ «встань туда»: иначе Боря остаётся ordered
        // и вообще не берётся за задачи, пока приказ не закончится.
        Проект проект = new Проект(вид, место, null, игрок.getUuid(), мир.getRegistryKey().getValue().toString());
        if (!боря.стройки().tryOrder(проект)) return 0;
        DRAFTS.remove(игрок);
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
            Item item=entry.getKey();
            String key=item==Items.OAK_LOG?"log":item==Items.OAK_PLANKS?"planks"
                    :item==Items.OAK_FENCE?"fence":item==Items.OAK_FENCE_GATE?"gate":item==Items.OAK_DOOR?"door":null;
            list.append(key==null?item.getName():Text.translatable("mcfriend.build.wood_generic."+key))
                    .append(" ×").append(String.valueOf(entry.getValue()));
            first = false;
        }
        return first ? Text.translatable("mcfriend.command.build.nothing") : list;
    }

    private static boolean свободно(ServerWorld мир, PlayerEntity игрок, BlockPos центр, Чертёж чертёж) {
        if (!net.donila.friend.net.WorldAccess.available(мир,центр.down())
                || !мир.getBlockState(центр.down()).isSideSolidFullSquare(мир,центр.down(),Direction.UP)) {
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
            if (расчистка(состояние)) {
                if (!net.donila.friend.net.WorldAccess.explicit(мир, игрок.getUuid(), где,
                        net.donila.friend.net.WorldAccess.Action.BREAK)) return false;
                continue;
            }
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

    /** Only modest natural obstructions within approved blueprint cells. */
    public static boolean расчистка(BlockState s) {
        return s.getFluidState().isEmpty() && net.donila.friend.net.WorldAccess.ordinaryBlock(s)
                && (s.isOf(Blocks.DIRT) || s.isOf(Blocks.GRASS_BLOCK) || s.isOf(Blocks.COARSE_DIRT)
                || s.isOf(Blocks.PODZOL) || s.isOf(Blocks.MYCELIUM) || s.isOf(Blocks.DIRT_PATH)
                || s.isOf(Blocks.SAND) || s.isOf(Blocks.RED_SAND) || s.isOf(Blocks.GRAVEL)
                || s.isOf(Blocks.CLAY) || s.isOf(Blocks.SNOW_BLOCK) || s.isOf(Blocks.SNOW)
                || s.isOf(Blocks.MOSS_BLOCK) || s.isOf(Blocks.SHORT_GRASS) || s.isOf(Blocks.FERN)
                || s.isOf(Blocks.DEAD_BUSH) || s.isOf(Blocks.VINE)
                || s.isIn(net.minecraft.registry.tag.BlockTags.LEAVES));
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

    /** Shared client/server selection; the server repeats its own five-block raycast. */
    public static BlockPos targetSupport(PlayerEntity player) {
        if(player==null)return null;
        var hit=player.raycast(5.0,1.0f,false);
        if(!(hit instanceof net.minecraft.util.hit.BlockHitResult block)
                || hit.getType()!=net.minecraft.util.hit.HitResult.Type.BLOCK
                || block.getSide()!=Direction.UP)return null;
        BlockPos pos=block.getBlockPos();
        var world=player.getWorld();
        var state=world.getBlockState(pos);
        return !state.hasBlockEntity() && state.isSideSolidFullSquare(world,pos,Direction.UP)?pos.toImmutable():null;
    }
}
