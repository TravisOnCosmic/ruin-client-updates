package client.ashido.impl.modules.player;

import client.ashido.base.module.BaseModule;
import net.minecraft.entity.Entity;

/** Uses vanilla's sneak edge clamp locally without changing sneak packets. */
public final class SafeWalk extends BaseModule {
    private static SafeWalk instance;

    public SafeWalk() {
        instance = this;
        setName("SafeWalk");
        setType(Type.MOVEMENT);
    }

    public static boolean shouldPreventEdge(Entity entity) {
        return instance != null && instance.isEnabled() && mc.thePlayer != null
                && entity == mc.thePlayer && !mc.gameSettings.keyBindJump.isKeyDown()
                && !mc.thePlayer.capabilities.isFlying && !mc.thePlayer.isSpectator()
                && mc.thePlayer.ridingEntity == null;
    }
}
