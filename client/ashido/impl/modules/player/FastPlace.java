package client.ashido.impl.modules.player;

import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.SliderValue;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

/** Controls the vanilla right-click cooldown when holding a placeable block. */
public final class FastPlace extends BaseModule {
    private static FastPlace instance;
    private final SliderValue delay = new SliderValue("Delay (ticks)", 0f, 0f, 4f, 1f);

    public FastPlace() {
        instance = this;
        setName("FastPlace");
        setType(Type.PLAYER);
        addValue(delay);
    }

    public static int placementDelay(ItemStack held) {
        if (instance == null || !instance.isEnabled() || held == null
                || !(held.getItem() instanceof ItemBlock)) return 4;
        return Math.max(0, Math.min(4, Math.round(instance.delay.getValue())));
    }
}
