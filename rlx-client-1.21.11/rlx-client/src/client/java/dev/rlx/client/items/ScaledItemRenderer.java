package dev.rlx.client.items;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;

/** Zeichnet gedroppte Items in der eingestellten Groesse (nur bei dir, nur optisch). */
public class ScaledItemRenderer extends ItemEntityRenderer {
	private final Map<ItemEntityRenderState, Float> scales = new WeakHashMap<>();

	public ScaledItemRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public void extractRenderState(ItemEntity entity, ItemEntityRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		scales.put(state, ItemScale.factor(entity.getItem()));
	}

	@Override
	public void submit(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		Float f = scales.get(state);
		if (f == null || f == 1f) {
			super.submit(state, poseStack, collector, camera);
			return;
		}
		poseStack.pushPose();
		poseStack.scale(f, f, f);
		super.submit(state, poseStack, collector, camera);
		poseStack.popPose();
	}
}
