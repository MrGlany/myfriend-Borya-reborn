/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Burrow;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

final class Pillar {
    static final int НАД_ЗОМБИ = 3;
    static final int НЕ_ВЫШЕ = 5;
    static final int ПОДСТАВИТЬ = 12;
    static final int ПАУЗА = 4;
    static final int НЕ_НА_ЗЕМЛЕ = 20;
    static final double НА_СТОЛБЕ = 0.8;
    final BlockPos низ;
    int высота;
    final List<BlockPos> блоки = new ArrayList<BlockPos>();
    private final ShelterMemory placed = new ShelterMemory();
    boolean сказал;
    private BlockPos прыгнулС;
    private long прыгнулВ;
    private long паузаДо;
    private int неНаЗемле;
    private int descentTicks;
    private boolean abandoned;
    private boolean treeWork;
    private BlockPos treeProject;
    private net.donila.friend.build.Проект blueprint;

    String purpose() {
        return blueprint!=null?"временная опора стройки":treeWork?"временная опора для рубки":"защитный столб";
    }

    boolean abandoned() { return abandoned; }
    void suspendTreeJump() { if(treeWork)прыгнулС=null; }

    /** Only the confirmed top of our own column is a tree work platform. */
    boolean treeTop(BoryaEntity who,ServerWorld world) {
        if(!treeWork||блоки.isEmpty()||!who.isOnGround()||!who.getBlockPos().equals(низ.up(блоки.size())))return false;
        return placed.matches(world,who.getBlockPos().down());
    }

    boolean extendTree(BoryaEntity who,ServerWorld world,int height) {
        if(!treeTop(who,world)||height<блоки.size()||height>12||treeStock(who)<height-блоки.size())return false;
        высота=height;
        return true;
    }

    private boolean abandon(BoryaEntity who, ServerWorld world) {
        abandoned = true;
        this.блоки.clear();
        placed.clear();
        Burrow.cancelDigging(who, world);
        return true;
    }

    private Pillar(BlockPos низ, int высота) {
        this.низ = низ.toImmutable();
        this.высота = высота;
    }

    static Pillar под(BoryaEntity who, ServerWorld мир, MobEntity от) {
        if (who.isTouchingWater() || who.isInLava()) {
            return null;
        }
        BlockPos низ = who.getBlockPos();
        for (int i = 0; i < 3 && мир.getBlockState(низ.down()).getCollisionShape((BlockView)мир, низ.down()).isEmpty(); ++i) {
            низ = низ.down();
        }
        double злой = Math.max(от.getY(), Pillar.ступенька(мир, низ, от));
        int высота = Math.max(3, MathHelper.ceil((double)(злой + 3.0 - (double)низ.getY() - 0.01)));
        if (высота > 5 || Burrow.блоков(who) < высота) {
            return null;
        }
        BlockState вНогах = мир.getBlockState(низ);
        if (!вНогах.isAir() && !вНогах.isReplaceable()) {
            return null;
        }
        int рост = MathHelper.ceil((float)who.getHeight());
        for (int i = 1; i <= высота + рост; ++i) {
            BlockPos над = низ.up(i);
            if (мир.getBlockState(над).getCollisionShape((BlockView)мир, над).isEmpty()) continue;
            return null;
        }
        return new Pillar(низ, высота);
    }

    static Pillar вверх(BoryaEntity who, ServerWorld мир, int высота) {
        if (who.isTouchingWater() || who.isInLava() || высота <= 0 || Burrow.блоков(who) < высота) {
            return null;
        }
        BlockPos низ = who.getBlockPos();
        BlockState вНогах = мир.getBlockState(низ);
        if (!вНогах.isAir() && !вНогах.isReplaceable()) {
            return null;
        }
        int рост = MathHelper.ceil((float)who.getHeight());
        for (int i = 1; i <= высота + рост; ++i) {
            BlockPos над = низ.up(i);
            if (мир.getBlockState(над).getCollisionShape((BlockView)мир, над).isEmpty()) continue;
            return null;
        }
        return new Pillar(низ, высота);
    }

    static boolean treeMaterial(net.minecraft.item.ItemStack stack) {
        return net.donila.friend.move.Moves.canLayWith(stack)
                && (stack.isOf(net.minecraft.item.Items.DIRT)||stack.isOf(net.minecraft.item.Items.COBBLESTONE)
                    ||stack.isIn(net.minecraft.registry.tag.ItemTags.LOGS));
    }

    static boolean scaffoldMaterial(net.minecraft.item.ItemStack stack) {
        return treeMaterial(stack)||net.donila.friend.move.Moves.canLayWith(stack)
                &&stack.isIn(net.minecraft.registry.tag.ItemTags.PLANKS);
    }

    static int scaffoldStock(BoryaEntity who) {
        int count=scaffoldMaterial(who.getMainHandStack())?who.getMainHandStack().getCount():0;
        for(int i=0;i<who.bag().size();i++)if(scaffoldMaterial(who.bag().getStack(i)))count+=who.bag().getStack(i).getCount();
        return count;
    }

    static Pillar forBlueprint(BoryaEntity who,ServerWorld world,BlockPos base,int height,net.donila.friend.build.Проект project) {
        if(!who.isOnGround()||!who.getBlockPos().equals(base)||scaffoldStock(who)<height
                ||!BlueprintWork.column(who,world,project,base,height))return null;
        var pillar=new Pillar(base,height);
        pillar.treeWork=true;pillar.blueprint=project;
        return pillar;
    }

    boolean extendBlueprint(BoryaEntity who,ServerWorld world,int height,net.donila.friend.build.Проект project) {
        if(blueprint!=project||!treeTop(who,world)||height<=блоки.size()||height>6
                ||scaffoldStock(who)<=height-блоки.size())return false;
        int now=блоки.size();
        for(int i=now;i<=height+(int)Math.ceil(who.getHeight());i++)
            if(!BlueprintWork.scaffoldCell(who,world,project,низ.up(i)))return false;
        высота=height;
        return true;
    }

    private void showScaffold(BoryaEntity who) {
        var task=who.tasks().current();
        if(task==null)return;
        if(scaffoldMaterial(who.getMainHandStack())){who.clearOffhand(task);return;}
        for(int i=0;i<who.bag().size();i++) {
            var stack=who.bag().getStack(i);
            if(scaffoldMaterial(stack)){who.showOffhand(task,stack);return;}
        }
        who.clearOffhand(task);
    }

    static int treeStock(BoryaEntity who) {
        int count=treeMaterial(who.getMainHandStack())?who.getMainHandStack().getCount():0;
        for(int i=0;i<who.bag().size();i++)if(treeMaterial(who.bag().getStack(i)))count+=who.bag().getStack(i).getCount();
        return count;
    }

    static Pillar forTree(BoryaEntity who,ServerWorld world,BlockPos base,int height,BlockPos projectCenter) {
        if(height<1||height>12||treeStock(who)<height||!who.isOnGround()
                ||!who.getBlockPos().equals(base)||!FarmApproach.treeGround(world,base,who.getHeight()))return null;
        var pillar=new Pillar(base,height);
        pillar.treeWork=true;
        pillar.treeProject=projectCenter;
        return pillar;
    }

    static double ступенька(ServerWorld мир, BlockPos низ, MobEntity от) {
        int рост = Math.max(1, MathHelper.ceil((float)от.getHeight()));
        double верх = Double.NEGATIVE_INFINITY;
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                BlockPos блок;
                VoxelShape форма;
                if (dx == 0 && dz == 0 || (форма = мир.getBlockState(блок = низ.add(dx, 0, dz)).getCollisionShape((BlockView)мир, блок)).isEmpty() || форма.getMax(Direction.Axis.Y) > 1.0) continue;
                boolean встанет = true;
                for (int i = 1; i <= рост && встанет; ++i) {
                    BlockPos над = блок.up(i);
                    встанет = мир.getBlockState(над).getCollisionShape((BlockView)мир, над).isEmpty();
                }
                if (!встанет) continue;
                верх = Math.max(верх, (double)блок.getY() + форма.getMax(Direction.Axis.Y));
            }
        }
        return верх;
    }

    boolean готов() {
        return this.блоки.size() >= this.высота && this.прыгнулС == null;
    }

    boolean наСтолбе(BoryaEntity who) {
        double dx = who.getX() - ((double)this.низ.getX() + 0.5);
        double dz = who.getZ() - ((double)this.низ.getZ() + 0.5);
        double над = who.getY() - (double)this.низ.getY();
        return dx * dx + dz * dz <= 0.6400000000000001 && над >= -0.1 && над <= (double)this.блоки.size() + 1.5;
    }

    void держать(BoryaEntity who) {
        Vec3d v = who.getVelocity();
        who.setVelocity(0.0, v.y, 0.0);
        who.refreshPositionAndAngles((double)this.низ.getX() + 0.5, who.getY(), (double)this.низ.getZ() + 0.5, who.getYaw(), who.getPitch());
    }

    boolean строить(BoryaEntity who, ServerWorld мир) {
        descentTicks = 0;
        abandoned = false;
        long сейчас = мир.getTime();
        if(blueprint!=null)showScaffold(who);
        if (this.прыгнулС != null) {
            return this.прыжок(who, мир, сейчас);
        }
        if(treeWork && (!this.наСтолбе(who)||who.isTouchingWater()))return false;
        this.держать(who);
        if (сейчас < this.паузаДо || !who.isOnGround() && this.неНаЗемле++ < 20) {
            return true;
        }
        this.неНаЗемле = 0;
        BlockPos ноги = who.getBlockPos();
        int рост = MathHelper.ceil((float)who.getHeight());
        if(treeWork) {
            for(int i=0;i<=рост;i++) {
                BlockPos cell=ноги.up(i);
                if(!(blueprint!=null?BlueprintWork.scaffoldCell(who,мир,blueprint,cell):ConstructionMaterialSearch.treeWorkCell(who,мир,treeProject,cell)))return false;
                var vegetation=мир.getBlockState(cell);
                if(!vegetation.isAir()) {
                    if(!ConstructionMaterialSearch.clearTreeVegetation(who,мир,treeProject,cell,vegetation))return false;
                    who.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                    return true;
                }
            }
        }
        for (int i = 1; i <= рост; ++i) {
            BlockPos над = ноги.up(i);
            if (мир.getBlockState(над).getCollisionShape((BlockView)мир, над).isEmpty()) continue;
            McFriend.LOGGER.info("Боря: " + purpose() + " — над головой {}", мир.getBlockState(над).getBlock());
            return false;
        }
        if ((blueprint!=null?scaffoldStock(who):treeWork?treeStock(who):Burrow.блоков(who)) == 0) {
            McFriend.LOGGER.info("Боря: " + purpose() + " — блоки кончились на {}", this.блоки.size());
            return false;
        }
        who.stop();
        if(blueprint!=null) {
            Vec3d look=Vec3d.ofBottomCenter(ноги);
            Gaze.глазами(who,look);who.eyes().workAction(look,false);
            if(!FarmApproach.faceAction(who,look))return true;
        }
        who.getJumpControl().setActive();
        this.прыгнулС = ноги.toImmutable();
        this.прыгнулВ = сейчас;
        return true;
    }

    private boolean прыжок(BoryaEntity who, ServerWorld мир, long сейчас) {
        boolean выше;
        BlockPos клетка = this.прыгнулС;
        Vec3d v = who.getVelocity();
        who.setVelocity(0.0, v.y, 0.0);
        who.refreshPositionAndAngles((double)клетка.getX() + 0.5, who.getY(), (double)клетка.getZ() + 0.5, who.getYaw(), who.getPitch());
        boolean bl = выше = who.getY() >= (double)клетка.getY() + 1.0;
        if (!выше && сейчас - this.прыгнулВ <= 12L) {
            return true;
        }
        this.прыгнулС = null;
        // Tree work must use a real jump; do not lift the companion into a
        // blocked cell after a failed jump.
        if(treeWork && !выше)return false;
        // Placement itself handles replaceable blocks. Never destroy the cell first:
        // a rejected placement would otherwise still destroy its previous contents.
        if (who.getWorld() != мир || !BehaviorMining.canChange(мир, клетка)
                || net.donila.friend.home.Placed.of(мир).есть(клетка)
                || treeWork && net.donila.friend.move.Terrain.penWorkProtected(мир,клетка)
                || blueprint!=null&&!BlueprintWork.scaffoldCell(who,мир,blueprint,клетка)
                || !(blueprint!=null?Burrow.поставить(who,мир,клетка,Pillar::scaffoldMaterial,who.tasks().current()):treeWork?Burrow.поставить(who,мир,клетка,Pillar::treeMaterial):Burrow.поставить(who, мир, клетка))) {
            McFriend.LOGGER.info("Боря: " + purpose() + " — не поставил в {} ({})", клетка.toShortString(), мир.getBlockState(клетка).getBlock());
            return false;
        }
        recordPlaced(мир, клетка);
        if(treeWork)who.постройка().положил(мир,клетка);
        McFriend.LOGGER.info("Боря: " + purpose() + " — блок {} из {} в {} ({})", new Object[]{this.блоки.size(), this.высота, клетка.toShortString(), выше ? "в прыжке" : "подставил"});
        if (!выше) {
            who.refreshPositionAndAngles((double)клетка.getX() + 0.5, (double)клетка.getY() + 1.0, (double)клетка.getZ() + 0.5, who.getYaw(), who.getPitch());
        }
        this.паузаДо = сейчас + 4L;
        return true;
    }

    void recordPlaced(ServerWorld world, BlockPos pos) {
        BlockPos at = pos.toImmutable();
        if (!this.блоки.contains(at)) this.блоки.add(at);
        placed.record(world, at);
    }

    boolean разобрать(BoryaEntity who, ServerWorld мир) {
        // This memory is intentionally local to the active pillar: generic shelter
        // cleanup must not remove the platform from under a standing companion.
        if (who.getWorld() != мир) { abandoned = true; return true; }
        if (++descentTicks > 400) return abandon(who, мир);
        this.блоки.removeIf(б -> {
            if (!BehaviorMining.canChange(мир, б)) return false;
            if (placed.matches(мир, б)) return false;
            abandoned = true;
            placed.forget(б);
            return true;
        });
        if (this.блоки.isEmpty()) {
            Burrow.cancelDigging(who, мир);
            return true;
        }
        if (!who.isOnGround()) {
            return false;
        }
        BlockPos под = who.getBlockPos().down();
        int i = this.блоки.indexOf(под);
        if (i < 0) {
            McFriend.LOGGER.info("Боря: " + purpose() + " — стою не на нём, {} блоков осталось", this.блоки.size());
            return abandon(who, мир);
        }
        this.держать(who);
        if (!BehaviorMining.canChange(мир, под)) return false;
        if (мир.getBlockState(под).getHardness(мир, под) < 0) {
            return abandon(who, мир);
        }
        if (!placed.matches(мир, под)) {
            placed.forget(под);
            return abandon(who, мир);
        }
        if(blueprint!=null) {
            if(!мир.getOtherEntities(who,new net.minecraft.util.math.Box(под).stretch(0,1,0),
                    e->e instanceof net.minecraft.entity.LivingEntity&&e.isAlive()).isEmpty())return false;
            var look=Vec3d.ofCenter(под);
            Gaze.глазами(who,look);who.eyes().workAction(look,true);
            if(!FarmApproach.faceAction(who,look))return false;
        }
        if (Burrow.выкопать(who, мир, под, this,treeWork&&blueprint==null)) {
            placed.forget(под);
            if(treeWork)who.постройка().забыть(под);
            this.блоки.remove(i);
            descentTicks = 0;
        }
        double поворот = Math.toRadians(who.getHeadYaw());
        who.eyes().ноги(new Vec3d((double)под.getX() + 0.5 - Math.sin(поворот) * 0.35, (double)под.getY() + 1.0, (double)под.getZ() + 0.5 + Math.cos(поворот) * 0.35), true);
        return this.блоки.isEmpty();
    }
}

