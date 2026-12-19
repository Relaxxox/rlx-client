package dev.rlx.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

/** Module mit Tastenbelegung (Toggle oder Halten): Fullbright, Zoom. */
public enum RlxFeature {
	FULLBRIGHT("fullbright", "Fullbright"),
	ZOOM("zoom", "Zoom"),
	FREELOOK("freelook", "Freelook");

	public final String key;
	public final String label;
	/** Modul eingeschaltet (Taste funktioniert); wird gespeichert. */
	public boolean enabled = true;
	/** Gerade aktiv (z. B. es wird gezoomt). */
	public boolean on;
	public KeyMapping mapping;

	private static boolean fullbrightApplied;
	private static Object savedGamma = 0.5D;
	private static boolean zooming;
	private static int savedFov = 70;

	RlxFeature(String key, String label) {
		this.key = key;
		this.label = label;
	}

	/** Zoom kann auf "Halten" gestellt werden, alles andere schaltet per Tastendruck um. */
	public boolean isHold() {
		return (this == ZOOM && RlxConfig.zoomHold) || (this == FREELOOK && RlxConfig.freelookHold);
	}

	public String modeText() {
		return isHold() ? "Hold key" : "Toggle key";
	}

	public static void register(KeyMapping.Category category) {
		for (RlxFeature f : values()) {
			f.mapping = KeyBindingHelper.registerKeyBinding(new KeyMapping(
					"key.rlxclient." + f.key,
					InputConstants.Type.KEYSYM,
					-1,
					category
			));
		}
	}

	/** Kurzer Text fuer die aktuelle Taste. */
	public String keyText() {
		return mapping == null || mapping.isUnbound() ? "none" : mapping.getTranslatedKeyMessage().getString();
	}

	/** Setzt die Taste (code -1 = entfernen) und speichert in den Minecraft-Optionen. */
	public void bind(Minecraft client, int code) {
		mapping.setKey(code < 0 ? InputConstants.UNKNOWN : InputConstants.Type.KEYSYM.getOrCreate(code));
		KeyMapping.resetMapping();
		client.options.save();
	}

	/** Pro Tick: Tasten auswerten und Effekte anwenden. */
	public static void tick(Minecraft client) {
		Borderless.tick();
		for (RlxFeature f : values()) {
			if (!f.enabled) {
				while (f.mapping.consumeClick()) {
					// Taste ignorieren
				}
				f.on = false;
				continue;
			}
			if (f.isHold()) {
				// Im Menue den Zustand nicht veraendern (sonst geht "Enabled" beim Umschalten sofort wieder aus)
				if (client.screen == null) {
					f.on = f.mapping.isDown();
				}
			} else {
				while (f.mapping.consumeClick()) {
					f.on = !f.on;
				}
			}
		}
		if (FULLBRIGHT.on != RlxConfig.fullbrightOn) {
			RlxConfig.fullbrightOn = FULLBRIGHT.on;
			RlxConfig.save();
		}
		applyFullbright(client);
		zoomFrame(client);
		dev.rlx.client.hud.Combo.tick(client);
	}

	/** Helligkeit ("Gamma"): Fullbright (sehr hell) oder der Helligkeits-Regler 1-10, sonst unveraendert. */
	@SuppressWarnings("unchecked")
	private static void applyFullbright(Minecraft client) {
		OptionInstance<Object> gamma = (OptionInstance<Object>) (OptionInstance<?>) client.options.gamma();
		Double desired = null;
		if (FULLBRIGHT.on) {
			desired = 100.0D;
		} else if (RlxConfig.brightnessOn) {
			desired = RlxConfig.brightnessLevel * 0.2D;
		}
		if (desired != null) {
			if (!fullbrightApplied) {
				savedGamma = gamma.get();
				fullbrightApplied = true;
			}
			gamma.value = desired;
		} else if (fullbrightApplied) {
			gamma.value = savedGamma;
			fullbrightApplied = false;
		}
	}

	/** Beim Beenden den echten Helligkeitswert wiederherstellen (sonst landet 100 in options.txt). */
	@SuppressWarnings("unchecked")
	public static void restore(Minecraft client) {
		if (zooming) {
			((OptionInstance<Object>) (OptionInstance<?>) client.options.fov()).value = savedFov;
			zooming = false;
		}
		if (fullbrightApplied) {
			((OptionInstance<Object>) (OptionInstance<?>) client.options.gamma()).value = savedGamma;
			fullbrightApplied = false;
		}
	}

	private static long lastFrame;
	private static double curFov;

	/** Pro Frame aufrufen: faehrt das Sichtfeld weich zum Ziel (Zoom) und zurueck. */
	@SuppressWarnings("unchecked")
	public static void zoomFrame(Minecraft client) {
		long now = System.nanoTime();
		double dt = lastFrame == 0 ? 0.0 : Math.min(0.1, (now - lastFrame) / 1.0e9);
		lastFrame = now;

		OptionInstance<Object> fov = (OptionInstance<Object>) (OptionInstance<?>) client.options.fov();
		if (ZOOM.on && !zooming) {
			savedFov = (Integer) fov.get();
			curFov = savedFov;
			zooming = true;
		}
		if (!zooming) {
			return;
		}

		double target = ZOOM.on ? RlxConfig.zoomFov : savedFov;
		if (RlxConfig.zoomSmooth) {
			double speed = 26.0 - RlxConfig.zoomSmoothness * 4.0;
			curFov += (target - curFov) * (1.0 - Math.exp(-dt * speed));
		} else {
			curFov = target;
		}

		if (!ZOOM.on && Math.abs(curFov - savedFov) < 0.5) {
			fov.value = savedFov;
			zooming = false;
		} else {
			fov.value = (int) Math.round(curFov);
		}
	}
}
