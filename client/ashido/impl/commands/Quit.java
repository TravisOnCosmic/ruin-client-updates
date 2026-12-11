package client.ashido.impl.commands;

import client.ashido.base.command.BaseCommand;

public class Quit extends BaseCommand
{
	public Quit() {
		setNames(new String[]{"quit", "q"});
	}
	
	@Override
	public void execute(String[] text) {
		mc.shutdown();
	}

	@Override
	public String[] commandArgs() {
		return new String[] {};
	}

	@Override
	public String desc() {
		return "Shuts down the client and exits the game immediately.";
	}

}
