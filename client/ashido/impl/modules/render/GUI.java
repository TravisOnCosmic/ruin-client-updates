package client.ashido.impl.modules.render;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.render.ui.clickgui.ClickGui;
import client.ashido.base.render.ui.clickgui.SkeetGridGui;
import client.ashido.base.utilities.KeyboardUtils;
import client.ashido.base.value.types.ModeValue;
import client.ashido.impl.events.KeyboardEvent;
import client.ashido.impl.events.RenderEvent;

public class GUI extends BaseModule 
{
	public static ModeValue mode = new ModeValue("Mode", new String[] { "Summer", "Luna", "Skeet" }, "Summer");
	public GUI() {
		setType(Type.RENDER);
		setBind("RSHIFT");
		setVisible(false);
		setEnabled(false);
		addValue(mode);
	}
	
	public static ClickGui guiInstance;
	private static SkeetGridGui skeetInstance;
	
	@Override
	public void onEnable() {
		super.onEnable();
		if (mc.theWorld != null) {
			if ("Skeet".equals(mode.getMode())) {
				if (skeetInstance == null) skeetInstance = new SkeetGridGui();
				mc.displayGuiScreen(skeetInstance);
			} else {
				if (guiInstance == null) guiInstance = new ClickGui();
				mc.displayGuiScreen(guiInstance);
			}
		}
	}
	
	@Override
	public void onDisable() {
		super.onDisable();
		if (mc.theWorld != null) {
			mc.currentScreen = null;
			mc.mouseHelper.grabMouseCursor();
		}
	}
	
	@EventImpl
	public void onOverlay(RenderEvent.IngameOverlayEvent e) {
		if (mc.currentScreen == null && mc.theWorld != null) {
			mc.displayGuiScreen("Skeet".equals(mode.getMode()) ? skeetInstance : guiInstance);
		}
	}
	
	@EventImpl
	public void onKey(KeyboardEvent e) {
		if (e.key == 1) {
			this.setEnabled(false);
		}
	}
}
