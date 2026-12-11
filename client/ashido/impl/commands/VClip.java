package client.ashido.impl.commands;

import client.ashido.base.command.BaseCommand;

public class VClip extends BaseCommand {

	public VClip() {
		setNames(new String[]{"vclip"});
	}
	
	@Override
	public void execute(String[] text) {
		//mc.thePlayer.setPosition(mc.thePlayer.posX, mc.thePlayer.posY + 1, mc.thePlayer.posZ);


	}
	protected String vclip(final double pos) {
		mc.thePlayer.setPosition(mc.thePlayer.posX, mc.thePlayer.posY + pos, mc.thePlayer.posZ);
		return "Vclipped " + (float)pos;
	}

	@Override
	public String[] commandArgs() {
		return new String[] {};
	}

	@Override
	public String desc() {
		return null;
	}

}
