package client.ashido.base.render.ui.cosmic;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Properties;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.lwjgl.opengl.GL11;
import org.lwjgl.input.Keyboard;

import client.ashido.base.event.EventImpl;
import client.ashido.base.event.EventProcessor;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.KeyboardEvent;
import client.ashido.impl.events.RenderEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.world.border.WorldBorder;

/** Cosmetic extras kept separate from the Skeet module list. */
public final class CosmicExtras {
    private static final CosmicExtras INSTANCE = new CosmicExtras();
    private static final Properties FLAGS = new Properties();
    private static final net.minecraft.util.EnumParticleTypes[] PARTICLE_TYPES =
            net.minecraft.util.EnumParticleTypes.values();
    private static File file;
    private final Deque<double[]> trail = new ArrayDeque<double[]>();
    private Object trailWorld;
    private boolean sneakLatched;
    private String eventName;
    private long eventExpiry;

    private CosmicExtras() { }

    public static void initialize() {
        file = new File(new File(Minecraft.getMinecraft().mcDataDir, "Ruin"), "CosmicExtras.properties");
        if (file.isFile()) try (FileInputStream input = new FileInputStream(file)) { FLAGS.load(input); }
        catch (IOException ignored) { }
        EventProcessor.register(INSTANCE);
    }

    public static boolean supports(String name) {
        return "LIQUID RENDERING".equals(name) || "BREADCRUMBS".equals(name) || "CHUNK BORDERS".equals(name)
                || "WORLD BORDER".equals(name) || "TOGGLE SNEAK".equals(name)
                || "ZOOM".equals(name) || "SCOREBOARD".equals(name)
                || "CROSSHAIR".equals(name) || "POTION HUD".equals(name)
                || "TOOLTIPS".equals(name) || "POTION COLORS".equals(name)
                || "CHAT POSITION".equals(name) || "COSMIC POLLS".equals(name)
                || "EVENT HUD".equals(name)
                || "DISABLE SCREEN DARKENING BEHIND INVENTORIES".equals(name)
                || "HIDE CHAT BACKGROUND".equals(name)
                || "DISABLE FIRE EFFECT".equals(name)
                || "DISABLE SHADOW".equals(name)
                || "DISABLE ITEM RENDERING".equals(name)
                || "DISABLE POTION PARTICLES".equals(name)
                || "DISABLE WEATHER PARTICLES".equals(name)
                || "DISABLE LIQUID PARTICLES".equals(name)
                || "DISABLE REDSTONE PARTICLES".equals(name)
                || "DISABLE SMOKE PARTICLES".equals(name)
                || "DISABLE FLAME PARTICLES".equals(name)
                || "DISABLE PVP PARTICLES".equals(name)
                || "DISABLE BLOCK-BREAK PARTICLES".equals(name)
                || "DISABLE MOBS IN SPAWNERS".equals(name)
                || "DISABLE ITEM FRAME RENDERING".equals(name)
                || "DISABLE PAINTING RENDERING".equals(name)
                || "PEACEFUL MINING".equals(name);
    }

    public static boolean hideParticle(int id) {
        if (id < 0 || id >= PARTICLE_TYPES.length) return false;
        net.minecraft.util.EnumParticleTypes p = PARTICLE_TYPES[id];
        if (p.getParticleID() != id) return false;
        switch (p) {
            case WATER_BUBBLE: case WATER_SPLASH: case WATER_WAKE: case WATER_DROP:
            case SUSPENDED: case SUSPENDED_DEPTH: case DRIP_WATER: case DRIP_LAVA:
                return enabled("DISABLE LIQUID PARTICLES");
            case REDSTONE: return enabled("DISABLE REDSTONE PARTICLES");
            case SMOKE_NORMAL: case SMOKE_LARGE: return enabled("DISABLE SMOKE PARTICLES");
            case FLAME: case LAVA: return enabled("DISABLE FLAME PARTICLES");
            case CRIT: case CRIT_MAGIC: return enabled("DISABLE PVP PARTICLES");
            case BLOCK_CRACK: case BLOCK_DUST: return enabled("DISABLE BLOCK-BREAK PARTICLES");
            case SPELL: case SPELL_INSTANT: case SPELL_MOB: case SPELL_MOB_AMBIENT:
            case SPELL_WITCH: return enabled("DISABLE POTION PARTICLES");
            default: return false;
        }
    }

    public static boolean customCrosshair() {
        return Boolean.parseBoolean(FLAGS.getProperty("CROSSHAIR CUSTOM", "false"));
    }

    public static void setCustomCrosshair(boolean custom) {
        FLAGS.setProperty("CROSSHAIR CUSTOM", Boolean.toString(custom));
        save();
    }

    public static int crosshairValue(String key, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max,
                Integer.parseInt(FLAGS.getProperty("CROSSHAIR " + key, Integer.toString(fallback))))); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    public static void setCrosshairValue(String key, int value, int min, int max) {
        FLAGS.setProperty("CROSSHAIR " + key, Integer.toString(Math.max(min, Math.min(max, value))));
    }

    public static boolean crosshairOption(String key, boolean fallback) {
        return Boolean.parseBoolean(FLAGS.getProperty("CROSSHAIR " + key, Boolean.toString(fallback)));
    }

    public static void toggleCrosshairOption(String key, boolean fallback) {
        FLAGS.setProperty("CROSSHAIR " + key, Boolean.toString(!crosshairOption(key, fallback)));
        save();
    }

    public static void setCrosshairColor(int rgb) {
        setCrosshairValue("RED", rgb >> 16 & 255, 0, 255);
        setCrosshairValue("GREEN", rgb >> 8 & 255, 0, 255);
        setCrosshairValue("BLUE", rgb & 255, 0, 255);
        save();
    }

    public static int crosshairColor() {
        return 0xFF000000
                | crosshairValue("RED", 255, 0, 255) << 16
                | crosshairValue("GREEN", 255, 0, 255) << 8
                | crosshairValue("BLUE", 255, 0, 255);
    }

    public static void drawCrosshair(int cx, int cy) {
        int length = crosshairValue("SIZE", 6, 1, 12);
        int gap = crosshairValue("GAP", 7, 0, 12);
        int thickness = crosshairValue("THICKNESS", 1, 1, 4);
        int half = thickness / 2;
        int color = crosshairColor();
        if (crosshairOption("DYNAMIC", false)) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.thePlayer != null) {
                double speed = Math.sqrt(mc.thePlayer.motionX * mc.thePlayer.motionX
                        + mc.thePlayer.motionZ * mc.thePlayer.motionZ);
                gap += Math.min(12, (int)Math.round(speed * crosshairValue("BOUNCE", 10, 0, 20)));
            }
        }
        crosshairRect(cx - half, cy - gap - length, cx - half + thickness, cy - gap, color);
        crosshairRect(cx - half, cy + gap + 1, cx - half + thickness, cy + gap + 1 + length, color);
        crosshairRect(cx - gap - length, cy - half, cx - gap, cy - half + thickness, color);
        crosshairRect(cx + gap + 1, cy - half, cx + gap + 1 + length, cy - half + thickness, color);
        if (crosshairOption("DOT", true)) {
            int dot = crosshairValue("DOT SIZE", 2, 1, 5);
            crosshairRect(cx - dot / 2, cy - dot / 2,
                    cx - dot / 2 + dot, cy - dot / 2 + dot, color);
        }
    }

    private static void crosshairRect(int x1, int y1, int x2, int y2, int color) {
        if (crosshairOption("BORDER", true))
            Gui.drawRect(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xD9000000);
        Gui.drawRect(x1, y1, x2, y2, color);
    }

    public static boolean enabled(String name) {
        boolean defaultOn = "ZOOM".equals(name) || "SCOREBOARD".equals(name)
                || "CROSSHAIR".equals(name) || "POTION HUD".equals(name)
                || "TOOLTIPS".equals(name) || "CHAT POSITION".equals(name)
                || "COSMIC POLLS".equals(name) || "EVENT HUD".equals(name);
        return Boolean.parseBoolean(FLAGS.getProperty(name, Boolean.toString(defaultOn)));
    }

    public static boolean peacefulMining() {
        Minecraft mc = Minecraft.getMinecraft();
        return enabled("PEACEFUL MINING") && mc.thePlayer != null
                && mc.thePlayer.getHeldItem() != null
                && mc.thePlayer.getHeldItem().getItem() instanceof net.minecraft.item.ItemPickaxe;
    }

    public static int intensity(String name, int fallback) {
        try { return Math.max(0, Math.min(200, Integer.parseInt(FLAGS.getProperty(name, Integer.toString(fallback))))); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    public static int renderDistance(String name) {
        return Math.max(8, Math.min(128, intensity(name, 128)));
    }

    public static boolean liquidOption(String name) {
        return Boolean.parseBoolean(FLAGS.getProperty("LIQUID " + name, "true"));
    }

    public static void toggleLiquidOption(String name) {
        FLAGS.setProperty("LIQUID " + name, Boolean.toString(!liquidOption(name)));
        save();
    }

    public static int liquidOpacity(String name) {
        return Math.max(0, Math.min(100, intensity("LIQUID " + name, 100)));
    }

    public static void setLiquidOpacity(String name, int opacity) {
        setIntensity("LIQUID " + name, Math.max(0, Math.min(100, opacity)));
    }

    public static int liquidAnimationSpeed(String name) {
        return intensity("LIQUID " + name + " ANIMATION SPEED", 100);
    }

    public static void setLiquidAnimationSpeed(String name, int percent) {
        setIntensity("LIQUID " + name + " ANIMATION SPEED", percent);
    }

    public static String liquidFog(String name) {
        String mode = FLAGS.getProperty("LIQUID " + name + " FOG", "Normal");
        return "Clear".equals(mode) || "Off".equals(mode) ? mode : "Normal";
    }

    public static void cycleLiquidFog(String name) {
        String mode = liquidFog(name);
        FLAGS.setProperty("LIQUID " + name + " FOG",
                "Normal".equals(mode) ? "Clear" : "Clear".equals(mode) ? "Off" : "Normal");
        save();
    }

    public static int liquidKey() {
        try { return Integer.parseInt(FLAGS.getProperty("LIQUID KEY", "0")); }
        catch (NumberFormatException ignored) { return 0; }
    }

    public static void setLiquidKey(int key) {
        FLAGS.setProperty("LIQUID KEY", Integer.toString(Math.max(0, key)));
        save();
    }

    public static String firstPersonFireEffect() {
        String mode = FLAGS.getProperty("FIRST PERSON FIRE EFFECT", "Vanilla");
        return "Off".equals(mode) || "Low".equals(mode) ? mode : "Vanilla";
    }

    public static void cycleFirstPersonFireEffect() {
        String mode = firstPersonFireEffect();
        FLAGS.setProperty("FIRST PERSON FIRE EFFECT",
                "Low".equals(mode) ? "Vanilla" : "Vanilla".equals(mode) ? "Off" : "Low");
        save();
    }

    public static void setIntensity(String name, int value) {
        FLAGS.setProperty(name, Integer.toString(Math.max(0, Math.min(200, value))));
    }

    public static void saveSettings() { save(); }

    public static void receiveEvent(String json) {
        try {
            JsonObject data = new JsonParser().parse(json).getAsJsonObject();
            String name = data.get("name").getAsString();
            long time = data.get("time").getAsLong();
            Minecraft.getMinecraft().addScheduledTask(() -> {
                if (time <= 0 || name.isEmpty()) { INSTANCE.eventName = null; return; }
                INSTANCE.eventName = name;
                long now = System.currentTimeMillis();
                long timestamp = (time >= 1000000000L && time < 10000000000L)
                        || time < 100000L ? time * 1000L : time;
                long duration = timestamp > now ? timestamp - now : timestamp;
                INSTANCE.eventExpiry = now + Math.max(1000, Math.min(86400000, duration));
            });
        } catch (RuntimeException ignored) { }
    }

    public static void setEnabled(String name, boolean enabled) {
        if (!supports(name)) return;
        FLAGS.setProperty(name, Boolean.toString(enabled));
        if ("TOGGLE SNEAK".equals(name) && !enabled) {
            INSTANCE.sneakLatched = false;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.gameSettings != null) mc.gameSettings.keyBindSneak.pressed = false;
        }
        save();
    }

    private static void save() {
        if (file != null) {
            File parent = file.getParentFile();
            if (!parent.isDirectory()) parent.mkdirs();
            try (FileOutputStream output = new FileOutputStream(file)) {
                FLAGS.store(output, "Cosmic-style Ruin extras");
            } catch (IOException ignored) { }
        }
    }

    @EventImpl public void onKey(KeyboardEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen == null && mc.theWorld != null && liquidKey() != Keyboard.KEY_NONE
                && event.key == liquidKey()) {
            setEnabled("LIQUID RENDERING", !enabled("LIQUID RENDERING"));
            if (mc.renderGlobal != null) mc.renderGlobal.loadRenderers();
        }
        if (enabled("TOGGLE SNEAK") && mc.currentScreen == null
                && event.key == mc.gameSettings.keyBindSneak.getKeyCode())
            sneakLatched = !sneakLatched;
    }

    @EventImpl public void onTick(GameTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        CosmicPollScreen.maybeOpen();
        if (mc.thePlayer == null || mc.theWorld == null) {
            trail.clear(); trailWorld = null; sneakLatched = false; eventName = null; return;
        }
        if (enabled("TOGGLE SNEAK") && mc.currentScreen == null)
            mc.gameSettings.keyBindSneak.pressed = sneakLatched;
        if (!enabled("BREADCRUMBS")) { trail.clear(); return; }
        if (trailWorld != mc.theWorld) { trail.clear(); trailWorld = mc.theWorld; }
        double x = mc.thePlayer.posX, y = mc.thePlayer.posY + .08, z = mc.thePlayer.posZ;
        double[] last = trail.peekLast();
        if (last != null && (x-last[0])*(x-last[0]) + (y-last[1])*(y-last[1])
                + (z-last[2])*(z-last[2]) > 1024) {
            trail.clear();
            last = null;
        }
        if (last == null || (x-last[0])*(x-last[0]) + (y-last[1])*(y-last[1])
                + (z-last[2])*(z-last[2]) >= .25) {
            trail.addLast(new double[] {x, y, z});
            while (trail.size() > 256) trail.removeFirst();
        }
    }

    @EventImpl public void onRender(RenderEvent.RenderWorldEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        boolean breadcrumbs = enabled("BREADCRUMBS") && trail.size() > 1;
        boolean chunks = enabled("CHUNK BORDERS");
        boolean border = enabled("WORLD BORDER");
        if (!breadcrumbs && !chunks && !border) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            GL11.glLineWidth(1.5f);
            if (breadcrumbs) renderTrail();
            if (chunks) renderChunk(mc);
            if (border) renderBorder(mc);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            GlStateManager.enableTexture2D();
            GlStateManager.color(1, 1, 1, 1);
        }
    }

    @EventImpl public void onOverlay(RenderEvent.IngameOverlayEvent event) {
        if (!event.isPost() || !enabled("EVENT HUD") || eventName == null) return;
        long left = eventExpiry - System.currentTimeMillis();
        if (left <= 0) { eventName = null; return; }
        Minecraft mc = Minecraft.getMinecraft();
        String label = eventName + "  " + (left / 60000) + ":" +
                String.format(java.util.Locale.ROOT, "%02d", (left / 1000) % 60);
        int width = mc.fontRendererObj.getStringWidth(label);
        mc.fontRendererObj.drawStringWithShadow(label,
                (event.getScreenWidth() - width) / 2, 6, 0xFFCFB4EE);
    }

    private void renderTrail() {
        GL11.glColor4f(.69f, .34f, .97f, .85f);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for (double[] point : trail)
            GL11.glVertex3d(point[0] - RenderManager.renderPosX,
                    point[1] - RenderManager.renderPosY, point[2] - RenderManager.renderPosZ);
        GL11.glEnd();
    }

    private void renderChunk(Minecraft mc) {
        int x = (int)Math.floor(mc.thePlayer.posX / 16.0) * 16;
        int z = (int)Math.floor(mc.thePlayer.posZ / 16.0) * 16;
        GL11.glColor4f(.40f, .84f, 1f, .68f);
        GL11.glBegin(GL11.GL_LINES);
        for (int bx = x; bx <= x + 16; bx += 16)
            for (int bz = z; bz <= z + 16; bz += 16) {
                GL11.glVertex3d(bx - RenderManager.renderPosX, 0 - RenderManager.renderPosY,
                        bz - RenderManager.renderPosZ);
                GL11.glVertex3d(bx - RenderManager.renderPosX, 256 - RenderManager.renderPosY,
                        bz - RenderManager.renderPosZ);
            }
        for (int by = 0; by <= 256; by += 16) {
            line(x, by, z, x + 16, by, z);
            line(x, by, z + 16, x + 16, by, z + 16);
            line(x, by, z, x, by, z + 16);
            line(x + 16, by, z, x + 16, by, z + 16);
        }
        GL11.glEnd();
    }

    private void renderBorder(Minecraft mc) {
        WorldBorder worldBorder = mc.theWorld.getWorldBorder();
        if (worldBorder == null) return;
        double half = worldBorder.getDiameter() / 2.0;
        double minX = worldBorder.getCenterX() - half, maxX = worldBorder.getCenterX() + half;
        double minZ = worldBorder.getCenterZ() - half, maxZ = worldBorder.getCenterZ() + half;
        double px = mc.thePlayer.posX, pz = mc.thePlayer.posZ;
        GL11.glColor4f(1f, .25f, .35f, .8f);
        GL11.glBegin(GL11.GL_LINES);
        if (Math.abs(px - minX) < 96) borderLine(minX, pz, true);
        if (Math.abs(px - maxX) < 96) borderLine(maxX, pz, true);
        if (Math.abs(pz - minZ) < 96) borderLine(minZ, px, false);
        if (Math.abs(pz - maxZ) < 96) borderLine(maxZ, px, false);
        GL11.glEnd();
    }

    private void borderLine(double edge, double along, boolean xEdge) {
        double start = Math.floor((along - 48) / 8) * 8;
        for (double pos = start; pos <= along + 48; pos += 8) {
            if (xEdge) line(edge, 0, pos, edge, 256, pos);
            else line(pos, 0, edge, pos, 256, edge);
        }
    }

    private void line(double x1, double y1, double z1, double x2, double y2, double z2) {
        GL11.glVertex3d(x1 - RenderManager.renderPosX, y1 - RenderManager.renderPosY,
                z1 - RenderManager.renderPosZ);
        GL11.glVertex3d(x2 - RenderManager.renderPosX, y2 - RenderManager.renderPosY,
                z2 - RenderManager.renderPosZ);
    }
}
