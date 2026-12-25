package client.ashido.base.render.ui.clickgui;

import client.ashido.base.render.GlintSettings;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Properties;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import client.ashido.base.Client;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.value.types.OptionValue;
import client.ashido.impl.modules.render.Animations;
import client.ashido.impl.modules.render.AntiEffects;
import client.ashido.impl.waypoint.WaypointManager;
import client.ashido.impl.waypoint.WayPoint;
import client.ashido.base.render.ui.clickgui.elements.theme.ElementButton;
import client.ashido.base.render.ui.clickgui.util.Animation;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.render.ui.clickgui.util.Icons;
import client.ashido.base.render.ui.clickgui.util.Theme;
import client.ashido.base.utilities.StringUtils;
import client.ashido.base.utilities.RuinFonts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

/**
 * Compact multi-column GUI inspired by classic client click menus.
 * Every module is a card, and its settings are displayed inside the card.
 * Module keybinds are assigned by middle-clicking a card and pressing a key.
 */
public class ClickGui extends GuiScreen {
    private static final int MAX_WIDTH = 710;
    private static final int MAX_HEIGHT = 440;
    private static final float SIDEBAR = 49f;
    private static final float TOP = 47f;
    private static final float GAP = 7f;

    private static final class Tab {
        final String name;
        final List<ElementButton> buttons = new ArrayList<ElementButton>();
        final Animation selected = new Animation(0f);
        Tab(final String name) { this.name = name; }
    }

    private final List<Tab> tabs = new ArrayList<Tab>();
    private final File settings;
    private final File preferences;
    private boolean settingsPage;
    private String previousUiFont = "Arial";
    private boolean draggingCustomColor;
    // Add Here opens this modal; no waypoint is created until Save is pressed.
    private GuiTextField waypointNameField;
    private int pendingWaypointX;
    private int pendingWaypointY;
    private int pendingWaypointZ;
    private String waypointNameError = "";

    private static final String[] COLORS = {"Purple", "Blue", "Cyan", "Green", "Red", "Pink", "Gold", "Custom"};
    private static final int[] COLOR_VALUES = {0x7C3AED, 0x246BFA, 0x00A8C8, 0x12AE76, 0xDB3B57, 0xDB45BA, 0xD9A321, 0x7C3AED};
    private int colorIndex;
    private int customColor = 0x7C3AED;
    private int selected;
    private int winX;
    private int winY;
    private int windowWidth;
    private int windowHeight;
    private boolean positioned;
    private boolean dragging;
    private int dragX;
    private int dragY;
    private float scrollTarget;
    private float maxScroll;
    private final Animation scrollAnim = new Animation(0f);
    private final Animation openAnim = new Animation(0f);
    private final Animation tabAnim = new Animation(1f);

    public ClickGui() {
        final File dir = new File(Minecraft.getMinecraft().mcDataDir, Client.NAME);
        dir.mkdirs();
        settings = new File(dir, "GUI.cum");
        preferences = new File(dir, "ClickGui-Theme.properties");
        loadPreferences();
        if (!RuinFonts.VANILLA.equalsIgnoreCase(RuinFonts.family)) previousUiFont = RuinFonts.family;
        for (final BaseModule.Type type : BaseModule.Type.values()) {
            if (type == BaseModule.Type.WORLD) continue;
            final Tab tab = new Tab(type == BaseModule.Type.EXPLOIT ? "Misc" :
                    StringUtils.capitalize(type.name().toLowerCase()));
            for (final BaseModule mod : ModuleManager.getModules()) {
                if (mod.getType() == type && !isSettingsModule(mod)) {
                    tab.buttons.add(new ElementButton(mod));
                }
            }
            if (!tab.buttons.isEmpty()) tabs.add(tab);
        }
        loadSettings();
    }

    private static boolean isSettingsModule(final BaseModule mod) {
        return mod.getName().equalsIgnoreCase("Animations") ||
                mod.getName().equalsIgnoreCase("AntiEffects") ||
                mod.getName().equalsIgnoreCase("Brightness") ||
                mod.getName().equalsIgnoreCase("Waypoints");
    }

    private void loadPreferences() {
        if (preferences.isFile()) {
            final Properties props = new Properties();
            try (FileInputStream in = new FileInputStream(preferences)) {
                props.load(in);
                colorIndex = Math.max(0, Math.min(COLORS.length - 1,
                        Integer.parseInt(props.getProperty("palette", "0"))));
                customColor = Integer.parseInt(props.getProperty("custom", "7C3AED"), 16) & 0xFFFFFF;
            } catch (Exception ignored) { colorIndex = 0; customColor = 0x7C3AED; }
        }
        Theme.setAccent(VisualColors.main());
    }

    private void savePreferences() {
        final Properties props = new Properties();
        props.setProperty("palette", Integer.toString(colorIndex));
        props.setProperty("custom", Integer.toHexString(customColor));
        try (FileOutputStream out = new FileOutputStream(preferences)) {
            props.store(out, "Ruin ClickGUI theme");
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void setPalette(final int index) {
        colorIndex = index;
        VisualColors.setMain(colorIndex == 7 ? customColor : COLOR_VALUES[colorIndex]);
        savePreferences();
    }

    private void loadSettings() {
        if (!settings.exists()) return;
        try {
            final BufferedReader r = new BufferedReader(new FileReader(settings));
            final String line = r.readLine();
            r.close();
            if (line == null) return;
            final String[] parts = line.split(":");
            if (parts.length < 3) return;
            winX = Integer.parseInt(parts[0]);
            winY = Integer.parseInt(parts[1]);
            selected = Math.max(0, Math.min(tabs.size() - 1, Integer.parseInt(parts[2])));
            positioned = true;
        } catch (Exception ignored) { positioned = false; selected = 0; }
    }

    public void saveSettings() {
        try {
            final PrintWriter w = new PrintWriter(new FileWriter(settings));
            w.println(winX + ":" + winY + ":" + selected);
            w.close();
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void initGui() {
        super.initGui();
        mc.mouseHelper.ungrabMouseCursor();
        windowWidth = Math.min(MAX_WIDTH, Math.max(220, width - 12));
        windowHeight = Math.min(MAX_HEIGHT, Math.max(170, height - 12));
        if (!positioned) {
            winX = (width - windowWidth) / 2;
            winY = (height - windowHeight) / 2;
            positioned = true;
        }
        clampWindow();
        openAnim.set(0f);
        tabAnim.set(0f);
        if (waypointNameField != null) {
            // Keep an active text box aligned if screen dimensions change.
            final String existingName = waypointNameField.getText();
            initWaypointNameField();
            waypointNameField.setText(existingName);
        }
    }

    private int waypointDialogWidth() { return Math.min(310, windowWidth - 24); }
    private int waypointDialogX() { return winX + (windowWidth - waypointDialogWidth()) / 2; }
    private int waypointDialogY() { return winY + (windowHeight - 144) / 2; }

    private void initWaypointNameField() {
        final int x = waypointDialogX();
        final int y = waypointDialogY();
        waypointNameField = new GuiTextField(31, fontRendererObj,
                x + 14, y + 49, waypointDialogWidth() - 28, 19);
        waypointNameField.setMaxStringLength(32);
        waypointNameField.setCanLoseFocus(false);
        waypointNameField.setFocused(true);
    }

    private void openWaypointNameDialog() {
        if (mc.thePlayer == null) return;
        pendingWaypointX = (int) Math.floor(mc.thePlayer.posX);
        pendingWaypointY = (int) Math.floor(mc.thePlayer.posY);
        pendingWaypointZ = (int) Math.floor(mc.thePlayer.posZ);
        waypointNameError = "";
        initWaypointNameField();
        Keyboard.enableRepeatEvents(true);
    }

    private void closeWaypointNameDialog() {
        waypointNameField = null;
        waypointNameError = "";
        Keyboard.enableRepeatEvents(false);
    }

    private void saveNamedWaypoint() {
        if (waypointNameField == null) return;
        final String name = waypointNameField.getText().trim();
        if (name.length() == 0) {
            waypointNameError = "Enter a name first.";
            return;
        }
        for (final WayPoint existing : WaypointManager.getWaypoints()) {
            if (existing.getName().equalsIgnoreCase(name)) {
                waypointNameError = "That waypoint name already exists.";
                return;
            }
        }
        WaypointManager.add(name, pendingWaypointX, pendingWaypointY, pendingWaypointZ);
        closeWaypointNameDialog();
    }

    private void drawWaypointNameDialog() {
        final int x = waypointDialogX(), y = waypointDialogY();
        final int w = waypointDialogWidth();
        // Draw above the entire click GUI rather than inside its settings scissor.
        drawRect(0, 0, width, height, 0xA8000000);
        GuiRender.glow(x, y, w, 144f, 6f, Theme.SHADOW, 3);
        GuiRender.roundedRect(x, y, w, 144f, 6f,
                GuiRender.rgb(17, 14, 24), GuiRender.rgb(12, 10, 19));
        GuiRender.roundedOutline(x, y, w, 144f, 6f, 1f, Theme.ACCENT_A);
        GuiRender.textScaled("Name this waypoint", x + 14f, y + 13f, Theme.TEXT_ON, 1.05f);
        GuiRender.textScaled("It will be saved at your current position.",
                x + 14f, y + 30f, Theme.TEXT_OFF, .74f);
        waypointNameField.drawTextBox();
        GuiRender.textScaled("XYZ: " + pendingWaypointX + ", " + pendingWaypointY + ", " + pendingWaypointZ,
                x + 14f, y + 77f, Theme.TEXT_OFF, .73f);
        if (!waypointNameError.isEmpty())
            GuiRender.textScaled(waypointNameError, x + 14f, y + 92f,
                    GuiRender.rgb(245, 125, 155), .72f);
        final float bx = x + w - 154f, by = y + 111f;
        GuiRender.roundedRect(bx, by, 65f, 24f, 4f, Theme.PILL_OFF_A);
        GuiRender.textScaledCentered("Cancel", bx + 32.5f, by + 8f, Theme.TEXT_OFF, .9f);
        GuiRender.roundedRect(bx + 73f, by, 73f, 24f, 4f,
                Theme.ACCENT_A, Theme.ACCENT_B);
        GuiRender.textScaledCentered("Save", bx + 109.5f, by + 8f, Theme.TEXT_ON, .9f);
    }

    private void onWaypointDialogClick(final int mx, final int my, final int button) {
        if (waypointNameField == null || button != 0) return;
        final int x = waypointDialogX(), y = waypointDialogY();
        final int w = waypointDialogWidth();
        final float bx = x + w - 154f, by = y + 111f;
        if (GuiRender.within(mx, my, bx, by, 65f, 24f)) {
            closeWaypointNameDialog();
        } else if (GuiRender.within(mx, my, bx + 73f, by, 73f, 24f)) {
            saveNamedWaypoint();
        } else {
            waypointNameField.mouseClicked(mx, my, button);
        }
    }

    private void clampWindow() {
        winX = Math.max(0, Math.min(width - windowWidth, winX));
        winY = Math.max(0, Math.min(height - windowHeight, winY));
    }

    private Tab current() { return tabs.get(Math.max(0, Math.min(selected, tabs.size() - 1))); }

    private void choose(final int i) {
        if (i == selected || i < 0 || i >= tabs.size()) return;
        selected = i;
        scrollTarget = 0f;
        maxScroll = 0f;
        scrollAnim.set(0f);
        tabAnim.set(0f);
        settingsPage = false;
        saveSettings();
    }

    private float contentX() { return winX + SIDEBAR + 12f; }
    private float contentY() { return winY + TOP; }
    private float contentWidth() { return windowWidth - SIDEBAR - 23f; }
    private float contentHeight() { return windowHeight - TOP - 19f; }
    private int columns() {
        final float w = contentWidth();
        return w >= 495f ? 3 : (w >= 320f ? 2 : 1);
    }
    private float columnWidth() { return (contentWidth() - (columns() - 1) * GAP) / columns(); }
    private float tabY(final int i) {
        final float itemHeight = Math.min(44f, (windowHeight - 71f) / Math.max(1, tabs.size()));
        return winY + 51f + i * itemHeight;
    }
    private float tabSpacing() { return Math.min(44f, (windowHeight - 71f) / Math.max(1, tabs.size())); }

    @Override
    public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
        GuiRender.tick();
        drawDefaultBackground();
        if (tabs.isEmpty()) return;
        if (dragging) {
            if (Mouse.isButtonDown(0)) {
                winX = mouseX - dragX;
                winY = mouseY - dragY;
            } else {
                dragging = false;
                saveSettings();
            }
        }
        clampWindow();
        final float opacity = openAnim.update(1f, 11f);
        GuiRender.alpha = opacity;
        GuiRender.mouseEnabled = !dragging;

        // Frame and slim icon strip, with the same restrained colored top rim as reference.
        GuiRender.glow(winX, winY, windowWidth, windowHeight, 5f, Theme.SHADOW, 4);
        GuiRender.roundedRect(winX, winY, windowWidth, windowHeight, 5f,
                GuiRender.rgb(10, 9, 14), GuiRender.rgb(12, 10, 18));
        GuiRender.roundedOutline(winX, winY, windowWidth, windowHeight, 5f, 1f,
                GuiRender.lerp(Theme.PILL_OFF_A, Theme.ACCENT_A, .48f));
        GuiRender.roundedRect(winX + 2f, winY + 2f, windowWidth - 4f, 2f,
                1f, Theme.ACCENT_A, Theme.ACCENT_B);
        GuiRender.roundedRect(winX + 1f, winY + 5f, SIDEBAR - 1f,
                windowHeight - 7f, 3f, GuiRender.rgb(6, 6, 10));
        GuiRender.roundedRect(winX + SIDEBAR, winY + 13f, 1f,
                windowHeight - 25f, .5f, GuiRender.lerp(Theme.PILL_OFF_A, Theme.ACCENT_A, .28f));

        GuiRender.roundedRect(winX + 12f, winY + 13f, 25f, 25f,
                5f, Theme.ACCENT_A, Theme.ACCENT_B);
        GuiRender.textScaledCentered("R", winX + 24.5f, winY + 20f, Theme.TEXT_ON, 1.15f);

        drawTabs(mouseX, mouseY);
        drawSettingsButton(mouseX, mouseY);
        if (draggingCustomColor) {
            if (Mouse.isButtonDown(0)) updateRgb(mouseX, mouseY, settingsBaseY());
            else draggingCustomColor = false;
        }
        GuiRender.textScaled(settingsPage ? "CLIENT SETTINGS" : current().name.toUpperCase(), contentX() + 1f,
                winY + 15f, Theme.TEXT_ON, 1.03f);
        GuiRender.textScaled(settingsPage ? "THEME  /  EFFECTS  /  ANIMATIONS  /  BRIGHTNESS  /  WAYPOINTS" :
                "MODULE SETTINGS  /  " + current().buttons.size(),
                contentX() + 1f, winY + 29f, Theme.TEXT_OFF, .66f);
        GuiRender.roundedRect(contentX(), winY + TOP - 5f, contentWidth(), 1f,
                .5f, Theme.DIVIDER);
        if (settingsPage) drawSettingsPage(mouseX, mouseY, opacity);
        else drawColumns(mouseX, mouseY, opacity);
        GuiRender.alpha = opacity;
        GuiRender.mouseEnabled = true;
        GuiRender.textScaled(settingsPage ? "Settings save automatically" :
                "LMB Toggle  |  MMB Bind  |  RMB Collapse  |  Wheel Scroll",
                contentX() + 1f, winY + windowHeight - 12f, Theme.TEXT_OFF, .65f);
        GuiRender.alpha = 1f;
        if (waypointNameField != null) {
            waypointNameField.updateCursorCounter();
            drawWaypointNameDialog();
        }
        if (Mouse.isGrabbed()) Mouse.setGrabbed(false);
    }

    private void drawTabs(final int mx, final int my) {
        for (int i = 0; i < tabs.size(); ++i) {
            final float y = tabY(i);
            final float rowHeight = tabSpacing();
            final boolean hover = GuiRender.hovering(mx, my, winX + 4f, y,
                    SIDEBAR - 8f, rowHeight);
            final float active = tabs.get(i).selected.update(!settingsPage && selected == i ? 1f : 0f, 17f);
            if (hover || active > .01f) {
                GuiRender.roundedRect(winX + 5f, y + 3f, SIDEBAR - 11f,
                        Math.max(19f, rowHeight - 6f), 4f,
                        GuiRender.lerp(GuiRender.rgb(22, 18, 30), GuiRender.lerp(Theme.PILL_OFF_A, Theme.ACCENT_A, .32f), active));
            }
            if (active > .02f) {
                GuiRender.roundedRect(winX + 2f, y + 8f, 2f,
                        Math.max(12f, rowHeight - 16f), 1f,
                        GuiRender.withAlpha(Theme.ACCENT_B, (int)(255f * active)));
            }
            Icons.draw(tabs.get(i).name, winX + 24f, y + rowHeight * .5f,
                    GuiRender.lerp(Theme.TEXT_OFF, Theme.ACCENT_B, active));
        }
    }

    /** Fixed entry at the bottom of the icon rail. */
    private float settingsY() { return winY + windowHeight - 45f; }

    private void drawSettingsButton(final int mx, final int my) {
        final float x = winX + 5f, y = settingsY();
        final boolean hover = GuiRender.within(mx, my, x, y, SIDEBAR - 10f, 33f);
        if (settingsPage || hover) {
            GuiRender.roundedRect(x, y, SIDEBAR - 10f, 33f, 5f,
                    settingsPage ? GuiRender.lerp(Theme.PILL_OFF_A, Theme.ACCENT_A, .3f) : Theme.PILL_HOVER_A);
        }
        GuiRender.textScaledCentered("SET", winX + SIDEBAR / 2f, y + 12f,
                settingsPage ? Theme.ACCENT_B : Theme.TEXT_OFF, .86f);
        if (settingsPage) GuiRender.roundedRect(winX + 2f, y + 8f, 2f, 16f, 1f, Theme.ACCENT_A);
    }

    private void settingFrame(final float y, final float height, final String title) {
        GuiRender.roundedRect(contentX(), y, contentWidth() - 4f, height, 4f,
                GuiRender.rgb(16, 14, 22), GuiRender.rgb(12, 11, 18));
        GuiRender.roundedOutline(contentX(), y, contentWidth() - 4f, height, 4f, 1f,
                GuiRender.lerp(Theme.PILL_HOVER_B, Theme.ACCENT_A, .26f));
        GuiRender.textScaled(title, contentX() + 10f, y + 9f, Theme.TEXT_ON, .98f);
    }

    private void settingToggle(final String name, final boolean enabled, final float x,
            final float y, final float w) {
        GuiRender.textScaled(name, x, y + 3f, Theme.TEXT_OFF, .88f);
        client.ashido.base.render.ui.clickgui.elements.theme.mini.MiniToggle.drawSwitch(
                x + w - 34f, y, 28f, 13f, enabled ? 1f : 0f, 0f);
    }

    private static final float GLINT_SETTINGS_Y = 492f;
    private static final float GLINT_SETTINGS_HEIGHT = 108f;
    private static final float WAYPOINT_SETTINGS_Y = GLINT_SETTINGS_Y + GLINT_SETTINGS_HEIGHT + 10f;

    private float settingsBaseY() {
        return contentY() + 4f - scrollAnim.get();
    }

    private void drawSettingsPage(final int mx, final int my, final float open) {
        final float cx = contentX(), cw = contentWidth() - 4f;
        scrollTarget = Math.max(0f, Math.min(scrollTarget, maxScroll));
        scrollAnim.update(scrollTarget, 18f);
        final float y = settingsBaseY();
        GuiRender.pushScissor(contentX(), contentY(), contentWidth(), contentHeight());
        GuiRender.alpha = open;

        settingFrame(y, 184f, "Appearance  /  Accent color");
        final float sw = (cw - 38f) / 4f;
        for (int i = 0; i < COLORS.length; ++i) {
            final float px = cx + 10f + (i % 4) * (sw + 6f);
            final float py = y + 30f + (i / 4) * 28f;
            final int color = i == 7 ? customColor | 0xFF000000 : COLOR_VALUES[i] | 0xFF000000;
            GuiRender.roundedRect(px, py, sw, 23f, 4f,
                    colorIndex == i ? GuiRender.lerp(Theme.PILL_OFF_A, color, .33f) : Theme.PILL_OFF_A);
            GuiRender.roundedRect(px + 5f, py + 7f, 9f, 9f, 4.5f, color);
            GuiRender.textScaled(COLORS[i], px + 18f, py + 8f,
                    colorIndex == i ? Theme.TEXT_ON : Theme.TEXT_OFF, .82f);
            if (colorIndex == i) GuiRender.roundedOutline(px, py, sw, 23f, 4f, 1f, Theme.ACCENT_A);
        }
        final int[] chans = {(customColor >> 16) & 255, (customColor >> 8) & 255, customColor & 255};
        final String[] labels = {"R", "G", "B"};
        for (int c = 0; c < 3; ++c) {
            final float tx = cx + 11f + c * (cw - 23f) / 3f;
            final float tw = (cw - 45f) / 3f;
            GuiRender.textScaled(labels[c] + " " + chans[c], tx, y + 94f, Theme.TEXT_OFF, .8f);
            GuiRender.roundedRect(tx, y + 108f, tw, 10f, 4f, Theme.TRACK);
            if (chans[c] > 0) GuiRender.roundedRect(tx, y + 108f,
                    Math.max(4f, tw * chans[c] / 255f), 10f, 4f, Theme.ACCENT_A);
        }
        GuiRender.textScaled("Choose a preset or drag RGB controls for a custom color",
                cx + 10f, y + 130f, Theme.TEXT_OFF, .75f);
        settingToggle("Minecraft font", RuinFonts.VANILLA.equalsIgnoreCase(RuinFonts.family),
                cx + 12f, y + 155f, cw - 22f);

        final float effectsY = y + 194f;
        settingFrame(effectsY, 112f, "Anti Effects");
        final BaseModule anti = ModuleManager.getMod("AntiEffects");
        if (anti != null) {
            settingToggle("Enabled", anti.isEnabled(), cx + 12f, effectsY + 30f, cw - 22f);
            final OptionValue[] vals = {AntiEffects.J, AntiEffects.S, AntiEffects.N, AntiEffects.M, AntiEffects.B};
            for (int i = 0; i < vals.length; ++i) {
                final float tx = cx + 12f + (i % 2) * (cw - 24f) / 2f;
                final float ty = effectsY + 52f + (i / 2) * 18f;
                settingToggle(vals[i].getName(), vals[i].getValue(), tx, ty, (cw - 30f) / 2f);
            }
        }

        final float animY = y + 316f;
        settingFrame(animY, 84f, "Animations");
        final BaseModule anim = ModuleManager.getMod("Animations");
        if (anim != null) {
            settingToggle("Enabled", anim.isEnabled(), cx + 12f, animY + 31f, cw - 22f);
            GuiRender.textScaled("Block animation", cx + 12f, animY + 57f, Theme.TEXT_OFF, .85f);
            GuiRender.textScaled(Animations.mode.getMode() + "   (click to change)", cx + 113f,
                    animY + 57f, Theme.ACCENT_B, .87f);
        }

        final float brightnessY = y + 410f;
        settingFrame(brightnessY, 72f, "Brightness / Fullbright");
        final BaseModule brightness = ModuleManager.getMod("Brightness");
        if (brightness != null) {
            settingToggle("Enabled", brightness.isEnabled(), cx + 12f,
                    brightnessY + 30f, cw - 22f);
            GuiRender.textScaled("Restores your previous brightness when disabled",
                    cx + 12f, brightnessY + 52f, Theme.TEXT_OFF, .77f);
        }

        final float glintY = y + GLINT_SETTINGS_Y;
        settingFrame(glintY, GLINT_SETTINGS_HEIGHT, "Enchantment Glint");
        int glintRow = 0;
        for (GlintSettings setting : GlintSettings.values()) {
            settingToggle(setting.getLabel(), setting.isEnabled(), cx + 12f,
                    glintY + 29f + glintRow++ * 18f, cw - 22f);
        }

        final float wayY = y + WAYPOINT_SETTINGS_Y;
        final int waypointCount = WaypointManager.getWaypoints().size();
        settingFrame(wayY, 97f + waypointCount * 20f, "Waypoints");
        final BaseModule wp = ModuleManager.getMod("Waypoints");
        if (wp != null) settingToggle("Visible in world", wp.isEnabled(), cx + 12f,
                wayY + 30f, cw - 22f);
        GuiRender.textScaled("Saved points: " + waypointCount, cx + 12f,
                wayY + 61f, Theme.TEXT_OFF, .86f);
        GuiRender.textScaled("Add here", cx + cw - 140f, wayY + 61f, Theme.ACCENT_B, .86f);
        GuiRender.textScaled("Clear all", cx + cw - 65f, wayY + 61f, Theme.ACCENT_B, .86f);
        int wi = 0;
        for (final WayPoint point : WaypointManager.getWaypoints()) {
            final float rowY = wayY + 80f + wi++ * 20f;
            GuiRender.textScaled(point.getName() + " (" + point.getX() + ", " +
                    point.getY() + ", " + point.getZ() + ")", cx + 13f,
                    rowY, Theme.TEXT_OFF, .77f);
            GuiRender.textScaled("Remove", cx + cw - 58f, rowY, Theme.ACCENT_B, .8f);
        }

        GuiRender.popScissor();
        maxScroll = Math.max(0f, WAYPOINT_SETTINGS_Y + 101f + waypointCount * 20f - contentHeight());
        GuiRender.alpha = open;
    }

    private boolean onSettingsClick(final int mx, final int my, final int button) {
        if (button != 0) return true;
        final float cx = contentX(), cw = contentWidth() - 4f, y = settingsBaseY();
        final float sw = (cw - 38f) / 4f;
        for (int i = 0; i < COLORS.length; ++i) {
            final float px = cx + 10f + (i % 4) * (sw + 6f);
            final float py = y + 30f + (i / 4) * 28f;
            if (GuiRender.within(mx, my, px, py, sw, 23f)) {
                setPalette(i); return true;
            }
        }
        if (mx >= cx + 10f && my >= y + 108f && my <= y + 122f) {
            updateRgb(mx, my, y);
            draggingCustomColor = true;
            return true;
        }
        if (GuiRender.within(mx, my, cx + 10f, y + 153f, cw - 20f, 19f)) {
            if (RuinFonts.VANILLA.equalsIgnoreCase(RuinFonts.family)) {
                RuinFonts.family = previousUiFont;
            } else {
                previousUiFont = RuinFonts.family;
                RuinFonts.family = RuinFonts.VANILLA;
            }
            RuinFonts.changed();
            return true;
        }
        final BaseModule anti = ModuleManager.getMod("AntiEffects");
        final float effectsY = y + 194f;
        if (anti != null) {
            if (GuiRender.within(mx, my, cx + 10f, effectsY + 28f, cw - 20f, 17f)) {
                anti.toggle(); return true;
            }
            final OptionValue[] vals = {AntiEffects.J, AntiEffects.S, AntiEffects.N, AntiEffects.M, AntiEffects.B};
            for (int i = 0; i < vals.length; ++i) {
                final float tx = cx + 12f + (i % 2) * (cw - 24f) / 2f;
                final float ty = effectsY + 52f + (i / 2) * 18f;
                if (GuiRender.within(mx, my, tx, ty, (cw - 30f) / 2f, 17f)) {
                    vals[i].toggle(); ModuleManager.save(); return true;
                }
            }
        }
        final float animY = y + 316f;
        final BaseModule anim = ModuleManager.getMod("Animations");
        if (anim != null && GuiRender.within(mx, my, cx + 10f, animY + 29f, cw - 20f, 17f)) {
            anim.toggle(); return true;
        }
        if (GuiRender.within(mx, my, cx + 10f, animY + 53f, cw - 20f, 19f)) {
            Animations.mode.next(); ModuleManager.save(); return true;
        }
        final float brightnessY = y + 410f;
        final BaseModule brightness = ModuleManager.getMod("Brightness");
        if (brightness != null && GuiRender.within(mx, my, cx + 10f,
                brightnessY + 28f, cw - 20f, 17f)) {
            brightness.toggle();
            ModuleManager.save();
            return true;
        }
        int glintRow = 0;
        for (GlintSettings setting : GlintSettings.values()) {
            final float rowY = y + GLINT_SETTINGS_Y + 29f + glintRow++ * 18f;
            if (GuiRender.within(mx, my, cx + 10f, rowY, cw - 20f, 17f)) {
                setting.toggle();
                return true;
            }
        }
        final float wayY = y + WAYPOINT_SETTINGS_Y;
        final BaseModule wp = ModuleManager.getMod("Waypoints");
        if (wp != null && GuiRender.within(mx, my, cx + 10f, wayY + 28f, cw - 20f, 17f)) {
            wp.toggle(); return true;
        }
        if (GuiRender.within(mx, my, cx + cw - 155f, wayY + 56f, 72f, 20f)) {
            openWaypointNameDialog();
            return true;
        }
        if (GuiRender.within(mx, my, cx + cw - 85f, wayY + 56f, 75f, 20f)) {
            WaypointManager.clear(); return true;
        }
        int wi = 0;
        for (final WayPoint point : new ArrayList<WayPoint>(WaypointManager.getWaypoints())) {
            final float rowY = wayY + 78f + wi++ * 20f;
            if (GuiRender.within(mx, my, cx + cw - 66f, rowY, 63f, 17f)) {
                WaypointManager.remove(point.getName());
                return true;
            }
        }
        return true;
    }

    private void updateRgb(final int mx, final int my, final float y) {
        final float cx = contentX(), cw = contentWidth() - 4f;
        final float seg = (cw - 23f) / 3f;
        for (int c = 0; c < 3; ++c) {
            final float tx = cx + 11f + c * seg, tw = (cw - 45f) / 3f;
            if (my >= y + 104f && my <= y + 122f && mx >= tx && mx <= tx + tw) {
                final int channel = Math.max(0, Math.min(255, (int)(255f * (mx - tx) / tw)));
                if (c == 0) customColor = (customColor & 0x00FFFF) | (channel << 16);
                if (c == 1) customColor = (customColor & 0xFF00FF) | (channel << 8);
                if (c == 2) customColor = (customColor & 0xFFFF00) | channel;
                setPalette(7);
                return;
            }
        }
    }

    /** Place each card in the currently shortest column, like the reference layout. */
    private void drawColumns(final int mx, final int my, final float open) {
        final float x = contentX();
        final float y = contentY();
        final float h = contentHeight();
        final float w = columnWidth();
        final int n = columns();
        final float[] heights = new float[n];
        final boolean inView = GuiRender.within(mx, my, x, y, contentWidth(), h);
        final float fade = tabAnim.update(1f, 15f);
        scrollTarget = Math.max(0f, Math.min(scrollTarget, maxScroll));
        final float scroll = scrollAnim.update(scrollTarget, 18f);
        GuiRender.pushScissor(x, y, contentWidth(), h);
        GuiRender.alpha = open * fade;
        GuiRender.mouseEnabled = inView && !dragging;
        for (final ElementButton b : current().buttons) {
            int col = 0;
            for (int j = 1; j < n; ++j) if (heights[j] < heights[col]) col = j;
            final float bx = x + col * (w + GAP);
            final float by = y + heights[col] - scroll;
            final float bh = b.getPanelHeight();
            if (by + bh >= y && by <= y + h) {
                b.drawPanel(bx, by, w, mx, my);
            } else {
                // Keep current hitboxes out of the viewport for offscreen cards.
                b.setPanelPosition(bx, by, w);
            }
            heights[col] += bh + GAP;
        }
        GuiRender.popScissor();
        float tallest = 0f;
        for (final float value : heights) tallest = Math.max(tallest, value);
        maxScroll = Math.max(0f, tallest - GAP - h + 3f);
        scrollTarget = Math.max(0f, Math.min(scrollTarget, maxScroll));
        GuiRender.alpha = open;
        if (maxScroll > 0f) {
            final float trackH = h - 2f;
            final float thumbH = Math.max(20f, trackH * h / (h + maxScroll));
            final float thumbY = y + (trackH - thumbH) * scroll / maxScroll;
            GuiRender.roundedRect(x + contentWidth() - 2f, y, 2f, trackH, 1f,
                    GuiRender.argb(40, 255, 255, 255));
            GuiRender.roundedRect(x + contentWidth() - 2f, thumbY, 2f, thumbH, 1f,
                    Theme.ACCENT_A, Theme.ACCENT_B);
        }
    }

    @Override
    public void mouseClicked(final int mx, final int my, final int button) throws IOException {
        if (button == 3 || button == 4) {
            for (final Tab tab : tabs) for (final ElementButton b : tab.buttons) {
                if (b.bindMouseButton(button)) {
                    ModuleManager.save();
                    return;
                }
            }
        }
        if (waypointNameField != null) {
            onWaypointDialogClick(mx, my, button);
            return; // Prevent the click from reaching settings or module cards.
        }
        if (tabs.isEmpty()) return;
        if (button == 0 && GuiRender.within(mx, my, winX + 5f, settingsY(), SIDEBAR - 10f, 33f)) {
            settingsPage = !settingsPage;
            scrollTarget = maxScroll = 0f;
            scrollAnim.set(0f);
            return;
        }
        if (button == 0) {
            for (int i = 0; i < tabs.size(); ++i) {
                if (GuiRender.within(mx, my, winX + 4f, tabY(i),
                        SIDEBAR - 8f, tabSpacing())) {
                    if (settingsPage) {
                        settingsPage = false;
                        selected = i;
                        scrollTarget = maxScroll = 0f;
                        scrollAnim.set(0f);
                        saveSettings();
                    } else choose(i);
                    return;
                }
            }
            if (GuiRender.within(mx, my, winX, winY, windowWidth, 11f) ||
                    GuiRender.within(mx, my, winX + SIDEBAR, winY, windowWidth - SIDEBAR, TOP - 5f)) {
                dragging = true;
                dragX = mx - winX;
                dragY = my - winY;
                return;
            }
        }
        if (GuiRender.within(mx, my, contentX(), contentY(), contentWidth(), contentHeight())) {
            if (settingsPage) onSettingsClick(mx, my, button);
            else {
                if (button == 2) for (final ElementButton b : current().buttons) b.cancelBind();
                for (final ElementButton b : current().buttons) b.mouseClickedPanel(mx, my, button);
            }
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        if (waypointNameField != null) return;
        final int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && !tabs.isEmpty()) {
            final int mx = Mouse.getEventX() * width / mc.displayWidth;
            final int my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            if (GuiRender.within(mx, my, contentX(), contentY(), contentWidth(), contentHeight())) {
                scrollTarget = Math.max(0f, Math.min(maxScroll,
                        scrollTarget - Integer.signum(wheel) * 34f));
            }
        }
    }

    @Override
    protected void keyTyped(final char c, final int key) throws IOException {
        if (waypointNameField != null) {
            if (key == Keyboard.KEY_ESCAPE) closeWaypointNameDialog();
            else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) saveNamedWaypoint();
            else {
                waypointNameField.textboxKeyTyped(c, key);
                waypointNameError = "";
            }
            return;
        }
        boolean binding = false;
        for (final Tab tab : tabs) for (final ElementButton b : tab.buttons)
            if (b.isWaitingForBind()) binding = true;
        if (binding) {
            for (final Tab tab : tabs) for (final ElementButton b : tab.buttons)
                if (b.isWaitingForBind()) b.keyTyped(c, key);
            ModuleManager.save();
            return;
        }
        final BaseModule gui = ModuleManager.getMod("GUI");
        if (gui != null && Keyboard.getKeyName(key).equalsIgnoreCase(gui.getBind())) {
            gui.setEnabled(false);
            return;
        }
        super.keyTyped(c, key);
    }

    @Override
    public void onGuiClosed() {
        if (waypointNameField != null) closeWaypointNameDialog();
        ModuleManager.getMod("GUI").setEnabled(false);
        Mouse.setGrabbed(true);
        saveSettings();
        savePreferences();
        ModuleManager.save();
    }
}
