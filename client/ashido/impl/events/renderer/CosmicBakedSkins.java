package client.ashido.impl.events.renderer;

import com.google.gson.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import org.apache.logging.log4j.LogManager;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Static catalog and metadata selection. Does not authenticate or change items. */
public final class CosmicBakedSkins {
    public static final class Skin {
        public String name, category, model;
        public String[] pulls;
        public String[] regions;
        public ModelResourceLocation location() { return locationForModel(model); }
    }

    private static final Map<String, Skin> CATALOG = load();
    private static final Set<IBakedModel> SKIN_MODELS = Collections.newSetFromMap(new WeakHashMap<IBakedModel,Boolean>());
    private static final Map<String, String> CRATES = new HashMap<>();
    static {
        String[] legacy = {"JULY_20", "AUGUST_20", "HALLOWEEN_20", "BLACK_FRIDAY_20", "CHRISTMAS_20", "VALENTINES_21", "SPRING_21", "SUMMER_21", "JULY_21", "BACK_TO_SCHOOL_21", "HALLOWEEN_21", "THANKSGIVING_21", "CHRISTMAS_21", "VALENTINES_22", "SPRING_22", "SPRING_23", "EASTER_22", "EASTER_23", "MEMORIALDAY_22", "SUMMER_23", "JULY_22", "BACK_TO_SCHOOL_22", "HALLOWEEN_22", "THANKSGIVING_22", "CHRISTMAS_22", "VALENTINES_23"};
        String[] skins = {"COSMICCRATE", "BACK_TO_DOOMSDAY", "HALLOWEEN_2020", "THANKSGIVING_2020", "CHRISTMAS_2020", "VALENTINE_2021", "SPRING_BREAK_2021", "SUMMER_2021", "JULY_2021", "BACK_TO_SCHOOL_2021", "HALLOWEEN_2021", "THANKSGIVING_2021", "CHRISTMAS_2021", "VALENTINES_2022", "SPRING_BREAK_2022", "SPRING_BREAK_2022", "EASTER_2022", "EASTER_2022", "MEMORIALDAY_2022", "MEMORIALDAY_2022", "JULY_2022", "BACK_TO_SCHOOL_2022", "HALLOWEEN_2022", "THANKSGIVING_2022", "CHRISTMAS_2022", "VALENTINES_2023"};
        for (int i = 0; i < legacy.length; i++) CRATES.put(legacy[i], skins[i]);
    }
    private CosmicBakedSkins() { }

    private static Map<String, Skin> load() {
        Map<String, Skin> result = new LinkedHashMap<>();
        try (InputStream stream = CosmicBakedSkins.class.getResourceAsStream("/assets/minecraft/cosmic/skin-catalog.json")) {
            if (stream == null) throw new IOException("Missing Cosmic skin catalog");
            Skin[] rows = new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), Skin[].class);
            for (Skin row : rows) result.put(row.name, row);
        } catch (IOException | RuntimeException e) {
            LogManager.getLogger().error("Unable to load Cosmic item skins", e);
        }
        return Collections.unmodifiableMap(result);
    }

    public static Collection<Skin> catalog() { return CATALOG.values(); }

    private static ModelResourceLocation locationForModel(String path) {
        return new ModelResourceLocation("cosmic_skin/" + path, "inventory");
    }

    /** Registration always runs, allowing a later module toggle without a reload. */
    public static void registerModels(ModelBakery bakery) {
        Set<String> models = new LinkedHashSet<>();
        for (Skin skin : CATALOG.values()) {
            models.add(skin.model);
            if (skin.pulls != null) Collections.addAll(models, skin.pulls);
        }
        for (String path : models) {
            net.minecraft.util.ResourceLocation file = new net.minecraft.util.ResourceLocation("item/" + path);
            bakery.loadCosmicItemModel("cosmic_skin/" + path, file);
        }
    }

    public static boolean isModelResource(net.minecraft.util.ResourceLocation location) {
        if (!"minecraft".equals(location.getResourceDomain())) return false;
        String path = location.getResourcePath();
        if (path.startsWith("models/")) path = path.substring(7);
        if (path.endsWith(".json")) path = path.substring(0, path.length() - 5);
        if (path.startsWith("item/")) path = path.substring(5);
        for (Skin skin : CATALOG.values()) {
            if (skin.model.equals(path)) return true;
            if (skin.pulls != null) for (String pull : skin.pulls) if (pull.equals(path)) return true;
        }
        return false;
    }

    public static List<Skin> resolve(ItemStack stack) {
        return resolveMetadata(stack);
    }

    /** Separate from the UI toggle for deterministic offline tests. */
    public static List<Skin> resolveMetadata(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return Collections.emptyList();
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null) {
            List<Skin> found = lookup(stack, CRATES.get(tag.getString("joeCrate")));
            if (!found.isEmpty()) return found;
            NBTTagCompound cosmic = tag.getCompoundTag("cosmicData");
            String custom = cosmic.getString("customTexture");
            if ("spooky_serum".equalsIgnoreCase(custom)) custom = "SPOOKY_SERUM";
            if ("blood_bag".equalsIgnoreCase(custom)) custom = "HALLOWEEN_2021_BLOODBAG";
            found = lookup(stack, custom);
            if (!found.isEmpty()) return found;
            // A present comma-list is authoritative, including an empty/invalid list.
            if (cosmic.hasKey("itemSkinType", 8)) {
                found = lookupList(stack, cosmic.getString("itemSkinType"));
                if (!found.isEmpty() || !cosmic.getString("itemSkinType").trim().isEmpty()) return found;
            }
            NBTTagCompound block = cosmic.getCompoundTag("customBlockData");
            if (block.hasKey("type", 8)) return lookupList(stack, block.getString("type"));
            String type = tag.getString("cosmicType");
            if ("cosmicCrate".equals(type)) {
                type = cosmic.getString("cosmicCrateVersion");
                if ("JULY_2020".equals(type)) type = "COSMICCRATE";
            }
            found = lookup(stack, type);
            if (!found.isEmpty()) return found;
            found = lookup(stack, tag.getCompoundTag("joe").getString("type"));
            if (!found.isEmpty()) return found;
            if (tag.getInteger("joeRank") == 6 && stack.getItem() == Item.getItemFromBlock(Blocks.dragon_egg)) {
                return lookup(stack, "PRESIDENTIAL_LETTER");
            }
        }
        if (stack.getItem() == Item.getItemFromBlock(Blocks.mob_spawner)) {
            int[] ids = {50,51,52,54,55,56,57,58,59,61,62,90,91,92,93,95,96,97,99,101};
            String[] names = {"CREEPER", "SKELETON", "SPIDER", "ZOMBIE", "SLIME", "GHAST", "PIG_ZOMBIE", "ENDERMAN", "CAVE", "BLAZE", "MAGMA_CUBE", "PIG", "SHEEP", "COW", "CHICKEN", "WOLF", null, "SNOW_GOLEM", "IRON_GOLEM", "RABBIT"};
            for (int i=0;i<ids.length;i++) if (stack.getMetadata()==ids[i] && names[i]!=null) return lookup(stack,names[i]+"_SPAWNER");
            if (stack.getMetadata()==96) return lookup(stack,"MOOSHROOM_SPAWNER");
        }
        return Collections.emptyList();
    }

    private static List<Skin> lookupList(ItemStack stack, String values) {
        List<Skin> result = new ArrayList<>();
        for (String value : values.split(",")) result.addAll(lookup(stack, value));
        return Collections.unmodifiableList(result);
    }
    private static List<Skin> lookup(ItemStack stack, String value) {
        Skin skin = value == null ? null : CATALOG.get(value.trim().toUpperCase(Locale.ROOT));
        // Cosmic's NBT resolver is independent of the allowed base items used
        // when registering variants. Menus commonly put tool skins on paper.
        return skin != null ? Collections.singletonList(skin) : Collections.<Skin>emptyList();
    }
    public static IBakedModel getModel(Skin skin, ModelManager manager) {
        IBakedModel model=manager.getModel(skin.location());
        if(model==null || model==manager.getMissingModel())return null;
        SKIN_MODELS.add(model);
        return model;
    }
    public static boolean isSkinModel(IBakedModel model) { return model instanceof Combined || SKIN_MODELS.contains(model); }
    /** Each skin keeps its own JSON display transform rather than sharing the first. */
    public static List<IBakedModel> passes(IBakedModel model) {
        if (model instanceof Combined && ((Combined)model).regions==null) return ((Combined)model).models;
        return Collections.singletonList(model);
    }
    public static IBakedModel selectModel(ItemStack stack, IBakedModel fallback, ModelManager manager, EntityLivingBase entity) {
        List<IBakedModel> models=new ArrayList<>();
        for (Skin skin:resolve(stack)) {
            IBakedModel model=getModel(skin,manager);
            if (skin.pulls!=null && skin.pulls.length==3 && entity instanceof EntityPlayer && ((EntityPlayer)entity).getItemInUse()==stack) {
                int ticks=stack.getMaxItemUseDuration()-((EntityPlayer)entity).getItemInUseCount();
                int stage=bowStage(ticks);
                if(stage>=0) { IBakedModel pull=manager.getModel(locationForModel(skin.pulls[stage])); if(pull!=manager.getMissingModel()){model=pull;SKIN_MODELS.add(pull);} }
            }
            if(model!=null) models.add(skin.regions==null?model:filter(model,skin.regions));
        }
        return models.isEmpty()?fallback:models.size()==1?models.get(0):new Combined(models,null);
    }
    public static int bowStage(int ticks) { return ticks>=18?2:ticks>13?1:ticks>0?0:-1; }
    public static IBakedModel filter(IBakedModel model,String... regions) { return new Combined(Collections.singletonList(model),new HashSet<>(Arrays.asList(regions))); }

    private static final class Combined implements IBakedModel {
        private final List<IBakedModel> models;
        private final Set<String> regions;
        Combined(List<IBakedModel> models,Set<String> regions){this.models=models;this.regions=regions;}
        private List<BakedQuad> quads(EnumFacing face) {
            List<BakedQuad> result=new ArrayList<>();
            for(IBakedModel model:models) for(BakedQuad quad:face==null?model.getGeneralQuads():model.getFaceQuads(face)) if(regions==null||regions.contains(CosmicModelSupport.region(quad)))result.add(quad);
            return result;
        }
        public List<BakedQuad> getFaceQuads(EnumFacing face){return quads(face);}
        public List<BakedQuad> getGeneralQuads(){return quads(null);}
        public boolean isAmbientOcclusion(){return models.get(0).isAmbientOcclusion();}
        public boolean isGui3d(){return true;}
        public boolean isBuiltInRenderer(){return false;}
        public TextureAtlasSprite getParticleTexture(){return models.get(0).getParticleTexture();}
        public ItemCameraTransforms getItemCameraTransforms(){return models.get(0).getItemCameraTransforms();}
    }
}
