package it.trapanimafia.personaggi.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.capi.Capo;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * One of the bosses with a model of their own ({@link CapiModels}): what they do when they do nothing, over it the gesture of the moment, and their way of walking. What a clip makes
 * as small as nothing (the envelope in the sleeve, the cannolo not yet offered) is not drawn.
 */
public final class CapoModel extends EntityModel<CapoRenderState> {
	/** Two steps are so much of the game's measure of the way walked. */
	private static final float TWO_STEPS = Mth.TWO_PI / 0.6662f;

	private final KeyframeAnimation rest, walk;
	private final float walkMillis;
	private final List<KeyframeAnimation> gestures = new ArrayList<>();
	private final ModelPart head;
	private final List<ModelPart> parts;

	private CapoModel(ModelPart root, AnimationDefinition rest, AnimationDefinition walk, AnimationDefinition... gestures) {
		super(root);
		this.rest = rest.bake(root);
		this.walk = walk.bake(root);
		walkMillis = walk.lengthInSeconds() * 1000;
		for (AnimationDefinition g : gestures) {
			this.gestures.add(g.bake(root));
		}
		head = root.getChild("body").getChild("head");
		parts = root.getAllParts();
	}

	static ModelLayerLocation layer(Capo who) {
		return new ModelLayerLocation(TrapaniIds.id(who.id()), "main");
	}

	static CapoModel saro(ModelPart root) {
		return new CapoModel(root, CapiModels.SARO_RIPOSO, CapiModels.SARO_PASSI, CapiModels.SARO_STRETTA, CapiModels.SARO_CANTIERE);
	}

	static CapoModel ninni(ModelPart root) {
		return new CapoModel(root, CapiModels.NINNI_RIPOSO, CapiModels.NINNI_PASSI, CapiModels.NINNI_BUSTA, CapiModels.NINNI_SALUTO, CapiModels.NINNI_PACCA);
	}

	static CapoModel concetta(ModelPart root) {
		return new CapoModel(root, CapiModels.CONCETTA_RIPOSO, CapiModels.CONCETTA_PASSI, CapiModels.CONCETTA_OFFRE, CapiModels.CONCETTA_OCCHIALI, CapiModels.CONCETTA_COTONATURA);
	}

	@Override
	public void setupAnim(CapoRenderState state) {
		super.setupAnim(state);
		float doing = state.weight();
		if (doing < 1) {
			rest.apply(state.clock, 1 - doing);
		}
		if (doing > 0) {
			gestures.get(Math.floorMod(state.gesture, gestures.size())).apply((long) (state.age * 50), doing);
		}
		float pace = Math.min(1f, state.walkAnimationSpeed * 1.6f);
		if (pace > 0.02f) {
			walk.apply((long) (state.walkAnimationPos / TWO_STEPS * walkMillis), pace);
		}
		// a gesture wants most of the attention
		head.yRot += state.yRot * Mth.DEG_TO_RAD * (1 - 0.7f * doing);
		head.xRot += state.xRot * Mth.DEG_TO_RAD * (1 - 0.7f * doing);
		for (ModelPart p : parts) {
			p.visible = p.xScale > 0.03f;
		}
	}
}
