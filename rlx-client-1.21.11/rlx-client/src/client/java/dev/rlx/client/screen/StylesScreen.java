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
	private static final int TOP = 56;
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
		g.fill(0, 0, w, TOP, Theme.bar());
		g.fill(0, TOP, w, TOP + 1, Theme.line());
		int segs = 24;
		for (int i = 0; i < segs; i++) {
			g.fill(w * i / segs, 0, w * (i + 1) / segs, 2, Theme.mix(Theme.accent(), Theme.second(), i / (float) (segs - 1)) | 0xFF000000);
		}
		g.drawString(this.font, "RLX", 12, 9, Theme.accent(), false);
		g.drawString(this.font, " STYLES", 12 + this.font.width("RLX"), 9, Theme.second(), false);
		g.drawString(this.font, Lang.t("Click a style to use it"), 12, 21, Theme.muted(), false);

		// Fertig-Knopf oben rechts
		int dx = w - 80;
		boolean dh = inside(mx, my, dx, 9, 70, 18);
		g.fillGradient(dx, 9, dx + 70, 27, Theme.accent(), Theme.second());
		centered(g, Lang.t("Done"), dx + 35, 14, WHITE);
		if (click && dh) {
			this.onClose();
			return;
		}

		// Kategorie-Reiter
		int tx = 12;
		for (int i = 0; i < StyleManager.CATS.length; i++) {
			String name = Lang.t(StyleManager.CAT_NAMES[i]);
			int tw = this.font.width(name) + 16;
			boolean hover = inside(mx, my, tx, 34, tw, 16);
			g.drawString(this.font, name, tx + 8, 36, i == cat ? WHITE : hover ? Theme.accent() : Theme.muted(), false);
			if (i == cat) {
				g.fill(tx + 4, 47, tx + tw - 4, 49, Theme.accent());
			}
			if (click && hover) {
				cat = i;
				scroll = 0;
			}
			tx += tw + 4;
		}

		// Style-Karten
		String c = StyleManager.CATS[cat];
		String active = StyleManager.active(c);
		int cols = Math.max(1, (w - 36 + GAP) / (CARD_W + GAP));
		String[] styleList = StyleManager.styles(c);
		int rowH = CARD_H + GAP;
		int visibleRows = Math.max(1, (h - 24 - (TOP + 14)) / rowH);
		int totalRows = (styleList.length + cols - 1) / cols;
		int maxScroll = Math.max(0, totalRows - visibleRows);
		scroll = Math.max(0, Math.min(maxScroll, scroll));
		if (maxScroll > 0) {
			int trackTop = TOP + 14;
			int trackH = visibleRows * rowH - GAP;
			int barH = Math.max(18, trackH * visibleRows / totalRows);
			int barY = trackTop + (trackH - barH) * scroll / maxScroll;
			g.fill(w - 8, trackTop, w - 5, trackTop + trackH, Theme.card());
			g.fill(w - 8, barY, w - 5, barY + barH, Theme.accent());
			centered(g, Lang.t("Scroll for more styles"), w / 2, h - 14, Theme.muted());
		}
		for (int i = 0; i < styleList.length; i++) {
			int row = i / cols - scroll;
			if (row < 0 || row >= visibleRows) {
				continue;
			}
			String st = styleList[i];
			int x = 12 + (i % cols) * (CARD_W + GAP);
			int y = TOP + 14 + row * rowH;
			boolean on = st.equals(active);
			boolean hover = inside(mx, my, x, y, CARD_W, CARD_H);
			g.fill(x, y, x + CARD_W, y + CARD_H, hover ? Theme.cardHover() : on ? Theme.mix(Theme.card(), Theme.accent(), 0.25f) | 0xFF000000 : Theme.card());
			if (on) {
				g.fill(x, y + CARD_H - 2, x + CARD_W, y + CARD_H, Theme.accent());
			}
			int[] px = preview(c, st);
			int ox = x + (CARD_W - 16 * SCALE) / 2;
			int oy = y + 8;
			for (int py = 0; py < 16; py++) {
				for (int pxx = 0; pxx < 16; pxx++) {
					int argb = px[py * 16 + pxx];
					if ((argb >>> 24) > 20) {
						int a = 0xFF000000 | argb;
						g.fill(ox + pxx * SCALE, oy + py * SCALE, ox + (pxx + 1) * SCALE, oy + (py + 1) * SCALE, a);
					}
				}
			}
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
