package client.ashido.base.account.alts;

import java.io.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.*;
import org.lwjgl.input.*;

import client.ashido.base.account.Login;

public final class GuiLogin extends GuiScreen
{
    private Login thread;
    private GuiScreen previousScreen;
    private GuiTextField username;
    private GuiTextField password;
    private GuiTextField userPw;
    
    public GuiLogin(final GuiScreen previousScreen) {
        this.previousScreen = previousScreen;
    }
    
    @Override
    protected void actionPerformed(final GuiButton button) throws IOException {
        switch (button.id) {
            case 0: {
                if (this.userPw.getText().isEmpty()) {
                    (this.thread = new Login(this.username.getText(), this.password.getText())).start();
                    break;
                }
                (this.thread = new Login(this.userPw.getText().split(":")[0], this.userPw.getText().split(":")[1])).start();
                break;
            }
            case 1: {
                this.mc.displayGuiScreen(this.previousScreen);
                break;
            }
        }
    }
    
    @Override
    public void drawScreen(final int x, final int y, final float z) {
        final ScaledResolution sr = new ScaledResolution(this.mc);
        this.drawDefaultBackground();
        GlStateManager.enableAlpha();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)(this.width / 2 + 90), 70.0f, 0.0f);
        GlStateManager.rotate(-20.0f, 0.0f, 0.0f, 1.0f);
        GlStateManager.popMatrix();
        this.username.drawTextBox();
        this.password.drawTextBox();
        this.userPw.drawTextBox();
        this.drawCenteredString(Minecraft.getMinecraft().fontRendererObj, "Direct Login", this.width / 2, this.height / 2 - 95, -1);
        this.drawCenteredString(Minecraft.getMinecraft().fontRendererObj, (this.thread == null) ? "Idle..." : this.thread.getStatus(), this.width / 2, this.height / 2 - 78, -1);
        if (this.username.getText().isEmpty()) {
            this.drawString(Minecraft.getMinecraft().fontRendererObj, "Username / Email", this.width / 2 - 96, this.height / 2 - 54, -7829368);
        }
        if (this.password.getText().isEmpty()) {
            this.drawString(Minecraft.getMinecraft().fontRendererObj, "Password", this.width / 2 - 96, this.height / 2 - 14, -7829368);
        }
        if (this.userPw.getText().isEmpty()) {
            this.drawString(Minecraft.getMinecraft().fontRendererObj, "Username : Password", this.width / 2 - 96, this.height / 2 + 26, -7829368);
        }
        super.drawScreen(x, y, z);
    }
    
    @Override
    public void initGui() {
        final int height = this.height / 2 - 50;
        this.buttonList.add(new GuiButton(0, this.width / 2 - 100, height + 72 + 36, "Login"));
        this.buttonList.add(new GuiButton(1, this.width / 2 - 100, height + 72 + 60, "Back"));
        this.username = new GuiTextField(height, Minecraft.getMinecraft().fontRendererObj, this.width / 2 - 100, this.height / 2 - 60, 200, 20);
        this.password = new GuiTextField(height, Minecraft.getMinecraft().fontRendererObj, this.width / 2 - 100, this.height / 2 - 20, 200, 20);
        (this.userPw = new GuiTextField(height, Minecraft.getMinecraft().fontRendererObj, this.width / 2 - 100, this.height / 2 + 20, 200, 20)).setMaxStringLength(150);
        this.username.setFocused(true);
        Keyboard.enableRepeatEvents(true);
    }
    
    @Override
    protected void keyTyped(final char character, final int key) {
        try {
            super.keyTyped(character, key);
        }
        catch (IOException e) {
            e.printStackTrace();
        }
        if (character == '\t') {
            if (!this.username.isFocused() && !this.password.isFocused()) {
                this.username.setFocused(true);
            }
            else {
                this.username.setFocused(this.password.isFocused());
                this.password.setFocused(!this.username.isFocused());
            }
        }
        if (character == '\r') {
            try {
                this.actionPerformed(this.buttonList.get(0));
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }
        this.username.textboxKeyTyped(character, key);
        this.password.textboxKeyTyped(character, key);
        this.userPw.textboxKeyTyped(character, key);
    }
    
    @Override
    protected void mouseClicked(final int x, final int y, final int button) {
        try {
            super.mouseClicked(x, y, button);
        }
        catch (IOException e) {
            e.printStackTrace();
        }
        this.username.mouseClicked(x, y, button);
        this.password.mouseClicked(x, y, button);
        this.userPw.mouseClicked(x, y, button);
    }
    
    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }
    
    @Override
    public void updateScreen() {
        this.username.updateCursorCounter();
        this.password.updateCursorCounter();
        this.userPw.updateCursorCounter();
    }
}
