package dev.rlx.client.hud;

import net.minecraft.client.Minecraft;

/** Hit-Combo und Treffer-Zeitpunkt (fuer Combo Counter und Hit Color). */
public final class Combo {
	private static final long TIMEOUT_MS = 3000L;

	private static int count;
	private static long lastHit;
	private static int prevHurt;

	private Combo() {
	}

	public static int count() {
		return count;
	}

	public static long lastHit() {
		return lastHit;
	}

	/** Wird aufgerufen, wenn der Spieler ein Lebewesen angreift. */
	public static void onHit() {
		long now = System.currentTimeMillis();
		count = now - lastHit > TIMEOUT_MS ? 1 : count + 1;
		lastHit = now;
	}

	/** Pro Tick: Combo beenden, wenn man selbst getroffen wird oder zu lange nichts trifft. */
	public static void tick(Minecraft client) {
		if (client.player == null) {
			count = 0;
			prevHurt = 0;
			return;
		}
		int hurt = client.player.hurtTime;
		if (hurt > 0 && prevHurt == 0) {
			count = 0;
		}
		prevHurt = hurt;
		if (count > 0 && System.currentTimeMillis() - lastHit > TIMEOUT_MS) {
			count = 0;
		}
	}
}
