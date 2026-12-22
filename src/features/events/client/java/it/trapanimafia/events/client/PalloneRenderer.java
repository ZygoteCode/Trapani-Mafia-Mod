package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.basket.PalloneEntity;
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

/** The ball in the air or on the floor, turning on itself; in a player's hands it is drawn by his model and not here. */
public final class PalloneRenderer extends EntityRenderer<PalloneEntity, PalloneRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("pallone"), "main");
	private static final Identifier SKIN = TrapaniIds.id("textures/entity/basket/pallone.png"), CALCIO = TrapaniIds.id("textures/entity/basket/pallone_calcio.png");

	public static final class State extends EntityRenderState {
		boolean free, football;
		float spin;
	}

	static final class Model extends EntityModel<State> {
		Model(ModelPart root) {
			super(root);
		}
	}

	private final Model model;

	public PalloneRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Model(context.bakeLayer(LAYER));
		shadowRadius = 0.12f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PalloneEntity ball, State state, float partial) {
		super.extractRenderState(ball, state, partial);
		state.free = ball.free();
		state.football = ball.calcio();
		state.spin = (ball.tickCount + partial) * 24;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.free) {
			return;
		}
		pose.pushPose();
		pose.translate(0, 0.16, 0);
		pose.rotateDegrees(Axis.XP, state.spin);
		pose.translate(0, -0.16, 0);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		collector.submitModel(model, state, pose, state.football ? CALCIO : SKIN, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
