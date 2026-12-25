package client.ashido.base.utilities;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class KeyboardUtils 
{
	public static int stringToKeycode(String str) {
		return Keyboard.getKeyIndex(str);
	}
	
	public static String keyCodeToString(int key) {
		return Keyboard.getKeyName(key);
	}

	public static String mouseButtonName(int button) {
		return button == 3 || button == 4 ? "MB" + (button + 1) : null;
	}

	public static boolean matchesMouseButton(String bind, int button) {
		String name = mouseButtonName(button);
		return name != null && name.equalsIgnoreCase(bind);
	}

	public static boolean isBindDown(String bind) {
		if (bind == null || bind.isEmpty() || "NONE".equalsIgnoreCase(bind)) return false;
		if ("MB4".equalsIgnoreCase(bind)) return Mouse.isButtonDown(3);
		if ("MB5".equalsIgnoreCase(bind)) return Mouse.isButtonDown(4);
		int key = stringToKeycode(bind.toUpperCase(java.util.Locale.ROOT));
		return key > 0 && Keyboard.isKeyDown(key);
	}
}
