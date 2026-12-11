package client.ashido.impl.modules.render;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Iterator;

import org.lwjgl.opengl.GL11;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.target.Friend;
import client.ashido.base.target.Targets;
import client.ashido.base.utilities.ColorUtils;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.RenderEvent;
import client.ashido.impl.modules.combat.KillAura;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;

public class NameTags extends BaseModule 
{
	private String healthColor;
	
    public static ModeValue mode = new ModeValue("Mode", new String[] {"Ruin", "Skeet"}, "Ruin");
    public static OptionValue armor = new OptionValue("Armor", true);
    public static SliderValue tagScale = new SliderValue("Scale", .1f, .1f, 6, .1f);
    public static OptionValue enchants = new OptionValue("Enchants", false);
    public static OptionValue box = new OptionValue("Box", true);
    
	public NameTags() {
		setEnabled(true);
		setType(Type.RENDER);
		setName("PlayerESP");
		addValue(mode);
		addValue(armor);
		addValue(tagScale);
		addValue(box);
		addValue(enchants);
	}

	private int getPing(final EntityLivingBase e) {
		if (e instanceof EntityOtherPlayerMP) {
			try {
				return mc.thePlayer.sendQueue.getPlayerInfo(e.getUniqueID()).getResponseTime();
			} catch (Exception var3) {
				return 0;
			}
		}
		return 0;
	}

	@EventImpl(4)
	public void renderOldNameTag(final RenderEvent.RenderNameEvent e) {
		if (e.getEntity() instanceof EntityPlayer) {
			e.setCancelled(true);
		} else if (e.getEntity() instanceof EntityBat && e.getEntity().hasCustomName()) {
			EntityBat bat = (EntityBat) e.getEntity();
			if ("Skeet".equals(mode.getMode())) {
				drawSkeetTag(bat, e.getX(), e.getY() + bat.height + 0.5D, e.getZ());
				e.setCancelled(true);
				return;
			}
			String name = bat.getDisplayName().getFormattedText();
			float hearts = bat.getHealth() / 2.0F;
			String color = hearts < 3.0F ? "\u00a7c" : hearts < 5.0F ? "\u00a76" : "\u00a72";
			String label = name + " " + color + new DecimalFormat("#.#").format(hearts);
			float distance = mc.thePlayer.getDistanceToEntity(bat);
			if (distance > 128.0F) return;
			float scale = Math.min(0.09F, Math.max(0.035F,
					tagScale.getValue() * 0.033F + distance * 0.0004F));
			GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
			GlStateManager.pushMatrix();
			try {
				GlStateManager.translate(e.getX(), e.getY() + bat.height + 0.5D, e.getZ());
				GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
				GlStateManager.rotate(mc.getRenderManager().playerViewX, 1.0F, 0.0F, 0.0F);
				GlStateManager.scale(-scale, -scale, scale);
				GlStateManager.disableLighting();
				GlStateManager.disableDepth();
				GlStateManager.enableBlend();
				GlStateManager.enableTexture2D();
				GlStateManager.depthMask(false);
				mc.fontRendererObj.drawString(label,
						-mc.fontRendererObj.getStringWidth(label) / 2.0F, 0.0F, 0xFFFFFFFF, true);
			} finally {
				GlStateManager.popMatrix();
				GL11.glPopAttrib();
				GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			}
			e.setCancelled(true);
		}
	}

	@EventImpl(4)
	public void renderWorld(final RenderEvent.RenderWorldEvent e) {
			for (final Object i : mc.theWorld.loadedEntityList) {
				if (i instanceof EntityPlayer) {
					final EntityPlayer entity = (EntityPlayer) i;
					if (entity.getName().equals(mc.thePlayer.getName())) {
						continue;
					}
					final float posX = (float) ((float) entity.lastTickPosX
							+ (entity.posX - entity.lastTickPosX) * mc.timer.renderPartialTicks);
					final float posY = (float) ((float) entity.lastTickPosY
							+ (entity.posY - entity.lastTickPosY) * mc.timer.renderPartialTicks);
					final float posZ = (float) ((float) entity.lastTickPosZ
							+ (entity.posZ - entity.lastTickPosZ) * mc.timer.renderPartialTicks);
					GlStateManager.enableRescaleNormal();
					if ("Skeet".equals(mode.getMode())) {
						if (box.getValue()) {
							drawSkeetBox(entity, posX - mc.getRenderManager().renderPosX,
								posY - mc.getRenderManager().renderPosY,
								posZ - mc.getRenderManager().renderPosZ);
						}
						drawSkeetTag(entity, posX - mc.getRenderManager().renderPosX,
								posY - mc.getRenderManager().renderPosY + entity.height + 0.55D,
								posZ - mc.getRenderManager().renderPosZ);
					} else {
						drawPlayer(entity, posX - mc.getRenderManager().renderPosX,
								posY - mc.getRenderManager().renderPosY + entity.height + 0.550000011920929,
								posZ - mc.getRenderManager().renderPosZ);
					}
					GlStateManager.disableRescaleNormal();
				}
			}
	}

	   private void renderArmor(final EntityPlayer e) {
	        final ItemStack helmet = e.inventory.armorItemInSlot(3);
	        final ItemStack chest = e.inventory.armorItemInSlot(2);
	        final ItemStack legs = e.inventory.armorItemInSlot(1);
	        final ItemStack boots = e.inventory.armorItemInSlot(0);
	        final ItemStack currentItem = e.inventory.getCurrentItem();
	        int startY = 20;
	        int startYT = 7;
	        int startYT2 = 41;
	        final int startX = box.getValue() ? (enchants.getValue() ? 50 : 40) : (enchants.getValue() ? 40 : 30);
	        final int spacing = 20;
	        final int spacingT = 21;
	        GlStateManager.pushMatrix();
	        try {
	        GlStateManager.depthMask(true);
	        RenderHelper.enableGUIStandardItemLighting();
	        mc.getRenderItem().zLevel = -100.0f;
	        GlStateManager.disableLighting();
	        GlStateManager.disableDepth();
	        GlStateManager.disableBlend();
	        GlStateManager.enableLighting();
	        GlStateManager.enableDepth();
	        GlStateManager.disableLighting();
	        GlStateManager.disableDepth();
	        GlStateManager.disableAlpha();
	        GlStateManager.disableAlpha();
	        GlStateManager.disableBlend();
	        GlStateManager.enableBlend();
	        GlStateManager.enableAlpha();
	        GlStateManager.enableAlpha();
	        GlStateManager.enableLighting();
	        GlStateManager.enableDepth();
	        String s = "";
	        String healthColor = "";
	        if (helmet != null) {
	            GL11.glPushMatrix();
	            GL11.glScalef(0.8f, 0.8f, 0.8f);
	            mc.getRenderItem().renderItemIntoGUI(helmet, startX, startY);
	            GL11.glPopMatrix();
	            if (enchants.getValue()) {
	                GL11.glPushMatrix();
	                RenderHelper.disableStandardItemLighting();
	                final int pLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.protection.effectId, helmet);
	                final int tLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.thorns.effectId, helmet);
	                final int uLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.unbreaking.effectId, helmet);
	                int y = 0;
	                GL11.glScalef(0.5f, 0.5f, 0.5f);
	                if (pLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Prot" + pLevel, startX - 7, startYT2 + y);
	                    y += 9;
	                }
	                if (uLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Ub" + uLevel, startX - 7, startYT2 + y);
	                    y += 9;
	                }
	                if (tLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Thorns" + tLevel, startX - 7, startYT2 + y);
	                }
	                GL11.glPopMatrix();
	            }
	            if (helmet.getItem().isDamageable()) {
	                final int max = helmet.getMaxDamage();
	                final int current = helmet.getMaxDamage() - helmet.getItemDamage();
	                final double onePercent = max / 100;
	                final double currentPercent = onePercent * current;
	                if (current >= onePercent * 85.0) {
	                    healthColor = "§2";
	                }
	                if (current <= onePercent * 85.0) {
	                    healthColor = "§a";
	                }
	                if (current <= onePercent * 50.0) {
	                    healthColor = "§6";
	                }
	                if (current <= onePercent * 25.0) {
	                    healthColor = "§c";
	                }
	                if (current <= onePercent * 5.0) {
	                    healthColor = "§4";
	                }
	                s = String.valueOf(healthColor) + String.valueOf(helmet.getMaxDamage() - helmet.getItemDamage());
	                GL11.glPushMatrix();
	                GL11.glScalef(0.75f, 0.75f, 0.75f);
	                mc.fontRendererObj.drawStringWithShadow(s, (float)(startX + 25), (float)(startYT + 20), -1);
	                GL11.glPopMatrix();
	            }
	            startY += spacing;
	            startYT += spacingT;
	            startYT2 += 30;
	        }
	        if (chest != null && chest.getItem().isDamageable()) {
	            GL11.glPushMatrix();
	            GL11.glScalef(0.8f, 0.8f, 0.8f);
	            mc.getRenderItem().renderItemIntoGUI(chest, startX, startY);
	            GL11.glPopMatrix();
	            if (enchants.getValue()) {
	                GL11.glPushMatrix();
	                RenderHelper.disableStandardItemLighting();
	                final int pLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.protection.effectId, chest);
	                final int tLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.thorns.effectId, chest);
	                final int uLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.unbreaking.effectId, chest);
	                int y = 0;
	                GL11.glScalef(0.5f, 0.5f, 0.5f);
	                if (pLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Prot" + pLevel, startX - 7, startYT2 + y);
	                    y += 9;
	                }
	                if (uLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Ub" + uLevel, startX - 7, startYT2 + y);
	                    y += 9;
	                }
	                if (tLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Thorns" + tLevel, startX - 7, startYT2 + y);
	                }
	                GL11.glPopMatrix();
	            }
	            final int max = chest.getMaxDamage();
	            final int current = chest.getMaxDamage() - chest.getItemDamage();
	            final double onePercent = max / 100;
	            final double currentPercent = onePercent * current;
	            if (current >= onePercent * 85.0) {
	                healthColor = "§2";
	            }
	            if (current <= onePercent * 85.0) {
	                healthColor = "§a";
	            }
	            if (current <= onePercent * 50.0) {
	                healthColor = "§6";
	            }
	            if (current <= onePercent * 25.0) {
	                healthColor = "§c";
	            }
	            if (current <= onePercent * 5.0) {
	                healthColor = "§4";
	            }
	            s = String.valueOf(healthColor) + String.valueOf(chest.getMaxDamage() - chest.getItemDamage());
	            GL11.glPushMatrix();
	            GL11.glScalef(0.75f, 0.75f, 0.75f);
	            mc.fontRendererObj.drawStringWithShadow(s, (float)(startX + 25), (float)(startYT + 20), -1);
	            GL11.glPopMatrix();
	            startY += spacing;
	            startYT += spacingT;
	            startYT2 += 30;
	        }
	        if (legs != null && legs.getItem().isDamageable()) {
	            GL11.glPushMatrix();
	            GL11.glScalef(0.8f, 0.8f, 0.8f);
	            mc.getRenderItem().renderItemIntoGUI(legs, startX, startY);
	            GL11.glPopMatrix();
	            if (enchants.getValue()) {
	                GL11.glPushMatrix();
	                RenderHelper.disableStandardItemLighting();
	                final int pLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.protection.effectId, legs);
	                final int tLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.thorns.effectId, legs);
	                final int uLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.unbreaking.effectId, legs);
	                int y = 0;
	                GL11.glScalef(0.5f, 0.5f, 0.5f);
	                if (pLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Prot" + pLevel, startX - 7, startYT2 + y);
	                    y += 9;
	                }
	                if (uLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Ub" + uLevel, startX - 7, startYT2 + y);
	                    y += 9;
	                }
	                if (tLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Thorns" + tLevel, startX - 7, startYT2 + y);
	                }
	                GL11.glPopMatrix();
	            }
	            final int max = legs.getMaxDamage();
	            final int current = legs.getMaxDamage() - legs.getItemDamage();
	            final double onePercent = max / 100;
	            final double currentPercent = onePercent * current;
	            if (current >= onePercent * 85.0) {
	                healthColor = "§2";
	            }
	            if (current <= onePercent * 85.0) {
	                healthColor = "§a";
	            }
	            if (current <= onePercent * 50.0) {
	                healthColor = "§6";
	            }
	            if (current <= onePercent * 25.0) {
	                healthColor = "§c";
	            }
	            if (current <= onePercent * 5.0) {
	                healthColor = "§4";
	            }
	            s = String.valueOf(healthColor) + String.valueOf(legs.getMaxDamage() - legs.getItemDamage());
	            GL11.glPushMatrix();
	            GL11.glScalef(0.75f, 0.75f, 0.75f);
	            mc.fontRendererObj.drawStringWithShadow(s, (float)(startX + 25), (float)(startYT + 20), -1);
	            GL11.glPopMatrix();
	            startY += spacing;
	            startYT += spacingT;
	            startYT2 += 30;
	        }
	        if (boots != null && boots.getItem().isDamageable()) {
	            GL11.glPushMatrix();
	            GL11.glScalef(0.8f, 0.8f, 0.8f);
	            mc.getRenderItem().renderItemIntoGUI(boots, startX, startY);
	            GL11.glPopMatrix();
	            if (enchants.getValue()) {
	                GL11.glPushMatrix();
	                RenderHelper.disableStandardItemLighting();
	                final int pLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.protection.effectId, boots);
	                final int tLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.thorns.effectId, boots);
	                final int uLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.unbreaking.effectId, boots);
	                final int dLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.depthStrider.effectId, boots);
	                int y2 = 0;
	                GL11.glScalef(0.5f, 0.5f, 0.5f);
	                if (pLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Prot" + pLevel, startX - 7, startYT2 + y2);
	                    y2 += 9;
	                }
	                if (uLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Ub" + uLevel, startX - 7, startYT2 + y2);
	                    y2 += 9;
	                }
	                if (dLevel > 0) {
	                    GL11.glDisable(2896);
	                    GlStateManager.pushMatrix();
	                    GlStateManager.disableDepth();
	                    mc.fontRendererObj.drawStringWithShadow("Depth" + dLevel, (float)(startX - 7), (float)(startYT2 + y2), ColorUtils.getOrange());
	                    GlStateManager.enableDepth();
	                    GlStateManager.popMatrix();
	                    y2 += 9;
	                }
	                if (tLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Thorns" + tLevel, 25, startYT2 + y2);
	                }
	                GL11.glPopMatrix();
	            }
	            final int max = boots.getMaxDamage();
	            final int current = boots.getMaxDamage() - boots.getItemDamage();
	            final double onePercent = max / 100;
	            final double currentPercent = onePercent * current;
	            if (current >= onePercent * 85.0) {
	                healthColor = "§2";
	            }
	            if (current <= onePercent * 85.0) {
	                healthColor = "§a";
	            }
	            if (current <= onePercent * 50.0) {
	                healthColor = "§6";
	            }
	            if (current <= onePercent * 25.0) {
	                healthColor = "§c";
	            }
	            if (current <= onePercent * 5.0) {
	                healthColor = "§4";
	            }
	            s = String.valueOf(healthColor) + String.valueOf(boots.getMaxDamage() - boots.getItemDamage());
	            GL11.glPushMatrix();
	            GL11.glScalef(0.75f, 0.75f, 0.75f);
	            mc.fontRendererObj.drawStringWithShadow(s, (float)(startX + 25), (float)(startYT + 20), -1);
	            GL11.glPopMatrix();
	            startY += spacing;
	            startYT += spacingT;
	            startYT2 += 30;
	        }
	        if (currentItem != null) {
	            GL11.glPushMatrix();
	            GL11.glScalef(0.8f, 0.8f, 0.8f);
	            mc.getRenderItem().renderItemIntoGUI(currentItem, startX, startY);
	            GL11.glPopMatrix();
	            if (enchants.getValue()) {
	                GL11.glPushMatrix();
	                RenderHelper.disableStandardItemLighting();
	                final int pLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.protection.effectId, currentItem);
	                final int tLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.thorns.effectId, currentItem);
	                final int uLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.unbreaking.effectId, currentItem);
	                final int dLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.depthStrider.effectId, currentItem);
	                final int sLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.sharpness.effectId, currentItem);
	                final int kbLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.knockback.effectId, currentItem);
	                final int fireLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.fireAspect.effectId, currentItem);
	                final int powLevel = EnchantmentHelper.getEnchantmentLevel(Enchantment.power.effectId, currentItem);
	                int y3 = 0;
	                GL11.glScalef(0.5f, 0.5f, 0.5f);
	                if (pLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Prot" + pLevel, startX - 7, startYT2 + y3);
	                    y3 += 9;
	                }
	                if (uLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Ub" + uLevel, startX - 7, startYT2 + y3);
	                    y3 += 9;
	                }
	                if (dLevel > 0) {
	                    GL11.glDisable(2896);
	                    GlStateManager.pushMatrix();
	                    GlStateManager.disableDepth();
	                    mc.fontRendererObj.drawStringWithShadow("Depth" + dLevel, (float)(startX - 7), (float)(startYT2 + y3), ColorUtils.getOrange());
	                    GlStateManager.enableDepth();
	                    GlStateManager.popMatrix();
	                    y3 += 9;
	                }
	                if (tLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Thorns" + tLevel, 25, startYT2 + y3);
	                    y3 += 9;
	                }
	                if (sLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Sharp" + sLevel, 25, startYT2 + y3);
	                    y3 += 9;
	                }
	                if (powLevel > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Pow" + powLevel, 25, startYT2 + y3);
	                    y3 += 9;
	                }
	                if (fireLevel > 0 || EnchantmentHelper.getEnchantmentLevel(Enchantment.flame.effectId, currentItem) > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("Fire" + fireLevel, 25, startYT2 + y3);
	                    y3 += 9;
	                }
	                if (kbLevel > 0 || EnchantmentHelper.getEnchantmentLevel(Enchantment.punch.effectId, currentItem) > 0) {
	                    GL11.glDisable(2896);
	                    drawEnchantTag("KB" + fireLevel, 25, startYT2 + y3);
	                }
	                GL11.glPopMatrix();
	            }
	            if (currentItem.getItem().isDamageable()) {
	                final int max = currentItem.getMaxDamage();
	                final int current = currentItem.getMaxDamage() - currentItem.getItemDamage();
	                final double onePercent = max / 100;
	                final double currentPercent = onePercent * current;
	                if (current >= onePercent * 85.0) {
	                    healthColor = "§2";
	                }
	                if (current <= onePercent * 85.0) {
	                    healthColor = "§a";
	                }
	                if (current <= onePercent * 50.0) {
	                    healthColor = "§6";
	                }
	                if (current <= onePercent * 25.0) {
	                    healthColor = "§c";
	                }
	                if (current <= onePercent * 5.0) {
	                    healthColor = "§4";
	                }
	                s = String.valueOf(healthColor) + String.valueOf(currentItem.getMaxDamage() - currentItem.getItemDamage());
	                GL11.glPushMatrix();
	                GL11.glScalef(0.75f, 0.75f, 0.75f);
	                mc.fontRendererObj.drawStringWithShadow(s, (float)(startX + 25), (float)(startYT + 20), -1);
	                GL11.glPopMatrix();
	            }
	        }
	        GlStateManager.disableCull();
	        GlStateManager.enableAlpha();
	        GlStateManager.disableBlend();
	        GlStateManager.disableLighting();
	        } finally {
	            mc.getRenderItem().zLevel = 0.0f;
	            GlStateManager.popMatrix();
	        }
	    }
	    
	    private void drawEnchantTag(final String text, final int x, final int y) {
	        GlStateManager.pushMatrix();
	        GlStateManager.disableDepth();
	        mc.fontRendererObj.drawStringWithShadow(text, (float)x, (float)y, -1);
	        GlStateManager.enableDepth();
	        GlStateManager.popMatrix();
	    }
	    

	    private void drawSkeetTag(final EntityLivingBase entity, final double x, final double y, final double z) {
        if (mc.thePlayer == null || entity.isInvisible()) return;
        double distance = mc.thePlayer.getDistanceToEntity(entity);
        if (distance > 128.0D) return;
        String name = entity.getDisplayName().getFormattedText();
        float health = Math.max(0.0F, entity.getHealth());
        float maximum = Math.max(1.0F, entity.getMaxHealth());
        String hp = new DecimalFormat("#.#").format(health / 2.0F);
        String text = name + "  " + hp;
        int half = mc.fontRendererObj.getStringWidth(text) / 2;
        float scale = Math.min(0.09F, Math.max(0.035F,
                tagScale.getValue() * 0.033F + (float) distance * 0.0004F));
        int green = 0xFF95C021;
        // Keep close billboards outside the camera's near plane.
        double eyeY = mc.thePlayer.getEyeHeight();
        double vx = x, vy = y - eyeY, vz = z;
        double cameraDistance = Math.sqrt(vx * vx + vy * vy + vz * vz);
        double drawX = x, drawY = y, drawZ = z;
        if (cameraDistance > 0.001D && cameraDistance < 8.0D) {
            double ratio = 8.0D / cameraDistance;
            drawX = vx * ratio;
            drawY = eyeY + vy * ratio;
            drawZ = vz * ratio;
        }
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(drawX, drawY, drawZ);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(mc.getRenderManager().playerViewX, 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(-scale, -scale, scale);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            GlStateManager.enableBlend();
            GlStateManager.enableTexture2D();
            GlStateManager.depthMask(false);
            Gui.drawRect(-half - 9, -7, half + 9, 18, 0xFF050505);
            Gui.drawRect(-half - 8, -6, half + 8, 17, box.getValue() ? green : 0xFF3D414C);
            Gui.drawRect(-half - 7, -5, half + 7, 16, 0xE9111111);
            Gui.drawRect(-half - 7, 13, half + 7, 16, 0xFF303030);
            int fill = (int) ((half * 2 + 14) * Math.min(1.0F, health / maximum));
            Gui.drawRect(-half - 7, 13, -half - 7 + fill, 16, green);
            mc.fontRendererObj.drawStringWithShadow(text, -half, -1, 0xFFF3F3F3);
        } finally {
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            GlStateManager.popMatrix();
            GL11.glPopAttrib();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private void drawSkeetBox(final EntityPlayer entity, final double x,
                              final double y, final double z) {
        final double half = Math.max(0.3D, entity.width / 2.0D);
        final double top = entity.height + 0.08D;
        final int color = Targets.isFriend(entity.getName()) ? 0x4BE8D6 : 0x95C021;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glLineWidth(1.5F);
            GL11.glColor4f(((color >> 16) & 255) / 255F,
                    ((color >> 8) & 255) / 255F, (color & 255) / 255F, 0.9F);
            for (int side = 0; side < 2; side++) {
                double level = y + (side == 0 ? 0D : top);
                GL11.glBegin(GL11.GL_LINE_LOOP);
                GL11.glVertex3d(x - half, level, z - half);
                GL11.glVertex3d(x + half, level, z - half);
                GL11.glVertex3d(x + half, level, z + half);
                GL11.glVertex3d(x - half, level, z + half);
                GL11.glEnd();
            }
            GL11.glBegin(GL11.GL_LINES);
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    GL11.glVertex3d(x + sx * half, y, z + sz * half);
                    GL11.glVertex3d(x + sx * half, y + top, z + sz * half);
                }
            }
            GL11.glEnd();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            GlStateManager.color(1F, 1F, 1F, 1F);
        }
    }

	private void drawPlayer(final Entity e, final double posX, final double posY, final double posZ) {
		EntityPlayer ep = (EntityPlayer)e;
		if ((!(ep).isInvisible())) {
	      String name = ep.getDisplayName().getFormattedText();
	      float distance = mc.thePlayer.getDistanceToEntity(e);
	      float scale = Math.min(0.09F, Math.max(0.035F,
	              tagScale.getValue() * 0.033F + distance * 0.0004F));
	      if(mc.thePlayer.getDistance(e.posX, e.posY, e.posZ) <= 256.0D) {
	         GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
	         GlStateManager.pushMatrix();
	         try {
	         GlStateManager.translate(posX, posY, posZ);
	         GL11.glNormal3f(0.0F, 0.0F, 0.0F);
	         GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
	         GlStateManager.rotate(mc.getRenderManager().playerViewX, 1.0F, 0.0F, 0.0F);
	         GlStateManager.scale(-scale, -scale, scale);
	         if (box.getValue()) {
	                GlStateManager.pushMatrix();
	                GL11.glScaled(0.5, 0.5, 0.5);
	                GL11.glScaled(1.5, 1.5, 1.5);
	                GL11.glDisable(2896);
	                GL11.glDisable(2929);
	                GL11.glEnable(3042);
	                GL11.glBlendFunc(770, 771);
	                GL11.glScaled(0.5, 0.5, 0.5);
	                GlStateManager.enableTexture2D();
	                GlStateManager.depthMask(true);
	                final int lCol = (e == KillAura.entity) ? ColorUtils.getLightRed() : ColorUtils.getLightRainbow();
	                RenderUtils.drawOutlineRect(-35.0f, 15.0f, 35.0f, 130.0f, lCol);
	                RenderUtils.drawOutlineRect(-34.5f, 15.5f, 34.5f, 129.5f, (e == KillAura.entity) ? ColorUtils.getDarkRed() : ColorUtils.getDarkRainbow());
	                RenderUtils.drawOutlineRect(-34.0f, 16.0f, 34.0f, 129.0f, lCol);
	                GL11.glScaled(2.0, 2.0, 2.0);
	                GL11.glDisable(3042);
	                GL11.glEnable(2929);
	                GL11.glEnable(2896);
	                GlStateManager.popMatrix();
	         }
	         GL11.glScaled(0.5D, 0.5D, 0.5D);
	         if(armor.getValue() && e instanceof EntityPlayer) {
	            this.renderArmor((EntityPlayer)e);
	         }

	         GL11.glScaled(1.5D, 1.5D, 1.5D);
	         GL11.glDisable(2896);
	         GL11.glDisable(2929);
	         GL11.glEnable(3042);
	         GL11.glBlendFunc(770, 771);
	         GL11.glScaled(0.5D, 0.5D, 0.5D);
	         float percent = ep.getHealth() / 2.0F;
	         String hearts = new DecimalFormat("#.#").format(percent);

             for (final Friend friend : Targets.getFriends()) {
                 if (!ep.getName().toLowerCase().contains(friend.getName().toLowerCase())) {
                     continue;
                 }
                 char fix = 'r';
                 for (int i = ep.getName().indexOf(friend.getName()); i > 0; --i) {
                     if (ep.getName().charAt(i) == '§') {
                         fix = ep.getName().charAt(i + 1);
                         break;
                     }
                 }
                 name = ep.getName().replace(friend.getName(), "§3" + friend.getAlias() + "§" + fix);
             }

             this.healthColor = percent < 3.0f ? "§c" : percent < 5.0f ? "§6" : "§2";

	        // Gui.drawRect(0 - mc.fontRendererObj.getStringWidth(String.valueOf(name) + " " + percent) / 2 - 2, -2, 0 + mc.fontRendererObj.getStringWidth(String.valueOf(name) + " " + percent) / 2 + 2, 10, -1441722095);
	         GlStateManager.enableTexture2D();
	         GlStateManager.depthMask(true);
	         String label = name + " " + this.healthColor + hearts;
	         mc.fontRendererObj.drawString(label,
	                 -mc.fontRendererObj.getStringWidth(label) / 2.0F, 0.0F, -1, true);
	         GL11.glScaled(2.0D, 2.0D, 2.0D);
	         GL11.glDisable(3042);
	         GL11.glEnable(2929);
	         GL11.glEnable(2896);
	         } finally {
	             GlStateManager.popMatrix();
	             GL11.glPopAttrib();
	             GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	         }

		}
	}
	}

	private String getDistanceColor(final float distance) {
		if (distance <= 10.0f) {
			return "§c";
		}
		if (distance <= 40.0f) {
			return "§6";
		}
		if (distance > 40.0f) {
			return "§a";
		}
		return "§f";
	}
}
