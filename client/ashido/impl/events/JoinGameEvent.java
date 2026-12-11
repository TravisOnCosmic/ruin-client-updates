package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;
import net.minecraft.network.PacketBuffer;

public class JoinGameEvent extends BaseEvent {
	public String channel;
	public PacketBuffer buffer;
	
	public JoinGameEvent(String brand, PacketBuffer modNameBuffer) {
		this.channel = brand;
		this.buffer = modNameBuffer;
	}
}
