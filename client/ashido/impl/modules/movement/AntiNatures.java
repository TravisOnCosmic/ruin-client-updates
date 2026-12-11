package client.ashido.impl.modules.movement;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import client.ashido.base.Client;
import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.MathUtils;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.base.utilities.MovementUtils;
import client.ashido.base.utilities.Timer;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PlayerTickEvent;
import client.ashido.impl.waypoint.WaypointManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;

public class AntiNatures extends BaseModule {
	private double moveSpeed;
	private double lastDist;
	private boolean Sped;
	private int stage;
	private int timer;
	private boolean skrt;
	Timer pTimer;
	private byte tick;
	private String lastMessage = "";

	private static final Pattern COORD_PATTERN =
	        Pattern.compile("([A-Za-z0-9_]+)'s.*?(-?\\d+)x\\s+(-?\\d+)y\\s+(-?\\d+)z");
	public AntiNatures() {
		setType(Type.MOVEMENT);
	}

	@Override
	public void onEnable() {
		super.onEnable();
	}

	@Override
	public void onDisable() {
		  if (mc.theWorld != null) {
		mc.timer.timerSpeed = 1.0f;
		  }
		super.onDisable();
	}

	@EventImpl
	public void onGameTick(GameTickEvent e) {

	    List messages = mc.ingameGUI.getChatGUI().getChatLines().subList(0, 4);

	    String text = ((ChatLine) messages.get(0))
	            .getChatComponent()
	            .getUnformattedText();

	    if (text.equals(lastMessage))
	        return;

	    lastMessage = text;

	    Matcher matcher = COORD_PATTERN.matcher(text);

	    if (matcher.find()) {

	        String player = matcher.group(1);

	        int x = Integer.parseInt(matcher.group(2));
	        int y = Integer.parseInt(matcher.group(3));
	        int z = Integer.parseInt(matcher.group(4));

	        WaypointManager.add(player, x, y, z);

	        Client.print(
	                "Added waypoint for "
	                        + player
	                        + " at "
	                        + x
	                        + ", "
	                        + y
	                        + ", "
	                        + z
	        );
	    }

	    if (text.contains("WRATH")) {

	        mc.thePlayer.removePotionEffect(Potion.jump.id);
	        mc.thePlayer.sendChatMessage("/bless");
	    }
	}

	   

	   
	@EventImpl
	public void onUpdate(PlayerTickEvent e) {
		if (e.isPre()) {
			   List messages = mc.ingameGUI.getChatGUI().getChatLines().subList(0, 4);
		        String text = String.valueOf(((ChatLine)messages.get(0)).getChatComponent().getUnformattedText()).replaceAll("§[a-z1-9]", "");
				if (mc.thePlayer.isMoving() && mc.thePlayer.onGround && text.contains("Nature's Wrath")) {
					mc.thePlayer.removePotionEffect(Potion.jump.id);
					mc.thePlayer.removePotionEffect(Potion.moveSlowdown.id);
				}
		}
	}
}