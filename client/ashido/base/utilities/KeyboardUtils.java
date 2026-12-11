package client.ashido.base.utilities;

import org.lwjgl.input.Keyboard;

public class KeyboardUtils 
{
	public static int stringToKeycode(String str) {
		return Keyboard.getKeyIndex(str);
	}
	
	public static String keyCodeToString(int key) {
		return Keyboard.getKeyName(key);
	}
}
