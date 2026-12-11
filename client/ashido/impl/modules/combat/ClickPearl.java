package client.ashido.impl.modules.combat;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.ItemUtils;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.block.BlockAir;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.client.C09PacketHeldItemChange;

public class ClickPearl extends BaseModule 
{
    private int delay;
    private int oldSlot;
    
	public ClickPearl() {
		setType(Type.COMBAT);
	}
	
	@EventImpl
	public void onUpdate(PlayerTickEvent e) {
		if (e.isPre()) {
	        if (mc.thePlayer.inventory.getCurrentItem().getItem() instanceof ItemSword && mc.gameSettings.keyBindUseItem.pressed && ItemUtils.findHotbarItem(368, 1) != -1 && mc.theWorld.getBlockState(mc.objectMouseOver.getBlockPos()).getBlock() instanceof BlockAir) {
	            mc.gameSettings.keyBindUseItem.pressed = false;
	            this.oldSlot = mc.thePlayer.inventory.currentItem;
	            mc.thePlayer.sendQueue.addToSendQueue(new C09PacketHeldItemChange(ItemUtils.findHotbarItem(368, 1)));
	            mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, mc.thePlayer.inventory.getCurrentItem());
	            mc.thePlayer.sendQueue.addToSendQueue(new C09PacketHeldItemChange(oldSlot));
	        }
		}
	}
	
}
