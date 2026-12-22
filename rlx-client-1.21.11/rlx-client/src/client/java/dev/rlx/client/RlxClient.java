package dev.rlx.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.rlx.client.hud.RlxHud;
import dev.rlx.client.screen.HudEditorScreen;
import dev.rlx.client.screen.PauseMenuHook;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RlxClient implements ClientModInitializer {
	public static final String MOD_ID = "rlxclient";
	public static final Logger LOGGER = LoggerFactory.getLogger("RLX Client");

	/** Akzentfarbe des Clients (ARGB). */
	public static final int ACCENT = 0xFF7C5CFF;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static KeyMapping openMenuKey;
	private static KeyMapping clipKey;

	public static KeyMapping clipKey() {
		return clipKey;
	}

	public static KeyMapping menuKey() {
		return openMenuKey;
	}

	@Override
	public void onInitializeClient() {
		RlxConfig.load();
		StyleManager.register();
		DropProtection.register();
		dev.rlx.client.hud.ItemCounter.register();
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(net.minecraft.world.entity.EntityType.ITEM,
				dev.rlx.client.items.ScaledItemRenderer::new);

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.rlxclient.open_menu",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_RSHIFT,
				category
		));

		clipKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.rlxclient.clips",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_F8,
				category
		));

		RlxFeature.register(category);
		RlxHud.register();
		PauseMenuHook.register();

		ClientTickEvents.START_CLIENT_TICK.register(dev.rlx.client.hud.Freelook::start);
		ClientTickEvents.END_CLIENT_TICK.register(dev.rlx.client.hud.Freelook::end);

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			// nur eigene Angriffe zaehlen (im Einzelspieler feuert das Ereignis auch fuer den Server)
			if (player instanceof LocalPlayer && entity instanceof LivingEntity) {
				dev.rlx.client.hud.Combo.onHit();
			}
			return InteractionResult.PASS;
		});

		ClientLifecycleEvents.CLIENT_STOPPING.register(RlxFeature::restore);
		ClientLifecycleEvents.CLIENT_STOPPING.register(dev.rlx.client.hud.Clips::onStopping);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			RlxFeature.tick(client);
			dev.rlx.client.hud.HitTint.tick(client);
			dev.rlx.client.hud.ParticleFilter.tick(client);
			while (clipKey.consumeClick()) {
				dev.rlx.client.hud.Clips.toggle(client);
			}
			while (openMenuKey.consumeClick()) {
				client.setScreen(new HudEditorScreen(client.screen));
			}
		});

		LOGGER.info("RLX Client geladen");
	}
}
