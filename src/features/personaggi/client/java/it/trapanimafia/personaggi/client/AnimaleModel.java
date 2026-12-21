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

/** A ewe or the dog of a flock, with the geometry and the clips of its Blockbench project ({@link GreggeModels}); the horns are the ram's alone. */
public final class AnimaleModel extends EntityModel<AnimaleRenderState> {
	public static final ModelLayerLocation PECORA = new ModelLayerLocation(TrapaniIds.id("pecora"), "main");
	public static final ModelLayerLocation CANE = new ModelLayerLocation(TrapaniIds.id("cane_mannara"), "main");

	private final Map<Atto, KeyframeAnimation> clips = new EnumMap<>(Atto.class);
	private final KeyframeAnimation walk;
	private final float walkMillis, stride;
	private final ModelPart right, left;

	AnimaleModel(ModelPart root, boolean dog) {
		super(root);
		AnimationDefinition steps = dog ? GreggeModels.CANE_PASSI : GreggeModels.PECORA_PASSI;
		walk = steps.bake(root);
		walkMillis = steps.lengthInSeconds() * 1000;
		stride = dog ? 1.1f : 0.75f;
		Map<Atto, AnimationDefinition> what = dog ? Map.of(Atto.RIPOSO, GreggeModels.CANE_RIPOSO, Atto.BRUCA, GreggeModels.CANE_RIPOSO, Atto.BELA, GreggeModels.CANE_ABBAIA, Atto.SDRAIATA, GreggeModels.CANE_SEDUTO)
				: Map.of(Atto.RIPOSO, GreggeModels.PECORA_RIPOSO, Atto.BRUCA, GreggeModels.PECORA_BRUCA, Atto.BELA, GreggeModels.PECORA_BELA, Atto.SDRAIATA, GreggeModels.PECORA_SDRAIATA);
		what.forEach((act, clip) -> clips.put(act, clip.bake(root)));
		ModelPart head = dog ? null : root.getChild("body").getChild("collo").getChild("testa");
		right = head == null ? null : head.getChild("corno_destro");
		left = head == null ? null : head.getChild("corno_sinistro");
	}

	@Override
	public void setupAnim(AnimaleRenderState state) {
		super.setupAnim(state);
		clips.get(state.before).apply(state.clock, 1 - state.passage);
		clips.get(state.act).apply(state.clock, state.passage);
		if (state.pace > 0.01f) {
			walk.apply((long) (state.steps / stride * walkMillis), state.pace);
		}
		if (right != null) {
			right.visible = left.visible = state.ram;
		}
	}
}
