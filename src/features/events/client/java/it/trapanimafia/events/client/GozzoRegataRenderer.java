package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.regata.Corsa;
import it.trapanimafia.events.regata.GozzoRegataEntity;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Draws a gozzo of the regatta ({@link RegataModels}, made in Blockbench) in the colours of its crew: rowing to the stroke of its own crew, still at the
 * start line, the oars raised by who has won; it rises and falls a little on the water.
 */
public final class GozzoRegataRenderer extends EntityRenderer<GozzoRegataEntity, GozzoRegataRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("gozzo_regata"), "main");
	private static final Identifier[] SKINS = new Identifier[Corsa.COLOURS.length];

	static {
		for (int k = 0; k < SKINS.length; k++) {
			SKINS[k] = TrapaniIds.id("textures/entity/regata/gozzo_regata_" + Corsa.COLOURS[k] + ".png");
		}
	}

	public static final class State extends EntityRenderState {
		int lane;
		Corsa.Atto act = Corsa.Atto.FERMO;
		long clock;
		float yRot;
	}

	/** The boat and its crew, one clip for each thing the crew does. */
	static final class Model extends EntityModel<State> {
		private final KeyframeAnimation still, stroke, party;

		Model(ModelPart root) {
			super(root);
			still = RegataModels.GOZZO_REGATA_FERMO.bake(root);
			stroke = RegataModels.GOZZO_REGATA_VOGA.bake(root);
			party = RegataModels.GOZZO_REGATA_FESTA.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			(switch (state.act) {
				case VOGA -> stroke;
				case FESTA -> party;
				case FERMO -> still;
			}).apply(state.clock, 1f);
		}
	}

	private final Model model;

	public GozzoRegataRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER));
		shadowRadius = 0;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GozzoRegataEntity boat, State state, float partial) {
		super.extractRenderState(boat, state, partial);
		state.lane = boat.lane();
		state.act = boat.act();
		// each crew has its own stroke
		state.clock = (long) ((boat.tickCount + partial) * 50) + boat.lane() * 311L;
		state.yRot = boat.getYRot(partial);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, 0.035 * Mth.sin(state.clock / 640f), 0);
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.rotateDegrees(Axis.ZP, 1.2f * Mth.sin(state.clock / 910f));
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		collector.submitModel(model, state, pose, SKINS[state.lane], state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	/** Six metres of boat and the oars out to the sides go well beyond the box. */
	@Override
	protected AABB getBoundingBoxForCulling(GozzoRegataEntity boat, float partial) {
		return super.getBoundingBoxForCulling(boat, partial).inflate(4, 1.5, 4);
	}
}
