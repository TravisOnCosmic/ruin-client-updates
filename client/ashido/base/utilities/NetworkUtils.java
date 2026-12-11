package client.ashido.base.utilities;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.Packet;

public class NetworkUtils 
{
	private static Minecraft mc = Minecraft.getMinecraft();
	
    public static void sendPacket(final Packet packet) {
        mc.getNetHandler().addToSendQueue(packet);
    }
    
	public static int getPing(EntityLivingBase e) {
		if (e instanceof EntityOtherPlayerMP) {
			try {
				return mc.thePlayer.sendQueue.getPlayerInfo(e.getUniqueID()).getResponseTime();
			} catch (Exception var3) {
				return 5;
			}
		} else {
			return 5;
		}
	}
}
