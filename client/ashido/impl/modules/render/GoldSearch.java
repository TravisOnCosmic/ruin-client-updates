package client.ashido.impl.modules.render;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.opengl.GL11;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.render.ui.clickgui.VisualColors;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.RenderEvent;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;

/** Finds gold blocks in loaded chunks near the player and outlines them. */
public final class GoldSearch extends BaseModule {
    private static final int VERTICAL_RADIUS = 16;
    private static final int SCAN_BUDGET = 4096;
    private static final int MAX_MARKERS = 512;

    private final SliderValue range = new SliderValue("Range", 32f, 8f, 64f, 4f);
    private final OptionValue throughWalls = new OptionValue("Through Walls", true);
    private final List<BlockPos> markers = new ArrayList<BlockPos>();
    private final List<BlockPos> scanned = new ArrayList<BlockPos>();
    private final BlockPos.MutableBlockPos scanPos = new BlockPos.MutableBlockPos();
    private Object scanWorld;
    private int centerX, centerY, centerZ, scanRange, cursor, total, lastFinishedTick;

    public GoldSearch() {
        setName("Gold Search");
        setType(Type.RENDER);
        addValue(range);
        addValue(throughWalls);
    }

    @Override public void onDisable() {
        markers.clear();
        scanned.clear();
        scanWorld = null;
        super.onDisable();
    }

    private static int offset(int index) {
        if (index == 0) return 0;
        int distance = (index + 1) / 2;
        return (index & 1) == 1 ? distance : -distance;
    }

    private void beginScan(int x, int y, int z, int radius) {
        centerX = x;
        centerY = y;
        centerZ = z;
        scanRange = radius;
        scanWorld = mc.theWorld;
        cursor = 0;
        int side = radius * 2 + 1;
        total = side * side * (VERTICAL_RADIUS * 2 + 1);
        scanned.clear();
    }

    @EventImpl public void onTick(GameTickEvent event) {
        if (mc.thePlayer == null || mc.theWorld == null) return;
        int x = (int)Math.floor(mc.thePlayer.posX);
        int y = (int)Math.floor(mc.thePlayer.posY);
        int z = (int)Math.floor(mc.thePlayer.posZ);
        int radius = Math.round(range.getValue());
        if (scanWorld != mc.theWorld || scanRange != radius) {
            if (scanWorld != mc.theWorld) markers.clear();
            beginScan(x, y, z, radius);
        }
        if (cursor >= total) {
            if (Math.abs(x - centerX) > 8 || Math.abs(z - centerZ) > 8
                    || Math.abs(y - centerY) > 4
                    || mc.thePlayer.ticksExisted - lastFinishedTick >= 40)
                beginScan(x, y, z, radius);
            else return;
        }
        int side = scanRange * 2 + 1;
        int plane = side * side;
        int end = Math.min(total, cursor + SCAN_BUDGET);
        for (; cursor < end; cursor++) {
            int dy = offset(cursor / plane);
            int dx = offset((cursor % plane) / side);
            int dz = offset(cursor % side);
            int blockY = centerY + dy;
            if (blockY < 0 || blockY > 255 || scanned.size() >= MAX_MARKERS) continue;
            int blockX = centerX + dx;
            int blockZ = centerZ + dz;
            scanPos.func_181079_c(blockX, blockY, blockZ);
            if (mc.theWorld.isBlockLoaded(scanPos, false)
                    && mc.theWorld.getBlockState(scanPos).getBlock() == Blocks.gold_block) {
                BlockPos found = new BlockPos(blockX, blockY, blockZ);
                scanned.add(found);
                if (markers.size() < MAX_MARKERS && !markers.contains(found)) markers.add(found);
            }
        }
        if (cursor >= total) {
            markers.clear();
            markers.addAll(scanned);
            lastFinishedTick = mc.thePlayer.ticksExisted;
        }
    }

    @EventImpl public void onRender(RenderEvent.RenderWorldEvent event) {
        if (mc.thePlayer == null || mc.theWorld == null || scanWorld != mc.theWorld) return;
        int color = VisualColors.color("Gold Search");
        float red = ((color >> 16) & 255) / 255f;
        float green = ((color >> 8) & 255) / 255f;
        float blue = (color & 255) / 255f;
        double rx = mc.getRenderManager().renderPosX;
        double ry = mc.getRenderManager().renderPosY;
        double rz = mc.getRenderManager().renderPosZ;
        int radius = Math.round(range.getValue());
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            if (throughWalls.getValue()) {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                GL11.glDepthMask(false);
            }
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glLineWidth(2f);
            GL11.glColor4f(red, green, blue, .92f);
            for (BlockPos pos : markers) {
                if (Math.abs(pos.getX() - mc.thePlayer.posX) > radius
                        || Math.abs(pos.getZ() - mc.thePlayer.posZ) > radius
                        || Math.abs(pos.getY() - mc.thePlayer.posY) > VERTICAL_RADIUS
                        || !mc.theWorld.isBlockLoaded(pos, false)) continue;
                double x = pos.getX() - rx;
                double y = pos.getY() - ry;
                double z = pos.getZ() - rz;
                RenderUtils.drawOutlinedBox(new AxisAlignedBB(x + .02, y + .02, z + .02,
                        x + .98, y + .98, z + .98));
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            GlStateManager.resetColor();
        }
    }
}
