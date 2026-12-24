package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** The glass of a vehicle made of free faces, after its body (phase 15 [NC3-203]): only these few faces are of the kind one sees through. From the seat one looks out without it. */
final class VetriLayer extends RenderLayer<VehicleRenderState, VehicleModel> {
	private final VehicleRenderer vehicle;

	VetriLayer(VehicleRenderer vehicle) {
		super(vehicle);
		this.vehicle = vehicle;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, VehicleRenderState state, float yRot, float xRot) {
		VehicleRenderer.Aspetto look = vehicle.aspetto(state);
		if (look.glass() != null && !state.occupantView) {
			nodes.submitModel(look.glass(), state, pose, RenderTypes.entityTranslucent(look.skin(state)), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}
}
