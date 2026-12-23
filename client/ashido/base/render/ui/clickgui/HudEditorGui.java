package client.ashido.base.render.ui.clickgui;

import java.io.IOException;
import org.lwjgl.input.Mouse;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

/** Positions, sizes, and labels for the HUD components with layout support. */
public final class HudEditorGui extends GuiScreen {
    private static final String[] IDS = {
            HudLayout.BRAND, HudLayout.BPS, HudLayout.COOLDOWNS, HudLayout.TARGET,
            HudLayout.ARMOR, HudLayout.POTIONS, HudLayout.SOULS,
            HudLayout.KEYSTROKES, HudLayout.SCOREBOARD
    };
    private static final String[] LABELS = {"Brand / Coordinates", "BPS", "Cosmic Cooldowns",
            "Target HUD", "Armor HUD", "Potion HUD", "Souls HUD",
            "Keystrokes", "Scoreboard"};
    private static final int[] WIDTHS = {150, 84, 206, 226, 100, 160, 110, 64, 160};
    private static final int[] HEIGHTS = {44, 20, 68, 82, 80, 120, 20, 75, 120};
    private final GuiScreen parent;
    private GuiTextField labelField;
    private int selected = -1, drag = -1;
    private boolean resizing;
    private float offsetX, offsetY, baseScale, baseMouseX;

    public HudEditorGui(GuiScreen parent) { this.parent = parent; }

    @Override public void initGui() {
        mc.mouseHelper.ungrabMouseCursor();
        labelField = new GuiTextField(0, fontRendererObj, width / 2 - 90, 35, 180, 18);
        labelField.setMaxStringLength(48);
        labelField.setEnabled(false);
    }

    private String defaultText(int i) {
        return i == 0 ? "Ruin" : i == 1 ? "BPS" : i == 2 ? "Cooldowns" : LABELS[i];
    }

    private HudLayout.Box box(int i) {
        float scale = HudLayout.scale(IDS[i]);
        float w = WIDTHS[i] * scale, h = HEIGHTS[i] * scale;
        float x = i == 3 || i == 6 ? width / 2f - w / 2f
                : i == 5 || i == 8 ? width - w - 5f : i == 2 ? 8f : 4f;
        float y = i == 3 ? height / 2f + 10f : i == 6 ? height / 1.95f - 5f
                : i == 5 ? height - 135f : i == 8 ? height / 2f - 45f
                : i == 7 ? height - 96f : i == 4 ? 80f : i == 2 ? 75f : i == 1 ? 51f : 4f;
        return HudLayout.box(IDS[i], x, y, w, h, width, height);
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        if (drag >= 0) {
            if (!Mouse.isButtonDown(0)) {
                HudLayout.save();
                drag = -1;
            } else if (resizing) {
                float delta = (mouseX - baseMouseX) / WIDTHS[drag];
                HudLayout.scale(IDS[drag], baseScale + delta);
            } else {
                HudLayout.Box b = box(drag);
                HudLayout.move(IDS[drag], mouseX - offsetX, mouseY - offsetY,
                        b.width, b.height, width, height);
            }
        }
        Gui.drawRect(width / 2 - 145, 5, width / 2 + 145, 59, 0xDC101018);
        drawCenteredString(fontRendererObj, "HUD EDITOR  -  drag a box; drag its corner to resize",
                width / 2, 12, 0xFFEAEAF0);
        labelField.drawTextBox();
        drawCenteredString(fontRendererObj,
                selected >= 0 ? "Label: " + LABELS[selected] + "  |  Esc to save" : "Select a HUD element to edit its label",
                width / 2, 56, 0xFFBCB4CC);
        for (int i = 0; i < IDS.length; i++) {
            HudLayout.Box b = box(i);
            int x = (int)b.x, y = (int)b.y, w = (int)b.width, h = (int)b.height;
            Gui.drawRect(x, y, x + w, y + h, i == selected ? 0xA5352B50 : 0xAA181822);
            Gui.drawRect(x, y, x + w, y + 1, i == selected ? 0xFF67D8EC : 0xFF8568A8);
            Gui.drawRect(x, y + h - 1, x + w, y + h, 0xFF6A5A82);
            Gui.drawRect(x + w - 7, y + h - 7, x + w, y + h, 0xFF67D8EC);
            fontRendererObj.drawStringWithShadow(HudLayout.text(IDS[i], defaultText(i)),
                    x + 5, y + 5, 0xFFFFFFFF);
            if (h > 27) fontRendererObj.drawStringWithShadow(LABELS[i],
                    x + 5, y + 17, 0xFFAAA4BA);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        labelField.mouseClicked(mouseX, mouseY, button);
        if (button == 0) {
            for (int i = IDS.length - 1; i >= 0; i--) {
                HudLayout.Box b = box(i);
                if (!b.contains(mouseX, mouseY)) continue;
                selected = drag = i;
                resizing = mouseX >= b.x + b.width - 11 && mouseY >= b.y + b.height - 11;
                offsetX = mouseX - b.x;
                offsetY = mouseY - b.y;
                baseScale = HudLayout.scale(IDS[i]);
                baseMouseX = mouseX;
                labelField.setEnabled(i < 3);
                labelField.setText(HudLayout.text(IDS[i], defaultText(i)));
                labelField.setFocused(false);
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override protected void keyTyped(char ch, int key) throws IOException {
        if (labelField.isFocused()) {
            if (key == 1) labelField.setFocused(false);
            else {
                labelField.textboxKeyTyped(ch, key);
                if (selected >= 0) { HudLayout.setText(IDS[selected], labelField.getText()); HudLayout.save(); }
            }
            return;
        }
        if (key == 1) { HudLayout.save(); mc.displayGuiScreen(parent); return; }
        super.keyTyped(ch, key);
    }

    @Override public void onGuiClosed() { HudLayout.save(); }
    @Override public boolean doesGuiPauseGame() { return false; }
}
