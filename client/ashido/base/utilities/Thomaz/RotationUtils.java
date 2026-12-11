package client.ashido.base.utilities.Thomaz;

import client.ashido.base.utilities.MathUtils;
import net.minecraft.client.*;
import net.minecraft.util.*;
import net.minecraft.client.entity.*;
import net.minecraft.entity.*;

public final class RotationUtils
{
    private static final Minecraft mc;
    
    public static float[] getRotations(final double posX, final double posY, final double posZ) {
        final EntityPlayerSP player = RotationUtils.mc.thePlayer;
        final double x = posX - player.posX;
        final double y = posY - (player.posY + player.getEyeHeight());
        final double z = posZ - player.posZ;
        final double dist = MathHelper.sqrt_double(x * x + z * z);
        final float yaw = (float)(Math.atan2(z, x) * 180.0 / 3.141592653589793) - 90.0f;
        final float pitch = (float)(-(Math.atan2(y, dist) * 180.0 / 3.141592653589793));
        return new float[] { yaw, pitch };
    }
    
    public static float[] getRotationsEntity(final EntityLivingBase entity) {
        if (RotationUtils.mc.thePlayer.isMoving()) {
            return getRotations(entity.posX + MathUtils.random(0.03, -0.03), entity.posY + entity.getEyeHeight() - 0.4 + MathUtils.random(0.07, -0.07), entity.posZ + MathUtils.random(0.03, -0.03));
        }
        return getRotations(entity.posX, entity.posY + entity.getEyeHeight() - 0.4, entity.posZ);
    }
    
    static {
        mc = Minecraft.getMinecraft();
    }
}