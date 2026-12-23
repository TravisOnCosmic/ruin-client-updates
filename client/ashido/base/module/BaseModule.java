package client.ashido.base.module;

import java.util.ArrayList;
import java.util.List;

import client.ashido.base.event.EventProcessor;
import client.ashido.base.render.notifications.NotificationManager;
import client.ashido.base.value.BaseValue;
import net.minecraft.client.Minecraft;

public abstract class BaseModule 
{
	private String name = "";
	private String suffix = "";
	private Type type;
	protected boolean enabled = false;
	private boolean visible = true;
	private List<BaseValue> values = new ArrayList<BaseValue>(24);
	private String bind = "";
	
	protected static Minecraft mc = Minecraft.getMinecraft();
	
	public boolean isVisible() {
		return visible;
	}
	
	public BaseModule setVisible(boolean vis) {
		visible = vis;
		return this;
	}
	
	public BaseModule setBind(String bind) {
		this.bind = bind;
		return this;
	}
	
	public String getBind() {
		return bind;
	}
	
	public List<BaseValue> getValues() {
		return values;
	}
	
	public BaseModule addValue(BaseValue val) {
		values.add(val);
		return this;
	}

	public String getName() {
		return name;
	}

	public BaseModule setName(String name) {
		this.name = name;
		return this;
	}

	public String getSuffix() {
		return suffix;
	}

	public BaseModule setSuffix(String suffix) {
		this.suffix = ((suffix == null || suffix.isEmpty()) ? "" : " §7" + suffix);
		return this;
	}

	public Type getType() {
		return type;
	}

	public BaseModule setType(Type type) {
		this.type = type;
		return this;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public BaseModule setEnabled(boolean enabled) {
		final boolean changed = this.enabled != enabled;
		this.enabled = enabled;
		if (enabled)
			this.onEnable();
		else
			this.onDisable();
		// Route toggles from GUI clicks, keybinds, commands and modules through
		// the same notification system. Ignore constructor/startup changes.
		if (changed && mc.theWorld != null && mc.thePlayer != null) {
			NotificationManager.moduleToggled(getName(), this.enabled);
		}
		return this;
	}

	public void onEnable()
	{
		EventProcessor.register(this);
	}
	
	public void onDisable()
	{
		EventProcessor.unregister(this);
	}
	
	public BaseModule toggle() {
		setEnabled(!isEnabled());
		return this;
	}
	
	public enum Type {
		COMBAT,
		GHOST,
		EXPLOIT,
		MOVEMENT,
		PLAYER,
		RENDER,
		HUD,
		COSMIC,
		WORLD, 
	}
}

