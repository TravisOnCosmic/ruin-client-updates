package client.ashido.base.render.ui.clickgui.elements.theme.mini;

import client.ashido.base.render.ui.clickgui.elements.theme.ElementButton;

/**
 * One setting row inside an expanded module. Position and width are handed
 * in by the parent every frame, so there is no drag/shift bookkeeping anymore.
 */
public abstract class MiniElement {
	protected float x;
	protected float y;
	protected float width;
	private final float height;
	private final ElementButton parent;

	public MiniElement(final ElementButton parent, final float height) {
		this.parent = parent;
		this.height = height;
	}

	public abstract void draw(int mouseX, int mouseY);

	public abstract void mouseClicked(int mouseX, int mouseY, int button);

	public void keyTyped(final char typedChar, final int keyCode) {
	}

	public void setBounds(final float x, final float y, final float width) {
		this.x = x;
		this.y = y;
		this.width = width;
	}

	public float getHeight() {
		return height;
	}

	public ElementButton getParent() {
		return parent;
	}
}
