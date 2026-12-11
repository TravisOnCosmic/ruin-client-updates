package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;

public class MouseEvent extends BaseEvent
{
    public int button;
    
    public MouseEvent(int button)
    {
    		this.button = button;
    }
}
