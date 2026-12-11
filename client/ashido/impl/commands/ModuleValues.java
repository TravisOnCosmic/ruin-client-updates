package client.ashido.impl.commands;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import client.ashido.base.command.BaseCommand;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.utilities.StringUtils;
import client.ashido.base.value.BaseValue;
import client.ashido.base.value.ValueManager;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.base.value.types.ModeValue;

public class ModuleValues extends BaseCommand {
	
	public ModuleValues() 
	{
		setNames(new String[]{"mod"});
	}
	
	@Override
	public void execute(String[] text) {
		if (text.length >= 2) {
			BaseModule mod = ModuleManager.getMod(text[1]);
			BaseValue value = ValueManager.getValue(text[2], mod.getClass());
			String val = text[3];
			if (val.equalsIgnoreCase("true") || val.equalsIgnoreCase("false")) {
				if (value instanceof OptionValue)
					((OptionValue) value).setEnabled(Boolean.parseBoolean(val));
			} else if (val.contains("[0-9]") && !val.contains("[a-z]")) {
				if (value instanceof SliderValue) 
					((SliderValue) value).setValue(Float.parseFloat(val));
			} else if (value instanceof ModeValue && val.contains("[a-z]")) {
					((ModeValue) value).setMode(val);
			}
			StringUtils.sendClientMessage("Set " + value.getName() + " in " + mod.getName() + " to " + val + ".");
		} else {
			StringUtils.sendClientMessage("Invalid arguments. Make sure you specify the value name and the value you want to change it to.");
		}
	}

	@Override
	public String[] commandArgs() {
		return new String[] {"valueName", "value"};
	}

	@Override
	public String desc() {
		return "Modifies module options or values based on arguments.";
	}

}
