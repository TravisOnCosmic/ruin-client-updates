package client.ashido.base.alts.menus;

import com.mojang.realmsclient.gui.ChatFormatting;

import client.ashido.base.alts.AltManager;
import client.ashido.base.alts.misc.Alt;
import client.ashido.base.alts.misc.AltLoginThread;
import client.ashido.base.alts.misc.LoadAlt;
import client.ashido.base.utilities.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import javax.swing.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;

public class GuiAltManager extends GuiScreen {

    private GuiButton login;
    private GuiButton remove;
    private GuiButton rename;
    public static AltLoginThread loginThread;
    private int offset;
    public static Alt selectedAlt;
    public static Alt currentAlt;
    public static String status;

    private int top = 33;
    private int bottom = this.height - 50;

    public GuiAltManager() {
        this.selectedAlt = null;
        this.status = (ChatFormatting.GRAY + "Idle...");
    }

    @Override
    public void actionPerformed(GuiButton button) {
        switch (button.id) {
            case 0:
                if (this.loginThread == null) {
                    this.mc.displayGuiScreen(null);
                } else if ((!this.loginThread.getStatus().equals(ChatFormatting.YELLOW + "Logging in..."))
                        && (!this.loginThread.getStatus().equals(
                        ChatFormatting.RED + "Do not hit back!" + ChatFormatting.YELLOW + " Logging in..."))) {
                    this.mc.displayGuiScreen(null);
                } else {
                    this.loginThread
                            .setStatus(ChatFormatting.RED + "Do not hit back!" + ChatFormatting.YELLOW + " Logging in...");
                }
                break;
            case 1:
                String user = this.selectedAlt.getUsername();
                String pass = this.selectedAlt.getPassword();
                currentAlt = selectedAlt;
                (this.loginThread = new AltLoginThread(user, pass)).start();
                break;
            case 2:
                if (this.loginThread != null) {
                    this.loginThread = null;
                }
                AltManager.registry.remove(this.selectedAlt);
                this.status = "§aRemoved.";
                try {
                } catch (Exception e1) {
                    e1.printStackTrace();
                }
                this.selectedAlt = null;
                break;
            case 3:
                this.mc.displayGuiScreen(new GuiAddAlt(this));
                break;
            case 4:
                this.mc.displayGuiScreen(new GuiAltLogin(this));
                break;
            case 5:
                ArrayList<Alt> registry = AltManager.registry;
                Random random = new Random();
                Alt randomAlt = registry.get(random.nextInt(AltManager.registry.size()));
                String user2 = randomAlt.getUsername();
                String pass2 = randomAlt.getPassword();
                currentAlt = randomAlt;
                (this.loginThread = new AltLoginThread(user2, pass2)).start();
                break;
            case 6:
                this.mc.displayGuiScreen(new GuiRenameAlt(this));
                break;
            case 7:
                Alt lastAlt = AltManager.lastAlt;
                if (lastAlt != null) {
                    String user3 = lastAlt.getUsername();
                    String pass3 = lastAlt.getPassword();
                    (this.loginThread = new AltLoginThread(user3, pass3)).start();
                } else if (this.loginThread == null) {
                    this.status = "§cThere is no last used alt!";
                } else {
                    this.loginThread.setStatus("§cThere is no last used alt!");
                }
                break;
            case 8:
                AltManager.registry.clear();
                try {
                } catch (Exception e) {
                    e.printStackTrace();
                }
                this.status = "§eReloaded!";
                break;
            case 9:
                /** Creating the JFrame for alt loader. **/
                JFrame frame = new JFrame("Import");
                frame.setAlwaysOnTop(true);
                LoadAlt loadAlt = new LoadAlt();
                frame.setContentPane(loadAlt);
                new Thread(() -> loadAlt.openButton.doClick()).start();
                break;
            case 10:
            	this.mc.displayGuiScreen(new GuiTheAltening(this));
        }
    }

    private int howManyAltsVisible() {
        int i = 0;
        int y = 38;
        for (Alt alt : AltManager.registry) {
            if (!this.isAltInArea(y))
                return i;
            i++;
            y += 26;
        }
        return i;
    }

    public int func_148135_f() {
        return Math.max(0, this.getContentHeight() - (this.bottom - this.top - 4));
    }

    private int getContentHeight() {
        return AltManager.registry.size() * (26);
    }

    int pos = 0;
    int posy = 0;

    @Override
    public void drawScreen(int par1, int par2, float par3) {

        bottom = this.height - 50;

        if (Mouse.hasWheel()) {
            int wheel = Mouse.getDWheel();
            if (wheel < 0 && !this.isAltInArea(38 + (getContentHeight()))) {
                this.offset += 26;
                if (this.offset < 0) {
                    this.offset = 0;
                }
            } else if (wheel > 0) {
                this.offset -= 26;
                if (this.offset < 0) {
                    this.offset = 0;
                }
            }
        }
        if (par1 < width / 2 && pos > -5) {
            pos -= 1;
        }
        if (par1 > width / 2 && pos < 5) {
            pos += 1;
        }
        if (par2 < height / 2 && posy > -5) {
            posy -= 1;
        }
        if (par2 > height / 2 && posy < 5) {
            posy += 1;
        }
        ScaledResolution sr = new ScaledResolution(mc);
        GL11.glPushMatrix();
        mc.getTextureManager().bindTexture(new ResourceLocation("MainMenu/background.png"));
        Gui.drawScaledCustomSizeModalRect(-5, -5, 0.0f, 0.0f, sr.getScaledWidth() + 5, sr.getScaledHeight() + 5,
                sr.getScaledWidth() + 12, sr.getScaledHeight() + 10, sr.getScaledWidth() + 5, sr.getScaledHeight() + 5);
        GL11.glPopMatrix();
        String pname = this.mc.session.getUsername();
        try {
            AbstractClientPlayer.getDownloadImageSkin(AbstractClientPlayer.getLocationSkin(pname), pname)
                    .loadTexture(Minecraft.getMinecraft().getResourceManager());
            Minecraft.getMinecraft().getTextureManager().bindTexture(AbstractClientPlayer.getLocationSkin(pname));
            GL11.glColor4f(1F, 1F, 1F, 1F);
            Gui.drawScaledCustomSizeModalRect(this.width / 2 - 205, 5, 8, 8, 8, 8, 25, 25, 64, 64);
        } catch (IOException e) {
            e.printStackTrace();
        }

        GL11.glPushMatrix();
        prepareScissorBox(this.width - 50 + 1, this.top, this.width - 35, this.bottom);
        GL11.glEnable(3089);

        int j1 = this.func_148135_f();

        if (j1 > 0) {
            int k1 = (this.bottom - this.top) * (this.bottom - this.top) / this.getContentHeight();
            k1 = MathHelper.clamp_int(k1, 32, this.bottom - this.top - 8);
            int l1 = this.offset * (this.bottom - this.top - k1) / j1 + this.top;

            if (l1 < this.top) {
                l1 = this.top;
            }

//			drawRect(width/2-120, this.top+1, width /2 -130, this.bottom-1, -1795162112);
            drawRect(this.width / 2 + 202 + 1, l1, this.width / 2 + 215 + 5, l1 + k1, -2142943931);

        }

        GL11.glDisable(3089);
        GL11.glPopMatrix();

        mc.fontRendererObj.drawStringWithShadow(pname, this.width / 2 - 178, 22, -7829368);
        mc.fontRendererObj.drawStringWithShadow(AltManager.registry.size() + " alts", this.width / 2, 10, -1);
        mc.fontRendererObj.drawStringWithShadow(this.loginThread == null ? this.status : this.loginThread.getStatus(),
                this.width / 2, 22, -1);
        RenderUtils.drawBorderedRect(width / 2 - 206, 33.0F, this.width / 2 + 206, this.height - 50, 1.0F, -1795162112, -2142943931);

        GL11.glPushMatrix();
        prepareScissorBox(0.0F, 33.0F, this.width, this.height - 50);
        GL11.glEnable(3089);
        int y = 38;
        for (Alt alt : AltManager.registry) {
            if (isAltInArea(y)) {
                String name;

                if (alt.getMask().equals("")) {
                    name = alt.getUsername();
                } else {
                    name = alt.getMask();
                }

                String pass;
                if (alt.getPassword().equals("")) {
                    pass = EnumChatFormatting.RED+"Cracked";
                } else {
                    pass = alt.getPassword().replaceAll(".", EnumChatFormatting.GRAY+"*");
                }
                if (alt == this.selectedAlt) {
                    if ((isMouseOverAlt(par1, par2, y - this.offset)) && (Mouse.isButtonDown(0))) {
                        RenderUtils.drawBorderedRect(width / 2 - 204, y - this.offset - 4, width / 2 + 204, y - this.offset + 20,
                                1.0F, 0x90000000, -2142943931);
                    } else if (isMouseOverAlt(par1, par2, y - this.offset)) {
                        RenderUtils.drawBorderedRect(width / 2 - 204, y - this.offset - 4, width / 2 + 204, y - this.offset + 20,
                                1.0F, 0x90000000, -2142088622);
                    } else {
                        RenderUtils.drawBorderedRect(width / 2 - 204, y - this.offset - 4, width / 2 + 204, y - this.offset + 20,
                                1.0F, 0x90000000, -2144259791);
                    }
                } else if ((isMouseOverAlt(par1, par2, y - this.offset)) && (Mouse.isButtonDown(0))) {
                    RenderUtils.drawBorderedRect(width / 2 - 204, y - this.offset - 4, this.width / 2 + 204, y - this.offset + 20,
                            1.0F, 0x90000000, -2146101995);
                } else if (isMouseOverAlt(par1, par2, y - this.offset)) {
                    RenderUtils.drawBorderedRect(width / 2 - 204, y - this.offset - 4, width / 2 + 204, y - this.offset + 20,
                            1.0F, 0x90000000, -2145180893);
                }

                mc.fontRendererObj.drawStringWithShadow(name, this.width / 2, y - this.offset, -1);
                mc.fontRendererObj.drawStringWithShadow(pass, this.width / 2, y - this.offset + 10, 5592405);

                y += 26;

            }

        }
        GL11.glDisable(3089);
        GL11.glPopMatrix();

        super.drawScreen(par1, par2, par3);
        if (this.selectedAlt == null) {
            this.login.enabled = false;
            this.remove.enabled = false;
            this.rename.enabled = false;
        } else {
            this.login.enabled = true;
            this.remove.enabled = true;
            this.rename.enabled = true;
        }
    }

    @Override
    public void initGui() {
        this.buttonList.add(new GuiButton(0, this.width / 2 + 4 + 76, this.height - 24, 75, 20, "Cancel"));
        this.buttonList.add(this.login = new GuiButton(1, this.width / 2 - 154, this.height - 48, 100, 20, "Login"));
        this.buttonList.add(this.remove = new GuiButton(2, this.width / 2 - 74, this.height - 24, 70, 20, "Remove"));
        this.buttonList.add(new GuiButton(3, this.width / 2 + 4 + 50, this.height - 48, 100, 20, "Add"));
        this.buttonList.add(new GuiButton(4, this.width / 2 - 50, this.height - 48, 100, 20, "Direct Login"));
        this.buttonList.add(new GuiButton(5, this.width / 2 - 154, this.height - 24, 70, 20, "Random"));
        this.buttonList.add(this.rename = new GuiButton(6, this.width / 2 + 4, this.height - 24, 70, 20, "Edit"));
        this.buttonList.add(new GuiButton(7, this.width / 2 - 206, this.height - 24, 50, 20, "Last Alt"));
        this.buttonList.add(new GuiButton(8, this.width / 2 - 206, this.height - 48, 50, 20, "Reload"));
        this.buttonList.add(new GuiButton(9, this.width / 2 + 4 + 48 + 104, this.height - 48, 50, 20, "Import"));
        this.buttonList.add(new GuiButton(10, this.width / 2 + 4 + 48 + 104, this.height - 48, 50, 20, "Altening"));
        this.login.enabled = false;
        this.remove.enabled = false;
        this.rename.enabled = false;
    }

    private boolean isAltInArea(int y) {
        return y - this.offset <= this.height - 50;
    }

    private boolean isMouseOverAlt(int x, int y, int y1) {
        return (x >= 52) && (y >= y1 - 4) && (x <= width / 2 + 204) && (y <= y1 + 20) && (x >= 0) && (y >= 33)
                && (x >= this.width / 2 - 205) && (y <= this.height - 50);
    }

    @Override
    protected void mouseClicked(int par1, int par2, int par3) {
        if (this.offset < 0) {
            this.offset = 0;
        }
        int y = 38 - this.offset;
        for (Alt alt : AltManager.registry) {
            if (isMouseOverAlt(par1, par2, y)) {
                if (alt == this.selectedAlt) {
                    actionPerformed((GuiButton) this.buttonList.get(1));
                    return;
                }
                this.selectedAlt = alt;
            }
            y += 26;
        }
        try {
            super.mouseClicked(par1, par2, par3);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void prepareScissorBox(float x, float y, float x2, float y2) {
        ScaledResolution scale = new ScaledResolution(mc);
        int factor = scale.getScaleFactor();
        GL11.glScissor((int) (x * factor), (int) ((scale.getScaledHeight() - y2) * factor), (int) ((x2 - x) * factor),
                (int) ((y2 - y) * factor));
    }
}