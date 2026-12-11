package client.ashido.impl.commands;

import client.ashido.base.Client;
import client.ashido.base.command.BaseCommand;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.utilities.StringUtils;

public class Bind extends BaseCommand 
{
	public Bind() {
		setNames(new String[]{"bind"});
	}
	
	@Override
	public void execute(String[] text) {
        String modName = "";
        String keyName = "";
        if (text.length > 1) {
            modName = text[1];
            if (text.length > 2) 
                keyName = text[2].toUpperCase();
        }
        try {
        	BaseModule module = ModuleManager.getMod(modName);
        	module.setBind(keyName);
        	StringUtils.sendClientMessage(module.getName() + " bound to " + (keyName.isEmpty() ? "NONE" : keyName));
        	ModuleManager.save();
        } catch (Exception e) {
        	e.printStackTrace();
        	StringUtils.sendClientMessage("Invalid Module.");
        }
	}

	@Override
	public String[] commandArgs() {
		return new String[]{"moduleName", "keybind"};
	}
	
	@Override
	public String desc() {
		return "Binds modules to keys.";
	}
}
