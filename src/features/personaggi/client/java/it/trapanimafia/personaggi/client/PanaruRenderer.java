package it.trapanimafia.personaggi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.vita.PanaruEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Draws the basket that comes down from a balcony, its rope as long as it takes to the hands that hold it. */
public final class PanaruRenderer extends EntityRenderer<PanaruEntity, PanaruRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("panaru_corda"), "main");
	private static final Identifier TEXTURE = TrapaniIds.id("textures/entity/personaggi/panaru_corda.png");
	/** The model is 14 pixels to the top of its handle, and the rope in it a block long. */
	private static final float SCALE = 0.62f, HANDLE = 14 / 16f;

	/** What is drawn in one frame. */
	public static final class State extends EntityRenderState {
		private float rope, clock;
		private PanaruEntity.Inside inside = PanaruEntity.Inside.NOTHING;
	}

	private final ModelPart root, basket, rope;

	public PanaruRenderer(EntityRendererProvider.Context context) {
		super(context);
		root = context.bakeLayer(LAYER);
		basket = root.getChild("cesto");
		rope = root.getChild("corda");
		shadowRadius = 0.25f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PanaruEntity entity, State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.rope = (float) Math.max(0, entity.top() - state.y - HANDLE * SCALE);
		state.clock = entity.tickCount + partialTick;
		state.inside = entity.inside();
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		// it swings from the hands: the longer the rope, the wider
		float swing = Math.min(4f, 1 + state.rope * 0.5f);
		pose.translate(0, HANDLE * SCALE + state.rope, 0);
		pose.rotateDegrees(Axis.ZP, Mth.sin(state.clock * 0.06f) * swing);
		pose.rotateDegrees(Axis.XP, Mth.cos(state.clock * 0.047f) * swing * 0.6f);
		pose.translate(0, -HANDLE * SCALE - state.rope, 0);
		pose.scale(-SCALE, -SCALE, SCALE);
		pose.translate(0, -1.5f, 0);
		basket.getChild("biglietto").visible = state.inside == PanaruEntity.Inside.NOTE;
		basket.getChild("roba").visible = state.inside == PanaruEntity.Inside.THINGS;
		rope.yScale = state.rope / SCALE;
		rope.visible = state.rope > 0.02f;
		collector.submitModelPart(root, pose, RenderTypes.entityCutout(TEXTURE), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	/** The rope is seen also when the basket is not. */
	@Override
	protected AABB getBoundingBoxForCulling(PanaruEntity entity, float partialTick) {
		return super.getBoundingBoxForCulling(entity, partialTick).expandTowards(0, Math.max(0, entity.top() - entity.getY()), 0);
	}
}
