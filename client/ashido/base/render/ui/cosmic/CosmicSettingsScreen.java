package client.ashido.base.render.ui.cosmic;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import client.ashido.base.config.ConfigManager;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.render.GlintSettings;
import client.ashido.base.utilities.Thomaz.RenderUtils2;
import client.ashido.base.value.BaseValue;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.modules.render.HUD;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ResourceLocation;

/** The pause-menu Cosmic settings surface. Reuses existing Ruin modules. */
public final class CosmicSettingsScreen extends GuiScreen {
    private static final ResourceLocation LOGO = new ResourceLocation("ocmc/gui/menu/reborn-logo.png");
    private static final String[] MODS = {
            "ARMOR HUD", "AUTO CLICKER", "BORDERLESS", "BREADCRUMBS",
            "CHAT POSITION", "CHUNK BORDERS", "COMBAT TEXT", "COMPASS",
            "COOLDOWN HUD", "COSMIC POLLS", "CROSSHAIR", "CURSOR PERSISTENCE",
            "EMOTES", "EVENT HUD", "FREELOOK", "INFORMATION HUD",
            "ITEM PHYSICS", "KEY STROKES", "LIQUID RENDERING", "MAPWRITER",
            "PEACEFUL MINING", "PING ALLIES", "POTION COLORS", "POTION HUD",
            "REPLAYS", "ROAM", "SCHEMATICA", "SCOREBOARD",
            "SCREENSHOT UPLOADER", "TABBYCHAT", "TARGET HEALTH BAR", "TOGGLE SNEAK",
            "TOGGLE SPRINT", "TOOLTIPS", "VOICE CHAT", "WORLD BORDER",
            "WORLD DOWNLOADER", "WORLDEDIT CUI", "ZOOM"
    };
    private static final int PANEL = 0xD50B0B0E;
    private static final int PURPLE = 0xFF955DB8;
    private final GuiScreen parent;
    private GuiTextField search;
    private int tab, scroll;
    private String selected;
    private SliderValue dragging;
    private String draggingSetting;
    private boolean waitingLiquidBind;

    public CosmicSettingsScreen(GuiScreen parent) { this.parent = parent; }

    private int left() { return (width - panelWidth()) / 2; }
    private int panelWidth() { return Math.min(440, Math.max(240, width - 22)); }
    private int panelHeight() { return Math.min(242, Math.max(150, height - 160)); }
    private int top() { return Math.max(112, Math.min(height - panelHeight() - 10, height / 2 - 90)); }
    private int contentTop() { return top() + 28; }
    private int contentBottom() { return top() + panelHeight() - 8; }
    private int colWidth() { return (panelWidth() - 24) / 4; }
    private int visibleRows() { return Math.max(1, (contentBottom() - contentTop()) / 40); }

    @Override public void initGui() {
        Keyboard.enableRepeatEvents(true);
        search = new GuiTextField(0, fontRendererObj, left() + panelWidth() - 127, top() + 7, 117, 13);
        search.setMaxStringLength(60);
        search.setEnableBackgroundDrawing(false);
    }

    @Override public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        CosmicExtras.saveSettings();
        ModuleManager.saveAsync();
    }

    @Override public void updateScreen() {
        if (search != null) search.updateCursorCounter();
    }

    @Override public void drawScreen(int mx, int my, float partialTicks) {
        Gui.drawRect(0, 0, width, height, 0xA8000000);
        int x = left(), y = top(), w = panelWidth(), h = panelHeight();
        int logoW = Math.min(176, w / 2), logoH = logoW / 2;
        RenderUtils2.INSTANCE.drawImageNoScale(width / 2 - logoW / 2, Math.max(16, y - 120),
                logoW, logoH, LOGO, new int[] {1, 1, 1});
        drawCenteredString(fontRendererObj, "COSMIC CLIENT - 2.7.10.bc85b",
                width / 2, Math.max(4, y - 130), 0xFFF2F2F2);
        drawTabs(mx, my, y - 51);
        Gui.drawRect(x, y, x + w, y + h, PANEL);
        Gui.drawRect(x + 5, y + 23, x + w - 7, y + 24, PURPLE);
        String heading = selected != null && tab == 0 ? selected :
                new String[] {"MODS", "GENERAL", "HUD", "PERFORMANCE", "PROFILES"}[tab];
        if (selected != null && tab == 0) fontRendererObj.drawStringWithShadow("<", x + 10, y + 8, PURPLE);
        fontRendererObj.drawStringWithShadow(heading, x + (selected != null && tab == 0 ? 24 : 10), y + 8, 0xFFFFFFFF);
        if (tab == 0) {
            Gui.drawRect(x + w - 130, y + 6, x + w - 8, y + 21, 0xAA5E3A70);
            search.drawTextBox();
            if (!search.isFocused() && search.getText().isEmpty())
                fontRendererObj.drawString("Search mods...", search.xPosition + 3,
                        search.yPosition + 3, 0xFFCCCCCC);
        }
        scissor(x + 6, contentTop(), w - 18, contentBottom() - contentTop());
        if (tab == 0 && selected == null) drawModGrid(mx, my);
        else if (tab == 0) drawModDetail(mx, my);
        else if (tab == 4) drawProfiles(mx, my);
        else drawSettings(mx, my);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        Gui.drawRect(x + w - 7, contentTop(), x + w - 3, contentBottom(), 0xFF211725);
        int max = maxScroll();
        int track = contentBottom() - contentTop();
        int bar = Math.max(20, track / (max + 1));
        int sy = contentTop() + (max == 0 ? 0 : (track - bar) * scroll / max);
        Gui.drawRect(x + w - 7, sy, x + w - 3, sy + bar, PURPLE);
        super.drawScreen(mx, my, partialTicks);
    }

    private int maxScroll() {
        if (tab == 0 && selected == null)
            return Math.max(0, (filtered().size() + 3) / 4 - visibleRows());
        if (tab == 0) {
            if ("LIQUID RENDERING".equals(selected))
                return Math.max(0, 13 - (contentBottom() - contentTop() - 30) / 20);
            BaseModule mod = module(selected);
            if (mod == null) return 0;
            int count = 0;
            for (BaseValue value : mod.getValues()) if (value.isVisible()) count++;
            return Math.max(0, count - (contentBottom() - contentTop() - 28) / 20);
        }
        if (tab == 4) return Math.max(0, ConfigManager.names().size() - (contentBottom() - contentTop()) / 21);
        return Math.max(0, settingRows().length - (contentBottom() - contentTop()) / 18);
    }

    private void drawTabs(int mx, int my, int y) {
        int x = width / 2 - 125;
        Gui.drawRect(x, y, x + 250, y + 40, 0xE509090D);
        Gui.drawRect(x, y, x + 250, y + 3, PURPLE);
        for (int i = 0; i < 5; i++) {
            int cx = x + i * 50 + 25;
            if (i != 0) Gui.drawRect(x + i * 50, y + 8, x + i * 50 + 1, y + 36, 0xFF3C2C45);
            int color = tab == i ? PURPLE : 0xFFB8CED8;
            drawTabIcon(i, cx, y + 22, color);
        }
    }

    private void drawTabIcon(int tabIndex, int cx, int cy, int color) {
        if (tabIndex == 0) {
            for (int n = -1; n <= 1; n++) {
                int yy = cy + n * 6;
                Gui.drawRect(cx - 11, yy, cx - 8, yy + 2, color);
                Gui.drawRect(cx - 5, yy, cx + 11, yy + 2, color);
            }
        } else if (tabIndex == 1) {
            circle(cx, cy, 11, color);
            line(cx - 11, cy, cx + 11, cy, color);
            line(cx, cy - 11, cx, cy + 11, color);
            circle(cx, cy, 5, color);
        } else if (tabIndex == 2) {
            circle(cx, cy, 8, color);
            line(cx - 14, cy, cx - 4, cy, color);
            line(cx + 4, cy, cx + 14, cy, color);
            line(cx, cy - 14, cx, cy - 4, color);
            line(cx, cy + 4, cx, cy + 14, color);
        } else if (tabIndex == 3) {
            for (int n = 0; n <= 8; n++) {
                double a = Math.PI + n * Math.PI / 8;
                line(cx + (int)(11 * Math.cos(a)), cy + (int)(11 * Math.sin(a)),
                        cx + (int)(8 * Math.cos(a)), cy + (int)(8 * Math.sin(a)), color);
            }
            line(cx - 11, cy + 1, cx + 11, cy + 1, color);
            line(cx, cy, cx + 6, cy - 7, color);
        } else {
            line(cx - 12, cy - 5, cx + 11, cy - 5, color);
            line(cx + 11, cy - 5, cx + 6, cy - 9, color);
            line(cx + 11, cy - 5, cx + 6, cy - 1, color);
            line(cx + 12, cy + 5, cx - 11, cy + 5, color);
            line(cx - 11, cy + 5, cx - 6, cy + 1, color);
            line(cx - 11, cy + 5, cx - 6, cy + 9, color);
        }
    }

    private void line(int x1, int y1, int x2, int y2, int color) {
        float r = (color >> 16 & 255) / 255f, g = (color >> 8 & 255) / 255f,
                b = (color & 255) / 255f;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(r, g, b, 1f);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2i(x1, y1);
        GL11.glVertex2i(x2, y2);
        GL11.glEnd();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void circle(int cx, int cy, int radius, int color) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8, b = (i + 1) * Math.PI / 8;
            line(cx + (int)(radius * Math.cos(a)), cy + (int)(radius * Math.sin(a)),
                    cx + (int)(radius * Math.cos(b)), cy + (int)(radius * Math.sin(b)), color);
        }
    }

    private void drawModGrid(int mx, int my) {
        List<String> mods = filtered();
        int x = left() + 10, y0 = contentTop();
        for (int i = scroll * 4; i < mods.size(); i++) {
            int row = i / 4 - scroll, col = i % 4;
            int y = y0 + row * 40;
            if (y >= contentBottom()) break;
            String name = mods.get(i);
            int bx = x + col * colWidth(), bw = colWidth() - 2;
            boolean hover = mx >= bx && mx < bx + bw && my >= y && my < y + 38;
            Gui.drawRect(bx, y, bx + bw, y + 38, hover ? 0xCB483452 : 0xBE0C0C0F);
            Gui.drawRect(bx, y, bx + bw, y + 3,
                    isAvailable(name) ? (enabled(name) ? 0xFF00880C : 0xFF9B171E) : 0xFF55515B);
            drawCenteredString(fontRendererObj, name, bx + bw / 2, y + 16, 0xFFFFFFFF);
        }
    }

    private void drawModDetail(int mx, int my) {
        int x = left() + 11, y = contentTop() + 7;
        BaseModule module = module(selected);
        boolean available = isAvailable(selected);
        Gui.drawRect(x, y, x + 38, y + 14, available && enabled(selected) ? 0xFF287B7C : 0xFF424047);
        drawCenteredString(fontRendererObj, available && enabled(selected) ? "ON" : "OFF",
                x + 19, y + 3, 0xFFFFFFFF);
        Gui.drawRect(x + 44, contentTop(), x + 45, contentBottom(), PURPLE);
        fontRendererObj.drawString("OPTIONS", x + 54, y, PURPLE);
        if (!available) {
            fontRendererObj.drawStringWithShadow("This mod needs a Ruin implementation.",
                    x + 54, y + 25, 0xFFB8AEBF);
            return;
        }
        if ("CROSSHAIR".equals(selected)) {
            drawCrosshairDetail(x + 54, y + 24);
            return;
        }
        if ("LIQUID RENDERING".equals(selected)) {
            drawLiquidDetail(x + 54, y + 24);
            return;
        }
        if ("ARMOR HUD".equals(selected)) {
            drawArmorHudDetail(x + 54, y + 24);
            return;
        }
        if ("CHAT POSITION".equals(selected)) {
            fontRendererObj.drawString("CHAT X", x + 54, y + 26, 0xFFFFFFFF);
            drawSimpleSlider("CHAT X", y + 25);
            fontRendererObj.drawString("CHAT Y", x + 54, y + 52, 0xFFFFFFFF);
            drawSimpleSlider("CHAT Y", y + 51);
            fontRendererObj.drawString("Move chat right and up from its normal position.",
                    x + 54, y + 82, 0xFFB8AEBF);
            return;
        }
        if (module == null) {
            fontRendererObj.drawStringWithShadow("Click ON/OFF to toggle this feature.",
                    x + 54, y + 25, 0xFFB8AEBF);
            return;
        }
        int row = 0;
        for (BaseValue value : module.getValues()) {
            if (!value.isVisible()) continue;
            int ry = y + 21 + row++ * 20 - scroll * 20;
            if (ry < contentTop() || ry > contentBottom() - 15) continue;
            int rx = x + 54;
            fontRendererObj.drawString(value.getName().toUpperCase(Locale.ROOT), rx, ry + 4, 0xFFE6E4E8);
            if (value instanceof OptionValue) {
                boolean on = ((OptionValue)value).getValue();
                Gui.drawRect(left() + panelWidth() - 29, ry + 2,
                        left() + panelWidth() - 15, ry + 16, on ? 0xFF45B9C4 : 0xFF55515A);
            } else if (value instanceof ModeValue) {
                drawCenteredString(fontRendererObj, ((ModeValue)value).getMode(),
                        left() + panelWidth() - 65, ry + 4, 0xFFFFFFFF);
            } else if (value instanceof SliderValue) {
                SliderValue slider = (SliderValue)value;
                int sx = left() + panelWidth() - 108, sw = 90;
                Gui.drawRect(sx, ry + 11, sx + sw, ry + 14, 0xFF382943);
                int fill = Math.round(sw * (slider.getValue() - slider.getMinimum()) /
                        Math.max(0.001f, slider.getMaximum() - slider.getMinimum()));
                Gui.drawRect(sx, ry + 11, sx + fill, ry + 14, PURPLE);
                fontRendererObj.drawString(String.format(Locale.ROOT, "%.1f", slider.getValue()),
                        sx, ry + 1, 0xFFFFFFFF);
            }
        }
    }

    private static final int[] CROSSHAIR_COLORS = {
            0xFFFFFF, 0xFFFF4C, 0xFFFF39, 0xFFFF5D, 0xFF42DF, 0x43F5F5,
            0xFF67F6, 0xD8D8D8, 0x8D98A2, 0xFFA500, 0x8F00E8, 0xB80025,
            0x08A7BA, 0x00B43E, 0x102FB8, 0x080B11
    };
    private static final String[] CROSSHAIR_FIELDS = {
            "BOUNCE", "THICKNESS", "SIZE", "GAP", "DOT SIZE"
    };
    private static final int[] CROSSHAIR_FIELD_Y = {72, 90, 108, 126, 162};

    private int crosshairMin(String field) { return "BOUNCE".equals(field) || "GAP".equals(field) ? 0 : 1; }
    private int crosshairMax(String field) {
        return "BOUNCE".equals(field) ? 20 : "SIZE".equals(field) ? 12
                : "GAP".equals(field) ? 12 : "THICKNESS".equals(field) ? 4 : 5;
    }
    private int crosshairDefault(String field) {
        return "BOUNCE".equals(field) ? 10 : "SIZE".equals(field) ? 6
                : "GAP".equals(field) ? 7 : "THICKNESS".equals(field) ? 1 : 2;
    }

    private void drawCrosshairDetail(int x, int y) {
        fontRendererObj.drawString("USE CUSTOM", x, y + 3, 0xFFEDEBED);
        drawCheckbox(x + 90, y + 2, CosmicExtras.customCrosshair());
        fontRendererObj.drawString("COLOR", x, y + 21, 0xFFEDEBED);
        int paletteX = left() + panelWidth() - 197;
        int selectedColor = CosmicExtras.crosshairColor() & 0xFFFFFF;
        for (int i = 0; i < CROSSHAIR_COLORS.length; i++) {
            int cx = paletteX + i * 11;
            Gui.drawRect(cx - 1, y + 19, cx + 10, y + 31,
                    selectedColor == CROSSHAIR_COLORS[i] ? 0xFFFFFFFF : 0xFF55515B);
            Gui.drawRect(cx, y + 20, cx + 9, y + 30, 0xFF000000 | CROSSHAIR_COLORS[i]);
        }
        fontRendererObj.drawString("BORDER", x, y + 39, 0xFFEDEBED);
        drawCheckbox(x + 90, y + 38, CosmicExtras.crosshairOption("BORDER", true));
        fontRendererObj.drawString("DYNAMIC", x, y + 57, 0xFFEDEBED);
        drawCheckbox(x + 90, y + 56, CosmicExtras.crosshairOption("DYNAMIC", false));
        fontRendererObj.drawString("DOT", x, y + 147, 0xFFEDEBED);
        drawCheckbox(x + 90, y + 146, CosmicExtras.crosshairOption("DOT", true));
        for (int i = 0; i < CROSSHAIR_FIELDS.length; i++) {
            String field = CROSSHAIR_FIELDS[i];
            int ry = y + CROSSHAIR_FIELD_Y[i];
            int min = crosshairMin(field), max = crosshairMax(field);
            int value = CosmicExtras.crosshairValue(field, crosshairDefault(field), min, max);
            String label = "BOUNCE".equals(field) ? "DYNAMIC BOUNCE AMOUNT"
                    : "SIZE".equals(field) ? "LENGTH" : field;
            fontRendererObj.drawString(label, x, ry + 3, 0xFFEDEBED);
            int barX = left() + panelWidth() - 124, barW = 105;
            Gui.drawRect(barX, ry + 8, barX + barW, ry + 12, 0xFF382943);
            Gui.drawRect(barX, ry + 8, barX + Math.round(barW * (value - min) / (float)(max - min)),
                    ry + 12, PURPLE);
            String number = "BOUNCE".equals(field) ? String.format(Locale.ROOT, "%.1f", value / 10f)
                    : Integer.toString(value);
            fontRendererObj.drawString(number, barX - 28, ry + 3, 0xFFFFFFFF);
        }
    }

    private void drawCheckbox(int x, int y, boolean on) {
        Gui.drawRect(x, y, x + 11, y + 11, on ? 0xFF45BFC7 : 0xFF38666A);
        if (on) fontRendererObj.drawString("+", x + 2, y + 1, 0xFF202428);
    }

    private static final String[] LIQUID_ROWS = {
            "RENDER WATER", "WATER OPACITY", "SHOW WATER EDGES", "UNDERWATER OVERLAY",
            "WATER FOG", "WATER ANIMATION SPEED", "RENDER LAVA", "LAVA OPACITY",
            "SHOW LAVA EDGES", "LAVA OVERLAY", "LAVA FOG", "LAVA ANIMATION SPEED",
            "TOGGLE LIQUID RENDERING"
    };

    private void drawLiquidDetail(int x, int y) {
        for (int i = 0; i < LIQUID_ROWS.length; i++) {
            int ry = y + i * 20 - scroll * 20;
            if (ry < contentTop() || ry > contentBottom() - 17) continue;
            String label = LIQUID_ROWS[i];
            boolean unimplemented = label.endsWith("EDGES");
            boolean toggle = label.startsWith("RENDER ") || label.endsWith("OVERLAY");
            fontRendererObj.drawString(label, x + (toggle ? 16 : 0), ry + 3,
                    unimplemented ? 0xFF89828E : 0xFFEDEBED);
            if (toggle) {
                drawCheckbox(x, ry + 2, CosmicExtras.liquidOption(label));
            } else if (label.endsWith("OPACITY")) {
                int value = CosmicExtras.liquidOpacity(label.startsWith("WATER") ? "WATER" : "LAVA");
                int sx = left() + panelWidth() - 124;
                Gui.drawRect(sx, ry + 8, sx + 105, ry + 12, 0xFF382943);
                Gui.drawRect(sx, ry + 8, sx + Math.round(value * 1.05f), ry + 12, PURPLE);
                fontRendererObj.drawString(value + "%", sx - 31, ry + 3, 0xFFFFFFFF);
            } else if (label.endsWith("ANIMATION SPEED")) {
                int value = CosmicExtras.liquidAnimationSpeed(label.startsWith("WATER") ? "WATER" : "LAVA");
                int sx = left() + panelWidth() - 124;
                Gui.drawRect(sx, ry + 8, sx + 105, ry + 12, 0xFF382943);
                Gui.drawRect(sx, ry + 8, sx + Math.round(value * 105f / 200f), ry + 12, PURPLE);
                fontRendererObj.drawString(value + "%", sx - 31, ry + 3, 0xFFFFFFFF);
            } else if (label.endsWith("FOG")) {
                int sx = left() + panelWidth() - 124;
                Gui.drawRect(sx, ry + 1, sx + 105, ry + 16, 0xCC08070B);
                drawCenteredString(fontRendererObj,
                        "<  " + CosmicExtras.liquidFog(label.startsWith("WATER") ? "WATER" : "LAVA") + "  >",
                        sx + 52, ry + 4, 0xFFFFFFFF);
            } else if ("TOGGLE LIQUID RENDERING".equals(label)) {
                int sx = left() + panelWidth() - 124;
                Gui.drawRect(sx, ry + 1, sx + 105, ry + 16, 0xCC08070B);
                String keyName = waitingLiquidBind ? "PRESS KEY"
                        : CosmicExtras.liquidKey() == Keyboard.KEY_NONE ? "NONE"
                        : Keyboard.getKeyName(CosmicExtras.liquidKey());
                drawCenteredString(fontRendererObj, keyName, sx + 52, ry + 4, 0xFFFFFFFF);
            }
        }
    }

    private void drawArmorHudDetail(int x, int y) {
        fontRendererObj.drawString("GENERAL", x, y, PURPLE);
        fontRendererObj.drawString("SCALE", x + 3, y + 19, 0xFFFFFFFF);
        float scale = client.ashido.base.render.ui.clickgui.HudLayout.scale(
                client.ashido.base.render.ui.clickgui.HudLayout.ARMOR);
        int sx = left() + panelWidth() - 116;
        Gui.drawRect(sx, y + 23, sx + 100, y + 27, 0xFF382943);
        Gui.drawRect(sx, y + 23, sx + (int)(100 * (scale - .5f) / 1.5f), y + 27, PURPLE);
        fontRendererObj.drawString(String.format(Locale.ROOT, "%.1f", scale), sx - 29, y + 19, 0xFFFFFFFF);
        Gui.drawRect(x, y + 47, x + 110, y + 64, 0xAA5E3A70);
        fontRendererObj.drawString("EDIT HUD POSITION", x + 6, y + 52, 0xFFFFFFFF);
    }

    private void drawSimpleSlider(String key, int y) {
        int sx = left() + panelWidth() - 125;
        int value = CosmicExtras.intensity(key, 0);
        Gui.drawRect(sx, y + 7, sx + 105, y + 11, 0xFF35243F);
        Gui.drawRect(sx, y + 7, sx + Math.round(value * 105f / 200f), y + 11, PURPLE);
        fontRendererObj.drawString(Integer.toString(value), sx - 30, y + 3, 0xFFFFFFFF);
    }

    private void drawSettings(int mx, int my) {
        String[] rows = settingRows();
        int x = left() + 14;
        for (int i = 0; i < rows.length; i++) {
            int y = contentTop() + 4 + i * 18 - scroll * 18;
            if (y < contentTop() || y > contentBottom() - 14) continue;
            String label = rows[i];
            boolean heading = label.endsWith("CONFIGURATION") || label.equals("GENERAL")
                    || label.equals("LIGHTING") || label.equals("ENTITIES")
                    || label.equals("MISCELLANEOUS") || label.equals("ENHANCEMENTS")
                    || label.equals("PARTICLES")
                    || label.equals("GLINT MODIFIER") || label.equals("COOLDOWNS")
                    || label.equals("TOOLTIPS");
            if (heading) {
                fontRendererObj.drawString(label, x, y + 2, PURPLE);
                Gui.drawRect(x, y + 14, left() + panelWidth() - 17, y + 15, 0xFF3F2D48);
            } else {
                fontRendererObj.drawString(label, x + 18, y + 4,
                        editableSetting(label) ? 0xFFEDEBED : 0xFF89828E);
                Boolean state = settingState(label);
                if (state != null) {
                    Gui.drawRect(x + 2, y + 3, x + 12, y + 13, state ? 0xFF45BFC7 : 0xFF38666A);
                    if (state) fontRendererObj.drawString("+", x + 4, y + 2, 0xFF202428);
                }
                if ("FIRST PERSON FIRE EFFECT".equals(label)) {
                    int bx = left() + panelWidth() - 128;
                    Gui.drawRect(bx, y + 1, bx + 107, y + 16, 0xCC08070B);
                    drawCenteredString(fontRendererObj, "<  " + CosmicExtras.firstPersonFireEffect() + "  >",
                            bx + 53, y + 4, 0xFFFFFFFF);
                }
                if (isSettingSlider(label)) drawSettingSlider(label, y);
            }
        }
    }

    private void drawSettingSlider(String label, int y) {
        int sx = left() + panelWidth() - 201, sw = 180;
        float fraction;
        String value;
        if ("HUD SCALE".equals(label)) {
            fraction = (HUD.hudScale.getValue() - .7f) / .3f;
            value = String.format(Locale.ROOT, "%.2f", HUD.hudScale.getValue());
        } else if (isRenderDistance(label)) {
            int distance = CosmicExtras.renderDistance(label);
            fraction = (distance - 8) / 120f;
            value = Integer.toString(distance);
        } else if (isHeldItemScale(label)) {
            int percent = Math.max(50, Math.min(150, CosmicExtras.intensity(label, 100)));
            fraction = (percent - 50) / 100f;
            value = String.format(Locale.ROOT, "%.2f", percent / 100f);
        } else {
            int tint = CosmicExtras.intensity(label, "ITEM TINT INTENSITY".equals(label) ? 170 : 176);
            fraction = tint / 200f;
            value = Integer.toString(tint);
        }
        Gui.drawRect(sx, y + 6, sx + sw, y + 13, 0xFF35243F);
        Gui.drawRect(sx, y + 6, sx + Math.round(sw * fraction), y + 13, PURPLE);
        fontRendererObj.drawString(value, sx - 30, y + 4, 0xFFFFFFFF);
    }

    private boolean isHeldItemScale(String label) {
        return "SWORD SCALE".equals(label) || "AXE SCALE".equals(label);
    }

    private boolean isSettingSlider(String label) {
        return isHeldItemScale(label) || isRenderDistance(label)
                || "ITEM TINT INTENSITY".equals(label)
                || "ARMOR TINT INTENSITY".equals(label) || "HUD SCALE".equals(label);
    }

    private boolean isRenderDistance(String label) {
        return "MAXIMUM ENTITY DISTANCE".equals(label)
                || "MAXIMUM BLOCK ENTITY DISTANCE".equals(label)
                || "MAXIMUM CHEST DISTANCE".equals(label)
                || "MAXIMUM TILE ENTITY DISTANCE".equals(label);
    }

    private String[] settingRows() {
        String[][] labels = {
                {},
                {"MOD CONFIGURATION", "REPLACE MINECRAFT BUTTONS AND FONT", "SHOW FACTION FOCUSED PLAYERS",
                        "FOCUSED PLAYER INDICATOR COLOR", "ADVANCED SETTINGS", "GLINT MODIFIER",
                        "SHINY POTS", "SHOW ITEM GLINT", "ITEM TINT INTENSITY",
                        "SHOW ARMOR GLINT", "ARMOR TINT INTENSITY", "WAYPOINT CONFIGURATION"},
                {"GENERAL", "HUD SCALE", "COMPASS", "SWORD SCALE", "AXE SCALE", "SHOW TITAN ATTRIBUTE SKIN",
                        "SHOW HEALTH VIGNETTE", "FIRST PERSON FIRE EFFECT", "HEALTH DISPLAY",
                        "WHITE WITHER HEARTS", "DISABLE SCREEN DARKENING BEHIND INVENTORIES",
                        "ALWAYS KEEP INVENTORY CENTERED", "SHADE ARMORSETS", "SHOW OUTLINES",
                        "SHOW WORLD ZONES", "ZONE OPACITY", "COOLDOWNS", "SHOW COOLDOWN LABEL ON ITEMS",
                        "COOLDOWN LABEL COLOR", "TOOLTIPS", "SCROLLABLE TOOLTIPS"},
                {"GENERAL", "PRESET", "SMART PERFORMANCE HANDLING", "GAMMA", "LIGHTING",
                        "DISABLE SKY LIGHTING", "DISABLE BLOCK LIGHTING", "ENTITIES",
                        "MAXIMUM ENTITY DISTANCE", "MAXIMUM BLOCK ENTITY DISTANCE",
                        "MAXIMUM CHEST DISTANCE", "MAXIMUM TILE ENTITY DISTANCE",
                        "DISABLE FIRE EFFECT", "DISABLE SHADOW",
                        "DISABLE ITEM RENDERING", "DISABLE MOBS IN SPAWNERS",
                        "DISABLE ITEM FRAME RENDERING", "DISABLE PAINTING RENDERING",
                        "PARTICLES", "DISABLE LIQUID PARTICLES", "DISABLE REDSTONE PARTICLES",
                        "DISABLE SMOKE PARTICLES", "DISABLE FLAME PARTICLES",
                        "DISABLE PVP PARTICLES", "DISABLE BLOCK-BREAK PARTICLES",
                        "DISABLE POTION PARTICLES", "DISABLE WEATHER PARTICLES",
                        "MISCELLANEOUS", "HIDE CHAT BACKGROUND", "ENHANCEMENTS",
                        "IMPROVED CHUNK CULLING", "BETTER MINIMAP PERFORMANCE", "BETTER SIGN RENDERING",
                        "IMPROVED ITEM RENDERING", "ENTITY CULLING", "TILE ENTITY CULLING",
                        "DISTANT BLOCK ENTITIES", "PARTICLE CULLING"}
        };
        return labels[tab];
    }

    private void drawProfiles(int mx, int my) {
        int y = contentTop() + 5;
        List<String> names = ConfigManager.names();
        for (int n = scroll; n < names.size(); n++) {
            String name = names.get(n);
            if (y > contentBottom() - 18) break;
            Gui.drawRect(left() + 12, y, left() + panelWidth() - 17, y + 17, 0xB7191720);
            fontRendererObj.drawString(name, left() + 19, y + 5, 0xFFFFFFFF);
            y += 21;
        }
    }

    private List<String> filtered() {
        String query = search == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<String>();
        for (String name : MODS) if (name.toLowerCase(Locale.ROOT).contains(query)) out.add(name);
        return out;
    }

    private BaseModule module(String name) {
        if (name == null) return null;
        String mapped;
        switch (name) {
            case "AUTO CLICKER": mapped = "AutoClicker"; break;
            case "COMBAT TEXT": mapped = "Hit Splats"; break;
            case "COOLDOWN HUD": mapped = "Cosmic Cooldowns"; break;
            case "EMOTES": mapped = "TakeTheL"; break;
            case "ITEM PHYSICS": mapped = "Item Physics"; break;
            case "PING ALLIES": mapped = "PingAllies"; break;
            case "ROAM": mapped = "Freecam"; break;
            case "TARGET HEALTH BAR": mapped = "TargetHud"; break;
            case "TOGGLE SPRINT": mapped = "Sprint"; break;
            case "VOICE CHAT": mapped = "Voice Chat"; break;
            default: return null;
        }
        return ModuleManager.getMod(mapped);
    }

    private OptionValue hudOption(String name) {
        if (name == null) return null;
        switch (name) {
            case "ARMOR HUD": return HUD.aHUD;
            case "COMPASS": return HUD.compass;
            case "INFORMATION HUD": return HUD.informationHud;
            case "KEY STROKES": return HUD.keystrokes;
            case "HEALTH DISPLAY": return HUD.crosshairHealth;
            default: return null;
        }
    }

    private boolean isAvailable(String name) {
        return module(name) != null || hudOption(name) != null || CosmicExtras.supports(name);
    }
    private boolean enabled(String name) {
        BaseModule mod = module(name);
        if (mod != null) return mod.isEnabled();
        OptionValue opt = hudOption(name);
        return opt != null ? opt.getValue() : CosmicExtras.enabled(name);
    }
    private void toggle(String name) {
        BaseModule mod = module(name);
        if (mod != null) mod.toggle();
        else {
            OptionValue opt = hudOption(name);
            if (opt != null) opt.toggle();
            else CosmicExtras.setEnabled(name, !CosmicExtras.enabled(name));
        }
        ModuleManager.saveAsync();
        if ("LIQUID RENDERING".equals(name) && mc.renderGlobal != null) mc.renderGlobal.loadRenderers();
    }
    private Boolean settingState(String label) {
        switch (label) {
            case "COMPASS": return HUD.compass.getValue();
            case "SHINY POTS": return GlintSettings.POTIONS.isEnabled();
            case "SHOW ITEM GLINT": return GlintSettings.INVENTORY.isEnabled();
            case "SHOW ARMOR GLINT": return GlintSettings.PLAYER_ARMOR.isEnabled();
            case "HEALTH DISPLAY": return HUD.crosshairHealth.getValue();
            case "SHOW OUTLINES": {
                BaseModule outlines = ModuleManager.getMod("Block Outlines");
                return outlines == null ? null : outlines.isEnabled();
            }
            case "DISABLE SCREEN DARKENING BEHIND INVENTORIES":
            case "HIDE CHAT BACKGROUND":
            case "DISABLE FIRE EFFECT":
            case "DISABLE SHADOW":
            case "DISABLE ITEM RENDERING":
            case "DISABLE POTION PARTICLES":
            case "DISABLE LIQUID PARTICLES":
            case "DISABLE REDSTONE PARTICLES":
            case "DISABLE SMOKE PARTICLES":
            case "DISABLE FLAME PARTICLES":
            case "DISABLE PVP PARTICLES":
            case "DISABLE BLOCK-BREAK PARTICLES":
            case "DISABLE MOBS IN SPAWNERS":
            case "DISABLE ITEM FRAME RENDERING":
            case "DISABLE PAINTING RENDERING":
            case "DISABLE WEATHER PARTICLES": return CosmicExtras.enabled(label);
            case "GAMMA": {
                BaseModule brightness = ModuleManager.getMod("Brightness");
                return brightness == null ? null : brightness.isEnabled();
            }
            default: return null;
        }
    }

    private boolean editableSetting(String label) {
        return settingState(label) != null || isSettingSlider(label)
                || "FIRST PERSON FIRE EFFECT".equals(label);
    }

    private void scissor(int x, int y, int w, int h) {
        int scale = new net.minecraft.client.gui.ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * scale, (height - y - h) * scale, w * scale, h * scale);
    }

    @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
        int navY = top() - 51, navX = width / 2 - 125;
        if (button == 0 && mx >= navX && mx < navX + 250 && my >= navY && my < navY + 40) {
            tab = (mx - navX) / 50; scroll = 0; selected = null; waitingLiquidBind = false; return;
        }
        if (tab == 0 && search != null) {
            search.mouseClicked(mx, my, button);
            if (search.isFocused()) return;
        }
        if (button != 0) return;
        if (tab == 0 && selected != null && mx >= left() && mx < left() + 22
                && my >= top() && my < top() + 24) {
            selected = null; scroll = 0; waitingLiquidBind = false; return;
        }
        if (mx >= left() + panelWidth() - 9 && mx < left() + panelWidth()
                && my >= contentTop() && my < contentBottom()) {
            scroll = Math.round(maxScroll() * (my - contentTop()) /
                    (float)Math.max(1, contentBottom() - contentTop()));
            return;
        }
        if (mx < left() || mx >= left() + panelWidth() || my < contentTop() || my >= contentBottom()) return;
        if (tab == 0 && selected == null) {
            int col = (mx - left() - 10) / colWidth();
            int row = (my - contentTop()) / 40 + scroll;
            int index = row * 4 + col;
            List<String> mods = filtered();
            if (col >= 0 && col < 4 && index >= 0 && index < mods.size()) {
                selected = mods.get(index); scroll = 0;
            }
        } else if (tab == 0) {
            if (mx < left() + 51 && my < contentTop() + 28 && isAvailable(selected)) {
                toggle(selected); return;
            }
            if ("LIQUID RENDERING".equals(selected)) {
                if (my < contentTop() + 31) return;
                int row = (my - contentTop() - 31) / 20 + scroll;
                if (row >= 0 && row < LIQUID_ROWS.length && mx >= left() + 65) {
                    String label = LIQUID_ROWS[row];
                    if (label.startsWith("RENDER ") || label.endsWith("OVERLAY")) {
                        CosmicExtras.toggleLiquidOption(label);
                        if (label.startsWith("RENDER ") && mc.renderGlobal != null) mc.renderGlobal.loadRenderers();
                    } else if (label.endsWith("FOG")) {
                        CosmicExtras.cycleLiquidFog(label.startsWith("WATER") ? "WATER" : "LAVA");
                    } else if (label.endsWith("OPACITY") && mx >= left() + panelWidth() - 124) {
                        draggingSetting = "LIQUID " + (label.startsWith("WATER") ? "WATER" : "LAVA");
                        updateSettingSlider(mx);
                    } else if (label.endsWith("ANIMATION SPEED") && mx >= left() + panelWidth() - 124) {
                        draggingSetting = "LIQUID ANIMATION " + (label.startsWith("WATER") ? "WATER" : "LAVA");
                        updateSettingSlider(mx);
                    } else if ("TOGGLE LIQUID RENDERING".equals(label)) {
                        waitingLiquidBind = true;
                    }
                }
                return;
            }
            if ("CROSSHAIR".equals(selected)) {
                int detailY = contentTop() + 31;
                if (my >= detailY && my < detailY + 18 && mx >= left() + 65) {
                    CosmicExtras.setCustomCrosshair(!CosmicExtras.customCrosshair()); return;
                }
                int paletteX = left() + panelWidth() - 197;
                if (my >= detailY + 19 && my < detailY + 32
                        && mx >= paletteX && mx < paletteX + CROSSHAIR_COLORS.length * 11) {
                    CosmicExtras.setCrosshairColor(CROSSHAIR_COLORS[(mx - paletteX) / 11]);
                    CosmicExtras.setCustomCrosshair(true);
                    return;
                }
                if (my >= detailY + 36 && my < detailY + 54) {
                    CosmicExtras.toggleCrosshairOption("BORDER", true); return;
                }
                if (my >= detailY + 54 && my < detailY + 72) {
                    CosmicExtras.toggleCrosshairOption("DYNAMIC", false); return;
                }
                if (my >= detailY + 144 && my < detailY + 162) {
                    CosmicExtras.toggleCrosshairOption("DOT", true); return;
                }
                for (int i = 0; i < CROSSHAIR_FIELDS.length; i++) {
                    int ry = detailY + CROSSHAIR_FIELD_Y[i];
                    if (my >= ry && my < ry + 18 && mx >= left() + panelWidth() - 124) {
                        draggingSetting = "CROSSHAIR " + CROSSHAIR_FIELDS[i];
                        updateSettingSlider(mx);
                        CosmicExtras.setCustomCrosshair(true);
                        return;
                    }
                }
                return;
            }
            if ("ARMOR HUD".equals(selected)) {
                int detailY = contentTop() + 31;
                if (my >= detailY + 19 && my <= detailY + 31 && mx >= left() + panelWidth() - 116) {
                    draggingSetting = "ARMOR HUD SCALE"; updateSettingSlider(mx); return;
                }
                if (my >= detailY + 47 && my <= detailY + 64
                        && mx >= left() + 65 && mx <= left() + 175) {
                    mc.displayGuiScreen(new client.ashido.base.render.ui.clickgui.HudEditorGui(this));
                    return;
                }
            }
            if ("CHAT POSITION".equals(selected) && mx >= left() + panelWidth() - 125) {
                int detailY = contentTop() + 7;
                if (my >= detailY + 25 && my <= detailY + 40) draggingSetting = "CHAT X";
                else if (my >= detailY + 51 && my <= detailY + 66) draggingSetting = "CHAT Y";
                if (draggingSetting != null) { updateSettingSlider(mx); return; }
            }
            BaseModule mod = module(selected);
            if (mod != null && mx > left() + 65) {
                int row = (my - contentTop() - 28) / 20 + scroll;
                List<BaseValue> visible = new ArrayList<BaseValue>();
                for (BaseValue value : mod.getValues()) if (value.isVisible()) visible.add(value);
                if (row >= 0 && row < visible.size()) {
                    BaseValue value = visible.get(row);
                    if (value instanceof OptionValue) ((OptionValue)value).toggle();
                    else if (value instanceof ModeValue) ((ModeValue)value).next();
                    else if (value instanceof SliderValue) {
                        dragging = (SliderValue)value; updateSlider(mx);
                    }
                    ModuleManager.saveAsync();
                }
            }
        } else if (tab == 4) {
            int index = (my - contentTop() - 5) / 21 + scroll;
            List<String> names = ConfigManager.names();
            if (index >= 0 && index < names.size()) {
                try { ConfigManager.load(names.get(index)); }
                catch (Exception error) { System.err.println("[Ruin] Config load failed: " + error); }
            }
        } else {
            int row = (my - contentTop() - 4) / 18 + scroll;
            String[] entries = settingRows();
            if (row >= 0 && row < entries.length) {
                String label = entries[row];
                if (label.equals("COMPASS")) { HUD.compass.toggle(); ModuleManager.saveAsync(); }
                else if (label.equals("SHINY POTS")) GlintSettings.POTIONS.toggle();
                else if (label.equals("SHOW ITEM GLINT")) GlintSettings.INVENTORY.toggle();
                else if (label.equals("SHOW ARMOR GLINT")) GlintSettings.PLAYER_ARMOR.toggle();
                else if (label.equals("HEALTH DISPLAY")) { HUD.crosshairHealth.toggle(); ModuleManager.saveAsync(); }
                else if (label.equals("SHOW OUTLINES") && ModuleManager.getMod("Block Outlines") != null) {
                    ModuleManager.getMod("Block Outlines").toggle(); ModuleManager.saveAsync();
                }
                else if (label.equals("FIRST PERSON FIRE EFFECT"))
                    CosmicExtras.cycleFirstPersonFireEffect();
                else if (label.equals("DISABLE SCREEN DARKENING BEHIND INVENTORIES")
                        || label.equals("HIDE CHAT BACKGROUND")
                        || label.equals("DISABLE FIRE EFFECT")
                        || label.equals("DISABLE SHADOW")
                        || label.equals("DISABLE ITEM RENDERING")
                        || label.equals("DISABLE MOBS IN SPAWNERS")
                        || label.equals("DISABLE ITEM FRAME RENDERING")
                        || label.equals("DISABLE PAINTING RENDERING")
                        || label.equals("DISABLE LIQUID PARTICLES")
                        || label.equals("DISABLE REDSTONE PARTICLES")
                        || label.equals("DISABLE SMOKE PARTICLES")
                        || label.equals("DISABLE FLAME PARTICLES")
                        || label.equals("DISABLE PVP PARTICLES")
                        || label.equals("DISABLE BLOCK-BREAK PARTICLES")
                        || label.equals("DISABLE POTION PARTICLES")
                        || label.equals("DISABLE WEATHER PARTICLES"))
                    CosmicExtras.setEnabled(label, !CosmicExtras.enabled(label));
                else if (label.equals("GAMMA") && ModuleManager.getMod("Brightness") != null) {
                    ModuleManager.getMod("Brightness").toggle(); ModuleManager.saveAsync();
                }
                else if (isSettingSlider(label)) {
                    draggingSetting = label; updateSettingSlider(mx);
                }
            }
        }
    }

    private void updateSettingSlider(int mx) {
        if (draggingSetting == null) return;
        if (draggingSetting.startsWith("LIQUID ANIMATION ")) {
            int sx = left() + panelWidth() - 124;
            float fraction = Math.max(0f, Math.min(1f, (mx - sx) / 105f));
            CosmicExtras.setLiquidAnimationSpeed(draggingSetting.substring("LIQUID ANIMATION ".length()),
                    Math.round(fraction * 200f));
            return;
        }
        if (draggingSetting.startsWith("LIQUID ")) {
            int sx = left() + panelWidth() - 124;
            float fraction = Math.max(0f, Math.min(1f, (mx - sx) / 105f));
            CosmicExtras.setLiquidOpacity(draggingSetting.substring("LIQUID ".length()),
                    Math.round(fraction * 100f));
            return;
        }
        if (draggingSetting.startsWith("CROSSHAIR ")) {
            String field = draggingSetting.substring("CROSSHAIR ".length());
            int sx = left() + panelWidth() - 124;
            float fraction = Math.max(0f, Math.min(1f, (mx - sx) / 105f));
            int min = crosshairMin(field), max = crosshairMax(field);
            CosmicExtras.setCrosshairValue(field, min + Math.round(fraction * (max - min)), min, max);
            return;
        }
        if ("ARMOR HUD SCALE".equals(draggingSetting)) {
            int sx = left() + panelWidth() - 116;
            float fraction = Math.max(0f, Math.min(1f, (mx - sx) / 100f));
            client.ashido.base.render.ui.clickgui.HudLayout.scale(
                    client.ashido.base.render.ui.clickgui.HudLayout.ARMOR,
                    Math.round((.5f + 1.5f * fraction) * 10f) / 10f);
            return;
        }
        if ("CHAT X".equals(draggingSetting) || "CHAT Y".equals(draggingSetting)) {
            int sx = left() + panelWidth() - 125;
            CosmicExtras.setIntensity(draggingSetting,
                    Math.round(Math.max(0f, Math.min(1f, (mx - sx) / 105f)) * 200f));
            return;
        }
        int sx = left() + panelWidth() - 201;
        float fraction = Math.max(0f, Math.min(1f, (mx - sx) / 180f));
        if ("HUD SCALE".equals(draggingSetting))
            HUD.hudScale.setValue(Math.round((.7f + .3f * fraction) * 20f) / 20f);
        else if (isRenderDistance(draggingSetting))
            CosmicExtras.setIntensity(draggingSetting, 8 + Math.round(fraction * 120f));
        else if (isHeldItemScale(draggingSetting))
            CosmicExtras.setIntensity(draggingSetting, 50 + Math.round(fraction * 100f));
        else CosmicExtras.setIntensity(draggingSetting, Math.round(fraction * 200));
    }

    private void updateSlider(int mx) {
        if (dragging == null) return;
        int sx = left() + panelWidth() - 108;
        float fraction = Math.max(0f, Math.min(1f, (mx - sx) / 90f));
        float raw = dragging.getMinimum() + fraction * (dragging.getMaximum() - dragging.getMinimum());
        float increment = Math.max(.001f, dragging.getIncrement());
        dragging.setValue(Math.max(dragging.getMinimum(), Math.min(dragging.getMaximum(),
                Math.round(raw / increment) * increment)));
    }

    @Override protected void mouseClickMove(int mx, int my, int button, long time) {
        if (button == 0 && dragging != null) updateSlider(mx);
        if (button == 0 && draggingSetting != null) updateSettingSlider(mx);
    }
    @Override protected void mouseReleased(int mx, int my, int button) {
        if (dragging != null || draggingSetting != null) {
            boolean rebuildLiquids = draggingSetting != null && draggingSetting.startsWith("LIQUID ")
                    && !draggingSetting.startsWith("LIQUID ANIMATION ");
            dragging = null; draggingSetting = null;
            client.ashido.base.render.ui.clickgui.HudLayout.save();
            CosmicExtras.saveSettings();
            ModuleManager.saveAsync();
            if (rebuildLiquids && mc.renderGlobal != null) mc.renderGlobal.loadRenderers();
        }
    }
    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll + (wheel < 0 ? 1 : -1)));
        }
    }
    @Override protected void keyTyped(char ch, int key) throws IOException {
        if (waitingLiquidBind) {
            waitingLiquidBind = false;
            if (key == Keyboard.KEY_BACK || key == Keyboard.KEY_DELETE) CosmicExtras.setLiquidKey(Keyboard.KEY_NONE);
            else if (key != Keyboard.KEY_ESCAPE) CosmicExtras.setLiquidKey(key);
            return;
        }
        if (key == Keyboard.KEY_ESCAPE) {
            if (selected != null) { selected = null; scroll = 0; }
            else mc.displayGuiScreen(parent);
            return;
        }
        if (search != null && search.isFocused()) {
            search.textboxKeyTyped(ch, key); scroll = 0; return;
        }
        super.keyTyped(ch, key);
    }
}
