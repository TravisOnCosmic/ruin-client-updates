package client.ashido.impl.events.renderer;

import java.util.List;

import org.lwjgl.opengl.GL11;

import client.ashido.impl.waypoint.CosmicPingStore;
import client.ashido.impl.waypoint.CosmicPingLocalStressTest;
import client.ashido.impl.waypoint.CosmicPingSimulatedLoadTest;
import client.ashido.impl.waypoint.CosmicPingStore.Ping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.renderer.GlStateManager;

/** Renders Cosmic's short-lived, dimension-aware Ping Allies markers in any world. */
public final class CosmicPingOverlay {
    private CosmicPingOverlay() { }

    public static void render() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null || mc.fontRendererObj == null) return;
        NetHandlerPlayClient connection = mc.getNetHandler();
        if (connection != null) {
            CosmicPingStore store = connection.getCosmicPingStore();
            List<Ping> visible = store.visible(mc.thePlayer.dimension, System.currentTimeMillis());
            for (Ping ping : visible) {
                renderPing(mc, ping);
            }
        }
        // Render synthetic test markers separately; never mix them into the live network store.
        for (Ping ping : CosmicPingLocalStressTest.visible(mc.theWorld,
                mc.thePlayer.dimension, System.currentTimeMillis())) {
            renderPing(mc, ping);
        }
        for (Ping ping : CosmicPingSimulatedLoadTest.visible(mc.theWorld,
                mc.thePlayer.dimension, System.currentTimeMillis())) {
            renderPing(mc, ping);
        }
    }

    private static void renderPing(Minecraft mc, Ping ping) {
        double x = ping.x - mc.getRenderManager().renderPosX;
        double y = ping.y - mc.getRenderManager().renderPosY;
        double z = ping.z - mc.getRenderManager().renderPosZ;
        double dx = mc.thePlayer.posX - ping.x;
        double dy = mc.thePlayer.posY - ping.y;
        double dz = mc.thePlayer.posZ - ping.z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        // Keep far pings inside the camera's render range. Their position is a
        // direction marker; the label below still reports the real distance.
        double cameraDistance = Math.sqrt(x * x + y * y + z * z);
        double markerRange = Math.max(24d, Math.min(96d,
                mc.gameSettings.renderDistanceChunks * 12d));
        boolean directional = cameraDistance > markerRange;
        if (directional) {
            double fraction = markerRange / cameraDistance;
            x *= fraction;
            y *= fraction;
            z *= fraction;
        }
        double beamHeight = directional ? 24d : 128d;
        float red = ping.allies ? 1f : 1f;
        float green = ping.allies ? 0.12f : 1f;
        float blue = ping.allies ? 0.12f : 1f;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LINE_BIT | GL11.GL_CURRENT_BIT);
        GlStateManager.pushMatrix();
        try {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glLineWidth(3.8f);
        GL11.glColor4f(red, green, blue, .30f);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3d(x, y - 4, z);
        GL11.glVertex3d(x, y + beamHeight, z);
        GL11.glEnd();
        GL11.glLineWidth(1.4f);
        GL11.glColor4f(red, green, blue, .95f);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3d(x, y - 4, z);
        GL11.glVertex3d(x, y + beamHeight, z);
        GL11.glEnd();

        // Billboard is always legible even when the ping is behind terrain.
        GlStateManager.pushMatrix();
        try {
        GlStateManager.translate(x, y + 2.8d, z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1f, 0f, 0f);
        float scale = (float) Math.min(.055d,
                Math.max(.026d, .022d + Math.min(cameraDistance, markerRange) * .00032d));
        GlStateManager.scale(-scale, -scale, scale);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        String name = ping.sender + (ping.allies ? " [Allies]" : " [Faction]")
                + (directional ? " >" : "");
        String meters = ((int)Math.min(999999d, distance)) + "m";
        int color = ping.color();
        mc.fontRendererObj.drawStringWithShadow(name,
                -mc.fontRendererObj.getStringWidth(name) / 2f, 0f, color);
        mc.fontRendererObj.drawStringWithShadow(meters,
                -mc.fontRendererObj.getStringWidth(meters) / 2f, 11f, 0xFFE0E0E0);
        } finally {
            GlStateManager.popMatrix();
        }
        } finally {
            GlStateManager.popMatrix();
            GL11.glPopAttrib();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }
}
