package client.ashido.base.utilities;

import java.util.*;

import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.client.*;
import net.minecraft.util.*;
import net.minecraft.entity.*;

public class AngleUtils
{
    private static Random random;
    private static Minecraft mc;
    
    static {
        AngleUtils.random = new Random();
        AngleUtils.mc = Minecraft.getMinecraft();
    }
    
    public static double getFOVTo(final Entity ent) {
        final double x = ent.posX - AngleUtils.mc.thePlayer.posX;
        final double z = ent.posZ - AngleUtils.mc.thePlayer.posZ;
        final double h = AngleUtils.mc.thePlayer.posY + AngleUtils.mc.thePlayer.getEyeHeight() - (ent.posY + ent.getEyeHeight());
        final double h2 = Math.sqrt(x * x + z * z);
        final float yaw = (float)(Math.atan2(z, x) * 180.0 / 3.141592653589793) - 90.0f;
        final float pitch = (float)(Math.atan2(h, h2) * 180.0 / 3.141592653589793);
        final double xDist = getDistanceBetweenAngles(yaw, AngleUtils.mc.thePlayer.rotationYaw % 360.0f);
        final double yDist = getDistanceBetweenAngles(pitch, AngleUtils.mc.thePlayer.rotationPitch % 360.0f);
        return Math.sqrt(xDist * xDist + yDist * yDist);
    }
    
    public static double getFOVTo(final Entity ent, final float yaw, final float pitch) {
        final double x = ent.posX - AngleUtils.mc.thePlayer.posX;
        final double z = ent.posZ - AngleUtils.mc.thePlayer.posZ;
        final double h = AngleUtils.mc.thePlayer.posY + AngleUtils.mc.thePlayer.getEyeHeight() - (ent.posY + ent.getEyeHeight());
        final double h2 = Math.sqrt(x * x + z * z);
        final float yaw2 = (float)(Math.atan2(z, x) * 180.0 / 3.141592653589793) - 90.0f;
        final float pitch2 = (float)(Math.atan2(h, h2) * 180.0 / 3.141592653589793);
        final double xDist = getDistanceBetweenAngles(yaw, yaw2 % 360.0f);
        final double yDist = getDistanceBetweenAngles(pitch, pitch2 % 360.0f);
        return Math.sqrt(xDist * xDist + yDist * yDist);
    }
    
    public static double getFOVTo(final Entity ent, final PlayerTickEvent e) {
        final double x = ent.posX - e.getPosX();
        final double z = ent.posZ - e.getPosZ();
        final double h = e.getPosY() + AngleUtils.mc.thePlayer.getEyeHeight() - (ent.posY + ent.getEyeHeight());
        final double h2 = Math.sqrt(x * x + z * z);
        final float yaw = (float)(Math.atan2(z, x) * 180.0 / 3.141592653589793) - 90.0f;
        final float pitch = (float)(Math.atan2(h, h2) * 180.0 / 3.141592653589793);
        final double xDist = getDistanceBetweenAngles(yaw, e.getYaw() % 360.0f);
        final double yDist = getDistanceBetweenAngles(pitch, e.getPitch() % 360.0f);
        return Math.sqrt(xDist * xDist + yDist * yDist);
    }
    
    public static float getPitchChange(final Entity entity) {
        final double deltaX = entity.posX - Minecraft.getMinecraft().thePlayer.posX;
        final double deltaZ = entity.posZ - Minecraft.getMinecraft().thePlayer.posZ;
        final double deltaY = entity.posY - 2.2 + entity.getEyeHeight() - Minecraft.getMinecraft().thePlayer.posY;
        final double distanceXZ = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ);
        final double pitchToEntity = -Math.toDegrees(Math.atan(deltaY / distanceXZ));
        return -MathHelper.wrapAngleTo180_float(Minecraft.getMinecraft().thePlayer.rotationPitch - (float)pitchToEntity) - 2.5f;
    }
    
    public static float getYawChange(final Entity entity) {
        final double deltaX = entity.posX - Minecraft.getMinecraft().thePlayer.posX;
        final double deltaZ = entity.posZ - Minecraft.getMinecraft().thePlayer.posZ;
        double yawToEntity = 0.0;
        if (deltaZ < 0.0 && deltaX < 0.0) {
            yawToEntity = 90.0 + Math.toDegrees(Math.atan(deltaZ / deltaX));
        }
        else if (deltaZ < 0.0 && deltaX > 0.0) {
            yawToEntity = -90.0 + Math.toDegrees(Math.atan(deltaZ / deltaX));
        }
        else {
            yawToEntity = Math.toDegrees(-Math.atan(deltaX / deltaZ));
        }
        return MathHelper.wrapAngleTo180_float(-(Minecraft.getMinecraft().thePlayer.rotationYaw - (float)yawToEntity));
    }
    
    public static float[] getRotations(final Entity entity, final boolean predict, final double yOffset) {
        if (entity == null) {
            return new float[] { AngleUtils.mc.thePlayer.rotationYaw, AngleUtils.mc.thePlayer.rotationPitch };
        }
        final double x = (predict ? (entity.posX - entity.prevPosX) : 0.0) + entity.posX;
        final double z = (predict ? (entity.posZ - entity.prevPosZ) : 0.0) + entity.posZ;
        final double diffX = x - AngleUtils.mc.thePlayer.posX;
        double diffY;
        if (entity instanceof EntityLivingBase) {
            diffY = entity.posY + entity.getEyeHeight() * 0.9 + yOffset - (AngleUtils.mc.thePlayer.posY + AngleUtils.mc.thePlayer.getEyeHeight());
        }
        else {
            diffY = (entity.boundingBox.minY + entity.boundingBox.maxY) / 2.0 - (AngleUtils.mc.thePlayer.posY + AngleUtils.mc.thePlayer.getEyeHeight());
        }
        final double diffZ = z - AngleUtils.mc.thePlayer.posZ;
        final double dist = MathHelper.sqrt_double(diffX * diffX + diffZ * diffZ);
        final float yaw = (float)(Math.atan2(diffZ, diffX) * 180.0 / 3.141592653589793) - 90.0f;
        final float pitch = (float)(-(Math.atan2(diffY, dist) * 180.0 / 3.141592653589793));
        return new float[] { AngleUtils.mc.thePlayer.rotationYaw + MathHelper.wrapAngleTo180_float(yaw - AngleUtils.mc.thePlayer.rotationYaw), AngleUtils.mc.thePlayer.rotationPitch + MathHelper.wrapAngleTo180_float(pitch - AngleUtils.mc.thePlayer.rotationPitch) };
    }
    
    public static float[] bowRotations(final Entity entity) {
        if (entity == null) {
            return new float[] { AngleUtils.mc.thePlayer.rotationYaw, AngleUtils.mc.thePlayer.rotationPitch };
        }
        final double x = (entity.posX - entity.prevPosX) * AngleUtils.mc.thePlayer.getDistanceToEntity(entity) / 2.6 + entity.posX;
        final double z = (entity.posZ - entity.prevPosZ) * AngleUtils.mc.thePlayer.getDistanceToEntity(entity) / 2.6 + entity.posZ;
        final double diffX = x - AngleUtils.mc.thePlayer.posX;
        double diffY;
        if (entity instanceof EntityLivingBase) {
            diffY = entity.posY + 0.5 - (AngleUtils.mc.thePlayer.posY + AngleUtils.mc.thePlayer.getEyeHeight()) + AngleUtils.mc.thePlayer.getDistanceToEntity(entity) / 9.0f;
        }
        else {
            diffY = (entity.boundingBox.minY + entity.boundingBox.maxY) / 2.0 - (AngleUtils.mc.thePlayer.posY + AngleUtils.mc.thePlayer.getEyeHeight());
        }
        final double diffZ = z - AngleUtils.mc.thePlayer.posZ;
        final double dist = MathHelper.sqrt_double(diffX * diffX + diffZ * diffZ);
        final float yaw = (float)(Math.atan2(diffZ, diffX) * 180.0 / 3.141592653589793) - 90.0f;
        final float pitch = (float)(-(Math.atan2(diffY, dist) * 180.0 / 3.141592653589793));
        return new float[] { AngleUtils.mc.thePlayer.rotationYaw + MathHelper.wrapAngleTo180_float(yaw - AngleUtils.mc.thePlayer.rotationYaw), AngleUtils.mc.thePlayer.rotationPitch + MathHelper.wrapAngleTo180_float(pitch - AngleUtils.mc.thePlayer.rotationPitch) };
    }
    
    public static float getDistanceBetweenAngles(final float angle1, final float angle2) {
        float angle3 = Math.abs(angle1 - angle2) % 360.0f;
        if (angle3 > 180.0f) {
            angle3 = 360.0f - angle3;
        }
        return angle3;
    }
    
    public static float[] getRotations(final Entity entity) {
        final double positionX = entity.posX - Minecraft.getMinecraft().thePlayer.posX;
        final double positionZ = entity.posZ - Minecraft.getMinecraft().thePlayer.posZ;
        final double positionY = entity.posY + entity.getEyeHeight() / 2.0f - (Minecraft.getMinecraft().thePlayer.posY + Minecraft.getMinecraft().thePlayer.getEyeHeight());
        final double positions = MathHelper.sqrt_double(positionX * positionX + positionZ * positionZ);
        final float yaw = (float)(Math.atan2(positionZ, positionX) * 180.0 / 3.141592653589793) - 90.0f;
        final float pitch = (float)(-(Math.atan2(positionY, positions) * 180.0 / 3.141592653589793));
        return new float[] { yaw, pitch };
    }
    
    private static float getAnglePitch(float original, float rotation) {
        original = normalizeAnglePitch(original);
        rotation = normalizeAnglePitch(rotation);
        float fixed = Math.abs(original - rotation);
        if (fixed < 0.0f) {
            fixed += 180.0f;
        }
        return fixed;
    }
    
    public static float normalizeAngleYaw(float ang) {
        while (ang > 180.0f) {
            ang -= 360.0f;
        }
        while (ang < -180.0f) {
            ang += 360.0f;
        }
        return ang;
    }
    
    private static float normalizeAnglePitch(float ang) {
        while (ang < -90.0f) {
            ang = -90.0f;
        }
        while (ang > 90.0f) {
            ang = 90.0f;
        }
        return ang;
    }
    
    private static float[] normalizeAngles(final float[] angles) {
        return new float[] { normalizeAngleYaw(angles[0]), normalizeAnglePitch(angles[1]) };
    }
    
    public static float[] getRotations(final Entity entity, final double x, final double y, final double z, final boolean lockedPitch, final PlayerTickEvent e) {
        final double difX = entity.posX - Minecraft.getMinecraft().thePlayer.posX + x;
        final double difZ = entity.posZ - Minecraft.getMinecraft().thePlayer.posZ + z;
        final float yaw = (float)(Math.atan2(difZ, difX) * 180.0 / 3.141592653589793) - 90.0f;
        final double difY = entity.posY - (Minecraft.getMinecraft().thePlayer.posY + Minecraft.getMinecraft().thePlayer.getEyeHeight()) + y;
        final double helper = Math.sqrt(difX * difX + difZ * difZ);
        final float pitch = (float)(-(Math.atan2(difY, helper) * 180.0 / 3.141592653589793));
        float yaw2 = 0.0f;
        float pitch2 = 0.0f;
        final Random rand = new Random();
        final boolean isAbove = AngleUtils.mc.thePlayer.posY >= entity.posY + 1.0;
        if (rand.nextBoolean()) {
            e.setPitch(normalizeAnglePitch(AngleUtils.mc.thePlayer.rotationPitch + rand.nextFloat() * 4.0f));
        }
        else {
            e.setYaw(normalizeAnglePitch(AngleUtils.mc.thePlayer.rotationPitch - rand.nextFloat() * 2.0f));
        }
        if (rand.nextBoolean()) {
            e.setYaw(normalizeAngleYaw(e.getYaw() + rand.nextFloat() * (int)MathUtils.random(2.0, 4.0)));
        }
        else {
            e.setYaw(normalizeAngleYaw(e.getYaw() - rand.nextFloat() * (int)MathUtils.random(2.0, 4.0)));
        }
        final float top = (float)(isAbove ? 2 : 5);
        final float bottom = (float)(isAbove ? 5 : 15);
        final float left = 5.0f;
        final float right = 5.0f;
        if (e.getPitch() > pitch - top) {
            pitch2 = pitch - top;
        }
        else if (e.getPitch() >= pitch - bottom) {
            pitch2 = e.getPitch();
        }
        if (e.getPitch() < pitch - bottom) {
            pitch2 = pitch - bottom;
        }
        else if (e.getPitch() <= pitch - top) {
            pitch2 = e.getPitch();
        }
        if (e.getYaw() > yaw + right) {
            yaw2 = yaw + 5.0f;
        }
        else if (e.getYaw() >= yaw - left) {
            yaw2 = e.getYaw();
        }
        if (e.getYaw() < yaw - left) {
            yaw2 = yaw - 5.0f;
        }
        else if (e.getYaw() <= yaw + right) {
            yaw2 = e.getYaw();
        }
        return new float[] { yaw2, pitch2 };
    }
    
    private static float[] getRotations(final Entity entity, final boolean lockedPitch, final PlayerTickEvent e) {
        return getRotations(entity, 0.0, entity.getEyeHeight() / 2.0f, 0.0, lockedPitch, e);
    }
    
    private static float[] getAngle(float[] original, float[] rotations, final float turnRate) {
        final float distanceToAngle = getAngle(original, rotations);
        final float[] newAngle = { 0.0f, 0.0f };
        original = normalizeAngles(original);
        rotations = normalizeAngles(rotations);
        if (distanceToAngle < turnRate) {
            return rotations;
        }
        final float oldYaw = original[0];
        final float newYaw = rotations[0];
        final float distanceYaw = Math.abs((oldYaw > newYaw) ? (oldYaw - newYaw) : (newYaw - oldYaw));
        if (distanceYaw > turnRate) {
            if (oldYaw > newYaw) {
                newAngle[0] = oldYaw + ((distanceYaw >= 180.0f) ? turnRate : (-turnRate));
            }
            else if (oldYaw < newYaw) {
                newAngle[0] = oldYaw + ((distanceYaw >= 180.0f) ? (-turnRate) : turnRate);
            }
        }
        else {
            newAngle[0] = newYaw;
        }
        if (getAnglePitch(original[1], rotations[1]) < turnRate) {
            newAngle[1] = rotations[1];
        }
        else if (original[1] > rotations[1]) {
            newAngle[1] = original[1] - turnRate;
        }
        else {
            newAngle[1] = original[1] + turnRate;
        }
        return newAngle;
    }
    
    public static boolean faceTarget(final Entity ent, final float turnRate, final PlayerTickEvent e) {
        final double difX = ent.posX - Minecraft.getMinecraft().thePlayer.posX;
        final double difZ = ent.posZ - Minecraft.getMinecraft().thePlayer.posZ;
        final double difY = ent.posY - (Minecraft.getMinecraft().thePlayer.posY + Minecraft.getMinecraft().thePlayer.getEyeHeight()) + ent.getEyeHeight() / 2.0f;
        final double helper = Math.sqrt(difX * difX + difZ * difZ);
        final float yaw = (float)(Math.atan2(difZ, difX) * 180.0 / 3.141592653589793) - 90.0f;
        final float pitch = (float)(-(Math.atan2(difY, helper) * 180.0 / 3.141592653589793));
        e.setYaw(e.getYaw() + RotationSteps.yawDelta(yaw, e.getYaw(), turnRate));
        e.setPitch(MathHelper.clamp_float(e.getPitch()
                + RotationSteps.pitchDelta(pitch, e.getPitch(), turnRate), -90.0f, 90.0f));
        return Math.abs(MathHelper.wrapAngleTo180_float(yaw - e.getYaw())) <= 6.0f
                && Math.abs(pitch - e.getPitch()) <= 6.0f;
    }
    
    private static float getAngle(final float[] original, final float[] rotations) {
        final float curYaw = normalizeAngle(original[0]);
        rotations[0] = normalizeAngle(rotations[0]);
        final float curPitch = normalizeAngle(original[1]);
        rotations[1] = normalizeAngle(rotations[1]);
        final float fixedYaw = normalizeAngle(curYaw - rotations[0]);
        final float fixedPitch = normalizeAngle(curPitch - rotations[1]);
        return Math.abs(normalizeAngle(fixedYaw) + Math.abs(fixedPitch));
    }
    
    private static float normalizeAngle(final float angle) {
        return MathHelper.wrapAngleTo180_float((angle + 180.0f) % 360.0f - 180.0f);
    }
    
    private static float getAngle(final float[] rotations) {
        return getAngle(new float[] { Minecraft.getMinecraft().thePlayer.rotationYaw, Minecraft.getMinecraft().thePlayer.rotationPitch }, rotations);
    }
    
    private static float getFOV(final Entity entity) {
        final double x = entity.posX - AngleUtils.mc.thePlayer.posX;
        final double z = entity.posZ - AngleUtils.mc.thePlayer.posZ;
        final double h = AngleUtils.mc.thePlayer.posY + AngleUtils.mc.thePlayer.getEyeHeight() - (entity.posY + entity.getEyeHeight());
        final double h2 = Math.sqrt(x * x + z * z);
        final float yaw = (float)(Math.atan2(z, x) * 180.0 / 3.141592653589793) - 90.0f;
        final float pitch = (float)(Math.atan2(h, h2) * 180.0 / 3.141592653589793);
        final double xDist = getDistanceBetweenAngles(yaw, AngleUtils.mc.thePlayer.rotationYaw % 360.0f);
        final double yDist = getDistanceBetweenAngles(pitch, AngleUtils.mc.thePlayer.rotationPitch % 360.0f);
        final double dist = Math.sqrt(xDist * xDist + yDist * yDist);
        return (float)dist;
    }
}
