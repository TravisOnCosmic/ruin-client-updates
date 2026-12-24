package client.ashido.impl.modules.combat;

import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.SliderValue;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;

/** Speeds up repeated splash-potion use without affecting other items. */
public final class FastUse extends BaseModule {
    private static FastUse instance;
    private final SliderValue throwInterval = new SliderValue("Throw Interval (ms)", 50f, 50f, 100f, 10f);

    public FastUse() {
        instance = this;
        setName("FastUse");
        setType(Type.COMBAT);
        addValue(throwInterval);
    }

    public static int rightClickDelay(ItemStack held, int normalDelay) {
        if (instance != null && instance.isEnabled() && held != null && held.stackSize == 1
                && held.getItem() instanceof ItemPotion && ItemPotion.isSplash(held.getItemDamage())) {
            return 0;
        }
        return normalDelay;
    }

    public static long throwInterval(long normalInterval) {
        if (instance == null || !instance.isEnabled()) return normalInterval;
        return Math.max(50L, Math.min(100L, Math.round(instance.throwInterval.getValue())));
    }
}
