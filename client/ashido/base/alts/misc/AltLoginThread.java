package client.ashido.base.alts.misc;

import java.net.Proxy;

import com.mojang.authlib.Agent;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import com.mojang.authlib.yggdrasil.YggdrasilUserAuthentication;
import com.mojang.realmsclient.gui.ChatFormatting;

import client.ashido.base.alts.AltManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;

public class AltLoginThread extends Thread {
    private String password;
    public String status;
    private String username;
    private Minecraft mc;

    public AltLoginThread(String username, String password) {
        super("Alt Login Thread");
        this.mc = Minecraft.getMinecraft();
        this.username = username;
        this.password = password;
        this.status = (ChatFormatting.GRAY + "Waiting...");
    }

    private Session createSession(String username, String password) {
        YggdrasilAuthenticationService service = new YggdrasilAuthenticationService(Proxy.NO_PROXY, "");
        YggdrasilUserAuthentication auth = (YggdrasilUserAuthentication) service
                .createUserAuthentication(Agent.MINECRAFT);
        auth.setUsername(username);
        auth.setPassword(password);
        try {
            auth.logIn();
            return new Session(auth.getSelectedProfile().getName(), auth.getSelectedProfile().getId().toString(),
                    auth.getAuthenticatedToken(), "mojang");
        } catch (AuthenticationException localAuthenticationException) {
            localAuthenticationException.printStackTrace();
        }
        return null;
    }

    public String getStatus() {
        return this.status;
    }

    @Override
    public void run() {
        if (this.password.equals("")) {
            this.mc.session = new Session(this.username, "", "", "mojang");
            this.status = (ChatFormatting.GREEN + "Logged in. (" + this.username + " - offline name)");
            return;
        }
        this.status = (ChatFormatting.YELLOW + "Logging in...");
        Session auth = createSession(this.username, this.password);
        if (auth == null) {
            this.status = (ChatFormatting.RED + "Login failed!");
        } else {
            AltManager.lastAlt = new Alt(this.username, this.password);
            this.status = (ChatFormatting.GREEN + "Logged in. (" + auth.getUsername() + ")");
            this.mc.session = auth;
        }
    }

    public void setStatus(String status) {
        this.status = status;
    }
}