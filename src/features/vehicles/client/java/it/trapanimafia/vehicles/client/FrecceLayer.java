package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** The hazard lights of a vehicle broken down (phase 16 [NC-71]): the amber of the indicators, blinking once a second, by day and by night (tools/gen_frecce.py). */
final class FrecceLayer extends RenderLayer<VehicleRenderState, VehicleModel> {
	private final VehicleRenderer vehicle;

	FrecceLayer(VehicleRenderer vehicle) {
		super(vehicle);
		this.vehicle = vehicle;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, VehicleRenderState state, float yRot, float xRot) {
		if (state.hazard && state.blink) {
			nodes.order(1).submitModel(getParentModel(), state, pose, RenderTypes.eyes(vehicle.aspetto(state).indicators()), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}
}
