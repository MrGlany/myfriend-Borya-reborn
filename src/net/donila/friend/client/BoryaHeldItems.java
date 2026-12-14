package net.donila.friend.client;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.CatnipPose;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.item.ModItems;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Replaces only Borya's vanilla held-item layer, not any other entity or player. */
final class BoryaHeldItems extends HeldItemFeatureRenderer<WalkerEntity,PlayerEntityModel<WalkerEntity>> {
    private final HeldItemRenderer items;
    BoryaHeldItems(FeatureRendererContext<WalkerEntity,PlayerEntityModel<WalkerEntity>> context,HeldItemRenderer items) {
        super(context,items);
        this.items=items;
    }
    @Override public void render(MatrixStack matrices,VertexConsumerProvider buffers,int light,WalkerEntity who,
            float limb,float amount,float partial,float age,float yaw,float pitch) {
        if (!(who instanceof BoryaEntity cat) || cat.catnipSceneTick()==0) {
            super.render(matrices,buffers,light,who,limb,amount,partial,age,yaw,pitch);
            return;
        }
        // During the scene the main-hand tool is visually stowed. No equipment mutation.
        var leaf=cat.shownOffhand();
        if (!leaf.isOf(ModItems.CATNIP)) return;
        matrices.push();
        getContextModel().leftArm.rotate(matrices);
        matrices.translate(0,CatnipPose.GRIP_Y/16.0f,CatnipPose.GRIP_Z/16.0f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(CatnipPose.gripTwist(cat.catnipVisualTime(partial))));
        matrices.scale(CatnipPose.LEAF_SCALE,CatnipPose.LEAF_SCALE,CatnipPose.LEAF_SCALE);
        // NONE bypasses the oversized third-person item display transform.
        items.renderItem(cat,leaf,ModelTransformationMode.NONE,true,matrices,buffers,light);
        matrices.pop();
    }
}
