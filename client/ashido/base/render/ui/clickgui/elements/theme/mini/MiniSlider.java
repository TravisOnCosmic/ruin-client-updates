package client.ashido.base.render.ui.clickgui.elements.theme.mini;

import org.lwjgl.input.Mouse;

import client.ashido.base.render.ui.clickgui.elements.theme.ElementButton;
import client.ashido.base.render.ui.clickgui.util.Animation;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.render.ui.clickgui.util.Theme;
import client.ashido.base.value.types.SliderValue;

public class MiniSlider extends MiniElement {
    public final SliderValue value;
    private boolean dragging;
    private final Animation fillAnim = new Animation(-1f);
    private final Animation hoverAnim = new Animation(0f);

    public MiniSlider(final SliderValue value, final ElementButton parent) {
        super(parent, 16f);
        this.value = value;
    }

    @Override
    public void draw(final int mouseX, final int mouseY) {
        if (!Mouse.isButtonDown(0)) dragging = false;
        if (dragging) applyMouse(mouseX);

        final float min = value.getMinimum();
        final float max = value.getMaximum();
        final float range = max - min;
        float fraction = range > 0f ? (value.getValue() - min) / range : 0f;
        fraction = Math.max(0f, Math.min(1f, fraction));
        if (fillAnim.get() < 0f) fillAnim.set(fraction);
        final float f = Math.max(0f, Math.min(1f, fillAnim.update(fraction, 24f)));
        final boolean over = GuiRender.hovering(mouseX, mouseY, x, y, width, getHeight());
        final float hover = hoverAnim.update(over || dragging ? 1f : 0f, 14f);
        final float h = getHeight();

        GuiRender.pill(x, y, width, h,
                GuiRender.lerp(Theme.TRACK, Theme.PILL_HOVER_A, hover),
                GuiRender.lerp(Theme.TRACK, Theme.PILL_HOVER_B, hover));

        // A separate rounded rectangle is used for the fill. Unlike polygon clipping,
        // this works for every width, including very small values and full-width values.
        final float fillWidth = width * f;
        if (fillWidth > 0.05f) {
            final float radius = Math.min(h / 2f, fillWidth / 2f);
            GuiRender.roundedRect(x, y, fillWidth, h, radius, Theme.ACCENT_A, Theme.ACCENT_B);
        }
        GuiRender.roundedOutline(x, y, width, h, h / 2f, 1f,
                GuiRender.withAlpha(Theme.ACCENT_A, (int)(100f + 100f * hover)));
        GuiRender.textScaled(value.getName() + ": " + value.getValue(), x + 7f,
                y + h / 2f - 2.8f, Theme.TEXT_ON, 0.9f);
    }

    private void applyMouse(final int mouseX) {
        if (width <= 0f) return;
        final float min = value.getMinimum();
        final float max = value.getMaximum();
        final float increment = value.getIncrement();
        float percent = (mouseX - x) / width;
        percent = Math.max(0f, Math.min(1f, percent));
        float next = min + (max - min) * percent;
        if (increment > 0f) next = min + Math.round((next - min) / increment) * increment;
        value.setValue(Math.max(min, Math.min(max, next)));
    }

    @Override
    public void mouseClicked(final int mouseX, final int mouseY, final int button) {
        if (button == 0 && GuiRender.within(mouseX, mouseY, x, y, width, getHeight())) {
            dragging = true;
            applyMouse(mouseX);
        }
    }
}
