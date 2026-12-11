package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;

public class MoveEvent extends BaseEvent
{
	public double motionX;
	public double motionY;
	public double motionZ;
	public double x;
    public double y;
    public double z;
    public static double motionY1;
    public double posX;
    private double lastPosX;
    public double posY;
    private double lastPosY;
    public double posZ;
    private double lastPosZ;
    private float yaw;
    private float lastYaw;
    private float pitch;
    private float lastPitch;
    private boolean onGround;
	private byte state;

	public MoveEvent(final double x, final double y, final double z) {
		this.motionX = x;
		this.motionY = y;
		this.motionZ = z;
		
		this.x = x;
	    this.y = y;
	    this.z = z;
	}
	
	public double getMotionX() {
		return motionX;
	}

	public MoveEvent setMotionX(double motionX) {
		this.motionX = motionX;
		return this;
	}
	public boolean isPre()
	{
		return state == 0;
	}
	public static void setMotionY1(final double d) {
        motionY1 = d;
    }
	public boolean isPost()
	{
		return state == 1;
	}
	public double getMotionY() {
		return motionY;
	}

	public MoveEvent setMotionY(double motionY) {
		this.motionY = motionY;
		return this;
	}

	public double getMotionZ() {
		return motionZ;
	}

	public MoveEvent setMotionZ(double motionZ) {
		this.motionZ = motionZ;
		return this;
	}
    public float getYaw() {
        return this.yaw;
    }
    
    public void setYaw(final float yaw) {
        this.yaw = yaw;
    }
    
    public float getLastYaw() {
        return this.lastYaw;
    }
    
    public void setLastYaw(final float lastYaw) {
        this.lastYaw = lastYaw;
    }
    
    public float getPitch() {
        return this.pitch;
    }
    
    public void setPitch(final float pitch) {
        this.pitch = pitch;
    }
    
    public float getLastPitch() {
        return this.lastPitch;
    }
    
    public void setLastPitch(final float lastPitch) {
        this.lastPitch = lastPitch;
    }
    

}
