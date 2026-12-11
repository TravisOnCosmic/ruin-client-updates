package client.ashido.impl.modules.combat;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.PlayerTickEvent;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.util.MovingObjectPosition;

public class AutoClicker extends BaseModule {
    public static EntityLivingBase entity = null;
    public static SliderValue maximum = new SliderValue("Maximum CPS", 9, 0, 20, 0.5f);
    public static OptionValue dura = new OptionValue("Dura", true);
    public static SliderValue minimum = new SliderValue("Minimum CPS", 9, 0, 20, 0.5f);
    private long nextClickTime;

    public AutoClicker() {
        setType(Type.COMBAT);
        addValue(maximum);
        addValue(minimum);
        addValue(dura);
    }

    @Override
    public void onDisable() {
        resetClicking();
        super.onDisable();
    }

    @EventImpl
    public void onUpdate(PlayerTickEvent e) {
        if (!e.isPre()) return;
        if (e.isCancelled() || mc.thePlayer == null || mc.theWorld == null || mc.playerController == null
                || !mc.inGameHasFocus || mc.currentScreen != null || !mc.thePlayer.isEntityAlive()
                || mc.thePlayer.isSpectator() || mc.getRenderViewEntity() != mc.thePlayer
                || !mc.gameSettings.keyBindAttack.isKeyDown() || mc.thePlayer.isUsingItem()) {
            resetClicking();
            return;
        }

        MovingObjectPosition hit = mc.objectMouseOver;
        float low = Math.min(minimum.getValue(), maximum.getValue());
        float high = Math.max(minimum.getValue(), maximum.getValue());
        if (!Float.isFinite(low) || !Float.isFinite(high) || high <= 0.0F
                || mc.playerController.func_181040_m()
                || (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK)) {
            resetClicking();
            return;
        }

        long now = System.nanoTime();
        if (nextClickTime == 0) {
            // The initial press is handled by Minecraft.
            nextClickTime = now + clickInterval(low, high);
            return;
        }
        if (now < nextClickTime) return;
        // Carry normal tick rounding forward, but discard missed clicks after a stall.
        long interval = clickInterval(low, high);
        nextClickTime = Math.max(now - 50_000_000L, nextClickTime) + interval;

        entity = hit != null && hit.entityHit instanceof EntityLivingBase
                && ((EntityLivingBase) hit.entityHit).isEntityAlive() ? (EntityLivingBase) hit.entityHit : null;
        if (entity != null) {
            // Preserve the original critical packet, also used by KillAura Dura.
            if (mc.thePlayer.onGround && entity.hurtTime < 3 && !mc.thePlayer.isInWater()) {
              mc.thePlayer.sendQueue.addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, false));
            }
            if (dura.getValue()) {
                int hotbar = mc.thePlayer.inventory.currentItem;
                swapDura(hotbar);
                try {
                    mc.thePlayer.swingItem();
                    mc.playerController.attackEntity(mc.thePlayer, entity);
                } finally {
                    swapDura(hotbar);
                }
                mc.thePlayer.swingItem();
                mc.playerController.attackEntity(mc.thePlayer, entity);
            } else {
                mc.thePlayer.swingItem();
                mc.playerController.attackEntity(mc.thePlayer, entity);
            }
        } else {
            mc.thePlayer.swingItem();
        }
    }

    private void resetClicking() {
        nextClickTime = 0;
        entity = null;
    }

    private long clickInterval(float low, float high) {
        double minCps = Math.max(0.5D, Math.min(low, 20.0D));
        double maxCps = Math.max(minCps, Math.min(high, 20.0D));
        double cps = minCps == maxCps ? minCps : ThreadLocalRandom.current().nextDouble(minCps, maxCps);
        return Math.round(1_000_000_000D / cps);
    }

    private void swapDura(int hotbar) {
        mc.thePlayer.sendQueue.addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT));
        swap(9, hotbar);
        mc.thePlayer.sendQueue.addToSendQueue(new C0DPacketCloseWindow());
    }

    static void swap(int slot, int hotbar) {
        mc.playerController.windowClick(mc.thePlayer.inventoryContainer.windowId, slot, hotbar, 2, mc.thePlayer);
    }
}
