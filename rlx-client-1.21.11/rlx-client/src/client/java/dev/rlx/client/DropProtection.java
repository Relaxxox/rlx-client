package dev.rlx.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Drop Protection: Items, die man nicht aus Versehen droppen soll (Hotbar mit Q und/oder im Inventar). */
public final class DropProtection {
	private DropProtection() {
	}

	public static String id(ItemStack stack) {
		return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	public static void register() {
		ClientTickEvents.START_CLIENT_TICK.register(DropProtection::tick);
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> container) {
				ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> allowKey(client, container, event));
				ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> allowClick(container, event));
			}
		});
	}

	/** Im Spiel: Q (Droppen) wird verschluckt, wenn das gehaltene Item geschuetzt ist. */
	private static void tick(Minecraft client) {
		if (!RlxConfig.dropOn || client.player == null || client.screen != null) {
			return;
		}
		String id = id(client.player.getMainHandItem());
		if (!id.isEmpty() && RlxConfig.dropHotbar.contains(id)) {
			while (client.options.keyDrop.consumeClick()) {
				// Klick verwerfen
			}
		}
	}

	/** Im Inventar: Q ueber einem geschuetzten Item wird blockiert. */
	private static boolean allowKey(Minecraft client, AbstractContainerScreen<?> screen, KeyEvent event) {
		if (!RlxConfig.dropOn || !client.options.keyDrop.matches(event)) {
			return true;
		}
		Slot slot = screen.hoveredSlot;
		if (slot != null && slot.hasItem() && RlxConfig.dropInv.contains(id(slot.getItem()))) {
			return false;
		}
		return true;
	}

	/** Im Inventar: Ein Item aus dem Fenster werfen (Klick ausserhalb mit Item am Mauszeiger) wird blockiert. */
	private static boolean allowClick(AbstractContainerScreen<?> screen, MouseButtonEvent event) {
		if (!RlxConfig.dropOn) {
			return true;
		}
		ItemStack carried = screen.getMenu().getCarried();
		if (carried.isEmpty() || !RlxConfig.dropInv.contains(id(carried))) {
			return true;
		}
		double x = event.x();
		double y = event.y();
		boolean outside = x < screen.leftPos || y < screen.topPos
				|| x >= screen.leftPos + screen.imageWidth || y >= screen.topPos + screen.imageHeight;
		return !outside;
	}
}
