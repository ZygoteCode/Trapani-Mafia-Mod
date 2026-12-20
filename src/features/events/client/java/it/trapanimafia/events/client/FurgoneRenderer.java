package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.traslochi.FurgoneEntity;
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
 * Draws the removal van ({@link TraslochiModels}, made in Blockbench): the back doors swing open in a second when it has parked and close again before it
 * leaves; the clip «aperto» is played up to the moment the doors rest against the corners, and backwards to close them.
 */
public final class FurgoneRenderer extends EntityRenderer<FurgoneEntity, FurgoneRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("furgone_traslochi"), "main");
	private static final Identifier SKIN = TrapaniIds.id("textures/entity/traslochi/furgone_traslochi.png");
	/** Where the clip «aperto» has the doors open and still, in seconds; it loops after 1.5. */
	private static final float OPEN = 1.4f, SWING = 0.9f;

	public static final class State extends EntityRenderState {
		boolean open;
		float since;
		float yRot;
	}

	static final class Model extends EntityModel<State> {
		private final KeyframeAnimation shut, opening;

		Model(ModelPart root) {
			super(root);
			shut = TraslochiModels.FURGONE_CHIUSO.bake(root);
			opening = TraslochiModels.FURGONE_APERTO.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			if (state.open) {
				opening.apply((long) (Math.min(OPEN, state.since) * 1000), 1f);
			} else if (state.since < 1f) {
				opening.apply((long) (Math.max(0f, SWING * (1f - state.since)) * 1000), 1f);
			} else {
				shut.apply(0L, 1f);
			}
		}
	}

	private final Model model;

	public FurgoneRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER));
		shadowRadius = 1.4f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FurgoneEntity van, State state, float partial) {
		super.extractRenderState(van, state, partial);
		state.open = van.open();
		state.since = van.sinceChange(partial);
		state.yRot = van.getYRot(partial);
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

	/** Six metres of van go well beyond the box of the entity. */
	@Override
	protected AABB getBoundingBoxForCulling(FurgoneEntity van, float partial) {
		return super.getBoundingBoxForCulling(van, partial).inflate(3.5, 0.5, 3.5);
	}
}
