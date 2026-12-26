package client.ashido.impl.modules.render;

import java.awt.Color;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Iterator;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import client.ashido.base.Client;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.render.ui.clickgui.util.Theme;
import client.ashido.base.render.ui.clickgui.VisualColors;
import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.utilities.RuinFonts;
import client.ashido.base.utilities.ColorUtils;
import client.ashido.base.utilities.MathUtils;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.base.utilities.StringUtils;
import client.ashido.base.utilities.Timer;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.RenderEvent;
import client.ashido.impl.modules.movement.Fly;
import client.ashido.impl.modules.movement.Speed;
import client.ashido.base.render.ui.clickgui.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;

public class HUD extends BaseModule 
{
	 // HUD text uses RuinFonts.ui(); no extra Comic Sans atlas allocation.
    private static ResourceLocation howdoyouspella = new ResourceLocation("textures/gui/EvilCorp.png");
    public static OptionValue rotate = new OptionValue("Rotate Item", false); 
    public static SliderValue rotateSpeed = new SliderValue("Rotate Speed", 1.0f, 0.0f, 20.0f, .1f);
    public static OptionValue hotbar = new OptionValue("Hotbar", true); 
    public static OptionValue tophat = new OptionValue("Top Hat", false);
    public static OptionValue aList = new OptionValue("Array List", true);
    public static OptionValue compass = new OptionValue("Compass", true);
    public static OptionValue informationHud = new OptionValue("Information HUD", true);
    public static OptionValue bpsCounter = new OptionValue("BPS Counter", true);
    public static OptionValue keystrokes = new OptionValue("Keystrokes", false);
    public static OptionValue crosshairHealth = new OptionValue("Crosshair Health", false);
    private static HUD activeHud;
    public static boolean crosshairHealthActive() {
        return activeHud != null && activeHud.isEnabled() && crosshairHealth.getValue();
    }
    public static ModeValue style = new ModeValue("HUD Mode",
            new String[] {"Clean", "Exhibition", "Reborn", "Classic"}, "Clean");
    // Astolfo-style row-to-row color wave. The palette stays purple/lilac,
    // without cycling through the full rainbow hue spectrum.
    public static OptionValue arrayWaveColors = new OptionValue("Array Wave Colors", true);
    public static SliderValue arrayWaveSpeed = new SliderValue("Array Wave Speed", 1.0f, 0.2f, 3.0f, 0.1f);
    // Applies only to Ruin's custom overlay; never scale vanilla GUI / scoreboard.
    public static SliderValue hudScale = new SliderValue("HUD Scale", 0.90f, 0.70f, 1.00f, 0.05f);
    public static OptionValue souls = new OptionValue("Souls", true);
    public static OptionValue aHUD = new OptionValue("Armor HUD", true);
    private static String fix;
    private static int duraColor;
    public static Timer noti = new Timer();
    public static Timer notiwarn = new Timer();
    public static Timer fnoti = new Timer();
    public static Timer fnotiwarn = new Timer();

    // Retain entries for a short time after disabling so they can animate out.
    private final Map<BaseModule, ArrayEntry> animatedArray = new LinkedHashMap<BaseModule, ArrayEntry>();
    private long lastArrayFrameNanos = 0L;
    private final long[] bpsTimes = new long[64];
    private final double[] bpsDistances = new double[64];
    private int bpsHead, bpsCount;
    private double bpsDistanceSum;
    private double bpsLastX = Double.NaN, bpsLastZ = Double.NaN;
    private Object bpsWorld;

    private static final class ArrayEntry {
        String text;
        int textWidth;
        float xOffset;
        float y;
        float targetY;
        float opacity;
        boolean active;
        int order;
        // Only one right-anchored column; no split-list metadata.

        ArrayEntry(String text, int textWidth, float y) {
            this.text = text;
            this.textWidth = textWidth;
            // Newly enabled modules drop gently into place, like a rain entry.
            this.y = y - 16f;
            this.targetY = y;
            this.xOffset = textWidth + 15f;
            this.opacity = 0f;
            this.active = true;
        }
    }

    
 
    
	public HUD() {
		activeHud = this;
		setType(Type.HUD);
		setEnabled(true);
		
		addValue(aList);
        addValue(style);
        addValue(compass);
        addValue(informationHud);
        addValue(bpsCounter);
        addValue(keystrokes);
        addValue(crosshairHealth);
        addValue(hudScale);
        addValue(arrayWaveColors);
        addValue(arrayWaveSpeed);
		addValue(aHUD);
		addValue(hotbar);
		addValue(rotate);
		addValue(souls);
		addValue(tophat);
		addValue(rotateSpeed);
		
	}
	   public String getTime() {
	        Date date = new Date();
	        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm");
	        return sdf.format(date);
	   }
	public String direction() {
        return mc.getRenderViewEntity().getHorizontalFacing().toString();
    }
    
    /** A softly rounded dark HUD card with a slim theme-colored accent. */
    private static void drawHudPanel(final float x, final float y, final float w,
            final float h, final int accent) {
        if ("Exhibition".equals(style.getMode())) {
            RenderUtils.drawRect(x, y, x + w, y + h, 0xD9080B0E);
            RenderUtils.drawRect(x, y, x + 2f, y + h, accent);
        } else if ("Classic".equals(style.getMode())) {
            GuiRender.roundedRect(x, y, w, h, 4f, 0xCE0C0A15);
            GuiRender.roundedOutline(x, y, w, h, 4f, 1f,
                    GuiRender.withAlpha(accent, 95));
            GuiRender.roundedRect(x + 1f, y + 3f, 2f, h - 6f, 1f,
                    GuiRender.withAlpha(accent, 205));
        } else {
            GuiRender.roundedRect(x, y, w, h, 3f, 0xCC0B0D12);
            RenderUtils.drawRect(x + 3f, y + 1f, x + w - 3f, y + 2f,
                    GuiRender.withAlpha(accent, 135));
        }
    }

    /** One compact information card for the modern HUD styles. */
    private void drawModernHeader(final int accent, final boolean exhibition) {
        final String time = getTime();
        final String coords = (int)Math.floor(mc.thePlayer.posX) + "  "
                + (int)Math.floor(mc.thePlayer.posY) + "  "
                + (int)Math.floor(mc.thePlayer.posZ);
        final FontRenderer font = RuinFonts.ui();
        final float cardX = 4f, cardY = 4f, cardH = 39f;
        final float cardW = Math.max(142f, Math.max(
                font.getStringWidth(HudLayout.text(HudLayout.BRAND, "RUIN")) + font.getStringWidth(time) + 29f,
                font.getStringWidth(HudLayout.text(HudLayout.COORDS, "XYZ") + "  " + coords) + 20f));
        if (exhibition) {
            RenderUtils.drawRect(cardX, cardY, cardX + cardW, cardY + cardH, 0xD9080B0E);
            RenderUtils.drawRect(cardX, cardY, cardX + cardW, cardY + 2f, accent);
            RenderUtils.drawRect(cardX, cardY, cardX + 1f, cardY + cardH, 0xFF34383C);
        } else {
            GuiRender.roundedRect(cardX, cardY, cardW, cardH, 4f, 0xDA0C0D14);
            GuiRender.roundedRect(cardX + 8f, cardY + 4f, 22f, 2f, 1f, accent);
        }
        font.drawStringWithShadow(HudLayout.text(HudLayout.BRAND, "RUIN"), cardX + 9f, cardY + 9f, 0xFFF4F4F6);
        font.drawStringWithShadow(time, cardX + cardW - 9f - font.getStringWidth(time),
                cardY + 9f, 0xFFABAFBA);
        RenderUtils.drawRect(cardX + 9f, cardY + 22f, cardX + cardW - 9f,
                cardY + 23f, 0x553A4148);
        font.drawStringWithShadow(HudLayout.text(HudLayout.COORDS, "XYZ"), cardX + 9f, cardY + 26f, accent);
        font.drawStringWithShadow(coords, cardX + 13f + font.getStringWidth(HudLayout.text(HudLayout.COORDS, "XYZ")),
                cardY + 26f, 0xFFE3E7EB);
    }
    /** Lightweight combat HUD based on the linked Cosmic Reborn gameplay. */
    private void drawRebornHeader() {
        final FontRenderer font = RuinFonts.ui();
        final String coords = (int)Math.floor(mc.thePlayer.posX) + ", "
                + (int)Math.floor(mc.thePlayer.posY) + ", "
                + (int)Math.floor(mc.thePlayer.posZ);
        font.drawStringWithShadow(HudLayout.text(HudLayout.BRAND, "Ruin") + "  " + getTime(), 4f, 4f, 0xFFFFFFFF);
        font.drawStringWithShadow(HudLayout.text(HudLayout.COORDS, "XYZ") + "  " + coords, 4f,
                6f + font.FONT_HEIGHT, 0xFFDFE5E9);
    }

    private void drawRebornArmor(final int screenHeight) {
        final FontRenderer font = RuinFonts.ui();
        final int startY = Math.max(54, (int)(screenHeight * 0.39f));
        for (int row = 0; row < 4; row++) {
            final ItemStack stack = mc.thePlayer.inventory.armorItemInSlot(3 - row);
            if (stack == null) continue;
            final int y = startY + row * 19;
            mc.getRenderItem().renderItemIntoGUI(stack, 4, y);
            if (stack.isItemStackDamageable() && stack.getMaxDamage() > 0) {
                final int remaining = Math.max(0, stack.getMaxDamage() - stack.getItemDamage());
                final int percent = Math.round(remaining * 100f / stack.getMaxDamage());
                final int color = percent > 50 ? 0xFF62E88F : percent > 25
                        ? 0xFFFFD36B : 0xFFFF6B6B;
                font.drawStringWithShadow(percent + "%", 24f, y + 4f, color);
            }
        }
    }

    private void drawRebornPotions(final int screenWidth, final int screenHeight) {
        final FontRenderer font = RuinFonts.ui();
        int row = 0;
        for (final Object active : mc.thePlayer.getActivePotionEffects()) {
            final PotionEffect effect = (PotionEffect)active;
            final Potion potion = Potion.potionTypes[effect.getPotionID()];
            if (potion == null) continue;
            String label = I18n.format(potion.getName());
            if (effect.getAmplifier() > 0) label += " " + (effect.getAmplifier() == 1 ? "II"
                    : effect.getAmplifier() == 2 ? "III" : Integer.toString(effect.getAmplifier() + 1));
            label += "  " + Potion.getDurationString(effect);
            final int y = screenHeight - 42 - row++ * Math.max(12, font.FONT_HEIGHT + 2);
            font.drawStringWithShadow(label, screenWidth - font.getStringWidth(label) - 5f,
                    y, client.ashido.base.render.ui.cosmic.CosmicExtras.enabled("POTION COLORS")
                            ? (0xFF000000 | potion.getLiquidColor()) : 0xFFC3EFF9);
        }
    }
    /** Minecraft yaw: south=0, west=90, north=180, east=-90.
     *  Convert it to navigation headings: north=0, east=90, south=180, west=270.
     */
    private static float compassHeading(float minecraftYaw) {
        float degrees = (minecraftYaw + 180f) % 360f;
        return degrees < 0f ? degrees + 360f : degrees;
    }

    private static final String[] COMPASS_DIRECTIONS = {
        "N", "NE", "E", "SE", "S", "SW", "W", "NW"
    };

    /** Bounded, screen-centered compass with 15-degree ticks and 45-degree labels. */
    private void drawCompassStrip(int screenWidth, int accent) {
        if (screenWidth < 275 || mc.thePlayer == null) return;
        final float center = screenWidth / 2.0f;
        final float panelWidth = Math.min(238f, screenWidth - 150f);
        final float left = center - panelWidth / 2f;
        final float right = center + panelWidth / 2f;
        final float y = screenWidth < 480 ? 54f : 4f;
        final float heading = compassHeading(mc.thePlayer.rotationYaw);
        final float pxPerDegree = 1.10f;

        if ("Exhibition".equals(style.getMode())) {
            RenderUtils.drawRect(left, y, right, y + 36f, 0xC9080B0E);
            RenderUtils.drawRect(left, y, right, y + 1f, accent);
        } else {
            GuiRender.roundedRect(left, y, panelWidth, 36f, 4f, 0xBB0C0A15);
            if ("Classic".equals(style.getMode()))
                GuiRender.roundedOutline(left, y, panelWidth, 36f, 4f, 1f,
                        GuiRender.withAlpha(accent, 100));
        }

        final int firstTick = (int) Math.floor(heading / 15.0f) - 9;
        for (int i = 0; i < 19; i++) {
            final int tick = firstTick + i;
            final float tickDegrees = tick * 15f;
            final float x = center + (tickDegrees - heading) * pxPerDegree;
            if (x <= left + 14f || x >= right - 14f) continue;
            final int normalizedTick = (tick % 24 + 24) % 24;
            if (normalizedTick % 3 == 0) {
                final String label = COMPASS_DIRECTIONS[(normalizedTick / 3) % 8];
                final int textW = RuinFonts.ui().getStringWidth(label);
                RuinFonts.ui().drawStringWithShadow(label, x - textW / 2f,
                        y + 8f, 0xFFF0E9FC);
                RenderUtils.drawRect(x, y + 22f, x + 1f, y + 25f,
                        GuiRender.withAlpha(accent, 150));
            } else {
                RenderUtils.drawRect(x, y + 18f, x + 1f, y + 22f,
                        0x889B92AC);
            }
        }
        // Center indicator and numeric bearing are fixed, like the Fortnite HUD.
        RenderUtils.drawRect(center - 1f, y + 3f, center + 1f,
                y + 7f, accent);
        final String bearing = Math.round(heading) % 360 + "°";
        final int textWidth = RuinFonts.ui().getStringWidth(bearing);
        RuinFonts.ui().drawStringWithShadow(bearing, center - textWidth / 2f,
                y + 25f, 0xFFE4CCFF);
    }

    private void resetBps() {
        bpsHead = bpsCount = 0;
        bpsDistanceSum = 0d;
        bpsLastX = bpsLastZ = Double.NaN;
        bpsWorld = mc.theWorld;
    }

    private double blocksPerSecond() {
        long now = System.nanoTime();
        if (bpsWorld != mc.theWorld || Double.isNaN(bpsLastX)) {
            resetBps();
            bpsLastX = mc.thePlayer.posX;
            bpsLastZ = mc.thePlayer.posZ;
            return 0d;
        }
        double distance = Math.hypot(mc.thePlayer.posX - bpsLastX,
                mc.thePlayer.posZ - bpsLastZ);
        bpsLastX = mc.thePlayer.posX;
        bpsLastZ = mc.thePlayer.posZ;
        if (distance > 10d) {
            resetBps();
            bpsLastX = mc.thePlayer.posX;
            bpsLastZ = mc.thePlayer.posZ;
            return 0d;
        }
        if (distance > 0.0001d) {
            if (bpsCount == bpsTimes.length) {
                bpsDistanceSum -= bpsDistances[bpsHead];
                bpsHead = (bpsHead + 1) % bpsTimes.length;
                bpsCount--;
            }
            int tail = (bpsHead + bpsCount) % bpsTimes.length;
            bpsTimes[tail] = now;
            bpsDistances[tail] = distance;
            bpsDistanceSum += distance;
            bpsCount++;
        }
        while (bpsCount > 0 && now - bpsTimes[bpsHead] > 1000000000L) {
            bpsDistanceSum -= bpsDistances[bpsHead];
            bpsHead = (bpsHead + 1) % bpsTimes.length;
            bpsCount--;
        }
        return Math.max(0d, bpsDistanceSum);
    }

    private void drawBps(int accent) {
        String value = String.format(java.util.Locale.ROOT, "%.1f", blocksPerSecond());
        final FontRenderer font = RuinFonts.ui();
        if ("Reborn".equals(style.getMode())) {
            font.drawStringWithShadow(HudLayout.text(HudLayout.BPS, "BPS") + "  " + value, 4f,
                    8f + font.FONT_HEIGHT * 2f, accent);
            return;
        }
        float panelY = "Classic".equals(style.getMode()) ? 56f : 48f;
        float panelWidth = Math.max(80f, font.getStringWidth(HudLayout.text(HudLayout.BPS, "BPS") + "  " + value) + 18f);
        drawHudPanel(4f, panelY, panelWidth, 19f, accent);
        font.drawStringWithShadow(HudLayout.text(HudLayout.BPS, "BPS"), 12f, panelY + 6f, accent);
        font.drawStringWithShadow(value,
                4f + panelWidth - 9f - font.getStringWidth(value),
                panelY + 6f, 0xFFF4F4F6);
    }

    private final ArrayDeque<Long> leftClicks = new ArrayDeque<Long>();
    private final ArrayDeque<Long> rightClicks = new ArrayDeque<Long>();
    private boolean lastLeft, lastRight;
    private void keyBox(int x, int y, int w, String label, boolean down, int accent) {
        RenderUtils.drawRect(x, y, x + w, y + 18, down ? accent : 0xB3151821);
        RuinFonts.ui().drawStringWithShadow(label,
                x + (w - RuinFonts.ui().getStringWidth(label)) / 2f, y + 5f, 0xFFFFFFFF);
    }
    private void drawKeystrokes(int sw, int sh, int accent) {
        long now = System.currentTimeMillis();
        boolean left = Mouse.isButtonDown(0), right = Mouse.isButtonDown(1);
        if (left && !lastLeft) leftClicks.addLast(now);
        if (right && !lastRight) rightClicks.addLast(now);
        lastLeft = left; lastRight = right;
        while (!leftClicks.isEmpty() && now - leftClicks.peekFirst() > 1000L) leftClicks.removeFirst();
        while (!rightClicks.isEmpty() && now - rightClicks.peekFirst() > 1000L) rightClicks.removeFirst();
        float size = HudLayout.scale(HudLayout.KEYSTROKES);
        HudLayout.Box b = HudLayout.box(HudLayout.KEYSTROKES, 4f, sh - 96f,
                64f * size, 75f * size, sw, sh);
        GL11.glPushMatrix();
        GL11.glTranslatef(b.x, b.y, 0f);
        GL11.glScalef(size, size, 1f);
        keyBox(22, 0, 20, "W", mc.gameSettings.keyBindForward.isKeyDown(), accent);
        keyBox(0, 20, 20, "A", mc.gameSettings.keyBindLeft.isKeyDown(), accent);
        keyBox(22, 20, 20, "S", mc.gameSettings.keyBindBack.isKeyDown(), accent);
        keyBox(44, 20, 20, "D", mc.gameSettings.keyBindRight.isKeyDown(), accent);
        keyBox(0, 40, 31, "L " + leftClicks.size(), left, accent);
        keyBox(33, 40, 31, "R " + rightClicks.size(), right, accent);
        keyBox(0, 60, 64, "SPACE", mc.gameSettings.keyBindJump.isKeyDown(), accent);
        GL11.glPopMatrix();
    }
    @EventImpl
    public void onGameOverlay(RenderEvent.IngameOverlayEvent e) {
        if (mc.thePlayer == null || mc.theWorld == null || !e.isPost()) return;
        if (mc.gameSettings.showDebugInfo) return;
        final ScaledResolution var2 = new ScaledResolution(mc);
        final float scale = getOverlayScale();
        // Use a virtual design space so top, bottom, right and centered anchors
        // remain fixed on screen even when the HUD is scaled down.
        final int var3 = (int)Math.ceil(var2.getScaledWidth() / (double)scale);
        final int var4 = (int)Math.ceil(var2.getScaledHeight() / (double)scale);
        GL11.glPushMatrix();
        try {
            GL11.glScalef(scale, scale, 1f);
        // One shared, font-metric-driven width keeps both left panels aligned.
        final boolean classic = "Classic".equals(style.getMode());
        final boolean exhibition = "Exhibition".equals(style.getMode());
        final int accent = exhibition ? 0xFF25B8E2 : VisualColors.color("HUD");
        if (informationHud.getValue()) {
        final float headerScale = HudLayout.scale(HudLayout.BRAND);
        final HudLayout.Box headerBox = HudLayout.box(HudLayout.BRAND, 4f, 4f,
                150f * headerScale, 44f * headerScale, var3, var4);
        GL11.glPushMatrix();
        GL11.glTranslatef(headerBox.x - 4f * headerScale, headerBox.y - 4f * headerScale, 0f);
        GL11.glScalef(headerScale, headerScale, 1f);
        if (classic) {
        final String time = getTime();
        final String coords = (int) mc.thePlayer.posX + ", "
                + (int) mc.thePlayer.posY + ", " + (int) mc.thePlayer.posZ;
        final float nameWidth = RuinFonts.ui().getStringWidth(HudLayout.text(HudLayout.BRAND, "Ruin"));
        final float timeWidth = RuinFonts.ui().getStringWidth(time);
        final float coordLabelWidth = RuinFonts.ui().getStringWidth(HudLayout.text(HudLayout.COORDS, "XYZ"));
        final float coordValueWidth = RuinFonts.ui().getStringWidth(coords);
        final float panelWidth = Math.max(116f,
                Math.max(nameWidth + timeWidth + 34f,
                        coordLabelWidth + coordValueWidth + 29f));
        final float brandX = 4f;
        final float brandY = 4f;
        final float brandH = 23f;
        final float coordY = brandY + brandH + 4f;
        final float coordH = 21f;
        final float textHeight = RuinFonts.ui().FONT_HEIGHT;
        drawHudPanel(brandX, brandY, panelWidth, brandH, accent);
        RuinFonts.ui().drawStringWithShadow(HudLayout.text(HudLayout.BRAND, "Ruin"), brandX + 9f,
                brandY + (brandH - textHeight) * 0.5f, 0xFFF8F5FF);
        RuinFonts.ui().drawStringWithShadow(time,
                brandX + panelWidth - 9f - timeWidth,
                brandY + (brandH - textHeight) * 0.5f, 0xFFC4B8D5);
        drawHudPanel(brandX, coordY, panelWidth, coordH, accent);
        RuinFonts.ui().drawStringWithShadow(HudLayout.text(HudLayout.COORDS, "XYZ"), brandX + 9f,
                coordY + (coordH - textHeight) * 0.5f, 0xFFAC86D9);
        RuinFonts.ui().drawStringWithShadow(coords,
                brandX + 9f + coordLabelWidth + 8f,
                coordY + (coordH - textHeight) * 0.5f, 0xFFF8F5FF);

        } else if ("Reborn".equals(style.getMode())) {
            drawRebornHeader();
        } else {
            drawModernHeader(accent, exhibition);
        }

        GL11.glPopMatrix();
        }
        if (bpsCounter.getValue()) {
            final float bpsScale = HudLayout.scale(HudLayout.BPS);
            final HudLayout.Box bpsBox = HudLayout.box(HudLayout.BPS, 4f, 48f,
                    84f * bpsScale, 20f * bpsScale, var3, var4);
            GL11.glPushMatrix();
            GL11.glTranslatef(bpsBox.x - 4f * bpsScale, bpsBox.y - 48f * bpsScale, 0f);
            GL11.glScalef(bpsScale, bpsScale, 1f);
            drawBps(accent);
            GL11.glPopMatrix();
        }
        else resetBps();

        // Degree-accurate, centered Fortnite-style compass ribbon.
        if (compass.getValue()) drawCompassStrip(var3, accent);

        if (souls.getValue() && mc.currentScreen == null && !Keyboard.isKeyDown(15)) {
            final String soulText = "Souls  " + this.getSoulColor() + this.getSouls();
            final float soulW = RuinFonts.ui().getStringWidth(soulText) + 23f;
            final float soulX = (var3 - soulW) / 2f;
            final float soulY = var4 / 1.95f - 5f;
            final float soulScale = HudLayout.scale(HudLayout.SOULS);
            final HudLayout.Box soulBox = HudLayout.box(HudLayout.SOULS, soulX, soulY,
                    soulW * soulScale, 20f * soulScale, var3, var4);
            GL11.glPushMatrix();
            GL11.glTranslatef(soulBox.x - soulX * soulScale, soulBox.y - soulY * soulScale, 0f);
            GL11.glScalef(soulScale, soulScale, 1f);
            drawHudPanel(soulX, soulY, soulW, 20f, accent);
            RuinFonts.ui().drawStringWithShadow(soulText, soulX + 11f, soulY + 6f, 0xFFFFFFFF);
            GL11.glPopMatrix();
        }
        if (Speed.notification == true && !noti.hasReached(4500)) {
            drawHudPanel(var3 - 200f, var4 - 145f, 170f, 20f, VisualColors.color("HUD"));
        	RuinFonts.ui().drawStringWithShadow("Speed toggled Due to flagging" ,var3 - 195, var4 - 140, -1 + ColorUtils.getDarkRed());
        } else if (noti.delay(4500)) {
        	Speed.notification = false;
        	noti.reset();
        	
        }
        if (Speed.warning == true && !notiwarn.hasReached(3000)&& Speed.notification == false) {
            drawHudPanel(var3 - 200f, var4 - 145f, 170f, 20f, VisualColors.color("HUD"));
        	RuinFonts.ui().drawStringWithShadow("Warning Speed Flagging" ,var3 - 195, var4 - 140, -1 + ColorUtils.getLightRed());
        } else if (notiwarn.delay(3000)) {
        	Speed.warning = false;
        	notiwarn.reset();
        	
        }
        if (Fly.notification == true && !fnoti.hasReached(4500)) {
            drawHudPanel(var3 - 200f, var4 - 145f, 170f, 20f, VisualColors.color("HUD"));
        	RuinFonts.ui().drawStringWithShadow("Fly toggled Due to flagging" ,var3 - 195, var4 - 140, -1 + ColorUtils.getDarkRed());
        } else if (fnoti.delay(4500)) {
        	Fly.notification = false;
        	fnoti.reset();
        	
        }
        if (Fly.warning == true && !fnotiwarn.hasReached(3000)&& Fly.notification == false) {
            drawHudPanel(var3 - 200f, var4 - 145f, 170f, 20f, VisualColors.color("HUD"));
        	RuinFonts.ui().drawStringWithShadow("Warning Fly Flagging" ,var3 - 195, var4 - 140, -1 + ColorUtils.getLightRed());
        } else if (fnotiwarn.delay(3000)) {
        	Fly.warning = false;
        	fnotiwarn.reset();
        	
        }
       // RuinFonts.ui().drawStringWithShadow("§c§lbps [" + MathUtils.round(Math.hypot(mc.thePlayer.posX - mc.thePlayer.prevPosX, mc.thePlayer.posZ - mc.thePlayer.prevPosZ) * 20, 2) + "§c§l]", 1.0f, var4 - 28f, -1);
        
       
        if (aHUD.getValue()) {
            final float armorScale = HudLayout.scale(HudLayout.ARMOR);
            final float armorY = "Reborn".equals(style.getMode())
                    ? Math.max(54, (int)(var4 * 0.39f)) : 80f;
            final HudLayout.Box armorBox = HudLayout.box(HudLayout.ARMOR, 3f, armorY,
                    100f * armorScale, 80f * armorScale, var3, var4);
            GL11.glPushMatrix();
            GL11.glTranslatef(armorBox.x - 3f * armorScale, armorBox.y - armorY * armorScale, 0f);
            GL11.glScalef(armorScale, armorScale, 1f);
            if ("Reborn".equals(style.getMode())) drawRebornArmor(var4);
            else renderArmor(3, 80, 15);
            GL11.glPopMatrix();
        }
        
        if (aList.getValue()) {
            renderAnimatedArrayList(var3, var4);
        } else {
            animatedArray.clear();
            lastArrayFrameNanos = 0L;
        }
        final float potionScale = HudLayout.scale(HudLayout.POTIONS);
        final float potionX = var3 - 165f, potionY = var4 - 135f;
        final HudLayout.Box potionBox = HudLayout.box(HudLayout.POTIONS, potionX, potionY,
                160f * potionScale, 120f * potionScale, var3, var4);
        GL11.glPushMatrix();
        GL11.glTranslatef(potionBox.x - potionX * potionScale,
                potionBox.y - potionY * potionScale, 0f);
        GL11.glScalef(potionScale, potionScale, 1f);
        if (client.ashido.base.render.ui.cosmic.CosmicExtras.enabled("POTION HUD")) {
            if ("Reborn".equals(style.getMode())) drawRebornPotions(var3, var4);
            else this.drawPotionEffects(var3, var4);
        }
        GL11.glPopMatrix();
        if (keystrokes.getValue()) drawKeystrokes(var3, var4, accent);
        } finally {
            GL11.glPopMatrix();
        }
    }

    /** Scale applied to the custom HUD overlay only (not the vanilla GUI). */
    public static float getOverlayScale() {
        final float value = hudScale.getValue();
        if (Float.isNaN(value) || Float.isInfinite(value)) return 0.90f;
        return Math.max(0.70f, Math.min(1.00f, value));
    }

    /**
     * Physical screen-space Y below which the top-right ArrayList ends.
     * GuiIngame uses this to lower the vanilla scoreboard without splitting
     * the ArrayList. Rows beyond the HUD's bottom cutoff are not reserved.
     */
    public static float getArrayListReservedBottom(final int screenHeight) {
        if (!aList.getValue()) return 0f;
        final BaseModule module = ModuleManager.getMod("HUD");
        if (module == null || !module.isEnabled()) return 0f;
        int entries = 0;
        for (BaseModule mod : ModuleManager.getModules()) {
            if (showInArrayList(mod)) ++entries;
        }
        final float scale = getOverlayScale();
        final FontRenderer ui = RuinFonts.ui();
        final float rowHeight = Math.max(12f, (ui == null ? 9f : ui.FONT_HEIGHT) + 3f);
        final float virtualHeight = screenHeight / scale;
        final int fitRows = Math.max(0,
                (int)Math.floor((virtualHeight - 31f) / rowHeight));
        return Math.min(entries, fitRows) * rowHeight * scale + 2f;
    }

    /**
     * Fixed purple family; only brightness and the lilac/pink tint shift.
     * Phase is offset for each row, so the highlight travels down the list.
     */
    static float arrayColorWave(final long nowMillis, final int rowIndex) {
        if (!arrayWaveColors.getValue()) return 0.40f;
        final double phase = nowMillis / 1000.0 * 2.30 * arrayWaveSpeed.getValue()
                - rowIndex * 0.68;
        return 0.5f + 0.5f * (float)Math.sin(phase);
    }

    static int arrayTextColor(final float wave) {
        return GuiRender.lerp(0xFFB57AFF, 0xFFFFE6FF, wave);
    }

    static int arrayBorderColor(final float wave) {
        return GuiRender.lerp(VisualColors.color("HUD"), 0xFFE49CFF, wave);
    }

    /**
     * Astolfo-inspired single-column ArrayList: a dark stair-step panel,
     * animated staggered purple/lilac wave and smooth slide/rain transitions.
     * Entries fall into position and slide from the right when toggled.
     * Never splits or inserts gaps for the vanilla scoreboard. The scoreboard
     * moves down in GuiIngame when their vertical footprints would overlap.
     */
    private void renderAnimatedArrayList(final int screenWidth, final int screenHeight) {
        final long now = System.nanoTime();
        final long waveTimeMillis = System.currentTimeMillis();
        final float elapsedMs = lastArrayFrameNanos == 0L ? 16f
                : Math.max(1f, Math.min(50f, (now - lastArrayFrameNanos) / 1000000f));
        lastArrayFrameNanos = now;
        final float slideEase = 1f - (float)Math.exp(-elapsedMs / 105f);
        final float positionEase = 1f - (float)Math.exp(-elapsedMs / 115f);
        final float alphaEase = 1f - (float)Math.exp(-elapsedMs / 130f);
        final float rowHeight = Math.max(12f, RuinFonts.ui().FONT_HEIGHT + 3f);
        final float rightAnchor = screenWidth - 1f;
        final float bottomLimit = screenHeight - 31f;

        // Do not break the ArrayList for the scoreboard. GuiIngame instead
        // lowers the vanilla scoreboard when their vertical footprints collide.

        final List<BaseModule> sorted = getSortedModuleArray();
        for (ArrayEntry entry : animatedArray.values()) entry.active = false;

        float nextY = 0f;
        for (int i = 0; i < sorted.size(); i++) {
            final BaseModule module = sorted.get(i);
            if (nextY + rowHeight > bottomLimit) break;
            final String name = String.valueOf(module.getName()) + module.getSuffix();
            final int width = RuinFonts.ui().getStringWidth(name);
            ArrayEntry entry = animatedArray.get(module);
            if (entry == null) {
                entry = new ArrayEntry(name, width, nextY);
                animatedArray.put(module, entry);
            }
            entry.active = true;
            entry.text = name;
            entry.textWidth = width;
            entry.order = i;
            // Skip animating *through* the scoreboard on a world/layout change.
            if (Math.abs(entry.targetY - nextY) > rowHeight * 3f) entry.y = nextY;
            entry.targetY = nextY;
            nextY += rowHeight;
        }

        final List<ArrayEntry> visible = new ArrayList<ArrayEntry>();
        final Iterator<Map.Entry<BaseModule, ArrayEntry>> iterator = animatedArray.entrySet().iterator();
        while (iterator.hasNext()) {
            final ArrayEntry entry = iterator.next().getValue();
            final float exitOffset = entry.textWidth + 16f;
            final float targetOffset = entry.active ? 0f : exitOffset;
            final float targetOpacity = entry.active ? 1f : 0f;
            entry.xOffset += (targetOffset - entry.xOffset) * slideEase;
            entry.y += (entry.targetY - entry.y) * positionEase;
            entry.opacity += (targetOpacity - entry.opacity) * alphaEase;
            if (!entry.active && entry.opacity < 0.02f
                    && Math.abs(entry.xOffset - exitOffset) < 0.5f) {
                iterator.remove();
                continue;
            }
            if (entry.opacity < 0.015f) continue;
            final float right = rightAnchor + entry.xOffset;
            final float left = right - entry.textWidth - 11f;
            final float top = entry.y - 2f;
            final int bgAlpha = Math.min(255, Math.max(0, (int)(entry.opacity * 190f)));
            final int fgAlpha = Math.min(255, Math.max(0, (int)(entry.opacity * 255f)));
            final float wave = arrayColorWave(waveTimeMillis, entry.order);
            final int textColor = arrayTextColor(wave);
            RenderUtils.drawRect(left, top, right, top + rowHeight,
                    (bgAlpha << 24) | 0x0A0711);
            RuinFonts.ui().drawStringWithShadow(entry.text, left + 5f,
                    entry.y, (fgAlpha << 24) | (textColor & 0xFFFFFF));
            visible.add(entry);
        }

        visible.sort(new Comparator<ArrayEntry>() {
            @Override public int compare(ArrayEntry a, ArrayEntry b) {
                return Float.compare(a.y, b.y);
            }
        });
        // Animated purple stepped outline follows each row's measured width.
        for (int i = 0; i < visible.size(); i++) {
            final ArrayEntry row = visible.get(i);
            final float right = rightAnchor + row.xOffset;
            final float left = right - row.textWidth - 11f;
            final float top = row.y - 2f;
            final float bottom = top + rowHeight;
            final int alpha = Math.min(255, Math.max(0, (int)(row.opacity * 225f)));
            final int border = (alpha << 24) | (arrayBorderColor(
                    arrayColorWave(waveTimeMillis, row.order)) & 0xFFFFFF);
            RenderUtils.drawRect(right - 1f, top, right, bottom, border);
            RenderUtils.drawRect(left, top, left + 1f, bottom, border);
            final ArrayEntry prev = i > 0 ? visible.get(i - 1) : null;
            final ArrayEntry next = i + 1 < visible.size() ? visible.get(i + 1) : null;
            final boolean attachedAbove = prev != null
                    && Math.abs(top - (prev.y - 2f + rowHeight)) < 2f;
            final boolean attachedBelow = next != null
                    && Math.abs((next.y - 2f) - bottom) < 2f;
            if (!attachedAbove) {
                RenderUtils.drawRect(left, top, right, top + 1f, border);
            } else {
                final float prevLeft = rightAnchor + prev.xOffset - prev.textWidth - 11f;
                if (Math.abs(prevLeft - left) > 0.5f) {
                    RenderUtils.drawRect(Math.min(prevLeft, left), top,
                            Math.max(prevLeft, left) + 1f, top + 1f, border);
                }
            }
            if (!attachedBelow) {
                RenderUtils.drawRect(left, bottom - 1f, right, bottom, border);
            }
        }
    }

    private void drawPotionEffects(final int screenWidth, final int screenHeight) {
        int offset = 0;
        for (final Object var4 : mc.thePlayer.getActivePotionEffects()) {
            final int posY = 11 * offset;
            final PotionEffect effect = (PotionEffect)var4;
            final Potion potion = Potion.potionTypes[effect.getPotionID()];
            String name = I18n.format(potion.getName(), new Object[0]);
            name = ((effect.getAmplifier() == 1) ? (String.valueOf(String.valueOf(name)) + " II") : ((effect.getAmplifier() == 2) ? (String.valueOf(String.valueOf(name)) + " III") : ((effect.getAmplifier() == 3) ? (String.valueOf(String.valueOf(name)) + " IV") : ((effect.getAmplifier() == 4) ? (String.valueOf(String.valueOf(name)) + " V") : ((effect.getAmplifier() == 5) ? (String.valueOf(String.valueOf(name)) + " VI") : ((effect.getAmplifier() == 6) ? (String.valueOf(String.valueOf(name)) + " VII") : ((effect.getAmplifier() == 7) ? (String.valueOf(String.valueOf(name)) + " VIII") : ((effect.getAmplifier() == 8) ? (String.valueOf(String.valueOf(name)) + " IX") : ((effect.getAmplifier() == 9) ? (String.valueOf(String.valueOf(name)) + " X") : ((effect.getAmplifier() > 10) ? (String.valueOf(String.valueOf(name)) + " X+") : (String.valueOf(String.valueOf(name)) + " I")))))))))));
            name = String.valueOf(String.valueOf(name)) + " §1(§b" + potion.getDurationString(effect) + "§1)";
            int color = Integer.MIN_VALUE;
            String effectName = effect.getEffectName().substring(6, effect.getEffectName().length() - 1);
            switch (effectName) {
            case "wither":
                color = -16777246;
                break;
            case "weakness":
                color = -1;
            	break;
            case "waterBreathing":
                color = -16758065;
                break;
            case "saturation":
                color = -11159217;
                break;
            case "resistance":
                color = -5655199;
                break;
            case "regeneration":
                color = -1145130;
                break;
            case "poison":
                color = -14553374;
                break;
            case "nightVision":
                color = -6735204;
                break;
            case "moveSpeed":
                color = -1;
                break;
            case "moveSlowdown":
                color = -16751493;
                break;
            case "jump":
                color = -5375161;
                break;
            case "invisibility":
                color = -9405272;
                break;
            case "hunger":
                color = -16754448;
                break;
            case "heal":
                color = -65556;
                break;
            case "harm":
                color = -3735043;
                break;
            case "fireResistance":
                color = -29656;
                break;
            case "healthBoost":
                color = -40151;
                break;
            case "digSpeed":
                color = -989556;
                break;
            case "digSlowdown":
                color = -5655199;
                break;
            case "damageBoost":
                color = -7665712;
                break;
            case "confusion":
                color = -5195482;
                break;
            case "blindness":
                color = -8355712;
                break;
            case "absorption":
            	color = -23256;
            	break;
            }
            final String display = name;
            final int textWidth = RuinFonts.ui().getStringWidth(display);
            final float rowW = textWidth + 19f;
            final float x = screenWidth - rowW - 5f;
            final float y = screenHeight - 20f - offset * 21f;
            drawHudPanel(x, y, rowW, 18f, VisualColors.color("HUD"));
            RuinFonts.ui().drawStringWithShadow(display, x + 9f, y + 5f,
                    client.ashido.base.render.ui.cosmic.CosmicExtras.enabled("POTION COLORS")
                            ? (0xFF000000 | potion.getLiquidColor())
                            : (color == Integer.MIN_VALUE ? 0xFFF4EFFF : color));
            ++offset;
        }
    }

    
    private static List<BaseModule> getSortedModuleArray() {
        final List<BaseModule> list = new ArrayList<>();
        for (final BaseModule mod : ModuleManager.getModules()) {
            if (showInArrayList(mod)) {
                list.add(mod);
            }
        }
        list.sort(new Comparator() {
            public int compare(final BaseModule m1, final BaseModule m2) {
                final String s1 = String.valueOf(m1.getName()) + m1.getSuffix();
                final String s2 = String.valueOf(m2.getName()) + m2.getSuffix();
                final int cmp = RuinFonts.ui().getStringWidth(s2) - RuinFonts.ui().getStringWidth(s1);
                return (cmp != 0) ? cmp : s1.compareTo(s2);
            }
            
            @Override
            public int compare(final Object o1, final Object o2) {
                final BaseModule m1 = (BaseModule)o1;
                final BaseModule m2 = (BaseModule)o2;
                final String s1 = String.valueOf(String.valueOf(new StringBuilder(String.valueOf(m1.getName())).append(m1.getSuffix()).toString())) + ((m1.getName() == null) ? "" : (String.valueOf(m1.getName()) + m1.getSuffix()));
                final String s2 = String.valueOf(String.valueOf(new StringBuilder(String.valueOf(m2.getName())).append(m2.getSuffix()).toString())) + ((m2.getName() == null) ? "" : (String.valueOf(m2.getName()) + m2.getSuffix()));
                final int cmp = RuinFonts.ui().getStringWidth(s2) - RuinFonts.ui().getStringWidth(s1);
                return (cmp != 0) ? cmp : s2.compareTo(s1);
            }
        });
        return list;
    }
    private static boolean showInArrayList(final BaseModule mod) {
        return mod.isEnabled() && mod.isVisible()
                && (mod.getType() != BaseModule.Type.COSMIC || mod instanceof VoiceChat);
    }

    private void renderArmor(int startX, int startY, int spacing) {
        new ScaledResolution(this.mc);
        ItemStack helmet = this.mc.thePlayer.inventory.armorItemInSlot(3);
        ItemStack chest = this.mc.thePlayer.inventory.armorItemInSlot(2);
        ItemStack legs = this.mc.thePlayer.inventory.armorItemInSlot(1);
        ItemStack boots = this.mc.thePlayer.inventory.armorItemInSlot(0);
        ItemStack currentItem = this.mc.thePlayer.inventory.getCurrentItem();
        int offset = 0;
        String s;
        int max;
        int current;
        double onePercent;
        double var10000;
        if (helmet != null) {
            this.getDurColor(helmet);
            mc.getRenderItem().renderItemIntoGUI(helmet, startX, startY);
            if (helmet.getItem().isDamageable()) {
                max = helmet.getMaxDamage();
                current = helmet.getMaxDamage() - helmet.getItemDamage();
                onePercent = (double)(max / 100);
                var10000 = onePercent * (double)current;
                if ((double)current < onePercent * 20.0D) {
                    fix = " §7< §fFIX";
                } else {
                    fix = "";
                }

                s = String.valueOf(helmet.getMaxDamage() - helmet.getItemDamage());
                if (helmet.getMaxDamage() - helmet.getItemDamage() < 100 && helmet.getMaxDamage() - helmet.getItemDamage() > 10) {
                    offset = 6;
                } else if (helmet.getMaxDamage() - helmet.getItemDamage() < 10) {
                    offset = 12;
                } else if (helmet.getMaxDamage() - helmet.getItemDamage() > 99) {
                    offset = 0;
                }

                RuinFonts.ui().drawStringWithShadow(s + fix, (float)(startX + RuinFonts.ui().getStringWidth(s) + offset), (float)(startY + 5), duraColor);
            }

            startY += spacing;
        }

        if (chest != null && chest.getItem().isDamageable()) {
            this.getDurColor(chest);
            mc.getRenderItem().renderItemIntoGUI(chest, startX, startY);
            max = chest.getMaxDamage();
            current = chest.getMaxDamage() - chest.getItemDamage();
            onePercent = (double)(max / 100);
            var10000 = onePercent * (double)current;
            if ((double)current < onePercent * 20.0D) {
                fix = " §7< §fFIX";
            } else {
                fix = "";
            }

            s = String.valueOf(chest.getMaxDamage() - chest.getItemDamage()).toString();
            if (chest.getMaxDamage() - chest.getItemDamage() < 100 && chest.getMaxDamage() - chest.getItemDamage() > 10) {
                offset = 6;
            } else if (chest.getMaxDamage() - chest.getItemDamage() < 10) {
                offset = 12;
            } else if (chest.getMaxDamage() - chest.getItemDamage() > 99) {
                offset = 0;
            }

            RuinFonts.ui().drawStringWithShadow(s + fix, (float)(startX + RuinFonts.ui().getStringWidth(s) + offset), (float)(startY + 5), duraColor);
            startY += spacing;
        }

        if (legs != null && legs.getItem().isDamageable()) {
            getDurColor(legs);
            mc.getRenderItem().renderItemIntoGUI(legs, startX, startY);
            max = legs.getMaxDamage();
            current = legs.getMaxDamage() - legs.getItemDamage();
            onePercent = (double)(max / 100);
            var10000 = onePercent * (double)current;
            if ((double)current < onePercent * 20.0D) {
                fix = " §7< §fFIX";
            } else {
                fix = "";
            }

            s = String.valueOf(legs.getMaxDamage() - legs.getItemDamage()).toString();
            if (legs.getMaxDamage() - legs.getItemDamage() < 100 && legs.getMaxDamage() - legs.getItemDamage() > 10) {
                offset = 6;
            } else if (legs.getMaxDamage() - legs.getItemDamage() < 10) {
                offset = 12;
            } else if (legs.getMaxDamage() - legs.getItemDamage() > 99) {
                offset = 0;
            }

            RuinFonts.ui().drawStringWithShadow(s + fix, (float)(startX + RuinFonts.ui().getStringWidth(s) + offset), (float)(startY + 5), duraColor);
            startY += spacing;
        }

        if (boots != null && boots.getItem().isDamageable()) {
            getDurColor(boots);
            mc.getRenderItem().renderItemIntoGUI(boots, startX, startY);
            max = boots.getMaxDamage();
            current = boots.getMaxDamage() - boots.getItemDamage();
            onePercent = (double)(max / 100);
            var10000 = onePercent * (double)current;
            if ((double)current < onePercent * 20.0D) {
                fix = " §7< §fFIX";
            } else {
                fix = "";
            }

            s = String.valueOf(boots.getMaxDamage() - boots.getItemDamage()).toString();
            if (boots.getMaxDamage() - boots.getItemDamage() < 100 && boots.getMaxDamage() - boots.getItemDamage() > 10) {
                offset = 6;
            } else if (boots.getMaxDamage() - boots.getItemDamage() < 10) {
                offset = 12;
            } else if (boots.getMaxDamage() - boots.getItemDamage() > 99) {
                offset = 0;
            }

            RuinFonts.ui().drawStringWithShadow(s + fix, (float)(startX + RuinFonts.ui().getStringWidth(s) + offset), (float)(startY + 5), duraColor);
            startY += spacing;
        }

        if (currentItem != null) {
            getDurColor(currentItem);
            mc.getRenderItem().renderItemIntoGUI(currentItem, startX, startY);
            if (currentItem.getItem().isDamageable()) {
                s = String.valueOf(currentItem.getMaxDamage() - currentItem.getItemDamage()).toString();
                if (currentItem.getMaxDamage() - currentItem.getItemDamage() < 1000 && currentItem.getMaxDamage() - currentItem.getItemDamage() < 100 && currentItem.getMaxDamage() - currentItem.getItemDamage() > 10) {
                    offset = 6;
                } else if (currentItem.getMaxDamage() - currentItem.getItemDamage() < 10) {
                    offset = 12;
                } else if (currentItem.getMaxDamage() - currentItem.getItemDamage() > 999) {
                    offset = -6;
                } else if (currentItem.getMaxDamage() - currentItem.getItemDamage() > 99) {
                    offset = 0;
                }

                RuinFonts.ui().drawStringWithShadow(s, (float)(startX + RuinFonts.ui().getStringWidth(s) + offset), (float)(startY + 5), duraColor);
            }
        }

    }
    private void getDurColor(ItemStack helmet) {
        int max = helmet.getMaxDamage();
        int current = helmet.getMaxDamage() - helmet.getItemDamage();
        double onePercent = (double)(max / 100);
        double var10000 = onePercent * (double)current;
        if ((double)current > onePercent * 95.0D) {
            duraColor = (new Color(0, 219, 51)).getRGB();
        }

        if ((double)current > onePercent * 80.0D && (double)current < onePercent * 95.0D) {
            duraColor = (new Color(0, 255, 106)).getRGB();
        }

        if ((double)current < onePercent * 80.0D && (double)current >= onePercent * 65.0D) {
            duraColor = (new Color(203, 244, 66)).getRGB();
        }

        if ((double)current < onePercent * 65.0D && (double)current >= onePercent * 45.0D) {
            duraColor = (new Color(244, 217, 66)).getRGB();
        }

        if ((double)current < onePercent * 45.0D && (double)current >= onePercent * 25.0D) {
            duraColor = (new Color(244, 176, 66)).getRGB();
        }

        if ((double)current < onePercent * 25.0D && (double)current >= onePercent * 15.0D) {
            duraColor = (new Color(244, 64, 11)).getRGB();
        }

        if ((double)current < onePercent * 15.0D && (double)current >= onePercent * 1.0D) {
            duraColor = (new Color(160, 21, 0)).getRGB();
        }

    }
    private boolean isStackSoulGem(ItemStack stack) {
        if (stack == null) {
            return false;
        } else if (Item.getItemById(388) == stack.getItem()) {
            if (!stack.hasDisplayName()) {
                return false;
            } else {
                return stack.getDisplayName().contains("Soul Gem [");
            }
        } else {
            return false;
        }
    }

    private int getSouls() {
        int i2 = 0;
        ItemStack[] var5;
        int var4 = (var5 = this.mc.thePlayer.inventory.mainInventory).length;

        for(int var3 = 0; var3 < var4; ++var3) {
            ItemStack i = var5[var3];
            if (i != null && this.isStackSoulGem(i)) {
                String ree = i.getDisplayName().replace("Soul Gem [", "");
                ree = ree.replace("]", "").replace("§1", "").replace("§2", "").replace("§3", "").replace("§4", "").replace("§5", "").replace("§6", "").replace("§7", "").replace("§8", "").replace("§9", "").replace("§a", "").replace("§b", "").replace("§c", "").replace("§d", "").replace("§e", "").replace("§f", "");
                ree = ree.replace("§n", "");
                ree = ree.replace("§k", "");
                ree = ree.replace("§o", "");
                ree = ree.replace("§m", "");
                ree = ree.replace("§l", "");
                i2 = Integer.parseInt(ree);
            }
        }

        return i2;
    }

    private String getSoulColor() {
        if (this.getSouls() < 100) {
            return "§f";
        } else if (this.getSouls() < 500 && this.getSouls() >= 100) {
            return "§a";
        } else if (this.getSouls() < 1000 && this.getSouls() >= 500) {
            return "§b";
        } else {
            return this.getSouls() >= 1000 ? "§6§l" : "§f";
        }
    }

    public static Color fade(long offset, float fade) {
        float hue = (float) (System.nanoTime() + offset) / 1.0E10F % 1.0F;
        long color = Long.parseLong(Integer.toHexString(Integer.valueOf(Color.HSBtoRGB(hue, 1.0F, 1.0F)).intValue()),
                16);
        Color c = new Color((int) color);
        return new Color(c.getRed() / 255.0F * fade, c.getGreen() / 255.0F * fade, c.getBlue() / 255.0F * fade,
                c.getAlpha() / 155.0F);
    }

    public static int getRainbow(int speed, int offset) {
        float hue = (float) ((System.currentTimeMillis() * 1 + offset / 2) % speed * 2);
        hue /= speed;
        return Color.getHSBColor(hue, 1.0F, 1.0F).getRGB();
    }
}
