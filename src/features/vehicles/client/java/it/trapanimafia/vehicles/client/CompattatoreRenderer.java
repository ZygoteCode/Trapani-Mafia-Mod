package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.CompattatoreEntity;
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
 * Draws the garbage truck ({@link RifiutiModels}, made in Blockbench): the amber bar always flashing, the lifter that takes a bin up over the hopper and
 * brings it down again (the clip «svuota», played once from when the lifter starts).
 */
public final class CompattatoreRenderer extends EntityRenderer<CompattatoreEntity, CompattatoreRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("compattatore"), "main");
	private static final Identifier SKIN = TrapaniIds.id("textures/entity/rifiuti/compattatore.png");
	/** How long the lifter takes, up and down, in seconds. */
	private static final float LIFT = 2.45f;

	public static final class State extends EntityRenderState {
		boolean down;
		float since, age;
		float yRot;
	}

	static final class Model extends EntityModel<State> {
		private final KeyframeAnimation flash, tilt;

		Model(ModelPart root) {
			super(root);
			flash = RifiutiModels.COMPATTATORE_VIAGGIO.bake(root);
			tilt = RifiutiModels.COMPATTATORE_SVUOTA.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			flash.apply((long) (state.age * 1000), 1f);
			if (state.down && state.since < LIFT) {
				tilt.apply((long) (state.since * 1000), 1f);
			}
		}
	}

	private final Model model;

	public CompattatoreRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER));
		shadowRadius = 1.4f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CompattatoreEntity truck, State state, float partial) {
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
	protected AABB getBoundingBoxForCulling(CompattatoreEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(3.5, 0.5, 3.5);
	}
}
