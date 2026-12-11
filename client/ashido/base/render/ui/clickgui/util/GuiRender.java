package client.ashido.base.render.ui.clickgui.util;

import java.util.ArrayDeque;

import org.lwjgl.opengl.GL11;

import client.ashido.base.utilities.GLUtils;
import client.ashido.base.utilities.StringUtils;
import client.ashido.base.utilities.RuinFonts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;

/**
 * Self-contained drawing helpers for the click gui: rounded rects / pills,
 * circles, outlines, glow, scissor stack, color math and text wrappers.
 * If your text looks off, every string in the gui goes through the three
 * text methods at the bottom, so that is the only place to change.
 */
public final class GuiRender {
	/** Global alpha multiplier (used for fade-ins). */
	public static float alpha = 1f;
	/** When false, hover checks return false (mouse is outside the visible area). */
	public static boolean mouseEnabled = true;

	private static long lastFrame = System.nanoTime();
	private static float delta = 0.016f;
	private static final ArrayDeque<int[]> scissors = new ArrayDeque<int[]>();

	private GuiRender() {
	}

	// ------------------------------------------------------------ timing

	public static void tick() {
		final long now = System.nanoTime();
		delta = Math.min(0.05f, (now - lastFrame) / 1000000000f);
		lastFrame = now;
	}

	public static float delta() {
		return delta;
	}

	// ------------------------------------------------------------ colors

	private static int clamp255(final int v) {
		return v < 0 ? 0 : (v > 255 ? 255 : v);
	}

	public static int argb(final int a, final int r, final int g, final int b) {
		return (clamp255(a) << 24) | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
	}

	public static int rgb(final int r, final int g, final int b) {
		return argb(255, r, g, b);
	}

	public static int withAlpha(final int color, final int a) {
		return (clamp255(a) << 24) | (color & 0xFFFFFF);
	}

	public static int lerp(final int c1, final int c2, float t) {
		t = t < 0f ? 0f : (t > 1f ? 1f : t);
		final int a = (int) (((c1 >>> 24) & 255) + ((((c2 >>> 24) & 255) - ((c1 >>> 24) & 255)) * t));
		final int r = (int) (((c1 >> 16) & 255) + ((((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t));
		final int g = (int) (((c1 >> 8) & 255) + ((((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t));
		final int b = (int) ((c1 & 255) + (((c2 & 255) - (c1 & 255)) * t));
		return argb(a, r, g, b);
	}

	/** Applies the global alpha to a color. */
	public static int fade(final int color) {
		return withAlpha(color, (int) (((color >>> 24) & 255) * alpha));
	}

	private static void glColor(final int color) {
		final int c = fade(color);
		// go through GlStateManager so its cached color stays in sync with OpenGL
		// (raw glColor4f leaves a stale cache and tints text drawn afterwards)
		GlStateManager.color(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, ((c >>> 24) & 255) / 255f);
	}

	// ------------------------------------------------------------ hit tests

	public static boolean within(final int mx, final int my, final float x, final float y, final float w, final float h) {
		return mx >= x && my >= y && mx <= x + w && my <= y + h;
	}

	public static boolean hovering(final int mx, final int my, final float x, final float y, final float w, final float h) {
		return mouseEnabled && within(mx, my, x, y, w, h);
	}

	// ------------------------------------------------------------ shapes

	/*
	 * Filled GUI shapes use triangle fans. Minecraft can leave face culling enabled
	 * after a 3D render pass; depending on the current front-face winding that culls
	 * every filled pill/circle while line outlines remain visible. Save and disable
	 * culling for each primitive, then restore the previous state.
	 */
	private static boolean restoreCull;

	private static void begin() {
		restoreCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
		if (restoreCull) {
			GL11.glDisable(GL11.GL_CULL_FACE);
		}
		GlStateManager.enableBlend();
		GlStateManager.disableTexture2D();
		GlStateManager.disableAlpha();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
	}

	private static void end() {
		GlStateManager.enableTexture2D();
		GlStateManager.enableAlpha();
		GlStateManager.color(1f, 1f, 1f, 1f);
		if (restoreCull) {
			GL11.glEnable(GL11.GL_CULL_FACE);
		}
	}

	private static float[] perimeter(final float x, final float y, final float w, final float h, final float r, final int seg) {
		final float[] p = new float[(seg + 1) * 4 * 2];
		final float[] cx = { x + r, x + w - r, x + w - r, x + r };
		final float[] cy = { y + r, y + r, y + h - r, y + h - r };
		final float[] start = { 180f, 270f, 0f, 90f };
		int i = 0;
		for (int c = 0; c < 4; c++) {
			for (int s = 0; s <= seg; s++) {
				final double a = Math.toRadians(start[c] + 90.0 * s / seg);
				p[i++] = (float) (cx[c] + Math.cos(a) * r);
				p[i++] = (float) (cy[c] + Math.sin(a) * r);
			}
		}
		return p;
	}

	private static int segments(final float r) {
		return Math.max(2, Math.min(10, (int) (r / 1.5f) + 2));
	}

	/** Rounded rectangle with a horizontal gradient (pass the same color twice for solid). */
	public static void roundedRect(final float x, final float y, final float w, final float h, float r, final int left, final int right) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		r = Math.max(0.5f, Math.min(r, Math.min(w, h) / 2f));
		final float[] p = perimeter(x, y, w, h, r, segments(r));
		begin();
		GL11.glBegin(GL11.GL_TRIANGLE_FAN);
		glColor(lerp(left, right, 0.5f));
		GL11.glVertex2f(x + w / 2f, y + h / 2f);
		for (int i = 0; i < p.length; i += 2) {
			glColor(lerp(left, right, (p[i] - x) / w));
			GL11.glVertex2f(p[i], p[i + 1]);
		}
		glColor(lerp(left, right, (p[0] - x) / w));
		GL11.glVertex2f(p[0], p[1]);
		GL11.glEnd();
		end();
	}

	/**
	 * Draws only the left part (clipW wide) of a rounded rect by clipping its outline
	 * geometry, so fills and wipes do not depend on the GL scissor. The gradient still
	 * spans the full width.
	 */
	public static void roundedRectClip(final float x, final float y, final float w, final float h, float r, final float clipW,
			final int left, final int right) {
		if (w <= 0f || h <= 0f || clipW <= 0f) {
			return;
		}
		if (clipW >= w) {
			roundedRect(x, y, w, h, r, left, right);
			return;
		}
		r = Math.max(0.5f, Math.min(r, Math.min(w, h) / 2f));
		final float[] p = perimeter(x, y, w, h, r, segments(r));
		final float limit = x + clipW;
		final int count = p.length / 2;
		final float[] out = new float[p.length * 2 + 8];
		int n = 0;
		for (int i = 0; i < count; i++) {
			final float ax = p[i * 2];
			final float ay = p[i * 2 + 1];
			final int j = (i + 1) % count;
			final float bx = p[j * 2];
			final float by = p[j * 2 + 1];
			final boolean aIn = ax <= limit;
			final boolean bIn = bx <= limit;
			if (aIn) {
				out[n++] = ax;
				out[n++] = ay;
			}
			if (aIn != bIn) {
				final float t = (limit - ax) / (bx - ax);
				out[n++] = limit;
				out[n++] = ay + (by - ay) * t;
			}
		}
		if (n < 6) {
			return;
		}
		float cx = 0f;
		float cy = 0f;
		for (int i = 0; i < n; i += 2) {
			cx += out[i];
			cy += out[i + 1];
		}
		cx /= n / 2;
		cy /= n / 2;
		begin();
		GL11.glBegin(GL11.GL_TRIANGLE_FAN);
		glColor(lerp(left, right, (cx - x) / w));
		GL11.glVertex2f(cx, cy);
		for (int i = 0; i < n; i += 2) {
			glColor(lerp(left, right, (out[i] - x) / w));
			GL11.glVertex2f(out[i], out[i + 1]);
		}
		glColor(lerp(left, right, (out[0] - x) / w));
		GL11.glVertex2f(out[0], out[1]);
		GL11.glEnd();
		end();
	}

	public static void roundedRect(final float x, final float y, final float w, final float h, final float r, final int color) {
		roundedRect(x, y, w, h, r, color, color);
	}

	/** A full pill: radius is half the height. */
	public static void pill(final float x, final float y, final float w, final float h, final int left, final int right) {
		roundedRect(x, y, w, h, h / 2f, left, right);
	}

	public static void circle(final float cx, final float cy, final float radius, final int color) {
		roundedRect(cx - radius, cy - radius, radius * 2f, radius * 2f, radius, color, color);
	}

	public static void roundedOutline(final float x, final float y, final float w, final float h, float r, final float lineWidth, final int color) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		r = Math.max(0.5f, Math.min(r, Math.min(w, h) / 2f));
		final float[] p = perimeter(x, y, w, h, r, segments(r));
		begin();
		GL11.glEnable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(lineWidth);
		glColor(color);
		GL11.glBegin(GL11.GL_LINE_LOOP);
		for (int i = 0; i < p.length; i += 2) {
			GL11.glVertex2f(p[i], p[i + 1]);
		}
		GL11.glEnd();
		GL11.glDisable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(1f);
		end();
	}

	/** Anti-aliased line with round caps. */
	public static void line(final float x1, final float y1, final float x2, final float y2, final float lineWidth, final int color) {
		begin();
		GL11.glEnable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(lineWidth);
		glColor(color);
		GL11.glBegin(GL11.GL_LINES);
		GL11.glVertex2f(x1, y1);
		GL11.glVertex2f(x2, y2);
		GL11.glEnd();
		GL11.glDisable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(1f);
		end();
		circle(x1, y1, lineWidth / 2f, color);
		circle(x2, y2, lineWidth / 2f, color);
	}

	/** Connected line segments with rounded joints. Points are x,y pairs. */
	public static void polyline(final float[] pts, final float lineWidth, final int color) {
		begin();
		GL11.glEnable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(lineWidth);
		glColor(color);
		GL11.glBegin(GL11.GL_LINE_STRIP);
		for (int i = 0; i + 1 < pts.length; i += 2) {
			GL11.glVertex2f(pts[i], pts[i + 1]);
		}
		GL11.glEnd();
		GL11.glDisable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(1f);
		end();
		for (int i = 0; i + 1 < pts.length; i += 2) {
			circle(pts[i], pts[i + 1], lineWidth / 2f, color);
		}
	}

	/** Cheap soft glow / shadow made of a few expanding translucent layers. */
	public static void glow(final float x, final float y, final float w, final float h, final float r, final int color, final int layers) {
		final int a = (color >>> 24) & 255;
		for (int i = layers; i >= 1; i--) {
			roundedRect(x - i, y - i, w + i * 2f, h + i * 2f, r + i, withAlpha(color, (int) (a * 0.5f / i)));
		}
	}

	// ------------------------------------------------------------ scissor

	public static void pushScissor(final float x, final float y, final float w, final float h) {
		final int[] r = { (int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(x + w), (int) Math.ceil(y + h) };
		final int[] top = scissors.peek();
		if (top != null) {
			r[0] = Math.max(r[0], top[0]);
			r[1] = Math.max(r[1], top[1]);
			r[2] = Math.min(r[2], top[2]);
			r[3] = Math.min(r[3], top[3]);
		}
		scissors.push(r);
		applyScissor(r);
	}

	public static void popScissor() {
		scissors.pop();
		final int[] top = scissors.peek();
		if (top == null) {
			GL11.glDisable(GL11.GL_SCISSOR_TEST);
		} else {
			applyScissor(top);
		}
	}

	private static void applyScissor(final int[] r) {
		final ScaledResolution sr = new ScaledResolution(Minecraft.getMinecraft());
		final int f = sr.getScaleFactor();
		final int w = Math.max(0, r[2] - r[0]);
		final int h = Math.max(0, r[3] - r[1]);
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(r[0] * f, (sr.getScaledHeight() - r[3]) * f, w * f, h * f);
	}

	// ------------------------------------------------------------ text
	// Everything in the gui draws text through these three methods.

	private static boolean invisible(final int color) {
		// Minecraft's font renderer treats very low alpha as fully opaque, so skip those.
		return ((color >>> 24) & 255) < 8;
	}

	public static void text(final String s, final float x, final float y, final int color) {
		final int c = fade(color);
		if (invisible(c)) {
			return;
		}
		RuinFonts.ui().drawStringWithShadow(s, x, y, c);
	}

	public static void textCentered(final String s, final float cx, final float y, final int color) {
		final int c = fade(color);
		if (invisible(c)) {
			return;
		}
		RuinFonts.ui().drawStringWithShadow(s, cx - RuinFonts.ui().getStringWidth(s)/2f, y, c);
	}

	public static void textScaled(final String s, final float x, final float y, final int color, final float scale) {
		final int c = fade(color);
		if (invisible(c)) {
			return;
		}
		GLUtils.pushMatrix();
		GLUtils.scale(scale, scale, scale);
		RuinFonts.ui().drawStringWithShadow(s, x / scale, y / scale, c);
		GLUtils.popMatrix();
	}

	/** Approximate width using the vanilla font (same trick the old MiniToggle used). */
	public static float textWidth(final String s) {
		return RuinFonts.ui().getStringWidth(s);
	}

	public static void textScaledCentered(final String s, final float cx, final float y, final int color, final float scale) {
		textScaled(s, cx - textWidth(s) * scale / 2f, y, color, scale);
	}
}
