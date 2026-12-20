package it.trapanimafia.residents.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.residents.entity.CittadinoEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Renders citizens, each with a look of their own ({@link Ritratti}), body proportions and speech bubbles
 * (line in the dialogue language on top, subtitle underneath).
 */
public final class CittadinoRenderer extends HumanoidMobRenderer<CittadinoEntity, CittadinoRenderState, CittadinoModel> {
	public CittadinoRenderer(EntityRendererProvider.Context context) {
		super(context, new CittadinoModel(context.bakeLayer(CittadinoModel.LAYER)), 0.42f);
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
		state.parts = portrait.look().parts();
		state.slim = portrait.look().slim();
		state.breadth = portrait.look().breadth();
		state.scale = entity.visualScale();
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
	protected void scale(CittadinoRenderState state, PoseStack pose) {
		float s = 0.9375f * state.scale;
		pose.scale(s * state.breadth, s, s * state.breadth);
	}

	@Override
	public void submit(CittadinoRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		if (state.speech != null && state.distanceToCameraSq < 24 * 24) {
			Vec3 anchor = new Vec3(0, state.boundingBoxHeight * state.scale + 0.55, 0);
			collector.submitNameTag(pose, anchor, state.subtitle == null ? 0 : -10,
					Component.literal(state.speech).withStyle(ChatFormatting.YELLOW), false, state.lightCoords, camera);
			if (state.subtitle != null) {
				collector.submitNameTag(pose, anchor, 0, Component.literal(state.subtitle).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
						false, state.lightCoords, camera);
			}
		}
	}
}
