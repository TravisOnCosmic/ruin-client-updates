package client.ashido.impl.modules.combat;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.network.play.server.S27PacketExplosion;
import net.minecraft.util.MathHelper;

public class KBModifer extends BaseModule {
	private int messagesSent = 0;
	
	public KBModifer() {
		setType(Type.COMBAT);
		addValue(explosions);
		addValue(vertical);
		addValue(horizontal);
		setEnabled(true);
		addValue(NoHurtCam);
	}

	public static SliderValue vertical = new SliderValue("Vertical", 75, 0, 1200, 5);
	public static SliderValue horizontal = new SliderValue("Horizontal", 50, 0, 500, 5);
	public static OptionValue NoHurtCam = new OptionValue("NoHurtCam", true);
	public static OptionValue explosions = new OptionValue("Explosions", true);

	@EventImpl
	public void onGameTick(GameTickEvent e) {
		setSuffix("V: " + vertical.getValue() + ", H: " + horizontal.getValue());
	/*	if (mc.thePlayer == null || mc.theWorld == null)
	        return;

	   

	    mc.thePlayer.sendChatMessage(
	        ".cosmicemote force emote_default " + (++messagesSent)
	    );
	    mc.thePlayer.sendChatMessage(
		        ".cosmicemote force emote_default " + (++messagesSent)
		    );
	    mc.thePlayer.sendChatMessage(
		        ".cosmicemote force emote_default " + (++messagesSent)
		    );
	    mc.thePlayer.sendChatMessage(
		        ".cosmicemote force emote_default " + (++messagesSent)
		    );
	    mc.thePlayer.sendChatMessage(
		        ".cosmicemote force emote_default " + (++messagesSent)
		    );
	    mc.thePlayer.sendChatMessage(
		        ".cosmicemote force emote_default " + (++messagesSent)
		    );
	    mc.thePlayer.sendChatMessage(
		        ".cosmicemote force emote_default " + (++messagesSent)
		    );
	    mc.thePlayer.sendChatMessage(
		        ".cosmicemote force emote_default " + (++messagesSent)
		    );
	    mc.thePlayer.sendChatMessage(
		        ".cosmicemote preview emote_twerk " + (++messagesSent)
		    );
mc.thePlayer.swingItem();
mc.thePlayer.swingItem();
mc.thePlayer.swingItem();
mc.thePlayer.swingItem();
mc.thePlayer.swingItem();
mc.thePlayer.swingItem();
mc.thePlayer.swingItem(); */

	}

	@EventImpl
	public void onPacket(PacketEvent e) {
		if (e.isIncoming()) {
			boolean move = horizontal.getValue() != 0 || vertical.getValue() != 0;
			if (e.packet instanceof S12PacketEntityVelocity) {
				S12PacketEntityVelocity packet = (S12PacketEntityVelocity) e.packet;
				if (move) {
					boolean unmoveable = horizontal.getValue() == 0;
					packet.motionX = (int) (unmoveable ? mc.thePlayer.motionX : (packet.motionX * (horizontal.getValue() / 100.0D)));
					packet.motionY = (int) (packet.motionY * (vertical.getValue() / 100.0D));
					packet.motionZ = (int) (unmoveable ? mc.thePlayer.motionZ : (packet.motionZ * (horizontal.getValue() / 100.0D)));
				} else
					e.setCancelled(true);
			} else if (e.packet instanceof S27PacketExplosion && explosions.getValue()) {
				S27PacketExplosion exPacket = (S27PacketExplosion) e.packet;
				if (move) {
					boolean unmoveable = horizontal.getValue() == 0.0D;
					exPacket.posX = (int) (unmoveable ? mc.thePlayer.motionX : (exPacket.posX * (horizontal.getValue() / 100.0D)));
					exPacket.posY = (int) (exPacket.posY * (vertical.getValue() / 100.0D));
					exPacket.posZ = (int) (unmoveable ? mc.thePlayer.motionZ : (exPacket.posZ * (horizontal.getValue() / 100.0D)));
				} else
					e.setCancelled(true);
			}
		}
			
			}
			public void onPlayer(PlayerTickEvent e) {
			if (NoHurtCam.getValue() && e.isPre()) {
				float p_78482_1_ = mc.timer.renderPartialTicks;
				
				EntityLivingBase var2 = (EntityLivingBase)mc.thePlayer;
			    float var3 = (float)var2.hurtTime - p_78482_1_;
			    float var4;

			    if (var2.getHealth() <= 0.0F)
			    {
			        var4 = (float)var2.deathTime + p_78482_1_;
			        GlStateManager.rotate(40.0F - 8000.0F / (var4 + 200.0F), 0.0F, 0.0F, 1.0F);
			    }

			    if (var3 < 0.0F)
			    {
			        return;
			    }

			    var3 /= (float)var2.maxHurtTime;
			    var3 = MathHelper.sin(var3 * var3 * var3 * var3 * (float)Math.PI);
			    var4 = var2.attackedAtYaw;
			    GlStateManager.rotate(var4, 0.0F, 1.0F, 0.0F);
			    GlStateManager.rotate(var3 * 14.0F, 0.0F, 0.0F, 1.0F);
			    GlStateManager.rotate(-var4, 0.0F, 1.0F, 0.0F);
			}
			}

		}
	

	

