/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.home.BoryaBeds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockRenderView;

@Environment(value=EnvType.CLIENT)
public final class BedPawRenderer {
    private static final Identifier ЛАПКА = McFriend.id("textures/block/borya_paw.png");
    private static final float ПИКСЕЛЬ = 0.015625f;
    static final float ШИРЕ = 0.375f;
    static final float ДЛИНЕ = 0.328125f;
    static final float ОТ_ИЗГОЛОВЬЯ = 0.1015625f;
    static final float ВЫСОТА = 0.5665f;
    private static final double ВИДНО = 48.0;
    private static long[] кровати = new long[0];

    private BedPawRenderer() {
    }

    public static void accept(BoryaBeds пакет) {
        кровати = пакет.heads();
    }

    public static void forget() {
        кровати = new long[0];
    }

    static float[][] углы(Direction смотрит) {
        float кИзголовьюX = смотрит.getOffsetX();
        float кИзголовьюZ = смотрит.getOffsetZ();
        float поперёкX = -кИзголовьюZ;
        float поперёкZ = кИзголовьюX;
        float[][] текстура = new float[][]{{0.0f, 0.0f}, {1.0f, 0.0f}, {1.0f, 1.0f}, {0.0f, 1.0f}};
        float[][] углы = new float[4][];
        for (int i = 0; i < 4; ++i) {
            float поперёк = (текстура[i][0] - 0.5f) * 0.375f;
            float отИзголовья = 0.1015625f + текстура[i][1] * 0.328125f;
            float x = 0.5f + кИзголовьюX * (0.5f - отИзголовья) + поперёкX * поперёк;
            float z = 0.5f + кИзголовьюZ * (0.5f - отИзголовья) + поперёкZ * поперёк;
            углы[i] = new float[]{x, z, текстура[i][0], текстура[i][1]};
        }
        return углы;
    }

    public static void render(WorldRenderContext context) {
        if (кровати.length == 0) {
            return;
        }
        ClientWorld мир = context.world();
        VertexConsumerProvider буферы = context.consumers();
        if (мир == null || буферы == null) {
            return;
        }
        Vec3d камера = context.camera().getPos();
        MatrixStack стопка = context.matrixStack();
        VertexConsumer кисть = null;
        for (long к : кровати) {
            BlockState s;
            BlockPos где = BlockPos.fromLong((long)к);
            if (где.getSquaredDistance((Position)камера) > 2304.0 || !((s = мир.getBlockState(где)).getBlock() instanceof BedBlock) || s.get(BedBlock.PART) != BedPart.HEAD) continue;
            if (кисть == null) {
                кисть = буферы.getBuffer(RenderLayer.getEntityCutoutNoCull((Identifier)ЛАПКА));
            }
            int свет = WorldRenderer.getLightmapCoordinates((BlockRenderView)мир, (BlockPos)где);
            стопка.push();
            стопка.translate((double)где.getX() - камера.x, (double)где.getY() - камера.y, (double)где.getZ() - камера.z);
            MatrixStack.Entry поза = стопка.peek();
            for (float[] у : BedPawRenderer.углы((Direction)s.get(BedBlock.FACING))) {
                кисть.vertex(поза, у[0], 0.5665f, у[1]).color(255, 255, 255, 255).texture(у[2], у[3]).overlay(OverlayTexture.DEFAULT_UV).light(свет).normal(поза, 0.0f, 1.0f, 0.0f);
            }
            стопка.pop();
        }
    }
}

