package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;

/** Collision geometry for door placement and opening. */
final class WalkerDoorGeometry {
    private WalkerDoorGeometry() {}
    static List<Box> exitStrips(BlockPos at, int dx, int dz, double width) {
        ArrayList<Box> зоны = new ArrayList<>();
        double x = at.getX();
        double y = at.getY();
        double z = at.getZ();
        double пол = width / 2.0;
        if (dx != 0) {
            зоны.add(new Box(dx < 0 ? x : x + 1.0 - пол, y, z + 0.5 - пол, dx < 0 ? x + пол : x + 1.0, y + 2.0, z + 0.5 + пол));
        }
        if (dz != 0) {
            зоны.add(new Box(x + 0.5 - пол, y, dz < 0 ? z : z + 1.0 - пол, x + 0.5 + пол, y + 2.0, dz < 0 ? z + пол : z + 1.0));
        }
        return зоны;
    }

    static boolean intersects(BlockView world, BlockState низ, BlockPos at, List<Box> коробки) {
        for (Box створка : низ.getCollisionShape(world, at).offset((double)at.getX(), (double)at.getY(), (double)at.getZ()).getBoundingBoxes()) {
            Box верх = створка.offset(0.0, 1.0, 0.0);
            for (Box к : коробки) {
                if (!створка.intersects(к) && !верх.intersects(к)) continue;
                return true;
            }
        }
        return false;
    }

}
