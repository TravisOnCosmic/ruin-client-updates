package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.network.play.client.C0CPacketInput;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

public class LongJump extends BaseModule
{
    private byte tick;
    private double moveSpeed;
    private double lastDist;
    private int timer;
    private boolean tern;
    public static double boost;
    
    public LongJump() {
		setType(Type.MOVEMENT);
    }
    
    @Override
    public void onEnable() {
        tick = 1;
        mc.timer.timerSpeed = 1.0f;
        super.onEnable();
    }
    
    @Override
    public void onDisable() {
        super.onDisable();
        mc.timer.timerSpeed = 1.0f;
    }
    
    private double getBaseMoveSpeed() {
        double baseSpeed = mc.thePlayer.capabilities.getWalkSpeed() * 2.873;
        if (mc.thePlayer.isPotionActive(Potion.moveSlowdown)) {
            baseSpeed /= 1.0 + 0.2 * (mc.thePlayer.getActivePotionEffect(Potion.moveSlowdown).getAmplifier() + 1);
        }
        if (mc.thePlayer.isPotionActive(Potion.moveSpeed)) {
            baseSpeed *= 1.0 + 0.2 * (mc.thePlayer.getActivePotionEffect(Potion.moveSpeed).getAmplifier() + 1);
        }
        return baseSpeed;
    }
    
    @EventImpl
    public void preTick(final PlayerTickEvent event) {
        final boolean y0te = mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer, mc.thePlayer.boundingBox.offset(mc.thePlayer.motionX, mc.thePlayer.motionY, mc.thePlayer.motionZ)).size() > 0;
        if (event.isPre()) {
        	//mc.thePlayer.sendQueue.addToSendQueue(new C0CPacketInput());
            lastDist = Math.hypot(mc.thePlayer.posX - mc.thePlayer.prevPosX, mc.thePlayer.posZ - mc.thePlayer.prevPosZ);
            if (mc.thePlayer.onGround && !mc.thePlayer.isInWater() && MoveUtils.isMoving(mc.thePlayer) && y0te) {
            	 event.setPosY(event.getPosY() + 1.0E-9);
            	
                tick = 0;
            }
        }
        else if (event.isPost() && mc.thePlayer.onGround && !mc.thePlayer.isInWater() && MoveUtils.isMoving(mc.thePlayer) && y0te) {
            mc.timer.timerSpeed = 1.0f;
            mc.thePlayer.jump();
            tick = 1;
        }
    }
    
    @EventImpl
    public void onMove(final MoveEvent event) {
    	 this.moveSpeed = this.getBaseMoveSpeed();
         if (mc.thePlayer.isMoving()) {
        	 if (this.tick == 1) {
                 this.moveSpeed *= 1.2;
              } else if (this.tick == 2) {
                 this.moveSpeed = 1.3 * (this.lastDist - 0.66 * (this.lastDist - this.getBaseMoveSpeed()));
              } else if (this.tick == 3) {
                 this.moveSpeed *= 1.6;
              } else if (this.tick > 3) {
                 this.moveSpeed *= 1.7;
              }

             if (this.tick >= this.getEndTick()) {
                 if (this.mc.thePlayer.onGround || this.mc.thePlayer.isCollidedVertically) {
                     this.tick = 0;
                 }
                 this.moveSpeed = 0.95 * (this.lastDist - this.lastDist / 159.0);
             }
         } else {
             this.tick = 0;
         }
         if (this.mc.thePlayer.motionY < 0.1 && this.mc.thePlayer.motionY > -0.25 && (double)this.mc.thePlayer.fallDistance < 0.1 && !this.mc.thePlayer.isInWater()) {
        	 mc.timer.timerSpeed = 1.2f;
             this.mc.thePlayer.motionY -= 0.07;
         }
        MoveUtils.setMoveSpeed((double)((float)this.moveSpeed), (MoveEvent)event);
         this.tick = (byte)(this.tick + 1);
     }

    @EventImpl
    public void onReceivePacket(final PacketEvent e) {
        if (e.packet instanceof S12PacketEntityVelocity) {
            e.setCancelled(true);
        }
    }
    
    private byte getEndTick() {
        for (final PotionEffect effect : mc.thePlayer.getActivePotionEffects()) {
            final Potion potion = Potion.potionTypes[effect.getPotionID()];
            if (potion == Potion.jump) {
                switch (effect.getAmplifier()) {
                    case 0: {
                        return 6;
                    }
                    case 1: {
                        return 8;
                    }
                    case 2: {
                        return 11;
                    }
                    case 3: {
                        return 13;
                    }
                    case 4: {
                        return 15;
                    }
                    case 5: {
                        return 16;
                    }
                    case 6: {
                        return 19;
                    }
                    case 7: {
                        return 21;
                    }
                    default: {
                        continue;
                    }
                }
            }
        }
        return 6;
    }
    
    public float getDirection() {
        float var1 = mc.thePlayer.rotationYaw;
        if (mc.thePlayer.moveForward < 0.0f) {
            var1 += 180.0f;
        }
        float forward = 1.0f;
        if (mc.thePlayer.moveForward < 0.0f) {
            forward = -0.5f;
        }
        else if (mc.thePlayer.moveForward > 0.0f) {
            forward = 0.5f;
        }
        else {
            forward = 1.0f;
        }
        if (mc.thePlayer.moveStrafing > 0.0f) {
            var1 -= 90.0f * forward;
        }
        if (mc.thePlayer.moveStrafing < 0.0f) {
            var1 += 90.0f * forward;
        }
        var1 *= 0.017453292f;
        return var1;
    }
}