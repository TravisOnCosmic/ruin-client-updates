package client.ashido.base.render.ui.clickgui.util;

/**
 * Tiny frame-rate independent smoothing helper.
 * Call update(target, speed) once per frame; higher speed = snappier.
 */
public class Animation {
	private float value;

	public Animation(final float start) {
		this.value = start;
	}

	public float update(final float target, final float speed) {
		value += (target - value) * (1f - (float) Math.exp(-speed * GuiRender.delta()));
		if (Math.abs(target - value) < 0.0005f) {
			value = target;
		}
		return value;
	}

	public float get() {
		return value;
	}

	public void set(final float value) {
		this.value = value;
	}
}
