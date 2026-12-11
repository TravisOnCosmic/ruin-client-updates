package client.ashido.impl.events.renderer;

import com.google.gson.*;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.util.ResourceLocation;
import java.io.Reader;
import java.util.*;

/** Scoped support for Cosmic model bounds and body-part groups. Vanilla parsing is unchanged. */
public final class CosmicModelSupport {
    private static final ThreadLocal<Boolean> PARSING = new ThreadLocal<>();
    private static final Map<BlockPart,String> PARTS = Collections.synchronizedMap(new WeakHashMap<BlockPart,String>());
    private static final Map<BakedQuad,String> QUADS = Collections.synchronizedMap(new WeakHashMap<BakedQuad,String>());
    private CosmicModelSupport() { }
    public static boolean parsing() { return Boolean.TRUE.equals(PARSING.get()); }

    public static ModelBlock deserialize(Reader reader,ResourceLocation location) {
        if(!CosmicBakedSkins.isModelResource(location))return ModelBlock.deserialize(reader);
        JsonObject json=new JsonParser().parse(reader).getAsJsonObject();
        // Cosmic's Xo display parser accepts the later right-hand names as a
        // fallback. Minecraft 1.8 only knows the legacy names. Keep this alias
        // local to imported skins so vanilla resource-pack parsing is unchanged.
        if(json.has("display")){
            JsonObject display=json.getAsJsonObject("display");
            if(!display.has("thirdperson")&&display.has("thirdperson_righthand"))display.add("thirdperson",display.get("thirdperson_righthand"));
            if(!display.has("firstperson")&&display.has("firstperson_righthand"))display.add("firstperson",display.get("firstperson_righthand"));
        }
        Boolean previous=PARSING.get();
        ModelBlock model;
        PARSING.set(true);
        try { model=ModelBlock.deserialize(json.toString()); }
        finally { if(previous==null)PARSING.remove();else PARSING.set(previous); }
        if(json.has("groups")) for(JsonElement group:json.getAsJsonArray("groups")) assign(group,"UNKNOWN",model.getElements());
        return model;
    }
    private static void assign(JsonElement element,String inherited,List<BlockPart> parts) {
        if(element.isJsonPrimitive()&&element.getAsJsonPrimitive().isNumber()) {
            int index=element.getAsInt();
            if(index>=0&&index<parts.size())PARTS.put(parts.get(index),inherited);
        } else if(element.isJsonObject()) {
            JsonObject group=element.getAsJsonObject();
            String own=group.has("name")?normalize(group.get("name").getAsString()):"UNKNOWN";
            if("UNKNOWN".equals(own))own=inherited;
            if(group.has("children"))for(JsonElement child:group.getAsJsonArray("children"))assign(child,own,parts);
        }
    }
    private static String normalize(String value) {
        String key=value.replace(" ","").replace("_","").toUpperCase(Locale.ROOT);
        return Arrays.asList("CHEST","LEFTARM","RIGHTARM","LEFTLEG","RIGHTLEG").contains(key)?key:"UNKNOWN";
    }
    public static BakedQuad tag(BakedQuad quad,BlockPart part) {
        String region=PARTS.get(part);
        if(region!=null)QUADS.put(quad,region);
        return quad;
    }
    public static String region(BakedQuad quad) { String value=QUADS.get(quad);return value==null?"UNKNOWN":value; }
}
