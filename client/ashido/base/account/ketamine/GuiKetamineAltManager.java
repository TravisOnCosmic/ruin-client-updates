package client.ashido.base.account.ketamine;

import java.io.IOException;
import java.util.List;

import org.lwjgl.input.Mouse;

import client.ashido.base.account.ketamine.SavedAccountManager.Account;
import client.ashido.base.utilities.Micro.MicrosoftLogin;
import client.ashido.base.utilities.Micro.MicrosoftLogin.SessionInfo;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Session;

/** Ketamine-inspired account list, adapted to Ruin's existing Microsoft login. */
public final class GuiKetamineAltManager extends GuiScreen {
    private final GuiScreen parent;
    private final SavedAccountManager manager = SavedAccountManager.INSTANCE;
    private int selected = -1;
    private int scroll;
    private long lastClick;
    private volatile String status = "Select an account, or add one below.";
    private boolean loggingIn;

    public GuiKetamineAltManager(GuiScreen parent) { this.parent = parent; }

    private int left() { return Math.max(12, width / 2 - 206); }
    private int right() { return Math.min(width - 12, width / 2 + 206); }
    private int top() { return 35; }
    private int bottom() { return height - 70; }
    private int visibleRows() { return Math.max(1, (bottom() - top()) / 34); }

    @Override public void initGui() {
        buttonList.clear();
        int left = left(), w = Math.max(60, (right() - left - 12) / 4);
        int y = height - 55;
        buttonList.add(new GuiButton(0, left, y, w, 20, "Login"));
        buttonList.add(new GuiButton(1, left + w + 4, y, w, 20, "Add"));
        buttonList.add(new GuiButton(2, left + (w + 4) * 2, y, w, 20, "Delete"));
        buttonList.add(new GuiButton(3, left + (w + 4) * 3, y, w, 20, "Done"));
        buttonList.add(new GuiButton(4, left, y + 23, w * 2 + 4, 20, "Direct Login"));
        buttonList.add(new GuiButton(5, left + (w + 4) * 2, y + 23, w * 2 + 4, 20, "Microsoft Login"));
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Gui.drawRect(0, 0, width, height, 0xFF0B0B0B);
        Gui.drawRect(0, 0, width, 30, 0xFF141414);
        Gui.drawRect(0, 30, width, 34, 0x99000000);
        Gui.drawRect(0, height - 63, width, height, 0xFF111111);
        Gui.drawRect(left(), top(), right(), bottom(), 0xFF101010);
        Gui.drawRect(left(), top(), right(), top() + 1, 0xFF393939);
        Gui.drawRect(left(), bottom() - 1, right(), bottom(), 0xFF393939);
        List<Account> accounts = manager.getAccounts();
        int count = accounts.size();
        int maxScroll = Math.max(0, count - visibleRows());
        scroll = Math.min(scroll, maxScroll);
        buttonList.get(0).enabled = buttonList.get(2).enabled = selected >= 0 && selected < count && !loggingIn;
        buttonList.get(5).enabled = !loggingIn;
        drawCenteredString(fontRendererObj, "Alt Manager  §8[§7" + count + "§8]", width / 2, 11, 0xFFFFFFFF);
        fontRendererObj.drawStringWithShadow("Username: §a" + mc.getSession().getUsername(), 5, 5, 0xFFBDBDBD);

        ResourceLocation skin = DefaultPlayerSkin.getDefaultSkinLegacy();
        for (int row = 0; row < visibleRows() && row + scroll < count; row++) {
            int index = row + scroll;
            Account account = accounts.get(index);
            int y = top() + row * 34 + 2;
            boolean hover = mouseX >= left() && mouseX < right() && mouseY >= y && mouseY < y + 32;
            int bg = index == selected ? 0xFF303030 : hover ? 0xFF232323 : 0xFF161616;
            Gui.drawRect(left() + 2, y, right() - 2, y + 32, bg);
            mc.getTextureManager().bindTexture(skin);
            Gui.drawScaledCustomSizeModalRect(left() + 7, y + 4, 8, 8, 8, 8, 24, 24, 64, 64);
            fontRendererObj.drawStringWithShadow(account.username, left() + 39, y + 5, 0xFFFFFFFF);
            fontRendererObj.drawStringWithShadow(account.isMicrosoft() ? "Microsoft" : "Offline",
                    left() + 39, y + 18, account.isMicrosoft() ? 0xFF73D49D : 0xFF888888);
        }
        if (maxScroll > 0) {
            int track = bottom() - top() - 4;
            int thumb = Math.max(12, track * visibleRows() / count);
            int y = top() + 2 + (track - thumb) * scroll / maxScroll;
            Gui.drawRect(right() - 3, y, right() - 1, y + thumb, 0xFF8B8B8B);
        }
        fontRendererObj.drawStringWithShadow(status, left(), height - 66, 0xFFBABABA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int max = Math.max(0, manager.getAccounts().size() - visibleRows());
            scroll = Math.max(0, Math.min(max, scroll + (wheel < 0 ? 1 : -1)));
        }
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0 && mouseX >= left() && mouseX < right()
                && mouseY >= top() && mouseY < bottom()) {
            int index = scroll + (mouseY - top()) / 34;
            if (index < manager.getAccounts().size()) {
                long now = System.currentTimeMillis();
                boolean doubleClick = selected == index && now - lastClick < 300L;
                selected = index;
                lastClick = now;
                if (doubleClick) loginSelected();
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case 0: loginSelected(); break;
            case 1: mc.displayGuiScreen(new GuiKetamineAddAccount(this, false)); break;
            case 2:
                List<Account> accounts = manager.getAccounts();
                if (selected >= 0 && selected < accounts.size()) {
                    manager.remove(accounts.get(selected));
                    selected = -1;
                    status = "Account removed.";
                }
                break;
            case 3: mc.displayGuiScreen(parent); break;
            case 4: mc.displayGuiScreen(new GuiKetamineAddAccount(this, true)); break;
            case 5: beginMicrosoftLogin(); break;
        }
    }

    private void beginMicrosoftLogin() {
        if (loggingIn) return;
        loggingIn = true;
        status = "Complete Microsoft sign-in in your browser...";
        MicrosoftLogin.authenticate(info -> {
            manager.addMicrosoft(info);
            loggingIn = false;
            status = "Signed in as " + info.username + ".";
        }, error -> {
            loggingIn = false;
            status = error;
        });
    }

    private void loginSelected() {
        List<Account> accounts = manager.getAccounts();
        if (loggingIn || selected < 0 || selected >= accounts.size()) return;
        Account account = accounts.get(selected);
        if (!account.isMicrosoft()) {
            mc.setSession(new Session(account.username, "", "", "legacy"));
            status = "Using offline account " + account.username + ".";
            return;
        }
        loggingIn = true;
        status = "Refreshing Microsoft account " + account.username + "...";
        Thread worker = new Thread(() -> {
            SessionInfo info = MicrosoftLogin.login(account.refreshToken);
            mc.addScheduledTask(() -> {
                loggingIn = false;
                if (info == null) {
                    status = "Login failed. Add this Microsoft account again.";
                    return;
                }
                Session session = new Session(info.username, info.uuid, info.mcToken, "mojang");
                session.setRefreshToken(info.newRefreshToken);
                mc.setSession(session);
                manager.addMicrosoft(info);
                status = "Signed in as " + info.username + ".";
            });
        }, "Ruin-Account-Refresh");
        worker.setDaemon(true);
        worker.start();
    }
}
