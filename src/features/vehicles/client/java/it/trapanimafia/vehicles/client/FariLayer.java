package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** The lamps of a vehicle that is driven in the evening, at night or in the rain: they shine by themselves. */
final class FariLayer extends EyesLayer<VehicleRenderState, VehicleModel> {
	private final RenderType lamps;

	FariLayer(RenderLayerParent<VehicleRenderState, VehicleModel> parent, net.minecraft.resources.Identifier sheet) {
		super(parent);
		lamps = RenderTypes.eyes(sheet);
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, VehicleRenderState state, float yRot, float xRot) {
		if (state.lights || state.siren) {
			super.submit(pose, nodes, light, state, yRot, xRot);
		}
	}

	@Override
	public RenderType renderType() {
		return lamps;
	}
}
