package client.ashido.base.utilities;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockPos;

public class BlockUtils 
{
	
	public static IBlockState getBlock(final float dY) {
		return Minecraft.getMinecraft().theWorld.getBlockState(new BlockPos(Minecraft.getMinecraft().thePlayer.posX,
				Minecraft.getMinecraft().thePlayer.posY + dY, Minecraft.getMinecraft().thePlayer.posZ));
	}

	public static IBlockState getBlockInfront(final float dist) {
		double yaw = (double) Minecraft.getMinecraft().thePlayer.rotationYaw;
		yaw = Math.toRadians(yaw);
		final double dX = -Math.sin(yaw) * dist;
		final double dZ = Math.cos(yaw) * dist;
		return Minecraft.getMinecraft().theWorld
				.getBlockState(new BlockPos(Minecraft.getMinecraft().thePlayer.posX + dX,
						Minecraft.getMinecraft().thePlayer.posY, Minecraft.getMinecraft().thePlayer.posZ + dZ));
	}
}
