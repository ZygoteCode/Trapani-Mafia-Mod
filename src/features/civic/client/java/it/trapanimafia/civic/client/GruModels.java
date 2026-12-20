package it.trapanimafia.civic.client;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The tower crane of a restoration as the Blockbench MCP exports it from art/blockbench/cantiere/gru.bbmodel, sixteen pixels to the metre. Written by
 * tools/gen_gru.py: change it there.
 */
public final class GruModels {
	private GruModels() {
	}

	private static Keyframe key(float time, float x, float y, float z) {
		return new Keyframe(time, KeyframeAnimations.degreeVec(x, y, z), AnimationChannel.Interpolations.LINEAR);
	}

	/** The turns of a bone in a clip, along a curve or held. */
	private static AnimationChannel turn(boolean curve, Keyframe... keys) {
		if (curve) {
			for (int k = 0; k < keys.length; k++) {
				keys[k] = new Keyframe(keys[k].timestamp(), keys[k].postTarget(), AnimationChannel.Interpolations.CATMULLROM);
			}
		}
		return new AnimationChannel(AnimationChannel.Targets.ROTATION, keys);
	}

	public static LayerDefinition gru() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition gru = root.addOrReplaceChild("gru", CubeListBuilder.create().texOffs(0, 0).addBox(-20f, -12f, -20f, 40f, 12f, 40f)
				.texOffs(0, 52).addBox(-12f, -64f, -12f, 24f, 52f, 24f)
				.texOffs(0, 52).addBox(-12f, -116f, -12f, 24f, 52f, 24f)
				.texOffs(0, 52).addBox(-12f, -168f, -12f, 24f, 52f, 24f)
				.texOffs(0, 52).addBox(-12f, -220f, -12f, 24f, 52f, 24f)
				.texOffs(0, 52).addBox(-12f, -272f, -12f, 24f, 52f, 24f)
				.texOffs(0, 52).addBox(-12f, -324f, -12f, 24f, 52f, 24f)
				.texOffs(0, 52).addBox(-12f, -376f, -12f, 24f, 52f, 24f)
				.texOffs(0, 52).addBox(-12f, -428f, -12f, 24f, 52f, 24f), PartPose.offset(0f, 24f, 0f));
		PartDefinition rotore = gru.addOrReplaceChild("rotore", CubeListBuilder.create().texOffs(0, 128).addBox(-14f, -6f, -14f, 28f, 6f, 28f)
				.texOffs(96, 52).addBox(-14f, -28f, -24f, 28f, 22f, 48f)
				.texOffs(160, 0).addBox(-32f, -20f, -34f, 18f, 22f, 18f)
				.texOffs(0, 162).addBox(-8f, -26f, -144f, 16f, 20f, 120f)
				.texOffs(0, 162).addBox(-8f, -26f, -264f, 16f, 20f, 120f)
				.texOffs(0, 162).addBox(-8f, -26f, -384f, 16f, 20f, 120f)
				.texOffs(0, 162).addBox(-8f, -26f, -504f, 16f, 20f, 120f)
				.texOffs(112, 128).addBox(-9f, -27f, -508f, 18f, 22f, 4f)
				.texOffs(272, 162).addBox(-10f, -20f, 24f, 20f, 14f, 80f)
				.texOffs(272, 162).addBox(-10f, -20f, 104f, 20f, 14f, 80f)
				.texOffs(156, 128).addBox(-14f, -6f, 152f, 28f, 24f, 6f)
				.texOffs(156, 128).addBox(-14f, -6f, 159f, 28f, 24f, 6f)
				.texOffs(156, 128).addBox(-14f, -6f, 166f, 28f, 24f, 6f)
				.texOffs(156, 128).addBox(-14f, -6f, 173f, 28f, 24f, 6f)
				.texOffs(224, 128).addBox(-10f, -30f, 120f, 20f, 10f, 24f), PartPose.offset(0f, -428f, 0f));
		PartDefinition carrello = rotore.addOrReplaceChild("carrello", CubeListBuilder.create().texOffs(0, 302).addBox(-10f, 0f, -8f, 20f, 4f, 16f), PartPose.offset(0f, -6f, -220f));
		carrello.addOrReplaceChild("fune", CubeListBuilder.create().texOffs(72, 302).addBox(-1f, 0f, -1f, 2f, 16f, 2f), PartPose.offset(0f, 4f, 0f));
		carrello.addOrReplaceChild("gancio", CubeListBuilder.create().texOffs(80, 302).addBox(-5f, 0f, -4f, 10f, 10f, 8f)
				.texOffs(0, 322).addBox(-1f, 10f, -1f, 2f, 6f, 2f), PartPose.offset(0f, 20f, 0f));
		return LayerDefinition.create(mesh, 1024, 1024);
	}
}
