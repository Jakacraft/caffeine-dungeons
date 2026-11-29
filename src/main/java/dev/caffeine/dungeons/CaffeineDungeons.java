package dev.caffeine.dungeons;

import com.mojang.blaze3d.platform.InputConstants;
import dev.caffeine.dungeons.ability.AbilityDatabase;
import dev.caffeine.dungeons.ability.CooldownHudRenderer;
import dev.caffeine.dungeons.ability.CooldownTracker;
import dev.caffeine.dungeons.accessory.AccessoryDatabase;
import dev.caffeine.dungeons.accessory.AccessoryTracker;
import dev.caffeine.dungeons.buff.BoosterTablistReader;
import dev.caffeine.dungeons.buff.BuffDatabase;
import dev.caffeine.dungeons.buff.BuffHudRenderer;
import dev.caffeine.dungeons.buff.BuffTracker;
import dev.caffeine.dungeons.command.AdminCommandRegistry;
import dev.caffeine.dungeons.command.CommandRegistry;
import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.essence.EssenceDetector;
import dev.caffeine.dungeons.essence.EssenceHighlightRenderer;
import dev.caffeine.dungeons.hud.GuiEditManager;
import dev.caffeine.dungeons.pet.PetDatabase;
import dev.caffeine.dungeons.pet.PetDisplayHudRenderer;
import dev.caffeine.dungeons.pet.PetTracker;
import dev.caffeine.dungeons.pickup.PickupHudRenderer;
import dev.caffeine.dungeons.pickup.PickupTracker;
import dev.caffeine.dungeons.realtime.RealtimeClient;
import dev.caffeine.dungeons.realtime.RemoteCustomSoundHandler;
import dev.caffeine.dungeons.screen.PartyChatListener;
import dev.caffeine.dungeons.screen.PartyScreen;
import dev.caffeine.dungeons.Backend.BackendService;
import dev.caffeine.dungeons.skillxp.SkillXpHudRenderer;
import dev.caffeine.dungeons.skillxp.SkillXpTracker;
import dev.caffeine.dungeons.title.TitleDatabase;
import dev.caffeine.dungeons.title.TitleRegistry;
import dev.caffeine.dungeons.vitals.VitalsHudRenderer;
import dev.caffeine.dungeons.vitals.VitalsTracker;
import dev.caffeine.dungeons.tooltip.TooltipScreenshot;
import dev.caffeine.dungeons.tooltip.TooltipTracker;
import dev.caffeine.dungeons.util.DnsResolver;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.UUID;

@Environment(EnvType.CLIENT)
public class CaffeineDungeons implements ClientModInitializer {

    public static final String MOD_ID = "caffeine_dungeons";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static KeyMapping tooltipScreenshotKey;
    private static KeyMapping partyScreenKey;
    private static KeyMapping hudEditorKey;

    @Override
    @SuppressWarnings({"deprecation"})
    public void onInitializeClient() {
        DnsResolver.configureJvmDnsProperties();

        AdminCommandRegistry.register();
        RemoteCustomSoundHandler.init();

        tooltipScreenshotKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.caffeine_dungeons.tooltip_screenshot",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F7,
                KeyMapping.Category.MISC
        ));

        partyScreenKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.caffeine_dungeons.party_screen",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_P,
                KeyMapping.Category.MISC
        ));

        hudEditorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.caffeine_dungeons.open_hud_editor",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.START_CLIENT_TICK.register(client -> TooltipTracker.clear());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            while (tooltipScreenshotKey.consumeClick()) {
                TooltipScreenshot.capture();
            }
            while (partyScreenKey.consumeClick()) {
                PartyScreen screen = new PartyScreen();
                PartyChatListener.INSTANCE.setActiveScreen(screen);
                client.setScreen(screen);
                if (client.player != null) {
                    client.player.connection.sendCommand("party list");
                }
            }
            if (hudEditorKey.consumeClick()) {
                GuiEditManager.open();
            }

            if (CaffeineConfig.get().accessoryHud.enabled) {
                if (client.screen instanceof AbstractContainerScreen<?> screen) {
                    String title = screen.getTitle().getString()
                            .replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
                    if (title.contains("Accessory Bag")) {
                        AccessoryTracker.getInstance().tickInBag();
                        for (var slot : screen.getMenu().slots) {
                            ItemStack stack = slot.getItem();
                            if (!stack.isEmpty()) {
                                String name = stack.getHoverName().getString()
                                        .replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
                                if (!name.isBlank()) AccessoryTracker.getInstance().markFound(name);
                            }
                        }
                    } else {
                        AccessoryTracker.getInstance().tickOutOfBag();
                    }
                } else {
                    AccessoryTracker.getInstance().tickOutOfBag();
                }
            }

            if (CaffeineConfig.get().cooldownHud.enabled) CooldownTracker.INSTANCE.tick();
            if (CaffeineConfig.get().buffHud.enabled) {
                BuffTracker.getInstance().tick();
                BoosterTablistReader.tick();
            }
            if (CaffeineConfig.get().pickupHud.enabled) PickupTracker.INSTANCE.tick(client.player);
            if (CaffeineConfig.get().skillXpHud.enabled) SkillXpTracker.INSTANCE.tick();
            if (CaffeineConfig.get().vitalsHud.health.enabled || CaffeineConfig.get().vitalsHud.mana.enabled
                    || CaffeineConfig.get().vitalsHud.defense.enabled || CaffeineConfig.get().vitalsHud.speed.enabled) {
                VitalsTracker.INSTANCE.tick();
            }

            if (CaffeineConfig.get().petHud.enabled || CaffeineConfig.get().petDisplayHud.enabled) {
                if (client.screen instanceof AbstractContainerScreen<?> screen) {
                    String title = screen.getTitle().getString()
                            .replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
                    if (title.contains("Pets")) {
                        PetTracker.getInstance().tickInBag();
                        for (var slot : screen.getMenu().slots) {
                            ItemStack stack = slot.getItem();
                            if (!stack.isEmpty()) PetTracker.getInstance().scanSlot(stack);
                        }
                    } else {
                        PetTracker.getInstance().tickOutOfBag();
                    }
                } else {
                    PetTracker.getInstance().tickOutOfBag();
                }
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            if (CaffeineConfig.get().cooldownHud.enabled) CooldownHudRenderer.render(context);
            if (CaffeineConfig.get().buffHud.enabled) BuffHudRenderer.render(context);
            if (CaffeineConfig.get().pickupHud.enabled) PickupHudRenderer.render(context);
            if (CaffeineConfig.get().skillXpHud.enabled) SkillXpHudRenderer.render(context);
            VitalsHudRenderer.render(context);
            PetDisplayHudRenderer.render(context);
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (client.player != null) {
                UUID playerUuid = client.player.getUUID();
                BackendService.INSTANCE.registerLocalPlayer(client.player);
                if (CaffeineConfig.get().pickupHud.enabled) PickupTracker.INSTANCE.initializeBaseline(client.player);
                RealtimeClient.getInstance().connect(playerUuid);
            }
            if (CaffeineConfig.get().cooldownHud.enabled) AbilityDatabase.INSTANCE.fetch();
            if (CaffeineConfig.get().buffHud.enabled) BuffDatabase.getInstance().fetchAll();
            TitleDatabase.getInstance().fetch();
            TitleDatabase.getInstance().startActivePolling();
            if (CaffeineConfig.get().accessoryHud.enabled) AccessoryDatabase.getInstance().fetch();
            if (CaffeineConfig.get().petHud.enabled) PetDatabase.getInstance().fetch();
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            RealtimeClient.getInstance().disconnect();
            BackendService.INSTANCE.clearCache();
            CooldownTracker.INSTANCE.clear();
            BuffTracker.getInstance().clear();
            GuiEditManager.clear();
            TitleRegistry.getInstance().clear();
            TitleDatabase.getInstance().stopActivePolling();
            AccessoryTracker.getInstance().clear();
            PickupTracker.INSTANCE.clear();
            SkillXpTracker.INSTANCE.clear();
            VitalsTracker.INSTANCE.clear();
            PetTracker.getInstance().clear();
            EssenceDetector.clear();
        });

        try {
            WorldRenderEvents.BEFORE_TRANSLUCENT.register(this::onWorldRender);
        } catch (Exception e) {
            System.err.println("[CaffeineDungeons] Registration failed: " + e.getMessage());
            e.printStackTrace();
        }

        // Initialize config after client starts, then register commands
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            CaffeineConfig.init(configDir);
            CommandRegistry.register();
        });

        LOGGER.info("[CDM] Go get them dyes!");
    }

    private void onWorldRender(WorldRenderContext context) {
        if (CaffeineConfig.get().essenceHighlight.enabled && !EssenceDetector.getDetectedSkulls().isEmpty()) {
            try {
                System.out.println("[CaffeineDungeons] >>> Calling render, skulls: " + EssenceDetector.getDetectedSkulls().size());
                EssenceHighlightRenderer.render(context);
            } catch (Exception e) {
                System.err.println("[CaffeineDungeons] Context error: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    public static KeyMapping getTooltipScreenshotKey() {
        return tooltipScreenshotKey;
    }

    public static KeyMapping getPartyScreenKey() {
        return partyScreenKey;
    }
}