package client.ashido.base.render.notifications;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.Minecraft;
import client.ashido.base.utilities.RuinFonts;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;

/**
 * Client-side bottom-right toast notifications.
 * Draw only on the HUD overlay's POST event, after vanilla GUI rendering.
 */
public final class NotificationManager {
    private static final Minecraft MC = Minecraft.getMinecraft();
    private static final int MAX_NOTIFICATIONS = 4;
    private static final long STAY_MS = 3200L;
    private static final long EXIT_MS = 380L;
    private static final int HEIGHT = 30;
    private static final int GAP = 7;
    private static final List<Toast> TOASTS = new ArrayList<Toast>();

    private NotificationManager() { }

    private static final class Toast {
        final String title;
        final String description;
        final int accent;
        final long created;
        float offset;
        float row;
        long lastFrame;

        Toast(String title, String description, int accent, int width) {
            this.title = title;
            this.description = description;
            this.accent = accent;
            this.created = System.currentTimeMillis();
            this.offset = width + 25f;
            this.row = -1f;
            this.lastFrame = System.nanoTime();
        }
    }

    public static void moduleToggled(String name, boolean enabled) {
        push("Module " + (enabled ? "enabled" : "disabled"), name,
                enabled ? 0xFFAC6BFF : 0xFF8350BC);
    }

    public static void friendChanged(String name, boolean added) {
        push(added ? "Friend added" : "Friend removed", name,
                added ? 0xFFB275FF : 0xFF9260CE);
    }

    public static synchronized void push(String title, String description, int accent) {
        if (MC.thePlayer == null || MC.theWorld == null) {
            return;
        }
        int width = calculateWidth(title, description);
        // A new toast always starts sliding in from just beyond the right edge.
        if (TOASTS.size() >= MAX_NOTIFICATIONS) {
            TOASTS.remove(0);
        }
        TOASTS.add(new Toast(title, description, accent, width));
    }

    private static int calculateWidth(String title, String description) {
        return Math.max(154, Math.min(252,
                Math.max(RuinFonts.ui().getStringWidth(title),
                        RuinFonts.ui().getStringWidth(description)) + 37));
    }

    public static synchronized void render() {
        if (TOASTS.isEmpty() || MC.fontRendererObj == null || MC.theWorld == null
                || MC.gameSettings.showDebugInfo) {
            return;
        }
        final ScaledResolution scaled = new ScaledResolution(MC);
        final int sw = scaled.getScaledWidth();
        final int sh = scaled.getScaledHeight();
        final long now = System.currentTimeMillis();
        final long nano = System.nanoTime();

        final Iterator<Toast> it = TOASTS.iterator();
        while (it.hasNext()) {
            Toast toast = it.next();
            if (now - toast.created >= STAY_MS + EXIT_MS) {
                it.remove();
            }
        }

        int index = 0;
        for (Toast toast : TOASTS) {
            final int width = calculateWidth(toast.title, toast.description);
            final long age = Math.max(0L, now - toast.created);
            final long remaining = STAY_MS + EXIT_MS - age;
            final boolean leaving = age > STAY_MS;
            final float frameMs = Math.max(0.1f,
                    Math.min(50f, (nano - toast.lastFrame) / 1000000f));
            toast.lastFrame = nano;
            final float ease = 1f - (float) Math.exp(-frameMs / 100f);

            final float targetSlide = leaving ? width + 25f : 0f;
            toast.offset += (targetSlide - toast.offset) * ease;
            final float targetRow = index * (HEIGHT + GAP);
            if (toast.row < 0f) toast.row = targetRow;
            toast.row += (targetRow - toast.row) * ease;

            final float entrance = Math.max(0f, Math.min(1f, 1f - toast.offset / (width + 25f)));
            final float expiry = leaving ? Math.max(0f, remaining / (float)EXIT_MS) : 1f;
            final float opacity = Math.max(0f, Math.min(1f, entrance * expiry));
            final int alpha = Math.max(0, Math.min(255, (int)(opacity * 255f)));

            final float x = sw - width - 9f + toast.offset;
            // Keep notifications clear of the bottom-right potion HUD.
            // Each active potion takes roughly 11 scaled pixels in HUD.java.
            // Reserve at least 86px, and grow the reservation if potion effects stack higher.
            final int potionCount = MC.thePlayer != null
                    ? MC.thePlayer.getActivePotionEffects().size() : 0;
            final float bottomOffset = Math.max(86f, potionCount * 11f + 22f);
            final float y = sh - bottomOffset - HEIGHT - toast.row;
            final int background = (Math.min(230, alpha * 215 / 255) << 24) | 0x0E0B16;
            final int border = (Math.min(180, alpha * 140 / 255) << 24) | 0x644185;
            final int accent = (alpha << 24) | (toast.accent & 0xFFFFFF);
            final int text = (alpha << 24) | 0xF7F2FF;
            final int subText = (alpha << 24) | 0xC0B2CF;

            Gui.drawRect(x - 1, y - 1, x + width + 1, y + HEIGHT + 1, border);
            Gui.drawRect(x, y, x + width, y + HEIGHT, background);
            Gui.drawRect(x, y, x + 3, y + HEIGHT, accent);
            RuinFonts.ui().drawStringWithShadow(toast.title, x + 11, y + 5, text);
            RuinFonts.ui().drawStringWithShadow(toast.description, x + 11, y + 17, subText);

            final float pct = Math.max(0f, Math.min(1f, (STAY_MS - age) / (float)STAY_MS));
            if (pct > 0f) {
                Gui.drawRect(x + 3, y + HEIGHT - 2, x + 3 + (width - 3) * pct,
                        y + HEIGHT, accent);
            }
            index++;
        }
    }
}
