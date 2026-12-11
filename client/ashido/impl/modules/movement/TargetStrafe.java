package client.ashido.impl.modules.movement;

import java.awt.Color;

import org.lwjgl.opengl.GL11;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.utilities.AngleUtils;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.base.utilities.MovementUtils;
import client.ashido.base.utilities.Thomaz.GLUtils;
import client.ashido.base.utilities.Thomaz.RotationUtils;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PlayerTickEvent;
import client.ashido.impl.events.RenderEvent;
import client.ashido.impl.events.RenderEvent3D;
import client.ashido.impl.modules.combat.KillAura;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;

public class TargetStrafe extends BaseModule {
	private KillAura aura;
	private Speed speed;

	
	public int direction;
	
	public TargetStrafe(float ticks) {
		this.partialTicks = ticks;
		setType(Type.MOVEMENT);
		addValue(Radius);
		addValue(Render);
		addValue(Random);
	}
	
		public static OptionValue Random = new OptionValue("Rand", false);
		public static OptionValue Render = new OptionValue("Render", false);
		public static SliderValue Radius = new SliderValue("Radius", 4, 0, 6, .1f);
		float partialTicks;
		
		public float getTicks() {
			return this.partialTicks;
		}

		public float getPartialTicks() {
		    return this.partialTicks;
		  }

	

		
	
	public void onEnable() {
		if (this.aura != null) {
		}
		super.onEnable();
	}

	public void onDisable() {
		super.onDisable();
	}

	@EventImpl
	public final void onUpdate(final PlayerTickEvent event) {
		if (event.isPre()) {
			if (mc.thePlayer.onGround) {
			if (mc.thePlayer.moveForward != 0.0f || mc.thePlayer.moveStrafing != 0.0f && mc.thePlayer.getFoodStats().getFoodLevel() > 6 ) {
			}
			if (mc.thePlayer.worldObj.getBlockState(new BlockPos(MathHelper.floor_double(mc.thePlayer.posX), MathHelper.floor_double(mc.thePlayer.getEntityBoundingBox().minY) - 1, MathHelper.floor_double(mc.thePlayer.posZ))).getBlock().slipperiness == 0.98f && KillAura.entity != null) {
			mc.thePlayer.motionX /= 0.58;
			mc.thePlayer.motionZ /= 0.58;
			} else  {
				mc.thePlayer.motionX /= 1.34;
				mc.thePlayer.motionZ /= 1.34;
			}
			} else {
			mc.thePlayer.motionX *= 1.00;
			mc.thePlayer.motionZ *= 1.00;
			mc.thePlayer.moveStrafing = 0.1f;
			mc.thePlayer.landMovementFactor = 0.05f;
			mc.thePlayer.jumpMovementFactor = 0.05f;
			
			if (mc.thePlayer.isCollidedHorizontally) {
				this.switchDirection();
			}
			if (mc.gameSettings.keyBindLeft.isPressed()) {
				this.direction = 1;
			}
			if (mc.gameSettings.keyBindRight.isPressed()) {
				this.direction = -1;
			}
		}
		}
	}

	private void switchDirection() {
		if (this.direction == 1) {
			this.direction = -1;
		} else {
			this.direction = 1;
		}
	}

	public void strafe(final MoveEvent event, final double moveSpeed) {
		final EntityLivingBase target = (EntityLivingBase) KillAura.entity;
		final float[] rotations = RotationUtils.getRotationsEntity(target);
		if (mc.thePlayer.getDistanceToEntity(target) <= this.Radius.getValue()) {
			setSpeed(event, moveSpeed, rotations[0], this.direction, 0.0);
		} else {
			setSpeed(event, moveSpeed, rotations[0], this.direction, 1.0);
		}
		
		
		if (TargetStrafe.Random.getValue() && KillAura.entity != null) {
			if (mc.thePlayer.getDistanceToEntity(target) <= this.Radius.getValue() && KillAura.entity != null) {
				setSpeed(event, moveSpeed, rotations[0], this.direction, 0.0);
			} else {
				setSpeed(event, moveSpeed, rotations[0], this.direction, 1.0);
			}
		}
	}

	@EventImpl
	public void onMove(MoveEvent em) {
		if (this.canStrafe()) {
			strafe(em, mc.thePlayer.getMoveSpeed());
		}
	}

	@EventImpl
	public void renderWorld(final RenderEvent event) {
		if (Render.getValue() && this.canStrafe() && aura.entity != null) {
			
			mc.thePlayer.motionY = 10f;

			if (Random.getValue()) {
			}
		}
	}

	private void drawCircle(final Entity entity, final float partialTicks, final double rad) {
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
		GL11.glPushMatrix();
		try {
		GL11.glDisable(3553);
		GLUtils.startSmooth();
		GL11.glDisable(2929);
		GL11.glDepthMask(false);
		GL11.glLineWidth(3.0f);
		GL11.glBegin(3);
		final double x = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks
				- TargetStrafe.mc.getRenderManager().viewerPosX;
		final double y = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks
				- TargetStrafe.mc.getRenderManager().viewerPosY;
		final double z = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks
				- TargetStrafe.mc.getRenderManager().viewerPosZ;
		final double pix2 = 6.283185307179586;
		final float r = 0.003921569f * Color.RED.getRed();
		final float g = 0.003921569f * Color.GREEN.getGreen();
		final float b = 0.003921569f * Color.BLUE.getBlue();
		for (int i = 0; i <= 90; ++i) {
			GL11.glColor3f(r, g, b);
			GL11.glVertex3d(x + rad * Math.cos(i * 6.283185307179586 / 3.0), y,
					z + rad * Math.sin(i * 6.283185307179586 / 3.0));
		}
		GL11.glEnd();
		GL11.glDepthMask(true);
		GL11.glEnable(2929);
		GLUtils.endSmooth();
		GL11.glEnable(3553);
		} finally {
			GL11.glPopMatrix();
			GL11.glPopAttrib();
		}
	}

	public boolean canStrafe() {
		if (ModuleManager.getMod("TargetStrafe").isEnabled() && KillAura.entity != null) {
		}
		return true;
	}
	public static void setSpeed(final MoveEvent eventMove, final double moveSpeed) {
        setSpeed(eventMove, moveSpeed, mc.thePlayer.rotationYaw, mc.thePlayer.movementInput.moveStrafe, mc.thePlayer.movementInput.moveForward);
    }
    
    public static void setSpeed(final MoveEvent eventMove, final double moveSpeed, final float pseudoYaw, final double pseudoStrafe, final double pseudoForward) {
        double forward = pseudoForward;
        double strafe = pseudoStrafe;
        float yaw = pseudoYaw;
        if (forward != 0.0) {
            if (strafe > 0.0) {
                yaw += ((forward > 0.0) ? -3 : 3);
            }
            else if (strafe < 0.0) {
                yaw += ((forward > 0.0) ? 3 : -3);
            }
            strafe = 0.0;
            if (forward > 0.0) {
                forward = 0.5;
            }
            else if (forward < 0.0) {
                forward = -0.5;
            }
        }
        if (strafe > 0.0) {
            strafe = 1.0;
        }
        else if (strafe < 0.0) {
            strafe = -1.0;
        }
        final double mx = Math.cos(Math.toRadians(yaw + 30.0f));
        final double mz = Math.sin(Math.toRadians(yaw + 60.0f));
        eventMove.motionX = forward * moveSpeed * mx + strafe * moveSpeed * mz;
        eventMove.motionZ = forward * moveSpeed * mz - strafe * moveSpeed * mx;
    }
}




