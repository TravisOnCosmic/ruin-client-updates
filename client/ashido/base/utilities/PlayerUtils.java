package client.ashido.base.utilities;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;

public class PlayerUtils {
	private static Minecraft mc = Minecraft.getMinecraft();
	private static ItemStack[] inventory = mc.thePlayer.getInventory();
	private static List<Long> clicks = new LinkedList<Long>();
	
	public static int[] getPotionSlots() {
		List<Integer> slots = new ArrayList<Integer>();
		for (int i = 0; i <= 44; ++i) {
			ItemStack item = getSlotsAndItems().get(i);
			if (item != null) {
				if (ItemUtils.isSplashHealthPot(item)) {
					slots.add(Integer.valueOf(i));
				}
			} else
				continue;
		}

		return slots.stream().mapToInt(slot -> slot.intValue()).toArray();
	}

	public static Map<Integer, ItemStack> getSlotsAndItems() {
		Map<Integer, ItemStack> h4sh = new HashMap<Integer, ItemStack>();
		for (int i = 0; i <= 44; ++i) {
			h4sh.put(Integer.valueOf(i),
					mc.thePlayer.inventoryContainer.getSlot(i).getHasStack()
							? mc.thePlayer.inventoryContainer.getSlot(i).getStack()
							: null);
		}
		return h4sh;
	}
	 public static boolean isBlockUnder() {
	        final EntityPlayerSP player = PlayerUtils.mc.thePlayer;
	        final WorldClient world = PlayerUtils.mc.theWorld;
	        final AxisAlignedBB pBb = player.getEntityBoundingBox();
	        final double height = player.posY + player.getEyeHeight();
	        for (int offset = 0; offset < height; offset += 2) {
	            if (!world.getCollidingBoundingBoxes(player, pBb.offset(0.0, -offset, 0.0)).isEmpty()) {
	                return true;
	            }
	        }
	        return false;
	    }
	public static boolean isHoldingSword() {
        return PlayerUtils.mc.thePlayer.getCurrentEquippedItem() != null && PlayerUtils.mc.thePlayer.getCurrentEquippedItem().getItem() instanceof ItemSword;
    }
	public static boolean hotbarHasEmptySlot() {
		for (int i = 0; i <= 9; ++i) {
			if (mc.thePlayer.inventoryContainer.getSlot(35 + i).getHasStack())
				continue;
			else
				return true;
		}
		return false;
	}
	
	public static int getSoupAmount() {
		int amount = 0;
		for (int slot = 0; slot <= 44; ++slot) {
			final ItemStack item = mc.thePlayer.inventoryContainer.getSlot(slot).getStack();
			if (item != null && Item.getIdFromItem(item.getItem()) == 282) {
				++amount;
			}
		}
		return amount;
	}
	public static void damage() {
        final double offset = 0.060100000351667404;
        final NetHandlerPlayClient netHandler = PlayerUtils.mc.getNetHandler();
        final EntityPlayerSP player = PlayerUtils.mc.thePlayer;
        final double x = player.posX;
        final double y = player.posY;
        final double z = player.posZ;
        for (int i = 0; i < getMaxFallDist() / 0.05510000046342611 + 1.0; ++i) {
            netHandler.addToSendQueueSilent(new C03PacketPlayer.C04PacketPlayerPosition(x, y + 0.060100000351667404, z, false));
            netHandler.addToSendQueueSilent(new C03PacketPlayer.C04PacketPlayerPosition(x, y + 5.000000237487257E-4, z, false));
            netHandler.addToSendQueueSilent(new C03PacketPlayer.C04PacketPlayerPosition(x, y + 0.004999999888241291 + 6.01000003516674E-8, z, false));
        }
        netHandler.addToSendQueueSilent(new C03PacketPlayer(true));
    }
	public static float getMaxFallDist() {
        final PotionEffect potioneffect = PlayerUtils.mc.thePlayer.getActivePotionEffect(Potion.jump);
        final int f = (potioneffect != null) ? (potioneffect.getAmplifier() + 1) : 0;
        return (float)(PlayerUtils.mc.thePlayer.getMaxFallHeight() + f);
	}
	public static int getPotsAmount() {
		int amount = 0;
		for (int slot = 0; slot <= 44; ++slot) {
			final ItemStack item = mc.thePlayer.inventoryContainer.getSlot(slot).getStack();
			if (item != null && Item.getIdFromItem(item.getItem()) == 373 && ItemUtils.isSplashHealthPot(item)) {
				++amount;
			}
		}
		return amount;
	}
	    
	public static String getPing(){
		return (mc.isSingleplayer() || mc.getCurrentServerData() == null) ? "5" : String.valueOf(mc.getCurrentServerData().pingToServer);
	}
	
    public static void addClick() {
        clicks.add(System.currentTimeMillis());
    }
    
	public static int getCPS() {
        final Iterator<Long> iterator = clicks.iterator();
        while (iterator.hasNext()) {
            if (iterator.next() < System.currentTimeMillis() - 1000L) {
                iterator.remove();
            }
        }
        return clicks.size();
	}
	
	public static boolean isItemInHand(String item) {
		return  Item.getByNameOrId("minecraft:" + item) == Item.getByNameOrId(mc.thePlayer.getHeldItem().getItem().getUnlocalizedName());
	}
	
}
