package client.ashido.impl.modules.render;

import org.lwjgl.input.Keyboard;
import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.SliderValue;
import client.ashido.base.voice.RuinVoiceService;
import client.ashido.impl.events.GameTickEvent;

/** Push-to-talk Reborn-compatible voice chat. Only authentic server tokens are accepted. */
public final class VoiceChat extends BaseModule {
    private final SliderValue volume = new SliderValue("Voice Volume", 0.75f, 0f, 2f, 0.05f);

    public VoiceChat() {
        setName("Voice Chat");
        setType(Type.COSMIC);
        addValue(volume);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        RuinVoiceService.setEnabled(true);
    }

    @Override
    public void onDisable() {
        RuinVoiceService.setEnabled(false);
        super.onDisable();
    }

    @EventImpl
    public void onTick(GameTickEvent event) {
        if (mc.theWorld == null || mc.thePlayer == null) {
            // A world-loading screen isn't a disconnect; keep any issued token.
            RuinVoiceService.tick(false, volume.getValue(), 0, 0, 0, 0f);
            return;
        }
        // Only capture while V is physically held during gameplay, not chat/menus.
        boolean ptt = mc.currentScreen == null && Keyboard.isKeyDown(Keyboard.KEY_V);
        RuinVoiceService.tick(ptt, volume.getValue(),
                mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, mc.thePlayer.rotationYaw);
        setSuffix(RuinVoiceService.status());
    }
}
