package client.ashido.base.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import client.ashido.base.Client;
import client.ashido.base.utilities.StringUtils;
import client.ashido.impl.commands.*;

public final class CommandManager 
{
	private static List<BaseCommand> commands = new ArrayList<>(64);
	
	public static void init() {
		commands.add(new Help());
		commands.add(new Invsee());
		commands.add(new Bind());
		commands.add(new Friends());
		commands.add(new FactionFriends());
		commands.add(new Enemys());
		commands.add(new Disconnect());
		commands.add(new ModuleValues());
		commands.add(new Quit());
		commands.add(new Toggle());
		commands.add(new VClip());
		commands.add(new WaypointCommand());
		commands.add(new focus());
        commands.add(new CosmicEmoteCommand());
        commands.add(new CosmicSkinsDebugCommand());
        commands.add(new PingAlliesCommand());
		for (BaseCommand com : getCommands()) {
			if (com.getName() == null|| com.getName().isEmpty()) {
				com.setName(com.getClass().getSimpleName());
			}
		}
		Client.print(commands.size() + " commands loaded.");
	}
	
	public static List<BaseCommand> getCommands() {
		return commands;
	}
	
	public static boolean isCommand(String text)
	{
		if (text.equalsIgnoreCase(Client.prefix)) {
			return false;
		}
		String parsed = text.substring(1, text.length());
		if (parsed.contains(" "))
			parsed = parsed.split(" ")[0];
		String effectivelyFinal = parsed;
		return text.startsWith(Client.prefix) && getCommands().stream()
															  .flatMap(com -> Arrays.asList(com.getNames()).stream())
															  .anyMatch(name -> name.equalsIgnoreCase(effectivelyFinal));
	}
	
	public static void parseCommand(String message) {
		message = message.replaceFirst("\\" + Client.prefix, "");
		String[] splitMessage = message.contains(" ") ? message.split(" ") : new String[] {message};
		CommandManager.getCommands()
				.parallelStream()
				.filter(command -> Arrays.asList(command.getNames()).stream().anyMatch(name -> splitMessage[0].equalsIgnoreCase(name)))
				.forEach(command -> {
					command.execute(splitMessage);
					});
	}	
	
	
	public static BaseCommand getCommand(String name) {
		return getCommands().stream().filter(com -> com.getName().equalsIgnoreCase(name)).findFirst().get();
	}
}
