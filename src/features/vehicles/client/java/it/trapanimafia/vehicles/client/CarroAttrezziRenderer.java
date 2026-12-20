package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.CarroAttrezziEntity;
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
 * Draws the tow truck ({@link SoccorsoModels}, made in Blockbench): the amber bar always flashing, the bed that slides back and goes down when it is to
 * load (the clip «inclina» played up to where the bed rests on the road) and comes up again backwards.
 */
public final class CarroAttrezziRenderer extends EntityRenderer<CarroAttrezziEntity, CarroAttrezziRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("carro_attrezzi"), "main");
	private static final Identifier SKIN = TrapaniIds.id("textures/entity/soccorso/carro_attrezzi.png");
	/** Where «inclina» has the bed down and still, in seconds. */
	private static final float DOWN = 1.45f;

	public static final class State extends EntityRenderState {
		boolean down;
		float since, age;
		float yRot;
	}

	static final class Model extends EntityModel<State> {
		private final KeyframeAnimation flash, tilt;

		Model(ModelPart root) {
			super(root);
			flash = SoccorsoModels.CARRO_VIAGGIO.bake(root);
			tilt = SoccorsoModels.CARRO_INCLINA.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			flash.apply((long) (state.age * 1000), 1f);
			if (state.down) {
				tilt.apply((long) (Math.min(DOWN, state.since) * 1000), 1f);
			} else if (state.since < DOWN) {
				tilt.apply((long) (Math.max(0f, DOWN - state.since) * 1000), 1f);
			}
		}
	}

	private final Model model;

	public CarroAttrezziRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER));
		shadowRadius = 1.4f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CarroAttrezziEntity truck, State state, float partial) {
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
	protected AABB getBoundingBoxForCulling(CarroAttrezziEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(3.5, 0.5, 3.5);
	}
}
