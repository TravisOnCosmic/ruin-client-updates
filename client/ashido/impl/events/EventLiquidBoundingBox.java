package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;

public class EventLiquidBoundingBox extends BaseEvent
{
    private float height;
    
    public EventLiquidBoundingBox(final float height) {
        this.setHeight(height);
    }
    
    public float getHeight() {
        return this.height;
    }
    
    public void setHeight(final float height) {
        this.height = height;
    }
}
