package net.donila.friend.task;

import net.donila.friend.build.Проект;
import net.donila.friend.build.Чертёж;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Terrain;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.Blocks;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Geometry only: a blueprint cell is placed by clicking an exposed supporting face. */
final class BlueprintWork {
    static final double REACH=4.5;
    record Aim(BlockPos support,Direction face,Vec3d point,boolean repair) {}

    private static BlockHitResult ray(BoryaEntity who,ServerWorld world,Vec3d eye,Vec3d end) {
        // Grass occupies an outline but has no physical obstruction. The paid
        // placement transaction already replaces soft plants in the target cell.
        // Keep real outlines of glass, fences and protected/player blocks.
        return world.raycast(new RaycastContext(eye,end,RaycastContext.ShapeType.OUTLINE,RaycastContext.FluidHandling.NONE,who) {
            @Override public net.minecraft.util.shape.VoxelShape getBlockShape(net.minecraft.block.BlockState state,
                    net.minecraft.world.BlockView view, BlockPos pos) {
                if (state.isReplaceable() && state.getFluidState().isEmpty()
                        && state.getCollisionShape(view,pos).isEmpty()
                        && !state.hasBlockEntity() && !Placed.of(world).есть(pos))
                    return net.minecraft.util.shape.VoxelShapes.empty();
                return super.getBlockShape(state,view,pos);
            }
        });
    }

    static Aim aim(BoryaEntity who,ServerWorld world,Vec3d eye,BlockPos pos,Чертёж.Элемент element) {
        if(!WorldAccess.available(world,pos))return null;
        if(element.состояние().getBlock() instanceof net.minecraft.block.FenceBlock
                && world.getBlockState(pos).isOf(element.состояние().getBlock())) {
            Vec3d center=Vec3d.ofCenter(pos);
            if(eye.squaredDistanceTo(center)>REACH*REACH)return null;
            var hit=ray(who,world,eye,center);
            return hit.getType()==HitResult.Type.BLOCK&&hit.getBlockPos().equals(pos)
                    ?new Aim(pos,hit.getSide(),hit.getPos(),true):null;
        }
        Aim best=null;double score=Double.MAX_VALUE;
        for(Direction from:Direction.values()) {
            if(from==Direction.UP||element.y()==0&&from!=Direction.DOWN)continue;
            if(element.состояние().getBlock() instanceof WallTorchBlock
                    && from!=element.состояние().get(WallTorchBlock.FACING).getOpposite())continue;
            if((element.состояние().isOf(Blocks.WHEAT)||element.состояние().isOf(Blocks.LANTERN)
                    ||element.состояние().getBlock() instanceof net.minecraft.block.CarpetBlock
                    ||element.состояние().getBlock() instanceof net.minecraft.block.DoorBlock)
                    &&from!=Direction.DOWN)continue;
            BlockPos support=pos.offset(from);
            if(!WorldAccess.available(world,support))continue;
            var state=world.getBlockState(support);
            if(state.getCollisionShape(world,support).isEmpty())continue;
            Direction face=from.getOpposite();
            // The real outline, not the empty target cell, is what a player clicks.
            for(var box:state.getOutlineShape(world,support).getBoundingBoxes()) {
                double x=(box.minX+box.maxX)*0.5,y=(box.minY+box.maxY)*0.5,z=(box.minZ+box.maxZ)*0.5;
                switch(face) {
                    case UP -> y=box.maxY;
                    case DOWN -> y=box.minY;
                    case EAST -> x=box.maxX;
                    case WEST -> x=box.minX;
                    case SOUTH -> z=box.maxZ;
                    case NORTH -> z=box.minZ;
                }
                Vec3d point=new Vec3d(support.getX()+x,support.getY()+y,support.getZ()+z);
                double distance=eye.squaredDistanceTo(point);
                if(distance>REACH*REACH||distance>=score)continue;
                var hit=ray(who,world,eye,point.add(-face.getOffsetX()*0.02,-face.getOffsetY()*0.02,-face.getOffsetZ()*0.02));
                if(hit.getType()!=HitResult.Type.BLOCK||!hit.getBlockPos().equals(support)||hit.getSide()!=face)continue;
                best=new Aim(support,face,point,false);score=distance;
            }
        }
        return best;
    }

    static boolean looking(BoryaEntity who,ServerWorld world,Aim aim) {
        Vec3d eye=who.getEyePos();
        var hit=ray(who,world,eye,eye.add(Vec3d.fromPolar(who.getPitch(),who.getHeadYaw()).multiply(REACH)));
        return hit.getType()==HitResult.Type.BLOCK&&hit.getBlockPos().equals(aim.support())
                &&(aim.repair()||hit.getSide()==aim.face());
    }

    static boolean scaffoldCell(BoryaEntity who,ServerWorld world,Проект project,BlockPos pos) {
        int radius=project.вид()==Чертёж.Вид.ДОМ?2:4;
        BlockPos center=project.место();
        if(Math.abs(pos.getX()-center.getX())<=radius&&Math.abs(pos.getZ()-center.getZ())<=radius)return false;
        if(!WorldAccess.available(world,pos)||!world.getBlockState(pos).isAir()
                ||Placed.of(world).есть(pos)||Terrain.penWorkProtected(world,pos)
                ||!WorldAccess.autonomous(who,world,pos,WorldAccess.Action.PLACE)
                ||!WorldAccess.autonomous(who,world,pos,WorldAccess.Action.BREAK)
                ||!world.getOtherEntities(who,new net.minecraft.util.math.Box(pos),e->e instanceof net.minecraft.entity.LivingEntity&&e.isAlive()).isEmpty())return false;
        var home=who.дом().дом();
        return home==null||ЗапасБлоков.отКраяДома(home,pos.getX(),pos.getZ())>4;
    }

    static boolean column(BoryaEntity who,ServerWorld world,Проект project,BlockPos base,int height) {
        if(height<1||height>6||!FarmApproach.treeGround(world,base,who.getHeight()))return false;
        for(int i=0;i<=height+(int)Math.ceil(who.getHeight());i++)
            if(!scaffoldCell(who,world,project,base.up(i)))return false;
        return true;
    }
}

