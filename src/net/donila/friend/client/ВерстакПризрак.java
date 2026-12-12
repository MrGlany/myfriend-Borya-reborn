/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.BlockView;

@Environment(value=EnvType.CLIENT)
public final class ВерстакПризрак {
    private static final int АЛЬФА = 120;
    private static boolean ждёт;
    private static boolean печка;

    private ВерстакПризрак() {
    }

    public static void показ(boolean on, boolean печь) {
        ждёт = on;
        печка = печь;
    }

    public static void forget() {
        ждёт = false;
    }

    public static void render(WorldRenderContext context) {
        BlockHitResult прицел;
        HitResult hitResult;
        if (!ждёт) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld мир = context.world();
        VertexConsumerProvider буферы = context.consumers();
        if (мир == null || буферы == null || mc.player == null || !((hitResult = mc.crosshairTarget) instanceof BlockHitResult) || (прицел = (BlockHitResult)hitResult).getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos клетка = мир.getBlockState(прицел.getBlockPos()).isReplaceable() ? прицел.getBlockPos() : прицел.getBlockPos().offset(прицел.getSide());
        BlockState верстак = (печка ? Blocks.FURNACE : Blocks.CRAFTING_TABLE).getDefaultState();
        renderBlock(context,клетка,верстак,ВерстакПризрак.можно(мир, клетка));
    }

    /** Common translucent vanilla block model renderer for workbench and blueprints. */
    public static void renderBlock(WorldRenderContext context,BlockPos клетка,BlockState верстак,boolean valid) {
        MinecraftClient mc=MinecraftClient.getInstance();
        ClientWorld мир=context.world();
        VertexConsumerProvider буферы=context.consumers();
        if(мир==null||буферы==null||context.matrixStack()==null)return;
        BakedModel модель = mc.getBlockRenderManager().getModel(верстак);
        Vec3d камера = context.camera().getPos();
        MatrixStack стопка = context.matrixStack();
        стопка.push();
        стопка.translate((double)клетка.getX() - камера.x, (double)клетка.getY() - камера.y, (double)клетка.getZ() - камера.z);
        стопка.translate(0.5f, 0.5f, 0.5f);
        стопка.scale(0.996f, 0.996f, 0.996f);
        стопка.translate(-0.5f, -0.5f, -0.5f);
        Прозрачно кисть = new Прозрачно(буферы.getBuffer(TexturedRenderLayers.getEntityTranslucentCull()), valid);
        mc.getBlockRenderManager().getModelRenderer().render(стопка.peek(), (VertexConsumer)кисть, верстак, модель, 1.0f, 1.0f, 1.0f, WorldRenderer.getLightmapCoordinates((BlockRenderView)мир, (BlockPos)клетка), OverlayTexture.DEFAULT_UV);
        стопка.pop();
    }

    private static boolean можно(ClientWorld мир, BlockPos p) {
        BlockState там = мир.getBlockState(p);
        if (!(там.isReplaceable() && там.getFluidState().isEmpty() && мир.getBlockState(p.down()).isSideSolidFullSquare((BlockView)мир, p.down(), Direction.UP))) {
            return false;
        }
        return мир.getEntitiesByClass(LivingEntity.class, new Box(p), e -> e instanceof PlayerEntity || e instanceof BoryaEntity).isEmpty();
    }

    @Environment(value=EnvType.CLIENT)
    private record Прозрачно(VertexConsumer кисть, boolean можно) implements VertexConsumer
    {
        private int цвет(int a, int r, int g, int b) {
            int альфа = a * 120 / 255;
            return this.можно ? альфа << 24 | r << 16 | g << 8 | b : альфа << 24 | r << 16 | g * 2 / 5 << 8 | b * 2 / 5;
        }

        public VertexConsumer vertex(float x, float y, float z) {
            this.кисть.vertex(x, y, z);
            return this;
        }

        public VertexConsumer color(int red, int green, int blue, int alpha) {
            int ц = this.цвет(alpha, red, green, blue);
            this.кисть.color(ц >> 16 & 0xFF, ц >> 8 & 0xFF, ц & 0xFF, ц >>> 24);
            return this;
        }

        public VertexConsumer texture(float u, float v) {
            this.кисть.texture(u, v);
            return this;
        }

        public VertexConsumer overlay(int u, int v) {
            this.кисть.overlay(u, v);
            return this;
        }

        public VertexConsumer light(int u, int v) {
            this.кисть.light(u, v);
            return this;
        }

        public VertexConsumer normal(float x, float y, float z) {
            this.кисть.normal(x, y, z);
            return this;
        }

        public void vertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
            this.кисть.vertex(x, y, z, this.цвет(color >>> 24, color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF), u, v, overlay, light, normalX, normalY, normalZ);
        }
    }
}

