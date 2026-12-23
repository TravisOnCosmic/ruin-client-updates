package client.ashido.base.render.ui.clickgui;

import java.awt.Desktop;
import java.io.IOException;
import java.util.List;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.lwjgl.input.Mouse;

import client.ashido.base.config.ConfigManager;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

public final class GuiConfigsTab extends GuiScreen {
    private final GuiScreen parent;
    private GuiTextField name;
    private int selected = -1, scroll;
    private String status = "Configs are single .ruinconfig files.";

    public GuiConfigsTab(GuiScreen parent) { this.parent = parent; }

    private int left() { return width / 2 - 205; }
    private int top() { return 55; }
    private int rows() { return Math.max(1, (height - 140) / 22); }

    @Override public void initGui() {
        buttonList.clear();
        name = new GuiTextField(0, fontRendererObj, left(), 32, 200, 18);
        name.setMaxStringLength(32);
        int x = left(), y = height - 70;
        buttonList.add(new GuiButton(0, x, y, 78, 20, "Save"));
        buttonList.add(new GuiButton(1, x + 83, y, 78, 20, "Load"));
        buttonList.add(new GuiButton(2, x + 166, y, 78, 20, "Delete"));
        buttonList.add(new GuiButton(3, x + 249, y, 78, 20, "Import"));
        buttonList.add(new GuiButton(4, x, y + 24, 161, 20, "Open Config Folder"));
        buttonList.add(new GuiButton(5, x + 166, y + 24, 161, 20, "Back to Click GUI"));
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Gui.drawRect(0, 0, width, height, 0xFF101010);
        Gui.drawRect(0, 0, width, 25, 0xFF050505);
        Gui.drawRect(left() - 8, top() - 4, left() + 335, height - 80, 0xFF171717);
        Gui.drawRect(left() - 8, top() - 4, left() + 335, top() - 3, VisualColors.main());
        drawCenteredString(fontRendererObj, "Configs", width / 2, 9, 0xFFFFFFFF);
        fontRendererObj.drawStringWithShadow("Name", left() + 205, 37, 0xFFAAAAAA);
        name.drawTextBox();
        List<String> configs = ConfigManager.names();
        scroll = Math.min(scroll, Math.max(0, configs.size() - rows()));
        buttonList.get(1).enabled = buttonList.get(2).enabled = selected >= 0 && selected < configs.size();
        for (int row = 0; row < rows() && row + scroll < configs.size(); row++) {
            int index = row + scroll, y = top() + row * 22;
            Gui.drawRect(left(), y, left() + 327, y + 20,
                    index == selected ? 0xFF353535 : mouseX >= left() && mouseX < left() + 327
                    && mouseY >= y && mouseY < y + 20 ? 0xFF262626 : 0xFF202020);
            fontRendererObj.drawStringWithShadow(configs.get(index), left() + 7, y + 6, 0xFFE8E8E8);
        }
        fontRendererObj.drawStringWithShadow(status, left(), height - 91, 0xFFAAAAAA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        name.mouseClicked(mouseX, mouseY, button);
        if (button == 0 && mouseX >= left() && mouseX < left() + 327
                && mouseY >= top() && mouseY < height - 80) {
            int index = scroll + (mouseY - top()) / 22;
            List<String> configs = ConfigManager.names();
            if (index < configs.size()) { selected = index; name.setText(configs.get(index)); return; }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll = Math.max(0, Math.min(
                Math.max(0, ConfigManager.names().size() - rows()), scroll + (wheel < 0 ? 1 : -1)));
    }

    @Override protected void actionPerformed(GuiButton button) throws IOException {
        try {
            List<String> configs = ConfigManager.names();
            switch (button.id) {
                case 0:
                    ConfigManager.save(name.getText().trim());
                    selected = ConfigManager.names().indexOf(name.getText().trim());
                    status = "Saved " + name.getText().trim() + ".ruinconfig";
                    break;
                case 1:
                    if (selected >= 0 && selected < configs.size()) {
                        ConfigManager.load(configs.get(selected));
                        status = "Loaded " + configs.get(selected) + ".";
                    }
                    break;
                case 2:
                    if (selected >= 0 && selected < configs.size()) {
                        ConfigManager.delete(configs.get(selected));
                        selected = -1;
                        status = "Config deleted.";
                    }
                    break;
                case 3:
                    JFileChooser chooser = new JFileChooser(ConfigManager.directory());
                    chooser.setFileFilter(new FileNameExtensionFilter("Ruin config (*.ruinconfig)", "ruinconfig"));
                    if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                        String imported = ConfigManager.importFile(chooser.getSelectedFile()).getName();
                        status = "Imported " + imported + ". Select it and click Load.";
                    }
                    break;
                case 4:
                    if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(ConfigManager.directory());
                    break;
                case 5: mc.displayGuiScreen(parent); break;
            }
        } catch (Exception error) {
            status = "Config error: " + error.getMessage();
        }
    }

    @Override protected void keyTyped(char character, int key) throws IOException {
        if (key == 1) { mc.displayGuiScreen(parent); return; }
        name.textboxKeyTyped(character, key);
    }

    @Override public void updateScreen() { name.updateCursorCounter(); }
}
