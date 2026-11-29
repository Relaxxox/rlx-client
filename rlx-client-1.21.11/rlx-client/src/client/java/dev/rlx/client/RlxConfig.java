package dev.rlx.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.rlx.client.hud.RlxModule;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Einfache JSON-Konfiguration unter config/rlxclient.json. */
public final class RlxConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rlxclient.json");

	/** Hauptschalter fuer alle HUD-Elemente. */
	public static boolean masterHud = true;
	public static boolean armorDurability = true;
	public static boolean customCrosshair = false;

	private static final class Entry {
		boolean on;
		int x;
		int y;
		float scale = 1.0f;
	}

	private static final class Data {
		boolean masterHud = true;
		boolean armorDurability = true;
		boolean customCrosshair = false;
		Map<String, Entry> modules = new HashMap<>();
	}

	private RlxConfig() {
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			save();
			return;
		}
		try {
			Data d = GSON.fromJson(Files.readString(FILE), Data.class);
			if (d == null) {
				return;
			}
			masterHud = d.masterHud;
			armorDurability = d.armorDurability;
			customCrosshair = d.customCrosshair;
			if (d.modules != null) {
				for (RlxModule m : RlxModule.values()) {
					Entry e = d.modules.get(m.key);
					if (e != null) {
						m.on = e.on;
						m.x = e.x;
						m.y = e.y;
						m.scale = e.scale < 0.5f || e.scale > 3.0f ? 1.0f : e.scale;
					}
				}
			}
		} catch (IOException | RuntimeException e) {
			RlxClient.LOGGER.warn("Konfiguration konnte nicht geladen werden, nutze Standardwerte", e);
		}
	}

	public static void save() {
		Data d = new Data();
		d.masterHud = masterHud;
		d.armorDurability = armorDurability;
		d.customCrosshair = customCrosshair;
		for (RlxModule m : RlxModule.values()) {
			Entry e = new Entry();
			e.on = m.on;
			e.x = m.x;
			e.y = m.y;
			e.scale = m.scale;
			d.modules.put(m.key, e);
		}
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(d));
		} catch (IOException e) {
			RlxClient.LOGGER.warn("Konfiguration konnte nicht gespeichert werden", e);
		}
	}
}
