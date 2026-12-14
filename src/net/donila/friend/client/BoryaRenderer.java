/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.client.BoryaModel;
import net.donila.friend.client.BubbleHud;
import net.donila.friend.client.Bubbles;
import net.donila.friend.client.FaceLayer;
import net.donila.friend.client.WalkerRenderer;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

@Environment(value=EnvType.CLIENT)
public class BoryaRenderer
extends WalkerRenderer {
    private static final Identifier SKIN = McFriend.id("textures/entity/borya2.png");

    public BoryaRenderer(EntityRendererFactory.Context context) {
        super(context, SKIN, new BoryaModel(context.getPart(EntityModelLayers.PLAYER_SLIM)));
        this.features.removeIf(feature -> feature.getClass()==net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer.class);
        this.addFeature(new BoryaHeldItems(this,context.getHeldItemRenderer()));
        this.addFeature(new FaceLayer<>(this));
        this.addFeature(new ArmorFeatureRenderer<>(this, new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER_SLIM_INNER_ARMOR)), new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER_SLIM_OUTER_ARMOR)), context.getModelManager()));
    }

    public Vec3d getRenderOffset(WalkerEntity who, float доляКадра) {
        return who.isInSneakingPose() ? new Vec3d(0.0, -0.125, 0.0) : super.getPositionOffset(who, доляКадра);
    }

    public void render(WalkerEntity who, float поворот, float доляКадра, MatrixStack поза, VertexConsumerProvider буферы, int свет) {
        ((PlayerEntityModel)this.getModel()).sneaking = who.isInSneakingPose();
        super.render(who, поворот, доляКадра, поза, буферы, свет);
        if (BubbleHud.надГоловой()) {
            Bubbles.draw((Entity)who, поза, буферы, свет);
        }
    }
}

