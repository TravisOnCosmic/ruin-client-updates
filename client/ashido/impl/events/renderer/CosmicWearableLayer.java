package client.ashido.impl.events.renderer;

import client.ashido.base.render.GlintSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;

/** Worn models use Cosmic's HEAD display transform. Called once from the shared
 * living renderer for every biped, independently of renderer-specific layers. */
public final class CosmicWearableLayer {
    private CosmicWearableLayer() { }

    public static boolean matchesSlot(String category, int armorIndex) {
        return armorIndex == 3 && "HELM".equals(category)
                || armorIndex == 2 && ("CHEST".equals(category) || "BACKPACK".equals(category) || "AMULET".equals(category))
                || armorIndex == 1 && "BELT".equals(category)
                || armorIndex == 0 && "BOOTS".equals(category);
    }

    public static boolean replacesArmor(EntityLivingBase entity, ItemStack stack, int armorIndex) {
        if (entity == null || (armorIndex != 0 && armorIndex != 3)) return false;
        ModelManager manager = manager();
        for (CosmicBakedSkins.Skin skin : CosmicBakedSkins.resolve(stack)) {
            if (matchesSlot(skin.category, armorIndex) && CosmicBakedSkins.getModel(skin, manager) != null) return true;
        }
        return false;
    }

    public static boolean hasBackpack(EntityLivingBase entity) {
        if (entity == null) return false;
        for (CosmicBakedSkins.Skin skin : CosmicBakedSkins.resolve(entity.getCurrentArmor(2))) {
            if ("BACKPACK".equals(skin.category) && CosmicBakedSkins.getModel(skin, manager()) != null) return true;
        }
        return false;
    }

    private static ModelManager manager() {
        return Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getModelManager();
    }

    public static void render(RendererLivingEntity<?> renderer, EntityLivingBase player, float scale) {
        if (!(renderer.getMainModel() instanceof ModelBiped)
                || player instanceof EntityPlayer && ((EntityPlayer)player).isSpectator()) return;
        ModelBiped body = (ModelBiped) renderer.getMainModel();
        boolean allowGlint = GlintSettings.renderArmorGlint(player);
        for (int slot = 3; slot >= 0; slot--) {
            ItemStack stack = player.getCurrentArmor(slot);
            for (CosmicBakedSkins.Skin skin : skinsFor(player, slot)) {
                IBakedModel model = CosmicBakedSkins.getModel(skin, manager());
                if (model == null) continue;
                if (skin.regions != null) model = CosmicBakedSkins.filter(model, skin.regions);
                GlStateManager.pushMatrix();
                try {
                    if (body.isChild) {
                        float size = slot == 3 ? 0.7F : 0.5F;
                        GlStateManager.scale(size, size, size);
                        GlStateManager.translate(0, (slot == 3 ? 16 : 24) * scale, 0);
                    } else if (player.isSneaking()) GlStateManager.translate(0, 0.2F, 0);
                    if (slot == 3) {
                        body.bipedHead.postRender(0.0625F);
                        GlStateManager.translate(0, -0.25F, 0);
                        GlStateManager.rotate(180, 0, 1, 0);
                        GlStateManager.scale(0.625F, -0.625F, -0.625F);
                    } else if (slot == 0) {
                        if (player.isSneaking()) GlStateManager.translate(0, -0.18F, 0.25F);
                        boolean grouped = hasRegion(model, "LEFTLEG") || hasRegion(model, "RIGHTLEG");
                        if (grouped) {
                            drawLeg(stack, skin, model, body.bipedLeftLeg, "LEFTLEG", allowGlint);
                            drawLeg(stack, skin, model, body.bipedRightLeg, "RIGHTLEG", allowGlint);
                            draw(stack, CosmicBakedSkins.filter(model, "UNKNOWN"), allowGlint);
                            continue;
                        }
                        GlStateManager.translate(0, 0.75F, 0);
                    } else if (player.isSneaking()) {
                        if ("BELT".equals(skin.category)) {
                            GlStateManager.rotate(30, 1, 0, 0);
                            GlStateManager.translate(0, -0.05F, -0.05F);
                        } else if ("BACKPACK".equals(skin.category) || "AMULET".equals(skin.category)) {
                            GlStateManager.rotate(25, 1, 0, 0);
                            GlStateManager.translate(0, 0, -0.03F);
                        }
                    }
                    draw(stack, model, allowGlint);
                } finally { GlStateManager.popMatrix(); }
            }
        }
    }

    private static void drawLeg(ItemStack stack, CosmicBakedSkins.Skin skin, IBakedModel model,
            net.minecraft.client.model.ModelRenderer leg, String region, boolean allowGlint) {
        GlStateManager.pushMatrix();
        try {
            if ("HALLOWEEN_2021_BOOTS".equals(skin.name))
                GlStateManager.translate("LEFTLEG".equals(region) ? -0.03F : 0.03F, 0, 0);
            GlStateManager.translate(0, 0.75F, 0);
            // The original renderer converts its animated leg angles with factor 55.
            GlStateManager.rotate(leg.rotateAngleX * 55, 1, 0, 0);
            GlStateManager.rotate(leg.rotateAngleY * 55, 0, 1, 0);
            GlStateManager.rotate(leg.rotateAngleZ * 55, 0, 1, 1);
            draw(stack, CosmicBakedSkins.filter(model, region), allowGlint);
        } finally { GlStateManager.popMatrix(); }
    }

    private static boolean hasRegion(IBakedModel model, String region) {
        for (net.minecraft.client.renderer.block.model.BakedQuad quad : model.getGeneralQuads())
            if (region.equals(CosmicModelSupport.region(quad))) return true;
        for (EnumFacing face : EnumFacing.values())
            for (net.minecraft.client.renderer.block.model.BakedQuad quad : model.getFaceQuads(face))
                if (region.equals(CosmicModelSupport.region(quad))) return true;
        return false;
    }

    private static void draw(ItemStack stack, IBakedModel model, boolean allowGlint) {
        GlStateManager.color(1, 1, 1, 1);
        if (!model.getGeneralQuads().isEmpty()) {
            Minecraft.getMinecraft().getRenderItem().renderCosmicSkin(stack, model, allowGlint);
            return;
        }
        for (EnumFacing face : EnumFacing.values()) if (!model.getFaceQuads(face).isEmpty()) {
            Minecraft.getMinecraft().getRenderItem().renderCosmicSkin(stack, model, allowGlint);
            return;
        }
    }

    /** Resolve equipped metadata for every living entity, including the local player. */
    public static java.util.List<CosmicBakedSkins.Skin> skinsFor(EntityLivingBase entity, int slot) {
        java.util.List<CosmicBakedSkins.Skin> result = new java.util.ArrayList<>();
        for (CosmicBakedSkins.Skin skin : CosmicBakedSkins.resolve(entity.getCurrentArmor(slot)))
            if (matchesSlot(skin.category, slot)) result.add(skin);
        return result;
    }
}
