package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.base.utilities.PlayerUtils;
import client.ashido.base.value.types.ModeValue;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import client.ashido.impl.modules.combat.KillAura;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;

public class NoSlow extends BaseModule
{
    private byte tick;
    private double moveSpeed;
    private double lastDist;
    private int timer;
    private boolean tern;
    public static double boost;
    public static ModeValue mode = new ModeValue("Mode", new String[] { "Cosmic", "Hypixel" }, "Cosmic");
    
    public NoSlow() {
		setType(Type.MOVEMENT);
		setEnabled(true);
    }
    
    @Override
    public void onEnable() {
        tick = 1;
        mc.timer.timerSpeed = 1.0f;
        super.onEnable();
    }
    public boolean isEnabled() {
		return enabled;
	}
    
    @Override
    public void onDisable() {
        super.onDisable();
        mc.timer.timerSpeed = 1.0f;
    }
    
    
    @EventImpl
    public void preTick(final PlayerTickEvent event) {
    	switch (mode.getMode()) {
		case "Hypixel":
			cosmic(event);
			break;
		case "Cosmic":
			cosmic(event);
			break;
    	}
    	}
    
    
    
    // Cosmic
    	void cosmic(PlayerTickEvent event)  {
    	     if (event.isPre()) {
    	    	 setSuffix(mode.getMode());
    	    	 if (mc.thePlayer.isBlocking() && mc.thePlayer.inventory.getCurrentItem().getItem() instanceof ItemSword) {
    	    	           mc.thePlayer.sendQueue.addToSendQueue(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, new BlockPos(-1, -1, -1), EnumFacing.fromAngle(-1.0)));
    	    	        }

    	    	          if (event.isPost()) {
    	    	 if (mc.thePlayer.isBlocking() && mc.thePlayer.inventory.getCurrentItem().getItem() instanceof ItemSword) {
    	    	            mc.thePlayer.sendQueue.addToSendQueue(new C08PacketPlayerBlockPlacement(mc.thePlayer.inventory.getCurrentItem()));
    	    	            mc.thePlayer.sendQueue.addToSendQueue(new C08PacketPlayerBlockPlacement(new BlockPos(-1, -1, -1), 255, mc.thePlayer.getHeldItem(), 1, 1, 1));
    	}
    	}
    	}
    	}
    	
    	
    	
    	
    	
    	// Hypixel
    	void hypixel(PlayerTickEvent event) { 
    	
    		setSuffix(mode.getMode());
    		if (mc.thePlayer.isBlocking() && mc.thePlayer.inventory.getCurrentItem().getItem() instanceof ItemSword) {
				if (event.isPre()) {
					mc.getNetHandler().addToSendQueueSilent(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
				} else {
					mc.getNetHandler().addToSendQueueSilent(new C08PacketPlayerBlockPlacement(mc.thePlayer.getCurrentEquippedItem()));
				}
			}
		}
    	
    	 
    	 


private boolean isBlocking() {
 return PlayerUtils.isHoldingSword() && NoSlow.mc.thePlayer.isBlocking();
}
}
