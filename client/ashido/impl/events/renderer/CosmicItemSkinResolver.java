package client.ashido.impl.events.renderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Parsed from CosmicClient kp.a(World, ItemStack); does not guess based on display names. */
public final class CosmicItemSkinResolver {
    private CosmicItemSkinResolver() {}

    public static List<String> getSkinIds(ItemStack stack) {
        List<String> result = new ArrayList<String>();
        if (stack == null || !stack.hasTagCompound()) return result;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag.hasKey("cosmicData", 10)) {
            NBTTagCompound data = tag.getCompoundTag("cosmicData");
            if (data.hasKey("itemSkinType", 8)) {
                String[] ids = data.getString("itemSkinType").split(",");
                for (String id : ids) append(result, id);
                // Some item stacks carry an empty itemSkinType string alongside
                // a legacy cosmetic identifier. Don't hide the valid fallback.
                if (!result.isEmpty()) return result;
            }
        }
        if (tag.hasKey("cosmicType", 8)) append(result, tag.getString("cosmicType"));
        else if (tag.hasKey("joe", 10)) {
            NBTTagCompound joe = tag.getCompoundTag("joe");
            if (joe.hasKey("type", 8)) append(result, joe.getString("type"));
        }
        return result;
    }

    private static void append(List<String> out, String value) {
        if (value == null) return;
        String id = value.trim().toUpperCase(Locale.ROOT);
        if (id.matches("[A-Z0-9_]{2,96}") && !out.contains(id)) out.add(id);
    }

    public static boolean isOmniArmor(ItemStack item) {
        return item != null && item.hasTagCompound() && item.getTagCompound().hasKey("cosmicData", 10)
                && item.getTagCompound().getCompoundTag("cosmicData").getBoolean("omniArmorSet");
    }
}
