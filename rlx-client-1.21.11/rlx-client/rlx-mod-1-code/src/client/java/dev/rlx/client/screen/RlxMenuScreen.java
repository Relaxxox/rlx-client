package dev.rlx.client.screen;

import dev.rlx.client.RlxClient;
import dev.rlx.client.Lang;
import dev.rlx.client.RlxConfig;
import dev.rlx.client.RlxFeature;
import dev.rlx.client.Theme;
import dev.rlx.client.hud.RlxModule;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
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
	private static final int SIDE_W = 0;
	private static final int ROW_H = 24;
	private static final int CARD_W = 104;
	private static final int CARD_H = 76;
	private static final int GAP = 8;

	private static final int WHITE = 0xFFFFFFFF;

	private static int category = 0;

	private final Screen parent;
	private boolean prevLeft = true;
	private String query = "";
	private boolean prevRight = true;

	/** Karte: Schalter (on != null), Aktion/Info (on == null), soon = noch nicht verfuegbar. */
	private record Card(String title, String sub, BooleanSupplier on, Runnable click, KeyMapping key, boolean soon, Runnable settings) {
	}

	public RlxMenuScreen(Screen parent) {
		super(Component.literal("RLX CONFIG"));
		this.parent = parent;
	}

	private Card module(RlxModule m) {
		return new Card(Lang.t(m.label), Lang.t("HUD element"), () -> m.on, () -> m.on = !m.on, null, false,
				() -> this.minecraft.setScreen(ModuleSettingsScreen.forModule(this, m)));
	}

	private Card feature(RlxFeature f) {
		return new Card(Lang.t(f.label), Lang.t(f.modeText()), () -> f.enabled, () -> {
			f.enabled = !f.enabled;
			f.on = false;
		}, f.mapping, false,
				() -> this.minecraft.setScreen(ModuleSettingsScreen.forFeature(this, f)));
	}

	private Card armorDurability() {
		return new Card(Lang.t("Armor Durability"), Lang.t("Points left"), () -> RlxConfig.armorDurability,
				() -> RlxConfig.armorDurability = !RlxConfig.armorDurability, null, false,
				() -> this.minecraft.setScreen(ModuleSettingsScreen.forModule(this, RlxModule.ARMOR)));
	}

	private Card crosshair() {
		return new Card(Lang.t("Crosshair"), Lang.t("Purple overlay"), () -> RlxConfig.customCrosshair,
				() -> RlxConfig.customCrosshair = !RlxConfig.customCrosshair, null, false,
				() -> this.minecraft.setScreen(ModuleSettingsScreen.forCrosshair(this)));
	}

	private Card brightness() {
		return new Card(Lang.t("Brightness"), "1 - 10", () -> RlxConfig.brightnessOn, () -> RlxConfig.brightnessOn = !RlxConfig.brightnessOn, null, false,
				() -> this.minecraft.setScreen(ModuleSettingsScreen.forBrightness(this)));
	}

	private Card saturation() {
		return new Card(Lang.t("Saturation"), Lang.t("Coming soon"), null, null, null, true,
				() -> this.minecraft.setScreen(ModuleSettingsScreen.forSaturation(this)));
	}

	private Card hitColor() {
		return new Card(Lang.t("Hit Color"), Lang.t("Tint on hit"), () -> RlxConfig.hitFlash, () -> RlxConfig.hitFlash = !RlxConfig.hitFlash, null, false,
				() -> this.minecraft.setScreen(ModuleSettingsScreen.forHitColor(this)));
	}

	private static Card soon(String title) {
		return new Card(title, Lang.t("Coming soon"), null, null, null, true, null);
	}

	private static Card info(String title, String sub) {
		return new Card(title, sub, null, null, null, false, null);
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
				l.add(module(RlxModule.KEYS));
				l.add(module(RlxModule.COMBO));
				l.add(module(RlxModule.POTIONS));
				l.add(module(RlxModule.INVENTORY));
				l.add(hitColor());
				l.add(armorDurability());
				l.add(feature(RlxFeature.FULLBRIGHT));
				l.add(feature(RlxFeature.ZOOM));
				l.add(crosshair());
				l.add(soon(Lang.t("Motion Blur")));
				l.add(brightness());
				l.add(saturation());
				l.add(feature(RlxFeature.FREELOOK));
			}
			case 1 -> {
				l.add(module(RlxModule.CPS));
				l.add(module(RlxModule.ARMOR));
				l.add(armorDurability());
				l.add(feature(RlxFeature.ZOOM));
				l.add(module(RlxModule.COMBO));
				l.add(hitColor());
				l.add(crosshair());
				l.add(info(Lang.t("Hitboxes"), "Vanilla: F3 + B"));
				l.add(feature(RlxFeature.FREELOOK));
			}
			case 2 -> {
				l.add(feature(RlxFeature.FULLBRIGHT));
				l.add(brightness());
				l.add(saturation());
				l.add(crosshair());
				l.add(soon(Lang.t("Motion Blur")));
				l.add(info(Lang.t("Hitboxes"), "Vanilla: F3 + B"));
			}
			case 3 -> {
				l.add(module(RlxModule.FPS));
				l.add(module(RlxModule.CPS));
				l.add(module(RlxModule.PING));
				l.add(module(RlxModule.COORDS));
				l.add(module(RlxModule.ARMOR));
				l.add(module(RlxModule.KEYS));
				l.add(module(RlxModule.POTIONS));
				l.add(module(RlxModule.INVENTORY));
			}
			case 4 -> {
				l.add(module(RlxModule.FPS));
				l.add(feature(RlxFeature.FULLBRIGHT));
				l.add(feature(RlxFeature.ZOOM));
				l.add(soon(Lang.t("Motion Blur")));
			}
			case 5 -> {
				l.add(new Card(Lang.t("RLX Menu"), Lang.t("Opens this menu"), null, null, RlxClient.menuKey(), false,
						() -> this.minecraft.setScreen(ModuleSettingsScreen.forKey(this, Lang.t("RLX Menu"), RlxClient.menuKey()))));
				l.add(feature(RlxFeature.FULLBRIGHT));
				l.add(feature(RlxFeature.ZOOM));
				l.add(feature(RlxFeature.FREELOOK));
			}
			default -> {
				l.add(new Card("Arrange HUD", "Move & resize", null, () -> this.minecraft.setScreen(new HudEditorScreen(this)), null, false, null));
				l.add(new Card(Lang.t("Reset HUD"), Lang.t("Positions & sizes"), null, () -> {
					for (RlxModule m : RlxModule.values()) {
						m.reset();
					}
				}, null, false, null));
				l.add(new Card("HUD", Lang.t("Master switch"), () -> RlxConfig.masterHud, () -> RlxConfig.masterHud = !RlxConfig.masterHud, null, false, null));
				l.add(info("RLX Client", "Version 0.7"));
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

		boolean left = dev.rlx.client.hud.Mouse.left();
		boolean right = dev.rlx.client.hud.Mouse.right();
		boolean clickL = left && !prevLeft;
		boolean clickR = right && !prevRight;
		prevLeft = left;
		prevRight = right;

		int w = this.width;
		int h = this.height;

		graphics.fillGradient(0, 0, w, h, Theme.bgTop(), Theme.bgBottom());
		Theme.xmasOverlay(graphics, 0, 0, w, h);
		graphics.fill(0, 0, w, TOP, Theme.bar());
		graphics.fill(0, TOP, w, TOP + 1, Theme.line());
		graphics.fill(0, h - BOTTOM, w, h, Theme.bar());
		int segs = 24;
		for (int i = 0; i < segs; i++) {
			graphics.fill(w * i / segs, 0, w * (i + 1) / segs, 2, mix(Theme.accent(), Theme.second(), i / (float) (segs - 1)));
		}

		// Kopf: oben links "RLX CONFIG", daneben Kategorie + Beschreibung
		graphics.drawString(this.font, "RLX", 12, 9, Theme.accent(), false);
		graphics.drawString(this.font, " CONFIG", 12 + this.font.width("RLX"), 9, Theme.second(), false);
		graphics.drawString(this.font, "RLX Client", 12, 21, Theme.muted(), false);

		// Karten
		List<Card> cards = new ArrayList<>();
		for (Card c0 : cards()) {
			if (query.isEmpty() || c0.title().toLowerCase().contains(query)) {
				cards.add(c0);
			}
		}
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

			graphics.fill(cx, cy, cx + CARD_W, cy + CARD_H, hover && !c.soon() ? Theme.cardHover() : Theme.card());
			if (on) {
				graphics.fill(cx, cy, cx + CARD_W / 2, cy + 1, Theme.accent());
				graphics.fill(cx + CARD_W / 2, cy, cx + CARD_W, cy + 1, Theme.second());
			}

			// Icon-Kachel mit Anfangsbuchstabe
			int ix = mid - 10;
			graphics.fill(ix, cy + 8, ix + 20, cy + 28, c.soon() ? 0xFF3A3A58 : (on ? Theme.accent() : Theme.cardHover()));
			centered(graphics, c.title().substring(0, 1), mid, cy + 14, c.soon() ? Theme.muted() : WHITE);

			centered(graphics, c.title(), mid, cy + 33, c.soon() ? Theme.muted() : WHITE);

			if (c.soon()) {
				centered(graphics, Lang.t("Soon"), mid, cy + 47, Theme.muted());
			} else if (c.on() != null) {
				int sx = mid - 13;
				int sy = cy + 46;
				graphics.fill(sx, sy, sx + 26, sy + 10, on ? Theme.accent() : 0xFF4A4A78);
				int knob = on ? sx + 17 : sx + 1;
				graphics.fill(knob, sy + 1, knob + 8, sy + 9, WHITE);
			} else if (c.click() != null) {
				centered(graphics, Lang.t("Open"), mid, cy + 47, Theme.second());
			} else {
				centered(graphics, c.sub(), mid, cy + 47, Theme.muted());
			}

			if (c.key() != null) {
				centered(graphics, Lang.t("Key: ") + keyName(c.key()), mid, cy + 62, Theme.muted());
			}

			if (hover) {
				if (clickL && !c.soon() && c.click() != null) {
					c.click().run();
					RlxConfig.save();
				}
				if (clickR && c.settings() != null) {
					c.settings().run();
					return;
				}
			}
		}

		// Suchleiste oben rechts
		int sw = 170;
		int sx = w - sw - 10;
		graphics.fill(sx, 9, sx + sw, 27, Theme.card());
		graphics.fill(sx, 26, sx + sw, 27, query.isEmpty() ? 0xFF4A4A78 : Theme.accent());
		if (query.isEmpty()) {
			graphics.drawString(this.font, Lang.t("Search modules ..."), sx + 6, 14, Theme.muted(), false);
		} else {
			boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
			graphics.drawString(this.font, query + (blink ? "_" : ""), sx + 6, 14, WHITE, false);
		}

		// Settings-Knopf links neben der Suche
		int stx = sx - 78;
		boolean sth = inside(mouseX, mouseY, stx, 9, 70, 18);
		graphics.fillGradient(stx, 9, stx + 70, 27, sth ? Theme.mix(Theme.accent(), 0xFFFFFF, 0.2f) | 0xFF000000 : Theme.accent(), Theme.second());
		centered(graphics, Lang.t("Settings"), stx + 35, 14, WHITE);
		if (clickL && sth) {
			this.minecraft.setScreen(ModuleSettingsScreen.forSettings(this));
			return;
		}

		// Styles-Knopf
		int sty = stx - 78;
		boolean syh = inside(mouseX, mouseY, sty, 9, 70, 18);
		graphics.fillGradient(sty, 9, sty + 70, 27, syh ? Theme.mix(Theme.accent(), 0xFFFFFF, 0.2f) | 0xFF000000 : Theme.accent(), Theme.second());
		centered(graphics, Lang.t("Styles"), sty + 35, 14, WHITE);
		if (clickL && syh) {
			this.minecraft.setScreen(new StylesScreen(this));
			return;
		}

		// Unterleiste
		graphics.drawString(this.font, "RLX Client", 12, h - 17, Theme.muted(), false);
	}

	private static String keyName(KeyMapping key) {
		return key.isUnbound() ? Lang.t("none") : key.getTranslatedKeyMessage().getString();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == GLFW.GLFW_KEY_BACKSPACE) {
			if (!query.isEmpty()) {
				query = query.substring(0, query.length() - 1);
			}
			return true;
		}
		if (key == GLFW.GLFW_KEY_ESCAPE && !query.isEmpty()) {
			query = "";
			return true;
		}
		if (query.length() < 24) {
			if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
				query += (char) (key + 32);
				return true;
			}
			if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
				query += (char) key;
				return true;
			}
			if (key == GLFW.GLFW_KEY_SPACE && !query.isEmpty()) {
				query += " ";
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		RlxConfig.save();
		this.minecraft.setScreen(this.parent);
	}
}
