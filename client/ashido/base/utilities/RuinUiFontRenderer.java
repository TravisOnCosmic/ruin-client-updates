package client.ashido.base.utilities;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Independent Ruin HUD glyph renderer.  Unlike the Minecraft ASCII atlas, glyphs
 * occupy variable-width cells and therefore never get squashed into 16px tiles.
 * Minecraft's global fontRendererObj is never changed.
 */
public final class RuinUiFontRenderer extends FontRenderer {
    private static final int ATLAS_SIZE = 1024;
    private static final int PAD = 3;
    private static final float SCALE = 0.5f;
    private static final String FORMAT = "0123456789abcdef";
    private final Map<Character, Glyph> glyphs = new HashMap<Character, Glyph>();
    private ResourceLocation atlasTexture;
    private final Minecraft mc;
    private int lineHeight = 11;

    private static final class Glyph {
        final int x, y, w, h;
        final float advance;
        Glyph(int x, int y, int w, int h, float advance) {
            this.x=x; this.y=y; this.w=w; this.h=h; this.advance=advance;
        }
    }

    public RuinUiFontRenderer(Minecraft mc) {
        super(mc.gameSettings, new ResourceLocation("textures/font/ascii.png"),
              mc.getTextureManager(), false);
        this.mc = mc;
    }

    /** Call only on the Minecraft render thread. */
    public void rebuild(Font selected, boolean antialias) {
        // A 1.5x raster size with a half-scale presentation produces crisp,
        // proportional 11-13px HUD text while leaving vanilla UI dimensions intact.
        final Font raster = selected.deriveFont(selected.getSize2D() * 1.5f);
        BufferedImage image = new BufferedImage(ATLAS_SIZE, ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        Map<Character,Glyph> built = new HashMap<Character,Glyph>();
        try {
            g.setFont(raster);
            g.setColor(Color.WHITE);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                antialias ? RenderingHints.VALUE_TEXT_ANTIALIAS_ON : RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
                RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            FontMetrics fm = g.getFontMetrics();
            int cellHeight = fm.getHeight() + PAD * 2;
            int x = PAD, y = PAD, rowHeight = cellHeight + PAD;
            for (int i=32;i<=255;i++) {
                char c = (char)i;
                if (!raster.canDisplay(c)) continue;
                int width = Math.max(1, fm.charWidth(c));
                int cellWidth = width + PAD * 2;
                if (x + cellWidth + PAD > ATLAS_SIZE) {
                    x = PAD;
                    y += rowHeight;
                    rowHeight = cellHeight + PAD;
                }
                if (y + cellHeight + PAD > ATLAS_SIZE)
                    throw new IllegalStateException("Font atlas too small for " + selected.getName());
                g.drawString(String.valueOf(c), x + PAD, y + PAD + fm.getAscent());
                built.put(c, new Glyph(x, y, cellWidth, cellHeight, width * SCALE));
                x += cellWidth + PAD;
            }
            this.lineHeight = Math.max(9, Math.round(fm.getHeight() * SCALE));
        } finally {
            g.dispose();
        }
        // Never discard an otherwise working atlas unless the new one is valid.
        if (mc.getTextureManager() == null) return;
        ResourceLocation newTexture = mc.getTextureManager().getDynamicTextureLocation(
            "ruin-ui-proportional", new DynamicTexture(image));
        ResourceLocation previous = this.atlasTexture;
        this.atlasTexture = newTexture;
        this.glyphs.clear();
        this.glyphs.putAll(built);
        this.FONT_HEIGHT = this.lineHeight;
        if (previous != null) mc.getTextureManager().deleteTexture(previous);
    }

    private Glyph glyph(char c) {
        Glyph found = glyphs.get(c);
        return found == null ? glyphs.get('?') : found;
    }

    private float glyphAdvance(char c) {
        Glyph g = glyph(c);
        return g == null ? 0f : g.advance;
    }

    @Override public int drawString(String text, float x, float y, int color, boolean dropShadow) {
        if (!enabled || text == null || text.isEmpty() || atlasTexture == null) return 0;
        if (dropShadow) render(text, x + 1f, y + 1f, shadow(color), true);
        render(text, x, y, color, false);
        return Math.round(x + getStringWidth(text));
    }

    private static int shadow(int color) {
        return (color & 0xFF000000) | ((color & 0xFCFCFC) >> 2);
    }

    private void render(String text, float x, float y, int color, boolean shadow) {
        // Minecraft caches GL texture bindings.  glPushAttrib(GL_TEXTURE_BIT)
        // restores the real GL texture but NOT GlStateManager's cached binding;
        // subsequent item/HUD draws then use the wrong atlas.  Explicitly
        // restore the binding through GlStateManager instead.
        final int previousTexture = GlStateManager.getBoundTexture();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT |
                           GL11.GL_CURRENT_BIT);
        try {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            // Discard fully transparent padding so glyphs cannot occlude later HUD draws.
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            mc.getTextureManager().bindTexture(atlasTexture);
            int initial = color;
            if ((initial & 0xFF000000) == 0) initial |= 0xFF000000;
            int active = initial;
            float cursorX = x, cursorY = y;
            boolean bold = false;
            GL11.glBegin(GL11.GL_QUADS);
            for (int i=0;i<text.length();i++) {
                char c = text.charAt(i);
                if (c == '\u00a7' && i+1<text.length()) {
                    char cmd = Character.toLowerCase(text.charAt(++i));
                    int idx = FORMAT.indexOf(cmd);
                    if (idx >= 0) {
                        int tint = colorCode[idx];
                        if (shadow) tint = (tint & 0xFCFCFC) >> 2;
                        active = (initial & 0xFF000000) | tint;
                        bold = false;
                    } else if (cmd == 'l') {
                        bold = true;
                    } else if (cmd == 'r') {
                        active = initial;
                        bold = false;
                    }
                    continue;
                }
                if (c == '\n') { cursorX=x; cursorY += lineHeight; continue; }
                Glyph glyph = glyph(c);
                if (glyph == null) continue;
                setGlColor(active);
                drawGlyph(glyph, cursorX, cursorY);
                if (bold && c!=' ') drawGlyph(glyph, cursorX+.55f, cursorY);
                cursorX += glyph.advance + (bold ? .55f : 0f);
            }
            GL11.glEnd();
        } finally {
            GL11.glPopAttrib();
            // Keep Minecraft/OptiFine's tracked texture state synchronized.
            GlStateManager.bindTexture(previousTexture);
        }
    }

    private static void setGlColor(int rgba) {
        GL11.glColor4f(((rgba >> 16) & 255) / 255f,
            ((rgba >> 8) & 255) / 255f, (rgba & 255) / 255f,
            ((rgba >>> 24) & 255) / 255f);
    }

    private void drawGlyph(Glyph g, float x, float y) {
        float u0=(float)g.x/ATLAS_SIZE, v0=(float)g.y/ATLAS_SIZE;
        float u1=(float)(g.x+g.w)/ATLAS_SIZE, v1=(float)(g.y+g.h)/ATLAS_SIZE;
        float x1=x+g.w*SCALE, y1=y+g.h*SCALE;
        GL11.glTexCoord2f(u0,v0); GL11.glVertex2f(x,y);
        GL11.glTexCoord2f(u0,v1); GL11.glVertex2f(x,y1);
        GL11.glTexCoord2f(u1,v1); GL11.glVertex2f(x1,y1);
        GL11.glTexCoord2f(u1,v0); GL11.glVertex2f(x1,y);
    }

    @Override public int getStringWidth(String text) {
        if (text == null) return 0;
        float width=0f, max=0f;
        boolean bold=false;
        for (int i=0;i<text.length();i++) {
            char c=text.charAt(i);
            if (c=='\u00a7' && i+1<text.length()) {
                char code=Character.toLowerCase(text.charAt(++i));
                if (code=='l') bold=true;
                else if (code=='r' || FORMAT.indexOf(code)>=0) bold=false;
                continue;
            }
            if (c=='\n') {max=Math.max(max,width);width=0;continue;}
            width += glyphAdvance(c) + (bold ? .55f : 0f);
        }
        return Math.round(Math.max(max,width));
    }

    @Override public int getCharWidth(char c) { return Math.round(glyphAdvance(c)); }

    @Override public String trimStringToWidth(String text,int width,boolean reverse) {
        if (text == null || width<=0) return "";
        if (reverse) {
            StringBuilder out=new StringBuilder();
            float used=0;
            for(int i=text.length()-1;i>=0;i--) {
                char c=text.charAt(i);
                if(i>0 && text.charAt(i-1)=='\u00a7') {
                    out.insert(0,text.substring(i-1,i+1));i--;continue;
                }
                float adv=glyphAdvance(c);
                if(used+adv>width)break;
                used+=adv;out.insert(0,c);
            }
            return out.toString();
        }
        StringBuilder out=new StringBuilder();
        float used=0;
        for(int i=0;i<text.length();i++) {
            char c=text.charAt(i);
            if(c=='\u00a7' && i+1<text.length()) {
                out.append(c).append(text.charAt(++i));continue;
            }
            float adv=glyphAdvance(c);
            if(used+adv>width)break;
            used+=adv;out.append(c);
        }
        return out.toString();
    }
}
