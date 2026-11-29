package dev.rlx.client.hud;

import dev.rlx.client.RlxClient;
import dev.rlx.client.RlxConfig;
import dev.rlx.client.screen.HudEditorScreen;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Zeichnet alle aktiven RLX-HUD-Elemente. */
public final class RlxHud {
	private RlxHud() {
	}

	public static void register() {
		HudElementRegistry.attachElementBefore(
				VanillaHudElements.CHAT,
				RlxClient.id("hud"),
				RlxHud::render
		);
	}

	private static void render(GuiGraphics graphics, DeltaTracker tickCounter) {
		Minecraft client = Minecraft.getInstance();
		if (client.screen == null) {
			Cps.poll(client);
		}

		if (client.options.hideGui || client.player == null) {
			return;
		}

		if (RlxConfig.customCrosshair && client.screen == null && client.options.getCameraType().isFirstPerson()) {
			drawCrosshair(graphics, client);
		}

		// Im HUD-Editor zeichnet der Editor die Elemente selbst.
		if (!RlxConfig.masterHud || client.screen instanceof HudEditorScreen) {
			return;
		}
		for (RlxModule module : RlxModule.values()) {
			if (module.on) {
				module.draw(graphics, client);
			}
		}
	}

	/** Eigenes Fadenkreuz (liegt ueber dem normalen). */
	private static void drawCrosshair(GuiGraphics graphics, Minecraft client) {
		int cx = client.getWindow().getGuiScaledWidth() / 2;
		int cy = client.getWindow().getGuiScaledHeight() / 2;
		int gap = RlxConfig.crosshairGap;
		int len = RlxConfig.crosshairLen;
		int black = 0xFF000000;
		int c = RlxConfig.crosshairColor;
		if (RlxConfig.crosshairOutline) {
			graphics.fill(cx - gap - len - 1, cy - 1, cx - gap + 1, cy + 2, black);
			graphics.fill(cx + gap, cy - 1, cx + gap + len + 1, cy + 2, black);
			graphics.fill(cx - 1, cy - gap - len - 1, cx + 2, cy - gap + 1, black);
			graphics.fill(cx - 1, cy + gap, cx + 2, cy + gap + len + 1, black);
		}
		graphics.fill(cx - gap - len, cy, cx - gap, cy + 1, c);
		graphics.fill(cx + gap + 1, cy, cx + gap + len + 1, cy + 1, c);
		graphics.fill(cx, cy - gap - len, cx + 1, cy - gap, c);
		graphics.fill(cx, cy + gap + 1, cx + 1, cy + gap + len + 1, c);
	}
}
