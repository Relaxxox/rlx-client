package dev.rlx.client.hud;

import org.lwjgl.glfw.GLFW;

/** Liest Tipp-Eingaben direkt von GLFW, unabhaengig von den Tasten-Ereignissen der Bildschirme. */
public final class Keys {
	private static final int[] CODES = new int[26 + 10 + 3];
	private static final boolean[] prev = new boolean[CODES.length];
	private static long backHeldSince = 0L;
	private static long backLast = 0L;

	static {
		int n = 0;
		for (int k = GLFW.GLFW_KEY_A; k <= GLFW.GLFW_KEY_Z; k++) {
			CODES[n++] = k;
		}
		for (int k = GLFW.GLFW_KEY_0; k <= GLFW.GLFW_KEY_9; k++) {
			CODES[n++] = k;
		}
		CODES[n++] = GLFW.GLFW_KEY_SPACE;
		CODES[n++] = GLFW.GLFW_KEY_MINUS;
		CODES[n++] = GLFW.GLFW_KEY_BACKSPACE;
	}

	private Keys() {
	}

	private static boolean down(long window, int key) {
		return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
	}

	/** Merkt sich die aktuell gedrueckten Tasten, damit sie nicht als neue Eingabe zaehlen. */
	public static void reset() {
		long window = GLFW.glfwGetCurrentContext();
		for (int i = 0; i < CODES.length; i++) {
			prev[i] = window != 0L && down(window, CODES[i]);
		}
		backHeldSince = 0L;
	}

	/**
	 * Gibt die seit dem letzten Aufruf getippten Zeichen zurueck. Ein Backspace steht als '\b' darin
	 * (bei gehaltener Taste wiederholt).
	 */
	public static String poll() {
		long window = GLFW.glfwGetCurrentContext();
		if (window == 0L) {
			return "";
		}
		StringBuilder out = new StringBuilder();
		long now = System.currentTimeMillis();
		for (int i = 0; i < CODES.length; i++) {
			int key = CODES[i];
			boolean d = down(window, key);
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				if (d) {
					if (!prev[i]) {
						out.append('\b');
						backHeldSince = now;
						backLast = now;
					} else if (now - backHeldSince > 400 && now - backLast > 45) {
						out.append('\b');
						backLast = now;
					}
				}
			} else if (d && !prev[i]) {
				if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
					out.append((char) (key + 32));
				} else if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
					out.append((char) key);
				} else if (key == GLFW.GLFW_KEY_SPACE) {
					out.append(' ');
				} else if (key == GLFW.GLFW_KEY_MINUS) {
					out.append('_');
				}
			}
			prev[i] = d;
		}
		return out.toString();
	}
}
