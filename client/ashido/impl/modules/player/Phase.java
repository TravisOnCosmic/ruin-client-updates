package client.ashido.impl.modules.player;

import client.ashido.base.module.BaseModule;
import client.ashido.base.event.EventImpl;
import client.ashido.base.utilities.MoveUtils;
import client.ashido.base.utilities.StringUtils;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.BoundingBoxEvent;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAir;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLiquid;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.block.state.IBlockState;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;

/** Local, packet, and already-embedded phase modes. */
public final class Phase extends BaseModule {
    private static volatile boolean active;
    private static final OptionValue sneakOnly = new OptionValue("Sneak Only", true);
    private static final ModeValue mode = new ModeValue("Mode", new String[] {"Lemon", "Alerithe", "Inside", "NCP", "Summer", "Hypixel", "Aris", "Vanilla", "ETB NCP"}, "Lemon");
    private final SliderValue distance = new SliderValue("Distance", 2.0F, 0.0F, 10.0F, 0.1F);
    private final SliderValue vanillaSpeed = new SliderValue("VanillaSpeed", 0.5F, 0.0F, 3.5F, 0.1F);
    private final SliderValue verticalSpeed = new SliderValue("VerticalSpeed", 0.5F, 0.0F, 3.5F, 0.1F);
    private static volatile int insideTicks;
    private int nextAttemptTick;
    private int collisionTicks;
    private int ncpStage;
    private boolean summerPrimed;
    private volatile boolean awaitingCorrection;
    private volatile boolean rejected;
    private volatile String rejectedStep;
    private int moveUnder;
    private int etbDelay;

    public Phase() {
        setName("Phase");
        setType(Type.PLAYER);
        addValue(mode);
        addValue(sneakOnly);
        addValue(distance);
        addValue(vanillaSpeed);
        addValue(verticalSpeed);
    }

    @Override
    public void onEnable() {
        active = true;
        nextAttemptTick = 0;
        collisionTicks = 0;
        ncpStage = 0;
        summerPrimed = false;
        insideTicks = 0;
        awaitingCorrection = false;
        rejected = false;
        rejectedStep = null;
        moveUnder = 0;
        etbDelay = 0;
        super.onEnable();
    }

    @Override
    public void onDisable() {
        boolean resetSummerTimer = summerPrimed || mode.getMode().equals("Summer");
        active = false;
        collisionTicks = 0;
        ncpStage = 0;
        summerPrimed = false;
        insideTicks = 0;
        awaitingCorrection = false;
        moveUnder = 0;
        etbDelay = 0;
        if (resetSummerTimer) mc.timer.timerSpeed = 1.0F;
        super.onDisable();
    }

    @EventImpl
    public void onPlayerTick(PlayerTickEvent event) {
        if (mc.thePlayer == null || mc.theWorld == null || mc.getNetHandler() == null) return;

        if (event.isPost()) {
            if (!rejected && mode.getMode().equals("Hypixel")) onHypixelPost();
            return;
        }
        if (!event.isPre()) return;

        EntityPlayerSP player = mc.thePlayer;
        if (!mode.getMode().equals("Summer") && summerPrimed) {
            summerPrimed = false;
            mc.timer.timerSpeed = 1.0F;
        }
        if (rejected) {
            StringUtils.sendClientMessage("Phase " + (rejectedStep == null ? "movement" : rejectedStep)
                    + " was rejected by the server; Phase disabled.");
            setEnabled(false);
            return;
        }
        if ((mode.getMode().equals("Hypixel") || mode.getMode().equals("Aris")
                || mode.getMode().equals("ETB NCP")) && player.ticksExisted >= nextAttemptTick) {
            awaitingCorrection = false;
        }

        if (mode.getMode().equals("Inside")) {
            if (!player.isSneaking()) {
                insideTicks = 0;
            } else if (isInsideSolidBlock(player)) {
                insideTicks = 4;
            } else if (insideTicks > 0) {
                --insideTicks;
            }
            return;
        }
        if (mode.getMode().equals("NCP")) {
            onNcpTick(event, player);
            return;
        }
        if (mode.getMode().equals("Summer")) {
            if (player.isSneaking() && player.isCollidedHorizontally) event.setPitch(90.0F);
            if (player.ticksExisted >= nextAttemptTick) awaitingCorrection = false;
            return;
        }
        if (mode.getMode().equals("Vanilla")) {
            if (mc.gameSettings.keyBindSneak.isPressed() && !isOverlappingBlock(player)) {
                sendPosition(player.posX, player.posY - 2.0D, player.posZ, true);
                moveUnder = 2;
            }
            return;
        }
        if (mode.getMode().equals("ETB NCP")) {
            onEtbNcpUpdate(player);
            return;
        }
        if (!mode.getMode().equals("Alerithe")) return;

        if (collisionTicks > 0) --collisionTicks;
        if (player.ticksExisted >= nextAttemptTick) awaitingCorrection = false;

        // Ordinary walking and crouching must never send the exploit packets.
        if (!player.isSneaking() || !player.isMoving() || !player.isCollidedHorizontally
                || player.ticksExisted < nextAttemptTick) return;

        player.setSprinting(false);
        event.setSprinting(false);
        double direction = Math.toRadians(MoveUtils.getDirection());
        double x = -Math.sin(direction);
        double z = Math.cos(direction);
        step(player, x * 0.006D, z * 0.006D);
        step(player, x * 0.5D, z * 0.5D);
        collisionTicks = 4;
        nextAttemptTick = player.ticksExisted + 10;
        awaitingCorrection = true;
        event.setPosX(player.posX).setPosY(player.posY).setPosZ(player.posZ);
    }

    @EventImpl
    public void onGameTick(GameTickEvent event) {
        if (mc.thePlayer == null || mc.getNetHandler() == null || rejected) return;
        EntityPlayerSP player = mc.thePlayer;
        if (mode.getMode().equals("Vanilla")) {
            if (moveUnder == 1) {
                sendPosition(player.posX, player.posY - 2.0D, player.posZ, true);
                sendPosition(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
                        Double.POSITIVE_INFINITY, true);
                moveUnder = 0;
            }
            if (player.isCollidedHorizontally && !isOverlappingBlock(player) && player.isMoving()) {
                double yaw = Math.toRadians(player.rotationYaw);
                double x = player.movementInput.moveForward * -Math.sin(yaw)
                        + player.movementInput.moveStrafe * Math.cos(yaw);
                double z = player.movementInput.moveForward * Math.cos(yaw)
                        + player.movementInput.moveStrafe * Math.sin(yaw);
                sendPosition(player.posX + x, player.posY, player.posZ + z, true);
                sendPosition(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
                        Double.POSITIVE_INFINITY, true);
            }
        } else if (mode.getMode().equals("ETB NCP") && player.isCollidedHorizontally
                && mc.gameSettings.keyBindSprint.isKeyDown()
                && player.ticksExisted >= nextAttemptTick) {
            sendPosition(player.posX, player.posY - 0.05D, player.posZ, true);
            sendPosition(player.posX, player.posY, player.posZ, true);
            sendPosition(player.posX, player.posY - 0.05D, player.posZ, true);
            awaitingCorrection = true;
            nextAttemptTick = player.ticksExisted + 20;
        }
    }

    private void onHypixelPost() {
        EntityPlayerSP player = mc.thePlayer;
        if (!player.isCollidedHorizontally || player.isOnLadder()
                || player.ticksExisted < nextAttemptTick) return;
        double yaw = Math.toRadians(player.rotationYaw);
        double x = 0.3D * (player.movementInput.moveForward * -Math.sin(yaw)
                + player.movementInput.moveStrafe * Math.cos(yaw));
        double z = 0.3D * (player.movementInput.moveForward * Math.cos(yaw)
                + player.movementInput.moveStrafe * Math.sin(yaw));
        sendPosition(player.posX + x, player.posY, player.posZ + z, false);
        for (int i = 1; i < 10; ++i) {
            sendPosition(player.posX, 8.988465674311579E307D, player.posZ, false);
        }
        player.setPosition(player.posX + x, player.posY, player.posZ + z);
        awaitingCorrection = true;
        nextAttemptTick = player.ticksExisted + 20;
    }

    private void onEtbNcpUpdate(EntityPlayerSP player) {
        if (!player.isCollidedHorizontally || player.moveForward == 0.0F
                || player.ticksExisted < nextAttemptTick) return;
        EnumFacing facing = mc.getRenderViewEntity().getHorizontalFacing();
        double x = facing.getFrontOffsetX();
        double z = facing.getFrontOffsetZ();
        sendPosition(player.posX + x * 1.0E-5D, player.posY,
                player.posZ + z * 1.0E-5D, false);
        if (++etbDelay >= 1) {
            sendPosition(player.posX + x * 2.0D, player.posY,
                    player.posZ + z * 2.0D, false);
            etbDelay = 0;
            awaitingCorrection = true;
            nextAttemptTick = player.ticksExisted + 20;
        }
    }

    private void sendPosition(double x, double y, double z, boolean onGround) {
        mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(x, y, z, onGround));
    }

    @EventImpl
    public void onMove(MoveEvent event) {
        if (mc.thePlayer == null || mc.theWorld == null) return;
        EntityPlayerSP player = mc.thePlayer;
        if (mode.getMode().equals("Hypixel") && isOverlappingBlock(player)) {
            if (mc.gameSettings.keyBindJump.isKeyDown()) {
                event.setMotionY(player.motionY += 0.09D);
            } else if (mc.gameSettings.keyBindSneak.isKeyDown()) {
                event.setMotionY(player.motionY);
            } else {
                event.setMotionY(player.motionY = 0.0D);
            }
            MoveUtils.setMotion(event, 0.3D);
            return;
        }
        if (mode.getMode().equals("Aris")) {
            if (isOverlappingBlock(player) && player.isSneaking()
                    && player.ticksExisted >= nextAttemptTick) {
                double yaw = Math.toRadians(player.rotationYaw);
                player.setPosition(player.posX - distance.getValue() * Math.sin(yaw), player.posY,
                        player.posZ + distance.getValue() * Math.cos(yaw));
                awaitingCorrection = true;
                nextAttemptTick = player.ticksExisted + 20;
            }
            return;
        }
        if (mode.getMode().equals("Vanilla") && isOverlappingBlock(player)) {
            if (mc.gameSettings.keyBindJump.isKeyDown()) {
                event.setMotionY(player.motionY = verticalSpeed.getValue());
            } else if (mc.gameSettings.keyBindSneak.isKeyDown()) {
                event.setMotionY(player.motionY = -verticalSpeed.getValue());
            } else {
                event.setMotionY(player.motionY = 0.0D);
            }
            MoveUtils.setMotion(event, vanillaSpeed.getValue());
            return;
        }
        if (!mode.getMode().equals("Summer") || mc.thePlayer == null || mc.theWorld == null
                || mc.getNetHandler() == null) return;
        if (!player.isSneaking() || !player.isCollidedHorizontally || !player.isMoving()
                || !player.onGround || player.ticksExisted < nextAttemptTick || rejected) {
            summerPrimed = false;
            mc.timer.timerSpeed = 1.0F;
            return;
        }

        if (!summerPrimed) {
            player.moveForward *= 0.2F;
            player.moveStrafing *= 0.2F;
            mc.timer.timerSpeed = 0.2F;
            summerPrimed = true;
            return;
        }

        summerPrimed = false;
        mc.timer.timerSpeed = 1.0F;
        double direction = Math.toRadians(MoveUtils.getDirection());
        double x = -Math.sin(direction);
        double z = Math.cos(direction);
        mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(
                player.posX + player.motionX * 0.3925D, player.posY,
                player.posZ + player.motionZ * 0.3925D, player.onGround));
        player.setPosition(player.posX + x * 0.8420D, player.posY, player.posZ + z * 0.8420D);
        for (int i = 0; i < 2 && isOverlappingBlock(player); ++i) {
            player.setPosition(player.posX + x * 0.3520D, player.posY, player.posZ + z * 0.3520D);
        }
        event.setMotionY(0.0D);
        nextAttemptTick = player.ticksExisted + 20;
        awaitingCorrection = true;
    }

    private void onNcpTick(PlayerTickEvent event, EntityPlayerSP player) {
        if (collisionTicks > 0) --collisionTicks;
        if (player.ticksExisted >= nextAttemptTick && ncpStage == 0) awaitingCorrection = false;

        if (ncpStage == 1) {
            ncpStage = 0;
            if (!player.isSneaking() || !player.isMoving()) return;
            player.setSprinting(false);
            event.setSprinting(false);
            double direction = Math.toRadians(MoveUtils.getDirection());
            stepNcp(player, -Math.sin(direction) * 0.5D, Math.cos(direction) * 0.5D);
            collisionTicks = 6;
            event.setPosX(player.posX).setPosY(player.posY).setPosZ(player.posZ);
            return;
        }

        if (!player.isSneaking() || !player.isMoving() || !player.isCollidedHorizontally
                || player.ticksExisted < nextAttemptTick) return;
        player.setSprinting(false);
        event.setSprinting(false);
        double direction = Math.toRadians(MoveUtils.getDirection());
        stepNcp(player, -Math.sin(direction) * 0.006D, Math.cos(direction) * 0.006D);
        ncpStage = 1;
        nextAttemptTick = player.ticksExisted + 20;
        awaitingCorrection = true;
        event.setPosX(player.posX).setPosY(player.posY).setPosZ(player.posZ);
    }

    private void stepNcp(EntityPlayerSP player, double x, double z) {
        mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(
                player.posX + x, player.posY, player.posZ + z, false));
        player.setPosition(player.posX + x, player.posY, player.posZ + z);
    }

    @EventImpl
    public void onPacket(PacketEvent event) {
        if (event.isIncoming() && event.getPacket() instanceof S08PacketPlayerPosLook) {
            if (mode.getMode().equals("Vanilla") && moveUnder == 2) moveUnder = 1;
            if (mode.getMode().equals("NCP") && awaitingCorrection) {
                rejectedStep = ncpStage == 1 ? "entry step" : "crossing step";
                rejected = true;
            } else if ((mode.getMode().equals("Alerithe") || mode.getMode().equals("Summer"))
                    && awaitingCorrection
                    || mode.getMode().equals("Inside") && insideTicks > 0) {
                rejected = true;
            } else if ((mode.getMode().equals("Hypixel") || mode.getMode().equals("Aris")
                    || mode.getMode().equals("ETB NCP")) && awaitingCorrection) {
                rejectedStep = mode.getMode();
                rejected = true;
            }
        }
        if (event.isOutgoing() && mode.getMode().equals("ETB NCP")
                && event.getPacket() instanceof C03PacketPlayer && mc.thePlayer != null
                && !mc.thePlayer.isMoving()
                && mc.thePlayer.posY == mc.thePlayer.lastTickPosY) {
            event.setCancelled(true);
        }
    }

    private void step(EntityPlayerSP player, double x, double z) {
        mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(
                player.posX + x, player.posY, player.posZ + z, false));
        mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(
                player.posX + x * 11.0D, player.posY - 301.0D, player.posZ + z * 11.0D, false));
        player.setPosition(player.posX + x, player.posY, player.posZ + z);
    }

    @EventImpl
    public void onBoundingBox(BoundingBoxEvent event) {
        if (mc.thePlayer == null || event.getBoundingBox() == null) return;
        EntityPlayerSP player = mc.thePlayer;
        if (mode.getMode().equals("Aris")) {
            if (player.isSneaking() && event.getBoundingBox().maxY > player.getEntityBoundingBox().minY)
                event.setBoundingBox(null);
            return;
        }
        if (mode.getMode().equals("Hypixel") || mode.getMode().equals("Vanilla")) {
            if (isOverlappingBlock(player)) event.setBoundingBox(null);
            return;
        }
        if (mode.getMode().equals("ETB NCP")) {
            if (!isOverlappingBlockIgnoringLiquid(player)) return;
            if (mc.gameSettings.keyBindSprint.isKeyDown()) {
                event.setBoundingBox(null);
            } else if (event.getBlockPos().getY() > player.getEntityBoundingBox().minY - 0.4D
                    && event.getBlockPos().getY() < player.getEntityBoundingBox().maxY + 1.0D) {
                player.jumpMovementFactor = 0.0F;
                event.setBoundingBox(null);
            }
            return;
        }
        if (!player.isSneaking()
                || event.getBoundingBox().maxY <= player.posY + 1.0E-5D) return;
        if (mode.getMode().equals("Inside")) {
            if (insideTicks <= 0 && !isInsideSolidBlock(player)) return;
            insideTicks = 4;
        } else if (!(mode.getMode().equals("Alerithe") || mode.getMode().equals("NCP"))
                || collisionTicks <= 0) {
            return;
        }
        event.setBoundingBox(null);
    }

    private static boolean isInsideSolidBlock(EntityPlayerSP player) {
        return isInsideSolidBlockAt(player, player.posY + 0.1D)
                || isInsideSolidBlockAt(player, player.posY + 1.0D);
    }

    private static boolean isOverlappingBlock(EntityPlayerSP player) {
        return isOverlappingBlock(player, false);
    }

    private static boolean isOverlappingBlockIgnoringLiquid(EntityPlayerSP player) {
        return isOverlappingBlock(player, true);
    }

    private static boolean isOverlappingBlock(EntityPlayerSP player, boolean ignoreLiquid) {
        AxisAlignedBB playerBox = player.getEntityBoundingBox();
        for (int x = MathHelper.floor_double(playerBox.minX); x <= MathHelper.floor_double(playerBox.maxX); ++x) {
            for (int y = MathHelper.floor_double(playerBox.minY); y <= MathHelper.floor_double(playerBox.maxY); ++y) {
                for (int z = MathHelper.floor_double(playerBox.minZ); z <= MathHelper.floor_double(playerBox.maxZ); ++z) {
                    BlockPos pos = new BlockPos(x, y, z);
                    IBlockState state = player.worldObj.getBlockState(pos);
                    Block block = state.getBlock();
                    if (block instanceof BlockAir || ignoreLiquid && block instanceof BlockLiquid) continue;
                    AxisAlignedBB box = block instanceof BlockHopper
                            ? new AxisAlignedBB(x, y, z, x + 1, y + 1, z + 1)
                            : block.getCollisionBoundingBox(player.worldObj, pos, state);
                    if (box != null && playerBox.intersectsWith(box)) return true;
                }
            }
        }
        return false;
    }

    private static boolean isInsideSolidBlockAt(EntityPlayerSP player, double y) {
        if (player.worldObj == null) return false;
        BlockPos pos = new BlockPos(player.posX, y, player.posZ);
        IBlockState state = player.worldObj.getBlockState(pos);
        AxisAlignedBB blockBox = state.getBlock().getCollisionBoundingBox(player.worldObj, pos, state);
        return blockBox != null && player.posX > blockBox.minX && player.posX < blockBox.maxX
                && y > blockBox.minY && y < blockBox.maxY
                && player.posZ > blockBox.minZ && player.posZ < blockBox.maxZ;
    }

    public static boolean isPhasing(Entity entity) {
        if (!active || entity == null) return false;
        if ((mode.getMode().equals("Hypixel") || mode.getMode().equals("Aris")
                || mode.getMode().equals("Vanilla") || mode.getMode().equals("ETB NCP"))
                && entity instanceof EntityPlayerSP && entity == mc.thePlayer
                && entity.worldObj == mc.theWorld) return true;
        if (mode.getMode().equals("Inside")) {
            return entity instanceof EntityPlayerSP && entity == mc.thePlayer
                    && entity.worldObj == mc.theWorld && entity.isSneaking() && insideTicks > 0;
        }
        if (!mode.getMode().equals("Lemon")
                || (sneakOnly.getValue() && !entity.isSneaking())
                || entity.ridingEntity != null || entity.riddenByEntity != null) return false;
        if (entity instanceof EntityPlayerSP && entity == mc.thePlayer && entity.worldObj == mc.theWorld) {
            IntegratedServer server = mc.getIntegratedServer();
            return server != null && !server.getPublic() && mc.getNetHandler() != null
                    && mc.getNetHandler().getNetworkManager().isLocalChannel();
        }
        if (entity instanceof EntityPlayerMP && entity.worldObj instanceof WorldServer) {
            WorldServer world = (WorldServer) entity.worldObj;
            if (!(world.getMinecraftServer() instanceof IntegratedServer)) return false;
            IntegratedServer server = (IntegratedServer) world.getMinecraftServer();
            return !server.getPublic() && entity.getName().equals(server.getServerOwner());
        }
        return false;
    }
}
