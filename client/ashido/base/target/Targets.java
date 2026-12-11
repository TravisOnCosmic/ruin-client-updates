package client.ashido.base.target;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;

import client.ashido.base.Client;
import client.ashido.base.utilities.FileUtils;

public final class Targets 
{
	private static List<Friend> friends = new ArrayList<>();
	private static List<Enemy> enemies = new ArrayList<>();

	public static List<Friend> getFriends() {
		return friends;
	}
	
	public static List<Enemy> getEnemies() {
		return enemies;
	}

	public static void addFriend(String name, String alias) {
		getFriends().add(new Friend(name, alias));
	}
	
	public static void addEnemy(String name, String alias) {
		getEnemies().add(new Enemy(name, alias));
	}
	
	public static void removeFriend(String name) {
		getFriends().remove(getFriend(name));
	}
	
	public static void removeEnemy(String name) {
		getEnemies().remove(getEnemy(name));
	}
	
	public static void init() {
		FileUtils.createFile(Client.NAME + "/", "Targets", ".json");
		load();
		save();
	}

	public static void save() 
	{
		Gson gson = new GsonBuilder().setPrettyPrinting().create();
		JsonObject masterNest = new JsonObject();
		JsonArray friendNest = new JsonArray();
		JsonArray enemyNest = new JsonArray();

		try (FileWriter fw = new FileWriter(Client.NAME + "/Targets.json")) 
		{
			getFriends().stream().forEach(friend -> {
				JsonObject tempObj = new JsonObject();
				tempObj.addProperty("name", friend.getName());
				tempObj.addProperty("alias", friend.getAlias());
				friendNest.add(tempObj);
			});
			getEnemies().stream().forEach(enemy -> {
				JsonObject tempObj = new JsonObject();
				tempObj.addProperty("name", enemy.getName());
				tempObj.addProperty("alias", enemy.getAlias());
				enemyNest.add(tempObj);
			});
			masterNest.add("Friends", friendNest);
			masterNest.add("Enemies", enemyNest);
			gson.toJson(masterNest, fw);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public static void load() 
	{
		Gson gson = new GsonBuilder().setPrettyPrinting().create();

		try (JsonReader reader = new JsonReader(new FileReader(Client.NAME + "/Targets.json"))) 
		{
			JsonObject targetAttrs = (JsonObject) gson.fromJson(reader, JsonObject.class);
			if (reader.hasNext()) 
			{
				if (targetAttrs.getAsJsonArray("Friends").size() > 0) 
				{
					targetAttrs.getAsJsonArray("Friends")
					.forEach(friend -> addFriend(friend.getAsJsonObject().get("name").getAsString(), friend.getAsJsonObject().get("alias").getAsString()));
				}
				
				if (targetAttrs.getAsJsonArray("Enemies").size() > 0) 
				{
					targetAttrs.getAsJsonArray("Enemies")
					.forEach(enemy -> addEnemy(enemy.getAsJsonObject().get("name").getAsString(), enemy.getAsJsonObject().get("alias").getAsString()));
				}
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public static Friend getFriend(String name) {
		return getFriends().stream()
				.filter(friend -> friend.getName().equalsIgnoreCase(name))
				.findFirst().get();
	}
	
	public static Enemy getEnemy(String name) {
		return getEnemies().stream()
				.filter(enemy -> enemy.getName().equalsIgnoreCase(name))
				.findFirst().get();
	}
	
	public static boolean isFriend(String name) {
		return getFriends().parallelStream()
					.anyMatch(friend -> friend.getName().equalsIgnoreCase(name));
	}
	
	public static boolean isEnemy(String name) {
		return getEnemies().parallelStream()
				.anyMatch(enemy -> enemy.getName().equalsIgnoreCase(name));
	}
}