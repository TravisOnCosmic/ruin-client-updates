package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.ColorUtils;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.base.utilities.RandomUtils;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.base.utilities.Thomaz.MovementUtil;
import client.ashido.base.value.BaseValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import client.ashido.impl.modules.render.HUD;
import net.minecraft.client.Minecraft;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.network.play.server.S2FPacketSetSlot;

public class Fly
extends BaseModule {
    public static SliderValue shakeAmount = new SliderValue("Shake Amount", 0.2f, 0.0f, 8.0f, 0.1f);
    public static SliderValue BoostTimer = new SliderValue("Boost Timer", 1.0f, 0.3f, 7.0f, 0.1f);
    public static SliderValue BoostSpeed = new SliderValue("Boost Speed", 1.0f, 0.0f, 20.0f, 0.1f);
    public static SliderValue Speed = new SliderValue("Speed", 1.0f, 0.0f, 20.0f, 0.1f);
    public static OptionValue toggle = new OptionValue("Flag Toggle", true);
    public static SliderValue Timer = new SliderValue("Timer", 1.0f, 0.3f, 7.0f, 0.1f);
    public static boolean notification;
	public static boolean warning;
    public Fly() {
        this.setName("flight");
        this.setSuffix("mush");
        this.setType(BaseModule.Type.MOVEMENT);
      
    }

    public void onEnable() {
        super.onEnable();
    }

    public void onDisable() {
        super.onDisable();
        mc.timer.timerSpeed = 1.0f;
    }

    @EventImpl
    public void onMove(MoveEvent e) {
        int cfr_ignored_0 = mc.thePlayer.ticksExisted % 25;
    	//MovementUtil.setSpeed(1.4);
        if (mc.thePlayer.capabilities.isFlying) {
        	//MovementUtil.setSpeed(1.4);
        }
        
        
        mc.thePlayer.cameraYaw = shakeAmount.getValue();
       
    }
@EventImpl
public void onPacket(PacketEvent e) {
	if (e.isIncoming()) {
		if (e.packet instanceof S08PacketPlayerPosLook) {
			HUD.fnoti.reset();
			notification = true;
			S08PacketPlayerPosLook packet = (S08PacketPlayerPosLook) e.packet;
			
			toggle();
			
			} else {
			}
			if (e.packet instanceof S2FPacketSetSlot) {
				warning = true;
				HUD.fnotiwarn.reset();
			}else {
				
			}
		}
	}
    @EventImpl
    public void onUpdate(PlayerTickEvent e) {
        if (e.isPre()) {
        	
        	mc.timer.timerSpeed = 1f;
        	
        	  e.setPosY(e.getPosY() + 1E-5 + (mc.thePlayer.ticksExisted % 2 == 0 ? RandomUtils.nextDouble(1E-10, 1E-5) : -RandomUtils.nextDouble(1E-10, 1E-5)));
              mc.thePlayer.motionY = 0;
        if (mc.gameSettings.keyBindJump.isKeyDown()) {
      	  mc.thePlayer.motionY = .8f;
        }
            	  
              }if (mc.gameSettings.keyBindSneak.isKeyDown()) {
            	  mc.thePlayer.motionY = -.8f;
              }
                }
            }
