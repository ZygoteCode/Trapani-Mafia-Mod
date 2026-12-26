package it.trapanimafia.sanita.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.sanita.BarellaEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;

/** Draws the stretcher (tools/mezzi_118.py): the bed goes up and down, and the legs fold under it as it does; the blanket and the belts when somebody lies on it. */
public final class BarellaRenderer extends EntityRenderer<BarellaEntity, BarellaRenderer.State> {
	public static final class State extends EntityRenderState {
		float yRot, alto;
		boolean visibile, coperta;
	}

	/** How high the mattress of the model is, in blocks; how far the legs turn when the bed is all the way down, in radians. */
	private static final float MODELLO = 0.94f, PIEGA = 1.02f;

	private final Corpo<State> model;

	public BarellaRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Corpo<>(MeshParts.carica(context.getResourceManager(), TrapaniIds.id("barella")), () -> new ModelPart(List.of(), Map.of()), "barella", BarellaRenderer::moto, null, TrapaniIds.id("textures/entity/mezzi/barella_0.png"));
		shadowRadius = 0.4f;
	}

	/** How much the legs fold for a height of the bed, 0 to 1. Pure. */
	static float piega(float alto) {
		return Math.clamp((MODELLO - alto) / (MODELLO - BarellaEntity.Come.BASSA.alto), 0f, 1f);
	}

	private static Mezzo.Moto<State> moto(ModelPart root) {
		if (!root.hasChild("body")) {
			return state -> {
			};
		}
		ModelPart body = root.getChild("body"), bed = body.getChild("lettino"), ahead = body.getChild("gamba_a"), behind = body.getChild("gamba_b"), blanket = bed.getChild("coperta");
		return state -> {
			float down = (MODELLO - state.alto) * 16, fold = piega(state.alto);
			bed.y += down;
			ahead.y += down;
			behind.y += down;
			ahead.xRot -= PIEGA * fold;
			behind.xRot += PIEGA * fold;
			blanket.visible = state.coperta;
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(BarellaEntity bed, State state, float partial) {
		super.extractRenderState(bed, state, partial);
		state.yRot = bed.getYRot(partial);
		state.alto = bed.alto(partial);
		state.visibile = bed.visibile();
		state.coperta = bed.coperta();
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.visibile) {
			pose.pushPose();
			pose.rotateDegrees(Axis.YP, 180 - state.yRot);
			pose.scale(-1, -1, 1);
			pose.translate(0, -1.501, 0);
			model.disegna(state, 0, pose, collector, state.lightCoords, 1);
			pose.popPose();
		}
		super.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(BarellaEntity bed, float partial) {
		return super.getBoundingBoxForCulling(bed, partial).inflate(1, 1, 1);
	}
}
