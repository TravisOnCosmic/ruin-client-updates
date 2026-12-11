package client.ashido.base.event;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

import client.ashido.base.utilities.reflection.MethodData;

public abstract class BaseEvent {

    private boolean cancelled;

    public boolean isCancelled() {
        return cancelled;
    }
    public void fire() {
        this.cancelled = false;
        fire();
    }

    public void setCancelled(boolean state) {
        cancelled = state;
    }

    public void call() {
        List<MethodData> dataList = EventProcessor.REGISTRY_MAP.get(this.getClass());
        if (dataList != null) {
        		for (final MethodData data : dataList) 
        		{
        			try {
        	            data.getTarget().invoke(data.getSource(), this);
        	        } catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {}
        		}
        }
    }
}
