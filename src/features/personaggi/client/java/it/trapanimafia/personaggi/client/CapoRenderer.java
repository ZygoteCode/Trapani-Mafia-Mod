package it.trapanimafia.personaggi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.capi.Capo;
import it.trapanimafia.personaggi.capi.CapoEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/** The four bosses of the town, each drawn from their Blockbench model at their true height, with what they are saying above the head. */
public final class CapoRenderer extends MobRenderer<CapoEntity, CapoRenderState, EntityModel<CapoRenderState>> {
	private final Identifier texture;
	private final float scale;

	private CapoRenderer(EntityRendererProvider.Context context, EntityModel<CapoRenderState> model, String texture, float scale, float shadow) {
		super(context, model, shadow);
		this.texture = TrapaniIds.id("textures/entity/personaggi/" + texture + ".png");
		this.scale = scale;
	}

	/** The models are 30, 35, 27 and 37 pixels tall: each scale gives the height of the character. */
	static CapoRenderer of(Capo who, EntityRendererProvider.Context context) {
		return switch (who) {
			case GERLANDO -> new CapoRenderer(context, new ZuGerlandoModel(context.bakeLayer(CapoModel.layer(who))), "zu_gerlando_coppolone", 0.825f, 0.45f);
			case SARO -> new CapoRenderer(context, CapoModel.saro(context.bakeLayer(CapoModel.layer(who))), who.id(), 0.88f, 0.4f);
			case NINNI -> new CapoRenderer(context, CapoModel.ninni(context.bakeLayer(CapoModel.layer(who))), who.id(), 0.92f, 0.5f);
			case CONCETTA -> new CapoRenderer(context, CapoModel.concetta(context.bakeLayer(CapoModel.layer(who))), who.id(), 0.85f, 0.42f);
			default -> throw new IllegalArgumentException(who + " has the body of the citizens");
		};
	}

	@Override
	public CapoRenderState createRenderState() {
		return new CapoRenderState();
	}

	@Override
	public void extractRenderState(CapoEntity entity, CapoRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		int age = entity.gestureAge();
		state.gesture = entity.gestureNumber();
		state.age = age < 0 ? -1 : age + partialTick;
		state.ticks = entity.who().ticks(state.gesture);
		state.clock = (long) ((entity.tickCount + partialTick) * 50) + entity.getId() * 733L % 6000;
		String said = entity.speech();
		state.speech.take(said == null ? null : "trapani_mafia.capo." + said);
	}

	@Override
	public Identifier getTextureLocation(CapoRenderState state) {
		return texture;
	}

	@Override
	protected void scale(CapoRenderState state, PoseStack pose) {
		pose.scale(scale, scale, scale);
	}

	@Override
	public void submit(CapoRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		state.speech.submit(state.boundingBoxHeight, state.lightCoords, state.distanceToCameraSq, pose, collector, camera);
	}
}
