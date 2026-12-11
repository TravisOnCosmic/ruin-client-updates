package client.ashido.impl.modules.movement;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/** Places hotbar blocks through the ordinary right-click path, one at a time. */
public final class Scaffold extends BaseModule {
    private static final EnumFacing[] SUPPORT_DIRECTIONS = {
            EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST, EnumFacing.DOWN
    };

    private final OptionValue onlyMoving = new OptionValue("Only While Moving", true);
    private final OptionValue autoSelect = new OptionValue("Auto Select Blocks", true);
    private final SliderValue delay = new SliderValue("Delay (ms)", 100.0F, 50.0F, 250.0F, 10.0F);
    private Placement pending;
    private long lastPlace;
    private int originalSlot = -1;
    private int selectedSlot = -1;

    public Scaffold() {
        setName("Scaffold");
        setType(Type.MOVEMENT);
        addValue(onlyMoving);
        addValue(autoSelect);
        addValue(delay);
    }

    @Override public void onEnable() {
        pending = null;
        lastPlace = 0L;
        originalSlot = -1;
        selectedSlot = -1;
        super.onEnable();
    }

    @Override public void onDisable() {
        pending = null;
        if (mc.thePlayer != null && originalSlot >= 0
                && mc.thePlayer.inventory.currentItem == selectedSlot) {
            mc.thePlayer.inventory.currentItem = originalSlot;
        }
        originalSlot = -1;
        selectedSlot = -1;
        super.onDisable();
    }

    @EventImpl
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPost()) {
            placePending();
            return;
        }
        pending = null;
        if (mc.thePlayer == null || mc.theWorld == null || mc.playerController == null
                || mc.currentScreen != null || !mc.thePlayer.isEntityAlive()
                || mc.thePlayer.capabilities.isFlying
                || onlyMoving.getValue() && !mc.thePlayer.isMoving()
                || System.currentTimeMillis() - lastPlace < delay.getValue()) return;

        EntityPlayerSP player = mc.thePlayer;
        int slot = findBlockSlot(player);
        if (slot < 0) return;
        BlockPos target = new BlockPos(player.posX,
                Math.floor(player.getEntityBoundingBox().minY) - 1.0D, player.posZ);
        if (!mc.theWorld.getBlockState(target).getBlock().isReplaceable(mc.theWorld, target)
                || !mc.theWorld.getWorldBorder().contains(target)) return;

        Vec3 eyes = player.getPositionEyes(1.0F);
        for (EnumFacing direction : SUPPORT_DIRECTIONS) {
            BlockPos support = target.offset(direction);
            Block block = mc.theWorld.getBlockState(support).getBlock();
            if (!block.isFullCube() || !mc.theWorld.getWorldBorder().contains(support)) continue;
            EnumFacing face = direction.getOpposite();
            Vec3 hit = new Vec3(support.getX() + 0.5D + face.getFrontOffsetX() * 0.49D,
                    support.getY() + 0.5D + face.getFrontOffsetY() * 0.49D,
                    support.getZ() + 0.5D + face.getFrontOffsetZ() * 0.49D);
            if (eyes.distanceTo(hit) > mc.playerController.getBlockReachDistance()) continue;
            MovingObjectPosition trace = mc.theWorld.rayTraceBlocks(eyes, hit, false, true, false);
            if (trace == null || trace.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
                    || !support.equals(trace.getBlockPos())) continue;

            double dx = hit.xCoord - eyes.xCoord;
            double dy = hit.yCoord - eyes.yCoord;
            double dz = hit.zCoord - eyes.zCoord;
            float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
            player.rotationYaw = yaw;
            player.rotationPitch = pitch;
            event.setYaw(yaw).setPitch(pitch);
            pending = new Placement(target, support, face, hit, slot);
            return;
        }
    }

    private void placePending() {
        Placement placement = pending;
        pending = null;
        if (placement == null || mc.thePlayer == null || mc.theWorld == null
                || mc.playerController == null) return;
        EntityPlayerSP player = mc.thePlayer;
        if (!mc.theWorld.getBlockState(placement.target).getBlock()
                .isReplaceable(mc.theWorld, placement.target)) return;
        if (player.inventory.currentItem != placement.slot) {
            if (originalSlot < 0) originalSlot = player.inventory.currentItem;
            player.inventory.currentItem = placement.slot;
            selectedSlot = placement.slot;
        }
        ItemStack stack = player.inventory.getCurrentItem();
        if (!validBlock(stack)) return;
        ItemBlock item = (ItemBlock) stack.getItem();
        if (!item.canPlaceBlockOnSide(mc.theWorld, placement.support,
                placement.face, player, stack)) return;
        if (mc.playerController.onPlayerRightClick(player, mc.theWorld, stack,
                placement.support, placement.face, placement.hit)) {
            player.swingItem();
            lastPlace = System.currentTimeMillis();
        }
    }

    private int findBlockSlot(EntityPlayerSP player) {
        int current = player.inventory.currentItem;
        if (validBlock(player.inventory.getStackInSlot(current))) return current;
        if (!autoSelect.getValue()) return -1;
        int best = -1, count = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (validBlock(stack) && stack.stackSize > count) {
                best = i;
                count = stack.stackSize;
            }
        }
        return best;
    }

    private boolean validBlock(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof ItemBlock)) return false;
        Block block = ((ItemBlock) stack.getItem()).getBlock();
        return block.isFullCube() && !(block instanceof BlockFalling);
    }

    private static final class Placement {
        final BlockPos target, support;
        final EnumFacing face;
        final Vec3 hit;
        final int slot;

        Placement(BlockPos target, BlockPos support, EnumFacing face, Vec3 hit, int slot) {
            this.target = target;
            this.support = support;
            this.face = face;
            this.hit = hit;
            this.slot = slot;
        }
    }
}
