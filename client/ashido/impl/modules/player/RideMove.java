package client.ashido.impl.modules.player;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.impl.events.GameTickEvent;
import client.ashido.impl.events.PacketEvent;
import net.minecraft.entity.Entity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.client.C0CPacketInput;
import net.minecraft.network.play.server.S1BPacketEntityAttach;

/** Lets the client walk away from a mount without asking the server to dismount. */
public final class RideMove extends BaseModule {
    private Entity mount;

    public RideMove() {
        setType(Type.PLAYER);
        setName("RideMove");
    }

    @Override
    public void onDisable() {
        restoreMount();
        super.onDisable();
    }

    @EventImpl
    public void onGameTick(GameTickEvent event) {
        if (mc.thePlayer == null || mc.theWorld == null) {
            mount = null;
            return;
        }

        if (mount != null && (mount.isDead || mc.theWorld.getEntityByID(mount.getEntityId()) != mount)) {
            mount = null;
        }

        Entity ridden = mc.thePlayer.ridingEntity;
        if (ridden == null) return;
        if (mount != null && mount != ridden) mount = null;
        mount = ridden;

        // Only the local entity links change. No dismount action is sent.
        mc.thePlayer.ridingEntity = null;
        if (ridden.riddenByEntity == mc.thePlayer) ridden.riddenByEntity = null;
    }

    @EventImpl
    public void onPacket(PacketEvent event) {
        if (mc.thePlayer == null) return;

        if (event.isIncoming() && event.getPacket() instanceof S1BPacketEntityAttach) {
            S1BPacketEntityAttach attach = (S1BPacketEntityAttach) event.getPacket();
            if (attach.getLeash() == 0 && attach.getEntityId() == mc.thePlayer.getEntityId()) {
                // The server has ended or changed the mount; never restore a stale one.
                if (mount != null && attach.getVehicleEntityId() != mount.getEntityId()) mount = null;
            }
            return;
        }

        if (!event.isOutgoing() || (mount == null && mc.thePlayer.ridingEntity == null)) return;

        if (event.getPacket() instanceof C0CPacketInput) {
            C0CPacketInput input = (C0CPacketInput) event.getPacket();
            if (input.isSneaking()) {
                event.setPacket(new C0CPacketInput(input.getStrafeSpeed(), input.getForwardSpeed(),
                        input.isJumping(), false));
            }
        } else if (event.getPacket() instanceof C0BPacketEntityAction) {
            C0BPacketEntityAction action = (C0BPacketEntityAction) event.getPacket();
            if (action.getAction() == C0BPacketEntityAction.Action.START_SNEAKING) event.setCancelled(true);
        } else if (event.getPacket() instanceof C03PacketPlayer) {
            // A mounted server ignores walking positions; avoid sending the local walk to it.
            event.setPacket(new C03PacketPlayer.C05PacketPlayerLook(mc.thePlayer.rotationYaw,
                    mc.thePlayer.rotationPitch, mc.thePlayer.onGround));
        }
    }

    private void restoreMount() {
        Entity previousMount = mount;
        mount = null;
        if (previousMount != null && mc.thePlayer != null && mc.theWorld != null
                && !previousMount.isDead && mc.theWorld.getEntityByID(previousMount.getEntityId()) == previousMount
                && mc.thePlayer.ridingEntity == null) {
            mc.thePlayer.mountEntity(previousMount);
        }
    }
}
