/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.CatnipPose;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;

@Environment(value=EnvType.CLIENT)
final class BoryaModel
extends PlayerEntityModel<WalkerEntity> {
    private static final float РУКА_ВПЕРЁД = -0.8f;
    private float доляКадра;

    BoryaModel(ModelPart корень) {
        super(корень, true);
    }

    @Override
    public void animateModel(WalkerEntity who, float шаг, float размах, float доля) {
        this.rightArmPose = who.isUsingItem() && who.getActiveItem().isOf(Items.BOW) ? BipedEntityModel.ArmPose.BOW_AND_ARROW : BipedEntityModel.ArmPose.EMPTY;
        this.leftArmPose = who.isUsingItem() && who.getActiveHand() == Hand.OFF_HAND && who.getActiveItem().isOf(Items.SHIELD) ? BipedEntityModel.ArmPose.BLOCK : BipedEntityModel.ArmPose.EMPTY;
        this.доляКадра = доля;
        super.animateModel(who, шаг, размах, доля);
    }

    @Override
    public void setAngles(WalkerEntity who, float шаг, float размах, float время, float голова, float наклон) {
        BoryaEntity боря;
        boolean показывает;
        // Анимации добавляют смещения к pivot, поэтому перед каждым кадром
        // возвращаем части к базовой позе — иначе покачивание накапливалось бы.
        this.head.resetTransform(); this.body.resetTransform();
        this.rightArm.resetTransform(); this.leftArm.resetTransform();
        this.rightLeg.resetTransform(); this.leftLeg.resetTransform();
        super.setAngles(who, шаг, размах, время, голова, наклон);
        if (who.isInPose(EntityPose.SLEEPING)) {
            for (ModelPart часть : List.of(this.rightArm, this.leftArm, this.rightLeg, this.leftLeg)) {
                часть.pitch = 0.0f;
                часть.yaw = 0.0f;
                часть.roll = 0.0f;
            }
            this.rightSleeve.copyTransform(this.rightArm);
            this.leftSleeve.copyTransform(this.leftArm);
            this.rightPants.copyTransform(this.rightLeg);
            this.leftPants.copyTransform(this.leftLeg);
            return;
        }
        if (who instanceof BoryaEntity cat && cat.catnipSceneTick()>0) {
            applyCatnip(cat.catnipVisualTime(this.доляКадра));
            copyLayers();
            return;
        }
        boolean bl = показывает = who instanceof BoryaEntity && (боря = (BoryaEntity)who).показывает();
        if (показывает || who.getOffHandStack().isIn(ItemTags.FLOWERS) || who.getOffHandStack().isIn(ItemTags.FISHES) || who.getOffHandStack().isIn(ItemTags.SWORDS) || who.getOffHandStack().isIn(ItemTags.AXES)) {
            this.leftArm.pitch = -0.8f;
            this.leftArm.yaw = 0.0f;
            this.leftArm.roll = 0.0f;
            this.leftSleeve.copyTransform(this.leftArm);
        }
        // Анимации из Blockbench/Bedrock: idle, walk, attack, mine.
        BoryaAnim.применить(this, who, время, this.доляКадра, шаг, размах);
        copyLayers();
    }

    private void copyLayers() {
        // Рукава и штанины — отдельные части, повторяют трансформ конечностей.
        this.rightSleeve.copyTransform(this.rightArm);
        this.leftSleeve.copyTransform(this.leftArm);
        this.rightPants.copyTransform(this.rightLeg);
        this.leftPants.copyTransform(this.leftLeg);
        // Слой одежды и шляпа тоже должны повторять анимированные тело и голову.
        this.jacket.copyTransform(this.body);
        this.hat.copyTransform(this.head);
    }

    private static float mix(float from,float to,float weight) {
        return from+(to-from)*weight;
    }

    /** Sit around a grounded hip, keeping shoulders and head attached to the torso. */
    void applyCatnip(float t) {
        float sit=CatnipPose.sit(t);
        float leg=CatnipPose.leg(t);
        float hipY=12+CatnipPose.hipDrop(leg);
        float hipZ=0.85f*sit;
        float torso=CatnipPose.bodyPitch(t);
        float c=(float)Math.cos(torso), n=(float)Math.sin(torso);
        float shoulderY=hipY-12*c, shoulderZ=hipZ-12*n;
        // Exact base pivots: no accumulated offsets or mixing a second walk/idle clip.
        this.body.pivotY=shoulderY;
        this.body.pivotZ=shoulderZ;
        this.body.pitch=torso; this.body.yaw=0; this.body.roll=0;
        this.head.pivotY=shoulderY; this.head.pivotZ=shoulderZ;
        this.head.pitch=mix(this.head.pitch,CatnipPose.headPitch(t),sit);
        this.head.yaw=mix(this.head.yaw,CatnipPose.headYaw(t),sit);
        this.head.roll=CatnipPose.headRoll(t)*sit;
        this.rightArm.pivotY=this.leftArm.pivotY=shoulderY+2.5f*c;
        this.rightArm.pivotZ=this.leftArm.pivotZ=shoulderZ+2.5f*n;
        this.rightArm.pitch=mix(this.rightArm.pitch,CatnipPose.rightPitch(t),sit);
        this.rightArm.yaw=mix(this.rightArm.yaw,-0.13f,sit);
        this.rightArm.roll=mix(this.rightArm.roll,CatnipPose.rightRoll(t),sit);
        this.leftArm.pitch=mix(this.leftArm.pitch,CatnipPose.leftPitch(t),sit);
        this.leftArm.yaw=mix(this.leftArm.yaw,CatnipPose.leftYaw(t),sit);
        this.leftArm.roll=mix(this.leftArm.roll,CatnipPose.leftRoll(t),sit);
        this.rightLeg.pivotY=this.leftLeg.pivotY=hipY;
        this.rightLeg.pivotZ=this.leftLeg.pivotZ=hipZ;
        this.rightLeg.pitch=this.leftLeg.pitch=leg;
        this.rightLeg.yaw=CatnipPose.rightLegYaw(t);
        this.leftLeg.yaw=CatnipPose.leftLegYaw(t);
        this.rightLeg.roll=0;
        this.leftLeg.roll=0;
    }
}
