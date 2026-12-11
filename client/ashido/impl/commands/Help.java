package client.ashido.impl.commands;

import java.util.Set;
import java.util.TreeSet;

import client.ashido.base.Client;
import client.ashido.base.command.BaseCommand;
import client.ashido.base.command.CommandManager;
import client.ashido.base.utilities.StringUtils;

public class Help extends BaseCommand
{
	private Set<String> sortedCommands = new TreeSet<String>();
	
	public Help() {
		setNames(new String[]{"help"});
	}
	
	@Override
	public void execute(String[] text) {
		if (sortedCommands.isEmpty()) {
			for (BaseCommand com : CommandManager.getCommands()) {
				sortedCommands.add(com.getName());
			}
		}
		
		String helpMessage;
		if (text.length > 1) {
			BaseCommand command = CommandManager.getCommand(text[1]);
			helpMessage = "§3§l" + command.getName() + "§r§f\n-----------------------\n";
			helpMessage += "§3Usage§f: §b" + helpNames(command) + " " + helpArgs(command) + "\n";
			helpMessage += "§3Description§f: §b" + command.desc();
		} else {
			helpMessage = "§3§lAll Commands§f\n-----------------------\n";
			for (String name : sortedCommands) {
				BaseCommand command = CommandManager.getCommand(name);
				helpMessage += "§3" + command.getName() + " §7| §b" + helpNames(command) + " " + helpArgs(command) + "§7| §f" + command.desc() + "\n";
			}
		}
		StringUtils.addChatMessage(helpMessage);
	}

	public String helpNames(BaseCommand c0mandd) {
		/*
		StringBuilder names = new StringBuilder("");
		for (String name : c0mandd.getNames()) {
			names.append(Client.prefix + name + ", ");
		}
		names = new StringBuilder(names.substring(0, names.length() - 2));
		return names.toString();
		 */
		String names = "";
		for (String name : c0mandd.getNames()) {
			names += Client.prefix + name + ", ";
		}
		names = names.substring(0, names.length() - 2);
		return names;
	}
	
	public String helpArgs(BaseCommand c0mandd) {
		String args = "";
		for (String arg : c0mandd.commandArgs()) {
			args += "<" + arg + "> ";
		}
		return args;
	}
	
	@Override
	public String desc() {
		return "Returns arguments and descriptions of all commands.";
	}

	@Override
	public String[] commandArgs() {
		return new String[] {"module"};
	}

}
