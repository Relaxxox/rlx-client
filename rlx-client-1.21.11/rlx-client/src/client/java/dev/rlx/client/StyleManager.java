package dev.rlx.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;

/** RLX Styles: farbige Item-/Block-Texturen als eingebaute Resource-Packs, die per Klick aktiviert werden. */
public final class StyleManager {
	public static final String[] CATS = {"obsidian", "crystal", "anchor", "glowstone", "elytra", "gap", "cobweb", "pearl", "totem", "armor", "trident", "windcharge", "stone", "glint"};
	public static final String[] CAT_NAMES = {"Obsidian", "Crystals", "Respawn Anchor", "Glowstone", "Elytra", "Golden Apples", "Cobwebs", "Pearls", "Totems", "Armor", "Tridents", "Wind Charges", "Stone", "Glint"};
	private static final String[] COLORS = {"red", "orange", "green", "cyan", "blue", "purple", "pink", "dark", "light"};

	/** Grosse Farbliste fuer Cobweb, Armor und Gap (Reihenfolge wie im Styles-Menue). */
	private static final String[] BIG = {"cobalt", "scarlet", "mint", "amber", "iris", "lime", "candy", "frost", "pearl", "carbon", "honey",
			"plum", "aurora", "sunset", "galaxy", "sakura", "storm", "magma", "prism", "circuit", "glacier", "eclipse", "tide", "monarch",
			"special1k", "purplev3", "grey", "blueprivate", "pinkpack", "iceblue", "ruby", "jade", "sunlight", "orchid", "coral"};

	/** Alle Styles einer Kategorie ("default" zuerst). */
	public static String[] styles(String cat) {
		List<String> l = new ArrayList<>();
		l.add("default");
		switch (cat) {
			case "stone" -> {
				l.add("mxgga");
				return l.toArray(new String[0]);
			}
			case "cobweb", "armor", "gap", "trident", "windcharge" -> {
				if (!cat.equals("armor") && !cat.equals("gap")) {
					l.add("mxgga");
				}
				for (String s : BIG) {
					if (!(cat.equals("armor") && s.equals("galaxy"))) {
						l.add(s);
					}
				}
				return l.toArray(new String[0]);
			}
			case "crystal", "anchor", "glowstone" -> l.add("a7mz");
			case "pearl", "glint" -> {
				l.add("a7mz");
				l.add("nyki0r");
			}
			case "totem" -> {
				l.add("santa");
				l.add("a7mz");
				l.add("nyki0r");
				l.addAll(List.of("red", "blue", "purple", "green"));
				return l.toArray(new String[0]);
			}
			default -> {
			}
		}
		l.addAll(List.of(COLORS));
		return l.toArray(new String[0]);
	}

	/** Anzeigename eines Styles (englisch, wird in der Oberflaeche uebersetzt). */
	public static String styleName(String id) {
		return switch (id) {
			case "a7mz" -> "A7MZ";
			case "nyki0r" -> "nyki0r";
			case "santa" -> "Santa Hat";
			case "special1k" -> "1k Special";
			case "purplev3" -> "Purple v3";
			case "blueprivate" -> "Blue Private";
			case "pinkpack" -> "Pink Pack";
			case "iceblue" -> "Ice blue";
			default -> Character.toUpperCase(id.charAt(0)) + id.substring(1);
		};
	}

	private StyleManager() {
	}

	private static String key(String cat, String style) {
		return "rlxstyle_" + cat + "_" + style;
	}

	/** Schalter unten in der Seitenleiste: id, Anzeigename. */
	public static final String[][] OPTIONS = {{"lowfire", "Low Fire"}, {"smalltotem", "Small Totem"}};

	public static boolean optionOn(String opt) {
		PackRepository repo = Minecraft.getInstance().getResourcePackRepository();
		for (String id : repo.getSelectedIds()) {
			if (id.contains(key("opt", opt))) {
				return true;
			}
		}
		return false;
	}

	public static void setOption(String opt, boolean on) {
		Minecraft mc = Minecraft.getInstance();
		PackRepository repo = mc.getResourcePackRepository();
		List<String> sel = new ArrayList<>(repo.getSelectedIds());
		sel.removeIf(id -> id.contains(key("opt", opt)));
		if (on) {
			for (String id : repo.getAvailableIds()) {
				if (id.contains(key("opt", opt)) && !sel.contains(id)) {
					sel.add(id);
				}
			}
		}
		repo.setSelected(sel);
		mc.options.updateResourcePacks(repo);
	}

	public static void register() {
		ModContainer mod = FabricLoader.getInstance().getModContainer(RlxClient.MOD_ID).orElse(null);
		if (mod == null) {
			return;
		}
		for (String[] opt : OPTIONS) {
			try {
				ResourceLoader.registerBuiltinPack(RlxClient.id(key("opt", opt[0])), mod,
						Component.literal("RLX " + opt[1]), PackActivationType.NORMAL);
			} catch (Throwable t) {
				RlxClient.LOGGER.warn("Option-Pack konnte nicht registriert werden: {}", opt[0], t);
			}
		}
		for (int c = 0; c < CATS.length; c++) {
			String[] list = styles(CATS[c]);
			for (int s = 1; s < list.length; s++) {
				try {
					ResourceLoader.registerBuiltinPack(RlxClient.id(key(CATS[c], list[s])), mod,
							Component.literal("RLX " + CAT_NAMES[c] + " - " + styleName(list[s])), PackActivationType.NORMAL);
				} catch (Throwable t) {
					RlxClient.LOGGER.warn("Style-Pack konnte nicht registriert werden: {}", key(CATS[c], list[s]), t);
				}
			}
		}
	}

	/** Aktiver Style einer Kategorie ("default", wenn keiner aktiv ist). */
	public static String active(String cat) {
		PackRepository repo = Minecraft.getInstance().getResourcePackRepository();
		for (String id : repo.getSelectedIds()) {
			String[] list = styles(cat);
			for (int s = 1; s < list.length; s++) {
				if (id.contains(key(cat, list[s]))) {
					return list[s];
				}
			}
		}
		return "default";
	}

	public static void apply(String cat, String style) {
		Minecraft mc = Minecraft.getInstance();
		PackRepository repo = mc.getResourcePackRepository();
		List<String> sel = new ArrayList<>(repo.getSelectedIds());
		sel.removeIf(id -> id.contains("rlxstyle_" + cat + "_"));
		if (!"default".equals(style)) {
			for (String id : repo.getAvailableIds()) {
				if (id.contains(key(cat, style)) && !sel.contains(id)) {
					sel.add(id);
				}
			}
		}
		repo.setSelected(sel);
		mc.options.updateResourcePacks(repo);
	}
}
