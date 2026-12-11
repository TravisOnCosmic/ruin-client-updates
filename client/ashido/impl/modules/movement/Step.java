package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.PlayerTickEvent;
public class Step extends BaseModule {
	
	public static SliderValue sHeight = new SliderValue("Step height", 1f, 1f, 4f, 1f);
	public Step() {
		setType(Type.MOVEMENT);
		addValue(sHeight);
		
		}	
	@Override
	public void onEnable() {
		setSuffix("Cosmic");
		super.onEnable();
	}

	@Override
	public void onDisable() {
		if (mc.theWorld != null) {
			mc.thePlayer.stepHeight = .6f;
		}
		mc.timer.timerSpeed = 1.0f;
		super.onDisable();
		
	}
	@EventImpl
	public void onPlayerTick(PlayerTickEvent e) {
		if (e.isPre()) { 
		if (!mc.thePlayer.isInWater()&& mc.thePlayer.onGround) { 
			mc.thePlayer.stepHeight = sHeight.getValue();
		}else { 
			mc.timer.timerSpeed = 1.0f;
			mc.thePlayer.stepHeight = .6f;
		}
	}
	}
}
