package dev.rlx.client.hud;

import dev.rlx.client.RlxConfig;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Zeigt, wie viele Totems, Kristalle usw. du dabei hast: links neben dem Inventar (oder immer im HUD). */
public final class ItemCounter {
	private static Map<String, Item> byId;

	private ItemCounter() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (screen instanceof InventoryScreen) {
				ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> draw(g, Minecraft.getInstance(), true));
			}
		});
	}

	private static Item item(String id) {
		if (byId == null) {
			byId = new HashMap<>();
			for (Item i : BuiltInRegistries.ITEM) {
				byId.put(BuiltInRegistries.ITEM.getKey(i).toString(), i);
			}
		}
		return byId.get(id);
	}

	/** Im HUD (kein Bildschirm offen), nur wenn "Immer anzeigen" an ist. */
	public static void drawHud(GuiGraphics g, Minecraft client) {
		if (RlxConfig.counterOn && RlxConfig.counterAlways) {
			draw(g, client, false);
		}
	}

	private static void add(Map<String, Integer> counts, ItemStack stack) {
		if (stack != null && !stack.isEmpty()) {
			counts.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
		}
	}

	private static void draw(GuiGraphics g, Minecraft client, boolean inventory) {
		if (!RlxConfig.counterOn || client.player == null || RlxConfig.countItems.isEmpty()) {
			return;
		}
		Player player = client.player;
		Map<String, Integer> counts = new HashMap<>();
		// Hauptinventar und Hotbar (0-35), dazu Ruestung und zweite Hand ausdruecklich einzeln
		int size = Math.min(36, player.getInventory().getContainerSize());
		for (int i = 0; i < size; i++) {
			add(counts, player.getInventory().getItem(i));
		}
		for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[] {
				net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
				net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET,
				net.minecraft.world.entity.EquipmentSlot.OFFHAND}) {
			add(counts, player.getItemBySlot(slot));
		}
		int rows = 0;
		for (String id : RlxConfig.countItems) {
			if (item(id) != null) {
				rows++;
			}
		}
		if (rows == 0) {
			return;
		}
		int rowH = 24;
		int boxW = 56;
		int x = inventory ? Math.max(4, client.getWindow().getGuiScaledWidth() / 2 - 88 - boxW - 10) : 6;
		int y = client.getWindow().getGuiScaledHeight() / 2 - rows * rowH / 2;
		for (String id : RlxConfig.countItems) {
			Item it = item(id);
			if (it == null) {
				continue;
			}
			int n = counts.getOrDefault(id, 0);
			g.fill(x, y, x + boxW, y + rowH - 3, 0xB00A0A18);
			g.fill(x, y, x + 2, y + rowH - 3, n > 0 ? 0xFF7C5CFF : 0xFFFF4D4D);
			g.renderItem(new ItemStack(it), x + 6, y + 2);
			String text = String.valueOf(n);
			g.drawString(client.font, text, x + boxW - 6 - client.font.width(text), y + 6, n > 0 ? 0xFFFFFFFF : 0xFFFF6B6B, true);
			y += rowH;
		}
	}
}
