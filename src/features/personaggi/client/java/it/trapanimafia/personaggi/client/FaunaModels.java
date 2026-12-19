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
 * The flamingo and the gull as the Blockbench MCP exports them from art/blockbench/fauna, geometry and clips, at 32 pixels to the metre.
 * Written by tools/gen_fauna.py: change them there.
 */
public final class FaunaModels {
	private FaunaModels() {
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

	public static LayerDefinition fenicottero() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -3f, -6f, 8f, 8f, 12f)
				.texOffs(40, 0).addBox(-3f, -2f, -8f, 6f, 6f, 2f)
				.texOffs(56, 0).addBox(-3f, -2f, 6f, 6f, 5f, 4f)
				.texOffs(76, 0).addBox(-3f, -4f, -5f, 6f, 1f, 9f)
				.texOffs(76, 10).addBox(-3f, 5f, -4f, 6f, 1f, 8f), PartPose.offset(0f, -3f, 0f));
		body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(40, 9).addBox(-2.5f, -1f, -0.5f, 5f, 2f, 5f), PartPose.offsetAndRotation(0f, -1f, 9f, -0.2443f, 0f, 0f));
		PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create().texOffs(0, 40).addBox(-1.5f, -7.5f, -1.5f, 3f, 8f, 3f), PartPose.offset(0f, -1f, -6.5f));
		PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create().texOffs(12, 40).addBox(-1f, -7.5f, -1f, 2f, 8f, 2f), PartPose.offset(0f, -7f, 0f));
		PartDefinition neck3 = neck2.addOrReplaceChild("neck_3", CubeListBuilder.create().texOffs(12, 40).addBox(-1f, -7.5f, -1f, 2f, 8f, 2f), PartPose.offset(0f, -7f, 0f));
		PartDefinition neck4 = neck3.addOrReplaceChild("neck_4", CubeListBuilder.create().texOffs(12, 40).addBox(-1f, -7.5f, -1f, 2f, 8f, 2f), PartPose.offset(0f, -7f, 0f));
		neck4.addOrReplaceChild("head", CubeListBuilder.create().texOffs(20, 40).addBox(-1.5f, -2f, -2.5f, 3f, 3f, 4f)
				.texOffs(34, 40).addBox(-1f, -1.2f, -5.2f, 2f, 2f, 3f)
				.texOffs(44, 40).addBox(-1f, -0.4f, -6.4f, 2f, 3f, 2f), PartPose.offset(0f, -7f, 0f));
		body.addOrReplaceChild("folded", CubeListBuilder.create().texOffs(0, 20).addBox(-4.6f, -3f, -5f, 1f, 7f, 13f)
				.texOffs(28, 20).addBox(-3.6f, 1f, 7.5f, 1f, 2f, 5f)
				.texOffs(0, 20).mirror().addBox(3.6f, -3f, -5f, 1f, 7f, 13f).mirror(false)
				.texOffs(28, 20).mirror().addBox(2.6f, 1f, 7.5f, 1f, 2f, 5f).mirror(false), PartPose.offset(0f, 0f, 0f));
		PartDefinition rightWing = body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(40, 20).addBox(-10f, -0.5f, -1f, 10f, 1f, 10f), PartPose.offset(-4f, -2.5f, -5f));
		rightWing.addOrReplaceChild("right_tip", CubeListBuilder.create().texOffs(80, 20).addBox(-12f, -0.5f, -1f, 12f, 1f, 9f), PartPose.offset(-10f, 0f, 0f));
		PartDefinition leftWing = body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(40, 20).mirror().addBox(0f, -0.5f, -1f, 10f, 1f, 10f).mirror(false), PartPose.offset(4f, -2.5f, -5f));
		leftWing.addOrReplaceChild("left_tip", CubeListBuilder.create().texOffs(80, 20).mirror().addBox(0f, -0.5f, -1f, 12f, 1f, 9f).mirror(false), PartPose.offset(10f, 0f, 0f));
		PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(52, 40).addBox(-1f, -1f, -1f, 2f, 4f, 2f)
				.texOffs(60, 40).addBox(-0.5f, 2f, -0.5f, 1f, 9f, 1f), PartPose.offset(-2f, 2f, 1f));
		PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create().texOffs(68, 40).addBox(-1f, -1f, -1f, 2f, 2f, 2f, new CubeDeformation(-0.3f))
				.texOffs(64, 40).addBox(-0.5f, 0f, -0.5f, 1f, 11f, 1f), PartPose.offset(0f, 11f, 0f));
		rightShin.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(76, 40).addBox(-1.5f, -0.5f, -3.5f, 3f, 1f, 4f), PartPose.offset(0f, 10.5f, 0f));
		PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(52, 40).mirror().addBox(-1f, -1f, -1f, 2f, 4f, 2f).mirror(false)
				.texOffs(60, 40).mirror().addBox(-0.5f, 2f, -0.5f, 1f, 9f, 1f).mirror(false), PartPose.offset(2f, 2f, 1f));
		PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(68, 40).mirror().addBox(-1f, -1f, -1f, 2f, 2f, 2f, new CubeDeformation(-0.3f)).mirror(false)
				.texOffs(64, 40).mirror().addBox(-0.5f, 0f, -0.5f, 1f, 11f, 1f).mirror(false), PartPose.offset(0f, 11f, 0f));
		leftShin.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(76, 40).mirror().addBox(-1.5f, -0.5f, -3.5f, 3f, 1f, 4f).mirror(false), PartPose.offset(0f, 10.5f, 0f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	public static LayerDefinition gabbiano() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3f, -2.5f, -5f, 6f, 5f, 10f)
				.texOffs(32, 0).addBox(-2f, -2f, -7f, 4f, 4f, 2f)
				.texOffs(44, 0).addBox(-2f, -2f, 5f, 4f, 3f, 3f), PartPose.offset(0f, 17.5f, 0f));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(14, 15).addBox(-1.5f, -3f, -2.5f, 3f, 3f, 3f), PartPose.offset(0f, -1.5f, -5f));
		neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 15).addBox(-1.5f, -2.5f, -3f, 3f, 3f, 4f)
				.texOffs(26, 15).addBox(-0.5f, -1.8f, -6f, 1f, 2f, 3f), PartPose.offset(0f, -3f, -1f));
		body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(34, 15).addBox(-2f, -0.5f, 0f, 4f, 1f, 5f), PartPose.offset(0f, -1f, 7f));
		body.addOrReplaceChild("folded", CubeListBuilder.create().texOffs(0, 24).addBox(-3.6f, -2f, -5f, 1f, 4f, 10f)
				.texOffs(22, 24).addBox(-2.6f, -1.6f, 5f, 1f, 2f, 5f)
				.texOffs(0, 24).mirror().addBox(2.6f, -2f, -5f, 1f, 4f, 10f).mirror(false)
				.texOffs(22, 24).mirror().addBox(1.6f, -1.6f, 5f, 1f, 2f, 5f).mirror(false), PartPose.offset(0f, -0.5f, 0f));
		PartDefinition rightWing = body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 38).addBox(-10f, -0.5f, -1f, 10f, 1f, 6f), PartPose.offset(-3f, -2f, -3f));
		rightWing.addOrReplaceChild("right_tip", CubeListBuilder.create().texOffs(0, 45).addBox(-10f, -0.5f, -1f, 10f, 1f, 5f), PartPose.offset(-10f, 0f, 0f));
		PartDefinition leftWing = body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 38).mirror().addBox(0f, -0.5f, -1f, 10f, 1f, 6f).mirror(false), PartPose.offset(3f, -2f, -3f));
		leftWing.addOrReplaceChild("left_tip", CubeListBuilder.create().texOffs(0, 45).mirror().addBox(0f, -0.5f, -1f, 10f, 1f, 5f).mirror(false), PartPose.offset(10f, 0f, 0f));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(34, 24).addBox(-0.5f, 0f, -0.5f, 1f, 4f, 1f)
				.texOffs(38, 24).addBox(-1.5f, 3.5f, -2.5f, 3f, 1f, 3f), PartPose.offset(-1.5f, 19.5f, 0.5f));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(34, 24).mirror().addBox(-0.5f, 0f, -0.5f, 1f, 4f, 1f).mirror(false)
				.texOffs(38, 24).mirror().addBox(-1.5f, 3.5f, -2.5f, 3f, 1f, 3f).mirror(false), PartPose.offset(1.5f, 19.5f, 0.5f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static final AnimationDefinition FENICOTTERO_RIPOSO = AnimationDefinition.Builder.withLength(6f).looping()
			.addAnimation("neck_1", turn(false, key(0f, 78f, 0f, 0f)))
			.addAnimation("neck_2", turn(false, key(0f, -106f, 0f, 0f)))
			.addAnimation("neck_3", turn(false, key(0f, 6f, 0f, 0f)))
			.addAnimation("neck_4", turn(false, key(0f, 70f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, -48f, 14f, 0f), key(1.5f, -44f, 0f, 0f), key(3f, -48f, -14f, 0f), key(4.5f, -44f, 0f, 0f), key(6f, -48f, 14f, 0f)))
			.addAnimation("left_leg", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("left_shin", turn(false, key(0f, -158f, 0f, 0f)))
			.addAnimation("left_foot", turn(false, key(0f, -96f, 0f, 0f))).build();
	public static final AnimationDefinition FENICOTTERO_DORME = AnimationDefinition.Builder.withLength(6f).looping()
			.addAnimation("neck_1", turn(false, key(0f, 66f, 0f, 0f)))
			.addAnimation("neck_2", turn(false, key(0f, -90f, 0f, 0f)))
			.addAnimation("neck_3", turn(false, key(0f, -74f, 0f, 0f)))
			.addAnimation("neck_4", turn(false, key(0f, -28f, 0f, 0f)))
			.addAnimation("head", turn(false, key(0f, -66f, 0f, 0f)))
			.addAnimation("left_leg", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("left_shin", turn(false, key(0f, -158f, 0f, 0f)))
			.addAnimation("left_foot", turn(false, key(0f, -96f, 0f, 0f))).build();
	public static final AnimationDefinition FENICOTTERO_PASCOLO = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("body", turn(false, key(0f, 10f, 0f, 0f)))
			.addAnimation("neck_1", turn(false, key(0f, 94f, 0f, 0f)))
			.addAnimation("neck_2", turn(false, key(0f, 42f, 0f, 0f)))
			.addAnimation("neck_3", turn(false, key(0f, 30f, 0f, 0f)))
			.addAnimation("neck_4", turn(false, key(0f, 24f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, -28f, 9f, 0f), key(0.75f, -35f, 0f, 0f), key(1.5f, -28f, -9f, 0f), key(2.25f, -35f, 0f, 0f), key(3f, -28f, 9f, 0f))).build();
	public static final AnimationDefinition FENICOTTERO_ALLERTA = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("neck_1", turn(false, key(0f, 22f, 0f, 0f)))
			.addAnimation("neck_2", turn(false, key(0f, -24f, 0f, 0f)))
			.addAnimation("neck_3", turn(false, key(0f, -2f, 0f, 0f)))
			.addAnimation("neck_4", turn(false, key(0f, 8f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, -4f, 26f, 0f), key(1f, -1f, 0f, 0f), key(2f, -4f, -26f, 0f), key(3f, -1f, 0f, 0f), key(4f, -4f, 26f, 0f))).build();
	public static final AnimationDefinition FENICOTTERO_PASSI = AnimationDefinition.Builder.withLength(1.4f).looping()
			.addAnimation("right_leg", turn(true, key(0f, 20f, 0f, 0f), key(0.7f, -20f, 0f, 0f), key(1.4f, 20f, 0f, 0f)))
			.addAnimation("right_shin", turn(true, key(0f, 0f, 0f, 0f), key(0.7f, 0f, 0f, 0f), key(1.05f, -44f, 0f, 0f), key(1.4f, 0f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, -20f, 0f, 0f), key(0.7f, 20f, 0f, 0f), key(1.4f, -20f, 0f, 0f)))
			.addAnimation("left_shin", turn(true, key(0f, 0f, 0f, 0f), key(0.35f, -44f, 0f, 0f), key(0.7f, 0f, 0f, 0f), key(1.4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition FENICOTTERO_VOLO = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("neck_1", turn(false, key(0f, 82f, 0f, 0f)))
			.addAnimation("neck_2", turn(false, key(0f, 6f, 0f, 0f)))
			.addAnimation("neck_3", turn(false, key(0f, 2f, 0f, 0f)))
			.addAnimation("neck_4", turn(false, key(0f, -4f, 0f, 0f)))
			.addAnimation("head", turn(false, key(0f, -78f, 0f, 0f)))
			.addAnimation("right_wing", turn(true, key(0f, 0f, 0f, 46f), key(0.3f, 0f, 0f, -30f), key(0.6f, 0f, 0f, 46f)))
			.addAnimation("left_wing", turn(true, key(0f, 0f, 0f, -46f), key(0.3f, 0f, 0f, 30f), key(0.6f, 0f, 0f, -46f)))
			.addAnimation("right_tip", turn(true, key(0f, 0f, 0f, -20f), key(0.15f, 0f, 0f, 16f), key(0.3f, 0f, 0f, 10f), key(0.45f, 0f, 0f, -34f), key(0.6f, 0f, 0f, -20f)))
			.addAnimation("left_tip", turn(true, key(0f, 0f, 0f, 20f), key(0.15f, 0f, 0f, -16f), key(0.3f, 0f, 0f, -10f), key(0.45f, 0f, 0f, 34f), key(0.6f, 0f, 0f, 20f)))
			.addAnimation("right_leg", turn(false, key(0f, 90f, 0f, 0f)))
			.addAnimation("left_leg", turn(false, key(0f, 90f, 0f, 0f)))
			.addAnimation("right_foot", turn(false, key(0f, 84f, 0f, 0f)))
			.addAnimation("left_foot", turn(false, key(0f, 84f, 0f, 0f))).build();
	public static final AnimationDefinition FENICOTTERO_PLANA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("neck_1", turn(false, key(0f, 74f, 0f, 0f)))
			.addAnimation("neck_2", turn(false, key(0f, 10f, 0f, 0f)))
			.addAnimation("neck_3", turn(false, key(0f, 4f, 0f, 0f)))
			.addAnimation("neck_4", turn(false, key(0f, -6f, 0f, 0f)))
			.addAnimation("head", turn(false, key(0f, -76f, 0f, 0f)))
			.addAnimation("right_wing", turn(true, key(0f, 0f, 0f, 9f), key(1f, 0f, 0f, 13f), key(2f, 0f, 0f, 9f)))
			.addAnimation("left_wing", turn(true, key(0f, 0f, 0f, -9f), key(1f, 0f, 0f, -13f), key(2f, 0f, 0f, -9f)))
			.addAnimation("right_tip", turn(true, key(0f, 0f, 0f, -12f), key(1f, 0f, 0f, -8f), key(2f, 0f, 0f, -12f)))
			.addAnimation("left_tip", turn(true, key(0f, 0f, 0f, 12f), key(1f, 0f, 0f, 8f), key(2f, 0f, 0f, 12f)))
			.addAnimation("right_leg", turn(false, key(0f, 78f, 0f, 0f)))
			.addAnimation("left_leg", turn(false, key(0f, 78f, 0f, 0f)))
			.addAnimation("right_foot", turn(false, key(0f, 70f, 0f, 0f)))
			.addAnimation("left_foot", turn(false, key(0f, 70f, 0f, 0f))).build();

	public static final AnimationDefinition GABBIANO_POSATO = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("head", turn(true, key(0f, 0f, 24f, 0f), key(1.6f, 0f, 24f, 0f), key(2f, 0f, -18f, 0f), key(3.6f, -4f, -22f, 0f), key(4.2f, 0f, 24f, 0f), key(5f, 0f, 24f, 0f))).build();
	public static final AnimationDefinition GABBIANO_GRIDO = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("neck", turn(true, key(0f, 20f, 0f, 0f), key(0.4f, -14f, 0f, 0f), key(1.2f, -14f, 0f, 0f), key(1.6f, 20f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 10f, 0f, 0f), key(0.4f, -46f, 0f, 0f), key(0.7f, -38f, 0f, 0f), key(1f, -48f, 0f, 0f), key(1.2f, -40f, 0f, 0f), key(1.6f, 10f, 0f, 0f))).build();
	public static final AnimationDefinition GABBIANO_PASSI = AnimationDefinition.Builder.withLength(0.5f).looping()
			.addAnimation("right_leg", turn(true, key(0f, 26f, 0f, 0f), key(0.25f, -26f, 0f, 0f), key(0.5f, 26f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, -26f, 0f, 0f), key(0.25f, 26f, 0f, 0f), key(0.5f, -26f, 0f, 0f))).build();
	public static final AnimationDefinition GABBIANO_VOLO = AnimationDefinition.Builder.withLength(0.5f).looping()
			.addAnimation("neck", turn(false, key(0f, 34f, 0f, 0f)))
			.addAnimation("head", turn(false, key(0f, -26f, 0f, 0f)))
			.addAnimation("right_wing", turn(true, key(0f, 0f, 0f, 38f), key(0.25f, 0f, 0f, -24f), key(0.5f, 0f, 0f, 38f)))
			.addAnimation("left_wing", turn(true, key(0f, 0f, 0f, -38f), key(0.25f, 0f, 0f, 24f), key(0.5f, 0f, 0f, -38f)))
			.addAnimation("right_tip", turn(true, key(0f, 0f, 0f, -16f), key(0.125f, 0f, 0f, 14f), key(0.25f, 0f, 0f, 8f), key(0.375f, 0f, 0f, -32f), key(0.5f, 0f, 0f, -16f)))
			.addAnimation("left_tip", turn(true, key(0f, 0f, 0f, 16f), key(0.125f, 0f, 0f, -14f), key(0.25f, 0f, 0f, -8f), key(0.375f, 0f, 0f, 32f), key(0.5f, 0f, 0f, 16f)))
			.addAnimation("right_leg", turn(false, key(0f, 84f, 0f, 0f)))
			.addAnimation("left_leg", turn(false, key(0f, 84f, 0f, 0f))).build();
	public static final AnimationDefinition GABBIANO_PLANA = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("neck", turn(false, key(0f, 34f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, -22f, 10f, 0f), key(1.5f, -30f, -10f, 0f), key(3f, -22f, 10f, 0f)))
			.addAnimation("right_wing", turn(true, key(0f, 0f, 0f, 13f), key(1.5f, 0f, 0f, 17f), key(3f, 0f, 0f, 13f)))
			.addAnimation("left_wing", turn(true, key(0f, 0f, 0f, -13f), key(1.5f, 0f, 0f, -17f), key(3f, 0f, 0f, -13f)))
			.addAnimation("right_tip", turn(true, key(0f, 0f, 0f, -20f), key(1.5f, 0f, 0f, -15f), key(3f, 0f, 0f, -20f)))
			.addAnimation("left_tip", turn(true, key(0f, 0f, 0f, 20f), key(1.5f, 0f, 0f, 15f), key(3f, 0f, 0f, 20f)))
			.addAnimation("right_leg", turn(false, key(0f, 84f, 0f, 0f)))
			.addAnimation("left_leg", turn(false, key(0f, 84f, 0f, 0f))).build();
}
