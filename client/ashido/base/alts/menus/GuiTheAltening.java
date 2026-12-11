package client.ashido.base.alts.menus;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;

import org.lwjgl.input.Keyboard;

import client.ashido.base.Client;
import client.ashido.base.alts.field.PasswordField;
import client.ashido.base.alts.misc.AltLoginThread;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;

public final class GuiTheAltening extends GuiScreen {
	private AltLoginThread thread;
	private GuiScreen previousScreen;
	private GuiTextField api;
	private PasswordField token;
	private GuiTextField Login;

	public GuiTheAltening(final GuiScreen previousScreen) {
		this.previousScreen = previousScreen;
	}

	@Override
	protected void actionPerformed(final GuiButton button) throws IOException {
		switch (button.id) {
		case 1: {
			mc.displayGuiScreen(this.previousScreen);
			break;
		}
		case 0: {
			if (this.token.getText().isEmpty()) {
				this.thread = new AltLoginThread(this.token.getText(), "Mantics");
			} else if (!this.token.getText().isEmpty() && this.token.getText().contains(":")) {
				
				final String u = this.token.getText().split(":")[0];
				final String p = this.token.getText().split(":")[1];
				
				this.thread = new AltLoginThread(u.replaceAll(" ", ""), p.replaceAll(" ", ""));
			
			} else {
				
				this.thread = new AltLoginThread(this.token.getText(), "Explicit");
			}
			
			this.thread.start();
			break;
		}
		case 2: {
			Client.INSTANCE.APIKey = api.getText();
			theAltening(false, this);
			break;
		}
		
		case 3: {
			mc.displayGuiScreen(new GuiMultiplayer(this));
		}
	}
}

	public void theAltening(boolean usingReconnect, GuiScreen oldOne) throws IOException {
		String token = getToken();
		this.thread = new AltLoginThread(token, "bruhmomento");
		this.thread.start();
	}

	public String getToken() throws IOException {
		int startChar = 10;
		int endChar = 29;
		BufferedReader br = null;
		String token = "";
		String _line = "";
		URL url = new URL("http://api.thealtening.com/v2/generate?key=");
		try {
			System.out.println(api.getText());
			url = new URL("http://api.thealtening.com/v2/generate?key=" + api.getText());
			br = new BufferedReader(new InputStreamReader(url.openStream()));

			String line = br.readLine();
			_line = line;

			for (int k = 0; k < (endChar - startChar); k++) {
				token = token + line.charAt(startChar + k);
			}

		} finally {

			if (br != null) {
				br.close();
			}
		}
		System.out.println(_line);
		System.out.println(token);
		return token;
	}

	@Override
	public void drawScreen(final int x, final int y, final float z) {
		this.drawDefaultBackground();
		this.api.drawTextBox();
		this.token.drawTextBox();
		mc.fontRendererObj.drawString("Alt Login", this.width / 2, 20, -1);
		mc.fontRendererObj.drawString((this.thread == null) ? "\u00A7eWaiting..." : this.thread.getStatus(),
				this.width / 2, 29, -1);
		if (this.api.getText().isEmpty()) {
			mc.fontRendererObj.drawStringWithShadow("API", (float) (this.width / 2 - 94), 106.0f, -7829368);
		}
		if (this.token.getText().isEmpty()) {
			mc.fontRendererObj.drawStringWithShadow("Token", (float) (this.width / 2 - 94), 156.0f, -7829368);
		}
		super.drawScreen(x, y, z);
	}

	@Override
	public void initGui() {
		final int var3 = this.height / 4 + 24;
		this.buttonList.add(new GuiButton(3, this.width / 2 - 100, 221, "Multiplayer"));
		this.buttonList.add(new GuiButton(2, this.width / 2 - 100, 125, "Generate"));
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, 175, "Login"));
		this.buttonList.add(new GuiButton(1, this.width / 2 - 100, 198, "Back"));
		this.api = new GuiTextField(height, Minecraft.getMinecraft().fontRendererObj, this.width / 2 - 100,
				100, 200, 20);
		this.token = new PasswordField(Minecraft.getMinecraft().fontRendererObj, this.width / 2 - 100,
				150, 200, 20);
		this.api.setFocused(true);
		Keyboard.enableRepeatEvents(true);
		if (!Client.INSTANCE.APIKey.equals("")) {
			api.setText(Client.INSTANCE.APIKey);
		}
	}

	@Override
	protected void keyTyped(final char character, final int key) {
		try {
			super.keyTyped(character, key);
		} catch (IOException e) {
			e.printStackTrace();
		}
		if (character == '\t') {
			if (!this.api.isFocused() && !this.token.isFocused()) {
				this.api.setFocused(true);
			} else {
				this.api.setFocused(this.token.isFocused());
				this.token.setFocused(!this.api.isFocused());
			}
		}
		if (character == '\r') {
			try {
				this.actionPerformed((GuiButton) this.buttonList.get(0));
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		this.api.textboxKeyTyped(character, key);
		this.token.textboxKeyTyped(character, key);
	}

	@Override
	protected void mouseClicked(final int x, final int y, final int button) {
		try {
			super.mouseClicked(x, y, button);
		} catch (IOException e) {
			e.printStackTrace();
		}
		this.api.mouseClicked(x, y, button);
		this.token.mouseClicked(x, y, button);
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
	}

	@Override
	public void updateScreen() {
		this.api.updateCursorCounter();
		this.token.updateCursorCounter();
	}
}
