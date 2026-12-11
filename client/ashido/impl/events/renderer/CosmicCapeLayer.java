package client.ashido.impl.events.renderer;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerCape;

/** Mirrors input.jar's backpack-cape conflict suppression (net.minecraft.client.i_). */
public final class CosmicCapeLayer extends LayerCape {
    public CosmicCapeLayer(RenderPlayer renderer) { super(renderer); }

    @Override
    public void doRenderLayer(AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (CosmicWearableLayer.hasBackpack(player)) return;
        super.doRenderLayer(player, limbSwing, limbSwingAmount, partialTicks,
                            ageInTicks, netHeadYaw, headPitch, scale);
    }
}
