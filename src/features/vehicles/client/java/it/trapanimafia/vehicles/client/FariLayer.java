package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** The lamps of a vehicle that is driven in the evening, at night or in the rain: they shine by themselves. */
final class FariLayer extends EyesLayer<VehicleRenderState, VehicleModel> {
	private final RenderType lamps;

	FariLayer(RenderLayerParent<VehicleRenderState, VehicleModel> parent, VehicleType kind) {
		super(parent);
		lamps = RenderTypes.eyes(TrapaniIds.id("textures/entity/veicolo/" + kind.id() + "_luci.png"));
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, VehicleRenderState state, float yRot, float xRot) {
		if (state.lights) {
			super.submit(pose, nodes, light, state, yRot, xRot);
		}
	}

	@Override
	public RenderType renderType() {
		return lamps;
	}
}
