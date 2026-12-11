package client.ashido.base.render.ui.clickgui.elements.theme.mini;

import org.lwjgl.input.Keyboard;

import client.ashido.base.module.BaseModule;
import client.ashido.base.render.ui.clickgui.elements.theme.ElementButton;
import client.ashido.base.render.ui.clickgui.util.Animation;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.render.ui.clickgui.util.Theme;

public class MiniBind extends MiniElement {
	public final BaseModule module;
	public boolean waitingForInput;
	private final Animation hoverAnim = new Animation(0f);

	public MiniBind(final ElementButton parent) {
		super(parent, 14f);
		this.module = parent.mod;
	}

	@Override
	public void draw(final int mouseX, final int mouseY) {
		final String bind = module.getBind().isEmpty() ? "NONE" : module.getBind();
		final boolean hover = GuiRender.hovering(mouseX, mouseY, x, y, width, getHeight());
		final float h = hoverAnim.update(hover || waitingForInput ? 1f : 0f, 14f);

		GuiRender.pill(x, y, width, getHeight(), GuiRender.lerp(Theme.PILL_OFF_A, Theme.PILL_HOVER_A, h),
				GuiRender.lerp(Theme.PILL_OFF_B, Theme.PILL_HOVER_B, h));
		if (h > 0.01f) {
			GuiRender.roundedOutline(x, y, width, getHeight(), getHeight() / 2f, 1f,
					GuiRender.withAlpha(Theme.ACCENT_A, (int) ((waitingForInput ? 230 : 150) * h)));
		}
		GuiRender.textScaledCentered("Bind: " + (waitingForInput ? "..." : bind), x + width / 2f,
				y + getHeight() / 2f - 2.8f, GuiRender.lerp(Theme.TEXT_OFF, Theme.TEXT_ON, h), 0.9f);
	}

	@Override
	public void mouseClicked(final int mouseX, final int mouseY, final int button) {
		if (button == 0 && GuiRender.within(mouseX, mouseY, x, y, width, getHeight())) {
			waitingForInput = true;
		}
	}

	private static boolean isFunctionKey(final int keyCode) {
		return (keyCode >= Keyboard.KEY_F1 && keyCode <= Keyboard.KEY_F10) || keyCode == Keyboard.KEY_F11
				|| keyCode == Keyboard.KEY_F12;
	}

	@Override
	public void keyTyped(final char typedChar, final int keyCode) {
		if (!waitingForInput) {
			return;
		}
		if (keyCode == Keyboard.KEY_ESCAPE) {
			module.setBind("");
			waitingForInput = false;
		} else if (!isFunctionKey(keyCode)) {
			module.setBind(Keyboard.getKeyName(keyCode));
			waitingForInput = false;
		}
	}
}
