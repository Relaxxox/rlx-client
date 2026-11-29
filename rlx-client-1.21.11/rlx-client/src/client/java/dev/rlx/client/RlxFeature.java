package dev.rlx.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Module mit Tastenbelegung (Toggle oder Halten): Fullbright, Zoom. */
public enum RlxFeature {
	FULLBRIGHT("fullbright", "Fullbright", "Toggle key", false),
	ZOOM("zoom", "Zoom", "Hold key", true);

	public final String key;
	public final String label;
	public final String modeText;
	public final boolean hold;
	public boolean on;
	public KeyMapping mapping;

	private static boolean fullbrightApplied;
	private static boolean zooming;
	private static int savedFov = 70;

	RlxFeature(String key, String label, String modeText, boolean hold) {
		this.key = key;
		this.label = label;
		this.modeText = modeText;
		this.hold = hold;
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
		for (RlxFeature f : values()) {
			if (f.hold) {
				f.on = client.screen == null && f.mapping.isDown();
			} else {
				while (f.mapping.consumeClick()) {
					f.on = !f.on;
				}
			}
		}
		applyFullbright(client);
		applyZoom(client);
	}

	private static void applyFullbright(Minecraft client) {
		if (client.player == null) {
			fullbrightApplied = false;
			return;
		}
		Holder<net.minecraft.world.effect.MobEffect> nv = MobEffects.NIGHT_VISION;
		if (FULLBRIGHT.on) {
			MobEffectInstance cur = client.player.getEffect(nv);
			if (cur == null || cur.getDuration() < 600) {
				client.player.addEffect(new MobEffectInstance(nv, 2000, 0, true, false, false));
			}
			fullbrightApplied = true;
		} else if (fullbrightApplied) {
			client.player.removeEffect(nv);
			fullbrightApplied = false;
		}
	}

	private static void applyZoom(Minecraft client) {
		if (ZOOM.on && !zooming) {
			savedFov = client.options.fov().get();
			client.options.fov().set(30);
			zooming = true;
		} else if (!ZOOM.on && zooming) {
			client.options.fov().set(savedFov);
			zooming = false;
		}
	}
}
