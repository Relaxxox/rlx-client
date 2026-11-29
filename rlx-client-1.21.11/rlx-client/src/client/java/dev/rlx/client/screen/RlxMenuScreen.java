package dev.rlx.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.rlx.client.RlxClient;
import dev.rlx.client.RlxConfig;
import dev.rlx.client.RlxFeature;
import dev.rlx.client.hud.RlxModule;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * RLX CONFIG: Vollbild-Menue mit Kategorien links und Modul-Karten rechts (lila/blau).
 * Linksklick = ein/aus, Rechtsklick = Taste belegen. Mausklicks werden per Maus-Status abgefragt.
 */
public class RlxMenuScreen extends Screen {
	private static final String[] CATEGORIES = {"Mods", "PvP", "Visuals", "Overlays", "Video", "Controls", "Client"};
	private static final String[] DESCRIPTIONS = {
			"Every RLX module in one place.",
			"Tools for fighting.",
			"How the world and your screen look.",
			"Information shown on your HUD.",
			"Performance and camera.",
			"Keybinds for RLX modules.",
			"Arrange your HUD and manage RLX."
	};

	private static final int TOP = 36;
	private static final int BOTTOM = 26;
	private static final int SIDE_W = 100;
	private static final int ROW_H = 24;
	private static final int CARD_W = 104;
	private static final int CARD_H = 76;
	private static final int GAP = 8;

	private static final int BLUE = 0xFF4F8CFF;
	private static final int PURPLE = RlxClient.ACCENT;
	private static final int BG_TOP = 0xFF1B1244;
	private static final int BG_BOTTOM = 0xFF0D1B3D;
	private static final int BAR = 0xFF140D33;
	private static final int SIDE = 0xFF110B2B;
	private static final int CARD_BG = 0xFF251C5A;
	private static final int CARD_HOVER = 0xFF33297A;
	private static final int MUTED = 0xFF9A9AC4;
	private static final int WHITE = 0xFFFFFFFF;

	private static int category = 0;

	private final Screen parent;
	private boolean prevLeft = true;
	private boolean prevRight = true;
	private KeyMapping bindTarget;
	private String bindName = "";

	/** Karte: Schalter (on != null), Aktion/Info (on == null), soon = noch nicht verfuegbar. */
	private record Card(String title, String sub, BooleanSupplier on, Runnable click, KeyMapping key, boolean soon) {
	}

	public RlxMenuScreen(Screen parent) {
		super(Component.literal("RLX CONFIG"));
		this.parent = parent;
	}

	private Card module(RlxModule m) {
		return new Card(m.label, "HUD element", () -> m.on, () -> m.on = !m.on, null, false);
	}

	private Card feature(RlxFeature f) {
		return new Card(f.label, f.modeText, () -> f.on, () -> f.on = !f.on, f.mapping, false);
	}

	private Card armorDurability() {
		return new Card("Armor Durability", "Points left", () -> RlxConfig.armorDurability,
				() -> RlxConfig.armorDurability = !RlxConfig.armorDurability, null, false);
	}

	private Card crosshair() {
		return new Card("Crosshair", "Purple overlay", () -> RlxConfig.customCrosshair,
				() -> RlxConfig.customCrosshair = !RlxConfig.customCrosshair, null, false);
	}

	private static Card soon(String title) {
		return new Card(title, "Coming soon", null, null, null, true);
	}

	private static Card info(String title, String sub) {
		return new Card(title, sub, null, null, null, false);
	}

	private List<Card> cards() {
		List<Card> l = new ArrayList<>();
		switch (category) {
			case 0 -> {
				l.add(module(RlxModule.FPS));
				l.add(module(RlxModule.CPS));
				l.add(module(RlxModule.PING));
				l.add(module(RlxModule.COORDS));
				l.add(module(RlxModule.ARMOR));
				l.add(armorDurability());
				l.add(feature(RlxFeature.FULLBRIGHT));
				l.add(feature(RlxFeature.ZOOM));
				l.add(crosshair());
				l.add(soon("Motion Blur"));
				l.add(soon("Freelook"));
			}
			case 1 -> {
				l.add(module(RlxModule.CPS));
				l.add(module(RlxModule.ARMOR));
				l.add(armorDurability());
				l.add(feature(RlxFeature.ZOOM));
				l.add(crosshair());
				l.add(info("Hitboxes", "Vanilla: F3 + B"));
				l.add(soon("Freelook"));
			}
			case 2 -> {
				l.add(feature(RlxFeature.FULLBRIGHT));
				l.add(crosshair());
				l.add(soon("Motion Blur"));
				l.add(info("Hitboxes", "Vanilla: F3 + B"));
			}
			case 3 -> {
				l.add(module(RlxModule.FPS));
				l.add(module(RlxModule.CPS));
				l.add(module(RlxModule.PING));
				l.add(module(RlxModule.COORDS));
				l.add(module(RlxModule.ARMOR));
			}
			case 4 -> {
				l.add(module(RlxModule.FPS));
				l.add(feature(RlxFeature.FULLBRIGHT));
				l.add(feature(RlxFeature.ZOOM));
				l.add(soon("Motion Blur"));
			}
			case 5 -> {
				l.add(new Card("RLX Menu", "Opens this menu", null, null, RlxClient.menuKey(), false));
				l.add(feature(RlxFeature.FULLBRIGHT));
				l.add(feature(RlxFeature.ZOOM));
			}
			default -> {
				l.add(new Card("Arrange HUD", "Move & resize", null, () -> this.minecraft.setScreen(new HudEditorScreen(this)), null, false));
				l.add(new Card("Reset HUD", "Positions & sizes", null, () -> {
					for (RlxModule m : RlxModule.values()) {
						m.reset();
					}
				}, null, false));
				l.add(new Card("HUD", "Master switch", () -> RlxConfig.masterHud, () -> RlxConfig.masterHud = !RlxConfig.masterHud, null, false));
				l.add(info("RLX Client", "Version 0.4"));
			}
		}
		return l;
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private int columns() {
		int space = this.width - SIDE_W - 24;
		return Math.max(1, (space + GAP) / (CARD_W + GAP));
	}

	private int cardX(int i) {
		return SIDE_W + 12 + (i % columns()) * (CARD_W + GAP);
	}

	private int cardY(int i) {
		return TOP + 12 + (i / columns()) * (CARD_H + GAP);
	}

	private static int mix(int a, int b, float t) {
		int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
		int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
		int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
		return 0xFF000000 | (r << 16) | (g << 8) | bl;
	}

	private void centered(GuiGraphics g, String text, int cx, int y, int color) {
		g.drawString(this.font, text, cx - this.font.width(text) / 2, y, color, false);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);

		boolean left = this.minecraft.mouseHandler.isLeftPressed();
		boolean right = this.minecraft.mouseHandler.isRightPressed();
		boolean clickL = left && !prevLeft;
		boolean clickR = right && !prevRight;
		prevLeft = left;
		prevRight = right;

		int w = this.width;
		int h = this.height;

		graphics.fillGradient(0, 0, w, h, BG_TOP, BG_BOTTOM);
		graphics.fill(0, 0, w, TOP, BAR);
		graphics.fill(0, TOP, w, TOP + 1, 0xFF3A2F80);
		graphics.fillGradient(0, TOP + 1, SIDE_W, h - BOTTOM, SIDE, 0xFF0A1530);
		graphics.fill(0, h - BOTTOM, w, h, BAR);
		int segs = 24;
		for (int i = 0; i < segs; i++) {
			graphics.fill(w * i / segs, 0, w * (i + 1) / segs, 2, mix(PURPLE, BLUE, i / (float) (segs - 1)));
		}

		// Kopf: oben links "RLX CONFIG", daneben Kategorie + Beschreibung
		graphics.drawString(this.font, "RLX", 12, 9, PURPLE, false);
		graphics.drawString(this.font, " CONFIG", 12 + this.font.width("RLX"), 9, BLUE, false);
		graphics.drawString(this.font, "RLX Client", 12, 21, MUTED, false);
		graphics.drawString(this.font, CATEGORIES[category], SIDE_W + 12, 9, WHITE, false);
		graphics.drawString(this.font, DESCRIPTIONS[category], SIDE_W + 12, 21, MUTED, false);

		// Kategorien
		for (int i = 0; i < CATEGORIES.length; i++) {
			int ry = TOP + 8 + i * ROW_H;
			boolean hover = inside(mouseX, mouseY, 0, ry, SIDE_W, ROW_H);
			if (i == category) {
				graphics.fill(0, ry, SIDE_W, ry + ROW_H, 0x504F8CFF);
				graphics.fill(0, ry, 2, ry + ROW_H, PURPLE);
			} else if (hover) {
				graphics.fill(0, ry, SIDE_W, ry + ROW_H, 0x20FFFFFF);
			}
			graphics.drawString(this.font, CATEGORIES[i], 14, ry + 8, i == category ? WHITE : MUTED, false);
			if (clickL && hover) {
				category = i;
				bindTarget = null;
			}
		}

		// Karten
		List<Card> cards = cards();
		for (int i = 0; i < cards.size(); i++) {
			Card c = cards.get(i);
			int cx = cardX(i);
			int cy = cardY(i);
			if (cy + CARD_H > h - BOTTOM) {
				continue;
			}
			boolean hover = inside(mouseX, mouseY, cx, cy, CARD_W, CARD_H);
			boolean on = c.on() != null && c.on().getAsBoolean();
			int mid = cx + CARD_W / 2;

			graphics.fill(cx, cy, cx + CARD_W, cy + CARD_H, hover && !c.soon() ? CARD_HOVER : CARD_BG);
			if (on) {
				graphics.fill(cx, cy, cx + CARD_W / 2, cy + 1, PURPLE);
				graphics.fill(cx + CARD_W / 2, cy, cx + CARD_W, cy + 1, BLUE);
			}

			// Icon-Kachel mit Anfangsbuchstabe
			int ix = mid - 10;
			graphics.fill(ix, cy + 8, ix + 20, cy + 28, c.soon() ? 0xFF3A3A58 : (on ? 0xFF5B47C9 : 0xFF3B2F85));
			centered(graphics, c.title().substring(0, 1), mid, cy + 14, c.soon() ? MUTED : WHITE);

			centered(graphics, c.title(), mid, cy + 33, c.soon() ? MUTED : WHITE);

			if (c.soon()) {
				centered(graphics, "Soon", mid, cy + 47, MUTED);
			} else if (c.on() != null) {
				int sx = mid - 13;
				int sy = cy + 46;
				graphics.fill(sx, sy, sx + 26, sy + 10, on ? PURPLE : 0xFF4A4A78);
				int knob = on ? sx + 17 : sx + 1;
				graphics.fill(knob, sy + 1, knob + 8, sy + 9, WHITE);
			} else if (c.click() != null) {
				centered(graphics, "Open", mid, cy + 47, BLUE);
			} else {
				centered(graphics, c.sub(), mid, cy + 47, MUTED);
			}

			if (c.key() != null) {
				String t = bindTarget == c.key() ? "Press a key ..." : "Key: " + keyName(c.key());
				centered(graphics, t, mid, cy + 62, bindTarget == c.key() ? PURPLE : MUTED);
			}

			if (hover && !c.soon()) {
				if (clickL && c.click() != null) {
					c.click().run();
					RlxConfig.save();
				}
				if (clickR && c.key() != null) {
					bindTarget = c.key();
					bindName = c.title();
				}
			}
		}

		// Unterleiste
		graphics.drawString(this.font, "RLX Client", 12, h - 17, MUTED, false);
		String hint = bindTarget != null
				? "Press a key for " + bindName + "  (ESC = remove)"
				: "Left-click: on / off   |   Right-click: set keybind";
		centered(graphics, hint, w / 2, h - 17, bindTarget != null ? PURPLE : MUTED);

		int bw = 110;
		int bx = w - bw - 8;
		int by = h - BOTTOM + 4;
		boolean bh = inside(mouseX, mouseY, bx, by, bw, 18);
		graphics.fillGradient(bx, by, bx + bw, by + 18, bh ? 0xFF9A80FF : PURPLE, bh ? 0xFF6FA2FF : BLUE);
		centered(graphics, "+ Arrange HUD", bx + bw / 2, by + 5, WHITE);
		if (clickL && bh) {
			this.minecraft.setScreen(new HudEditorScreen(this));
		}
	}

	private static String keyName(KeyMapping key) {
		return key.isUnbound() ? "none" : key.getTranslatedKeyMessage().getString();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (bindTarget != null) {
			int code = event.key();
			bindTarget.setKey(code == InputConstants.KEY_ESCAPE ? InputConstants.UNKNOWN : InputConstants.Type.KEYSYM.getOrCreate(code));
			KeyMapping.resetMapping();
			this.minecraft.options.save();
			bindTarget = null;
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		RlxConfig.save();
		this.minecraft.setScreen(this.parent);
	}
}
