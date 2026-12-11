package client.ashido.base.utilities;

import java.io.File;

import client.ashido.base.Client;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;

public class StringUtils 
{
	private static Minecraft mc = Minecraft.getMinecraft();
	
	public static String capitalize(String line) {
		return String.valueOf(Character.toUpperCase(line.charAt(0))) + line.substring(1);
	}
	
	public static void drawString(String text, float x, float y, int color) {
		mc.fontRendererObj.drawString(text, x, y, color, false);
	}
	
	public static void drawStringWithShadow(String text, float x, float y, float shadowOffset, int color) {
		mc.fontRendererObj.drawString(text, x + shadowOffset, y + shadowOffset, ColorUtils.newRGB(0,0,0,255), false);
		mc.fontRendererObj.drawString(text, x, y, color, false);
	}

	public static void drawCenteredString(String text, float x, float y, int color) {
		drawString(text, x - mc.fontRendererObj.getStringWidth(text) / 2, y, color);
	}
	
	public static void drawCenteredStringWithShadow(String text, float x, float y, float shadowOffset, int color) {
		drawStringWithShadow(text, x - mc.fontRendererObj.getStringWidth(text) / 2, y, shadowOffset, color);
	}
	
	public static void drawScaledString(String text, float x, float y, int color, float scale) {
		GLUtils.pushMatrix();
		GLUtils.scale(scale, scale, scale);
		drawString(text, x, y, color);
		GLUtils.popMatrix();
	}
	
	public static void drawScaledStringWithShadow(String text, float x, float y, float shadowOffset, int color, float scale) {
		GLUtils.pushMatrix();
		GLUtils.scale(scale, scale, scale);
		drawStringWithShadow(text, x / scale, y / scale, shadowOffset, color);
		GLUtils.popMatrix();
	}
	
	public static void sendClientMessage(String text) {
		mc.thePlayer.addChatMessage(new ChatComponentText("§3§l" + Client.NAME + "§b§l>§f:§r " + text));
	}
	
	public static void addChatMessage(String text) {
		mc.thePlayer.addChatMessage(new ChatComponentText(text));
	}

	public static void clearChat() {
		for(int count = 0; count <= 100; count++)
		{
			StringUtils.addChatMessage("");
		}
	}
	
	public static String removeChatColors(String text) {
		return text.replaceAll("§[a-z_0-9]", "");
	}
}
