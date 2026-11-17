package dev.caffeine.dungeons.pet;

import dev.caffeine.dungeons.config.CaffeineConfig;
import dev.caffeine.dungeons.hud.GuiEditManager;
import dev.caffeine.dungeons.hud.HudPosition;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public class PetHudRenderer {

    private static final int MIN_PANEL_W = 100;
    private static final int PADDING  = 5;
    private static final int HEADER_H = 14;
    private static final int SEP_H    = 9;
    private static final int RARITY_H = 12;
    private static final int ITEM_H   = 11;
    private static final int MARGIN   = 4;
    private static final int ICON_W   = 9;

    private static final int PANEL_BG  = 0xC0101010;
    private static final int SEP_COLOR = 0x50FFFFFF;
    private static final int ICON_COL  = 0xFFFF5555;
    private static final int BTN_COL   = 0xFFAAAAAA;

    private static int scrollOffset = 0;

    private static int lastX, lastY, lastW, lastH;

    private record ClickArea(int x, int y, int w, int h, Runnable action) {}
    private static final List<ClickArea> clickAreas = new ArrayList<>();

    public static void resetScroll() { scrollOffset = 0; }

    public static void scroll(int deltaPx) {
        scrollOffset = Math.max(0, scrollOffset + deltaPx);
    }

    public static boolean isMouseOver(HudPosition pos, int mx, int my) {
        return mx >= lastX && mx <= lastX + lastW
                && my >= lastY && my <= lastY + lastH;
    }

    public static boolean handleClick(double screenMouseX, double screenMouseY) {
        CaffeineConfig config = AutoConfig.getConfigHolder(CaffeineConfig.class).getConfig();
        HudPosition pos = config.petHud.pos;
        if (pos.scale <= 0) return false;

        double localX = (screenMouseX - pos.x) / pos.scale;
        double localY = (screenMouseY - pos.y) / pos.scale;

        for (ClickArea area : clickAreas) {
            if (localX >= area.x() && localX <= area.x() + area.w()
                    && localY >= area.y() && localY <= area.y() + area.h()) {
                area.action().run();
                return true;
            }
        }
        return false;
    }

    public static void render(DrawContext context) {
        clickAreas.clear();

        CaffeineConfig config = AutoConfig.getConfigHolder(CaffeineConfig.class).getConfig();
        if (!config.petHud.enabled) return;
        if (!PetTracker.getInstance().isInBagSession()) return;

        MinecraftClient mc    = MinecraftClient.getInstance();
        TextRenderer tr       = mc.textRenderer;
        HudPosition pos       = config.petHud.pos;
        int screenH           = mc.getWindow().getScaledHeight();

        pos.getX(MARGIN);
        pos.getY(MARGIN);

        List<PetEntry> missing = PetTracker.getInstance().getMissing();
        int hiddenCount = PetTracker.getInstance().hiddenCount();

        GuiEditManager.register("Missing Pets", pos, MIN_PANEL_W, 60);

        if (config.petHud.style == CaffeineConfig.PetHudStyle.TEXT) {
            var matrices = context.getMatrices();
            matrices.pushMatrix();
            matrices.translate(pos.x, pos.y);
            matrices.scale(pos.scale, pos.scale);
            renderText(context, tr, missing);
            matrices.popMatrix();
            return;
        }

        int total = PetDatabase.getInstance().getMasterList().size();
        String header = missing.isEmpty()
                ? "§a✓ All Pets Found!"
                : "§f✗ §cMissing " + missing.size() + " §7/ §f" + total;

        String unhideBtn = hiddenCount > 0 ? "§7[Unhide All (" + hiddenCount + ")]" : null;
        int unhideBtnW   = unhideBtn != null ? tr.getWidth(unhideBtn) : 0;

        List<RenderLine> lines = buildLines(missing);
        int contentW = computeContentWidth(tr, lines, header);
        int headerRowW = tr.getWidth(header) + (unhideBtn != null ? unhideBtnW + 8 : 0);
        int panelW = Math.max(MIN_PANEL_W, Math.max(contentW, headerRowW + PADDING * 2));

        int contentTopOff = PADDING + HEADER_H + SEP_H;
        int maxPanelH      = screenH - pos.y - MARGIN;
        int maxContentH    = maxPanelH - contentTopOff - PADDING;

        int totalH = lines.stream().mapToInt(PetHudRenderer::lineH).sum();

        int maxScroll = Math.max(0, totalH - maxContentH);
        scrollOffset  = Math.min(scrollOffset, maxScroll);

        boolean canScrollUp   = scrollOffset > 0;
        boolean canScrollDown = scrollOffset < maxScroll;

        int visibleContentH = Math.min(totalH, maxContentH);
        int panelH          = contentTopOff + visibleContentH + PADDING;

        GuiEditManager.register("Missing Pets", pos, panelW, panelH);

        lastX = pos.x;
        lastY = pos.y;
        lastW = (int)(panelW * pos.scale);
        lastH = (int)(panelH * pos.scale);

        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(pos.x, pos.y);
        matrices.scale(pos.scale, pos.scale);

        context.fill(0, 0, panelW, panelH, PANEL_BG);

        context.drawTextWithShadow(tr, header, PADDING, PADDING, 0xFFFFFFFF);

        if (unhideBtn != null) {
            int btnX = panelW - PADDING - unhideBtnW;
            int btnY = PADDING;
            context.drawTextWithShadow(tr, unhideBtn, btnX, btnY, BTN_COL);
            clickAreas.add(new ClickArea(btnX, btnY, unhideBtnW, 9, () ->
                    PetTracker.getInstance().unhideAll()));
        }

        int sepY = PADDING + HEADER_H;
        context.fill(PADDING, sepY + 2, panelW - PADDING, sepY + 4, SEP_COLOR);

        if (canScrollUp)
            context.fill(0, contentTopOff, panelW, contentTopOff + 2, 0x60FFFFFF);
        if (canScrollDown)
            context.fill(0, panelH - PADDING - 1, panelW, panelH - PADDING, 0x60FFFFFF);

        context.enableScissor(
                pos.x,
                pos.y + (int)((contentTopOff - 3) * pos.scale),
                pos.x + (int)(panelW * pos.scale),
                pos.y + (int)((panelH - PADDING) * pos.scale)
        );

        int lineY = contentTopOff - scrollOffset;
        for (RenderLine line : lines) {
            int h = lineH(line);
            if (lineY + h > contentTopOff && lineY < contentTopOff + maxContentH) {
                drawRenderLine(context, tr, line, lineY, panelW);
            }
            lineY += h;
            if (lineY > contentTopOff + maxContentH + 20) break;
        }

        context.disableScissor();
        matrices.popMatrix();
    }

    private static void renderText(DrawContext ctx, TextRenderer tr,
                                   List<PetEntry> missing) {
        int y = 0;
        PetRarity lastRarity = null;
        for (PetEntry entry : missing) {
            if (entry.maxRarity() != lastRarity) {
                if (lastRarity != null) y += 3;
                ctx.drawTextWithShadow(tr,
                        "§l" + entry.maxRarity().displayName.toUpperCase(),
                        0, y, entry.maxRarity().argb());
                y += RARITY_H;
                lastRarity = entry.maxRarity();
            }
            ctx.drawTextWithShadow(tr, entry.name(), 0, y, entry.maxRarity().argb());
            y += ITEM_H;
        }
    }

    private static int computeContentWidth(TextRenderer tr, List<RenderLine> lines, String header) {
        int maxW = tr.getWidth(header);
        for (RenderLine line : lines) {
            switch (line.type()) {
                case RARITY_HEADER -> {
                    String boldName = "§l" + line.rarity().displayName.toUpperCase();
                    maxW = Math.max(maxW, tr.getWidth(boldName) + tr.getWidth(" (" + line.count() + ")"));
                }
                case ITEM -> maxW = Math.max(maxW, tr.getWidth(line.entry().name()) + ICON_W + 4);
                case SEP -> {}
            }
        }
        return maxW + PADDING * 2;
    }

    private static void drawRenderLine(DrawContext ctx, TextRenderer tr,
                                       RenderLine line, int y, int panelW) {
        switch (line.type()) {
            case SEP -> ctx.fill(PADDING, y + 2, panelW - PADDING, y + 3, SEP_COLOR);

            case RARITY_HEADER -> {
                PetRarity r = line.rarity();
                String boldName   = "§l" + r.displayName.toUpperCase();
                int nameW         = tr.getWidth(boldName);
                ctx.drawTextWithShadow(tr, boldName,
                        PADDING, y + 1, r.argb());
                ctx.drawTextWithShadow(tr, " (" + line.count() + ")",
                        PADDING + nameW, y + 1, 0xFF888888);
            }

            case ITEM -> {
                PetEntry entry = line.entry();
                String name    = truncate(tr, entry.name(),
                        panelW - PADDING * 2 - ICON_W - 4);
                ctx.drawTextWithShadow(tr, name,
                        PADDING, y + 1, entry.maxRarity().argb());

                int iconX = panelW - PADDING - ICON_W;
                ctx.drawTextWithShadow(tr, "x", iconX, y + 1, ICON_COL);
                clickAreas.add(new ClickArea(iconX, y, ICON_W, ITEM_H, () ->
                        PetTracker.getInstance().hide(entry.id())));
            }
        }
    }

    private static List<RenderLine> buildLines(List<PetEntry> missing) {
        List<RenderLine> lines   = new ArrayList<>();
        PetRarity lastRarity = null;
        List<PetEntry> buf = new ArrayList<>();

        for (PetEntry entry : missing) {
            if (lastRarity != null && entry.maxRarity() != lastRarity) {
                flush(lines, lastRarity, buf);
                buf.clear();
            }
            lastRarity = entry.maxRarity();
            buf.add(entry);
        }
        if (lastRarity != null && !buf.isEmpty()) flush(lines, lastRarity, buf);
        return lines;
    }

    private static void flush(List<RenderLine> lines,
                              PetRarity rarity, List<PetEntry> buf) {
        if (!lines.isEmpty()) lines.add(RenderLine.sep());
        lines.add(RenderLine.rarityHeader(rarity, buf.size()));
        buf.forEach(e -> lines.add(RenderLine.item(e)));
    }

    private static int lineH(RenderLine line) {
        return switch (line.type()) {
            case SEP           -> SEP_H;
            case RARITY_HEADER -> RARITY_H;
            case ITEM          -> ITEM_H;
        };
    }

    private static String truncate(TextRenderer tr, String text, int maxW) {
        if (tr.getWidth(text) <= maxW) return text;
        while (!text.isEmpty() && tr.getWidth(text + "…") > maxW)
            text = text.substring(0, text.length() - 1);
        return text + "…";
    }

    enum LineType { SEP, RARITY_HEADER, ITEM }

    record RenderLine(LineType type, PetRarity rarity, int count, PetEntry entry) {
        static RenderLine sep() {
            return new RenderLine(LineType.SEP, null, 0, null);
        }
        static RenderLine rarityHeader(PetRarity r, int count) {
            return new RenderLine(LineType.RARITY_HEADER, r, count, null);
        }
        static RenderLine item(PetEntry e) {
            return new RenderLine(LineType.ITEM, null, 0, e);
        }
    }
}