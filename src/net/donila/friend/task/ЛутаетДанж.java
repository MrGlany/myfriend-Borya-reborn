package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.donila.friend.place.Book;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Reserve the exact loot stacks for the requesting companion's player, not a bag-item count. */
public final class ЛутаетДанж implements Task {
    static final int RANK = 13;
    private static final int LIMIT = 16;
    private final List<PendingReturns.Entry> loot = new ArrayList<>();
    private final Посылка route = new Посылка();
    private ServerWorld world;
    private BlockPos chest;
    private PlayerEntity recipient;
    private int deadline;
    private boolean said;
    private boolean collected;
    private boolean finished;

    @Override public String name() { return "обыскивает данж"; }
    @Override public int rank() { return RANK; }

    private static boolean вДанже(ServerWorld world, BlockPos pos) {
        return Where.вШахте(world, pos) || Structures.какая(world, pos) != null;
    }

    private static PlayerEntity player(BoryaEntity who) {
        return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 24.0,
                e -> e.isAlive() && !e.isSpectator() && e instanceof PlayerEntity p && who.мой(p));
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!who.лутатьДанж() || who.isSleeping() || who.вОбмороке() || who.злится()
                || !(who.getWorld() instanceof ServerWorld world)) return false;
        PlayerEntity target = player(who);
        return target != null && вДанже(world, target.getBlockPos());
    }

    @Override
    public void begin(BoryaEntity who) {
        loot.clear();
        route.сброс();
        world = (ServerWorld) who.getWorld();
        recipient = player(who);
        deadline = who.age + 2400;
        said = false;
        collected = false;
        chest = recipient == null ? null : findChest(world, recipient.getBlockPos());
        finished = chest == null;
    }

    private static boolean eligible(ServerWorld world, BlockPos pos) {
        return BehaviorMining.canChange(world, pos)
                && world.getBlockState(pos).getBlock() instanceof ChestBlock
                && !Box.trapped(world, pos) && !Placed.of(world).есть(pos)
                && Book.of(world).whose(pos) == Book.Whose.UNKNOWN && Box.at(world, pos) != null;
    }

    private static BlockPos findChest(ServerWorld world, BlockPos center) {
        BlockPos best = null;
        double distance = Double.MAX_VALUE;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) for (int dy = -4; dy <= 3; dy++) {
            pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
            double candidate = pos.getSquaredDistance(center);
            if (candidate < distance && eligible(world, pos)) {
                best = pos.toImmutable();
                distance = candidate;
            }
        }
        return best;
    }

    private boolean validRecipient(BoryaEntity who) {
        return recipient != null && recipient.isAlive() && !recipient.isSpectator()
                && who.мой(recipient) && recipient.getWorld() == world && who.getWorld() == world;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (finished || !validRecipient(who)) { finished = true; return; }
        if (!said) said = Remark.сказать(who, Lines.ДАНЖ_ЛУТ, this);
        if (!collected) {
            if (!eligible(world, chest)) { finished = true; return; }
            if (who.squaredDistanceTo(Vec3d.ofCenter(chest)) > 16.0) {
                route.к(who, chest, Vec3d.ofCenter(chest), 1.5);
                return;
            }
            if (route.идёт(who)) who.stop();
            route.сброс();
            ContainerVisit visit = ContainerVisit.open(world, chest, who);
            if (visit == null) { finished = true; return; }
            try {
                Inventory source = visit.inventory(who);
                if (source != null) {
                    PendingReturns queue = who.снаряжение().returns();
                    int remaining = LIMIT;
                    for (int i = 0; i < source.size() && remaining > 0; i++) {
                        ItemStack stack = source.getStack(i);
                        if (stack.isEmpty()) continue;
                        int count = Math.min(remaining, stack.getCount());
                        PendingReturns.Entry entry = queue.accept(stack.copyWithCount(count), recipient.getUuid(), deadline);
                        if (entry == null) break;
                        source.removeStack(i, count);
                        loot.add(entry);
                        remaining -= count;
                    }
                    source.markDirty();
                }
            } finally { visit.close(); }
            collected = true;
            if (loot.isEmpty()) finished = true;
            return;
        }
        if (who.squaredDistanceTo(recipient) > 16.0) {
            route.кТебе(who, recipient.getBlockPos(), recipient.getPos(), 2.0);
            return;
        }
        PendingReturns queue = who.снаряжение().returns();
        int sent = 0;
        for (PendingReturns.Entry entry : loot) {
            queue.release(who, entry);
            if (!queue.contains(entry)) sent++;
        }
        if (sent > 0) who.уважить(0.5f);
        McFriend.LOGGER.info("Боря: принёс лут из данжа — {} стопок, остаток в очереди возврата", sent);
        finished = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return finished || !who.лутатьДанж() || who.age - deadline >= 0 || who.isSleeping() || who.вОбмороке()
                || !validRecipient(who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (route.идёт(who)) who.stop();
        route.сброс();
        for (PendingReturns.Entry entry : loot) who.снаряжение().returns().release(who, entry);
        loot.clear();
        recipient = null;
        world = null;
        chest = null;
        who.закончитьЛутать();
    }
}
