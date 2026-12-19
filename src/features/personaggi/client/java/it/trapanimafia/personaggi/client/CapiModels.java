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
 * Compare Saro Ventilatore, Don Ninnì Bustarella and Donna Concetta Cannolo as the Blockbench MCP exports them from
 * art/blockbench/personaggi, geometry and clips. Written by tools/gen_capi.py: change them there.
 */
public final class CapiModels {
	private CapiModels() {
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

	public static LayerDefinition saro() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 24).addBox(-4f, -12f, -2f, 8f, 12f, 4f)
				.texOffs(0, 40).addBox(-4f, -1f, -2f, 8f, 4f, 4f, new CubeDeformation(0.4f))
				.texOffs(16, 17).addBox(-4f, -0.4f, -2f, 8f, 1f, 4f, new CubeDeformation(0.15f))
				.texOffs(40, 17).addBox(-1.5f, -13.5f, -1.5f, 3f, 2f, 3f)
				.texOffs(8, 14).addBox(-0.5f, -13.1f, -2.2f, 1f, 1f, 1f, new CubeDeformation(-0.12f))
				.texOffs(52, 17).addBox(-2.5f, -12f, -2f, 5f, 1f, 4f, new CubeDeformation(0.15f)), PartPose.offset(0f, 11f, 0f));
		body.addOrReplaceChild("cravatta", CubeListBuilder.create().texOffs(12, 14).addBox(-1f, 1.6f, -0.7f, 2f, 1f, 1f, new CubeDeformation(0.05f))
				.texOffs(0, 48).addBox(-1f, 2.4f, -0.6f, 2f, 8f, 1f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(-0.3f, -11f, -2.2f, 0f, 0f, -0.192f));
		PartDefinition ventola = body.addOrReplaceChild("ventola", CubeListBuilder.create().texOffs(70, 17).addBox(-2.5f, 0f, -0.15f, 5f, 6f, 0f)
				.texOffs(80, 17).addBox(-2.5f, 5f, -1.2f, 5f, 5f, 1f, new CubeDeformation(-0.25f))
				.texOffs(8, 57).addBox(-0.5f, 9.1f, -1.2f, 1f, 3f, 1f, new CubeDeformation(-0.1f)), PartPose.offset(0f, -11f, -2.6f));
		ventola.addOrReplaceChild("elica", CubeListBuilder.create().texOffs(0, 57).addBox(-2f, -2f, 0.4f, 4f, 4f, 0f), PartPose.offset(0f, 7.5f, -1.4f));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(24, 24).addBox(-3.5f, -9f, -3.5f, 7f, 9f, 7f)
				.texOffs(92, 17).addBox(-0.5f, -5.6f, -6f, 1f, 3f, 3f)
				.texOffs(18, 14).addBox(-1f, -3.4f, -4.6f, 2f, 1f, 2f, new CubeDeformation(-0.1f))
				.texOffs(100, 17).addBox(-4.3f, -6f, -0.8f, 1f, 3f, 2f)
				.texOffs(100, 17).mirror().addBox(3.3f, -6f, -0.8f, 1f, 3f, 2f).mirror(false)
				.texOffs(24, 40).addBox(-3.5f, -9.3f, -3f, 7f, 1f, 6f, new CubeDeformation(0.2f))
				.texOffs(26, 14).addBox(-0.4f, -9.5f, -4f, 3f, 2f, 1f, new CubeDeformation(-0.2f)), PartPose.offset(0f, -13f, 0f));
		head.addOrReplaceChild("occhiali", CubeListBuilder.create().texOffs(12, 57).addBox(-3.5f, -2.8f, -0.9f, 7f, 3f, 1f, new CubeDeformation(-0.1f))
				.texOffs(106, 17).addBox(-4f, -2.6f, -0.6f, 1f, 1f, 5f, new CubeDeformation(-0.3f))
				.texOffs(106, 17).mirror().addBox(3f, -2.6f, -0.6f, 1f, 1f, 5f, new CubeDeformation(-0.3f)).mirror(false), PartPose.offsetAndRotation(0f, -6f, -3.6f, -0.4189f, 0f, 0f));
		head.addOrReplaceChild("goccia", CubeListBuilder.create().texOffs(34, 14).addBox(-0.3f, -0.4f, -0.6f, 1f, 1f, 1f, new CubeDeformation(-0.2f)), PartPose.offset(-3.4f, -7f, -3.4f));
		PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(12, 0).addBox(-1.6f, -1f, -1.5f, 3f, 11f, 3f, new CubeDeformation(0.12f))
				.texOffs(28, 57).addBox(-1.6f, 9.9f, -1.5f, 3f, 1f, 3f, new CubeDeformation(-0.05f))
				.texOffs(50, 40).addBox(-1.6f, 10.4f, -1.5f, 3f, 3f, 3f, new CubeDeformation(-0.35f)), PartPose.offset(-5.4f, -11f, 0f));
		rightArm.addOrReplaceChild("ventaglio", CubeListBuilder.create().texOffs(62, 40).addBox(-6f, 0f, -7f, 12f, 0f, 7f)
				.texOffs(38, 14).addBox(-0.5f, -0.5f, -1f, 1f, 1f, 1f, new CubeDeformation(-0.1f)), PartPose.offset(-0.1f, 12f, -0.6f));
		PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(12, 0).mirror().addBox(-1.4f, -1f, -1.5f, 3f, 11f, 3f, new CubeDeformation(0.12f)).mirror(false)
				.texOffs(28, 57).mirror().addBox(-1.4f, 9.9f, -1.5f, 3f, 1f, 3f, new CubeDeformation(-0.05f)).mirror(false)
				.texOffs(50, 40).mirror().addBox(-1.4f, 10.4f, -1.5f, 3f, 3f, 3f, new CubeDeformation(-0.35f)).mirror(false)
				.texOffs(40, 57).addBox(-1.4f, 10.4f, -1.5f, 3f, 1f, 3f, new CubeDeformation(-0.15f)), PartPose.offset(5.4f, -11f, 0f));
		leftArm.addOrReplaceChild("cartellina", CubeListBuilder.create().texOffs(24, 0).addBox(-0.5f, -0.4f, -4.4f, 1f, 6f, 8f), PartPose.offset(0.1f, 12f, 0f));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, 0f, -1.5f, 3f, 11f, 3f, new CubeDeformation(0.12f))
				.texOffs(0, 14).addBox(-1f, 11f, -1f, 2f, 1f, 2f)
				.texOffs(0, 17).addBox(-1.5f, 11f, -3.2f, 3f, 2f, 5f), PartPose.offset(-1.9f, 11f, 0f));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-1.5f, 0f, -1.5f, 3f, 11f, 3f, new CubeDeformation(0.12f)).mirror(false)
				.texOffs(0, 14).mirror().addBox(-1f, 11f, -1f, 2f, 1f, 2f).mirror(false)
				.texOffs(0, 17).mirror().addBox(-1.5f, 11f, -3.2f, 3f, 2f, 5f).mirror(false), PartPose.offset(1.9f, 11f, 0f));
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static LayerDefinition ninni() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 9).addBox(-6f, -12f, -4f, 12f, 11f, 8f)
				.texOffs(36, 0).addBox(-5f, -9f, -6f, 10f, 7f, 2f)
				.texOffs(40, 9).addBox(-7f, -9f, -3f, 14f, 7f, 6f)
				.texOffs(0, 28).addBox(-6f, -1.6f, -4f, 12f, 4f, 8f, new CubeDeformation(0.55f))
				.texOffs(40, 28).addBox(-5f, -12.4f, -4.2f, 10f, 2f, 8f, new CubeDeformation(0.35f)), PartPose.offset(0f, 18f, 0f));
		body.addOrReplaceChild("sciarpa", CubeListBuilder.create().texOffs(76, 28).addBox(-3.5f, -2.4f, 0.2f, 7f, 2f, 8f, new CubeDeformation(0.45f))
				.texOffs(60, 0).addBox(-3.4f, -0.6f, -2.3f, 3f, 8f, 1f, new CubeDeformation(0.05f))
				.texOffs(68, 0).addBox(0.2f, -0.6f, -2.2f, 3f, 6f, 1f, new CubeDeformation(0.05f)), PartPose.offset(0f, -11f, -4.6f));
		body.addOrReplaceChild("timbro", CubeListBuilder.create().texOffs(48, 40).addBox(-0.5f, 0f, -0.5f, 1f, 2f, 1f, new CubeDeformation(-0.3f))
				.texOffs(32, 43).addBox(-0.5f, 1.4f, -0.5f, 1f, 3f, 1f, new CubeDeformation(0.15f))
				.texOffs(52, 40).addBox(-1.5f, 4.4f, -1f, 3f, 1f, 2f, new CubeDeformation(0.1f)), PartPose.offset(6.8f, -3f, -3f));
		body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(80, 9).addBox(-4f, -8f, -4f, 8f, 8f, 8f)
				.texOffs(0, 48).addBox(-4.5f, -4f, -4.4f, 9f, 4f, 8f, new CubeDeformation(0.05f))
				.texOffs(36, 43).addBox(-1.5f, -5.2f, -6.1f, 3f, 2f, 2f, new CubeDeformation(-0.2f))
				.texOffs(46, 43).addBox(-4.9f, -6f, -0.9f, 1f, 3f, 2f)
				.texOffs(46, 43).mirror().addBox(3.9f, -6f, -0.9f, 1f, 3f, 2f).mirror(false)
				.texOffs(76, 0).addBox(-4.4f, -7.6f, 0.2f, 1f, 4f, 4f, new CubeDeformation(0.12f))
				.texOffs(76, 0).mirror().addBox(3.4f, -7.6f, 0.2f, 1f, 4f, 4f, new CubeDeformation(0.12f)).mirror(false)
				.texOffs(86, 0).addBox(-4f, -7.6f, 3.3f, 8f, 5f, 1f, new CubeDeformation(0.15f))
				.texOffs(0, 60).addBox(-4f, -8.6f, -3f, 8f, 1f, 6f, new CubeDeformation(0.12f)), PartPose.offset(0f, -12f, 0f));
		PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(112, 9).addBox(-2.6f, -0.8f, -2f, 4f, 9f, 4f, new CubeDeformation(0.1f))
				.texOffs(104, 0).addBox(-2f, 7.8f, -1.5f, 3f, 3f, 3f, new CubeDeformation(-0.15f)), PartPose.offset(-6.4f, -10.4f, 0f));
		rightArm.addOrReplaceChild("busta", CubeListBuilder.create().texOffs(52, 43).addBox(-2.5f, -0.4f, -4.6f, 5f, 1f, 4f, new CubeDeformation(-0.3f)), PartPose.offset(-0.4f, 9.8f, -1f));
		body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(112, 9).mirror().addBox(-1.4f, -0.8f, -2f, 4f, 9f, 4f, new CubeDeformation(0.1f)).mirror(false)
				.texOffs(104, 0).mirror().addBox(-1f, 7.8f, -1.5f, 3f, 3f, 3f, new CubeDeformation(-0.15f)).mirror(false), PartPose.offset(6.4f, -10.4f, 0f));
		body.addOrReplaceChild("tasca_1", CubeListBuilder.create().texOffs(0, 40).addBox(-1.5f, -1.9f, -0.5f, 3f, 2f, 1f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(-3.5f, -9f, -5.9f, 0f, 0f, 0.1396f));
		body.addOrReplaceChild("tasca_2", CubeListBuilder.create().texOffs(8, 40).addBox(-1.5f, -1.9f, -0.5f, 3f, 2f, 1f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(3.5f, -9f, -5.9f, 0f, 0f, -0.1047f));
		body.addOrReplaceChild("tasca_3", CubeListBuilder.create().texOffs(16, 40).addBox(-1.5f, -1.9f, -0.5f, 3f, 2f, 1f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(-3.5f, -5f, -6.1f, 0f, 0f, -0.1571f));
		body.addOrReplaceChild("tasca_4", CubeListBuilder.create().texOffs(24, 40).addBox(-1.5f, -1.9f, -0.5f, 3f, 2f, 1f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(3.5f, -5f, -6.1f, 0f, 0f, 0.1745f));
		body.addOrReplaceChild("tasca_5", CubeListBuilder.create().texOffs(0, 43).addBox(-0.5f, -1.9f, -1.5f, 1f, 2f, 3f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(-7.1f, -9f, -0.5f, -0.1396f, 0f, 0f));
		body.addOrReplaceChild("tasca_6", CubeListBuilder.create().texOffs(8, 43).addBox(-0.5f, -1.9f, -1.5f, 1f, 2f, 3f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(7.1f, -9f, -0.5f, 0.1222f, 0f, 0f));
		body.addOrReplaceChild("tasca_7", CubeListBuilder.create().texOffs(16, 43).addBox(-0.5f, -1.9f, -1.5f, 1f, 2f, 3f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(-7.2f, -5f, 0.5f, 0.1571f, 0f, 0f));
		body.addOrReplaceChild("tasca_8", CubeListBuilder.create().texOffs(24, 43).addBox(-0.5f, -1.9f, -1.5f, 1f, 2f, 3f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(7.2f, -5f, 0.5f, -0.1047f, 0f, 0f));
		body.addOrReplaceChild("tasca_9", CubeListBuilder.create().texOffs(32, 40).addBox(-1.5f, -1.9f, -0.5f, 3f, 2f, 1f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(-2.5f, -8f, 4.1f, 0f, 0f, 0.1222f));
		body.addOrReplaceChild("tasca_10", CubeListBuilder.create().texOffs(40, 40).addBox(-1.5f, -1.9f, -0.5f, 3f, 2f, 1f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(2.5f, -8f, 4.1f, 0f, 0f, -0.1571f));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 0).addBox(-2.3f, -0.5f, -1.6f, 4f, 5f, 4f)
				.texOffs(16, 0).addBox(-2.3f, 4f, -3.8f, 4f, 2f, 6f), PartPose.offset(-2.6f, 18f, 0f));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-1.7f, -0.5f, -1.6f, 4f, 5f, 4f).mirror(false)
				.texOffs(16, 0).mirror().addBox(-1.7f, 4f, -3.8f, 4f, 2f, 6f).mirror(false), PartPose.offset(2.6f, 18f, 0f));
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static LayerDefinition concetta() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 19).addBox(-4f, -11f, -2.5f, 8f, 11f, 5f)
				.texOffs(0, 35).addBox(-4f, -8.4f, -3.7f, 8f, 5f, 2f, new CubeDeformation(-0.05f))
				.texOffs(38, 0).addBox(-4.5f, -1f, -3f, 9f, 3f, 6f, new CubeDeformation(0.25f))
				.texOffs(18, 13).addBox(-4f, -1.4f, -2.5f, 8f, 1f, 5f, new CubeDeformation(0.2f))
				.texOffs(44, 13).addBox(-1.5f, -12f, -1.5f, 3f, 2f, 3f)
				.texOffs(56, 13).addBox(-2.5f, -10.7f, -2.6f, 5f, 1f, 5f, new CubeDeformation(0.1f)), PartPose.offset(0f, 11f, 0f));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(26, 19).addBox(-4f, -8f, -4f, 8f, 8f, 8f)
				.texOffs(0, 42).addBox(-0.5f, -4.8f, -5f, 1f, 2f, 1f, new CubeDeformation(0.1f))
				.texOffs(68, 0).addBox(-4.5f, -8.6f, -3.4f, 9f, 4f, 8f, new CubeDeformation(0.05f))
				.texOffs(76, 13).addBox(-4.5f, -8.4f, -4.6f, 9f, 2f, 2f, new CubeDeformation(0.05f))
				.texOffs(102, 0).addBox(-4.5f, -5.6f, 0.6f, 9f, 5f, 4f, new CubeDeformation(0.1f)), PartPose.offset(0f, -11f, 0f));
		head.addOrReplaceChild("cotonatura", CubeListBuilder.create().texOffs(58, 19).addBox(-5f, -5f, -3f, 10f, 5f, 6f)
				.texOffs(90, 19).addBox(-5f, -4f, -4f, 10f, 3f, 8f)
				.texOffs(0, 45).addBox(-5.6f, -4.7f, -2.4f, 1f, 4f, 5f)
				.texOffs(0, 45).mirror().addBox(4.6f, -4.7f, -2.4f, 1f, 4f, 5f).mirror(false)
				.texOffs(12, 45).addBox(-5.7f, -3.5f, -3.4f, 1f, 2f, 7f, new CubeDeformation(-0.1f))
				.texOffs(12, 45).mirror().addBox(4.7f, -3.5f, -3.4f, 1f, 2f, 7f, new CubeDeformation(-0.1f)).mirror(false)
				.texOffs(98, 13).addBox(-6.2f, -3.2f, -1.4f, 1f, 1f, 3f, new CubeDeformation(0.05f))
				.texOffs(98, 13).mirror().addBox(5.2f, -3.2f, -1.4f, 1f, 1f, 3f, new CubeDeformation(0.05f)).mirror(false)
				.texOffs(106, 13).addBox(-1f, -6.4f, -2.4f, 2f, 2f, 2f, new CubeDeformation(-0.15f)), PartPose.offset(0f, -8f, 0f));
		head.addOrReplaceChild("occhiali", CubeListBuilder.create().texOffs(20, 35).addBox(-5f, -1.7f, -0.8f, 10f, 4f, 1f, new CubeDeformation(-0.1f))
				.texOffs(4, 42).addBox(-5f, -1.7f, -0.95f, 10f, 1f, 0f)
				.texOffs(114, 13).addBox(-5f, -0.6f, -0.1f, 1f, 1f, 5f, new CubeDeformation(-0.3f))
				.texOffs(114, 13).mirror().addBox(4f, -0.6f, -0.1f, 1f, 1f, 5f, new CubeDeformation(-0.3f)).mirror(false)
				.texOffs(0, 54).addBox(-4.75f, -0.2f, 0.8f, 0f, 5f, 5f)
				.texOffs(0, 54).mirror().addBox(4.75f, -0.2f, 0.8f, 0f, 5f, 5f).mirror(false), PartPose.offset(0f, -4.4f, -4.4f));
		head.addOrReplaceChild("right_orecchino", CubeListBuilder.create().texOffs(24, 42).addBox(-0.5f, -0.2f, -0.5f, 1f, 1f, 1f, new CubeDeformation(-0.05f))
				.texOffs(0, 64).addBox(-1.1f, 0.8f, -1f, 2f, 2f, 2f, new CubeDeformation(-0.15f)), PartPose.offset(-4.5f, -2f, 0f));
		head.addOrReplaceChild("left_orecchino", CubeListBuilder.create().texOffs(24, 42).mirror().addBox(-0.5f, -0.2f, -0.5f, 1f, 1f, 1f, new CubeDeformation(-0.05f)).mirror(false)
				.texOffs(0, 64).mirror().addBox(-0.9f, 0.8f, -1f, 2f, 2f, 2f, new CubeDeformation(-0.15f)).mirror(false), PartPose.offset(4.5f, -2f, 0f));
		PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(42, 35).addBox(-2.5f, -0.6f, -2f, 4f, 3f, 4f, new CubeDeformation(0.1f))
				.texOffs(28, 45).addBox(-1.8f, 1.4f, -1.5f, 3f, 6f, 3f, new CubeDeformation(0.12f))
				.texOffs(8, 64).addBox(-1.8f, 7.2f, -1.5f, 3f, 1f, 3f, new CubeDeformation(0.22f))
				.texOffs(58, 35).addBox(-1.8f, 8f, -1.5f, 3f, 3f, 3f, new CubeDeformation(-0.3f))
				.texOffs(20, 64).addBox(-1.8f, 8.8f, -1.5f, 3f, 1f, 3f, new CubeDeformation(-0.1f))
				.texOffs(70, 35).addBox(-1.8f, 10.1f, -1.5f, 3f, 3f, 3f, new CubeDeformation(-0.35f)), PartPose.offset(-5.2f, -9.4f, 0f));
		rightArm.addOrReplaceChild("cannolo", CubeListBuilder.create().texOffs(40, 45).addBox(-1f, -0.2f, -4.6f, 2f, 2f, 6f, new CubeDeformation(0.05f)), PartPose.offset(-0.3f, 12f, 0f));
		PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(42, 35).mirror().addBox(-1.5f, -0.6f, -2f, 4f, 3f, 4f, new CubeDeformation(0.1f)).mirror(false)
				.texOffs(28, 45).mirror().addBox(-1.2f, 1.4f, -1.5f, 3f, 6f, 3f, new CubeDeformation(0.12f)).mirror(false)
				.texOffs(8, 64).mirror().addBox(-1.2f, 7.2f, -1.5f, 3f, 1f, 3f, new CubeDeformation(0.22f)).mirror(false)
				.texOffs(58, 35).mirror().addBox(-1.2f, 8f, -1.5f, 3f, 3f, 3f, new CubeDeformation(-0.3f)).mirror(false)
				.texOffs(20, 64).mirror().addBox(-1.2f, 8.8f, -1.5f, 3f, 1f, 3f, new CubeDeformation(-0.1f)).mirror(false)
				.texOffs(70, 35).mirror().addBox(-1.2f, 10.1f, -1.5f, 3f, 3f, 3f, new CubeDeformation(-0.35f)).mirror(false), PartPose.offset(5.2f, -9.4f, 0f));
		leftArm.addOrReplaceChild("guantiera", CubeListBuilder.create().texOffs(56, 45).addBox(-5.5f, 0.4f, -7.2f, 11f, 1f, 8f, new CubeDeformation(-0.15f))
				.texOffs(94, 45).addBox(2.9f, -1.4f, -6.4f, 2f, 2f, 6f)
				.texOffs(94, 45).addBox(0.3f, -1.4f, -6.4f, 2f, 2f, 6f)
				.texOffs(94, 45).addBox(-2.25f, -1.4f, -6.4f, 2f, 2f, 6f)
				.texOffs(94, 45).addBox(-4.8f, -1.4f, -6.4f, 2f, 2f, 6f)
				.texOffs(94, 45).addBox(0.5f, -3.3f, -5.8f, 2f, 2f, 6f, new CubeDeformation(-0.05f))
				.texOffs(94, 45).addBox(-2.3f, -3.3f, -5.8f, 2f, 2f, 6f, new CubeDeformation(-0.05f)), PartPose.offset(0.3f, 12f, 0f));
		leftArm.addOrReplaceChild("borsetta", CubeListBuilder.create().texOffs(10, 54).addBox(0f, -0.4f, -2.5f, 0f, 5f, 5f)
				.texOffs(0, 68).addBox(-1.5f, 3.8f, -3.5f, 3f, 4f, 7f)
				.texOffs(28, 42).addBox(0.8f, 4.6f, -0.5f, 1f, 1f, 1f, new CubeDeformation(0.05f)), PartPose.offset(0.3f, 7.4f, 0f));
		root.addOrReplaceChild("gonna", CubeListBuilder.create().texOffs(12, 0).addBox(-4f, 0f, -2.5f, 8f, 8f, 5f, new CubeDeformation(0.2f)), PartPose.offset(0f, 11f, 0f));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, 0f, -1.4f, 3f, 10f, 3f, new CubeDeformation(-0.2f))
				.texOffs(0, 13).addBox(-1.5f, 10f, -3.6f, 3f, 2f, 4f, new CubeDeformation(-0.05f))
				.texOffs(14, 13).addBox(-0.5f, 9f, 0.7f, 1f, 3f, 1f, new CubeDeformation(-0.1f)), PartPose.offset(-1.9f, 12f, 0f));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-1.5f, 0f, -1.4f, 3f, 10f, 3f, new CubeDeformation(-0.2f)).mirror(false)
				.texOffs(0, 13).mirror().addBox(-1.5f, 10f, -3.6f, 3f, 2f, 4f, new CubeDeformation(-0.05f)).mirror(false)
				.texOffs(14, 13).mirror().addBox(-0.5f, 9f, 0.7f, 1f, 3f, 1f, new CubeDeformation(-0.1f)).mirror(false), PartPose.offset(1.9f, 12f, 0f));
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static final AnimationDefinition SARO_RIPOSO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -112f, 13f, 0f), key(0.2f, -117f, 11f, 0f), key(0.4f, -112f, 13f, 0f), key(0.6f, -117f, 11f, 0f), key(0.8f, -112f, 13f, 0f), key(1f, -117f, 11f, 0f), key(1.2f, -112f, 13f, 0f), key(1.4f, -117f, 11f, 0f), key(1.6f, -112f, 13f, 0f), key(1.8f, -117f, 11f, 0f), key(2f, -112f, 13f, 0f), key(2.2f, -117f, 11f, 0f), key(2.4f, -112f, 13f, 0f), key(2.6f, -117f, 11f, 0f), key(2.8f, -112f, 13f, 0f), key(3f, -117f, 11f, 0f), key(3.2f, -112f, 13f, 0f), key(3.4f, -117f, 11f, 0f), key(3.6f, -112f, 13f, 0f), key(3.8f, -117f, 11f, 0f), key(4f, -112f, 13f, 0f)))
			.addAnimation("ventaglio", turn(true, key(0f, 14f, 0f, 58f), key(0.2f, -30f, 0f, 58f), key(0.4f, 14f, 0f, 58f), key(0.6f, -30f, 0f, 58f), key(0.8f, 14f, 0f, 58f), key(1f, -30f, 0f, 58f), key(1.2f, 14f, 0f, 58f), key(1.4f, -30f, 0f, 58f), key(1.6f, 14f, 0f, 58f), key(1.8f, -30f, 0f, 58f), key(2f, 14f, 0f, 58f), key(2.2f, -30f, 0f, 58f), key(2.4f, 14f, 0f, 58f), key(2.6f, -30f, 0f, 58f), key(2.8f, 14f, 0f, 58f), key(3f, -30f, 0f, 58f), key(3.2f, 14f, 0f, 58f), key(3.4f, -30f, 0f, 58f), key(3.6f, 14f, 0f, 58f), key(3.8f, -30f, 0f, 58f), key(4f, 14f, 0f, 58f)))
			.addAnimation("left_arm", turn(false, key(0f, -6f, 0f, -4f)))
			.addAnimation("head", turn(true, key(0f, -2f, -8f, 0f), key(1.2f, -4f, -14f, 3f), key(2.4f, 0f, 6f, 0f), key(3.2f, -2f, 10f, -2f), key(4f, -2f, -8f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(2f, 1.5f, 0f, 0f), key(4f, 0f, 0f, 0f)))
			.addAnimation("goccia", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {2.6f, 0f, -5.5f, 0f}, new float[] {2.7f, 0f, -5.5f, 0f}, new float[] {4f, 0f, 0f, 0f}))
			.addAnimation("goccia", size(new float[] {0f, 0.001f, 0.001f, 0.001f}, new float[] {0.5f, 1f, 1f, 1f}, new float[] {2.5f, 1f, 1f, 1f}, new float[] {2.7f, 0.001f, 0.001f, 0.001f}, new float[] {4f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("elica", turn(true, key(0f, 0f, 0f, 0f), key(0.1f, 0f, 0f, 90f), key(0.2f, 0f, 0f, 180f), key(0.3f, 0f, 0f, 270f), key(0.4f, 0f, 0f, 360f), key(0.5f, 0f, 0f, 450f), key(0.6f, 0f, 0f, 540f), key(0.7f, 0f, 0f, 630f), key(0.8f, 0f, 0f, 720f), key(0.9f, 0f, 0f, 810f), key(1f, 0f, 0f, 900f), key(1.1f, 0f, 0f, 990f), key(1.2f, 0f, 0f, 1080f), key(1.3f, 0f, 0f, 1170f), key(1.4f, 0f, 0f, 1260f), key(1.5f, 0f, 0f, 1350f), key(1.6f, 0f, 0f, 1440f), key(1.7f, 0f, 0f, 1530f), key(1.8f, 0f, 0f, 1620f), key(1.9f, 0f, 0f, 1710f), key(2f, 0f, 0f, 1800f), key(2.1f, 0f, 0f, 1890f), key(2.2f, 0f, 0f, 1980f), key(2.3f, 0f, 0f, 2070f), key(2.4f, 0f, 0f, 2160f), key(2.5f, 0f, 0f, 2250f), key(2.6f, 0f, 0f, 2340f), key(2.7f, 0f, 0f, 2430f), key(2.8f, 0f, 0f, 2520f), key(2.9f, 0f, 0f, 2610f), key(3f, 0f, 0f, 2700f), key(3.1f, 0f, 0f, 2790f), key(3.2f, 0f, 0f, 2880f), key(3.3f, 0f, 0f, 2970f), key(3.4f, 0f, 0f, 3060f), key(3.5f, 0f, 0f, 3150f), key(3.6f, 0f, 0f, 3240f), key(3.7f, 0f, 0f, 3330f), key(3.8f, 0f, 0f, 3420f), key(3.9f, 0f, 0f, 3510f), key(4f, 0f, 0f, 3600f))).build();
	public static final AnimationDefinition SARO_STRETTA = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -20f, 0f, 0f), key(0.4f, -76f, -22f, 0f), key(0.6f, -90f, -22f, 0f), key(0.8f, -68f, -22f, 0f), key(1f, -90f, -22f, 0f), key(1.2f, -68f, -22f, 0f), key(1.4f, -90f, -22f, 0f), key(1.6f, -68f, -22f, 0f), key(1.8f, -90f, -22f, 0f), key(2f, -68f, -22f, 0f), key(2.2f, -90f, -22f, 0f), key(2.4f, -68f, -22f, 0f), key(2.6f, -74f, -22f, 0f), key(3f, -20f, 0f, 0f)))
			.addAnimation("ventaglio", turn(false, key(0f, -4f, 0f, 58f)))
			.addAnimation("left_arm", turn(true, key(0f, -20f, 0f, 0f), key(0.4f, -76f, 26f, 0f), key(0.6f, -86f, 26f, 0f), key(0.8f, -64f, 26f, 0f), key(1f, -86f, 26f, 0f), key(1.2f, -64f, 26f, 0f), key(1.4f, -86f, 26f, 0f), key(1.6f, -64f, 26f, 0f), key(1.8f, -86f, 26f, 0f), key(2f, -64f, 26f, 0f), key(2.2f, -86f, 26f, 0f), key(2.4f, -64f, 26f, 0f), key(2.6f, -74f, 26f, 0f), key(3f, -20f, 0f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, -4f, 0f, 6f), key(1.4f, -6f, 0f, -6f), key(2.5f, -4f, 0f, 6f), key(3f, 0f, 0f, 0f)))
			.addAnimation("ventaglio", size(new float[] {0f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("cartellina", size(new float[] {0f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, 9f, 0f, 0f), key(2.5f, 9f, 0f, 0f), key(3f, 0f, 0f, 0f)))
			.addAnimation("elica", turn(true, key(0f, 0f, 0f, 0f), key(0.1f, 0f, 0f, 90f), key(0.2f, 0f, 0f, 180f), key(0.3f, 0f, 0f, 270f), key(0.4f, 0f, 0f, 360f), key(0.5f, 0f, 0f, 450f), key(0.6f, 0f, 0f, 540f), key(0.7f, 0f, 0f, 630f), key(0.8f, 0f, 0f, 720f), key(0.9f, 0f, 0f, 810f), key(1f, 0f, 0f, 900f), key(1.1f, 0f, 0f, 990f), key(1.2f, 0f, 0f, 1080f), key(1.3f, 0f, 0f, 1170f), key(1.4f, 0f, 0f, 1260f), key(1.5f, 0f, 0f, 1350f), key(1.6f, 0f, 0f, 1440f), key(1.7f, 0f, 0f, 1530f), key(1.8f, 0f, 0f, 1620f), key(1.9f, 0f, 0f, 1710f), key(2f, 0f, 0f, 1800f), key(2.1f, 0f, 0f, 1890f), key(2.2f, 0f, 0f, 1980f), key(2.3f, 0f, 0f, 2070f), key(2.4f, 0f, 0f, 2160f), key(2.5f, 0f, 0f, 2250f), key(2.6f, 0f, 0f, 2340f), key(2.7f, 0f, 0f, 2430f), key(2.8f, 0f, 0f, 2520f), key(2.9f, 0f, 0f, 2610f), key(3f, 0f, 0f, 2700f))).build();
	public static final AnimationDefinition SARO_CANTIERE = AnimationDefinition.Builder.withLength(4.5f).looping()
			.addAnimation("right_arm", turn(false, key(0f, -114f, 13f, 0f)))
			.addAnimation("ventaglio", turn(false, key(0f, -4f, 0f, 58f)))
			.addAnimation("left_arm", turn(true, key(0f, -6f, 0f, -4f), key(0.5f, -92f, -34f, 0f), key(1.3f, -96f, -40f, 0f), key(2.4f, -94f, 12f, 0f), key(3f, -94f, 12f, 0f), key(3.5f, -146f, -4f, 0f), key(4f, -146f, -4f, 0f), key(4.5f, -6f, 0f, -4f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -3f, -34f, 0f), key(1.3f, -4f, -38f, 0f), key(2.4f, -3f, 10f, 0f), key(3f, -3f, 10f, 0f), key(3.5f, -20f, -4f, 0f), key(4f, -20f, -4f, 0f), key(4.5f, 0f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 0f, -14f, 0f), key(1.3f, 0f, -16f, 0f), key(2.4f, 0f, 8f, 0f), key(3.5f, -3f, 0f, 0f), key(4.5f, 0f, 0f, 0f)))
			.addAnimation("cartellina", turn(false, key(0f, -62f, 0f, 0f)))
			.addAnimation("elica", turn(true, key(0f, 0f, 0f, 0f), key(0.1f, 0f, 0f, 90f), key(0.2f, 0f, 0f, 180f), key(0.3f, 0f, 0f, 270f), key(0.4f, 0f, 0f, 360f), key(0.5f, 0f, 0f, 450f), key(0.6f, 0f, 0f, 540f), key(0.7f, 0f, 0f, 630f), key(0.8f, 0f, 0f, 720f), key(0.9f, 0f, 0f, 810f), key(1f, 0f, 0f, 900f), key(1.1f, 0f, 0f, 990f), key(1.2f, 0f, 0f, 1080f), key(1.3f, 0f, 0f, 1170f), key(1.4f, 0f, 0f, 1260f), key(1.5f, 0f, 0f, 1350f), key(1.6f, 0f, 0f, 1440f), key(1.7f, 0f, 0f, 1530f), key(1.8f, 0f, 0f, 1620f), key(1.9f, 0f, 0f, 1710f), key(2f, 0f, 0f, 1800f), key(2.1f, 0f, 0f, 1890f), key(2.2f, 0f, 0f, 1980f), key(2.3f, 0f, 0f, 2070f), key(2.4f, 0f, 0f, 2160f), key(2.5f, 0f, 0f, 2250f), key(2.6f, 0f, 0f, 2340f), key(2.7f, 0f, 0f, 2430f), key(2.8f, 0f, 0f, 2520f), key(2.9f, 0f, 0f, 2610f), key(3f, 0f, 0f, 2700f), key(3.1f, 0f, 0f, 2790f), key(3.2f, 0f, 0f, 2880f), key(3.3f, 0f, 0f, 2970f), key(3.4f, 0f, 0f, 3060f), key(3.5f, 0f, 0f, 3150f), key(3.6f, 0f, 0f, 3240f), key(3.7f, 0f, 0f, 3330f), key(3.8f, 0f, 0f, 3420f), key(3.9f, 0f, 0f, 3510f), key(4f, 0f, 0f, 3600f), key(4.1f, 0f, 0f, 3690f), key(4.2f, 0f, 0f, 3780f), key(4.3f, 0f, 0f, 3870f), key(4.4f, 0f, 0f, 3960f), key(4.5f, 0f, 0f, 4050f))).build();
	public static final AnimationDefinition SARO_PASSI = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("right_leg", turn(true, key(0f, -27f, 0f, 0f), key(0.5f, 27f, 0f, 0f), key(1f, -27f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 27f, 0f, 0f), key(0.5f, -27f, 0f, 0f), key(1f, 27f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, -4f, 0f), key(0.25f, 0f, 0f, 2.5f), key(0.5f, 0f, 4f, 0f), key(0.75f, 0f, 0f, -2.5f), key(1f, 0f, -4f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.25f, 0f, 0.5f, 0f}, new float[] {0.5f, 0f, 0f, 0f}, new float[] {0.75f, 0f, 0.5f, 0f}, new float[] {1f, 0f, 0f, 0f}))
			.addAnimation("left_arm", turn(true, key(0f, -20f, 0f, 0f), key(0.5f, 20f, 0f, 0f), key(1f, -20f, 0f, 0f))).build();

	public static final AnimationDefinition NINNI_RIPOSO = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -40f, -34f, 0f), key(0.25f, -50f, -36f, 0f), key(0.5f, -40f, -34f, 0f), key(0.75f, -50f, -36f, 0f), key(1f, -40f, -34f, 0f), key(1.25f, -50f, -36f, 0f), key(1.5f, -40f, -34f, 0f), key(1.75f, -50f, -36f, 0f), key(2f, -40f, -34f, 0f), key(2.25f, -50f, -36f, 0f), key(2.5f, -40f, -34f, 0f), key(2.75f, -50f, -36f, 0f), key(3f, -40f, -34f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -50f, 36f, 0f), key(0.25f, -40f, 34f, 0f), key(0.5f, -50f, 36f, 0f), key(0.75f, -40f, 34f, 0f), key(1f, -50f, 36f, 0f), key(1.25f, -40f, 34f, 0f), key(1.5f, -50f, 36f, 0f), key(1.75f, -40f, 34f, 0f), key(2f, -50f, 36f, 0f), key(2.25f, -40f, 34f, 0f), key(2.5f, -50f, 36f, 0f), key(2.75f, -40f, 34f, 0f), key(3f, -50f, 36f, 0f)))
			.addAnimation("head", turn(true, key(0f, -2f, 8f, 2f), key(1f, -5f, 12f, 4f), key(2f, -2f, -10f, -3f), key(3f, -2f, 8f, 2f)))
			.addAnimation("timbro", turn(true, key(0f, 0f, 0f, 2f), key(1.5f, 0f, 0f, -2f), key(3f, 0f, 0f, 2f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(1.5f, -1.5f, 0f, 0f), key(3f, 0f, 0f, 0f)))
			.addAnimation("busta", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition NINNI_BUSTA = AnimationDefinition.Builder.withLength(3.4f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -44f, -34f, 0f), key(0.3f, -46f, -52f, 0f), key(0.6f, -60f, -46f, 0f), key(1f, -98f, -4f, 0f), key(2.2f, -98f, -4f, 0f), key(2.6f, -74f, 24f, 0f), key(3.1f, -74f, 24f, 0f), key(3.4f, -44f, -34f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -44f, 34f, 0f), key(1f, -36f, 16f, 0f), key(1.8f, -70f, 14f, 0f), key(2.2f, -94f, 40f, 0f), key(2.6f, -74f, -24f, 0f), key(3.1f, -74f, -24f, 0f), key(3.4f, -44f, 34f, 0f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(1f, -4f, 10f, 0f), key(2.2f, -4f, 6f, 0f), key(2.7f, -8f, 0f, 12f), key(3.1f, -8f, 0f, 12f), key(3.4f, 0f, 0f, 0f)))
			.addAnimation("busta", size(new float[] {0f, 0.001f, 0.001f, 0.001f}, new float[] {0.5f, 0.001f, 0.001f, 0.001f}, new float[] {0.6f, 1f, 1f, 1f}, new float[] {2.2f, 1f, 1f, 1f}, new float[] {2.3f, 0.001f, 0.001f, 0.001f}, new float[] {3.4f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("busta", turn(true, key(0f, 0f, 0f, 0f), key(1f, 0f, 0f, 0f), key(1.3f, 0f, -180f, 0f), key(1.6f, 0f, -360f, 0f), key(1.9f, 0f, -540f, 0f), key(2.2f, 0f, -720f, 0f), key(3.4f, 0f, -720f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {2.5f, 0f, 0f, 0f}, new float[] {2.7f, 0f, 0.7f, 0f}, new float[] {3.1f, 0f, 0.7f, 0f}, new float[] {3.4f, 0f, 0f, 0f})).build();
	public static final AnimationDefinition NINNI_SALUTO = AnimationDefinition.Builder.withLength(1.8f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -44f, -34f, 0f), key(0.4f, -152f, -26f, 0f), key(0.8f, -152f, -26f, 0f), key(1.1f, -128f, 14f, 0f), key(1.4f, -128f, 14f, 0f), key(1.8f, -44f, -34f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -6f, 0f, -6f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.4f, 4f, -6f, 8f), key(1.2f, -6f, 0f, -4f), key(1.8f, 0f, 0f, 0f)))
			.addAnimation("busta", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition NINNI_PACCA = AnimationDefinition.Builder.withLength(2.2f).looping()
			.addAnimation("right_arm", turn(true, key(0f, -44f, -34f, 0f), key(0.4f, -104f, -6f, 0f), key(0.6f, -82f, -6f, 0f), key(0.8f, -102f, -6f, 0f), key(1f, -82f, -6f, 0f), key(1.2f, -102f, -6f, 0f), key(1.4f, -82f, -6f, 0f), key(1.7f, -84f, -6f, 0f), key(2.2f, -44f, -34f, 0f)))
			.addAnimation("left_arm", turn(false, key(0f, -10f, 0f, -8f)))
			.addAnimation("head", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, -10f, 0f, 5f), key(1.7f, -10f, 0f, -5f), key(2.2f, 0f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 7f, 0f, 0f), key(1.7f, 7f, 0f, 0f), key(2.2f, 0f, 0f, 0f)))
			.addAnimation("busta", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition NINNI_PASSI = AnimationDefinition.Builder.withLength(0.7f).looping()
			.addAnimation("right_leg", turn(true, key(0f, -30f, 0f, 0f), key(0.35f, 30f, 0f, 0f), key(0.7f, -30f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 30f, 0f, 0f), key(0.35f, -30f, 0f, 0f), key(0.7f, 30f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, -5f, 0f), key(0.175f, 0f, 0f, 6f), key(0.35f, 0f, 5f, 0f), key(0.525f, 0f, 0f, -6f), key(0.7f, 0f, -5f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.175f, 0f, 0.6f, 0f}, new float[] {0.35f, 0f, 0f, 0f}, new float[] {0.525f, 0f, 0.6f, 0f}, new float[] {0.7f, 0f, 0f, 0f}))
			.addAnimation("right_arm", turn(true, key(0f, 8f, 0f, 0f), key(0.35f, -8f, 0f, 0f), key(0.7f, 8f, 0f, 0f)))
			.addAnimation("left_arm", turn(true, key(0f, -8f, 0f, 0f), key(0.35f, 8f, 0f, 0f), key(0.7f, -8f, 0f, 0f)))
			.addAnimation("sciarpa", turn(true, key(0f, 0f, 0f, 4f), key(0.35f, 0f, 0f, -4f), key(0.7f, 0f, 0f, 4f)))
			.addAnimation("timbro", turn(true, key(0f, -12f, 0f, 0f), key(0.35f, 12f, 0f, 0f), key(0.7f, -12f, 0f, 0f))).build();

	public static final AnimationDefinition CONCETTA_RIPOSO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("left_arm", turn(false, key(0f, -58f, -10f, 0f)))
			.addAnimation("guantiera", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("borsetta", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("right_arm", turn(false, key(0f, -4f, 0f, 7f)))
			.addAnimation("head", turn(true, key(0f, -3f, 10f, 0f), key(1.4f, -5f, 16f, 3f), key(2.6f, -3f, -12f, 0f), key(3.2f, -4f, -15f, -3f), key(4f, -3f, 10f, 0f)))
			.addAnimation("cotonatura", turn(true, key(0f, 0f, 0f, 1.6f), key(1f, -1f, 0f, -1.6f), key(2f, 0f, 0f, 1.6f), key(3f, -1f, 0f, -1.6f), key(4f, 0f, 0f, 1.6f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(2f, -1.5f, 0f, 0f), key(4f, 0f, 0f, 0f)))
			.addAnimation("right_orecchino", turn(true, key(0f, 0f, 0f, 4f), key(2f, 0f, 0f, -4f), key(4f, 0f, 0f, 4f)))
			.addAnimation("left_orecchino", turn(true, key(0f, 0f, 0f, 4f), key(2f, 0f, 0f, -4f), key(4f, 0f, 0f, 4f)))
			.addAnimation("cannolo", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition CONCETTA_OFFRE = AnimationDefinition.Builder.withLength(3.4f).looping()
			.addAnimation("left_arm", turn(false, key(0f, -58f, -10f, 0f)))
			.addAnimation("guantiera", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("borsetta", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, -4f, 0f, 7f), key(0.5f, -84f, -8f, 0f), key(1.2f, -84f, -8f, 0f), key(1.4f, -92f, -8f, 0f), key(1.6f, -82f, -8f, 0f), key(1.8f, -92f, -8f, 0f), key(2f, -84f, -8f, 0f), key(2.9f, -84f, -8f, 0f), key(3.4f, -4f, 0f, 7f)))
			.addAnimation("head", turn(true, key(0f, -3f, 0f, 0f), key(0.5f, -6f, 6f, 0f), key(1.4f, -10f, 6f, 4f), key(2f, -6f, 6f, -4f), key(2.9f, -6f, 6f, 0f), key(3.4f, -3f, 0f, 0f)))
			.addAnimation("cannolo", turn(true, key(0f, 4f, 0f, 0f), key(0.5f, 84f, 0f, 0f), key(2.9f, 84f, 0f, 0f), key(3.4f, 4f, 0f, 0f)))
			.addAnimation("cannolo", size(new float[] {0f, 0.001f, 0.001f, 0.001f}, new float[] {0.2f, 0.001f, 0.001f, 0.001f}, new float[] {0.35f, 1f, 1f, 1f}, new float[] {3f, 1f, 1f, 1f}, new float[] {3.2f, 0.001f, 0.001f, 0.001f}, new float[] {3.4f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 5f, -6f, 0f), key(2.9f, 5f, -6f, 0f), key(3.4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition CONCETTA_OCCHIALI = AnimationDefinition.Builder.withLength(2.8f).looping()
			.addAnimation("left_arm", turn(false, key(0f, -58f, -10f, 0f)))
			.addAnimation("guantiera", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("borsetta", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, -4f, 0f, 7f), key(0.4f, -132f, -30f, 0f), key(0.8f, -128f, -30f, 0f), key(2f, -128f, -30f, 0f), key(2.3f, -134f, -30f, 0f), key(2.8f, -4f, 0f, 7f)))
			.addAnimation("head", turn(true, key(0f, -3f, 0f, 0f), key(0.5f, 16f, 0f, 0f), key(2.3f, 16f, 0f, 0f), key(2.8f, -3f, 0f, 0f)))
			.addAnimation("occhiali", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.5f, 0f, -1.3f, -0.5f}, new float[] {2.3f, 0f, -1.3f, -0.5f}, new float[] {2.8f, 0f, 0f, 0f}))
			.addAnimation("cannolo", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition CONCETTA_COTONATURA = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("left_arm", turn(false, key(0f, -58f, -10f, 0f)))
			.addAnimation("guantiera", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("borsetta", turn(false, key(0f, 58f, 0f, 0f)))
			.addAnimation("right_arm", turn(true, key(0f, -4f, 0f, 7f), key(0.6f, -158f, -14f, 0f), key(1.2f, -182f, -10f, 0f), key(1.8f, -158f, -14f, 0f), key(2.4f, -182f, -10f, 0f), key(3f, -4f, 0f, 7f)))
			.addAnimation("head", turn(true, key(0f, -3f, 0f, 0f), key(0.6f, -6f, -14f, -6f), key(2.4f, -6f, -14f, -6f), key(3f, -3f, 0f, 0f)))
			.addAnimation("cotonatura", turn(true, key(0f, 0f, 0f, 0f), key(0.9f, -5f, 0f, 0f), key(1.2f, 4f, 0f, 0f), key(1.5f, 0f, 0f, 0f), key(2.1f, -5f, 0f, 0f), key(2.4f, 4f, 0f, 0f), key(3f, 0f, 0f, 0f)))
			.addAnimation("cannolo", size(new float[] {0f, 0.001f, 0.001f, 0.001f})).build();
	public static final AnimationDefinition CONCETTA_PASSI = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("right_leg", turn(true, key(0f, -22f, 0f, 0f), key(0.5f, 22f, 0f, 0f), key(1f, -22f, 0f, 0f)))
			.addAnimation("left_leg", turn(true, key(0f, 22f, 0f, 0f), key(0.5f, -22f, 0f, 0f), key(1f, 22f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, -5f, 0f), key(0.25f, 0f, 0f, 3f), key(0.5f, 0f, 5f, 0f), key(0.75f, 0f, 0f, -3f), key(1f, 0f, -5f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.25f, 0f, 0.35f, 0f}, new float[] {0.5f, 0f, 0f, 0f}, new float[] {0.75f, 0f, 0.35f, 0f}, new float[] {1f, 0f, 0f, 0f}))
			.addAnimation("right_arm", turn(true, key(0f, 16f, 0f, 0f), key(0.5f, -16f, 0f, 0f), key(1f, 16f, 0f, 0f)))
			.addAnimation("gonna", turn(true, key(0f, 0f, -6f, 0f), key(0.25f, 0f, 0f, 3f), key(0.5f, 0f, 6f, 0f), key(0.75f, 0f, 0f, -3f), key(1f, 0f, -6f, 0f)))
			.addAnimation("borsetta", turn(true, key(0f, -9f, 0f, 0f), key(0.5f, 9f, 0f, 0f), key(1f, -9f, 0f, 0f))).build();
}
