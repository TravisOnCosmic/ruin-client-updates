package client.ashido.base.account.ketamine;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import client.ashido.base.utilities.Micro.MicrosoftLogin.SessionInfo;

/** Account list used by the Ketamine-style manager. Never bundled into releases. */
public final class SavedAccountManager {
    public static final SavedAccountManager INSTANCE = new SavedAccountManager();
    private final File file = new File("Ruin/Accounts.json");
    private final List<Account> accounts = new ArrayList<Account>();
    private boolean loaded;

    private SavedAccountManager() { }

    public synchronized List<Account> getAccounts() {
        load();
        return Collections.unmodifiableList(new ArrayList<Account>(accounts));
    }

    public synchronized void addOffline(String username) {
        if (username == null || !username.matches("[A-Za-z0-9_]{3,16}"))
            throw new IllegalArgumentException("Enter a Minecraft name with 3-16 letters, numbers or underscores.");
        load();
        removeMatching("offline", username);
        accounts.add(new Account("offline", username, "", ""));
        save();
    }

    public synchronized void addMicrosoft(SessionInfo session) {
        load();
        removeMatching("microsoft", session.uuid);
        accounts.add(new Account("microsoft", session.username, session.uuid, session.newRefreshToken));
        save();
    }

    public synchronized void remove(Account account) {
        load();
        accounts.remove(account);
        save();
    }

    private void removeMatching(String type, String identity) {
        for (int i = accounts.size() - 1; i >= 0; i--) {
            Account account = accounts.get(i);
            String candidate = "microsoft".equals(type) ? account.uuid : account.username;
            if (type.equals(account.type) && identity.equalsIgnoreCase(candidate)) accounts.remove(i);
        }
    }

    private void load() {
        if (loaded) return;
        loaded = true;
        if (!file.isFile()) return;
        try (Reader reader = new FileReader(file)) {
            JsonElement root = new JsonParser().parse(reader);
            if (!root.isJsonArray()) return;
            for (JsonElement element : root.getAsJsonArray()) {
                try {
                    JsonObject obj = element.getAsJsonObject();
                    String type = string(obj, "type"), name = string(obj, "username");
                    String uuid = string(obj, "uuid"), refresh = string(obj, "refreshToken");
                    if (("offline".equals(type) && name.matches("[A-Za-z0-9_]{3,16}"))
                            || ("microsoft".equals(type) && !uuid.isEmpty() && !refresh.isEmpty()))
                        accounts.add(new Account(type, name, uuid, refresh));
                } catch (RuntimeException ignored) { }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Ruin] Could not read saved accounts: " + e.getMessage());
        }
    }

    private static String string(JsonObject obj, String key) {
        JsonElement value = obj.get(key);
        return value == null || value.isJsonNull() ? "" : value.getAsString();
    }

    private void save() {
        File parent = file.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) return;
        JsonArray data = new JsonArray();
        for (Account account : accounts) {
            JsonObject obj = new JsonObject();
            obj.addProperty("type", account.type);
            obj.addProperty("username", account.username);
            if (account.isMicrosoft()) {
                obj.addProperty("uuid", account.uuid);
                obj.addProperty("refreshToken", account.refreshToken);
            }
            data.add(obj);
        }
        File temporary = new File(parent, "Accounts.json.tmp");
        try (FileWriter writer = new FileWriter(temporary)) {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            gson.toJson(data, writer);
        } catch (IOException e) {
            System.err.println("[Ruin] Could not save accounts: " + e.getMessage());
            return;
        }
        try {
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[Ruin] Could not replace saved accounts: " + e.getMessage());
        }
    }

    public static final class Account {
        public final String type, username, uuid, refreshToken;

        private Account(String type, String username, String uuid, String refreshToken) {
            this.type = type;
            this.username = username;
            this.uuid = uuid;
            this.refreshToken = refreshToken;
        }

        public boolean isMicrosoft() { return "microsoft".equals(type); }
    }
}
