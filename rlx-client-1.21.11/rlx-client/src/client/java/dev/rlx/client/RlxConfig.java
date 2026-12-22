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
	public static int crosshairColor = 0xFF7C5CFF;
	public static int crosshairLen = 5;
	public static int crosshairGap = 2;
	public static boolean crosshairOutline = true;
	public static int zoomFov = 30;
	public static boolean zoomHold = false;
	public static boolean zoomSmooth = true;
	public static int zoomSmoothness = 3;
	public static boolean crosshairPixelMode = false;
	public static int[] crosshairPixels = defaultPixels();

	public static boolean keysMouse = true;
	public static boolean keysSpace = true;
	public static int keysColor = 0xFF7C5CFF;
	public static boolean freelookHold = false;
	public static boolean hitFlash = false;
	public static int hitColor = 0xFFFF5555;
	public static int hitDuration = 300;
	public static int saturationLevel = 5;
	public static boolean contrastOn = false;
	public static int contrastLevel = 5;
	public static boolean invHotbar = false;
	public static boolean german = false;
	public static boolean brightnessOn = false;
	public static int brightnessLevel = 5;
	public static boolean borderless = false;
	public static int menuOpacity = 10;
	public static int menuTheme = 0;
	public static boolean xmas = false;
	public static int menuDesign = 1;
	public static boolean fullbrightOn = false;
	public static boolean dropOn = false;
	public static boolean scaleOn = false;
	public static boolean counterOn = false;
	public static boolean counterAlways = false;
	public static boolean particlesOn = false;
	public static boolean clipsOn = true;
	public static final java.util.Set<String> hiddenParticles = new java.util.HashSet<>();
	public static final java.util.Set<String> countItems = new java.util.LinkedHashSet<>(java.util.List.of("minecraft:totem_of_undying", "minecraft:end_crystal"));
	public static final java.util.Set<String> dropHotbar = new java.util.HashSet<>();
	public static final java.util.Set<String> dropInv = new java.util.HashSet<>();
	public static final java.util.Map<String, Integer> itemScale = new java.util.HashMap<>();
	public static int winX;
	public static int winY;
	public static int winW;
	public static int winH;

	public static final int GRID = 15;

	/** Standard-Pixel-Fadenkreuz: schlichtes Plus. */
	public static int[] defaultPixels() {
		int[] p = new int[GRID * GRID];
		int mid = GRID / 2;
		for (int i = 2; i < GRID - 2; i++) {
			if (Math.abs(i - mid) > 1) {
				p[mid * GRID + i] = 0xFFFFFFFF;
				p[i * GRID + mid] = 0xFFFFFFFF;
			}
		}
		return p;
	}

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
		int crosshairColor = 0xFF7C5CFF;
		int crosshairLen = 5;
		int crosshairGap = 2;
		boolean crosshairOutline = true;
		int zoomFov = 30;
		boolean zoomHold = false;
		boolean zoomSmooth = true;
		int zoomSmoothness = 3;
		boolean crosshairPixelMode = false;
		int[] crosshairPixels = null;
		boolean keysMouse = true;
		boolean keysSpace = true;
		int keysColor = 0xFF7C5CFF;
		boolean freelookHold = false;
		boolean hitFlash = false;
		int hitColor = 0xFFFF5555;
		int hitDuration = 300;
		int saturationLevel = 5;
		boolean contrastOn = false;
		int contrastLevel = 5;
		boolean invHotbar = false;
		boolean german = false;
		boolean brightnessOn = false;
		int brightnessLevel = 5;
		boolean borderless = false;
		int menuOpacity = 10;
		int menuTheme = 0;
		boolean xmas = false;
		int menuDesign = 1;
		boolean fullbrightOn = false;
		boolean dropOn = false;
		boolean scaleOn = false;
		boolean counterOn = false;
		boolean counterAlways = false;
		boolean particlesOn = false;
		boolean clipsOn = true;
		java.util.List<String> hiddenParticles = new java.util.ArrayList<>();
		java.util.List<String> countItems = null;
		java.util.List<String> dropHotbar = new java.util.ArrayList<>();
		java.util.List<String> dropInv = new java.util.ArrayList<>();
		java.util.Map<String, Integer> itemScale = new java.util.HashMap<>();
		int winX;
		int winY;
		int winW;
		int winH;
		Map<String, Entry> modules = new HashMap<>();
		Map<String, Boolean> features = new HashMap<>();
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
			crosshairColor = d.crosshairColor;
			crosshairLen = Math.max(1, Math.min(12, d.crosshairLen));
			crosshairGap = Math.max(0, Math.min(8, d.crosshairGap));
			crosshairOutline = d.crosshairOutline;
			zoomFov = Math.max(30, Math.min(70, d.zoomFov));
			zoomHold = d.zoomHold;
			zoomSmooth = d.zoomSmooth;
			zoomSmoothness = Math.max(1, Math.min(5, d.zoomSmoothness));
			crosshairPixelMode = d.crosshairPixelMode;
			borderless = d.borderless;
			german = d.german;
			invHotbar = d.invHotbar;
			saturationLevel = Math.max(1, Math.min(10, d.saturationLevel));
			contrastOn = d.contrastOn;
			contrastLevel = Math.max(1, Math.min(10, d.contrastLevel));
			brightnessOn = d.brightnessOn;
			brightnessLevel = Math.max(1, Math.min(10, d.brightnessLevel));
			freelookHold = d.freelookHold;
			hitFlash = d.hitFlash;
			hitColor = d.hitColor;
			hitDuration = Math.max(100, Math.min(1000, d.hitDuration));
			keysMouse = d.keysMouse;
			keysSpace = d.keysSpace;
			keysColor = d.keysColor;
			menuOpacity = Math.max(1, Math.min(10, d.menuOpacity));
			menuTheme = Math.max(0, Math.min(Theme.THEMES.length - 1, d.menuTheme));
			xmas = d.xmas;
			menuDesign = Math.max(0, Math.min(3, d.menuDesign));
			fullbrightOn = d.fullbrightOn;
			dropOn = d.dropOn;
			scaleOn = d.scaleOn;
			counterOn = d.counterOn;
			counterAlways = d.counterAlways;
			particlesOn = d.particlesOn;
			clipsOn = d.clipsOn;
			hiddenParticles.clear();
			if (d.hiddenParticles != null) {
				hiddenParticles.addAll(d.hiddenParticles);
			}
			if (d.countItems != null) {
				countItems.clear();
				countItems.addAll(d.countItems);
			}
			dropHotbar.clear();
			dropInv.clear();
			itemScale.clear();
			if (d.dropHotbar != null) {
				dropHotbar.addAll(d.dropHotbar);
			}
			if (d.dropInv != null) {
				dropInv.addAll(d.dropInv);
			}
			if (d.itemScale != null) {
				itemScale.putAll(d.itemScale);
			}
			winX = d.winX;
			winY = d.winY;
			winW = d.winW;
			winH = d.winH;
			if (d.crosshairPixels != null && d.crosshairPixels.length == GRID * GRID) {
				crosshairPixels = d.crosshairPixels;
			}
			if (d.features != null) {
				for (RlxFeature f : RlxFeature.values()) {
					Boolean e = d.features.get(f.key);
					f.enabled = e == null || e;
				}
			}
			RlxFeature.FULLBRIGHT.on = fullbrightOn && RlxFeature.FULLBRIGHT.enabled;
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
		d.crosshairColor = crosshairColor;
		d.crosshairLen = crosshairLen;
		d.crosshairGap = crosshairGap;
		d.crosshairOutline = crosshairOutline;
		d.zoomFov = zoomFov;
		d.zoomHold = zoomHold;
		d.zoomSmooth = zoomSmooth;
		d.zoomSmoothness = zoomSmoothness;
		d.crosshairPixelMode = crosshairPixelMode;
		d.borderless = borderless;
		d.german = german;
		d.invHotbar = invHotbar;
		d.saturationLevel = saturationLevel;
		d.contrastOn = contrastOn;
		d.contrastLevel = contrastLevel;
		d.brightnessOn = brightnessOn;
		d.brightnessLevel = brightnessLevel;
		d.freelookHold = freelookHold;
		d.hitFlash = hitFlash;
		d.hitColor = hitColor;
		d.hitDuration = hitDuration;
		d.keysMouse = keysMouse;
		d.keysSpace = keysSpace;
		d.keysColor = keysColor;
		d.menuOpacity = menuOpacity;
		d.menuTheme = menuTheme;
		d.xmas = xmas;
		d.menuDesign = menuDesign;
		d.fullbrightOn = fullbrightOn;
		d.dropOn = dropOn;
		d.scaleOn = scaleOn;
		d.counterOn = counterOn;
		d.counterAlways = counterAlways;
		d.particlesOn = particlesOn;
		d.clipsOn = clipsOn;
		d.hiddenParticles = new java.util.ArrayList<>(hiddenParticles);
		d.countItems = new java.util.ArrayList<>(countItems);
		d.dropHotbar = new java.util.ArrayList<>(dropHotbar);
		d.dropInv = new java.util.ArrayList<>(dropInv);
		d.itemScale = new java.util.HashMap<>(itemScale);
		d.winX = winX;
		d.winY = winY;
		d.winW = winW;
		d.winH = winH;
		d.crosshairPixels = crosshairPixels;
		for (RlxFeature f : RlxFeature.values()) {
			d.features.put(f.key, f.enabled);
		}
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
