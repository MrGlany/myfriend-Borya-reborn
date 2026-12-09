/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import java.util.Iterator;
import net.donila.friend.client.mixin.ModelHeads;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.AnimalModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.ModelWithHead;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

@Environment(value=EnvType.CLIENT)
public final class Heads {
    private static final float СТЕРЖЕНЬ = 1.501f;

    private Heads() {
    }

    public static Vec3d где(Entity кто, float доля) {
        LivingEntity живой;
        if (!(кто instanceof LivingEntity) || (живой = (LivingEntity)кто).isBaby()) {
            return null;
        }
        EntityRenderer<? super LivingEntity> рисует = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(живой);
        if (!(рисует instanceof LivingEntityRenderer<? super LivingEntity, ?> живойРисует)) {
            return null;
        }
        EntityModel<? super LivingEntity> модель = живойРисует.getModel();
        float тело = MathHelper.lerpAngleDegrees((float)доля, (float)живой.prevBodyYaw, (float)живой.bodyYaw);
        float голова = MathHelper.lerpAngleDegrees((float)доля, (float)живой.prevHeadYaw, (float)живой.headYaw);
        float наклон = MathHelper.lerp((float)доля, (float)живой.prevPitch, (float)живой.getPitch());
        Heads.поставить(модель, живой, доля, MathHelper.wrapDegrees((float)(голова - тело)), наклон);
        MatrixStack стек = new MatrixStack();
        стек.translate(MathHelper.lerp((double)доля, (double)живой.prevX, (double)живой.getX()), MathHelper.lerp((double)доля, (double)живой.prevY, (double)живой.getY()), MathHelper.lerp((double)доля, (double)живой.prevZ, (double)живой.getZ()));
        стек.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - тело));
        стек.scale(-1.0f, -1.0f, 1.0f);
        стек.scale(живой.getScale(), живой.getScale(), живой.getScale());
        стек.translate(0.0f, -1.501f, 0.0f);
        Лучший лучший = new Лучший();
        if (модель instanceof ModelWithHead) {
            ModelWithHead сГоловой = (ModelWithHead)модель;
            Heads.обойти(сГоловой.getHead(), стек, лучший, false);
        } else if (модель instanceof SinglePartEntityModel) {
            SinglePartEntityModel дерево = (SinglePartEntityModel)модель;
            Heads.обойти(дерево.getPart(), стек, лучший, true);
        } else if (модель instanceof AnimalModel) {
            AnimalModel список = (AnimalModel)модель;
            Iterator<ModelPart> головы = ((ModelHeads)список).mcfriend$headParts().iterator();
            while (головы.hasNext()) {
                Heads.обойти(головы.next(), стек, лучший, false);
            }
        }
        if (лучший.объём < 0.0f) {
            return null;
        }
        return new Vec3d((double)лучший.середина.x(), (double)лучший.середина.y(), (double)лучший.середина.z());
    }

    private static void обойти(ModelPart деталь, MatrixStack стек, Лучший лучший, boolean толькоГолова) {
        деталь.forEachCuboid(стек, (поза, путь, номер, кубик) -> {
            if (толькоГолова && !путь.contains("head")) {
                return;
            }
            float объём = (кубик.maxX - кубик.minX) * (кубик.maxY - кубик.minY) * (кубик.maxZ - кубик.minZ);
            if (объём <= лучший.объём) {
                return;
            }
            лучший.объём = объём;
            лучший.середина.set((кубик.minX + кубик.maxX) / 32.0f, (кубик.minY + кубик.maxY) / 32.0f, (кубик.minZ + кубик.maxZ) / 32.0f);
            поза.getPositionMatrix().transformPosition(лучший.середина);
        });
    }

    private static void поставить(EntityModel<? super LivingEntity> модель, LivingEntity живой, float доля, float головаВбок, float наклон) {
        float шаг = живой.limbAnimator.getPos(доля);
        float размах = Math.min(1.0f, живой.limbAnimator.getSpeed(доля));
        float возраст = (float)живой.age + доля;
        модель.animateModel(живой, шаг, размах, доля);
        модель.setAngles(живой, шаг, размах, возраст, головаВбок, наклон);
    }

    @Environment(value=EnvType.CLIENT)
    private static final class Лучший {
        float объём = -1.0f;
        final Vector3f середина = new Vector3f();

        private Лучший() {
        }
    }
}

