package client.ashido.impl.modules.render;

import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.SliderValue;
import client.ashido.base.render.ui.clickgui.VisualColors;

/** Client-only selection outline. Does not touch hit detection or block interaction. */
public final class BlockOutlines extends BaseModule {
    private static BlockOutlines instance;
    private final SliderValue width = new SliderValue("Thickness", 2.3f, 1.0f, 5.0f, 0.1f);
    private final SliderValue opacity = new SliderValue("Opacity", 85f, 10f, 100f, 5f);
    public BlockOutlines() {
        instance = this;
        setName("Block Outlines");
        setType(Type.RENDER);
        addValue(width);
        addValue(opacity);
    }
    private static BlockOutlines current() {
        return instance;
    }
    public static boolean active() {
        BlockOutlines module = current();
        return module != null && module.isEnabled();
    }
    public static float lineWidth() {
        BlockOutlines module = current();
        return module == null ? 2.0f : module.width.getValue();
    }
    public static float opacity() {
        BlockOutlines module = current();
        return module == null ? 0.4f : module.opacity.getValue() / 100f;
    }
    public static int accent() { return VisualColors.color("Block Outlines"); }
}
