package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** The lamps of a vehicle that is driven in the evening, at night or in the rain: they shine by themselves; the blue ones by day too. */
final class FariLayer extends RenderLayer<VehicleRenderState, VehicleModel> {
	private final VehicleRenderer vehicle;

	FariLayer(VehicleRenderer vehicle) {
		super(vehicle);
		this.vehicle = vehicle;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, VehicleRenderState state, float yRot, float xRot) {
		if (state.lights || state.siren) {
			nodes.order(1).submitModel(getParentModel(), state, pose, RenderTypes.eyes(vehicle.aspetto(state).lamps()), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}
}
