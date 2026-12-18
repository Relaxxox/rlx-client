package dev.rlx.client.screen;

import dev.rlx.client.RlxClient;
import dev.rlx.client.Theme;
import dev.rlx.client.Lang;
import dev.rlx.client.RlxConfig;
import dev.rlx.client.hud.Mouse;
import dev.rlx.client.hud.RlxModule;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * HUD-Editor: Elemente mit der Maus ziehen, in der Mitte mit - / + kleiner oder groesser machen.
 * Alles wird selbst gezeichnet, Klicks kommen aus dem GLFW-Maus-Status.
 */
public class HudEditorScreen extends Screen {
	private static final float MIN_SCALE = 0.5f;
	private static final float MAX_SCALE = 3.0f;
	private static final int PW = 210;
	private static final int PH = 112;

	private final Screen parent;
	private RlxModule selected;
	private RlxModule dragging;
	private int grabX;
	private int grabY;
	private boolean prevLeft = true;

	public HudEditorScreen(Screen parent) {
		super(Component.literal(Lang.t("HUD Editor")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		if (selected == null) {
			for (RlxModule m : RlxModule.values()) {
				if (m.on) {
					selected = m;
					break;
				}
			}
		}
	}

	private void rescale(float step) {
		if (selected == null) {
			return;
		}
		float next = Math.round((selected.scale + step) * 10.0f) / 10.0f;
		selected.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, next));
		clamp(selected);
		RlxConfig.save();
	}

	private void clamp(RlxModule m) {
		int w = m.scaledWidth(this.minecraft);
		int h = m.scaledHeight(this.minecraft);
		m.x = Math.max(0, Math.min(this.width - w, m.x));
		m.y = Math.max(0, Math.min(this.height - h, m.y));
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x - 1, y - 1, x + w + 1, y, color);
		g.fill(x - 1, y + h, x + w + 1, y + h + 1, color);
		g.fill(x - 1, y, x, y + h, color);
		g.fill(x + w, y, x + w + 1, y + h, color);
	}

	/** Gezeichneter Knopf; gibt true zurueck, wenn er in diesem Frame geklickt wurde. */
	private boolean button(GuiGraphics g, int mx, int my, boolean click, int x, int y, int w, int h, String label, boolean primary) {
		boolean hover = inside(mx, my, x, y, w, h);
		if (primary) {
			g.fillGradient(x, y, x + w, y + h, hover ? Theme.accent() : Theme.accent(), hover ? Theme.second() : Theme.second());
		} else {
			g.fill(x, y, x + w, y + h, hover ? Theme.cardHover() : Theme.card());
		}
		g.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, 0xFFFFFFFF, false);
		return click && hover;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);

		boolean left = Mouse.left();
		boolean click = left && !prevLeft;
		prevLeft = left;

		int px = (this.width - PW) / 2;
		int py = (this.height - PH) / 2;
		boolean overPanel = inside(mouseX, mouseY, px, py, PW, PH);

		// Auswaehlen / Ziehen
		if (click && !overPanel) {
			dragging = null;
			RlxModule[] all = RlxModule.values();
			for (int i = all.length - 1; i >= 0; i--) {
				RlxModule m = all[i];
				if (!m.on) {
					continue;
				}
				if (inside(mouseX, mouseY, m.x, m.y, m.scaledWidth(this.minecraft), m.scaledHeight(this.minecraft))) {
					selected = m;
					dragging = m;
					grabX = mouseX - m.x;
					grabY = mouseY - m.y;
					break;
				}
			}
		}
		if (dragging != null) {
			if (left) {
				dragging.x = mouseX - grabX;
				dragging.y = mouseY - grabY;
				clamp(dragging);
			} else {
				dragging = null;
				RlxConfig.save();
			}
		}

		// HUD-Elemente mit Rahmen
		boolean any = false;
		for (RlxModule m : RlxModule.values()) {
			if (!m.on) {
				continue;
			}
			any = true;
			m.draw(graphics, this.minecraft);
			outline(graphics, m.x, m.y, m.scaledWidth(this.minecraft), m.scaledHeight(this.minecraft),
					m == selected ? Theme.accent() : 0x80FFFFFF);
		}

		// Panel in der Mitte
		graphics.fillGradient(px, py, px + PW, py + PH, Theme.bgTop(), Theme.bgBottom());
		Theme.xmasOverlay(graphics, px, py, PW, PH);
		int segs = 20;
		for (int i = 0; i < segs; i++) {
			int a = Theme.accent();
			int c = 0xFF000000
					| (((a >> 16 & 0xFF) * (segs - i) + (Theme.second() >> 16 & 0xFF) * i) / segs << 16)
					| (((a >> 8 & 0xFF) * (segs - i) + (Theme.second() >> 8 & 0xFF) * i) / segs << 8)
					| (((a & 0xFF) * (segs - i) + (Theme.second() & 0xFF) * i) / segs);
			graphics.fill(px + PW * i / segs, py, px + PW * (i + 1) / segs, py + 2, c);
		}

		String title = Lang.t("HUD Editor");
		graphics.drawString(this.font, title, px + (PW - this.font.width(title)) / 2, py + 9, 0xFFFFFFFF, false);
		String hint = any ? Lang.t("Drag elements to move them") : Lang.t("Turn on HUD elements in RLX Config");
		graphics.drawString(this.font, hint, px + (PW - this.font.width(hint)) / 2, py + 21, 0xFF9A9AC4, false);

		int rowY = py + 38;
		if (button(graphics, mouseX, mouseY, click, px + 10, rowY, 24, 20, "-", false)) {
			rescale(-0.1f);
		}
		if (button(graphics, mouseX, mouseY, click, px + PW - 34, rowY, 24, 20, "+", false)) {
			rescale(0.1f);
		}
		String info = selected == null ? Lang.t("No element") : Lang.t(selected.label) + "  " + Math.round(selected.scale * 100) + "%";
		graphics.drawString(this.font, info, px + (PW - this.font.width(info)) / 2, rowY + 6, 0xFFFFFFFF, false);

		int half = (PW - 30) / 2;
		int row2 = py + 64;
		if (button(graphics, mouseX, mouseY, click, px + 10, row2, half, 18, Lang.t("Reset"), false) && selected != null) {
			boolean on = selected.on;
			selected.reset();
			selected.on = on;
			RlxConfig.save();
		}
		if (button(graphics, mouseX, mouseY, click, px + 20 + half, row2, half, 18, "RLX Config", false)) {
			RlxConfig.save();
			this.minecraft.setScreen(new RlxMenuScreen(this.parent));
			return;
		}
		if (button(graphics, mouseX, mouseY, click, px + 10, py + 86, PW - 20, 18, Lang.t("Done"), true)) {
			this.onClose();
		}
	}

	@Override
	public void onClose() {
		RlxConfig.save();
		this.minecraft.setScreen(this.parent);
	}
}
