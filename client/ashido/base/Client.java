package client.ashido.base;

import client.ashido.base.render.GlintSettings;
import client.ashido.base.render.ui.cosmic.CosmicExtras;
import client.ashido.base.presence.PresenceService;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import org.lwjgl.input.Mouse;

import client.ashido.base.altening.auth.service.ServiceSwitcher;
import client.ashido.base.command.CommandManager;
import client.ashido.base.event.EventImpl;
import client.ashido.base.event.EventProcessor;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.render.notifications.NotificationManager;
import client.ashido.base.target.Targets;
import client.ashido.base.utilities.ColorUtils;
import client.ashido.base.utilities.FileUtils;
import client.ashido.base.utilities.KeyboardUtils;
import client.ashido.base.utilities.Timer;
import client.ashido.base.utilities.RuinFonts;
import client.ashido.base.value.ValueManager;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.JoinGameEvent;
import client.ashido.impl.events.KeyboardEvent;
import client.ashido.impl.events.MouseEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.RenderEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.network.play.server.S00PacketKeepAlive;

public class Client {
	public static Client INSTANCE = new Client();
	public static final String NAME = "Ruin";
	public static final int BUILD = 1;
	public static String prefix = ".";
	public static List<String> logger = new LinkedList<String>();
	private static final String LOG_PREFIX = "[Ruin Cosmic]";
	public String APIKey = "";
	public ServiceSwitcher serviceSwitcher;
	public static String[] proxy = null;
	public static final String headerNoBrackets = "�c�l Xa�r�8tz �7";
	public String theAltening = "";
	
	public static void initialize()
	{
		FileUtils.createDirectory("", NAME);
        GlintSettings.load(new File(Minecraft.getMinecraft().mcDataDir, NAME));
        RuinFonts.load();
		ModuleManager.init();
		CosmicExtras.initialize();
		PresenceService.enable();
		ValueManager.init();
		Targets.init();
		CommandManager.init();
		EventProcessor.register(ClientEventThread.INSTANCE);
		/*
		Thread throd = new Thread(new Runnable() {

			@Override
			public void run() {
				if (Minecraft.getMinecraft().theWorld != null) {
					
				}
			}
			
		});
		throd.start();
		*/
	}
	
	public static synchronized void print(String out) {
		String log = LOG_PREFIX + ": " + out;
		while (logger.size() >= 1000) logger.remove(0);
		logger.add(log);
		System.out.println(log);
	}
	
	public static final class ClientEventThread {
		private static final ClientEventThread INSTANCE = new ClientEventThread();
		private long clientPing, time;
		private List<Long> pingList = new ArrayList<>();
		private Timer clientTimer = new Timer();
		private Timer fpsTimer = new Timer();
		private long lastPresenceCheck;

		private ClientEventThread() {
			clientTimer.reset();
		}
		
		public static final ClientEventThread getInstance() {
			return INSTANCE;
		}
		
		@EventImpl(0)
		public void onGameTick(GameTickEvent e) {
			long now = System.currentTimeMillis();
			if (now - lastPresenceCheck >= 1000L) {
				lastPresenceCheck = now;
				PresenceService.tick(Minecraft.getMinecraft());
			}
			if (clientTimer.delay(120000)) {
				clientTimer.reset();
				ModuleManager.saveAsync();
			}
		}

		@EventImpl(0)
		public void onServerJoin(JoinGameEvent e) {
			PresenceService.onServerJoin(Minecraft.getMinecraft());
		}
		
		@EventImpl(0)
		public void onPacket(PacketEvent e) {
			if (e.isIncoming() && Minecraft.getMinecraft().theWorld != null && e.getPacket() instanceof S00PacketKeepAlive) 
			{
				if (pingList.size() >= 5) 
				{
					long ping = 0;
					
					for (long pp : pingList)
						ping += pp;
					
					ping = ping / pingList.size();
					clientPing = ping;
					pingList.clear();
				} else {
					long yeye = (getClientTime() - time) - 2005;
					if (yeye > 0)
						pingList.add(yeye);
				}
			}
			
			if (e.isOutgoing()) {
				if (e.getPacket() instanceof C00PacketKeepAlive)
					time = getClientTime();
			}
		}
		
		@EventImpl(4)
		public void onOverlayRender(RenderEvent.IngameOverlayEvent e) {
			if (e.isPost()) {
				NotificationManager.render();
			}
		}
		
		@EventImpl(0)
		public void onWorldRender(RenderEvent.RenderWorldEvent e) {
		}
		
		@EventImpl(0)
		public void onKey(KeyboardEvent e) {
            if (e.key <= 0 || Minecraft.getMinecraft().currentScreen != null) return;
            for (BaseModule mod : ModuleManager.getModules()) {
                String bind = mod.getBind();
                if (bind == null || bind.isEmpty() || "NONE".equalsIgnoreCase(bind)) continue;
                if (KeyboardUtils.stringToKeycode(bind.toUpperCase()) != e.key) continue;
                activateBoundModule(mod);
            }
		}

		private void activateBoundModule(BaseModule mod) {
			if (mod instanceof client.ashido.impl.modules.combat.ThrowPot) {
				((client.ashido.impl.modules.combat.ThrowPot)mod).onThrowKey();
			} else if (mod instanceof client.ashido.impl.modules.player.PingAllies) {
				((client.ashido.impl.modules.player.PingAllies)mod).onPingKey();
			} else {
				mod.toggle();
			}
		}
		
		@EventImpl(0)
		public void onMouse(MouseEvent e) {
			if (e.button == 3 || e.button == 4) {
				if (!Mouse.getEventButtonState() || Minecraft.getMinecraft().currentScreen != null) return;
				for (BaseModule mod : ModuleManager.getModules()) {
					if (KeyboardUtils.matchesMouseButton(mod.getBind(), e.button)) activateBoundModule(mod);
				}
				return;
			}
			// Event is fired for both press and release (and for wheel events).
			// Button 2 is the middle mouse button in LWJGL.
			if (e.button != 2 || !Mouse.getEventButtonState()) return;
			Minecraft mc = Minecraft.getMinecraft();
			if (mc.theWorld == null || mc.thePlayer == null || mc.currentScreen != null) return;
			MovingObjectPosition hit = mc.objectMouseOver;
			if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.ENTITY
					|| !(hit.entityHit instanceof EntityPlayer)) return;
			EntityPlayer player = (EntityPlayer) hit.entityHit;
			if (player == mc.thePlayer) return;
			String name = player.getName();
			if (Targets.isFriend(name)) {
				Targets.removeFriend(name);
				NotificationManager.friendChanged(name, false);
			} else {
				Targets.addFriend(name, name);
				NotificationManager.friendChanged(name, true);
			}
			Targets.save();
		}
		
		public long getPing() {
			return clientPing;
		}
		
		public static long getClientTime() {
			return System.nanoTime() / 1000000L;
		}
		
	}
}
