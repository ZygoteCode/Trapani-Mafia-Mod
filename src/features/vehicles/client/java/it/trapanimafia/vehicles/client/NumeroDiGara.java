package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.FormattedCharSequence;

/** The number of who runs the hill climb: black on a white square, on the two doors and on the bonnet of the small car (phase 12 [AE 26]). */
final class NumeroDiGara extends RenderLayer<VehicleRenderState, VehicleModel> {
	/** How far out the doors are, how high and how far along the middle of the number is; how high, how far along and how much it leans on the bonnet: pixels of the model. */
	private static final float OUT = 14.6f, HIGH = 9.6f, ALONG = -1, BONNET_Y = 13.5f, BONNET_Z = -18.5f, LEANS = 8;
	private static final int BLACK = 0xFF16181C, WHITE = 0xFFF6F4EC;
	private final Font font;

	NumeroDiGara(RenderLayerParent<VehicleRenderState, VehicleModel> parent, Font font) {
		super(parent);
		this.font = font;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, VehicleRenderState state, float yRot, float xRot) {
		FormattedCharSequence number = state.number;
		if (number == null || state.far) {
			return;
		}
		for (int side = -1; side <= 1; side += 2) {
			pose.pushPose();
			pose.translate(side * OUT / 16, (24 - HIGH) / 16, ALONG / 16);
			pose.rotate(Axis.YP.rotationDegrees(side > 0 ? -90 : 90));
			write(pose, nodes, number, light, 0.055f);
			pose.popPose();
		}
		pose.pushPose();
		pose.translate(0, (24 - BONNET_Y) / 16, BONNET_Z / 16);
		pose.rotate(Axis.XP.rotationDegrees(-90 + LEANS));
		write(pose, nodes, number, light, 0.06f);
		pose.popPose();
	}

	private void write(PoseStack pose, SubmitNodeCollector nodes, FormattedCharSequence number, int light, float scale) {
		int wide = font.width(number);
		pose.scale(scale, scale, scale);
		nodes.submitText(pose, -wide / 2f, -4, number, false, Font.DisplayMode.POLYGON_OFFSET, light, BLACK, WHITE, 0);
	}
}
