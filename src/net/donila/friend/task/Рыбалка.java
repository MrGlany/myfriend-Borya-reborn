package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Навык «Рыбалка»: Боря ловит рыбу рядом с водой и несёт её игроку. */
public final class Рыбалка implements Task {
    static final int RANK = 2;
    private BlockPos вода;
    private ServerWorld plannedWorld;
    private int nextScan;
    private final FarmApproach approach = new FarmApproach();
    private int retryAfter;
    private boolean failed;
    private int конец;
    private int поймал;
    private boolean сказал;

    @Override
    public String name() {
        return "ловит рыбу";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!BoryaSkills.есть(BoryaSkills.РЫБАЛКА) || who.isSleeping() || who.вОбмороке() || who.ordered()) {
            return false;
        }
        // Без удочки рыбу не ловим: раньше Боря «доставал» её из воздуха,
        // даже когда игрок просто разлил ведро воды.
        if (!Рыбалка.естьУдочка(who)) {
            return false;
        }
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        PlayerEntity ты = Рыбалка.свой(who, 12.0);
        BlockPos центр = ты != null ? ты.getBlockPos() : who.getBlockPos();
        if (ты == null && !who.уДома() && !who.рыбачитьПросили()) {
            return false;
        }
        if (plannedWorld != world) {
            retryAfter = who.age;
            nextScan = who.age;
        }
        if (who.age - retryAfter < 0) return false;
        if (plannedWorld != world || who.age - nextScan >= 0) {
            plannedWorld = (ServerWorld)world;
            nextScan = who.age + 40;
            this.вода = this.найтиВоду(plannedWorld, центр);
        }
        return validWater(who);
    }

    /** Ближайший игрок, но только свой: чужому рыбу не отдаём. */
    private static PlayerEntity свой(BoryaEntity who, double радиус) {
        return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), радиус,
                player -> player.isAlive() && !player.isSpectator() && player instanceof PlayerEntity p && who.мой(p));
    }

    static BlockPos найтиВоду(ServerWorld мир, BlockPos центр) {
        BlockPos.Mutable к = new BlockPos.Mutable();
        BlockPos nearest = null;
        double distance = Double.MAX_VALUE;
        // Ищем воду не только на уровне ног: пруд может быть на берегу выше
        // или ниже, а раньше такой Боря не видел и «ловил» без воды.
        for (int dy = -3; dy <= 2; ++dy) {
            for (int dx = -8; dx <= 8; ++dx) {
                for (int dz = -8; dz <= 8; ++dz) {
                    к.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                    double d = к.getSquaredDistance(центр);
                    if (d < distance && BehaviorMining.canChange(мир, к)
                            && BehaviorMining.canChange(мир, к.up())
                            && мир.getFluidState(к).isIn(FluidTags.WATER)
                            && мир.getFluidState(к.up()).isEmpty()
                            && мир.getBlockState(к.up()).getCollisionShape(мир, к.up()).isEmpty()) {
                        nearest = к.toImmutable();
                        distance = d;
                    }
                }
            }
        }
        return nearest;
    }

    private boolean validWater(BoryaEntity who) {
        return who.getWorld() == plannedWorld && plannedWorld != null && BehaviorMining.canChange(plannedWorld, вода)
                && plannedWorld.getFluidState(вода).isIn(FluidTags.WATER);
    }

    private static boolean естьУдочка(BoryaEntity who) {
        if (who.getMainHandStack().isOf(Items.FISHING_ROD) || who.getOffHandStack().isOf(Items.FISHING_ROD)) return true;
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack стек = who.bag().getStack(i);
            if (!стек.isEmpty() && стек.isOf(Items.FISHING_ROD)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void begin(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        approach.begin(who);
        failed = false;
        if (plannedWorld != мир || !validWater(who)) {
            this.конец = who.age;
            return;
        }
        this.конец = who.age + 1000;
        this.поймал = 0;
        this.сказал = false;
        // The approach targets a standing position near water, not the water cell itself.
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.сказал) {
            this.сказал = Remark.сказать(who, Lines.РЫБАЛКА, this);
        }
        if (!validWater(who) || !естьУдочка(who)) return;
        var point = net.minecraft.util.math.Vec3d.ofCenter(вода);
        if (!FarmApproach.reachable(who, plannedWorld, point, null) && approach.expired(who)) {
            failed = true;
            retryAfter = who.age + 200;
            return;
        }
        if (!approach.ready(who, plannedWorld, point, null, null, null) || who.age % 120 != 0) return;
        PlayerEntity ты = Рыбалка.свой(who, 12.0);
        if (ты != null) {
            // Готовую рыбу отдаём сразу; сырую сперва жарит задача «Готовит».
            if (returnCooked(who, ты)) return;
        }
        int сколько = net.donila.friend.skills.BoryaSkills.есть(net.donila.friend.skills.BoryaSkills.УЛОВ) ? 2 : 1;
        ItemStack рыба = new ItemStack((net.minecraft.item.ItemConvertible)(who.getRandom().nextBoolean() ? Items.COD : Items.SALMON), сколько);
        if (!who.снаряжение().returns().storeProduced(who, рыба)) return;
        ++this.поймал;
        McFriend.LOGGER.info("Боря: поймал рыбу — {}", рыба.getItem().getName().getString());
    }

    private static boolean returnCooked(BoryaEntity who, PlayerEntity player) {
        for (int i = 0; i < who.bag().size(); i++) {
            ItemStack stack = who.bag().getStack(i);
            if (!stack.isOf(Items.COOKED_COD) && !stack.isOf(Items.COOKED_SALMON)) continue;
            return Toss.returnMatchingTo(who, who.bag(), stack.copyWithCount(1), player, false) > 0;
        }
        return false;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return failed || who.age - this.конец >= 0 || this.поймал >= 4 || who.isSleeping() || who.вОбмороке()
                || !validWater(who) || !естьУдочка(who);
    }

    @Override
    public void end(BoryaEntity who) {
        approach.stop(who);
    }
}
