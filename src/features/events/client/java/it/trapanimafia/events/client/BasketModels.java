package it.trapanimafia.events.client;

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
 * The players, the referees and the ball of the basketball, as the Blockbench MCP exports them from art/blockbench/basket, geometry and clips, sixteen pixels
 * to the metre. Written by tools/gen_cestisti.py: change them there.
 */
public final class BasketModels {
	private BasketModels() {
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

	/** How large a bone is in a clip, next to nothing when it is not there: time, x, y, z. */
	private static AnimationChannel size(float[]... keys) {
		Keyframe[] out = new Keyframe[keys.length];
		for (int k = 0; k < keys.length; k++) {
			out[k] = new Keyframe(keys[k][0], KeyframeAnimations.scaleVec(keys[k][1], keys[k][2], keys[k][3]), AnimationChannel.Interpolations.LINEAR);
		}
		return new AnimationChannel(AnimationChannel.Targets.SCALE, out);
	}

	public static LayerDefinition cestista() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition tutto = root.addOrReplaceChild("tutto", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition corpo = tutto.addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -12f, -2f, 8f, 12f, 4f), PartPose.offset(0f, -15f, 0f));
		corpo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(24, 0).addBox(-3f, -6f, -3f, 6f, 6f, 6f), PartPose.offset(0f, -12f, 0f));
		corpo.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(48, 0).addBox(-1.5f, 0f, -1.5f, 3f, 11f, 3f), PartPose.offset(-5.5f, -11f, 0f));
		corpo.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(48, 0).mirror().addBox(-1.5f, 0f, -1.5f, 3f, 11f, 3f).mirror(false), PartPose.offset(5.5f, -11f, 0f));
		tutto.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2f, 0f, -2f, 4f, 15f, 4f), PartPose.offset(-2f, -15f, 0f));
		tutto.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2f, 0f, -2f, 4f, 15f, 4f).mirror(false), PartPose.offset(2f, -15f, 0f));
		tutto.addOrReplaceChild("palla", CubeListBuilder.create().texOffs(0, 35).addBox(-9.5f, -6f, -7.5f, 5f, 5f, 5f), PartPose.offset(0f, 0f, 0f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	public static LayerDefinition arbitro() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition tutto = root.addOrReplaceChild("tutto", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition corpo = tutto.addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -12f, -2f, 8f, 12f, 4f), PartPose.offset(0f, -15f, 0f));
		corpo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(24, 0).addBox(-3f, -6f, -3f, 6f, 6f, 6f), PartPose.offset(0f, -12f, 0f));
		corpo.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(48, 0).addBox(-1.5f, 0f, -1.5f, 3f, 11f, 3f), PartPose.offset(-5.5f, -11f, 0f));
		corpo.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(48, 0).mirror().addBox(-1.5f, 0f, -1.5f, 3f, 11f, 3f).mirror(false), PartPose.offset(5.5f, -11f, 0f));
		tutto.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2f, 0f, -2f, 4f, 15f, 4f), PartPose.offset(-2f, -15f, 0f));
		tutto.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2f, 0f, -2f, 4f, 15f, 4f).mirror(false), PartPose.offset(2f, -15f, 0f));
		tutto.addOrReplaceChild("palla", CubeListBuilder.create().texOffs(0, 35).addBox(-9.5f, -6f, -7.5f, 5f, 5f, 5f), PartPose.offset(0f, 0f, 0f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	public static LayerDefinition pallone() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("palla", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -2.5f, -2.5f, 5f, 5f, 5f), PartPose.offset(0f, 21.5f, 0f));
		return LayerDefinition.create(mesh, 32, 16);
	}

	public static final AnimationDefinition CESTISTA_ATTESA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("corpo", turn(true, key(0f, 0f, 0f, 0f), key(1f, -2f, 0f, 1.5f), key(2f, 0f, 0f, 0f)))
			.addAnimation("right_arm", turn(false, key(0f, 0f, 0f, 8f)))
			.addAnimation("left_arm", turn(false, key(0f, 0f, 0f, -8f)))
			.addAnimation("palla", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition CESTISTA_CORSA = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("right_leg", turn(true, key(0f, -40f, 0f, 0f), key(0.3f, 40f, 0f, 0f), key(0.6f, -40f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 40f, 0f, 0f), key(0.3f, -40f, 0f, 0f), key(0.6f, 40f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, 34f, 0f, 0f), key(0.3f, -34f, 0f, 0f), key(0.6f, 34f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -34f, 0f, 0f), key(0.3f, 34f, 0f, 0f), key(0.6f, -34f, 0f, 0f)))
			.addAnimation("tutto", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.15f, 0f, 0.8f, 0f}, new float[] {0.3f, 0f, 0f, 0f}, new float[] {0.45f, 0f, 0.8f, 0f}, new float[] {0.6f, 0f, 0f, 0f}))
			.addAnimation("palla", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition CESTISTA_PALLEGGIO = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("right_leg", turn(true, key(0f, -34f, 0f, 0f), key(0.3f, 34f, 0f, 0f), key(0.6f, -34f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 34f, 0f, 0f), key(0.3f, -34f, 0f, 0f), key(0.6f, 34f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, -38f, 0f, 6f), key(0.15f, -18f, 0f, 6f), key(0.3f, -38f, 0f, 6f), key(0.45f, -18f, 0f, 6f), key(0.6f, -38f, 0f, 6f)))
			.addAnimation("left_arm", turn(true, key(0f, -34f, 0f, 0f), key(0.3f, 34f, 0f, 0f), key(0.6f, -34f, 0f, 0f)))
			.addAnimation("tutto", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.15f, 0f, 0.8f, 0f}, new float[] {0.3f, 0f, 0f, 0f}, new float[] {0.45f, 0f, 0.8f, 0f}, new float[] {0.6f, 0f, 0f, 0f}))
			.addAnimation("palla", shift(new float[] {0f, -1.5f, 9f, 0f}, new float[] {0.15f, -1.5f, 0f, 0f}, new float[] {0.3f, -1.5f, 9f, 0f}, new float[] {0.45f, -1.5f, 0f, 0f}, new float[] {0.6f, -1.5f, 9f, 0f})).build();
	public static final AnimationDefinition CESTISTA_TIRO = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("tutto", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.25f, 0f, -1.5f, 0f}, new float[] {0.5f, 0f, 6f, 0f}, new float[] {0.75f, 0f, 0.5f, 0f}, new float[] {1.2f, 0f, 0f, 0f}))
			.addAnimation("right_leg", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 22f, 0f, 0f), key(0.5f, -6f, 0f, 0f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 22f, 0f, 0f), key(0.5f, -6f, 0f, 0f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, -70f, 0f, 0f), key(0.3f, -110f, 0f, 0f), key(0.55f, -172f, 0f, 0f), key(0.8f, -150f, 0f, 0f), key(1.2f, -20f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -70f, 0f, 0f), key(0.3f, -110f, 0f, 0f), key(0.55f, -165f, 0f, 0f), key(0.8f, -120f, 0f, 0f), key(1.2f, -20f, 0f, 0f)))
			.addAnimation("palla", shift(new float[] {0f, 4.5f, 13f, 3f}, new float[] {0.3f, 4.5f, 17f, 3.5f}, new float[] {0.55f, 4.5f, 26f, 4.5f}, new float[] {0.56f, 4.5f, 26f, 4.5f}))
			.addAnimation("palla", size(new float[] {0f, 1f, 1f, 1f}, new float[] {0.55f, 1f, 1f, 1f}, new float[] {0.56f, 0.001f, 0.001f, 0.001f}, new float[] {1.2f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition CESTISTA_PASSAGGIO = AnimationDefinition.Builder.withLength(0.5f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -60f, 0f, 10f), key(0.3f, -92f, 0f, 4f), key(0.5f, -70f, 0f, 8f)))
			.addAnimation("left_arm", turn(true, key(0f, -60f, 0f, -10f), key(0.3f, -92f, 0f, -4f), key(0.5f, -70f, 0f, -8f)))
			.addAnimation("corpo", turn(true, key(0f, 0f, 0f, 0f), key(0.3f, 8f, 0f, 0f), key(0.5f, 0f, 0f, 0f)))
			.addAnimation("palla", shift(new float[] {0f, 4.5f, 12f, 3f}, new float[] {0.3f, 4.5f, 13f, -2f}, new float[] {0.31f, 4.5f, 13f, -2f}))
			.addAnimation("palla", size(new float[] {0f, 1f, 1f, 1f}, new float[] {0.3f, 1f, 1f, 1f}, new float[] {0.31f, 0.001f, 0.001f, 0.001f}, new float[] {0.5f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition CESTISTA_DIFESA = AnimationDefinition.Builder.withLength(0.8f).looping()
			.addAnimation("tutto", shift(new float[] {0f, 0f, -1.5f, 0f}, new float[] {0.4f, -1f, -1.5f, 0f}, new float[] {0.8f, 0f, -1.5f, 0f}))
			.addAnimation("right_leg", turn(false, key(0f, 14f, 0f, 10f)))
			.addAnimation("left_leg", turn(false, key(0f, 14f, 0f, -10f)))
			.addAnimation("corpo", turn(false, key(0f, -14f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, -30f, 0f, 58f), key(0.4f, -40f, 0f, 50f), key(0.8f, -30f, 0f, 58f)))
			.addAnimation("left_arm", turn(true, key(0f, -30f, 0f, -58f), key(0.4f, -40f, 0f, -50f), key(0.8f, -30f, 0f, -58f)))
			.addAnimation("palla", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition CESTISTA_FESTA = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -170f, 0f, 12f), key(0.5f, -160f, 0f, 22f), key(1f, -170f, 0f, 12f)))
			.addAnimation("left_arm", turn(true, key(0f, -170f, 0f, -12f), key(0.5f, -160f, 0f, -22f), key(1f, -170f, 0f, -12f)))
			.addAnimation("tutto", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.25f, 0f, 2.5f, 0f}, new float[] {0.5f, 0f, 0f, 0f}, new float[] {0.75f, 0f, 2.5f, 0f}, new float[] {1f, 0f, 0f, 0f}))
			.addAnimation("palla", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();

	public static final AnimationDefinition ARBITRO_ATTESA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("corpo", turn(true, key(0f, 0f, 0f, 0f), key(1f, -2f, 0f, 1.5f), key(2f, 0f, 0f, 0f)))
			.addAnimation("right_arm", turn(false, key(0f, 0f, 0f, 8f)))
			.addAnimation("left_arm", turn(false, key(0f, 0f, 0f, -8f)))
			.addAnimation("palla", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition ARBITRO_CORSA = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("right_leg", turn(true, key(0f, -40f, 0f, 0f), key(0.3f, 40f, 0f, 0f), key(0.6f, -40f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 40f, 0f, 0f), key(0.3f, -40f, 0f, 0f), key(0.6f, 40f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, 34f, 0f, 0f), key(0.3f, -34f, 0f, 0f), key(0.6f, 34f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -34f, 0f, 0f), key(0.3f, 34f, 0f, 0f), key(0.6f, -34f, 0f, 0f)))
			.addAnimation("tutto", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.15f, 0f, 0.8f, 0f}, new float[] {0.3f, 0f, 0f, 0f}, new float[] {0.45f, 0f, 0.8f, 0f}, new float[] {0.6f, 0f, 0f, 0f}))
			.addAnimation("palla", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition ARBITRO_FISCHIO = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("right_arm", turn(false, key(0f, -168f, 0f, -6f)))
			.addAnimation("left_arm", turn(false, key(0f, 0f, 0f, -10f)))
			.addAnimation("testa", turn(false, key(0f, 8f, 0f, 0f)))
			.addAnimation("palla", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
}
