package client.ashido.base.value.types;

import client.ashido.base.value.BaseValue;

public class OptionValue extends BaseValue 
{
	private boolean enabled;
	
	public OptionValue(String name, boolean enabled) {
		setName(name);
		this.enabled = enabled;
	}
	
	public boolean getValue() {
		return enabled;
	}
	
	public OptionValue setValue(boolean bool)
	{
		enabled = bool;
		return this;
	}
	
	public void toggle()
	{
		setEnabled(!enabled);
	}
	
	public boolean isEnabled() {
		return enabled;
	}

	public OptionValue setEnabled(boolean enabled) {
		this.enabled = enabled;
		return this;
	}
}
