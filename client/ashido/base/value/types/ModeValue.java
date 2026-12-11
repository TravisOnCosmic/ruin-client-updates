package client.ashido.base.value.types;

import java.util.Arrays;

import client.ashido.base.Client;
import client.ashido.base.utilities.StringUtils;
import client.ashido.base.value.BaseValue;
import net.minecraft.client.Minecraft;

public class ModeValue extends BaseValue
{
	private String[] modes;
	private String currentMode;

	public ModeValue(String name, String[] modes, String current) {
		setName(name);
		setModes(modes);
		this.currentMode = current;
	}
	
	public String[] getModes() {
		return modes;
	}

	public ModeValue setModes(String[] modes) {
		this.modes = modes;
		return this;
	}

	public String getMode() {
		return currentMode;
	}

	public ModeValue setMode(String currentMode) {
		if (Arrays.asList(getModes()).contains(currentMode)) {
			this.currentMode = currentMode;
		} else {
			Client.print("Illegal mode!");
			if (Minecraft.getMinecraft().theWorld != null)
				StringUtils.sendClientMessage("Illegal mode!");
		}
		return this;
	}
	
	public void next()
	{
		int index = Arrays.asList(modes).indexOf(currentMode) + 1;
		setMode((index > (modes.length - 1)) ? modes[0] : modes[index]);
	}
}
