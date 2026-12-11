package client.ashido.impl.modules.render;

import client.ashido.base.module.BaseModule;

/** Fullbright, managed from the ClickGUI Settings panel rather than module cards. */
public class Brightness extends BaseModule {
    private float previousGamma = -1.0F;

    public Brightness() {
        setType(Type.RENDER);
        setVisible(false);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        if (previousGamma < 0.0F) {
            previousGamma = mc.gameSettings.gammaSetting;
        }
        mc.gameSettings.gammaSetting = 10.0F;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (previousGamma >= 0.0F) {
            mc.gameSettings.gammaSetting = previousGamma;
            previousGamma = -1.0F;
        }
    }
}
