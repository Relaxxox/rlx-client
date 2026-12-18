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
	public static final String[] CATS = {"elytra", "crystal", "gap", "pearl", "anchor", "glowstone", "obsidian", "glint"};
	public static final String[] CAT_NAMES = {"Elytra", "Crystal", "Gap", "Pearl", "Anchor", "Glowstone", "Obsidian", "Glint"};
	public static final String[] STYLES = {"default", "red", "orange", "green", "cyan", "blue", "purple", "pink", "dark", "light"};
	public static final String[] STYLE_NAMES = {"Default", "Red", "Orange", "Green", "Cyan", "Blue", "Purple", "Pink", "Dark", "Light"};

	private StyleManager() {
	}

	private static String key(String cat, String style) {
		return "rlxstyle_" + cat + "_" + style;
	}

	public static void register() {
		ModContainer mod = FabricLoader.getInstance().getModContainer(RlxClient.MOD_ID).orElse(null);
		if (mod == null) {
			return;
		}
		for (int c = 0; c < CATS.length; c++) {
			for (int s = 1; s < STYLES.length; s++) {
				try {
					ResourceLoader.registerBuiltinPack(RlxClient.id(key(CATS[c], STYLES[s])), mod,
							Component.literal("RLX " + CAT_NAMES[c] + " - " + STYLE_NAMES[s]), PackActivationType.NORMAL);
				} catch (Throwable t) {
					RlxClient.LOGGER.warn("Style-Pack konnte nicht registriert werden: {}", key(CATS[c], STYLES[s]), t);
				}
			}
		}
	}

	/** Aktiver Style einer Kategorie ("default", wenn keiner aktiv ist). */
	public static String active(String cat) {
		PackRepository repo = Minecraft.getInstance().getResourcePackRepository();
		for (String id : repo.getSelectedIds()) {
			for (int s = 1; s < STYLES.length; s++) {
				if (id.contains(key(cat, STYLES[s]))) {
					return STYLES[s];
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
