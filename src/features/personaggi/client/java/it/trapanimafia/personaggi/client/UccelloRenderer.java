package it.trapanimafia.personaggi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.fauna.Atto;
import it.trapanimafia.personaggi.fauna.Specie;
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
	/** Its size beside the flamingo it has the bones of, and its sheet; the sheet of the flamingo when the one of free faces is not there. */
	private final float small;
	private final Identifier sheet, youngSheet;
	/** The height about which it leans, in blocks. */
	private final float middle;

	private UccelloRenderer(EntityRendererProvider.Context context, Specie kind) {
		super(context);
		gull = kind == null;
		small = gull ? 1 : kind.scala;
		net.minecraft.client.model.geom.ModelPart free = gull ? null : it.trapanimafia.client.mesh.MeshParts.carica(context.getResourceManager(), TrapaniIds.id(kind.id));
		if (gull) {
			model = UccelloModel.gabbiano(context.bakeLayer(UccelloModel.GABBIANO));
		} else if (kind == Specie.FENICOTTERO || free == null) {
			model = UccelloModel.fenicottero(free == null ? context.bakeLayer(UccelloModel.FENICOTTERO) : free);
		} else {
			model = UccelloModel.trampoliere(free, kind == Specie.SPATOLA || kind == Specie.AVOCETTA);
		}
		sheet = gull ? GULL : free == null ? PINK : TrapaniIds.id("textures/entity/fauna/nuovi/" + kind.id + ".png");
		youngSheet = free == null || kind != Specie.FENICOTTERO ? YOUNG : TrapaniIds.id("textures/entity/fauna/nuovi/fenicottero_giovane.png");
		middle = gull ? 0.2f : 0.84f * small;
		shadowRadius = gull ? 0.18f : 0.28f * small;
	}

	public static UccelloRenderer trampoliere(EntityRendererProvider.Context context, Specie kind) {
		return new UccelloRenderer(context, kind);
	}

	public static UccelloRenderer fenicottero(EntityRendererProvider.Context context) {
		return new UccelloRenderer(context, Specie.FENICOTTERO);
	}

	public static UccelloRenderer gabbiano(EntityRendererProvider.Context context) {
		return new UccelloRenderer(context, null);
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
		pose.scale(-SCALE * small, -SCALE * small, SCALE * small);
		pose.translate(0, -1.501, 0);
		collector.submitModel(model, state, pose, state.young ? youngSheet : sheet, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	/** The neck, the legs and the wings go beyond the box. */
	@Override
	protected AABB getBoundingBoxForCulling(UccelloEntity bird, float partial) {
		return super.getBoundingBoxForCulling(bird, partial).inflate(gull ? 0.7 : 1.1, 0.5, gull ? 0.7 : 1.1);
	}
}
