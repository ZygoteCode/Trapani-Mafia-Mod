package it.trapanimafia.personaggi.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/** An animal of the mod, with the geometry and the clips of its Blockbench project ({@link GreggeModels}, {@link GattoModels}, {@link SoccorsiModels}); the horns are the ram's alone. */
public final class AnimaleModel extends EntityModel<AnimaleRenderState> {
	private final Map<Atto, KeyframeAnimation> clips = new EnumMap<>(Atto.class);
	private final KeyframeAnimation walk;
	private final float walkMillis;
	private final ModelPart right, left;
	private final Specie kind;

	/** Which animal it is: its pictures, how large it is drawn, its shadow, how long its step is, whether it gets up to walk; its shape and its clips. */
	enum Specie {
		PECORA("pecora", 4, 0.94f, 0.42f, 0.75f, false, GreggeModels::pecora, GreggeModels.PECORA_RIPOSO, GreggeModels.PECORA_BRUCA, GreggeModels.PECORA_BELA, GreggeModels.PECORA_SDRAIATA, GreggeModels.PECORA_PASSI),
		CANE("cane_mannara", 1, 0.94f, 0.42f, 1.1f, false, GreggeModels::cane, GreggeModels.CANE_RIPOSO, GreggeModels.CANE_RIPOSO, GreggeModels.CANE_ABBAIA, GreggeModels.CANE_SEDUTO, GreggeModels.CANE_PASSI),
		GATTO("gatto", 4, 0.55f, 0.2f, 0.42f, true, GattoModels::gatto, GattoModels.GATTO_RIPOSO, GattoModels.GATTO_LECCA, GattoModels.GATTO_SPAVENTO, GattoModels.GATTO_CIAMBELLA, GattoModels.GATTO_PASSI),
		/** Those the fire brigade is called for (phase 26 [VF-18]). */
		CAVALLO("cavallo", 2, 1f, 0.7f, 1.9f, true, SoccorsiModels::cavallo, SoccorsiModels.CAVALLO_RIPOSO, SoccorsiModels.CAVALLO_BRUCA, SoccorsiModels.CAVALLO_PAURA, SoccorsiModels.CAVALLO_SDRAIATO, SoccorsiModels.CAVALLO_PASSI),
		CANE_STRADA("cane", 3, 0.7f, 0.3f, 0.9f, true, SoccorsiModels::cane, SoccorsiModels.CANE_RIPOSO, SoccorsiModels.CANE_ANNUSA, SoccorsiModels.CANE_ABBAIA, SoccorsiModels.CANE_SEDUTO, SoccorsiModels.CANE_PASSI),
		RICCIO("riccio", 1, 0.4f, 0.16f, 0.2f, true, SoccorsiModels::riccio, SoccorsiModels.RICCIO_RIPOSO, SoccorsiModels.RICCIO_ANNUSA, SoccorsiModels.RICCIO_PALLA, SoccorsiModels.RICCIO_DORME, SoccorsiModels.RICCIO_PASSI),
		BISCIA("biscia", 1, 0.5f, 0.2f, 0.5f, true, SoccorsiModels::biscia, SoccorsiModels.BISCIA_RIPOSO, SoccorsiModels.BISCIA_ANNUSA, SoccorsiModels.BISCIA_FUGGE, SoccorsiModels.BISCIA_ARROTOLATA, SoccorsiModels.BISCIA_PASSI),
		GABBIANO("gabbiano_ferito", 1, 0.4f, 0.2f, 0.3f, true, SoccorsiModels::gabbiano, SoccorsiModels.GABBIANO_RIPOSO, SoccorsiModels.GABBIANO_BECCA, SoccorsiModels.GABBIANO_AGITATO, SoccorsiModels.GABBIANO_ACCOVACCIATO, SoccorsiModels.GABBIANO_PASSI),
		/** Not an animal: the drone of the searches. */
		DRONE("drone_vvf", 1, 0.5f, 0.25f, 1f, false, SoccorsiModels::drone, SoccorsiModels.DRONE_RIPOSO, SoccorsiModels.DRONE_GUARDA, SoccorsiModels.DRONE_SEGNALA, SoccorsiModels.DRONE_FERMO, SoccorsiModels.DRONE_PASSI),
		FENICOTTERO_GONFIABILE("fenicottero_gonfiabile", 1, 1f, 0f, 1f, false, SoccorsiModels::fenicottero, SoccorsiModels.FENICOTTERO_RIPOSO, SoccorsiModels.FENICOTTERO_RIPOSO, SoccorsiModels.FENICOTTERO_AGITA, SoccorsiModels.FENICOTTERO_RIPOSO, SoccorsiModels.FENICOTTERO_SCIA),
		MATERASSINO("materassino", 2, 1f, 0f, 1f, false, SoccorsiModels::materassino, SoccorsiModels.MATERASSINO_RIPOSO, SoccorsiModels.MATERASSINO_RIPOSO, SoccorsiModels.MATERASSINO_AGITA, SoccorsiModels.MATERASSINO_RIPOSO, SoccorsiModels.MATERASSINO_SCIA),
		CANOA("canoa", 2, 1f, 0f, 1f, false, SoccorsiModels::canoa, SoccorsiModels.CANOA_RIPOSO, SoccorsiModels.CANOA_RIPOSO, SoccorsiModels.CANOA_AGITA, SoccorsiModels.CANOA_RIPOSO, SoccorsiModels.CANOA_SCIA);

		final String id;
		final int coats;
		final float size, shadow, stride;
		private final boolean rises;
		final Supplier<LayerDefinition> shape;
		private final Map<Atto, AnimationDefinition> acts;
		private final AnimationDefinition steps;

		Specie(String id, int coats, float size, float shadow, float stride, boolean rises, Supplier<LayerDefinition> shape, AnimationDefinition calm, AnimationDefinition busy, AnimationDefinition upset, AnimationDefinition down, AnimationDefinition steps) {
			this.id = id;
			this.coats = coats;
			this.size = size;
			this.shadow = shadow;
			this.stride = stride;
			this.rises = rises;
			this.shape = shape;
			this.steps = steps;
			acts = Map.of(Atto.RIPOSO, calm, Atto.BRUCA, busy, Atto.BELA, upset, Atto.SDRAIATA, down);
		}

		ModelLayerLocation layer() {
			return new ModelLayerLocation(TrapaniIds.id(id), "main");
		}
	}

	AnimaleModel(ModelPart root, Specie kind) {
		super(root);
		this.kind = kind;
		walk = kind.steps.bake(root);
		walkMillis = kind.steps.lengthInSeconds() * 1000;
		kind.acts.forEach((act, clip) -> clips.put(act, clip.bake(root)));
		ModelPart head = kind != Specie.PECORA ? null : root.getChild("body").getChild("collo").getChild("testa");
		right = head == null ? null : head.getChild("corno_destro");
		left = head == null ? null : head.getChild("corno_sinistro");
	}

	@Override
	public void setupAnim(AnimaleRenderState state) {
		super.setupAnim(state);
		// a cat that walks does not sit
		float still = kind.rises ? 1 - state.pace : 1;
		clips.get(state.before).apply(state.clock, (1 - state.passage) * still);
		clips.get(state.act).apply(state.clock, state.passage * still);
		if (state.pace > 0.01f) {
			walk.apply((long) (state.steps / kind.stride * walkMillis), state.pace);
		}
		if (right != null) {
			right.visible = left.visible = state.ram;
		}
	}
}
