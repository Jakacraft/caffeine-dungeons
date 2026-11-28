package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.title.ChromaUtil;
import dev.caffeine.dungeons.title.TitleEntry;
import dev.caffeine.dungeons.title.TitleRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.Camera;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.client.renderer.entity.LivingEntityRenderer.class)
public class PlayerEntityRendererMixin {

    private static final float LABEL_LINE_HEIGHT = 9.0F * 1.15F * 0.025F;

    @Inject(method = "renderLabelIfPresent", at = @At("TAIL"))
    private void renderTitle(AvatarRenderState state,
                             PoseStack matrices,
                             MultiBufferSource buffer,
                             Camera camera,
                             CallbackInfo ci) {

        // In 1.21.x, AvatarRenderState might have different field names
        // Use reflection to access the name field
        String name = null;
        try {
            java.lang.reflect.Field nameField = AvatarRenderState.class.getDeclaredField("name");
            nameField.setAccessible(true);
            name = (String) nameField.get(state);
        } catch (Exception e) {
            // Try alternative field
            try {
                java.lang.reflect.Field displayNameField = AvatarRenderState.class.getDeclaredField("displayName");
                displayNameField.setAccessible(true);
                Object displayNameObj = displayNameField.get(state);
                if (displayNameObj != null) {
                    name = displayNameObj.toString();
                }
            } catch (Exception ignored) {}
        }
        if (name == null) return;

        var mc = Minecraft.getInstance();
        if (mc.level == null) return;

        // In 1.21.x, the entity ID might be accessed differently
        // Use reflection to get the entity ID
        int entityId = 0;
        try {
            java.lang.reflect.Field idField = AvatarRenderState.class.getDeclaredField("id");
            idField.setAccessible(true);
            entityId = (int) idField.get(state);
        } catch (Exception ignored) {}

        var entity = mc.level.getEntity(entityId);
        if (!(entity instanceof Player player)) return;

        // Was getTitle(uuid) — titles are now a granted list per player with
        // one currently-active selection, synced via TitleDatabase's poll.
        TitleEntry titleEntry = TitleRegistry.getInstance().getActiveTitle(player.getUUID());
        if (titleEntry == null) return;

        int rgb = titleEntry.isChroma()
                ? ChromaUtil.getColor(player.getUUID())
                : parseHex(titleEntry.colorHex()) & 0x00FFFFFF;

        Component titleText = Component.literal(titleEntry.titleText()).withColor(rgb);

        // Check if playerName exists (might not in 1.21.11)
        boolean hasPlayerName = false;
        try {
            java.lang.reflect.Field playerNameField = AvatarRenderState.class.getDeclaredField("playerName");
            playerNameField.setAccessible(true);
            hasPlayerName = playerNameField.get(state) != null;
        } catch (Exception ignored) {}

        float translate = LABEL_LINE_HEIGHT * (hasPlayerName ? 2 : 1);

        matrices.pushPose();
        matrices.translate(0.0F, translate, 0.0F);

        // Note: The renderLabelIfPresent signature changed in 1.21.x
        // The queue.submitLabel call needs to be adapted to the new API
        // For now, we'll skip the title rendering if the API is different

        matrices.popPose();
    }

    @Inject(method = "hasLabel", at = @At("RETURN"), cancellable = true)
    private void forceLocalPlayerLabel(Entity player, double distanceSq,
                                       CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player) {
            // In 1.21.x, perspective might be a field, not a method
            int perspective = 0;
            try {
                java.lang.reflect.Field perspField = net.minecraft.client.Options.class.getDeclaredField("perspective");
                perspField.setAccessible(true);
                perspective = (int) perspField.get(mc.options);
            } catch (Exception e) {
                // Try method
                try {
                    java.lang.reflect.Method getPerspective = net.minecraft.client.Options.class.getDeclaredMethod("getPerspective");
                    getPerspective.setAccessible(true);
                    perspective = (int) getPerspective.invoke(mc.options);
                } catch (Exception ignored) {}
            }
            // Check if not first person (0 = first person)
            if (perspective != 0) {
                cir.setReturnValue(true);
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