package client.ashido.impl.modules.player;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.BaseModule.Type;
import client.ashido.base.utilities.Timer;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.PlayerTickEvent;
import client.ashido.impl.events.SigmaEventMotion;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

public class ChestStealer extends BaseModule {
	public static OptionValue drop = new OptionValue("Drop", false);
	public static OptionValue close = new OptionValue("Close", false);
	public static SliderValue delay = new SliderValue("Delay", 15, 0, 20, 0.5f);
	 public static Timer timer = new Timer();
	  private boolean isStealing;
	 
		public ChestStealer() {
			setType(Type.PLAYER);
			addValue(delay);
			addValue(drop);
			addValue(close);
		}
	
	
	@EventImpl
	public void onUpdate(PlayerTickEvent e) {
		if (e.isPre()) { {
	  
	           if (ChestStealer.mc.currentScreen instanceof GuiChest) {
	                GuiChest guiChest = (GuiChest)ChestStealer.mc.currentScreen;
	                this.isStealing = true;
	                boolean full = true;
	                for (ItemStack item : mc.thePlayer.inventory.mainInventory) {
	                    if (item != null) continue;
	                    full = false;
	                    break;
	                }
	                boolean containsItems = false;
	                if (!full) {
	                    int index;
	                    ItemStack stack;
	                    for (index = 0; index < guiChest.lowerChestInventory.getSizeInventory(); ++index) {
	                        stack = guiChest.lowerChestInventory.getStackInSlot(index);
	                        if (stack == null) continue;
	                        containsItems = true;
	                        break;
	                    }
	                    if (containsItems) {
	                        for (index = 0; index < guiChest.lowerChestInventory.getSizeInventory(); ++index) {
	                            stack = guiChest.lowerChestInventory.getStackInSlot(index);
	                            if (stack == null || !this.timer.delay(50 * (delay.getValue()))) continue;
	                            ChestStealer.mc.playerController.windowClick(guiChest.inventorySlots.windowId, index, 0, (drop.getValue()) != false ? 0 : 1, ChestStealer.mc.thePlayer);
	                            if (drop.getValue()) {
	                                ChestStealer.mc.playerController.windowClick(guiChest.inventorySlots.windowId, -999, 0, 0, ChestStealer.mc.thePlayer);
	                            }
	                            this.timer.reset();
	                        }
	                    } else if (close.getValue()) {
	                        ChestStealer.mc.thePlayer.closeScreen();
	                    }
	                }
	            } else {
	                this.isStealing = false;
	            }
	        }
		}
		}
	    

	    private EnumFacing getFacingDirection(BlockPos pos) {
	        EnumFacing direction = null;
	        if (!ChestStealer.mc.theWorld.getBlockState(pos.add(0, 1, 0)).getBlock().isFullCube()) {
	            direction = EnumFacing.UP;
	        } else if (!ChestStealer.mc.theWorld.getBlockState(pos.add(0, -1, 0)).getBlock().isFullCube()) {
	            direction = EnumFacing.DOWN;
	        } else if (!ChestStealer.mc.theWorld.getBlockState(pos.add(1, 0, 0)).getBlock().isFullCube()) {
	            direction = EnumFacing.EAST;
	        } else if (!ChestStealer.mc.theWorld.getBlockState(pos.add(-1, 0, 0)).getBlock().isFullCube()) {
	            direction = EnumFacing.WEST;
	        } else if (!ChestStealer.mc.theWorld.getBlockState(pos.add(0, 0, 1)).getBlock().isFullCube()) {
	            direction = EnumFacing.SOUTH;
	        } else if (!ChestStealer.mc.theWorld.getBlockState(pos.add(0, 0, 1)).getBlock().isFullCube()) {
	            direction = EnumFacing.NORTH;
	        }
	        MovingObjectPosition rayResult = ChestStealer.mc.theWorld.rayTraceBlocks(new Vec3(ChestStealer.mc.thePlayer.posX, ChestStealer.mc.thePlayer.posY + (double)ChestStealer.mc.thePlayer.getEyeHeight(), ChestStealer.mc.thePlayer.posZ), new Vec3((double)pos.getX() + 0.5, pos.getY(), (double)pos.getZ() + 0.5));
	        if (rayResult != null && rayResult.getBlockPos() == pos) {
	            return rayResult.sideHit;
	        }
	        return direction;
	    }
	}


