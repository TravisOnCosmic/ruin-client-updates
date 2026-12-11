package client.ashido.base.alts.menus;

import com.mojang.realmsclient.gui.ChatFormatting;

import client.ashido.base.alts.field.PasswordField;
import client.ashido.base.alts.misc.AltLoginThread;
import net.minecraft.client.gui.*;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

public class GuiAltLogin extends GuiScreen {

    private PasswordField password;
    private GuiScreen previousScreen;
    private AltLoginThread thread;
    private GuiTextField username;
    private GuiTextField combo;

    public GuiAltLogin(GuiScreen previousScreen) {
        this.previousScreen = previousScreen;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case 1:
                this.mc.displayGuiScreen(this.previousScreen);
                break;
            case 0:
                if (!this.combo.getText().isEmpty() && this.combo.getText().split(":").length >= 2) {
                    String[] args = this.combo.getText().split(":");
                    (this.thread = new AltLoginThread(args[0], args[1])).start();
                    break;
                }
                (this.thread = new AltLoginThread(this.username.getText(), this.password.getText())).start();
                break;
        }
    }

    @Override
    public void drawScreen(int x, int y, float z) {
        ScaledResolution sr = new ScaledResolution(mc);
        mc.getTextureManager().bindTexture(new ResourceLocation("MainMenu/background.png"));
        Gui.drawScaledCustomSizeModalRect(0, 0, 0.0f, 0.0f, sr.getScaledWidth(), sr.getScaledHeight(),
                sr.getScaledWidth(), sr.getScaledHeight(), sr.getScaledWidth(), sr.getScaledHeight());
        this.username.drawTextBox();
        this.password.drawTextBox();
        this.combo.drawTextBox();
        mc.fontRendererObj.drawStringWithShadow("Alt Login", this.width / 2, 20, -1);
        mc.fontRendererObj.drawStringWithShadow(
                this.thread == null ? ChatFormatting.GRAY + "Idle..." : this.thread.getStatus(), this.width / 2, 34,
                -1);
        if (this.username.getText().isEmpty()) {
        	mc.fontRendererObj.drawStringWithShadow("Username / E-Mail", this.width / 2 - 96, 66, -7829368);
        }
        if (this.password.getText().isEmpty()) {
        	mc.fontRendererObj.drawStringWithShadow("Password", this.width / 2 - 96, 106 - 10, -7829368);
        }
        if (this.combo.getText().isEmpty()) {
        	mc.fontRendererObj.drawStringWithShadow("EMAIL:PASSWORD", this.width / 2 - 96, 134, -7829368);
        }
        super.drawScreen(x, y, z);
    }

    @Override
    public void initGui() {
        int var3 = this.height / 4 + 24;
        this.buttonList.add(new GuiButton(0, this.width / 2 - 100, var3 + 72 + 12, "Login"));
        this.buttonList.add(new GuiButton(1, this.width / 2 - 100, var3 + 72 + 12 + 24, "Back"));
        this.username = new GuiTextField(var3, this.mc.fontRendererObj, this.width / 2 - 100, 60, 200, 20);
        this.password = new PasswordField(this.mc.fontRendererObj, this.width / 2 - 100, 100 - 10, 200, 20);
        this.combo = new GuiTextField(this.eventButton, this.mc.fontRendererObj, this.width / 2 - 100, 128, 200, 20);
        this.username.setFocused(true);
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    protected void keyTyped(char character, int key) {
        try {
            super.keyTyped(character, key);
        } catch (IOException e) {
            e.printStackTrace();
        }
        if (character == '\t') {
            if ((!this.username.isFocused()) && (!this.password.isFocused())) {
                this.username.setFocused(true);
            } else {
                this.username.setFocused(this.password.isFocused());
                this.password.setFocused(!this.username.isFocused());
                this.combo.setFocused(!this.password.isFocused());
            }
        }
        if (character == '\r') {
            actionPerformed((GuiButton) this.buttonList.get(0));
        }
        this.username.textboxKeyTyped(character, key);
        this.password.textboxKeyTyped(character, key);
        this.combo.textboxKeyTyped(character, key);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        try {
            super.mouseClicked(x, y, button);
        } catch (IOException e) {
            e.printStackTrace();
        }
        this.username.mouseClicked(x, y, button);
        this.password.mouseClicked(x, y, button);
        this.combo.mouseClicked(x, y, button);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void updateScreen() {
        this.username.updateCursorCounter();
        this.password.updateCursorCounter();
        this.combo.updateCursorCounter();
    }
}