package client.ashido.impl.modules.render;

import java.awt.Color;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.target.Targets;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.RenderEvent;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Always-on 2D box ESP. All loaded entities matching the enabled filters are
 * projected, including entities hidden by walls. Chams also always use both
 * visible and obscured passes when enabled.
 */
public class ESP extends BaseModule {
    public static ModeValue color = new ModeValue("Color", new String[] { "Health", "Custom" }, "Custom");
    public static OptionValue players = new OptionValue("Players", true);
    public static OptionValue mobs = new OptionValue("Mobs", false);
    private static final OptionValue bats = new OptionValue("Bats", false);
    public static OptionValue animals = new OptionValue("Animals", false);

    public static SliderValue colorRed = new SliderValue("Red", 0.6f, 0.0f, 1.0f, 0.1f);
    public static SliderValue colorBlue = new SliderValue("Blue", 1.0f, 0.0f, 1.0f, 0.1f);
    public static SliderValue colorGreen = new SliderValue("Green", 0.25f, 0.0f, 1.0f, 0.1f);
    public static SliderValue colorAlpha = new SliderValue("Alpha", 1.0f, 0.0f, 1.0f, 0.1f);
    public static OptionValue healthBar = new OptionValue("Health Bar", true);
    public static OptionValue healthFill = new OptionValue("Health Box Fill", false);
    public static OptionValue chams = new OptionValue("Chams", false);
    public static ModeValue visibleChamsColor = new ModeValue("Visible Chams", new String[] {
            "Purple", "Pink", "Cyan", "Green", "Red", "White"
    }, "Purple");
    public static ModeValue hiddenChamsColor = new ModeValue("Hidden Chams", new String[] {
            "Dark Purple", "Purple", "Pink", "Cyan", "Green", "Red"
    }, "Dark Purple");
    public static SliderValue chamsOpacity = new SliderValue("Chams Opacity", 0.80f, 0.15f, 1.0f, 0.05f);

    private final List<ProjectedBox> projectedBoxes = new ArrayList<ProjectedBox>();

    // Capture the same OpenGL matrices used by the actual world-render pass.
    private static final FloatBuffer worldModelView = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer worldProjection = BufferUtils.createFloatBuffer(16);
    private static final IntBuffer worldViewport = BufferUtils.createIntBuffer(16);
    private static boolean cameraReady;
    private static float cameraPartialTicks;
    private static double cameraRenderX, cameraRenderY, cameraRenderZ;

    /** Called from EntityRenderer immediately before RenderWorldEvent dispatch. */
    public static void captureWorldCamera(final float partialTicks) {
        cameraReady = false;
        if (mc.thePlayer == null || mc.theWorld == null) return;
        worldModelView.clear();
        worldProjection.clear();
        worldViewport.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, worldModelView);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, worldProjection);
        GL11.glGetInteger(GL11.GL_VIEWPORT, worldViewport);
        cameraPartialTicks = partialTicks;
        // RenderGlobal updates RenderManager.renderPos only *later* in the frame.
        // Derive the camera origin from the same interpolated view entity used
        // by RenderGlobal.renderEntities, avoiding a one-frame camera offset.
        final Entity camera = mc.getRenderViewEntity();
        if (camera == null) return;
        cameraRenderX = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partialTicks;
        cameraRenderY = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partialTicks;
        cameraRenderZ = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partialTicks;
        cameraReady = worldViewport.get(2) > 0 && worldViewport.get(3) > 0;
    }


    private static final class ProjectedBox {
        float left, top, right, bottom, health, distance;
        EntityLivingBase entity;
        ProjectedBox(EntityLivingBase entity, float left, float top, float right, float bottom,
                float health, float distance) {
            this.entity = entity;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.health = health;
            this.distance = distance;
        }
    }


    public ESP() {
        setType(Type.RENDER);
        addValue(color);
        addValue(players);
       // addValue(mobs);
      //  addValue(animals);
        addValue(bats);
        addValue(colorRed);
        addValue(colorBlue);
        addValue(colorGreen);
        addValue(colorAlpha);
        addValue(healthBar);
        addValue(healthFill);
       // addValue(chams);
       // addValue(visibleChamsColor);
       // addValue(hiddenChamsColor);
      //  addValue(chamsOpacity);
    }

    @Override
    public void onDisable() {
        projectedBoxes.clear();
        super.onDisable();
    }

    @EventImpl
    public void onRender(RenderEvent.RenderWorldEvent event) {
        update2DBoxes();
    }

    /** Called after the 3D world has been drawn; draw boxes in GUI coordinates. */
    @EventImpl
    public void renderOverlay(RenderEvent.IngameOverlayEvent event) {
        if (!event.isPost() || mc.theWorld == null || mc.thePlayer == null) return;
        final int oldMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        // Draw in the exact scaled GUI coordinate system, regardless of
        // transformations left behind by another RenderOverlay listener.
        GL11.glOrtho(0, event.getScreenWidth(), event.getScreenHeight(), 0, -1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        try {
            drawEspOverlay();
        } finally {
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(oldMode);
            GL11.glPopAttrib();
        }
    }

    private void drawEspOverlay() {
        for (ProjectedBox box : projectedBoxes) {
            if (box.entity == null || box.entity.isDead) continue;
            final float left = box.left;
            final float right = box.right;
            final float top = box.top;
            final float bottom = box.bottom;
            final float height = bottom - top;
            if (height < 1 || right - left < 1) continue;
            final int rgb = getBoxColor(box);
            final int accent = (0xff << 24) | (rgb & 0x00ffffff);
            final int black = 0xd9000000;
            final float hp = box.health;

            if (healthFill.getValue() && hp > 0f) {
                // Filling starts at the feet and grows upwards with health.
                final float fillTop = bottom - height * hp;
                rect(left + 1, fillTop, right - 1, bottom - 1,
                        (Math.min(120, Math.max(35, (int)(colorAlpha.getValue() * 90))) << 24)
                                | (accent & 0x00ffffff));
            }

            // One standard 2D full box with a readable dark outline.
            outline(left - 1f, top - 1f, right + 1f, bottom + 1f, 1f, black);
            outline(left, top, right, bottom, 1f, accent);
            outline(left + 1f, top + 1f, right - 1f, bottom - 1f, 1f, black);

            if (healthBar.getValue()) {
                final float bx = left - 5f;
                rect(bx - 1f, top - 1f, bx + 3f, bottom + 1f, black);
                rect(bx, top, bx + 2f, bottom, 0xaa17131e);
                if (hp > 0f) {
                    int hpColor = 0xff000000 | (Color.HSBtoRGB(hp / 3.0f, 0.88f, 1.0f) & 0x00ffffff);
                    rect(bx, bottom - height * hp, bx + 2f, bottom, hpColor);
                }
            }
        }
    }

    private static void rect(float left, float top, float right, float bottom, int color) {
        if (right <= left || bottom <= top) return;
        // The overlay saves and restores raw GL state. Keep its draw calls
        // out of GlStateManager so its cached state remains in sync.
        GL11.glColor4ub((byte) (color >> 16), (byte) (color >> 8), (byte) color, (byte) (color >>> 24));
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(left, bottom);
        GL11.glVertex2f(right, bottom);
        GL11.glVertex2f(right, top);
        GL11.glVertex2f(left, top);
        GL11.glEnd();
    }

    private static void outline(float l, float t, float r, float b, float w, int color) {
        if (r <= l || b <= t) return;
        rect(l, t, r, t + w, color);
        rect(l, b - w, r, b, color);
        rect(l, t + w, l + w, b - w, color);
        rect(r - w, t + w, r, b - w, color);
    }

    private int getBoxColor(ProjectedBox box) {
        if (box.entity instanceof EntityPlayer && Targets.isFriend(box.entity.getName()))
            return 0xff4be8d6;
        final String choice = color.getMode();
        if (choice.equalsIgnoreCase("Health"))
            return 0xff000000 | (Color.HSBtoRGB(box.health / 3.0f, 0.9f, 1f) & 0x00ffffff);
        final int r = Math.round(clamp(colorRed.getValue()) * 255f);
        final int g = Math.round(clamp(colorGreen.getValue()) * 255f);
        final int b = Math.round(clamp(colorBlue.getValue()) * 255f);
        return 0xff000000 | (r << 16) | (g << 8) | b;
    }

    private static float clamp(float f) { return Math.max(0f, Math.min(1f, f)); }

    /**
     * Project entity bounding boxes using the exact world camera saved by
     * EntityRenderer. Rebuilding setupCameraTransform() during an event can
     * diverge from the scene's real camera, especially with OptiFine or mods.
     */
    private void update2DBoxes() {
        projectedBoxes.clear();
        if (!cameraReady || mc.theWorld == null || mc.thePlayer == null) return;

        final ScaledResolution resolution = new ScaledResolution(mc);
        final float screenW = resolution.getScaledWidth();
        final float screenH = resolution.getScaledHeight();
        final float viewportX = worldViewport.get(0);
        final float viewportY = worldViewport.get(1);
        final float viewportW = worldViewport.get(2);
        final float viewportH = worldViewport.get(3);
        final FloatBuffer result = BufferUtils.createFloatBuffer(3);

        for (Object obj : mc.theWorld.loadedEntityList) {
            if (!(obj instanceof EntityLivingBase)) continue;
            final EntityLivingBase ent = (EntityLivingBase)obj;
            if (ent == mc.thePlayer || !validEntity(ent) || ent.isDead
                    || !ent.isEntityAlive() || ent.isInvisible()
                    || ent.isPlayerSleeping()) continue;
            final float distance = mc.thePlayer.getDistanceToEntity(ent);
            // No range limit or line-of-sight filter: use every loaded valid entity.

            final double px = ent.lastTickPosX + (ent.posX - ent.lastTickPosX) * cameraPartialTicks
                    - cameraRenderX;
            final double py = ent.lastTickPosY + (ent.posY - ent.lastTickPosY) * cameraPartialTicks
                    - cameraRenderY;
            final double pz = ent.lastTickPosZ + (ent.posZ - ent.lastTickPosZ) * cameraPartialTicks
                    - cameraRenderZ;
            // Project all eight corners, not just head and feet. This remains
            // correct while targets rotate or the camera pitches/rolls.
            final double half = ent.width * 0.5 + 0.045;
            final double minY = py - 0.05;
            final double maxY = py + ent.height + 0.08;
            float left = Float.MAX_VALUE, top = Float.MAX_VALUE;
            float right = -Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
            boolean valid = true;

            for (int a = -1; a <= 1 && valid; a += 2) {
                for (int b = 0; b < 2 && valid; b++) {
                    for (int c = -1; c <= 1; c += 2) {
                        result.clear();
                        if (!GLU.gluProject((float)(px + a * half),
                                (float)(b == 0 ? minY : maxY),
                                (float)(pz + c * half),
                                worldModelView, worldProjection, worldViewport, result)) {
                            valid = false;
                            break;
                        }
                        final float z = result.get(2);
                        // Don't draw giant rectangles when a corner is behind
                        // or intersects the near clipping plane.
                        if (!(z > 0f && z < 1f)) {
                            valid = false;
                            break;
                        }
                        final float sx = (result.get(0) - viewportX) / viewportW * screenW;
                        final float sy = (1f - (result.get(1) - viewportY) / viewportH) * screenH;
                        left = Math.min(left, sx);
                        right = Math.max(right, sx);
                        top = Math.min(top, sy);
                        bottom = Math.max(bottom, sy);
                    }
                }
            }
            if (!valid || right <= 0f || left >= screenW || bottom <= 0f || top >= screenH)
                continue;
            left = Math.max(0f, left);
            right = Math.min(screenW, right);
            top = Math.max(0f, top);
            bottom = Math.min(screenH, bottom);
            if (right - left < 2f || bottom - top < 4f) continue;

            final float hp = clamp(ent.getHealth() / Math.max(1f, ent.getMaxHealth()));
            projectedBoxes.add(new ProjectedBox(ent, left, top, right, bottom, hp, distance));
        }
    }

    /** Use the vanilla living entity render transform, but draw a flat-color model. */
    public static boolean shouldRenderChams(EntityLivingBase entity) {
        return chams.getValue() && client.ashido.base.module.ModuleManager.getMod("ESP") != null
                && client.ashido.base.module.ModuleManager.getMod("ESP").isEnabled()
                && ((players.getValue() && entity instanceof EntityPlayer)
                        || (bats.getValue() && entity instanceof EntityBat))
                && entity != mc.thePlayer && entity.isEntityAlive() && !entity.isInvisible()
                && mc.thePlayer != null;
    }

    private static int chamsRGB(String name) {
        if ("Purple".equalsIgnoreCase(name)) return 0xffa45cff;
        if ("Dark Purple".equalsIgnoreCase(name)) return 0xff40215f;
        if ("Pink".equalsIgnoreCase(name)) return 0xffff64cb;
        if ("Cyan".equalsIgnoreCase(name)) return 0xff4de1ff;
        if ("Green".equalsIgnoreCase(name)) return 0xff4ce6a1;
        if ("Red".equalsIgnoreCase(name)) return 0xfffb536e;
        return 0xfffafaff;
    }

    private static void renderSolidModel(ModelBase model, EntityLivingBase ent,
            float limb, float limbAmount, float age, float yaw, float pitch, float scale,
            int rgb, float opacity, boolean hiddenOnly) {
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(hiddenOnly ? GL11.GL_GREATER : GL11.GL_LEQUAL);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f,
                (rgb & 255) / 255f, clamp(opacity));
        model.render(ent, limb, limbAmount, age, yaw, pitch, scale);
    }

    public static void renderChamsModel(ModelBase model, EntityLivingBase ent,
            float limb, float limbAmount, float age, float yaw, float pitch, float scale) {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            // Always render the obscured pass as well as the visible pass.
            renderSolidModel(model, ent, limb, limbAmount, age, yaw, pitch, scale,
                    chamsRGB(hiddenChamsColor.getMode()), chamsOpacity.getValue(), true);
            renderSolidModel(model, ent, limb, limbAmount, age, yaw, pitch, scale,
                    chamsRGB(visibleChamsColor.getMode()), chamsOpacity.getValue(), false);
        } finally {
            GL11.glPopAttrib();
        }
    }

    public static boolean validEntity(final Entity entity) {
        return (players.getValue() && entity instanceof EntityPlayer)
                || (mobs.getValue() && entity instanceof EntityMob)
                || (animals.getValue() && entity instanceof EntityAnimal)
                || (bats.getValue() && entity instanceof EntityBat);
    }
}
