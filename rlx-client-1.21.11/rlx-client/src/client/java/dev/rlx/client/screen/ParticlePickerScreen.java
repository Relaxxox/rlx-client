package dev.rlx.client.screen;

import dev.rlx.client.Lang;
import dev.rlx.client.RlxConfig;
import dev.rlx.client.Theme;
import dev.rlx.client.hud.Keys;
import dev.rlx.client.hud.Mouse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Liste aller Partikel des Spiels: jeder einzeln ein- oder ausblendbar. */
public class ParticlePickerScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int PW = 520;
	private static final int PAD = 14;
	private static final int COLS = 3;
	private static final int ROWS = 8;
	private static final int ROW_H = 22;
	private static final int GRID_Y = 60;
	private static final int PH = GRID_Y + ROWS * ROW_H + 42;
	private static List<String> all;

	private final Screen parent;
	private String query = "";
	private boolean searchFocus = false;
	private String lastQuery = null;
	private List<String> shown = new ArrayList<>();
	private int page = 0;
	private boolean prevLeft = Mouse.left();

	public ParticlePickerScreen(Screen parent) {
		super(Component.literal("Particles"));
		this.parent = parent;
		Keys.reset();
	}

	private static List<String> allIds() {
		if (all == null) {
			List<String> l = new ArrayList<>();
			for (Object type : BuiltInRegistries.PARTICLE_TYPE) {
				String id = String.valueOf(BuiltInRegistries.PARTICLE_TYPE.getKey((net.minecraft.core.particles.ParticleType<?>) type));
				if (!id.equals("null")) {
					l.add(id);
				}
			}
			l.sort(Comparator.naturalOrder());
			all = l;
		}
		return all;
	}

	private static String pretty(String id) {
		String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
		StringBuilder sb = new StringBuilder();
		for (String part : path.split("_")) {
			if (!part.isEmpty()) {
				if (sb.length() > 0) {
					sb.append(' ');
				}
				sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
			}
		}
		return sb.toString();
	}

	private void refilter() {
		if (query.equals(lastQuery)) {
			return;
		}
		lastQuery = query;
		page = 0;
		shown = new ArrayList<>();
		String q = query.toLowerCase().trim().replace(' ', '_');
		for (String id : allIds()) {
			if (q.isEmpty() || id.contains(q)) {
				shown.add(id);
			}
		}
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void centered(GuiGraphics g, String text, int cx, int y, int color) {
		g.drawString(this.font, text, cx - this.font.width(text) / 2, y, color, false);
	}

	private void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean hover, boolean filled) {
		if (filled) {
			g.fillGradient(x, y, x + w, y + h, Theme.accent(), Theme.second());
		} else {
			g.fill(x, y, x + w, y + h, hover ? Theme.cardHover() : Theme.card());
		}
		g.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, WHITE, false);
	}

	private String fit(String text, int maxW) {
		if (this.font.width(text) <= maxW) {
			return text;
		}
		String t = text;
		while (t.length() > 1 && this.font.width(t + "..") > maxW) {
			t = t.substring(0, t.length() - 1);
		}
		return t + "..";
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		boolean left = Mouse.left();
		boolean cl = left && !prevLeft;
		prevLeft = left;

		String typed = searchFocus ? Keys.poll() : "";
		if (!searchFocus) {
			Keys.poll();
		}
		for (char c : typed.toCharArray()) {
			if (c == '\b') {
				if (!query.isEmpty()) {
					query = query.substring(0, query.length() - 1);
				}
			} else if (query.length() < 24 && (c != ' ' || !query.isEmpty())) {
				query += c;
			}
		}

		int w = this.width;
		int h = this.height;
		Theme.designTint(g, 0, 0, w, h, 0.35f);
		refilter();

		int perPage = COLS * ROWS;
		int pages = Math.max(1, (shown.size() + perPage - 1) / perPage);
		page = Math.max(0, Math.min(pages - 1, page));

		float s = Math.min(1f, Math.min((w - 12f) / PW, (h - 12f) / PH));
		int ox = Math.round((w - PW * s) / 2f);
		int oy = Math.round((h - PH * s) / 2f);
		int mx = Math.round((mouseX - ox) / s);
		int my = Math.round((mouseY - oy) / s);

		Runnable pending = null;

		g.pose().pushMatrix();
		g.pose().translate(ox, oy);
		g.pose().scale(s, s);

		g.fillGradient(0, 0, PW, PH, Theme.bgTop(), Theme.bgBottom());
		Theme.designTint(g, 0, 0, PW, PH);
		Theme.designOverlay(g, 0, 0, PW, PH);
		g.fill(0, 0, PW, 1, Theme.line());
		g.fill(0, PH - 1, PW, PH, Theme.line());
		g.fill(0, 0, 1, PH, Theme.line());
		g.fill(PW - 1, 0, PW, PH, Theme.line());
		int segs = 26;
		for (int i = 0; i < segs; i++) {
			g.fill(PW * i / segs, 0, PW * (i + 1) / segs, 2, Theme.mix(Theme.accent(), Theme.second(), i / (float) (segs - 1)) | 0xFF000000);
		}

		g.drawString(this.font, Lang.t("Particles"), PAD, 10, Theme.accent(), false);
		g.drawString(this.font, Lang.t("On = shown, off = hidden"), PAD, 22, Theme.muted(), false);

		// Kopfzeile: Modul an/aus, Alle an, Alle aus, Fertig
		int bw = 58;
		int x4 = PW - PAD - bw;
		int x3 = x4 - bw - 6;
		int x2 = x3 - bw - 6;
		int x1 = x2 - bw - 6;
		boolean h1 = inside(mx, my, x1, 8, bw, 16);
		boolean h2 = inside(mx, my, x2, 8, bw, 16);
		boolean h3 = inside(mx, my, x3, 8, bw, 16);
		boolean h4 = inside(mx, my, x4, 8, bw, 16);
		button(g, x1, 8, bw, 16, Lang.t(RlxConfig.particlesOn ? "Module ON" : "Module OFF"), h1, RlxConfig.particlesOn);
		button(g, x2, 8, bw, 16, Lang.t("All on"), h2, false);
		button(g, x3, 8, bw, 16, Lang.t("All off"), h3, false);
		button(g, x4, 8, bw, 16, Lang.t("Done"), h4, true);
		if (cl && h1) {
			RlxConfig.particlesOn = !RlxConfig.particlesOn;
		} else if (cl && h2) {
			RlxConfig.hiddenParticles.clear();
		} else if (cl && h3) {
			RlxConfig.hiddenParticles.addAll(allIds());
			RlxConfig.particlesOn = true;
		} else if (cl && h4) {
			pending = this::onClose;
		}

		// Suche
		boolean hoverSearch = inside(mx, my, PAD, 36, PW - 2 * PAD, 18);
		if (cl) {
			searchFocus = hoverSearch;
		}
		g.fill(PAD, 36, PW - PAD, 54, hoverSearch && !searchFocus ? Theme.cardHover() : Theme.card());
		g.fill(PAD, 53, PW - PAD, 54, searchFocus || !query.isEmpty() ? Theme.accent() : 0xFF4A4A78);
		boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
		if (query.isEmpty() && !searchFocus) {
			centered(g, Lang.t("Search particles ..."), PW / 2, 41, Theme.muted());
		} else {
			centered(g, query + (searchFocus && blink ? "_" : ""), PW / 2, 41, WHITE);
		}

		// Liste: 3 Spalten
		int colW = (PW - 2 * PAD) / COLS;
		int start = page * perPage;
		for (int i = 0; i < perPage && start + i < shown.size(); i++) {
			String id = shown.get(start + i);
			int x = PAD + (i / ROWS) * colW;
			int y = GRID_Y + (i % ROWS) * ROW_H;
			boolean hover = inside(mx, my, x, y, colW - 4, ROW_H - 3);
			boolean visible = !RlxConfig.hiddenParticles.contains(id);
			g.fill(x, y, x + colW - 4, y + ROW_H - 3, hover ? Theme.cardHover() : Theme.card());
			g.drawString(this.font, fit(pretty(id), colW - 4 - 40), x + 6, y + (ROW_H - 3 - 8) / 2, visible ? WHITE : Theme.muted(), false);
			// Schalter
			int sx = x + colW - 4 - 28;
			int sy = y + (ROW_H - 3 - 10) / 2;
			g.fill(sx, sy, sx + 22, sy + 10, visible ? Theme.accent() : 0xFF2A2A44);
			int kx = visible ? sx + 13 : sx + 1;
			g.fill(kx, sy + 1, kx + 8, sy + 9, WHITE);
			if (cl && hover) {
				pending = () -> {
					if (!RlxConfig.hiddenParticles.remove(id)) {
						RlxConfig.hiddenParticles.add(id);
						RlxConfig.particlesOn = true;
					}
				};
			}
		}
		if (shown.isEmpty()) {
			centered(g, Lang.t("No particles found"), PW / 2, GRID_Y + 40, Theme.muted());
		}

		// Fusszeile
		int fy = PH - 28;
		g.drawString(this.font, Lang.t("Hidden") + ": " + RlxConfig.hiddenParticles.size() + " / " + allIds().size(), PAD, fy + 5, Theme.muted(), false);
		int prevX = PW - PAD - 132;
		int nextX = prevX + 108;
		boolean hp = inside(mx, my, prevX, fy, 24, 18);
		boolean hn = inside(mx, my, nextX, fy, 24, 18);
		button(g, prevX, fy, 24, 18, "<", hp, false);
		button(g, nextX, fy, 24, 18, ">", hn, false);
		centered(g, (page + 1) + " / " + pages, prevX + 66, fy + 5, WHITE);
		if (cl && hp) {
			page = Math.max(0, page - 1);
		} else if (cl && hn) {
			page = Math.min(pages - 1, page + 1);
		}

		g.pose().popMatrix();

		if (pending != null) {
			pending.run();
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (scrollY > 0) {
			page = Math.max(0, page - 1);
		} else if (scrollY < 0) {
			page++;
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ESCAPE && searchFocus) {
			if (!query.isEmpty()) {
				query = "";
			} else {
				searchFocus = false;
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		RlxConfig.save();
		this.minecraft.setScreen(parent);
	}
}
