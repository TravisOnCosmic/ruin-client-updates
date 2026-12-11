package client.ashido.base.verify.packet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.annotations.SerializedName;

import java.lang.reflect.Type;
import java.util.Base64;

/** Matches the server's PacketContainer wire format exactly. */
public class PacketContainer {

    public static final short PROTOCOL = 1;

    public static final Gson GSON = new GsonBuilder()
            .disableHtmlEscaping()
            .setVersion(1.3D)
            .registerTypeHierarchyAdapter(byte[].class, new ByteArrayAdapter())
            .create();

    @SerializedName("protocol")
    private short protocol = PROTOCOL;
    @SerializedName("packetID")
    private short packetID;
    @SerializedName("splitNext")
    private boolean splitNext;
    @SerializedName("content")
    private String content;

    public PacketContainer(short packetID, boolean splitNext, String content) {
        this.packetID = packetID;
        this.splitNext = splitNext;
        this.content = content;
    }

    public short getProtocol() {
        return protocol;
    }

    public short getPacketID() {
        return packetID;
    }

    public boolean isSplitNext() {
        return splitNext;
    }

    public String getContent() {
        return content;
    }

    private static class ByteArrayAdapter implements JsonSerializer<byte[]>, JsonDeserializer<byte[]> {
        @Override
        public JsonElement serialize(byte[] src, Type type, JsonSerializationContext ctx) {
            return new JsonPrimitive(Base64.getEncoder().withoutPadding().encodeToString(src));
        }

        @Override
        public byte[] deserialize(JsonElement json, Type type, JsonDeserializationContext ctx) {
            return Base64.getDecoder().decode(json.getAsString());
        }
    }
}
