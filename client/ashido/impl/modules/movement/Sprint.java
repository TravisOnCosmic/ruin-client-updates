package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.GameTickEvent;
import net.minecraft.entity.player.EntityPlayer;

public class Sprint extends BaseModule {
	private static Sprint instance;
	public static OptionValue flyBoost = new OptionValue("Fly Boost", true);
	public static SliderValue flyBoostAmount = new SliderValue("Fly Boost Amount", 2.0f, 1.0f, 10.0f, 0.1f);

	public Sprint() {
		instance = this;
		setName("Sprint");
		setType(Type.MOVEMENT);
		addValue(flyBoost);
		addValue(flyBoostAmount);
		setEnabled(true);
		
	}
	
	public static ModeValue mode = new ModeValue("Mode", new String[] {"Legit", "Omni"}, "Legit");
	public static OptionValue infinite = new OptionValue("Infinite", false);

	/** Boost the local player's ordinary creative or server-granted flight. */
	private static boolean flyBoostActive(EntityPlayer player) {
		return instance != null && instance.isEnabled() && flyBoost.getValue()
				&& player != null && player == mc.thePlayer
				&& player.capabilities.allowFlying && player.capabilities.isFlying;
	}

	public static float flyBoostMultiplier(EntityPlayer player) {
		if (!flyBoostActive(player)) return 1.0f;
		return Math.max(1.0f, Math.min(10.0f, flyBoostAmount.getValue()));
	}

	public static float verticalFlyBoostMultiplier(EntityPlayer player) {
		return flyBoostActive(player) ? 4f : 1.0f;
	}
	
	@EventImpl
	public void onGameTick(GameTickEvent e) {
		setSuffix(mode.getMode());
		if (mc.theWorld != null) {
			switch (mode.getMode()) {
			case "Legit":
				if (!mc.thePlayer.isSneaking() && (mc.thePlayer.getFoodStats().getFoodLevel() > 6 || mc.thePlayer.capabilities.allowFlying))
					if (mc.thePlayer.moveForward > 0)
						
						mc.thePlayer.setSprinting(true);
					else 
						//mc.thePlayer.sendChatMessage(".cosmicemote force take_the_l");

		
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
