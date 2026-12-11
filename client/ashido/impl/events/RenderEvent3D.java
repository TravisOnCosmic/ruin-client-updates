package client.ashido.impl.events;


import client.ashido.base.event.BaseEvent;
import net.minecraft.client.gui.ScaledResolution;

public class RenderEvent3D extends BaseEvent {
	
	
	public final ScaledResolution scaledResolution;
	
	public RenderEvent3D(ScaledResolution scaledResolution, float ticks) {
		this.partialTicks = ticks;
		this.scaledResolution = scaledResolution;
	}
	
	float partialTicks;
	
	public float getTicks() {
		return this.partialTicks;
	}

	public float getPartialTicks() {
	    return this.partialTicks;
	  }

}
