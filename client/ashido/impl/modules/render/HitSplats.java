package client.ashido.impl.modules.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.base.verify.CosmicHitsplatState;
import client.ashido.impl.events.RenderEvent;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;

/** Ketamine's packet-driven Cosmic Combat Text, rendered in Ruin's world pass. */
public final class HitSplats extends BaseModule {
    private final OptionValue enchantments = new OptionValue("Enchantments", true);
    private final OptionValue health = new OptionValue("Health Text", true);
    private final OptionValue follow = new OptionValue("Follow Entities", true);
    private final OptionValue shadow = new OptionValue("Shadow", true);
    private final OptionValue distanceScale = new OptionValue("Scale With Distance", false);
    private final OptionValue throughWalls = new OptionValue("Through Walls", true);
    private final SliderValue scale = new SliderValue("Scale", 1.0F, 0.1F, 2.0F, 0.1F);
    private final SliderValue lifetime = new SliderValue("Duration (ms)", 1000.0F, 100.0F, 3000.0F, 100.0F);
    private final SliderValue range = new SliderValue("Range", 64.0F, 8.0F, 128.0F, 8.0F);

    public HitSplats() {
        setName("Hit Splats");
        setType(Type.COSMIC);
        addValue(enchantments);
        addValue(health);
        addValue(follow);
        addValue(shadow);
        addValue(distanceScale);
        addValue(throughWalls);
        addValue(scale);
        addValue(lifetime);
        addValue(range);
    }

    @Override public void onEnable() {
        clear();
        super.onEnable();
    }

    @Override public void onDisable() {
        super.onDisable();
        clear();
    }

    private void clear() {
        if (mc.getNetHandler() != null) mc.getNetHandler().getCosmicHitsplats().clear();
    }

    @EventImpl
    public void onRender(RenderEvent.RenderWorldEvent event) {
        if (mc.theWorld == null || mc.thePlayer == null || mc.getNetHandler() == null
                || mc.gameSettings.hideGUI) return;
        List<CosmicHitsplatState.Hit> hits = mc.getNetHandler().getCosmicHitsplats()
                .active(System.nanoTime(), (long) lifetime.getValue());
        if (hits.isEmpty()) return;
        RenderManager manager = mc.getRenderManager();
        Entity camera = mc.getRenderViewEntity();
        if (camera == null) return;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GlStateManager.disableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.depthMask(false);
            if (throughWalls.getValue()) GlStateManager.disableDepth();
            for (CosmicHitsplatState.Hit hit : hits) {
                if (hit.health ? !health.getValue() : !enchantments.getValue()) continue;
                double x = hit.x, y = hit.y, z = hit.z;
                if (follow.getValue() && hit.entity != null) {
                    Entity target = hit.entity;
                    if (target.worldObj != mc.theWorld
                            || mc.theWorld.getEntityByID(hit.entityId) != target) continue;
                    float partial = event.getPartialTicks();
                    x = target.lastTickPosX + (target.posX - target.lastTickPosX) * partial + hit.offsetX;
                    y = target.lastTickPosY + (target.posY - target.lastTickPosY) * partial
                            + target.getEyeHeight() + hit.offsetY;
                    z = target.lastTickPosZ + (target.posZ - target.lastTickPosZ) * partial + hit.offsetZ;
                }
                double dx = x - camera.posX, dy = y - camera.posY, dz = z - camera.posZ;
                double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (distance > range.getValue()) continue;
                // The distance option may enlarge combat text, but must never
                // turn a distant hit into a screen-sized textured glyph quad.
                float size = (float) Math.min(0.08D, 0.02D * scale.getValue()
                        * (distanceScale.getValue() ? 1.0D + distance * 0.2D : 1.0D));
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate(x - manager.renderPosX, y - manager.renderPosY,
                            z - manager.renderPosZ);
                    GlStateManager.rotate(-manager.playerViewY, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotate(manager.playerViewX, 1.0F, 0.0F, 0.0F);
                    GlStateManager.scale(-size, -size, size);
                    GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                    mc.fontRendererObj.drawString(hit.text,
                            -mc.fontRendererObj.getStringWidth(hit.text) / 2.0F,
                            0.0F, 0xFFFFFFFF, shadow.getValue());
                } finally {
                    GlStateManager.popMatrix();
                }
            }
        } finally {
            GL11.glPopAttrib();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
