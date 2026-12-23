package client.ashido.impl.modules.render;

import client.ashido.base.render.ui.clickgui.VisualColors;

import java.awt.Color;

import org.lwjgl.opengl.GL11;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.render.ui.clickgui.HudLayout;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.utilities.ColorUtils;
import client.ashido.base.utilities.RuinFonts;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.base.utilities.Timer;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.RenderEvent;
import client.ashido.impl.modules.combat.KillAura;
import client.ashido.impl.modules.combat.AimAssist;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import java.util.List;

public class TargetHud extends BaseModule {
	private KillAura aura;
	private final Timer animationStopwatch;
	
	private double healthBarWidth;
	private double hudHeight;

    // Only the Ruin style uses this small, frame-rate-independent health animation.
    private int modernTargetId = Integer.MIN_VALUE;
    private float modernHealth = -1f;
    private long modernPreviousFrame = System.nanoTime();
	
	public static ModeValue mode = new ModeValue("Mode", new String[] {"Ruin", "Novoline", "Sight", "Skeet"}, "Ruin");
	
	public static OptionValue left = new OptionValue("Left Side", true);
	public static OptionValue right = new OptionValue("Right Side", true);
	public static OptionValue debugBootsLore = new OptionValue("Debug Boots Lore", false);
    /** Resizes the entire Ruin style, including the glow and item icons. */
    public static SliderValue hudScale = new SliderValue("HUD Scale", 0.90f, 0.50f, 1.75f, 0.05f);
	
	public TargetHud() {
		this.setName("TargetHud");
		setEnabled(true);
		setType(Type.HUD);
		animationStopwatch = new Timer();
		addValue(mode);
        addValue(hudScale);
		addValue(debugBootsLore);
	}
	@Override
	public void onEnable() {
		super.onEnable();
		
	}
	
	
	public void renderNovoHUD(RenderEvent.IngameOverlayEvent e) {
        final EntityLivingBase hudTarget = getHudTarget();
		final ScaledResolution sr = new ScaledResolution(this.mc);
		final float scaledWidth = (float)sr.getScaledWidth();
        final float scaledHeight = (float)sr.getScaledHeight();
        int rainText = 3;
        if (hudTarget != null) {
            if (hudTarget instanceof EntityLivingBase) {
                float healthPercentage = hudTarget.getHealth() / hudTarget.getMaxHealth();
                float startX = -90;
                final HudLayout.Box targetPosition = HudLayout.box(HudLayout.TARGET,
                        (sr.getScaledWidth() / 2f) - 90f, (sr.getScaledHeight() / 2f) + 10f,
                        175f, 59f, sr.getScaledWidth(), sr.getScaledHeight());
                float renderX = targetPosition.x;
                float renderY = targetPosition.y;
                int maxX2 = 30;
                if (hudTarget.getCurrentArmor(3) != null) {
                    maxX2 += 15;
                }
                if (hudTarget.getCurrentArmor(2) != null) {
                    maxX2 += 15;
                }
                if (hudTarget.getCurrentArmor(1) != null) {
                    maxX2 += 15;
                }
                if (hudTarget.getCurrentArmor(0) != null) {
                    maxX2 += 15;
                }
                if (hudTarget.getHeldItem() != null) {
                    maxX2 += 15;
                }
                final int healthColor = ColorUtils.getHealthColor(hudTarget.getHealth(), hudTarget.getMaxHealth()).getRGB();
                		//getRainbow(6000, 15 * -rainText);
                final String bootsTagWord = getBootsLoreFirstWord(hudTarget);
                final int playerNameWidth = RuinFonts.ui().getStringWidth(hudTarget.getName());
                final int bootsLabelWidth = RuinFonts.ui().getStringWidth(bootsTagWord);
                float maxX = Math.max(maxX2, Math.max(playerNameWidth + 30, bootsLabelWidth + 30));
                RenderUtils.drawRect(renderX, renderY, renderX + maxX, renderY + 59, 0xff161616);
                RenderUtils.drawRect(renderX, renderY + 57, renderX + (maxX * healthPercentage), renderY + 59, healthColor);
                RuinFonts.ui().drawString(hudTarget.getName(), renderX + 25, renderY + 7, -1);
                if (!bootsTagWord.isEmpty()) {
                    // The NBT lore contains section-sign formatting, preserving the boots tag color.
                    RuinFonts.ui().drawStringWithShadow(bootsTagWord, renderX + 25, renderY + 19, 0xFFFFFFFF);
                }
                int xAdd = 0;
                double multiplier = 0.85;
                GL11.glPushMatrix();
                GL11.glScaled(multiplier, multiplier, multiplier);
                if (hudTarget.getCurrentArmor(3) != null) {
                    mc.getRenderItem().renderItemIntoGUI(hudTarget.getCurrentArmor(3), (int) (((renderX + 23) + xAdd) / multiplier), (int) ((renderY + 35) / multiplier));
                    xAdd += 15;
                }
                if (hudTarget.getCurrentArmor(2) != null) {
                    mc.getRenderItem().renderItemIntoGUI(hudTarget.getCurrentArmor(2), (int) (((renderX + 23) + xAdd) / multiplier), (int) ((renderY + 35) / multiplier));
                    xAdd += 15;
                }
                if (hudTarget.getCurrentArmor(1) != null) {
                    mc.getRenderItem().renderItemIntoGUI(hudTarget.getCurrentArmor(1), (int) (((renderX + 23) + xAdd) / multiplier), (int) ((renderY + 35) / multiplier));
                    xAdd += 15;
                }
                if (hudTarget.getCurrentArmor(0) != null) {
                    mc.getRenderItem().renderItemIntoGUI(hudTarget.getCurrentArmor(0), (int) (((renderX + 23) + xAdd) / multiplier), (int) ((renderY + 35) / multiplier));
                    xAdd += 15;
                }
                if (hudTarget.getHeldItem() != null) {
                    mc.getRenderItem().renderItemIntoGUI(hudTarget.getHeldItem(), (int) (((renderX + 23) + xAdd) / multiplier), (int) ((renderY + 35) / multiplier));
                }
                GL11.glPopMatrix();
                
                GuiInventory.drawEntityOnScreen((int) renderX + 12, (int) renderY + 49, (int) 15, (float) hudTarget.rotationYaw, (float) hudTarget.rotationPitch, (EntityLivingBase) hudTarget);
                // The debug strip is deliberately outside the HUD background and drawn
                // after the player model, so it cannot be hidden by armor icons.
                if (debugBootsLore.getValue()) {
                    String diagnosis = getBootsLoreDebug(hudTarget);
                    RuinFonts.ui().drawStringWithShadow("Boots debug: " + diagnosis,
                            renderX, renderY - 12, 0xFFFFFF55);
                }

            rainText += 12;
            } else {
                this.healthBarWidth = 92.0;
                this.hudHeight = 0.0;
            }
        }
        }
	
	public void RenderSightHud(RenderEvent.IngameOverlayEvent e) {
        final EntityLivingBase hudTarget = getHudTarget();
		final ScaledResolution sr = new ScaledResolution(this.mc);
		final float scaledWidth = (float) sr.getScaledWidth();
		final float scaledHeight = (float) sr.getScaledHeight();
		if (hudTarget != null) {
			if (hudTarget instanceof EntityLivingBase) {
                final HudLayout.Box targetPosition = HudLayout.box(HudLayout.TARGET,
                        sr.getScaledWidth() / 2f - 90f, sr.getScaledHeight() / 2f + 10f,
                        175f, 65f, sr.getScaledWidth(), sr.getScaledHeight());
                GL11.glPushMatrix();
                GL11.glTranslatef(targetPosition.x - (sr.getScaledWidth() / 2f + 20f),
                        targetPosition.y - (sr.getScaledHeight() / 2f + 10f), 0f);
				
				float red = 0.0F;
				float green = 1.0F;
				float blue = 0.0F;
				red = 0.0F;
				green = 1.0F;
				blue = 0.0F;
				float healthPercentage = hudTarget.getHealth() / hudTarget.getMaxHealth();
				float startX = 20.0F;
				float renderX = (sr.getScaledWidth() / 2) + 28;
				float renderY = (sr.getScaledHeight() / 2) + 13.5f;
				String name = hudTarget.getName();
				final String bootsTagWord = getBootsLoreFirstWord(hudTarget);
				final int nameWidth = RuinFonts.ui().getStringWidth(name);
				final int bootsLabelWidth = bootsTagWord.isEmpty() ? 0 : RuinFonts.ui().getStringWidth(bootsTagWord) + 5;
				float stringX = nameWidth + bootsLabelWidth + 15;
				float healthX = 130.0F;
				GuiInventory.drawEntityOnScreen((int) renderX + 12, (int) renderY + 49, (int) 15,
						(float) hudTarget.rotationYaw, (float) hudTarget.rotationPitch,
						(EntityLivingBase) hudTarget);
				Gui.drawRect((sr.getScaledWidth() / 2) + (int) startX, (sr.getScaledHeight() / 2 + 10),
						(int) ((sr.getScaledWidth() / 2) + Math.max(stringX + startX + 30, healthX) + 20),
						(sr.getScaledHeight() / 2 + 75), ColorUtils.getBlack());

				final float labelX = (sr.getScaledWidth() / 2) + startX + 45.0F;
				final float labelY = sr.getScaledHeight() / 2 + 15;
				RuinFonts.ui().drawString(name, labelX, labelY, ColorUtils.getWhite());
				if (!bootsTagWord.isEmpty()) {
					RuinFonts.ui().drawString(bootsTagWord, labelX + nameWidth + 5, labelY, 0xFFFFFFFF);
				}

				if (mc.getNetHandler() != null && hudTarget.getUniqueID() != null) {
					NetworkPlayerInfo i = mc.getNetHandler().getPlayerInfo(hudTarget.getUniqueID());
					if (i != null)
					RuinFonts.ui().drawString(String.valueOf(i.getResponseTime()) + "ms",
					((sr.getScaledWidth() / 2) + Math.max(stringX + startX + 30.0F, healthX) + 19.0F
					- RuinFonts.ui().getStringWidth(String.valueOf(i.getResponseTime()) + "ms")),
					(sr.getScaledHeight() / 2 + 63), ColorUtils.getGreen());
				}
				float multiplier = 1.0F;
				final int healthColor = ColorUtils
						.getHealthColor(hudTarget.getHealth(), hudTarget.getMaxHealth()).getRGB();
				GlStateManager.scale(multiplier, multiplier, multiplier);
				if (hudTarget.getHeldItem() != null) mc.getRenderItem().renderItemIntoGUI(hudTarget.getHeldItem(),
						(int) ((sr.getScaledWidth() / 2) + startX + 6.0F), sr.getScaledHeight() / 2 + 53);
				if (hudTarget.getCurrentArmor(3) != null) mc.getRenderItem().renderItemIntoGUI(hudTarget.getCurrentArmor(3),
						(int) ((sr.getScaledWidth() / 2) + startX + 25.0F), sr.getScaledHeight() / 2 + 53);
				if (hudTarget.getCurrentArmor(2) != null) mc.getRenderItem().renderItemIntoGUI(hudTarget.getCurrentArmor(2),
						(int) ((sr.getScaledWidth() / 2) + startX + 44.0F), sr.getScaledHeight() / 2 + 53);
				if (hudTarget.getCurrentArmor(1) != null) mc.getRenderItem().renderItemIntoGUI(hudTarget.getCurrentArmor(1),
						(int) ((sr.getScaledWidth() / 2) + startX + 63.0F), sr.getScaledHeight() / 2 + 53);
				if (hudTarget.getCurrentArmor(0) != null) mc.getRenderItem().renderItemIntoGUI(hudTarget.getCurrentArmor(0),
						(int) ((sr.getScaledWidth() / 2) + startX + 82.0F), sr.getScaledHeight() / 2 + 53);
				GlStateManager.scale(1.0F / multiplier, 1.0F / multiplier, 1.0F / multiplier);
				RenderUtils.drawRect((sr.getScaledWidth() / 2) + startX, (sr.getScaledHeight() / 2 + 72),
						(sr.getScaledWidth() / 2) + startX + Math.max(stringX + 8.0F, healthX) * healthPercentage,
						(sr.getScaledHeight() / 2 + 75), healthColor);
				GlStateManager.scale(0.5D, 0.5D, 0.5D);
				RuinFonts.ui().drawString("OnGround: " + hudTarget.onGround,
						(sr.getScaledWidth() / 2f + 65f) / 0.5f, (sr.getScaledHeight() / 2f + 25f) / 0.5f, -1);

				RuinFonts.ui().drawString("Yaw: " + hudTarget.rotationYaw,
						(sr.getScaledWidth() / 2f + 65f) / 0.5f, (sr.getScaledHeight() / 2f + 30f) / 0.5f, -1);

				RuinFonts.ui().drawString("Pitch: " + hudTarget.rotationYaw,
						(sr.getScaledWidth() / 2 + 65) / 0.5f, (sr.getScaledHeight() / 2f + 35f) / 0.5f, -1);

				RuinFonts.ui().drawString("Health: " + hudTarget.getHealth(),
						(sr.getScaledWidth() / 2 + 65) / 0.5f, (sr.getScaledHeight() / 2f + 40f) / 0.5f, -1);

				RuinFonts.ui().drawString("HurtTime: " + hudTarget.hurtTime,
						(sr.getScaledWidth() / 2 + 65) / 0.5f, (sr.getScaledHeight() / 2f + 45f) / 0.5f, -1);
				
				
				GlStateManager.scale(2.0F, 2.0F, 2.0F);
                if (debugBootsLore.getValue()) {
                    RuinFonts.ui().drawStringWithShadow("Boots debug: " + getBootsLoreDebug(hudTarget),
                            renderX, renderY - 12, 0xFFFFFF55);
                }
                GL11.glPopMatrix();
			}
		}
	}

    private EntityLivingBase getHudTarget() {
        if (mc.theWorld == null || mc.thePlayer == null) return null;
        BaseModule aimModule = ModuleManager.getMod("AimAssist");
        if (aimModule instanceof AimAssist) {
            EntityLivingBase aimTarget = ((AimAssist) aimModule).getHudTarget();
            if (aimTarget != null) return aimTarget;
        }
        BaseModule auraModule = ModuleManager.getMod("KillAura");
        EntityLivingBase auraTarget = KillAura.entity;
        return auraModule.isEnabled() && auraTarget != null && auraTarget.isEntityAlive()
                && auraTarget.worldObj == mc.theWorld
                && mc.theWorld.getEntityByID(auraTarget.getEntityId()) == auraTarget
                ? auraTarget : null;
    }
    // Fixed neon palette used by the approved mockup. These are intentionally
    // Ruin mode keeps its own neon palette except for its configurable health accent.
    private static final int NEON_VIOLET = 0xFFB64CFF;
    private static final int NEON_PINK = 0xFFE18CFF;
    private static final int NEON_PURPLE = 0xFF9634EE;

    /** Scale Minecraft text without bypassing its formatting / lore colors. */
    private void drawTargetText(final String text, final float x, final float y,
                                final float scale, final int color) {
        if (text == null || text.isEmpty()) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0f);
        GL11.glScalef(scale, scale, 1f);
        RuinFonts.ui().drawStringWithShadow(text, 0f, 0f, color);
        GL11.glPopMatrix();
    }

    private void drawNeonCorner(final float[] points) {
        // A low-alpha wide stroke and two fine strokes create the hot white
        // center and magenta halo from the reference without a shader dependency.
        GuiRender.polyline(points, 4.7f, 0x35B647FF);
        GuiRender.polyline(points, 2.5f, 0x95C864FF);
        GuiRender.polyline(points, 1.15f, 0xFFFFD5FF);
    }

    /**
     * Ruin Target HUD.  The mockup is a stylized render, so its photographic
     * bloom cannot be bit-identical to fixed-function GL11. The card proportions,
     * neon palette, strong outer glow, model ring, equipment layout, colored set
     * word, and double-layered health bar follow the approved artwork closely.
     * No backplates / enchanted-looking boxes are drawn under armor icons.
     */
    public void renderRuinHUD(final RenderEvent.IngameOverlayEvent event) {
        final EntityLivingBase hudTarget = getHudTarget();
        if (hudTarget == null) {
            modernTargetId = Integer.MIN_VALUE;
            modernHealth = -1f;
            modernPreviousFrame = System.nanoTime();
            return;
        }

        final EntityLivingBase enemy = hudTarget;
        final ScaledResolution sr = new ScaledResolution(mc);
        // Reference card is approximately 3:1, including the portrait area.
        final float width = 328f;
        final float height = 110f;
        final float scale = Math.max(0.50f, Math.min(1.75f, hudScale.getValue() * HudLayout.scale(HudLayout.TARGET)));
        final float renderedWidth = width * scale;
        final float renderedHeight = height * scale;
        // The editor uses the same scaled bounds, so dragging remains accurate.
        final HudLayout.Box position = HudLayout.box(HudLayout.TARGET,
                sr.getScaledWidth() / 2f - renderedWidth / 2f,
                sr.getScaledHeight() / 2f + 10f,
                renderedWidth, renderedHeight, sr.getScaledWidth(), sr.getScaledHeight());

        // All drawing uses unscaled local coordinates. The single parent transform
        // scales the model, font, armor icons, glow, and health bar together.
        GL11.glPushMatrix();
        GL11.glTranslatef(position.x, position.y, 0f);
        GL11.glScalef(scale, scale, 1f);
        final float x = 0f;
        final float y = 0f;
        final float maximum = Math.max(1f, enemy.getMaxHealth());
        final float health = Math.max(0f, Math.min(maximum, enemy.getHealth()));
        final float hpFraction = health / maximum;

        final long now = System.nanoTime();
        final float dt = Math.max(0f, Math.min(0.05f,
                (now - modernPreviousFrame) / 1000000000f));
        modernPreviousFrame = now;
        if (modernTargetId != enemy.getEntityId() || modernHealth < 0f) {
            modernTargetId = enemy.getEntityId();
            modernHealth = hpFraction;
        } else {
            modernHealth += (hpFraction - modernHealth) *
                    (1f - (float) Math.exp(-12.0f * dt));
        }
        final float smoothHealth = Math.max(0f, Math.min(1f, modernHealth));

        // Soft outer bloom, black-violet body and layered luminous border.
        // Everything is bounded to this one panel; no per-item boxes are painted.
        GuiRender.glow(x, y, width, height, 12f, 0x8CAD3DFA, 6);
        GuiRender.roundedRect(x, y, width, height, 12f,
                0xF6080610, 0xF5100B1C);
        GuiRender.roundedOutline(x - 1.8f, y - 1.8f,
                width + 3.6f, height + 3.6f, 13.8f, 2.3f, 0x52AD49FA);
        GuiRender.roundedOutline(x - 0.7f, y - 0.7f,
                width + 1.4f, height + 1.4f, 12.7f, 1.6f, 0xB8A94CFD);
        GuiRender.roundedOutline(x, y, width, height, 12f, 1.25f,
                0xFFBD62FF);
        GuiRender.roundedOutline(x + 1.8f, y + 1.8f,
                width - 3.6f, height - 3.6f, 10.4f, 0.65f, 0x6BFAAFFD);

        // Cut-corner neon detail: a diagonal into a horizontal/vertical line.
        drawNeonCorner(new float[] {
                x + 6f, y + 29f, x + 6f, y + 18f,
                x + 16f, y + 7f, x + 42f, y + 7f
        });
        drawNeonCorner(new float[] {
                x + width - 48f, y + height - 7f,
                x + width - 18f, y + height - 7f,
                x + width - 7f, y + height - 18f,
                x + width - 7f, y + height - 38f
        });

        // Model ring and a thin vertical separator, like the reference image.
        GuiRender.circle(x + 49f, y + 58f, 37f, 0x52200F33);
        GuiRender.roundedOutline(x + 12f, y + 21f, 74f, 74f,
                37f, 2f, 0x70A94CE8);
        GuiRender.roundedOutline(x + 14f, y + 23f, 70f, 70f,
                35f, 0.8f, 0x507E32C0);
        GuiInventory.drawEntityOnScreen((int)(x + 49f), (int)(y + 100f),
                29, enemy.rotationYaw, enemy.rotationPitch, enemy);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GuiRender.roundedRect(x + 91f, y + 16f, 1.4f, height - 29f,
                0.6f, 0xB45A288B, 0x93C279EF);

        // Name and actual original-colored boots lore, with neutral ' - Set'
        // suffix matching the mockup. Never replace the NBT color with a theme.
        final String bootsWord = getBootsLoreFirstWord(enemy);
        final String suffix = " - Set";
        final float nameScale = 1.36f;
        final float setScale = 1.25f;
        final float suffixScale = 1.12f;
        final float suffixW = RuinFonts.ui().getStringWidth(suffix) * suffixScale;
        final float setW = bootsWord.isEmpty() ? 0f :
                RuinFonts.ui().getStringWidth(bootsWord) * setScale + suffixW;
        final float setX = x + width - 14f - setW;
        final int allowedNameWidth = bootsWord.isEmpty() ? 150 : Math.max(28,
                (int)((setX - (x + 104f) - 17f) / nameScale));
        final String name = RuinFonts.ui().trimStringToWidth(
                enemy.getName(), allowedNameWidth);
        drawTargetText(name, x + 104f, y + 13f, nameScale, 0xFFF4EFFF);
        if (!bootsWord.isEmpty()) {
            GuiRender.line(setX - 10f, y + 11f,
                    setX - 10f, y + 24f, 1.0f, 0xD6C87AFF);
            drawTargetText(bootsWord, setX, y + 13f, setScale, 0xFFFFFFFF);
            drawTargetText(suffix,
                    setX + RuinFonts.ui().getStringWidth(bootsWord) * setScale,
                    y + 14f, suffixScale, 0xFFB5A8C6);
        }

        // Equipment row: plain pixel-art items floating directly on the panel.
        final ItemStack[] armor = new ItemStack[] {
                enemy.getCurrentArmor(3), enemy.getCurrentArmor(2),
                enemy.getCurrentArmor(1), enemy.getCurrentArmor(0)
        };
        for (int i = 0; i < armor.length; i++) {
            if (armor[i] != null) {
                mc.getRenderItem().renderItemIntoGUI(armor[i],
                        (int)(x + 107f + 29f * i), (int)(y + 39f));
            }
        }
        GuiRender.roundedRect(x + 236f, y + 38f, 1.4f, 21f,
                0.6f, 0xC5B258ED);
        if (enemy.getHeldItem() != null) {
            mc.getRenderItem().renderItemIntoGUI(enemy.getHeldItem(),
                    (int)(x + 256f), (int)(y + 39f));
        }
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);

        // Heart, current/max health and bright percentage.
        final String hpText = String.format(java.util.Locale.US,
                "%.1f / %.1f", health, maximum);
        final String percent = Math.round(hpFraction * 100f) + "%";
        drawTargetText("\u2764", x + 104f, y + 69f, 1.45f, NEON_PINK);
        drawTargetText(hpText, x + 123f, y + 70f, 1.32f, 0xFFEEE9F7);
        drawTargetText(percent,
                x + width - 15f - RuinFonts.ui().getStringWidth(percent) * 1.42f,
                y + 68f, 1.42f, 0xFFE29CFF);

        // Glassy purple health pill. Its width follows the smoothed percentage.
        final float bx = x + 104f;
        final float by = y + 91f;
        final float bw = width - 122f;
        GuiRender.pill(bx, by, bw, 9f, 0xFF33243F, 0xFF25192F);
        if (smoothHealth > .003f) {
            final float fill = Math.min(bw, Math.max(5f, bw * smoothHealth));
            GuiRender.glow(bx, by, fill, 9f, 4.5f, 0x66C045FE, 3);
            GuiRender.pill(bx, by, fill, 9f, VisualColors.color("TargetHud"), VisualColors.color("TargetHud"));
            GuiRender.roundedOutline(bx, by, fill, 9f, 4.5f,
                    .7f, 0xA9FFC6FF);
            if (fill > 12f) {
                GuiRender.line(bx + 6f, by + 2.0f,
                        bx + fill - 6f, by + 2.0f,
                        .65f, 0x74FFE4FF);
            }
        }

        if (debugBootsLore.getValue()) {
            RuinFonts.ui().drawStringWithShadow(
                    "Boots debug: " + getBootsLoreDebug(enemy),
                    x, y - 12f, 0xFFFFFF55);
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
        GL11.glPopMatrix();
    }

    private void renderSkeetHUD(final RenderEvent.IngameOverlayEvent event) {
        final EntityLivingBase enemy = getHudTarget();
        if (enemy == null) return;
        final ScaledResolution screen = new ScaledResolution(mc);
        final float scale = Math.max(0.50F, Math.min(1.75F, hudScale.getValue() * HudLayout.scale(HudLayout.TARGET)));
        final float cardW = 226.0F, cardH = 82.0F;
        final HudLayout.Box position = HudLayout.box(HudLayout.TARGET,
                screen.getScaledWidth() / 2.0F - cardW * scale / 2.0F,
                screen.getScaledHeight() / 2.0F + 10.0F,
                cardW * scale, cardH * scale, screen.getScaledWidth(), screen.getScaledHeight());
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(position.x, position.y, 0.0F);
            GL11.glScalef(scale, scale, 1.0F);
            Gui.drawRect(-4, -4, (int) cardW + 4, (int) cardH + 4, 0xFF050505);
            Gui.drawRect(-3, -3, (int) cardW + 3, (int) cardH + 3, 0xFF3D414C);
            Gui.drawRect(-1, -1, (int) cardW + 1, (int) cardH + 1, 0xFF050505);
            Gui.drawRect(0, 0, (int) cardW, (int) cardH, 0xFF111111);
            for (int stripe = 4; stripe < (int) cardW - 4; stripe += 3) {
                float hue = (stripe - 4) / (cardW - 8.0F);
                int color = Color.HSBtoRGB((0.55F + hue * 0.96F) % 1.0F, 0.78F, 0.94F);
                Gui.drawRect(stripe, 4, Math.min((int) cardW - 4, stripe + 3), 6, color);
            }
            Gui.drawRect(5, 9, 66, 72, 0xFF050505);
            Gui.drawRect(6, 10, 65, 71, 0xFF3D414C);
            Gui.drawRect(7, 11, 64, 70, 0xFF171717);
            Gui.drawRect(69, 10, 70, 71, 0xFF3D414C);
            GuiInventory.drawEntityOnScreen(35, 68, 26,
                    enemy.rotationYaw, enemy.rotationPitch, enemy);
            GlStateManager.enableTexture2D();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            String name = mc.fontRendererObj.trimStringToWidth(enemy.getName(), 140);
            mc.fontRendererObj.drawStringWithShadow(name, 79, 13, 0xFFF3F3F3);
            float max = Math.max(1.0F, enemy.getMaxHealth());
            float health = Math.max(0.0F, Math.min(max, enemy.getHealth()));
            String amount = String.format(java.util.Locale.ROOT, "%.1f / %.1f HP", health, max);
            mc.fontRendererObj.drawString(amount, 79, 27, 0xFF919191);
            Gui.drawRect(79, 44, 214, 51, 0xFF050505);
            int fill = Math.round(133.0F * health / max);
            if (fill > 0) Gui.drawRect(80, 45, 80 + fill, 50, VisualColors.color("TargetHud"));
            int itemX = 79;
            ItemStack held = enemy.getHeldItem();
            if (held != null) {
                mc.getRenderItem().renderItemIntoGUI(held, itemX, 57);
                itemX += 19;
            }
            for (int slot = 3; slot >= 0; slot--) {
                ItemStack armor = enemy.getCurrentArmor(slot);
                if (armor != null) {
                    mc.getRenderItem().renderItemIntoGUI(armor, itemX, 57);
                    itemX += 19;
                }
            }
        } finally {
            GL11.glPopMatrix();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
	@EventImpl
	public void onMove(RenderEvent.IngameOverlayEvent e) {
	switch (mode.getMode()) {
    case "Ruin":
        renderRuinHUD(e);
        break;
	case "Skeet":
		renderSkeetHUD(e);
		break;
	case "Sight":
		RenderSightHud(e);
		break;
	case "Novoline":
	case "Novo":
		renderNovoHUD(e);
		break;
	}
	}
	
	/**
	 * Uses the same player inventory that .invsee opens. Searches the actual
	 * boots' tooltip/lore for the final colored SET BONUS line and preserves
	 * the formatting codes from the first word.
	 */
	private ItemStack resolveTargetBoots(final EntityLivingBase target) {
        if (!(target instanceof EntityPlayer)) return null;
        EntityPlayer entity = (EntityPlayer) target;
        // Like .invsee, prefer the player instance in the current world's list.
        if (mc.theWorld != null) {
            for (Object candidate : mc.theWorld.playerEntities) {
                if (!(candidate instanceof EntityPlayer)) continue;
                EntityPlayer other = (EntityPlayer) candidate;
                if (other == entity || other.getUniqueID().equals(entity.getUniqueID())
                        || other.getName().equalsIgnoreCase(entity.getName())) {
                    ItemStack boots = other.inventory.armorItemInSlot(0);
                    if (boots == null) boots = other.getCurrentArmor(0);
                    if (boots != null) return boots;
                }
            }
        }
        ItemStack boots = entity.inventory.armorItemInSlot(0);
        return boots != null ? boots : entity.getCurrentArmor(0);
    }

    private String getBootsLoreFirstWord(final EntityLivingBase target) {
        ItemStack boots = resolveTargetBoots(target);
        if (boots == null) return "";
        EntityPlayer player = (EntityPlayer) target;
        String lastNonemptyLore = "";
        String setBonusLore = "";
        if (boots.hasTagCompound() && boots.getTagCompound().hasKey("display", 10)) {
            NBTTagCompound display = boots.getTagCompound().getCompoundTag("display");
            if (display.hasKey("Lore", 9)) {
                NBTTagList lines = display.getTagList("Lore", 8);
                for (int i = 0; i < lines.tagCount(); i++) {
                    String text = lines.getStringTagAt(i);
                    if (hasVisibleText(text)) {
                        lastNonemptyLore = text;
                        if (isSetBonusLine(text)) setBonusLore = text;
                    }
                }
            }
        }
        // The tooltip is exactly where the .invsee GUI obtains its text.
        if (setBonusLore.isEmpty()) {
            for (String line : boots.getTooltip(player, false)) {
                if (isSetBonusLine(line)) setBonusLore = line;
            }
        }
        String chosen = !setBonusLore.isEmpty() ? setBonusLore : lastNonemptyLore;
        return firstFormattedWord(chosen);
    }

    /** Optional on-screen diagnosis: no chat spam and no guesswork. */
    private String getBootsLoreDebug(final EntityLivingBase target) {
        ItemStack boots = resolveTargetBoots(target);
        if (boots == null) return "NO BOOTS (target=" + target.getName() + ")";
        int count = 0;
        if (boots.hasTagCompound() && boots.getTagCompound().hasKey("display", 10)) {
            NBTTagCompound display = boots.getTagCompound().getCompoundTag("display");
            if (display.hasKey("Lore", 9)) count = display.getTagList("Lore", 8).tagCount();
        }
        String word = getBootsLoreFirstWord(target);
        String printable = EnumChatFormatting.getTextWithoutFormattingCodes(word);
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(boots.getDisplayName());
        if (name != null && name.length() > 16) name = name.substring(0, 16);
        return (name == null ? "?" : name) + ", lore=" + count + ", word="
                + (printable == null || printable.isEmpty() ? "NONE" : printable);
    }

	private static boolean hasVisibleText(final String line) {
		if (line == null) return false;
		final String unformatted = EnumChatFormatting.getTextWithoutFormattingCodes(line);
		return unformatted != null && !unformatted.trim().isEmpty();
	}

	private static boolean isSetBonusLine(final String line) {
		if (!hasVisibleText(line)) return false;
		return EnumChatFormatting.getTextWithoutFormattingCodes(line)
				.toUpperCase(java.util.Locale.ROOT).contains("SET BONUS");
	}

	private static String firstFormattedWord(final String line) {
		if (!hasVisibleText(line)) return "";
		// Preserve leading formatting codes while skipping spaces that precede
		// the actual word (e.g. "§b §lANCIENT SET BONUS").
		StringBuilder formatting = new StringBuilder();
		StringBuilder word = new StringBuilder();
		boolean started = false;
		for (int i = 0; i < line.length(); i++) {
			char ch = line.charAt(i);
			if (ch == '\u00a7' && i + 1 < line.length()) {
				if (!started) formatting.append(ch).append(line.charAt(i+1));
				else word.append(ch).append(line.charAt(i+1));
				i++;
				continue;
			}
			if (Character.isWhitespace(ch)) {
				if (started) break;
				continue;
			}
			started=true;
			word.append(ch);
		}
		return started ? formatting.append(word).toString() : "";
	}


        public static Color fade(long offset, float fade) {
            float hue = (float) (System.nanoTime() + offset) / 1.0E10F % 1.0F;
            long color = Long.parseLong(Integer.toHexString(Integer.valueOf(Color.HSBtoRGB(hue, 1.0F, 1.0F)).intValue()),
                    16);
            Color c = new Color((int) color);
            return new Color(c.getRed() / 255.0F * fade, c.getGreen() / 255.0F * fade, c.getBlue() / 255.0F * fade,
                    c.getAlpha() / 155.0F);
        }

        public static int getRainbow(int speed, int offset) {
            float hue = (float) ((System.currentTimeMillis() * 1 + offset / 2) % speed * 2);
            hue /= speed;
            return Color.getHSBColor(hue, 1.0F, 1.0F).getRGB();
    }
}
