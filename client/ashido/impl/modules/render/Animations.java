package client.ashido.impl.modules.render;

import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.render.ui.clickgui.ClickGui;
import client.ashido.base.value.types.ModeValue;

public class Animations extends BaseModule{
	public static ModeValue mode = new ModeValue("Mode", new String[] { "Exhi", "Swingless", "Winter", "1.7", "Test" }, "Exhi");
	public Animations() {
		setType(Type.RENDER);
		setVisible(false);
		addValue(mode);
	}
	@Override
	public void onEnable() {
		super.onEnable();
		if (mc.theWorld != null) {
		}
	}
	@Override
	public void onDisable() {
		super.onDisable();
		if (mc.theWorld != null) {
		}
	}
}
