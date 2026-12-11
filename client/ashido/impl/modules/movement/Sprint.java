package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.ModeValue;
import client.ashido.impl.events.GameTickEvent;

public class Sprint extends BaseModule {

	public Sprint() {
		setType(Type.MOVEMENT);
		setEnabled(true);
		
	}
	
	public static ModeValue mode = new ModeValue("Mode", new String[] {"Legit", "Omni"}, "Legit");
	public static OptionValue infinite = new OptionValue("Infinite", false);
	
	@EventImpl
	public void onGameTick(GameTickEvent e) {
		setSuffix(mode.getMode());
		if (mc.theWorld != null) {
			switch (mode.getMode()) {
			case "Legit":
				if (!mc.thePlayer.isSneaking() && (mc.thePlayer.getFoodStats().getFoodLevel() > 6 || mc.thePlayer.capabilities.allowFlying))
					if (mc.thePlayer.moveForward > 0)
						
						mc.thePlayer.setSprinting(true);
				break;
			case "Omni":
				if (!mc.thePlayer.isSneaking() && (mc.thePlayer.getFoodStats().getFoodLevel() > 6 || mc.thePlayer.capabilities.allowFlying))
					if ((mc.thePlayer.isMoving() && !infinite.getValue()) || infinite.getValue())
						mc.thePlayer.setSprinting(true);
				break;
			}
		}
	}
	
	@Override
	public void onEnable() {
		super.onEnable();
	}
	
	@Override
	public void onDisable() {
		super.onDisable();
	}
}
