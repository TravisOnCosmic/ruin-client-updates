package client.ashido.base.render.ui.clickgui;

import java.awt.Desktop;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.config.ConfigManager;
import client.ashido.base.render.ui.clickgui.util.Theme;
import client.ashido.base.target.Friend;
import client.ashido.base.target.Targets;
import client.ashido.base.utilities.RuinFonts;
import client.ashido.base.utilities.KeyboardUtils;
import client.ashido.base.value.BaseValue;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.waypoint.WayPoint;
import client.ashido.impl.waypoint.WaypointManager;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;

/** GameSense inspired card layout with a fixed tray for modules without values. */
public final class SkeetGridGui extends GuiScreen {
    private static final float SCALE = .66f;
    private static final float TEXT_SCALE = .9f;
    private static final int SIDE = 74, GAP = 8;
    private static final int BG = 0xFF101010, PANEL = 0xFF141414;
    private static final int EDGE = 0xFF343434, WHITE = 0xFFE8E8E8;
    private static final int GRAY = 0xFF888888;
    private static final int MODULE = 1, OPTION = 2, MODE = 3, SLIDER = 4, FONT = 5, CHOICE = 6;
    private static final int GEAR = 7, CLOSE = 8, COLOR_TOGGLE = 9, COLOR_BAR = 10, HUD_EDITOR = 11;
    private static final int EXTRA_FIELD = 12, EXTRA_ROW = 13, EXTRA_ACTION = 14;
    private static final String[] SETTINGS = {
            "Brightness", "AntiEffects", "Animations", "Block Outlines", "Item Physics"
    };
    private static final BaseModule.Type[] ORDER = {
            BaseModule.Type.COMBAT, BaseModule.Type.GHOST, BaseModule.Type.MOVEMENT,
            BaseModule.Type.RENDER, BaseModule.Type.HUD, BaseModule.Type.COSMIC, BaseModule.Type.EXPLOIT
    };

    private static final class Hit {
        final int kind, x1, y1, x2, y2;
        final BaseModule module;
        final BaseValue value;
        final String choice;
        Hit(int kind, int x1, int y1, int x2, int y2, BaseModule module, BaseValue value, String choice) {
            this.kind = kind; this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2;
            this.module = module; this.value = value; this.choice = choice;
        }
        boolean contains(int x, int y) { return x >= x1 && x < x2 && y >= y1 && y < y2; }
    }

    private final List<BaseModule.Type> tabs = new ArrayList<BaseModule.Type>();
    private final List<Hit> hits = new ArrayList<Hit>();
    private BaseModule.Type tab;
    private BaseModule binding;
    private boolean settings, dragging, waitingForBind;
    private int x, y, w, h, dx, dy, scroll, maxScroll, bareScroll, modeScroll, dropdownRows;
    private Hit draggingSlider, draggingColor, modeBox;
    private ModeValue openMode;
    private BaseModule popup;
    private int popupX, popupY, popupW, popupH, popupScroll, popupMaxScroll;
    private int extraPage, extraSelected = -1, extraScroll, focusedField;
    private String friendName = "", friendAlias = "", configName = "", waypointName = "";
    private String extraStatus = "";

    public SkeetGridGui() {
        VisualColors.load();
        for (BaseModule.Type type : ORDER) {
            for (BaseModule mod : ModuleManager.getModules()) {
                if (mod.getType() == type || type == BaseModule.Type.EXPLOIT
                        && mod.getType() == BaseModule.Type.PLAYER) {
                    tabs.add(type);
                    break;
                }
            }
        }
        if (!tabs.isEmpty()) tab = tabs.get(0);
    }

    @Override public void initGui() {
        super.initGui();
        w = Math.min(650, virtualWidth() - 16);
        h = Math.min(640, virtualHeight() - 16);
        if (x == 0 && y == 0) { x = (virtualWidth() - w) / 2; y = (virtualHeight() - h) / 2; }
        clamp();
        mc.mouseHelper.ungrabMouseCursor();
    }
    private void clamp() {
        x = Math.max(0, Math.min(virtualWidth() - w, x));
        y = Math.max(0, Math.min(virtualHeight() - h, y));
    }
    private int virtualWidth() { return (int)(width / SCALE); }
    private int virtualHeight() { return (int)(height / SCALE); }
    private int left() { return x + SIDE + 18; }
    private int right() { return x + w - 17; }
    private int tray() { return y + h - 78; }
    private int top() { return y + (settings ? 145 : 42); }
    private int bottom() { return tray() - 10; }
    private int columns() {
        int area = right() - left();
        return area >= 485 ? 3 : area >= 325 ? 2 : 1;
    }
    private int colWidth() { return (right() - left() - (columns() - 1) * GAP) / columns(); }
    private int tabStep() { return Math.max(39, Math.min(55, (h - 102) / Math.max(1, tabs.size() + 4))); }
    private int tabY(int index) { return y + 35 + index * tabStep(); }

    private boolean isSettings(BaseModule mod) {
        for (String name : SETTINGS) if (name.equalsIgnoreCase(mod.getName())) return true;
        return false;
    }
    private List<BaseModule> modules() {
        List<BaseModule> result = new ArrayList<BaseModule>();
        if (settings) {
            for (String name : SETTINGS) result.add(ModuleManager.getMod(name));
        } else {
            for (BaseModule mod : ModuleManager.getModules())
                if ((mod.getType() == tab || tab == BaseModule.Type.EXPLOIT
                        && mod.getType() == BaseModule.Type.PLAYER) && !isSettings(mod))
                    result.add(mod);
        }
        return result;
    }
    private List<BaseValue> values(BaseModule mod) {
        List<BaseValue> result = new ArrayList<BaseValue>();
        for (BaseValue value : mod.getValues()) if (value.isVisible()) result.add(value);
        return result;
    }
    private void text(String value, float x, float y, int color, float size) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0f);
        float fontScale = size * TEXT_SCALE / SCALE;
        GL11.glScalef(fontScale, fontScale, 1f);
        RuinFonts.ui().drawString(value, 0, 0, color, false);
        GL11.glPopMatrix();
    }
    private int width(String value, float size) {
        return Math.round(RuinFonts.ui().getStringWidth(value) * size * TEXT_SCALE / SCALE);
    }
    private String fit(String value, int pixels, float size) {
        return RuinFonts.ui().trimStringToWidth(value,
                Math.max(1, (int)(pixels * SCALE / (size * TEXT_SCALE))));
    }
    private void frame(int x1, int y1, int x2, int y2) {
        Gui.drawRect(x1, y1, x2, y2, 0xFF050505);
        Gui.drawRect(x1 + 1, y1 + 1, x2 - 1, y2 - 1, EDGE);
        Gui.drawRect(x1 + 2, y1 + 2, x2 - 2, y2 - 2, PANEL);
    }
    private void check(int px, int py, boolean on, boolean hover) {
        Gui.drawRect(px, py, px + 9, py + 9, 0xFF030303);
        drawGradientRect(px + 1, py + 1, px + 8, py + 8,
                hover ? 0xFF555555 : 0xFF464646, 0xFF292929);
        if (on) drawGradientRect(px + 1, py + 1, px + 8, py + 8,
                Theme.ACCENT_B, VisualColors.main());
    }
    private void hit(int kind, int x1, int y1, int x2, int y2,
            BaseModule mod, BaseValue value, String choice, boolean clip) {
        if (clip) {
            y1 = Math.max(popup != null ? popupY + (visual(popup) ? 114 : 34) : top(), y1);
            y2 = Math.min(popup != null ? popupY + popupH - 10 : bottom(), y2);
        }
        if (x2 > x1 && y2 > y1)
            hits.add(new Hit(kind, x1, y1, x2, y2, mod, value, choice));
    }
    private int cardHeight(List<BaseValue> vals) {
        int n = 41;
        for (int i = 0; i < vals.size(); i++) {
            BaseValue value = vals.get(i);
            if (value instanceof OptionValue) {
                if (i + 1 < vals.size() && vals.get(i + 1) instanceof OptionValue) i++;
                n += 18;
            } else if (value instanceof SliderValue) n += 27;
            else if (value instanceof ModeValue) n += 29;
        }
        return n;
    }
    private boolean visual(BaseModule mod) {
        return mod != null && (mod.getType() == BaseModule.Type.RENDER || mod.getType() == BaseModule.Type.HUD);
    }
    private int displayHeight(BaseModule mod) {
        return 41;
    }

    private static void line(float x1, float y1, float x2, float y2, float stroke) {
        GL11.glLineWidth(stroke);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(x1, y1); GL11.glVertex2f(x2, y2);
        GL11.glEnd();
    }
    private static void circle(float x, float y, float radius) {
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(x, y);
        for (int i = 0; i <= 16; i++) {
            double a = Math.PI * 2d * i / 16d;
            GL11.glVertex2d(x + Math.cos(a) * radius, y + Math.sin(a) * radius);
        }
        GL11.glEnd();
    }
    private static void gear(float cx, float cy, float radius, int color) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(((color >> 16) & 255) / 255f,
                ((color >> 8) & 255) / 255f, (color & 255) / 255f, 1f);
        GL11.glLineWidth(1.5f);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8d;
            GL11.glVertex2d(cx + Math.cos(a) * radius * .64,
                    cy + Math.sin(a) * radius * .64);
        }
        GL11.glEnd();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4d;
            line((float)(cx + Math.cos(a) * radius * .7),
                    (float)(cy + Math.sin(a) * radius * .7),
                    (float)(cx + Math.cos(a) * radius),
                    (float)(cy + Math.sin(a) * radius), 1.5f);
        }
        circle(cx, cy, radius * .24f);
        GL11.glPopAttrib();
    }
    private void icon(int index, int cx, int cy, int color) {
        GL11.glPushMatrix();
        GL11.glTranslatef(cx, cy, 0f);
        GL11.glScalef(1.35f, 1.35f, 1f);
        GL11.glTranslatef(-cx, -cy, 0f);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT |
                GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(((color >> 16) & 255) / 255f,
                ((color >> 8) & 255) / 255f, (color & 255) / 255f, 1f);
        BaseModule.Type type = index >= tabs.size() ? null : tabs.get(index);
        if (index == tabs.size() + 1) {
            circle(cx - 5, cy - 6, 4f); circle(cx + 6, cy - 4, 3f);
            line(cx - 12, cy + 10, cx - 10, cy + 3, 2f);
            line(cx - 10, cy + 3, cx, cy + 3, 2f);
            line(cx, cy + 3, cx + 2, cy + 10, 2f);
            line(cx + 4, cy + 10, cx + 5, cy + 4, 2f);
            line(cx + 5, cy + 4, cx + 12, cy + 4, 2f);
            line(cx + 12, cy + 4, cx + 13, cy + 10, 2f);
        } else if (index == tabs.size() + 2) {
            line(cx - 9, cy - 12, cx + 5, cy - 12, 2f);
            line(cx - 9, cy - 12, cx - 9, cy + 12, 2f);
            line(cx - 9, cy + 12, cx + 9, cy + 12, 2f);
            line(cx + 9, cy - 7, cx + 9, cy + 12, 2f);
            line(cx + 5, cy - 12, cx + 9, cy - 7, 2f);
            line(cx - 5, cy - 2, cx + 5, cy - 2, 2f);
            line(cx - 5, cy + 4, cx + 5, cy + 4, 2f);
        } else if (index == tabs.size() + 3) {
            circle(cx, cy - 5, 7f);
            line(cx, cy + 2, cx, cy + 12, 2f);
            circle(cx, cy - 5, 2f);
        } else if (type == BaseModule.Type.COMBAT) {
            // Curved saber silhouette from the reference sidebar.
            GL11.glBegin(GL11.GL_POLYGON);
            GL11.glVertex2f(cx - 13, cy - 10); GL11.glVertex2f(cx - 9, cy - 7);
            GL11.glVertex2f(cx - 6, cy + 1); GL11.glVertex2f(cx, cy + 6);
            GL11.glVertex2f(cx + 8, cy + 8); GL11.glVertex2f(cx + 12, cy + 7);
            GL11.glVertex2f(cx + 7, cy + 11); GL11.glVertex2f(cx - 2, cy + 9);
            GL11.glVertex2f(cx - 9, cy + 4); GL11.glEnd();
            line(cx + 8, cy + 8, cx + 12, cy + 12, 2f);
        } else if (type == BaseModule.Type.GHOST) {
            circle(cx, cy - 8, 5f);
            GL11.glBegin(GL11.GL_POLYGON);
            GL11.glVertex2f(cx - 11, cy + 11); GL11.glVertex2f(cx - 10, cy + 4);
            GL11.glVertex2f(cx - 5, cy + 1); GL11.glVertex2f(cx + 5, cy + 1);
            GL11.glVertex2f(cx + 10, cy + 4); GL11.glVertex2f(cx + 11, cy + 11);
            GL11.glEnd();
        } else if (type == BaseModule.Type.MOVEMENT) {
            circle(cx + 3, cy - 11, 3.5f);
            line(cx + 1, cy - 7, cx - 3, cy + 1, 4f);
            line(cx - 3, cy + 1, cx - 11, cy + 8, 3f);
            line(cx - 3, cy + 1, cx + 9, cy + 7, 3f);
            line(cx, cy - 5, cx - 9, cy - 3, 3f);
            line(cx, cy - 5, cx + 8, cy - 1, 3f);
        } else if (type == BaseModule.Type.RENDER) {
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * i / 4d;
                line((float)(cx + Math.cos(a) * 9), (float)(cy + Math.sin(a) * 9),
                        (float)(cx + Math.cos(a) * 14), (float)(cy + Math.sin(a) * 14), 2f);
            }
            circle(cx, cy, 7f);
            GL11.glColor4f(.06f, .06f, .06f, 1f);
            circle(cx, cy, 4f);
        } else if (type == BaseModule.Type.HUD) {
            Gui.drawRect(cx - 11, cy - 9, cx - 7, cy + 10, color);
            Gui.drawRect(cx - 4, cy - 4, cx, cy + 10, color);
            Gui.drawRect(cx + 3, cy - 11, cx + 7, cy + 10, color);
        } else if (type == BaseModule.Type.COSMIC) {
            line(cx - 13, cy, cx - 5, cy, 2f); line(cx + 5, cy, cx + 13, cy, 2f);
            line(cx, cy - 13, cx, cy - 5, 2f); line(cx, cy + 5, cx, cy + 13, 2f);
            circle(cx, cy, 3f);
        } else if (type == BaseModule.Type.EXPLOIT) {
            circle(cx - 5, cy + 3, 2.2f);
            circle(cx + 5, cy + 3, 2.2f);
        } else {
            gear(cx, cy, 9f, 0xFF747474);
        }
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }
    private void sidebar(int mx, int my) {
        for (int i = 0; i <= tabs.size() + 3; i++) {
            int sy = tabY(i), sy2 = sy + tabStep() - 2;
            boolean active = i == tabs.size() ? settings
                    : i == tabs.size() + 1 ? extraPage == 1
                    : i == tabs.size() + 2 ? extraPage == 2
                    : i == tabs.size() + 3 ? extraPage == 3
                    : extraPage == 0 && !settings && tabs.get(i) == tab;
            boolean hover = mx >= x + 5 && mx < x + SIDE && my >= sy && my < sy2;
            if (active) {
                Gui.drawRect(x + 6, sy, x + SIDE, sy2, 0xFF070707);
                Gui.drawRect(x + SIDE - 1, sy, x + SIDE + 1, sy2, EDGE);
                Gui.drawRect(x + SIDE - 3, sy + tabStep() / 2 - 5,
                        x + SIDE - 1, sy + tabStep() / 2 + 5, VisualColors.main());
                GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT |
                        GL11.GL_CURRENT_BIT);
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                int accent = VisualColors.main();
                GL11.glColor4f(((accent >> 16) & 255) / 255f,
                        ((accent >> 8) & 255) / 255f, (accent & 255) / 255f, 1f);
                GL11.glBegin(GL11.GL_TRIANGLES);
                GL11.glVertex2f(x + SIDE - 1, sy + tabStep() / 2 - 5);
                GL11.glVertex2f(x + SIDE + 5, sy + tabStep() / 2);
                GL11.glVertex2f(x + SIDE - 1, sy + tabStep() / 2 + 5);
                GL11.glEnd();
                GL11.glPopAttrib();
            } else if (hover) Gui.drawRect(x + 6, sy, x + SIDE, sy2, 0xFF1C1C1C);
            icon(i, x + 36, sy + tabStep() / 2 - 1,
                    active ? 0xFFBBBBBB : hover ? 0xFFAAAAAA : 0xFF747474);
            if (hover && i > tabs.size())
                text(i == tabs.size() + 1 ? "Friends" : i == tabs.size() + 2 ? "Configs" : "Waypoints",
                        x + SIDE + 8, sy + tabStep() / 2 - 4, WHITE, .58f);
        }
    }
    private void shell(int mx, int my) {
        Gui.drawRect(x - 5, y - 5, x + w + 5, y + h + 5, 0x95000000);
        Gui.drawRect(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF050505);
        Gui.drawRect(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF4A4A4A);
        Gui.drawRect(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF050505);
        Gui.drawRect(x, y, x + w, y + h, BG);
        for (int px = x + 5; px < x + w - 5; px += 3) {
            float hue = (px - x) / (float)w;
            Gui.drawRect(px, y + 4, Math.min(x + w - 5, px + 3), y + 6,
                    java.awt.Color.HSBtoRGB((.54f + hue) % 1f, .75f, .9f));
        }
        Gui.drawRect(x + 5, y + 8, x + SIDE, y + h - 7, 0xFF0D0D0D);
        Gui.drawRect(x + SIDE, y + 8, x + SIDE + 1, y + h - 7, EDGE);
        sidebar(mx, my);
    }

    private void extraField(String label, String value, int field, int px, int py, int pw) {
        text(label, px + 2, py - 12, GRAY, .62f);
        frame(px, py, px + pw, py + 23);
        text(fit(value + (focusedField == field ? "_" : ""), pw - 14, .65f),
                px + 7, py + 6, WHITE, .65f);
        hit(EXTRA_FIELD, px, py, px + pw, py + 23, null, null,
                Integer.toString(field), false);
    }

    private void extraButton(String label, String action, int px, int py, int pw, int mx, int my) {
        frame(px, py, px + pw, py + 23);
        if (mx >= px && mx < px + pw && my >= py && my < py + 23)
            Gui.drawRect(px + 2, py + 2, px + pw - 2, py + 21, 0xFF292929);
        text(fit(label, pw - 12, .64f), px + 7, py + 6, WHITE, .64f);
        hit(EXTRA_ACTION, px, py, px + pw, py + 23, null, null, action, false);
    }

    private int extraListTop() { return top() + 111; }
    private int extraVisibleRows() { return Math.max(1, (bottom() - extraListTop() - 8) / 24); }

    private void drawExtra(int mx, int my) {
        int px = left(), pw = right() - left(), rowTop = extraListTop();
        frame(px, top() + 4, right(), bottom());
        if (extraPage == 1) {
            int fieldWidth = (pw - 30) / 2;
            extraField("Minecraft name", friendName, 1, px + 10, top() + 25, fieldWidth);
            extraField("Alias (optional)", friendAlias, 2,
                    px + 20 + fieldWidth, top() + 25, fieldWidth);
            extraButton("Add friend", "friend-add", px + 10, top() + 59, 112, mx, my);
            extraButton("Remove selected", "friend-remove", px + 128, top() + 59, 135, mx, my);
        } else if (extraPage == 2) {
            extraField("Config name", configName, 3, px + 10, top() + 25,
                    Math.min(260, pw - 20));
            int bw = (pw - 20 - 4 * 6) / 5;
            String[] labels = { "Save", "Load", "Delete", "Import", "Open folder" };
            String[] actions = { "config-save", "config-load", "config-delete",
                    "config-import", "config-folder" };
            for (int i = 0; i < labels.length; i++)
                extraButton(labels[i], actions[i], px + 10 + i * (bw + 6),
                        top() + 59, bw, mx, my);
        } else {
            extraField("Waypoint name", waypointName, 4, px + 10, top() + 25,
                    Math.min(260, pw - 20));
            int bw = (pw - 20 - 3 * 6) / 4;
            extraButton("Add here", "waypoint-add", px + 10, top() + 59, bw, mx, my);
            extraButton("Remove", "waypoint-remove", px + 16 + bw,
                    top() + 59, bw, mx, my);
            extraButton("Clear all", "waypoint-clear", px + 22 + bw * 2,
                    top() + 59, bw, mx, my);
            BaseModule waypoints = ModuleManager.getMod("Waypoints");
            extraButton(waypoints != null && waypoints.isEnabled() ? "Visible: ON" : "Visible: OFF",
                    "waypoint-toggle", px + 28 + bw * 3, top() + 59, bw, mx, my);
        }
        text(extraPage == 1 ? "Friends" : extraPage == 2 ? "Saved configs (.ruinconfig)" : "Saved waypoints",
                px + 11, top() + 96, WHITE, .68f);
        List<String> names = new ArrayList<String>();
        if (extraPage == 1) for (Friend friend : Targets.getFriends()) names.add(friend.getName());
        else if (extraPage == 2) names.addAll(ConfigManager.names());
        else for (WayPoint point : WaypointManager.getWaypoints()) names.add(point.getName());
        int maxScroll = Math.max(0, names.size() - extraVisibleRows());
        extraScroll = Math.max(0, Math.min(extraScroll, maxScroll));
        if (extraSelected >= names.size()) extraSelected = -1;
        if (names.isEmpty()) text(extraPage == 1 ? "No friends added"
                    : extraPage == 2 ? "No configs saved" : "No waypoints saved",
                px + 12, rowTop + 8, GRAY, .63f);
        for (int row = 0; row < extraVisibleRows() && row + extraScroll < names.size(); row++) {
            int index = row + extraScroll, ry = rowTop + row * 24;
            frame(px + 10, ry, right() - 10, ry + 22);
            if (index == extraSelected || mx >= px + 10 && mx < right() - 10
                    && my >= ry && my < ry + 22)
                Gui.drawRect(px + 12, ry + 2, right() - 12, ry + 20,
                        index == extraSelected ? 0xFF303030 : 0xFF252525);
            if (index == extraSelected)
                Gui.drawRect(px + 11, ry + 2, px + 13, ry + 20, VisualColors.main());
            text(fit(names.get(index), pw / 2 - 20, .66f), px + 19, ry + 6, WHITE, .66f);
            if (extraPage == 1) {
                Friend friend = Targets.getFriends().get(index);
                if (!friend.getAlias().equals(friend.getName()))
                    text(fit(friend.getAlias(), pw / 2 - 20, .61f),
                            px + pw / 2, ry + 6, GRAY, .61f);
            } else if (extraPage == 3) {
                WayPoint point = WaypointManager.getWaypoints().get(index);
                String coords = point.getX() + ", " + point.getY() + ", " + point.getZ();
                text(fit(coords, pw / 2 - 20, .61f),
                        px + pw / 2, ry + 6, GRAY, .61f);
            }
            hit(EXTRA_ROW, px + 10, ry, right() - 10, ry + 22,
                    null, null, Integer.toString(index), false);
        }
        if (maxScroll > 0) {
            int track = extraVisibleRows() * 24, thumb = Math.max(14,
                    track * extraVisibleRows() / names.size());
            int sy = rowTop + (track - thumb) * extraScroll / maxScroll;
            Gui.drawRect(right() - 7, sy, right() - 4, sy + thumb, VisualColors.main());
        }
        frame(px, tray(), right(), y + h - 15);
        text(fit(extraStatus.isEmpty()
                ? extraPage == 1 ? "Add or select a friend above."
                    : extraPage == 2 ? "Save, load or import a config. Open the folder to share one file."
                    : "Add your current position, or select a waypoint to remove it."
                : extraStatus, pw - 20, .62f), px + 10, tray() + 15, GRAY, .62f);
    }

    private void selectExtra(int index) {
        extraSelected = index;
        focusedField = 0;
        if (extraPage == 1) {
            if (index >= 0 && index < Targets.getFriends().size()) {
                Friend friend = Targets.getFriends().get(index);
                friendName = friend.getName();
                friendAlias = friend.getAlias();
            }
        } else if (extraPage == 2) {
            List<String> names = ConfigManager.names();
            if (index >= 0 && index < names.size()) configName = names.get(index);
        } else if (index >= 0 && index < WaypointManager.getWaypoints().size()) {
            waypointName = WaypointManager.getWaypoints().get(index).getName();
        }
    }

    private void performExtra(String action) {
        try {
            if ("friend-add".equals(action)) {
                String name = friendName.trim(), alias = friendAlias.trim();
                if (!name.matches("[A-Za-z0-9_]{3,16}")) {
                    extraStatus = "Enter a Minecraft name with 3-16 letters, numbers or underscores.";
                    return;
                }
                if (Targets.isFriend(name)) Targets.removeFriend(name);
                Targets.addFriend(name, alias.isEmpty() ? name : alias);
                Targets.save();
                extraSelected = -1;
                extraStatus = "Added " + name + ".";
            } else if ("friend-remove".equals(action)) {
                if (extraSelected < 0 || extraSelected >= Targets.getFriends().size()) return;
                String name = Targets.getFriends().get(extraSelected).getName();
                Targets.removeFriend(name);
                Targets.save();
                extraSelected = -1;
                extraStatus = "Removed " + name + ".";
            } else if ("config-save".equals(action)) {
                String name = configName.trim();
                ConfigManager.save(name);
                extraSelected = ConfigManager.names().indexOf(name);
                extraStatus = "Saved " + name + ".ruinconfig";
            } else if ("config-load".equals(action)) {
                List<String> names = ConfigManager.names();
                if (extraSelected < 0 || extraSelected >= names.size()) return;
                ConfigManager.load(names.get(extraSelected));
                extraStatus = "Loaded " + names.get(extraSelected) + ".";
            } else if ("config-delete".equals(action)) {
                List<String> names = ConfigManager.names();
                if (extraSelected < 0 || extraSelected >= names.size()) return;
                ConfigManager.delete(names.get(extraSelected));
                extraSelected = -1;
                extraStatus = "Config deleted.";
            } else if ("config-import".equals(action)) {
                JFileChooser chooser = new JFileChooser(ConfigManager.directory());
                chooser.setFileFilter(new FileNameExtensionFilter("Ruin config (*.ruinconfig)", "ruinconfig"));
                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                    String imported = ConfigManager.importFile(chooser.getSelectedFile()).getName();
                    extraStatus = "Imported " + imported + ". Select it and click Load.";
                }
                mc.mouseHelper.ungrabMouseCursor();
            } else if ("config-folder".equals(action)) {
                if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(ConfigManager.directory());
                else extraStatus = "Configs: " + ConfigManager.directory().getAbsolutePath();
            } else if ("waypoint-add".equals(action)) {
                String name = waypointName.trim();
                if (name.isEmpty()) { extraStatus = "Enter a waypoint name first."; return; }
                if (mc.thePlayer == null || mc.theWorld == null) {
                    extraStatus = "Join a world to add your current position."; return;
                }
                WaypointManager.add(name, (int)Math.floor(mc.thePlayer.posX),
                        (int)Math.floor(mc.thePlayer.posY), (int)Math.floor(mc.thePlayer.posZ));
                extraSelected = -1;
                extraStatus = "Saved waypoint " + name + ".";
            } else if ("waypoint-remove".equals(action)) {
                if (extraSelected < 0 || extraSelected >= WaypointManager.getWaypoints().size()) return;
                String name = WaypointManager.getWaypoints().get(extraSelected).getName();
                WaypointManager.remove(name);
                extraSelected = -1;
                extraStatus = "Removed waypoint " + name + ".";
            } else if ("waypoint-clear".equals(action)) {
                WaypointManager.clear();
                extraSelected = -1;
                extraStatus = "Cleared waypoints.";
            } else if ("waypoint-toggle".equals(action)) {
                BaseModule waypoints = ModuleManager.getMod("Waypoints");
                if (waypoints != null) { waypoints.toggle(); ModuleManager.save(); }
            }
        } catch (Exception error) {
            extraStatus = "Error: " + error.getMessage();
        }
    }

    @Override public void drawScreen(int mx, int my, float partialTicks) {
        drawDefaultBackground();
        mx = (int)(mx / SCALE);
        my = (int)(my / SCALE);
        GL11.glPushMatrix();
        try {
        GL11.glScalef(SCALE, SCALE, 1f);
        if (dragging) {
            if (Mouse.isButtonDown(0)) { x = mx - dx; y = my - dy; clamp(); }
            else dragging = false;
        }
        if (draggingSlider != null) {
            if (Mouse.isButtonDown(0)) setSlider(draggingSlider, mx);
            else draggingSlider = null;
        }
        if (draggingColor != null) {
            if (Mouse.isButtonDown(0)) setColorBar(draggingColor, mx);
            else { VisualColors.flush(); draggingColor = null; }
        }
        hits.clear();
        modeBox = null;
        shell(mx, my);
        String heading = extraPage == 1 ? "Friends" : extraPage == 2 ? "Configs"
                : extraPage == 3 ? "Waypoints"
                : settings ? "Settings" : tab == BaseModule.Type.EXPLOIT ? "Misc"
                : tab.name().substring(0, 1) + tab.name().substring(1).toLowerCase(Locale.ROOT);
        text(heading, left() + 2, y + 19, WHITE, .72f);
        if (extraPage != 0) { drawExtra(mx, my); return; }
        if (!settings && tab == BaseModule.Type.HUD) {
            frame(right() - 112, y + 14, right(), y + 36);
            text("Edit HUD", right() - 93, y + 20, WHITE, .66f);
            hit(HUD_EDITOR, right() - 112, y + 14, right(), y + 36, null, null, null, false);
        }
        if (settings) {
            int fx = right() - 117, fy = y + 20;
            check(fx, fy, RuinFonts.VANILLA.equals(RuinFonts.family), false);
            text("Minecraft font", fx + 13, fy - 1, GRAY, .63f);
            hit(FONT, fx - 2, fy - 2, right(), fy + 13, null, null, null, false);
            frame(left(), y + 43, right(), y + 135);
            text("Client color", left() + 10, y + 40, WHITE, .69f);
            drawColorEditor(null, left() + 10, y + 55, right() - left() - 20, mx, my, false);
        }
        List<BaseModule> plain = new ArrayList<BaseModule>();
        List<BaseModule> cards = new ArrayList<BaseModule>();
        for (BaseModule mod : modules()) {
            if (values(mod).isEmpty() && !visual(mod)) plain.add(mod);
            else cards.add(mod);
        }
        int[] heights = new int[columns()];
        int[] cardCol = new int[cards.size()], cardTop = new int[cards.size()];
        for (int i = 0; i < cards.size(); i++) {
            int col = 0;
            for (int j = 1; j < columns(); j++) if (heights[j] < heights[col]) col = j;
            cardCol[i] = col; cardTop[i] = heights[col];
            heights[col] += displayHeight(cards.get(i)) + 9;
        }
        int deepest = 0;
        for (int height : heights) deepest = Math.max(deepest, height);
        maxScroll = Math.max(0, deepest - 9 - (bottom() - top() - 16));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        if (cards.isEmpty()) text("No module settings in this tab", left() + 8,
                top() + 18, GRAY, .68f);
        float pixelScaleX = mc.displayWidth * SCALE / Math.max(1f, width);
        float pixelScaleY = mc.displayHeight * SCALE / Math.max(1f, height);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_SCISSOR_BIT);
        try {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(Math.round(left() * pixelScaleX),
                    Math.round(mc.displayHeight - bottom() * pixelScaleY),
                    Math.round((right() - left()) * pixelScaleX),
                    Math.round((bottom() - top()) * pixelScaleY));
            for (int i = 0; i < cards.size(); i++) {
                int cy = top() + 7 + cardTop[i] - scroll;
                int ch = displayHeight(cards.get(i));
                if (cy + ch < top() || cy > bottom()) continue;
                drawCard(cards.get(i), left() + cardCol[i] * (colWidth() + GAP),
                        cy, colWidth(), mx, my);
            }
        } finally {
            GL11.glPopAttrib();
        }
        drawTray(plain, mx, my);
        if (popup != null) drawPopup(mx, my);
        drawDropdown(mx, my);
        if (waitingForBind && binding != null)
            text("Press a key or MB4/MB5 for " + binding.getName(), left(), y + h - 9, VisualColors.main(), .61f);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void drawCard(BaseModule mod, int cx, int cy, int cw, int mx, int my) {
        List<BaseValue> vals = values(mod);
        frame(cx, cy, cx + cw, cy + displayHeight(mod));
        String bind = mod.getBind();
        String bindTag = bind == null || bind.isEmpty() || "NONE".equalsIgnoreCase(bind)
                ? "" : "[" + bind + "]";
        int tagWidth = width(bindTag, .56f);
        String name = fit(mod.getName(), Math.max(22, cw - 30 - tagWidth), .69f);
        Gui.drawRect(cx + 8, cy, cx + 14 + width(name, .69f), cy + 3, PANEL);
        text(name, cx + 11, cy - 5, WHITE, .69f);
        if (!bindTag.isEmpty()) {
            Gui.drawRect(cx + cw - tagWidth - 13, cy, cx + cw - 6, cy + 3, PANEL);
            text(bindTag, cx + cw - tagWidth - 10, cy - 5, GRAY, .56f);
        }
        check(cx + 8, cy + 12, mod.isEnabled(),
                mx >= cx + 6 && mx < cx + cw - 5 && my >= cy + 9 && my < cy + 29);
        text("Enable", cx + 21, cy + 11, GRAY, .64f);
        if (true) {
            gear(cx + cw - 15, cy + 17, 6f, mx >= cx + cw - 25 && mx < cx + cw - 5
                    && my >= cy + 8 && my < cy + 29 ? VisualColors.main() : GRAY);
            hit(MODULE, cx + 5, cy + 8, cx + cw - 28, cy + 29, mod, null, null, true);
            hit(GEAR, cx + cw - 26, cy + 8, cx + cw - 5, cy + 29, mod, null, null, true);
            return;
        }
        text(bind.isEmpty() ? "[-]" : "[" + fit(bind, 27, .55f) + "]",
                cx + cw - 34, cy + 12, GRAY, .55f);
        hit(MODULE, cx + 5, cy + 8, cx + cw - 5, cy + 29, mod, null, null, true);
        int row = cy + 32;
        for (int i = 0; i < vals.size(); i++) {
            BaseValue val = vals.get(i);
            if (val instanceof OptionValue) {
                int half = (cw - 14) / 2;
                drawOption((OptionValue)val, cx + 7, row, half, mx, my);
                if (i + 1 < vals.size() && vals.get(i + 1) instanceof OptionValue)
                    drawOption((OptionValue)vals.get(++i), cx + 7 + half, row,
                            cw - 14 - half, mx, my);
                row += 18;
            } else if (val instanceof SliderValue) {
                drawSlider((SliderValue)val, cx + 7, row, cw - 14);
                row += 27;
            } else if (val instanceof ModeValue) {
                drawMode((ModeValue)val, cx + 7, row, cw - 14);
                row += 29;
            }
        }
    }
    private void drawOption(OptionValue opt, int px, int py, int pw, int mx, int my) {
        check(px, py + 3, opt.getValue(), mx >= px && mx < px + pw
                && my >= py && my < py + 17);
        text(fit(opt.getName(), pw - 13, .62f), px + 12, py + 2, WHITE, .62f);
        hit(OPTION, px, py, px + pw, py + 17, null, opt, null, true);
    }
    private String amount(SliderValue slider) {
        int decimal = Math.max(0, Math.min(3, new BigDecimal(
                Float.toString(slider.getIncrement())).stripTrailingZeros().scale()));
        return String.format(Locale.ROOT, "%1$." + decimal + "f", slider.getValue());
    }
    private void drawSlider(SliderValue slider, int px, int py, int pw) {
        String display = amount(slider);
        int track = Math.min(pw, 105);
        text(fit(slider.getName(), track - width(display, .62f) - 7, .62f),
                px, py, GRAY, .62f);
        text(display, px + track - width(display, .62f), py, WHITE, .62f);
        int bar = py + 17;
        Gui.drawRect(px, bar, px + track, bar + 4, 0xFF050505);
        drawGradientRect(px + 1, bar + 1, px + track - 1, bar + 3,
                0xFF333333, 0xFF222222);
        float range = Math.max(.001f, slider.getMaximum() - slider.getMinimum());
        float part = Math.max(0f, Math.min(1f, (slider.getValue() - slider.getMinimum()) / range));
        int end = px + 1 + Math.round((track - 2) * part);
        if (end > px + 1) drawGradientRect(px + 1, bar + 1, end, bar + 3,
                Theme.ACCENT_B, VisualColors.main());
        hit(SLIDER, px, bar - 4, px + track, bar + 8, null, slider, null, true);
    }
    private void drawMode(ModeValue mode, int px, int py, int pw) {
        text(fit(mode.getName(), pw, .62f), px, py, GRAY, .62f);
        int by = py + 13, bw = Math.min(pw, 112);
        Gui.drawRect(px, by, px + bw, by + 15, 0xFF030303);
        drawGradientRect(px + 1, by + 1, px + bw - 1, by + 14,
                0xFF303030, 0xFF202020);
        text(fit(mode.getMode(), bw - 20, .63f), px + 4, by + 3, WHITE, .63f);
        text(openMode == mode ? "^" : "v", px + bw - 11, by + 2,
                openMode == mode ? VisualColors.main() : GRAY, .64f);
        hit(MODE, px, by, px + bw, by + 15, null, mode, null, true);
        if (openMode == mode) modeBox = new Hit(MODE, px, by, px + bw, by + 15, null, mode, null);
    }
    private void drawTray(List<BaseModule> plain, int mx, int my) {
        int px = left(), py = tray(), pr = right();
        frame(px, py, pr, y + h - 11);
        Gui.drawRect(px + 8, py, px + 78, py + 3, PANEL);
        text("No Settings", px + 11, py - 5, WHITE, .69f);
        int cols = Math.max(1, Math.min(4, (pr - px - 14) / 125));
        bareScroll = Math.max(0, Math.min(bareScroll, Math.max(0, plain.size() - cols)));
        if (plain.size() > cols) {
            String page = (bareScroll + 1) + "-" + Math.min(plain.size(), bareScroll + cols)
                    + " / " + plain.size();
            text(page, pr - width(page, .58f) - 10, py - 5, GRAY, .58f);
        }
        int cell = (pr - px - 18) / cols;
        for (int i = 0; i < cols && bareScroll + i < plain.size(); i++) {
            BaseModule mod = plain.get(bareScroll + i);
            int ax = px + 10 + cell * i;
            String bind = mod.getBind();
            String bindTag = bind == null || bind.isEmpty() || "NONE".equalsIgnoreCase(bind)
                    ? "" : "[" + bind + "]";
            int tagWidth = width(bindTag, .55f);
            text(fit(mod.getName(), Math.max(18, cell - tagWidth - 14), .64f), ax, py + 14, WHITE, .64f);
            if (!bindTag.isEmpty()) text(bindTag, ax + cell - tagWidth - 4, py + 14, GRAY, .55f);
            check(ax, py + 31, mod.isEnabled(), mx >= ax && mx < ax + cell - 3
                    && my >= py + 27 && my < py + 52);
            text("Enable", ax + 12, py + 30, GRAY, .61f);
            hit(MODULE, ax, py + 27, ax + cell - 3, py + 52, mod, null, null, false);
        }
    }
    private void drawColorEditor(BaseModule mod, int px, int py, int pw,
            int mx, int my, boolean checkbox) {
        String name = mod == null ? null : mod.getName();
        int color = name == null ? VisualColors.main() : VisualColors.custom(name);
        if (checkbox) {
            check(px, py + 1, VisualColors.usesMain(name),
                    mx >= px && mx < px + pw && my >= py && my < py + 15);
            text("Use client color", px + 13, py, WHITE, .62f);
            hit(COLOR_TOGGLE, px, py, px + pw, py + 15, mod, null, null, false);
            py += 17;
        }
        Gui.drawRect(px + pw - 26, py, px + pw - 4, py + 16, 0xFF050505);
        Gui.drawRect(px + pw - 24, py + 2, px + pw - 6, py + 14,
                name == null || VisualColors.usesMain(name) ? VisualColors.main() : color);
        for (int i = 0; i < 3; i++) {
            int channel = (color >> (16 - i * 8)) & 255;
            int ry = py + i * 20;
            text(i == 0 ? "Red" : i == 1 ? "Green" : "Blue", px, ry + 2, GRAY, .61f);
            int bx = px + 48, bw = Math.max(40, Math.min(125, pw - 87));
            Gui.drawRect(bx, ry + 5, bx + bw, ry + 10, 0xFF050505);
            Gui.drawRect(bx + 1, ry + 6, bx + bw - 1, ry + 9, 0xFF3B3B3B);
            Gui.drawRect(bx + 1, ry + 6, bx + 1 + (bw - 2) * channel / 255,
                    ry + 9, name == null ? VisualColors.main() : color);
            text(Integer.toString(channel), bx + bw + 6, ry + 1, WHITE, .59f);
            if (name == null || !VisualColors.usesMain(name))
                hit(COLOR_BAR, bx, ry + 1, bx + bw, ry + 15, mod, null,
                        Integer.toString(i), false);
        }
    }
    private void setColorBar(Hit hit, int mx) {
        int channel = Integer.parseInt(hit.choice);
        int amount = Math.max(0, Math.min(255,
                (mx - hit.x1) * 255 / Math.max(1, hit.x2 - hit.x1)));
        String name = hit.module == null ? null : hit.module.getName();
        int color = name == null ? VisualColors.main() : VisualColors.custom(name);
        int shift = 16 - channel * 8;
        color = (color & ~(255 << shift)) | (amount << shift);
        if (name == null) VisualColors.previewMain(color);
        else VisualColors.previewCustom(name, color);
    }
    private void drawPopup(int mx, int my) {
        List<BaseValue> vals = values(popup);
        popupW = Math.min(270, w - SIDE - 36);
        boolean colors = visual(popup);
        int header = colors ? 114 : 34;
        popupH = Math.min(h - 34, Math.max(colors ? 225 : 100, header + cardHeight(vals) + 15));
        popupX = x + (w - popupW) / 2;
        popupY = y + (h - popupH) / 2;
        popupMaxScroll = Math.max(0, cardHeight(vals) - 41 - (popupH - header - 10));
        popupScroll = Math.max(0, Math.min(popupScroll, popupMaxScroll));
        Gui.drawRect(x + 4, y + 8, x + w - 4, y + h - 6, 0xB0000000);
        frame(popupX, popupY, popupX + popupW, popupY + popupH);
        text(fit(popup.getName() + " settings", popupW - 50, .72f),
                popupX + 12, popupY + 9, WHITE, .72f);
        gear(popupX + popupW - 19, popupY + 15, 6f, GRAY);
        text("x", popupX + popupW - 34, popupY + 9, GRAY, .67f);
        hits.clear();
        hit(CLOSE, popupX + popupW - 42, popupY + 4,
                popupX + popupW - 26, popupY + 23, popup, null, null, false);
        if (colors) drawColorEditor(popup, popupX + 12, popupY + 34, popupW - 24, mx, my, true);
        int valueTop = popupY + header;
        int valueBottom = popupY + popupH - 10;
        float pixelScaleX = mc.displayWidth * SCALE / Math.max(1f, width);
        float pixelScaleY = mc.displayHeight * SCALE / Math.max(1f, height);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_SCISSOR_BIT);
        try {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(Math.round((popupX + 8) * pixelScaleX),
                    Math.round(mc.displayHeight - valueBottom * pixelScaleY),
                    Math.round((popupW - 16) * pixelScaleX),
                    Math.round((valueBottom - valueTop) * pixelScaleY));
            int row = valueTop - popupScroll;
            for (int i = 0; i < vals.size(); i++) {
                BaseValue val = vals.get(i);
                if (val instanceof OptionValue) {
                    int half = (popupW - 24) / 2;
                    drawOption((OptionValue)val, popupX + 12, row, half, mx, my);
                    if (i + 1 < vals.size() && vals.get(i + 1) instanceof OptionValue)
                        drawOption((OptionValue)vals.get(++i), popupX + 12 + half,
                                row, popupW - 24 - half, mx, my);
                    row += 18;
                } else if (val instanceof SliderValue) {
                    drawSlider((SliderValue)val, popupX + 12, row, popupW - 24);
                    row += 27;
                } else if (val instanceof ModeValue) {
                    drawMode((ModeValue)val, popupX + 12, row, popupW - 24);
                    row += 29;
                }
            }
            if (vals.isEmpty()) text("No other settings", popupX + 12,
                    valueTop + 7, GRAY, .62f);
        } finally {
            GL11.glPopAttrib();
        }
    }
    private void drawDropdown(int mx, int my) {
        if (openMode == null || modeBox == null) return;
        String[] choices = openMode.getModes();
        if (choices == null || choices.length == 0) return;
        int wanted = Math.min(6, choices.length);
        int below = Math.max(0, ((popup == null ? bottom() : popupY + popupH - 10)
                - modeBox.y2) / 15);
        int above = Math.max(0, (modeBox.y1 - (popup == null ? top() : popupY + (visual(popup) ? 114 : 34))) / 15);
        boolean down = below >= wanted || below >= above;
        int rows = Math.max(1, Math.min(wanted, down ? below : above));
        int py = down ? modeBox.y2 : modeBox.y1 - rows * 15;
        dropdownRows = rows;
        modeScroll = Math.max(0, Math.min(modeScroll, choices.length - dropdownRows));
        Gui.drawRect(modeBox.x1 - 1, py - 1, modeBox.x2 + 1, py + rows * 15 + 1, 0xFF030303);
        for (int i = 0; i < rows; i++) {
            int ry = py + i * 15;
            String choice = choices[i + modeScroll];
            boolean active = choice.equals(openMode.getMode());
            boolean hover = mx >= modeBox.x1 && mx < modeBox.x2 && my >= ry && my < ry + 15;
            Gui.drawRect(modeBox.x1, ry, modeBox.x2, ry + 15,
                    hover ? 0xFF353535 : 0xFF202020);
            if (active) Gui.drawRect(modeBox.x1, ry, modeBox.x1 + 2, ry + 15, VisualColors.main());
            text(fit(choice, modeBox.x2 - modeBox.x1 - 9, .63f),
                    modeBox.x1 + 5, ry + 3, active ? VisualColors.main() : WHITE, .63f);
            hit(CHOICE, modeBox.x1, ry, modeBox.x2, ry + 15,
                    null, openMode, choice, false);
        }
    }
    private void setSlider(Hit hit, int mx) {
        SliderValue slider = (SliderValue)hit.value;
        float part = Math.max(0f, Math.min(1f,
                (mx - hit.x1) / (float)Math.max(1, hit.x2 - hit.x1)));
        float min = slider.getMinimum(), value = min + part * (slider.getMaximum() - min);
        if (slider.getIncrement() > 0f)
            value = min + Math.round((value - min) / slider.getIncrement()) * slider.getIncrement();
        slider.setValue(Math.max(min, Math.min(slider.getMaximum(), value)));
    }

    @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (waitingForBind && binding != null && (button == 3 || button == 4)) {
            binding.setBind(KeyboardUtils.mouseButtonName(button));
            waitingForBind = false;
            ModuleManager.save();
            return;
        }
        mx = (int)(mx / SCALE);
        my = (int)(my / SCALE);
        if (button == 0 && openMode != null) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit hit = hits.get(i);
                if (hit.kind == CHOICE && hit.contains(mx, my)) {
                    openMode.setMode(hit.choice); openMode = null; ModuleManager.save(); return;
                }
            }
        }
        if (popup != null && (mx < popupX || mx >= popupX + popupW
                || my < popupY || my >= popupY + popupH)) {
            popup = null; openMode = null; return;
        }
        if (popup == null && button == 0 && mx >= x && mx < x + w
                && my >= y && my < y + 16) {
            dragging = true; dx = mx - x; dy = my - y; openMode = null; return;
        }
        if (popup == null && mx >= x + 5 && mx < x + SIDE + 1) {
            for (int i = 0; i <= tabs.size() + 3; i++) {
                if (my >= tabY(i) && my < tabY(i) + tabStep() - 2) {
                    extraPage = i == tabs.size() + 1 ? 1 : i == tabs.size() + 2 ? 2
                            : i == tabs.size() + 3 ? 3 : 0;
                    settings = i == tabs.size();
                    if (i < tabs.size()) tab = tabs.get(i);
                    scroll = bareScroll = modeScroll = 0;
                    extraScroll = 0; extraSelected = -1; focusedField = 0;
                    extraStatus = "";
                    popup = null; openMode = null; waitingForBind = false; return;
                }
            }
        }
        if (extraPage != 0) {
            if (button == 0) for (int i = hits.size() - 1; i >= 0; i--) {
                Hit hit = hits.get(i);
                if (!hit.contains(mx, my)) continue;
                if (hit.kind == EXTRA_FIELD) focusedField = Integer.parseInt(hit.choice);
                else if (hit.kind == EXTRA_ROW) selectExtra(Integer.parseInt(hit.choice));
                else if (hit.kind == EXTRA_ACTION) performExtra(hit.choice);
                return;
            }
            focusedField = 0;
            return;
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (!hit.contains(mx, my)) continue;
            if (hit.kind == CLOSE && button == 0) {
                popup = null; openMode = null; return;
            }
            if (hit.kind == GEAR && button == 0) {
                popup = hit.module; popupScroll = 0; openMode = null; return;
            }
            if (hit.kind == HUD_EDITOR && button == 0) {
                mc.displayGuiScreen(new HudEditorGui(this)); return;
            }
            if (hit.kind == MODULE) {
                if (button == 2) { binding = hit.module; waitingForBind = true; }
                else if (button == 0 || button == 1) { hit.module.toggle(); ModuleManager.save(); }
                openMode = null; return;
            }
            if (button != 0) continue;
            if (hit.kind == COLOR_TOGGLE) {
                String name = hit.module.getName();
                VisualColors.setUsesMain(name, !VisualColors.usesMain(name));
                return;
            }
            if (hit.kind == COLOR_BAR) {
                draggingColor = hit; setColorBar(hit, mx); return;
            }
            if (hit.kind == FONT) {
                RuinFonts.family = RuinFonts.VANILLA.equals(RuinFonts.family)
                        ? "Arial" : RuinFonts.VANILLA;
                RuinFonts.changed(); return;
            }
            if (hit.kind == OPTION) {
                OptionValue opt = (OptionValue)hit.value;
                opt.setValue(!opt.getValue()); ModuleManager.save(); openMode = null; return;
            }
            if (hit.kind == MODE) {
                ModeValue mode = (ModeValue)hit.value;
                openMode = openMode == mode ? null : mode;
                modeScroll = 0; return;
            }
            if (hit.kind == SLIDER) {
                draggingSlider = hit; setSlider(hit, mx); openMode = null; return;
            }
        }
        openMode = null;
    }
    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int mx = (int)((Mouse.getEventX() * width / (float)mc.displayWidth) / SCALE);
        int my = (int)((height - Mouse.getEventY() * height / (float)mc.displayHeight - 1) / SCALE);
        int move = wheel > 0 ? -1 : 1;
        if (extraPage != 0) {
            int count = extraPage == 1 ? Targets.getFriends().size()
                    : extraPage == 2 ? ConfigManager.names().size() : WaypointManager.getWaypoints().size();
            extraScroll = Math.max(0, Math.min(extraScroll + move,
                    Math.max(0, count - extraVisibleRows())));
            return;
        }
        if (popup != null && openMode != null && modeBox != null) {
            modeScroll = Math.max(0, Math.min(modeScroll + move,
                    Math.max(0, openMode.getModes().length - dropdownRows)));
            return;
        }
        if (popup != null) {
            if (mx >= popupX && mx < popupX + popupW && my >= popupY
                    && my < popupY + popupH)
                popupScroll = Math.max(0, Math.min(popupMaxScroll, popupScroll + move * 30));
            return;
        }
        if (openMode != null && modeBox != null) {
            modeScroll = Math.max(0, Math.min(modeScroll + move,
                    Math.max(0, openMode.getModes().length - dropdownRows)));
        } else if (mx >= left() && mx < right() && my >= tray() && my < y + h - 11) {
            int count = 0;
            for (BaseModule mod : modules()) if (values(mod).isEmpty()) count++;
            int cols = Math.max(1, Math.min(4, (right() - left() - 14) / 125));
            bareScroll = Math.max(0, Math.min(bareScroll + move, Math.max(0, count - cols)));
        } else if (mx >= left() && mx < right() && my >= top() && my < bottom()) {
            scroll = Math.max(0, Math.min(maxScroll, scroll + move * 34));
            openMode = null;
        }
    }
    @Override protected void keyTyped(char ch, int key) throws IOException {
        if (extraPage != 0 && focusedField != 0 && key != Keyboard.KEY_ESCAPE) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
                performExtra(extraPage == 1 ? "friend-add"
                        : extraPage == 2 ? "config-save" : "waypoint-add");
                focusedField = 0;
                return;
            }
            String current = focusedField == 1 ? friendName
                    : focusedField == 2 ? friendAlias
                    : focusedField == 3 ? configName : waypointName;
            int limit = focusedField == 1 ? 16 : 32;
            if (key == Keyboard.KEY_BACK && !current.isEmpty())
                current = current.substring(0, current.length() - 1);
            else if (current.length() < limit && ((ch >= 'A' && ch <= 'Z')
                    || (ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')
                    || ch == '_' || focusedField != 1 && (ch == ' ' || ch == '-')))
                current += ch;
            if (focusedField == 1) friendName = current;
            else if (focusedField == 2) friendAlias = current;
            else if (focusedField == 3) configName = current;
            else waypointName = current;
            return;
        }
        if (popup != null && key == Keyboard.KEY_ESCAPE) {
            if (openMode != null) openMode = null;
            else popup = null;
            return;
        }
        if (openMode != null && key == Keyboard.KEY_ESCAPE) { openMode = null; return; }
        if (waitingForBind && binding != null) {
            if (key == Keyboard.KEY_BACK || key == Keyboard.KEY_DELETE) binding.setBind("");
            else if (key != Keyboard.KEY_ESCAPE && key != Keyboard.KEY_NONE)
                binding.setBind(Keyboard.getKeyName(key));
            waitingForBind = false; ModuleManager.save(); return;
        }
        super.keyTyped(ch, key);
    }
    @Override public void onGuiClosed() {
        if (draggingColor != null) VisualColors.flush();
        BaseModule gui = ModuleManager.getMod("GUI");
        if (gui.isEnabled()) gui.setEnabled(false);
        ModuleManager.save();
    }
    @Override public boolean doesGuiPauseGame() { return false; }
}
