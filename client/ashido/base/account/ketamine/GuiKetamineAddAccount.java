package client.ashido.base.account.ketamine;

import java.io.IOException;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.Session;

/** Offline account entry; Microsoft accounts use the browser sign-in button. */
public final class GuiKetamineAddAccount extends GuiScreen {
    private final GuiScreen parent;
    private final boolean direct;
    private GuiTextField username;
    private String status = "";

    public GuiKetamineAddAccount(GuiScreen parent, boolean direct) {
        this.parent = parent;
        this.direct = direct;
    }

    @Override public void initGui() {
        int left = width / 2 - 100, top = height / 2 - 50;
        username = new GuiTextField(0, fontRendererObj, left, top, 200, 20);
        username.setMaxStringLength(16);
        username.setFocused(true);
        buttonList.add(new GuiButton(0, left, top + 30, 96, 20, direct ? "Login" : "Add Offline"));
        buttonList.add(new GuiButton(1, left + 104, top + 30, 96, 20, "Done"));
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Gui.drawRect(0, 0, width, height, 0xFF0B0B0B);
        Gui.drawRect(0, 0, width, 30, 0xFF141414);
        drawCenteredString(fontRendererObj, direct ? "Direct Login" : "Add Account", width / 2, 11, 0xFFFFFFFF);
        fontRendererObj.drawStringWithShadow("Offline Minecraft name", width / 2 - 100,
                height / 2 - 64, 0xFFAAAAAA);
        username.drawTextBox();
        if (!status.isEmpty())
            drawCenteredString(fontRendererObj, status, width / 2, height / 2 + 7, 0xFFFF7777);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 1) {
            mc.displayGuiScreen(parent);
            return;
        }
        String name = username.getText().trim();
        if (!name.matches("[A-Za-z0-9_]{3,16}")) {
            status = "Use 3-16 letters, numbers or underscores.";
            return;
        }
        if (direct) mc.setSession(new Session(name, "", "", "legacy"));
        else SavedAccountManager.INSTANCE.addOffline(name);
        mc.displayGuiScreen(parent);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        username.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override protected void keyTyped(char character, int keyCode) throws IOException {
        if (keyCode == 1) { mc.displayGuiScreen(parent); return; }
        if (keyCode == 28) { actionPerformed(buttonList.get(0)); return; }
        username.textboxKeyTyped(character, keyCode);
    }

    @Override public void updateScreen() { username.updateCursorCounter(); }
}
