package dev.rlx.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Einfache JSON-Konfiguration unter config/rlxclient.json. */
public final class RlxConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rlxclient.json");

	public static boolean showHud = true;
	public static boolean showFps = true;
	public static boolean showCps = true;
	public static boolean showPing = true;
	public static boolean showCoords = false;
	public static int hudX = 6;
	public static int hudY = 6;

	/** Serialisierbare Kopie der Einstellungen. */
	private static final class Data {
		boolean showHud = true;
		boolean showFps = true;
		boolean showCps = true;
		boolean showPing = true;
		boolean showCoords = false;
		int hudX = 6;
		int hudY = 6;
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
			showHud = d.showHud;
			showFps = d.showFps;
			showCps = d.showCps;
			showPing = d.showPing;
			showCoords = d.showCoords;
			hudX = d.hudX;
			hudY = d.hudY;
		} catch (IOException | RuntimeException e) {
			RlxClient.LOGGER.warn("Konfiguration konnte nicht geladen werden, nutze Standardwerte", e);
		}
	}

	public static void save() {
		Data d = new Data();
		d.showHud = showHud;
		d.showFps = showFps;
		d.showCps = showCps;
		d.showPing = showPing;
		d.showCoords = showCoords;
		d.hudX = hudX;
		d.hudY = hudY;
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(d));
		} catch (IOException e) {
			RlxClient.LOGGER.warn("Konfiguration konnte nicht gespeichert werden", e);
		}
	}
}
