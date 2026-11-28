package dev.caffeine.dungeons.command;

import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.config.ConfigScreen;
import dev.caffeine.dungeons.hud.GuiEditManager;
import dev.caffeine.dungeons.screen.PartyChatListener;
import dev.caffeine.dungeons.screen.PartyScreen;
import dev.caffeine.dungeons.screen.TitleScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Constructor;

public final class CommandRegistry {

    private CommandRegistry() {}

    @SuppressWarnings({"deprecation", "removal"})
    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(
                        ClientCommandManager.literal("cdm")
                                .then(ClientCommandManager.literal("config")
                                        .executes(context -> {
                                            Minecraft.getInstance().execute(() -> {
                                                Minecraft.getInstance().setScreen(
                                                        new ConfigScreen(Minecraft.getInstance().screen)
                                                );
                                            });
                                            return 1;
                                        })
                                )
                                .then(ClientCommandManager.literal("party")
                                        .executes(ctx -> {
                                            PartyScreen screen = new PartyScreen();
                                            PartyChatListener.INSTANCE.setActiveScreen(screen);
                                            Minecraft.getInstance().setScreen(screen);
                                            if (Minecraft.getInstance().player != null) {
                                                Minecraft.getInstance().player.connection.sendCommand("partylist");
                                            }
                                            return 1;
                                        }))
                                .then(ClientCommandManager.literal("gui")
                                        .executes(ctx -> {
                                            Minecraft.getInstance().execute(GuiEditManager::open);
                                            return 1;
                                        }))
                                .then(ClientCommandManager.literal("titles")
                                        .executes(ctx -> {
                                            Minecraft.getInstance().execute(() ->
                                                    Minecraft.getInstance().setScreen(new TitleScreen())
                                            );
                                            return 1;
                                        }))
                )
        );
    }
}