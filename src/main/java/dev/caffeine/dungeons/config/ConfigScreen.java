package dev.caffeine.dungeons.config;

import dev.caffeine.dungeons.hud.HudPosition;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.client.gui.tooltip.Tooltip;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Config screen for Caffeine Dungeons.
 * Alien Isolation inspired dark UI with scanline effects and grid lines.
 * Plain black background with cyan/green accent colors.
 */
public class ConfigScreen extends Screen {

    // UI Constants
    private static final int PANEL_WIDTH = 480;
    private static final int ENTRY_HEIGHT = 24;
    private static final int SPACING = 6;
    private static final int SIDEBAR_WIDTH = 160;
    private static final int CONTENT_X_OFFSET = SIDEBAR_WIDTH + 20;
    private static final int HEADER_HEIGHT = 50;
    private static final int FOOTER_HEIGHT = 44;
    private static final int PANEL_PADDING = 16;
    private static final int BTN_HEIGHT = 22;
    private static final int BTN_SMALL_W = 70;
    private static final int BTN_MED_W = 100;
    private static final int BTN_WIDE_W = 130;

    // Scrolling
    private double scrollY = 0;
    private double maxScroll = 0;

    // Colors (ARGB) - Alien Isolation theme: dark greens/cyans on black
    private static final int BG_DARK = 0xFF0A0F0A;
    private static final int BG_PANEL = 0xFF0D140D;
    private static final int BG_SIDEBAR = 0xFF080F08;
    private static final int BORDER_DIM = 0xFF1A2A1A;
    private static final int BORDER_BRIGHT = 0xFF2A4A2A;
    private static final int ACCENT_CYAN = 0xFF00FFAA;
    private static final int ACCENT_GREEN = 0xFF66FF88;
    private static final int ACCENT_DIM = 0xFF1A5A2A;
    private static final int BTN_ACCENT = 0xFF444444;  // Unified button accent (like back button)
    private static final int BTN_ACCENT_HOV = 0xFF666666;
    private static final int BTN_ACCENT_SEL = 0xFF888888;
    private static final int TEXT_PRIMARY = 0xFFE0FFE8;
    private static final int TEXT_SECONDARY = 0xFF88CC99;
    private static final int TEXT_DIM = 0xFF4A8A5A;
    private static final int TEXT_DISABLED = 0xFF2A5A3A;
    private static final int BTN_BG = 0xFF101810;
    private static final int BTN_HOVER = 0xFF182818;
    private static final int BTN_ACTIVE = 0xFF081808;
    private static final int FIELD_BG = 0xFF0A120A;
    private static final int FIELD_BORDER = 0xFF1A2A1A;
    private static final int FIELD_FOCUS = 0xFF002211;
    private static final int GRID_ALPHA = 0x10003311;

    private final Screen parent;
    private final List<ConfigPanel> panels = new ArrayList<>();
    private int selectedPanel = 0;
    private long animStartTime = 0;

    // Widget tracking for custom rendering
    private List<WidgetInfo> sidebarButtons = new ArrayList<>();
    private List<WidgetInfo> contentWidgets = new ArrayList<>();
    private WidgetInfo saveBtn, resetBtn, backBtn;

    public ConfigScreen(Screen parent) {
        super(Text.translatable("caffeine_dungeons.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        if (animStartTime == 0) animStartTime = System.currentTimeMillis();

        // Responsive dimensions
        int sidebarW = Math.clamp(width * 15 / 100, 140, 200);
        int contentXOffset = sidebarW + 20;
        int availContentW = width - contentXOffset - PANEL_PADDING;
        int contentW = Math.clamp(availContentW * 7 / 10, 280, 520);

        buildPanels();
        clearChildren();
        sidebarButtons.clear();
        contentWidgets.clear();

        // Build sidebar buttons - unified style like back button
        int startY = HEADER_HEIGHT + 16;
        for (int i = 0; i < panels.size(); i++) {
            final int index = i;
            ConfigPanel panel = panels.get(i);
            ButtonWidget btn = ButtonWidget.builder(panel.title, b -> {
                selectedPanel = index;
                init();
            }).dimensions(12, startY + i * (BTN_HEIGHT + 4), sidebarW - 24, BTN_HEIGHT).build();
            addDrawableChild(btn);
            sidebarButtons.add(new WidgetInfo(btn, index == selectedPanel, false));
        }

        // Build content for selected panel
        if (!panels.isEmpty() && selectedPanel < panels.size()) {
            ConfigPanel currentPanel = panels.get(selectedPanel);
            buildContent(currentPanel, contentXOffset, HEADER_HEIGHT + 16, contentW);
        }

        // Footer buttons - all unified style
        int footerY = height - FOOTER_HEIGHT;
        int centerX = contentXOffset + contentW / 2;

        saveBtn = addFooterButton(centerX - BTN_MED_W - 8, footerY + 10, BTN_MED_W, BTN_HEIGHT,
            Text.translatable("caffeine_dungeons.config.save"),
            b -> { CaffeineConfig.save(); close(); });

        resetBtn = addFooterButton(centerX + 8, footerY + 10, BTN_MED_W, BTN_HEIGHT,
            Text.translatable("caffeine_dungeons.config.reset"),
            b -> { CaffeineConfig.reset(); init(); });

        // Back button top-right
        backBtn = addFooterButton(width - BTN_SMALL_W - 12, 12, BTN_SMALL_W, BTN_HEIGHT,
            Text.translatable("caffeine_dungeons.config.back"),
            b -> close());
    }

    private WidgetInfo addFooterButton(int x, int y, int w, int h, Text msg, ButtonWidget.PressAction action) {
        ButtonWidget btn = ButtonWidget.builder(msg, action).dimensions(x, y, w, h).build();
        addDrawableChild(btn);
        return new WidgetInfo(btn, false, true);
    }

    private void buildPanels() {
        panels.clear();
        CaffeineConfig config = CaffeineConfig.get();

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.general"))
            .addBoolean("rarityIndicator.enabled", "caffeine_dungeons.config.rarity.enabled",
                () -> config.rarityIndicator.enabled, v -> config.rarityIndicator.enabled = v)
            .addEnum("rarityIndicator.style", "caffeine_dungeons.config.rarity.style",
                () -> config.rarityIndicator.style, v -> config.rarityIndicator.style = v,
                "CIRCLE", "SQUARE", "BORDER")
            .addInt("rarityIndicator.alpha", "caffeine_dungeons.config.rarity.alpha",
                () -> config.rarityIndicator.alpha, v -> config.rarityIndicator.alpha = v, 10, 100));

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.cooldown"))
            .addHud("cooldownHud", "caffeine_dungeons.config.cooldown",
                () -> config.cooldownHud.enabled, v -> config.cooldownHud.enabled = v,
                () -> config.cooldownHud.style, v -> config.cooldownHud.style = v,
                config.cooldownHud.pos));

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.buff"))
            .addHud("buffHud", "caffeine_dungeons.config.buff",
                () -> config.buffHud.enabled, v -> config.buffHud.enabled = v,
                () -> config.buffHud.style, v -> config.buffHud.style = v,
                config.buffHud.pos));

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.accessory"))
            .addHud("accessoryHud", "caffeine_dungeons.config.accessory",
                () -> config.accessoryHud.enabled, v -> config.accessoryHud.enabled = v,
                () -> config.accessoryHud.style, v -> config.accessoryHud.style = v,
                config.accessoryHud.pos));

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.pickup"))
            .addHud("pickupHud", "caffeine_dungeons.config.pickup",
                () -> config.pickupHud.enabled, v -> config.pickupHud.enabled = v,
                () -> config.pickupHud.style, v -> config.pickupHud.style = v,
                config.pickupHud.pos));

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.skillxp"))
            .addHud("skillXpHud", "caffeine_dungeons.config.skillxp",
                () -> config.skillXpHud.enabled, v -> config.skillXpHud.enabled = v,
                () -> config.skillXpHud.style, v -> config.skillXpHud.style = v,
                config.skillXpHud.pos));

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.vitals"))
            .addVitals());

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.pet"))
            .addHud("petHud", "caffeine_dungeons.config.pet",
                () -> config.petHud.enabled, v -> config.petHud.enabled = v,
                () -> config.petHud.style, v -> config.petHud.style = v,
                config.petHud.pos));

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.pet_display"))
            .addPetDisplay());

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.essence"))
            .addEssence());

        panels.add(new ConfigPanel(Text.translatable("caffeine_dungeons.config.panel.developer"))
            .addDeveloper());
    }

    private void buildContent(ConfigPanel panel, int x, int y, int contentW) {
        int currentY = y;
        for (ConfigEntry entry : panel.entries) {
            entry.addWidgets(this, x, currentY, contentW - PANEL_PADDING * 2);
            currentY += entry.getHeight() + SPACING;
        }
    }

    @Override
    public void close() {
        CaffeineConfig.save();
        client.setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long elapsed = System.currentTimeMillis() - animStartTime;

        // Full screen black background
        context.fill(0, 0, width, height, BG_DARK);

        // Subtle grid pattern
        drawGrid(context);

        // Scanline effect
        drawScanlines(context, elapsed);

        // Responsive sidebar width (15% of screen width, min 140, max 200)
        int sidebarW = Math.clamp(width * 15 / 100, 140, 200);
        int contentXOffset = sidebarW + 20;

        // Sidebar background
        context.fill(0, 0, sidebarW + 10, height, BG_SIDEBAR);
        context.fill(sidebarW + 10, 0, sidebarW + 11, height, BORDER_DIM);

        // Version label far right of screen (bottom)
        String version = "v0.2.34";
        int versionWidth = textRenderer.getWidth(version);
        context.drawTextWithShadow(textRenderer, version, width - versionWidth - 15, height - 20, TEXT_DIM);

        // Content panel background - responsive width (70% of remaining width)
        int contentX = contentXOffset - PANEL_PADDING;
        int contentY = HEADER_HEIGHT + 10;
        int availW = width - contentXOffset - PANEL_PADDING;
        int contentW = Math.clamp(availW * 7 / 10, 280, 520);
        int contentH = height - contentY - FOOTER_HEIGHT - 10;
        drawPanelBackground(context, contentX, contentY, contentW, contentH);

        // Header bar
        drawHeader(context);

        // Panel title
        if (!panels.isEmpty() && selectedPanel < panels.size()) {
            String title = panels.get(selectedPanel).title.getString();
            drawPanelTitle(context, title, contentX, HEADER_HEIGHT - 30);
        }

        // Calculate content height and max scroll
        calculateMaxScroll(contentX, contentY, contentW, contentH);

        // Update widget hover states (with scroll offset for content widgets)
        updateWidgetStates(mouseX, mouseY, contentX, contentY);

        // Update content widget positions for scroll (so input works correctly)
        int scrollOffset = (int)scrollY;
        for (WidgetInfo wi : contentWidgets) {
            wi.widget.setY(wi.baseY - scrollOffset);
        }

        // Render sidebar (no scroll)
        renderSidebarButtonsForeground(context, mouseX, mouseY);

        // Render content with scroll clipping
        context.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH);
        renderContentWidgetsForeground(context, mouseX, mouseY, contentX, contentY, (int)scrollY);
        context.disableScissor();

        // Render footer buttons (no scroll)
        renderFooterButtonsForeground(context, mouseX, mouseY);

        // Render scrollbar if needed
        if (maxScroll > 0) {
            renderScrollbar(context, contentX + contentW, contentY, contentH);
        }

        // Render tooltips for hovered widgets
        renderCustomTooltips(context, mouseX, mouseY);
    }

    private void calculateMaxScroll(int contentX, int contentY, int contentW, int contentH) {
        if (panels.isEmpty() || selectedPanel >= panels.size()) {
            maxScroll = 0;
            return;
        }
        ConfigPanel currentPanel = panels.get(selectedPanel);
        int totalContentHeight = 0;
        for (ConfigEntry entry : currentPanel.entries) {
            totalContentHeight += entry.getHeight() + SPACING;
        }
        maxScroll = Math.max(0, totalContentHeight - contentH);
        scrollY = Math.max(0, Math.min(scrollY, maxScroll));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (maxScroll > 0) {
            // Check if mouse is over content area
            int sidebarW = Math.clamp(width * 15 / 100, 140, 200);
            int contentXOffset = sidebarW + 20;
            int contentX = contentXOffset - PANEL_PADDING;
            int contentY = HEADER_HEIGHT + 10;
            int availW = width - contentXOffset - PANEL_PADDING;
            int contentW = Math.clamp(availW * 7 / 10, 280, 520);
            int contentH = height - contentY - FOOTER_HEIGHT - 10;

            if (mouseX >= contentX && mouseX <= contentX + contentW &&
                mouseY >= contentY && mouseY <= contentY + contentH) {
                scrollY = Math.max(0, Math.min(maxScroll, scrollY - verticalAmount * 20));
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void renderScrollbar(DrawContext context, int x, int y, int h) {
        int scrollbarX = x + 4;
        int scrollbarH = Math.max(40, (int)((double)h / (h + maxScroll) * h));
        int scrollbarY = y + (int)((scrollY / maxScroll) * (h - scrollbarH));

        // Track
        context.fill(scrollbarX, y, scrollbarX + 6, y + h, 0xFF0A120A);
        context.fill(scrollbarX, y, scrollbarX + 1, y + h, BORDER_DIM);
        context.fill(scrollbarX + 5, y, scrollbarX + 6, y + h, BORDER_DIM);

        // Thumb
        context.fill(scrollbarX, scrollbarY, scrollbarX + 6, scrollbarY + scrollbarH, BTN_HOVER);
        context.fill(scrollbarX, scrollbarY, scrollbarX + 1, scrollbarY + scrollbarH, ACCENT_CYAN);
        context.fill(scrollbarX + 5, scrollbarY, scrollbarX + 6, scrollbarY + scrollbarH, BORDER_DIM);
    }

    private void renderCustomTooltips(DrawContext ctx, int mx, int my) {
        // Tooltip rendering skipped - getTooltip() not available on ClickableWidget in 1.21.11
        // Widget tooltips will use vanilla rendering if needed
    }

    // Forward input events to child widgets (since we don't call super.render)
    // Input handling is done automatically by Screen class dispatching to children
    // No need to override - widgets are added as children via addDrawableChild()

    private void updateWidgetStates(int mx, int my, int contentX, int contentY) {
        for (WidgetInfo wi : sidebarButtons) {
            wi.hovered = wi.widget.isMouseOver(mx, my);
            wi.focused = wi.widget.isFocused();
        }
        for (WidgetInfo wi : contentWidgets) {
            wi.hovered = wi.widget.isMouseOver(mx, my);
            wi.focused = wi.widget.isFocused();
        }
        if (saveBtn != null) { saveBtn.hovered = saveBtn.widget.isMouseOver(mx, my); saveBtn.focused = saveBtn.widget.isFocused(); }
        if (resetBtn != null) { resetBtn.hovered = resetBtn.widget.isMouseOver(mx, my); resetBtn.focused = resetBtn.widget.isFocused(); }
        if (backBtn != null) { backBtn.hovered = backBtn.widget.isMouseOver(mx, my); backBtn.focused = backBtn.widget.isFocused(); }
    }

    private void drawGrid(DrawContext context) {
        int gridSize = 40;
        for (int x = 0; x < width; x += gridSize) context.fill(x, 0, x + 1, height, GRID_ALPHA);
        for (int y = 0; y < height; y += gridSize) context.fill(0, y, width, y + 1, GRID_ALPHA);
    }

    private void drawScanlines(DrawContext context, long elapsed) {
        for (int y = 0; y < height; y += 4) {
            int alpha = 0x08 + (int)(Math.sin((y + elapsed * 0.001f) * 0.5) * 4);
            context.fill(0, y, width, y + 1, (alpha << 24) | 0x00FFAA);
        }
    }

    private void drawPanelBackground(DrawContext context, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, BG_PANEL);
        context.fill(x, y, x + w, y + 1, BORDER_BRIGHT);
        context.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
        context.fill(x, y, x + 1, y + h, BORDER_BRIGHT);
        context.fill(x + w - 1, y, x + w, y + h, BORDER_DIM);
        int cs = 8;
        context.fill(x, y, x + cs, y + 1, ACCENT_CYAN);
        context.fill(x, y, x + 1, y + cs, ACCENT_CYAN);
        context.fill(x + w - cs, y, x + w, y + 1, ACCENT_CYAN);
        context.fill(x + w - 1, y, x + w, y + cs, ACCENT_CYAN);
        context.fill(x, y + h - 1, x + cs, y + h, ACCENT_DIM);
        context.fill(x, y + h - cs, x + 1, y + h, ACCENT_DIM);
        context.fill(x + w - cs, y + h - 1, x + w, y + h, ACCENT_DIM);
        context.fill(x + w - 1, y + h - cs, x + w, y + h, ACCENT_DIM);
    }

    private void drawHeader(DrawContext context) {
        int h = HEADER_HEIGHT;
        context.fill(0, 0, width, h, 0xFF050A05);
        context.fill(0, h - 1, width, h, BORDER_DIM);
        context.drawTextWithShadow(textRenderer, "CAFFEINE DUNGEONS", 20, 12, ACCENT_CYAN);
        context.drawTextWithShadow(textRenderer, "CONFIGURATION MODULE", 20, 30, TEXT_SECONDARY);
        context.fill(20, 48, 20 + textRenderer.getWidth("CAFFEINE DUNGEONS"), 49, ACCENT_CYAN);
    }

    private void drawPanelTitle(DrawContext context, String title, int x, int y) {
        String prefix = "[" + String.format("%02d", selectedPanel + 1) + "] ";
        context.drawTextWithShadow(textRenderer, prefix, x, y, TEXT_DIM);
        context.drawTextWithShadow(textRenderer, title.toUpperCase(), x + textRenderer.getWidth(prefix), y, TEXT_PRIMARY);
        int tw = textRenderer.getWidth(prefix + title);
        context.fill(x, y + 12, x + tw, y + 13, BORDER_BRIGHT);
        context.fill(x, y + 12, x + 40, y + 13, ACCENT_CYAN);
    }

    private void renderSidebarButtons(DrawContext ctx, int mx, int my) {
        for (WidgetInfo wi : sidebarButtons) {
            ButtonWidget btn = (ButtonWidget) wi.widget;
            int x = btn.getX(), y = btn.getY(), w = btn.getWidth(), h = btn.getHeight();
            boolean sel = wi.selected, hov = wi.hovered;

            // Unified button style - like back button
            int bg = sel ? 0xFF182818 : (hov ? BTN_HOVER : BTN_BG);
            ctx.fill(x, y, x + w, y + h, bg);

            // Left accent bar (unified BTN_ACCENT color)
            int ac = sel ? BTN_ACCENT_SEL : (hov ? BTN_ACCENT_HOV : BTN_ACCENT);
            ctx.fill(x, y, x + 2, y + h, ac);
            ctx.fill(x + 2, y, x + 3, y + h, (ac & 0x00FFFFFF) | 0x60000000);

            // Text
            int tc = sel ? ACCENT_CYAN : (hov ? TEXT_PRIMARY : TEXT_SECONDARY);
            String msg = btn.getMessage().getString();
            ctx.drawTextWithShadow(textRenderer, msg, x + 8, y + (h - 9) / 2, tc);

            // Selected indicator
            if (sel) ctx.fill(x + w - 10, y + (h - 4) / 2, x + w - 6, y + (h + 4) / 2, ACCENT_CYAN);

            // Borders
            ctx.fill(x, y, x + w, y + 1, BORDER_DIM);
            ctx.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
            ctx.fill(x + w - 1, y, x + w, y + h, BORDER_DIM);
        }
    }

    private void renderContentWidgets(DrawContext ctx, int mx, int my) {
        for (WidgetInfo wi : contentWidgets) {
            if (wi.widget instanceof ButtonWidget btn) {
                renderStyledButton(ctx, btn, wi.hovered, wi.focused);
            } else if (wi.widget instanceof TextFieldWidget tf) {
                renderStyledTextField(ctx, tf, wi.hovered, wi.focused);
            }
        }
    }

    private void renderFooterButtons(DrawContext ctx, int mx, int my) {
        if (saveBtn != null) renderStyledButton(ctx, (ButtonWidget)saveBtn.widget, saveBtn.hovered, saveBtn.focused);
        if (resetBtn != null) renderStyledButton(ctx, (ButtonWidget)resetBtn.widget, resetBtn.hovered, resetBtn.focused);
        if (backBtn != null) renderStyledButton(ctx, (ButtonWidget)backBtn.widget, backBtn.hovered, backBtn.focused);
    }

    private void renderStyledButton(DrawContext ctx, ButtonWidget btn, boolean hov, boolean foc) {
        int x = btn.getX(), y = btn.getY(), w = btn.getWidth(), h = btn.getHeight();
        boolean active = btn.active;

        // Unified style - all buttons look like back button
        int bg = hov ? BTN_HOVER : (foc ? BTN_ACTIVE : BTN_BG);
        ctx.fill(x, y, x + w, y + h, bg);

        // Left accent bar
        int ac = hov ? BTN_ACCENT_HOV : BTN_ACCENT;
        if (foc) ac = BTN_ACCENT_SEL;
        ctx.fill(x, y, x + 2, y + h, ac);
        ctx.fill(x + 2, y, x + 3, y + h, (ac & 0x00FFFFFF) | 0x60000000);

        // Borders
        ctx.fill(x, y, x + w, y + 1, BORDER_DIM);
        ctx.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
        ctx.fill(x + w - 1, y, x + w, y + h, BORDER_DIM);

        // Text
        int tc = active ? (hov ? TEXT_PRIMARY : TEXT_SECONDARY) : TEXT_DISABLED;
        String msg = btn.getMessage().getString();
        ctx.drawTextWithShadow(textRenderer, msg, x + (w - textRenderer.getWidth(msg)) / 2, y + (h - 9) / 2, tc);

        // Focus indicator
        if (foc) ctx.fill(x + 2, y + 2, x + 3, y + h - 2, ACCENT_CYAN);
    }

    private void renderStyledTextField(DrawContext ctx, TextFieldWidget tf, boolean hov, boolean foc) {
        int x = tf.getX(), y = tf.getY(), w = tf.getWidth(), h = tf.getHeight();

        int bg = foc ? FIELD_FOCUS : (hov ? 0xFF0D1A0D : FIELD_BG);
        ctx.fill(x, y, x + w, y + h, bg);

        int bc = foc ? ACCENT_CYAN : (hov ? ACCENT_GREEN : FIELD_BORDER);
        ctx.fill(x, y, x + w, y + 1, bc);
        ctx.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
        ctx.fill(x, y, x + 1, y + h, bc);
        ctx.fill(x + w - 1, y, x + w, y + h, BORDER_DIM);

        ctx.fill(x, y, x + 3, y + 1, bc);
        ctx.fill(x, y, x + 1, y + 3, bc);

        String txt = tf.getText();
        int ty = y + (h - 9) / 2;
        if (!txt.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, txt, x + 6, ty, foc ? TEXT_PRIMARY : TEXT_SECONDARY);
        } else if (!foc) {
            // Placeholder text (no getPlaceholder in 1.21.11, skip for now)
        }
    }

    // ==================== FOREGROUND-ONLY RENDERING (for overlay on vanilla) ====================

    private void renderSidebarButtonsForeground(DrawContext ctx, int mx, int my) {
        for (WidgetInfo wi : sidebarButtons) {
            ButtonWidget btn = (ButtonWidget) wi.widget;
            int x = btn.getX(), y = btn.getY(), w = btn.getWidth(), h = btn.getHeight();
            boolean sel = wi.selected, hov = wi.hovered;

            // Left accent bar (unified BTN_ACCENT color)
            int ac = sel ? BTN_ACCENT_SEL : (hov ? BTN_ACCENT_HOV : BTN_ACCENT);
            ctx.fill(x, y, x + 2, y + h, ac);
            ctx.fill(x + 2, y, x + 3, y + h, (ac & 0x00FFFFFF) | 0x60000000);

            // Text
            int tc = sel ? ACCENT_CYAN : (hov ? TEXT_PRIMARY : TEXT_SECONDARY);
            String msg = btn.getMessage().getString();
            ctx.drawTextWithShadow(textRenderer, msg, x + 8, y + (h - 9) / 2, tc);

            // Selected indicator
            if (sel) ctx.fill(x + w - 10, y + (h - 4) / 2, x + w - 6, y + (h + 4) / 2, ACCENT_CYAN);

            // Borders
            ctx.fill(x, y, x + w, y + 1, BORDER_DIM);
            ctx.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
            ctx.fill(x + w - 1, y, x + w, y + h, BORDER_DIM);
        }
    }

    private void renderContentWidgetsForeground(DrawContext ctx, int mx, int my, int contentX, int contentY, int scrollOffset) {
        for (WidgetInfo wi : contentWidgets) {
            if (wi.widget instanceof ButtonWidget btn) {
                renderStyledButtonForeground(ctx, btn, wi.hovered, wi.focused, scrollOffset);
            } else if (wi.widget instanceof TextFieldWidget tf) {
                renderStyledTextFieldForeground(ctx, tf, wi.hovered, wi.focused, scrollOffset);
            }
        }
    }

    private void renderFooterButtonsForeground(DrawContext ctx, int mx, int my) {
        if (saveBtn != null) renderStyledButtonForeground(ctx, (ButtonWidget)saveBtn.widget, saveBtn.hovered, saveBtn.focused, 0);
        if (resetBtn != null) renderStyledButtonForeground(ctx, (ButtonWidget)resetBtn.widget, resetBtn.hovered, resetBtn.focused, 0);
        if (backBtn != null) renderStyledButtonForeground(ctx, (ButtonWidget)backBtn.widget, backBtn.hovered, backBtn.focused, 0);
    }

    private void renderStyledButtonForeground(DrawContext ctx, ButtonWidget btn, boolean hov, boolean foc, int scrollOffset) {
        int x = btn.getX(), y = btn.getY(), w = btn.getWidth(), h = btn.getHeight();
        boolean active = btn.active;

        // Left accent bar
        int ac = hov ? BTN_ACCENT_HOV : BTN_ACCENT;
        if (foc) ac = BTN_ACCENT_SEL;
        ctx.fill(x, y, x + 2, y + h, ac);
        ctx.fill(x + 2, y, x + 3, y + h, (ac & 0x00FFFFFF) | 0x60000000);

        // Borders
        ctx.fill(x, y, x + w, y + 1, BORDER_DIM);
        ctx.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
        ctx.fill(x + w - 1, y, x + w, y + h, BORDER_DIM);

        // Text
        int tc = active ? (hov ? TEXT_PRIMARY : TEXT_SECONDARY) : TEXT_DISABLED;
        String msg = btn.getMessage().getString();
        ctx.drawTextWithShadow(textRenderer, msg, x + (w - textRenderer.getWidth(msg)) / 2, y + (h - 9) / 2, tc);

        // Focus indicator
        if (foc) ctx.fill(x + 2, y + 2, x + 3, y + h - 2, ACCENT_CYAN);
    }

    private void renderStyledTextFieldForeground(DrawContext ctx, TextFieldWidget tf, boolean hov, boolean foc, int scrollOffset) {
        int x = tf.getX(), y = tf.getY(), w = tf.getWidth(), h = tf.getHeight();

        int bc = foc ? ACCENT_CYAN : (hov ? ACCENT_GREEN : FIELD_BORDER);
        // Borders
        ctx.fill(x, y, x + w, y + 1, bc);
        ctx.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
        ctx.fill(x, y, x + 1, y + h, bc);
        ctx.fill(x + w - 1, y, x + w, y + h, BORDER_DIM);

        // Corner accents
        ctx.fill(x, y, x + 3, y + 1, bc);
        ctx.fill(x, y, x + 1, y + 3, bc);

        // Text
        String txt = tf.getText();
        int ty = y + (h - 9) / 2;
        if (!txt.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, txt, x + 6, ty, foc ? TEXT_PRIMARY : TEXT_SECONDARY);
        }
    }

    // ==================== PANEL BUILDER ====================

    private class ConfigPanel {
        final Text title;
        final List<ConfigEntry> entries = new ArrayList<>();

        ConfigPanel(Text title) { this.title = title; }

        ConfigPanel addBoolean(String id, String key, Supplier<Boolean> g, Consumer<Boolean> s) {
            entries.add(new BooleanEntry(id, key, g, s)); return this; }
        ConfigPanel addEnum(String id, String key, Supplier<String> g, Consumer<String> s, String... o) {
            entries.add(new EnumEntry(id, key, g, s, o)); return this; }
        ConfigPanel addInt(String id, String key, Supplier<Integer> g, Consumer<Integer> s, int min, int max) {
            entries.add(new IntEntry(id, key, g, s, min, max)); return this; }
        ConfigPanel addString(String id, String key, Supplier<String> g, Consumer<String> s) {
            entries.add(new StringEntry(id, key, g, s)); return this; }
        ConfigPanel addHud(String id, String p, Supplier<Boolean> eg, Consumer<Boolean> es,
                           Supplier<String> sg, Consumer<String> ss, HudPosition pos) {
            entries.add(new HudEntry(id, p, eg, es, sg, ss, pos)); return this; }
        ConfigPanel addVitals() { entries.add(new VitalsEntry()); return this; }
        ConfigPanel addPetDisplay() { entries.add(new PetDisplayEntry()); return this; }
        ConfigPanel addEssence() { entries.add(new EssenceEntry()); return this; }
        ConfigPanel addDeveloper() { entries.add(new DeveloperEntry()); return this; }
    }

    // ==================== ENTRY TYPES ====================

    private abstract class ConfigEntry {
        abstract void addWidgets(ConfigScreen screen, int x, int y, int width);
        abstract int getHeight();
    }

    private class BooleanEntry extends ConfigEntry {
        private final String id, key;
        private final Supplier<Boolean> g; private final Consumer<Boolean> s;

        BooleanEntry(String id, String key, Supplier<Boolean> g, Consumer<Boolean> s) {
            this.id = id; this.key = key; this.g = g; this.s = s;
        }

        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            ButtonWidget btn = ButtonWidget.builder(
                Text.translatable(key + (g.get() ? ".on" : ".off")),
                b -> { boolean nv = !g.get(); s.accept(nv); b.setMessage(Text.translatable(key + (nv ? ".on" : ".off"))); }
            ).dimensions(x, y, w, ENTRY_HEIGHT).build();
            scr.addDrawableChild(btn);
            contentWidgets.add(new WidgetInfo(btn, false, false, y));
        }
        @Override int getHeight() { return ENTRY_HEIGHT; }
    }

    private class EnumEntry extends ConfigEntry {
        private final String id, key;
        private final Supplier<String> g; private final Consumer<String> s;
        private final String[] opts; private int idx = 0;

        EnumEntry(String id, String key, Supplier<String> g, Consumer<String> s, String... o) {
            this.id = id; this.key = key; this.g = g; this.s = s; this.opts = o;
            String cur = g.get(); for (int i = 0; i < o.length; i++) if (o[i].equalsIgnoreCase(cur)) { idx = i; break; }
        }

        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            String label = Text.translatable(key).getString() + ": " + opts[idx];
            ButtonWidget btn = ButtonWidget.builder(Text.literal(label), b -> {
                idx = (idx + 1) % opts.length; s.accept(opts[idx]);
                b.setMessage(Text.literal(Text.translatable(key).getString() + ": " + opts[idx]));
            }).dimensions(x, y, w, ENTRY_HEIGHT).build();
            scr.addDrawableChild(btn);
            contentWidgets.add(new WidgetInfo(btn, false, false, y));
        }
        @Override int getHeight() { return ENTRY_HEIGHT; }
    }

    private class IntEntry extends ConfigEntry {
        private final String id, key; private final Supplier<Integer> g; private final Consumer<Integer> s;
        private final int min, max;

        IntEntry(String id, String key, Supplier<Integer> g, Consumer<Integer> s, int min, int max) {
            this.id = id; this.key = key; this.g = g; this.s = s; this.min = min; this.max = max;
        }

        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            int lw = scr.textRenderer.getWidth(Text.translatable(key).getString() + ": ");
            TextFieldWidget tf = new TextFieldWidget(scr.textRenderer, x + lw + SPACING, y, w - lw - SPACING, ENTRY_HEIGHT, Text.translatable(key));
            tf.setText(String.valueOf(g.get())); tf.setMaxLength(6);
            tf.setChangedListener(str -> {
                try { int v = Math.max(min, Math.min(max, Integer.parseInt(str))); s.accept(v); tf.setText(String.valueOf(v)); }
                catch (NumberFormatException ignored) {}
            });
            scr.addDrawableChild(tf);
            contentWidgets.add(new WidgetInfo(tf, false, false, y));
        }
        @Override int getHeight() { return ENTRY_HEIGHT; }
    }

    private class StringEntry extends ConfigEntry {
        private final String id, key; private final Supplier<String> g; private final Consumer<String> s;

        StringEntry(String id, String key, Supplier<String> g, Consumer<String> s) {
            this.id = id; this.key = key; this.g = g; this.s = s;
        }

        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            TextFieldWidget tf = new TextFieldWidget(scr.textRenderer, x, y, w, ENTRY_HEIGHT, Text.translatable(key));
            tf.setText(g.get()); tf.setChangedListener(s);
            scr.addDrawableChild(tf);
            contentWidgets.add(new WidgetInfo(tf, false, false, y));
        }
        @Override int getHeight() { return ENTRY_HEIGHT; }
    }

    private class HudEntry extends ConfigEntry {
        private final List<ConfigEntry> subs = new ArrayList<>();
        private final HudPosition pos; private final String prefix;

        HudEntry(String id, String p, Supplier<Boolean> eg, Consumer<Boolean> es,
                 Supplier<String> sg, Consumer<String> ss, HudPosition pos) {
            this.pos = pos; this.prefix = p;
            subs.add(new BooleanEntry(id + ".en", p + ".enabled", eg, es));
            subs.add(new EnumEntry(id + ".st", p + ".style", sg, ss, "PANELS", "TEXT"));
        }

        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            int cy = y;
            for (ConfigEntry e : subs) { e.addWidgets(scr, x, cy, w); cy += e.getHeight() + SPACING; }
            ButtonWidget btn = ButtonWidget.builder(Text.translatable(prefix + ".position"),
                b -> scr.client.setScreen(new PositionEditorScreen(pos, scr))).dimensions(x, cy, w, ENTRY_HEIGHT).build();
            scr.addDrawableChild(btn);
            contentWidgets.add(new WidgetInfo(btn, false, false, cy));
            cy += ENTRY_HEIGHT + SPACING;
        }
        @Override int getHeight() { int h = 0; for (ConfigEntry e : subs) h += e.getHeight() + SPACING; return h + ENTRY_HEIGHT + SPACING; }
    }

    private class VitalsEntry extends ConfigEntry {
        private final List<ConfigEntry> subs = new ArrayList<>();

        VitalsEntry() {
            CaffeineConfig.VitalsHud v = CaffeineConfig.get().vitalsHud;
            for (String bar : new String[]{"health", "mana", "defense", "speed"}) {
                try {
                    java.lang.reflect.Field f = CaffeineConfig.VitalsHud.class.getDeclaredField(bar);
                    f.setAccessible(true);
                    CaffeineConfig.VitalBar vb = (CaffeineConfig.VitalBar) f.get(v);
                    subs.add(new SectionHeaderEntry(Text.translatable("caffeine_dungeons.config.vitals." + bar)));
                    subs.add(new BooleanEntry("v." + bar + ".en", "caffeine_dungeons.config.vitals." + bar + ".enabled",
                        () -> vb.enabled, val -> vb.enabled = val));
                    subs.add(new PositionButtonEntry("caffeine_dungeons.config.vitals.position", vb.pos));
                } catch (Exception e) { e.printStackTrace(); }
            }
        }

        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            int cy = y;
            for (ConfigEntry e : subs) { e.addWidgets(scr, x, cy, w); cy += e.getHeight() + 2; }
        }
        @Override int getHeight() { int h = 0; for (ConfigEntry e : subs) h += e.getHeight() + 2; return h; }
    }

    private class SectionHeaderEntry extends ConfigEntry {
        private final Text text; SectionHeaderEntry(Text t) { this.text = t; }
        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) { /* rendered in main render */ }
        @Override int getHeight() { return 20; }
    }

    private class PetDisplayEntry extends ConfigEntry {
        private final List<ConfigEntry> subs = new ArrayList<>();

        PetDisplayEntry() {
            CaffeineConfig.PetDisplayHud c = CaffeineConfig.get().petDisplayHud;
            subs.add(new BooleanEntry("pd.en", "caffeine_dungeons.config.pet_display.enabled", () -> c.enabled, v -> c.enabled = v));
            subs.add(new EnumEntry("pd.st", "caffeine_dungeons.config.pet_display.style", () -> c.style, v -> c.style = v, "PANELS", "TEXT"));
            subs.add(new BooleanEntry("pd.xp", "caffeine_dungeons.config.pet_display.show_xp_ring", () -> c.showXpRing, v -> c.showXpRing = v));
            subs.add(new PositionButtonEntry("caffeine_dungeons.config.pet_display.position", c.pos));
        }

        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            int cy = y; for (ConfigEntry e : subs) { e.addWidgets(scr, x, cy, w); cy += e.getHeight() + SPACING; }
        }
        @Override int getHeight() { int h = 0; for (ConfigEntry e : subs) h += e.getHeight() + SPACING; return h; }
    }

    private class EssenceEntry extends ConfigEntry {
        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            CaffeineConfig.EssenceHighlight c = CaffeineConfig.get().essenceHighlight;
            int cy = y;

            ButtonWidget btn = ButtonWidget.builder(
                Text.translatable("caffeine_dungeons.config.essence.enabled" + (c.enabled ? ".on" : ".off")),
                b -> { c.enabled = !c.enabled; b.setMessage(Text.translatable("caffeine_dungeons.config.essence.enabled" + (c.enabled ? ".on" : ".off"))); }
            ).dimensions(x, cy, w, ENTRY_HEIGHT).build();
            scr.addDrawableChild(btn);
            contentWidgets.add(new WidgetInfo(btn, false, false, cy));
            cy += ENTRY_HEIGHT + SPACING;

            TextFieldWidget colF = new TextFieldWidget(scr.textRenderer, x, cy, w, ENTRY_HEIGHT, Text.translatable("caffeine_dungeons.config.essence.color"));
            colF.setText(String.format("0x%08X", c.color));
            colF.setChangedListener(s -> { try { c.color = Integer.decode(s); } catch (NumberFormatException ignored) {} });
            scr.addDrawableChild(colF); contentWidgets.add(new WidgetInfo(colF, false, false, cy));
        }
        @Override int getHeight() { return ENTRY_HEIGHT * 2 + SPACING * 2; }
    }

    private class DeveloperEntry extends ConfigEntry {
        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            CaffeineConfig.Developer c = CaffeineConfig.get().developer; int cy = y;

            TextFieldWidget urlF = new TextFieldWidget(scr.textRenderer, x, cy, w, ENTRY_HEIGHT, Text.translatable("caffeine_dungeons.config.dev.backend_url"));
            urlF.setText(c.backendUrl); urlF.setChangedListener(v -> c.backendUrl = v);
            scr.addDrawableChild(urlF); contentWidgets.add(new WidgetInfo(urlF, false, false, cy));
            cy += ENTRY_HEIGHT + SPACING;

            TextFieldWidget keyF = new TextFieldWidget(scr.textRenderer, x, cy, w, ENTRY_HEIGHT, Text.translatable("caffeine_dungeons.config.dev.admin_key"));
            keyF.setText(c.backendAdminKey); keyF.setChangedListener(v -> c.backendAdminKey = v);
            scr.addDrawableChild(keyF); contentWidgets.add(new WidgetInfo(keyF, false, false, cy));
        }
        @Override int getHeight() { return ENTRY_HEIGHT * 2 + SPACING * 2; }
    }

    private class PositionButtonEntry extends ConfigEntry {
        private final String key; private final HudPosition pos;
        PositionButtonEntry(String k, HudPosition p) { key = k; pos = p; }
        @Override void addWidgets(ConfigScreen scr, int x, int y, int w) {
            ButtonWidget btn = ButtonWidget.builder(Text.translatable(key),
                b -> scr.client.setScreen(new PositionEditorScreen(pos, scr))).dimensions(x, y, w, ENTRY_HEIGHT).build();
            scr.addDrawableChild(btn);
            contentWidgets.add(new WidgetInfo(btn, false, false, y));
        }
        @Override int getHeight() { return ENTRY_HEIGHT; }
    }

    // ==================== HELPER CLASSES ====================

    private static class WidgetInfo {
        final ClickableWidget widget;
        boolean selected, hovered, focused;
        int baseY; // Original Y position (unscrolled) for content widgets

        WidgetInfo(ClickableWidget w, boolean sel, boolean footer) {
            widget = w; selected = sel; baseY = w.getY();
        }

        WidgetInfo(ClickableWidget w, boolean sel, boolean footer, int baseY) {
            widget = w; selected = sel; this.baseY = baseY;
        }
    }

    // ==================== POSITION EDITOR SCREEN ====================

    public static class PositionEditorScreen extends Screen {
        private final Screen parent;
        private final HudPosition pos;
        private TextFieldWidget xField, yField, scaleField;
        private int btnX, btnY, btnW, btnH;

        public PositionEditorScreen(HudPosition pos, Screen parent) {
            super(Text.translatable("caffeine_dungeons.config.position_editor"));
            this.parent = parent; this.pos = pos;
        }

        @Override protected void init() {
            super.init();
            int cx = width / 2, sy = height / 2 - 70;

            xField = new TextFieldWidget(textRenderer, cx - 100, sy, 200, 28, Text.translatable("caffeine_dungeons.config.pos.x"));
            xField.setText(String.valueOf(pos.x));
            xField.setChangedListener(s -> pos.x = parseInt(s, -1));
            xField.setPlaceholder(Text.translatable("caffeine_dungeons.config.pos.x"));
            addDrawableChild(xField);

            yField = new TextFieldWidget(textRenderer, cx - 100, sy + 40, 200, 28, Text.translatable("caffeine_dungeons.config.pos.y"));
            yField.setText(String.valueOf(pos.y));
            yField.setChangedListener(s -> pos.y = parseInt(s, -1));
            yField.setPlaceholder(Text.translatable("caffeine_dungeons.config.pos.y"));
            addDrawableChild(yField);

            scaleField = new TextFieldWidget(textRenderer, cx - 100, sy + 80, 200, 28, Text.translatable("caffeine_dungeons.config.pos.scale"));
            scaleField.setText(String.valueOf(pos.scale));
            scaleField.setChangedListener(s -> pos.scale = parseFloat(s, 1.0f));
            scaleField.setPlaceholder(Text.translatable("caffeine_dungeons.config.pos.scale"));
            addDrawableChild(scaleField);

            btnX = cx - 60; btnY = sy + 120; btnW = 120; btnH = 32;
            addDrawableChild(ButtonWidget.builder(Text.translatable("caffeine_dungeons.config.done"), b -> close())
                .dimensions(btnX, btnY, btnW, btnH).build());
        }

        private int parseInt(String s, int d) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return d; } }
        private float parseFloat(String s, float d) { try { return Float.parseFloat(s); } catch (NumberFormatException e) { return d; } }

        @Override public void close() { CaffeineConfig.save(); client.setScreen(parent); }

        @Override public void render(DrawContext ctx, int mx, int my, float delta) {
            ctx.fill(0, 0, width, height, BG_DARK);
            for (int y = 0; y < height; y += 4) ctx.fill(0, y, width, y + 1, 0x0800FFAA);

            int pw = 300, ph = 220;
            int px = (width - pw) / 2, py = (height - ph) / 2;
            ctx.fill(px, py, px + pw, py + ph, BG_PANEL);
            ctx.fill(px, py, px + pw, py + 1, BORDER_BRIGHT);
            ctx.fill(px, py + ph - 1, px + pw, py + ph, BORDER_DIM);
            ctx.fill(px, py, px + 1, py + ph, BORDER_BRIGHT);
            ctx.fill(px + pw - 1, py, px + pw, py + ph, BORDER_DIM);
            ctx.fill(px, py, px + 8, py + 1, ACCENT_CYAN);
            ctx.fill(px, py, px + 1, py + 8, ACCENT_CYAN);

            String t = Text.translatable("caffeine_dungeons.config.pos.title").getString();
            ctx.drawTextWithShadow(textRenderer, t, px + (pw - textRenderer.getWidth(t)) / 2, py + 20, TEXT_PRIMARY);

            // Render custom text fields and button
            renderCustomTextField(ctx, xField, mx, my);
            renderCustomTextField(ctx, yField, mx, my);
            renderCustomTextField(ctx, scaleField, mx, my);
            renderCustomButton(ctx, btnX, btnY, btnW, btnH, Text.translatable("caffeine_dungeons.config.done"), mx, my);

            // Render tooltips for text fields (TextFieldWidget doesn't have getTooltip in 1.21.11)
            // Skipped for now

            // Note: We don't call super.render() or children().renderWidget() to avoid vanilla rendering
            // Input events are handled automatically by Screen class dispatching to children
        }

        private void renderCustomTextField(DrawContext ctx, TextFieldWidget tf, int mx, int my) {
            if (tf == null) return;
            int x = tf.getX(), y = tf.getY(), w = tf.getWidth(), h = tf.getHeight();
            boolean foc = tf.isFocused(), hov = tf.isMouseOver(mx, my);

            int bg = foc ? FIELD_FOCUS : (hov ? 0xFF0D1A0D : FIELD_BG);
            ctx.fill(x, y, x + w, y + h, bg);

            int bc = foc ? ACCENT_CYAN : (hov ? ACCENT_GREEN : FIELD_BORDER);
            ctx.fill(x, y, x + w, y + 1, bc);
            ctx.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
            ctx.fill(x, y, x + 1, y + h, bc);
            ctx.fill(x + w - 1, y, x + w, y + h, BORDER_DIM);
            ctx.fill(x, y, x + 3, y + 1, bc);
            ctx.fill(x, y, x + 1, y + 3, bc);

            String txt = tf.getText();
            int ty = y + (h - 9) / 2;
            if (!txt.isEmpty()) {
                ctx.drawTextWithShadow(textRenderer, txt, x + 6, ty, foc ? TEXT_PRIMARY : TEXT_SECONDARY);
            }
        }

        private void renderCustomButton(DrawContext ctx, int x, int y, int w, int h, Text msg, int mx, int my) {
            boolean hov = mx >= x && mx <= x + w && my >= y && my <= y + h;
            int bg = hov ? BTN_HOVER : BTN_BG;
            ctx.fill(x, y, x + w, y + h, bg);

            int ac = hov ? BTN_ACCENT_HOV : BTN_ACCENT;
            ctx.fill(x, y, x + 2, y + h, ac);
            ctx.fill(x + 2, y, x + 3, y + h, (ac & 0x00FFFFFF) | 0x60000000);

            ctx.fill(x, y, x + w, y + 1, BORDER_DIM);
            ctx.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
            ctx.fill(x + w - 1, y, x + w, y + h, BORDER_DIM);

            String str = msg.getString();
            ctx.drawTextWithShadow(textRenderer, str, x + (w - textRenderer.getWidth(str)) / 2, y + (h - 9) / 2, TEXT_PRIMARY);
        }
    }
}