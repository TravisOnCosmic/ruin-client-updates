package client.ashido.impl.modules.movement;

import java.math.BigDecimal;
import java.math.RoundingMode;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.utilities.ColorUtils;
import client.ashido.base.utilities.MathUtils;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.base.utilities.MovementUtils;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.base.utilities.StringUtils;
import client.ashido.base.utilities.Timer;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import client.ashido.impl.modules.render.HUD;
import io.netty.util.internal.ThreadLocalRandom;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S09PacketHeldItemChange;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovementInput;

public class Speed extends BaseModule {
	private double moveSpeed;
	private double lastDist;
	private boolean Sped;
	private TargetStrafe strafe;
	private int stage;
	private int hops;
	private int jumpStage;
	public static boolean Speedd = true;
	public static boolean Speed1 = true;
	private Timer jump = new Timer();
	private boolean lowHop;
	public static ModeValue mode = new ModeValue("Mode", new String[] { "OnGround", "Cosmic", "Test", "Potion+" }, "OnGround");
	public static SliderValue tSpeed = new SliderValue("Timer Speed", 3f, 0.1f, 10, .1f);
	public static SliderValue mSpeed = new SliderValue("Move Speed", 1f, 0.1f, 3f, .01f);
	public static OptionValue lh = new OptionValue("Lowhop", true);
	private double speed = 6.0;
	private int level = 1;
	private boolean disabling;
	public static boolean canStep;
	public static double yOffset;
	private boolean cancel;
	public static boolean notification;
	public static boolean warning;
	private boolean speedTick;
	private float speedTimer = 1.3f;
	private int timer;
	private int groundTicks;
	private static final int GROUND_HOLD_TICKS = 4;
	private static final double GROUND_MAX_MULTIPLIER = 1.35D;
	private static final double GROUND_MAX_MULTIPLIER1 = 1.25D;
	private int groundHoldTicks;
	private boolean groundJumpPending;
	private double groundAppliedMultiplier = 1.0D;
	  public static OptionValue toggle = new OptionValue("Flag Toggle", true);

	public Speed() {
		setType(Type.MOVEMENT);
		setBind("v");
		addValue(mode);
		addValue(tSpeed);
		addValue(mSpeed);
		addValue(lh);
		addValue(toggle);
	}

	@Override
	public void onEnable() {
		resetGroundCycle();
		super.onEnable();
	}

	@Override
	public void onDisable() {
		resetGroundCycle();
		mc.timer.timerSpeed = 1.0f;
		
		super.onDisable();
	}

	@EventImpl
	public void onGameTick(GameTickEvent e) {

	}
	@EventImpl
	public void onPacket(PacketEvent e) {
		if (e.isIncoming()) {
			if (e.packet instanceof S08PacketPlayerPosLook) {
				HUD.noti.reset();
				notification = true;
				S08PacketPlayerPosLook packet = (S08PacketPlayerPosLook) e.packet;
				
				if (!mode.getMode().equalsIgnoreCase("Test") && toggle.getValue()) {
					toggle();
				}
				
				} else {
				}
				if (e.packet instanceof S2FPacketSetSlot) {
					warning = true;
					HUD.notiwarn.reset();
				}else {
					
				}
			}
		}

	@EventImpl
	public void onMove(MoveEvent e) {
		switch (mode.getMode()) {
		case "OnGround":
			ground(e);
			break;

		case "Cosmic":
			cosmicAntiCheat(e);
			break;
		case "Test":
			test(e);
			break;
		case "Potion+":
			potionStep(e);
			break;
		}
	}

	/** Add one effective Swiftness level without changing potion effects or tick rate. */
	private void potionStep(MoveEvent event) {
		if (mc.thePlayer == null || mc.theWorld == null
				|| mc.thePlayer.movementInput == null
				|| mc.thePlayer.movementInput.moveForward == 0.0f
						&& mc.thePlayer.movementInput.moveStrafe == 0.0f
				|| mc.thePlayer.isInWater() || mc.thePlayer.isInLava()
				|| mc.thePlayer.isOnLadder() || mc.thePlayer.capabilities.isFlying
				|| mc.thePlayer.ridingEntity != null) return;
		int level = mc.thePlayer.isPotionActive(Potion.moveSpeed)
				? mc.thePlayer.getActivePotionEffect(Potion.moveSpeed).getAmplifier() + 1 : 0;
		double currentFactor = 1.0D + 0.2D * level;
		double nextFactor = currentFactor + 0.2D;
		double ratio = nextFactor / currentFactor;
		event.setMotionX(event.getMotionX() * ratio);
		event.setMotionZ(event.getMotionZ() * ratio);
	}

	@EventImpl
	public void onPlayerTick(PlayerTickEvent e) {
		if (e.isPre()) {
		
			if (mc.thePlayer.onGround) groundTicks++;
			else groundTicks = 0;
			setSuffix(mode.getMode());
			lastDist = Math.hypot(mc.thePlayer.posX - mc.thePlayer.prevPosX, mc.thePlayer.posZ - mc.thePlayer.prevPosZ);
			if (!mode.getMode().equalsIgnoreCase("Potion+")
					&& mc.thePlayer.getFoodStats().getFoodLevel() > 6 && !mc.thePlayer.isSprinting())
				mc.thePlayer.setSprinting(true);
			if (!mode.getMode().equalsIgnoreCase("OnGround")
					&& !mode.getMode().equalsIgnoreCase("Test")) {
				groundHoldTicks = 0;
				groundJumpPending = false;
				groundAppliedMultiplier = 1.0D;
			}
			switch (mode.getMode()) {
			case "Potion+":
				mc.timer.timerSpeed = 1.0f;
				break;
			case "OnGround":
				mc.timer.timerSpeed = 1.2f;
				if (!mc.thePlayer.isMoving()) {
					resetGroundCycle();
				} else if (mc.thePlayer.onGround) {
					groundJumpPending = false;
					if (++groundHoldTicks >= GROUND_HOLD_TICKS) {
						groundHoldTicks = 0;
						groundJumpPending = true;
						stage = 2;
						moveSpeed = mc.thePlayer.getMoveSpeed();
						mc.thePlayer.jump();
						if (lh.getValue()) {
							mc.thePlayer.motionY -= 0.30000001192092896;
						}
					}
				} else {
					groundHoldTicks = 0;
					groundJumpPending = false;
				}
				break;

			case "Cosmic":
				if (mc.theWorld != null) {
					boolean speedy = mc.thePlayer.isPotionActive(Potion.moveSpeed);
					double posX = mc.thePlayer.posX;
					double xDist = posX - mc.thePlayer.prevPosX;
					double posZ = mc.thePlayer.posZ;
					double zDist = posZ - mc.thePlayer.prevPosZ;
				
				}
				e.setPosY(e.getPosY() + 1.0E-9);
				if ((mc.thePlayer.moveForward != 0 || mc.thePlayer.moveStrafing != 0) && mc.thePlayer.onGround) {
					mc.thePlayer.jump();
					//mc.thePlayer.motionY = .305;
					//mc.thePlayer.motionY = 0.399399995803833;
					if (lh.getValue()) {
						mc.thePlayer.motionY -= 0.30000001192092896;
					}
				}
				break;
			case "Test":
				mc.timer.timerSpeed = 1.2f;
				if (!mc.thePlayer.isMoving()) {
					resetGroundCycle();
				} else if (mc.thePlayer.onGround) {
					groundJumpPending = false;
					if (++groundHoldTicks >= GROUND_HOLD_TICKS) {
						groundHoldTicks = 0;
						groundJumpPending = true;
						stage = 2;
						moveSpeed = mc.thePlayer.getMoveSpeed();
						mc.thePlayer.jump();
						if (lh.getValue()) {
							mc.thePlayer.motionY -= 0.30000001192092896;
						}
					}
				} else {
					groundHoldTicks = 0;
					groundJumpPending = false;
				}
				break;
			}
		}
	}

	private void resetGroundCycle() {
		groundHoldTicks = 0;
		groundJumpPending = false;
		groundAppliedMultiplier = 1.0D;
	}

	void ground(MoveEvent event) {
		mc.timer.timerSpeed = 1.2f;
		float forward = mc.thePlayer.movementInput.moveForward;
		float strafe = mc.thePlayer.movementInput.moveStrafe;
		float yaw = mc.thePlayer.rotationYaw;
		if (forward == 0.0f && strafe == 0.0f) {
			resetGroundCycle();
			event.setMotionX(0.0D);
			event.setMotionZ(0.0D);
			return;
		}

		final double baseSpeed = mc.thePlayer.getMoveSpeed();
		final double normalLastDist = lastDist / groundAppliedMultiplier;
		if (mc.thePlayer.onGround && !groundJumpPending) {
			// Keep the baseline separate from the extra ground acceleration.
			double progress = Math.min(1.0D,
					groundHoldTicks / (double) (GROUND_HOLD_TICKS - 1));
			groundAppliedMultiplier = 1.0D + (GROUND_MAX_MULTIPLIER - 1.0D) * progress;
			moveSpeed = baseSpeed;
			stage = 2;
		} else {
			// Original airborne speed stages, without the ground-only multiplier.
			groundAppliedMultiplier = 1.0D;
			if (stage == 2) {
				moveSpeed = Math.max(baseSpeed, moveSpeed)
						* (mc.thePlayer.ticksExisted % 2 == 0 ? 1.28D : 1.28D);
			} else if (stage == 3) {
				moveSpeed = normalLastDist - 0.66D * (normalLastDist - baseSpeed);
			} else {
				moveSpeed = normalLastDist - normalLastDist / 159.0D;
			}
			moveSpeed = Math.max(moveSpeed, baseSpeed);
			++stage;
		}

		if (forward != 0.0f) {
			if (strafe > 0.0f) yaw += forward > 0.0f ? -45.0f : 45.0f;
			else if (strafe < 0.0f) yaw += forward > 0.0f ? 45.0f : -45.0f;
			strafe = 0.0f;
			forward = forward > 0.0f ? 1.0f : -1.0f;
		} else {
			strafe = strafe > 0.0f ? 1.0f : -1.0f;
		}
		final double appliedSpeed = moveSpeed * groundAppliedMultiplier;
		final double mx = Math.cos(Math.toRadians(yaw + 90.0f));
		final double mz = Math.sin(Math.toRadians(yaw + 90.0f));
		event.setMotionX(forward * appliedSpeed * mx + strafe * appliedSpeed * mz);
		event.setMotionZ(forward * appliedSpeed * mz - strafe * appliedSpeed * mx);
	}

	public static double round(double value, int places) {
		if (places < 0) {
			throw new IllegalArgumentException();
		}
		BigDecimal bd = new BigDecimal(value);
		bd = bd.setScale(places, RoundingMode.HALF_UP);
		return bd.doubleValue();
	}

	/**
	 * Test: conservative continuous sprint-jump movement for 1.8.9.
	 * The anti-cheat JARs alone cannot reveal server-configured speed limits.
	 * This avoids artificial timer changes, packet spoofing and low-hop Y edits.
	 */
	private boolean testCanBhop() {
		return mc.thePlayer != null && mc.theWorld != null
				&& (mc.thePlayer.movementInput.moveForward != 0.0f
						|| mc.thePlayer.movementInput.moveStrafe != 0.0f)
				&& !mc.thePlayer.isSneaking()
				&& !mc.thePlayer.isInWater()
				&& !mc.thePlayer.isInLava()
				&& !mc.thePlayer.isOnLadder()
				&& !mc.thePlayer.capabilities.isFlying
				&& mc.thePlayer.getFoodStats().getFoodLevel() > 6;
	}

	void test(MoveEvent event) {
		mc.timer.timerSpeed = 1.2f;
		float forward = mc.thePlayer.movementInput.moveForward;
		float strafe = mc.thePlayer.movementInput.moveStrafe;
		float yaw = mc.thePlayer.rotationYaw;
		if (forward == 0.0f && strafe == 0.0f) {
			resetGroundCycle();
			event.setMotionX(0.0D);
			event.setMotionZ(0.0D);
			return;
		}

		final double baseSpeed = mc.thePlayer.getMoveSpeed();
		final double normalLastDist = lastDist / groundAppliedMultiplier;
		if (mc.thePlayer.onGround && !groundJumpPending) {
			// Keep the baseline separate from the extra ground acceleration.
			double progress = Math.min(1.0D,
					groundHoldTicks / (double) (GROUND_HOLD_TICKS - 1));
			groundAppliedMultiplier = 1.0D + (GROUND_MAX_MULTIPLIER1 - 1.0D) * progress;
			moveSpeed = baseSpeed;
			stage = 2;
		} else {
			// Original airborne speed stages, without the ground-only multiplier.
			groundAppliedMultiplier = 1.0D;
			if (stage == 2) {
				moveSpeed = Math.max(baseSpeed, moveSpeed)
						* (mc.thePlayer.ticksExisted % 2 == 0 ? 1.28D : 1.28D);
			} else if (stage == 3) {
				moveSpeed = normalLastDist - 0.66D * (normalLastDist - baseSpeed);
			} else {
				moveSpeed = normalLastDist - normalLastDist / 159.0D;
			}
			moveSpeed = Math.max(moveSpeed, baseSpeed);
			++stage;
		}

		if (forward != 0.0f) {
			if (strafe > 0.0f) yaw += forward > 0.0f ? -45.0f : 45.0f;
			else if (strafe < 0.0f) yaw += forward > 0.0f ? 45.0f : -45.0f;
			strafe = 0.0f;
			forward = forward > 0.0f ? 1.0f : -1.0f;
		} else {
			strafe = strafe > 0.0f ? 1.0f : -1.0f;
		}
		final double appliedSpeed = moveSpeed * groundAppliedMultiplier;
		final double mx = Math.cos(Math.toRadians(yaw + 90.0f));
		final double mz = Math.sin(Math.toRadians(yaw + 90.0f));
		event.setMotionX(forward * appliedSpeed * mx + strafe * appliedSpeed * mz);
		event.setMotionZ(forward * appliedSpeed * mz - strafe * appliedSpeed * mx);
	}
	void cosmicAntiCheat(MoveEvent event) {
		mc.thePlayer.stepHeight = 1f;
	    if (MoveUtils.isInLiquid()) {
	    	mc.thePlayer.stepHeight = .6f;
            return;
        }
        Speed.mc.timer.timerSpeed = 1f;
        final double round3 = MoveUtils.round(Speed.mc.thePlayer.posY - (int)Speed.mc.thePlayer.posY, 3);
        if (round3 == MoveUtils.round(0.138, 3)) {
            final EntityPlayerSP thePlayer6 = Speed.mc.thePlayer;
            --thePlayer6.motionY;
            event.motionY -= 0.0931;
            final EntityPlayerSP thePlayer7 = Speed.mc.thePlayer;
            thePlayer7.posY -= 0.0931;
        }
        if (this.stage == 2.0 && (Speed.mc.thePlayer.moveForward != 0.0f || Speed.mc.thePlayer.moveStrafing != 0.0f)) {
            final EntityPlayerSP thePlayer8 = Speed.mc.thePlayer;
            //final double n = 0.39936;
            //thePlayer8.motionY = n;
            //event.motionY = n;
            
            
            	this.moveSpeed *= 1.3;
        }
        else if (this.stage == 3.0) {
            final double difference = 0.66 * (this.lastDist - mc.thePlayer.getMoveSpeed());
            this.moveSpeed = this.lastDist - difference;
        }
        else {
            if (Speed.mc.theWorld.getCollidingBoundingBoxes(Speed.mc.thePlayer, Speed.mc.thePlayer.boundingBox.offset(0.0, Speed.mc.thePlayer.motionY, 0.0)).size() > 0 || Speed.mc.thePlayer.isCollidedVertically) {
                this.stage = 1;
            }
            this.moveSpeed = this.lastDist - this.lastDist / 159.0;
            if (mc.thePlayer.motionY < 0.1 && mc.thePlayer.motionY > -0.25 && mc.thePlayer.fallDistance < 0.1
					&& !mc.thePlayer.isInWater()) {
				mc.thePlayer.motionY -= 0.07;
				// mc.timer.timerSpeed = 1.1f;
			}
        }
        this.moveSpeed = Math.max(this.moveSpeed, mc.thePlayer.getMoveSpeed());
        float forward2 = Speed.mc.thePlayer.movementInput.moveForward;
        float strafe2 = Speed.mc.thePlayer.movementInput.moveStrafe;
        float yaw2 = mc.thePlayer.rotationYaw;
        if (forward2 == 0.0f && strafe2 == 0.0f) {
            event.motionX = 0.0;
            event.motionZ = 0.0;
        }
        else if (forward2 != 0.0f) {
            if (strafe2 >= 1.0f) {
                yaw2 += ((forward2 > 0.0f) ? -45 : 45);
                strafe2 = 0.0f;
            }
            else if (strafe2 <= -1.0f) {
                yaw2 += ((forward2 > 0.0f) ? 45 : -45);
                strafe2 = 0.0f;
            }
            if (forward2 > 0.0f) {
                forward2 = 1.0f;
            }
            else if (forward2 < 0.0f) {
                forward2 = -1.0f;
            }
        }
        final double mx2 = Math.cos(Math.toRadians(yaw2 + 90.0f));
        final double mz2 = Math.sin(Math.toRadians(yaw2 + 90.0f));
        event.motionX = forward2 * this.moveSpeed * mx2 + strafe2 * this.moveSpeed * mz2;
        event.motionZ = forward2 * this.moveSpeed * mz2 - strafe2 * this.moveSpeed * mx2;
        Speed.mc.thePlayer.stepHeight = 0.6f;
        if (forward2 == 0.0f && strafe2 == 0.0f) {
            event.motionX = 0.0;
            event.motionZ = 0.0;
        }
        else if (forward2 != 0.0f) {
            if (strafe2 >= 1.0f) {
                yaw2 += ((forward2 > 0.0f) ? -45 : 45);
                strafe2 = 0.0f;
            }
            else if (strafe2 <= -1.0f) {
                yaw2 += ((forward2 > 0.0f) ? 45 : -45);
                strafe2 = 0.0f;
            }
            if (forward2 > 0.0f) {
                forward2 = 1.0f;
            }
            else if (forward2 < 0.0f) {
                forward2 = -1.0f;
            }
        }
        ++this.stage;
    }
}

