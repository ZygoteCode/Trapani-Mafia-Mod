package it.trapanimafia.personaggi.client;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The cat, as the Blockbench MCP exports it from art/blockbench/fauna. Written by tools/gen_gatto.py: do not change it by hand.
 */
public final class GattoModels {
	private GattoModels() {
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

	/** The way a bone goes in a clip: time, x, y, z, in pixels. */
	private static AnimationChannel shift(float[]... keys) {
		Keyframe[] out = new Keyframe[keys.length];
		for (int k = 0; k < keys.length; k++) {
			out[k] = new Keyframe(keys[k][0], KeyframeAnimations.posVec(keys[k][1], keys[k][2], keys[k][3]), AnimationChannel.Interpolations.LINEAR);
		}
		return new AnimationChannel(AnimationChannel.Targets.POSITION, out);
	}

	public static LayerDefinition gatto() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3f, -3f, -6f, 6f, 5f, 12f, new CubeDeformation(0.1f))
				.texOffs(0, 17).addBox(-2f, -2f, -7f, 4f, 4f, 1f), PartPose.offset(0f, 16f, 0f));
		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create(), PartPose.offset(0f, -2f, -6f));
		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(0, 22).addBox(-3.5f, -3f, -4f, 7f, 5f, 5f)
				.texOffs(10, 17).addBox(-1.5f, 0f, -5f, 3f, 2f, 1f), PartPose.offset(0f, -1f, -1f));
		testa.addOrReplaceChild("orecchio_destro", CubeListBuilder.create().texOffs(18, 17).addBox(-1f, -2f, -0.5f, 2f, 2f, 1f), PartPose.offset(-2.2f, -3f, -1.5f));
		testa.addOrReplaceChild("orecchio_sinistro", CubeListBuilder.create().texOffs(18, 17).addBox(-1f, -2f, -0.5f, 2f, 2f, 1f), PartPose.offset(2.2f, -3f, -1.5f));
		PartDefinition coda = body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(24, 22).addBox(-0.25f, 0f, -0.7f, 1f, 6f, 1f, new CubeDeformation(0.25f)), PartPose.offsetAndRotation(0f, -2f, 6f, 0.6632f, 0f, 0f));
		coda.addOrReplaceChild("coda_punta", CubeListBuilder.create().texOffs(28, 22).addBox(-0.25f, -0.4f, -0.5f, 1f, 6f, 1f, new CubeDeformation(0.2f)), PartPose.offsetAndRotation(0f, 5.6f, -0.2f, 0.3491f, 0f, 0f));
		body.addOrReplaceChild("zampa_ds", CubeListBuilder.create().texOffs(32, 22).addBox(-1f, -0.4f, -1f, 2f, 7f, 2f), PartPose.offset(-2f, 1.4f, -4.4f));
		body.addOrReplaceChild("zampa_dd", CubeListBuilder.create().texOffs(32, 22).addBox(-1f, -0.4f, -1f, 2f, 7f, 2f), PartPose.offset(2f, 1.4f, -4.4f));
		body.addOrReplaceChild("zampa_ps", CubeListBuilder.create().texOffs(32, 22).addBox(-1f, -0.4f, -1f, 2f, 7f, 2f), PartPose.offset(-2f, 1.4f, 4.6f));
		body.addOrReplaceChild("zampa_pd", CubeListBuilder.create().texOffs(32, 22).addBox(-1f, -0.4f, -1f, 2f, 7f, 2f), PartPose.offset(2f, 1.4f, 4.6f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static final AnimationDefinition GATTO_RIPOSO = AnimationDefinition.Builder.withLength(6f).looping()
			.addAnimation("body", turn(false, key(0f, -34f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -2.8f, 1f}))
			.addAnimation("zampa_ds", turn(false, key(0f, 34f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(false, key(0f, 34f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(false, key(0f, -42f, 12f, 0f)))
			.addAnimation("zampa_pd", turn(false, key(0f, -42f, -12f, 0f)))
			.addAnimation("collo", turn(false, key(0f, 30f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(1.6f, 0f, -28f, 0f), key(2.8f, -4f, -26f, 0f), key(3.8f, 4f, 24f, 0f), key(6f, 0f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 82f, 0f, -8f), key(1.5f, 82f, 0f, 8f), key(3f, 82f, 0f, -8f), key(4.5f, 82f, 0f, 8f), key(6f, 82f, 0f, -8f)))
			.addAnimation("coda_punta", turn(true, key(0f, -6f, 0f, -24f), key(1.5f, -6f, 0f, 24f), key(3f, -6f, 0f, -24f), key(4.5f, -6f, 0f, 24f), key(6f, -6f, 0f, -24f)))
			.addAnimation("orecchio_destro", turn(true, key(0f, 0f, 0f, 0f), key(2.2f, 0f, 0f, 0f), key(2.3f, 0f, 0f, -22f), key(2.45f, 0f, 0f, 0f), key(6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GATTO_LECCA = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("body", turn(false, key(0f, -34f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -2.8f, 1f}))
			.addAnimation("zampa_ds", turn(true, key(0f, -58f, 0f, 14f), key(0.4f, -68f, 0f, 16f), key(0.8f, -58f, 0f, 14f), key(1.2f, -68f, 0f, 16f), key(1.6f, -58f, 0f, 14f), key(3f, -58f, 0f, 14f)))
			.addAnimation("zampa_dd", turn(false, key(0f, 34f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(false, key(0f, -42f, 12f, 0f)))
			.addAnimation("zampa_pd", turn(false, key(0f, -42f, -12f, 0f)))
			.addAnimation("collo", turn(false, key(0f, 46f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 22f, 10f, 8f), key(0.375f, 4f, 10f, 8f), key(0.75f, 22f, 10f, 8f), key(1.125f, 4f, 10f, 8f), key(1.5f, 22f, 10f, 8f), key(1.875f, 4f, 10f, 8f), key(2.25f, 22f, 10f, 8f), key(2.625f, 4f, 10f, 8f), key(3f, 22f, 10f, 8f)))
			.addAnimation("coda", turn(false, key(0f, 82f, 0f, 10f)))
			.addAnimation("coda_punta", turn(false, key(0f, -6f, 0f, 24f))).build();
	public static final AnimationDefinition GATTO_SPAVENTO = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("body", turn(true, key(0f, 0f, 0f, -0.8f), key(0.1f, 0f, 0f, 0.8f), key(0.2f, 0f, 0f, -0.8f), key(0.3f, 0f, 0f, 0.8f), key(0.4f, 0f, 0f, -0.8f), key(0.5f, 0f, 0f, 0.8f), key(0.6f, 0f, 0f, -0.8f), key(0.7f, 0f, 0f, 0.8f), key(0.8f, 0f, 0f, -0.8f), key(0.9f, 0f, 0f, 0.8f), key(1f, 0f, 0f, -0.8f), key(1.1f, 0f, 0f, 0.8f), key(1.2f, 0f, 0f, -0.8f), key(1.3f, 0f, 0f, 0.8f), key(1.4f, 0f, 0f, -0.8f), key(1.5f, 0f, 0f, 0.8f), key(1.6f, 0f, 0f, -0.8f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -1.4f, 0f}))
			.addAnimation("collo", turn(false, key(0f, 10f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, -8f, 0f, 0f), key(0.5f, -4f, -16f, 0f), key(0.9f, -22f, 0f, 0f), key(1.2f, -22f, 0f, 0f), key(1.6f, -8f, 0f, 0f)))
			.addAnimation("orecchio_destro", turn(false, key(0f, 10f, 0f, 44f)))
			.addAnimation("orecchio_sinistro", turn(false, key(0f, 10f, 0f, -44f)))
			.addAnimation("coda", turn(false, key(0f, 112f, 0f, 0f)))
			.addAnimation("coda_punta", turn(false, key(0f, 18f, 0f, 0f)))
			.addAnimation("zampa_ds", turn(false, key(0f, -22f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(false, key(0f, -12f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(false, key(0f, 24f, 0f, 0f)))
			.addAnimation("zampa_pd", turn(false, key(0f, 14f, 0f, 0f))).build();
	public static final AnimationDefinition GATTO_CIAMBELLA = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("body", shift(new float[] {0f, 0f, -5.7f, 0f}, new float[] {1.25f, 0f, -5.5f, 0f}, new float[] {2.5f, 0f, -5.7f, 0f}, new float[] {3.75f, 0f, -5.5f, 0f}, new float[] {5f, 0f, -5.7f, 0f}))
			.addAnimation("collo", turn(false, key(0f, 14f, -24f, 0f)))
			.addAnimation("testa", turn(false, key(0f, 10f, -20f, 8f)))
			.addAnimation("coda", turn(false, key(0f, 52f, 0f, 34f)))
			.addAnimation("coda_punta", turn(false, key(0f, 0f, 0f, 60f)))
			.addAnimation("zampa_ds", turn(false, key(0f, -84f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(false, key(0f, -84f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(false, key(0f, -84f, 0f, 0f)))
			.addAnimation("zampa_pd", turn(false, key(0f, -84f, 0f, 0f))).build();
	public static final AnimationDefinition GATTO_PASSI = AnimationDefinition.Builder.withLength(0.8f).looping()
			.addAnimation("zampa_ds", turn(true, key(0f, -28f, 0f, 0f), key(0.4f, 28f, 0f, 0f), key(0.8f, -28f, 0f, 0f)))
			.addAnimation("zampa_pd", turn(true, key(0f, -26f, 0f, 0f), key(0.4f, 26f, 0f, 0f), key(0.8f, -26f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(true, key(0f, 28f, 0f, 0f), key(0.4f, -28f, 0f, 0f), key(0.8f, 28f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(true, key(0f, 26f, 0f, 0f), key(0.4f, -26f, 0f, 0f), key(0.8f, 26f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 6f, 0f, -5f), key(0.4f, 6f, 0f, 5f), key(0.8f, 6f, 0f, -5f)))
			.addAnimation("testa", turn(true, key(0f, 2f, 0f, 0f), key(0.2f, -2f, 0f, 0f), key(0.4f, 2f, 0f, 0f), key(0.6f, -2f, 0f, 0f), key(0.8f, 2f, 0f, 0f))).build();
}
