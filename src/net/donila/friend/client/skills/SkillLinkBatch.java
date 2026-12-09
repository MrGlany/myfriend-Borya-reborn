package net.donila.friend.client.skills;

import java.util.function.Consumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

/** Batch the skill graph's pixels in their original order, without a draw call per pixel. */
final class SkillLinkBatch {
    private final Matrix4f matrix;
    private final VertexConsumer vertices;

    private SkillLinkBatch(DrawContext context) {
        matrix = context.getMatrices().peek().getPositionMatrix();
        vertices = context.getVertexConsumers().getBuffer(RenderLayer.getGui());
    }

    static void draw(DrawContext context, Consumer<SkillLinkBatch> action) {
        context.draw();
        try {
            action.accept(new SkillLinkBatch(context));
        } finally {
            context.draw();
        }
    }

    void fill(int x1, int y1, int x2, int y2, int color) {
        int left = Math.min(x1, x2), right = Math.max(x1, x2);
        int top = Math.min(y1, y2), bottom = Math.max(y1, y2);
        vertices.vertex(matrix, right, bottom, 0).color(color);
        vertices.vertex(matrix, right, top, 0).color(color);
        vertices.vertex(matrix, left, top, 0).color(color);
        vertices.vertex(matrix, left, bottom, 0).color(color);
    }
}
