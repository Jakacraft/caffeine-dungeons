package dev.caffeine.dungeons.ability;

import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.hud.GuiEditManager;
import dev.caffeine.dungeons.hud.HudPosition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.List;

public class CooldownHudRenderer {

    private static final int PANEL_W   = 130;
    private static final int ENTRY_H   = 30;
    private static final int ENTRY_GAP = 3;
    private static final int MARGIN    = 5;
    private static final int PAD       = 5;
    private static final int ACCENT_W  = 2;
    private static final int BAR_H     = 3;
    private static final long SLIDE_MS = 180;

    public static void render(GuiGraphics context) throws CloneNotSupportedException {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.screen != null) return;

        // Resolve HUD position — defaults to top-left
        HudPosition pos = CaffeineConfig.cooldownHudPos();
        pos.getX(MARGIN);
        pos.getY(MARGIN);

        // Which half of the screen the panel sits on — flips accent + layout
        boolean rightSide = pos.x > client.getWindow().getGuiScaledWidth() / 2;

        List<CooldownEntry> entries = CooldownTracker.INSTANCE.getEntries();

        // Always register so the editor can find this HUD even when empty
        int totalH = entries.isEmpty() ? 20
                : entries.size() * (ENTRY_H + ENTRY_GAP) - ENTRY_GAP + MARGIN * 2;
        GuiEditManager.register("Ability Cooldowns", pos, PANEL_W + MARGIN * 2, totalH);

        if (entries.isEmpty()) return;

        Font tr = client.font;
        long now = System.currentTimeMillis();

        Matrix3x2fStack matrices = context.pose();
        matrices.pushMatrix();
        matrices.translate(pos.x, pos.y);
        matrices.scale(pos.scale, pos.scale);

        if (CaffeineConfig.cooldownHudStyle().equalsIgnoreCase("TEXT")) {
            renderText(context, entries, tr);
        } else {
            renderPanels(context, entries, tr, now, rightSide);
        }

        matrices.clone();
    }

    private static void renderPanels(GuiGraphics context, List<CooldownEntry> entries,
                                     Font tr, long now, boolean rightSide) {
        for (int i = 0; i < entries.size(); i++) {
            CooldownEntry entry = entries.get(i);
            float alpha = entry.getFadeAlpha();
            if (alpha <= 0f) continue;

            // Slide-in from the edge nearest the panel's actual screen side
            float slideProgress = Math.min(1f, (now - entry.getStartTime()) / (float) SLIDE_MS);
            float easedSlide = 1f - (1f - slideProgress) * (1f - slideProgress);
            int slideDir = rightSide ? 1 : -1;
            int xOff = (int) ((1f - easedSlide) * slideDir * (PANEL_W + MARGIN + 4));

            int px = MARGIN + xOff;
            int py = MARGIN + i * (ENTRY_H + ENTRY_GAP);

            int a         = (int)(alpha * 255) & 0xFF;
            int abilColor = entry.color & 0x00FFFFFF;

            // Background panel
            int bgA = (int)(alpha * 0xA0) & 0xFF;
            context.fill(px, py, px + PANEL_W, py + ENTRY_H, (bgA << 24) | 0x000000);

            // Accent strip — left edge normally, right edge when mirrored
            if (rightSide) {
                context.fill(px + PANEL_W - ACCENT_W, py, px + PANEL_W, py + ENTRY_H, (a << 24) | abilColor);
            } else {
                context.fill(px, py, px + ACCENT_W, py + ENTRY_H, (a << 24) | abilColor);
            }

            // Ability name — padding shifts away from whichever side has the accent
            int textX = rightSide ? px + PAD : px + ACCENT_W + PAD;
            int textY = py + PAD;
            context.drawString(tr,
                    Component.literal(entry.abilityName),
                    textX, textY,
                    (a << 24) | 0xFFFFFF);

            // Timer — right-aligned, shifted left when accent is on the right
            float remaining = entry.getRemainingSeconds();
            String timerStr = remaining > 0.05f
                    ? String.format("%.1fs", remaining)
                    : "\u2713";
            int timerColor = remaining > 0.05f
                    ? (a << 24) | abilColor
                    : (a << 24) | 0x55FF55;
            int timerW = tr.width(timerStr);
            int timerX = rightSide
                    ? px + PANEL_W - ACCENT_W - timerW - PAD
                    : px + PANEL_W - timerW - PAD;
            context.drawString(tr,
                    Component.literal(timerStr),
                    timerX, textY,
                    timerColor);

            // Progress bar track
            int barX = textX;
            int barY = py + ENTRY_H - BAR_H - PAD + 2;
            int barW = PANEL_W - (ACCENT_W + PAD) - PAD;
            int trackA = (int)(alpha * 0x35) & 0xFF;
            context.fill(barX, barY, barX + barW, barY + BAR_H, (trackA << 24) | 0xFFFFFF);

            // Progress bar fill — pulses on activation
            int fillW = (int)(entry.getProgress() * barW);
            if (fillW > 0) {
                long age = now - entry.getStartTime();
                float pulse = age < 300
                        ? 0.5f + 0.5f * (float) Math.cos(age / 300.0 * Math.PI)
                        : 0f;
                int pulseAdd = (int)(pulse * 80);
                int fr = Math.min(255, ((abilColor >> 16) & 0xFF) + pulseAdd);
                int fg = Math.min(255, ((abilColor >> 8)  & 0xFF) + pulseAdd);
                int fb = Math.min(255, ((abilColor)       & 0xFF) + pulseAdd);
                context.fill(barX, barY, barX + fillW, barY + BAR_H,
                        (a << 24) | (fr << 16) | (fg << 8) | fb);
            }
        }
    }

    private static void renderText(GuiGraphics context, List<CooldownEntry> entries,
                                   Font tr) {
        int y = MARGIN;
        for (CooldownEntry entry : entries) {
            float alpha = entry.getFadeAlpha();
            if (alpha <= 0f) continue;
            int a = (int)(alpha * 255) & 0xFF;
            float remaining = entry.getRemainingSeconds();
            String line = remaining > 0.05f
                    ? String.format("%s \u00a77%.1fs", entry.abilityName, remaining)
                    : entry.abilityName + " \u00a7a\u2713";
            context.drawString(tr,
                    Component.literal(line),
                    MARGIN, y,
                    (a << 24) | (entry.color & 0x00FFFFFF));
            y += tr.lineHeight + 2;
        }
    }
}