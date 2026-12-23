package net.minecraft.client.gui;

import java.io.IOException;

import net.minecraft.client.gui.achievement.GuiAchievements;
import net.minecraft.client.gui.achievement.GuiStats;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.I18n;
import net.minecraft.realms.RealmsBridge;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.render.ui.clickgui.SkeetGridGui;
import net.minecraft.client.Minecraft;

public class GuiIngameMenu extends GuiScreen
{
    private int field_146445_a;
    private int field_146444_f;

    private boolean cosmicMenu() {
        return ModuleManager.getMod("Cosmic Main Menu") != null
                && ModuleManager.getMod("Cosmic Main Menu").isEnabled();
    }

    /**
     * Adds the buttons (and other controls) to the screen in question. Called when the GUI is displayed and when the
     * window resizes, the buttonList is cleared beforehand.
     */
    public void initGui()
    {
        this.field_146445_a = 0;
        this.buttonList.clear();
        if (cosmicMenu()) {
            int left = this.width / 2 - 107;
            int top = Math.max(30, this.height / 2 - 106);
            this.buttonList.add(new CosmicButton(4, left, top + 31, 214, "BACK TO GAME"));
            this.buttonList.add(new CosmicButton(5, left, top + 57, 105, "ACHIEVEMENTS"));
            this.buttonList.add(new CosmicButton(6, left + 109, top + 57, 105, "STATISTICS"));
            this.buttonList.add(new CosmicButton(0, left, top + 83, 105, "OPTIONS"));
            GuiButton lan = new CosmicButton(7, left + 109, top + 83, 105, "OPEN TO LAN");
            lan.enabled = this.mc.isSingleplayer() && !this.mc.getIntegratedServer().getPublic();
            this.buttonList.add(lan);
            this.buttonList.add(new CosmicButton(8, left, top + 109, 214, "COSMIC CLIENT SETTINGS"));
            this.buttonList.add(new CosmicButton(1, left, top + 135, 214,
                    this.mc.isIntegratedServerRunning() ? "SAVE AND QUIT TO TITLE" : "DISCONNECT"));
            return;
        }
        int i = -16;
        int j = 98;
        this.buttonList.add(new GuiButton(1, this.width / 2 - 100, this.height / 4 + 120 + i, I18n.format("menu.returnToMenu", new Object[0])));

        if (!this.mc.isIntegratedServerRunning())
        {
            ((GuiButton)this.buttonList.get(0)).displayString = I18n.format("menu.disconnect", new Object[0]);
        }

        this.buttonList.add(new GuiButton(4, this.width / 2 - 100, this.height / 4 + 24 + i, I18n.format("menu.returnToGame", new Object[0])));
        this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 4 + 96 + i, 98, 20, I18n.format("menu.options", new Object[0])));
        GuiButton guibutton;
        this.buttonList.add(guibutton = new GuiButton(7, this.width / 2 + 2, this.height / 4 + 96 + i, 98, 20, I18n.format("menu.shareToLan", new Object[0])));
        this.buttonList.add(new GuiButton(5, this.width / 2 - 100, this.height / 4 + 48 + i, 98, 20, I18n.format("gui.achievements", new Object[0])));
        this.buttonList.add(new GuiButton(6, this.width / 2 + 2, this.height / 4 + 48 + i, 98, 20, I18n.format("gui.stats", new Object[0])));
        guibutton.enabled = this.mc.isSingleplayer() && !this.mc.getIntegratedServer().getPublic();
    }

    /**
     * Called by the controls from the buttonList when activated. (Mouse pressed for buttons)
     */
    protected void actionPerformed(GuiButton button) throws IOException
    {
        switch (button.id)
        {
            case 0:
                this.mc.displayGuiScreen(new GuiOptions(this, this.mc.gameSettings));
                break;

            case 1:
                boolean flag = this.mc.isIntegratedServerRunning();
                boolean flag1 = this.mc.func_181540_al();
                button.enabled = false;
                this.mc.theWorld.sendQuittingDisconnectingPacket();
                this.mc.loadWorld((WorldClient)null);

                if (flag)
                {
                    this.mc.displayGuiScreen(new GuiMainMenu());
                }
                else if (flag1)
                {
                    RealmsBridge realmsbridge = new RealmsBridge();
                    realmsbridge.switchToRealms(new GuiMainMenu());
                }
                else
                {
                    this.mc.displayGuiScreen(new GuiMultiplayer(new GuiMainMenu()));
                }

            case 2:
            case 3:
            default:
                break;

            case 4:
                this.mc.displayGuiScreen((GuiScreen)null);
                this.mc.setIngameFocus();
                break;

            case 5:
                this.mc.displayGuiScreen(new GuiAchievements(this, this.mc.thePlayer.getStatFileWriter()));
                break;

            case 6:
                this.mc.displayGuiScreen(new GuiStats(this, this.mc.thePlayer.getStatFileWriter()));
                break;

            case 7:
                this.mc.displayGuiScreen(new GuiShareToLan(this));
                break;
            case 8:
                this.mc.displayGuiScreen(new SkeetGridGui());
                break;
        }
    }

    /**
     * Called from the main game loop to update the screen.
     */
    public void updateScreen()
    {
        super.updateScreen();
        ++this.field_146444_f;
    }

    /**
     * Draws the screen and all the components in it. Args : mouseX, mouseY, renderPartialTicks
     */
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        if (cosmicMenu()) {
            int left = this.width / 2 - 118;
            int top = Math.max(30, this.height / 2 - 106);
            Gui.drawRect(left, top - 31, left + 236, top + 169, 0xDE0B0A19);
            Gui.drawRect(left, top - 31, left + 236, top - 29, 0xFF8C60DB);
            Gui.drawRect(left, top - 28, left + 236, top - 27, 0xFF54D6E7);
            this.drawCenteredString(this.fontRendererObj, "COSMIC CLIENT",
                    this.width / 2, top - 20, 0xFFEDE9FF);
            this.drawCenteredString(this.fontRendererObj, "2.7.10.bc85b",
                    this.width / 2, top - 8, 0xFFAAA4C4);
            super.drawScreen(mouseX, mouseY, partialTicks);
            return;
        }
        this.drawCenteredString(this.fontRendererObj, I18n.format("menu.game", new Object[0]), this.width / 2, 40, 16777215);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private static final class CosmicButton extends GuiButton {
        CosmicButton(int id, int x, int y, int width, String text) {
            super(id, x, y, width, 21, text);
        }

        @Override public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            hovered = mouseX >= xPosition && mouseX < xPosition + width
                    && mouseY >= yPosition && mouseY < yPosition + height;
            Gui.drawRect(xPosition, yPosition, xPosition + width, yPosition + height,
                    !enabled ? 0x88202028 : hovered ? 0xDD38304F : 0xC9181628);
            Gui.drawRect(xPosition + width - 4, yPosition,
                    xPosition + width, yPosition + height,
                    !enabled ? 0xFF555262 : hovered ? 0xFFA4F6FA : 0xFF5DDDE4);
            this.drawCenteredString(mc.fontRendererObj, displayString,
                    xPosition + width / 2, yPosition + 7,
                    !enabled ? 0xFF777586 : 0xFFFFFFFF);
        }
    }
}
