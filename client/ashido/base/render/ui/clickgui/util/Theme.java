package client.ashido.base.render.ui.clickgui.util;

/** All the colors and sizes in one place. Tweak freely. */
public final class Theme {
	private Theme() {
	}

	// accent (enabled modules, selected tab, slider fill) - purple
	public static int ACCENT_A = GuiRender.rgb(124, 58, 237);
	public static int ACCENT_B = GuiRender.rgb(176, 112, 255);

    /** Live tint: used by module toggles, sliders, selected category and settings. */
    public static void setAccent(final int rgb) {
        ACCENT_A = 0xFF000000 | (rgb & 0xFFFFFF);
        ACCENT_B = GuiRender.lerp(ACCENT_A, 0xFFFFFFFF, .34f);
    }

	// window
	public static final int WINDOW = GuiRender.argb(255, 7, 7, 10);
	public static final int SIDEBAR = GuiRender.argb(255, 3, 3, 5);
	public static final int WINDOW_OUTLINE = GuiRender.argb(255, 38, 24, 70);
	public static final int SHADOW = GuiRender.argb(90, 0, 0, 0);
	public static final int DIVIDER = GuiRender.argb(26, 255, 255, 255);

	// pills
	public static final int PILL_OFF_A = GuiRender.rgb(17, 17, 23);
	public static final int PILL_OFF_B = GuiRender.rgb(22, 22, 30);
	public static final int PILL_HOVER_A = GuiRender.rgb(27, 27, 38);
	public static final int PILL_HOVER_B = GuiRender.rgb(34, 34, 48);

	// settings container + controls
	public static final int PANEL_A = GuiRender.argb(255, 9, 9, 13);
	public static final int PANEL_B = GuiRender.argb(255, 11, 11, 16);
	public static final int TRACK = GuiRender.rgb(24, 24, 33);
	public static final int SWITCH_OFF = GuiRender.rgb(30, 30, 42);

	// text
	public static final int TEXT_ON = -1;
	public static final int TEXT_OFF = GuiRender.rgb(140, 140, 155);

	// sizes
	public static final float PADDING = 8f;
	public static final float HEADER_HEIGHT = 20f;
	public static final float SIDEBAR_WIDTH = 38f;
	public static final float TAB_SIZE = 24f;
	public static final float TAB_SPACING = 30f;
}
