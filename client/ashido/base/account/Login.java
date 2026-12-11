package client.ashido.base.account;

import net.minecraft.client.*;
import net.minecraft.client.settings.*;
import java.net.*;
import com.mojang.authlib.yggdrasil.*;
import com.mojang.authlib.*;
import net.minecraft.util.*;
import java.util.*;
import com.mojang.authlib.exceptions.*;

public final class Login extends Thread
{
    private final Minecraft mc;
    private final String username;
    private final String password;
    private String status;
    private GameSettings gameSettings;
    
    public Login(final String username, final String password) {
        super("Alt Login Thread");
        this.mc = Minecraft.getMinecraft();
        this.username = username;
        this.password = password;
        this.status = String.format("%sIdle...", EnumChatFormatting.WHITE);
    }
    
    @Override
    public void run() {
        this.status = String.format("%sLogging in...", EnumChatFormatting.YELLOW);
        this.login(this.username, this.password);
    }
    
    private boolean login(final String username, final String password) {
        final YggdrasilAuthenticationService service = new YggdrasilAuthenticationService(Proxy.NO_PROXY, "");
        final YggdrasilUserAuthentication auth = (YggdrasilUserAuthentication)service.createUserAuthentication(Agent.MINECRAFT);
        auth.setUsername(username);
        auth.setPassword(password);
        try {
            auth.logIn();
            this.mc.session = new Session(auth.getSelectedProfile().getName(), auth.getSelectedProfile().getId().toString(), auth.getAuthenticatedToken(), "legacy");
            this.status = String.format("%sSuccessfully logged in as %s%s%s.", EnumChatFormatting.AQUA, EnumChatFormatting.RED, this.mc.session.getUsername(), EnumChatFormatting.GREEN);
            return true;
        }
        catch (AuthenticationException e) {
            this.status = String.format("%sLogin failed.", EnumChatFormatting.RED);
            if (e instanceof UserMigratedException || e instanceof InvalidCredentialsException) {
                this.mc.session = new Session(username, username, "0", "legacy");
                this.status = String.format("%sSuccessfully logged in as %s%s%s (cracked).", EnumChatFormatting.RED, EnumChatFormatting.YELLOW, this.mc.session.getUsername(), EnumChatFormatting.RED);
                return false;
            }
            this.mc.session = new Session(username, UUID.randomUUID().toString(), "-", "legacy");
            return true;
        }
    }
    
    public String getStatus() {
        return this.status;
    }
    
    public void setStatus(final String status) {
        this.status = status;
    }
}
