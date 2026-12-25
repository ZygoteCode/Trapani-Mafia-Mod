package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.MeshParts;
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

	public static final class State extends EntityRenderState {
		boolean free, football;
		float spin;
	}

	static final class Model extends EntityModel<State> {
		Model(ModelPart root) {
			super(root);
		}
	}

	/** The two balls, round (tools/gen_palle.py), or the box of before for both; and their sheets. */
	private final Model model, football;
	private final Identifier skin, calcio;

	public PalloneRenderer(EntityRendererProvider.Context context) {
		super(context);
		ModelPart basket = MeshParts.carica(context.getResourceManager(), TrapaniIds.id("pallone")), foot = MeshParts.carica(context.getResourceManager(), TrapaniIds.id("pallone_calcio"));
		boolean boxes = basket == null || foot == null;
		model = new Model(boxes ? context.bakeLayer(LAYER) : basket);
		football = boxes ? model : new Model(foot);
		skin = TrapaniIds.id("textures/entity/basket/pallone" + (boxes ? ".png" : "_mesh.png"));
		calcio = TrapaniIds.id("textures/entity/basket/pallone_calcio" + (boxes ? ".png" : "_mesh.png"));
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
		collector.submitModel(state.football ? football : model, state, pose, state.football ? calcio : skin, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
