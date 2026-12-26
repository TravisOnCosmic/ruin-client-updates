package client.ashido.impl.events.renderer;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
/** Armor set recognition and ARGB palette recovered from p3 + p6. */
public final class CosmicArmorSetTint {
    private static final Map<String,Integer> COLORS = new HashMap<String,Integer>();
    static {
        COLORS.put("ENGINEER", 0xFFFFAA00);
        COLORS.put("PHANTOM", 0xFFFF5555);
        COLORS.put("YETI", 0xFF55FFFF);
        COLORS.put("MOTHER_OF_YIJKI", 0xFFFFFFFF);
        COLORS.put("RANGER", 0xFF55FF55);
        COLORS.put("SUPREME", 0xFFAA0000);
        COLORS.put("DIMENSIONAL_TRAVELER", 0xFFAA00AA);
        COLORS.put("DRAGON_SLAYER", 0xFFFFFF55);
        COLORS.put("KOTH", 0xFF1E90FF);
        COLORS.put("ANCIENT", 0xFF001D1D);
        COLORS.put("WARLORD_PRISONS", 0xFFAA0000);
        COLORS.put("GUARDIAN_PRISONS", 0xFFFFFFFF);
        COLORS.put("GHOST_PRISONS", 0xFFAA00AA);
        COLORS.put("KOTH_PRISONS", 0xFFFFFF55);
        COLORS.put("OBSIDIAN_PRISONS", 0xFF333333);
        COLORS.put("YETI_PRISONS", 0xFF69FFFA);
        COLORS.put("SANTA_PRISONS", 0xFFFF0000);
        COLORS.put("RAIDER_PRISONS", 0xFFFFA500);
        COLORS.put("PLAGUE_DOCTOR_PRISONS", 0xFF04922A);
        COLORS.put("GEOMANCER_PRISONS", 0xFFFFFF55);
        COLORS.put("PVP_OMNI_HACK", 0xFF051037);
    }
    private CosmicArmorSetTint(){}
    public static Integer colorForItem(ItemStack item) {
        if (item == null) return null;
        if (CosmicItemSkinResolver.isOmniArmor(item)) return COLORS.get("PVP_OMNI_HACK");
        if (!item.hasTagCompound()) return null;
        NBTTagCompound tag = item.getTagCompound();
        NBTTagCompound cosmic = tag.getCompoundTag("cosmicData");
        if (cosmic.hasKey("tintColor", 8)) {
            try { return Integer.decode(cosmic.getString("tintColor")); }
            catch (NumberFormatException ignored) { }
        }
        if (!tag.hasKey("display",10)) return null;
        NBTTagCompound display = tag.getCompoundTag("display");
        if (!display.hasKey("Lore",9)) return null;
        NBTTagList lore = display.getTagList("Lore",8);
        for (int i=lore.tagCount()-1;i>=0;i--) {
            String raw=EnumChatFormatting.getTextWithoutFormattingCodes(lore.getStringTagAt(i));
            if(raw == null || raw.indexOf('~')>=0) continue;
            String line=raw.trim();
            if(line.contains("SET BONUS")) {
                String[] parts=line.split("\\s+");
                if(parts.length>0) {
                    String candidate=normalize(parts[0]);
                    if("YIJKI".equals(candidate)) candidate="MOTHER_OF_YIJKI";
                    else if("TRAVELER".equals(candidate)) candidate="DIMENSIONAL_TRAVELER";
                    else if("DRAGON".equals(candidate)) candidate="DRAGON_SLAYER";
                    Integer color=COLORS.get(candidate);
                    if(color!=null) return color;
                }
            }
            if(line.contains("Set Bonus:")) {
                String[] parts=line.split("\\s+");
                StringBuilder label=new StringBuilder();
                for(int j=2;j<parts.length;j++) {
                    if(label.length()>0)label.append('_');
                    label.append(normalize(parts[j]));
                }
                String candidate=label.toString();
                if(!candidate.endsWith("_PRISONS")) candidate+="_PRISONS";
                Integer color=COLORS.get(candidate);
                if(color!=null)return color;
            }
        }
        return null;
    }
    private static String normalize(String s){return s.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_]", "");}
    /** Bring medium-bright set colours up to the vivid palette used by Cosmic. */
    public static int vividColor(int color) {
        int red = (color >> 16) & 255;
        int green = (color >> 8) & 255;
        int blue = color & 255;
        int max = Math.max(red, Math.max(green, blue));
        if (max < 96 || max == 255) return color;
        float scale = 255.0F / max;
        return (color & 0xFF000000) | Math.min(255, Math.round(red * scale)) << 16
                | Math.min(255, Math.round(green * scale)) << 8
                | Math.min(255, Math.round(blue * scale));
    }
    /** Lighten diamond set shading without changing heroic leather or other items. */
    public static int lighterDiamondShade(ItemStack item, int color) {
        if (item == null || !(item.getItem() instanceof ItemArmor)
                || ((ItemArmor) item.getItem()).getArmorMaterial() != ItemArmor.ArmorMaterial.DIAMOND)
            return color;
        int alpha = Math.round(((color >>> 24) & 255) * 0.65F);
        int red = (color >> 16) & 255;
        int green = (color >> 8) & 255;
        int blue = color & 255;
        red += Math.round((255 - red) * 0.30F);
        green += Math.round((255 - green) * 0.30F);
        blue += Math.round((255 - blue) * 0.30F);
        return alpha << 24 | red << 16 | green << 8 | blue;
    }
    public static Integer colorForPlayer(EntityPlayer player){
        for(int slot=3;slot>=0;slot--){
            Integer color=colorForItem(player.getCurrentArmor(slot));
            if(color!=null)return color;
        }
        return null;
    }
    /** Cosmetic model tint, approximated from exact original armor-set colors. */
    public static float[] blendedRgb(Integer color,float intensity){
        if(color==null)return new float[]{1f,1f,1f};
        float strength=Math.max(0f,Math.min(1f,intensity));
        return new float[]{1f-strength + strength*((color>>16)&255)/255f,
                           1f-strength + strength*((color>>8)&255)/255f,
                           1f-strength + strength*(color&255)/255f};
    }
}
