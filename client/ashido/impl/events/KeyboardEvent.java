package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;

public class KeyboardEvent extends BaseEvent 
{
    public int key;
    
    public KeyboardEvent(int key)
    {
    		this.key = key;
    }
}
