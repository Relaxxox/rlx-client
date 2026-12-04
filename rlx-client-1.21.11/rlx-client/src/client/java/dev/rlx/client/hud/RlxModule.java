package dev.rlx.client.hud;

import dev.rlx.client.RlxClient;
import dev.rlx.client.RlxConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Ein verschiebbares, skalierbares HUD-Element. */
public enum RlxModule {
	FPS("fps", "FPS", 6, 6, true),
	CPS("cps", "CPS", 6, 28, true),
	PING("ping", "Ping", 6, 50, false),
	COORDS("coords", "Coordinates", 6, 72, false),
	ARMOR("armor", "Armor HUD", 6, 96, true),
	KEYS("keys", "Keystrokes", 6, 150, false),
	COMBO("combo", "Combo Counter", 6, 230, false);

	private static final int PANEL_COLOR = 0x8C101018;
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int ROW_HEIGHT = 18;
	private static final EquipmentSlot[] ARMOR_SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};

	public final String key;
	public final String label;
	private final int defX;
	private final int defY;
	private final boolean defOn;

	public boolean on;
	public int x;
	public int y;
	public float scale = 1.0f;

	RlxModule(String key, String label, int defX, int defY, boolean defOn) {
		this.key = key;
		this.label = label;
		this.defX = defX;
		this.defY = defY;
		this.defOn = defOn;
		this.on = defOn;
		this.x = defX;
		this.y = defY;
	}

	public void reset() {
		on = defOn;
		x = defX;
		y = defY;
		scale = 1.0f;
	}

	/** Breite ohne Skalierung. */
	public int width(Minecraft client) {
		if (this == KEYS) {
			return 70;
		}
		if (this == ARMOR) {
			int text = RlxConfig.armorDurability ? 4 + client.font.width("0000") : 0;
			return 8 + 16 + text + 4;
		}
		return client.font.width(text(client)) + 14;
	}

	/** Hoehe ohne Skalierung. */
	public int height(Minecraft client) {
		if (this == KEYS) {
			int h = 46;
			int y = 48;
			if (RlxConfig.keysMouse) {
				h = y + 22;
				y += 24;
			}
			if (RlxConfig.keysSpace) {
				h = y + 14;
			}
			return h;
		}
		if (this == ARMOR) {
			return ARMOR_SLOTS.length * ROW_HEIGHT + 2;
		}
		return client.font.lineHeight + 9;
	}

	public int scaledWidth(Minecraft client) {
		return Math.round(width(client) * scale);
	}

	public int scaledHeight(Minecraft client) {
		return Math.round(height(client) * scale);
	}

	private String text(Minecraft client) {
		return switch (this) {
			case FPS -> "FPS  " + client.getFps();
			case CPS -> "CPS  " + Cps.left() + " | " + Cps.right();
			case PING -> "Ping  " + ping(client);
			case COORDS -> client.player == null
					? "XYZ  0 64 0"
					: "XYZ  " + client.player.getBlockX() + " " + client.player.getBlockY() + " " + client.player.getBlockZ();
			case COMBO -> "Combo  " + Combo.count();
			case ARMOR, KEYS -> "";
		};
	}

	/** Zeichnet das Element an seiner Position mit seiner Skalierung. */
	public void draw(GuiGraphics graphics, Minecraft client) {
		graphics.pose().pushMatrix();
		graphics.pose().translate((float) x, (float) y);
		graphics.pose().scale(scale, scale);
		if (this == ARMOR) {
			drawArmor(graphics, client);
		} else if (this == KEYS) {
			drawKeys(graphics, client);
		} else {
			int w = width(client);
			int h = height(client);
			graphics.fill(0, 0, w, h, PANEL_COLOR);
			graphics.fill(0, 0, 2, h, RlxClient.ACCENT);
			graphics.drawString(client.font, text(client), 8, 5, TEXT_COLOR, false);
		}
		graphics.pose().popMatrix();
	}

	private void drawKeys(GuiGraphics g, Minecraft c) {
		boolean play = c.screen == null && c.player != null;
		var o = c.options;
		key(g, c, 24, 0, 22, 22, "W", play && o.keyUp.isDown());
		key(g, c, 0, 24, 22, 22, "A", play && o.keyLeft.isDown());
		key(g, c, 24, 24, 22, 22, "S", play && o.keyDown.isDown());
		key(g, c, 48, 24, 22, 22, "D", play && o.keyRight.isDown());
		int y = 48;
		if (RlxConfig.keysMouse) {
			key(g, c, 0, y, 34, 22, "LMB", play && o.keyAttack.isDown());
			key(g, c, 36, y, 34, 22, "RMB", play && o.keyUse.isDown());
			y += 24;
		}
		if (RlxConfig.keysSpace) {
			boolean down = play && o.keyJump.isDown();
			key(g, c, 0, y, 70, 14, "", down);
			g.fill(35 - 15, y + 6, 35, y + 8, down ? 0xFFFFFFFF : RlxClient.ACCENT);
			g.fill(35, y + 6, 35 + 15, y + 8, down ? 0xFFFFFFFF : 0xFF4F8CFF);
		}
	}

	private void key(GuiGraphics g, Minecraft c, int x, int y, int w, int h, String label, boolean down) {
		g.fill(x, y, x + w, y + h, down ? RlxConfig.keysColor : PANEL_COLOR);
		if (!label.isEmpty()) {
			g.drawString(c.font, label, x + (w - c.font.width(label)) / 2, y + (h - 8) / 2, TEXT_COLOR, false);
		}
	}

	private void drawArmor(GuiGraphics graphics, Minecraft client) {
		int w = width(client);
		int h = height(client);
		graphics.fill(0, 0, w, h, PANEL_COLOR);
		graphics.fill(0, 0, 2, h, RlxClient.ACCENT);

		int rowY = 2;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack stack = client.player == null ? ItemStack.EMPTY : client.player.getItemBySlot(slot);
			if (!stack.isEmpty()) {
				graphics.renderItem(stack, 6, rowY);
				if (RlxConfig.armorDurability && stack.isDamageableItem()) {
					int max = stack.getMaxDamage();
					int left = max - stack.getDamageValue();
					graphics.drawString(client.font, String.valueOf(left), 6 + 16 + 4, rowY + 4, durabilityColor(left, max), false);
				}
			} else {
				// leerer Slot: kleine Platzhalter-Box, damit das Element immer sichtbar/greifbar bleibt
				graphics.fill(8, rowY + 4, 20, rowY + 14, 0x30FFFFFF);
			}
			rowY += ROW_HEIGHT;
		}
	}

	private static int durabilityColor(int left, int max) {
		if (max <= 0) {
			return TEXT_COLOR;
		}
		float ratio = (float) left / (float) max;
		if (ratio > 0.5f) {
			return 0xFF55FF55;
		}
		if (ratio > 0.25f) {
			return 0xFFFFFF55;
		}
		return 0xFFFF5555;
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
