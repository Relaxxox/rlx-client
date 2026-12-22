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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
	private boolean searchFocus = false;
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

	private Card dropProtection() {
		return new Card(Lang.t("Drop Protection"), Lang.t("Right click: items"), () -> RlxConfig.dropOn, () -> RlxConfig.dropOn = !RlxConfig.dropOn, null, false,
				() -> this.minecraft.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.DROP)));
	}

	private Card itemScale() {
		return new Card(Lang.t("Item Scale"), Lang.t("Right click: items"), () -> RlxConfig.scaleOn, () -> RlxConfig.scaleOn = !RlxConfig.scaleOn, null, false,
				() -> this.minecraft.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.SCALE)));
	}

	private Card itemCounter() {
		return new Card(Lang.t("Item Counter"), Lang.t("Right click: items"), () -> RlxConfig.counterOn, () -> RlxConfig.counterOn = !RlxConfig.counterOn, null, false,
				() -> this.minecraft.setScreen(ModuleSettingsScreen.forCounter(this)));
	}

	private Card clips() {
		return new Card(Lang.t("Clips"), Lang.t("Right click: key"), () -> RlxConfig.clipsOn, () -> RlxConfig.clipsOn = !RlxConfig.clipsOn, null, false,
				() -> this.minecraft.setScreen(ModuleSettingsScreen.forClips(this)));
	}

	private Card particles() {
		return new Card(Lang.t("Particles"), Lang.t("Right click: particles"), () -> RlxConfig.particlesOn, () -> RlxConfig.particlesOn = !RlxConfig.particlesOn, null, false,
				() -> this.minecraft.setScreen(new ParticlePickerScreen(this)));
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
				l.add(brightness());
				l.add(feature(RlxFeature.FREELOOK));
				l.add(dropProtection());
				l.add(itemScale());
				l.add(itemCounter());
				l.add(particles());
				l.add(clips());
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
				l.add(dropProtection());
				l.add(particles());
				l.add(clips());
			}
			case 2 -> {
				l.add(feature(RlxFeature.FULLBRIGHT));
				l.add(brightness());
				l.add(crosshair());
				l.add(particles());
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
				l.add(info("RLX Client", "Version 0.8"));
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

	private static Item iconFor(String title) {
		String[][] map = {
				{"FPS", "clock"}, {"CPS", "iron_sword"}, {"Ping", "redstone"}, {"Coordinates", "compass"},
				{"Armor HUD", "diamond_chestplate"}, {"Keystrokes", "oak_sign"}, {"Combo Counter", "diamond_sword"},
				{"Potion Timer", "potion"}, {"Inventory HUD", "chest"}, {"Hit Color", "red_dye"},
				{"Armor Durability", "anvil"}, {"Fullbright", "glowstone"}, {"Zoom", "spyglass"},
				{"Crosshair", "arrow"}, {"Brightness", "lantern"}, {"Freelook", "ender_eye"},
				{"Hitboxes", "armor_stand"}, {"RLX Menu", "nether_star"}, {"Arrange HUD", "item_frame"},
				{"Reset HUD", "barrier"}, {"HUD", "painting"}, {"RLX Client", "book"}
		};
		for (String[] e : map) {
			if (title.equals(e[0]) || title.equals(Lang.t(e[0]))) {
				return switch (e[1]) {
					case "clock" -> Items.CLOCK;
					case "iron_sword" -> Items.IRON_SWORD;
					case "oak_sign" -> Items.OAK_SIGN;
					case "redstone" -> Items.REDSTONE;
					case "compass" -> Items.COMPASS;
					case "diamond_chestplate" -> Items.DIAMOND_CHESTPLATE;
					case "lever" -> Items.LEVER;
					case "diamond_sword" -> Items.DIAMOND_SWORD;
					case "potion" -> Items.POTION;
					case "chest" -> Items.CHEST;
					case "red_dye" -> Items.RED_DYE;
					case "anvil" -> Items.ANVIL;
					case "glowstone" -> Items.GLOWSTONE;
					case "spyglass" -> Items.SPYGLASS;
					case "arrow" -> Items.ARROW;
					case "lantern" -> Items.LANTERN;
					case "ender_eye" -> Items.ENDER_EYE;
					case "armor_stand" -> Items.ARMOR_STAND;
					case "nether_star" -> Items.NETHER_STAR;
					case "item_frame" -> Items.ITEM_FRAME;
					case "barrier" -> Items.BARRIER;
					case "painting" -> Items.PAINTING;
					default -> Items.BOOK;
				};
			}
		}
		return Items.PAPER;
	}

	private static boolean is(String t, String en) {
		return t.equals(en) || t.equals(Lang.t(en));
	}

	private static void rect(GuiGraphics g, int x, int y, int w, int h, int c) {
		g.fill(x, y, x + w, y + h, c);
	}

	private void badge(GuiGraphics g, int mid, int cy, String tag) {
		g.fill(mid - 14, cy + 9, mid + 14, cy + 25, 0xFF0A0A18);
		g.fillGradient(mid - 13, cy + 10, mid + 13, cy + 24, Theme.accent(), Theme.second());
		centered(g, tag, mid, cy + 13, WHITE);
	}

	/** Eigene gezeichnete Symbole (statt Items). Gibt false zurueck, wenn es keins gibt. */
	private boolean icon(GuiGraphics g, String t, int mid, int cy) {
		int x = mid - 12;
		int y = cy + 5;
		int a = Theme.accent();
		int b = Theme.second();
		int white = 0xFFFFFFFF;
		if (is(t, "Coordinates")) {
			badge(g, mid, cy, "XYZ");
		} else if (is(t, "RLX Menu") || is(t, "RLX Client")) {
			badge(g, mid, cy, "RLX");
		} else if (is(t, "Drop Protection")) {
			rect(g, x + 8, y + 2, 8, 2, white);
			rect(g, x + 7, y + 4, 2, 7, white);
			rect(g, x + 15, y + 4, 2, 7, white);
			rect(g, x + 4, y + 11, 16, 12, 0xFFFFC94D);
			rect(g, x + 4, y + 11, 16, 2, 0xFFFFE9A0);
			rect(g, x + 11, y + 15, 2, 5, 0xFF0A0A18);
		} else if (is(t, "Item Scale")) {
			rect(g, x + 1, y + 14, 8, 8, a);
			rect(g, x + 10, y + 2, 13, 20, b);
			rect(g, x + 10, y + 2, 13, 2, white);
			rect(g, x + 2, y + 4, 6, 1, white);
			rect(g, x + 6, y + 2, 1, 5, white);
		} else if (is(t, "Armor HUD")) {
			for (int r = 0; r < 18; r++) {
				int w = r < 10 ? 20 : Math.max(2, 20 - (r - 9) * 3);
				rect(g, x + (24 - w) / 2, y + 3 + r, w, 1, r < 2 ? white : a);
				if (w > 8) {
					rect(g, x + (24 - (w - 6)) / 2, y + 3 + r, w - 6, 1, r < 2 ? white : b);
				}
			}
		} else if (is(t, "Potion Timer")) {
			rect(g, x + 8, y, 8, 2, 0xFFFFFFFF);
			rect(g, x + 9, y + 2, 6, 6, 0xFFCFE6FF);
			for (int r = 0; r < 14; r++) {
				int w = Math.min(20, 8 + r * 2);
				rect(g, x + (24 - w) / 2, y + 8 + r, w, 1, r < 3 ? 0xFFCFE6FF : 0xFF4F9CFF);
			}
			rect(g, x + 8, y + 15, 2, 2, white);
		} else if (is(t, "Inventory HUD")) {
			for (int i = 0; i < 3; i++) {
				for (int j = 0; j < 3; j++) {
					rect(g, x + 1 + i * 8, y + 1 + j * 8, 7, 7, 0xFF0A0A18);
					rect(g, x + 2 + i * 8, y + 2 + j * 8, 5, 5, (i + j) % 2 == 0 ? a : b);
				}
			}
		} else if (is(t, "Hit Color")) {
			for (int i = 3; i < 10; i++) {
				rect(g, x + 12 + i, y + 12 + i, 2, 2, 0xFFFF4D4D);
				rect(g, x + 10 - i, y + 12 + i, 2, 2, 0xFFFF4D4D);
				rect(g, x + 12 + i, y + 10 - i, 2, 2, 0xFFFF4D4D);
				rect(g, x + 10 - i, y + 10 - i, 2, 2, 0xFFFF4D4D);
			}
		} else if (is(t, "Armor Durability")) {
			rect(g, x, y + 8, 24, 9, 0xFF0A0A18);
			rect(g, x + 1, y + 9, 13, 7, 0xFF2BFF4A);
			rect(g, x + 14, y + 9, 5, 7, 0xFFFFD34D);
			rect(g, x + 19, y + 9, 4, 7, 0xFFFF5050);
			for (int i = 0; i < 4; i++) {
				rect(g, x + 3 + i * 6, y + 19, 1, 3, Theme.muted());
			}
		} else if (is(t, "Fullbright")) {
			int sun = 0xFFFFD34D;
			rect(g, x + 8, y + 8, 8, 8, sun);
			rect(g, x + 11, y + 1, 2, 5, sun);
			rect(g, x + 11, y + 18, 2, 5, sun);
			rect(g, x + 1, y + 11, 5, 2, sun);
			rect(g, x + 18, y + 11, 5, 2, sun);
			rect(g, x + 3, y + 3, 3, 3, sun);
			rect(g, x + 18, y + 3, 3, 3, sun);
			rect(g, x + 3, y + 18, 3, 3, sun);
			rect(g, x + 18, y + 18, 3, 3, sun);
		} else if (is(t, "Zoom")) {
			rect(g, x + 4, y + 2, 10, 2, white);
			rect(g, x + 4, y + 14, 10, 2, white);
			rect(g, x + 2, y + 4, 2, 10, white);
			rect(g, x + 14, y + 4, 2, 10, white);
			rect(g, x + 4, y + 4, 10, 10, 0x663FA8FF);
			for (int i = 0; i < 7; i++) {
				rect(g, x + 15 + i, y + 15 + i, 3, 3, 0xFFB57A3A);
			}
		} else if (is(t, "Crosshair")) {
			rect(g, x + 11, y + 2, 2, 7, white);
			rect(g, x + 11, y + 15, 2, 7, white);
			rect(g, x + 2, y + 11, 7, 2, white);
			rect(g, x + 15, y + 11, 7, 2, white);
			rect(g, x + 11, y + 11, 2, 2, a);
		} else if (is(t, "Brightness")) {
			int[] ws = {8, 12, 14, 16, 16, 14, 12, 10};
			for (int i = 0; i < ws.length; i++) {
				rect(g, x + (24 - ws[i]) / 2, y + 3 + i, ws[i], 1, 0xFFFFE27A);
			}
			rect(g, x + 8, y + 12, 8, 2, 0xFFB0B0C0);
			rect(g, x + 9, y + 14, 6, 2, 0xFF8080A0);
			rect(g, x + 10, y + 16, 4, 2, 0xFF8080A0);
		} else if (is(t, "Freelook")) {
			int[] ws = {6, 12, 18, 22, 24, 24, 22, 18, 12, 6};
			for (int i = 0; i < ws.length; i++) {
				rect(g, x + (24 - ws[i]) / 2, y + 7 + i, ws[i], 1, white);
			}
			rect(g, x + 9, y + 9, 6, 6, a);
			rect(g, x + 11, y + 11, 2, 2, 0xFF0A0A18);
		} else if (is(t, "Hitboxes")) {
			rect(g, x + 7, y + 2, 13, 1, b);
			rect(g, x + 7, y + 14, 13, 1, b);
			rect(g, x + 7, y + 2, 1, 13, b);
			rect(g, x + 19, y + 2, 1, 13, b);
			rect(g, x + 3, y + 8, 13, 1, a);
			rect(g, x + 3, y + 20, 13, 1, a);
			rect(g, x + 3, y + 8, 1, 13, a);
			rect(g, x + 15, y + 8, 1, 13, a);
			for (int k = 0; k <= 6; k++) {
				rect(g, x + 3 + k * 4 / 6, y + 8 - k, 1, 1, white);
				rect(g, x + 15 + k * 4 / 6, y + 8 - k, 1, 1, white);
				rect(g, x + 15 + k * 4 / 6, y + 20 - k, 1, 1, white);
			}
		} else if (is(t, "Arrange HUD")) {
			rect(g, x + 11, y + 3, 2, 18, white);
			rect(g, x + 3, y + 11, 18, 2, white);
			rect(g, x + 9, y + 1, 6, 3, a);
			rect(g, x + 9, y + 20, 6, 3, a);
			rect(g, x + 1, y + 9, 3, 6, a);
			rect(g, x + 20, y + 9, 3, 6, a);
		} else if (is(t, "Reset HUD")) {
			rect(g, x + 7, y + 6, 6, 2, white);
			rect(g, x + 7, y + 18, 10, 2, white);
			rect(g, x + 5, y + 8, 2, 10, white);
			rect(g, x + 17, y + 13, 2, 5, white);
			rect(g, x + 14, y + 5, 5, 2, 0xFFFF6A4D);
			rect(g, x + 17, y + 5, 2, 5, 0xFFFF6A4D);
		} else if (is(t, "HUD")) {
			rect(g, x + 1, y + 3, 22, 18, 0xFF0A0A18);
			g.fillGradient(x + 2, y + 4, x + 22, y + 8, a, b);
			rect(g, x + 4, y + 11, 10, 2, b);
			rect(g, x + 4, y + 15, 16, 2, a);
		} else {
			return false;
		}
		return true;
	}

	private void button(GuiGraphics g, int x, int y, int bw, int bh, String label, boolean hover, boolean filled) {
		if (filled) {
			g.fillGradient(x, y, x + bw, y + bh, hover ? Theme.mix(Theme.accent(), 0xFFFFFF, 0.2f) | 0xFF000000 : Theme.accent(), Theme.second());
		} else {
			g.fill(x, y, x + bw, y + bh, hover ? Theme.cardHover() : Theme.card());
		}
		g.drawString(this.font, label, x + (bw - this.font.width(label)) / 2, y + (bh - 8) / 2, WHITE, false);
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

		Theme.designTint(graphics, 0, 0, w, h, 0.35f);
		Theme.xmasOverlay(graphics, 0, 0, w, h);

		List<Card> cards = new ArrayList<>();
		for (Card c0 : cards()) {
			if (query.isEmpty() || c0.title().toLowerCase().contains(query)) {
				cards.add(c0);
			}
		}

		final int pw = 520;
		final int pad = 14;
		final int gap = 8;
		final int cols = 4;
		int cardW = (pw - 2 * pad - (cols - 1) * gap) / cols;
		int cardH = 60;
		int rows = Math.max(1, (cards.size() + cols - 1) / cols);
		int ph = 66 + rows * (cardH + gap) + 30;
		float s = Math.min(1f, Math.min((w - 12f) / pw, (h - 12f) / ph));
		int ox = Math.round((w - pw * s) / 2f);
		int oy = Math.round((h - ph * s) / 2f);
		int mx = Math.round((mouseX - ox) / s);
		int my = Math.round((mouseY - oy) / s);

		Runnable pending = null;

		graphics.pose().pushMatrix();
		graphics.pose().translate(ox, oy);
		graphics.pose().scale(s, s);

		// Panel
		graphics.fillGradient(0, 0, pw, ph, Theme.bgTop(), Theme.bgBottom());
		Theme.designTint(graphics, 0, 0, pw, ph);
		Theme.designOverlay(graphics, 0, 0, pw, ph);
		graphics.fill(0, 0, pw, 1, Theme.line());
		graphics.fill(0, ph - 1, pw, ph, Theme.line());
		graphics.fill(0, 0, 1, ph, Theme.line());
		graphics.fill(pw - 1, 0, pw, ph, Theme.line());
		int segs = 26;
		for (int i = 0; i < segs; i++) {
			graphics.fill(pw * i / segs, 0, pw * (i + 1) / segs, 2, mix(Theme.accent(), Theme.second(), i / (float) (segs - 1)));
		}

		// Titel (gross, in der Mitte)
		int tw = this.font.width("RLX CONFIG");
		graphics.pose().pushMatrix();
		graphics.pose().translate(pw / 2f - tw * 1.8f / 2f, 9);
		graphics.pose().scale(1.8f, 1.8f);
		graphics.drawString(this.font, "RLX", 0, 0, Theme.accent(), false);
		graphics.drawString(this.font, " CONFIG", this.font.width("RLX"), 0, Theme.second(), false);
		graphics.pose().popMatrix();
		centered(graphics, "RLX Client", pw / 2, 27, Theme.muted());

		// Oben rechts: Styles + Settings
		int bw = 58;
		int bx2 = pw - pad - bw;
		int bx1 = bx2 - bw - 6;
		boolean hs = inside(mx, my, bx2, 8, bw, 16);
		boolean hy = inside(mx, my, bx1, 8, bw, 16);
		button(graphics, bx2, 8, bw, 16, Lang.t("Settings"), hs, true);
		button(graphics, bx1, 8, bw, 16, Lang.t("Styles"), hy, true);
		if (clickL && hs) {
			pending = () -> this.minecraft.setScreen(ModuleSettingsScreen.forSettings(this));
		} else if (clickL && hy) {
			pending = () -> this.minecraft.setScreen(new StylesScreen(this));
		}
		graphics.drawString(this.font, "v0.9", pad, 12, Theme.muted(), false);

		// Suche
		int sy = 40;
		boolean hoverSearch = inside(mx, my, pad, sy, pw - 2 * pad, 18);
		if (clickL) {
			searchFocus = hoverSearch;
		}
		graphics.fill(pad, sy, pw - pad, sy + 18, hoverSearch && !searchFocus ? Theme.cardHover() : Theme.card());
		graphics.fill(pad, sy + 17, pw - pad, sy + 18, searchFocus || !query.isEmpty() ? Theme.accent() : 0xFF4A4A78);
		boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
		if (query.isEmpty() && !searchFocus) {
			centered(graphics, Lang.t("Search modules ..."), pw / 2, sy + 5, Theme.muted());
		} else {
			centered(graphics, query + (searchFocus && blink ? "_" : ""), pw / 2, sy + 5, WHITE);
		}

		// Karten
		for (int i = 0; i < cards.size(); i++) {
			Card c = cards.get(i);
			int cx = pad + (i % cols) * (cardW + gap);
			int cy = 66 + (i / cols) * (cardH + gap);
			boolean hover = inside(mx, my, cx, cy, cardW, cardH);
			boolean on = c.on() != null && c.on().getAsBoolean();
			int mid = cx + cardW / 2;

			graphics.fill(cx, cy, cx + cardW, cy + cardH, hover && !c.soon() ? Theme.cardHover() : Theme.card());
			if (on) {
				graphics.fillGradient(cx, cy + cardH - 2, cx + cardW, cy + cardH, Theme.accent(), Theme.second());
			}

			// Symbol: eigene Zeichen fuer Ping und FPS, sonst ein Item
			if (c.title().equals(Lang.t("Ping"))) {
				int bx = mid - 12;
				int by = cy + 5 + 24;
				for (int b = 0; b < 5; b++) {
					int bh2 = 6 + b * 4;
					int bxx = bx + b * 5;
					graphics.fill(bxx + 1, by - bh2 + 1, bxx + 5, by + 1, 0xFF00701A);
					graphics.fill(bxx, by - bh2, bxx + 4, by, 0xFF2BFF4A);
				}
			} else if (c.title().equals(Lang.t("FPS")) || c.title().equals(Lang.t("CPS")) || c.title().equals(Lang.t("Combo Counter"))) {
				String tag = c.title().equals(Lang.t("Combo Counter")) ? "x5" : c.title().equals(Lang.t("CPS")) ? "CPS" : "FPS";
				graphics.fill(mid - 14, cy + 9, mid + 14, cy + 25, 0xFF0A0A18);
				graphics.fillGradient(mid - 13, cy + 10, mid + 13, cy + 24, Theme.accent(), Theme.second());
				centered(graphics, tag, mid, cy + 13, WHITE);
			} else if (c.title().equals(Lang.t("Item Counter"))) {
				graphics.fill(mid - 10, cy + 7, mid + 10, cy + 27, 0xFF0A0A18);
				graphics.fillGradient(mid - 9, cy + 8, mid + 9, cy + 26, Theme.accent(), Theme.second());
				graphics.pose().pushMatrix();
				graphics.pose().translate(mid - 3, cy + 12);
				graphics.pose().scale(1.5f, 1.5f);
				graphics.drawString(this.font, "5", 0, 0, WHITE, false);
				graphics.pose().popMatrix();
			} else if (c.title().equals(Lang.t("Clips"))) {
				graphics.fill(mid - 12, cy + 6, mid + 12, cy + 28, 0xFF0A0A18);
				int[][] corners = {{-10, -9}, {6, -9}, {-10, 7}, {6, 7}};
				for (int[] k : corners) {
					int ax = mid + k[0];
					int ay = cy + 17 + k[1];
					graphics.fill(ax, ay, ax + 4, ay + 1, WHITE);
					graphics.fill(ax + (k[0] < 0 ? 0 : 3), ay, ax + (k[0] < 0 ? 1 : 4), ay + 4, WHITE);
				}
				for (int dy = -5; dy <= 5; dy++) {
					int half = (int) Math.round(Math.sqrt(30 - dy * dy));
					graphics.fill(mid - half, cy + 17 + dy, mid + half + 1, cy + 18 + dy, 0xFFFF3B3B);
				}
				graphics.fill(mid - 2, cy + 14, mid, cy + 16, 0xFFFFB0B0);
			} else if (c.title().equals(Lang.t("Particles"))) {
				graphics.fill(mid - 12, cy + 6, mid + 12, cy + 28, 0xFF0A0A18);
				int px0 = mid - 2;
				int py0 = cy + 15;
				graphics.fill(px0 - 4, py0, px0 + 5, py0 + 1, Theme.accent());
				graphics.fill(px0, py0 - 4, px0 + 1, py0 + 5, Theme.accent());
				graphics.fill(px0 - 1, py0 - 1, px0 + 2, py0 + 2, WHITE);
				graphics.fill(mid - 10, cy + 9, mid - 8, cy + 11, Theme.second());
				graphics.fill(mid + 6, cy + 10, mid + 9, cy + 13, WHITE);
				graphics.fill(mid + 7, cy + 21, mid + 9, cy + 23, Theme.accent());
				graphics.fill(mid - 9, cy + 22, mid - 6, cy + 25, Theme.second());
				graphics.fill(mid + 1, cy + 24, mid + 2, cy + 25, WHITE);
				graphics.fill(mid - 5, cy + 9, mid - 4, cy + 10, WHITE);
			} else if (c.title().equals(Lang.t("Keystrokes"))) {
				String[] keys = {"W", "A", "S", "D"};
				int[][] pos = {{9, 0}, {0, 12}, {9, 12}, {18, 12}};
				int kx = mid - 13;
				int ky = cy + 5;
				for (int k = 0; k < 4; k++) {
					int px2 = kx + pos[k][0];
					int py2 = ky + pos[k][1];
					graphics.fill(px2, py2, px2 + 8, py2 + 11, 0xFF0A0A18);
					graphics.fillGradient(px2 + 1, py2 + 1, px2 + 7, py2 + 10, Theme.accent(), Theme.second());
					graphics.drawString(this.font, keys[k], px2 + 2, py2 + 2, WHITE, false);
				}
			} else if (!icon(graphics, c.title(), mid, cy)) {
				graphics.pose().pushMatrix();
				graphics.pose().translate(mid - 12, cy + 5);
				graphics.pose().scale(1.5f, 1.5f);
				graphics.renderItem(new ItemStack(iconFor(c.title())), 0, 0);
				graphics.pose().popMatrix();
			}

			centered(graphics, c.title(), mid, cy + 33, c.soon() ? Theme.muted() : WHITE);

			if (c.soon()) {
				centered(graphics, Lang.t("Soon"), mid, cy + 46, Theme.muted());
			} else if (c.on() != null) {
				int sx = mid - 13;
				int sw2 = cy + 46;
				graphics.fill(sx, sw2, sx + 26, sw2 + 10, on ? Theme.accent() : 0xFF4A4A78);
				int knob = on ? sx + 17 : sx + 1;
				graphics.fill(knob, sw2 + 1, knob + 8, sw2 + 9, WHITE);
			} else if (c.click() != null) {
				centered(graphics, Lang.t("Open"), mid, cy + 46, Theme.second());
			} else {
				centered(graphics, c.sub(), mid, cy + 46, Theme.muted());
			}

			if (c.key() != null && !c.key().isUnbound()) {
				graphics.drawString(this.font, keyName(c.key()), cx + 4, cy + 4, Theme.muted(), false);
			}

			if (hover) {
				if (clickL && !c.soon() && c.click() != null) {
					c.click().run();
					RlxConfig.save();
				}
				if (clickR && c.settings() != null) {
					Runnable st = c.settings();
					pending = st;
				}
			}
		}

		// Unterleiste: HUD anordnen | Design | Mod aktiv
		int fy = ph - 26;
		int fw = (pw - 2 * pad - 2 * gap) / 3;
		int f1 = pad;
		int f2 = pad + fw + gap;
		int f3 = pad + 2 * (fw + gap);
		boolean h1 = inside(mx, my, f1, fy, fw, 18);
		boolean h2 = inside(mx, my, f2, fy, fw, 18);
		boolean h3 = inside(mx, my, f3, fy, fw, 18);
		button(graphics, f1, fy, fw, 18, Lang.t("Arrange HUD"), h1, false);
		button(graphics, f2, fy, fw, 18, Lang.t("Design") + ": " + Lang.t(Theme.DESIGNS[RlxConfig.menuDesign]), h2, false);
		button(graphics, f3, fy, fw, 18, Lang.t("Mod enabled") + "  -  " + (RlxConfig.masterHud ? "ON" : "OFF"), h3, false);
		if (clickL && h1) {
			pending = () -> this.minecraft.setScreen(new HudEditorScreen(this));
		} else if (clickL && h2) {
			RlxConfig.menuDesign = (RlxConfig.menuDesign + 1) % Theme.DESIGNS.length;
			RlxConfig.save();
		} else if (clickL && h3) {
			RlxConfig.masterHud = !RlxConfig.masterHud;
			RlxConfig.save();
		}

		Theme.designDecor(graphics, pw, ph);

		graphics.pose().popMatrix();

		if (pending != null) {
			pending.run();
		}
	}

	private static String keyName(KeyMapping key) {
		return key.isUnbound() ? Lang.t("none") : key.getTranslatedKeyMessage().getString();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (!searchFocus) {
			return super.keyPressed(event);
		}
		if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
			searchFocus = false;
			return true;
		}
		if (key == GLFW.GLFW_KEY_BACKSPACE) {
			if (!query.isEmpty()) {
				query = query.substring(0, query.length() - 1);
			}
			return true;
		}
		if (key == GLFW.GLFW_KEY_ESCAPE) {
			if (!query.isEmpty()) {
				query = "";
			} else {
				searchFocus = false;
			}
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
