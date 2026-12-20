package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.SpazzatriceEntity;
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
import net.minecraft.world.phys.AABB;

/**
 * Draws the street sweeper ({@link SpazzatriceModels}, made in Blockbench): the brushes turning, the beacon turning and the water spraying (the clip
 * «spazza»), always while it is about.
 */
public final class SpazzatriceRenderer extends EntityRenderer<SpazzatriceEntity, SpazzatriceRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("spazzatrice"), "main");
	private static final Identifier SKIN = TrapaniIds.id("textures/entity/pulizia/spazzatrice.png");

	public static final class State extends EntityRenderState {
		boolean down;
		float since, age;
		float yRot;
	}

	static final class Model extends EntityModel<State> {
		private final KeyframeAnimation sweep;

		Model(ModelPart root) {
			super(root);
			sweep = SpazzatriceModels.SPAZZATRICE_SPAZZA.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			sweep.apply((long) (state.age * 1000), 1f);
		}
	}

	private final Model model;

	public SpazzatriceRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER));
		shadowRadius = 0.9f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(SpazzatriceEntity truck, State state, float partial) {
		super.extractRenderState(truck, state, partial);
		state.down = truck.open();
		state.since = truck.sinceChange(partial);
		state.age = (truck.tickCount + partial) / 20f;
		state.yRot = truck.getYRot(partial);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		collector.submitModel(model, state, pose, SKIN, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(SpazzatriceEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(3.5, 0.5, 3.5);
	}
}
