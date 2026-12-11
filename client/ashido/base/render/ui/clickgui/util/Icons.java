package client.ashido.base.render.ui.clickgui.util;

/**
 * Vector category icons drawn with the GuiRender primitives (no texture files needed).
 * Matched by category name; anything unknown falls back to its first letter.
 */
public final class Icons {
	private Icons() {
	}

	public static void draw(final String category, final float cx, final float cy, final int color) {
		final String n = category.toLowerCase();
		if (n.contains("combat") || n.contains("fight")) {
			sword(cx, cy, color);
		} else if (n.contains("move")) {
			runner(cx, cy, color);
		} else if (n.contains("player")) {
			playerHead(cx, cy, color);
		} else if (n.contains("render") || n.contains("visual")) {
			eye(cx, cy, color);
		} else if (n.contains("world")) {
			// globe
			GuiRender.roundedOutline(cx - 5.5f, cy - 5.5f, 11f, 11f, 5.5f, 1.5f, color);
			GuiRender.roundedOutline(cx - 2.3f, cy - 5.5f, 4.6f, 11f, 2.3f, 1.2f, color);
			GuiRender.line(cx - 5.5f, cy, cx + 5.5f, cy, 1.2f, color);
		} else if (n.contains("misc") || n.contains("other") || n.contains("util")) {
			GuiRender.circle(cx - 4.4f, cy, 1.5f, color);
			GuiRender.circle(cx, cy, 1.5f, color);
			GuiRender.circle(cx + 4.4f, cy, 1.5f, color);
		} else {
			GuiRender.textCentered(category.substring(0, 1).toUpperCase(), cx, cy - 3f, color);
		}
	}

	/** Diagonal sword: blade, crossguard, grip and pommel. */
	private static void sword(final float cx, final float cy, final int color) {
		GuiRender.line(cx - 1f, cy + 1f, cx + 5.3f, cy - 5.3f, 2.4f, color); // blade
		GuiRender.line(cx - 4.2f, cy - 1.2f, cx + 1.2f, cy + 4.2f, 1.8f, color); // crossguard
		GuiRender.line(cx - 1.6f, cy + 1.6f, cx - 4.6f, cy + 4.6f, 1.8f, color); // grip
		GuiRender.circle(cx - 5.2f, cy + 5.2f, 1.4f, color); // pommel
	}

	/** Side-view runner leaning forward, arms and legs mid-stride. */
	private static void runner(final float cx, final float cy, final int color) {
		GuiRender.circle(cx + 1.8f, cy - 5.2f, 2f, color); // head
		GuiRender.polyline(new float[] { cx + 1f, cy - 3f, cx - 0.8f, cy + 1.4f }, 2f, color); // torso
		// front arm bent forward, back arm swung behind
		GuiRender.polyline(new float[] { cx + 0.6f, cy - 2f, cx + 3.6f, cy - 0.2f, cx + 5f, cy - 2.4f }, 1.6f, color);
		GuiRender.polyline(new float[] { cx + 0.4f, cy - 2f, cx - 2.2f, cy - 0.6f, cx - 4.4f, cy - 2.2f }, 1.6f, color);
		// front leg lifted, back leg pushing off
		GuiRender.polyline(new float[] { cx - 0.8f, cy + 1.4f, cx + 2.8f, cy + 2.4f, cx + 2.2f, cy + 5.8f }, 1.8f, color);
		GuiRender.polyline(new float[] { cx - 0.8f, cy + 1.4f, cx - 2.6f, cy + 4.2f, cx - 5.4f, cy + 3.8f }, 1.8f, color);
	}

	/** Blocky Minecraft-style head: hair, eyes and mouth. */
	private static void playerHead(final float cx, final float cy, final int color) {
		GuiRender.roundedOutline(cx - 5.5f, cy - 5.5f, 11f, 11f, 1.6f, 1.5f, color);
		GuiRender.roundedRect(cx - 5.5f, cy - 5.5f, 11f, 3.6f, 1.2f, color); // hair
		GuiRender.roundedRect(cx - 3.5f, cy - 0.4f, 2.3f, 2.3f, 0.5f, color); // eyes
		GuiRender.roundedRect(cx + 1.2f, cy - 0.4f, 2.3f, 2.3f, 0.5f, color);
		GuiRender.roundedRect(cx - 1.8f, cy + 2.8f, 3.6f, 1.4f, 0.5f, color); // mouth
	}

	/** Almond-shaped eye with a pupil. */
	private static void eye(final float cx, final float cy, final int color) {
		final int steps = 10;
		final float[] pts = new float[(steps * 2 + 1) * 2];
		int i = 0;
		for (int s = 0; s <= steps; s++) { // upper lid, left to right
			final float t = -1f + 2f * s / steps;
			pts[i++] = cx + t * 6.3f;
			pts[i++] = cy - 4f * (1f - t * t);
		}
		for (int s = steps - 1; s >= 0; s--) { // lower lid, right to left
			final float t = -1f + 2f * s / steps;
			pts[i++] = cx + t * 6.3f;
			pts[i++] = cy + 4f * (1f - t * t);
		}
		GuiRender.polyline(pts, 1.5f, color);
		GuiRender.circle(cx, cy, 2.4f, color); // iris / pupil
	}
}
