package client.ashido.impl.events.renderer;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.init.Items;
import net.minecraft.util.EnumChatFormatting;
import java.util.regex.Pattern;

/** Original IX forceText metadata, read afresh without modifying server items. */
public final class CosmicItemText {
    // Item names choose layout only. The displayed label still comes solely
    // from the server's forceText field, including explicit clears.
    private static final Pattern COMPACT_HELPER = Pattern.compile(
            "\\b(?:creeper(?:\\s+spawn)?\\s+eggs?|tnt\\s+wands?|black\\s*scrolls?)\\b",
            Pattern.CASE_INSENSITIVE);
    public static final class Label {
        public final String text;
        public final int color;
        public final float xOffset, yOffset;

        private Label(String text, int color, float xOffset, float yOffset) {
            this.text = text;
            this.color = color;
            this.xOffset = xOffset;
            this.yOffset = yOffset;
        }
    }

    private CosmicItemText() { }

    public static Label resolve(ItemStack stack) {
        return resolveMetadata(stack);
    }

    public static Label resolveMetadata(ItemStack stack) {
        if (stack == null || stack.getTagCompound() == null) return null;
        NBTTagCompound data = stack.getTagCompound().getCompoundTag("cosmicData");
        // Explicit clears and malformed server labels must remain authoritative.
        if (data.hasKey("forceText")) return data.hasKey("forceText", 8) ? parse(data.getString("forceText")) : null;
        return null;
    }

    public static boolean compact(ItemStack stack) {
        if (stack == null) return false;
        if (stack.getItem() == Items.spawn_egg && stack.getMetadata() == 50) return true;
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName());
        if (name != null && COMPACT_HELPER.matcher(name).find()) return true;
        if (stack.getItem() == Items.clock) {
            ItemStack rendering = stack;
            NBTTagCompound tag = rendering.getTagCompound();
            if (tag != null && "booster".equalsIgnoreCase(tag.getString("cosmicType"))) return true;
            // Stripped auction previews can omit cosmicType. The visible
            // booster identity affects layout only, never model/text inference.
            if (name != null && name.endsWith(" Booster")) return true;
        }
        return stack.getItem() == Items.book || stack.getItem() == Items.enchanted_book
                || stack.getItem() == Items.experience_bottle
                || stack.getItem() == Items.emerald && name != null && name.startsWith("Soul Gem");
    }

    /** IX @0x2E4E53: NUL-delimited text, decimal ARGB, X, Y. Java's default
     * split drops trailing empty fields; malformed present numbers reject the
     * whole label, and extra fields are ignored. Reject non-finite offsets
     * before they enter the GL matrix, in addition to the original parser. */
    public static Label parse(String value) {
        if (value == null) return null;
        String[] fields = value.split(String.valueOf((char) 0));
        if (fields.length == 0) return null;
        try {
            int color = fields.length >= 2 ? Integer.parseInt(fields[1]) : -1;
            float x = fields.length >= 3 ? Float.parseFloat(fields[2]) : 0;
            float y = fields.length >= 4 ? Float.parseFloat(fields[3]) : 0;
            if (!Float.isFinite(x) || !Float.isFinite(y)) return null;
            return new Label(fields[0], color, x, y);
        } catch (NumberFormatException invalid) {
            return null;
        }
    }
}
