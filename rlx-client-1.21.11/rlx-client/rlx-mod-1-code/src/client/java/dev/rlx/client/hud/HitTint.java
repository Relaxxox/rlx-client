package dev.rlx.client.hud;

import com.mojang.blaze3d.platform.NativeImage;
import dev.rlx.client.RlxConfig;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Faerbt die rote Treffer-Farbe von Spielern und Mobs um (Overlay-Textur von Minecraft). */
public final class HitTint {
	private static final int VANILLA = 0xFF0000;
	private static int applied = -1;
	private static DynamicTexture texture;
	private static boolean failed;

	private HitTint() {
	}

	public static void tick(Minecraft client) {
		if (failed || client.gameRenderer == null) {
			return;
		}
		int want = RlxConfig.hitFlash ? (RlxConfig.hitColor & 0xFFFFFF) : VANILLA;
		if (want == applied) {
			return;
		}
		try {
			if (texture == null) {
				texture = find(client.gameRenderer);
			}
			if (texture == null) {
				failed = true;
				return;
			}
			NativeImage img = texture.getPixels();
			if (img == null) {
				failed = true;
				return;
			}
			int argb = (178 << 24) | want;
			for (int y = 0; y < 8; y++) {
				for (int x = 0; x < 16; x++) {
					img.setPixel(x, y, argb);
				}
			}
			texture.upload();
			applied = want;
		} catch (Throwable t) {
			failed = true;
		}
	}

	/** Sucht die Overlay-Textur ueber den Feldtyp, damit keine Feldnamen noetig sind. */
	private static DynamicTexture find(GameRenderer renderer) throws Exception {
		OverlayTexture overlay = null;
		for (Field f : GameRenderer.class.getDeclaredFields()) {
			if (f.getType() == OverlayTexture.class) {
				f.setAccessible(true);
				overlay = (OverlayTexture) f.get(renderer);
				break;
			}
		}
		if (overlay == null) {
			return null;
		}
		for (Field f : OverlayTexture.class.getDeclaredFields()) {
			if (f.getType() == DynamicTexture.class) {
				f.setAccessible(true);
				return (DynamicTexture) f.get(overlay);
			}
		}
		return null;
	}
}
