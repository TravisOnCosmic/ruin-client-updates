package client.ashido.impl.modules.world;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.cosmic.Cosmic;
import client.ashido.impl.events.PacketEvent;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.network.play.server.S3FPacketCustomPayload;

public class VoiceSpoof extends BaseModule {

    public VoiceSpoof() {
        setType(Type.WORLD);
    }

    @Override
    public void onEnable() {
        if (mc.thePlayer == null) {
            return;
        }

        System.out.println("Spoofing voice");

        Map<String, Boolean> mods = new HashMap<>();
        mods.put("Team Voice Chat", true);

        Cosmic.sendCosmicPacket((short) 18, false, Cosmic.CModsPacket(mods));
    }

    @EventImpl
    public void onPacket(PacketEvent e) {
        if (e.getPacket() instanceof S01PacketJoinGame || e.getPacket() instanceof S07PacketRespawn) {
            System.out.println("Spoofing voice");

            Map<String, Boolean> mods = new HashMap<>();
            mods.put("Team Voice Chat", true);

            Cosmic.sendCosmicPacket((short) 18, false, Cosmic.CModsPacket(mods));
        }

        if (e.getPacket() instanceof S3FPacketCustomPayload) {
            S3FPacketCustomPayload payload =
                    (S3FPacketCustomPayload) e.getPacket();

            System.out.println("Received payload: " + payload.getChannelName());

            PacketBuffer buf = payload.getBufferData();
            byte[] data = new byte[buf.readableBytes()];
            buf.getBytes(buf.readerIndex(), data);

            System.out.println("Length: " + data.length);
            System.out.println(new String(data, StandardCharsets.UTF_8));
        }
    }

}




