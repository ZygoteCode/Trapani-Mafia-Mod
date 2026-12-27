package it.trapanimafia.personaggi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.client.AnimaleModel.Specie;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Draws the animals: the ewes, the ram, the lambs and the dog of the flocks (phase 20 [PV-38]), the cat, those the fire brigade is called for (phase 26 [VF-18]). */
public final class AnimaleRenderer extends EntityRenderer<AnimaleEntity, AnimaleRenderState> {
	private final AnimaleModel model;
	private final Specie kind;
	private final Identifier[] coats;

	AnimaleRenderer(EntityRendererProvider.Context context, Specie kind) {
		super(context);
		this.kind = kind;
		model = new AnimaleModel(context.bakeLayer(kind.layer()), kind);
		coats = new Identifier[kind.coats];
		for (int k = 0; k < coats.length; k++) {
			coats[k] = TrapaniIds.id("textures/entity/fauna/" + kind.id + (coats.length > 1 ? "_" + k : "") + ".png");
		}
		shadowRadius = kind.shadow;
	}

	@Override
	public AnimaleRenderState createRenderState() {
		return new AnimaleRenderState();
	}

	@Override
	public void extractRenderState(AnimaleEntity e, AnimaleRenderState state, float partial) {
		super.extractRenderState(e, state, partial);
		state.act = e.act();
		state.before = e.before();
		state.passage = e.passage(partial);
		state.clock = (long) ((e.tickCount + partial) * 50) + e.getId() * 733L % 6000;
		state.steps = e.steps(partial);
		state.pace = e.pace(partial);
		state.yRot = e.getYRot(partial);
		state.coat = e.look() & 3;
		state.lamb = e.is(AnimaleEntity.LAMB);
		state.ram = e.is(AnimaleEntity.RAM);
		state.trembling = e.is(AnimaleEntity.TREMA);
	}

	@Override
	public void submit(AnimaleRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		if (state.trembling) { // a shiver runs through it, stops, and begins again
			double strong = 0.011 * Math.clamp(0.4 + Math.sin(state.clock * 0.0021), 0.0, 1.0);
			pose.translate(Math.sin(state.clock * 0.071) * strong, 0, Math.cos(state.clock * 0.083) * strong);
		}
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		float size = kind == Specie.PECORA && state.lamb ? 0.58f : kind == Specie.PECORA && state.ram ? 1.08f : kind.size;
		pose.scale(-size, -size, size);
		pose.translate(0, -1.501, 0);
		collector.submitModel(model, state, pose, coats[state.coat % coats.length], state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
