package dev.rlx.client.screen;

import dev.rlx.client.RlxClient;
import dev.rlx.client.RlxConfig;
import dev.rlx.client.hud.RlxModule;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** HUD-Editor: Elemente mit der Maus ziehen, mit - / + kleiner oder groesser machen. */
public class HudEditorScreen extends Screen {
	private static final float MIN_SCALE = 0.5f;
	private static final float MAX_SCALE = 3.0f;

	private final Screen parent;
	private RlxModule selected;
	private RlxModule dragging;
	private int grabX;
	private int grabY;
	private boolean prevLeft = true;

	public HudEditorScreen(Screen parent) {
		super(Component.literal("Edit HUD"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		if (selected == null) {
			for (RlxModule m : RlxModule.values()) {
				if (m.on) {
					selected = m;
					break;
				}
			}
		}

		int y = this.height - 28;
		int total = 24 + 24 + 100 + 90 + 80 + 24;
		int x = (this.width - total) / 2;

		this.addRenderableWidget(Button.builder(Component.literal("-"), b -> rescale(-0.1f))
				.bounds(x, y, 24, 20).build());
		x += 30;
		this.addRenderableWidget(Button.builder(Component.literal("+"), b -> rescale(0.1f))
				.bounds(x, y, 24, 20).build());
		x += 30;
		this.addRenderableWidget(Button.builder(Component.literal("Reset element"), b -> {
			if (selected != null) {
				boolean on = selected.on;
				selected.reset();
				selected.on = on;
			}
		}).bounds(x, y, 100, 20).build());
		x += 106;
		this.addRenderableWidget(Button.builder(Component.literal("RLX Config"), b -> {
			RlxConfig.save();
			this.minecraft.setScreen(new RlxMenuScreen(this.parent));
		}).bounds(x, y, 90, 20).build());
		x += 96;
		this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
				.bounds(x, y, 80, 20).build());
	}

	private void rescale(float step) {
		if (selected == null) {
			return;
		}
		float next = Math.round((selected.scale + step) * 10.0f) / 10.0f;
		selected.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, next));
		clamp(selected);
	}

	private void clamp(RlxModule m) {
		int w = m.scaledWidth(this.minecraft);
		int h = m.scaledHeight(this.minecraft);
		m.x = Math.max(0, Math.min(this.width - w, m.x));
		m.y = Math.max(0, Math.min(this.height - h, m.y));
	}

	private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x - 1, y - 1, x + w + 1, y, color);
		g.fill(x - 1, y + h, x + w + 1, y + h + 1, color);
		g.fill(x - 1, y, x, y + h, color);
		g.fill(x + w, y, x + w + 1, y + h, color);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);

		boolean left = this.minecraft.mouseHandler.isLeftPressed();
		boolean pressed = left && !prevLeft;
		prevLeft = left;

		if (pressed && mouseY < this.height - 36) {
			dragging = null;
			RlxModule[] all = RlxModule.values();
			for (int i = all.length - 1; i >= 0; i--) {
				RlxModule m = all[i];
				if (!m.on) {
					continue;
				}
				int w = m.scaledWidth(this.minecraft);
				int h = m.scaledHeight(this.minecraft);
				if (mouseX >= m.x && mouseX < m.x + w && mouseY >= m.y && mouseY < m.y + h) {
					selected = m;
					dragging = m;
					grabX = mouseX - m.x;
					grabY = mouseY - m.y;
					break;
				}
			}
		}
		if (dragging != null) {
			if (left) {
				dragging.x = mouseX - grabX;
				dragging.y = mouseY - grabY;
				clamp(dragging);
			} else {
				dragging = null;
				RlxConfig.save();
			}
		}

		boolean any = false;
		for (RlxModule m : RlxModule.values()) {
			if (!m.on) {
				continue;
			}
			any = true;
			m.draw(graphics, this.minecraft);
			int w = m.scaledWidth(this.minecraft);
			int h = m.scaledHeight(this.minecraft);
			outline(graphics, m.x, m.y, w, h, m == selected ? RlxClient.ACCENT : 0x80FFFFFF);
		}

		String title = "HUD editor";
		graphics.drawString(this.font, title, this.width / 2 - this.font.width(title) / 2, 10, 0xFFFFFFFF, false);
		String hint = any
				? "Drag elements to move them  |  - / + to resize the selected one"
				: "No HUD element is enabled. Turn some on in RLX Options first.";
		graphics.drawString(this.font, hint, this.width / 2 - this.font.width(hint) / 2, 24, 0xFF8A8AA3, false);
		if (selected != null) {
			String info = selected.label + "  " + Math.round(selected.scale * 100) + "%";
			graphics.drawString(this.font, info, this.width / 2 - this.font.width(info) / 2, this.height - 42, RlxClient.ACCENT, false);
		}
	}

	@Override
	public void onClose() {
		RlxConfig.save();
		this.minecraft.setScreen(this.parent);
	}
}
