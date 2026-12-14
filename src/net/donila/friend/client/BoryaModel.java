/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.CatnipScene;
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
        if (who instanceof BoryaEntity cat && cat.catnipSceneTick()>0) {
            applyCatnip(cat.catnipSceneTick()+this.доляКадра);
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

    private static float mix(float from,float to,float weight) {
        return from+(to-from)*weight;
    }

    /** Local keyframes: sitting, sniffing the leaf, nibbling, delighted sway, standing. */
    void applyCatnip(float t) {
        float sit=CatnipScene.seated(t), sniff=CatnipScene.sniff(t);
        float chew=CatnipScene.chew(t), joy=CatnipScene.delight(t);
        float nibble=(float)Math.sin((t-58)*0.85f)*chew;
        float breathe=(float)Math.sin(t*0.17f)*0.025f;
        float sway=(float)Math.sin((t-94)*0.27f)*joy;
        float lift=CatnipScene.ease(20,36,t)*(1-CatnipScene.ease(91,100,t));
        // Vanilla model ground is Y=24; seated hip is Y=22, leg thickness 4.
        float sink=10.0f*sit;
        this.body.pivotY+=sink;
        this.head.pivotY+=sink;
        this.rightArm.pivotY+=sink;
        this.leftArm.pivotY+=sink;
        this.rightLeg.pivotY+=sink;
        this.leftLeg.pivotY+=sink;
        this.body.pitch=mix(this.body.pitch,0.10f+0.12f*sniff+breathe, sit);
        this.body.roll=mix(this.body.roll,0.07f*sway,sit);
        this.head.pitch=mix(this.head.pitch,0.11f+0.28f*sniff+0.13f*chew+0.07f*nibble-0.18f*joy,sit);
        this.head.yaw=mix(this.head.yaw,0.15f*sniff+0.14f*sway,sit);
        this.head.roll=mix(this.head.roll,0.08f*sniff+0.13f*sway,sit);
        this.rightArm.pitch=mix(this.rightArm.pitch,-0.24f-0.2f*sniff+0.06f*sway,sit);
        this.rightArm.yaw=mix(this.rightArm.yaw,-0.12f,sit);
        this.rightArm.roll=mix(this.rightArm.roll,0.13f,sit);
        this.leftArm.pitch=mix(this.leftArm.pitch,-0.40f-1.63f*lift+0.12f*nibble,sit);
        this.leftArm.yaw=mix(this.leftArm.yaw,0.05f+0.41f*lift,sit);
        this.leftArm.roll=mix(this.leftArm.roll,-0.10f+0.24f*lift,sit);
        this.rightLeg.pitch=mix(this.rightLeg.pitch,-1.52f,sit);
        this.leftLeg.pitch=mix(this.leftLeg.pitch,-1.52f,sit);
        this.rightLeg.yaw=mix(this.rightLeg.yaw,0.18f,sit);
        this.leftLeg.yaw=mix(this.leftLeg.yaw,-0.18f,sit);
        this.rightLeg.roll=mix(this.rightLeg.roll,0.06f,sit);
        this.leftLeg.roll=mix(this.leftLeg.roll,-0.06f,sit);
    }
}

