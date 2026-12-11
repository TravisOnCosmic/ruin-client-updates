package client.ashido.impl.events;

import client.ashido.base.event.BaseEvent;

public class PlayerTickEvent extends BaseEvent
{
	private boolean groundState, sprintState, sneakState;
	private float yaw, pitch;
	private double posX, posY, posZ;
	private byte state;
	
	public PlayerTickEvent(double posX, double posY, double posZ, float yaw, float pitch, boolean onGround, boolean sprinting, boolean sneaking)
	{
		//TODO Wrap with EntityData
		state = 0;
		this.posX = posX;
		this.posY = posY;
		this.posZ = posZ;
		
		this.yaw = yaw;
		this.pitch = pitch;
		
		groundState = onGround;
		sprintState = sprinting;
		sneakState = sneaking;
	}
	
	public PlayerTickEvent()
	{
		state = 1;
	}

	public boolean isPre()
	{
		return state == 0;
	}
	
	public boolean isPost()
	{
		return state == 1;
	}
	
	public boolean onGround() {
		return groundState;
	}

	public PlayerTickEvent setGroundState(boolean groundState) {
		this.groundState = groundState;
		return this;
	}

	public boolean isSprinting() {
		return sprintState;
	}
	public PlayerTickEvent offsetY(double offsetY) {
        this.posY = posY+offsetY;
        return this;
    }

	public PlayerTickEvent setSprinting(boolean sprintState) {
		this.sprintState = sprintState;
		return this;
	}

	public boolean isSneaking() {
		return sneakState;
	}

	public PlayerTickEvent setSneaking(boolean sneakState) {
		this.sneakState = sneakState;
		return this;
	}

	public float getYaw() {
		return yaw;
	}

	public PlayerTickEvent setYaw(float yaw) {
		this.yaw = yaw;
		return this;
	}

	public float getPitch() {
		return pitch;
	}

	public PlayerTickEvent setPitch(float pitch) {
		this.pitch = pitch;
		return this;
	}

	public double getPosX() {
		return posX;
	}

	public PlayerTickEvent setPosX(double posX) {
		this.posX = posX;
		return this;
	}

	public double getPosY() {
		return posY;
	}

	public PlayerTickEvent setPosY(double posY) {
		this.posY = posY;
		return this;
	}

	public double getPosZ() {
		return posZ;
	}

	public PlayerTickEvent setPosZ(double posZ) {
		this.posZ = posZ;
		return this;
	}
	
}
