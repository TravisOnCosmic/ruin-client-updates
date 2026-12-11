package client.ashido.impl.commands;

import client.ashido.base.command.BaseCommand;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;

public class Disconnect extends BaseCommand {

	public Disconnect() {
		setNames(new String[]{"disconnect", "dc"});
	}
	
	@Override
	public void execute(String[] text) {
        mc.theWorld.sendQuittingDisconnectingPacket();
        mc.loadWorld((WorldClient)null);	
        mc.displayGuiScreen(new GuiMainMenu());
	}

	@Override
	public String[] commandArgs() {
		return new String[]{};
	}

	@Override
	public String desc() {
		return "Disconnects you from your current game and returns you to the main menu.";
	}

}
