package client.ashido.base.target;

public class Enemy 
{
	private String name, alias;
	
	public Enemy(String name, String alias) {
		setName(name);
		setAlias(alias);
	}
	
	public Enemy() {}
	
	public String getName() {
		return name;
	}

	public Enemy setName(String name) {
		this.name = name;
		return this;
	}

	public String getAlias() {
		return alias;
	}

	public Enemy setAlias(String alias) {
		this.alias = alias;
		return this;
	}
}
