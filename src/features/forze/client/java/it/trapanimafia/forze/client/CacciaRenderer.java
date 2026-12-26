package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.CacciaEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;

/** Draws the white and orange jet of who is learning (tools/mezzi_aria.py, the third of its liveries): its wheels up, who teaches behind; in front the one drawn with it takes the place of who flies it, but not in their own eyes. */
public final class CacciaRenderer extends EntityRenderer<CacciaEntity, CacciaRenderer.State> {
	public static final class State extends EntityRenderState {
		float yRot, xRot, roll;
		/** Whether one looks out of it. */
		boolean dentro;
	}

	private final Corpo<State> model;

	public CacciaRenderer(EntityRendererProvider.Context context) {
		super(context);
		Identifier skin = TrapaniIds.id("textures/entity/mezzi/caccia_2.png");
		model = new Corpo<>(MeshParts.carica(context.getResourceManager(), TrapaniIds.id("caccia")), () -> new ModelPart(List.of(), Map.of()), "caccia", CacciaRenderer::moto, null, skin, skin, skin);
		shadowRadius = 0;
	}

	private static Mezzo.Moto<State> moto(ModelPart root) {
		if (!root.hasChild("body")) {
			return state -> {
			};
		}
		ModelPart body = root.getChild("body"), wheels = body.hasChild("carrello") ? body.getChild("carrello") : null, pilot = body.hasChild("pilota") ? body.getChild("pilota") : null;
		return state -> {
			if (wheels != null) {
				wheels.visible = false;
			}
			if (pilot != null) {
				pilot.visible = !state.dentro;
			}
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CacciaEntity jet, State state, float partial) {
		super.extractRenderState(jet, state, partial);
		state.yRot = jet.getYRot(partial);
		state.xRot = jet.getXRot(partial);
		state.roll = jet.roll(partial);
		Minecraft mc = Minecraft.getInstance();
		state.dentro = mc.player != null && mc.player.getVehicle() == jet && mc.options.getCameraType().isFirstPerson();
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.rotateDegrees(Axis.XP, -state.xRot);
		pose.rotateDegrees(Axis.ZP, -state.roll);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		model.disegna(state, 2, pose, collector, state.lightCoords, 1);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(CacciaEntity jet, float partial) {
		return super.getBoundingBoxForCulling(jet, partial).inflate(7, 4, 7);
	}
}
