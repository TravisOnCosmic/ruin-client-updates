package client.ashido.base.module;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.stream.JsonReader;

import client.ashido.base.Client;
import client.ashido.base.utilities.FileUtils;
import client.ashido.base.value.BaseValue;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.modules.combat.*;
import client.ashido.impl.modules.combat.AimAssist;
import client.ashido.impl.modules.combat.Reach;
import client.ashido.impl.modules.disablers.*;
import client.ashido.impl.modules.disablers.MoveDisabler;
import client.ashido.impl.modules.disablers.Disabler;
import client.ashido.impl.modules.disablers.PingSpoof;
import client.ashido.impl.modules.disablers.Regen;
import client.ashido.impl.modules.ghost.*;
import client.ashido.impl.modules.movement.*;
import client.ashido.impl.modules.player.*;
import client.ashido.impl.modules.render.*;
import client.ashido.impl.modules.world.*;
import net.minecraft.client.Minecraft;

public final class ModuleManager 
{
	private static List<BaseModule> moduleList = new ArrayList<BaseModule>(128); 
	private static Minecraft mc = Minecraft.getMinecraft();
	public static final File settings = new File(Client.NAME + "/Modules.json");
	private static final Object saveLock = new Object();
	private static final AtomicLong saveVersion = new AtomicLong();
	private static final ExecutorService saveWorker = Executors.newSingleThreadExecutor(r -> {
		Thread thread = new Thread(r, "Ruin settings writer");
		thread.setDaemon(true);
		return thread;
	});
	
	public static void init()
	{
		FileUtils.createFile(settings);
		installBundledDefaults();
		
		/* Combat */
		moduleList.add(new KBModifer());
		//moduleList.add(new ClickPearl());
		moduleList.add(new Criticals());
		moduleList.add(new KeepSprint());
		moduleList.add(new KillAura());
		moduleList.add(new AutoPot());
		moduleList.add(new ThrowPot());
		moduleList.add(new FastUse());
		moduleList.add(new AutoClicker());
		
		/* Ghost */
		moduleList.add(new AimAssist());
		moduleList.add(new Reach());
		
		/* Movement */
		moduleList.add(new Fly());
		moduleList.add(new KBFly());
		moduleList.add(new Step());
		//moduleList.add(new Scaffold());
		moduleList.add(new Speed());
		moduleList.add(new Sprint());
		moduleList.add(new WaterSpeed());
		moduleList.add(new NoSlow());
		moduleList.add(new TargetStrafe());
		moduleList.add(new SafeWalk());
		
		/* Player */
		moduleList.add(new Freecam());
		moduleList.add(new RideMove());
		moduleList.add(new Phase());
		moduleList.add(new InvMove());
		moduleList.add(new FastPlace());
        moduleList.add(new AutoSet());
        moduleList.add(new PingAllies());
        moduleList.add(new TakeTheL());
		
		/* Render */
		moduleList.add(new Animations());
		moduleList.add(new AntiEffects());
		moduleList.add(new Brightness());
		moduleList.add(new ESP());
		moduleList.add(new GUI());
		moduleList.add(new HUD());
		moduleList.add(new CosmicCooldowns());
		moduleList.add(new CosmicMainMenu());
		moduleList.add(new HitSplats());
		moduleList.add(new Waypoints());
		moduleList.add(new NameTags());
		moduleList.add(new StorageESP());
		moduleList.add(new GoldSearch());
		moduleList.add(new Tracers());
		moduleList.add(new Trajectories());
		moduleList.add(new TargetHud());
        moduleList.add(new VoiceChat());
        moduleList.add(new VoiceMusic());
        moduleList.add(new BlockOutlines());
        moduleList.add(new ItemPhysics());
		
        /* World category removed at user request. */
		
		/* Exploit */
		moduleList.add(new MoveDisabler());

		for (BaseModule mod : moduleList) {
			if (mod.getName() == null || mod.getName().isEmpty()) {
				mod.setName(mod.getClass().getSimpleName());
			}
		}
		load();
		// Start each client session in Skeet, even if a previous GUI mode was saved.
		GUI.mode.setMode("Skeet");
		save();
		Client.print(moduleList.size() + " modules loaded.");
	}

	private static void installBundledDefaults() {
		if (settings.length() != 0L) return;
		try (InputStream source = ModuleManager.class.getResourceAsStream("/defaults/Modules.json")) {
			if (source != null)
				Files.copy(source, settings.toPath(), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			System.err.println("[Ruin] Could not install bundled module defaults: " + e.getMessage());
		}
	}
	
	public static void save() 
	{
		long version = saveVersion.incrementAndGet();
		writeSnapshot(snapshot(), version);
	}

	/** Snapshot module state on the client thread, then write it off-thread. */
	public static void saveAsync()
	{
		long version = saveVersion.incrementAndGet();
		String json = snapshot();
		saveWorker.execute(() -> writeSnapshot(json, version));
	}

	private static String snapshot()
	{
		Gson gson = new GsonBuilder().setPrettyPrinting().create();
		JsonObject masterNest = new JsonObject();
		JsonObject moduleNest = new JsonObject();
			getModules().stream()
			.filter(mod -> !mod.getName().equalsIgnoreCase("GUI"))
			.forEach(mod -> {
				JsonObject tempObj = new JsonObject();
				JsonObject tempObj2 = new JsonObject();
				tempObj.addProperty("enabled", mod.isEnabled());
				tempObj.addProperty("bind", mod.getBind());
				
				mod.getValues().stream().forEach(val -> {
					JsonObject tempObj3 = new JsonObject();
					tempObj3.addProperty("visible", val.isVisible());
					if (val instanceof OptionValue) 
						tempObj3.addProperty("enabled", ((OptionValue)val).getValue());
					else if (val instanceof ModeValue) 
						tempObj3.addProperty("mode", ((ModeValue)val).getMode());
					else if (val instanceof SliderValue) 
						tempObj3.addProperty("value", ((SliderValue)val).getValue());
					tempObj2.add(val.getName(), tempObj3);
				});
				
				tempObj.add("values", tempObj2);
				moduleNest.add(mod.getName(), tempObj);
			});
			masterNest.add("Modules", moduleNest);
			return gson.toJson(masterNest);
	}

	private static void writeSnapshot(String json, long version) {
		synchronized (saveLock) {
			if (version != saveVersion.get()) return;
			File temporary = new File(settings.getParentFile(), settings.getName() + ".tmp");
			try (FileWriter fw = new FileWriter(temporary)) {
				fw.write(json);
				fw.flush();
			} catch (IOException e) {
				e.printStackTrace();
				return;
			}
		try {
			try {
				Files.move(temporary.toPath(), settings.toPath(), StandardCopyOption.REPLACE_EXISTING,
						StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException ignored) {
				Files.move(temporary.toPath(), settings.toPath(), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		}
	}
	
	public static void load() 
	{
		Gson gson = new GsonBuilder().setPrettyPrinting().create();

		if (!settings.isFile() || settings.length() == 0L) {
			return;
		}

		try (JsonReader reader = new JsonReader(new FileReader(settings))) 
		{
			JsonObject targetAttrs = gson.fromJson(reader, JsonObject.class);
			if (targetAttrs != null) {
				JsonObject modules = getObject(targetAttrs, "Modules");
				if (modules != null) 
				{
						getModules().stream()
						.forEach(mod -> {
							JsonObject tempObj = getObject(modules, mod.getName());
							if (tempObj == null && mod.getName().equalsIgnoreCase("Refill"))
								tempObj = getObject(modules, "AutoPot");
							if (tempObj != null) {
								JsonElement bind = tempObj.get("bind");
								if (bind != null && bind.isJsonPrimitive()) mod.setBind(bind.getAsString());
								JsonElement enabled = tempObj.get("enabled");
								if (!mod.getName().equalsIgnoreCase("GUI") && enabled != null && enabled.isJsonPrimitive())
									mod.setEnabled(enabled.getAsBoolean());
								if (!mod.getValues().isEmpty()) {
									JsonObject values = getObject(tempObj, "values");
									if (values == null) return;
									for (BaseValue value : mod.getValues()) {
										JsonObject valueObj = getObject(values, value.getName());
										if (valueObj != null) {
											JsonElement visible = valueObj.get("visible");
											if (visible != null && visible.isJsonPrimitive()) value.setVisible(visible.getAsBoolean());
											if (value instanceof OptionValue && hasPrimitive(valueObj, "enabled")) {
												((OptionValue) value).setEnabled(valueObj.get("enabled").getAsBoolean());
											} else if (value instanceof SliderValue && hasPrimitive(valueObj, "value")) {
												((SliderValue) value).setValue(valueObj.get("value").getAsFloat());
											} else if (value instanceof ModeValue && hasPrimitive(valueObj, "mode")) {
												((ModeValue) value).setMode(valueObj.get("mode").getAsString());
											}
										}
									}
								}
							}
						});
				}			
			}
		} catch (IOException | JsonParseException | IllegalStateException e) {
			backupMalformedSettings(e);
		}
	}

	private static JsonObject getObject(JsonObject parent, String name) {
		JsonElement element = parent.get(name);
		return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
	}

	private static boolean hasPrimitive(JsonObject parent, String name) {
		JsonElement element = parent.get(name);
		return element != null && element.isJsonPrimitive();
	}

	private static void backupMalformedSettings(Exception cause) {
		File backup = new File(settings.getParentFile(), settings.getName() + ".corrupt-" + System.currentTimeMillis());
		try {
			Files.copy(settings.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
			System.err.println("[Ruin] Invalid module settings were backed up to " + backup.getPath());
		} catch (IOException backupError) {
			System.err.println("[Ruin] Could not back up invalid module settings: " + backupError.getMessage());
		}
		System.err.println("[Ruin] Loading default module settings: " + cause.getMessage());
	}
	
	public static List<BaseModule> getModules(){
		return moduleList;
	}
	
	public static BaseModule getMod(String name) {
		/** Returns a list of all modules*/
		return getModules()
				/** Converts the list to a parallel stream */
				.parallelStream()
				/** Filters the modules based off whether the argument matches the module name */
				.filter(mod -> mod.getName().equalsIgnoreCase(name) || mod.getClass().getSimpleName().equalsIgnoreCase(name))
				/** Finds the first modules that matches the predicate and returns it (there should be only one module left) */
				.findFirst().get();
	}
}
