package client.ashido.base.utilities;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHealth;
import net.minecraft.util.ResourceLocation;

public class ItemUtils {
	private static Minecraft mc = Minecraft.getMinecraft();

    public static int findHotbarItem(final int itemId, final int mode) {
        if (mode == 0) {
            for (int slot = 36; slot <= 44; ++slot) {
                final ItemStack item = mc.thePlayer.inventoryContainer.getSlot(slot).getStack();
                if (item != null && Item.getIdFromItem(item.getItem()) == itemId) {
                    return slot;
                }
            }
        }
        else if (mode == 1) {
            for (int slot = 36; slot <= 44; ++slot) {
                final ItemStack item = mc.thePlayer.inventoryContainer.getSlot(slot).getStack();
                if (item != null && Item.getIdFromItem(item.getItem()) == itemId) {
                    return slot - 36;
                }
            }
        }
        return -1;
    }
	
	public static boolean isSplashHealthPot(final ItemStack stack) {
		if (stack != null) {
			if (ItemPotion.isSplash(stack.getItemDamage()) && stack.getItem() instanceof ItemPotion) {
				for (final Object obj : ((ItemPotion) stack.getItem()).getEffects(stack)) {
					if (((PotionEffect) obj).getPotionID() == Potion.heal.getId()) {
						return true;
					}
				}
			}
		}
		return false;
	}

	public static boolean isSplashPot(final ItemStack stack) {
		return stack != null && stack.getItem() instanceof ItemPotion && ItemPotion.isSplash(stack.getItemDamage());
	}

	public static boolean isStackSoulGem(ItemStack stack) {
		if (stack == null)
			return false;

		if (Item.getItemById(388) == stack.getItem()) {
			if (!stack.hasDisplayName())
				return false;

			if (stack.getDisplayName().contains("Soul Gem"))
				return true;

			return false;
		}
		return false;
	}

	public static int getSouls() {
		List<ItemStack> souls = Arrays.asList(mc.thePlayer.inventory.mainInventory).parallelStream().filter(ItemUtils::isStackSoulGem).collect(Collectors.toList());
		int size = 0;
		for (ItemStack item : souls) {
			size += Integer.parseInt(StringUtils.removeChatColors(item.getDisplayName()).replace("Soul Gem [", "").replace("]", ""));
		}
		return size;
	}

	public static String getSoulColor() {
		int souls = getSouls();
		if (souls < 100)
			return "§f";
		if (souls < 500 && souls >= 100)
			return "§a";
		if (souls < 1000 && souls >= 500)
			return "§b";
		if (souls >= 1000)
			return "§6§l";
		return "§f";
	}
}
