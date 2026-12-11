package client.ashido.base.utilities;

import java.awt.Font;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.IReloadableResourceManager;

/**
 * UI-only font for Ruin. Minecraft's shared vanilla FontRenderer must NEVER
 * receive the custom atlas: chat, scoreboards, nametags, inventories, menus,
 * subtitles and other vanilla text all depend on that shared instance.
 *
 * The separate proportional glyph renderer retains section-sign colors and
 * accurate per-character spacing while preserving vanilla chat and nametags.
 */
public final class RuinFonts {
    public static final String VANILLA = "Vanilla";
    private static final String[] BUILT_INS = {VANILLA, "Arial", "SansSerif", "Dialog", "Serif", "Monospaced"};
    private static final String CHAR_MAP = "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&\'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\u0000";

    private static boolean loaded;
    private static FontRenderer uiRenderer;
    public static String family = "Arial";
    public static int size = 15;
    public static boolean bold = false;
    public static boolean antialias = true;

    private RuinFonts() { }

    public static boolean isLoaded() { return loaded; }

    public static File fontDirectory() {
        File folder = new File(new File(Minecraft.getMinecraft().mcDataDir, "Ruin"), "Fonts");
        if (!folder.isDirectory()) folder.mkdirs();
        return folder;
    }

    private static File configFile() {
        return new File(new File(Minecraft.getMinecraft().mcDataDir, "Ruin"), "Fonts.properties");
    }

    public static void load() {
        Properties p = new Properties();
        File file = configFile();
        if (file.isFile()) {
            try (InputStream stream = new FileInputStream(file)) {
                p.load(stream);
            } catch (Exception e) {
                System.err.println("[Ruin] Unable to read font settings: " + e.getMessage());
            }
        }
        family = p.getProperty("font", "Arial");
        try { size = Integer.parseInt(p.getProperty("size", "15")); }
        catch (NumberFormatException ignored) { size = 15; }
        size = Math.max(10, Math.min(18, size));
        bold = Boolean.parseBoolean(p.getProperty("bold", "false"));
        antialias = Boolean.parseBoolean(p.getProperty("antialias", "true"));
        loaded = true;
        fontDirectory();
        apply();
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("font", family);
        p.setProperty("size", Integer.toString(size));
        p.setProperty("bold", Boolean.toString(bold));
        p.setProperty("antialias", Boolean.toString(antialias));
        File file = configFile();
        if (!file.getParentFile().isDirectory()) file.getParentFile().mkdirs();
        try (FileOutputStream stream = new FileOutputStream(file)) {
            p.store(stream, "Ruin font appearance - put your TTF/OTF in Ruin/Fonts");
        } catch (Exception e) {
            System.err.println("[Ruin] Unable to save font settings: " + e.getMessage());
        }
    }

    public static List<String> available() {
        List<String> all = new ArrayList<String>(Arrays.asList(BUILT_INS));
        File[] files = fontDirectory().listFiles();
        if (files != null) {
            List<String> userFonts = new ArrayList<String>();
            for (File f : files) {
                String name = f.getName();
                String lower = name.toLowerCase(Locale.ROOT);
                if (f.isFile() && (lower.endsWith(".ttf") || lower.endsWith(".otf"))) {
                    userFonts.add("File:" + name);
                }
            }
            Collections.sort(userFonts, String.CASE_INSENSITIVE_ORDER);
            all.addAll(userFonts);
        }
        return all;
    }

    public static void cycle() {
        List<String> all = available();
        int index = all.indexOf(family);
        family = all.get((index + 1) % all.size());
        changed();
    }

    public static void changed() { save(); apply(); }

    /**
     * Ruin's independent text renderer. Do NOT assign this to mc.fontRendererObj.
     * Called from client rendering code only, after Minecraft has started.
     */
    public static FontRenderer ui() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.fontRendererObj == null) return null;
        if (!loaded || VANILLA.equalsIgnoreCase(family)) return mc.fontRendererObj;
        if (uiRenderer == null) {
            try {
                uiRenderer = new RuinUiFontRenderer(mc);
                // Keep this second renderer coherent with resource-pack reloads.
                if (mc.getResourceManager() instanceof IReloadableResourceManager) {
                    ((IReloadableResourceManager) mc.getResourceManager())
                            .registerReloadListener(uiRenderer);
                }
                apply(uiRenderer);
            } catch (RuntimeException ex) {
                // Rendering must never take the entire client down.
                family = VANILLA;
                uiRenderer = null;
                System.err.println("[Ruin Fonts] Custom font failed; using vanilla: " + ex);
                return mc.fontRendererObj;
            }
        }
        return VANILLA.equalsIgnoreCase(family) ? mc.fontRendererObj : uiRenderer;
    }

    /** Used by FontRenderer.onResourceManagerReload to reapply Ruin UI glyphs ONLY. */
    public static boolean isUiRenderer(FontRenderer renderer) {
        return renderer != null && renderer == uiRenderer;
    }

    /** Apply changes to the separate UI renderer. Never touch Minecraft's renderer. */
    public static void apply() {
        if (!loaded) return;
        if (uiRenderer == null) {
            if (!VANILLA.equalsIgnoreCase(family)) ui();
            return;
        }
        apply(uiRenderer);
    }

    /** Called for UI resource reloads and UI font setting changes. */
    public static void apply(FontRenderer renderer) {
        if (!loaded || renderer == null || renderer != uiRenderer) return;
        if (VANILLA.equalsIgnoreCase(family)) {
            return;
        }
        try {
            Font chosen;
            if (family.startsWith("File:")) {
                String fileName = family.substring(5);
                // Never allow user-controlled paths outside Ruin/Fonts.
                if (fileName.indexOf('/') >= 0 || fileName.indexOf('\\') >= 0 || fileName.indexOf(':') >= 0)
                    throw new IllegalArgumentException("Invalid font name");
                File fontFile = new File(fontDirectory(), fileName);
                try (InputStream in = new FileInputStream(fontFile)) {
                    chosen = Font.createFont(Font.TRUETYPE_FONT, in);
                }
                chosen = chosen.deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size);
            } else {
                boolean known = false;
                for (String allowed : BUILT_INS) if (allowed.equals(family)) known = true;
                if (!known) family = "SansSerif";
                chosen = new Font(family, bold ? Font.BOLD : Font.PLAIN, size);
            }
            ((RuinUiFontRenderer)renderer).rebuild(chosen, antialias);
        } catch (Exception ex) {
            System.err.println("[Ruin] Cannot load font '" + family + "': " + ex.getMessage());
            family = VANILLA; // safe fallback; no broken atlas
            // Fall back to the vanilla renderer for subsequent UI draws.
        }
    }

}
