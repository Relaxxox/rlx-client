package dev.rlx.client.screen;

import dev.rlx.client.RlxClient;
import dev.rlx.client.Theme;
import dev.rlx.client.Lang;
import dev.rlx.client.RlxConfig;
import dev.rlx.client.hud.Mouse;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pixel-Editor fuer ein eigenes Fadenkreuz (15 x 15). Klicken und ziehen zum Malen. */
public class CrosshairEditorScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int CELL = 11;
	private static final int PW = 330;
	private static final int PH = 232;
	// 0 = Radierer
	private static final int[] COLORS = {
			0, 0xFFFFFFFF, 0xFF7C5CFF, 0xFF4F8CFF, 0xFF55FF55, 0xFFFF5555, 0xFFFFFF55, 0xFF55FFFF, 0xFF000000
	};

	private final Screen parent;
	private int current = 1;
	private boolean prevLeft = true;
	private boolean painting;
	private int paintValue;

	public CrosshairEditorScreen(Screen parent) {
		super(Component.literal(Lang.t("Crosshair Editor")));
		this.parent = parent;
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private boolean button(GuiGraphics g, int mx, int my, boolean click, int x, int y, int w, int h, String label) {
		boolean hover = inside(mx, my, x, y, w, h);
		g.fill(x, y, x + w, y + h, hover ? Theme.cardHover() : Theme.card());
		g.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, WHITE, false);
		return click && hover;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);

		boolean left = Mouse.left();
		boolean click = left && !prevLeft;
		prevLeft = left;

		int n = RlxConfig.GRID;
		int px = (this.width - PW) / 2;
		int py = (this.height - PH) / 2;

		graphics.fillGradient(px, py, px + PW, py + PH, Theme.bgTop(), Theme.bgBottom());
		graphics.fillGradient(px, py, px + PW, py + 2, Theme.accent(), Theme.second());
		graphics.drawString(this.font, Lang.t("Crosshair Editor"), px + 12, py + 11, WHITE, false);

		// Raster
		int gx = px + 12;
		int gy = py + 30;
		graphics.fill(gx - 1, gy - 1, gx + n * CELL + 1, gy + n * CELL + 1, Theme.cardHover());
		for (int y = 0; y < n; y++) {
			for (int x = 0; x < n; x++) {
				int cx = gx + x * CELL;
				int cy = gy + y * CELL;
				graphics.fill(cx, cy, cx + CELL, cy + CELL, ((x + y) & 1) == 0 ? 0xFF1A1440 : 0xFF150F36);
				int col = RlxConfig.crosshairPixels[y * n + x];
				if (col != 0) {
					graphics.fill(cx, cy, cx + CELL, cy + CELL, col);
				}
			}
		}

		// Malen (Klick auf gleiche Farbe = loeschen, sonst malen; Ziehen setzt den Wert weiter)
		int col = (mouseX - gx) >= 0 ? (mouseX - gx) / CELL : -1;
		int row = (mouseY - gy) >= 0 ? (mouseY - gy) / CELL : -1;
		boolean onGrid = col >= 0 && col < n && row >= 0 && row < n;
		if (click && onGrid) {
			painting = true;
			paintValue = RlxConfig.crosshairPixels[row * n + col] == COLORS[current] ? 0 : COLORS[current];
		}
		if (painting) {
			if (left) {
				if (onGrid) {
					RlxConfig.crosshairPixels[row * n + col] = paintValue;
				}
			} else {
				painting = false;
				RlxConfig.save();
			}
		}

		// Rechts: Farben
		int rx = px + 12 + n * CELL + 16;
		graphics.drawString(this.font, Lang.t("Color"), rx, py + 30, Theme.muted(), false);
		for (int i = 0; i < COLORS.length; i++) {
			int sx = rx + (i % 5) * 22;
			int sy = py + 44 + (i / 5) * 22;
			graphics.fill(sx, sy, sx + 18, sy + 18, COLORS[i] == 0 ? 0xFF3A3A58 : COLORS[i]);
			if (COLORS[i] == 0) {
				graphics.drawString(this.font, "x", sx + 6, sy + 5, WHITE, false);
			}
			if (i == current) {
				graphics.fill(sx - 1, sy - 1, sx + 19, sy, WHITE);
				graphics.fill(sx - 1, sy + 18, sx + 19, sy + 19, WHITE);
				graphics.fill(sx - 1, sy, sx, sy + 18, WHITE);
				graphics.fill(sx + 18, sy, sx + 19, sy + 18, WHITE);
			}
			if (click && inside(mouseX, mouseY, sx, sy, 18, 18)) {
				current = i;
			}
		}

		// Vorschau in Originalgroesse
		int vx = rx;
		int vy = py + 96;
		graphics.drawString(this.font, Lang.t("Preview"), vx, vy - 12, Theme.muted(), false);
		graphics.fill(vx, vy, vx + 40, vy + 40, 0xFF4A5A3A);
		for (int y = 0; y < n; y++) {
			for (int x = 0; x < n; x++) {
				int c = RlxConfig.crosshairPixels[y * n + x];
				if (c != 0) {
					graphics.fill(vx + 12 + x, vy + 12 + y, vx + 13 + x, vy + 13 + y, c);
				}
			}
		}

		// Knoepfe
		int bx = rx;
		int by = py + 146;
		if (button(graphics, mouseX, mouseY, click, bx, by, 64, 18, Lang.t("Clear"))) {
			RlxConfig.crosshairPixels = new int[n * n];
			RlxConfig.save();
		}
		if (button(graphics, mouseX, mouseY, click, bx + 70, by, 64, 18, "Plus")) {
			RlxConfig.crosshairPixels = RlxConfig.defaultPixels();
			RlxConfig.save();
		}
		if (button(graphics, mouseX, mouseY, click, bx, by + 22, 64, 18, Lang.t("Dot"))) {
			int[] p = new int[n * n];
			p[(n / 2) * n + n / 2] = 0xFFFFFFFF;
			RlxConfig.crosshairPixels = p;
			RlxConfig.save();
		}
		if (button(graphics, mouseX, mouseY, click, bx + 70, by + 22, 64, 18, Lang.t("Circle"))) {
			int[] p = new int[n * n];
			int mid = n / 2;
			for (int y = 0; y < n; y++) {
				for (int x = 0; x < n; x++) {
					double d = Math.hypot(x - mid, y - mid);
					if (d > 3.2 && d < 4.4) {
						p[y * n + x] = 0xFFFFFFFF;
					}
				}
			}
			RlxConfig.crosshairPixels = p;
			RlxConfig.save();
		}

		// Unten: Pixel-Modus + Fertig
		int fy = py + PH - 28;
		String mode = RlxConfig.crosshairPixelMode ? Lang.t("Pixel crosshair: ON") : Lang.t("Pixel crosshair: OFF");
		if (button(graphics, mouseX, mouseY, click, px + 12, fy, 150, 20, mode)) {
			RlxConfig.crosshairPixelMode = !RlxConfig.crosshairPixelMode;
			if (RlxConfig.crosshairPixelMode) {
				RlxConfig.customCrosshair = true;
			}
			RlxConfig.save();
		}
		boolean hover = inside(mouseX, mouseY, px + PW - 112, fy, 100, 20);
		graphics.fillGradient(px + PW - 112, fy, px + PW - 12, fy + 20,
				hover ? Theme.accent() : Theme.accent(), hover ? Theme.second() : Theme.second());
		graphics.drawString(this.font, Lang.t("Done"), px + PW - 62 - this.font.width(Lang.t("Done")) / 2, fy + 6, WHITE, false);
		if (click && hover) {
			this.onClose();
		}
	}

	@Override
	public void onClose() {
		RlxConfig.save();
		this.minecraft.setScreen(parent);
	}
}
