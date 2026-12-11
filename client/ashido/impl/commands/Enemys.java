package client.ashido.impl.commands;

import client.ashido.base.command.BaseCommand;
import client.ashido.base.target.Enemy;
import client.ashido.base.target.Targets;
import client.ashido.base.utilities.StringUtils;

public class Enemys extends BaseCommand 
{
	
	public Enemys() {
		setNames(new String[]{"e", "enemy", "enemys"});
	}
	
	@Override
	public void execute(String[] text) {
		if (text.length > 1) {
			switch (text[1]) {
			case "list":
				String list = "";
				for (Enemy enemy : Targets.getEnemies()) {
					list += enemy.getName() + " " + enemy.getAlias() + "\n";
				}
				StringUtils.addChatMessage(list);
				break;
			case "clear":
				Targets.getEnemies().clear();
				StringUtils.sendClientMessage("Cleared enemy list.");
				break;
			default:
				if (!Targets.isEnemy(text[1])) {
					Targets.addEnemy(text[1], (text.length > 2 ? text[2] : text[1]));
					StringUtils.sendClientMessage("Added " + text[1] + " to your enemy list" + (text.length > 2 ? " as " + text[2] + "." : "."));
				} else {
					Targets.removeEnemy(text[1]);
					StringUtils.sendClientMessage("Removed " + text[1] + " from your enemy list.");
				}
				break;
			}
		}
	}

	@Override
	public String[] commandArgs() {
		return new String[] {"playerName/list/clear"};
	}

	@Override
	public String desc() {
		return "Allows you to modify your list of enemies.";
	}

}
