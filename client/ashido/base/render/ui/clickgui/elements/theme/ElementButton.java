package client.ashido.base.render.ui.clickgui.elements.theme;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.input.Keyboard;

import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.KeyboardUtils;
import client.ashido.base.render.ui.clickgui.elements.theme.mini.MiniElement;
import client.ashido.base.render.ui.clickgui.elements.theme.mini.MiniMode;
import client.ashido.base.render.ui.clickgui.elements.theme.mini.MiniSlider;
import client.ashido.base.render.ui.clickgui.elements.theme.mini.MiniToggle;
import client.ashido.base.render.ui.clickgui.util.Animation;
import client.ashido.base.render.ui.clickgui.util.GuiRender;
import client.ashido.base.render.ui.clickgui.util.Theme;
import client.ashido.base.value.BaseValue;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;

/**
 * One module as an oval button. Left click toggles, right click expands the
 * settings (animated). Position is given every frame by the ClickGui.
 */
public class ElementButton {
	public static final float BASE_HEIGHT = 20f;
	private static final float MINI_GAP = 3f;
	private static final float PAD = 5f;
	private static final float SWITCH_W = 28f;
	private static final float SWITCH_H = 13f;

	public final BaseModule mod;
	private final List<MiniElement> minis = new ArrayList<MiniElement>();
	private boolean expanded;
	private float x;
	private float y;
	private float width;

	private final Animation enableAnim;
	private final Animation hoverAnim = new Animation(0f);
	private final Animation expandAnim = new Animation(0f);
	private final Animation pressAnim = new Animation(0f);

	public ElementButton(final BaseModule mod) {
		this.mod = mod;
		this.enableAnim = new Animation(mod.isEnabled() ? 1f : 0f);
		for (final BaseValue property : mod.getValues()) {
			if (property instanceof SliderValue) {
				minis.add(new MiniSlider((SliderValue) property, this));
			} else if (property instanceof ModeValue) {
				minis.add(new MiniMode((ModeValue) property, this));
			} else if (property instanceof OptionValue) {
				minis.add(new MiniToggle((OptionValue) property, this));
			}
		}

	}

	public List<MiniElement> getMinis() {
		return minis;
	}

	private float containerHeight() {
		float h = PAD * 2f - MINI_GAP;
		for (final MiniElement mini : minis) {
			h += mini.getHeight() + MINI_GAP;
		}
		return h;
	}

	/** Current animated height of this module block (pill + visible settings). */
	public float getHeight() {
		return BASE_HEIGHT + (2f + containerHeight()) * expandAnim.get();
	}

    private boolean waitingForBind;

    public boolean isWaitingForBind() {
        return waitingForBind;
    }

    public void cancelBind() { waitingForBind = false; }

    public boolean bindMouseButton(int button) {
        if (!waitingForBind) return false;
        String name = KeyboardUtils.mouseButtonName(button);
        if (name == null) return false;
        mod.setBind(name);
        waitingForBind = false;
        return true;
    }


	public void setExpanded(final boolean expanded) {
		this.expanded = expanded;

	}

	public void draw(final float x, final float y, final float width, final int mouseX, final int mouseY) {
		this.x = x;
		this.y = y;
		this.width = width;

		final boolean hover = GuiRender.hovering(mouseX, mouseY, x, y, width, BASE_HEIGHT);
		final float en = enableAnim.update(mod.isEnabled() ? 1f : 0f, 12f);
		final float hv = hoverAnim.update(hover ? 1f : 0f, 14f);
		final float ex = expandAnim.update(expanded ? 1f : 0f, 12f);

        // A discreet module card, not another giant switch: the actual switch
        // remains on the right, with a separate settings expander on the left.
        final float pulse = pressAnim.update(0f, 10f);
        final float px = x;
        final float py = y;
        final float pw = width;
        final float ph = BASE_HEIGHT;
        final int cardA = GuiRender.lerp(Theme.PILL_OFF_A, Theme.PILL_HOVER_A, hv);
        final int cardB = GuiRender.lerp(Theme.PILL_OFF_B, Theme.PILL_HOVER_B, hv);
        GuiRender.roundedRect(px, py, pw, ph, 5f,
                GuiRender.lerp(cardA, GuiRender.lerp(Theme.PILL_OFF_A, Theme.ACCENT_A, .22f), en * 0.75f),
                GuiRender.lerp(cardB, GuiRender.lerp(Theme.PILL_OFF_B, Theme.ACCENT_B, .22f), en * 0.75f));
        if (en > 0.01f) {
            GuiRender.roundedRect(px, py + 4f, 2f, ph - 8f, 1f,
                    GuiRender.withAlpha(Theme.ACCENT_B, (int)(235f * en)));
            GuiRender.roundedOutline(px, py, pw, ph, 5f, 1f,
                    GuiRender.withAlpha(Theme.ACCENT_A, (int)((65f + pulse * 95f) * en)));
        }

        final float cx = x + 11f;
        final float cy = y + BASE_HEIGHT / 2f;
        final boolean overExpand = GuiRender.hovering(mouseX, mouseY,
                x + 4f, y + 3f, 14f, 14f);
        GuiRender.roundedRect(cx - 6f, cy - 6f, 12f, 12f, 3f,
                GuiRender.withAlpha(Theme.ACCENT_A, overExpand ? 82 : 38));
        GuiRender.textCentered(ex > 0.5f ? "-" : "+", cx, cy - 3f, Theme.TEXT_ON);

        GuiRender.textScaled(mod.getName(), x + 25f, y + BASE_HEIGHT / 2f - 3f,
                GuiRender.lerp(Theme.TEXT_OFF, Theme.TEXT_ON, Math.max(en, hv * 0.85f)), 0.92f);

        MiniToggle.drawSwitch(x + width - SWITCH_W - 7f,
                y + (BASE_HEIGHT - SWITCH_H) / 2f, SWITCH_W, SWITCH_H, en, hv);

		// settings
		if (ex > 0.005f) {
			final float ch = containerHeight();
			final float sy = y + BASE_HEIGHT + 2f;
			final float prevAlpha = GuiRender.alpha;
			GuiRender.pushScissor(x - 2f, y + BASE_HEIGHT, width + 4f, (2f + ch) * ex);
			GuiRender.alpha = prevAlpha * ex;
			GuiRender.roundedRect(x + 2f, sy, width - 4f, ch, 9f, Theme.PANEL_A, Theme.PANEL_B);
			float my = sy + PAD;
			for (final MiniElement mini : minis) {
				mini.setBounds(x + 2f + PAD, my, width - 4f - PAD * 2f);
				mini.draw(mouseX, mouseY);
				my += mini.getHeight() + MINI_GAP;
			}
			GuiRender.alpha = prevAlpha;
			GuiRender.popScissor();
		}
	}

	public void mouseClicked(final int mouseX, final int mouseY, final int button) {
		if (GuiRender.within(mouseX, mouseY, x, y, width, BASE_HEIGHT)) {
			if (button == 0 && GuiRender.within(mouseX, mouseY, x + 4f, y + 3f, 14f, 14f)) {
				setExpanded(!expanded);
			} else if (button == 0) {
				pressAnim.set(1f);
				mod.toggle();
            } else if (button == 1) {
                setExpanded(!expanded);
            } else if (button == 2) {
                waitingForBind = true;
            }
            return;
		}
		if (expanded) {
			// Rebuild the setting hitboxes here as well as during draw. This avoids
			// stale/zero bounds when a click arrives between GUI render frames.
			final float settingsY = y + BASE_HEIGHT + 2f + PAD;
			final float miniX = x + 2f + PAD;
			final float miniWidth = width - 4f - PAD * 2f;
			float miniY = settingsY;
			for (final MiniElement mini : minis) {
				mini.setBounds(miniX, miniY, miniWidth);
				mini.mouseClicked(mouseX, mouseY, button);
				miniY += mini.getHeight() + MINI_GAP;
			}
		}
	}

    public void keyTyped(final char typedChar, final int keyCode) {
        if (waitingForBind) {
            if (keyCode == Keyboard.KEY_BACK || keyCode == Keyboard.KEY_DELETE) {
                mod.setBind("");
            } else if (keyCode != Keyboard.KEY_ESCAPE && keyCode != Keyboard.KEY_NONE) {
                final String key = Keyboard.getKeyName(keyCode);
                if (key != null) mod.setBind(key);
            }
            waitingForBind = false;
            return;
        }
        for (final MiniElement mini : minis) mini.keyTyped(typedChar, keyCode);
    }

    // Compact card layout: the settings are visible by default, as in the reference.
    // Right-clicking the card title collapses that particular module.
    private boolean compactCollapsed;
    private float panelX;
    private float panelY;
    private float panelWidth;
    private static final float PANEL_TITLE_HEIGHT = 23f;
    private static final float PANEL_GAP = 2f;

    public float getPanelHeight() {
        float h = PANEL_TITLE_HEIGHT + 4f;
        if (!compactCollapsed) {
            for (final MiniElement mini : minis) h += mini.getHeight() + PANEL_GAP;
            h += 3f;
        }
        return h;
    }

    public void setPanelPosition(final float x, final float y, final float w) {
        panelX = x;
        panelY = y;
        panelWidth = w;
    }

    public void drawPanel(final float x, final float y, final float w,
            final int mouseX, final int mouseY) {
        setPanelPosition(x, y, w);
        final float h = getPanelHeight();
        final boolean hover = GuiRender.hovering(mouseX, mouseY, x, y, w, PANEL_TITLE_HEIGHT);
        final float on = enableAnim.update(mod.isEnabled() ? 1f : 0f, 15f);
        final float hv = hoverAnim.update(hover ? 1f : 0f, 14f);

        GuiRender.roundedRect(x, y, w, h, 3f,
                GuiRender.rgb(13, 12, 19), GuiRender.rgb(17, 14, 24));
        GuiRender.roundedOutline(x, y, w, h, 3f, 1f,
                GuiRender.lerp(GuiRender.rgb(50, 43, 64), Theme.ACCENT_A, on * .6f + hv * .2f));
        GuiRender.roundedRect(x + 1f, y + 1f, w - 2f, PANEL_TITLE_HEIGHT - 1f, 2f,
                GuiRender.rgb(23, 20, 32), GuiRender.rgb(20, 17, 29));
        if (on > .02f) {
            GuiRender.roundedRect(x + 2f, y + 5f, 2f, PANEL_TITLE_HEIGHT - 10f,
                    1f, GuiRender.withAlpha(Theme.ACCENT_B, (int)(on * 255f)));
        }
        GuiRender.textScaled(mod.getName(), x + 8f, y + 8f,
                GuiRender.lerp(Theme.TEXT_OFF, Theme.TEXT_ON, Math.max(on, hv)), .88f);
        // Middle-click the module title, then press a key. Show that key here.
        final String bindLabel = waitingForBind ? "PRESS KEY" :
                (mod.getBind().isEmpty() ? "" : "[" + mod.getBind() + "]");
        if (!bindLabel.isEmpty()) {
            final int bw = client.ashido.base.utilities.RuinFonts.ui().getStringWidth(bindLabel);
            GuiRender.textScaled(bindLabel, x + w - 38f - bw * .64f, y + 8.5f,
                    waitingForBind ? Theme.ACCENT_B : Theme.TEXT_OFF, .64f);
        }
        MiniToggle.drawSwitch(x + w - 32f, y + 5.5f, 25f, 12f, on, hv);
        GuiRender.roundedRect(x + 5f, y + PANEL_TITLE_HEIGHT, w - 10f, 1f,
                .5f, Theme.DIVIDER);
        if (!compactCollapsed) {
            float cy = y + PANEL_TITLE_HEIGHT + 3f;
            for (final MiniElement mini : minis) {
                mini.setBounds(x + 6f, cy, w - 12f);
                mini.draw(mouseX, mouseY);
                cy += mini.getHeight() + PANEL_GAP;
            }
        }
    }

    public void mouseClickedPanel(final int mx, final int my, final int button) {
        if (!GuiRender.within(mx, my, panelX, panelY, panelWidth, getPanelHeight())) return;
        if (GuiRender.within(mx, my, panelX, panelY, panelWidth, PANEL_TITLE_HEIGHT)) {
            if (button == 0) {
                pressAnim.set(1f);
                mod.toggle();
            } else if (button == 1) {
                compactCollapsed = !compactCollapsed;
            } else if (button == 2) {
                waitingForBind = true;
            }
            return;
        }
        if (!compactCollapsed) {
            float cy = panelY + PANEL_TITLE_HEIGHT + 3f;
            for (final MiniElement mini : minis) {
                mini.setBounds(panelX + 6f, cy, panelWidth - 12f);
                mini.mouseClicked(mx, my, button);
                cy += mini.getHeight() + PANEL_GAP;
            }
        }
    }

}
