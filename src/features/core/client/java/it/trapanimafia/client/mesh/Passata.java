package it.trapanimafia.client.mesh;

import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * A model made of free faces is drawn twice (phase 15 [NC3-203]): what is solid first, and then what one sees through, the bone of the glass and that of the water, alone. Only those few faces are then put in order of distance at
 * every frame. The two go over the same bones: before each is drawn the game poses them again, and there one calls {@link #apply}.
 */
public enum Passata {
	/** All of it at once: the models of boxes. */
	TUTTO,
	CORPO,
	VETRI;

	private static final String[] CLEAR = {"vetri", "getti", "getto"};

	/** The bones of a model, those one sees through apart from the others. */
	public static final class Ossa {
		private final List<ModelPart> clear = new ArrayList<>(), solid = new ArrayList<>();

		public Ossa(ModelPart root) {
			Function<String, ModelPart> parts = root.createPartLookup();
			Set<ModelPart> seen = new HashSet<>();
			for (String name : CLEAR) {
				ModelPart p = parts.apply(name);
				if (p != null) {
					clear.add(p);
					seen.addAll(p.getAllParts());
				}
			}
			for (ModelPart p : root.getAllParts()) {
				if (!seen.contains(p)) {
					solid.add(p);
				}
			}
		}

		public boolean vetri() {
			return !clear.isEmpty();
		}
	}

	/** Leaves in sight only what this pass draws. */
	public void apply(Ossa bones) {
		for (ModelPart p : bones.solid) {
			p.skipDraw = this == VETRI;
		}
		for (ModelPart p : bones.clear) {
			p.visible = this != CORPO;
		}
	}
}
