package client.ashido.base.alts.menus;

import java.io.IOException;
import java.net.Proxy;

import org.lwjgl.input.Keyboard;

import com.mojang.authlib.Agent;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import com.mojang.authlib.yggdrasil.YggdrasilUserAuthentication;
import com.mojang.realmsclient.gui.ChatFormatting;

import client.ashido.base.alts.AltManager;
import client.ashido.base.alts.field.PasswordField;
import client.ashido.base.alts.misc.Alt;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.ResourceLocation;

public class GuiAddAlt extends GuiScreen {

	private GuiAltManager manager;
	private PasswordField password;
	private String status;
	private GuiTextField username;
	private GuiTextField combo;

	public GuiAddAlt(GuiAltManager manager) {
		this.status = (ChatFormatting.GRAY + "Idle...");
		this.manager = manager;
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		switch (button.id) {
		case 0:
			if (!this.combo.getText().isEmpty() && this.combo.getText().split(":").length >= 2) {
				String[] args = this.combo.getText().split(":");
				AddAltThread login = new AddAltThread(args[0], args[1]);
				login.start();
			} else {
				AddAltThread login = new AddAltThread(this.username.getText(), this.password.getText());
				login.start();
			}
			break;
		case 1:
			this.mc.displayGuiScreen(this.manager);
			break;
		}
	}

	@Override
	public void drawScreen(int i, int j, float f) {
   		ScaledResolution sr = new ScaledResolution(mc);
		mc.getTextureManager().bindTexture(new ResourceLocation("MainMenu/background.png"));
		Gui.drawScaledCustomSizeModalRect(0, 0, 0.0f, 0.0f, sr.getScaledWidth(), sr.getScaledHeight(),
				sr.getScaledWidth(), sr.getScaledHeight(), sr.getScaledWidth(), sr.getScaledHeight());		this.username.drawTextBox();
		this.password.drawTextBox();
		this.combo.drawTextBox();
		mc.fontRendererObj.drawStringWithShadow("Add Alt", this.width / 2, 20, -1);
		if (this.username.getText().isEmpty()) {
			mc.fontRendererObj.drawStringWithShadow("Username / E-Mail", this.width / 2 - 96, 66, -7829368);
		}
		if (this.password.getText().isEmpty()) {
			mc.fontRendererObj.drawStringWithShadow("Password", this.width / 2 - 96, 100, -7829368);
		}
		if (this.combo.getText().isEmpty()) {
			mc.fontRendererObj.drawStringWithShadow("EMAIL:PASSWORD", this.width / 2 - 96, 134 + 5, -7829368);
		}
		mc.fontRendererObj.drawStringWithShadow(this.status, this.width / 2, 32, -1);
		super.drawScreen(i, j, f);
	}

	@Override
	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 4 + 92 + 12, "Login"));
		this.buttonList.add(new GuiButton(1, this.width / 2 - 100, this.height / 4 + 116 + 12, "Back"));
		this.username = new GuiTextField(this.eventButton, this.mc.fontRendererObj, this.width / 2 - 100, 60, 200, 20);
		this.password = new PasswordField(mc.fontRendererObj, this.width / 2 - 100, 94, 200, 20);
		this.combo = new GuiTextField(this.eventButton, this.mc.fontRendererObj, this.width / 2 - 100, 128 + 5, 200,
				20);
	}

	@Override
	protected void keyTyped(char par1, int par2) {
		this.username.textboxKeyTyped(par1, par2);
		this.password.textboxKeyTyped(par1, par2);
		this.combo.textboxKeyTyped(par1, par2);
		if ((par1 == '\t')
				&& ((this.username.isFocused()) || (this.password.isFocused()) || ((this.combo.isFocused())))) {
			this.username.setFocused(!this.username.isFocused());
			this.password.setFocused(!this.password.isFocused());
			this.combo.setFocused(!this.password.isFocused());
		}
		if (par1 == '\r') {
			actionPerformed((GuiButton) this.buttonList.get(0));
		}
	}

	@Override
	protected void mouseClicked(int par1, int par2, int par3) {
		try {
			super.mouseClicked(par1, par2, par3);
		} catch (IOException e) {
			e.printStackTrace();
		}
		this.username.mouseClicked(par1, par2, par3);
		this.password.mouseClicked(par1, par2, par3);
		this.combo.mouseClicked(par1, par2, par3);
	}

	private class AddAltThread extends Thread {
		private final String password;
		private final String username;

		public AddAltThread(String username, String password) {
			this.username = username;
			this.password = password;
			GuiAddAlt.this.status = (ChatFormatting.GRAY + "Idle...");
		}

		private final void checkAndAddAlt(String username, String password) {
			YggdrasilAuthenticationService service = new YggdrasilAuthenticationService(Proxy.NO_PROXY, "");
			YggdrasilUserAuthentication auth = (YggdrasilUserAuthentication) service
					.createUserAuthentication(Agent.MINECRAFT);
			auth.setUsername(username);
			auth.setPassword(password);
			try {
				auth.logIn();
				AltManager.registry.add(new Alt(username, password, auth.getSelectedProfile().getName()));
				try {
				} catch (Exception e) {
					e.printStackTrace();
				}
				GuiAddAlt.this.status = ("Alt added. (" + username + ")");
			} catch (AuthenticationException e) {
				GuiAddAlt.this.status = (ChatFormatting.RED + "Alt failed!");
				e.printStackTrace();
			}
		}

		@Override
		public void run() {
			if (this.password.equals("")) {
				AltManager.registry.add(new Alt(this.username, ""));
				GuiAddAlt.this.status = (ChatFormatting.GREEN + "Alt added. (" + this.username + " - offline name)");
				return;
			}
			GuiAddAlt.this.status = (ChatFormatting.YELLOW + "Trying alt...");
			checkAndAddAlt(this.username, this.password);
		}
	}
}
