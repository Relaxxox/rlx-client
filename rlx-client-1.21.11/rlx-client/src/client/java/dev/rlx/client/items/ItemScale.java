package dev.rlx.client.items;

import dev.rlx.client.DropProtection;
import dev.rlx.client.RlxConfig;
import net.minecraft.world.item.ItemStack;

/** Item Scale: Groesse gedroppter Items (Stufe 1 bis 10). */
public final class ItemScale {
	private ItemScale() {
	}

	public static float factor(ItemStack stack) {
		if (!RlxConfig.scaleOn || stack.isEmpty()) {
			return 1f;
		}
		int level = RlxConfig.itemScale.getOrDefault(DropProtection.id(stack), 1);
		return 1f + (Math.max(1, Math.min(10, level)) - 1) * 0.5f;
	}
}
