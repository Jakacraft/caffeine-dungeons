package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.essence.EssenceDetector;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.blockentity.state.SkullBlockRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

// Target the modern SkullBlockRenderer with render state
@Mixin(net.minecraft.client.renderer.blockentity.SkullBlockRenderer.class)
public class PlayerHeadBlockEntityRendererMixin {

    @Unique
    private static java.lang.reflect.Field profileField = null;

    // 1. Detect essence skulls when rendering SkullBlockEntity (block entity version)
    // In 1.21.x, the method signature is: render(SkullBlockRenderState, PoseStack, MultiBufferSource, int, int)
    @Inject(
        method = "render",
        at = @At("HEAD")
    )
    private void onRenderSkullEntityStart(SkullBlockRenderState state, PoseStack matrices, MultiBufferSource buffer, int packedLight, int packedOverlay,
                                           CallbackInfo ci) {
        if (!CaffeineConfig.get().essenceHighlight.enabled) return;

        // Get the block entity from the render state using reflection
        try {
            // SkullBlockRenderState has a field for the block entity or we can get position directly
            java.lang.reflect.Field blockEntityField = SkullBlockRenderState.class.getDeclaredField("blockEntity");
            blockEntityField.setAccessible(true);
            SkullBlockEntity blockEntity = (SkullBlockEntity) blockEntityField.get(state);

            if (blockEntity != null) {
                net.minecraft.core.BlockPos pos = blockEntity.getBlockPos();
                boolean isEssence = EssenceDetector.checkAndTrackEssenceSkull(blockEntity, pos);
                if (isEssence) {
                    System.out.println("[EssenceHighlightMixin] Essence skull detected at " + pos);
                }
            }
        } catch (Exception e) {
            // Ignore reflection errors
        }
    }
}