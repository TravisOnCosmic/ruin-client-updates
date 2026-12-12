package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.base.utilities.RandomUtils;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

public class WaterSpeed extends BaseModule 
{
	private double moveSpeed;
	private double lastDist;
	private boolean Sped;
	private int stage;
	
	public WaterSpeed() {
		setType(Type.MOVEMENT);
	}
	
	@Override
    public void onDisable() {
        super.onDisable();
        if (mc.theWorld != null) {
        mc.timer.timerSpeed = 1.0f;
        lastDist = 0;
        stage = 4;
        }
    }

	@Override
    public void onEnable() {
        super.onEnable();
        if (mc.thePlayer != null) {
        moveSpeed = mc.thePlayer.getMoveSpeed();
        lastDist = 0;
        stage = 4;
        }
    }
	
	@EventImpl
	public void onUpdate(PlayerTickEvent e) {
		if (e.isPre()) {
			//e.setPosY(e.getPosY() + 1E-5 + (mc.thePlayer.ticksExisted % 2 == 0 ? RandomUtils.nextDouble(1E-10, 1E-5) : -RandomUtils.nextDouble(1E-10, 1E-5)));
	        double xDist = mc.thePlayer.posX - mc.thePlayer.prevPosX;
            double zDist = mc.thePlayer.posZ - mc.thePlayer.prevPosZ;
            lastDist = Math.sqrt(xDist * xDist + zDist * zDist);
            setSuffix("");
            if (mc.thePlayer.onGround && mc.thePlayer.isMoving()) {
            	
               // mc.thePlayer.motionY = .2f;
               // e.setPosY(e.getPosY() + 1E-5 + (mc.thePlayer.ticksExisted % 2 == 0 ? RandomUtils.nextDouble(1E-10, 1E-5) : -RandomUtils.nextDouble(1E-10, 1E-5)));
            }
		}
	}
	
    @EventImpl
    public void moveEntity(MoveEvent event) {
    	if (mc.thePlayer.isInWater() || mc.thePlayer.isInLava())
    	MoveUtils.setMoveSpeed(.6);
    }
}
