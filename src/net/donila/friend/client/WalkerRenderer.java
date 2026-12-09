/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

@Environment(value=EnvType.CLIENT)
public class WalkerRenderer
extends BipedEntityRenderer<WalkerEntity, PlayerEntityModel<WalkerEntity>> {
    private static final Identifier TEXTURE = Identifier.ofVanilla((String)"textures/entity/player/slim/alex.png");
    private final Identifier skin;

    public WalkerRenderer(EntityRendererFactory.Context context) {
        this(context, TEXTURE);
    }

    protected WalkerRenderer(EntityRendererFactory.Context context, Identifier skin) {
        this(context, skin, new PlayerEntityModel<>(context.getPart(EntityModelLayers.PLAYER_SLIM), true));
    }

    protected WalkerRenderer(EntityRendererFactory.Context context, Identifier skin, PlayerEntityModel<WalkerEntity> модель) {
        super(context, модель, 0.5f);
        this.skin = skin;
    }

    public Identifier getTexture(WalkerEntity entity) {
        return this.skin;
    }

    protected void setupRotations(WalkerEntity walker, MatrixStack stack, float bob, float bodyRot, float partial, float scale) {
        float swim = walker.getLeaningPitch(partial);
        if (swim <= 0.0f) {
            super.setupTransforms(walker, stack, bob, bodyRot, partial, scale);
            return;
        }
        super.setupTransforms(walker, stack, bob, bodyRot, partial, scale);
        float lie = walker.isTouchingWater() ? -90.0f - walker.getPitch(partial) : -90.0f;
        stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.lerp((float)swim, (float)0.0f, (float)lie)));
        if (walker.isInSwimmingPose()) {
            stack.translate(0.0f, -1.0f, 0.3f);
        }
    }
}

