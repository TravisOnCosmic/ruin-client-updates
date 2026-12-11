package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;
import net.minecraft.network.Packet;

public class SendPacketEvent extends BaseEvent
	{
	    public Packet packet;
	    
	    public SendPacketEvent(final Packet packet) {
	        this.packet = null;
	        this.setPacket(packet);
	    }
	    
	    public Packet getPacket() {
	        return this.packet;
	    }
	    
	    public void setPacket(final Packet packet) {
	        this.packet = packet;
	    }
	}


