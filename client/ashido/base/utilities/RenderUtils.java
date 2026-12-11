package client.ashido.base.utilities;

import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.EXTFramebufferObject;
import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.AxisAlignedBB;

public class RenderUtils {
	private static final Minecraft mc = Minecraft.getMinecraft();

	public static void startClip(int x1, int y1, int x2, int y2) {
		if (y1 > y2) {
			int temp = y2;
			y2 = y1;
			y1 = temp;
		}
		GL11.glEnable(3089);
		GL11.glScissor(x1, Display.getHeight() - y2, x2 - x1, y2 - y1);
	}

	public static void endClip() {
		GL11.glDisable(3089);
	}

	public static void drawCustomCircle(final double Cx, final double Cy, final float rx, final float ry,
			final int color) {
		final float alpha = (color >> 24 & 255) / 255.0f;
		final float red = (color >> 16 & 255) / 255.0f;
		final float green = (color >> 8 & 255) / 255.0f;
		final float blue = (color & 255) / 255.0f;
		GL11.glPushMatrix();
		GLUtils.disableTexture2D();
		GLUtils.enableBlend();
		GLUtils.color(red, green, blue, alpha);
		GLUtils.enable(2848);
		GLUtils.enable(2881);
		GLUtils.hint(3154, 4354);
		GLUtils.hint(3155, 4354);
		GLUtils.begin(6);
		int i2 = 0;
		while (i2 <= 360) {
			GL11.glVertex2d(Cx + Math.sin(i2 * Math.PI / 180.0) * rx, Cy + Math.cos(i2 * Math.PI / 180.0) * ry);
			++i2;
		}
		GLUtils.end();
		GLUtils.disable(2848);
		GLUtils.disable(2881);
		GLUtils.enableTexture2D();
		GLUtils.disableBlend();
		GLUtils.popMatrix();
	}

	public static void drawCircle(final double Cx, final double Cy, final float radius, final int color) 
	{
		final float alpha = (color >> 24 & 255) / 255.0f;
		final float red = (color >> 16 & 255) / 255.0f;
		final float green = (color >> 8 & 255) / 255.0f;
		final float blue = (color & 255) / 255.0f;
		GLUtils.pushMatrix();
		GLUtils.disableTexture2D();
		GLUtils.enableBlend();
		GLUtils.color(red, green, blue, alpha);
		GLUtils.enable(2848);
		GLUtils.enable(2881);
		GLUtils.hint(3154, 4354);
		GLUtils.hint(3155, 4354);
		GLUtils.begin(6);
		int i2 = 0;
		while (i2 <= 360) {
			GL11.glVertex2d(Cx + Math.sin(i2 * Math.PI / 180.0) * radius,
					Cy + Math.cos(i2 * Math.PI / 180.0) * radius);
			++i2;
		}
		GLUtils.end();
		GLUtils.disableBlend();
		GLUtils.disable(2848);
		GLUtils.disable(2881);
		GLUtils.enableTexture2D();
		GLUtils.disableBlend();
		GLUtils.popMatrix();
	}
	public static void drawRoundedRect(final float x, final float y, final float maxX, final float maxY,
			final int color) {
		drawRect(x + 0.5f, y, maxX - 0.5f, y + 0.5f, color);
		drawRect(x + 0.5f, maxY - 0.5f, maxX - 0.5f, maxY, color);
		drawRect(x, y + 0.5f, maxX, maxY - 0.5f, color);
	}

	public static void drawOutlineRect(final double drawX, final double drawY, final double drawWidth,
			final double drawHeight, final int color) {
		drawRect(drawX, drawY, drawWidth, drawY + 0.5f, color);
		drawRect(drawX, drawY + 0.5f, drawX + 0.5f, drawHeight, color);
		drawRect(drawWidth - 0.5f, drawY + 0.5f, drawWidth, drawHeight - 0.5f, color);
		drawRect(drawX + 0.5f, drawHeight - 0.5f, drawWidth, drawHeight, color);
	}

	public static void drawOutlineRect(final double drawX, final double drawY, final double drawWidth,
			final double drawHeight, final int color, final float thickness) {
		drawRect(drawX, drawY, drawWidth, drawY + thickness, color);
		drawRect(drawX, drawY + thickness, drawX + thickness, drawHeight, color);
		drawRect(drawWidth - thickness, drawY + thickness, drawWidth, drawHeight - thickness, color);
		drawRect(drawX + thickness, drawHeight - thickness, drawWidth, drawHeight, color);
	}

	public static void scissorBox(final int x, final int y, final int xend, final int yend) {
		final int width = xend - x;
		final int height = yend - y;
		final ScaledResolution sr = new ScaledResolution(Minecraft.getMinecraft());
		final int factor = sr.getScaleFactor();
		final int bottomY = Minecraft.getMinecraft().currentScreen.height - yend;
		GL11.glScissor(x * factor, bottomY * factor, width * factor, height * factor);
	}

	public static void start3DGLConstants() {
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		GL11.glDisable(2896);
		GL11.glDisable(2929);
		GL11.glDisable(3553);
		GL11.glDepthMask(false);
		//+1 skidded renderutils <o/
	}

	public static void finish3DGLConstants() {
		GL11.glEnable(2929);
		GL11.glEnable(3553);
		GL11.glDepthMask(true);
		GL11.glDisable(3042);
	}

	public static void drawTriangle(final double cx, final double cy, final float g, final float theta, final float h,
			final int c) {
		GL11.glTranslated(cx, cy, 0.0);
		GL11.glRotatef(180.0f + theta, 0.0f, 0.0f, 1.0f);
		final float f = (c >> 24 & 0xFF) / 255.0f;
		final float f2 = (c >> 16 & 0xFF) / 255.0f;
		final float f3 = (c >> 8 & 0xFF) / 255.0f;
		final float f4 = (c & 0xFF) / 255.0f;
		GL11.glColor4f(f2, f3, f4, f);
		GL11.glEnable(3042);
		GL11.glDisable(3553);
		GL11.glEnable(2848);
		GL11.glBlendFunc(770, 771);
		GL11.glLineWidth(h);
		GL11.glBegin(6);
		GL11.glVertex2d(0.0, (double) (1.0f * g));
		GL11.glVertex2d((double) (1.0f * g), (double) (-(1.0f * g)));
		GL11.glVertex2d((double) (-(1.0f * g)), (double) (-(1.0f * g)));
		GL11.glEnd();
		GL11.glDisable(2848);
		GL11.glEnable(3553);
		GL11.glDisable(3042);
		GL11.glRotatef(-180.0f - theta, 0.0f, 0.0f, 1.0f);
		GL11.glTranslated(-cx, -cy, 0.0);
	}

	public static void drawRect(double left, double top, double right, double bottom, int color) {
		Gui.drawRect(left, top, right, bottom, color);
	}

	public static void drawGradientRect(final double x, final double y, final double x2, final double y2,
			final int col1, final int col2) {
		final float f = (col1 >> 24 & 0xFF) / 255.0f;
		final float f2 = (col1 >> 16 & 0xFF) / 255.0f;
		final float f3 = (col1 >> 8 & 0xFF) / 255.0f;
		final float f4 = (col1 & 0xFF) / 255.0f;
		final float f5 = (col2 >> 24 & 0xFF) / 255.0f;
		final float f6 = (col2 >> 16 & 0xFF) / 255.0f;
		final float f7 = (col2 >> 8 & 0xFF) / 255.0f;
		final float f8 = (col2 & 0xFF) / 255.0f;
		GL11.glEnable(3042);
		GL11.glDisable(3553);
		GL11.glBlendFunc(770, 771);
		GL11.glEnable(2848);
		GL11.glShadeModel(7425);
		GL11.glPushMatrix();
		GL11.glBegin(7);
		GL11.glColor4f(f2, f3, f4, f);
		GL11.glVertex2d(x2, y);
		GL11.glVertex2d(x, y);
		GL11.glColor4f(f6, f7, f8, f5);
		GL11.glVertex2d(x, y2);
		GL11.glVertex2d(x2, y2);
		GL11.glEnd();
		GL11.glPopMatrix();
		GL11.glEnable(3553);
		GL11.glDisable(3042);
		GL11.glDisable(2848);
		GL11.glShadeModel(7424);
	}

	public static void startSmooth() {
		GL11.glEnable(2848);
		GL11.glEnable(2881);
		GL11.glEnable(2832);
		GL11.glEnable(3042);
	}

	public static void endSmooth() {
		GL11.glDisable(2848);
		GL11.glDisable(2881);
		GL11.glDisable(2832);
		GL11.glDisable(3042);
	}

	public static void drawRectOutline(float x1, float y1, float x2, float y2, int color, float width) {
		drawRect(x1, y1, x2, y1 + width, color);
		drawRect(x1, y2 - width, x2, y2, color);
		drawRect(x1, y1 + width, x1 + width, y2 - width, color);
		drawRect(x2 - width, y1 + width, x2, y2 - width, color);
	}

	public static void drawRectBordered(float x1, float y1, float x2, float y2, int fill, int outline, float thickness) {
		drawRectOutline(x1, y1, x2, y2, outline, thickness);
		drawRect(x1 + thickness, y1 + thickness, x2 - thickness, y2 - thickness, fill);
	}
	
	public static void enableGL2D() {
		GL11.glDisable(2929);
		GL11.glEnable(3042);
		GL11.glDisable(3553);
		GL11.glBlendFunc(770, 771);
		GL11.glDepthMask(true);
		GL11.glEnable(2848);
		GL11.glHint(3154, 4354);
		GL11.glHint(3155, 4354);
	}

	public static void disableGL2D() {
		GL11.glEnable(3553);
		GL11.glDisable(3042);
		GL11.glEnable(2929);
		GL11.glDisable(2848);
		GL11.glHint(3154, 4352);
		GL11.glHint(3155, 4352);
	}

	public static void glColor(int hex) {
		float alpha = (hex >> 24 & 0xFF) / 255.0F;
		float red = (hex >> 16 & 0xFF) / 255.0F;
		float green = (hex >> 8 & 0xFF) / 255.0F;
		float blue = (hex & 0xFF) / 255.0F;
		GL11.glColor4f(red, green, blue, alpha);
	}
	
	public static void drawBorderedRect(float x, float y, float x1, float y1, float width, int internalColor,
			int borderColor) {
		enableGL2D();
		glColor(internalColor);
		drawRectSkid(x + width, y + width, x1 - width, y1 - width);
		glColor(borderColor);
		drawRectSkid(x + width, y, x1 - width, y + width);
		drawRectSkid(x, y, x + width, y1);
		drawRectSkid(x1 - width, y, x1, y1);
		drawRectSkid(x + width, y1 - width, x1 - width, y1);
		disableGL2D();
	}
	public static void drawRectSkid(float x, float y, float x1, float y1) {
		GL11.glBegin(7);
		GL11.glVertex2f(x, y1);
		GL11.glVertex2f(x1, y1);
		GL11.glVertex2f(x1, y);
		GL11.glVertex2f(x, y);
		GL11.glEnd();
	}

	public static boolean isHovering(float mouseX, float mouseY, float x, float y, float width, float height) {
		return mouseX >= x && mouseY >= y && mouseX <= (x + width) && mouseY <= (y + height);
	}

	public static void renderOne() {
		RenderUtils.checkSetupFBO();
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GL11.glLineWidth(3);
		GL11.glEnable(GL11.GL_LINE_SMOOTH);
		GL11.glEnable(GL11.GL_STENCIL_TEST);
		GL11.glClear(GL11.GL_STENCIL_BUFFER_BIT);
		GL11.glClearStencil(0xF);
		GL11.glStencilFunc(GL11.GL_NEVER, 1, 0xF);
		GL11.glStencilOp(GL11.GL_REPLACE, GL11.GL_REPLACE, GL11.GL_REPLACE);
		GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_LINE);
	}

	public static void checkSetupFBO() {
		final Framebuffer fbo = Minecraft.getMinecraft().getFramebuffer();
		if (fbo != null && fbo.depthBuffer > -1 && !fbo.stencilEnabled) {
			setupFBO(fbo);
			fbo.stencilEnabled = true;
		}
	}

	public static void setupFBO(final Framebuffer fbo) {
		EXTFramebufferObject.glDeleteRenderbuffersEXT(fbo.depthBuffer);
		final int stencil_depth_buffer_ID = EXTFramebufferObject.glGenRenderbuffersEXT();
		fbo.depthBuffer = stencil_depth_buffer_ID;
		EXTFramebufferObject.glBindRenderbufferEXT(36161, stencil_depth_buffer_ID);
		EXTFramebufferObject.glRenderbufferStorageEXT(36161, 34041, Minecraft.getMinecraft().displayWidth,
				Minecraft.getMinecraft().displayHeight);
		EXTFramebufferObject.glFramebufferRenderbufferEXT(36160, 36128, 36161, stencil_depth_buffer_ID);
		EXTFramebufferObject.glFramebufferRenderbufferEXT(36160, 36096, 36161, stencil_depth_buffer_ID);
	}

	public static void renderTwo() {
		GL11.glStencilFunc(GL11.GL_NEVER, 0, 0xF);
		GL11.glStencilOp(GL11.GL_REPLACE, GL11.GL_REPLACE, GL11.GL_REPLACE);
		GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_FILL);
	}

	public static void renderThree() {
		GL11.glStencilFunc(GL11.GL_EQUAL, 1, 0xF);
		GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
		GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_LINE);
	}

	public static void renderFour(EntityLivingBase base) {
		setColor(getTeamColor(base));
		GL11.glDepthMask(false);
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GL11.glEnable(GL11.GL_POLYGON_OFFSET_LINE);
		GL11.glPolygonOffset(1.0F, -2000000F);
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
	}

	public static void renderFour(int color) {
		setColor(color);
		GL11.glDepthMask(false);
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GL11.glEnable(GL11.GL_POLYGON_OFFSET_LINE);
		GL11.glPolygonOffset(1.0F, -2000000F);
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
	}

	public static int getTeamColor(Entity player) {
		int var2 = 16777215;

		if (player instanceof EntityPlayer) {
			ScorePlayerTeam var6 = (ScorePlayerTeam) ((EntityPlayer) player).getTeam();

			if (var6 != null) {
				String var7 = FontRenderer.getFormatFromString(var6.getColorPrefix());

				if (var7.length() >= 2) {
					var2 = mc.fontRendererObj.getColorCode(var7.charAt(1));
				}
			}
		}

		return var2;
	}

	public static void renderFive() {
		GL11.glPolygonOffset(1.0F, 2000000F);
		GL11.glDisable(GL11.GL_POLYGON_OFFSET_LINE);
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthMask(true);
		GL11.glDisable(GL11.GL_STENCIL_TEST);
		GL11.glDisable(GL11.GL_LINE_SMOOTH);
		GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_DONT_CARE);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glEnable(GL11.GL_LIGHTING);
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_ALPHA_TEST);
		GL11.glPopAttrib();
	}

	public static void setColor(int colorHex) {
		float alpha = (float) (colorHex >> 24 & 255) / 255.0F;
		float red = (float) (colorHex >> 16 & 255) / 255.0F;
		float green = (float) (colorHex >> 8 & 255) / 255.0F;
		float blue = (float) (colorHex & 255) / 255.0F;
		GL11.glColor4f(red, green, blue, alpha == 0.0F ? 1.0F : alpha);
	}
	
    public static void drawOutlinedBox(final AxisAlignedBB boundingBox) {
        if (boundingBox == null)
            return;
        
        GL11.glBegin(3);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glEnd();
        GL11.glBegin(3);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glEnd();
        GL11.glBegin(1);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glEnd();
    }
	
    public static void drawFilledBBESP(final AxisAlignedBB axisalignedbb, final int color) {
        GL11.glPushMatrix();
        final float red = (color >> 24 & 0xFF) / 255.0f;
        final float green = (color >> 16 & 0xFF) / 255.0f;
        final float blue = (color >> 8 & 0xFF) / 255.0f;
        final float alpha = (color & 0xFF) / 255.0f;
        GL11.glEnable(3042);
        GL11.glBlendFunc(770, 771);
        GL11.glDisable(2896);
        GL11.glDisable(3553);
        GL11.glEnable(2848);
        GL11.glDisable(2929);
        GL11.glDepthMask(false);
        GL11.glColor4f(red, green, blue, alpha);
        drawFilledBox(axisalignedbb);
        GL11.glDisable(2848);
        GL11.glEnable(3553);
        GL11.glEnable(2896);
        GL11.glEnable(2929);
        GL11.glDepthMask(true);
        GL11.glDisable(3042);
        GL11.glPopMatrix();
    }
    
    public static void drawBoundingBoxESP(final AxisAlignedBB axisalignedbb, final float width, final int color) {
        GL11.glPushMatrix();
        final float red = (color >> 24 & 0xFF) / 255.0f;
        final float green = (color >> 16 & 0xFF) / 255.0f;
        final float blue = (color >> 8 & 0xFF) / 255.0f;
        final float alpha = (color & 0xFF) / 255.0f;
        GL11.glEnable(3042);
        GL11.glBlendFunc(770, 771);
        GL11.glDisable(2896);
        GL11.glDisable(3553);
        GL11.glEnable(2848);
        GL11.glDisable(2929);
        GL11.glDepthMask(false);
        GL11.glLineWidth(width);
        GL11.glColor4f(red, green, blue, alpha);
        drawOutlinedBox(axisalignedbb);
        GL11.glLineWidth(1.0f);
        GL11.glDisable(2848);
        GL11.glEnable(3553);
        GL11.glEnable(2896);
        GL11.glEnable(2929);
        GL11.glDepthMask(true);
        GL11.glDisable(3042);
        GL11.glPopMatrix();
    }
    
    public static void drawOutlineForEntity(final AxisAlignedBB axisalignedbb, final float width, final float red, final float green, final float blue, final float alpha) {
    	GL11.glPushMatrix();
        GL11.glEnable(3042);
        GL11.glBlendFunc(770, 771);
        GL11.glDisable(2896);
        GL11.glDisable(3553);
        GL11.glEnable(2848);
        GL11.glDisable(2929);
        GL11.glDepthMask(false);
        GL11.glLineWidth(width);
        GL11.glColor4f(red, green, blue, alpha);
        drawOutlinedBox(axisalignedbb);
        GL11.glLineWidth(1.0f);
        GL11.glDisable(2848);
        GL11.glEnable(3553);
        GL11.glEnable(2896);
        GL11.glEnable(2929);
        GL11.glDepthMask(true);
        GL11.glDisable(3042);
        GL11.glPopMatrix();
    }
	
    public static void drawLines(final AxisAlignedBB bb, final float width, final float red, final float green, final float blue, final float alpha) {
    	GL11.glPushMatrix();
        GL11.glEnable(3042);
        GL11.glBlendFunc(770, 771);
        GL11.glDisable(2896);
        GL11.glDisable(3553);
        GL11.glEnable(2848);
        GL11.glDisable(2929);
        GL11.glDepthMask(false);
        GL11.glLineWidth(width);
        final Tessellator tessellator = Tessellator.getInstance();
        final WorldRenderer worldRenderer = tessellator.getWorldRenderer();
        
        worldRenderer.begin(2, DefaultVertexFormats.POSITION);
        worldRenderer.pos(bb.minX, bb.minY, bb.minZ);
        worldRenderer.pos(bb.minX, bb.maxY, bb.maxZ);
        tessellator.draw();
        
        worldRenderer.begin(2, DefaultVertexFormats.POSITION);
        worldRenderer.pos(bb.maxX, bb.minY, bb.minZ);
        worldRenderer.pos(bb.minX, bb.maxY, bb.maxZ);
        tessellator.draw();
        
        worldRenderer.begin(2, DefaultVertexFormats.POSITION);
        worldRenderer.pos(bb.maxX, bb.minY, bb.maxZ);
        worldRenderer.pos(bb.minX, bb.maxY, bb.maxZ);
        tessellator.draw();
        
        worldRenderer.begin(2, DefaultVertexFormats.POSITION);
        worldRenderer.pos(bb.maxX, bb.minY, bb.minZ);
        worldRenderer.pos(bb.minX, bb.maxY, bb.minZ);
        tessellator.draw();
        
        worldRenderer.begin(2, DefaultVertexFormats.POSITION);
        worldRenderer.pos(bb.maxX, bb.minY, bb.minZ);
        worldRenderer.pos(bb.minX, bb.minY, bb.maxZ);
        tessellator.draw();
        
        worldRenderer.begin(2, DefaultVertexFormats.POSITION);
        worldRenderer.pos(bb.maxX, bb.maxY, bb.minZ);
        worldRenderer.pos(bb.minX, bb.maxY, bb.maxZ);
        tessellator.draw();
        GL11.glLineWidth(1.0f);
        GL11.glDisable(2848);
        GL11.glEnable(3553);
        GL11.glEnable(2896);
        GL11.glEnable(2929);
        GL11.glDepthMask(true);
        GL11.glDisable(3042);
        GL11.glPopMatrix();
    }
    
    public static void drawFilledBox(final AxisAlignedBB boundingBox) {
        if (boundingBox == null) {
            return;
        }
        GL11.glBegin(7);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glEnd();
        GL11.glBegin(7);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
        GL11.glEnd();
        GL11.glBegin(7);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ);
        GL11.glEnd();
        GL11.glBegin(7);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ);
        GL11.glEnd();
        GL11.glBegin(7);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.minZ);
        GL11.glEnd();
        GL11.glBegin(7);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ);
        GL11.glEnd();
        GL11.glBegin(7);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.minX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.minZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ);
        GL11.glVertex3d(boundingBox.maxX, boundingBox.minY, boundingBox.maxZ);
        GL11.glEnd();
    }
}
