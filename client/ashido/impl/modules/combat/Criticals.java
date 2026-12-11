package client.ashido.impl.modules.combat;

import client.ashido.base.Client;
import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.ModeValue;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;

public class Criticals extends BaseModule {

	public static ModeValue mode = new ModeValue("Mode", new String[] { "Cosmic" }, "Cosmic");

	public Criticals() {
		setType(Type.COMBAT);
		addValue(mode);
		setSuffix("Cosmic");
	}
    @EventImpl
    public void onUpdate(PlayerTickEvent e) {
    	if (e.isPre()) {
    		e.setPosY(e.getPosY()+0.015625);
    			
    	}
    }
	@EventImpl
	public void onPacket(PacketEvent e) {
		
		
		if (e.isOutgoing()) {
			if (!mc.thePlayer.isInWater() && mc.thePlayer.onGround) {
				final C02PacketUseEntity packet = (C02PacketUseEntity) e.getPacket();
				if (packet.getAction() == C02PacketUseEntity.Action.ATTACK) {
					if (mode.getMode().equalsIgnoreCase("Cosmic")) {
						
	                   


                       
					}
				}

			}
		}
	}
}
