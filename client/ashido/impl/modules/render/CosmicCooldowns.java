package client.ashido.impl.modules.render;

import client.ashido.base.render.ui.clickgui.VisualColors;
import client.ashido.base.render.ui.clickgui.HudLayout;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.impl.events.RenderEvent;
import client.ashido.base.verify.CosmicCooldownState.Row;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetHandlerPlayClient;
import org.lwjgl.opengl.GL11;

// Uses the server's remaining time and tooltip text.
public final class CosmicCooldowns extends BaseModule {
    public CosmicCooldowns() {
        setName("Cosmic Cooldowns");
        setType(Type.HUD);
    }

    @EventImpl
    public void onGameOverlay(RenderEvent.IngameOverlayEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        NetHandlerPlayClient handler = minecraft.getNetHandler();
        if (!event.isPost() || handler == null || minecraft.thePlayer == null
                || minecraft.gameSettings.showDebugInfo || minecraft.gameSettings.hideGUI) return;

        long now = System.nanoTime();
        List<Row> rows = handler.getCosmicCooldowns().rows(now);
        if (rows.isEmpty()) return;
        ScaledResolution screen = new ScaledResolution(minecraft);
        int width = Math.min(206, screen.getScaledWidth() - 16);
        if (width < 80 || screen.getScaledHeight() < 60) return;
        int limit = Math.min(20, (screen.getScaledHeight() - 46) / 12);
        FontRenderer font = minecraft.fontRendererObj;
        List<Line> lines = new ArrayList<>();
        for (Row row : rows) {
            long remaining = row.remainingMillis(now);
            String timer = remaining < 0 ? "" : formatTime(remaining);
            int timerWidth = timer.isEmpty() ? 0 : font.getStringWidth(timer) + 8;
            lines.add(new Line(font.trimStringToWidth(row.title, width - 20 - timerWidth), timer, row.color));
            if (lines.size() == limit) break;
            if (!row.detail.isEmpty()) {
                for (Object detail : font.listFormattedStringToWidth(row.detail, width - 20)) {
                    lines.add(new Line((String) detail, "", 0xFFA8B2C2));
                    if (lines.size() == limit) break;
                }
            }
            if (lines.size() == limit) break;
        }

        int x = 0;
        int height = 32 + lines.size() * 12;
        int y = 0;
        float scale = HudLayout.scale(HudLayout.COOLDOWNS);
        HudLayout.Box position = HudLayout.box(HudLayout.COOLDOWNS,
                8f, Math.max(8, Math.min(210, screen.getScaledHeight() - height - 6)),
                width * scale, height * scale, screen.getScaledWidth(), screen.getScaledHeight());
        GL11.glPushMatrix();
        GL11.glTranslatef(position.x, position.y, 0f);
        GL11.glScalef(scale, scale, 1f);
        Gui.drawRect(x, y, x + width, y + height, 0xE5141820);
        Gui.drawRect(x + 9, y + 8, x + 11, y + 20, VisualColors.color("CosmicCooldowns"));
        font.drawStringWithShadow(HudLayout.text(HudLayout.COOLDOWNS, "Cooldowns"), x + 16, y + 10, 0xFFFFFFFF);
        Gui.drawRect(x + 9, y + 24, x + width - 9, y + 25, 0x22FFFFFF);
        int lineY = y + 29;
        for (Line line : lines) {
            font.drawStringWithShadow(line.text, x + 10, lineY, line.color);
            if (!line.timer.isEmpty()) {
                font.drawStringWithShadow(line.timer, x + width - 10 - font.getStringWidth(line.timer),
                        lineY, 0xFFFFFFFF);
            }
            lineY += 12;
        }
        GL11.glPopMatrix();
    }

    private static String formatTime(long milliseconds) {
        long seconds = milliseconds / 1000 + (milliseconds % 1000 == 0 ? 0 : 1);
        return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    private static final class Line {
        final String text;
        final String timer;
        final int color;

        Line(String text, String timer, int color) {
            this.text = text;
            this.timer = timer;
            this.color = color;
        }
    }
}

