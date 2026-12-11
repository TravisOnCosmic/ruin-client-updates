package client.ashido.base.render.ui.clickgui.elements.theme.mini;

import client.ashido.base.render.ui.clickgui.elements.theme.ElementButton;
import client.ashido.base.render.ui.clickgui.util.Animation;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.render.ui.clickgui.util.Theme;
import client.ashido.base.value.types.OptionValue;

public class MiniToggle extends MiniElement {
    public final OptionValue value;
    private final Animation toggleAnim;
    private final Animation hoverAnim = new Animation(0f);

    public MiniToggle(final OptionValue value, final ElementButton parent) {
        super(parent, 16f);
        this.value = value;
        this.toggleAnim = new Animation(value.getValue() ? 1f : 0f);
    }

    public static void drawSwitch(final float x, final float y, final float w, final float h,
            final float progress, final float hover) {
        final float t = Math.max(0f, Math.min(1f, progress));
        final float r = h / 2f;
        // Draw the track, then a solid purple body when enabled.
        GuiRender.pill(x, y, w, h,
                GuiRender.lerp(Theme.SWITCH_OFF, Theme.PILL_HOVER_A, hover),
                GuiRender.lerp(Theme.SWITCH_OFF, Theme.PILL_HOVER_B, hover));
        if (t > 0.001f) {
            GuiRender.pill(x, y, w, h, GuiRender.withAlpha(Theme.ACCENT_A, 255),
                    GuiRender.withAlpha(Theme.ACCENT_B, 255));
        }
        // The white thumb is always drawn last so it cannot be covered by the track.
        final float d = h - 4f;
        final float left = x + 2f;
        final float right = x + w - d - 2f;
        final float knobX = left + (right - left) * t;
        GuiRender.circle(knobX + d / 2f, y + h / 2f, d / 2f, GuiRender.rgb(255, 255, 255));
        GuiRender.roundedOutline(x, y, w, h, r, 1f,
                GuiRender.withAlpha(Theme.ACCENT_A, (int)(100f + 155f * t)));
    }

    @Override
    public void draw(final int mouseX, final int mouseY) {
        final boolean hover = GuiRender.hovering(mouseX, mouseY, x, y, width, getHeight());
        final float t = toggleAnim.update(value.getValue() ? 1f : 0f, 18f);
        final float h = hoverAnim.update(hover ? 1f : 0f, 14f);
        GuiRender.textScaled(value.getName(), x + 2f, y + getHeight() / 2f - 2.8f,
                GuiRender.lerp(Theme.TEXT_OFF, Theme.TEXT_ON, Math.max(t, h)), 0.9f);
        final float sw = 28f, sh = 13f;
        drawSwitch(x + width - sw - 1f, y + (getHeight() - sh) / 2f, sw, sh, t, h);
    }

    @Override
    public void mouseClicked(final int mouseX, final int mouseY, final int button) {
        if (button == 0 && GuiRender.within(mouseX, mouseY, x, y, width, getHeight())) {
            value.setValue(!value.getValue());
        }
    }
}
