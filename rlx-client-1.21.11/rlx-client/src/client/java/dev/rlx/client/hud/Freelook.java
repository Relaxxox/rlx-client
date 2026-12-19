package dev.rlx.client.hud;

import dev.rlx.client.RlxFeature;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Freelook: Waehrend eines Ticks hat der Spieler die gesperrte Blickrichtung (Bewegung, Netzwerk),
 * zwischen den Ticks (Kamera) die frei gedrehte.
 */
public final class Freelook {
	private static boolean active;
	private static float lockYaw;
	private static float lockPitch;
	private static float freeYaw;
	private static float freePitch;
	private static CameraType savedCamera = CameraType.FIRST_PERSON;
	/** true, sobald der Kamera-Haken (Mixin) wirklich gelaufen ist. */
	private static boolean hooked;

	private Freelook() {
	}

	private static void setRot(Player p, float yaw, float pitch) {
		p.setYRot(yaw);
		p.setXRot(pitch);
		p.yRotO = yaw;
		p.xRotO = pitch;
	}

	/** Am Anfang jedes Ticks. */
	public static void start(Minecraft client) {
		Player p = client.player;
		boolean want = RlxFeature.FREELOOK.on && p != null;
		if (want && !active) {
			lockYaw = p.getYRot();
			lockPitch = p.getXRot();
			freeYaw = lockYaw;
			freePitch = lockPitch;
			active = true;
			// wie bei der Freelook-Mod: Kamera in die dritte Person (hinten) schalten
			savedCamera = client.options.getCameraType();
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		} else if (!want && active) {
			active = false;
			client.options.setCameraType(savedCamera);
			if (p != null) {
				setRot(p, lockYaw, lockPitch);
			}
			return;
		}
		if (!active) {
			return;
		}
		if (hooked) {
			// Der Spieler bleibt immer gesperrt; die Maus-Bewegung seit dem letzten Bild gehoert zur freien Kamera
			absorb(p);
			return;
		}
		// Ohne Kamera-Haken: Die Maus hat seit dem letzten Tick die Kamera gedreht
		freeYaw = p.getYRot();
		freePitch = p.getXRot();
		setRot(p, lockYaw, lockPitch);
	}

	private static void absorb(Player p) {
		freeYaw += p.getYRot() - lockYaw;
		freePitch = Math.max(-90f, Math.min(90f, freePitch + (p.getXRot() - lockPitch)));
		setRot(p, lockYaw, lockPitch);
	}

	/** Anfang von Camera.setup: die Kamera bekommt die freie Blickrichtung. */
	public static void cameraBegin() {
		Minecraft mc = Minecraft.getInstance();
		Player p = mc.player;
		if (!active || p == null) {
			return;
		}
		hooked = true;
		absorb(p);
		setRot(p, freeYaw, freePitch);
	}

	/** Ende von Camera.setup: der Spieler (und sein Modell) bekommt die gesperrte Richtung zurueck. */
	public static void cameraEnd() {
		Minecraft mc = Minecraft.getInstance();
		Player p = mc.player;
		if (!active || p == null || !hooked) {
			return;
		}
		setRot(p, lockYaw, lockPitch);
	}

	/** Am Ende jedes Ticks: Kamera-Blickrichtung wiederherstellen. */
	public static void end(Minecraft client) {
		if (active && !hooked && client.player != null) {
			setRot(client.player, freeYaw, freePitch);
		}
	}
}
