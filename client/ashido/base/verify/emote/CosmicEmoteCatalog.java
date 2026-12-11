package client.ashido.base.verify.emote;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Names registered by CosmicClient input.jar's obfuscated hr.b() method.
 * CStartEmotePacket (ji) transmits ar.d, not the BOBJ action identifier.
 */
public final class CosmicEmoteCatalog {
    private static final Set<String> NAMES = Collections.unmodifiableSet(
            new LinkedHashSet<String>(Arrays.asList(
                    "default", "thinking", "infinite_dab", "hype", "take_the_l",
                    "shrug", "twerk", "orange_justice", "electro_shuffle",
                    "poltergeist", "gangnam_style", "boneless", "stuffed",
                    "jig", "flirt", "clickclack", "corona", "best_mates",
                    "spooky_skeleton", "turkey_vibes")));

    private CosmicEmoteCatalog() { }

    public static Set<String> names() { return NAMES; }

    /** hr.b() marks all of its 20 emotes as persistent except shrug. */
    public static boolean loops(String protocolName) {
        String name = toProtocol(protocolName);
        return name != null && !"shrug".equals(name);
    }

    /** Convert a name or BOBJ name to a Cosmic protocol identifier, if valid. */
    public static String toProtocol(String name) {
        if (name == null) return null;
        String normalized = name.trim();
        if (normalized.startsWith("emote_")) normalized = normalized.substring(6);
        return NAMES.contains(normalized) ? normalized : null;
    }

    /** The action key stored in the original bundled actions.bobj animation library. */
    public static String toAction(String protocolName) {
        // hr.a(String) also recognizes "name:variant" for incoming emotes.
        // ar.a(variant) resolves to the same base action for this JAR.
        if (protocolName == null) return null;
        int colon = protocolName.indexOf(':');
        String baseName = colon < 0 ? protocolName : protocolName.substring(0, colon);
        String normalized = toProtocol(baseName);
        return normalized == null ? null : "emote_" + normalized;
    }
}
