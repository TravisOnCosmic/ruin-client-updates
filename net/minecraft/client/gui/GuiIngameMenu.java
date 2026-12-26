package net.minecraft.client.gui;

import java.io.IOException;

import net.minecraft.client.gui.achievement.GuiAchievements;
import net.minecraft.client.gui.achievement.GuiStats;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.I18n;
import net.minecraft.realms.RealmsBridge;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.render.ui.cosmic.CosmicSettingsScreen;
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
            int left = this.width / 2 - 100;
            int top = this.height / 4 - 16;
            this.buttonList.add(new CosmicButton(4, left, top + 24, 200,
                    I18n.format("menu.returnToGame", new Object[0])));
            this.buttonList.add(new CosmicButton(5, left, top + 48, 98,
                    I18n.format("gui.achievements", new Object[0])));
            this.buttonList.add(new CosmicButton(6, left + 102, top + 48, 98,
                    I18n.format("gui.stats", new Object[0])));
            this.buttonList.add(new CosmicButton(0, left, top + 96, 98,
                    I18n.format("menu.options", new Object[0])));
            GuiButton lan = new CosmicButton(7, left + 102, top + 96, 98,
                    I18n.format("menu.shareToLan", new Object[0]));
            lan.enabled = this.mc.isSingleplayer() && !this.mc.getIntegratedServer().getPublic();
            this.buttonList.add(lan);
            this.buttonList.add(new CosmicButton(8, left, top + 120, 200, "Cosmic Client Settings"));
            this.buttonList.add(new CosmicButton(1, left, top + 144, 200,
                    this.mc.isIntegratedServerRunning() ? "Save and Quit to Title" : "Disconnect"));
            return;
        }
        int i = -16;
        int j = 98;
        this.buttonList.add(new GuiButton(1, this.width / 2 - 100, this.height / 4 + 144 + i, I18n.format("menu.returnToMenu", new Object[0])));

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
        this.buttonList.add(new GuiButton(8, this.width / 2 - 100, this.height / 4 + 120 + i,
                "Cosmic Client Settings"));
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
                this.mc.displayGuiScreen(new CosmicSettingsScreen(this));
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
            this.drawCenteredString(this.fontRendererObj, "Game menu",
                    this.width / 2, 40, 0xFFE6E4EA);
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
            int fill = !enabled ? 0xAE111018 : hovered ? 0xE92D2939 : 0xDA16151D;
            int edge = !enabled ? 0xFF282632 : hovered ? 0xFF655A7A : 0xFF35313E;
            // Cosmic's buttons have a low slanted left edge and a thin bevel.
            for (int row = 0; row < height; row++) {
                int inset = row < 4 ? 0 : Math.min(7, row - 4);
                Gui.drawRect(xPosition + inset, yPosition + row,
                        xPosition + width, yPosition + row + 1,
                        row == 0 || row == height - 1 ? edge : fill);
            }
            Gui.drawRect(xPosition + 2, yPosition + 1,
                    xPosition + width - 1, yPosition + 2,
                    hovered ? 0xFF77708B : 0xFF47424F);
            Gui.drawRect(xPosition + width - 1, yPosition + 1,
                    xPosition + width, yPosition + height - 1, 0xFF0D0C13);
            this.drawCenteredString(mc.fontRendererObj, displayString,
                    xPosition + width / 2, yPosition + 6,
                    !enabled ? 0xFF77737D : hovered ? 0xFFFFFFFF : 0xFFE7E4E9);
        }
    }
}
