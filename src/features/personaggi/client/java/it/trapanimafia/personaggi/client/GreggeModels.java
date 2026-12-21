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
 * The sheep and the dog of the flocks, as the Blockbench MCP exports them from art/blockbench/fauna. Written by tools/gen_gregge.py: do not change it by hand.
 */
public final class GreggeModels {
	private GreggeModels() {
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

	public static LayerDefinition pecora() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -3f, -7f, 8f, 8f, 14f, new CubeDeformation(0.35f))
				.texOffs(0, 22).addBox(-3f, -4f, -6f, 6f, 1f, 12f, new CubeDeformation(0.3f))
				.texOffs(0, 35).addBox(-2f, 4.6f, 2f, 4f, 1f, 4f), PartPose.offset(0f, 14f, 0f));
		body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(0, 40).addBox(-1f, 0f, 0f, 2f, 6f, 1f), PartPose.offsetAndRotation(0f, -1f, 7f, 0.2443f, 0f, 0f));
		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(36, 22).addBox(-2.5f, -4f, -4f, 5f, 6f, 5f, new CubeDeformation(0.1f))
				.texOffs(20, 40).addBox(-3f, 0.6f, -4f, 6f, 1f, 5f, new CubeDeformation(-0.2f))
				.texOffs(60, 35).addBox(-1f, 1f, -4.6f, 2f, 3f, 2f), PartPose.offset(0f, -1f, -6f));
		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(56, 22).addBox(-2f, -2.5f, -6f, 4f, 5f, 7f)
				.texOffs(16, 35).addBox(-1.5f, 0f, -7f, 3f, 3f, 1f)
				.texOffs(24, 35).addBox(-2f, -3f, -2f, 4f, 1f, 4f, new CubeDeformation(0.2f)), PartPose.offset(0f, -3f, -3f));
		testa.addOrReplaceChild("orecchio_destro", CubeListBuilder.create().texOffs(6, 40).addBox(-1f, -0.5f, -1f, 1f, 5f, 2f), PartPose.offsetAndRotation(-2f, -1.5f, -1f, 0f, 0f, -0.4887f));
		testa.addOrReplaceChild("corno_destro", CubeListBuilder.create().texOffs(40, 35).addBox(-1.8f, -1.5f, -0.5f, 2f, 2f, 3f)
				.texOffs(12, 40).addBox(-3.2f, -1f, 1f, 2f, 4f, 2f)
				.texOffs(50, 35).addBox(-3.2f, 1.5f, -2f, 2f, 2f, 3f), PartPose.offset(-1.8f, -2f, -1f));
		testa.addOrReplaceChild("orecchio_sinistro", CubeListBuilder.create().texOffs(6, 40).addBox(0f, -0.5f, -1f, 1f, 5f, 2f), PartPose.offsetAndRotation(2f, -1.5f, -1f, 0f, 0f, 0.4887f));
		testa.addOrReplaceChild("corno_sinistro", CubeListBuilder.create().texOffs(40, 35).addBox(-0.2f, -1.5f, -0.5f, 2f, 2f, 3f)
				.texOffs(12, 40).addBox(1.2f, -1f, 1f, 2f, 4f, 2f)
				.texOffs(50, 35).addBox(1.2f, 1.5f, -2f, 2f, 2f, 3f), PartPose.offset(1.8f, -2f, -1f));
		body.addOrReplaceChild("zampa_ds", CubeListBuilder.create().texOffs(0, 47).addBox(-1f, 0f, -1f, 2f, 6f, 2f), PartPose.offset(-2.5f, 4f, -4f));
		body.addOrReplaceChild("zampa_dd", CubeListBuilder.create().texOffs(0, 47).addBox(-1f, 0f, -1f, 2f, 6f, 2f), PartPose.offset(2.5f, 4f, -4f));
		body.addOrReplaceChild("zampa_ps", CubeListBuilder.create().texOffs(0, 47).addBox(-1f, 0f, -1f, 2f, 6f, 2f), PartPose.offset(-2.5f, 4f, 5f));
		body.addOrReplaceChild("zampa_pd", CubeListBuilder.create().texOffs(0, 47).addBox(-1f, 0f, -1f, 2f, 6f, 2f), PartPose.offset(2.5f, 4f, 5f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	public static LayerDefinition cane() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -4f, -7f, 7f, 8f, 7f, new CubeDeformation(0.3f))
				.texOffs(28, 0).addBox(-3f, -3f, 0f, 6f, 6f, 8f, new CubeDeformation(0.3f))
				.texOffs(56, 0).addBox(-3f, 3.4f, -6f, 6f, 2f, 12f), PartPose.offset(0f, 14f, 0f));
		body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(92, 0).addBox(-1.5f, -1f, -1f, 3f, 9f, 3f, new CubeDeformation(0.1f)), PartPose.offsetAndRotation(0f, -2f, 8f, 0.9076f, 0f, 0f));
		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(104, 0).addBox(-3f, -4f, -3f, 6f, 6f, 4f, new CubeDeformation(0.25f))
				.texOffs(14, 27).addBox(-3f, 0.6f, -3f, 6f, 1f, 4f, new CubeDeformation(0.35f)), PartPose.offset(0f, -2f, -6f));
		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(0, 15).addBox(-3f, -3f, -5f, 6f, 6f, 6f)
				.texOffs(0, 27).addBox(-1.5f, 0f, -9f, 3f, 3f, 4f), PartPose.offset(0f, -3f, -2f));
		testa.addOrReplaceChild("orecchio_destro", CubeListBuilder.create().texOffs(24, 15).addBox(-1f, -0.5f, -2f, 1f, 5f, 3f), PartPose.offsetAndRotation(-3f, -2f, -2f, 0f, 0f, -0.2094f));
		testa.addOrReplaceChild("orecchio_sinistro", CubeListBuilder.create().texOffs(24, 15).addBox(0f, -0.5f, -2f, 1f, 5f, 3f), PartPose.offsetAndRotation(3f, -2f, -2f, 0f, 0f, 0.2094f));
		body.addOrReplaceChild("zampa_ds", CubeListBuilder.create().texOffs(32, 15).addBox(-1.75f, 0f, -1f, 3f, 7f, 2f, new CubeDeformation(-0.15f)), PartPose.offset(-2.25f, 3f, -5f));
		body.addOrReplaceChild("zampa_dd", CubeListBuilder.create().texOffs(32, 15).addBox(-1.75f, 0f, -1f, 3f, 7f, 2f, new CubeDeformation(-0.15f)), PartPose.offset(2.25f, 3f, -5f));
		body.addOrReplaceChild("zampa_ps", CubeListBuilder.create().texOffs(32, 15).addBox(-1.75f, 0f, -1f, 3f, 7f, 2f, new CubeDeformation(-0.15f)), PartPose.offset(-2.25f, 3f, 6f));
		body.addOrReplaceChild("zampa_pd", CubeListBuilder.create().texOffs(32, 15).addBox(-1.75f, 0f, -1f, 3f, 7f, 2f, new CubeDeformation(-0.15f)), PartPose.offset(2.25f, 3f, 6f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	public static final AnimationDefinition PECORA_RIPOSO = AnimationDefinition.Builder.withLength(6f).looping()
			.addAnimation("collo", turn(true, key(0f, -8f, 0f, 0f), key(2f, -4f, -10f, 0f), key(3.4f, -6f, 14f, 0f), key(6f, -8f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(2.6f, 4f, 0f, 6f), key(4f, -2f, 0f, 0f), key(6f, 0f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 2f, 0f, -4f), key(1.5f, -2f, 0f, 4f), key(3f, 2f, 0f, -4f), key(4.5f, -2f, 0f, 4f), key(6f, 2f, 0f, -4f)))
			.addAnimation("orecchio_destro", turn(true, key(0f, 0f, 0f, 0f), key(1.8f, 0f, 0f, 0f), key(1.95f, 0f, 0f, -26f), key(2.1f, 0f, 0f, 0f), key(6f, 0f, 0f, 0f)))
			.addAnimation("orecchio_sinistro", turn(true, key(0f, 0f, 0f, 0f), key(4.4f, 0f, 0f, 0f), key(4.55f, 0f, 0f, 26f), key(4.7f, 0f, 0f, 0f), key(6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition PECORA_BRUCA = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("collo", turn(true, key(0f, 58f, 0f, 0f), key(1.6f, 60f, -9f, 0f), key(3.2f, 58f, 10f, 0f), key(5f, 58f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 6f, 0f, 0f), key(0.25f, -2f, 0f, 0f), key(0.5f, 6f, 0f, 0f), key(0.75f, -2f, 0f, 0f), key(1f, 6f, 0f, 0f), key(1.25f, -2f, 0f, 0f), key(1.5f, 6f, 0f, 0f), key(1.75f, -2f, 0f, 0f), key(2f, 6f, 0f, 0f), key(2.25f, -2f, 0f, 0f), key(2.5f, 6f, 0f, 0f), key(2.75f, -2f, 0f, 0f), key(3f, 6f, 0f, 0f), key(3.25f, -2f, 0f, 0f), key(3.5f, 6f, 0f, 0f), key(3.75f, -2f, 0f, 0f), key(4f, 6f, 0f, 0f), key(4.25f, -2f, 0f, 0f), key(4.5f, 6f, 0f, 0f), key(4.75f, -2f, 0f, 0f), key(5f, 6f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 0f, 0f, -7f), key(0.5f, 0f, 0f, 7f), key(1f, 0f, 0f, -7f), key(1.5f, 0f, 0f, 7f), key(2f, 0f, 0f, -7f), key(2.5f, 0f, 0f, 7f), key(3f, 0f, 0f, -7f), key(3.5f, 0f, 0f, 7f), key(4f, 0f, 0f, -7f), key(4.5f, 0f, 0f, 7f), key(5f, 0f, 0f, -7f))).build();
	public static final AnimationDefinition PECORA_BELA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("collo", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, -16f, 0f, 0f), key(1.2f, -14f, 0f, 0f), key(1.6f, 0f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, -10f, 0f, 0f), key(0.5f, -2f, 0f, 0f), key(0.75f, -10f, 0f, 0f), key(1f, -3f, 0f, 0f), key(1.6f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition PECORA_SDRAIATA = AnimationDefinition.Builder.withLength(6f).looping()
			.addAnimation("body", shift(new float[] {0f, 0f, -5f, 0f}))
			.addAnimation("collo", turn(true, key(0f, -4f, 0f, 0f), key(3f, 0f, -16f, 0f), key(6f, -4f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 2f, 0f, 0f), key(0.3f, -3f, 0f, 2f), key(0.6f, 2f, 0f, 0f), key(0.9f, -3f, 0f, 2f), key(1.2f, 2f, 0f, 0f), key(1.5f, -3f, 0f, 2f), key(1.8f, 2f, 0f, 0f), key(2.1f, -3f, 0f, 2f), key(2.4f, 2f, 0f, 0f), key(2.7f, -3f, 0f, 2f), key(3f, 2f, 0f, 0f), key(3.3f, -3f, 0f, 2f), key(3.6f, 2f, 0f, 0f), key(3.9f, -3f, 0f, 2f), key(4.2f, 2f, 0f, 0f), key(4.5f, -3f, 0f, 2f), key(4.8f, 2f, 0f, 0f), key(5.1f, -3f, 0f, 2f), key(5.4f, 2f, 0f, 0f), key(5.7f, -3f, 0f, 2f), key(6f, 2f, 0f, 0f)))
			.addAnimation("zampa_ds", turn(false, key(0f, 78f, 0f, 10f)))
			.addAnimation("zampa_dd", turn(false, key(0f, 78f, 0f, -10f)))
			.addAnimation("zampa_ps", turn(false, key(0f, -82f, 0f, 10f)))
			.addAnimation("zampa_pd", turn(false, key(0f, -82f, 0f, -10f))).build();
	public static final AnimationDefinition PECORA_PASSI = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("zampa_ds", turn(true, key(0f, -26f, 0f, 0f), key(0.5f, 26f, 0f, 0f), key(1f, -26f, 0f, 0f)))
			.addAnimation("zampa_pd", turn(true, key(0f, -24f, 0f, 0f), key(0.5f, 24f, 0f, 0f), key(1f, -24f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(true, key(0f, 26f, 0f, 0f), key(0.5f, -26f, 0f, 0f), key(1f, 26f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(true, key(0f, 24f, 0f, 0f), key(0.5f, -24f, 0f, 0f), key(1f, 24f, 0f, 0f)))
			.addAnimation("collo", turn(true, key(0f, 3f, 0f, 0f), key(0.25f, -3f, 0f, 0f), key(0.5f, 3f, 0f, 0f), key(0.75f, -3f, 0f, 0f), key(1f, 3f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, -1.5f), key(0.5f, 0f, 0f, 1.5f), key(1f, 0f, 0f, -1.5f))).build();

	public static final AnimationDefinition CANE_RIPOSO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("coda", turn(true, key(0f, 0f, 14f, 0f), key(0.4f, 0f, -14f, 0f), key(0.8f, 0f, 14f, 0f), key(1.2f, 0f, -14f, 0f), key(1.6f, 0f, 14f, 0f), key(2f, 0f, -14f, 0f), key(2.4f, 0f, 14f, 0f), key(2.8f, 0f, -14f, 0f), key(3.2f, 0f, 14f, 0f), key(3.6f, 0f, -14f, 0f), key(4f, 0f, 14f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(1.2f, 0f, -24f, 0f), key(2.4f, -4f, 20f, 0f), key(4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition CANE_ABBAIA = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(0.12f, -22f, 0f, 0f), key(0.26f, -2f, 0f, 0f), key(0.4f, -22f, 0f, 0f), key(0.56f, -2f, 0f, 0f), key(1f, 0f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, -10f, 10f, 0f), key(0.25f, -10f, -10f, 0f), key(0.5f, -10f, 10f, 0f), key(0.75f, -10f, -10f, 0f), key(1f, -10f, 10f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.12f, -3f, 0f, 0f), key(0.3f, 0f, 0f, 0f), key(0.42f, -3f, 0f, 0f), key(1f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition CANE_SEDUTO = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("body", turn(false, key(0f, -32f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -3f, 1f}))
			.addAnimation("collo", turn(false, key(0f, 26f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(2f, 0f, -26f, 0f), key(3.4f, 0f, 22f, 6f), key(5f, 0f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 30f, 12f, 0f), key(0.5f, 30f, -12f, 0f), key(1f, 30f, 12f, 0f), key(1.5f, 30f, -12f, 0f), key(2f, 30f, 12f, 0f), key(2.5f, 30f, -12f, 0f), key(3f, 30f, 12f, 0f), key(3.5f, 30f, -12f, 0f), key(4f, 30f, 12f, 0f), key(4.5f, 30f, -12f, 0f), key(5f, 30f, 12f, 0f)))
			.addAnimation("zampa_ds", turn(false, key(0f, 32f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(false, key(0f, 32f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(false, key(0f, 104f, 0f, 8f)))
			.addAnimation("zampa_pd", turn(false, key(0f, 104f, 0f, -8f))).build();
	public static final AnimationDefinition CANE_PASSI = AnimationDefinition.Builder.withLength(0.7f).looping()
			.addAnimation("zampa_ds", turn(true, key(0f, -32f, 0f, 0f), key(0.35f, 32f, 0f, 0f), key(0.7f, -32f, 0f, 0f)))
			.addAnimation("zampa_pd", turn(true, key(0f, -30f, 0f, 0f), key(0.35f, 30f, 0f, 0f), key(0.7f, -30f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(true, key(0f, 32f, 0f, 0f), key(0.35f, -32f, 0f, 0f), key(0.7f, 32f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(true, key(0f, 30f, 0f, 0f), key(0.35f, -30f, 0f, 0f), key(0.7f, 30f, 0f, 0f)))
			.addAnimation("coda", turn(false, key(0f, -20f, 0f, 0f))).build();
}
