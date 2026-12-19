package it.trapanimafia.personaggi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.capi.Capo;
import it.trapanimafia.personaggi.capi.CapoEntity;
import it.trapanimafia.residents.client.CittadinoModel;
import it.trapanimafia.residents.client.CittadinoRenderState;
import it.trapanimafia.residents.model.Parte;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * The seven bosses of the province: the body, the hats and the hands of the citizens, a picture of their own (tools/gen_capi_provincia.py), the noses and the bellies that go with
 * it.
 */
public final class CapoProvinciaRenderer extends HumanoidMobRenderer<CapoEntity, CittadinoRenderState, CittadinoModel> {
	/** A citizen who says something. */
	private static final class State extends CittadinoRenderState {
		final Fumetto said = new Fumetto();
	}

	private static final Map<Capo, Set<Parte>> PARTS = new EnumMap<>(Map.of(
			Capo.NENE, Set.of(Parte.ORECCHIE, Parte.NASO_GRANDE, Parte.PANCIA), Capo.TOTO, Set.of(Parte.ORECCHIE, Parte.NASO_LUNGO, Parte.SCIARPA, Parte.COTONATURA), Capo.FOFO, Set.of(Parte.ORECCHIE, Parte.NASO_GRANDE, Parte.GONNA, Parte.PANCIA),
			Capo.NINU, Set.of(Parte.ORECCHIE, Parte.NASO_LUNGO), Capo.PEPPI, Set.of(Parte.ORECCHIE, Parte.NASO, Parte.PANCIA), Capo.MELO, Set.of(Parte.ORECCHIE, Parte.NASO, Parte.GONNA), Capo.VICE, Set.of(Parte.ORECCHIE, Parte.NASO_GRANDE, Parte.GONNA)));

	public CapoProvinciaRenderer(EntityRendererProvider.Context context) {
		super(context, new CittadinoModel(context.bakeLayer(CittadinoModel.LAYER)), 0.42f);
	}

	@Override
	public CittadinoRenderState createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CapoEntity entity, CittadinoRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		Capo who = entity.who();
		state.texture = TrapaniIds.id("textures/entity/personaggi/" + who.id() + ".png");
		state.parts = PARTS.get(who);
		state.breadth = who.breadth();
		state.hands.extract(entity.hands(), entity.tickCount, partialTick, entity.getId(), state.walkAnimationSpeed);
		String said = entity.speech();
		((State) state).said.take(said == null ? null : "trapani_mafia.capo." + said);
	}

	@Override
	public Identifier getTextureLocation(CittadinoRenderState state) {
		return state.texture;
	}

	@Override
	protected void scale(CittadinoRenderState state, PoseStack pose) {
		pose.scale(0.9375f * state.breadth, 0.9375f, 0.9375f * state.breadth);
	}

	@Override
	public void submit(CittadinoRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		((State) state).said.submit(state.boundingBoxHeight, state.lightCoords, state.distanceToCameraSq, pose, collector, camera);
	}
}
