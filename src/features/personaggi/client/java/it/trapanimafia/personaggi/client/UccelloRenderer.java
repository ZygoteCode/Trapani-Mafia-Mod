package it.trapanimafia.personaggi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.fauna.Atto;
import it.trapanimafia.personaggi.fauna.UccelloEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Draws the flamingos and the gulls: at their true size, leaning into the turns, the young ones still grey. */
public final class UccelloRenderer extends EntityRenderer<UccelloEntity, UccelloRenderState> {
	private static final Identifier PINK = TrapaniIds.id("textures/entity/fauna/fenicottero.png"), YOUNG = TrapaniIds.id("textures/entity/fauna/fenicottero_giovane.png"),
			GULL = TrapaniIds.id("textures/entity/fauna/gabbiano.png");
	/** The models are drawn at 32 pixels to the metre, the game has 16. */
	private static final float SCALE = 0.5f;

	private final UccelloModel model;
	private final boolean gull;
	/** The height about which it leans, in blocks. */
	private final float middle;

	private UccelloRenderer(EntityRendererProvider.Context context, boolean gull) {
		super(context);
		this.gull = gull;
		model = gull ? UccelloModel.gabbiano(context.bakeLayer(UccelloModel.GABBIANO)) : UccelloModel.fenicottero(context.bakeLayer(UccelloModel.FENICOTTERO));
		middle = gull ? 0.2f : 0.84f;
		shadowRadius = gull ? 0.18f : 0.28f;
	}

	public static UccelloRenderer fenicottero(EntityRendererProvider.Context context) {
		return new UccelloRenderer(context, false);
	}

	public static UccelloRenderer gabbiano(EntityRendererProvider.Context context) {
		return new UccelloRenderer(context, true);
	}

	@Override
	public UccelloRenderState createRenderState() {
		return new UccelloRenderState();
	}

	@Override
	public void extractRenderState(UccelloEntity bird, UccelloRenderState state, float partial) {
		super.extractRenderState(bird, state, partial);
		state.act = bird.act();
		state.before = bird.before();
		state.passage = bird.passage(partial);
		state.clock = (long) ((bird.tickCount + partial) * 50) + bird.getId() * 733L % 6000;
		state.steps = bird.steps(partial);
		state.pace = bird.pace(partial);
		state.yRot = bird.getYRot(partial);
		state.roll = bird.roll(partial);
		state.tilt = bird.tilt(partial);
		state.young = bird.young();
	}

	@Override
	public void submit(UccelloRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		if (state.act == Atto.NUOTA) {
			pose.translate(0, 0.02 * Mth.sin(state.clock / 600f) - 0.14, 0); // up and down on the water, as deep as a gull sits in it
		}
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		if (state.roll != 0 || state.tilt != 0) {
			pose.translate(0, middle, 0);
			pose.rotateDegrees(Axis.ZP, -state.roll);
			pose.rotateDegrees(Axis.XP, state.tilt);
			pose.translate(0, -middle, 0);
		}
		pose.scale(-SCALE, -SCALE, SCALE);
		pose.translate(0, -1.501, 0);
		collector.submitModel(model, state, pose, gull ? GULL : state.young ? YOUNG : PINK, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	/** The neck, the legs and the wings go beyond the box. */
	@Override
	protected AABB getBoundingBoxForCulling(UccelloEntity bird, float partial) {
		return super.getBoundingBoxForCulling(bird, partial).inflate(gull ? 0.7 : 1.1, 0.5, gull ? 0.7 : 1.1);
	}
}
