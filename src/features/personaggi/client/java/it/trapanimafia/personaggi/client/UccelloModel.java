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

	/** The others that wade, on the same bones: they stand, walk, sleep and fly as it does; they feed their own way, for only the flamingo turns its head upside down. */
	public static UccelloModel trampoliere(ModelPart root, boolean sweeps) {
		return new UccelloModel(root, FaunaModels.FENICOTTERO_PASSI, 1f, Map.of(Atto.RIPOSO, FaunaModels.FENICOTTERO_RIPOSO, Atto.DORME, FaunaModels.FENICOTTERO_DORME,
				Atto.PASCOLO, sweeps ? FALCIA : BECCA, Atto.ALLERTA, FaunaModels.FENICOTTERO_ALLERTA, Atto.VOLO, FaunaModels.FENICOTTERO_VOLO, Atto.PLANA, FaunaModels.FENICOTTERO_PLANA));
	}

	private static net.minecraft.client.animation.AnimationChannel gira(float... t) {
		net.minecraft.client.animation.Keyframe[] keys = new net.minecraft.client.animation.Keyframe[t.length / 4];
		for (int k = 0; k < keys.length; k++) {
			keys[k] = new net.minecraft.client.animation.Keyframe(t[4 * k], net.minecraft.client.animation.KeyframeAnimations.degreeVec(t[4 * k + 1], t[4 * k + 2], t[4 * k + 3]),
					net.minecraft.client.animation.AnimationChannel.Interpolations.LINEAR);
		}
		return new net.minecraft.client.animation.AnimationChannel(net.minecraft.client.animation.AnimationChannel.Targets.ROTATION, keys);
	}

	/** The spoonbill and the avocet sweep the water from side to side, the bill just under it. */
	private static final AnimationDefinition FALCIA = AnimationDefinition.Builder.withLength(2.4f).looping().addAnimation("body", gira(0, 16, 0, 0)).addAnimation("neck_1", gira(0, 78, 0, 0))
			.addAnimation("neck_2", gira(0, 30, -14, 0, 0.6f, 30, 0, 0, 1.2f, 30, 14, 0, 1.8f, 30, 0, 0, 2.4f, 30, -14, 0)).addAnimation("neck_3", gira(0, 8, -10, 0, 1.2f, 8, 10, 0, 2.4f, 8, -10, 0)).addAnimation("neck_4", gira(0, -12, 0, 0))
			.addAnimation("head", gira(0, -20, -12, 0, 1.2f, -20, 12, 0, 2.4f, -20, -12, 0)).build();
	/** The egret and the stilt look, wait, and peck. */
	private static final AnimationDefinition BECCA = AnimationDefinition.Builder.withLength(4f).looping().addAnimation("body", gira(0, 8, 0, 0, 2.6f, 8, 0, 0, 2.8f, 20, 0, 0, 3.1f, 20, 0, 0, 3.6f, 8, 0, 0, 4f, 8, 0, 0))
			.addAnimation("neck_1", gira(0, 46, 0, 0, 2.6f, 50, 0, 0, 2.8f, 92, 0, 0, 3.1f, 92, 0, 0, 3.6f, 46, 0, 0, 4f, 46, 0, 0)).addAnimation("neck_2", gira(0, -34, 0, 0, 2.6f, -40, 0, 0, 2.8f, 14, 0, 0, 3.1f, 14, 0, 0, 3.6f, -34, 0, 0, 4f, -34, 0, 0))
			.addAnimation("neck_3", gira(0, 12, 0, 0, 2.6f, 14, 0, 0, 2.8f, 8, 0, 0, 3.1f, 8, 0, 0, 3.6f, 12, 0, 0, 4f, 12, 0, 0)).addAnimation("neck_4", gira(0, 10, 0, 0))
			.addAnimation("head", gira(0, 12, 0, 0, 1.2f, 14, 18, 0, 2f, 14, -10, 0, 2.6f, 16, 0, 0, 2.8f, -34, 0, 0, 3.1f, -34, 0, 0, 3.6f, 12, 0, 0, 4f, 12, 0, 0)).build();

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
