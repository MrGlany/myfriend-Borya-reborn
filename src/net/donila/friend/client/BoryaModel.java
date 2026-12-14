/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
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

    public void prepareMobModel(WalkerEntity who, float шаг, float размах, float доля) {
        this.rightArmPose = who.isUsingItem() && who.getActiveItem().isOf(Items.BOW) ? BipedEntityModel.ArmPose.BOW_AND_ARROW : BipedEntityModel.ArmPose.EMPTY;
        this.leftArmPose = who.isUsingItem() && who.getActiveHand() == Hand.OFF_HAND && who.getActiveItem().isOf(Items.SHIELD) ? BipedEntityModel.ArmPose.BLOCK : BipedEntityModel.ArmPose.EMPTY;
        this.доляКадра = доля;
        super.animateModel(who, шаг, размах, доля);
    }

    public void setupAnim(WalkerEntity who, float шаг, float размах, float время, float голова, float наклон) {
        BoryaEntity боря;
        boolean показывает;
        // Анимации добавляют смещения к pivot, поэтому перед каждым кадром
        // возвращаем части к базовой позе — иначе покачивание накапливалось бы.
        for (ModelPart часть : List.of(this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg)) {
            часть.resetTransform();
        }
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
        boolean bl = показывает = who instanceof BoryaEntity && (боря = (BoryaEntity)who).показывает();
        if (показывает || who.getOffHandStack().isIn(ItemTags.FLOWERS) || who.getOffHandStack().isIn(ItemTags.FISHES) || who.getOffHandStack().isIn(ItemTags.SWORDS) || who.getOffHandStack().isIn(ItemTags.AXES)) {
            this.leftArm.pitch = -0.8f;
            this.leftArm.yaw = 0.0f;
            this.leftArm.roll = 0.0f;
            this.leftSleeve.copyTransform(this.leftArm);
        }
        // Анимации из Blockbench/Bedrock: idle, walk, attack, mine.
        BoryaAnim.применить(this, who, время, this.доляКадра, шаг, размах);
        if (who instanceof BoryaEntity cat && cat.reunionSitting()) {
            float chew=(float)Math.sin(время*0.7f)*0.12f;
            this.body.pivotY+=6.0f;
            this.head.pivotY+=6.0f;
            this.head.pitch+=0.12f+chew;
            this.rightArm.pivotY+=6.0f;
            this.leftArm.pivotY+=6.0f;
            this.rightArm.pitch=-1.05f+chew;
            this.leftArm.pitch=-1.38f-chew;
            this.rightArm.yaw=-0.25f;
            this.leftArm.yaw=0.25f;
            this.rightLeg.pivotY+=6.0f;
            this.leftLeg.pivotY+=6.0f;
            this.rightLeg.pitch=-1.52f;
            this.leftLeg.pitch=-1.52f;
            this.rightLeg.yaw=0.18f;
            this.leftLeg.yaw=-0.18f;
        }
        // Рукава и штанины — отдельные части, повторяют трансформ конечностей.
        this.rightSleeve.copyTransform(this.rightArm);
        this.leftSleeve.copyTransform(this.leftArm);
        this.rightPants.copyTransform(this.rightLeg);
        this.leftPants.copyTransform(this.leftLeg);
        // Слой одежды и шляпа тоже должны повторять анимированные тело и голову.
        this.jacket.copyTransform(this.body);
        this.hat.copyTransform(this.head);
    }
}

