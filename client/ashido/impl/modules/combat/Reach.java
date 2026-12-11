package client.ashido.impl.modules.combat;

import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.SliderValue;
import net.minecraft.util.MathHelper;

public final class Reach extends BaseModule {
    private static Reach instance;
    private final SliderValue distance = new SliderValue("Distance", 3.5F, 3.0F, 6.0F, 0.1F);

    public Reach() {
        setName("Reach");
        setType(Type.COMBAT);
        addValue(distance);
        instance = this;
    }

    public static double attackDistance() {
        if (instance == null || !instance.isEnabled()) return 3.0D;
        float range = instance.distance.getValue();
        return Float.isFinite(range) ? MathHelper.clamp_float(range, 3.0F, 6.0F) : 3.0D;
    }
}
