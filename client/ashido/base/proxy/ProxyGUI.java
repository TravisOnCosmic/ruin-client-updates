package client.ashido.base.proxy;

import java.io.IOException;
import org.lwjgl.input.Keyboard;
import client.ashido.base.Client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;

public class ProxyGUI extends GuiScreen
{
    private final int offset = 20;
    private final Minecraft mc = Minecraft.getMinecraft();
    private GuiTextField proxyField;
    private String result = "";

    public ProxyGUI()
    {
        if (ProxyManager.isEnabled()) result = "\u00a76Using proxy: \u00a7c" + ProxyManager.getDisplayAddress();
    }

    public void initGui()
    {
        Keyboard.enableRepeatEvents(true);
        this.buttonList.add(new GuiButton(0, this.width / 2 - 100, height - 50, 200, 20, "Done"));
        this.buttonList.add(new GuiButton(1, this.width / 2 + 40, this.height / 2 + 10 - offset, 70, 20, "Connect"));
        proxyField = new GuiTextField(2, this.fontRendererObj, this.width / 2 - 110,
                this.height / 2 + 10 - offset, 220, 20);
        proxyField.setMaxStringLength(512);
        proxyField.setFocused(true);
    }

    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.id == 0)
        {
            mc.displayGuiScreen(new GuiMainMenu());
            return;
        }

        if (button.id == 1)
        {
            String input = proxyField.getText().trim();
            if (input.isEmpty() && ProxyManager.isEnabled())
            {
                ProxyManager.clear();
                Client.proxy = null;
                result = "\u00a77Proxy disabled";
                return;
            }

            try
            {
                ParsedProxy proxy = parse(input);
                ProxyManager.configure(proxy.host, proxy.port, proxy.username, proxy.password);
                Client.proxy = new String[] {proxy.host, Integer.toString(proxy.port)};
                result = "\u00a76Using authenticated SOCKS5 proxy: \u00a7c" + ProxyManager.getDisplayAddress();
                proxyField.setText("");
            }
            catch (Exception exception)
            {
                result = "\u00a7c" + exception.getMessage();
            }
        }
    }

    private static ParsedProxy parse(String input)
    {
        if (input.startsWith("socks5://")) input = input.substring(9);
        if (input.isEmpty()) throw new IllegalArgumentException("Enter a proxy first");

        String username = "";
        String password = "";
        String endpoint = input;
        int at = input.lastIndexOf('@');
        if (at >= 0)
        {
            String credentials = input.substring(0, at);
            endpoint = input.substring(at + 1);
            int separator = credentials.indexOf(':');
            if (separator < 1) throw new IllegalArgumentException("Use username:password@host:port");
            username = credentials.substring(0, separator);
            password = credentials.substring(separator + 1);
        }

        int separator = endpoint.lastIndexOf(':');
        if (separator < 1) throw new IllegalArgumentException("Proxy port is missing");
        String host = endpoint.substring(0, separator).trim();
        if (host.startsWith("[") && host.endsWith("]")) host = host.substring(1, host.length() - 1);
        int port = Integer.parseInt(endpoint.substring(separator + 1));
        return new ParsedProxy(host, port, username, password);
    }

    public boolean doesGuiPauseGame() { return true; }
    public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }

    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        if (keyCode == 28) this.actionPerformed(this.buttonList.get(1));
        else proxyField.textboxKeyTyped(typedChar, keyCode);
    }

    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        proxyField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    public void updateScreen()
    {
        proxyField.updateCursorCounter();
        this.buttonList.get(1).displayString = proxyField.getText().trim().isEmpty() && ProxyManager.isEnabled()
                ? "Reset Proxy" : "Connect";
        super.updateScreen();
    }

    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        GlStateManager.scale(4, 4, 1);
        drawCenteredString(fontRendererObj, Client.headerNoBrackets, this.width / 8,
                (this.height / 2 - 67 - offset) / 4, 0xffffffff);
        GlStateManager.scale(0.5, 0.5, 1);
        drawCenteredString(fontRendererObj, "\u00a77Use a SOCKS5 Proxy", this.width / 4,
                (this.height / 2 - 25 - offset) / 2, 0xffffffff);
        drawCenteredString(fontRendererObj, result, this.width / 4,
                (this.height / 2 + 42 - offset) / 2, 0xffffffff);
        GlStateManager.scale(0.5, 0.5, 1);
        drawString(fontRendererObj, "\u00a76\u00a7lSOCKS5 \u00a76Proxy - \u00a77User:Pass@Host:Port",
                this.width / 2 - 110, this.height / 2 - offset, 0xffffffff);
        proxyField.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private static final class ParsedProxy
    {
        private final String host;
        private final int port;
        private final String username;
        private final String password;

        private ParsedProxy(String host, int port, String username, String password)
        {
            this.host = host;
            this.port = port;
            this.username = username;
            this.password = password;
        }
    }
}
