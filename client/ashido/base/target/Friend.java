package client.ashido.base.target;

public class Friend 
{
	private String name, alias;
	
	public Friend(String name, String alias) {
		setName(name);
		setAlias(alias);
	}
	
	public Friend() {}
	
	public String getName() {
		return name;
	}

	public Friend setName(String name) {
		this.name = name;
		return this;
	}

	public String getAlias() {
		return alias;
	}

	public Friend setAlias(String alias) {
		this.alias = alias;
		return this;
	}
}
