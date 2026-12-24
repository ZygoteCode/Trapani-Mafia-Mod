package it.trapanimafia.arredi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.arredi.GozzoEntity;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AbstractBoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.BoatRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Draws a gozzo with the paint of its kind: the hull of free faces with its planks and its ribs (tools/mezzi_acqua.py), or that of boxes ({@link GozzoModel}) when it is not there. */
final class GozzoRenderer extends AbstractBoatRenderer {
	private final EntityModel<BoatRenderState> model;
	private final Model.Simple water;

	GozzoRenderer(EntityRendererProvider.Context context, String colour) {
		this(context, colour, MeshParts.carica(context.getResourceManager(), TrapaniIds.id("gozzo")));
	}

	private GozzoRenderer(EntityRendererProvider.Context context, String colour, ModelPart mesh) {
		super(context, TrapaniIds.id(mesh == null ? "textures/entity/gozzo_" + colour + ".png" : "textures/entity/mezzi/gozzo_" + List.of(GozzoEntity.COLOURS).indexOf(colour) + ".png"));
		model = new GozzoModel(mesh == null ? context.bakeLayer(GozzoModel.LAYER) : mesh);
		water = new Model.Simple(context.bakeLayer(GozzoModel.WATER), texture -> RenderTypes.waterMask());
	}

	@Override
	protected EntityModel<BoatRenderState> model() {
		return model;
	}

	@Override
	protected void submitTypeAdditions(BoatRenderState state, PoseStack pose, SubmitNodeCollector collector, int light) {
		if (!state.isUnderWater) {
			collector.submitModel(water, Unit.INSTANCE, pose, texture, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}

	/** The hull is longer than its square box. */
	@Override
	protected AABB getBoundingBoxForCulling(AbstractBoat boat, float partial) {
		return super.getBoundingBoxForCulling(boat, partial).inflate(2, 0.6, 2);
	}
}
