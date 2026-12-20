package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.CestelloEntity;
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
 * Draws the truck of the electricians ({@link CestelloModels}, made in Blockbench): the beacon always turning, the boom that unfolds up to the lamp once it
 * is up (the clip «sale», played once and held at its end).
 */
public final class CestelloRenderer extends EntityRenderer<CestelloEntity, CestelloRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("cestello"), "main");
	private static final Identifier SKIN = TrapaniIds.id("textures/entity/luci/cestello.png"), GREEN = TrapaniIds.id("textures/entity/luci/cestello_verde.png");

	public static final class State extends EntityRenderState {
		boolean down, green;
		float since, age;
		float yRot;
	}

	static final class Model extends EntityModel<State> {
		private final KeyframeAnimation still, up;

		Model(ModelPart root) {
			super(root);
			still = CestelloModels.CESTELLO_FERMO.bake(root);
			up = CestelloModels.CESTELLO_SALE.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			if (state.down) {
				up.apply((long) (Math.min(state.since, 5.9f) * 1000), 1f); // once, held at the lamp
			} else {
				still.apply((long) (state.age * 1000), 1f);
			}
		}
	}

	private final Model model;

	public CestelloRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER));
		shadowRadius = 1.4f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CestelloEntity truck, State state, float partial) {
		super.extractRenderState(truck, state, partial);
		state.down = truck.open();
		state.green = truck.green();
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
		collector.submitModel(model, state, pose, state.green ? GREEN : SKIN, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(CestelloEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(3.5, 0.5, 3.5);
	}
}
