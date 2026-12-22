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
		if (RlxConfig.menuDesign == 1) {
			// Daemmerung: oben violett-rosa, unten dunkel (zwei Baender)
			int a1 = Math.round(0xA0 * k);
			int a2 = Math.round(0x90 * k);
			int a3 = Math.round(0xB8 * k);
			int split = y + Math.round(h * 0.42f);
			g.fillGradient(x, y, x + w, split, (a1 << 24) | 0xA8509E, (a2 << 24) | 0x5A2A6E);
			g.fillGradient(x, split, x + w, y + h, (a2 << 24) | 0x5A2A6E, (a3 << 24) | 0x140A22);
			return;
		}
		int top;
		int bottom;
		switch (RlxConfig.menuDesign) {
			case 1 -> {
				top = 0xFFB0508F;
				bottom = 0xFF4A2478;
			}
			case 2 -> {
				top = 0xFF7FB8FF;
				bottom = 0xFF1E3A78;
			}
			case 3 -> {
				top = 0xFF1A1A66;
				bottom = 0xFF000012;
				k = Math.min(1f, k * 1.25f);
			}
			default -> {
				return;
			}
		}
		int a = Math.round(0x66 * k);
		g.fillGradient(x, y, x + w, y + h, (a << 24) | (top & 0xFFFFFF), (a << 24) | (bottom & 0xFFFFFF));
	}

	private static int hash(int i, int salt) {
		long v = (i + 1L) * 2654435761L + salt * 40503L;
		v ^= v >>> 15;
		v *= 2246822519L;
		v ^= v >>> 13;
		return (int) (v & 0x7FFFFFFF);
	}

	private static final int[][][] PETALS = {
			{{1, 0, 2, 1}, {0, 1, 4, 1}, {1, 2, 2, 1}},
			{{0, 1, 1, 2}, {1, 0, 1, 4}, {2, 1, 1, 2}},
			{{0, 2, 2, 1}, {1, 1, 2, 1}, {2, 0, 2, 1}},
			{{2, 2, 2, 1}, {1, 1, 2, 1}, {0, 0, 2, 1}}
	};

	private static void petal(net.minecraft.client.gui.GuiGraphics g, int px, int py, int phase, int u, int c) {
		int[][] shape = PETALS[phase & 3];
		for (int[] r : shape) {
			g.fill(px + u + r[0] * u, py + u + r[1] * u, px + u + (r[0] + r[2]) * u, py + u + (r[1] + r[3]) * u, 0x66401030);
		}
		for (int[] r : shape) {
			g.fill(px + r[0] * u, py + r[1] * u, px + (r[0] + r[2]) * u, py + (r[1] + r[3]) * u, c);
		}
	}

	private static void blossom(net.minecraft.client.gui.GuiGraphics g, int cx, int cy, int u) {
		for (int dy = -7; dy <= 7; dy++) {
			for (int dx = -7; dx <= 7; dx++) {
				int color = 0;
				boolean rim = false;
				for (int k = 0; k < 5; k++) {
					double ang = -Math.PI / 2 + k * 2 * Math.PI / 5;
					double pxc = Math.cos(ang) * 3.6;
					double pyc = Math.sin(ang) * 3.6;
					double d = Math.hypot(dx - pxc, dy - pyc);
					if (d <= 2.9) {
						color = 0xFFFFC2DA;
						if (d > 2.0) {
							rim = true;
						}
					}
				}
				if (color == 0) {
					continue;
				}
				if (Math.hypot(dx, dy) <= 1.6) {
					color = 0xFFFFE27A;
				} else if (rim) {
					color = 0xFFFF8FBA;
				}
				g.fill(cx + dx * u, cy + dy * u, cx + dx * u + u, cy + dy * u + u, color);
			}
		}
	}

	/** Kirschbluten in den Ecken des Menues (nur im Sakura-Design). */
	public static void designDecor(net.minecraft.client.gui.GuiGraphics g, int w, int h) {
		if (RlxConfig.xmas || RlxConfig.menuDesign != 1) {
			return;
		}
		blossom(g, 4, 2, 2);
		blossom(g, 30, 4, 1);
		blossom(g, w - 4, 2, 2);
		blossom(g, w - 28, 3, 1);
		blossom(g, 6, h - 4, 1);
		blossom(g, w - 8, h - 2, 1);
	}

	/** Hintergrund-Design des Menues: fallende Blueten, Schnee oder Sterne. */
	public static void designOverlay(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h) {
		int mode = RlxConfig.menuDesign;
		if (RlxConfig.xmas || mode <= 0 || w <= 0 || h <= 0) {
			return;
		}
		long t = System.currentTimeMillis();
		if (mode == 3) {
			for (int i = 0; i < 90; i++) {
				int sx = x + hash(i, 1) % w;
				int sy = y + hash(i, 2) % h;
				double tw = 0.5 + 0.5 * Math.sin(t / (500.0 + hash(i, 3) % 600) + i * 1.9);
				int al = 60 + (int) (170 * tw);
				int rgb = switch (hash(i, 4) % 3) {
					case 0 -> 0xFFFFFF;
					case 1 -> 0xBFD0FF;
					default -> 0xE0C8FF;
				};
				int kind = hash(i, 5) % 10;
				if (kind == 0) {
					// grosser Stern: Kreuz mit hellem Kern
					g.fill(sx - 2, sy, sx + 3, sy + 1, (al / 2 << 24) | rgb);
					g.fill(sx, sy - 2, sx + 1, sy + 3, (al / 2 << 24) | rgb);
					g.fill(sx, sy, sx + 1, sy + 1, (Math.min(255, al + 40) << 24) | 0xFFFFFF);
				} else if (kind <= 3) {
					g.fill(sx - 1, sy, sx + 2, sy + 1, (al / 3 << 24) | rgb);
					g.fill(sx, sy - 1, sx + 1, sy + 2, (al / 3 << 24) | rgb);
					g.fill(sx, sy, sx + 1, sy + 1, (al << 24) | rgb);
				} else {
					g.fill(sx, sy, sx + 1, sy + 1, (al << 24) | rgb);
				}
			}
			// Sternschnuppe alle paar Sekunden
			long cyc = t % 7000;
			if (cyc < 900) {
				float p = cyc / 900f;
				int bx = x + (int) (w * (0.15f + 0.6f * ((t / 7000) % 3) / 3f)) + (int) (p * w * 0.25f);
				int by = y + (int) (h * 0.08f) + (int) (p * h * 0.22f);
				for (int k = 0; k < 14; k++) {
					int al = (int) (220 * (1f - k / 14f) * (1f - p * 0.6f));
					g.fill(bx - k * 2, by - k, bx - k * 2 + 2, by - k + 1, (al << 24) | 0xE6EEFF);
				}
			}
			return;
		}
		if (mode == 1) {
			int[] cols = {0xFFFFF2F7, 0xFFFFC9DE, 0xFFFFE3EE, 0xFFFF9EC4, 0xFFFFFFFF};
			double sec = t / 1000.0;
			int span = h + 40;
			for (int i = 0; i < 150; i++) {
				double speed = 14 + hash(i, 7) % 30;
				double fy = ((sec * speed + hash(i, 8) % span) % span) - 20;
				double sway = Math.sin(sec * (0.5 + (hash(i, 10) % 8) / 10.0) + hash(i, 11) % 63 / 10.0) * (6 + hash(i, 12) % 14);
				double fx = hash(i, 9) % Math.max(1, w) + sway + sec * (3 + hash(i, 13) % 7);
				int px = x + (int) (((fx % w) + w) % w);
				int py = y + (int) fy;
				if (px < x + 2 || px > x + w - 10 || py < y + 1 || py > y + h - 8) {
					continue;
				}
				int u = hash(i, 14) % 5 == 0 ? 2 : 1;
				petal(g, px, py, (int) (sec * (1.5 + hash(i, 15) % 3) + i), u, cols[i % cols.length]);
			}
			return;
		}
		for (int i = 0; i < 80; i++) {
			float sp = 0.018f + (i % 5) * 0.007f;
			float fy = ((t * sp + i * 131) % (h + 20)) - 10;
			float fx = (i * 77 % Math.max(1, w)) + (float) Math.sin(t / 1300.0 + i) * 6;
			int px = x + (int) (((fx % w) + w) % w);
			int py = y + (int) fy;
			int s = 2 + (i % 3 == 0 ? 1 : 0);
			g.fill(px, py, px + s, py + s, 0xE6FFFFFF);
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
