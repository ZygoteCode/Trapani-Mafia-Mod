package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** The hazard lights of a vehicle broken down (phase 16 [NC-71]): the amber of the indicators, blinking once a second, by day and by night (tools/gen_frecce.py). */
final class FrecceLayer extends EyesLayer<VehicleRenderState, VehicleModel> {
	private final RenderType lamps;

	FrecceLayer(RenderLayerParent<VehicleRenderState, VehicleModel> parent, net.minecraft.resources.Identifier sheet) {
		super(parent);
		lamps = RenderTypes.eyes(sheet);
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, VehicleRenderState state, float yRot, float xRot) {
		if (state.hazard && state.blink) {
			super.submit(pose, nodes, light, state, yRot, xRot);
		}
	}

	@Override
	public RenderType renderType() {
		return lamps;
	}
}
