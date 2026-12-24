package client.ashido.impl.modules.player;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.GameTickEvent;

/** Re-requests the equipped Cosmic emote while walking or strafing. */
public final class TakeTheL extends BaseModule {
    private final SliderValue interval = new SliderValue("Interval (ms)", 500f, 250f, 2000f, 50f);
    private long lastAttemptNanos;

    public TakeTheL() {
        setName("TakeTheL");
        setType(Type.COSMIC);
        addValue(interval);
    }

    @Override
    public void onEnable() {
        lastAttemptNanos = 0L;
        super.onEnable();
    }

    @Override
    public void onDisable() {
        lastAttemptNanos = 0L;
        super.onDisable();
    }

    @EventImpl
    public void onGameTick(GameTickEvent event) {
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null
                || !mc.thePlayer.isMoving() || mc.getNetHandler() == null) {
            lastAttemptNanos = 0L;
            return;
        }

        long now = System.nanoTime();
        long delayNanos = (long) Math.max(250f, Math.min(2000f, interval.getValue())) * 1000000L;
        if (lastAttemptNanos != 0L && now - lastAttemptNanos < delayNanos) return;
        lastAttemptNanos = now;
        mc.getNetHandler().sendCosmicEmoteUnchecked("take_the_l");
    }
}
