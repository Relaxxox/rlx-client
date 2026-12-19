package dev.rlx.client.mixin;

import dev.rlx.client.hud.Freelook;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freelook: Die Kamera nutzt beim Aufbau die freie Blickrichtung, das Spielermodell bleibt gesperrt. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Inject(method = "setup", at = @At("HEAD"), require = 0)
	private void rlx$begin(CallbackInfo ci) {
		Freelook.cameraBegin();
	}

	@Inject(method = "setup", at = @At("TAIL"), require = 0)
	private void rlx$end(CallbackInfo ci) {
		Freelook.cameraEnd();
	}
}
