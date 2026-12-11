package client.ashido.base.value;

import java.lang.reflect.Field;

import client.ashido.base.module.BaseModule;

public abstract class BaseValue {
	private String name;
	private boolean visible = true;
	private BaseModule parentMod;
	
	public String getName() {
		return name;
	}

	public BaseValue setName(String name) {
		this.name = name;
		return this;
	}
	
	public boolean isVisible() {
		return visible;
	}

	public BaseValue setVisible(boolean visible) {
		this.visible = visible;
		return this;
	}

	public BaseModule getParentMod() {
		return parentMod;
	}

	public BaseValue setParentModule(BaseModule parentMod) {
		this.parentMod = parentMod;
		return this;
	}
	
}
