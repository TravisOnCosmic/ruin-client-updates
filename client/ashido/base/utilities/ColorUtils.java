package client.ashido.base.utilities;

import java.awt.Color;


public final class ColorUtils 
{
	private static float hue, perc;
	private static boolean reverse;
	// Timer for synchrocity 
	private static Timer syncTimer = new Timer();
	
	public static int newRGB(int r, int g, int b, int a) {
		return new Color(r, g, b, a).getRGB();
	}

	public static int newRGB(int r, int g, int b) {
		return newRGB(r, g, b, 255);
	}
	
	public static int newOpacity(int color, int opacity){
		Color col = new Color(color);
		int r = col.getRed();
		int g = col.getGreen();
		int b = col.getBlue();
		
		return newRGB(r, g, b, opacity);
	}
	
	
	
	public static int getLightPurple() {
		return newRGB(241, 89, 255);
	}
	
	// Purple
	public static int getPurple() {
		return newRGB(203, 0, 221);
	}

	public static int getDarkPurple() {
		return newRGB(165, 17, 178);
	}
	
	
	
	public static int getLightOrange() {
		return newRGB(255, 190, 73);
	}
	
	// Orange
	public static int getOrange() {
		return newRGB(255, 164, 0);
	}
	
	public static int getDarkOrange() {
		return newRGB(247, 127, 0);
	}

	
	
	public static int getLightBlue() {
		return newRGB(85, 255, 255);
	}

	// Blue
	public static int getBlue() {
		return newRGB(0, 161, 255);
	}

	public static int getDarkBlue() {
		return newRGB(0, 106, 255);
	}

	
	
	public static int getLightRed() {
		return newRGB(255, 79, 114);
	}

	// Red
	public static int getRed() {
		return newRGB(220, 20, 60);
	}

	public static int getDarkRed() {
		return newRGB(175, 0, 35);
	}

	
	
	// Black
	public static int getBlack() {
		return newRGB(0, 0, 0);
	}

	// White
	public static int getWhite() {
		return newRGB(255, 255, 255);
	}
	
	
	
	public static int getLightGray() {
		return newRGB(196, 196, 196);
	}

	// Gray
	public static int getGray() {
		return newRGB(160, 160, 160);
	}

	public static int getDarkGray() {
		return newRGB(76, 76, 76);
	}
	
	
	
	public static int getLightGreen() {
		return newRGB(89, 255, 157);
	}
	
	// Green
	public static int getGreen() {
		return newRGB(0, 255, 106);
	}
	
	public static int getDarkGreen() {
		return newRGB(26, 178, 89);
	}

	
	
	public static int getLightPink() {
		return newRGB(255, 145, 250);
	}
	
	// Pink
	public static int getPink() {
		return newRGB(255, 73, 248);
	}

	public static int getDarkPink() {
		return newRGB(255, 0, 243);
	}
	
	
	
	// Yellow
	public static int getYellow() {
		return newRGB(230, 230, 25);
	}
	
	
	
	// Light Color Rainbow
	public static int getLightRainbow() {
		int y = 8;
		y += 10;
		final float hue = (System.nanoTime() + (y * 20000000L)) / 1.0E10f % 1.0f;
		final long color = Long.parseLong(Integer.toHexString(Integer.valueOf(Color.HSBtoRGB(hue * 1.0f, 0.5f, 1.0f))),
				16);
		final Color colorObj = new Color((int) color);
		return colorObj.getRGB();
	}

	// Rainbow
	public static int getRainbow() {
		float hoo = (float)MathUtils.round(((System.nanoTime() * 1.0E-15f) % 0.00001f), 8) * 100000000f;
		hoo = (int)hoo;
		hoo /= 1000;
		hoo = hoo + 1.1f;
		return Color.getHSBColor(hoo, 0.9f, 0.9f).getRGB();
	}

	// Dark Color Rainbow
	public static int getDarkRainbow() {
		int y = 8;
		y += 10;
		final float hue = (System.nanoTime() + (y * 20000000L)) / 1.0E10f % 1.0f;
		final long color = Long.parseLong(Integer.toHexString(Integer.valueOf(Color.HSBtoRGB(hue * 1.0f, .75f, 0.75f))),
				16);
		final Color a = new Color((int) color);
		return new Color(a.getRed() / 255.0f, a.getGreen() / 255.0f * 1.0f, a.getBlue() / 255.0f, a.getAlpha() / 255.0f)
				.getRGB();
	}

	public static int oscillate(int color1, int color2) {
		if (syncTimer.delay(50)) 
		{
			float spd = 0.05f;
			perc = (float) MathUtils.clampValue(perc + (reverse ? -spd : spd), 0, 1);
			syncTimer.reset();
		}
		if (perc >= 1.0f) 
			reverse = true;
		else if (perc <= 0.0f)
			reverse = false;
		
		return blend(color1, color2, perc);
	}
	
	public static int blend(int color1, int color2, float perc) {
		Color blended;
		Color x = new Color(color1);
		Color y = new Color(color2);
		float inverse_blending = 1.0f - perc;
		float red = (float) x.getRed() * perc + (float) y.getRed() * inverse_blending;
		float green = (float) x.getGreen() * perc + (float) y.getGreen() * inverse_blending;
		float blue = (float) x.getBlue() * perc + (float) y.getBlue() * inverse_blending;
		try {
			blended = new Color(red / 255.0f, green / 255.0f, blue / 255.0f);
		} catch (Exception e) {
			blended = new Color(-1);
		}
		return blended.getRGB();
	}
	public static Color getHealthColor(final float health, final float maxHealth) {
		final float[] fractions = { 0.0f, 0.5f, 1.0f };
		final Color[] colors = { new Color(108, 20, 20), new Color(255, 0, 60), Color.WHITE };
		final float progress = health / maxHealth;
		return blendColors(fractions, colors, progress).brighter();
	}

	public static Color blendColors(final float[] fractions, final Color[] colors, final float progress) {
		if (fractions.length == colors.length) {
			final int[] indices = getFractionIndices(fractions, progress);
			final float[] range = { fractions[indices[0]], fractions[indices[1]] };
			final Color[] colorRange = { colors[indices[0]], colors[indices[1]] };
			final float max = range[1] - range[0];
			final float value = progress - range[0];
			final float weight = value / max;
			final Color color = blend(colorRange[0], colorRange[1], 1.0f - weight);
			return color;
		}
		throw new IllegalArgumentException("Fractions and colours must have equal number of elements");
	}

	public static int[] getFractionIndices(final float[] fractions, final float progress) {
		final int[] range = new int[2];
		int startPoint;
		for (startPoint = 0; startPoint < fractions.length && fractions[startPoint] <= progress; ++startPoint) {
		}
		if (startPoint >= fractions.length) {
			startPoint = fractions.length - 1;
		}
		range[0] = startPoint - 1;
		range[1] = startPoint;
		return range;
	}

	public static Color blend(final Color color1, final Color color2, final double ratio) {
		final float r = (float) ratio;
		final float ir = 1.0f - r;
		final float[] rgb1 = color1.getColorComponents(new float[3]);
		final float[] rgb2 = color2.getColorComponents(new float[3]);
		float red = rgb1[0] * r + rgb2[0] * ir;
		float green = rgb1[1] * r + rgb2[1] * ir;
		float blue = rgb1[2] * r + rgb2[2] * ir;
		if (red < 0.0f) {
			red = 0.0f;
		} else if (red > 255.0f) {
			red = 255.0f;
		}
		if (green < 0.0f) {
			green = 0.0f;
		} else if (green > 255.0f) {
			green = 255.0f;
		}
		if (blue < 0.0f) {
			blue = 0.0f;
		} else if (blue > 255.0f) {
			blue = 255.0f;
		}
		Color color3 = null;
		try {
			color3 = new Color(red, green, blue);
		} catch (IllegalArgumentException ex) {
		}
		return color3;
	}
	//thx stack overflow @shakram02
	public class Console {
	    // Reset
	    public static final String RESET = "\033[0m";  // Text Reset

	    // Regular Colors
	    public static final String BLACK = "\033[0;30m";   // BLACK
	    public static final String RED = "\033[0;31m";     // RED
	    public static final String GREEN = "\033[0;32m";   // GREEN
	    public static final String YELLOW = "\033[0;33m";  // YELLOW
	    public static final String BLUE = "\033[0;34m";    // BLUE
	    public static final String PURPLE = "\033[0;35m";  // PURPLE
	    public static final String CYAN = "\033[0;36m";    // CYAN
	    public static final String WHITE = "\033[0;37m";   // WHITE

	    // Bold
	    public static final String BLACK_BOLD = "\033[1;30m";  // BLACK
	    public static final String RED_BOLD = "\033[1;31m";    // RED
	    public static final String GREEN_BOLD = "\033[1;32m";  // GREEN
	    public static final String YELLOW_BOLD = "\033[1;33m"; // YELLOW
	    public static final String BLUE_BOLD = "\033[1;34m";   // BLUE
	    public static final String PURPLE_BOLD = "\033[1;35m"; // PURPLE
	    public static final String CYAN_BOLD = "\033[1;36m";   // CYAN
	    public static final String WHITE_BOLD = "\033[1;37m";  // WHITE

	    // Underline
	    public static final String BLACK_UNDERLINED = "\033[4;30m";  // BLACK
	    public static final String RED_UNDERLINED = "\033[4;31m";    // RED
	    public static final String GREEN_UNDERLINED = "\033[4;32m";  // GREEN
	    public static final String YELLOW_UNDERLINED = "\033[4;33m"; // YELLOW
	    public static final String BLUE_UNDERLINED = "\033[4;34m";   // BLUE
	    public static final String PURPLE_UNDERLINED = "\033[4;35m"; // PURPLE
	    public static final String CYAN_UNDERLINED = "\033[4;36m";   // CYAN
	    public static final String WHITE_UNDERLINED = "\033[4;37m";  // WHITE

	    // Background
	    public static final String BLACK_BACKGROUND = "\033[40m";  // BLACK
	    public static final String RED_BACKGROUND = "\033[41m";    // RED
	    public static final String GREEN_BACKGROUND = "\033[42m";  // GREEN
	    public static final String YELLOW_BACKGROUND = "\033[43m"; // YELLOW
	    public static final String BLUE_BACKGROUND = "\033[44m";   // BLUE
	    public static final String PURPLE_BACKGROUND = "\033[45m"; // PURPLE
	    public static final String CYAN_BACKGROUND = "\033[46m";   // CYAN
	    public static final String WHITE_BACKGROUND = "\033[47m";  // WHITE

	    // High Intensity
	    public static final String BLACK_BRIGHT = "\033[0;90m";  // BLACK
	    public static final String RED_BRIGHT = "\033[0;91m";    // RED
	    public static final String GREEN_BRIGHT = "\033[0;92m";  // GREEN
	    public static final String YELLOW_BRIGHT = "\033[0;93m"; // YELLOW
	    public static final String BLUE_BRIGHT = "\033[0;94m";   // BLUE
	    public static final String PURPLE_BRIGHT = "\033[0;95m"; // PURPLE
	    public static final String CYAN_BRIGHT = "\033[0;96m";   // CYAN
	    public static final String WHITE_BRIGHT = "\033[0;97m";  // WHITE

	    // Bold High Intensity
	    public static final String BLACK_BOLD_BRIGHT = "\033[1;90m"; // BLACK
	    public static final String RED_BOLD_BRIGHT = "\033[1;91m";   // RED
	    public static final String GREEN_BOLD_BRIGHT = "\033[1;92m"; // GREEN
	    public static final String YELLOW_BOLD_BRIGHT = "\033[1;93m";// YELLOW
	    public static final String BLUE_BOLD_BRIGHT = "\033[1;94m";  // BLUE
	    public static final String PURPLE_BOLD_BRIGHT = "\033[1;95m";// PURPLE
	    public static final String CYAN_BOLD_BRIGHT = "\033[1;96m";  // CYAN
	    public static final String WHITE_BOLD_BRIGHT = "\033[1;97m"; // WHITE

	    // High Intensity backgrounds
	    public static final String BLACK_BACKGROUND_BRIGHT = "\033[0;100m";// BLACK
	    public static final String RED_BACKGROUND_BRIGHT = "\033[0;101m";// RED
	    public static final String GREEN_BACKGROUND_BRIGHT = "\033[0;102m";// GREEN
	    public static final String YELLOW_BACKGROUND_BRIGHT = "\033[0;103m";// YELLOW
	    public static final String BLUE_BACKGROUND_BRIGHT = "\033[0;104m";// BLUE
	    public static final String PURPLE_BACKGROUND_BRIGHT = "\033[0;105m"; // PURPLE
	    public static final String CYAN_BACKGROUND_BRIGHT = "\033[0;106m";  // CYAN
	    public static final String WHITE_BACKGROUND_BRIGHT = "\033[0;107m";   // WHITE
	}
}
