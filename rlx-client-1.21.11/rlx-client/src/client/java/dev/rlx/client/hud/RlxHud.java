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
		renderInner(graphics, tickCounter);
		Minecraft mc = Minecraft.getInstance();
		Clips.frame(mc);
		Clips.drawIndicator(graphics, mc);
	}

	private static void renderInner(GuiGraphics graphics, DeltaTracker tickCounter) {
		Minecraft client = Minecraft.getInstance();
		dev.rlx.client.RlxFeature.zoomFrame(client);
		if (client.screen == null) {
			Cps.poll(client);
		}

		if (client.options.hideGui || client.player == null) {
			return;
		}

		if (client.screen == null && client.options.getCameraType().isFirstPerson()) {
			drawCrosshair(graphics, client);
		}

		if (client.screen == null) {
			ItemCounter.drawHud(graphics, client);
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

	/** Kurzes Aufblitzen (Hitmarker) um das Fadenkreuz bei einem Treffer. */
	private static void drawHit(GuiGraphics graphics, Minecraft client) {
		long age = System.currentTimeMillis() - Combo.lastHit();
		int dur = RlxConfig.hitDuration;
		if (Combo.lastHit() == 0L || age >= dur) {
			return;
		}
		int alpha = (int) (255 * (1.0 - (double) age / dur));
		int color = (alpha << 24) | (RlxConfig.hitColor & 0xFFFFFF);
		int cx = client.getWindow().getGuiScaledWidth() / 2;
		int cy = client.getWindow().getGuiScaledHeight() / 2;
		for (int i = 4; i <= 8; i++) {
			graphics.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, color);
			graphics.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
			graphics.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, color);
			graphics.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
		}
	}

	/** Eigenes Fadenkreuz (liegt ueber dem normalen). */
	private static void drawCrosshair(GuiGraphics graphics, Minecraft client) {
		int cx = client.getWindow().getGuiScaledWidth() / 2;
		int cy = client.getWindow().getGuiScaledHeight() / 2;
		if (RlxConfig.customCrosshair && RlxConfig.crosshairPixelMode) {
			int n = RlxConfig.GRID;
			for (int y = 0; y < n; y++) {
				for (int x = 0; x < n; x++) {
					int col = RlxConfig.crosshairPixels[y * n + x];
					if (col != 0) {
						graphics.fill(cx - n / 2 + x, cy - n / 2 + y, cx - n / 2 + x + 1, cy - n / 2 + y + 1, col);
					}
				}
			}
			return;
		}
		// Das normale Fadenkreuz ist per leerer Textur ausgeblendet; ist "Crosshair" aus, zeichnen wir ein schlichtes weisses.
		boolean custom = RlxConfig.customCrosshair;
		int gap = custom ? RlxConfig.crosshairGap : 0;
		int len = custom ? RlxConfig.crosshairLen : 5;
		int black = 0xFF000000;
		int c = custom ? RlxConfig.crosshairColor : 0xFFFFFFFF;
		if (custom && RlxConfig.crosshairOutline) {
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
