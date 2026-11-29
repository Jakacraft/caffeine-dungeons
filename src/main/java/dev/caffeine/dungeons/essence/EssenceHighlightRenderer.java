package dev.caffeine.dungeons.essence;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.caffeine.dungeons.config.CaffeineConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

public class EssenceHighlightRenderer {

    private static final int ESSENCE_COLOR = 0xFF5C3A6E;
    private static final float HALF_SIZE = 0.3f;
    private static final float LINE_WIDTH = 2.0f;

    private static final int[][] EDGES = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0},
            {4, 5}, {5, 6}, {6, 7}, {7, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

    public static void render(WorldRenderContext context) {
        if (!CaffeineConfig.get().essenceHighlight.enabled) return;

        EssenceDetector.cleanupOldSkulls();
        Map<BlockPos, Long> skulls = EssenceDetector.getDetectedSkulls();
        if (skulls.isEmpty()) return;

        PoseStack matrices = context.matrices();
        MultiBufferSource consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        Vec3 cameraPos = context.worldState().cameraRenderState.pos;

        matrices.pushPose();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        PoseStack.Pose pose = matrices.last();
        VertexConsumer buffer = consumers.getBuffer(RenderTypes.lines());

        for (BlockPos pos : skulls.keySet()) {
            renderWireframeCube(buffer, pose, pos);
        }

        matrices.popPose();
    }

    public static void close() {}

    private static void renderWireframeCube(VertexConsumer buffer, PoseStack.Pose pose, BlockPos blockPos) {
        float x = blockPos.getX() + 0.5f;
        float y = blockPos.getY() + 0.5f;
        float z = blockPos.getZ() + 0.5f;
        float h = HALF_SIZE;

        float[][] c = {
                {x - h, y - h, z - h},
                {x + h, y - h, z - h},
                {x + h, y + h, z - h},
                {x - h, y + h, z - h},
                {x - h, y - h, z + h},
                {x + h, y - h, z + h},
                {x + h, y + h, z + h},
                {x - h, y + h, z + h},
        };

        for (int[] e : EDGES) {
            float[] a = c[e[0]];
            float[] b = c[e[1]];

            float nx = b[0] - a[0];
            float ny = b[1] - a[1];
            float nz = b[2] - a[2];
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            nx /= len;
            ny /= len;
            nz /= len;

            buffer.addVertex(pose, a[0], a[1], a[2])
                    .setColor(ESSENCE_COLOR)
                    .setNormal(pose, nx, ny, nz)
                    .setLineWidth(LINE_WIDTH);
            buffer.addVertex(pose, b[0], b[1], b[2])
                    .setColor(ESSENCE_COLOR)
                    .setNormal(pose, nx, ny, nz)
                    .setLineWidth(LINE_WIDTH);
        }
    }
}