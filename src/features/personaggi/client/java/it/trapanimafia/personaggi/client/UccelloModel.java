package it.trapanimafia.personaggi.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.fauna.Atto;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;

import java.util.EnumMap;
import java.util.Map;

/**
 * A bird with the geometry and the clips of its Blockbench project ({@link FaunaModels}): one clip for each thing it does, passing
 * gently from one to the next, and the steps of its legs measured on the way it walks. Folded wings and open ones are two pairs of
 * parts: there is one or the other.
 */
public final class UccelloModel extends EntityModel<UccelloRenderState> {
	public static final ModelLayerLocation FENICOTTERO = new ModelLayerLocation(TrapaniIds.id("fenicottero"), "main");
	public static final ModelLayerLocation GABBIANO = new ModelLayerLocation(TrapaniIds.id("gabbiano"), "main");

	private final Map<Atto, KeyframeAnimation> clips = new EnumMap<>(Atto.class);
	private final KeyframeAnimation walk;
	/** How long the clip of the steps lasts, in milliseconds, and the way one goes in it, in blocks. */
	private final float walkMillis, stride;
	private final ModelPart folded, rightWing, leftWing, rightLeg, leftLeg;

	private UccelloModel(ModelPart root, AnimationDefinition walk, float stride, Map<Atto, AnimationDefinition> clips) {
		super(root);
		this.walk = walk.bake(root);
		this.walkMillis = walk.lengthInSeconds() * 1000;
		this.stride = stride;
		clips.forEach((act, clip) -> this.clips.put(act, clip.bake(root)));
		ModelPart body = root.getChild("body");
		folded = body.getChild("folded");
		rightWing = body.getChild("right_wing");
		leftWing = body.getChild("left_wing");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	public static UccelloModel fenicottero(ModelPart root) {
		return new UccelloModel(root, FaunaModels.FENICOTTERO_PASSI, 1f, Map.of(Atto.RIPOSO, FaunaModels.FENICOTTERO_RIPOSO, Atto.DORME, FaunaModels.FENICOTTERO_DORME,
				Atto.PASCOLO, FaunaModels.FENICOTTERO_PASCOLO, Atto.ALLERTA, FaunaModels.FENICOTTERO_ALLERTA, Atto.VOLO, FaunaModels.FENICOTTERO_VOLO, Atto.PLANA, FaunaModels.FENICOTTERO_PLANA));
	}

	public static UccelloModel gabbiano(ModelPart root) {
		return new UccelloModel(root, FaunaModels.GABBIANO_PASSI, 0.25f, Map.of(Atto.RIPOSO, FaunaModels.GABBIANO_POSATO, Atto.NUOTA, FaunaModels.GABBIANO_POSATO,
				Atto.GRIDO, FaunaModels.GABBIANO_GRIDO, Atto.VOLO, FaunaModels.GABBIANO_VOLO, Atto.PLANA, FaunaModels.GABBIANO_PLANA));
	}

	@Override
	public void setupAnim(UccelloRenderState state) {
		super.setupAnim(state);
		pose(state.before, state.clock, 1 - state.passage);
		pose(state.act, state.clock, state.passage);
		boolean air = state.act.air();
		if (!air && state.pace > 0.01f) {
			walk.apply((long) (state.steps / stride * walkMillis), state.pace);
		}
		folded.visible = !air;
		rightWing.visible = leftWing.visible = air;
		rightLeg.visible = leftLeg.visible = state.act != Atto.NUOTA;
	}

	private void pose(Atto act, long clock, float weight) {
		KeyframeAnimation clip = clips.get(act);
		if (clip != null && weight > 0) {
			clip.apply(clock, weight);
		}
	}
}
