package client.ashido.base.render.ui.clickgui;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.value.BaseValue;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.base.utilities.RuinFonts;
import client.ashido.base.utilities.KeyboardUtils;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;

/** GameSense styled layout with Ruin's own module and value controls. */
public final class SkeetGui extends GuiScreen {
    private static final int BACK = 0xFF111111;
    private static final int PANEL = 0xFF151515;
    private static final int ROW = 0xFF222222;
    private static final int BORDER = 0xFF3D414C;
    private static final int ACCENT = 0xFF25B8E2;
    private static final int TEXT = 0xFFF3F3F3;
    private static final int MUTED = 0xFF919191;
    private static final int SIDEBAR = 86;
    private static final int LIST = 220;
    private static final int TOP = 30;
    private static final int BOTTOM = 15;
    private static final int ROW_HEIGHT = 20;
    private static final int VALUE_HEIGHT = 30;
    private static final int MODE_WIDTH = 98;
    private static final int MODE_ROW_HEIGHT = 13;
    private static final int MODE_VISIBLE_ROWS = 7;
    private final List<BaseModule.Type> categories = new ArrayList<BaseModule.Type>();
    private BaseModule.Type category;
    private BaseModule selected;
    private int x, y, w, h;
    private int moduleScroll, valueScroll;
    private boolean dragging, draggingSlider, waitingForBind;
    private int dragX, dragY;
    private SliderValue activeSlider;
    private ModeValue openMode;
    private boolean settingsPage;
    private int modeScroll;
    private static final String[] SETTINGS_MODULES = {
            "Brightness", "AntiEffects", "Animations", "Waypoints", "Block Outlines", "Item Physics"
    };

    public SkeetGui() {
        for (BaseModule.Type type : BaseModule.Type.values()) {
            if (type == BaseModule.Type.WORLD || type == BaseModule.Type.PLAYER) continue;
            for (BaseModule module : ModuleManager.getModules()) {
                if (module.getType() == type || type == BaseModule.Type.EXPLOIT
                        && module.getType() == BaseModule.Type.PLAYER) {
                    categories.add(type);
                    break;
                }
            }
        }
        if (!categories.isEmpty()) category = categories.get(0);
    }

    @Override public void initGui() {
        super.initGui();
        w = Math.min(630, Math.max(330, width - 20));
        h = Math.min(475, Math.max(230, height - 20));
        if (x == 0 && y == 0) {
            x = (width - w) / 2;
            y = (height - h) / 2;
        }
        clamp();
        mc.mouseHelper.ungrabMouseCursor();
    }

    private void clamp() {
        x = Math.max(0, Math.min(width - w, x));
        y = Math.max(0, Math.min(height - h, y));
    }

    private List<BaseModule> modules() {
        List<BaseModule> result = new ArrayList<BaseModule>();
        if (settingsPage) {
            for (String name : SETTINGS_MODULES) {
                BaseModule module = ModuleManager.getMod(name);
                if (module != null) result.add(module);
            }
            return result;
        }
        for (BaseModule module : ModuleManager.getModules()) {
            if (module.getType() == category || category == BaseModule.Type.EXPLOIT
                    && module.getType() == BaseModule.Type.PLAYER) {
                if (!isSettingsModule(module)) result.add(module);
            }
        }
        return result;
    }

    private boolean isSettingsModule(BaseModule module) {
        for (String name : SETTINGS_MODULES)
            if (name.equalsIgnoreCase(module.getName())) return true;
        return false;
    }

    private boolean selectionVisible() { return selected != null && modules().contains(selected); }

    private int visibleRows() { return Math.max(1, (h - TOP - BOTTOM - 43 - (settingsPage ? 39 : 0)) / ROW_HEIGHT); }
    private int contentX() { return x + SIDEBAR + LIST; }
    private int contentW() { return w - SIDEBAR - LIST; }
    private int listY() { return y + TOP + 29 + (settingsPage ? 39 : 0); }
    private int valueY() { return y + TOP + 31; }
    private int availableValues() { return Math.max(1, (h - TOP - BOTTOM - 44) / VALUE_HEIGHT); }
    private int categoryStep() {
        return Math.min(33, Math.max(23, (h - TOP - BOTTOM - 10) / Math.max(1, categories.size())));
    }

    private void frame(int left, int top, int right, int bottom) {
        Gui.drawRect(left, top, right, bottom, 0xFF050505);
        Gui.drawRect(left + 1, top + 1, right - 1, bottom - 1, 0xFF383838);
        Gui.drawRect(left + 2, top + 2, right - 2, bottom - 2, PANEL);
    }

    private void groupTitle(String title, int left, int top, int right) {
        title = fit(title, right - left - 31, 0.72F);
        Gui.drawRect(left + 9, top, left + 18 + textWidth(title, 0.72F), top + 3, PANEL);
        text(title, left + 13, top - 4, TEXT, 0.72F);
    }

    private void text(String value, float tx, float ty, int color, float scale) {
        GL11.glPushMatrix();
        GL11.glTranslatef(tx, ty, 0);
        GL11.glScalef(scale, scale, 1);
        RuinFonts.ui().drawString(value, 0, 0, color, false);
        GL11.glPopMatrix();
    }

    private int textWidth(String value, float scale) {
        return Math.round(RuinFonts.ui().getStringWidth(value) * scale);
    }

    private String fit(String value, int width, float scale) {
        return RuinFonts.ui().trimStringToWidth(value, Math.max(1, (int) (width / scale)));
    }

    private void rainbowStrip() {
        int left = x + 6, right = x + w - 6;
        for (int px = left; px < right; px += 3) {
            float hue = (px - left) / (float) Math.max(1, right - left);
            int rgb = java.awt.Color.HSBtoRGB((0.55F + hue * 0.96F) % 1.0F, 0.78F, 0.94F);
            Gui.drawRect(px, y + 5, Math.min(right, px + 3), y + 7, rgb);
        }
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        if (dragging) {
            if (Mouse.isButtonDown(0)) {
                x = mouseX - dragX;
                y = mouseY - dragY;
                clamp();
            } else dragging = false;
        }
        if (draggingSlider) {
            if (Mouse.isButtonDown(0) && activeSlider != null) updateSlider(activeSlider, mouseX);
            else { draggingSlider = false; activeSlider = null; }
        }
        Gui.drawRect(x - 5, y - 5, x + w + 5, y + h + 5, 0x8A000000);
        Gui.drawRect(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF050505);
        Gui.drawRect(x - 2, y - 2, x + w + 2, y + h + 2, BORDER);
        Gui.drawRect(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF050505);
        Gui.drawRect(x, y, x + w, y + h, BACK);
        rainbowStrip();
        Gui.drawRect(x + 6, y + TOP - 1, x + w - 6, y + TOP, 0xFF303030);
        Gui.drawRect(x + 5, y + TOP, x + SIDEBAR - 2, y + h - BOTTOM, 0xFF101010);
        Gui.drawRect(x + SIDEBAR - 2, y + TOP, x + SIDEBAR - 1, y + h - BOTTOM, 0xFF303030);
        int panelTop = y + TOP + 12;
        frame(x + SIDEBAR + 8, panelTop, contentX() - 5, y + h - BOTTOM - 5);
        frame(contentX() + 7, panelTop, x + w - 8, y + h - BOTTOM - 5);
        groupTitle(settingsPage ? "Client Settings" : "Modules", x + SIDEBAR + 8, panelTop, contentX() - 5);
        groupTitle(!selectionVisible() ? "Settings" : selected.getName(),
                contentX() + 7, panelTop, x + w - 8);
        Gui.drawRect(x + 6, y + h - BOTTOM, x + w - 6, y + h - BOTTOM + 1, 0xFF303030);
        text("ruin", x + 13, y + 13, TEXT, 0.82F);
        text("/ skeet", x + 13 + textWidth("ruin", 0.82F) + 6, y + 14, ACCENT, 0.7F);
        text("visual settings", x + w - 13 - textWidth("visual settings", 0.65F), y + 14, MUTED, 0.65F);

        for (int i = 0; i < categories.size(); i++) {
            int cy = y + TOP + 9 + i * categoryStep();
            BaseModule.Type type = categories.get(i);
            boolean current = !settingsPage && type == category;
            if (current) {
                Gui.drawRect(x + 6, cy, x + SIDEBAR - 2, cy + categoryStep() - 2, BACK);
                Gui.drawRect(x + 6, cy, x + 8, cy + categoryStep() - 2, ACCENT);
            } else if (mouseX >= x + 6 && mouseX < x + SIDEBAR - 2
                    && mouseY >= cy && mouseY < cy + categoryStep() - 2) {
                Gui.drawRect(x + 6, cy, x + SIDEBAR - 2, cy + categoryStep() - 2, 0xFF1A1A1A);
            }
            String label = type == BaseModule.Type.EXPLOIT ? "Misc" :
                    Character.toUpperCase(type.name().charAt(0)) + type.name().substring(1).toLowerCase();
            text(fit(label, SIDEBAR - 17, 0.7F), x + 15, cy + 8,
                    current ? TEXT : MUTED, 0.7F);
        }

        int setY = y + h - BOTTOM - 29;
        Gui.drawRect(x + 7, setY, x + SIDEBAR - 3, setY + 23,
                settingsPage ? 0xFF253B47 : 0xFF1A1A1A);
        Gui.drawRect(x + 7, setY, x + 9, setY + 23, settingsPage ? ACCENT : 0xFF464646);
        text("SET", x + 16, setY + 7, settingsPage ? TEXT : MUTED, 0.72F);

        if (settingsPage) {
            int sx = x + SIDEBAR + 17, sy = y + TOP + 32;
            checkbox(sx, sy + 3, RuinFonts.VANILLA.equals(RuinFonts.family),
                    mouseX >= sx && mouseX < contentX() - 10 && mouseY >= sy && mouseY < sy + 22);
            text("Minecraft font", sx + 14, sy + 2, TEXT, 0.72F);
            text("Visual modules", sx, sy + 31, MUTED, 0.65F);
        }

        List<BaseModule> modules = modules();
        int rows = visibleRows();
        moduleScroll = Math.max(0, Math.min(moduleScroll, Math.max(0, modules.size() - rows)));
        for (int i = 0; i < rows && i + moduleScroll < modules.size(); i++) {
            BaseModule module = modules.get(i + moduleScroll);
            int ry = listY() + i * ROW_HEIGHT;
            if (module == selected || mouseX >= x + SIDEBAR + 12 && mouseX < contentX() - 9
                    && mouseY >= ry && mouseY < ry + ROW_HEIGHT - 2)
                Gui.drawRect(x + SIDEBAR + 12, ry, contentX() - 9,
                        ry + ROW_HEIGHT - 2, module == selected ? ROW : 0xFF1D1D1D);
            checkbox(x + SIDEBAR + 17, ry + 5, module.isEnabled(),
                    mouseX >= x + SIDEBAR + 14 && mouseX < x + SIDEBAR + 31
                    && mouseY >= ry && mouseY < ry + ROW_HEIGHT);
            String bind = module.getBind();
            String bindTag = bind == null || bind.isEmpty() || "NONE".equalsIgnoreCase(bind)
                    ? "" : "[" + bind + "]";
            int tagWidth = textWidth(bindTag, 0.60F);
            text(fit(module.getName(), LIST - 54 - tagWidth, 0.71F),
                    x + SIDEBAR + 31, ry + 4, module == selected ? TEXT : MUTED, 0.71F);
            if (!bindTag.isEmpty())
                text(bindTag, contentX() - 12 - tagWidth, ry + 4, MUTED, 0.60F);
        }

        int px = contentX() + 18;
        int panelRight = x + w - 20;
        if (!selectionVisible()) {
            text("Select a module", px + 2, y + TOP + 31, MUTED, 0.71F);
        } else {
            String status = selected.isEnabled() ? "ENABLED" : "DISABLED";
            text(status, panelRight - textWidth(status, 0.6F), y + TOP + 24,
                    selected.isEnabled() ? ACCENT : MUTED, 0.6F);
            List<BaseValue> values = selected.getValues();
            int available = availableValues();
            valueScroll = Math.max(0, Math.min(valueScroll, Math.max(0, values.size() - available)));
            for (int i = 0; i < available && i + valueScroll < values.size(); i++) {
                BaseValue value = values.get(i + valueScroll);
                int vy = valueY() + i * VALUE_HEIGHT;
                if (value instanceof OptionValue) {
                    OptionValue option = (OptionValue) value;
                    text(fit(value.getName(), contentW() - 58, 0.7F),
                            px + 14, vy + 4, TEXT, 0.7F);
                    checkbox(px + 1, vy + 5, option.getValue(),
                            mouseX >= px - 2 && mouseX < panelRight
                            && mouseY >= vy && mouseY < vy + 18);
                } else if (value instanceof ModeValue) {
                    ModeValue mode = (ModeValue) value;
                    int boxRight = Math.min(panelRight, px + MODE_WIDTH);
                    text(fit(value.getName(), contentW() - 45, 0.66F),
                            px, vy, MUTED, 0.66F);
                    Gui.drawRect(px, vy + 11, boxRight, vy + 25, 0xFF050505);
                    drawGradientRect(px + 1, vy + 12, boxRight - 1, vy + 24,
                            0xFF303030, 0xFF202020);
                    text(fit(mode.getMode(), boxRight - px - 19, 0.68F),
                            px + 4, vy + 13, TEXT, 0.68F);
                    text(openMode == mode ? "^" : "v", boxRight - 10, vy + 13,
                            openMode == mode ? ACCENT : MUTED, 0.66F);
                } else if (value instanceof SliderValue) {
                    SliderValue slider = (SliderValue) value;
                    text(fit(value.getName(), contentW() - 75, 0.66F),
                            px, vy, MUTED, 0.66F);
                    String amount = sliderAmount(slider);
                    text(amount, panelRight - textWidth(amount, 0.66F), vy, TEXT, 0.66F);
                    int barTop = vy + 17;
                    int barLeft = px + 6, barRight = panelRight - 6;
                    Gui.drawRect(barLeft - 1, barTop - 1, barRight + 1, barTop + 5, 0xFF090909);
                    drawGradientRect(barLeft, barTop, barRight, barTop + 4,
                            0xFF2E2E2E, 0xFF1B1B1B);
                    float fraction = (slider.getValue() - slider.getMinimum()) /
                            Math.max(0.001F, slider.getMaximum() - slider.getMinimum());
                    fraction = Math.max(0F, Math.min(1F, fraction));
                    int fillRight = barLeft + Math.round((barRight - barLeft) * fraction);
                    int fillLeft = barLeft;
                    if (slider.getMinimum() < 0F && slider.getMaximum() == -slider.getMinimum()) {
                        int center = barLeft + (barRight - barLeft) / 2;
                        fillLeft = Math.min(center, fillRight);
                        fillRight = Math.max(center, fillRight);
                    }
                    if (fillRight > fillLeft) drawGradientRect(fillLeft, barTop, fillRight, barTop + 4,
                            0xFF50C8EC, 0xFF1689B4);
                    boolean minusHover = mouseX >= px && mouseX < barLeft && mouseY >= barTop - 3 && mouseY <= barTop + 6;
                    boolean plusHover = mouseX > barRight && mouseX <= panelRight && mouseY >= barTop - 3 && mouseY <= barTop + 6;
                    Gui.drawRect(px + 1, barTop + 1, barLeft - 2, barTop + 2, minusHover ? TEXT : MUTED);
                    Gui.drawRect(barRight + 2, barTop + 1, panelRight - 1, barTop + 2, plusHover ? TEXT : MUTED);
                    Gui.drawRect(barRight + 3, barTop, barRight + 4, barTop + 3, plusHover ? TEXT : MUTED);
                }
            }
        }
        drawModeDropdown(mouseX, mouseY);
        text("LMB select  /  RMB toggle  /  MMB bind", x + 13, y + h - 12, MUTED, 0.6F);
        if (waitingForBind) text("Press a key for " + selected.getName(),
                contentX() + 12, y + h - 12, ACCENT, 0.65F);
    }

    private int[] modeDropdownBounds() {
        if (openMode == null || !selectionVisible()) return null;
        int index = selected.getValues().indexOf(openMode);
        if (index < valueScroll || index >= valueScroll + availableValues()) return null;
        String[] choices = openMode.getModes();
        if (choices == null || choices.length == 0) return null;
        int left = contentX() + 18;
        int right = Math.min(x + w - 20, left + MODE_WIDTH);
        int boxTop = valueY() + (index - valueScroll) * VALUE_HEIGHT + 11;
        int wanted = Math.min(MODE_VISIBLE_ROWS, choices.length);
        int below = Math.max(0, (y + h - BOTTOM - 7 - (boxTop + 14)) / MODE_ROW_HEIGHT);
        int above = Math.max(0, (boxTop - (y + TOP + 16)) / MODE_ROW_HEIGHT);
        boolean down = below >= wanted || below >= above;
        int rows = Math.max(1, Math.min(wanted, down ? below : above));
        int top = down ? boxTop + 14 : boxTop - rows * MODE_ROW_HEIGHT;
        return new int[] {left, top, right, top + rows * MODE_ROW_HEIGHT, rows};
    }

    private void drawModeDropdown(int mouseX, int mouseY) {
        int[] bounds = modeDropdownBounds();
        if (bounds == null) return;
        int left = bounds[0], top = bounds[1], right = bounds[2], rows = bounds[4];
        modeScroll = Math.max(0, Math.min(modeScroll, openMode.getModes().length - rows));
        Gui.drawRect(left - 1, top - 1, right + 1, bounds[3] + 1, 0xFF050505);
        Gui.drawRect(left, top, right, bounds[3], 0xFF292929);
        for (int i = 0; i < rows; i++) {
            String choice = openMode.getModes()[i + modeScroll];
            int ry = top + i * MODE_ROW_HEIGHT;
            boolean chosen = choice.equals(openMode.getMode());
            boolean hovered = mouseX >= left && mouseX < right && mouseY >= ry && mouseY < ry + MODE_ROW_HEIGHT;
            Gui.drawRect(left + 1, ry + 1, right - 1, ry + MODE_ROW_HEIGHT,
                    hovered ? 0xFF343434 : 0xFF1D1D1D);
            if (chosen) Gui.drawRect(left + 1, ry + 1, left + 3, ry + MODE_ROW_HEIGHT, ACCENT);
            text(fit(choice, right - left - 9, 0.67F), left + 5, ry + 2,
                    chosen ? ACCENT : TEXT, 0.67F);
        }
    }

    private String sliderAmount(SliderValue slider) {
        float step = slider.getIncrement();
        int decimals = step > 0F ? Math.max(0, Math.min(4,
                new BigDecimal(Float.toString(step)).stripTrailingZeros().scale())) : 2;
        return String.format(Locale.ROOT, "%1$." + decimals + "f", slider.getValue());
    }

    private void checkbox(int bx, int by, boolean checked, boolean hover) {
        Gui.drawRect(bx, by, bx + 8, by + 8, 0xFF090909);
        drawGradientRect(bx + 1, by + 1, bx + 7, by + 7,
                hover && !checked ? 0xFF575757 : 0xFF4C4C4C,
                hover && !checked ? 0xFF3B3B3B : 0xFF333333);
        if (checked) drawGradientRect(bx + 1, by + 1, bx + 7, by + 7,
                0xFF4EC8EC, 0xFF1287B2);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (waitingForBind && selected != null && (button == 3 || button == 4)) {
            selected.setBind(KeyboardUtils.mouseButtonName(button));
            waitingForBind = false;
            ModuleManager.save();
            return;
        }
        if (openMode != null && button == 0) {
            int[] bounds = modeDropdownBounds();
            if (bounds != null && mouseX >= bounds[0] && mouseX < bounds[2]
                    && mouseY >= bounds[1] && mouseY < bounds[3]) {
                int option = modeScroll + (mouseY - bounds[1]) / MODE_ROW_HEIGHT;
                if (option >= 0 && option < openMode.getModes().length)
                    openMode.setMode(openMode.getModes()[option]);
                openMode = null;
                return;
            }
            int index = selected == null ? -1 : selected.getValues().indexOf(openMode);
            int boxTop = valueY() + (index - valueScroll) * VALUE_HEIGHT + 11;
            int boxLeft = contentX() + 18;
            if (index < valueScroll || index >= valueScroll + availableValues()
                    || mouseX < boxLeft || mouseX >= Math.min(x + w - 20, boxLeft + MODE_WIDTH)
                    || mouseY < boxTop || mouseY >= boxTop + 14) openMode = null;
        }
        if (button == 0 && mouseY >= y && mouseY < y + TOP && mouseX >= x && mouseX < x + w) {
            dragging = true; dragX = mouseX - x; dragY = mouseY - y; return;
        }
        if (button == 0 && mouseX >= x + 7 && mouseX < x + SIDEBAR - 3
                && mouseY >= y + h - BOTTOM - 29 && mouseY < y + h - BOTTOM - 6) {
            settingsPage = true; selected = null; moduleScroll = valueScroll = 0;
            openMode = null; waitingForBind = false; return;
        }
        if (mouseX >= x && mouseX < x + SIDEBAR && mouseY >= y + TOP) {
            for (int i = 0; i < categories.size(); i++) {
                int cy = y + TOP + 9 + i * categoryStep();
                if (mouseY >= cy && mouseY < cy + categoryStep() - 2) {
                    category = categories.get(i); settingsPage = false; selected = null; openMode = null;
                    moduleScroll = valueScroll = 0; waitingForBind = false; return;
                }
            }
        }
        if (settingsPage) {
            int sx = x + SIDEBAR + 17, sy = y + TOP + 32;
            if (button == 0 && mouseX >= sx && mouseX < contentX() - 10
                    && mouseY >= sy && mouseY < sy + 22) {
                RuinFonts.family = RuinFonts.VANILLA.equals(RuinFonts.family) ? "Arial" : RuinFonts.VANILLA;
                RuinFonts.changed();
                return;
            }
        }
        if (mouseY < listY() || mouseY >= y + h - BOTTOM - 5) return;
        if (mouseX >= x + SIDEBAR && mouseX < contentX()) {
            List<BaseModule> modules = modules();
            int visibleRow = (mouseY - listY()) / ROW_HEIGHT;
            if (visibleRow < 0 || visibleRow >= visibleRows()) return;
            int row = visibleRow + moduleScroll;
            if (row < 0 || row >= modules.size()) return;
            BaseModule module = modules.get(row);
            if (button == 1 || button == 0 && mouseX < x + SIDEBAR + 32) module.toggle();
            else if (button == 2) { selected = module; openMode = null; waitingForBind = true; }
            else if (button == 0) { selected = module; valueScroll = 0; openMode = null; }
            return;
        }
        if (selected == null || mouseX < contentX() || mouseX >= x + w) return;
        if (mouseY < valueY()) return;
        int visibleRow = (mouseY - valueY()) / VALUE_HEIGHT;
        int available = availableValues();
        if (visibleRow < 0 || visibleRow >= available) return;
        int row = visibleRow + valueScroll;
        List<BaseValue> values = selected.getValues();
        if (row < 0 || row >= values.size()) return;
        BaseValue value = values.get(row);
        if (button == 0 && value instanceof OptionValue) {
            openMode = null;
            OptionValue option = (OptionValue) value;
            option.setValue(!option.getValue());
        } else if (button == 0 && value instanceof ModeValue) {
            int left = contentX() + 18;
            int right = Math.min(x + w - 20, left + MODE_WIDTH);
            int top = valueY() + visibleRow * VALUE_HEIGHT + 11;
            if (mouseX >= left && mouseX < right && mouseY >= top && mouseY < top + 14) {
                ModeValue mode = (ModeValue) value;
                if (openMode == mode) openMode = null;
                else {
                    openMode = mode;
                    int modeIndex = java.util.Arrays.asList(mode.getModes()).indexOf(mode.getMode());
                    modeScroll = Math.max(0, Math.min(modeIndex - 2,
                            Math.max(0, mode.getModes().length - MODE_VISIBLE_ROWS)));
                }
            } else openMode = null;
        } else if (button == 0 && value instanceof SliderValue
                && mouseY >= valueY() + visibleRow * VALUE_HEIGHT + 13
                && mouseY < valueY() + visibleRow * VALUE_HEIGHT + 28
                && mouseX >= contentX() + 18 && mouseX < x + w - 20) {
            SliderValue slider = (SliderValue) value;
            openMode = null;
            int barLeft = contentX() + 24;
            int barRight = x + w - 26;
            if (mouseX < barLeft) stepSlider(slider, -1);
            else if (mouseX >= barRight) stepSlider(slider, 1);
            else {
                activeSlider = slider;
                draggingSlider = true;
                updateSlider(activeSlider, mouseX);
            }
        }
    }

    private void stepSlider(SliderValue slider, int direction) {
        float step = slider.getIncrement() > 0F ? slider.getIncrement() :
                (slider.getMaximum() - slider.getMinimum()) / 100F;
        float value = slider.getValue() + direction * step;
        if (slider.getIncrement() > 0F) value = slider.getMinimum() +
                Math.round((value - slider.getMinimum()) / step) * step;
        slider.setValue(Math.max(slider.getMinimum(), Math.min(slider.getMaximum(), value)));
    }

    private void updateSlider(SliderValue slider, int mouseX) {
        int px = contentX() + 24, right = x + w - 26;
        float fraction = Math.max(0f, Math.min(1f, (mouseX - px) / (float) Math.max(1, right - px)));
        float min = slider.getMinimum(), max = slider.getMaximum(), increment = slider.getIncrement();
        float value = min + (max - min) * fraction;
        if (increment > 0f) value = min + Math.round((value - min) / increment) * increment;
        slider.setValue(Math.max(min, Math.min(max, value)));
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int mx = Mouse.getEventX() * width / mc.displayWidth;
        int my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        int step = wheel > 0 ? -1 : 1;
        int[] dropdown = modeDropdownBounds();
        if (dropdown != null && mx >= dropdown[0] && mx < dropdown[2]
                && my >= dropdown[1] && my < dropdown[3]) {
            modeScroll = Math.max(0, Math.min(modeScroll + step,
                    openMode.getModes().length - dropdown[4]));
            return;
        }
        openMode = null;
        if (mx >= x + SIDEBAR && mx < contentX() && my >= y + TOP && my < y + h - BOTTOM)
            moduleScroll = Math.max(0, Math.min(moduleScroll + step, Math.max(0, modules().size() - visibleRows())));
        else if (mx >= contentX() && mx < x + w && selected != null)
            valueScroll = Math.max(0, Math.min(valueScroll + step,
                    Math.max(0, selected.getValues().size() - availableValues())));
    }

    @Override protected void keyTyped(char character, int key) throws IOException {
        if (openMode != null && key == Keyboard.KEY_ESCAPE) {
            openMode = null;
            return;
        }
        if (waitingForBind && selected != null) {
            if (key == Keyboard.KEY_BACK || key == Keyboard.KEY_DELETE) selected.setBind("");
            else if (key != Keyboard.KEY_ESCAPE && key != Keyboard.KEY_NONE)
                selected.setBind(Keyboard.getKeyName(key));
            waitingForBind = false;
            ModuleManager.save();
            return;
        }
        super.keyTyped(character, key);
    }

    @Override public void onGuiClosed() {
        BaseModule gui = ModuleManager.getMod("GUI");
        if (gui.isEnabled()) gui.setEnabled(false);
        ModuleManager.save();
        Mouse.setGrabbed(true);
    }

    @Override public boolean doesGuiPauseGame() { return false; }
}
