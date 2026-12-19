package it.trapanimafia.residents.client;

import it.trapanimafia.residents.model.Gesto;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Moves a body of the player's shape as its gestures say: first the habit, then the talking hands, then what is done once. The arms leave what they were doing
 * (the swing of the steps) as much as the gesture takes them; the head goes on looking where it was looking, unless the habit wants the eyes too.
 */
public final class GestiPose {
	/** A clip and the limbs it takes over. */
	private record Clip(KeyframeAnimation animation, List<ModelPart> limbs, boolean head) {
	}

	private final Map<Gesto, Clip> clips = new EnumMap<>(Gesto.class);
	private final ModelPart head;

	public GestiPose(HumanoidModel<?> model) {
		head = model.head;
		Map<String, ModelPart> limbs = Map.of("right_arm", model.rightArm, "left_arm", model.leftArm, "body", model.body);
		for (Gesto g : Gesto.values()) {
			AnimationDefinition clip = GestiClips.of(g);
			List<ModelPart> taken = new ArrayList<>();
			limbs.forEach((name, part) -> {
				if (clip.boneAnimations().containsKey(name)) {
					taken.add(part);
				}
			});
			clips.put(g, new Clip(clip.bake(model.root()), List.copyOf(taken), clip.boneAnimations().containsKey("head")));
		}
	}

	public void apply(GestiState s) {
		if (s.passage < 1) {
			keep(s, s.before, 1 - s.passage);
		}
		keep(s, s.habit, s.passage);
		play(Gesto.CHIACCHIERA, s.clock, s.talk, false);
		play(s.act, s.age, s.weight, false);
	}

	private void keep(GestiState s, Gesto habit, float weight) {
		if (habit != null) {
			play(habit, s.clock, habit.walking() ? weight : weight * s.still, true);
		}
	}

	private void play(Gesto what, long millis, float weight, boolean eyes) {
		if (what == null || weight <= 0) {
			return;
		}
		Clip clip = clips.get(what);
		for (ModelPart limb : clip.limbs()) {
			leave(limb, 1 - weight);
		}
		if (eyes && clip.head()) {
			leave(head, 1 - 0.8f * weight);
		}
		clip.animation().apply(millis, weight);
	}

	private static void leave(ModelPart part, float by) {
		part.xRot *= by;
		part.yRot *= by;
		part.zRot *= by;
	}
}
