package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.BattelloEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;

/** Draws the grey boat of who learns to sail: the engine turns with the tiller, the bow comes up with the speed; nobody is drawn in it but who is in it. */
public final class BattelloRenderer extends EntityRenderer<BattelloEntity, BattelloRenderer.State> {
	public static final class State extends EntityRenderState {
		float yRot, giri, scia, sterzo, age;
	}

	private final Corpo<State> model;

	public BattelloRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Corpo<>(MeshParts.carica(context.getResourceManager(), TrapaniIds.id("battello")), () -> new ModelPart(List.of(), Map.of()), "battello", BattelloRenderer::moto, null, TrapaniIds.id("textures/entity/mezzi/battello_0.png"));
		shadowRadius = 0;
	}

	private static Mezzo.Moto<State> moto(ModelPart root) {
		if (!root.hasChild("body")) {
			return state -> {
			};
		}
		ModelPart body = root.getChild("body"), engine = body.getChild("motore"), screw = engine.getChild("elica"), wheel = body.getChild("timone");
		List<ModelPart> hidden = java.util.stream.Stream.of("pilota", "soccorritore", "lampo_destro", "lampo_sinistro").filter(body::hasChild).map(body::getChild).toList();
		return state -> {
			hidden.forEach(p -> p.visible = false);
			engine.yRot = state.sterzo * 0.5f;
			wheel.zRot = state.sterzo * 1.4f;
			screw.zRot = state.giri * 3;
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(BattelloEntity boat, State state, float partial) {
		super.extractRenderState(boat, state, partial);
		state.yRot = boat.getYRot(partial);
		state.giri = boat.giri(partial);
		state.scia = boat.scia(partial);
		state.sterzo = Math.clamp(Mth.wrapDegrees(boat.yRotO - boat.getYRot()) * 0.25f, -1, 1);
		state.age = (boat.tickCount + partial) / 20f;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, 0.03 * Mth.sin(state.age * 1.7f), 0);
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.rotateDegrees(Axis.XP, 5.5f * state.scia + 0.8f * Mth.sin(state.age * 1.3f));
		pose.rotateDegrees(Axis.ZP, 1.4f * Mth.sin(state.age * 1.1f) + 7 * state.sterzo * state.scia);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		model.disegna(state, 0, pose, collector, state.lightCoords, 1);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(BattelloEntity boat, float partial) {
		return super.getBoundingBoxForCulling(boat, partial).inflate(2.4, 1.8, 2.4);
	}
}
