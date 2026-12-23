package net.minecraft.client.gui;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import org.lwjgl.opengl.GL11;

import client.ashido.base.proxy.ProxyGUI;
import client.ashido.base.account.ketamine.GuiKetamineAltManager;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.render.ui.clickgui.util.Theme;
import client.ashido.base.utilities.Thomaz.RenderUtils2;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

/** Modern game TITLE menu. This does not change the in-game ClickGUI. */
public class GuiMainMenu extends GuiScreen {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("MainMenu/background.png");
    private static final ResourceLocation COSMIC_BACKGROUND = new ResourceLocation("ocmc/gui/menu/reborn-background.jpg");
    private static final ResourceLocation COSMIC_LOGO = new ResourceLocation("ocmc/gui/menu/reborn-logo.png");
    private static final String[] COSMIC_LABELS = {
        "SINGLEPLAYER", "MULTIPLAYER", "REPLAYS", "OPTIONS", "ACCOUNTS"
    };
    private static final String[] LABELS = {
        "Singleplayer", "Multiplayer", "Accounts", "Proxy", "Settings", "Quit Game"
    };
    public static String ipAddress = "Checking...";
    private static volatile boolean ipCheckStarted;
    private float intro;
    private long replayNoticeUntil;
    private final float[] hover = new float[LABELS.length];
    private long lastFrame;

    @Override
    public void initGui() {
        intro = 0f;
        lastFrame = System.nanoTime();
        if (!ipCheckStarted) {
            ipCheckStarted = true;
            final Thread lookup = new Thread(new Runnable() {
                @Override public void run() {
                    HttpURLConnection connection = null;
                    try {
                        connection = (HttpURLConnection)new URL("https://checkip.amazonaws.com").openConnection();
                        connection.setConnectTimeout(2500);
                        connection.setReadTimeout(2500);
                        try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                            final String result = reader.readLine();
                            ipAddress = result == null || result.trim().isEmpty() ? "Unavailable" : result.trim();
                        }
                    } catch (Exception ignored) { ipAddress = "Unavailable"; }
                    finally { if (connection != null) connection.disconnect(); }
                }
            }, "Ruin-Menu-IP");
            lookup.setDaemon(true);
            lookup.start();
        }
    }

    private int menuWidth() { return Math.min(410, Math.max(235, width - 32)); }
    private int menuX() { return (width - menuWidth()) / 2; }
    private int menuTop() { return Math.max(20, (height - 266) / 2); }
    private float itemWidth() { return (menuWidth() - 50f) / 2f; }
    private float itemX(int index) { return menuX() + 16f + (index % 2) * (itemWidth() + 18f); }
    private float itemY(int index) { return menuTop() + 105f + (index / 2) * 38f; }

    private boolean cosmicMenu() {
        return ModuleManager.getMod("Cosmic Main Menu") != null
                && ModuleManager.getMod("Cosmic Main Menu").isEnabled();
    }

    private int cosmicLeft() { return Math.max(12, width / 16); }
    private int cosmicTop() { return Math.max(118, height * 35 / 100); }
    private int cosmicRowWidth() { return Math.min(225, Math.max(150, width * 24 / 100)); }
    private int cosmicRowHeight() { return 20; }

    private void drawCosmicMenu(int mouseX, int mouseY) {
        GlStateManager.color(1f, 1f, 1f, 1f);
        RenderUtils2.INSTANCE.drawImageNoScale(0, 0, width, height,
                COSMIC_BACKGROUND, new int[] {1, 1, 1});
        final int left = cosmicLeft(), top = cosmicTop(), rowWidth = cosmicRowWidth();
        final int logoWidth = Math.min(175, rowWidth - 15);
        final int logoHeight = logoWidth / 2;
        RenderUtils2.INSTANCE.drawImageNoScale(left + (rowWidth - logoWidth) / 2,
                Math.max(25, top - logoHeight - 26), logoWidth, logoHeight,
                COSMIC_LOGO, new int[] {1, 1, 1});
        String version = "COSMIC CLIENT - 2.7.10.bc85b";
        drawCenteredString(fontRendererObj, version, left + rowWidth / 2, top - 17, 0xFFFFFFFF);
        for (int i = 0; i < COSMIC_LABELS.length; i++) {
            final int ry = top + i * 28;
            final boolean over = mouseX >= left && mouseX < left + rowWidth
                    && mouseY >= ry && mouseY < ry + cosmicRowHeight();
            Gui.drawRect(left, ry, left + rowWidth, ry + cosmicRowHeight(),
                    over ? 0xC92A2449 : 0xA5121228);
            Gui.drawRect(left + rowWidth - 4, ry, left + rowWidth, ry + cosmicRowHeight(),
                    over ? 0xFF8FE9FC : 0xFF59D8E3);
            fontRendererObj.drawStringWithShadow(COSMIC_LABELS[i], left + 13, ry + 6, 0xFFFFFFFF);
        }
        if (width >= 550) {
            final int rightWidth = Math.min(235, width / 4);
            final int right = width - rightWidth - 9;
            final int cardY = top + 30;
            GlStateManager.pushMatrix();
            GlStateManager.translate(right + rightWidth / 2f, cardY - 19, 0);
            GlStateManager.scale(1.65f, 1.65f, 1f);
            drawCenteredString(fontRendererObj, "QUICK CONNECT", 0, 0, 0xFFFFFFFF);
            GlStateManager.popMatrix();
            Gui.drawRect(right, cardY, right + rightWidth, cardY + 96, 0xBC11121C);
            Gui.drawRect(right, cardY, right + rightWidth, cardY + 1, 0x994D487B);
            GlStateManager.pushMatrix();
            GlStateManager.translate(right + 16, cardY + 18, 0);
            GlStateManager.scale(3.2f, 3.2f, 1f);
            fontRendererObj.drawStringWithShadow("COSMIC", 0, 0, 0xFF66F2F5);
            fontRendererObj.drawStringWithShadow("REBORN", 7, 11, 0xFFF264C8);
            GlStateManager.popMatrix();
            fontRendererObj.drawStringWithShadow("CONNECT  >", right + rightWidth - 72,
                    cardY + 80, 0xFFFFFFFF);
        }
        Gui.drawRect(width / 2 - 60, height - 45, width / 2 + 60, height - 13, 0x9C11121C);
        fontRendererObj.drawStringWithShadow("CHAT", width / 2 - 44, height - 33, 0xFFFFFFFF);
        fontRendererObj.drawStringWithShadow("STORE", width / 2 + 19, height - 33, 0xFFFFFFFF);
        Gui.drawRect(width / 2 - 60, height - 15, width / 2 + 60, height - 13, 0xFF9C60CA);
        Gui.drawRect(width - 37, 10, width - 9, 38, 0xA2111225);
        fontRendererObj.drawStringWithShadow("X", width - 26, 20, 0xFFFFFFFF);
        if (System.currentTimeMillis() < replayNoticeUntil)
            fontRendererObj.drawStringWithShadow("Replay playback is unavailable in this build",
                    left, top + 145, 0xFFFFFFFF);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @Override
    public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
        if (cosmicMenu()) {
            drawCosmicMenu(mouseX, mouseY);
            super.drawScreen(mouseX, mouseY, partialTicks);
            return;
        }
        final long now = System.nanoTime();
        final float dt = Math.min(.05f, Math.max(.001f, (now - lastFrame) / 1000000000f));
        lastFrame = now;
        intro = Math.min(1f, intro + dt * 3.2f);
        final float ease = 1f - (float)Math.pow(1f - intro, 3f);
        final int accent = Theme.ACCENT_A;
        final int secondary = Theme.ACCENT_B;

        // Keep the existing resource-pack menu background, but use a subtle parallax.
        Gui.drawRect(0, 0, width, height, 0xFF050408);
        GlStateManager.color(1f, 1f, 1f, 1f);
        final int parallaxX = Math.round((mouseX - width / 2f) * .012f);
        final int parallaxY = Math.round((mouseY - height / 2f) * .012f);
        RenderUtils2.INSTANCE.drawImageNoScale(-12 - parallaxX, -12 - parallaxY,
                width + 24, height + 24, BACKGROUND, new int[] {1, 1, 1});
        Gui.drawRect(0, 0, width, height, 0xB8050410);
        drawGradientRect(0, 0, width, Math.max(60, height / 3), 0xA5090616, 0x00000000);
        drawGradientRect(0, height / 2, width, height, 0x00000000, 0xD9040309);

        final int x = menuX(), top = menuTop(), w = menuWidth();
        final float y = top + (1f - ease) * 19f;
        final int fadeAlpha = (int)(230 * ease);
        GuiRender.roundedRect(x, y, w, 244f, 12f, GuiRender.argb(fadeAlpha, 9, 8, 17));
        GuiRender.roundedOutline(x, y, w, 244f, 12f, 1.0f,
                GuiRender.withAlpha(accent, (int)(105f * ease)));
        GuiRender.roundedRect(x + 12f, y + 13f, 3f, 46f, 1.5f, accent, secondary);

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 25f, y + 18f, 0f);
        GlStateManager.scale(2.25f, 2.25f, 1f);
        fontRendererObj.drawStringWithShadow("RUIN", 0f, 0f, 0xFFF6F3FF);
        GlStateManager.popMatrix();
        fontRendererObj.drawStringWithShadow("MINECRAFT 1.8.9  /  CLIENT", x + 26f, y + 47f, 0xFFB5A4D0);
        GuiRender.roundedRect(x + 16f, y + 78f, w - 32f, 1f, .5f,
                GuiRender.withAlpha(accent, 115), GuiRender.withAlpha(secondary, 15));

        for (int i = 0; i < LABELS.length; i++) {
            final float bx = itemX(i), by = y + 105f + (i / 2) * 38f, bw = itemWidth();
            final boolean over = mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + 30f;
            hover[i] += ((over ? 1f : 0f) - hover[i]) * Math.min(1f, dt * 12f);
            final float h = hover[i];
            final int base = GuiRender.lerp(0xEB161320, GuiRender.lerp(0xFF21192D, accent, .22f), h);
            GuiRender.roundedRect(bx, by, bw, 30f, 5f, base);
            GuiRender.roundedOutline(bx, by, bw, 30f, 5f, 1f,
                    GuiRender.withAlpha(accent, (int)(38 + h * 160)));
            if (h > .02f) GuiRender.roundedRect(bx + 1f, by + 4f, 2f, 22f, 1f,
                    GuiRender.withAlpha(secondary, (int)(h * 230)));
            drawCenteredString(fontRendererObj, LABELS[i], (int)(bx + bw / 2f), (int)(by + 11f),
                    GuiRender.lerp(0xFFDAD4E6, 0xFFFFFFFF, h));
        }

        final String username = mc.getSession() == null ? "Player" : mc.getSession().getUsername();
        final String status = "SIGNED IN  " + username;
        fontRendererObj.drawStringWithShadow(status, x + 17f, y + 229f, 0xFFBDA9DA);
        final String ip = "IP  " + (ipAddress == null ? "Unavailable" : ipAddress);
        fontRendererObj.drawStringWithShadow(ip,
                x + w - 17f - fontRendererObj.getStringWidth(ip), y + 229f, 0xFF8B829E);
        final String build = "RUIN  /  BUILD 76";
        fontRendererObj.drawStringWithShadow(build, width - 8 - fontRendererObj.getStringWidth(build),
                height - 13, 0xFFA495B8);
        GlStateManager.color(1f, 1f, 1f, 1f);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(final int mouseX, final int mouseY, final int button) throws java.io.IOException {
        if (button == 0 && cosmicMenu()) {
            final int left = cosmicLeft(), top = cosmicTop();
            for (int i = 0; i < COSMIC_LABELS.length; i++) {
                int rowY = top + i * 28;
                if (mouseX >= left && mouseX < left + cosmicRowWidth()
                        && mouseY >= rowY && mouseY < rowY + cosmicRowHeight()) {
                    switch (i) {
                        case 0: activate(0); break;
                        case 1: activate(1); break;
                        case 2: replayNoticeUntil = System.currentTimeMillis() + 4000L; break;
                        case 3: activate(4); break;
                        case 4: mc.displayGuiScreen(new GuiKetamineAltManager(this)); break;
                    }
                    return;
                }
            }
            if (mouseX >= width - 37 && mouseX < width - 9 && mouseY >= 10 && mouseY < 38)
                mc.shutdown();
            if (width >= 550) {
                int rightWidth = Math.min(235, width / 4), right = width - rightWidth - 9;
                if (mouseX >= right && mouseX < right + rightWidth
                        && mouseY >= top + 30 && mouseY < top + 126)
                    mc.displayGuiScreen(new GuiMultiplayer(this));
            }
            return;
        }
        if (button == 0) {
            for (int i = 0; i < LABELS.length; i++) {
                final float ease = 1f - (float)Math.pow(1f - intro, 3f);
                final float x = itemX(i), y = menuTop() + (1f - ease) * 19f + 105f + (i / 2) * 38f;
                if (mouseX >= x && mouseX <= x + itemWidth() && mouseY >= y && mouseY <= y + 30f) {
                    activate(i);
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    private void activate(int i) {
        switch (i) {
            case 0: mc.displayGuiScreen(new GuiSelectWorld(this)); break;
            case 1: mc.displayGuiScreen(new GuiMultiplayer(this)); break;
            case 2: mc.displayGuiScreen(new GuiKetamineAltManager(this)); break;
            case 3: mc.displayGuiScreen(new ProxyGUI()); break;
            case 4: mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings)); break;
            case 5: mc.shutdown(); break;
        }
    }
}
