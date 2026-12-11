package client.ashido.base.utilities;

import java.nio.FloatBuffer;

import org.lwjgl.opengl.ContextCapabilities;
import org.lwjgl.opengl.EXTBlendFuncSeparate;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GLContext;

/**
 * Useful shortcuts for LWJGL's OpenGL.
 *
 * @author Ashido
 * @since March 19th, 2018
 * @see https://github.com/AshidoGames/Useful-Utilities
 */

public final class GLUtils {
	
	private GLUtils() {}
	
	public static void enable(int cap) {
		GL11.glEnable(cap);
	}

	public static void disable(int cap) {
		GL11.glDisable(cap);
	}

	public static void begin(int mode) {
		GL11.glBegin(mode);
	}

	public static void end() {
		GL11.glEnd();
	}

	public static void enableLighting() {
		enable(GL11.GL_LIGHTING);
	}

	public static void disableLighting() {
		disable(GL11.GL_LIGHTING);
	}

	public static void enableBlend() {
		enable(GL11.GL_BLEND);
	}

	public static void disableBlend() {
		disable(GL11.GL_BLEND);
	}
	
	public static void enableDepth() {
		enable(GL11.GL_DEPTH_TEST);
	}

	public static void disableDepth() {
		disable(GL11.GL_DEPTH_TEST);
	}

	public static void enableAlpha() {
		enable(GL11.GL_ALPHA_TEST);
	}

	public static void disableAlpha() {
		disable(GL11.GL_ALPHA_TEST);
	}

	public static void enableRescaleNormal() {
		enable(32826);
	}

	public static void disableRescaleNormal() {
		disable(32826);
	}

	public static void enableNormalize() {
		enable(GL11.GL_NORMALIZE);
	}

	public static void disableNormalize() {
		disable(GL11.GL_NORMALIZE);
	}

	public static void enableFog() {
		enable(GL11.GL_FOG);
	}

	public static void disableFog() {
		disable(GL11.GL_FOG);
	}

	public static void enableCull() {
		enable(GL11.GL_CULL_FACE);
	}

	public static void disableCull() {
		disable(GL11.GL_CULL_FACE);
	}

	public static void enableColorMaterial() {
		enable(GL11.GL_COLOR_MATERIAL);
	}

	public static void disableColorMaterial() {
		disable(GL11.GL_COLOR_MATERIAL);
	}

	public static void enablePolygonOffset() {
		enable(GL11.GL_POLYGON_OFFSET_FILL);
	}

	public static void disablePolygonOffset() {
		disable(GL11.GL_POLYGON_OFFSET_FILL);
	}

	public static void enableColorLogic() {
		enable(GL11.GL_COLOR_LOGIC_OP);
	}

	public static void disableColorLogic() {
		disable(GL11.GL_COLOR_LOGIC_OP);
	}

	public static void enableTexture2D() {
		enable(GL11.GL_TEXTURE_2D);
	}

	public static void disableTexture2D() {
		disable(GL11.GL_TEXTURE_2D);
	}

	public static void colorLogicOp(int opcode) {
		GL11.glLogicOp(opcode);
	}

	public static void colorMaterial(int face, int mode) {
		GL11.glColorMaterial(face, mode);
	}

	public static void hint(int target, int mode) {
		GL11.glHint(target, mode);
	}
	
	public static void lineWidth(float width) {
		GL11.glLineWidth(width);
	}

	public static void fog(int param) {
		GL11.glFogi(GL11.GL_FOG_MODE, param);
	}

	public static void fogDensity(float param) {
		GL11.glFogf(GL11.GL_FOG_DENSITY, param);
	}

	public static void fogStart(float param) {
		GL11.glFogf(GL11.GL_FOG_START, param);
	}

	public static void fogEnd(float param) {
		GL11.glFogf(GL11.GL_FOG_END, param);
	}

	public static void cullFace(int mode) {
		GL11.glCullFace(mode);
	}

	public static void doPolygonOffset(float factor, float units) {
		GL11.glPolygonOffset(factor, units);
	}

	public static void depthFunc(int func) {
		GL11.glDepthFunc(func);
	}

	public static void depthMask(boolean flag) {
		GL11.glDepthMask(flag);
	}

	public static void blendFunc(int sfactor, int dfactor) {
		GL11.glBlendFunc(sfactor, dfactor);
	}

	public static void tryBlendFuncSeparate(int p_179120_0_, int p_179120_1_, int p_179120_2_, int p_179120_3_) {
		ContextCapabilities var1 = GLContext.getCapabilities();
		if (var1.OpenGL14 || var1.GL_EXT_blend_func_separate) {
			if (var1.GL_EXT_blend_func_separate && !var1.OpenGL14) {
				EXTBlendFuncSeparate.glBlendFuncSeparateEXT(p_179120_0_, p_179120_1_, p_179120_2_, p_179120_3_);
			} else {
				GL14.glBlendFuncSeparate(p_179120_0_, p_179120_1_, p_179120_2_, p_179120_3_);
			}
		} else {
			GL11.glBlendFunc(p_179120_0_, p_179120_1_);
		}
	}

	public static void callList(int list) {
		GL11.glCallList(list);
	}

	public static void ortho(double left, double right, double bottom, double top, double zNear, double zFar) {
		GL11.glOrtho(left, right, bottom, top, zNear, zFar);
	}

	public static void getFloat(int pnames, FloatBuffer params) {
		GL11.glGetFloat(pnames, params);
	}

	public static void multMatrix(FloatBuffer m) {
		GL11.glMultMatrix(m);
	}

	public static void clear(int mask) {
		GL11.glClear(mask);
	}

	public static void clearColor(float red, float green, float blue, float alpha) {
		GL11.glClearColor(red, green, blue, alpha);
	}

	public static void clearDepth(double depth) {
		GL11.glClearDepth(depth);
	}

	public static void colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
		GL11.glColorMask(red, green, blue, alpha);
	}

	public static void viewport(int x, int y, int width, int height) {
		GL11.glViewport(x, y, width, height);
	}

	public static void alphaFunc(int func, float ref) {
		GL11.glAlphaFunc(func, ref);
	}

	public static void matrixMode(int mode) {
		GL11.glMatrixMode(mode);
	}

	public static void loadIdentity() {
		GL11.glLoadIdentity();
	}

	public static void shadeModel(int mode) {
		GL11.glShadeModel(mode);
	}

	public static void bindTexture(int target, int texture) {
		GL11.glBindTexture(target, texture);
	}

	public static void pushMatrix() {
		GL11.glPushMatrix();
	}

	public static void popMatrix() {
		GL11.glPopMatrix();
	}

	public static void pushAttrib(int mask) {
		GL11.glPushAttrib(mask);
	}

	public static void popAttrib() {
		GL11.glPopAttrib();
	}

	public static void rotate(float angle, float x, float y, float z) {
		GL11.glRotatef(angle, x, y, z);
	}

	public static void rotate(double angle, double x, double y, double z) {
		GL11.glRotated(angle, x, y, z);
	}

	public static void scale(float x, float y, float z) {
		GL11.glScalef(x, y, z);
	}

	public static void scale(double x, double y, double z) {
		GL11.glScaled(x, y, z);
	}

	public static void translate(float x, float y, float z) {
		GL11.glTranslatef(x, y, z);
	}

	public static void translate(double x, double y, double z) {
		GL11.glTranslated(x, y, z);
	}

	public static void color(byte red, byte green, byte blue) {
		GL11.glColor3b(red, green, blue);
	}

	public static void color(double red, double green, double blue) {
		GL11.glColor3d(red, green, blue);
	}

	public static void color(float red, float green, float blue) {
		GL11.glColor3f(red, green, blue);
	}

	public static void color(byte red, byte green, byte blue, byte alpha) {
		GL11.glColor4b(red, green, blue, alpha);
	}

	public static void color(double red, double green, double blue, double alpha) {
		GL11.glColor4d(red, green, blue, alpha);
	}

	public static void color(float red, float green, float blue, float alpha) {
		GL11.glColor4f(red, green, blue, alpha);
	}

	public static void vertex2(double x, double y) {
		GL11.glVertex2d(x, y);
	}

	public static void vertex2(float x, float y) {
		GL11.glVertex2f(x, y);
	}

	public static void vertex2(int x, int y) {
		GL11.glVertex2i(x, y);
	}

	public static void vertex3(double x, double y, double z) {
		GL11.glVertex3d(x, y, z);
	}

	public static void vertex3(float x, float y, float z) {
		GL11.glVertex3f(x, y, z);
	}

	public static void vertex3(int x, int y, int z) {
		GL11.glVertex3i(x, y, z);
	}

	public static void vertex4(double x, double y, double z, double w) {
		GL11.glVertex4d(x, y, z, w);
	}

	public static void vertex4(float x, float y, float z, float w) {
		GL11.glVertex4f(x, y, z, w);
	}

	public static void vertex4(int x, int y, int z, int w) {
		GL11.glVertex4i(x, y, z, w);
	}

}
