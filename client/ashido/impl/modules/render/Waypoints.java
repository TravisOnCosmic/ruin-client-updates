package client.ashido.impl.modules.render;

import client.ashido.base.Client;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.render.ui.clickgui.VisualColors;
import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.ColorUtils;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.RenderEvent;
import client.ashido.impl.waypoint.WayPoint;
import client.ashido.impl.waypoint.WaypointManager;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.AxisAlignedBB;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.lwjgl.opengl.GL11;

public class Waypoints extends BaseModule {
	
	private static final Pattern COORD_PATTERN =
	        Pattern.compile("(.+?)'s(?: ping)? coordinates: (-?\\d+)x\\s+(-?\\d+)y\\s+(-?\\d+)z");
	
    public Waypoints() {
        setName("Waypoints");
        setType(Type.RENDER);
        setVisible(false);
    }

    @EventImpl
    public void onRender(RenderEvent.RenderWorldEvent event) {
	if (mc.thePlayer == null || mc.theWorld == null) return;
	for (WayPoint wp : WaypointManager.getWaypoints()) {
		double x = wp.getX() - mc.getRenderManager().renderPosX;
		double y = wp.getY() - mc.getRenderManager().renderPosY;
		double z = wp.getZ() - mc.getRenderManager().renderPosZ;
		// Keep distant markers within the view range without changing the
		// distance displayed on the label.
		double cameraDistance = Math.sqrt(x * x + y * y + z * z);
		if (cameraDistance > 96d) {
			double ratio = 96d / cameraDistance;
			x *= ratio;
			y *= ratio;
			z *= ratio;
		}
		drawBeacon(x, y, z);
		drawWaypointTag(wp, x, y, z, Math.min(cameraDistance, 96d));
	}
    	}
    /** Short beacon at the marker, visible through terrain. */
    private void drawBeacon(final double x, final double y, final double z) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		final int color = VisualColors.color("Waypoints");
        final float r = ((color >> 16) & 255) / 255f;
        final float g = ((color >> 8) & 255) / 255f;
        final float b = (color & 255) / 255f;
        GL11.glLineWidth(6f);
        GL11.glColor4f(r, g, b, .17f);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3d(x, y - 2d, z);
        GL11.glVertex3d(x, y + 9d, z);
        GL11.glEnd();
        GL11.glLineWidth(1.5f);
        GL11.glColor4f(r, g, b, .86f);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3d(x, y - 2d, z);
        GL11.glVertex3d(x, y + 9d, z);
        GL11.glEnd();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }

    private ChatLine lastReadChatLine;

    /** Check only newly received chat lines; never subList(0, 4) on a short list. */
    @EventImpl
    public void onGameTick(final GameTickEvent e) {
        if (mc.theWorld == null || mc.thePlayer == null || mc.ingameGUI == null) return;
        final List<ChatLine> lines = mc.ingameGUI.getChatGUI().getChatLines();
        if (lines.isEmpty()) return;
        final ChatLine latest = lines.get(0);
        if (latest == lastReadChatLine) return;
        lastReadChatLine = latest;
        handlePingMessage(latest.getChatComponent().getUnformattedText());
    }

    public static void handlePingMessage(String message) {
    	

        Matcher matcher = COORD_PATTERN.matcher(message);

        if (!matcher.find())
            return;

        String player = matcher.group(1);

        int x = Integer.parseInt(matcher.group(2));
        int y = Integer.parseInt(matcher.group(3));
        int z = Integer.parseInt(matcher.group(4));

        WaypointManager.add(player, x, y, z);

        Client.print("Added waypoint for " + player +
                " at " + x + ", " + y + ", " + z);
    }
    
    /** Two-line name/distance pill that faces the camera and uses the chosen theme. */
    private void drawWaypointTag(final WayPoint wp, final double x, final double y,
                                 final double z, final double markerDistance) {
        if (mc.thePlayer == null) return;
        final double dx = mc.thePlayer.posX - wp.getX();
        final double dy = mc.thePlayer.posY - wp.getY();
        final double dz = mc.thePlayer.posZ - wp.getZ();
        final float distance = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
        final String name = wp.getName();
        final String meters = (int)distance + "m away";
        final float labelWidth = Math.max(mc.fontRendererObj.getStringWidth(name),
                mc.fontRendererObj.getStringWidth(meters)) + 24f;
        final float scale = (float)Math.min(.24d,
                Math.max(.03d, .025d + markerDistance * .0022d));

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GlStateManager.pushMatrix();
        try {
        GlStateManager.translate(x, y + 3.0d, z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1f, 0f, 0f);
        GlStateManager.scale(-scale, -scale, scale);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        final float bx = -labelWidth / 2f;
        GuiRender.roundedRect(bx, -5f, labelWidth, 29f, 5f, 0xE60C0916);
        GuiRender.roundedOutline(bx, -5f, labelWidth, 29f, 5f, 1f,
                GuiRender.withAlpha(VisualColors.color("Waypoints"), 210));
        GuiRender.roundedRect(bx + 5f, -1f, 2f, 21f, 1f, VisualColors.color("Waypoints"));
        mc.fontRendererObj.drawStringWithShadow(name,
                -mc.fontRendererObj.getStringWidth(name) / 2f, 0f, 0xFFF7F1FF);
        mc.fontRendererObj.drawStringWithShadow(meters,
                -mc.fontRendererObj.getStringWidth(meters) / 2f, 12f, 0xFFC6A8F3);
        } finally {
            GlStateManager.popMatrix();
            GL11.glPopAttrib();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }
}
