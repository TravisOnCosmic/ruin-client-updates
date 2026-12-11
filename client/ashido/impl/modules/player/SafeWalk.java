package client.ashido.impl.modules.player;

import org.lwjgl.input.Keyboard;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.client.gui.GuiChat;

public class SafeWalk extends BaseModule {
	
	public SafeWalk() {
		setType(Type.PLAYER);
	}
	
	@EventImpl
	public void onUpdate(PlayerTickEvent e) {
		if (e.isPre()) {
	            if (SafeWalk.mc.gameSettings.keyBindJump.pressed || !SafeWalk.mc.thePlayer.onGround) {
	                e.setCancelled(false);
	            }
	            else {
	                e.setCancelled(true);
		
		}
	}
	}
}