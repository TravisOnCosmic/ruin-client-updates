package client.ashido.impl.events.renderer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import client.ashido.base.verify.emote.CosmicEmoteCatalog;
import net.minecraft.client.entity.AbstractClientPlayer;

/** Draws local test emotes and server-authorized emotes for any loaded player. */
public final class CosmicEmotePreview {
    private static final class Playing {
        final String action;
        final int startTick;
        final boolean looping;
        double lastX, lastY, lastZ;
        Playing(String action, AbstractClientPlayer player, boolean looping) {
            this.action = action;
            this.startTick = player.ticksExisted;
            this.looping = looping;
            this.lastX = player.posX;
            this.lastY = player.posY;
            this.lastZ = player.posZ;
        }
    }
    // The game/render thread owns this map. Network packets are marshalled to it.
    private static final Map<UUID, Playing> ACTIVE = new HashMap<UUID, Playing>();
    private CosmicEmotePreview() { }

    /** Offline preview of any bundled animation, including non-network actions. */
    public static boolean play(AbstractClientPlayer player, String action) {
        if (player == null || action == null) return false;
        CosmicBobjModel model = CosmicBobjRenderer.load("default_simple");
        if (model == null || !model.actions.containsKey(action)) return false;
        // Emote previews repeat just like server-authorized persistent emotes.
        // Non-emote BOBJ actions and shrug remain single-shot previews.
        boolean loop = action.startsWith("emote_") && !"emote_shrug".equals(action);
        ACTIVE.put(player.getUniqueID(), new Playing(action, player, loop));
        return true;
    }

    /** Called only for ID 45 emotes dispatched by the authenticated Cosmic server. */
    public static boolean playFromServer(AbstractClientPlayer player, String name) {
        String action = CosmicEmoteCatalog.toAction(name);
        if (player == null || action == null) return false;
        CosmicBobjModel model = CosmicBobjRenderer.load("default_simple");
        if (model == null || !model.actions.containsKey(action)) return false;
        ACTIVE.put(player.getUniqueID(), new Playing(action, player, CosmicEmoteCatalog.loops(name)));
        return true;
    }

    public static void stop(AbstractClientPlayer player) {
        if (player != null) ACTIVE.remove(player.getUniqueID());
    }
    public static void clear() { ACTIVE.clear(); CosmicBobjRenderer.clearCache(); }
    public static boolean isActive(AbstractClientPlayer player) {
        return player != null && ACTIVE.containsKey(player.getUniqueID());
    }

    /** Called in RenderPlayer instead of the vanilla player mesh, not as a layer. */
    public static boolean renderIfPlaying(AbstractClientPlayer player, float partialTicks) {
        Playing p = player == null ? null : ACTIVE.get(player.getUniqueID());
        if (p == null) return false;
        CosmicBobjModel model = CosmicBobjRenderer.load("default_simple");
        CosmicBobjModel.Action action = model == null ? null : model.actions.get(p.action);
        if (action == null) { stop(player); return false; }
        float frame = player.ticksExisted - p.startTick + partialTicks;
        // Cancel persistent emotes on meaningful actor movement, not tiny server
        // position corrections, bounding-box adjustments or interpolation jitter.
        // The original 0.015-block per-render threshold cut off almost every
        // emote after one animation cycle on active multiplayer servers.
        if (p.looping) {
            double dx = player.posX - p.lastX;
            double dy = player.posY - p.lastY;
            double dz = player.posZ - p.lastZ;
            if (dx * dx + dy * dy + dz * dz > 0.0625D) {
                stop(player);
                return false;
            }
            if (action.lastFrame > 0.0F) frame = frame % action.lastFrame;
        } else if (frame > action.lastFrame) {
            stop(player); return false;
        }
        return CosmicBobjRenderer.drawPreview(player, p.action, frame);
    }
}
