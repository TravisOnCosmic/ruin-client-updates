package client.ashido.base.command;

import client.ashido.base.Client;
import net.minecraft.client.Minecraft;

public abstract class BaseCommand 
{
	private String name;
	private String[] names = null;
	protected static Minecraft mc = Minecraft.getMinecraft();
	
	public abstract void execute(String text[]);
	public abstract String[] commandArgs();
	public abstract String desc();
	
	public String[] getNames() {
		return names;
	}
	
	public BaseCommand setNames(String[] names) {
		if (this.names == null || names.length == 0) {
			this.names = names;
		}
		return this;
	}
	
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
}
