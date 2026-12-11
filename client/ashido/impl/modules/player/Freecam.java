package client.ashido.impl.modules.player;

import com.mojang.authlib.GameProfile;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.BoundingBoxEvent;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import client.ashido.impl.events.PushOutOfBlockEvent;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C0BPacketEntityAction;

public class Freecam extends BaseModule
{
    private static Freecam instance;
    private final SliderValue speed = new SliderValue("Speed", 0.35f, 0.10f, 2.0f, 0.05f);
    private EntityOtherPlayerMP fakePlayer;
    private double posX;
    private double posY;
    private double posZ;
    private boolean wasFlying;
    
	public Freecam() {
		instance = this;
		setType(Type.PLAYER);
		addValue(speed);
	}

    public static boolean isActive() {
        return instance != null && instance.isEnabled();
    }

    @Override
    public void onEnable() {
        super.onEnable(); 
        if (mc.theWorld != null && mc.thePlayer != null) {
        	posX = mc.thePlayer.posX;
        	posY = mc.thePlayer.posY;
        	posZ = mc.thePlayer.posZ;
            wasFlying = mc.thePlayer.capabilities.isFlying;
        	(fakePlayer = new EntityOtherPlayerMP(mc.theWorld, new GameProfile(mc.getSession().getProfile().getId(), mc.thePlayer.getName()))).setPositionAndRotation(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch);
        	fakePlayer.rotationYawHead = mc.thePlayer.rotationYawHead;
        	fakePlayer.inventory = mc.thePlayer.inventory;
        	fakePlayer.setSneaking(mc.thePlayer.isSneaking());
        	mc.thePlayer.noClip=true;
        	mc.theWorld.addEntityToWorld(1337, fakePlayer);
        }
    }
    @Override
    public void onDisable() {
        super.onDisable(); 
        if (mc.thePlayer != null) {
            mc.thePlayer.setPosition(posX, posY, posZ);
            mc.thePlayer.noClip = mc.thePlayer.isSpectator();
            mc.thePlayer.capabilities.isFlying = wasFlying;
        }
        if (mc.theWorld != null && fakePlayer != null) mc.theWorld.removeEntity(fakePlayer);
        fakePlayer = null;
    }
    @EventImpl
    public void onUpdate(final PlayerTickEvent e) 
    {
    	if (e.isPre() && mc.thePlayer != null) {
            mc.thePlayer.capabilities.isFlying = true;
            mc.thePlayer.renderArmPitch += 700.0f;
            mc.thePlayer.renderArmYaw += 180.0f;
            e.setCancelled(true);
            mc.getNetHandler().getNetworkManager().sendPacket(new C03PacketPlayer());
    	}
    }

    @EventImpl
    public void onMove(final MoveEvent e) {
        if (mc.thePlayer == null) return;
        // EntityPlayer.onUpdate() clears noClip each tick. Restore it just before
        // EntityPlayerSP passes this movement to Entity.moveEntity().
        mc.thePlayer.noClip = true;
        mc.thePlayer.capabilities.isFlying = true;
        mc.thePlayer.onGround = false;
        MoveUtils.setMoveSpeed(speed.getValue(), e);
        double vertical = 0.0D;
        if (mc.gameSettings.keyBindJump.isKeyDown()) vertical += speed.getValue();
        if (mc.gameSettings.keyBindSneak.isKeyDown()) vertical -= speed.getValue();
        mc.thePlayer.motionY = vertical;
        e.setMotionY(vertical);
    }

    @EventImpl
    public void onBoundingBox(final BoundingBoxEvent e) {
    	e.setCancelled(true);
    }

    @EventImpl
    public void pushOutOfBlocks(final PushOutOfBlockEvent e) {
    	e.setCancelled(true);
    }
    
    @EventImpl
    public void onPacket(PacketEvent e) {
    	if (e.isIncoming()) {
    		if (e.getPacket() instanceof C0BPacketEntityAction) {
    			e.setCancelled(true);
    		}
    	}
    }
    
}
