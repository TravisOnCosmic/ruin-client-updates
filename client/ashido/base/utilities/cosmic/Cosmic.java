package client.ashido.base.utilities.cosmic;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.crypto.Cipher;

import client.ashido.base.utilities.StringUtils;
import client.ashido.base.utilities.Micro.Http;
import client.ashido.base.utilities.Micro.Http.Request;
import client.ashido.impl.events.PacketEvent;
import client.ashido.impl.events.UpdateEvent;
import client.ashido.impl.modules.disablers.Brand;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.handshake.client.C00Handshake;
import net.minecraft.network.login.client.C00PacketLoginStart;
import net.minecraft.network.login.server.S01PacketEncryptionRequest;
import net.minecraft.network.login.server.S02PacketLoginSuccess;
import net.minecraft.network.login.server.S03PacketEnableCompression;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.network.play.client.C01PacketChatMessage;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.client.C0CPacketInput;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.network.play.client.C0EPacketClickWindow;
import net.minecraft.network.play.client.C0FPacketConfirmTransaction;
import net.minecraft.network.play.client.C10PacketCreativeInventoryAction;
import net.minecraft.network.play.client.C11PacketEnchantItem;
import net.minecraft.network.play.client.C12PacketUpdateSign;
import net.minecraft.network.play.client.C13PacketPlayerAbilities;
import net.minecraft.network.play.client.C14PacketTabComplete;
import net.minecraft.network.play.client.C15PacketClientSettings;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.network.play.client.C18PacketSpectate;
import net.minecraft.network.play.client.C19PacketResourcePackStatus;
import net.minecraft.network.play.server.S00PacketKeepAlive;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S03PacketTimeUpdate;
import net.minecraft.network.play.server.S04PacketEntityEquipment;
import net.minecraft.network.play.server.S05PacketSpawnPosition;
import net.minecraft.network.play.server.S06PacketUpdateHealth;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S09PacketHeldItemChange;
import net.minecraft.network.play.server.S0APacketUseBed;
import net.minecraft.network.play.server.S0BPacketAnimation;
import net.minecraft.network.play.server.S0CPacketSpawnPlayer;
import net.minecraft.network.play.server.S0DPacketCollectItem;
import net.minecraft.network.play.server.S0EPacketSpawnObject;
import net.minecraft.network.play.server.S0FPacketSpawnMob;
import net.minecraft.network.play.server.S10PacketSpawnPainting;
import net.minecraft.network.play.server.S11PacketSpawnExperienceOrb;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.network.play.server.S13PacketDestroyEntities;
import net.minecraft.network.play.server.S14PacketEntity;
import net.minecraft.network.play.server.S14PacketEntity.S15PacketEntityRelMove;
import net.minecraft.network.play.server.S14PacketEntity.S16PacketEntityLook;
import net.minecraft.network.play.server.S14PacketEntity.S17PacketEntityLookMove;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.network.play.server.S19PacketEntityHeadLook;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import net.minecraft.network.play.server.S1BPacketEntityAttach;
import net.minecraft.network.play.server.S1CPacketEntityMetadata;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.network.play.server.S20PacketEntityProperties;
import net.minecraft.network.play.server.S22PacketMultiBlockChange;
import net.minecraft.network.play.server.S22PacketMultiBlockChange.BlockUpdateData;
import net.minecraft.network.play.server.S26PacketMapChunkBulk;
import net.minecraft.network.play.server.S28PacketEffect;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.network.play.server.S2APacketParticles;
import net.minecraft.network.play.server.S2BPacketChangeGameState;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.network.play.server.S32PacketConfirmTransaction;
import net.minecraft.network.play.server.S33PacketUpdateSign;
import net.minecraft.network.play.server.S34PacketMaps;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.network.play.server.S37PacketStatistics;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import net.minecraft.network.play.server.S39PacketPlayerAbilities;
import net.minecraft.network.play.server.S3BPacketScoreboardObjective;
import net.minecraft.network.play.server.S3CPacketUpdateScore;
import net.minecraft.network.play.server.S3EPacketTeams;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.network.play.server.S42PacketCombatEvent;
import net.minecraft.network.play.server.S45PacketTitle;
import net.minecraft.network.play.server.S47PacketPlayerListHeaderFooter;
import net.minecraft.network.play.server.S48PacketResourcePackSend;
import net.minecraft.network.status.client.C00PacketServerQuery;
import net.minecraft.network.status.client.C01PacketPing;
import net.minecraft.network.status.server.S00PacketServerInfo;
import net.minecraft.stats.StatBase;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;

public class Cosmic {
	public static Minecraft mc = Minecraft.getMinecraft();

	public static final String CHANNEL = "cosmic";
	public static final String VERSION_HASH = "be2cb870c03e7e73c82701735a24c85b";
	public static final String VERSION = "2.7.10.bc85b";
	public static final String OS = "Windows_11";
	public static final String JAVA_VERSION = "19.0.2-64";

	public static final String SESSION_KEY = "13c9esdEOtLC+JPE+GaWFcF86+MqlLoLaY6yRedTwUp3Fx1NFWDwPnBYjCb3Y83yPV8rujPeaCkARIabBx5Ca+J7FstlvlUN2+j5WpCSFUFDvqjw2KG0k6/WoABk1aHQi0n/sypTUB6ZkG2JnyuaNTQh2ebhc5yMIdeAViwIcyW4t3I5p7+VYjcq9YBX4CfKRJjSZaVyJIFBHouCndqlNicc4PvKcmTnYwj66h6rI4t5Iq97ticrbvXdZifre9IGcVLVhOIpCtiXoLBA06t6beLFhOF8OatYVu86CXvT0TBUaidS2NO+l7Qqk4m9k2fDENna2zpOe237XLBm7uKviA==";
	public static final String SECRET_KEY = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA6cIRRHt6FT6ujZCMVdJiT72I08J4o+VjQqsW13LW14cgsJCc3mOh0D4WoXDgD4smcAOwYHmE8s7BdcTxwRZB+t/sB65MP186AKuZZuuzZ6rxBkrQpnKGliTXYuvyE0pz2fhI4b2lrefLxN8R9RoASM+utjV4o8H0qOeuhRUlNPKqslLc1xTy4rjbUQLkh+ZdXX1e5NYkFn72s7QlcSkBwXdRN7p3rDKTau/7YCz+mvnv1/dfINVhz2GKrgOsgyhVxdLTcDIpVZ/b6Lc+2G0OIgQaNCSwRtsPxKLronpoDFcvlVpI6ibHx6QzEBIw4MhiU0XhXRzuV+Df+lDl62MnTQIDAQAB";

	private static final int[] KEY;
	private static final int[] IV;

	public static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/66.0.3359.139 Safari/537.36";

	public static final String AUTH_HOST = "auth.cosmicclient.com";
	public static final String AUTH_PATH = "/authentication.php";
	public static final String AUTH_ENDPOINT = "http://" + AUTH_HOST + AUTH_PATH;

	public static final String QUERY_ENDPOINT = "";

	public static final String UNK = "UNKNOWN";
	public static boolean channelEstablished;

	public static boolean lockedIn, needHandshake, postHandshake, joinedGame, registered, handshaked;
	public static int ticks = 0;
	// making the above constants enums might be less code and cleaner
	public String HMAC = "";
	public String AUTH_RESPONSE = "";

	public static short protocolVersion = 1;

	static {
		try {
			// RSA decrypt session key, then parse XTEA key+IV. since this is a constant,
			// maybe get the raw bytes and keep em that way. store as a number perhaps
			ByteBuffer buf = ByteBuffer.wrap(rsaDecrypt(Base64.getDecoder().decode(SESSION_KEY)))
					.order(ByteOrder.BIG_ENDIAN);
			KEY = new int[] { buf.getInt(), buf.getInt(), buf.getInt(), buf.getInt() };
			IV = new int[] { buf.getInt(), buf.getInt() };
		} catch (Exception e) {
			throw new RuntimeException("Crypto init failed", e);
		}
	}

	public Cosmic() {
		auth();
	}

	private Cosmic(String authResponse, String hmac) {
		this.AUTH_RESPONSE = authResponse;
		this.HMAC = hmac;
	}
	
	static void sendPacket(Packet packet){mc.getNetHandler().getNetworkManager().sendPacket(packet);}
	
	public static Cosmic skip(String authResponse, String hmac) {
		return new Cosmic(authResponse, hmac);
	}

	public static void start() {
		Brand.cosmicSession = new Cosmic();
	}

	public static boolean needsRefresh() {
		return Brand.cosmicSession == null || Brand.cosmicSession.HMAC.isEmpty()
				|| Brand.cosmicSession.AUTH_RESPONSE.isEmpty();
	}

	public void resync() {
		if (!mc.session.getUUID().equalsIgnoreCase(readStringField(AUTH_RESPONSE, "uuid")))
			Brand.cosmicSession = new Cosmic();
	}

	public void auth() {
		AUTH_RESPONSE = postAuth(AuthPost(mc.session.getUsername(), mc.session.getUUID(),
				"2ddc5667f34814187c3fb683940bec83939b0beb456211bd0f7bd4ee1d169d19d3b4e721b58b0c6b5233189492632dedeac4c939207e1a5ebce79acb04a77ca9",
				"be2cb870c03e7e73c82701735a24c85b", 1770172082439L, -5789768224471295493L));
		System.out.println("Auth Response: " + AUTH_RESPONSE);
		HMAC = readStringField(AUTH_RESPONSE, "hmac");
		System.out.println("HMAC: " + HMAC);
	}

	public void nullAuth() {
		AUTH_RESPONSE = postAuth(AuthPost("0", "00000000000000000000000000000000",
				"00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000",
				"00000000000000000000000000000000", 0000000000000000000L, 0000000000000L));
		System.out.println("Auth Response: " + AUTH_RESPONSE);
		HMAC = readStringField(AUTH_RESPONSE, "hmac");
	}

	public static String postAuth(String authJson) {
		String response = Http.post(AUTH_ENDPOINT).http1() // Match the original behavior (HttpURLConnection uses HTTP/1.1)
				.timeout(Duration.ofSeconds(60)) // 60000ms connect + read timeout
				.header("Accept", "application/json").header("Cache-Control", "max-age=0")
				.header("Accept-Language", "en-US,en;q=0.8").userAgent(USER_AGENT).bodyJson(authJson) // Sets
				.sendString();
		return response;
	}

	public void update(UpdateEvent event) {
		if (event.isPre()) {
			if (joinedGame && registered && !handshaked) {
				//sendHandshake();
				handshaked = true;
			}
		}
	}
	public static void sendClientMessage(String message) {
		if (Minecraft.getMinecraft().thePlayer != null)
		Minecraft.getMinecraft().thePlayer
				.addChatMessage(new ChatComponentText(message));
	}
	public void packetEvent(PacketEvent event) {
		if (event.getPacket() instanceof C17PacketCustomPayload) {
			C17PacketCustomPayload c17 = (C17PacketCustomPayload) event.getPacket();
			String channel = c17.getChannelName();
			sendClientMessage(packetToString(c17));
		}

		if (event.getPacket() instanceof S3FPacketCustomPayload) {
			S3FPacketCustomPayload payload = (S3FPacketCustomPayload) event.getPacket();

			String bufStr = new String(payload.getBufferData().array(), StandardCharsets.UTF_8);
			String channel = payload.getChannelName();

			sendClientMessage(packetToString(payload));
			sendClientMessage(bufStr);

			if (channel.contains("REGISTER") && bufStr.contains("cosmic")) {
				sendClientMessage("register");
				registerCosmic();
				sendClientMessage("handshake");
				registered = true;
			}

			if (channel.contains("cosmic")) {
				String packetContainer = parseCosmicPayload(bufStr);
				handle(packetContainer);
			}

		}
		if (event.getPacket() instanceof S01PacketJoinGame) {
			joinedServer();
			joinedGame = true;
			sendClientMessage("Joined server!");
		}

	}

	public static void sendMetricQuery(String name, String uuid, int event, String currentServer, String serverType,
			String version, String hash, String os, String javaVer, Map<String, String> headers) {
		String metrics = "name=" + name + "&uuid=" + uuid + "&event=" + event + "&currentServer=" + currentServer
				+ "&serverType=" + serverType + "&version=" + version + "&hash=" + hash + "&os=" + os + "&javaVersion="
				+ javaVer;
		Request request = Http.get("http://cdn.direct.cosmicclient.com/query/metrics.php?" + metrics).headers(headers);
		String result = request.sendString();
		System.out.println("Sent Cosmic Metrirc Query request: " + request.toString());
		System.out.println("Request response: " + result);
	}

	public static void launchedClient() {
		sendQueryEvent(5);
	}

	public static void authed() {
		sendQueryEvent(1);
	}

	public static void joiningServer() {
		sendQueryEvent(2);
	}

	public static void joinedServer() {
		sendQueryEvent(3);
	}

	public static void closingGame() {
		sendQueryEvent(4);
	}

	public static void sendQueryEvent(int event) {
		Map<String, String> headers = Map.of("User-Agent", "Apache-HttpClient/4.3.3 (java 1.5)", "Accept-Encoding",
				"gzip,deflate");

		String name = mc.session.getUsername();
		String uuid = dashUUID(mc.session.getUUID());
		String currentServer = mc.getCurrentServerData() != null ? mc.getCurrentServerData().serverIP : "NONE";
		switch (event) {
		// Authenticated and at main menu.
		case 1:
			sendMetricQuery(name, uuid, event, "NONE", UNK, VERSION, VERSION_HASH, OS, JAVA_VERSION, headers);
			break;
		// Joining server
		case 2:
			sendMetricQuery(name, uuid, event, currentServer, UNK, VERSION, VERSION_HASH, OS, JAVA_VERSION, headers);
			break;
		// Loaded main mc.theWorld.
		case 3:
			sendMetricQuery(name, uuid, event, currentServer, "COSMICPVP", VERSION, VERSION_HASH, OS, JAVA_VERSION,
					headers);
			break;
		// Closing game
		case 4:
			sendMetricQuery(name, uuid, event, "NONE", UNK, VERSION, VERSION_HASH, OS, JAVA_VERSION, headers);
			break;
		// Opened client.
		case 5:
			sendMetricQuery(UNK, UNK, event, UNK, UNK, UNK, UNK, JAVA_VERSION, JAVA_VERSION,
					Map.of("User-Agent", "Mozilla/5.0", "Accept", "*//*"));
			break;
		// Switched accounts.
		case 10:
			sendMetricQuery(name, uuid, event, "NONE", UNK, VERSION, VERSION_HASH, OS, JAVA_VERSION, headers);
			break;
		}
	}

	// returns packetcontainers sent thru S3F
	public String parseCosmicPayload(String payload) {
		short id = readShortField(payload, "packetID");
		String content = readStringField(payload, "content");

		if (id == 33) {
			lockedIn = true;
			return content;
		} else {
			String decrypted = decrypt(content);
			System.out.println("Decrypted: " + decrypted);
			return decrypted;
		}
	}

	public static void registerCosmic() {
		sendPacket(new C17PacketCustomPayload("REGISTER", new PacketBuffer(
				Unpooled.wrappedBuffer("cosmic".getBytes(StandardCharsets.UTF_8)))));
	}

	public static void registerCosmic(NetworkManager net) {
		net.sendPacketNoEvent(new C17PacketCustomPayload("REGISTER", new PacketBuffer(
				Unpooled.wrappedBuffer("cosmic".getBytes(StandardCharsets.UTF_8)))));
	}

	// CompiledMessage
	public static void sendCosmicPacket(short protocol, short packetID, boolean splitNext, String content) {
		byte[] wire = json("protocol", protocol, "packetID", packetID, "splitNext", splitNext,
				"content", content).getBytes(StandardCharsets.UTF_8);
		sendPacket(new C17PacketCustomPayload("cosmic", new PacketBuffer(Unpooled.wrappedBuffer(wire))));
	}

	public static void sendCosmicPacket(NetworkManager net, short protocol, short packetID, boolean splitNext,
			String content) {
		byte[] wire = json("protocol", protocol, "packetID", packetID, "splitNext", splitNext,
				"content", content).getBytes(StandardCharsets.UTF_8);
		net.sendPacketNoEvent(new C17PacketCustomPayload("cosmic", new PacketBuffer(Unpooled.wrappedBuffer(wire))));
	}

	public static void sendCosmicPacket(short packetID, boolean splitNext, String content) {
		sendCosmicPacket(protocolVersion, packetID, splitNext, content);
	}

	public static String AuthPost(String name, String uuid, String mojang_token_hash, String version, Long client_time,
			Long client_random) {
		return json("name", name, "uuid", uuid, "mojang_token_hash", mojang_token_hash, "version", version,
				"client_time", client_time, "client_random", client_random);
	}

	public static String AuthResponse(String name, String uuid, String mojang_token_hash, String version,
			Long client_time, Long client_random, Long server_time, Long server_random, Long lifespan, String hmac) {
		return json("name", name, "uuid", uuid, "mojang_token_hash", mojang_token_hash, "version", version,
				"client_time", client_time, "client_random", client_random, "server_time", server_time, "server_random",
				server_random, "lifespan", lifespan, "hmac", hmac);
	}

	public void sendHandshake() {
		sendCosmicPacket((short) 7, false, CHandshakePacket(AUTH_RESPONSE, VERSION_HASH));
	}

	public static void sendHandshake(String handshake, String version) {
		sendCosmicPacket((short) 7, false, CHandshakePacket(handshake, version));
	}

	public static String CPacketEmpty() {
		return json();
	}

	/* Unused IDs (counter++ gaps): 4, 6, 52, 63 */

	// =============================
	// C* (Client -> Server)
	// =============================

	// 1
	public static String CChunkDataRequestPacket(int x, int z, boolean bulk) {
		return json("x", x, "z", z, "bulk", bulk);
	}

	// 2
	public static String CClaimCoordPacket(int x, int z) {
		return json("x", x, "z", z);
	}

	// 3
	public static String CCooldownRequestPacket(String name) {
		return json("name", name);
	}

	// 5
	public static String CFactionInfoRequestPacket(String name, boolean formatted) {
		return json("name", name, "formatted", formatted);
	}

	// 7
	public static String CHandshakePacket(String handshake, String version) {
		return json("handshake", handshake, "version", version);
	}

	// 8
	public static String CInfoPacket(String system) {
		return json("system", system);
	}

	// 9
	public static String CStatusPacket(double fps, int status) {
		return json("fps", fps, "status", status);
	}

	// 10
	public static String CModsPacket(Map<String, Boolean> mods) {
		return json("mods", mods);
	}

	// 11
	public static String CPermissionRequestPacket(String permission) {
		return json("permission", permission);
	}

	// 12
	public static String CPingAlliesPacket(double x, double y, double z, int dimension, boolean allies) {
		return json("x", x, "y", y, "z", z, "dimension", dimension, "allies", allies);
	}

	// 13
	public static String CPlayerFactionRequestPacket(String uuid) {
		return json("uuid", uuid);
	}

	// 14
	public static String CResolutionPacket(int x, int y) {
		return json("x", x, "y", y);
	}

	// 15
	public static String CSetChannelPacket(String channel) {
		return json("channel", channel);
	}

	// 16
	public static String CStartEmotePacket(String emote) {
		return json("emote", emote);
	}

	// 17
	public static String CTimeRequestPacket() {
		return json();
	}

	// 18
	public static String CVoicePacket(String channel, byte[] audio) {
		return json("channel", channel, "audio", audio);
	}

	// 19
	public static String CWorldBorderRequestPacket() {
		return json();
	}

	// 51
	public static String CWorldNameRequestPacket() {
		return json();
	}

	// 62
	public static String CMobHelperStatusPacket(boolean running) {
		return json("running", running);
	}

	// 67
	public static String CPollResponsePacket(int pollId, int responseIndex) {
		return json("pollId", pollId, "responseIndex", responseIndex);
	}

	// =============================
	// S* (Server -> Client)
	// =============================

	// 20
	public static String SPacketChunkData(List<?> chunkDataList) {
		return json("chunkDataList", chunkDataList);
	}

	// 21
	public static String SPacketClearPromos() {
		return json();
	}

	// 22
	public static String SPacketCooldown(String key, String category, boolean infinite, int color, String name,
			int duration, int max, String item, int itemID) {
		return json("key", key, "category", category, "infinite", infinite, "color", color, "name", name, "duration",
				duration, "max", max, "item", item, "itemID", itemID);
	}

	// 23
	public static String SPacketCreateZone(Object zone) {
		return json("zone", zone);
	}

	// 24
	public static String SPacketDefaultSkinnedPlayers(Set<UUID> uuids) {
		return json("uuids", uuids);
	}

	// 25
	public static String SPacketEmotesResponse(Set<String> allowedEmotes) {
		return json("allowedEmotes", allowedEmotes);
	}

	// 26
	public static String SPacketEnchantList(List<?> enchantData) {
		return json("enchantData", enchantData);
	}

	// 27
	public static String SPacketEvent(String name, long time) {
		return json("name", name, "time", time);
	}

	// 28
	public static String SPacketFactionInfoResponse(String uuid, String name, String powerString,
			Map<String, List<String>> relationNames, List<String> membersOnline, List<String> membersOffline,
			double wealth, double spawnerWealth, int rank) {
		return json("uuid", uuid, "name", name, "powerString", powerString, "relationNames", relationNames,
				"membersOnline", membersOnline, "membersOffline", membersOffline, "wealth", wealth, "spawnerWealth",
				spawnerWealth, "rank", rank);
	}

	// 29
	public static String SPacketFactionListResponse(List<?> factions) {
		return json("factions", factions);
	}

	// 30
	public static String SPacketFeatureSet(String featureSet) {
		return json("featureSet", featureSet);
	}

	// 31
	public static String SPacketFocusedPlayer(String target) {
		return json("target", target);
	}

	// 32
	public static String SPacketItemCooldownsList(Map<String, List<Double>> cooldowns) {
		return json("cooldowns", cooldowns);
	}

	// 33
	public static String SPacketKeepAlive(String sessionKey) {
		return json("sessionKey", sessionKey);
	}

	// 34
	public static String SPacketNotification(String text, int timeToDisplay) {
		return json("text", text, "timeToDisplay", timeToDisplay);
	}

	// 35
	public static String SPacketPermissionResponse(String permission, boolean value) {
		return json("permission", permission, "value", value);
	}

	// 36
	public static String SPacketPingAllies(String name, double x, double y, double z, int dimension, boolean allies) {
		return json("name", name, "x", x, "y", y, "z", z, "dimension", dimension, "allies", allies);
	}

	// 37
	public static String SPacketPlayerFactionResponse(String uuid, String factionID) {
		return json("uuid", uuid, "factionID", factionID);
	}

	// 38
	public static String SPacketPlayerHeaders(Map<String, List<String>> playerHeaders, boolean patch) {
		return json("playerHeaders", playerHeaders, "patch", patch);
	}

	// 39
	public static String SPacketPlayerOutlineColor(int entityID, int color) {
		return json("entityID", entityID, "color", color);
	}

	// 40
	public static String SPacketPopUp(Object popUp) {
		return json("popUp", popUp);
	}

	// 41
	public static String SPacketRoyale(int radius, int centerX, int centerZ, double dRadius, double dCenterX,
			double dCenterZ) {
		return json("radius", radius, "centerX", centerX, "centerZ", centerZ, "dRadius", dRadius, "dCenterX", dCenterX,
				"dCenterZ", dCenterZ);
	}

	// 42
	public static String SPacketSetEntitySize(int entityID, double size) {
		return json("entityID", entityID, "size", size);
	}

	// 43
	public static String SPacketSetTeam(Set<String> members, Set<String> voiceEnabled) {
		return json("members", members, "voiceEnabled", voiceEnabled);
	}

	// 44
	public static String SPacketSetWorldName(String worldName, List<?> pois_new, byte skybox, byte precipitationType) {
		return json("worldName", worldName, "pois_new", pois_new, "skybox", skybox, "precipitationType",
				precipitationType);
	}

	// 45
	public static String SPacketShowEmote(int entityID, String emote) {
		return json("entityID", entityID, "emote", emote);
	}

	// 46
	public static String SPacketTimeResponse(long epoch) {
		return json("epoch", epoch);
	}

	// 47
	public static String SPacketVoice(String label, String channel, byte[] audio) {
		return json("label", label, "channel", channel, "audio", audio);
	}

	// 48
	public static String SPacketWorldBorderResponse(int radius, int radiusX, int radiusZ, int centerX, int centerZ,
			List<?> pois_new) {
		return json("radius", radius, "radiusX", radiusX, "radiusZ", radiusZ, "centerX", centerX, "centerZ", centerZ,
				"pois_new", pois_new);
	}

	// 49
	public static String SPacketHitSplat(Object hitsplat) {
		return json("hitsplat", hitsplat);
	}

	// 50
	public static String SPacketHideNametags(Set<Integer> hiddenPlayers) {
		return json("hiddenPlayers", hiddenPlayers);
	}

	// 53
	public static String SPacketShowXPBar(boolean value) {
		return json("value", value);
	}

	// 54
	public static String SPacketAddXP(int level, long xp, String color) {
		return json("level", level, "xp", xp, "color", color);
	}

	// 55
	public static String SPacketXPText(String text) {
		return json("text", text);
	}

	// 56
	public static String SPacketSetXP(int level, long xp, long total, String color, boolean animation) {
		return json("level", level, "xp", xp, "total", total, "color", color, "animation", animation);
	}

	// 57
	public static String SPacketFlagBoss(int entityId) {
		return json("entityId", entityId);
	}

	// 58
	public static String SPacketHighlightBlock(int operation, String color, int colorCode, int x, int y, int z,
			double minimumIntensity, double maximumIntensity) {
		return json("operation", operation, "color", color, "colorCode", colorCode, "x", x, "y", y, "z", z,
				"minimumIntensity", minimumIntensity, "maximumIntensity", maximumIntensity);
	}

	// 59
	public static String SPacketRevealBlock(int radius, long millisecondsToShow) {
		return json("radius", radius, "millisecondsToShow", millisecondsToShow);
	}

	// 60
	public static String SPacketSetMapImage(String imageURL, int width, int height, int topLeftX, int topLeftZ) {
		return json("imageURL", imageURL, "width", width, "height", height, "topLeftX", topLeftX, "topLeftZ", topLeftZ);
	}

	// 61
	public static String SPacketSetEntityProperties(int entityID, Object entityProperties) {
		return json("entityID", entityID, "entityProperties", entityProperties);
	}

	// 64
	public static String SPacketSetBlockProperties(int x, int y, int z, Object blockProperties) {
		return json("x", x, "y", y, "z", z, "blockProperties", blockProperties);
	}

	// 65
	public static String SPacketScoreboard(boolean enabled, String title, String subtitle, byte view, int threshold,
			int remainingWinners, long remainingMs, String item, int itemId, int itemMeta, List<?> participantList) {
		return json("enabled", enabled, "title", title, "subtitle", subtitle, "view", view, "threshold", threshold,
				"remainingWinners", remainingWinners, "remainingMs", remainingMs, "item", item, "itemId", itemId,
				"itemMeta", itemMeta, "participantList", participantList);
	}

	// 66
	public static String SPacketPollSend(int pollId, String question, List<String> responses, boolean force) {
		return json("pollId", pollId, "question", question, "responses", responses, "force", force);
	}

	// 68
	public static String SPacketSetWaypoint(String id, String name, int color, double x, double y, double z) {
		return json("id", id, "name", name, "color", color, "x", x, "y", y, "z", z);
	}

	// 69
	public static String SPacketPurchaseFeed(String name, String text, String iconURL) {
		return json("name", name, "text", text, "iconURL", iconURL);
	}

	// 70
	public static String SPacketTooltip(String title, String text, String item, int itemId, int itemDamage) {
		return json("title", title, "text", text, "item", item, "itemId", itemId, "itemDamage", itemDamage);
	}

	// 71
	public static String SPacketClearTooltip(String title) {
		return json("title", title);
	}

	// 72
	public static String SPacketSetHealthBar(long currentHealth, long maxHealth, String name) {
		return json("currentHealth", currentHealth, "maxHealth", maxHealth, "name", name);
	}

	// 73
	public static String SPacketColors(Map<Integer, Integer> colorMap) {
		return json("colorMap", colorMap);
	}

	// 74
	public static String SPacketBarAPI(String barState, String title, String item, long min, long max, long value) {
		return json("barState", barState, "title", title, "item", item, "min", min, "max", max, "value", value);
	}

	// Handles received *server -> client* PacketContainer JSON (outer envelope).
	public void handle(String packetContainerJson) {
		final short id = readShortField(packetContainerJson, "packetID");
		String content = readStringField(packetContainerJson, "content"); // still (possibly) encrypted/base64 or
																			// plaintext depending on id
		handle(id, (id != 7) ? decrypt(content) : content);
	}

	// handles received server packet -> client response
	void handle(short id, String content) {
		switch (id) {
		case 20 -> handleChunkDataPacket(content);
		case 21 -> handleClearPromosPacket(content);
		case 22 -> handleCooldownPacket(content);
		case 23 -> handleCreateZonePacket(content);
		case 24 -> handleDefaultSkinnedPlayersPacket(content);
		case 25 -> handleEmotesResponsePacket(content);
		case 26 -> handleEnchantListPacket(content);
		case 27 -> handleEventPacket(content);
		case 28 -> handleFactionInfoResponsePacket(content);
		case 29 -> handleFactionListResponsePacket(content);
		case 30 -> handleFeatureSetPacket(content);
		case 31 -> handleFocusedPlayerPacket(content);
		case 32 -> handleItemCooldownsListPacket(content);
		case 33 -> handleKeepAlive(content);
		case 34 -> handleNotificationPacket(content);
		case 35 -> handlePermissionResponsePacket(content);
		case 36 -> handlePingAlliesPacket(content);
		case 37 -> handlePlayerFactionResponsePacket(content);
		case 38 -> handlePlayerHeadersPacket(content);
		case 39 -> handlePlayerOutlineColor(content);
		case 40 -> handlePopUpPacket(content);
		case 41 -> handleRoyalePacket(content);
		case 42 -> handleSetEntitySizePacket(content);
		case 43 -> handleSetTeamPacket(content);
		case 44 -> handleSetWorldNamePacket(content);
		case 45 -> handleShowEmotePacket(content);
		case 46 -> handleTimeResponsePacket(content);
		case 47 -> handleVoicePacket(content);
		case 48 -> handleWorldBorderResponsePacket(content);
		case 49 -> handleHitSplatPacket(content);
		case 50 -> handleHideNametags(content);
		case 53 -> handleShowXPBarPacket(content);
		case 54 -> handleAddXPPacket(content);
		case 55 -> handleXPTextPacket(content);
		case 56 -> handleSetXPPacket(content);
		case 57 -> handleFlagBossPacket(content);
		case 58 -> handleHighlightBlockPacket(content);
		case 59 -> handleRevealBlockPacket(content);
		case 60 -> handleSetMapImagePacket(content);
		case 61 -> handleSetEntityProperties(content);
		case 64 -> handleSetBlockProperties(content);
		case 65 -> handleScoreboardPacket(content);
		case 66 -> handlePollSendPacket(content);
		case 68 -> handleSetWaypointPacket(content);
		case 69 -> handlePurchaseFeedPacket(content);
		case 70 -> handleTooltipPacket(content);
		case 71 -> handleClearTooltipPacket(content);
		case 72 -> handleSetHealthBarPacket(content);
		case 73 -> handleColorsPacket(content);
		case 74 -> handleBarAPIPacket(content);
		}
	}

	public static void handleChunkDataPacket(String content) {
	}

	public static void handleClearPromosPacket(String content) {
	}

	public static void handleCooldownPacket(String content) {
	}

	public static void handleCreateZonePacket(String content) {
	}

	public static void handleDefaultSkinnedPlayersPacket(String content) {
	}

	public static void handleEmotesResponsePacket(String content) {
	}

	public static void handleEnchantListPacket(String content) {
	}

	public static void handleEventPacket(String content) {
		client.ashido.base.render.ui.cosmic.CosmicExtras.receiveEvent(content);
	}

	public static void handleFactionInfoResponsePacket(String content) {
	}

	public static void handleFactionListResponsePacket(String content) {
	}

	public static void handleFeatureSetPacket(String content) {
	}

	public static void handleFocusedPlayerPacket(String content) {
	}

	public static void handleItemCooldownsListPacket(String content) {
	}

	public static void handleKeepAlive(String content) {
	}

	public static void handleNotificationPacket(String content) {
	}

	public static void handlePermissionResponsePacket(String content) {
	}

	public static void handlePingAlliesPacket(String content) {
	}

	public static void handlePlayerFactionResponsePacket(String content) {
	}

	public static void handlePlayerHeadersPacket(String content) {
	}

	public static void handlePlayerOutlineColor(String content) {
	}

	public static void handlePopUpPacket(String content) {
	}

	public static void handleRoyalePacket(String content) {
	}

	public static void handleSetEntitySizePacket(String content) {
	}

	public static void handleSetTeamPacket(String content) {
	}

	public static void handleSetWorldNamePacket(String content) {
	}

	public static void handleShowEmotePacket(String content) {
	}

	public static void handleTimeResponsePacket(String content) {
	}

	public static void handleVoicePacket(String content) {
	}

	public static void handleWorldBorderResponsePacket(String content) {
	}

	public static void handleHitSplatPacket(String content) {
	}

	public static void handleHideNametags(String content) {
	}

	public static void handleShowXPBarPacket(String content) {
	}

	public static void handleAddXPPacket(String content) {
	}

	public static void handleXPTextPacket(String content) {
	}

	public static void handleSetXPPacket(String content) {
	}

	public static void handleFlagBossPacket(String content) {
	}

	public static void handleHighlightBlockPacket(String content) {
	}

	public static void handleRevealBlockPacket(String content) {
	}

	public static void handleSetMapImagePacket(String content) {
	}

	public static void handleSetEntityProperties(String content) {
	}

	public static void handleSetBlockProperties(String content) {
	}

	public static void handleScoreboardPacket(String content) {
	}

	public static void handlePollSendPacket(String content) {
		client.ashido.base.render.ui.cosmic.CosmicPollScreen.receive(content);
	}

	public static void handleSetWaypointPacket(String content) {
	}

	public static void handlePurchaseFeedPacket(String content) {
	}

	public static void handleTooltipPacket(String content) {
	}

	public static void handleClearTooltipPacket(String content) {
	}

	public static void handleSetHealthBarPacket(String content) {
	}

	public static void handleColorsPacket(String content) {
	}

	public static void handleBarAPIPacket(String content) {
	}

	void handleUnknown(short id, String content, String outerJson) {
	}

	// =========================
	// Minimal no-deps JSON field readers (outer envelope only)
	// =========================

	static short readShortField(String json, String key) {
		int i = indexOfKey(json, key);
		i = indexAfterColon(json, i);
		int start = i;
		int end = i;
		while (end < json.length()) {
			char c = json.charAt(end);
			if ((c >= '0' && c <= '9') || c == '-' || c == '+') {
				end++;
				continue;
			}
			break;
		}
		if (end == start)
			throw new IllegalArgumentException("Missing numeric field: " + key);
		return Short.parseShort(json.substring(start, end));
	}

	static String readStringField(String json, String key) {
		int i = indexOfKey(json, key);
		i = indexAfterColon(json, i);
		if (i >= json.length() || json.charAt(i) != '"')
			throw new IllegalArgumentException("Expected string field: " + key);
		i++; // after opening quote
		StringBuilder sb = new StringBuilder();
		boolean esc = false;
		while (i < json.length()) {
			char c = json.charAt(i++);
			if (esc) {
				sb.append(switch (c) {
				case '"', '\\', '/' -> c;
				case 'b' -> '\b';
				case 'f' -> '\f';
				case 'n' -> '\n';
				case 'r' -> '\r';
				case 't' -> '\t';
				case 'u' -> {
					if (i + 4 > json.length())
						throw new IllegalArgumentException("Bad \\u escape in " + key);
					int cp = Integer.parseInt(json.substring(i, i + 4), 16);
					i += 4;
					yield (char) cp;
				}
				default -> c; // permissive
				});
				esc = false;
				continue;
			}
			if (c == '\\') {
				esc = true;
				continue;
			}
			if (c == '"')
				return sb.toString();
			sb.append(c);
		}
		throw new IllegalArgumentException("Unterminated string field: " + key);
	}

	private static int indexOfKey(String json, String key) {
		String needle = "\"" + key + "\"";
		int i = json.indexOf(needle);
		if (i < 0)
			throw new IllegalArgumentException("Missing field: " + key);
		return i + needle.length();
	}

	private static int indexAfterColon(String json, int i) {
		int colon = json.indexOf(':', i);
		if (colon < 0)
			throw new IllegalArgumentException("Missing ':'");
		int j = colon + 1;
		while (j < json.length()) {
			char c = json.charAt(j);
			if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
				j++;
				continue;
			}
			break;
		}
		return j;
	}

	// encrypt

	/**
	 * Encrypt JSON string  Base64 string
	 */
	public static String encrypt(String json) {
		return Base64.getEncoder().encodeToString(encryptBytes(json.getBytes(StandardCharsets.UTF_8)));
	}

	/**
	 * Decrypt Base64 string  JSON string
	 */
	public static String decrypt(String base64) {
		return new String(decryptBytes(Base64.getDecoder().decode(base64)), StandardCharsets.UTF_8);
	}

	/**
	 * Encrypt bytes  encrypted bytes
	 */
	public static byte[] encryptBytes(byte[] plain) {
		// Pad
		int pad = 8 - (plain.length & 7);
		byte[] padded = new byte[plain.length + pad];
		System.arraycopy(plain, 0, padded, 0, plain.length);
		for (int i = 0; i < pad; i++)
			padded[plain.length + i] = (byte) pad;

		// Encrypt
		ByteBuffer buf = ByteBuffer.wrap(padded).order(ByteOrder.BIG_ENDIAN);
		byte[] out = new byte[padded.length];
		ByteBuffer outBuf = ByteBuffer.wrap(out).order(ByteOrder.BIG_ENDIAN);

		int pv0 = IV[0], pv1 = IV[1];
		for (int i = 0; i < padded.length; i += 8) {
			int v0 = buf.getInt() ^ pv0;
			int v1 = buf.getInt() ^ pv1;
			int sum = 0;
			for (int r = 0; r < 32; r++) {
				v0 += ((v1 << 4 ^ v1 >>> 5) + v1) ^ (sum + KEY[sum & 3]);
				sum -= 0x9E3779B9;
				v1 += ((v0 << 4 ^ v0 >>> 5) + v0) ^ (sum + KEY[(sum >>> 11) & 3]);
			}
			pv0 = v0;
			pv1 = v1;
			outBuf.putInt(v0);
			outBuf.putInt(v1);
		}
		return out;
	}

	/**
	 * Decrypt bytes  decrypted bytes
	 */
	public static byte[] decryptBytes(byte[] cipher) {
		if ((cipher.length & 7) != 0)
			throw new IllegalArgumentException("Bad length");

		ByteBuffer buf = ByteBuffer.wrap(cipher).order(ByteOrder.BIG_ENDIAN);
		byte[] out = new byte[cipher.length];
		ByteBuffer outBuf = ByteBuffer.wrap(out).order(ByteOrder.BIG_ENDIAN);

		int pv0 = IV[0], pv1 = IV[1];
		for (int i = 0; i < cipher.length; i += 8) {
			int v0 = buf.getInt(), v1 = buf.getInt();
			int ov0 = v0, ov1 = v1;
			int sum = 0xC6EF3720;
			for (int r = 0; r < 32; r++) {
				v1 -= ((v0 << 4 ^ v0 >>> 5) + v0) ^ (sum + KEY[(sum >>> 11) & 3]);
				sum += 0x9E3779B9;
				v0 -= ((v1 << 4 ^ v1 >>> 5) + v1) ^ (sum + KEY[sum & 3]);
			}
			v0 ^= pv0;
			v1 ^= pv1;
			pv0 = ov0;
			pv1 = ov1;
			outBuf.putInt(v0);
			outBuf.putInt(v1);
		}

		// Unpad
		int pad = out[out.length - 1] & 0xFF;
		if (pad < 1 || pad > 8)
			throw new IllegalArgumentException("Bad padding");
		byte[] unpadded = new byte[out.length - pad];
		System.arraycopy(out, 0, unpadded, 0, unpadded.length);
		return unpadded;
	}

	// INTERNAL - RSA unwrap
	private static byte[] rsaDecrypt(byte[] enc) throws Exception {
		byte[] keyBytes = Base64.getDecoder().decode(SECRET_KEY);
		PublicKey pub = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(keyBytes));
		Cipher cipher = Cipher.getInstance("RSA");
		cipher.init(Cipher.DECRYPT_MODE, pub);
		return cipher.doFinal(enc);
	}

	public static void test() {
		String json = "{\"test\":\"hello world\"}";
		String enc = encrypt(json);
		String dec = decrypt(enc);

		System.out.println("Original: " + json);
		System.out.println("Encrypted: " + enc);
		System.out.println("Decrypted: " + dec);
		System.out.println("Match: " + json.equals(dec));
	}
	
	
	
	
	public static String json(Object... pairs) {
	    if (pairs.length % 2 != 0) throw new IllegalArgumentException("Pairs must be even");
	    
	    StringBuilder sb = new StringBuilder("{");
	    for (int i = 0; i < pairs.length; i += 2) {
	        if (i > 0) sb.append(',');
	        Object k = pairs[i], v = pairs[i + 1];
	        
	        sb.append('"').append(escape(k.toString())).append("\":");
	        sb.append(serialize(v));
	    }
	    return sb.append('}').toString();
	}

	public static String serialize(Object v) {
	    if (v == null) return "null";
	    if (v instanceof Number) {
	        double d = ((Number)v).doubleValue();
	        return Double.isFinite(d) ? v.toString() : "null";
	    }
	    if (v instanceof Boolean) return v.toString();
	    if (v instanceof CharSequence) {
	        String s = v.toString();
	        if (s.startsWith("{") || s.startsWith("[")) return s;
	        return '"' + escape(s) + '"';
	    }
	    
	    // Arrays
	    if (v.getClass().isArray()) {
	        StringBuilder sb = new StringBuilder("[");
	        int len = java.lang.reflect.Array.getLength(v);
	        for (int i = 0; i < len; i++) {
	            if (i > 0) sb.append(',');
	            sb.append(serialize(java.lang.reflect.Array.get(v, i)));
	        }
	        return sb.append(']').toString();
	    }
	    
	    // Lists/Collections
	    if (v instanceof java.util.Collection) {
	        StringBuilder sb = new StringBuilder("[");
	        int i = 0;
	        for (Object item : (java.util.Collection<?>) v) {
	            if (i++ > 0) sb.append(',');
	            sb.append(serialize(item));
	        }
	        return sb.append(']').toString();
	    }
	    
	    // Maps
	    if (v instanceof java.util.Map) {
	        StringBuilder sb = new StringBuilder("{");
	        int i = 0;
	        for (java.util.Map.Entry<?, ?> e : ((java.util.Map<?, ?>) v).entrySet()) {
	            if (i++ > 0) sb.append(',');
	            sb.append('"').append(escape(e.getKey().toString())).append("\":");
	            sb.append(serialize(e.getValue()));
	        }
	        return sb.append('}').toString();
	    }
	    
	    // Records
	    if (v.getClass().isRecord()) {
	        StringBuilder sb = new StringBuilder("{");
	        java.lang.reflect.RecordComponent[] components = v.getClass().getRecordComponents();
	        for (int i = 0; i < components.length; i++) {
	            if (i > 0) sb.append(',');
	            try {
	                sb.append('"').append(escape(components[i].getName())).append("\":");
	                sb.append(serialize(components[i].getAccessor().invoke(v)));
	            } catch (Exception e) {
	                sb.append("null");
	            }
	        }
	        return sb.append('}').toString();
	    }
	    
	    // Fallback: toString
	    return '"' + escape(v.toString()) + '"';
	}

	public static String escape(String s) {
	    StringBuilder sb = new StringBuilder(s.length() + 16);
	    for (int i = 0; i < s.length(); i++) {
	        char c = s.charAt(i);
	        switch (c) {
	            case '\\': sb.append("\\\\"); break;
	            case '"':  sb.append("\\\""); break;
	            case '\n': sb.append("\\n");  break;
	            case '\r': sb.append("\\r");  break;
	            case '\t': sb.append("\\t");  break;
	            case '\b': sb.append("\\b");  break;
	            case '\f': sb.append("\\f");  break;
	            default:
	                if (c < 0x20 || c == 0x7F) {
	                    sb.append(String.format("\\u%04x", (int)c));
	                } else {
	                    sb.append(c);
	                }
	        }
	    }
	    return sb.toString();
	}

	public static String packetToString(Packet packet) {
		try {
			// STATUS
			if (packet instanceof C00PacketServerQuery) {
				C00PacketServerQuery packed = (C00PacketServerQuery) packet;
				return "C00PacketServerQuery()";
			}

			if (packet instanceof C01PacketPing) {
				C01PacketPing packed = (C01PacketPing) packet;
				return "C01PacketPing(clientTime=" + packed.getClientTime() + ")";
			}

			// LOGIN
			if (packet instanceof C00Handshake) {
				C00Handshake packed = (C00Handshake) packet;
				return "C00Handshake(PROTOCOL_VER=" + packed.getProtocolVersion() + ",IP=" + packed.getIP() + ",PORT="
						+ packed.getPort() + ",REQUESTED_STATE=" + packed.getRequestedState().toString() + ")";
			}

			if (packet instanceof C00PacketLoginStart) {
				C00PacketLoginStart packed = (C00PacketLoginStart) packet;
				return "C00PacketLoginStart(uuid=" + packed.getProfile().getId() + ",name="
						+ packed.getProfile().getName() + ",properties=" + packed.getProfile().getProperties() + ")";

			}

			// PLAY
			if (packet instanceof C00PacketKeepAlive) {
				C00PacketKeepAlive packed = (C00PacketKeepAlive) packet;
				long key = packed.getKey();
				long seconds = (key * 1000000L) / (long) 1E9; // seconds
				long minutes = seconds / 60; // minutes
				long hours = minutes / 60; // hours
				long days = hours / 24; // hours
				long day = minutes / 1440;
				long rem = minutes % 1440;
				long hour = rem / 60;
				long Minute = rem % 60;
				StringBuilder sb = new StringBuilder();
				if (day > 0)
					sb.append(day + " days ");
				if (hour > 0)
					sb.append(hour + " hours ");
				if (Minute > 0)
					sb.append(Minute + " minutes");
				return "C00PacketKeepAlive(key=" + packed.getKey() + ", " + sb + ")";
			}
			if (packet instanceof C01PacketChatMessage) {
				C01PacketChatMessage packed = (C01PacketChatMessage) packet;
				return "C01PacketChatMessage(message=" + packed.getMessage() + ")";
			}
			if (packet instanceof C02PacketUseEntity) {
				C02PacketUseEntity packed = (C02PacketUseEntity) packet;
				return "C02PacketUseEntity(id=" + packed.getID() + ",action=" + packed.getAction() + ",hitvec="
						+ packed.getHitVec() + ")";
			}
			if (packet instanceof C03PacketPlayer) {
				if (packet instanceof C03PacketPlayer.C04PacketPlayerPosition) {
					C03PacketPlayer.C04PacketPlayerPosition packed = (C03PacketPlayer.C04PacketPlayerPosition) packet;
					return "C04PacketPlayerPosition(x=" + packed.getX() + ",y=" + packed.getY() + ",z=" + packed.getZ()
							+ ",onGround=" + packed.onGround() + ")";
				}
				if (packet instanceof C03PacketPlayer.C05PacketPlayerLook) {
					C03PacketPlayer.C05PacketPlayerLook packed = (C03PacketPlayer.C05PacketPlayerLook) packet;
					return "C05PacketPlayerLook(yaw=" + packed.getYaw() + ",pitch=" + packed.getPitch() + ",onGround="
							+ packed.onGround() + ")";
				}
				if (packet instanceof C03PacketPlayer.C06PacketPlayerPosLook) {
					C03PacketPlayer.C06PacketPlayerPosLook packed = (C03PacketPlayer.C06PacketPlayerPosLook) packet;
					return "C06PacketPlayerPosLook(x=" + packed.getX() + ",y=" + packed.getY() + ",z=" + packed.getZ()
							+ ",yaw=" + packed.getYaw() + ",pitch=" + packed.getPitch() + ",onGround="
							+ packed.onGround() + ")";
				}
				C03PacketPlayer packed = (C03PacketPlayer) packet;
				return "C03PacketPlayer(onGround=" + packed.onGround() + ")";
			}

			if (packet instanceof C07PacketPlayerDigging) {
				C07PacketPlayerDigging packed = (C07PacketPlayerDigging) packet;
				return "C07PacketPlayerDigging(status=" + packed.getStatus() + ",position=" + packed.getPosition()
						+ ",facing=" + packed.getFacing() + ")";
			}

			if (packet instanceof C08PacketPlayerBlockPlacement) {
				C08PacketPlayerBlockPlacement packed = (C08PacketPlayerBlockPlacement) packet;
				ItemStack stack = packed.getStack();
				return "C08PacketPlayerBlockPlacement(blockPos={" + packed.getPosition().getX() + ","
						+ packed.getPosition().getY() + "," + packed.getPosition().getZ() + "},placedBlockDirection="
						+ packed.getPlacedBlockDirection() + ",item="
						+ (stack != null && stack.getItem() != null ? stack.getDisplayName() : "null") + ",facingX"
						+ packed.getPlacedBlockOffsetX() + ",facingY" + packed.getPlacedBlockOffsetY() + ",facingZ"
						+ packed.getPlacedBlockOffsetZ() + ")";
			}

			if (packet instanceof C09PacketHeldItemChange) {
				C09PacketHeldItemChange packed = (C09PacketHeldItemChange) packet;
				return "C09PacketHeldItemChange(slotId=" + packed.getSlotId() + ")";
			}

			if (packet instanceof C0APacketAnimation) {
				return "C0APacketAnimation()";
			}

			if (packet instanceof C0BPacketEntityAction) {
				C0BPacketEntityAction packed = (C0BPacketEntityAction) packet;
				return "C0BPacketEntityAction(entityID=" + packed.getID() + ",action=" + packed.getAction() + ",aux="
						+ packed.getAuxData() + ")";
			}

			if (packet instanceof C0CPacketInput) {
				C0CPacketInput packed = (C0CPacketInput) packet;
				return "C0CPacketInput(forwardSpd=" + packed.getForwardSpeed() + ",strafeSpd=" + packed.getStrafeSpeed()
						+ ")";
			}

			if (packet instanceof C0DPacketCloseWindow) {
				C0DPacketCloseWindow packed = (C0DPacketCloseWindow) packet;
				return "C0DPacketCloseWindow(windowID=" + packed.getWindowID() + ")";
			}

			if (packet instanceof C0EPacketClickWindow) {
				C0EPacketClickWindow packed = (C0EPacketClickWindow) packet;
				return "C0EPacketClickWindow(windowId=," + packed.getWindowId() + "slotId=" + packed.getSlotId()
						+ ",usedButton=" + packed.getUsedButton() + ",mode=" + packed.getMode() + ",clickedItem="
						+ (packed.getClickedItem() != null ? packed.getClickedItem().getDisplayName() : "null")
						+ ",actionNumber=" + packed.getActionNumber() + ")";
			}

			if (packet instanceof C0FPacketConfirmTransaction) {
				C0FPacketConfirmTransaction packed = (C0FPacketConfirmTransaction) packet;
				return "C0FPacketConfirmTransaction(uid=" + packed.getUid() + ",windowId=" + packed.getWindowId()
						+ ",accepted=" + packed.getAccepted() + ")";
			}
			if (packet instanceof C10PacketCreativeInventoryAction) {
				C10PacketCreativeInventoryAction packed = (C10PacketCreativeInventoryAction) packet;
				return "C10PacketCreativeInventoryAction(slotID=" + packed.getSlotId() + ",item="
						+ packed.getStack().getDisplayName() + ")";
			}

			if (packet instanceof C11PacketEnchantItem) {
				C11PacketEnchantItem packed = (C11PacketEnchantItem) packet;
				return "C11PacketEnchantItem(windowID=" + packed.getWindowId() + ",button=" + packed.getButton() + ")";
			}

			if (packet instanceof C12PacketUpdateSign) {
				C12PacketUpdateSign packed = (C12PacketUpdateSign) packet;
				return "C12PacketUpdateSign(blockPos=" + packed.getPosition() + ",lines=" + packed.getLines() + ")";
			}

			if (packet instanceof C13PacketPlayerAbilities) {
				C13PacketPlayerAbilities packed = (C13PacketPlayerAbilities) packet;
				return "C13PacketPlayerAbilities(invulnerable=" + packed.isInvulnerable() + ",flying="
						+ packed.isFlying() + ",canFly=" + packed.isAllowFlying() + ",isCreative="
						+ packed.isCreativeMode() + ",flySpeed=" + packed.getFlySpeed() + ",walkSpeed="
						+ packed.getWalkSpeed();
			}

			if (packet instanceof C14PacketTabComplete) {
				C14PacketTabComplete packed = (C14PacketTabComplete) packet;
				return "C14PacketTabComplete(message=" + packed.getMessage() + ",targetBlock=" + packed.getTargetBlock()
						+ ")";
			}

			if (packet instanceof C15PacketClientSettings) {
				C15PacketClientSettings packed = (C15PacketClientSettings) packet;
				return "C15PacketClientSettings(lang=" + packed.getLang() + ",view=" + packed.getView()
						+ ",chatVisibility=" + packed.getChatVisibility() + ",enableColors=" + packed.getEnableColors()
						+ ",modelPartFlags=" + packed.getModelPartFlags() + ")";
			}

			if (packet instanceof C16PacketClientStatus) {
				C16PacketClientStatus packed = (C16PacketClientStatus) packet;
				return "C16PacketClientStatus(status" + packed.getStatus() + ")";
			}

			if (packet instanceof C17PacketCustomPayload) {
				C17PacketCustomPayload packed = (C17PacketCustomPayload) packet;
				return "C17PacketCustomPayload(channelName=" + packed.getChannelName() + ",bufferData="
						+ new String(packed.getBufferData().array(), StandardCharsets.UTF_8) + ")";
			}

			if (packet instanceof C18PacketSpectate) {
				C18PacketSpectate packed = (C18PacketSpectate) packet;
				return "C18PacketSpectate(uuid=" + packed.getUUID() + ")";
			}

			if (packet instanceof C19PacketResourcePackStatus) {
				C19PacketResourcePackStatus packed = (C19PacketResourcePackStatus) packet;
				return "C19PacketResourcePackStatus(hash=" + packed.hash + ",action=" + String.valueOf(packed.status)
						+ ")";
			}

			// SERVER
			if (packet instanceof S48PacketResourcePackSend) {
				S48PacketResourcePackSend p = (S48PacketResourcePackSend)packet;
				return "S48PacketResourcePackSend(url="+p.getURL().toString()+",hash="+p.getHash()+")";
			}
			
			if (packet instanceof S00PacketKeepAlive) {
				S00PacketKeepAlive packed = (S00PacketKeepAlive) packet;
				return "S00PacketKeepAlive(key=" + packed.getId() + ")";
			}

			if (packet instanceof S00PacketServerInfo) {
				S00PacketServerInfo p = (S00PacketServerInfo)packet;
				return "S00PacketServerInfo(desc="+p.getResponse().getServerDescription().getUnformattedText()+",playerCount="+p.getResponse().getPlayerCountData().getOnlinePlayerCount()+"/"+p.getResponse().getPlayerCountData().getMaxPlayers()+",protocol="+p.getResponse().getProtocolVersionInfo().getName() + "("+p.getResponse().getProtocolVersionInfo().getProtocol()+")"+",favicon="+p.getResponse().getFavicon()+")";
			}
			
			if (packet instanceof S01PacketJoinGame) {
				S01PacketJoinGame packed = (S01PacketJoinGame) packet;
				if (mc.theWorld != null) {
					Entity ent = mc.theWorld.getEntityByID(packed.getEntityId());
					String entname = ent != null ? ent.getDisplayName().getFormattedText() : "" + packed.getEntityId();
					return "S01PacketJoinGame(entity=" + entname + "(" + packed.getEntityId() + ")" + ",gameType="
							+ String.valueOf(packed.getGameType()) + ",hardcoreMode=" + packed.isHardcoreMode()
							+ ",dimension=" + packed.getDimension() + ",difficulty=" + packed.getDifficulty().toString()
							+ ",maxPlayers=" + packed.getMaxPlayers() + ",worldType="
							+ String.valueOf(packed.getWorldType()) + ",reducedDebugInfo=" + packed.isReducedDebugInfo()
							+ ")";
				} else {
					return "S01PacketJoinGame()";
				}
			}
			
			if (packet instanceof S37PacketStatistics) {
				S37PacketStatistics p = (S37PacketStatistics)packet;
				String map = "";
				for (StatBase e : p.func_148974_c().keySet()) {
					map = map + e.getStatName().getFormattedText() + " " + p.func_148974_c().get(e).toString() + "\n";
				}
				return "S37PacketStatistics(stats="+map+")";
			}

			if (packet instanceof S45PacketTitle) {
				S45PacketTitle p = (S45PacketTitle)packet;
				String message = "";
				if (p.getMessage() != null) {
					message = p.getMessage().getFormattedText();
				}
				return "S45PacketTitle(type="+p.getType().toString()+",message="+message+",fade"+")";
			}
			
			if (packet instanceof S01PacketEncryptionRequest) {
				S01PacketEncryptionRequest p = (S01PacketEncryptionRequest) packet;
				return "S01PacketEncryptionRequest(serverId=" + p.getServerId() + ",publicKey="
						+ p.getPublicKey().toString() + ",verifyToken=" + String.valueOf(p.getVerifyToken()) + ")";
			}

			if (packet instanceof S02PacketLoginSuccess) {
				S02PacketLoginSuccess p = (S02PacketLoginSuccess) packet;
				return "S02PacketLoginSuccess(uuid" + p.getProfile().getId() + ",name=" + p.getProfile().getName()
						+ ",properties=" + p.getProfile().getProperties() + ")";
			}

			if (packet instanceof S03PacketEnableCompression) {
				S03PacketEnableCompression p = (S03PacketEnableCompression) packet;
				return "S03PacketEnableCompression(compressionThreshold=" + p.getCompressionTreshold() + ")";
			}

			if (packet instanceof S02PacketChat) {
				S02PacketChat packed = (S02PacketChat) packet;
				// Type = 2 for above action bar, anything else for chat window.
				return "S02PacketChat(message=" + packed.getChatComponent().getFormattedText() + ",type="
						+ packed.getType() + ")";
			}

			if (packet instanceof S03PacketTimeUpdate) {
				S03PacketTimeUpdate packed = (S03PacketTimeUpdate) packet;
				return "S03PacketTimeUpdate(totalWorldTime=" + packed.getTotalWorldTime() + ",totalTime="
						+ packed.getTotalWorldTime() + ")";
			}

			if (packet instanceof S04PacketEntityEquipment) {
				S04PacketEntityEquipment packed = (S04PacketEntityEquipment) packet;
				Entity ent = mc.theWorld.getEntityByID(packed.getEntityID());
				String name = ent != null ? ent.getDisplayName().getFormattedText() : "" + packed.getEntityID();
				return "S04PacketEntityEquipment(entity=" + name + "(" + packed.getEntityID() + ")" + ",equipmentSlot="
						+ packed.getEquipmentSlot() + ",item="
						+ (packed.getItemStack() != null ? packed.getItemStack().getDisplayName() : "null") + ")";
			}

			if (packet instanceof S05PacketSpawnPosition) {
				S05PacketSpawnPosition packed = (S05PacketSpawnPosition) packet;
				return "S05PacketSpawnPosition(spawnBlockPos=" + packed.getSpawnPos() + ")";
			}

			if (packet instanceof S06PacketUpdateHealth) {
				S06PacketUpdateHealth packed = (S06PacketUpdateHealth) packet;
				return "S06PacketUpdateHealth(health=" + packed.getHealth() + ",foodLevel=" + packed.getFoodLevel()
						+ ",saturation=" + packed.getSaturationLevel() + ")";
			}

			if (packet instanceof S07PacketRespawn) {
				S07PacketRespawn packed = (S07PacketRespawn) packet;
				return "S07PacketRespawn(dimensionID=" + packed.getDimensionID() + ",difficulty="
						+ packed.getDifficulty().toString() + ",worldType=" + packed.getWorldType().toString()
						+ ",gameType=" + packed.getGameType().toString() + ")";
			}

			if (packet instanceof S08PacketPlayerPosLook) {
				S08PacketPlayerPosLook packed = (S08PacketPlayerPosLook) packet;
				return "S08PacketPlayerPosLook(x=" + packed.getX() + ",y=" + packed.getY() + ",z=" + packed.getZ()
						+ ",yaw=" + packed.getYaw() + ",pitch=" + packed.getPitch() + ")";
			}

			if (packet instanceof S09PacketHeldItemChange) {
				S09PacketHeldItemChange packed = (S09PacketHeldItemChange) packet;
				return "S09PacketHeldItemChange(hotbarIndex=" + packed.getHeldItemHotbarIndex() + ")";
			}

			if (packet instanceof S0APacketUseBed) {
				S0APacketUseBed packed = (S0APacketUseBed) packet;
				return "S0APacketUseBed(player=" + packed.getPlayer(mc.theWorld).getDisplayName().getFormattedText()
						+ "blockPos=" + packed.getBedPosition().toString() + ")";
			}

			if (packet instanceof S0BPacketAnimation) {
				S0BPacketAnimation packed = (S0BPacketAnimation) packet;
				return "S0BPacketAnimation(entity=" + mc.theWorld.getEntityByID(packed.getEntityID()).getDisplayName().getFormattedText()
						+ ",animationType=" + packed.getAnimationType() + ")";
			}

			if (packet instanceof S0CPacketSpawnPlayer) {
				S0CPacketSpawnPlayer packed = (S0CPacketSpawnPlayer) packet;
				Entity ent = mc.theWorld.getEntityByID(packed.getEntityID());
				String name = ent != null ? ent.getDisplayName().getFormattedText() : "" + packed.getEntityID();
				return "S0CPacketSpawnPlayer(entity=" + name + "(" + packed.getEntityID() + ")" + ",playerId="
						+ packed.getPlayer().toString() + ",x=" + packed.getX() + ",y=" + packed.getY() + ",z="
						+ packed.getZ() + ",yaw=" + packed.getYaw() + ",pitch=" + packed.getPitch() + ",currentItem="
						+ packed.getCurrentItemID() + ")";
			}

			if (packet instanceof S0DPacketCollectItem) {
				S0DPacketCollectItem packed = (S0DPacketCollectItem) packet;
				Entity ent = mc.theWorld.getEntityByID(packed.getEntityID());
				String name = ent != null ? ent.getDisplayName().getFormattedText() : "" + packed.getEntityID();
				return "S0DPacketCollectItem(collectedItemEntityId=" + packed.getCollectedItemEntityID() + ",entityId="
						+ name + ")";
			}

			if (packet instanceof S0EPacketSpawnObject) {
				S0EPacketSpawnObject packed = (S0EPacketSpawnObject) packet;
				Entity ent = mc.theWorld.getEntityByID(packed.getEntityID());
				String entname = ent != null ? ent.getDisplayName().getFormattedText() : "" + packed.getEntityID();
				return "S0EPacketSpawnObject(entity=" + entname + "(" + packed.getEntityID() + ")" + ",x="
						+ packed.getX() + ",y=" + packed.getY() + ",z=" + packed.getZ() + ",yaw=" + packed.getYaw()
						+ ",pitch=" + packed.getPitch() + ",type=" + packed.getType() + ",networkID="
						+ packed.getNetworkID() + ")";
			}

			if (packet instanceof S0FPacketSpawnMob) {
				S0FPacketSpawnMob packed = (S0FPacketSpawnMob) packet;
				Entity ent = mc.theWorld.getEntityByID(packed.getEntityID());
				String entname = ent != null ? ent.getName() : "" + packed.getEntityID();
				return "S0FPacketSpawnMob(name=" + entname + ",entity=" + entname + "(" + packed.getEntityID() + ")"
						+ ",x=" + packed.getX() + ",y=" + packed.getY() + ",z=" + packed.getZ() + ")";
			}

			if (packet instanceof S10PacketSpawnPainting) {
				S10PacketSpawnPainting packed = (S10PacketSpawnPainting) packet;
				EntityPainting paint = (EntityPainting) mc.theWorld.getEntityByID(packed.getEntityID());
				String painting = paint != null ? paint.getDisplayName().getFormattedText() : "" + packed.getEntityID();
				return "S10PacketSpawnPainting(entity=" + painting + "(" + packed.getEntityID() + ")" + ",title="
						+ paint.art.title + ",position=" + paint.getHangingPosition() + ",facing="
						+ paint.facingDirection + ")";
			}

			if (packet instanceof S11PacketSpawnExperienceOrb) {
				S11PacketSpawnExperienceOrb packed = (S11PacketSpawnExperienceOrb) packet;
				Entity ent = mc.theWorld.getEntityByID(packed.getEntityID());
				String entname = ent != null ? ent.getDisplayName().getFormattedText() : "" + packed.getEntityID();
				return "S11PacketSpawnExperienceOrb(entity=" + entname + "(" + packed.getEntityID() + ")" + ",x="
						+ packed.getX() + ",y=" + packed.getY() + ",z=" + packed.getZ() + ",xpValue="
						+ packed.getXPValue() + ")";
			}

			if (packet instanceof S12PacketEntityVelocity) {
				S12PacketEntityVelocity packed = (S12PacketEntityVelocity) packet;
				Entity ent = mc.theWorld.getEntityByID(packed.getEntityID());
				String name = ent != null ? ent.getDisplayName().getFormattedText() : "" + packed.getEntityID();
				return "S12PacketEntityVelocity(entity=" + name + "(" + packed.getEntityID() + ")" + ",motionX="
						+ packed.getMotionX() + ",motionY=" + packed.getMotionY() + ",motionZ=" + packed.getMotionZ()
						+ ")";
			}

			if (packet instanceof S13PacketDestroyEntities) {
				S13PacketDestroyEntities packed = (S13PacketDestroyEntities) packet;
				String ids = "";
				for (int i : packed.getEntityIDs()) {
					ids = ids + i;
				}
				return "S13PacketDestroyEntities(entityIds={" + ids + "})";
			}

			if (packet instanceof S1DPacketEntityEffect) {
				S1DPacketEntityEffect packed = (S1DPacketEntityEffect) packet;
				return "S1DPacketEntityEffect(entityID=" + packed.getEntityId() + ",effectID=" + packed.getEffectId()
						+ ",amplifier=" + packed.getAmplifier() + ",duration=" + packed.getDuration() + ")";
			}

			if (packet instanceof S28PacketEffect) {
				S28PacketEffect p = (S28PacketEffect) packet;
				return "S28PacketEffect(soundType=" + p.getSoundType() + ",soundData=" + p.getSoundData() + ",soundPos="
						+ p.getSoundPos();
			}

			if (packet instanceof S3EPacketTeams) {
				S3EPacketTeams packed = (S3EPacketTeams) packet;
				return "S3EPacketTeams(name=" + packed.getName() + ",displayName=" + packed.getDisplayName()
						+ ",prefix=" + packed.getPrefix() + ",suffix=" + packed.getSuffix() + ",nameTagVisibility="
						+ packed.getNametagVisibility() + ",color=" + packed.getColor() + ",players="
						+ listToString((List<String>) packed.getPlayers().stream()
								.map(p -> String.valueOf(p)).collect(Collectors.toList()))
						+ ",action=" + packed.getAction() + ",friendlyFlags=" + packed.getFriendlyFlag() + ")";
			}

			if (packet instanceof S38PacketPlayerListItem) {
				S38PacketPlayerListItem packed = (S38PacketPlayerListItem) packet;
				String players = "";
				for (String str : packed.getPlayers().stream().map(p -> p.toString()).collect(Collectors.toList()))
					players = players + str;
				return "S38PacketPlayerListItem(action=" + packed.getAction() + ",players=" + players + ")";
			}

			if (packet instanceof S3CPacketUpdateScore) {
				S3CPacketUpdateScore packed = (S3CPacketUpdateScore) packet;
				return "S3CPacketUpdateScore(name=" + packed.getPlayerName() + ",objective=" + packed.getObjectiveName()
						+ ",scorePoints=" + packed.getScoreValue() + ",action="
						+ toString_nulchk(packed.getScoreAction()) + ")";
			}

			if (packet instanceof S3BPacketScoreboardObjective) {
				S3BPacketScoreboardObjective packed = (S3BPacketScoreboardObjective) packet;
				return "S3BPacketScoreboardObjective(objectiveName=" + packed.getObjectiveName() + ",objectiveValue="
						+ packed.getObjectiveValue() + ",renderType=" + packed.getType() + ",field_149342_c="
						+ packed.func_149338_e() + ")";
			}

			if (packet instanceof S29PacketSoundEffect) {
				S29PacketSoundEffect packed = (S29PacketSoundEffect) packet;
				return "S29PacketSoundEffect(soundName=" + packed.getSoundName() + ",pitch=" + packed.getPitch()
						+ ",volume=" + packed.getVolume() + ",x=" + packed.getX() + ",y=" + packed.getY() + ",z="
						+ packed.getZ() + ")";
			}

			if (packet instanceof S39PacketPlayerAbilities) {
				S39PacketPlayerAbilities packed = (S39PacketPlayerAbilities) packet;
				return "S39PacketPlayerAbilities(invulnerable=" + packed.isInvulnerable() + ",flying="
						+ packed.isFlying() + ",canFly=" + packed.isAllowFlying() + ",isCreative="
						+ packed.isCreativeMode() + ",flySpeed=" + packed.getFlySpeed() + ",walkSpeed="
						+ packed.getWalkSpeed() + ")";
			}

			if (packet instanceof S22PacketMultiBlockChange) {
				S22PacketMultiBlockChange packed = (S22PacketMultiBlockChange) packet;
				String cB = "{";
				for (BlockUpdateData d : packed.getChangedBlocks()) {
					cB = cB + d.toString() + "],";
				}
				try {
					cB = Pattern.compile(",$").matcher(cB).replaceAll("");
				} catch (Exception e) {
					e.printStackTrace();
				}
				cB = cB + "}";

				String chunkStr = "[startX=" + packed.chunkPosCoord.getXStart() + ",endX="
						+ packed.chunkPosCoord.getXEnd() + ",startZ=" + packed.chunkPosCoord.getZStart() + ",endZ="
						+ packed.chunkPosCoord.getZEnd();
				return "S22PacketMultiBlockChange(changedBlocks=" + cB + ",chunkPosCoord=" + chunkStr + ")";
			}

			if (packet instanceof S32PacketConfirmTransaction) {
				S32PacketConfirmTransaction packed = (S32PacketConfirmTransaction) packet;
				return "S32PacketConfirmTransaction(windowID=" + packed.getWindowId() + ",uid="
						+ packed.getActionNumber() + ",accepted=" + packed.func_148888_e() + ")";
			}

			if (packet instanceof S33PacketUpdateSign) {
				S33PacketUpdateSign s = (S33PacketUpdateSign) packet;
				String lines = "";
				for (IChatComponent line : s.getLines()) {
					lines = lines + line.getUnformattedText();
				}
				String name = "";
				if (mc.thePlayer.worldObj != null) {
					name = mc.thePlayer.worldObj.getProviderName();
				}
				return "S33PacketUpdateSign(world=" +name+ ",blockPos="
						+ s.getPos().toString() + ",lines=" + lines + ")";
			}

			if (packet instanceof S34PacketMaps) {
				S34PacketMaps pack = (S34PacketMaps) packet;
				return "S34PacketMaps(" + pack.getMapId() + ")";
			}

			if (packet instanceof S19PacketEntityStatus) {
				S19PacketEntityStatus packed = (S19PacketEntityStatus) packet;
				Entity ent = packed.getEntity(mc.theWorld);
				String name = ent != null ? packed.getEntity(mc.theWorld).getDisplayName().getFormattedText()
						: "" + packed.getID();
				return "S19PacketEntityStatus(entity=" + name + ",opCode=" + packed.getOpCode() + ")";
			}

			if (packet instanceof S2FPacketSetSlot) {
				S2FPacketSetSlot packed = (S2FPacketSetSlot) packet;
				String name = packed.func_149174_e() == null ? "null" : packed.func_149174_e().getDisplayName();
				return "S2FPacketSetSlot(windowId=" + packed.func_149175_c() + ",slot=" + packed.func_149173_d()
						+ ",item=" + name + ")";
			}

			if (packet instanceof S2APacketParticles) {
				S2APacketParticles packed = (S2APacketParticles) packet;

			}

			if (packet instanceof S20PacketEntityProperties) {
				S20PacketEntityProperties p = (S20PacketEntityProperties)packet;
				return "S20PacketEntityProperties()";
			}
			
			if (packet instanceof S2BPacketChangeGameState) {
				S2BPacketChangeGameState packed = (S2BPacketChangeGameState) packet;
				return "S2BPacketChangeGameState(state=" + packed.getGameState() + ")";
			}

			if (packet instanceof S26PacketMapChunkBulk) {
				S26PacketMapChunkBulk packed = (S26PacketMapChunkBulk) packet;
				return "S26PacketMapChunkBulk(chunkData)";
			}

			if (packet instanceof S35PacketUpdateTileEntity) {
				S35PacketUpdateTileEntity packed = (S35PacketUpdateTileEntity) packet;
				return "S35PacketUpdateTileEntity(blockPos=" + toString_nulchk(packed.getPos())
						+ ",entityType=" + packed.getTileEntityType() + ",nbt="
						+ toString_nulchk(packed.getNbtCompound()) + ")";
			}

			if (packet instanceof S33PacketUpdateSign) {
				S33PacketUpdateSign packed = (S33PacketUpdateSign) packet;
				return "S33PacketUpdateSign(lines" + packed.getLines().toString() + ")";
			}

			if (packet instanceof S1BPacketEntityAttach) {
				S1BPacketEntityAttach packed = (S1BPacketEntityAttach) packet;
				String name = mc.theWorld.getEntityByID(packed.getEntityId()) != null
						? mc.theWorld.getEntityByID(packed.getEntityId()).getName()
						: packed.getEntityId() + "";
				return "S1BPacketEntityAttach(leash=" + packed.getLeash() + ",entity=" + packed.getEntityId() + ")";
			}

			if (packet instanceof S42PacketCombatEvent) {
				S42PacketCombatEvent packed = (S42PacketCombatEvent) packet;
				String name = packed.entity != null ? packed.entity.getName() : packed.entityID + "";
				return "S42PacketCombatEvent(entity=" + name + ",event=" + packed.eventType.toString() + ")";
			}

			if (packet instanceof S3FPacketCustomPayload) {
				S3FPacketCustomPayload payload = (S3FPacketCustomPayload) packet;
				ByteBuf buf = payload.getBufferData();
				String bufferString = "";
				if (payload.getChannelName().equalsIgnoreCase("MC|Brand")) {
					bufferString = new String(payload.getBufferData().array(), StandardCharsets.US_ASCII);
				} else if (payload.getChannelName().equalsIgnoreCase("spoof:srv_pl")) {
					byte[] arr = payload.getBufferData().array();
					String tryy = "";
					int i = 0;
					String first = new String(arr, StandardCharsets.UTF_8);
					bufferString = first;
				} else {
					byte[] arr = payload.getBufferData().array();
					bufferString = new String(arr, StandardCharsets.US_ASCII);
				}
				/*
				 * int i = 0; int chunk = 0; byte b;
				 * 
				 * do { b = payload.getBufferData().readByte(); i |= (b & 127) << chunk++ * 7;
				 * 
				 * if (chunk > 5) { throw new RuntimeException("VarInt too big"); } } while ((b
				 * & 128) == 128);
				 * 
				 * int len = i;
				 * 
				 * byte[] buffer = new byte[len]; buf.readBytes(buffer); bufferString = new
				 * String(buffer, StandardCharsets.UTF_8);
				 */
				return ("S3FPacketCustomPayload(channel=" + payload.getChannelName() + ",bufferData=" + bufferString);
				// new String(payload.getBufferData().array(), StandardCharsets.UTF_8))
			}

			if (packet instanceof S47PacketPlayerListHeaderFooter) {
				S47PacketPlayerListHeaderFooter p = (S47PacketPlayerListHeaderFooter) packet;
				return "S47PacketPlayerListHeaderFooter(header="
						+ StringUtils.removeChatColors(p.getHeader().getFormattedText().replaceAll("\n", ""))
						+ ",footer=" + StringUtils.removeChatColors(p.getFooter().getFormattedText()) + ")";
			}

			/*
			 * Player packets
			 */
			boolean ignorePlayers = isTypeInstanceOf(packet, S15PacketEntityRelMove.class,
					S16PacketEntityLook.class, S17PacketEntityLookMove.class, S18PacketEntityTeleport.class,
					S19PacketEntityHeadLook.class, S20PacketEntityProperties.class, S1CPacketEntityMetadata.class,
					S04PacketEntityEquipment.class, S3CPacketUpdateScore.class, S12PacketEntityVelocity.class,
					S3EPacketTeams.class, S0BPacketAnimation.class, S02PacketChat.class, S38PacketPlayerListItem.class);
			if (packet instanceof S14PacketEntity) {
				S14PacketEntity s = (S14PacketEntity) packet;
				boolean ground = s.getOnGround();
				boolean rotating = s.func_149060_h();
				if (mc.theWorld != null) {
				Entity ent = s.getEntity(mc.theWorld);
				if (ent != null) {
					double x = (double) (ent.serverPosX + s.getPosX()) / 32.0D;
					double y = (double) (ent.serverPosY + s.getPosY()) / 32.0D;
					double z = (double) (ent.serverPosZ + s.getPosZ()) / 32.0D;
					float yaw = s.func_149060_h() ? (float) (s.getYaw() * 360) / 256.0F : ent.rotationYaw;
					float pitch = s.func_149060_h() ? (float) (s.getPitch() * 360) / 256.0F : ent.rotationPitch;
					if (packet instanceof S15PacketEntityRelMove)
						return "S15PacketEntityRelMove(name=" + ent.getName() + ",posX=" + x + ",posY=" + y
								+ ",posZ=" + z + ",ground=" + ground + ")";
					if (packet instanceof S16PacketEntityLook)
						return "S16PacketEntityLook(name=" + ent.getName() + ",yaw=" + yaw + ",pitch="
								+ pitch + ",ground=" + ground + ",rotating=" + rotating + ")";
					if (packet instanceof S17PacketEntityLookMove)
						return "S15PacketEntityRelMove(name=" + ent.getName() + ",posX=" + x + ",posY=" + y
								+ ",posZ=" + z + ",yaw=" + yaw + ",pitch=" + pitch + ",ground=" + ground + ",rotating="
								+ rotating + ")";
				}
				} else {
					S14PacketEntity s2 = (S14PacketEntity)packet;
					return "S14PacketEntity";
				}
			}

			if (packet instanceof S18PacketEntityTeleport) {
				S18PacketEntityTeleport s = (S18PacketEntityTeleport) packet;
				double x = s.getX() / 32;
				float y = s.getY() / 32;
				float z = s.getZ() / 32;
				float yaw = (s.getYaw() * 360) / 256.0F;
				float pitch = (s.getPitch() * 360) / 256.0F;
				boolean ground = s.getOnGround();
				Entity e = mc.theWorld.getEntityByID(s.getEntityId());
				String name = e != null ? mc.theWorld.getEntityByID(s.getEntityId()).getName() : "null";
				return "S18PacketEntityTeleport(name=" + name + ",posX=" + x + ",posY=" + y + ",posZ=" + z + ",yaw="
						+ yaw + ",pitch=" + pitch + ",ground=" + ground + ")";
			}

			if (packet instanceof S19PacketEntityHeadLook) {
				S19PacketEntityHeadLook s = (S19PacketEntityHeadLook) packet;
				return "S19PacketEntityHeadLook(yaw=" + s.getYaw() + ")";
			}

			if (packet instanceof S1CPacketEntityMetadata) {
				S1CPacketEntityMetadata s = (S1CPacketEntityMetadata) packet;
				Entity ent = mc.theWorld.getEntityByID(s.getEntityId());
				String str = "";
				if (s.func_149376_c() != null) {
					str = s.func_149376_c().toString();				}
				return "S1CPacketEntityMetadata(name=" + (ent != null ? ent.getName() : "null") + ",data="+ str;
			}

		} catch (Exception e) {
			e.printStackTrace();
		}
		return packet.getClass().getSimpleName();
	}

	public static <T> boolean isTypeInstanceOf(T type,Class<?>...classes) {for(Class<?> clazz:classes)if(clazz.isInstance(type))return true;return false;}
	public static String toString_nulchk(Object obj) {
		String objStr = obj != null ? obj.toString() : "null";
		return objStr;
	}
	public static String listToString(List<String> list) {
		String result = "";
		for (String str : list) result = result + str;
		return result;
	}
	public static String dashUUID(String uuid) {
		return uuid.replaceFirst("(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)", "$1-$2-$3-$4-$5");
	}
}
