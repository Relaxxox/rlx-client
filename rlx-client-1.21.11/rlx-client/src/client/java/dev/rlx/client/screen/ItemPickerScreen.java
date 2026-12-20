package dev.rlx.client.screen;

import dev.rlx.client.DropProtection;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Raster mit allen Items des Spiels (Suche + Seiten). Klick auf ein Item oeffnet seine Einstellungen. */
public class ItemPickerScreen extends Screen {
	public enum Mode { DROP, SCALE, COUNT }

	private static final int WHITE = 0xFFFFFFFF;
	private static final int PW = 520;
	private static final int PAD = 14;
	private static final int CELL = 28;
	private static final int COLS = (PW - 2 * PAD) / CELL;
	private static final int ROWS = 6;
	private static final int GRID_Y = 60;
	private static final int PH = GRID_Y + ROWS * CELL + 42;
	private static List<Item> all;
	private static java.util.Map<Item, String> names;

	private final Screen parent;
	private final Mode mode;
	private String query = "";
	private boolean searchFocus = false;
	private String lastQuery = null;
	private List<Item> shown = new ArrayList<>();
	private int page = 0;
	private boolean prevLeft = Mouse.left();
	private boolean prevRight = Mouse.right();

	public ItemPickerScreen(Screen parent, Mode mode) {
		super(Component.literal("Items"));
		this.parent = parent;
		this.mode = mode;
		Keys.reset();
	}

	private static List<Item> allItems() {
		if (all == null) {
			all = BuiltInRegistries.ITEM.stream()
					.filter(i -> i != Items.AIR)
					.sorted(Comparator.comparing(i -> BuiltInRegistries.ITEM.getKey(i).toString()))
					.toList();
		}
		return all;
	}

	/** Kleingeschriebene Namen einmal berechnen; ein kaputter Name darf die Suche nicht stoppen. */
	private static String searchText(Item item) {
		if (names == null) {
			names = new java.util.HashMap<>();
		}
		String cached = names.get(item);
		if (cached == null) {
			String id = BuiltInRegistries.ITEM.getKey(item).getPath();
			String name = "";
			try {
				name = new ItemStack(item).getHoverName().getString().toLowerCase();
			} catch (Throwable t) {
				// Name nicht lesbar: nur ueber die ID suchen
			}
			cached = id + "|" + name;
			names.put(item, cached);
		}
		return cached;
	}

	private void refilter() {
		if (query.equals(lastQuery)) {
			return;
		}
		lastQuery = query;
		page = 0;
		shown = new ArrayList<>();
		String q = query.toLowerCase().trim();
		String qid = q.replace(' ', '_');
		for (Item item : allItems()) {
			if (q.isEmpty()) {
				shown.add(item);
				continue;
			}
			String text = searchText(item);
			int bar = text.indexOf('|');
			if (text.substring(0, bar).contains(qid) || text.substring(bar + 1).contains(q)) {
				shown.add(item);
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

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		boolean left = Mouse.left();
		boolean right = Mouse.right();
		boolean cl = left && !prevLeft;
		boolean cr = right && !prevRight;
		prevLeft = left;
		prevRight = right;

		String typed = Keys.poll();
		if (!searchFocus) {
			typed = "";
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
		Item hovered = null;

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

		String title = mode == Mode.DROP ? Lang.t("Drop Protection") : mode == Mode.COUNT ? Lang.t("Item Counter") : Lang.t("Item Scale");
		g.drawString(this.font, title, PAD, 10, Theme.accent(), false);
		g.drawString(this.font, Lang.t(mode == Mode.COUNT ? "Click an item to add or remove it" : "Click an item to set it up"), PAD, 22, Theme.muted(), false);

		int dx = PW - PAD - 58;
		boolean dh = inside(mx, my, dx, 8, 58, 16);
		button(g, dx, 8, 58, 16, Lang.t("Done"), dh, true);
		if (cl && dh) {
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
			centered(g, Lang.t("Search items ..."), PW / 2, 41, Theme.muted());
		} else {
			centered(g, query + (searchFocus && blink ? "_" : ""), PW / 2, 41, WHITE);
		}

		// Raster
		int start = page * perPage;
		for (int i = 0; i < perPage && start + i < shown.size(); i++) {
			Item item = shown.get(start + i);
			String id = BuiltInRegistries.ITEM.getKey(item).toString();
			int x = PAD + (i % COLS) * CELL;
			int y = GRID_Y + (i / COLS) * CELL;
			boolean hover = inside(mx, my, x, y, CELL - 2, CELL - 2);
			g.fill(x, y, x + CELL - 2, y + CELL - 2, hover ? Theme.cardHover() : Theme.card());
			g.renderItem(new ItemStack(item), x + 5, y + 5);
			if (mode == Mode.DROP) {
				if (RlxConfig.dropHotbar.contains(id)) {
					g.fill(x + 1, y + 1, x + 6, y + 6, Theme.accent());
				}
				if (RlxConfig.dropInv.contains(id)) {
					g.fill(x + CELL - 8, y + CELL - 8, x + CELL - 3, y + CELL - 3, Theme.second());
				}
			} else if (mode == Mode.COUNT) {
				if (RlxConfig.countItems.contains(id)) {
					g.fill(x + 1, y + 1, x + 6, y + 6, Theme.accent());
				}
			} else {
				int level = RlxConfig.itemScale.getOrDefault(id, 1);
				if (level > 1) {
					g.drawString(this.font, String.valueOf(level), x + CELL - 4 - this.font.width(String.valueOf(level)), y + CELL - 11, Theme.accent(), false);
				}
			}
			if (hover) {
				hovered = item;
				if (cl || cr) {
					final Item chosen = item;
					if (mode == Mode.COUNT) {
						pending = () -> {
							if (!RlxConfig.countItems.remove(id)) {
								RlxConfig.countItems.add(id);
							}
							RlxConfig.save();
						};
					} else {
						pending = () -> this.minecraft.setScreen(mode == Mode.DROP
								? ModuleSettingsScreen.forDropItem(this, chosen)
								: ModuleSettingsScreen.forScaleItem(this, chosen));
					}
				}
			}
		}
		if (shown.isEmpty()) {
			centered(g, Lang.t("No items found"), PW / 2, GRID_Y + 40, Theme.muted());
		}

		// Fusszeile: Name des Items unter der Maus + Seiten
		int fy = PH - 28;
		if (hovered != null) {
			String name;
			try {
				name = new ItemStack(hovered).getHoverName().getString();
			} catch (Throwable t) {
				name = BuiltInRegistries.ITEM.getKey(hovered).toString();
			}
			g.drawString(this.font, name, PAD, fy + 5, WHITE, false);
		} else {
			g.drawString(this.font, shown.size() + " Items", PAD, fy + 5, Theme.muted(), false);
		}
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
