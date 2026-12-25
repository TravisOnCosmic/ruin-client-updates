package client.ashido.impl.modules.render;

import org.lwjgl.opengl.GL11;

import client.ashido.base.event.EventImpl;
import client.ashido.base.render.ui.clickgui.VisualColors;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.impl.events.RenderEvent;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityDropper;
import net.minecraft.tileentity.TileEntityEnderChest;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.tileentity.TileEntityLockable;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;

public class StorageESP extends BaseModule {
	public StorageESP() {
		setType(Type.RENDER);
		setEnabled(true);
	}

	@Override
	public void onEnable() {
		super.onEnable();
	}

	@Override
	public void onDisable() {
		super.onDisable();
	}

	@EventImpl
	public void onRender(RenderEvent.RenderWorldEvent e) {
		if (mc.theWorld == null || mc.thePlayer == null) return;
		// The world event already has the camera transform. Rebuilding it for
		// every chest is expensive and changes the projection mid-render.
		for (final Object o : mc.theWorld.loadedTileEntityList) {
			if (o instanceof TileEntityChest) {
				final TileEntityLockable storage = (TileEntityLockable) o;
				this.drawESPOnStorage(storage, storage.getPos().getX(), storage.getPos().getY(),
						storage.getPos().getZ());
			}
		}
	}

	public void drawESPOnStorage(final TileEntityLockable storage, final double x, final double y, final double z) {
		assert !storage.isLocked();
		final TileEntityChest chest = (TileEntityChest) storage;
		Vec3 vec = new Vec3(0.0, 0.0, 0.0);
		Vec3 vec2 = new Vec3(0.0, 0.0, 0.0);
		if (chest.adjacentChestZNeg != null) {
			vec = new Vec3(x + 0.0625, y, z - 0.9375);
			vec2 = new Vec3(x + 0.9375, y + 0.875, z + 0.9375);
		} else if (chest.adjacentChestXNeg != null) {
			vec = new Vec3(x + 0.9375, y, z + 0.0625);
			vec2 = new Vec3(x - 0.9375, y + 0.875, z + 0.9375);
		} else {
			if (chest.adjacentChestXPos != null || chest.adjacentChestZPos != null) {
				return;
			}
			vec = new Vec3(x + 0.0625, y, z + 0.0625);
			vec2 = new Vec3(x + 0.9375, y + 0.875, z + 0.9375);
		}
		GL11.glPushMatrix();
		pre3D();
		GlStateManager.disableDepth();
		int col = VisualColors.color("StorageESP");
        float red2 = (col >> 16 & 255) / 255.0F;
        float green2 = (col >> 8 & 255) / 255.0F;
        float blue2 = (col & 255) / 255.0F;
		GL11.glColor4f(red2, green2, blue2, 0.3F);
		drawFilledBoundingBox(
				new AxisAlignedBB(vec.xCoord - RenderManager.renderPosX, vec.yCoord - RenderManager.renderPosY,
						vec.zCoord - RenderManager.renderPosZ, vec2.xCoord - RenderManager.renderPosX,
						vec2.yCoord - RenderManager.renderPosY, vec2.zCoord - RenderManager.renderPosZ));
		GL11.glColor4f(0.0f, 0.0f, 0.0f, 1.0f);
		GlStateManager.enableDepth();
		post3D();
		GL11.glPopMatrix();
	}

	public static void pre3D() {
		GL11.glPushMatrix();
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		GL11.glShadeModel(7425);
		GL11.glDisable(3553);
		GL11.glEnable(2848);
		GL11.glDisable(2929);
		GL11.glDisable(2896);
		GL11.glDepthMask(false);
		GL11.glHint(3154, 4354);
	}

	public static void post3D() {
		GL11.glDepthMask(true);
		GL11.glEnable(2929);
		GL11.glDisable(2848);
		GL11.glEnable(3553);
		GL11.glDisable(3042);
		GL11.glPopMatrix();
		GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
	}

	public static void drawFilledBoundingBox(final AxisAlignedBB box) {
		final Tessellator tessellator = Tessellator.getInstance();
		final WorldRenderer worldRenderer = tessellator.getWorldRenderer();
		worldRenderer.begin(7, DefaultVertexFormats.POSITION);
		worldRenderer.pos(box.minX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.maxZ).endVertex();
		tessellator.draw();
		worldRenderer.begin(7, DefaultVertexFormats.POSITION);
		worldRenderer.pos(box.maxX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.minX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.maxZ).endVertex();
		tessellator.draw();
		worldRenderer.begin(7, DefaultVertexFormats.POSITION);
		worldRenderer.pos(box.minX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.minZ).endVertex();
		tessellator.draw();
		worldRenderer.begin(7, DefaultVertexFormats.POSITION);
		worldRenderer.pos(box.minX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.minX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.minZ).endVertex();
		tessellator.draw();
		worldRenderer.begin(7, DefaultVertexFormats.POSITION);
		worldRenderer.pos(box.minX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.minX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.minZ).endVertex();
		tessellator.draw();
		worldRenderer.begin(7, DefaultVertexFormats.POSITION);
		worldRenderer.pos(box.minX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.minY, box.maxZ).endVertex();
		worldRenderer.pos(box.minX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.minX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.minZ).endVertex();
		worldRenderer.pos(box.maxX, box.maxY, box.maxZ).endVertex();
		worldRenderer.pos(box.maxX, box.minY, box.maxZ).endVertex();
		tessellator.draw();
	}
}
