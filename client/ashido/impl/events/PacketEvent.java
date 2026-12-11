package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;
import client.ashido.base.utilities.StringUtils;
import net.minecraft.network.Packet;

public class PacketEvent extends BaseEvent 
{
	private byte state;
    public Packet packet;
    
    public PacketEvent(Packet packet, byte state) {
        this.packet = packet;
        this.state = state;
    }
    
    public Packet getPacket() {
        return this.packet;
    }
    
    public void setPacket(Packet packet) {
    	this.packet = packet;
    }
    
    public boolean isIncoming() {
    	return state == 0;
    }
    
    public boolean isOutgoing() {
    	return state == 1;
    }
   
}

