package dev.rlx.client.screen;

import dev.rlx.client.RlxClient;
import dev.rlx.client.RlxConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

/** Aufgeraeumtes Einstellungsmenue: eine Spalte mit Schaltern. */
public class RlxMenuScreen extends Screen {
	private static final int BUTTON_WIDTH = 200;
	private static final int BUTTON_HEIGHT = 20;
	private static final int GAP = 4;

	private final Screen parent;

	public RlxMenuScreen(Screen parent) {
		super(Component.translatable("rlxclient.menu.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int x = this.width / 2 - BUTTON_WIDTH / 2;
		int y = this.height / 2 - 64;

		y = addToggle(x, y, "rlxclient.option.hud", () -> RlxConfig.showHud, () -> RlxConfig.showHud = !RlxConfig.showHud);
		y = addToggle(x, y, "rlxclient.option.fps", () -> RlxConfig.showFps, () -> RlxConfig.showFps = !RlxConfig.showFps);
		y = addToggle(x, y, "rlxclient.option.cps", () -> RlxConfig.showCps, () -> RlxConfig.showCps = !RlxConfig.showCps);
		y = addToggle(x, y, "rlxclient.option.ping", () -> RlxConfig.showPing, () -> RlxConfig.showPing = !RlxConfig.showPing);
		y = addToggle(x, y, "rlxclient.option.coords", () -> RlxConfig.showCoords, () -> RlxConfig.showCoords = !RlxConfig.showCoords);

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
				.bounds(x, y + 8, BUTTON_WIDTH, BUTTON_HEIGHT)
				.build());
	}

	private int addToggle(int x, int y, String translationKey, BooleanSupplier value, Runnable toggle) {
		Button button = Button.builder(label(translationKey, value.getAsBoolean()), btn -> {
			toggle.run();
			btn.setMessage(label(translationKey, value.getAsBoolean()));
		}).bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT).build();
		this.addRenderableWidget(button);
		return y + BUTTON_HEIGHT + GAP;
	}

	private static Component label(String translationKey, boolean enabled) {
		return Component.translatable(translationKey)
				.append(Component.literal(": "))
				.append(Component.translatable(enabled ? "options.on" : "options.off"));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);

		int centerX = this.width / 2;
		int top = this.height / 2 - 64;

		String title = this.title.getString();
		graphics.drawString(this.font, title, centerX - this.font.width(title) / 2, top - 24, 0xFFFFFFFF, false);
		graphics.fill(centerX - BUTTON_WIDTH / 2, top - 10, centerX + BUTTON_WIDTH / 2, top - 8, RlxClient.ACCENT);
	}

	@Override
	public void onClose() {
		RlxConfig.save();
		this.minecraft.setScreen(this.parent);
	}
}
