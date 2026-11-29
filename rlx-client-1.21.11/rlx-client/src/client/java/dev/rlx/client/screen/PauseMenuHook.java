package dev.rlx.client.screen;

import dev.rlx.client.RlxClient;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;

/** Fuegt dem ESC-Menue einen "RLX Options"-Knopf hinzu (selbst gezeichnet, Klick per Maus-Status). */
public final class PauseMenuHook {
	private static final int W = 140;
	private static final int H = 20;
	private static boolean prevLeft;

	private PauseMenuHook() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof PauseScreen) {
				prevLeft = true;
				ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, tickDelta) ->
						draw(client, s, graphics, mouseX, mouseY));
			}
		});
	}

	private static void draw(Minecraft client, Screen screen, GuiGraphics graphics, int mouseX, int mouseY) {
		int x = (screen.width - W) / 2;
		int y = 8;
		boolean hover = mouseX >= x && mouseX < x + W && mouseY >= y && mouseY < y + H;

		graphics.fillGradient(x, y, x + W, y + H, hover ? 0xFF9A80FF : RlxClient.ACCENT, hover ? 0xFF6FA2FF : 0xFF4F8CFF);
		String label = "RLX Options";
		graphics.drawString(client.font, label, x + (W - client.font.width(label)) / 2, y + 6, 0xFFFFFFFF, false);

		boolean left = client.mouseHandler.isLeftPressed();
		if (left && !prevLeft && hover) {
			client.setScreen(new RlxMenuScreen(screen));
		}
		prevLeft = left;
	}
}
