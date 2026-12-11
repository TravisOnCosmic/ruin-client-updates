package client.ashido.impl.modules.world;


import java.util.List;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.utilities.Timer;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.client.gui.ChatLine;

public class AutoPlay extends BaseModule {
	  public static double delay = 1700.0;
	    private static boolean y0te = false;
	    private static String tempMsg;
	    private static Timer clapTimer;
		
		public AutoPlay() {
			setType(Type.WORLD);
			clapTimer = new Timer();
		}
	       

	    @EventImpl
	    public void onTick(PlayerTickEvent e) {
	        List messages = mc.ingameGUI.getChatGUI().getChatLines().subList(0, 4);
	        String text = String.valueOf(((ChatLine)messages.get(0)).getChatComponent().getUnformattedText()).replaceAll("§[a-z1-9]", "");
	        if (text.contains("You died!")) {
	        	this.mc.thePlayer.sendChatMessage("/play solo_insane");
	        } else if (text.contains("You won!")) {
	        	this.mc.thePlayer.sendChatMessage("/play solo_insane");
	        	
	        	
	            y0te = true;
	            tempMsg = text;
	        } else if (!y0te) {
	            clapTimer.reset();
	        }
	        if (y0te && clapTimer.delay(delay)) {
	            this.mc.thePlayer.sendChatMessage(tempMsg.split(" ")[4]);
	            y0te = false;
	        }
	    }
	    

}
