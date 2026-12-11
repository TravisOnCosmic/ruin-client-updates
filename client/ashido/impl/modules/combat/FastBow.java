package client.ashido.impl.modules.combat;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.utilities.Timer;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import client.ashido.impl.events.UpdateEvent;
import net.minecraft.item.ItemBow;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C03PacketPlayer.C04PacketPlayerPosition;
import net.minecraft.network.play.client.C03PacketPlayer.C05PacketPlayerLook;
import net.minecraft.network.play.client.C03PacketPlayer.C06PacketPlayerPosLook;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;


public class FastBow extends BaseModule{
	public Timer timer = new Timer();
	
	
	public FastBow() {
		setType(Type.COMBAT);
	}
	@Override
	public void onEnable() {
		super.onEnable();
	}

	@Override
	public void onDisable() {
		super.onDisable();
	}
 @EventImpl
public void onUpdate(PlayerTickEvent event) {
	if (mc.thePlayer.getCurrentEquippedItem() != null && mc.thePlayer.getHeldItem().getItem() instanceof ItemBow
		 && mc.gameSettings.keyBindUseItem.isKeyDown()) {
		if (event.isPost() && timer.delay(0)) {
			
			for (float i3 = 0f; i3 < 1; ++i3) {
			sendPacket(new C08PacketPlayerBlockPlacement(mc.thePlayer.inventory.getCurrentItem()));
			for (int i = 0; i < 16; ++i) {
				
				sendPacket(new C03PacketPlayer(true));
				sendPacket(new C03PacketPlayer.C04PacketPlayerPosition(mc.thePlayer.posX, mc.thePlayer.posY,mc.thePlayer.posZ, mc.thePlayer.onGround));
			}
			sendPacket(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM,BlockPos.ORIGIN, EnumFacing.DOWN));
			mc.timer.timerSpeed = 1f;
			}
			
			
			
			timer.reset();
		}
	}
}

@EventImpl
public void packet(PacketEvent event) {
	if (mc.thePlayer.getCurrentEquippedItem() != null && mc.thePlayer.getHeldItem().getItem() instanceof ItemBow) {
		if (event.getPacket() instanceof C03PacketPlayer 
				&& !(event.getPacket() instanceof C04PacketPlayerPosition 
						|| event.getPacket() instanceof C05PacketPlayerLook 
						|| event.getPacket() instanceof C06PacketPlayerPosLook)) {
			
		}
	}
}
public static void sendPacket(Packet packet) {
    mc.getNetHandler().getNetworkManager().sendPacket(packet);
}
}
				

