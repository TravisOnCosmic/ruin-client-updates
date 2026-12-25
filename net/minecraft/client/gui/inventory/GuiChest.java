package net.minecraft.client.gui.inventory;

import java.io.IOException;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;

public class GuiChest extends GuiContainer
{
    /** The ResourceLocation containing the chest GUI texture. */
    private static final ResourceLocation CHEST_GUI_TEXTURE = new ResourceLocation("textures/gui/container/generic_54.png");
    private IInventory upperChestInventory;
    public IInventory lowerChestInventory;

    /**
     * window height is calculated with these values; the more rows, the heigher
     */
    private int inventoryRows;
    private static long pendingAuctionCommandUntil;
    private final boolean auctionHouse;
    private GuiTextField auctionSearch;

    public static void markAuctionCommand()
    {
        pendingAuctionCommandUntil = System.currentTimeMillis() + 15000L;
    }

    public GuiChest(IInventory upperInv, IInventory lowerInv)
    {
        super(new ContainerChest(upperInv, lowerInv, Minecraft.getMinecraft().thePlayer));
        this.upperChestInventory = upperInv;
        this.lowerChestInventory = lowerInv;
        String title = lowerInv.getDisplayName().getUnformattedText().toLowerCase(Locale.ROOT);
        boolean fromAuctionPage = Minecraft.getMinecraft().currentScreen instanceof GuiChest
                && ((GuiChest)Minecraft.getMinecraft().currentScreen).auctionHouse;
        this.auctionHouse = title.contains("auction") || title.contains("/ah")
                || fromAuctionPage || System.currentTimeMillis() < pendingAuctionCommandUntil;
        pendingAuctionCommandUntil = 0L;
        this.allowUserInput = false;
        int i = 222;
        int j = i - 108;
        this.inventoryRows = lowerInv.getSizeInventory() / 9;
        this.ySize = j + this.inventoryRows * 18;
    }

    @Override
    public void initGui()
    {
        super.initGui();
        if (this.auctionHouse)
        {
            boolean roomAbove = this.guiTop >= 23;
            int fieldWidth = roomAbove ? this.xSize - 8 : 88;
            int fieldX = roomAbove ? this.guiLeft + 4 : this.guiLeft + this.xSize - fieldWidth - 4;
            int fieldY = roomAbove ? this.guiTop - 21 : this.guiTop + 3;
            this.auctionSearch = new GuiTextField(0, this.fontRendererObj,
                    fieldX, fieldY, fieldWidth, 17);
            this.auctionSearch.setMaxStringLength(80);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (this.auctionSearch != null)
        {
            this.auctionSearch.drawTextBox();
            if (!this.auctionSearch.isFocused() && this.auctionSearch.getText().isEmpty())
                this.fontRendererObj.drawString("Search items...",
                        this.auctionSearch.xPosition + 4, this.auctionSearch.yPosition + 5, 0x999999);
        }
    }

    @Override
    public void updateScreen()
    {
        super.updateScreen();
        if (this.auctionSearch != null) this.auctionSearch.updateCursorCounter();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        if (this.auctionSearch != null)
        {
            this.auctionSearch.mouseClicked(mouseX, mouseY, mouseButton);
            if (this.auctionSearch.isFocused()) return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        if (this.auctionSearch != null && this.auctionSearch.isFocused()
                && keyCode != Keyboard.KEY_ESCAPE)
        {
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER)
            {
                String item = this.auctionSearch.getText().trim();
                if (!item.isEmpty())
                {
                    this.sendChatMessage("/ah search " + item);
                    this.auctionSearch.setText("");
                }
            }
            else this.auctionSearch.textboxKeyTyped(typedChar, keyCode);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    /**
     * Draw the foreground layer for the GuiContainer (everything in front of the items). Args : mouseX, mouseY
     */
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
    {
        this.fontRendererObj.drawString(this.lowerChestInventory.getDisplayName().getUnformattedText(), 8, 6, 4210752);
        this.fontRendererObj.drawString(this.upperChestInventory.getDisplayName().getUnformattedText(), 8, this.ySize - 96 + 2, 4210752);
    }

    /**
     * Args : renderPartialTicks, mouseX, mouseY
     */
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
    {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(CHEST_GUI_TEXTURE);
        int i = (this.width - this.xSize) / 2;
        int j = (this.height - this.ySize) / 2;
        this.drawTexturedModalRect(i, j, 0, 0, this.xSize, this.inventoryRows * 18 + 17);
        this.drawTexturedModalRect(i, j + this.inventoryRows * 18 + 17, 0, 126, this.xSize, 96);
    }
}
