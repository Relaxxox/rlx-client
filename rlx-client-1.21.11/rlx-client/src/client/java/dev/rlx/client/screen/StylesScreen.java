package dev.rlx.client.screen;

import dev.rlx.client.Lang;
import dev.rlx.client.StyleManager;
import dev.rlx.client.Theme;
import dev.rlx.client.hud.Mouse;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** RLX Styles: Kategorie waehlen, dann einen Style anklicken. */
public class StylesScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int SIDE_W = 150;
	private static final int CARD_W = 76;
	private static final int CARD_H = 74;
	private static final int GAP = 10;
	private static final int SCALE = 3;
	private static final Map<String, int[]> PREVIEWS = new HashMap<>();

	private final Screen parent;
	private int cat = 0;
	private int scroll = 0;
	private boolean prevLeft = Mouse.left();

	public StylesScreen(Screen parent) {
		super(Component.literal("RLX Styles"));
		this.parent = parent;
	}

	private static int[] preview(String cat, String style) {
		String k = cat + "_" + style;
		return PREVIEWS.computeIfAbsent(k, key -> {
			int[] px = new int[256];
			try (InputStream in = StylesScreen.class.getResourceAsStream("/assets/rlxclient/styles/" + key + ".png")) {
				if (in != null) {
					BufferedImage img = ImageIO.read(in);
					for (int y = 0; y < 16 && y < img.getHeight(); y++) {
						for (int x = 0; x < 16 && x < img.getWidth(); x++) {
							px[y * 16 + x] = img.getRGB(x, y);
						}
					}
				}
			} catch (Exception ignored) {
			}
			return px;
		});
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void centered(GuiGraphics g, String text, int cx, int y, int color) {
		g.drawString(this.font, text, cx - this.font.width(text) / 2, y, color, false);
	}

	private static void drawIcon(GuiGraphics g, String cat, String style, int x, int y, int scale) {
		int[] px = preview(cat, style);
		for (int py = 0; py < 16; py++) {
			for (int pxx = 0; pxx < 16; pxx++) {
				int argb = px[py * 16 + pxx];
				if ((argb >>> 24) > 20) {
					g.fill(x + pxx * scale, y + py * scale, x + (pxx + 1) * scale, y + (py + 1) * scale, 0xFF000000 | argb);
				}
			}
		}
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		boolean left = Mouse.left();
		boolean click = left && !prevLeft;
		prevLeft = left;
		int w = this.width;
		int h = this.height;

		g.fillGradient(0, 0, w, h, Theme.bgTop(), Theme.bgBottom());
		Theme.xmasOverlay(g, 0, 0, w, h);

		// Seitenleiste
		g.fill(0, 0, SIDE_W, h, Theme.bar());
		g.fill(SIDE_W, 0, SIDE_W + 1, h, Theme.line());
		int segs = 24;
		for (int i = 0; i < segs; i++) {
			g.fill(w * i / segs, 0, w * (i + 1) / segs, 2, Theme.mix(Theme.accent(), Theme.second(), i / (float) (segs - 1)) | 0xFF000000);
		}

		boolean bh = inside(mx, my, 10, 10, SIDE_W - 20, 20);
		g.fill(10, 10, SIDE_W - 10, 30, bh ? Theme.cardHover() : Theme.card());
		centered(g, Lang.t("Back"), SIDE_W / 2, 16, WHITE);
		if (click && bh) {
			this.onClose();
			return;
		}

		int n = StyleManager.CATS.length;
		int listTop = 40;
		int optH = 24;
		int optTop = h - 10 - StyleManager.OPTIONS.length * optH;
		int rowH = Math.max(14, Math.min(30, (optTop - 6 - listTop) / n));
		int iconScale = rowH >= 24 ? 1 : 0;
		for (int i = 0; i < n; i++) {
			int y = listTop + i * rowH;
			boolean on = i == cat;
			boolean hover = inside(mx, my, 6, y, SIDE_W - 12, rowH - 2);
			if (on) {
				g.fill(6, y, SIDE_W - 6, y + rowH - 2, Theme.mix(Theme.card(), Theme.accent(), 0.25f) | 0xFF000000);
				g.fill(6, y, 9, y + rowH - 2, Theme.accent());
			} else if (hover) {
				g.fill(6, y, SIDE_W - 6, y + rowH - 2, Theme.cardHover());
			}
			int textX = 16;
			if (iconScale > 0) {
				drawIcon(g, StyleManager.CATS[i], "default", 14, y + (rowH - 2 - 16) / 2, 1);
				textX = 36;
			}
			g.drawString(this.font, Lang.t(StyleManager.CAT_NAMES[i]), textX, y + (rowH - 2 - 8) / 2, on ? WHITE : hover ? Theme.accent() : Theme.muted(), false);
			if (click && hover && !on) {
				cat = i;
				scroll = 0;
			}
		}

		// Schalter unten links (Low Fire, Small Totem)
		g.fill(10, optTop - 6, SIDE_W - 10, optTop - 5, Theme.line());
		for (int i = 0; i < StyleManager.OPTIONS.length; i++) {
			String[] opt = StyleManager.OPTIONS[i];
			int y = optTop + i * optH;
			boolean on = StyleManager.optionOn(opt[0]);
			boolean hover = inside(mx, my, 6, y, SIDE_W - 12, optH - 2);
			if (hover) {
				g.fill(6, y, SIDE_W - 6, y + optH - 2, Theme.cardHover());
			}
			g.drawString(this.font, Lang.t(opt[1]), 16, y + (optH - 2 - 8) / 2, on ? WHITE : Theme.muted(), false);
			int pw = 28;
			int px = SIDE_W - 16 - pw;
			int py = y + (optH - 2 - 12) / 2;
			g.fill(px, py, px + pw, py + 12, on ? Theme.accent() : 0xFF2A2A4A);
			int kx = on ? px + pw - 11 : px + 1;
			g.fill(kx, py + 1, kx + 10, py + 11, WHITE);
			if (click && hover) {
				StyleManager.setOption(opt[0], !on);
				return;
			}
		}

		// Kopfzeile rechts
		int cx = SIDE_W + 14;
		g.drawString(this.font, "RLX", cx, 9, Theme.accent(), false);
		g.drawString(this.font, " STYLES", cx + this.font.width("RLX"), 9, Theme.second(), false);
		g.drawString(this.font, Lang.t("Click a style to use it"), cx, 21, Theme.muted(), false);

		// Style-Karten
		String c = StyleManager.CATS[cat];
		String active = StyleManager.active(c);
		int areaW = w - SIDE_W - 14 - 22;
		int cols = Math.max(1, (areaW + GAP) / (CARD_W + GAP));
		String[] styleList = StyleManager.styles(c);
		int top = 40;
		int rowStep = CARD_H + GAP;
		int visibleRows = Math.max(1, (h - 24 - top) / rowStep);
		int totalRows = (styleList.length + cols - 1) / cols;
		int maxScroll = Math.max(0, totalRows - visibleRows);
		scroll = Math.max(0, Math.min(maxScroll, scroll));
		if (maxScroll > 0) {
			int trackH = visibleRows * rowStep - GAP;
			int barH = Math.max(18, trackH * visibleRows / totalRows);
			int barY = top + (trackH - barH) * scroll / maxScroll;
			g.fill(w - 8, top, w - 5, top + trackH, Theme.card());
			g.fill(w - 8, barY, w - 5, barY + barH, Theme.accent());
			centered(g, Lang.t("Scroll for more styles"), SIDE_W + (w - SIDE_W) / 2, h - 14, Theme.muted());
		}
		for (int i = 0; i < styleList.length; i++) {
			int row = i / cols - scroll;
			if (row < 0 || row >= visibleRows) {
				continue;
			}
			String st = styleList[i];
			int x = cx + (i % cols) * (CARD_W + GAP);
			int y = top + row * rowStep;
			boolean on = st.equals(active);
			boolean hover = inside(mx, my, x, y, CARD_W, CARD_H);
			g.fill(x, y, x + CARD_W, y + CARD_H, hover ? Theme.cardHover() : on ? Theme.mix(Theme.card(), Theme.accent(), 0.25f) | 0xFF000000 : Theme.card());
			if (on) {
				g.fill(x, y + CARD_H - 2, x + CARD_W, y + CARD_H, Theme.accent());
			}
			drawIcon(g, c, st, x + (CARD_W - 16 * SCALE) / 2, y + 8, SCALE);
			centered(g, Lang.t(StyleManager.styleName(st)), x + CARD_W / 2, y + CARD_H - 20, on ? WHITE : Theme.muted());
			if (click && hover && !on) {
				StyleManager.apply(c, st);
				return;
			}
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (scrollY > 0) {
			scroll = Math.max(0, scroll - 1);
		} else if (scrollY < 0) {
			scroll++;
		}
		return true;
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(parent);
	}
}
