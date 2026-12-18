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

	private static final int[] XMAS = {0xE0343C, 0x2FA85A};

	private static int[] pair() {
		if (RlxConfig.xmas) {
			return XMAS;
		}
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

	/** Schnee und Lichterkette (nur im Weihnachtsmodus). */
	public static void xmasOverlay(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h) {
		if (!RlxConfig.xmas) {
			return;
		}
		long t = System.currentTimeMillis();
		for (int i = 0; i < 70; i++) {
			float sp = 0.012f + (i % 5) * 0.006f;
			float fy = ((t * sp + i * 97) % (h + 10)) - 5;
			float fx = (i * 53 % Math.max(1, w)) + (float) Math.sin(t / 900.0 + i) * 6;
			int px = x + (int) (((fx % w) + w) % w);
			int py = y + (int) fy;
			int s = 1 + (i % 3 == 0 ? 1 : 0);
			g.fill(px, py, px + s, py + s, 0xCCFFFFFF);
		}
		int[] cols = {0xFFE0343C, 0xFF2FA85A, 0xFFFFD34D, 0xFF4F8CFF};
		for (int i = 0; i * 14 < w; i++) {
			int c = cols[i % cols.length];
			if (((t / 500) + i) % 2 == 0) {
				c = mix(c & 0xFFFFFF, 0x000000, 0.45f) | 0xFF000000;
			}
			int lx = x + i * 14 + 4;
			int ly = y + 3 + (i % 2) * 2;
			g.fill(lx, ly, lx + 4, ly + 5, c);
		}
	}

	public static final String[] DESIGNS = {"Clean", "Sakura", "Snow", "Stars"};

	public static void designTint(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h) {
		designTint(g, x, y, w, h, 1f);
	}

	/** Faerbt den Hintergrund passend zum gewaehlten Design (Sakura rosa, Snow eisblau, Stars Nacht). */
	public static void designTint(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h, float k) {
		if (RlxConfig.xmas) {
			return;
		}
		int top;
		int bottom;
		switch (RlxConfig.menuDesign) {
			case 1 -> {
				top = 0xFFFF86B8;
				bottom = 0xFF7A3AA8;
			}
			case 2 -> {
				top = 0xFF7FB8FF;
				bottom = 0xFF1E3A78;
			}
			case 3 -> {
				top = 0xFF141450;
				bottom = 0xFF02020E;
			}
			default -> {
				return;
			}
		}
		int a = Math.round(0x66 * k);
		g.fillGradient(x, y, x + w, y + h, (a << 24) | (top & 0xFFFFFF), (a << 24) | (bottom & 0xFFFFFF));
	}

	/** Hintergrund-Design des Menues: fallende Blueten, Schnee oder Sterne. */
	public static void designOverlay(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h) {
		int mode = RlxConfig.menuDesign;
		if (RlxConfig.xmas || mode <= 0 || w <= 0 || h <= 0) {
			return;
		}
		long t = System.currentTimeMillis();
		if (mode == 3) {
			for (int i = 0; i < 110; i++) {
				int sx = x + (i * 53 + 17) % w;
				int sy = y + (i * 97 + 31) % h;
				int a = 70 + (int) (150 * (0.5 + 0.5 * Math.sin(t / 450.0 + i * 1.7)));
				int c = (a << 24) | (i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xB8C8FF : 0xD8B8FF);
				int sz = i % 4 == 0 ? 3 : 2;
				g.fill(sx, sy, sx + sz, sy + sz, c);
			}
			return;
		}
		int[] petal = {0xF0FFB3D1, 0xF0FF8FB8, 0xF0FFD6E6};
		for (int i = 0; i < (mode == 1 ? 90 : 110); i++) {
			float sp = 0.018f + (i % 5) * 0.007f;
			float fy = ((t * sp + i * 131) % (h + 20)) - 10;
			float drift = mode == 1 ? (float) (t * 0.006f * (1 + i % 3)) : 0f;
			float fx = (i * 77 % Math.max(1, w)) + (float) Math.sin(t / 1300.0 + i) * (mode == 1 ? 18 : 6) + drift;
			int px = x + (int) (((fx % w) + w) % w);
			int py = y + (int) fy;
			if (mode == 1) {
				boolean wide = (i + t / 600) % 2 == 0;
				int pw2 = wide ? 5 : 3;
				int ph2 = wide ? 3 : 5;
				g.fill(px, py, px + pw2, py + ph2, petal[i % 3]);
				g.fill(px + 1, py + 1, px + 2, py + 2, 0xE0FFFFFF);
			} else {
				int s = 2 + (i % 3 == 0 ? 1 : 0);
				g.fill(px, py, px + s, py + s, 0xE6FFFFFF);
			}
		}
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
