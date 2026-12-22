package dev.rlx.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.rlx.client.Borderless;
import dev.rlx.client.RlxClient;
import dev.rlx.client.Theme;
import dev.rlx.client.Lang;
import dev.rlx.client.RlxConfig;
import dev.rlx.client.RlxFeature;
import dev.rlx.client.hud.Mouse;
import dev.rlx.client.hud.RlxModule;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Einstellungen eines einzelnen Moduls (per Rechtsklick auf die Karte): Taste, Groesse, Farbe ... */
public class ModuleSettingsScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int PW = 280;
	private static final int ROW = 28;
	private static final int[] PALETTE = {
			0xFF7C5CFF, 0xFF4F8CFF, 0xFFFFFFFF, 0xFF55FF55, 0xFFFF5555, 0xFFFFFF55, 0xFF55FFFF
	};

	private interface Row {
		void draw(GuiGraphics g, int x, int y, int w, int mx, int my, boolean click);
	}

	private final Screen parent;
	private final String title;
	private final List<Row> rows = new ArrayList<>();
	private KeyMapping bindTarget;
	private boolean prevLeft = true;

	private ModuleSettingsScreen(Screen parent, String title) {
		super(Component.literal(title));
		this.parent = parent;
		this.title = title;
	}

	// ---------- Fabriken ----------

	public static ModuleSettingsScreen forModule(Screen parent, RlxModule m) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, Lang.t(m.label));
		s.toggle(Lang.t("Enabled"), () -> m.on, () -> m.on = !m.on);
		s.step(Lang.t("Size"), () -> Math.round(m.scale * 100) + "%",
				() -> m.scale = Math.max(0.5f, Math.round((m.scale - 0.1f) * 10f) / 10f),
				() -> m.scale = Math.min(3.0f, Math.round((m.scale + 0.1f) * 10f) / 10f));
		if (m == RlxModule.ARMOR) {
			s.toggle(Lang.t("Durability"), () -> RlxConfig.armorDurability, () -> RlxConfig.armorDurability = !RlxConfig.armorDurability);
		}
		if (m == RlxModule.INVENTORY) {
			s.toggle("Show hotbar", () -> RlxConfig.invHotbar, () -> RlxConfig.invHotbar = !RlxConfig.invHotbar);
		}
		if (m == RlxModule.KEYS) {
			s.toggle(Lang.t("Mouse buttons"), () -> RlxConfig.keysMouse, () -> RlxConfig.keysMouse = !RlxConfig.keysMouse);
			s.toggle(Lang.t("Space bar"), () -> RlxConfig.keysSpace, () -> RlxConfig.keysSpace = !RlxConfig.keysSpace);
			s.colors(Lang.t("Pressed color"), () -> RlxConfig.keysColor, v -> RlxConfig.keysColor = v);
		}
		s.action(Lang.t("Reset position & size"), () -> {
			boolean on = m.on;
			m.reset();
			m.on = on;
		});
		return s;
	}

	public static ModuleSettingsScreen forFeature(Screen parent, RlxFeature f) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, Lang.t(f.label));
		s.toggle(Lang.t("Enabled"), () -> f.enabled, () -> {
			f.enabled = !f.enabled;
			f.on = false;
		});
		s.key(Lang.t("Keybind"), f.mapping);
		if (f == RlxFeature.FREELOOK) {
			s.toggle(Lang.t("Hold key to look"), () -> RlxConfig.freelookHold, () -> RlxConfig.freelookHold = !RlxConfig.freelookHold);
		}
		if (f == RlxFeature.ZOOM) {
			s.toggle(Lang.t("Hold key to zoom"), () -> RlxConfig.zoomHold, () -> RlxConfig.zoomHold = !RlxConfig.zoomHold);
			s.toggle(Lang.t("Smooth zoom"), () -> RlxConfig.zoomSmooth, () -> RlxConfig.zoomSmooth = !RlxConfig.zoomSmooth);
			s.step(Lang.t("Smoothness"), () -> String.valueOf(RlxConfig.zoomSmoothness),
					() -> RlxConfig.zoomSmoothness = Math.max(1, RlxConfig.zoomSmoothness - 1),
					() -> RlxConfig.zoomSmoothness = Math.min(5, RlxConfig.zoomSmoothness + 1));
			s.step(Lang.t("Zoom FOV"), () -> String.valueOf(RlxConfig.zoomFov),
					() -> RlxConfig.zoomFov = Math.max(30, RlxConfig.zoomFov - 5),
					() -> RlxConfig.zoomFov = Math.min(70, RlxConfig.zoomFov + 5));
		}
		return s;
	}

	public static ModuleSettingsScreen forCrosshair(Screen parent) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, Lang.t("Crosshair"));
		s.toggle(Lang.t("Enabled"), () -> RlxConfig.customCrosshair, () -> RlxConfig.customCrosshair = !RlxConfig.customCrosshair);
		s.toggle(Lang.t("Pixel crosshair"), () -> RlxConfig.crosshairPixelMode, () -> RlxConfig.crosshairPixelMode = !RlxConfig.crosshairPixelMode);
		s.action(Lang.t("Open crosshair editor"), () -> s.minecraft.setScreen(new CrosshairEditorScreen(s)));
		s.colors(Lang.t("Color"), () -> RlxConfig.crosshairColor, v -> RlxConfig.crosshairColor = v);
		s.step(Lang.t("Size"), () -> String.valueOf(RlxConfig.crosshairLen),
				() -> RlxConfig.crosshairLen = Math.max(1, RlxConfig.crosshairLen - 1),
				() -> RlxConfig.crosshairLen = Math.min(12, RlxConfig.crosshairLen + 1));
		s.step(Lang.t("Gap"), () -> String.valueOf(RlxConfig.crosshairGap),
				() -> RlxConfig.crosshairGap = Math.max(0, RlxConfig.crosshairGap - 1),
				() -> RlxConfig.crosshairGap = Math.min(8, RlxConfig.crosshairGap + 1));
		s.toggle(Lang.t("Outline"), () -> RlxConfig.crosshairOutline, () -> RlxConfig.crosshairOutline = !RlxConfig.crosshairOutline);
		return s;
	}

	public static ModuleSettingsScreen forSaturation(Screen parent) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, Lang.t("Saturation"));
		s.note(Lang.t("Effect not active yet (needs a shader)"));
		s.slider("Saturation", 1, 10, () -> RlxConfig.saturationLevel, v -> RlxConfig.saturationLevel = v);
		s.toggle("Contrast", () -> RlxConfig.contrastOn, () -> RlxConfig.contrastOn = !RlxConfig.contrastOn);
		s.slider("Contrast level", 1, 10, () -> RlxConfig.contrastLevel, v -> RlxConfig.contrastLevel = v);
		return s;
	}

	public static ModuleSettingsScreen forBrightness(Screen parent) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, Lang.t("Brightness"));
		s.toggle(Lang.t("Enabled"), () -> RlxConfig.brightnessOn, () -> RlxConfig.brightnessOn = !RlxConfig.brightnessOn);
		s.slider(Lang.t("Level"), 1, 10, () -> RlxConfig.brightnessLevel, v -> RlxConfig.brightnessLevel = v);
		return s;
	}

	public static ModuleSettingsScreen forHitColor(Screen parent) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, Lang.t("Hit Color"));
		s.toggle(Lang.t("Enabled"), () -> RlxConfig.hitFlash, () -> RlxConfig.hitFlash = !RlxConfig.hitFlash);
		s.colors(Lang.t("Color"), () -> RlxConfig.hitColor, v -> RlxConfig.hitColor = v);
		return s;
	}

	public static ModuleSettingsScreen forSettings(Screen parent) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, Lang.t("Settings"));
		s.language();
		s.toggle(Lang.t("Borderless fullscreen"), () -> RlxConfig.borderless, () -> Borderless.set(!RlxConfig.borderless));
		s.slider(Lang.t("Menu opacity"), 1, 10, () -> RlxConfig.menuOpacity, v -> RlxConfig.menuOpacity = v);
		s.themes(Lang.t("Menu color"));
		s.toggle(Lang.t("Christmas"), () -> RlxConfig.xmas, () -> {
			RlxConfig.xmas = !RlxConfig.xmas;
			RlxConfig.save();
		});
		return s;
	}

	public static ModuleSettingsScreen forClips(Screen parent) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, Lang.t("Clips"));
		s.key(Lang.t("Clip key"), dev.rlx.client.RlxClient.clipKey());
		s.note(Lang.t("Press once to start a clip, press again to stop it."));
		s.note(Lang.t("Find your clips in the launcher under Clips. No sound."));
		return s;
	}

	public static ModuleSettingsScreen forCounter(Screen parent) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, Lang.t("Item Counter"));
		s.toggle(Lang.t("Always show (not only in inventory)"), () -> RlxConfig.counterAlways, () -> {
			RlxConfig.counterAlways = !RlxConfig.counterAlways;
			RlxConfig.save();
		});
		s.action(Lang.t("Choose items ..."), () -> s.minecraft.setScreen(new ItemPickerScreen(s, ItemPickerScreen.Mode.COUNT)));
		s.note(Lang.t("Shows how many of these items you carry, left of your inventory."));
		return s;
	}

	public static ModuleSettingsScreen forDropItem(Screen parent, net.minecraft.world.item.Item item) {
		String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, new net.minecraft.world.item.ItemStack(item).getHoverName().getString());
		s.toggle(Lang.t("Hotbar (Q key)"), () -> RlxConfig.dropHotbar.contains(id), () -> {
			if (!RlxConfig.dropHotbar.remove(id)) {
				RlxConfig.dropHotbar.add(id);
			}
			RlxConfig.save();
		});
		s.toggle(Lang.t("Inventory"), () -> RlxConfig.dropInv.contains(id), () -> {
			if (!RlxConfig.dropInv.remove(id)) {
				RlxConfig.dropInv.add(id);
			}
			RlxConfig.save();
		});
		s.note(Lang.t("Hotbar blocks Q in the game. Inventory blocks dropping in menus."));
		return s;
	}

	public static ModuleSettingsScreen forScaleItem(Screen parent, net.minecraft.world.item.Item item) {
		String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, new net.minecraft.world.item.ItemStack(item).getHoverName().getString());
		s.slider(Lang.t("Size (1-10)"), 1, 10, () -> RlxConfig.itemScale.getOrDefault(id, 1), v -> {
			if (v <= 1) {
				RlxConfig.itemScale.remove(id);
			} else {
				RlxConfig.itemScale.put(id, v);
			}
			RlxConfig.save();
		});
		s.note(Lang.t("How big the item looks when it lies on the ground."));
		return s;
	}

	public static ModuleSettingsScreen forKey(Screen parent, String title, KeyMapping key) {
		ModuleSettingsScreen s = new ModuleSettingsScreen(parent, title);
		s.key(Lang.t("Keybind"), key);
		return s;
	}

	// ---------- Zeilen ----------

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void small(GuiGraphics g, int x, int y, int w, int h, String label, boolean hover) {
		g.fill(x, y, x + w, y + h, hover ? Theme.cardHover() : Theme.card());
		g.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, WHITE, false);
	}

	private void toggle(String label, BooleanSupplier value, Runnable flip) {
		rows.add((g, x, y, w, mx, my, click) -> {
			g.drawString(this.font, label, x + 12, y + 10, WHITE, false);
			boolean on = value.getAsBoolean();
			int sx = x + w - 38;
			int sy = y + 9;
			g.fill(sx, sy, sx + 26, sy + 10, on ? Theme.accent() : 0xFF4A4A78);
			int knob = on ? sx + 17 : sx + 1;
			g.fill(knob, sy + 1, knob + 8, sy + 9, WHITE);
			if (click && inside(mx, my, x, y, w, ROW)) {
				flip.run();
			}
		});
	}

	private void step(String label, Supplier<String> value, Runnable dec, Runnable inc) {
		rows.add((g, x, y, w, mx, my, click) -> {
			g.drawString(this.font, label, x + 12, y + 10, WHITE, false);
			int plusX = x + w - 32;
			int minusX = plusX - 82;
			boolean hm = inside(mx, my, minusX, y + 4, 20, 20);
			boolean hp = inside(mx, my, plusX, y + 4, 20, 20);
			small(g, minusX, y + 4, 20, 20, "-", hm);
			small(g, plusX, y + 4, 20, 20, "+", hp);
			String v = value.get();
			g.drawString(this.font, v, minusX + 20 + (62 - this.font.width(v)) / 2, y + 10, WHITE, false);
			if (click && hm) {
				dec.run();
			}
			if (click && hp) {
				inc.run();
			}
		});
	}

	private void colors(String label, IntSupplier get, IntConsumer set) {
		rows.add((g, x, y, w, mx, my, click) -> {
			g.drawString(this.font, label, x + 12, y + 10, WHITE, false);
			int sx = x + w - 12 - PALETTE.length * 16;
			for (int i = 0; i < PALETTE.length; i++) {
				int cx = sx + i * 16;
				g.fill(cx, y + 7, cx + 13, y + 20, PALETTE[i]);
				if (get.getAsInt() == PALETTE[i]) {
					g.fill(cx - 1, y + 6, cx + 14, y + 7, WHITE);
					g.fill(cx - 1, y + 20, cx + 14, y + 21, WHITE);
					g.fill(cx - 1, y + 7, cx, y + 20, WHITE);
					g.fill(cx + 13, y + 7, cx + 14, y + 20, WHITE);
				}
				if (click && inside(mx, my, cx, y + 7, 13, 13)) {
					set.accept(PALETTE[i]);
				}
			}
		});
	}

	private void key(String label, KeyMapping mapping) {
		rows.add((g, x, y, w, mx, my, click) -> {
			g.drawString(this.font, label, x + 12, y + 10, WHITE, false);
			boolean binding = bindTarget == mapping;
			String text = binding ? Lang.t("Press a key ...") : (mapping.isUnbound() ? Lang.t("none") : mapping.getTranslatedKeyMessage().getString());
			int bw = 110;
			int bx = x + w - bw - 12;
			boolean hover = inside(mx, my, bx, y + 4, bw, 20);
			g.fill(bx, y + 4, bx + bw, y + 24, binding ? Theme.accent() : (hover ? Theme.cardHover() : Theme.card()));
			g.drawString(this.font, text, bx + (bw - this.font.width(text)) / 2, y + 10, WHITE, false);
			if (click && hover) {
				bindTarget = mapping;
			}
		});
	}

	private void note(String text) {
		rows.add((g, x, y, w, mx, my, click) ->
				g.drawString(this.font, text, x + 12, y + 10, Theme.muted(), false));
	}

	private void language() {
		rows.add((g, x, y, w, mx, my, click) -> {
			g.drawString(this.font, Lang.t("Language"), x + 12, y + 10, WHITE, false);
			String text = RlxConfig.german ? "Deutsch" : "English";
			int bw = 110;
			int bx = x + w - bw - 12;
			boolean hover = inside(mx, my, bx, y + 4, bw, 20);
			g.fill(bx, y + 4, bx + bw, y + 24, hover ? Theme.cardHover() : Theme.card());
			g.drawString(this.font, text, bx + (bw - this.font.width(text)) / 2, y + 10, WHITE, false);
			if (click && hover) {
				RlxConfig.german = !RlxConfig.german;
				RlxConfig.save();
				this.minecraft.setScreen(forSettings(parent));
			}
		});
	}

	private int dragRow = -1;

	private void slider(String label, int min, int max, IntSupplier get, IntConsumer set) {
		int id = rows.size();
		rows.add((g, x, y, w, mx, my, click) -> {
			g.drawString(this.font, label, x + 12, y + 10, WHITE, false);
			int tw = 120;
			int tx = x + w - 12 - tw - 26;
			int ty = y + 12;
			g.fill(tx, ty, tx + tw, ty + 4, 0xFF4A4A78);
			float t = (get.getAsInt() - min) / (float) (max - min);
			g.fill(tx, ty, tx + Math.round(tw * t), ty + 4, Theme.accent());
			int hx = tx + Math.round(tw * t);
			g.fill(hx - 3, ty - 4, hx + 3, ty + 8, WHITE);
			String v = String.valueOf(get.getAsInt());
			g.drawString(this.font, v, x + w - 12 - this.font.width(v), y + 10, WHITE, false);

			if (click && inside(mx, my, tx - 4, y + 2, tw + 8, ROW - 4)) {
				dragRow = id;
			}
			if (dragRow == id) {
				if (Mouse.left()) {
					float f = Math.max(0f, Math.min(1f, (mx - tx) / (float) tw));
					set.accept(min + Math.round(f * (max - min)));
				} else {
					dragRow = -1;
					RlxConfig.save();
				}
			}
		});
	}

	private void themes(String label) {
		rows.add((g, x, y, w, mx, my, click) -> {
			g.drawString(this.font, label, x + 12, y + 10, WHITE, false);
			int n = Theme.THEMES.length;
			int sx = x + w - 12 - n * 18;
			for (int i = 0; i < n; i++) {
				int cx = sx + i * 18;
				g.fillGradient(cx, y + 6, cx + 15, y + 21, 0xFF000000 | Theme.THEMES[i][0], 0xFF000000 | Theme.THEMES[i][1]);
				if (RlxConfig.menuTheme == i) {
					g.fill(cx - 1, y + 5, cx + 16, y + 6, WHITE);
					g.fill(cx - 1, y + 21, cx + 16, y + 22, WHITE);
					g.fill(cx - 1, y + 6, cx, y + 21, WHITE);
					g.fill(cx + 15, y + 6, cx + 16, y + 21, WHITE);
				}
				if (click && inside(mx, my, cx, y + 6, 15, 15)) {
					RlxConfig.menuTheme = i;
					RlxConfig.save();
				}
			}
		});
	}

	private void action(String label, Runnable run) {
		rows.add((g, x, y, w, mx, my, click) -> {
			boolean hover = inside(mx, my, x + 12, y + 4, w - 24, 20);
			small(g, x + 12, y + 4, w - 24, 20, label, hover);
			if (click && hover) {
				run.run();
			}
		});
	}

	// ---------- Anzeige ----------

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);

		boolean left = Mouse.left();
		boolean click = left && !prevLeft;
		prevLeft = left;

		int ph = 34 + rows.size() * ROW + 36;
		int px = (this.width - PW) / 2;
		int py = (this.height - ph) / 2;

		graphics.fillGradient(px, py, px + PW, py + ph, Theme.bgTop(), Theme.bgBottom());
		Theme.xmasOverlay(graphics, px, py, PW, ph);
		int segs = 20;
		for (int i = 0; i < segs; i++) {
			int a = Theme.accent();
			int c = 0xFF000000
					| (((a >> 16 & 0xFF) * (segs - i) + (Theme.second() >> 16 & 0xFF) * i) / segs << 16)
					| (((a >> 8 & 0xFF) * (segs - i) + (Theme.second() >> 8 & 0xFF) * i) / segs << 8)
					| (((a & 0xFF) * (segs - i) + (Theme.second() & 0xFF) * i) / segs);
			graphics.fill(px + PW * i / segs, py, px + PW * (i + 1) / segs, py + 2, c);
		}

		graphics.drawString(this.font, title, px + 12, py + 11, WHITE, false);
		String sub = Lang.t("Settings");
		graphics.drawString(this.font, sub, px + PW - 12 - this.font.width(sub), py + 11, Theme.muted(), false);

		int y = py + 30;
		for (Row row : rows) {
			row.draw(graphics, px, y, PW, mouseX, mouseY, click);
			y += ROW;
		}

		int by = py + ph - 28;
		boolean hover = inside(mouseX, mouseY, px + 12, by, PW - 24, 20);
		graphics.fillGradient(px + 12, by, px + PW - 12, by + 20,
				hover ? Theme.accent() : Theme.accent(), hover ? Theme.second() : Theme.second());
		String done = bindTarget != null ? Lang.t("Press a key  (ESC = remove)") : Lang.t("Done");
		graphics.drawString(this.font, done, px + (PW - this.font.width(done)) / 2, by + 6, WHITE, false);
		if (click && hover && bindTarget == null) {
			this.onClose();
		}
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
		this.minecraft.setScreen(parent);
	}
}
