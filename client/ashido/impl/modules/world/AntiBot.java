package client.ashido.impl.modules.world;

import java.util.ArrayList;
import java.util.List;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.utilities.WorldUtils;
import client.ashido.base.value.types.ModeValue;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.server.S0CPacketSpawnPlayer;
import net.minecraft.network.play.server.S0EPacketSpawnObject;
import net.minecraft.potion.PotionEffect;

public class AntiBot extends BaseModule {
	
	public static ModeValue mode = new ModeValue("Mode", new String[] {"Hypixel"}, "Hypixel");
	
	public AntiBot() {
		setType(Type.WORLD);
	}
	
	@EventImpl
	public void preTick(PlayerTickEvent event) {
		if (event.isPre()) {
			setSuffix("WacthDog");
		}
	}
	
	@EventImpl
	public void onPacket(PacketEvent e) {
		if (e.getPacket() instanceof S0CPacketSpawnPlayer) {
			   final List<EntityPlayer> playerEntities = AntiBot.mc.theWorld.playerEntities;
               for (int i = 0, playerEntitiesSize = playerEntities.size(); i < playerEntitiesSize; ++i) {
                   final EntityPlayer player = playerEntities.get(i);
                   if ((player.getName().startsWith("§") && player.getName().contains("§c")) || (this.isEntityBot(player) && !player.getDisplayName().getFormattedText().contains("NPC"))) {
                       AntiBot.mc.theWorld.removeEntity(player);
			}
		}
		}
		}
	

		 private boolean isEntityBot(final Entity entity) {
		        final double distance = entity.getDistanceSqToEntity(AntiBot.mc.thePlayer);
		        return entity instanceof EntityPlayer && AntiBot.mc.getCurrentServerData() != null && ((AntiBot.mc.getCurrentServerData().serverIP.toLowerCase().contains("hypixel") && entity.getDisplayName().getFormattedText().startsWith("\u0e22\u0e07")) || (!this.isOnTab(entity) && AntiBot.mc.thePlayer.ticksExisted > 100));
		    }
	
		    
		    private boolean isOnTab(final Entity entity) {
		        for (final NetworkPlayerInfo info : AntiBot.mc.getNetHandler().getPlayerInfoMap()) {
		            if (info.getGameProfile().getName().equals(entity.getName())) {
		            	return true;
		            }
		        }
		        return false;
		    }
		    
	}


	

