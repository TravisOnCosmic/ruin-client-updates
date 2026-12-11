package client.ashido.impl.modules.player;

import org.lwjgl.input.Keyboard;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.client.gui.GuiChat;

public class InvMove extends BaseModule {
	
	public InvMove() {
		setType(Type.PLAYER);
		setEnabled(true);
	}
	
	@EventImpl
	public void onUpdate(PlayerTickEvent e) {
		if (e.isPre()) {
			if (mc.currentScreen != null && !(mc.currentScreen instanceof GuiChat)) {
				mc.gameSettings.keyBindForward.pressed = Keyboard.isKeyDown(17);
				mc.gameSettings.keyBindBack.pressed = Keyboard.isKeyDown(31);
				mc.gameSettings.keyBindLeft.pressed = Keyboard.isKeyDown(30);
				mc.gameSettings.keyBindRight.pressed = Keyboard.isKeyDown(32);
				mc.gameSettings.keyBindJump.pressed = Keyboard.isKeyDown(57);
				if (Keyboard.isKeyDown(200)) 
					mc.thePlayer.rotationPitch -= 10.0F;

				if (Keyboard.isKeyDown(208))
					mc.thePlayer.rotationPitch += 10.0F;

				if (Keyboard.isKeyDown(205))
					mc.thePlayer.rotationYaw += 10.0F;

				if (Keyboard.isKeyDown(203))
					mc.thePlayer.rotationYaw -= 10.0F;
				
			}
		}
	}
	
}
