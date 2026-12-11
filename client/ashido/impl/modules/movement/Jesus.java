package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.base.utilities.RandomUtils;
import client.ashido.base.utilities.StringUtils;
import client.ashido.impl.events.BoundingBoxEvent;
import client.ashido.impl.events.EventLiquidBoundingBox;
import client.ashido.impl.events.EventSendPacket;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import client.ashido.impl.events.UpdateEvent;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.util.AxisAlignedBB;

public class Jesus extends BaseModule {
	 private int delay;
	    private boolean shouldCollide;
	    private boolean isJumping;
	    private boolean isSneaking;
	    private boolean changePacket;
	    public static boolean shouldOffsetPacket;
	    public Jesus() {
			setType(Type.MOVEMENT);
	    }

	@Override
	public void onEnable() {
        this.shouldCollide = true;
        super.onEnable();
	}
        @Override
        public void onDisable() {
        	  this.shouldCollide = false;
              this.delay = 0;
            super.onDisable();
          
        
	}
        @EventImpl
        private void onBoundingBox(BoundingBoxEvent event) {
            if (!MoveUtils.isInLiquid() && event.getBlock() instanceof BlockLiquid && this.mc.theWorld.getBlockState(event.getBlockPos()).getBlock() instanceof BlockLiquid && (Integer)this.mc.theWorld.getBlockState(event.getBlockPos()).getValue((IProperty)BlockLiquid.LEVEL) == 0 && this.shouldSetBoundingBox() && (double)(event.getBlockPos().getY() + 1) <= this.mc.thePlayer.boundingBox.minY) {
                event.setBoundingBox(new AxisAlignedBB((double)event.getBlockPos().getX(), (double)event.getBlockPos().getY(), (double)event.getBlockPos().getZ(), (double)(event.getBlockPos().getX() + 1), (double)(event.getBlockPos().getY() + 1), (double)(event.getBlockPos().getZ() + 1)));
            }
        }

        
        @EventImpl
        private void onUpdate(UpdateEvent e) {
            if (e.isPre()) {
                if (MoveUtils.isInLiquid() && this.mc.thePlayer.isInsideOfMaterial(Material.air) && !this.mc.thePlayer.isSneaking()) {
                    this.mc.thePlayer.motionY = 0.085;
                }
                if (!MoveUtils.isOnLiquid() || MoveUtils.isInLiquid() || !this.shouldSetBoundingBox()) {
                	shouldOffsetPacket = false;
                }
            }
        }
        private boolean shouldSetBoundingBox() {
            if (!this.mc.thePlayer.isSneaking() && this.mc.thePlayer.fallDistance < 4.0f) {
                return true;
            }
            return false;
        }


		@EventImpl
		    public void sendPacket(PacketEvent e) {
		if (e.getPacket() instanceof C03PacketPlayer && MoveUtils.isOnLiquid()) {
		        	 C03PacketPlayer packet = (C03PacketPlayer)e.getPacket();
		        	 boolean bl = Jesus.shouldOffsetPacket = !shouldOffsetPacket;
		        	 if (shouldOffsetPacket) {
		                 packet.y -= 1.0E-6;
		                // StringUtils.sendClientMessage("a");
		        	 }
		}

}
}