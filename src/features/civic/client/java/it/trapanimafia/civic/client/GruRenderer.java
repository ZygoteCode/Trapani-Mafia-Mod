package it.trapanimafia.civic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.civic.edilizia.GruEntity;
import it.trapanimafia.core.TrapaniIds;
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

/**
 * Draws the tower crane of a restoration ({@link GruModels}, made in Blockbench) and moves it by hand: the jib slews slowly to one side and back, the trolley
 * runs along it, the hook goes down and up; each crane on its own rhythm.
 */
public final class GruRenderer extends EntityRenderer<GruEntity, GruRenderer.State> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("gru"), "main");
	private static final Identifier SKIN = TrapaniIds.id("textures/entity/cantiere/gru.png");

	public static final class State extends EntityRenderState {
		float clock;
		float yRot;
		int seed;
	}

	private final ModelPart root, rotore, carrello, fune, gancio;
	private final float trolleyZ, hookY;

	public GruRenderer(EntityRendererProvider.Context context) {
		super(context);
		root = context.bakeLayer(LAYER);
		rotore = root.getChild("gru").getChild("rotore");
		carrello = rotore.getChild("carrello");
		fune = carrello.getChild("fune");
		gancio = carrello.getChild("gancio");
		trolleyZ = carrello.z;
		hookY = gancio.y;
		shadowRadius = 1.2f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GruEntity crane, State state, float partial) {
		super.extractRenderState(crane, state, partial);
		state.clock = crane.tickCount + partial;
		state.yRot = crane.getYRot(partial);
		state.seed = crane.getId();
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		float t = state.clock / 20f + (state.seed % 97) * 3.1f;
		// the jib goes fifty degrees to one side and comes back, with a pause at each end
		float swing = Mth.sin(t * Mth.TWO_PI / 96f);
		rotore.yRot = Mth.DEG_TO_RAD * 50f * Math.signum(swing) * (float) Math.pow(Math.abs(swing), 0.6);
		carrello.z = trolleyZ + 110f * Mth.sin(t * Mth.TWO_PI / 41f);
		float rope = 16f + 170f * (0.5f + 0.5f * Mth.sin(t * Mth.TWO_PI / 27f));
		fune.yScale = rope / 16f;
		gancio.y = hookY + rope - 16f;
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		collector.submitModelPart(root, pose, RenderTypes.entityCutout(SKIN), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	/** Thirty metres of jib and as many of mast go well beyond the box of the entity. */
	@Override
	protected AABB getBoundingBoxForCulling(GruEntity crane, float partial) {
		return super.getBoundingBoxForCulling(crane, partial).inflate(34, 0, 34).expandTowards(0, 30, 0);
	}
}
