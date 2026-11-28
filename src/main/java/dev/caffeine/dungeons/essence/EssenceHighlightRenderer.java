package dev.caffeine.dungeons.essence;

import dev.caffeine.dungeons.config.CaffeineConfig;
import net.minecraft.client.renderer.RenderPipelines;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;

import org.joml.Matrix4f;

import java.util.Map;

/**
 * Handles ESP-style wireframe rendering for essence skulls.
 * Detection logic moved to EssenceDetector - this class only handles rendering.
 * Following the Fabric wiki waypoint example exactly with direct imports (Yarn mappings).
 * Uses the existing RenderType.LINES which already has NO_DEPTH_TEST for through-walls rendering.
 * Uses VertexConsumer from context.consumers() which is automatically drawn.
 */
public class EssenceHighlightRenderer {

    // Blackberry purple color (0xFF5C3A6E)
    private static final float[] ESSENCE_COLOR = {0x5C/255f, 0x3A/255f, 0x6E/255f, 1.0f};

    /**
     * Render essence skull wireframes - called from WorldRenderEvents.BEFORE_TRANSLUCENT
     * Following the Fabric wiki waypoint pattern exactly.
     * Uses context.consumers().getBuffer(RenderType.LINES) which is automatically drawn.
     */
    public static void render(WorldRenderContext context) {
        if (!CaffeineConfig.get().essenceHighlight.enabled) {
            return;
        }

        // Cleanup old detections
        EssenceDetector.cleanupOldSkulls();
        Map<net.minecraft.core.BlockPos, Long> skulls = EssenceDetector.getDetectedSkulls();
        if (skulls.isEmpty()) return;

        net.minecraft.client.gui.GuiGraphics matrices = context.matrices();
        // worldState() returns WorldRenderState, cameraRenderState is a field
        Camera camera;
        try {
            Object worldState = context.worldState();
            java.lang.reflect.Field cameraField = worldState.getClass().getDeclaredField("cameraRenderState");
            cameraField.setAccessible(true);
            camera = (Camera) cameraField.get(worldState);
        } catch (Exception e) {
            System.err.println("[EssenceHighlightRenderer] Failed to get cameraRenderState: " + e.getMessage());
            e.printStackTrace();
            return;
        }
        MultiBufferSource consumers = context.consumers();

        // Get camera position from Camera (wiki uses cameraRenderState.pos)
        Vec3 cameraPos;
        try {
            System.out.println("[EssenceHighlightRenderer] Camera class: " + camera.getClass().getName());

            java.lang.reflect.Field posField = null;
            String[] fieldNames = {"entityPos", "field_63078", "pos", "cameraPos", "position"};
            for (String fieldName : fieldNames) {
                try {
                    posField = Camera.class.getDeclaredField(fieldName);
                    System.out.println("[EssenceHighlightRenderer] Found position field: " + fieldName);
                    break;
                } catch (NoSuchFieldException ignored) {}
            }

            if (posField == null) {
                // Dump all fields for debugging
                System.err.println("[EssenceHighlightRenderer] No known position field found. Available fields:");
                for (java.lang.reflect.Field f : Camera.class.getDeclaredFields()) {
                    System.err.println("  " + f.getName() + " (" + f.getType().getName() + ")");
                }
                return;
            }

            posField.setAccessible(true);
            Object posObj = posField.get(camera);
            System.out.println("[EssenceHighlightRenderer] Got position object: " + posObj + " class: " + (posObj != null ? posObj.getClass().getName() : "null"));
            cameraPos = (Vec3) posObj;
        } catch (Exception e) {
            System.err.println("[EssenceHighlightRenderer] Failed to get camera position: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        // Translate to camera-relative coordinates (exactly like wiki)
        matrices.pose().push();
        matrices.pose().translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        // Get vertex consumer for LINES layer (which has NO_DEPTH_TEST for through-walls rendering)
        VertexConsumer vertexConsumer = consumers.getBuffer(RenderPipelines.LINES);

        // Render wireframe cube at each essence skull position (world coordinates)
        Matrix4f matrix = matrices.pose().last().pose();
        for (net.minecraft.core.BlockPos pos : skulls.keySet()) {
            renderWireframeCube(vertexConsumer, matrix, pos);
        }

        matrices.pose().pop();
        // No draw call needed - buffer is automatically drawn by the render system
    }

    /**
     * Cleanup GPU resources (no-op with new pattern, kept for compatibility).
     */
    public static void close() {
        System.out.println("[EssenceHighlightRenderer] Closed render resources");
    }

    /**
     * Render a wireframe cube (12 edges) at the given position.
     * Position is in world coordinates.
     */
    private static void renderWireframeCube(VertexConsumer vertexConsumer, Matrix4f matrix, net.minecraft.core.BlockPos pos) {
        float x = pos.getX() + 0.5f;
        float y = pos.getY() + 0.5f;
        float z = pos.getZ() + 0.5f;
        float halfSize = 0.3f; // 0.6 total size

        // 8 corners of the cube
        float[][] corners = {
            {x - halfSize, y - halfSize, z - halfSize}, // 0: bottom-left-back
            {x + halfSize, y - halfSize, z - halfSize}, // 1: bottom-right-back
            {x + halfSize, y + halfSize, z - halfSize}, // 2: top-right-back
            {x - halfSize, y + halfSize, z - halfSize}, // 3: top-left-back
            {x - halfSize, y - halfSize, z + halfSize}, // 4: bottom-left-front
            {x + halfSize, y - halfSize, z + halfSize}, // 5: bottom-right-front
            {x + halfSize, y + halfSize, z + halfSize}, // 6: top-right-front
            {x - halfSize, y + halfSize, z + halfSize}, // 7: top-left-front
        };

        // 12 edges (24 vertices for LINES)
        int[][] edges = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0}, // back face
            {4, 5}, {5, 6}, {6, 7}, {7, 4}, // front face
            {0, 4}, {1, 5}, {2, 6}, {3, 7}  // connecting edges
        };

        // Convert float color to int ARGB
        int r = (int)(ESSENCE_COLOR[0] * 255);
        int g = (int)(ESSENCE_COLOR[1] * 255);
        int b = (int)(ESSENCE_COLOR[2] * 255);
        int a = (int)(ESSENCE_COLOR[3] * 255);
        int argb = (a << 24) | (r << 16) | (g << 8) | b;

        for (int[] edge : edges) {
            float[] c1 = corners[edge[0]];
            float[] c2 = corners[edge[1]];

            // Add first vertex
            vertexConsumer.vertex(matrix, c1[0], c1[1], c1[2]).color(argb);

            // Add second vertex
            vertexConsumer.vertex(matrix, c2[0], c2[1], c2[2]).color(argb);
        }
    }
}