package dev.caffeine.dungeons.pet;

import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.hud.GuiEditManager;
import dev.caffeine.dungeons.hud.HudPosition;
import dev.caffeine.dungeons.title.ChromaUtil;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.UUID;

public class PetDisplayHudRenderer {

    private static final String LABEL = "Current Pet";

    private static final int MIN_W = 90;
    private static final int MIN_H = 20;
    private static final int PADDING   = 4;
    private static final int ICON_SIZE = 16;
    private static final int GAP       = 4;
    private static final int LINE_H    = 9;

    private static final int RING_OUTER_RADIUS = 12;
    private static final int RING_THICKNESS = 2;
    private static final int RING_INNER_RADIUS = RING_OUTER_RADIUS - RING_THICKNESS;
    private static final int RING_MARGIN = RING_OUTER_RADIUS - (ICON_SIZE / 2) + 2;
    private static final int RING_TRACK_COLOR = 0x40FFFFFF;

    private static final int PANEL_BG   = 0xC0101010;
    private static final int LEVEL_COL  = 0xFFAAAAAA;
    private static final UUID CHROMA_PHASE_FALLBACK = new UUID(0L, 0L);

    public static void render(DrawContext context) {
        CaffeineConfig config = AutoConfig.getConfigHolder(CaffeineConfig.class).getConfig();
        if (!config.petDisplayHud.enabled) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr    = mc.textRenderer;
        HudPosition pos    = config.petDisplayHud.pos;

        int screenW = mc.getWindow().getScaledWidth();
        pos.getX(screenW / 2 - MIN_W / 2);
        pos.getY(4);

        PetTracker.SelectedPet sel = PetTracker.getInstance().getSelected();

        if (sel == null) {
            GuiEditManager.register(LABEL, pos, MIN_W, MIN_H);
            return;
        }

        PetEntry master = PetDatabase.getInstance().getById(sel.id());
        String displayName = master != null ? master.name() : sel.id();

        boolean showRing = config.petDisplayHud.style == CaffeineConfig.PetDisplayHudStyle.PANELS
                && config.petDisplayHud.showXpRing;

        if (config.petDisplayHud.style == CaffeineConfig.PetDisplayHudStyle.TEXT) {
            renderText(context, tr, mc, sel, displayName);
            return;
        }

        int iconAreaSize = showRing ? (ICON_SIZE + RING_MARGIN * 2) : ICON_SIZE;
        int iconOffset   = showRing ? RING_MARGIN : 0;

        String levelText = "Lvl. " + sel.level();
        int textW  = Math.max(tr.getWidth(displayName), tr.getWidth(levelText));
        int panelW = PADDING * 2 + iconAreaSize + GAP + textW;
        int panelH = Math.max(PADDING * 2 + iconAreaSize, PADDING * 2 + LINE_H * 2);

        GuiEditManager.register(LABEL, pos, panelW, panelH);

        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(pos.x, pos.y);
        matrices.scale(pos.scale, pos.scale);

        context.fill(0, 0, panelW, panelH, PANEL_BG);

        int iconAreaY = (panelH - iconAreaSize) / 2;
        int iconX = PADDING + iconOffset;
        int iconY = iconAreaY + iconOffset;

        if (showRing) {
            int cx = PADDING + iconAreaSize / 2;
            int cy = iconAreaY + iconAreaSize / 2;
            drawProgressRing(context, cx, cy, sel.rarity().argb(), sel.progressPercent());
        }

        context.drawItem(sel.iconStack(), iconX, iconY);

        int textX = PADDING + iconAreaSize + GAP;
        int textBlockY = (panelH - LINE_H * 2) / 2;
        context.drawTextWithShadow(tr, displayName, textX, textBlockY, sel.rarity().argb());

        int levelColor = sel.level() >= sel.maxLevel()
                ? ChromaUtil.getColor(mc.player != null ? mc.player.getUuid() : CHROMA_PHASE_FALLBACK)
                : LEVEL_COL;
        context.drawTextWithShadow(tr, levelText, textX, textBlockY + LINE_H, levelColor);

        matrices.popMatrix();
    }

    private static void renderText(DrawContext context, TextRenderer tr, MinecraftClient mc,
                                   PetTracker.SelectedPet sel, String displayName) {
        int panelW = ICON_SIZE + GAP + Math.max(tr.getWidth(displayName), 60);
        int panelH = Math.max(ICON_SIZE, LINE_H * 2);

        CaffeineConfig config = AutoConfig.getConfigHolder(CaffeineConfig.class).getConfig();
        HudPosition pos = config.petDisplayHud.pos;

        GuiEditManager.register(LABEL, pos, panelW, panelH);

        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(pos.x, pos.y);
        matrices.scale(pos.scale, pos.scale);

        int iconY = (panelH - ICON_SIZE) / 2;
        context.drawItem(sel.iconStack(), 0, iconY);

        int textX = ICON_SIZE + GAP;
        int textBlockY = (panelH - LINE_H * 2) / 2;
        context.drawTextWithShadow(tr, displayName, textX, textBlockY, sel.rarity().argb());

        String levelText = "Lvl. " + sel.level() + " (" + sel.progressPercent() + "%)";
        int levelColor = sel.level() >= sel.maxLevel()
                ? ChromaUtil.getColor(mc.player != null ? mc.player.getUuid() : CHROMA_PHASE_FALLBACK)
                : LEVEL_COL;
        context.drawTextWithShadow(tr, levelText, textX, textBlockY + LINE_H, levelColor);

        matrices.popMatrix();
    }

    private static void drawProgressRing(DrawContext context, int cx, int cy, int color, int percent) {
        drawRingArc(context, cx, cy, 2 * Math.PI, RING_TRACK_COLOR);

        double progressAngle = 2 * Math.PI * (Math.max(0, Math.min(100, percent)) / 100.0);
        if (progressAngle > 0) {
            drawRingArc(context, cx, cy, progressAngle, color);
        }
    }

    private static void drawRingArc(DrawContext context, int cx, int cy, double maxAngle, int color) {
        for (int y = -RING_OUTER_RADIUS; y <= RING_OUTER_RADIUS; y++) {
            int runStart = Integer.MIN_VALUE;
            for (int x = -RING_OUTER_RADIUS; x <= RING_OUTER_RADIUS + 1; x++) {
                boolean inside = false;
                if (x <= RING_OUTER_RADIUS) {
                    double dist = Math.sqrt((double) x * x + (double) y * y);
                    if (dist >= RING_INNER_RADIUS - 0.5 && dist <= RING_OUTER_RADIUS + 0.5) {
                        double angle = Math.atan2(y, x) + Math.PI / 2;
                        if (angle < 0) angle += 2 * Math.PI;
                        if (angle <= maxAngle) inside = true;
                    }
                }
                if (inside) {
                    if (runStart == Integer.MIN_VALUE) runStart = x;
                } else if (runStart != Integer.MIN_VALUE) {
                    context.fill(cx + runStart, cy + y, cx + x, cy + y + 1, color);
                    runStart = Integer.MIN_VALUE;
                }
            }
        }
    }
}