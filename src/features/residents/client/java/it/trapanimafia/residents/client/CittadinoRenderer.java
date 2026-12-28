package it.trapanimafia.residents.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Parte;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Renders citizens, each with a look of their own ({@link Ritratti}), body proportions and speech bubbles
 * (line in the dialogue language on top, subtitle underneath).
 */
public final class CittadinoRenderer extends HumanoidMobRenderer<CittadinoEntity, CittadinoRenderState, CittadinoModel> {
	/** Whether one sees the holsters of who keeps order (phase 29 [AR-37]): the module of weapons says so. */
	public static BooleanSupplier fondine = () -> false;

	public CittadinoRenderer(EntityRendererProvider.Context context) {
		super(context, new CittadinoModel(context.bakeLayer(CittadinoModel.LAYER)), 0.42f);
		addLayer(new CarrozzinaLayer(this, context));
	}

	@Override
	public CittadinoRenderState createRenderState() {
		return new CittadinoRenderState();
	}

	@Override
	public void extractRenderState(CittadinoEntity entity, CittadinoRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		Ritratti.Ritratto portrait = Ritratti.of(entity.look());
		state.texture = portrait.texture();
		state.parts = visibili(portrait.look().parts(), fondine.getAsBoolean());
		state.slim = portrait.look().slim();
		state.breadth = portrait.look().breadth();
		state.scale = entity.visualScale();
		state.lies = it.trapanimafia.client.mesh.Assetto.di(entity, partialTick);
		if (entity.getVehicle() instanceof it.trapanimafia.residents.entity.Portata carrier) {
			// carries it, or walks with it: on their own feet, all at one step
			state.isPassenger = false;
			state.walkAnimationPos = carrier.stride(partialTick);
			state.walkAnimationSpeed = carrier.width(partialTick);
		}
		if (entity.getVehicle() instanceof it.trapanimafia.residents.entity.InPiedi aisle && aisle.standing(entity)) {
			// on foot in the aisle of a full bus: the legs straight, still
			state.isPassenger = false;
			state.walkAnimationSpeed = 0;
		}
		state.steso = null;
		if (entity.getVehicle() instanceof it.trapanimafia.residents.entity.Giaciglio bed && bed.steso(entity)) {
			// on their back, the arms along the body
			state.isPassenger = false;
			state.walkAnimationSpeed = 0;
			state.bodyRot = entity.getVehicle().getYRot(partialTick);
			state.yRot = 0;
			state.xRot = 0;
			state.steso = new float[] {bed.sopra(entity), bed.talloni(entity)};
		}
		// in their own seat, unless they have got on to something that has one
		state.sedia = entity.isPassenger() ? -1 : entity.sedia();
		if (state.sedia >= 0) {
			state.isPassenger = true;
			state.remata = Math.min(1, state.walkAnimationSpeed);
			state.libere = entity.hands().habit() == null && entity.hands().act(entity.tickCount) == null;
			state.walkAnimationSpeed = 0;
			state.strada = entity.strada(partialTick);
		}
		state.hands.extract(entity.hands(), entity.tickCount, partialTick, entity.getId(), state.walkAnimationSpeed);
		if (entity.speaking()) {
			String[] parts = entity.speech().split(String.valueOf(CittadinoEntity.SUBTITLE_SEPARATOR), -1);
			state.speech = parts[0];
			boolean english = net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected().startsWith("en");
			String sub = parts.length > 2 && english ? parts[2] : parts.length > 1 ? parts[1] : null;
			state.subtitle = sub == null || sub.isEmpty() || sub.equals(state.speech) ? null : sub;
		} else {
			state.speech = null;
			state.subtitle = null;
		}
	}

	/** What one sees of a body: without the holster, where it is not to be seen. Pure. */
	static Set<Parte> visibili(Set<Parte> all, boolean holsters) {
		if (holsters || !all.contains(Parte.FONDINA)) {
			return all;
		}
		Set<Parte> out = EnumSet.copyOf(all);
		out.remove(Parte.FONDINA);
		return out;
	}

	/** Strangers stay anonymous: the name tag appears only once the player has been introduced. */
	@Override
	protected boolean shouldShowName(CittadinoEntity entity, double distanceToCameraSq) {
		return super.shouldShowName(entity, distanceToCameraSq) && ResidentsClient.knowsName(entity.getUUID());
	}

	@Override
	public Identifier getTextureLocation(CittadinoRenderState state) {
		return state.texture;
	}

	@Override
	protected void setupRotations(CittadinoRenderState state, PoseStack pose, float turn, float scale) {
		if (state.lies != null) {
			state.lies.porta(pose); // who rides leans with what they ride
		}
		super.setupRotations(state, pose, turn, scale);
		if (state.steso != null) {
			stende(pose, state.steso);
		} else if (state.hands.terra() > 0) {
			cade(pose, state.hands.terra());
		}
	}

	/** Lets fall on the back who stands, as far as one says from 0 to 1. */
	public static void cade(PoseStack pose, float how) {
		pose.translate(0, 0.12f * how, 0);
		pose.rotateDegrees(com.mojang.math.Axis.XP, 88 * how);
	}

	/** Lays down who would stand, the head towards where they look, the face up: how high the bed is over the feet, how far the heels are from there. */
	public static void stende(PoseStack pose, float[] how) {
		pose.translate(0, how[0], -how[1]);
		pose.rotateDegrees(com.mojang.math.Axis.XP, -90);
		pose.rotateDegrees(com.mojang.math.Axis.YP, 180);
	}

	@Override
	protected void scale(CittadinoRenderState state, PoseStack pose) {
		float s = 0.9375f * state.scale;
		pose.scale(s * state.breadth, s, s * state.breadth);
		if (state.sedia >= 0) {
			pose.translate(0, CarrozzinaLayer.GIU, 0); // down, on the seat
		}
	}

	@Override
	public void submit(CittadinoRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		it.trapanimafia.core.TrapaniConfig config = it.trapanimafia.core.TrapaniConfig.get();
		int range = config.accessibility.reduceEffects ? Math.max(6, config.dialogue.bubbleRange / 2) : config.dialogue.bubbleRange;
		if (state.speech != null && config.dialogue.bubbles && state.distanceToCameraSq < (double) range * range) {
			// a page of the line at a time, at most three lines of thirty letters, and under it the page of the subtitle (NC-30)
			int age = (int) state.ageInTicks;
			java.util.List<String> said = it.trapanimafia.core.Nuvolette.page(state.speech, it.trapanimafia.core.Nuvolette.WIDTH, it.trapanimafia.core.Nuvolette.LINES, age,
					it.trapanimafia.core.Nuvolette.PAGE_TICKS);
			java.util.List<String> sub = state.subtitle == null ? java.util.List.of() : it.trapanimafia.core.Nuvolette.page(state.subtitle, it.trapanimafia.core.Nuvolette.WIDTH + 6, 2,
					age, it.trapanimafia.core.Nuvolette.PAGE_TICKS);
			Vec3 anchor = new Vec3(0, state.boundingBoxHeight * state.scale + 0.55, 0);
			int total = said.size() + sub.size();
			for (int k = 0; k < said.size(); k++) {
				collector.submitNameTag(pose, anchor, -10 * (total - 1 - k), Component.literal(said.get(k)).withStyle(ChatFormatting.YELLOW), false, state.lightCoords, camera);
			}
			for (int k = 0; k < sub.size(); k++) {
				collector.submitNameTag(pose, anchor, -10 * (sub.size() - 1 - k), Component.literal(sub.get(k)).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false,
						state.lightCoords, camera);
			}
		}
	}
}
