package dev.caffeine.dungeons.essence;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.caffeine.dungeons.config.CaffeineConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

public class EssenceHighlightRenderer {

    private static final int ESSENCE_COLOR = 0xFF5C3A6E;
    private static final float HALF_SIZE = 0.4f;

    /** Half-thickness of each edge bar. Bar cross-section is 2x this. */
    private static final float EDGE_THICKNESS = 0.02f;

    /**
     * Solid position_color pipeline (same family as vanilla DEBUG_FILLED_BOX),
     * with depth testing disabled so the boxes draw through walls.
     *
     * Why not lines anymore: rendertype_lines expands each segment into a
     * camera-facing quad in the vertex shader; segments pointing at the
     * camera collapse to zero width and segments crossing the near plane
     * tear — so the wireframe vanished from certain angles. Real geometry
     * (thin boxes) is angle-independent.
     */
    private static final RenderPipeline ESSENCE_BOX_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(
                            RenderPipelines.MATRICES_FOG_SNIPPET,   // matrices + fog uniforms
                            RenderPipelines.GLOBALS_SNIPPET)        // shared globals uniform
                    .withLocation(Identifier.fromNamespaceAndPath("dungeons", "essence_boxes"))
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST) // <- the whole point
                    .withCull(false) // show bars from inside the cube too
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .build());

    private static final RenderType ESSENCE_BOX_TYPE = RenderType.create(
            "essence_boxes_no_depth",
            RenderSetup.builder(ESSENCE_BOX_PIPELINE)
                    .createRenderSetup());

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

        Vec3 cameraPos = context.worldState().cameraRenderState.pos;

        matrices.pushPose();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        PoseStack.Pose pose = matrices.last();
        VertexConsumer buffer = consumers.getBuffer(ESSENCE_BOX_TYPE);

        for (BlockPos pos : skulls.keySet()) {
            renderWireframeCube(buffer, pose, pos);
        }

        matrices.popPose();
    }

    public static void close() {}

    private static void renderWireframeCube(VertexConsumer buffer, PoseStack.Pose pose, BlockPos blockPos) {
        float x = blockPos.getX() + 0.5f;
        float y = blockPos.getY() + 0.4f;
        float z = blockPos.getZ() + 0.5f;
        float h = HALF_SIZE;
        float t = EDGE_THICKNESS;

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

        // Each edge of an axis-aligned cube is axis-aligned, so a thin box
        // around it is trivial: pad both endpoints by t on every axis. The
        // padding also makes bars overlap at corners, so joints look solid.
        for (int[] e : EDGES) {
            float[] a = c[e[0]];
            float[] b = c[e[1]];

            float minX = Math.min(a[0], b[0]) - t;
            float minY = Math.min(a[1], b[1]) - t;
            float minZ = Math.min(a[2], b[2]) - t;
            float maxX = Math.max(a[0], b[0]) + t;
            float maxY = Math.max(a[1], b[1]) + t;
            float maxZ = Math.max(a[2], b[2]) + t;

            // 6 faces of the bar; culling is off, so winding is irrelevant.
            // bottom (-Y)
            addQuad(buffer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ);
            // top (+Y)
            addQuad(buffer, pose, minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ);
            // north (-Z)
            addQuad(buffer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ);
            // south (+Z)
            addQuad(buffer, pose, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ);
            // west (-X)
            addQuad(buffer, pose, minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ, minX, minY, maxZ);
            // east (+X)
            addQuad(buffer, pose, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ);
        }
    }

    private static void addQuad(VertexConsumer buffer, PoseStack.Pose pose,
                                float x0, float y0, float z0,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                float x3, float y3, float z3) {
        buffer.addVertex(pose, x0, y0, z0).setColor(ESSENCE_COLOR);
        buffer.addVertex(pose, x1, y1, z1).setColor(ESSENCE_COLOR);
        buffer.addVertex(pose, x2, y2, z2).setColor(ESSENCE_COLOR);
        buffer.addVertex(pose, x3, y3, z3).setColor(ESSENCE_COLOR);
    }
}
