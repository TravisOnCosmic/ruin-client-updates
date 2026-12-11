package client.ashido.impl.commands;

import client.ashido.base.Client;
import client.ashido.base.command.BaseCommand;
import client.ashido.base.verify.emote.CosmicEmoteCatalog;
import client.ashido.impl.events.renderer.CosmicBobjModel;
import client.ashido.impl.events.renderer.CosmicBobjRenderer;
import client.ashido.impl.events.renderer.CosmicEmotePreview;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.util.ChatComponentText;

/**
 * Multiplayer starts use CosmicClient's authenticated packet 16.
 * The server decides whether to accept/relay packet 45; offline previews do not send.
 */
public final class CosmicEmoteCommand extends BaseCommand {
    public CosmicEmoteCommand() {
        setName("cosmicemote");
        setNames(new String[] { "cosmicemote", "cemote" });
    }

    @Override public void execute(String[] args) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        String action = args.length > 1 ? args[1].toLowerCase(java.util.Locale.ROOT) : "list";

        if ("list".equals(action)) {
            feedback("Cosmic protocol emotes (" + CosmicEmoteCatalog.names().size() + "): "
                    + CosmicEmoteCatalog.names());
            feedback("Use .cosmicemote allowed to check your server's permissions.");
            return;
        }
        if ("allowed".equals(action)) {
            NetHandlerPlayClient connection = mc.getNetHandler();
            if (connection == null || !connection.hasCosmicAllowedEmotes()) {
                feedback("Server has not advertised emote permissions (packet 25).");
            } else {
                feedback("Allowed emotes: " + connection.getCosmicAllowedEmotes());
            }
            return;
        }
        if ("status".equals(action)) {
            NetHandlerPlayClient connection = mc.getNetHandler();
            if (connection == null) {
                feedback("Not connected to a server.");
            } else {
                feedback("Packet 25 permissions received: " + connection.hasCosmicAllowedEmotes()
                        + "; allowed emotes: " + connection.getCosmicAllowedEmotes().size());
                feedback("Packet 16 sends and packet 45 receives are logged in latest.log.");
            }
            return;
        }
        if ("stop".equals(action)) {
            CosmicEmotePreview.stop(mc.thePlayer);
            feedback("Stopped local emote display (no stop packet identified).");
            return;
        }
        if ("preview".equals(action) && args.length > 2) {
            String name = args[2];
            CosmicBobjModel model = CosmicBobjRenderer.load("default_simple");
            String animation = model != null && model.actions.containsKey(name)
                    ? name : CosmicEmoteCatalog.toAction(name);
            boolean ok = animation != null && CosmicEmotePreview.play(mc.thePlayer, animation);
            feedback(ok ? "Local-only preview: " + animation
                    : "Unknown BOBJ animation: " + name);
            return;
        }
        if ("force".equals(action) && args.length > 2) {
            String name = CosmicEmoteCatalog.toProtocol(args[2]);
            if (name == null) {
                feedback("Unknown protocol emote: " + args[2]
                        + ". Use .cosmicemote list for valid names.");
                return;
            }
            NetHandlerPlayClient connection = mc.getNetHandler();
            if (connection == null || !connection.sendCosmicEmoteUnchecked(name)) {
                feedback("Could not queue packet 16: Cosmic session inactive or unavailable.");
            } else {
                feedback("Queued packet 16 for " + name
                        + " (client permission check skipped; server may reject it)."
                        + " Watch latest.log for incoming packet 45.");
            }
            return;
        }
        if (("play".equals(action) || "send".equals(action)) && args.length > 2) {
            String name = CosmicEmoteCatalog.toProtocol(args[2]);
            if (name == null) {
                feedback("Not a supported network emote: " + args[2]
                        + ". Use .cosmicemote preview <animation> for local-only BOBJ actions.");
                return;
            }
            NetHandlerPlayClient connection = mc.getNetHandler();
            if (connection == null || !connection.hasCosmicAllowedEmotes()) {
                feedback("Emote session isn't ready or packet 25 hasn't arrived.");
                return;
            }
            if (!connection.isCosmicEmoteAvailable(name)) {
                feedback("Emote not permitted by this server: " + name);
                return;
            }
            if (connection.sendCosmicEmote(name)) {
                feedback("Sent emote request: " + name + " (waiting for server packet 45)");
            } else {
                feedback("Could not send emote request through the Cosmic session.");
            }
            return;
        }
        help();
    }

    private static void feedback(String message) {
        Client.print(message);
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null) {
            mc.thePlayer.addChatMessage(new ChatComponentText("\u00a75[Ruin Cosmic] \u00a77" + message));
        }
    }

    private static void help() {
        feedback(".cosmicemote list | allowed | status | play <name> | force <name> | preview <BOBJ action> | stop");
    }
    @Override public String[] commandArgs() {
        return new String[] { ".cosmicemote list", ".cosmicemote allowed", ".cosmicemote status",
                ".cosmicemote play infinite_dab", ".cosmicemote force infinite_dab", ".cosmicemote preview emote_floss",
                ".cosmicemote stop" };
    }
    @Override public String desc() {
        return "Cosmic authenticated emote packets and local animation preview";
    }
}
