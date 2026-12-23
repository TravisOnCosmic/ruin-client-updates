package client.ashido.impl.events.renderer;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;

/** Original ia/Vz/uL colour selectors, independent of the gV model catalog.
 * A coloured enchantment book retains its normal model: HU draws a separate
 * colour pass. Never infer a model or an effect from an iid or a generic name. */
public final class CosmicItemEffects {
    public static final class Effect {
        /** Vz: the static SRC_ALPHA / ONE colour pass. */
        public final Integer itemColor;
        /** T: the static SRC_COLOR / ONE tint and second animated glint pass. */
        public final Integer setColor;
        private Effect(Integer itemColor, Integer setColor) {
            this.itemColor = itemColor;
            this.setColor = setColor;
        }
    }

    private static final int[] TIERS = {
        0xFFFFFFFF, 0xFF55FFFF, 0xFF0000AA, 0xFFFFFF55,
        0xFFFFAA00, 0xFFAA0000, 0xFF00AAAA, 0xFFFF55FF
    };
    private static final Map<String, Integer> SET_COLORS = setColors();
    private CosmicItemEffects() { }

    public static Effect resolve(ItemStack stack) {
        return resolveMetadata(stack);
    }

    /** Reads current NBT on every call and never edits the server item. */
    public static Effect resolveMetadata(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return null;
        Integer itemColor = itemColor(stack);
        Integer setColor = setColor(stack);
        return itemColor == null && setColor == null ? null : new Effect(itemColor, setColor);
    }

    private static Integer itemColor(ItemStack stack) {
        Item item = stack.getItem();
        String name = stack.getDisplayName();
        boolean recognised = false;
        boolean first = false;
        if (item == Items.paper) recognised = name.endsWith("Randomization Scroll");
        else if (item == Items.book) recognised = loreContains(stack, "Drag n' Drop onto item to enchant.");
        else if (item == Items.glowstone_dust) {
            recognised = name.contains(" Dust");
            first = true;
        } else if (item == Items.sugar) recognised = name.endsWith("Magic Dust");
        else if (item == Items.ender_eye) recognised = name.endsWith("Enchantment Orb");
        else if (item == Items.enchanted_book) {
            recognised = loreContains(stack, "Applicable to:");
            first = true;
        }
        Integer color = recognised ? displayColor(name, first) : null;
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) return color;
        NBTTagCompound clue = root.getCompoundTag("clue");
        if (clue.hasKey("tier")) {
            int tier = clue.getInteger("tier");
            if (tier >= 0 && tier < 6) color = TIERS[tier];
        }
        if (root.hasKey("joePage")) {
            int tier = root.getInteger("joePage");
            if (tier >= 0 && tier < TIERS.length) color = TIERS[tier];
        }
        return color;
    }

    private static boolean loreContains(ItemStack stack, String text) {
        if (stack.getTagCompound() == null) return false;
        NBTTagList lore = stack.getTagCompound().getCompoundTag("display").getTagList("Lore", 8);
        for (int i = 0; i < lore.tagCount(); i++) if (lore.getStringTagAt(i).contains(text)) return true;
        return false;
    }

    /** WU.i takes the first colour/reset, WU.f the last; styles are ignored.
     * WU.byChar uses the literal lower-case enum character, without case folding. */
    private static Integer displayColor(String name, boolean first) {
        Integer result = null;
        for (int i = 0; i + 1 < name.length(); i++) {
            if (name.charAt(i) != '\u00a7') continue;
            char code = name.charAt(i + 1);
            int index = "0123456789abcdef".indexOf(code);
            if (index < 0 && code != 'r') continue;
            if (code == 'r') result = 0xFFFFFFFF;
            else {
                int base = (index >> 3 & 1) * 85;
                int red = (index >> 2 & 1) * 170 + base;
                int green = (index >> 1 & 1) * 170 + base;
                int blue = (index & 1) * 170 + base;
                if (index == 6) red += 85;
                result = 0xFF000000 | red << 16 | green << 8 | blue;
            }
            if (first) return result;
        }
        return result;
    }

    private static Integer setColor(ItemStack stack) {
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) return null;
        NBTTagCompound cosmic = root.getCompoundTag("cosmicData");
        // ia.y uses Integer.decode on getString; alpha is part of the server
        // value and must not be replaced with 255. Invalid strings retain uL.
        if (cosmic.hasKey("tintColor")) {
            try { return Integer.decode(cosmic.getString("tintColor")); }
            catch (NumberFormatException ignored) { }
        }
        // An explicit false omni flag also returns immediately in uL.a.
        if (cosmic.hasKey("omniArmorSet"))
            return cosmic.getBoolean("omniArmorSet") ? SET_COLORS.get("PVP_OMNI_HACK") : null;
        // Original uL scans the displayed tooltip backwards, returning from
        // the first matching header even when its enum name is unknown.
        List<String> tooltip = stack.getTooltip(null, false);
        for (int i = tooltip.size() - 1; i >= 0; i--) {
            String line = tooltip.get(i);
            if (line.contains("~")) continue;
            if (line.contains("SET BONUS")) {
                String[] words = line.split(" ");
                String type = EnumChatFormatting.getTextWithoutFormattingCodes(words[0]);
                if ("YIJKI".equals(type)) type = "MOTHER_OF_YIJKI";
                else if ("TRAVELER".equals(type)) type = "DIMENSIONAL_TRAVELER";
                else if ("DRAGON".equalsIgnoreCase(type)) type = "DRAGON_SLAYER";
                return SET_COLORS.get(type);
            }
            if (line.contains("Set Bonus:")) {
                String[] words = EnumChatFormatting.getTextWithoutFormattingCodes(line).split(" ");
                StringBuilder type = new StringBuilder();
                for (int j = 2; j < words.length; j++) {
                    if (j > 2) type.append('_');
                    type.append(words[j].toUpperCase(Locale.ROOT));
                }
                return SET_COLORS.get(type.append("_PRISONS").toString());
            }
        }
        return null;
    }

    private static Map<String, Integer> setColors() {
        Map<String, Integer> colors = new HashMap<>();
        colors.put("ENGINEER", 0xFFFFAA00);
        colors.put("PHANTOM", 0xFFFF5555);
        colors.put("YETI", 0xFF55FFFF);
        colors.put("MOTHER_OF_YIJKI", 0xFFFFFFFF);
        colors.put("RANGER", 0xFF55FF55);
        colors.put("SUPREME", 0xFFAA0000);
        colors.put("DIMENSIONAL_TRAVELER", 0xFFAA00AA);
        colors.put("DRAGON_SLAYER", 0xFFFFFF55);
        colors.put("KOTH", 0xFF1E90FF);
        colors.put("ANCIENT", 0xFF001D1D);
        colors.put("MUTANT", 0xFFE63C8B);
        colors.put("WARLORD_PRISONS", 0xFFAA0000);
        colors.put("GUARDIAN_PRISONS", 0xFFFFFFFF);
        colors.put("GHOST_PRISONS", 0xFFAA00AA);
        colors.put("KOTH_PRISONS", 0xFFFFFF55);
        colors.put("OBSIDIAN_PRISONS", 0xFF333333);
        colors.put("YETI_PRISONS", 0xFF69FFFA);
        colors.put("SANTA_PRISONS", 0xFFFF0000);
        colors.put("RAIDER_PRISONS", 0xFFFFA500);
        colors.put("PLAGUE_DOCTOR_PRISONS", 0xFF04922A);
        colors.put("GEOMANCER_PRISONS", 0xFFFFFF55);
        colors.put("DEMOLITION_EXPERT_PRISONS", 0xFFC70404);
        colors.put("LUNACY_PRISONS", 0xFF814AF7);
        colors.put("UNDERLING_PRISONS", 0xFF186416);
        colors.put("PVP_OMNI_HACK", 0xFF051037);
        return Collections.unmodifiableMap(colors);
    }
}
