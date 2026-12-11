package client.ashido.impl.waypoint;

import client.ashido.base.verify.packet.impl.PingAlliesPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/** Shared crosshair targeting and packet send for the PingAllies module and optional command. */
public final class CosmicPingActions {
    private CosmicPingActions() { }

    public static boolean sendAtCrosshair(boolean allies) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null) return false;
        Vec3 point = crosshairPoint(mc);
        if (point == null) return false;
        return send(point.xCoord, point.yCoord, point.zCoord, allies);
    }


    /** Resolve the exact aim point once when a user triggers a ping or load test. */
    public static Vec3 crosshairPoint(Minecraft mc) {
        if (mc.theWorld == null || mc.thePlayer == null) return null;
        Vec3 point = null;
        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY
                && hit.entityHit != null) {
            point = new Vec3(hit.entityHit.posX, hit.entityHit.posY + hit.entityHit.height * .5d,
                    hit.entityHit.posZ);
        }
        if (point == null) {
            MovingObjectPosition block = mc.thePlayer.rayTrace(100d, 1f);
            if (block != null) point = block.hitVec;
        }
        if (point == null) {
            Vec3 look = mc.thePlayer.getLook(1f);
            point = new Vec3(mc.thePlayer.posX + look.xCoord * 60d,
                    mc.thePlayer.posY + mc.thePlayer.getEyeHeight() + look.yCoord * 60d,
                    mc.thePlayer.posZ + look.zCoord * 60d);
        }
        return point;
    }

    public static boolean send(double x, double y, double z, boolean allies) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return false;
        if (!PingAlliesPacket.valid(x, y, z)) {
            feedback("Invalid ping coordinates.");
            return false;
        }
        NetHandlerPlayClient connection = mc.getNetHandler();
        if (connection == null || !connection.isCosmicPingAvailable()) {
            feedback("Ping unavailable: server Cosmic session not authenticated.");
            return false;
        }
        // sendCosmicPing means packet submission, not server confirmation or delivery.
        if (!connection.sendCosmicPing(x, y, z, mc.thePlayer.dimension, allies)) {
            feedback("Could not submit Cosmic Ping Allies packet.");
            return false;
        }
        feedback((allies ? "Allies" : "Faction") + " ping sent to server: "
                + (int)x + ", " + (int)y + ", " + (int)z);
        return true;
    }

    public static void feedback(String message) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null)
            mc.thePlayer.addChatMessage(new ChatComponentText("\u00a7d[Ruin Ping] \u00a77" + message));
    }
}
