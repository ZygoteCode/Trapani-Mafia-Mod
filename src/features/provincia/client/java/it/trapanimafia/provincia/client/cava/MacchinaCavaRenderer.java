package it.trapanimafia.provincia.client.cava;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.provincia.cava.MacchinaCavaEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Draws the machines of the quarry (tools/mezzi_cava.py, and the excavator of the road works, larger): the great wheel turns and the beads run along the wire; the arm digs, turns and lets go;
 * the loader goes with its block from the row to the lorry, puts it down and comes back without. Each on its own clock, so that everybody sees the same.
 */
public final class MacchinaCavaRenderer extends EntityRenderer<MacchinaCavaEntity, MacchinaCavaRenderer.State> {
	private static final String[] MESH = {"tagliatrice_filo", "escavatore", "pala_gommata"};
	/** The beads are six pixels from one to the next; the excavator of the roads is one of three tonnes, this one of twenty. */
	private static final float PERLE = 6, GRANDE = 1.75f;

	public static final class State extends EntityRenderState {
		int quale;
		boolean lavora;
		float yRot, clock;
	}

	private final Corpo<State>[] bodies;

	@SuppressWarnings("unchecked")
	public MacchinaCavaRenderer(EntityRendererProvider.Context context) {
		super(context);
		List<Function<ModelPart, Mezzo.Moto<State>>> moves = List.of(MacchinaCavaRenderer::filo, MacchinaCavaRenderer::escavatore, MacchinaCavaRenderer::pala);
		bodies = new Corpo[MESH.length];
		for (int k = 0; k < MESH.length; k++) {
			bodies[k] = new Corpo<>(MeshParts.carica(context.getResourceManager(), TrapaniIds.id(MESH[k])), () -> new ModelPart(List.of(), Map.of()), MESH[k], moves.get(k), null,
					TrapaniIds.id("textures/entity/mezzi/" + MESH[k] + "_0.png"));
		}
		shadowRadius = 0;
	}

	private static final Mezzo.Moto<State> FERMO = state -> {
	};

	private static Mezzo.Moto<State> filo(ModelPart root) {
		if (!root.hasChild("body")) {
			return FERMO;
		}
		ModelPart body = root.getChild("body"), wheel = body.getChild("carro").getChild("volano"), up = body.getChild("perle_su"), down = body.getChild("perle_giu");
		float ux = up.x, uy = up.y, uz = up.z, dx = down.x, dy = down.y, dz = down.z;
		return state -> {
			float run = state.lavora ? state.clock : 0, gone = run * 1.7f % PERLE;
			wheel.xRot = -run * 1.7f / 14;
			// along the wire: up from the wheel to the edge of the step, back along the floor; y goes down in the models of the game
			float w = Mth.sqrt(62.4f * 62.4f + 87 * 87);
			up.setPos(ux, uy - gone * 62.4f / w, uz - gone * 87 / w);
			down.setPos(dx, dy - gone * 0.03f, dz + gone);
		};
	}

	private static Mezzo.Moto<State> escavatore(ModelPart root) {
		if (!root.hasChild("escavatore")) {
			return FERMO;
		}
		ModelPart turret = root.getChild("escavatore").getChild("torretta"), arm = turret.getChild("braccio"), stick = arm.getChild("avambraccio"), bucket = stick.getChild("benna");
		float a = arm.xRot, s = stick.xRot, b = bucket.xRot;
		return state -> {
			float t = state.lavora ? state.clock / 20f % 16 : 0;
			// down, dig, up, round, let go, back
			float dig = tra(t, 0, 2.5f) - tra(t, 5, 7), close = tra(t, 2.5f, 5) - tra(t, 9.6f, 10.8f), round = tra(t, 6.6f, 9.2f) - tra(t, 11, 14);
			turret.yRot = 1.9f * round;
			arm.xRot = a + 0.55f * dig - 0.1f * round;
			stick.xRot = s - 0.45f * dig + 0.5f * close;
			bucket.xRot = b + 1.25f * close;
		};
	}

	/** How much of a move is done at a moment, smoothly. */
	private static float tra(float t, float from, float to) {
		float f = Math.clamp((t - from) / (to - from), 0f, 1f);
		return f * f * (3 - 2 * f);
	}

	/** Where the loader is in its round: how far along its way, whether it carries the block, how high the arms are. */
	private static float[] giro(float clock) {
		float t = clock % MacchinaCavaEntity.GIRO;
		boolean block = t > 60 && t < 300;
		float way = t < 80 ? 0 : t < 230 ? tra(t, 80, 230) : t < 330 ? 1 : 1 - tra(t, 330, 480);
		float high = t < 60 ? tra(t, 40, 60) * 0.4f : t < 230 ? 0.4f + 0.6f * tra(t, 180, 230) : t < 300 ? 1 - 0.3f * tra(t, 270, 300) : 0.7f - 0.7f * tra(t, 330, 420);
		return new float[] {way * (float) MacchinaCavaEntity.CORSA, block ? 1 : 0, high};
	}

	private static Mezzo.Moto<State> pala(ModelPart root) {
		if (!root.hasChild("body")) {
			return FERMO;
		}
		ModelPart body = root.getChild("body"), arms = body.getChild("bracci"), forks = arms.getChild("forche"), block = forks.getChild("blocco");
		ModelPart[] wheels = {body.getChild("ruota_fl"), body.getChild("ruota_fr"), body.getChild("ruota_rl"), body.getChild("ruota_rr")};
		return state -> {
			float[] g = giro(state.lavora ? state.clock : 0);
			for (ModelPart w : wheels) {
				w.xRot = g[0] * 16 / 12.5f;
			}
			arms.xRot = 0.62f * g[2];
			forks.xRot = -0.62f * g[2];
			block.visible = g[1] > 0 || !state.lavora;
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MacchinaCavaEntity machine, State state, float partial) {
		super.extractRenderState(machine, state, partial);
		state.quale = Math.clamp(machine.quale(), 0, MESH.length - 1);
		state.lavora = machine.lavora();
		state.yRot = machine.getYRot(partial);
		state.clock = machine.level().getGameTime() % 24_000 + partial;
		if (state.lavora && state.quale == MacchinaCavaEntity.FILO && machine.level().getRandom().nextInt(6) == 0) {
			// the mist of the water at the foot of the cut, and at its top
			double yaw = Math.toRadians(state.yRot), fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -fz, rz = fx;
			boolean top = machine.level().getRandom().nextInt(3) == 0;
			machine.level().addParticle(ParticleTypes.CLOUD, machine.getX() + fx * 5.7 + rx * 0.84, machine.getY() + (top ? 6.1 : 0.3), machine.getZ() + fz * 5.7 + rz * 0.84, -fx * 0.02, 0.01, -fz * 0.02);
		}
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		if (state.quale == MacchinaCavaEntity.PALA && state.lavora) {
			pose.translate(0, 0, -giro(state.clock)[0]);
		}
		float big = state.quale == MacchinaCavaEntity.ESCAVATORE ? GRANDE : 1;
		pose.scale(-big, -big, big);
		pose.translate(0, -1.501, 0);
		bodies[state.quale].disegna(state, 0, pose, nodes, state.lightCoords, 1);
		pose.popPose();
		super.submit(state, pose, nodes, camera);
	}

	/** The wire goes up nine blocks away, the loader goes eleven ahead. */
	@Override
	protected AABB getBoundingBoxForCulling(MacchinaCavaEntity machine, float partial) {
		return super.getBoundingBoxForCulling(machine, partial).inflate(13, 6, 13);
	}
}
