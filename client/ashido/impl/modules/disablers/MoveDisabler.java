package client.ashido.impl.modules.disablers;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.utilities.StringUtils;
import client.ashido.base.utilities.Timer;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.client.C0CPacketInput;
import net.minecraft.network.play.client.C0FPacketConfirmTransaction;
import net.minecraft.network.play.client.C18PacketSpectate;
import net.minecraft.network.play.server.S00PacketKeepAlive;

public class MoveDisabler extends BaseModule {
	private static Timer timer = new Timer();
	public static int key;
	
	public MoveDisabler() {
		setType(Type.EXPLOIT);
		setName("DisMove");
	}

	@Override
	public void onEnable() {
		super.onEnable();
			timer.reset();
		}
		
		@EventImpl
		public void onPacket(PacketEvent e) {
        		//mc.thePlayer.sendQueue.addToSendQueue(new C18PacketSpectate(mc.thePlayer.getGameProfile().getId()));
			 if (e.isIncoming()) {
			        if (e.getPacket() instanceof S00PacketKeepAlive) {
			            S00PacketKeepAlive alivePacket = (S00PacketKeepAlive) e.getPacket();
			            key = alivePacket.getId();
			            e.setCancelled(true);
			            if (e.getPacket() instanceof C0FPacketConfirmTransaction) { 
			                e.setCancelled(true);
			            }
			 } else if (e.isOutgoing()) {
		            if ((e.getPacket() instanceof C00PacketKeepAlive)) {
		                C00PacketKeepAlive alivePacket = (C00PacketKeepAlive) e.getPacket();
		                //StringUtils.sendClientMessage("c00 outbound");
		            }
		        }
			 }
		}
		
		@EventImpl
		public void onUpdate(PlayerTickEvent e) {
			setSuffix("Cosmic");
			if (!mc.thePlayer.onGround) {
			mc.thePlayer.sendQueue.addToSendQueue(new C0CPacketInput(0.0F, 0.00F, false, false));
			
			} else if (mc.thePlayer.onGround && !mc.thePlayer.isMoving()) {	
				mc.thePlayer.setPosition(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ);
		
			} else if (mc.thePlayer.isRiding()) {	
				mc.thePlayer.sendQueue.addToSendQueue(new C0CPacketInput(500.0F, 1000.00F, true, false));
		}
	        	if (e.isPre()) {
	        	
	        		  if (timer.delay(10000)) {
	                      mc.thePlayer.sendQueue.addToSendQueue(new C00PacketKeepAlive(key));
	                      timer.reset();
	                  }
	        		}
	        	}
	        

	

	@Override
	public void onDisable() {
		mc.timer.timerSpeed = 1.0f;
		super.onDisable();
	}

	@EventImpl
	public void onGameTick(GameTickEvent e) {

	}

}
