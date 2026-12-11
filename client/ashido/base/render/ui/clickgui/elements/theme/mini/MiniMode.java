package client.ashido.base.render.ui.clickgui.elements.theme.mini;

import client.ashido.base.render.ui.clickgui.elements.theme.ElementButton;
import client.ashido.base.render.ui.clickgui.util.Animation;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.render.ui.clickgui.util.Theme;
import client.ashido.base.value.types.ModeValue;

public class MiniMode extends MiniElement {
	public final ModeValue value;
	private final Animation hoverAnim = new Animation(0f);

	public MiniMode(final ModeValue value, final ElementButton parent) {
		super(parent, 14f);
		this.value = value;
	}

	@Override
	public void draw(final int mouseX, final int mouseY) {
		final boolean hover = GuiRender.hovering(mouseX, mouseY, x, y, width, getHeight());
		final float h = hoverAnim.update(hover ? 1f : 0f, 14f);

		GuiRender.pill(x, y, width, getHeight(), GuiRender.lerp(Theme.PILL_OFF_A, Theme.PILL_HOVER_A, h),
				GuiRender.lerp(Theme.PILL_OFF_B, Theme.PILL_HOVER_B, h));
		if (h > 0.01f) {
			GuiRender.roundedOutline(x, y, width, getHeight(), getHeight() / 2f, 1f,
					GuiRender.withAlpha(Theme.ACCENT_A, (int) (150 * h)));
		}
		if (value.getMode() != null) {
			final float scale = 0.9f;
			GuiRender.textScaledCentered("Mode: " + value.getMode(), x + width / 2f, y + getHeight() / 2f - 2.8f,
					GuiRender.lerp(Theme.TEXT_OFF, Theme.TEXT_ON, h), scale);
		}
	}

	@Override
	public void mouseClicked(final int mouseX, final int mouseY, final int button) {
		if (button == 0 && GuiRender.within(mouseX, mouseY, x, y, width, getHeight())) {
			value.next();
		}
	}
}
