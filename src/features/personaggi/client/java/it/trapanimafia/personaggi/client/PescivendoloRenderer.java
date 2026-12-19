package it.trapanimafia.personaggi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.PescivendoloEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * The fishmonger, drawn from the Blockbench model and its pixel-art texture, at the player's size; while he cries, his
 * line shows above his head the way the citizens' do (CittadinoRenderer): the Sicilian on top, in yellow, the
 * translation underneath, in grey: English for an English game, Italian otherwise (in Sicilian too, like every
 * subtitle of a Sicilian line: docs/studi/SICILIANIZZAZIONE.md).
 */
public final class PescivendoloRenderer extends MobRenderer<PescivendoloEntity, PescivendoloRenderState, PescivendoloModel> {
	private static final Identifier TEXTURE = TrapaniIds.id("textures/entity/personaggi/pescivendolo.png");
	/** The model is 32 pixels tall, like the player's: the same scale makes him 1.88 m, the cap a little more. */
	private static final float SCALE = 0.9375f;

	public PescivendoloRenderer(EntityRendererProvider.Context context) {
		super(context, new PescivendoloModel(context.bakeLayer(PescivendoloModel.LAYER)), 0.5f);
	}

	@Override
	public PescivendoloRenderState createRenderState() {
		return new PescivendoloRenderState();
	}

	@Override
	public void extractRenderState(PescivendoloEntity entity, PescivendoloRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		int age = entity.gestureAge();
		state.gesture = age < 0 ? -1 : age + partialTick;
		int line = entity.speechLine();
		if (line < 0) {
			state.speech = null;
			state.subtitle = null;
			return;
		}
		String key = "trapani_mafia.pescivendolo.line." + line;
		state.speech = Component.translatable(key).withStyle(ChatFormatting.YELLOW);
		String sub = Component.translatable(key + ".sub").getString();
		state.subtitle = sub.isBlank() || sub.equals(key + ".sub") ? null
				: Component.literal(sub).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
	}

	@Override
	public Identifier getTextureLocation(PescivendoloRenderState state) {
		return TEXTURE;
	}

	@Override
	protected void scale(PescivendoloRenderState state, PoseStack pose) {
		pose.scale(SCALE, SCALE, SCALE);
	}

	@Override
	public void submit(PescivendoloRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		if (state.speech != null && state.distanceToCameraSq < 24 * 24) {
			Vec3 anchor = new Vec3(0, state.boundingBoxHeight + 0.55, 0);
			collector.submitNameTag(pose, anchor, state.subtitle == null ? 0 : -10, state.speech, false, state.lightCoords, camera);
			if (state.subtitle != null) {
				collector.submitNameTag(pose, anchor, 0, state.subtitle, false, state.lightCoords, camera);
			}
		}
	}
}
