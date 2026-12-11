package client.ashido.impl.events.renderer;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import client.ashido.impl.modules.render.HUD;

public class CosmeticTopHat extends CosmeticBase {

	private final ModelTopHat modelTopHat;
	private static final ResourceLocation TEXTURE = new ResourceLocation("textures/menu/hat.png");

	public CosmeticTopHat(RenderPlayer renderPlayer) {
		super(renderPlayer);
		modelTopHat = new ModelTopHat(renderPlayer);

	}

	@Override
	public void render(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTicks,
			float ageInTicks, float headYaw, float headPitch, float scale) {
		if (!CosmeticController.shouldRenderTopHat(player)) return;
		final int previousTexture = GlStateManager.getBoundTexture();
		GlStateManager.pushMatrix();
		try {
			playerRenderer.bindTexture(TEXTURE);
			if (player.isSneaking()) GlStateManager.translate(0, 0.225D, 0);
			float[] color = CosmeticController.getTopHatColor(player);
			GlStateManager.color(color[0], color[1], color[2], 1f);
			modelTopHat.render(player, limbSwing, limbSwingAmount, ageInTicks, headYaw, headPitch, scale);
		} finally {
			GlStateManager.color(1f, 1f, 1f, 1f);
			GlStateManager.popMatrix();
			GlStateManager.bindTexture(previousTexture);
		}
	}

	private class ModelTopHat extends CosmeticModelBase {

		private ModelRenderer rim;
		private ModelRenderer point;

		public ModelTopHat(RenderPlayer player) {
			super(player);
			rim = new ModelRenderer(playerModel, 0, 0);
			rim.addBox(-5.5F, -9F, -5.5F, 11, 2, 11);
			point = new ModelRenderer(playerModel, 0, 13);
			point.addBox(-3.5F, -17, -3.5F, 7, 8, 7);
		}

		@Override
		public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw,
				float headPitch, float scale) {
			if (HUD.tophat.getValue()) {
			rim.rotateAngleX = playerModel.bipedHead.rotateAngleX;
			rim.rotateAngleY = playerModel.bipedHead.rotateAngleY;
			rim.rotationPointX = 0.0F;
			rim.rotationPointY = 0.0F;
			rim.render(scale);

			point.rotateAngleX = playerModel.bipedHead.rotateAngleX;
			point.rotateAngleY = playerModel.bipedHead.rotateAngleY;
			point.rotationPointX = 0.0F;
			point.rotationPointY = 0.0F;
			point.render(scale);
			}

		}

		@Override
		public void doRenderLayer(AbstractClientPlayer entitylivingbaseIn, float p_177141_2_, float p_177141_3_,
				float partialTicks, float p_177141_5_, float p_177141_6_, float p_177141_7_, float scale) {

		}

		@Override
		public boolean shouldCombineTextures() {
			return false;
		}

	}

}
