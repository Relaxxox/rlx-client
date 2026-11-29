package dev.rlx.client;

/** Farben und Transparenz des RLX-Menues (aus den Einstellungen). */
public final class Theme {
	/** Paare aus Hauptfarbe und zweiter Farbe (RGB). */
	public static final int[][] THEMES = {
			{0x7C5CFF, 0x4F8CFF}, // Lila-Blau (Standard)
			{0xFF5CAA, 0xB05CFF}, // Pink
			{0x3DDC84, 0x2FA8FF}, // Gruen
			{0xFF9A3D, 0xFF5C5C}, // Orange
			{0xFF5555, 0xFF8A5C}, // Rot
			{0x2FD0FF, 0x5C7CFF}, // Cyan
			{0xB0B0C8, 0x6C6C88}, // Grau
	};
	private static final int DARK = 0x0A0A14;

	private Theme() {
	}

	private static int[] pair() {
		int i = Math.max(0, Math.min(THEMES.length - 1, RlxConfig.menuTheme));
		return THEMES[i];
	}

	public static int accent() {
		return 0xFF000000 | pair()[0];
	}

	public static int second() {
		return 0xFF000000 | pair()[1];
	}

	/** Alpha-Kanal (0-255) aus dem Transparenz-Regler 1-10. */
	public static int alpha() {
		return Math.round(255f * Math.max(1, Math.min(10, RlxConfig.menuOpacity)) / 10f);
	}

	public static int mix(int a, int b, float t) {
		int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
		int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
		int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
		return (r << 16) | (g << 8) | bl;
	}

	private static int withAlpha(int rgb) {
		return (alpha() << 24) | (rgb & 0xFFFFFF);
	}

	public static int bgTop() {
		return withAlpha(mix(DARK, pair()[0], 0.16f));
	}

	public static int bgBottom() {
		return withAlpha(mix(DARK, pair()[1], 0.12f));
	}

	public static int bar() {
		return withAlpha(mix(DARK, pair()[0], 0.10f));
	}

	public static int card() {
		return withAlpha(mix(DARK, pair()[0], 0.24f));
	}

	public static int cardHover() {
		return withAlpha(mix(DARK, pair()[0], 0.36f));
	}

	public static int line() {
		return 0xFF000000 | mix(DARK, pair()[0], 0.40f);
	}

	public static int muted() {
		return 0xFF000000 | mix(0x9A9AC4, pair()[0], 0.25f);
	}
}
