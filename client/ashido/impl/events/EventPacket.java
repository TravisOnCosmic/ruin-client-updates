package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;
import net.minecraft.network.Packet;

public class EventPacket
extends BaseEvent {
    private Packet packet;
    private boolean outgoing;

    public void fire(Packet packet, boolean outgoing) {
        this.packet = packet;
        this.outgoing = outgoing;
        super.fire();
    }

    public Packet getPacket() {
        return this.packet;
    }

    public void setPacket(Packet packet) {
        this.packet = packet;
    }

    public boolean isOutgoing() {
        return this.outgoing;
    }

    public boolean isIncoming() {
        return !this.outgoing;
    }
}

