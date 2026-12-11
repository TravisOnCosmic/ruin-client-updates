package client.ashido.impl.modules.render;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.opengl.GL11;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.impl.events.BobWorldEvent;
import client.ashido.impl.events.RenderEvent;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemEgg;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemSnowball;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

public class Trajectories extends BaseModule {
	
	public Trajectories() {
		setType(Type.RENDER);
	}
	
	@EventImpl(4)
	public void onBobbing(BobWorldEvent e) {
		e.setCancelled(true);
	}
	
	@EventImpl
	public void onRender(RenderEvent.RenderWorldEvent e) {
        boolean bow = false;
        boolean potion = false;
        if (mc.thePlayer.getHeldItem() == null) {
            return;
        }
        if ((!(mc.thePlayer.getHeldItem().getItem() instanceof ItemBow) || !mc.thePlayer.isUsingItem()) && !(mc.thePlayer.getHeldItem().getItem() instanceof ItemSnowball) && !(mc.thePlayer.getHeldItem().getItem() instanceof ItemEnderPearl) && !(mc.thePlayer.getHeldItem().getItem() instanceof ItemEgg) && (!(mc.thePlayer.getHeldItem().getItem() instanceof ItemPotion) || !ItemPotion.isSplash(mc.thePlayer.getHeldItem().getItemDamage()))) {
            return;
        }
        bow = (mc.thePlayer.getHeldItem().getItem() instanceof ItemBow);
        potion = (mc.thePlayer.getHeldItem().getItem() instanceof ItemPotion);
        final float throwingYaw = mc.thePlayer.rotationYaw;
        final float throwingPitch = mc.thePlayer.rotationPitch;
        double posX = mc.getRenderManager().renderPosX - MathHelper.cos(throwingYaw / 180.0f * 3.141593f) * 0.16f;
        double posY = mc.getRenderManager().renderPosY + mc.thePlayer.getEyeHeight() - 0.1000000014901161;
        double posZ = mc.getRenderManager().renderPosZ - MathHelper.sin(throwingYaw / 180.0f * 3.141593f) * 0.16f;
        double motionX = -MathHelper.sin(throwingYaw / 180.0f * 3.141593f) * MathHelper.cos(throwingPitch / 180.0f * 3.141593f) * (bow ? 1.0 : 0.4);
        double motionY = -MathHelper.sin((throwingPitch - (potion ? 20 : 0)) / 180.0f * 3.141593f) * (bow ? 1.0 : 0.4);
        double motionZ = MathHelper.cos(throwingYaw / 180.0f * 3.141593f) * MathHelper.cos(throwingPitch / 180.0f * 3.141593f) * (bow ? 1.0 : 0.4);
        final int var6 = 72000 - mc.thePlayer.getItemInUseCount();
        float power = var6 / 20.0f;
        power = (power * power + power * 2.0f) / 3.0f;
        if (power < 0.1) {
            return;
        }
        if (power > 1.0f) {
            power = 1.0f;
        }
        final float distance = MathHelper.sqrt_double(motionX * motionX + motionY * motionY + motionZ * motionZ);
        motionX /= distance;
        motionY /= distance;
        motionZ /= distance;
        motionX *= (bow ? (power * 2.0f) : 1.0f) * (potion ? 0.5 : 1.5);
        motionY *= (bow ? (power * 2.0f) : 1.0f) * (potion ? 0.5 : 1.5);
        motionZ *= (bow ? (power * 2.0f) : 1.0f) * (potion ? 0.5 : 1.5);
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glEnable(3553);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 200.0f, 0.0f);
        GL11.glDisable(2896);
        GL11.glEnable(2848);
        GL11.glDisable(2929);
        GL11.glPushMatrix();
        GL11.glColor4f(0.5f, 1.0f, 1.0f, 0.9f);
        GL11.glDisable(3553);
        GL11.glDepthMask(false);
        GL11.glBlendFunc(770, 771);
        GL11.glEnable(3042);
        GL11.glLineWidth(2.0f);
        GL11.glBegin(3);
        boolean hasLanded = false;
        final Entity hitEntity = null;
        MovingObjectPosition landingPosition = null;
        while (!hasLanded && posY > 0.0) {
            final Vec3 present = new Vec3(posX, posY, posZ);
            final Vec3 future = new Vec3(posX + motionX, posY + motionY, posZ + motionZ);
            final MovingObjectPosition possibleLandingStrip = mc.theWorld.rayTraceBlocks(present, future, false, true, false);
            if (possibleLandingStrip != null) {
                if (possibleLandingStrip.typeOfHit != MovingObjectPosition.MovingObjectType.MISS) {
                    landingPosition = possibleLandingStrip;
                    hasLanded = true;
                }
            }
            else {
                final Entity entityHit = this.getEntityHit(bow, present, future);
                if (entityHit != null) {
                    landingPosition = new MovingObjectPosition(entityHit);
                    hasLanded = true;
                }
            }
            posX += motionX;
            posY += motionY;
            posZ += motionZ;
            final float motionAdjustment = 0.99f;
            motionX *= motionAdjustment;
            motionY *= motionAdjustment;
            motionZ *= motionAdjustment;
            motionY -= (potion ? 0.05 : (bow ? 0.05 : 0.03));
            final double n = posX;
            final double n2 = n - mc.getRenderManager().renderPosX;
            final double n3 = posY;
            final double n4 = n3 - mc.getRenderManager().renderPosY;
            final double n5 = posZ;
            GL11.glVertex3d(n2, n4, n5 - mc.getRenderManager().renderPosZ);
        }
        GL11.glEnd();
        GL11.glPushMatrix();
        final double n6 = posX;
        final double n7 = n6 - mc.getRenderManager().renderPosX;
        final double n8 = posY;
        final double n9 = n8 - mc.getRenderManager().renderPosY;
        final double n10 = posZ;
        GL11.glTranslated(n7, n9, n10 - mc.getRenderManager().renderPosZ);
        if (landingPosition != null && landingPosition.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            final int land = landingPosition.sideHit.getIndex();
            if (land == 1) {
                GL11.glRotatef(180.0f, 1.0f, 0.0f, 0.0f);
            }
            else if (land == 2) {
                GL11.glRotatef(90.0f, 1.0f, 0.0f, 0.0f);
            }
            else if (land == 3) {
                GL11.glRotatef(-90.0f, 1.0f, 0.0f, 0.0f);
            }
            else if (land == 4) {
                GL11.glRotatef(-90.0f, 0.0f, 0.0f, 1.0f);
            }
            else if (land == 5) {
                GL11.glRotatef(90.0f, 0.0f, 0.0f, 1.0f);
            }
            GL11.glRotatef(-90.0f, 1.0f, 0.0f, 0.0f);
            GL11.glScalef(0.05f, 0.05f, 0.05f);
            RenderUtils.drawOutlineRect(-8.25f, -8.25f, 8.25f, 8.25f, -15636856);
            RenderUtils.drawGradientRect(-8.25, -8.25, 8.25, 8.25, 1712416375, 1712416392);
        }
        GL11.glPopMatrix();
        if (landingPosition != null && landingPosition.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
            final double n11 = -mc.getRenderManager().renderPosX;
            final double n12 = -mc.getRenderManager().renderPosY;
            GL11.glTranslated(n11, n12, -mc.getRenderManager().renderPosZ);
            RenderUtils.drawOutlineForEntity(landingPosition.entityHit.getEntityBoundingBox().expand(0.035, 0.0, 0.035).offset(0.0, 0.1, 0.0), 1.0f, 0.1f, 0.6f, 0.8f, 0.9f);
            final double renderPosX = mc.getRenderManager().renderPosX;
            final double renderPosY = mc.getRenderManager().renderPosY;
            GL11.glTranslated(renderPosX, renderPosY, mc.getRenderManager().renderPosZ);
        }
        GL11.glDisable(3042);
        GL11.glDepthMask(true);
        GL11.glEnable(3553);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glEnable(2929);
        GL11.glDisable(2848);
        GL11.glPopMatrix();
	}
	
    public List<EntityLivingBase> getEntities() {
        final List<EntityLivingBase> ret = new ArrayList();
        for (final Entity e : mc.theWorld.loadedEntityList) {
            if (e != mc.thePlayer && e instanceof EntityLivingBase) {
                ret.add((EntityLivingBase)e);
            }
        }
        return ret;
    }
    
    public Entity getEntityHit(final boolean bow, final Vec3 vecOrig, final Vec3 vecNew) {
        for (final Object o : this.getEntities()) {
            final EntityLivingBase entity = (EntityLivingBase)o;
            if (entity != mc.thePlayer) {
                final float expander = 0.2f;
                final AxisAlignedBB bounding2 = entity.getEntityBoundingBox().expand(expander, expander, expander);
                final MovingObjectPosition possibleEntityLanding = bounding2.calculateIntercept(vecOrig, vecNew);
                if (possibleEntityLanding != null) {
                    return entity;
                }
                continue;
            }
        }
        return null;
    }
}
