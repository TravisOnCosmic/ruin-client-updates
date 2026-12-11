package client.ashido.base.utilities;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

import com.google.common.collect.Lists;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;

public class WorldUtils 
{
	private static Minecraft mc = Minecraft.getMinecraft();
	
	public static List<EntityPlayer> getPlayerList() 
	{
		return GuiPlayerTabOverlay.field_175252_a.sortedCopy(mc.thePlayer.sendQueue.getPlayerInfoMap())
				.stream()
				.map((info) -> mc.theWorld.getPlayerEntityByName(info.getGameProfile().getName()))
				.collect(Collectors.toCollection(() -> new ArrayList<EntityPlayer>()));
	}
	
	public static List<String> getPlayerNames() 
	{
		return (mc.theWorld != null && !mc.isSingleplayer()) ? Lists.newArrayList(MinecraftServer.getServer().getAllUsernames()) : Lists.newArrayList();
	}
	
	public static EntityPlayer getPlayer(String name) {
		return mc.theWorld.playerEntities.parallelStream()
				.filter(player -> player.getName().equalsIgnoreCase(name))
				.findFirst().get();
	}
}
