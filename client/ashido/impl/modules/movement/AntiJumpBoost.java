package client.ashido.impl.modules.movement;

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
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;

public class AntiJumpBoost extends BaseModule {
	private double moveSpeed;
	private double lastDist;
	private boolean Sped;
	private int stage;
	private int timer;
	private boolean skrt;
	Timer pTimer;
	private byte tick;

	public AntiJumpBoost() {
		setType(Type.MOVEMENT);
	}

	@Override
	public void onEnable() {
		super.onEnable();
	}

	@Override
	public void onDisable() {
		mc.timer.timerSpeed = 1.0f;
		super.onDisable();
	}

	@EventImpl
	public void onGameTick(GameTickEvent e) {

	}
	@EventImpl
	public void onPlayerTick(PlayerTickEvent e) {
		if (e.isPre()) {
			lastDist = Math.hypot(mc.thePlayer.posX - mc.thePlayer.prevPosX, mc.thePlayer.posZ - mc.thePlayer.prevPosZ);
			if (mc.thePlayer.getFoodStats().getFoodLevel() > 6 && !mc.thePlayer.isSprinting())
				mc.thePlayer.setSprinting(true);
				if (mc.thePlayer.isMoving() && mc.thePlayer.onGround) {
					mc.thePlayer.removePotionEffect(Potion.jump.id);
				}
		}
	}
}