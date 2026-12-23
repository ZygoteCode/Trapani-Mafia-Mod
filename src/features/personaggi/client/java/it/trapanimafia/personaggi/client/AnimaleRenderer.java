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

/** Draws the ewes, the ram, the lambs and the dog of the flocks (phase 20 [PV-38]). */
public final class AnimaleRenderer extends EntityRenderer<AnimaleEntity, AnimaleRenderState> {
	private static final Identifier[] COATS = new Identifier[4];
	private static final Identifier[] CATS = new Identifier[4];
	private static final Identifier DOG = TrapaniIds.id("textures/entity/fauna/cane_mannara.png");

	static {
		for (int k = 0; k < COATS.length; k++) {
			CATS[k] = TrapaniIds.id("textures/entity/fauna/gatto_" + k + ".png");
			COATS[k] = TrapaniIds.id("textures/entity/fauna/pecora_" + k + ".png");
		}
	}

	private final AnimaleModel model;
	private final Specie kind;

	AnimaleRenderer(EntityRendererProvider.Context context, Specie kind) {
		super(context);
		this.kind = kind;
		model = new AnimaleModel(context.bakeLayer(kind == Specie.GATTO ? AnimaleModel.GATTO : kind == Specie.CANE ? AnimaleModel.CANE : AnimaleModel.PECORA), kind);
		shadowRadius = kind == Specie.GATTO ? 0.2f : 0.42f;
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
	}

	@Override
	public void submit(AnimaleRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		float size = kind == Specie.GATTO ? 0.55f : state.lamb ? 0.58f : state.ram ? 1.08f : 0.94f;
		pose.scale(-size, -size, size);
		pose.translate(0, -1.501, 0);
		collector.submitModel(model, state, pose, kind == Specie.GATTO ? CATS[state.coat] : kind == Specie.CANE ? DOG : COATS[state.coat], state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
