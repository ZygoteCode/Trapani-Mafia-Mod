package it.trapanimafia.sanita.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.sanita.VoloEntity;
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

/**
 * Draws the helicopter of the rescues and the sea ambulance (tools/mezzi_volo.py). Whoever sits in the helicopter with their own eyes sees its inside, with the door and the windows open on the sky; everybody
 * else its outside.
 */
public final class VoloRenderer extends EntityRenderer<VoloEntity, VoloRenderer.State> {
	public static final class State extends EntityRenderState {
		float yRot, pitch, bank, pale, giri, porta, onda;
		boolean dentro, comandi;
		int livrea;
	}

	private final Corpo<State> model;
	private final boolean boat;

	public VoloRenderer(EntityRendererProvider.Context context, boolean boat) {
		super(context);
		this.boat = boat;
		String name = boat ? "idroambulanza" : "elisoccorso";
		model = new Corpo<>(MeshParts.carica(context.getResourceManager(), TrapaniIds.id(name)), () -> new ModelPart(List.of(), Map.of()), name, boat ? VoloRenderer::barca : VoloRenderer::elicottero, null, boat ? new Identifier[] {foglio(name, 0)} : new Identifier[] {foglio(name, 0), foglio(name, VoloEntity.FORESTALE)});
		shadowRadius = boat ? 0 : 1.6f;
	}

	private static Identifier foglio(String name, int livery) {
		return TrapaniIds.id("textures/entity/mezzi/" + name + "_" + livery + ".png");
	}

	private static Mezzo.Moto<State> elicottero(ModelPart root) {
		if (!root.hasChild("body")) {
			return state -> {
			};
		}
		ModelPart body = root.getChild("body"), rotor = body.getChild("rotore"), tail = body.getChild("rotore_coda"), door = body.getChild("portellone"), inside = body.getChild("cabina"), mate = inside.hasChild("pilota") ? inside.getChild("pilota") : null;
		ModelPart blur = rotor.hasChild("rotore_disco") ? rotor.getChild("rotore_disco") : null, blurTail = tail.hasChild("rotore_coda_disco") ? tail.getChild("rotore_coda_disco") : null;
		return state -> {
			rotor.yRot = state.pale;
			tail.xRot = state.pale * 1.6f;
			if (blur != null) {
				blur.visible = state.giri > 0.55f;
			}
			if (blurTail != null) {
				blurTail.visible = state.giri > 0.55f;
			}
			door.z += 21 * state.porta;
			door.x -= 1.2f * Math.min(1, state.porta * 6);
			inside.visible = state.dentro;
			if (mate != null) {
				mate.visible = !state.comandi; // a player has their place
			}
			door.visible = !state.dentro;
			body.skipDraw = state.dentro;
		};
	}

	private static Mezzo.Moto<State> barca(ModelPart root) {
		if (!root.hasChild("body")) {
			return state -> {
			};
		}
		ModelPart body = root.getChild("body"), right = body.getChild("lampo_destro"), left = body.getChild("lampo_sinistro");
		return state -> {
			boolean on = (int) (state.ageInTicks / 5) % 2 == 0;
			right.visible = on;
			left.visible = !on;
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(VoloEntity e, State state, float partial) {
		super.extractRenderState(e, state, partial);
		state.yRot = e.getYRot(partial);
		state.pitch = e.inclina(partial);
		state.bank = e.sbanda(partial);
		state.pale = e.pale(partial);
		state.giri = e.giri();
		state.porta = e.porta(partial);
		state.onda = boat ? (float) Math.sin((e.tickCount + partial) * 0.07) : 0;
		state.comandi = e.aiComandi();
		state.livrea = e.livrea();
		Minecraft mc = Minecraft.getInstance();
		state.dentro = mc.player != null && mc.options.getCameraType().isFirstPerson() && mc.player.getRootVehicle() == e;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, 1.6 + state.onda * 0.07, 0);
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		pose.rotateDegrees(Axis.XP, -state.pitch);
		pose.rotateDegrees(Axis.ZP, state.bank + state.onda * 1.4f);
		pose.translate(0, -1.6, 0);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		model.disegna(state, state.livrea, pose, collector, state.lightCoords, 1);
		model.luci(state, pose, collector, 1);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(VoloEntity e, float partial) {
		return super.getBoundingBoxForCulling(e, partial).inflate(7, 3, 7);
	}
}
