package dev.rlx.client.hud;

import dev.rlx.client.RlxClient;
import dev.rlx.client.RlxConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Minimalistisches HUD: ein dunkles Panel mit Akzentleiste (FPS, CPS, Ping, Koordinaten). */
public final class RlxHud {
	private static final int PANEL_COLOR = 0x8C101018;
	private static final int TEXT_COLOR = 0xFFFFFFFF;

	private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
	private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
	private static boolean prevLeft;
	private static boolean prevRight;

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
		pollClicks(client);

		if (!RlxConfig.showHud || client.options.hideGui || client.player == null) {
			return;
		}

		List<String> lines = new ArrayList<>();
		if (RlxConfig.showFps) {
			lines.add("FPS  " + client.getFps());
		}
		if (RlxConfig.showCps) {
			lines.add("CPS  " + cps(LEFT_CLICKS) + " | " + cps(RIGHT_CLICKS));
		}
		if (RlxConfig.showPing) {
			lines.add("Ping  " + ping(client));
		}
		if (RlxConfig.showCoords) {
			lines.add("XYZ  " + client.player.getBlockX() + " " + client.player.getBlockY() + " " + client.player.getBlockZ());
		}
		if (lines.isEmpty()) {
			return;
		}

		int lineHeight = client.font.lineHeight;
		int maxWidth = 0;
		for (String line : lines) {
			maxWidth = Math.max(maxWidth, client.font.width(line));
		}

		int x = RlxConfig.hudX;
		int y = RlxConfig.hudY;
		int width = maxWidth + 14;
		int height = lines.size() * (lineHeight + 3) + 3;

		graphics.fill(x, y, x + width, y + height, PANEL_COLOR);
		graphics.fill(x, y, x + 2, y + height, RlxClient.ACCENT);

		int textY = y + 4;
		for (String line : lines) {
			graphics.drawString(client.font, line, x + 8, textY, TEXT_COLOR, false);
			textY += lineHeight + 3;
		}
	}

	/** Zaehlt Klicks pro Frame ueber steigende Flanken des Maus-Status. */
	private static void pollClicks(Minecraft client) {
		long now = System.currentTimeMillis();
		boolean left = client.mouseHandler.isLeftPressed();
		boolean right = client.mouseHandler.isRightPressed();
		if (left && !prevLeft) {
			LEFT_CLICKS.addLast(now);
		}
		if (right && !prevRight) {
			RIGHT_CLICKS.addLast(now);
		}
		prevLeft = left;
		prevRight = right;
	}

	private static int cps(Deque<Long> clicks) {
		long cutoff = System.currentTimeMillis() - 1000L;
		while (!clicks.isEmpty() && clicks.peekFirst() < cutoff) {
			clicks.removeFirst();
		}
		return clicks.size();
	}

	private static String ping(Minecraft client) {
		var connection = client.getConnection();
		if (connection == null || client.player == null) {
			return "-";
		}
		var info = connection.getPlayerInfo(client.player.getUUID());
		return info == null ? "-" : info.getLatency() + " ms";
	}
}
