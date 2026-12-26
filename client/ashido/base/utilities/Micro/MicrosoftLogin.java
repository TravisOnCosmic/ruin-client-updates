package client.ashido.base.utilities.Micro;

import com.sun.net.httpserver.HttpServer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;
import net.minecraft.util.Util;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.AccessController;
import java.security.PrivilegedActionException;
import java.security.PrivilegedExceptionAction;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.Logger;

public class MicrosoftLogin {

	private static final String CLIENT_ID = "c36a9fb6-4f2a-41ff-90bd-ae7cc92031eb";
	private static final int PORT = 9675;
	private static HttpServer server;

	public static final Logger LOGGER = Minecraft.getMinecraft().logger;
    public static final Executor EXECUTOR = Executors.newSingleThreadExecutor(r -> new Thread(r, "Account Executor"));
	
	public static void openUrl(URL p_137651_) {
		try {
			Process process = AccessController.doPrivileged((PrivilegedExceptionAction<Process>) (() -> {
				return Runtime.getRuntime().exec(getOpenUrlArguments(p_137651_));
			}));

			for (String s : IOUtils.readLines(process.getErrorStream())) {
				LOGGER.error(s);
			}

			process.getInputStream().close();
			process.getErrorStream().close();
			process.getOutputStream().close();
		} catch (IOException | PrivilegedActionException privilegedactionexception) {
			LOGGER.error("Couldn't open url '{}'", p_137651_, privilegedactionexception);
		}

	}

	// windows
	protected static String[] getOpenUrlArguments(URL p_137662_) {
		if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac")) {
			return new String[] { "open", p_137662_.toString() };
		}
		return new String[] { "rundll32", "url.dll,FileProtocolHandler", p_137662_.toString() };
	}

	// 1. Entry Point: Triggers the browser login, gets a token, and updates the
	// game session.
	public static void authenticate() {
		authenticate(null);
	}

	public static void authenticate(Consumer<SessionInfo> onSuccess) {
		authenticate(onSuccess, null);
	}

	public static void authenticate(Consumer<SessionInfo> onSuccess, Consumer<String> onFailure) {
		authorizeUser(refreshToken -> {
			System.out.println("Acquired Microsoft authorization. Logging in...");
			SessionInfo session = login(refreshToken);

			if (session != null) {
				Minecraft.getMinecraft().addScheduledTask(() -> {
					Session authenticated = new Session(session.username, session.uuid, session.mcToken, "mojang");
					authenticated.setRefreshToken(session.newRefreshToken);
					Minecraft.getMinecraft().session = authenticated;
					if (onSuccess != null) onSuccess.accept(session);
					System.out.println("Login Successful: " + session.username);
				});
			} else {
				System.err.println("Login Failed.");
				if (onFailure != null)
					Minecraft.getMinecraft().addScheduledTask(() -> onFailure.accept("Microsoft login failed."));
			}
		}, onFailure);
	}

	// 2. Browser Interaction: Spins up a temp server and opens the Microsoft login
	// page.
	private static void authorizeUser(Consumer<String> callback, Consumer<String> onFailure) {
		try {
			if (server != null)
				server.stop(0);
			server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);

			// Handle the callback from the browser
			server.createContext("/", req -> {
				String query = req.getRequestURI().getQuery(); // "code=..."
				String responseText = "You can close this tab now.";

				if (query != null && query.contains("code=")) {
					String code = query.split("code=")[1].split("&")[0];

					// Exchange authorization code for the first refresh token
					AuthTokenResponse res = Http.post("https://login.live.com/oauth20_token.srf")
							.bodyForm("client_id=" + CLIENT_ID + "&code=" + code
									+ "&grant_type=authorization_code&redirect_uri=http://127.0.0.1:" + PORT)
							.sendJson(AuthTokenResponse.class);

					if (res != null) {
						callback.accept(res.refresh_token);
					} else if (onFailure != null) {
						Minecraft.getMinecraft().addScheduledTask(() -> onFailure.accept("Microsoft authorization failed."));
					}
				} else {
					responseText = "Authentication error.";
					if (onFailure != null)
						Minecraft.getMinecraft().addScheduledTask(() -> onFailure.accept("Microsoft authorization was cancelled."));
				}

				// Send browser response and kill server
				req.sendResponseHeaders(200, responseText.length());
				try (OutputStream os = req.getResponseBody()) {
					os.write(responseText.getBytes(StandardCharsets.UTF_8));
				}
				server.stop(2);
			});

			server.setExecutor(EXECUTOR);
			server.start();

			// Open the system browser
			String authUrl = "https://login.live.com/oauth20_authorize.srf?client_id=" + CLIENT_ID
					+ "&response_type=code&redirect_uri=http://127.0.0.1:" + PORT
					+ "&scope=XboxLive.signin%20offline_access";
			openUrl(new URL(authUrl));

		} catch (IOException e) {
			e.printStackTrace();
			if (onFailure != null)
				Minecraft.getMinecraft().addScheduledTask(() -> onFailure.accept("Could not start Microsoft sign-in."));
		}
	}

	// 3. API Logic: The "Waterfall" exchange of tokens.
	public static SessionInfo login(String refreshToken) {
		try {
			// Step A: Refresh Microsoft Access Token
			AuthTokenResponse msRes = Http.post("https://login.live.com/oauth20_token.srf")
					.bodyForm("client_id=" + CLIENT_ID + "&refresh_token=" + refreshToken
							+ "&grant_type=refresh_token&redirect_uri=http://127.0.0.1:" + PORT)
					.sendJson(AuthTokenResponse.class);
			if (msRes == null) {
				 System.err.println("[msRes] FAILED");
				return null;
			}

			// Step B: Authenticate with Xbox Live (XBL)
			XblResponse xblRes = Http.post("https://user.auth.xboxlive.com/user/authenticate").bodyJson(
					"{\"Properties\":{\"AuthMethod\":\"RPS\",\"SiteName\":\"user.auth.xboxlive.com\",\"RpsTicket\":\"d="
							+ msRes.access_token
							+ "\"},\"RelyingParty\":\"http://auth.xboxlive.com\",\"TokenType\":\"JWT\"}")
					.sendJson(XblResponse.class);
			if (xblRes == null) {
				 System.err.println("[XBL] FAILED");
				return null;
			}

			// Step C: Authorize with XSTS (Minecraft Services)
			XblResponse xstsRes = Http.post("https://xsts.auth.xboxlive.com/xsts/authorize")
					.bodyJson("{\"Properties\":{\"SandboxId\":\"RETAIL\",\"UserTokens\":[\"" + xblRes.Token
							+ "\"]},\"RelyingParty\":\"rp://api.minecraftservices.com/\",\"TokenType\":\"JWT\"}")
					.sendJson(XblResponse.class);
			if (xstsRes == null) {
				 System.err.println("[XSTS] FAILED");
				return null;
			}

			// Step D: Get Minecraft Access Token
			McTokenResponse mcRes = Http.post("https://api.minecraftservices.com/authentication/login_with_xbox")
			        .useDefaultAgent()
			        .header("Accept", "application/json")
			        .bodyJson("{\"identityToken\":\"XBL3.0 x="
			                + xblRes.DisplayClaims.xui[0].uhs
			                + ";"
			                + xstsRes.Token
			                + "\"}")
			        .sendJson(McTokenResponse.class);

			if (mcRes == null) {
			    System.err.println("[mcTokenRes] FAILED");
			    return null;
			}

			// Step E: Get Minecraft Profile (UUID & Name)
			ProfileResponse profileRes = Http.get("https://api.minecraftservices.com/minecraft/profile")
					.bearer(mcRes.access_token).sendJson(ProfileResponse.class);
			if (profileRes == null) {
				 System.err.println("[profileRes] FAILED");
				return null;
			}
			System.out.println("Minecraft profile acquired: " + profileRes.name);
			return new SessionInfo(mcRes.access_token, msRes.refresh_token, profileRes.id, profileRes.name);

		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	// --- Data Structures (Simple POJOs) ---

	public static class SessionInfo {
		public String mcToken, newRefreshToken, uuid, username;

		public SessionInfo(String mcToken, String newRefreshToken, String uuid, String username) {
			this.mcToken = mcToken;
			this.newRefreshToken = newRefreshToken;
			this.uuid = uuid;
			this.username = username;
		}
	}

	// JSON mapping classes
	private static class AuthTokenResponse {
		String access_token;
		String refresh_token;
	}

	private static class XblResponse {
		String Token;
		DisplayClaims DisplayClaims;

		static class DisplayClaims {
			Xui[] xui;

			static class Xui {
				String uhs;
			}
		}
	}

	private static class McTokenResponse {
		String access_token;
	}

	private static class ProfileResponse {
		String id;
		String name;
	}
}
