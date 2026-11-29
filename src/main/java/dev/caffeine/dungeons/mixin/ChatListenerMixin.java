package dev.caffeine.dungeons.mixin;

import dev.caffeine.dungeons.pet.PetChatListener;
import dev.caffeine.dungeons.screen.PartyChatListener;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ChatListenerMixin {

    @Inject(method = "handleSystemChat", at = @At("HEAD"))
    private void onSystemChat(ClientboundSystemChatPacket packet, CallbackInfo ci) {
        String text = packet.content().getString();
        PartyChatListener.INSTANCE.onChatMessage(text);
        PetChatListener.INSTANCE.onChatMessage(text);
    }

    @Inject(method = "handlePlayerChat", at = @At("HEAD"))
    private void onPlayerChat(ClientboundPlayerChatPacket packet, CallbackInfo ci) {
        String text = "";
        try {
            java.lang.reflect.Field messageField = ClientboundPlayerChatPacket.class.getDeclaredField("message");
            messageField.setAccessible(true);
            Object messageObj = messageField.get(packet);
            if (messageObj != null) {
                text = messageObj.toString();
            }
        } catch (Exception e) {
            // Try alternative method
            try {
                java.lang.reflect.Method getMessage = ClientboundPlayerChatPacket.class.getDeclaredMethod("getMessage");
                getMessage.setAccessible(true);
                Object messageObj = getMessage.invoke(packet);
                if (messageObj != null) {
                    text = messageObj.toString();
                }
            } catch (Exception ignored) {}
        }
        PartyChatListener.INSTANCE.onChatMessage(text);
        PetChatListener.INSTANCE.onChatMessage(text);
    }
}