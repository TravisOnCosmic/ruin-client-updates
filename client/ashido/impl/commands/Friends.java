package client.ashido.impl.commands;

import client.ashido.base.command.BaseCommand;
import client.ashido.base.target.Friend;
import client.ashido.base.target.Targets;
import client.ashido.base.utilities.StringUtils;

public class Friends extends BaseCommand
{

	public Friends() {
		setNames(new String[]{"f", "friend"});
	}
	
	@Override
	public void execute(String[] text) {
		if (text.length > 1) {
			switch (text[1]) {
			case "list":
				String list = "";
				for (Friend friend : Targets.getFriends()) {
					list += friend.getName() + " " + friend.getAlias() + "\n";
				}
				StringUtils.addChatMessage(list);
				break;
			case "clear":
				Targets.getFriends().clear();
				StringUtils.sendClientMessage("Cleared friend list.");
				break;
			default:
				if (!Targets.isFriend(text[1])) {
					Targets.addFriend(text[1], (text.length > 2 ? text[2] : text[1]));
					StringUtils.sendClientMessage("Added " + text[1] + " to your friend list" + (text.length > 2 ? " as " + text[2] + "." : "."));
				} else {
					Targets.removeFriend(text[1]);
					StringUtils.sendClientMessage("Removed " + text[1] + " from your friend list.");
				}
				break;
			}
			Targets.save();
		}
	}

	@Override
	public String[] commandArgs() {
		return new String[] {"ign/list/clear"};
	}

	@Override
	public String desc() {
		return "Allows you to modify your list of friends.";
	}

}
