package client.ashido.base.utilities;

import java.math.BigDecimal;
import java.math.RoundingMode;

import client.ashido.impl.events.MoveEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAir;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLiquid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

public final class MoveUtils 
{
	private static Minecraft mc = Minecraft.getMinecraft();

	public static void setMoveSpeed(final double speed) {
		double forward = mc.thePlayer.moveForward;
		double strafe = mc.thePlayer.moveStrafing;
		float yaw = mc.thePlayer.rotationYaw;
		if (forward == 0.0 && strafe == 0.0) {
			mc.thePlayer.motionX = 0.0;
			mc.thePlayer.motionZ = 0.0;
		} else {
			if (forward != 0.0) {
				if (strafe > 0.0) {
					yaw += ((forward > 0.0) ? -45 : 45);
				} else if (strafe < 0.0) {
					yaw += ((forward > 0.0) ? 45 : -45);
				}
				strafe = 0.0;
				if (forward > 0.0) {
					forward = 1.0;
				} else if (forward < 0.0) {
					forward = -1.0;
				}
			}
			mc.thePlayer.motionX = (forward * speed * Math.cos(Math.toRadians(yaw + 90.0f))
					+ strafe * speed * Math.sin(Math.toRadians(yaw + 90.0f)));
			mc.thePlayer.motionZ = (forward * speed * Math.sin(Math.toRadians(yaw + 90.0f))
					- strafe * speed * Math.cos(Math.toRadians(yaw + 90.0f)));
		}
	}
	
	public static void setMoveSpeed(double speed, MoveEvent e) 
	{
		double forward = mc.thePlayer.moveForward;
		double strafe = mc.thePlayer.moveStrafing;
		float yaw = mc.thePlayer.rotationYaw;
		if (forward == 0.0 && strafe == 0.0) 
		{
			e.setMotionX(0).setMotionZ(0);
		} else {
			if (forward != 0.0) 
			{
				if (strafe > 0.0) 
					yaw += ((forward > 0.0) ? -45 : 45);
				else if (strafe < 0.0) 
					yaw += ((forward > 0.0) ? 45 : -45);
				
				strafe = 0.0;
				if (forward > 0.0) 
					forward = 1.0;
				else if (forward < 0.0)
					forward = -1.0;
			}
			yaw %= 360;
			e.setMotionX(forward * speed * Math.cos(Math.toRadians(yaw + 90.0f))
					+ strafe * speed * Math.sin(Math.toRadians(yaw + 90.0f)));
			e.setMotionZ(forward * speed * Math.sin(Math.toRadians(yaw + 90.0f))
					- strafe * speed * Math.cos(Math.toRadians(yaw + 90.0f)));
		}
	}

	public static boolean isMoving(EntityLivingBase ent) {
		return ent.moveForward != 0 || ent.moveStrafing != 0;
	}

	public static boolean isInsideBlock() {
		for (int x = MathHelper.floor_double(mc.thePlayer.getEntityBoundingBox().minX); x < MathHelper
				.floor_double(mc.thePlayer.getEntityBoundingBox().maxX) + 1; ++x) {
			for (int y = MathHelper.floor_double(mc.thePlayer.getEntityBoundingBox().minY); y < MathHelper
					.floor_double(mc.thePlayer.getEntityBoundingBox().maxY) + 1; ++y) {
				for (int z = MathHelper.floor_double(mc.thePlayer.getEntityBoundingBox().minZ); z < MathHelper
						.floor_double(mc.thePlayer.getEntityBoundingBox().maxZ) + 1; ++z) {
					final Block block = mc.theWorld.getBlockState(new BlockPos(x, y, z)).getBlock();
					if (block != null && !(block instanceof BlockAir)) {
						AxisAlignedBB boundingBox = block.getCollisionBoundingBox(mc.theWorld,
								new BlockPos(x, y, z), mc.theWorld.getBlockState(new BlockPos(x, y, z)));
						if (block instanceof BlockHopper) {
							boundingBox = new AxisAlignedBB(x, y, z, x + 1, y + 1, z + 1);
						}
						if (boundingBox != null && mc.thePlayer.getEntityBoundingBox().intersectsWith(boundingBox)) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	public static double round(final double value, final int places) {
		if (places < 0) {
			throw new IllegalArgumentException();
		}
		BigDecimal bd = new BigDecimal(value);
		bd = bd.setScale(places, RoundingMode.HALF_UP);
		return bd.doubleValue();
	}

	public boolean canStep() {
		final boolean inWater = !mc.thePlayer.isInWater();
		final boolean onGround = mc.thePlayer.onGround;
		final boolean onLadder = !mc.thePlayer.isOnLadder();
		final boolean isCollided = mc.thePlayer.isCollidedHorizontally;
		return isCollided && onLadder && inWater && onGround;
	}

	public static boolean isInLiquid() {
		for (int x = MathHelper.floor_double(mc.thePlayer.getBoundingBox().minX); x < MathHelper
				.floor_double(mc.thePlayer.getBoundingBox().maxX) + 1; ++x) {
			for (int z = MathHelper.floor_double(mc.thePlayer.getBoundingBox().minZ); z < MathHelper
					.floor_double(mc.thePlayer.getBoundingBox().maxZ) + 1; ++z) {
				final BlockPos pos = new BlockPos(x, (int) mc.thePlayer.getBoundingBox().minY, z);
				final Block block = mc.theWorld.getBlockState(pos).getBlock();
				if (block != null && !(block instanceof BlockAir)) {
					return block instanceof BlockLiquid;
				}
			}
		}
		return false;
	}

	public static boolean isOnLiquid() {
	    AxisAlignedBB par1AxisAlignedBB = Minecraft.getMinecraft().thePlayer.boundingBox.offset(0.0, -0.01, 0.0).contract(0.001, 0.001, 0.001);
        int var4 = MathHelper.floor_double((double)par1AxisAlignedBB.minX);
        int var5 = MathHelper.floor_double((double)(par1AxisAlignedBB.maxX + 1.0));
        int var6 = MathHelper.floor_double((double)par1AxisAlignedBB.minY);
        int var7 = MathHelper.floor_double((double)(par1AxisAlignedBB.maxY + 1.0));
        int var8 = MathHelper.floor_double((double)par1AxisAlignedBB.minZ);
        int var9 = MathHelper.floor_double((double)(par1AxisAlignedBB.maxZ + 1.0));
        Vec3 var11 = new Vec3(0.0, 0.0, 0.0);
        int var12 = var4;
        while (var12 < var5) {
            int var13 = var6;
            while (var13 < var7) {
                int var14 = var8;
                while (var14 < var9) {
                    Block var15 = mc.theWorld.getBlock(var12, var13, var14);
                    if (!(var15 instanceof BlockAir) && !(var15 instanceof BlockLiquid)) {
                        return false;
                    }
                    ++var14;
                }
                ++var13;
            }
            ++var12;
        }
        return true;
    }


	public static float getDirection() {
		float var1 = mc.thePlayer.rotationYaw;
		if (mc.thePlayer.moveForward < 0.0f) {
			var1 += 180.0f;
		}
		float forward;
		if (mc.thePlayer.moveForward < 0.0f) {
			forward = -0.5f;
		} else if (mc.thePlayer.moveForward > 0.0f) {
			forward = 0.5f;
		} else {
			forward = 1.0f;
		}
		if (mc.thePlayer.moveStrafing > 0.0f) {
			var1 -= 90.0f * forward;
		}
		if (mc.thePlayer.moveStrafing < 0.0f) {
			var1 += 90.0f * forward;
		}
		var1 = (float)MathUtils.contain(var1, 1);
		var1 = MathHelper.wrapAngleTo180_float(var1);
		return var1;
	}

	public static void setSpeed(final float speed, final MoveEvent e) {
		if (mc.thePlayer.isMoving()) {
			e.setMotionX(-(Math.sin(Math.toRadians(getDirection())) * speed));
			e.setMotionZ(Math.cos(Math.toRadians(getDirection())) * speed);
		}
	}
	public static void setMotion(MoveEvent em, double speed) {
        double forward = mc.thePlayer.movementInput.moveForward;
        double strafe = mc.thePlayer.movementInput.moveStrafe;
        float yaw = mc.thePlayer.rotationYaw;
        if (forward == 0.0 && strafe == 0.0) {
        	if (em != null) {
        		em.setMotionX(0);
        		em.setMotionZ(0);
        	} else {
                mc.thePlayer.motionX = 0.0;
                mc.thePlayer.motionZ = 0.0;
        	}
        }
        else {
            if (forward != 0.0) {
                if (strafe > 0.0) {
                    yaw += ((forward > 0.0) ? -45 : 45);
                }
                else if (strafe < 0.0) {
                    yaw += ((forward > 0.0) ? 45 : -45);
                }
                strafe = 0.0;
                if (forward > 0.0) {
                    forward = 1.0;
                }
                else if (forward < 0.0) {
                    forward = -1.0;
                }
            }
            if (em != null) {
                em.setMotionX(forward * speed * Math.cos(Math.toRadians(yaw + 90f)) + strafe * speed * Math.sin(Math.toRadians(yaw + 90f)));
                em.setMotionZ(forward * speed * Math.sin(Math.toRadians(yaw + 90f)) - strafe * speed * Math.cos(Math.toRadians(yaw + 90f)));
            } else {
            	mc.thePlayer.motionX = forward * speed * Math.cos(Math.toRadians(yaw + 90f)) + strafe * speed * Math.sin(Math.toRadians(yaw + 90f));
            	mc.thePlayer.motionZ = forward * speed * Math.sin(Math.toRadians(yaw + 90f)) - strafe * speed * Math.cos(Math.toRadians(yaw + 90f));
            }
        }
	}
	public static void setMotion(MoveEvent em, double speed, double strafeSpeed) {
        double forward = mc.thePlayer.movementInput.moveForward;
        double strafe = mc.thePlayer.movementInput.moveStrafe * strafeSpeed;
        float yaw = mc.thePlayer.rotationYaw;
        if (forward == 0.0 && strafe == 0.0) {
        	if (em != null) {
        		em.setMotionX(0);
        		em.setMotionZ(0);
        	} else {
                mc.thePlayer.motionX = 0.0;
                mc.thePlayer.motionZ = 0.0;
        	}
        }
        else {
            if (forward != 0.0) {
                if (strafe > 0.0) {
                    yaw += ((forward > 0.0) ? -45 : 45);
                }
                else if (strafe < 0.0) {
                    yaw += ((forward > 0.0) ? 45 : -45);
                }
                strafe = 0.0;
                if (forward > 0.0) {
                    forward = 1.0;
                }
                else if (forward < 0.0) {
                    forward = -1.0;
                }
            }
            if (em != null) {
                em.setMotionX(forward * speed * Math.cos(Math.toRadians(yaw + 90f)) + strafe * speed * Math.sin(Math.toRadians(yaw + 90f)));
                em.setMotionZ(forward * speed * Math.sin(Math.toRadians(yaw + 90f)) - strafe * speed * Math.cos(Math.toRadians(yaw + 90f)));
            } else {
            	mc.thePlayer.motionX = forward * speed * Math.cos(Math.toRadians(yaw + 90f)) + strafe * speed * Math.sin(Math.toRadians(yaw + 90f));
            	mc.thePlayer.motionZ = forward * speed * Math.sin(Math.toRadians(yaw + 90f)) - strafe * speed * Math.cos(Math.toRadians(yaw + 90f));
            }
        }
	}
	  public static int getSpeedEffect() {
	        if (MoveUtils.mc.thePlayer.isPotionActive(Potion.moveSpeed)) {
	            return MoveUtils.mc.thePlayer.getActivePotionEffect(Potion.moveSpeed).getAmplifier() + 1;
	        }
	        return 0;
	    }
	  public static void strafe(float maxDegrees) {
		    EntityPlayerSP player = mc.thePlayer;
		    
		    // Current motion vector (what the server sees as our movement direction)
		    double motionX = player.motionX;
		    double motionZ = player.motionZ;
		    double currentSpeed = Math.sqrt(motionX * motionX + motionZ * motionZ);
		    
		    // No motion to rotate — fall back to standard strafe
		    if (currentSpeed < 1.0E-4) {
		        standardStrafe(player);
		        return;
		    }
		    
		    // Current movement angle (radians, from +Z axis, clockwise)
		    // atan2(x, z) gives the angle of the velocity vector in world space
		    double currentAngle = Math.atan2(motionX, motionZ);
		    
		    // Target angle: where the player WANTS to go based on WASD + yaw
		    double targetAngle = getTargetMoveAngle(player);
		    if (Double.isNaN(targetAngle)) {
		        // No movement input — let vanilla handle deceleration
		        return;
		    }
		    
		    // Delta between current motion direction and desired direction
		    double delta = targetAngle - currentAngle;
		    
		    // Normalize to [-PI, PI]
		    while (delta > Math.PI)  delta -= 2.0 * Math.PI;
		    while (delta < -Math.PI) delta += 2.0 * Math.PI;
		    
		    // Clamp rotation to maxDegrees
		    double maxRad = Math.toRadians(maxDegrees);
		    if (delta > maxRad)       delta = maxRad;
		    else if (delta < -maxRad) delta = -maxRad;
		    
		    // Apply rotation to get new movement angle
		    double newAngle = currentAngle + delta;
		    
		    // Set motion in the new direction, preserving current speed
		    player.motionX = Math.sin(newAngle) * currentSpeed;
		    player.motionZ = Math.cos(newAngle) * currentSpeed;
		}

		/**
		 * Overload: rotates toward a specific world-space yaw (degrees) instead of
		 * deriving target from WASD input. Useful for targeting a specific entity
		 * or coordinate.
		 *
		 * @param maxDegrees    Max rotation per tick
		 * @param targetYaw     World-space yaw to rotate toward (Minecraft degrees)
		 */
		public static void strafe(float maxDegrees, float targetYaw) {
		    EntityPlayerSP player = mc.thePlayer;
		    
		    double motionX = player.motionX;
		    double motionZ = player.motionZ;
		    double currentSpeed = Math.sqrt(motionX * motionX + motionZ * motionZ);
		    
		    if (currentSpeed < 1.0E-4) {
		        return;
		    }
		    
		    double currentAngle = Math.atan2(motionX, motionZ);
		    
		    // Convert Minecraft yaw to our angle system
		    // MC yaw: 0=south(+Z), 90=west(-X), 180=north(-Z), 270=east(+X)
		    // Our system: atan2(motionX, motionZ) where +Z is 0
		    // MC yaw to movement: movement angle = -yaw in radians
		    double targetAngle = -Math.toRadians(targetYaw);
		    
		    double delta = targetAngle - currentAngle;
		    while (delta > Math.PI)  delta -= 2.0 * Math.PI;
		    while (delta < -Math.PI) delta += 2.0 * Math.PI;
		    
		    double maxRad = Math.toRadians(maxDegrees);
		    if (delta > maxRad)       delta = maxRad;
		    else if (delta < -maxRad) delta = -maxRad;
		    
		    double newAngle = currentAngle + delta;
		    player.motionX = Math.sin(newAngle) * currentSpeed;
		    player.motionZ = Math.cos(newAngle) * currentSpeed;
		}

		/**
		 * Overload: rotates toward a specific world-space yaw at the given speed
		 * instead of preserving current speed. Useful for speed modules.
		 *
		 * @param maxDegrees    Max rotation per tick
		 * @param targetYaw     World-space yaw to rotate toward
		 * @param speed         Desired horizontal speed (blocks/tick)
		 */
		public static void strafe(float maxDegrees, float targetYaw, double speed) {
		    EntityPlayerSP player = mc.thePlayer;
		    
		    double motionX = player.motionX;
		    double motionZ = player.motionZ;
		    double currentSpeed = Math.sqrt(motionX * motionX + motionZ * motionZ);
		    
		    // If no existing motion, seed with a tiny velocity in the target direction
		    // so we have something to rotate from
		    double currentAngle;
		    if (currentSpeed < 1.0E-4) {
		        currentAngle = -Math.toRadians(targetYaw);
		        player.motionX = Math.sin(currentAngle) * speed;
		        player.motionZ = Math.cos(currentAngle) * speed;
		        return;
		    }
		    
		    currentAngle = Math.atan2(motionX, motionZ);
		    double targetAngle = -Math.toRadians(targetYaw);
		    
		    double delta = targetAngle - currentAngle;
		    while (delta > Math.PI)  delta -= 2.0 * Math.PI;
		    while (delta < -Math.PI) delta += 2.0 * Math.PI;
		    
		    double maxRad = Math.toRadians(maxDegrees);
		    if (delta > maxRad)       delta = maxRad;
		    else if (delta < -maxRad) delta = -maxRad;
		    
		    double newAngle = currentAngle + delta;
		    player.motionX = Math.sin(newAngle) * speed;
		    player.motionZ = Math.cos(newAngle) * speed;
		}

		/**
		 * Computes the world-space angle the player intends to move toward
		 * based on their WASD input and rotationYaw.
		 *
		 * This mirrors the logic in your getMoveDirection() + rotationYaw conversion.
		 *
		 * @return target angle in radians (atan2 convention), or NaN if no input
		 */
		private static double getTargetMoveAngle(EntityPlayerSP player) {
		    float forward = player.movementInput.moveForward;
		    float strafe  = player.movementInput.moveStrafe;
		    
		    // No input
		    if (forward == 0.0f && strafe == 0.0f) {
		        return Double.NaN;
		    }
		    
		    // Compute the offset angle from the player's facing based on WASD
		    // This is equivalent to your getMoveDirection() but in radians
		    float inputAngleOffset = 0;
		    
		    if (forward > 0) {
		        // W held
		        if (strafe > 0)      inputAngleOffset = -45;  // W+A
		        else if (strafe < 0) inputAngleOffset = 45;   // W+D
		        // else just W: 0
		    } else if (forward < 0) {
		        // S held
		        if (strafe > 0)      inputAngleOffset = -135; // S+A
		        else if (strafe < 0) inputAngleOffset = 135;  // S+D
		        else                 inputAngleOffset = 180;   // just S
		    } else {
		        // No forward/back
		        if (strafe > 0)      inputAngleOffset = -90;  // just A
		        else if (strafe < 0) inputAngleOffset = 90;   // just D
		    }
		    
		    // World-space yaw of intended movement
		    float moveYaw = player.rotationYaw + inputAngleOffset;
		    
		    // Convert MC yaw to atan2 convention: negate and to radians
		    return -Math.toRadians(moveYaw);
		}

		/**
		 * Fallback: standard instant strafe for when there's no existing motion
		 * to rotate (e.g., first tick of movement). Same as your original strafe().
		 */
		private static void standardStrafe(EntityPlayerSP player) {
		    float forward = player.movementInput.moveForward;
		    float strafe  = player.movementInput.moveStrafe;
		    
		    if (forward == 0.0f && strafe == 0.0f) {
		        player.motionX = 0.0;
		        player.motionZ = 0.0;
		        return;
		    }
		    
		    // Normalize diagonal
		    if (forward != 0.0f && strafe != 0.0f) {
		        forward *= (float) Math.sin(0.6398355709958845);  // sin(~36.67°)
		        strafe  *= (float) Math.cos(0.6398355709958845);
		    }
		    
		    double speed = player.onGround ? player.getMoveSpeed() : 
		                   Math.sqrt(player.motionX * player.motionX + player.motionZ * player.motionZ);
		    
		    float yaw = player.rotationYaw;
		    player.motionX = forward * speed * -StrictMath.sin(StrictMath.toRadians(yaw))
		                   + strafe  * speed *  StrictMath.cos(StrictMath.toRadians(yaw));
		    player.motionZ = forward * speed *  StrictMath.cos(StrictMath.toRadians(yaw))
		                   - strafe  * speed * -StrictMath.sin(StrictMath.toRadians(yaw));
		}
	    public static double getJumpBoost(double jumpHeight) {
	        if (mc.thePlayer.isPotionActive(Potion.jump)) {
	            final int amplifier = mc.thePlayer.getActivePotionEffect(Potion.jump).getAmplifier();
	            jumpHeight += (amplifier + 1) * 0.1f;
	        }
	        return jumpHeight;
	    }
	

	public static void setSpeed(final float speed) {
		mc.thePlayer.motionX = -(Math.sin(Math.toRadians(getDirection())) * speed);
		mc.thePlayer.motionZ = Math.cos(Math.toRadians(getDirection())) * speed;
	}

}
