package client.ashido.impl.commands;

import client.ashido.base.command.BaseCommand;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.utilities.StringUtils;

public class Toggle extends BaseCommand {

	public Toggle() {
		setNames(new String[]{"t", "toggle"});
	}
	
	@Override
	public void execute(String[] text) {
		if (text.length > 1) {
			BaseModule mod = ModuleManager.getMod(text[1]);
			if (mod != null) {
				mod.toggle();
			} else {
				StringUtils.sendClientMessage("Invalid module!");
			}
		}
	}

	@Override
	public String[] commandArgs() {
		return new String[] {"moduleName"};
	}

	@Override
	public String desc() {
		return "Toggles specified module.";
	}

}
