package client.ashido.impl.modules.disablers;

import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.Timer;

/**
 * The Cosmic protocol is connection infrastructure, not an optional disabler.
 * NetHandlerPlayClient now owns it so it is active during the join handshake
 * regardless of module state.
 */
public class Disabler extends BaseModule {
    private static final Timer timer = new Timer();
    public static int key;

    public Disabler() {
        setType(Type.EXPLOIT);
        setName("Disabler");
    }

    @Override
    public void onEnable() {
        super.onEnable();
        timer.reset();
    }
}
