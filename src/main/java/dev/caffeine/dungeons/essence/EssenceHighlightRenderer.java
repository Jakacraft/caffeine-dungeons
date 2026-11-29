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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EssenceHighlightRenderer {

    private static final int ESSENCE_COLOR = 0xFF5C3A6E;
    private static final float HALF_SIZE = 0.4f;

    private static final float EDGE_THICKNESS = 0.02f;

    private static final RenderPipeline ESSENCE_BOX_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(
                            RenderPipelines.MATRICES_FOG_SNIPPET,
                            RenderPipelines.GLOBALS_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("dungeons", "essence_boxes"))
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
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

        ClientLevel level = Minecraft.getInstance().level;
        List<BlockPos> dead = null;
        if (level != null) {
            for (BlockPos pos : skulls.keySet()) {
                if (!(level.getBlockEntity(pos) instanceof SkullBlockEntity)) {
                    if (dead == null) dead = new ArrayList<>();
                    dead.add(pos);
                }
            }
        }
        if (dead != null) {
            for (BlockPos pos : dead) {
                EssenceDetector.forgetSkull(pos);
            }
        }

        long now = System.currentTimeMillis();
        for (BlockPos pos : skulls.keySet()) {
            if (dead != null && dead.contains(pos)) continue;
            EssenceDetector.touch(pos, now);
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

        for (int[] e : EDGES) {
            float[] a = c[e[0]];
            float[] b = c[e[1]];

            float minX = Math.min(a[0], b[0]) - t;
            float minY = Math.min(a[1], b[1]) - t;
            float minZ = Math.min(a[2], b[2]) - t;
            float maxX = Math.max(a[0], b[0]) + t;
            float maxY = Math.max(a[1], b[1]) + t;
            float maxZ = Math.max(a[2], b[2]) + t;

            addQuad(buffer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ);
            addQuad(buffer, pose, minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ);
            addQuad(buffer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ);
            addQuad(buffer, pose, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ);
            addQuad(buffer, pose, minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ, minX, minY, maxZ);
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
