package client.ashido.impl.modules.render;

import java.io.File;
import client.ashido.base.Client;
import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.voice.RuinVoiceService;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.GameTickEvent;

/** Loops <game directory>/Ruin/voice.wav through the authenticated voice relay. */
public final class VoiceMusic extends BaseModule {
    private final SliderValue volume = new SliderValue("Music Volume", 2f, 0f, 1000f, 1f);
    private final OptionValue hearPlayback = new OptionValue("Hear Playback", false);

    public VoiceMusic() {
        setName("Voice Music");
        setType(Type.COSMIC);
        addValue(volume);
        addValue(hearPlayback);
    }

    @Override public void onEnable() {
        super.onEnable();
        File file = new File(mc.mcDataDir, "Ruin/voice.wav");
        if (!file.isFile()) {
            Client.print("Voice Music: put a WAV file at " + file.getAbsolutePath());
            setEnabled(false);
            return;
        }
        RuinVoiceService.setMusicVolume(volume.getValue());
        RuinVoiceService.setMusicMonitor(hearPlayback.getValue());
        RuinVoiceService.startMusic(file);
    }

    @Override public void onDisable() {
        RuinVoiceService.stopMusic();
        super.onDisable();
    }

    @EventImpl public void onTick(GameTickEvent event) {
        RuinVoiceService.setMusicVolume(volume.getValue());
        RuinVoiceService.setMusicMonitor(hearPlayback.getValue());
        String monitorError = RuinVoiceService.musicMonitorError();
        if (monitorError != null) Client.print(monitorError);
        String error = RuinVoiceService.musicError();
        if (error != null) {
            Client.print(error);
            setEnabled(false);
            return;
        }
        setSuffix(RuinVoiceService.isAuthenticated() ? "Playing" : RuinVoiceService.status());
    }
}
