package dev.caffeine.dungeons.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.caffeine.dungeons.title.ChromaUtil;
import dev.caffeine.dungeons.title.TitleEntry;
import dev.caffeine.dungeons.title.TitleRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class PlayerEntityRendererMixin {

    private static final float LABEL_LINE_HEIGHT = 9.0F * 1.15F * 0.025F;
    private static final float SMALL_MODEL_SCALE = 0.5F;
    private static final String SMALL_MODEL_PLAYER = "Jakacraft";

    @Inject(method = "submitNameTag", at = @At("TAIL"))
    private void renderTitle(AvatarRenderState state, PoseStack poseStack,
                             SubmitNodeCollector collector, CameraRenderState cameraState,
                             CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!(mc.level.getEntity(state.id) instanceof Player player)) return;

        TitleEntry entry = TitleRegistry.getInstance().getActiveTitle(player.getUUID());
        if (entry == null) return;

        int rgb = entry.isChroma()
                ? ChromaUtil.getColor(player.getUUID())
                : parseHex(entry.colorHex()) & 0x00FFFFFF;
        Component titleText = Component.literal(entry.titleText()).withColor(rgb);

        int lines = state.scoreText != null ? 2 : 1;
        poseStack.pushPose();
        poseStack.translate(0.0F, LABEL_LINE_HEIGHT * lines, 0.0F);
        collector.submitNameTag(poseStack, state.nameTagAttachment, 0, titleText,
                !state.isDiscrete, state.lightCoords, state.distanceToCameraSq, cameraState);
        poseStack.popPose();
    }
    
    @Inject(method = "scale", at = @At("HEAD"))
    private void shrinkSmallPlayerModel(AvatarRenderState state, PoseStack poseStack, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!(mc.level.getEntity(state.id) instanceof Player player)) return;

        if (SMALL_MODEL_PLAYER.equals(player.getGameProfile().name())) {
            poseStack.scale(SMALL_MODEL_SCALE, SMALL_MODEL_SCALE, SMALL_MODEL_SCALE);
            if (state.nameTagAttachment != null) {
                state.nameTagAttachment = state.nameTagAttachment.scale(SMALL_MODEL_SCALE);
            }
        }
    }

    private static int parseHex(String hex) {
        try {
            String h = hex.startsWith("#") ? hex.substring(1) : hex;
            return Integer.parseUnsignedInt(h, 16);
        } catch (NumberFormatException e) {
            return 0xFFFFFF;
        }
    }
}
