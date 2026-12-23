package it.trapanimafia.personaggi.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;

import java.util.EnumMap;
import java.util.Map;

/** A ewe, the dog of a flock or a cat, with the geometry and the clips of its Blockbench project ({@link GreggeModels}, {@link GattoModels}); the horns are the ram's alone. */
public final class AnimaleModel extends EntityModel<AnimaleRenderState> {
	public static final ModelLayerLocation PECORA = new ModelLayerLocation(TrapaniIds.id("pecora"), "main");
	public static final ModelLayerLocation GATTO = new ModelLayerLocation(TrapaniIds.id("gatto"), "main");
	public static final ModelLayerLocation CANE = new ModelLayerLocation(TrapaniIds.id("cane_mannara"), "main");

	private final Map<Atto, KeyframeAnimation> clips = new EnumMap<>(Atto.class);
	private final KeyframeAnimation walk;
	private final float walkMillis, stride;
	private final ModelPart right, left;
	private final boolean upright;

	/** Which animal it is. */
	enum Specie {
		PECORA, CANE, GATTO
	}

	AnimaleModel(ModelPart root, Specie kind) {
		super(root);
		boolean dog = kind == Specie.CANE, cat = kind == Specie.GATTO;
		AnimationDefinition steps = cat ? GattoModels.GATTO_PASSI : dog ? GreggeModels.CANE_PASSI : GreggeModels.PECORA_PASSI;
		upright = cat;
		walk = steps.bake(root);
		walkMillis = steps.lengthInSeconds() * 1000;
		stride = cat ? 0.42f : dog ? 1.1f : 0.75f;
		Map<Atto, AnimationDefinition> what = cat ? Map.of(Atto.RIPOSO, GattoModels.GATTO_RIPOSO, Atto.BRUCA, GattoModels.GATTO_LECCA, Atto.BELA, GattoModels.GATTO_SPAVENTO, Atto.SDRAIATA, GattoModels.GATTO_CIAMBELLA)
				: dog ? Map.of(Atto.RIPOSO, GreggeModels.CANE_RIPOSO, Atto.BRUCA, GreggeModels.CANE_RIPOSO, Atto.BELA, GreggeModels.CANE_ABBAIA, Atto.SDRAIATA, GreggeModels.CANE_SEDUTO)
				: Map.of(Atto.RIPOSO, GreggeModels.PECORA_RIPOSO, Atto.BRUCA, GreggeModels.PECORA_BRUCA, Atto.BELA, GreggeModels.PECORA_BELA, Atto.SDRAIATA, GreggeModels.PECORA_SDRAIATA);
		what.forEach((act, clip) -> clips.put(act, clip.bake(root)));
		ModelPart head = dog || cat ? null : root.getChild("body").getChild("collo").getChild("testa");
		right = head == null ? null : head.getChild("corno_destro");
		left = head == null ? null : head.getChild("corno_sinistro");
	}

	@Override
	public void setupAnim(AnimaleRenderState state) {
		super.setupAnim(state);
		// a cat that walks does not sit
		float still = upright ? 1 - state.pace : 1;
		clips.get(state.before).apply(state.clock, (1 - state.passage) * still);
		clips.get(state.act).apply(state.clock, state.passage * still);
		if (state.pace > 0.01f) {
			walk.apply((long) (state.steps / stride * walkMillis), state.pace);
		}
		if (right != null) {
			right.visible = left.visible = state.ram;
		}
	}
}
