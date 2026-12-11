package client.ashido.impl.modules.disablers;
import net.minecraft.network.play.client.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.MathUtils1;
import client.ashido.base.utilities.Timer;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.EventPacket;
import client.ashido.impl.events.SendPacketEvent;
import net.minecraft.network.*;


public class PingSpoof extends BaseModule
{
    private Timer pingTimer;
    private List<C00PacketKeepAlive> c00Packets;
    public static double ping;
    public static SliderValue delay = new SliderValue("Ping", 305f, 0, 400, 1f);
    	
    
    private Timer timer = new Timer();
    private List<Packet> packetList = new CopyOnWriteArrayList<Packet>();
    private String WAIT = "WAIT";

    public PingSpoof() {
    	setType(Type.EXPLOIT);
    	addValue(delay);
    }
@EventImpl
    public void onUpdate(EventPacket Event) {
		if (Event instanceof EventPacket) {
			final EventPacket ep = (EventPacket) Event;
			
			if (ep.getPacket() instanceof C00PacketKeepAlive) {
				Event.setCancelled(true);
				
				delay.getValue(); {
					Thread spoof = new Thread(new Runnable() {
						@Override
						public void run() {
							try {
								Thread.sleep((long) delay.getValue());
							} catch (InterruptedException e) {
								e.printStackTrace();
							}
							if (mc.thePlayer != null) {
								mc.thePlayer.sendQueue.addToSendQueue(ep.getPacket());
							}
						}
					});
					spoof.start();
				}
			}
		}
	}
}