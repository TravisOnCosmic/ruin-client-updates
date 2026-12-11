
package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.utilities.Stopwatch;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.UpdateEvent;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.util.BlockPos;

public class AntiVoid extends BaseModule {

	public static ModeValue mode = new ModeValue("Mode", new String[] { "Hypixel" }, "Hypixel");
	public static SliderValue distance = new SliderValue("Distance", 6, 0, 20, 0.5f);
	private boolean hasfallen;

	public AntiVoid() {
		setType(Type.MOVEMENT);
		addValue(mode);
		addValue(distance);
		final Stopwatch fallStopwatch;
	}

	@EventImpl
	public void onUpdate(PacketEvent e) {
		
		if ( e.getPacket() instanceof C03PacketPlayer && mc.thePlayer.fallDistance >= 2.0f) {
            final C03PacketPlayer packet = (C03PacketPlayer)e.getPacket();
            packet.onGround = true;
		}

	}

	private boolean isBlockUnderneath() {
		boolean blockUnderneath = false;
		for (int i = 0; i < mc.thePlayer.posY + 2.0D; i++) {
			BlockPos pos = new BlockPos(mc.thePlayer.posX, i, mc.thePlayer.posZ);
			if (!(mc.theWorld.getBlockState(pos).getBlock() instanceof net.minecraft.block.BlockAir))
				blockUnderneath = true;
		}
		return blockUnderneath;
	}

	public void onEnable() {
		
		super.onEnable();
	}

	public void onDisable() {
		super.onDisable();
		mc.timer.timerSpeed = 1.0F;

	}
}
