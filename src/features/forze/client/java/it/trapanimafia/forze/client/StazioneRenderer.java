package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.Inseguimento.Punta;
import it.trapanimafia.forze.Stazione;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;

/** Draws the trailer one follows a model aeroplane from (tools/mezzi_poligono.py): the seat turns with the yoke, the tubes rise in it. */
public final class StazioneRenderer extends EntityRenderer<Stazione, StazioneRenderer.State> {
	public static final class State extends EntityRenderState {
		float yRot, giro, alza;
	}

	private final Corpo<State> model;

	public StazioneRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Corpo<>(MeshParts.carica(context.getResourceManager(), TrapaniIds.id("stazione")), () -> new ModelPart(List.of(), Map.of()), "stazione", StazioneRenderer::moto, null, TrapaniIds.id("textures/entity/mezzi/stazione_0.png"));
		shadowRadius = 1.1f;
	}

	private static Mezzo.Moto<State> moto(ModelPart root) {
		if (!root.hasChild("body")) {
			return state -> {
			};
		}
		ModelPart turns = root.getChild("body").getChild("torre"), rises = turns.getChild("tubo");
		return state -> {
			turns.yRot += (float) Math.toRadians(state.giro);
			rises.xRot -= (float) Math.toRadians(state.alza);
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(Stazione it, State state, float partial) {
		super.extractRenderState(it, state, partial);
		Punta p = it.punta(partial);
		state.yRot = it.getYRot(partial);
		state.giro = p.giro();
		state.alza = p.alza();
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		model.disegna(state, 0, pose, collector, state.lightCoords, 1);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(Stazione it, float partial) {
		return super.getBoundingBoxForCulling(it, partial).inflate(2.5, 1.5, 2.5);
	}
}
