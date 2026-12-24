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
 * The animals the fire brigade is called for, as the Blockbench MCP exports them from art/blockbench/fauna. Written by tools/gen_soccorsi.py: do not change it by hand.
 */
public final class SoccorsiModels {
	private SoccorsiModels() {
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

	public static LayerDefinition cavallo() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -5f, -11f, 10f, 10f, 22f, new CubeDeformation(0.2f))
				.texOffs(0, 32).addBox(-4f, -4.5f, -13f, 8f, 9f, 2f), PartPose.offset(0f, 6f, 0f));
		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(0, 43).addBox(-2.5f, -12f, -4f, 5f, 14f, 7f, new CubeDeformation(0.1f))
				.texOffs(24, 43).addBox(-1f, -13f, 2.6f, 2f, 14f, 2f), PartPose.offsetAndRotation(0f, -3f, -10f, 0.5585f, 0f, 0f));
		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(32, 43).addBox(-3f, -3f, -6f, 6f, 6f, 8f)
				.texOffs(20, 32).addBox(-2.5f, -1.6f, -11f, 5f, 5f, 5f)
				.texOffs(0, 64).addBox(-1.5f, -4f, -3f, 3f, 1f, 4f), PartPose.offsetAndRotation(0f, -11f, -1f, -0.4189f, 0f, 0f));
		testa.addOrReplaceChild("orecchio_destro", CubeListBuilder.create().texOffs(14, 64).addBox(-1f, -3f, -0.5f, 2f, 3f, 1f), PartPose.offset(-2f, -3f, 0.5f));
		testa.addOrReplaceChild("orecchio_sinistro", CubeListBuilder.create().texOffs(14, 64).addBox(-1f, -3f, -0.5f, 2f, 3f, 1f), PartPose.offset(2f, -3f, 0.5f));
		body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(60, 43).addBox(-1.5f, 0f, -0.5f, 3f, 14f, 2f), PartPose.offsetAndRotation(0f, -4f, 11f, 0.2793f, 0f, 0f));
		body.addOrReplaceChild("zampa_ds", CubeListBuilder.create().texOffs(70, 43).addBox(-1.5f, -0.4f, -1.5f, 3f, 14f, 3f), PartPose.offset(-2.9f, 4.4f, -8.5f));
		body.addOrReplaceChild("zampa_dd", CubeListBuilder.create().texOffs(70, 43).addBox(-1.5f, -0.4f, -1.5f, 3f, 14f, 3f), PartPose.offset(2.9f, 4.4f, -8.5f));
		body.addOrReplaceChild("zampa_ps", CubeListBuilder.create().texOffs(70, 43).addBox(-1.5f, -0.4f, -1.5f, 3f, 14f, 3f), PartPose.offset(-2.9f, 4.4f, 8.5f));
		body.addOrReplaceChild("zampa_pd", CubeListBuilder.create().texOffs(70, 43).addBox(-1.5f, -0.4f, -1.5f, 3f, 14f, 3f), PartPose.offset(2.9f, 4.4f, 8.5f));
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static LayerDefinition cane() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -5f, -8f, 7f, 7f, 16f, new CubeDeformation(0.1f))
				.texOffs(0, 23).addBox(-4f, -5.6f, -5f, 8f, 8f, 5f, new CubeDeformation(0.2f)), PartPose.offset(0f, 13f, 0f));
		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(26, 23).addBox(-2.5f, -4f, -4f, 5f, 6f, 5f), PartPose.offsetAndRotation(0f, -3f, -7f, -0.1745f, 0f, 0f));
		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(0, 36).addBox(-3f, -3.5f, -5f, 6f, 6f, 6f)
				.texOffs(0, 48).addBox(-1.5f, -0.5f, -9f, 3f, 3f, 4f), PartPose.offsetAndRotation(0f, -4f, -2f, 0.1745f, 0f, 0f));
		testa.addOrReplaceChild("orecchio_destro", CubeListBuilder.create().texOffs(0, 55).addBox(-1f, -3f, -0.5f, 2f, 3f, 1f), PartPose.offsetAndRotation(-2f, -3f, -1f, 0f, 0f, -0.1047f));
		testa.addOrReplaceChild("orecchio_sinistro", CubeListBuilder.create().texOffs(0, 55).addBox(-1f, -3f, -0.5f, 2f, 3f, 1f), PartPose.offsetAndRotation(2f, -3f, -1f, 0f, 0f, 0.1047f));
		body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(46, 23).addBox(-1f, 0f, -0.8f, 2f, 9f, 2f), PartPose.offsetAndRotation(0f, -4f, 8f, 0.6981f, 0f, 0f));
		body.addOrReplaceChild("zampa_ds", CubeListBuilder.create().texOffs(54, 23).addBox(-1f, -0.6f, -1f, 2f, 10f, 2f), PartPose.offset(-2f, 1.6f, -6f));
		body.addOrReplaceChild("zampa_dd", CubeListBuilder.create().texOffs(54, 23).addBox(-1f, -0.6f, -1f, 2f, 10f, 2f), PartPose.offset(2f, 1.6f, -6f));
		body.addOrReplaceChild("zampa_ps", CubeListBuilder.create().texOffs(54, 23).addBox(-1f, -0.6f, -1f, 2f, 10f, 2f), PartPose.offset(-2f, 1.6f, 6f));
		body.addOrReplaceChild("zampa_pd", CubeListBuilder.create().texOffs(54, 23).addBox(-1f, -0.6f, -1f, 2f, 10f, 2f), PartPose.offset(2f, 1.6f, 6f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition riccio() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-6f, -7f, -7f, 12f, 8f, 14f)
				.texOffs(0, 22).addBox(-5f, -9f, -5f, 10f, 2f, 10f)
				.texOffs(0, 34).addBox(5.6f, -7f, -5.5f, 1f, 6f, 11f)
				.texOffs(0, 34).addBox(-6.6f, -7f, -5.5f, 1f, 6f, 11f), PartPose.offset(0f, 20f, 0f));
		PartDefinition testa = body.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(40, 22).addBox(-3f, -2.6f, -4f, 6f, 5f, 4f)
				.texOffs(0, 51).addBox(-1f, -0.4f, -6f, 2f, 2f, 2f), PartPose.offset(0f, -1f, -7f));
		testa.addOrReplaceChild("orecchio_destro", CubeListBuilder.create().texOffs(8, 51).addBox(-1f, -1.8f, -0.6f, 2f, 2f, 1f), PartPose.offset(-2.4f, -2.4f, -1.4f));
		testa.addOrReplaceChild("orecchio_sinistro", CubeListBuilder.create().texOffs(8, 51).addBox(-1f, -1.8f, -0.6f, 2f, 2f, 1f), PartPose.offset(2.4f, -2.4f, -1.4f));
		body.addOrReplaceChild("zampa_ds", CubeListBuilder.create().texOffs(0, 55).addBox(-1f, 0f, -1f, 2f, 3f, 2f), PartPose.offset(-3f, 1f, -4f));
		body.addOrReplaceChild("zampa_dd", CubeListBuilder.create().texOffs(0, 55).addBox(-1f, 0f, -1f, 2f, 3f, 2f), PartPose.offset(3f, 1f, -4f));
		body.addOrReplaceChild("zampa_ps", CubeListBuilder.create().texOffs(0, 55).addBox(-1f, 0f, -1f, 2f, 3f, 2f), PartPose.offset(-3f, 1f, 4f));
		body.addOrReplaceChild("zampa_pd", CubeListBuilder.create().texOffs(0, 55).addBox(-1f, 0f, -1f, 2f, 3f, 2f), PartPose.offset(3f, 1f, 4f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition biscia() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 6f), PartPose.offset(0f, 22.5f, -14f));
		PartDefinition anello1 = body.addOrReplaceChild("anello_1", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 6f), PartPose.offset(0f, 0f, 6f));
		PartDefinition anello2 = anello1.addOrReplaceChild("anello_2", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 6f), PartPose.offset(0f, 0f, 6f));
		PartDefinition anello3 = anello2.addOrReplaceChild("anello_3", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 6f), PartPose.offset(0f, 0f, 6f));
		PartDefinition anello4 = anello3.addOrReplaceChild("anello_4", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 6f), PartPose.offset(0f, 0f, 6f));
		PartDefinition anello5 = anello4.addOrReplaceChild("anello_5", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 6f), PartPose.offset(0f, 0f, 6f));
		PartDefinition anello6 = anello5.addOrReplaceChild("anello_6", CubeListBuilder.create().texOffs(18, 0).addBox(-1f, -0.5f, 0f, 2f, 2f, 6f), PartPose.offset(0f, 0f, 6f));
		anello6.addOrReplaceChild("anello_7", CubeListBuilder.create().texOffs(18, 0).addBox(-1f, -0.5f, 0f, 2f, 2f, 6f), PartPose.offset(0f, 0f, 6f));
		PartDefinition testa = body.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(34, 0).addBox(-2f, -1.9f, -5f, 4f, 3f, 5f), PartPose.offset(0f, 0f, 0f));
		testa.addOrReplaceChild("lingua", CubeListBuilder.create().texOffs(0, 9).addBox(-0.5f, 0.2f, -3f, 1f, 0f, 3f), PartPose.offset(0f, 0.3f, -5f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition gabbiano() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -5f, -6f, 7f, 7f, 13f)
				.texOffs(0, 20).addBox(-2.5f, -3f, 7f, 5f, 2f, 5f), PartPose.offset(0f, 16f, 0f));
		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(0, 27).addBox(-2f, -5f, -2f, 4f, 6f, 4f), PartPose.offset(0f, -4f, -5f));
		collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(0, 37).addBox(-2.5f, -4f, -4f, 5f, 5f, 6f)
				.texOffs(20, 20).addBox(-1f, -1.9f, -8f, 2f, 2f, 4f), PartPose.offset(0f, -4.5f, 0f));
		body.addOrReplaceChild("right_ala", CubeListBuilder.create().texOffs(40, 0).addBox(-1f, -0.2f, -1f, 1f, 6f, 14f), PartPose.offset(-3.5f, -4.4f, -4f));
		PartDefinition rightZampa = body.addOrReplaceChild("right_zampa", CubeListBuilder.create().texOffs(32, 20).addBox(-0.5f, 0f, -0.5f, 1f, 6f, 1f)
				.texOffs(0, 48).addBox(-1.5f, 5f, -2.9f, 3f, 1f, 3f), PartPose.offset(-1.8f, 2f, 0.5f));
		rightZampa.addOrReplaceChild("filo", CubeListBuilder.create().texOffs(12, 48).addBox(-1f, -1f, -1f, 2f, 2f, 2f, new CubeDeformation(0.1f))
				.texOffs(0, 52).addBox(-6.8f, 1.8f, -0.5f, 6f, 1f, 0f), PartPose.offset(0f, 3f, 0f));
		body.addOrReplaceChild("left_ala", CubeListBuilder.create().texOffs(40, 0).mirror().addBox(0f, -0.2f, -1f, 1f, 6f, 14f).mirror(false), PartPose.offset(3.5f, -4.4f, -4f));
		body.addOrReplaceChild("left_zampa", CubeListBuilder.create().texOffs(32, 20).mirror().addBox(-0.5f, 0f, -0.5f, 1f, 6f, 1f).mirror(false)
				.texOffs(0, 48).mirror().addBox(-1.5f, 5f, -2.9f, 3f, 1f, 3f).mirror(false), PartPose.offset(1.8f, 2f, 0.5f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	public static LayerDefinition drone() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -2f, -6f, 8f, 4f, 12f)
				.texOffs(0, 16).addBox(-3f, -3f, -4f, 6f, 1f, 8f)
				.texOffs(0, 28).addBox(-9f, -2.6f, -9f, 2f, 3f, 2f)
				.texOffs(52, 25).addBox(-8.5f, 0.2f, -8.5f, 1f, 1f, 1f)
				.texOffs(0, 28).addBox(7f, -2.6f, -9f, 2f, 3f, 2f)
				.texOffs(56, 25).addBox(7.5f, 0.2f, -8.5f, 1f, 1f, 1f)
				.texOffs(0, 28).addBox(-9f, -2.6f, 7f, 2f, 3f, 2f)
				.texOffs(60, 25).addBox(-8.5f, 0.2f, 7.5f, 1f, 1f, 1f)
				.texOffs(0, 28).addBox(7f, -2.6f, 7f, 2f, 3f, 2f)
				.texOffs(26, 33).addBox(7.5f, 0.2f, 7.5f, 1f, 1f, 1f)
				.texOffs(40, 0).addBox(-4f, 6f, -5f, 1f, 1f, 10f)
				.texOffs(8, 28).addBox(-4f, 2f, -3f, 1f, 4f, 1f)
				.texOffs(8, 28).addBox(-4f, 2f, 3f, 1f, 4f, 1f)
				.texOffs(40, 0).addBox(3f, 6f, -5f, 1f, 1f, 10f)
				.texOffs(8, 28).addBox(3f, 2f, -3f, 1f, 4f, 1f)
				.texOffs(8, 28).addBox(3f, 2f, 3f, 1f, 4f, 1f), PartPose.offset(0f, 17f, 0f));
		body.addOrReplaceChild("braccio_0", CubeListBuilder.create().texOffs(0, 25).addBox(-12f, -0.4f, -1f, 24f, 1f, 2f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.7854f, 0f));
		body.addOrReplaceChild("braccio_1", CubeListBuilder.create().texOffs(0, 25).addBox(-12f, -0.4f, -1f, 24f, 1f, 2f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0.7854f, 0f));
		body.addOrReplaceChild("rotore_0", CubeListBuilder.create().texOffs(0, 33).addBox(-6f, -0.8f, -0.5f, 12f, 1f, 1f), PartPose.offset(-8f, -2.8f, -8f));
		body.addOrReplaceChild("rotore_1", CubeListBuilder.create().texOffs(0, 33).addBox(-6f, -0.8f, -0.5f, 12f, 1f, 1f), PartPose.offset(8f, -2.8f, -8f));
		body.addOrReplaceChild("rotore_2", CubeListBuilder.create().texOffs(0, 33).addBox(-6f, -0.8f, -0.5f, 12f, 1f, 1f), PartPose.offset(-8f, -2.8f, 8f));
		body.addOrReplaceChild("rotore_3", CubeListBuilder.create().texOffs(0, 33).addBox(-6f, -0.8f, -0.5f, 12f, 1f, 1f), PartPose.offset(8f, -2.8f, 8f));
		body.addOrReplaceChild("camera", CubeListBuilder.create().texOffs(28, 16).addBox(-1.5f, -0.6f, -1.5f, 3f, 3f, 3f), PartPose.offset(0f, 2f, -4f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition fenicottero() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 12).addBox(-6f, 0.4f, -6f, 12f, 1f, 12f), PartPose.offset(0f, 22f, 0f));
		body.addOrReplaceChild("ciambella_0", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -3f, 7f, 10f, 6f, 6f), PartPose.offset(0f, -1f, 0f));
		body.addOrReplaceChild("ciambella_1", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -3f, 7f, 10f, 6f, 6f, new CubeDeformation(0.05f)), PartPose.offsetAndRotation(0f, -1f, 0f, 0f, -0.7854f, 0f));
		body.addOrReplaceChild("ciambella_2", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -3f, 7f, 10f, 6f, 6f), PartPose.offsetAndRotation(0f, -1f, 0f, 0f, -1.5708f, 0f));
		body.addOrReplaceChild("ciambella_3", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -3f, 7f, 10f, 6f, 6f, new CubeDeformation(0.05f)), PartPose.offsetAndRotation(0f, -1f, 0f, 0f, -2.3562f, 0f));
		body.addOrReplaceChild("ciambella_4", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -3f, 7f, 10f, 6f, 6f), PartPose.offsetAndRotation(0f, -1f, 0f, 0f, -3.1416f, 0f));
		body.addOrReplaceChild("ciambella_5", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -3f, 7f, 10f, 6f, 6f, new CubeDeformation(0.05f)), PartPose.offsetAndRotation(0f, -1f, 0f, 0f, -3.927f, 0f));
		body.addOrReplaceChild("ciambella_6", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -3f, 7f, 10f, 6f, 6f), PartPose.offsetAndRotation(0f, -1f, 0f, 0f, -4.7124f, 0f));
		body.addOrReplaceChild("ciambella_7", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -3f, 7f, 10f, 6f, 6f, new CubeDeformation(0.05f)), PartPose.offsetAndRotation(0f, -1f, 0f, 0f, -5.4978f, 0f));
		PartDefinition collo0 = body.addOrReplaceChild("collo_0", CubeListBuilder.create().texOffs(0, 25).addBox(-2.5f, -8f, -2.5f, 5f, 9f, 5f), PartPose.offsetAndRotation(0f, -3f, -10f, -0.3142f, 0f, 0f));
		PartDefinition collo1 = collo0.addOrReplaceChild("collo_1", CubeListBuilder.create().texOffs(32, 0).addBox(-2f, -7f, -2f, 4f, 8f, 4f), PartPose.offsetAndRotation(0f, -7.4f, 0f, 0.5236f, 0f, 0f));
		PartDefinition collo2 = collo1.addOrReplaceChild("collo_2", CubeListBuilder.create().texOffs(48, 0).addBox(-2f, -5f, -1.6f, 4f, 6f, 4f), PartPose.offsetAndRotation(0f, -6.6f, 0f, 0.9076f, 0f, 0f));
		collo2.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(64, 0).addBox(-2.5f, -2.4f, -4.4f, 5f, 5f, 6f)
				.texOffs(0, 39).addBox(-1.5f, -0.4f, -7.4f, 3f, 3f, 3f)
				.texOffs(12, 39).addBox(-1.5f, 1f, -8.8f, 3f, 4f, 2f), PartPose.offsetAndRotation(0f, -4.6f, 0.4f, -1.1519f, 0f, 0f));
		body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(86, 0).addBox(-3f, -5f, -1f, 6f, 6f, 3f), PartPose.offsetAndRotation(0f, -4f, 12f, 0.4887f, 0f, 0f));
		body.addOrReplaceChild("ala_destra", CubeListBuilder.create().texOffs(48, 12).addBox(-2f, -2f, -5f, 4f, 2f, 10f), PartPose.offsetAndRotation(-10f, -4f, 2f, 0f, 0f, -0.2443f));
		body.addOrReplaceChild("ala_sinistra", CubeListBuilder.create().texOffs(48, 12).addBox(-2f, -2f, -5f, 4f, 2f, 10f), PartPose.offsetAndRotation(10f, -4f, 2f, 0f, 0f, 0.2443f));
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static LayerDefinition materassino() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(4.5f, -1.5f, -14f, 3f, 3f, 28f)
				.texOffs(62, 0).addBox(1.5f, -1.6f, -14f, 3f, 3f, 28f)
				.texOffs(0, 0).addBox(-1.5f, -1.5f, -14f, 3f, 3f, 28f)
				.texOffs(62, 0).addBox(-4.5f, -1.6f, -14f, 3f, 3f, 28f)
				.texOffs(0, 0).addBox(-7.5f, -1.5f, -14f, 3f, 3f, 28f)
				.texOffs(0, 31).addBox(-7.5f, -3.5f, 14f, 15f, 4f, 5f)
				.texOffs(0, 40).addBox(-7f, -2.5f, 12f, 1f, 1f, 1f), PartPose.offset(0f, 22.5f, 0f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	public static LayerDefinition canoa() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5f, -4f, -10f, 10f, 6f, 20f)
				.texOffs(0, 26).addBox(-4f, -3.6f, -17f, 8f, 5f, 7f)
				.texOffs(30, 26).addBox(-3f, -3.2f, -23f, 6f, 4f, 6f)
				.texOffs(54, 26).addBox(-1.5f, -3f, -28f, 3f, 3f, 5f)
				.texOffs(70, 26).addBox(-4f, -3.6f, 10f, 8f, 5f, 7f)
				.texOffs(100, 26).addBox(-3f, -3.2f, 17f, 6f, 4f, 6f)
				.texOffs(0, 38).addBox(-1.5f, -3f, 23f, 3f, 3f, 5f)
				.texOffs(0, 46).addBox(-3f, -4.7f, -5f, 6f, 1f, 11f)
				.texOffs(0, 58).addBox(-2.5f, -8f, 4f, 5f, 4f, 1f)
				.texOffs(0, 63).addBox(-1f, -4.2f, -25f, 2f, 1f, 1f), PartPose.offset(0f, 22f, 0f));
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static final AnimationDefinition CAVALLO_RIPOSO = AnimationDefinition.Builder.withLength(6f).looping()
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(1.6f, 6f, -14f, 0f), key(3.4f, -3f, 12f, 0f), key(6f, 0f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 0f, 0f, -8f), key(0.75f, 0f, 0f, 10f), key(1.5f, 0f, 0f, -8f), key(2.25f, 0f, 0f, 10f), key(3f, 0f, 0f, -8f), key(3.75f, 0f, 0f, 10f), key(4.5f, 0f, 0f, -8f), key(5.25f, 0f, 0f, 10f), key(6f, 0f, 0f, -8f)))
			.addAnimation("orecchio_destro", turn(true, key(0f, 0f, 0f, 0f), key(2f, 0f, 0f, 0f), key(2.15f, 0f, 30f, -14f), key(2.4f, 0f, 0f, 0f), key(6f, 0f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {1.5f, 0f, 0.18f, 0f}, new float[] {3f, 0f, 0f, 0f}, new float[] {4.5f, 0f, 0.18f, 0f}, new float[] {6f, 0f, 0f, 0f})).build();
	public static final AnimationDefinition CAVALLO_BRUCA = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("collo", turn(true, key(0f, 66f, 4f, 0f), key(1.25f, 70f, -4f, 0f), key(2.5f, 66f, 4f, 0f), key(3.75f, 70f, -4f, 0f), key(5f, 66f, 4f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 4f, 0f, 0f), key(0.312f, 12f, 0f, 0f), key(0.625f, 4f, 0f, 0f), key(0.938f, 12f, 0f, 0f), key(1.25f, 4f, 0f, 0f), key(1.562f, 12f, 0f, 0f), key(1.875f, 4f, 0f, 0f), key(2.188f, 12f, 0f, 0f), key(2.5f, 4f, 0f, 0f), key(2.812f, 12f, 0f, 0f), key(3.125f, 4f, 0f, 0f), key(3.438f, 12f, 0f, 0f), key(3.75f, 4f, 0f, 0f), key(4.062f, 12f, 0f, 0f), key(4.375f, 4f, 0f, 0f), key(4.688f, 12f, 0f, 0f), key(5f, 4f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 0f, 0f, -10f), key(0.625f, 0f, 0f, 10f), key(1.25f, 0f, 0f, -10f), key(1.875f, 0f, 0f, 10f), key(2.5f, 0f, 0f, -10f), key(3.125f, 0f, 0f, 10f), key(3.75f, 0f, 0f, -10f), key(4.375f, 0f, 0f, 10f), key(5f, 0f, 0f, -10f))).build();
	public static final AnimationDefinition CAVALLO_PAURA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("collo", turn(true, key(0f, -18f, 10f, 0f), key(0.4f, 4f, -10f, 0f), key(0.8f, -18f, 10f, 0f), key(1.2f, 4f, -10f, 0f), key(1.6f, -18f, 10f, 0f)))
			.addAnimation("testa", turn(true, key(0f, -10f, 0f, 0f), key(0.2f, 8f, 0f, 0f), key(0.4f, -10f, 0f, 0f), key(0.6f, 8f, 0f, 0f), key(0.8f, -10f, 0f, 0f), key(1f, 8f, 0f, 0f), key(1.2f, -10f, 0f, 0f), key(1.4f, 8f, 0f, 0f), key(1.6f, -10f, 0f, 0f)))
			.addAnimation("orecchio_destro", turn(false, key(0f, -34f, 0f, 0f)))
			.addAnimation("orecchio_sinistro", turn(false, key(0f, -34f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, -3f, 0f, -2.4f), key(0.4f, 3f, 0f, 2.4f), key(0.8f, -3f, 0f, -2.4f), key(1.2f, 3f, 0f, 2.4f), key(1.6f, -3f, 0f, -2.4f)))
			.addAnimation("zampa_ds", turn(true, key(0f, -26f, 0f, 0f), key(0.4f, 24f, 0f, 0f), key(0.8f, -26f, 0f, 0f), key(1.2f, 24f, 0f, 0f), key(1.6f, -26f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(true, key(0f, 20f, 0f, 0f), key(0.4f, -28f, 0f, 0f), key(0.8f, 20f, 0f, 0f), key(1.2f, -28f, 0f, 0f), key(1.6f, 20f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 14f, 0f, -14f), key(0.4f, 14f, 0f, 14f), key(0.8f, 14f, 0f, -14f), key(1.2f, 14f, 0f, 14f), key(1.6f, 14f, 0f, -14f))).build();
	public static final AnimationDefinition CAVALLO_SDRAIATO = AnimationDefinition.Builder.withLength(6f).looping()
			.addAnimation("body", shift(new float[] {0f, 0f, -12.4f, 0f}, new float[] {1.5f, 0f, -12.2f, 0f}, new float[] {3f, 0f, -12.4f, 0f}, new float[] {4.5f, 0f, -12.2f, 0f}, new float[] {6f, 0f, -12.4f, 0f}))
			.addAnimation("collo", turn(true, key(0f, 6f, 0f, 0f), key(3f, 10f, -8f, 0f), key(6f, 6f, 0f, 0f)))
			.addAnimation("testa", turn(false, key(0f, 6f, 0f, 0f)))
			.addAnimation("zampa_ds", turn(false, key(0f, -84f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(false, key(0f, -84f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(false, key(0f, 84f, 0f, 0f)))
			.addAnimation("zampa_pd", turn(false, key(0f, 84f, 0f, 0f)))
			.addAnimation("coda", turn(false, key(0f, 24f, 0f, 30f))).build();
	public static final AnimationDefinition CAVALLO_PASSI = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("zampa_ds", turn(true, key(0f, 24f, 0f, 0f), key(0.6f, -24f, 0f, 0f), key(1.2f, 24f, 0f, 0f)))
			.addAnimation("zampa_pd", turn(true, key(0f, 22.08f, 0f, 0f), key(0.6f, -22.08f, 0f, 0f), key(1.2f, 22.08f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(true, key(0f, -24f, 0f, 0f), key(0.6f, 24f, 0f, 0f), key(1.2f, -24f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(true, key(0f, -22.08f, 0f, 0f), key(0.6f, 22.08f, 0f, 0f), key(1.2f, -22.08f, 0f, 0f)))
			.addAnimation("collo", turn(true, key(0f, -3f, 0f, 0f), key(0.3f, 4f, 0f, 0f), key(0.6f, -3f, 0f, 0f), key(0.9f, 4f, 0f, 0f), key(1.2f, -3f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.3f, 0f, 0.5f, 0f}, new float[] {0.6f, 0f, 0f, 0f}, new float[] {0.9f, 0f, 0.5f, 0f}, new float[] {1.2f, 0f, 0f, 0f}))
			.addAnimation("coda", turn(true, key(0f, 8f, 0f, -8f), key(0.6f, 8f, 0f, 8f), key(1.2f, 8f, 0f, -8f))).build();

	public static final AnimationDefinition CANE_RIPOSO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("coda", turn(true, key(0f, 0f, 0f, -16f), key(0.4f, 0f, 0f, 16f), key(0.8f, 0f, 0f, -16f), key(1.2f, 0f, 0f, 16f), key(1.6f, 0f, 0f, -16f), key(2f, 0f, 0f, 16f), key(2.4f, 0f, 0f, -16f), key(2.8f, 0f, 0f, 16f), key(3.2f, 0f, 0f, -16f), key(3.6f, 0f, 0f, 16f), key(4f, 0f, 0f, -16f)))
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(1.2f, 0f, -22f, 4f), key(2.4f, 4f, 18f, 0f), key(4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition CANE_ANNUSA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("collo", turn(true, key(0f, 52f, 12f, 0f), key(0.5f, 56f, -12f, 0f), key(1f, 52f, 12f, 0f), key(1.5f, 56f, -12f, 0f), key(2f, 52f, 12f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 4f, 0f, 0f), key(0.25f, 12f, 0f, 0f), key(0.5f, 4f, 0f, 0f), key(0.75f, 12f, 0f, 0f), key(1f, 4f, 0f, 0f), key(1.25f, 12f, 0f, 0f), key(1.5f, 4f, 0f, 0f), key(1.75f, 12f, 0f, 0f), key(2f, 4f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 26f, 0f, -18f), key(0.25f, 26f, 0f, 18f), key(0.5f, 26f, 0f, -18f), key(0.75f, 26f, 0f, 18f), key(1f, 26f, 0f, -18f), key(1.25f, 26f, 0f, 18f), key(1.5f, 26f, 0f, -18f), key(1.75f, 26f, 0f, 18f), key(2f, 26f, 0f, -18f)))
			.addAnimation("body", turn(false, key(0f, 4f, 0f, 0f))).build();
	public static final AnimationDefinition CANE_ABBAIA = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(0.12f, -22f, 0f, 0f), key(0.26f, 0f, 0f, 0f), key(0.4f, -22f, 0f, 0f), key(0.56f, 0f, 0f, 0f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(0.12f, -3f, 0f, 0f), key(0.3f, 0f, 0f, 0f), key(0.42f, -3f, 0f, 0f), key(1.2f, 0f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 20f, 0f, -20f), key(0.2f, 20f, 0f, 20f), key(0.4f, 20f, 0f, -20f), key(0.6f, 20f, 0f, 20f), key(0.8f, 20f, 0f, -20f), key(1f, 20f, 0f, 20f), key(1.2f, 20f, 0f, -20f))).build();
	public static final AnimationDefinition CANE_SEDUTO = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("body", turn(false, key(0f, -32f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -3.4f, 1f}))
			.addAnimation("collo", turn(false, key(0f, 26f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(2f, 0f, -24f, 0f), key(3.4f, 0f, 22f, 6f), key(5f, 0f, 0f, 0f)))
			.addAnimation("coda", turn(true, key(0f, 52f, 0f, -14f), key(0.5f, 52f, 0f, 14f), key(1f, 52f, 0f, -14f), key(1.5f, 52f, 0f, 14f), key(2f, 52f, 0f, -14f), key(2.5f, 52f, 0f, 14f), key(3f, 52f, 0f, -14f), key(3.5f, 52f, 0f, 14f), key(4f, 52f, 0f, -14f), key(4.5f, 52f, 0f, 14f), key(5f, 52f, 0f, -14f)))
			.addAnimation("zampa_ds", turn(false, key(0f, 32f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(false, key(0f, 32f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(false, key(0f, -52f, -8f, 0f)))
			.addAnimation("zampa_pd", turn(false, key(0f, -52f, 8f, 0f))).build();
	public static final AnimationDefinition CANE_PASSI = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("zampa_ds", turn(true, key(0f, 32f, 0f, 0f), key(0.3f, -32f, 0f, 0f), key(0.6f, 32f, 0f, 0f)))
			.addAnimation("zampa_pd", turn(true, key(0f, 29.44f, 0f, 0f), key(0.3f, -29.44f, 0f, 0f), key(0.6f, 29.44f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(true, key(0f, -32f, 0f, 0f), key(0.3f, 32f, 0f, 0f), key(0.6f, -32f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(true, key(0f, -29.44f, 0f, 0f), key(0.3f, 29.44f, 0f, 0f), key(0.6f, -29.44f, 0f, 0f)))
			.addAnimation("coda", turn(false, key(0f, 18f, 0f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.15f, 0f, 0.4f, 0f}, new float[] {0.3f, 0f, 0f, 0f}, new float[] {0.45f, 0f, 0.4f, 0f}, new float[] {0.6f, 0f, 0f, 0f})).build();

	public static final AnimationDefinition RICCIO_RIPOSO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("testa", turn(true, key(0f, -4f, 10f, 0f), key(0.5f, 6f, -10f, 0f), key(1f, -4f, 10f, 0f), key(1.5f, 6f, -10f, 0f), key(2f, -4f, 10f, 0f), key(2.5f, 6f, -10f, 0f), key(3f, -4f, 10f, 0f), key(3.5f, 6f, -10f, 0f), key(4f, -4f, 10f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(1f, 0f, 0f, 1f), key(2f, 0f, 0f, 0f), key(3f, 0f, 0f, 1f), key(4f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition RICCIO_ANNUSA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("testa", turn(true, key(0f, 8f, 14f, 0f), key(0.2f, 16f, -14f, 0f), key(0.4f, 8f, 14f, 0f), key(0.6f, 16f, -14f, 0f), key(0.8f, 8f, 14f, 0f), key(1f, 16f, -14f, 0f), key(1.2f, 8f, 14f, 0f), key(1.4f, 16f, -14f, 0f), key(1.6f, 8f, 14f, 0f))).build();
	public static final AnimationDefinition RICCIO_PALLA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("body", shift(new float[] {0f, 0f, -2.6f, 0f}, new float[] {0.5f, 0f, -2.4f, 0f}, new float[] {1f, 0f, -2.6f, 0f}, new float[] {1.5f, 0f, -2.4f, 0f}, new float[] {2f, 0f, -2.6f, 0f}))
			.addAnimation("testa", size(new float[] {0f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("zampa_ds", size(new float[] {0f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("zampa_dd", size(new float[] {0f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("zampa_ps", size(new float[] {0f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("zampa_pd", size(new float[] {0f, 0.001f, 0.001f, 0.001f}))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, -2f), key(0.25f, 0f, 0f, 2f), key(0.5f, 0f, 0f, -2f), key(0.75f, 0f, 0f, 2f), key(1f, 0f, 0f, -2f), key(1.25f, 0f, 0f, 2f), key(1.5f, 0f, 0f, -2f), key(1.75f, 0f, 0f, 2f), key(2f, 0f, 0f, -2f))).build();
	public static final AnimationDefinition RICCIO_DORME = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("body", shift(new float[] {0f, 0f, -2.4f, 0f}))
			.addAnimation("testa", turn(false, key(0f, 18f, -30f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(1.25f, 1.5f, 0f, 0f), key(2.5f, 0f, 0f, 0f), key(3.75f, 1.5f, 0f, 0f), key(5f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition RICCIO_PASSI = AnimationDefinition.Builder.withLength(0.5f).looping()
			.addAnimation("zampa_ds", turn(true, key(0f, 34f, 0f, 0f), key(0.25f, -34f, 0f, 0f), key(0.5f, 34f, 0f, 0f)))
			.addAnimation("zampa_pd", turn(true, key(0f, 31.28f, 0f, 0f), key(0.25f, -31.28f, 0f, 0f), key(0.5f, 31.28f, 0f, 0f)))
			.addAnimation("zampa_dd", turn(true, key(0f, -34f, 0f, 0f), key(0.25f, 34f, 0f, 0f), key(0.5f, -34f, 0f, 0f)))
			.addAnimation("zampa_ps", turn(true, key(0f, -31.28f, 0f, 0f), key(0.25f, 31.28f, 0f, 0f), key(0.5f, -31.28f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, -3f), key(0.25f, 0f, 0f, 3f), key(0.5f, 0f, 0f, -3f))).build();

	public static final AnimationDefinition BISCIA_RIPOSO = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("anello_1", turn(true, key(0f, 0f, -34f, 0f), key(1f, 0f, -38f, 0f), key(2f, 0f, -34f, 0f)))
			.addAnimation("anello_2", turn(true, key(0f, 0f, -34f, 0f), key(1f, 0f, -38f, 0f), key(2f, 0f, -34f, 0f)))
			.addAnimation("anello_3", turn(true, key(0f, 0f, 34f, 0f), key(1f, 0f, 38f, 0f), key(2f, 0f, 34f, 0f)))
			.addAnimation("anello_4", turn(true, key(0f, 0f, 34f, 0f), key(1f, 0f, 38f, 0f), key(2f, 0f, 34f, 0f)))
			.addAnimation("anello_5", turn(true, key(0f, 0f, -34f, 0f), key(1f, 0f, -38f, 0f), key(2f, 0f, -34f, 0f)))
			.addAnimation("anello_6", turn(true, key(0f, 0f, -34f, 0f), key(1f, 0f, -38f, 0f), key(2f, 0f, -34f, 0f)))
			.addAnimation("anello_7", turn(true, key(0f, 0f, 34f, 0f), key(1f, 0f, 38f, 0f), key(2f, 0f, 34f, 0f)))
			.addAnimation("testa", turn(true, key(0f, -8f, 10f, 0f), key(1f, -12f, -12f, 0f), key(2f, -8f, 10f, 0f)))
			.addAnimation("lingua", size(new float[] {0f, 1f, 1f, 0.001f}, new float[] {0.5f, 1f, 1f, 0.001f}, new float[] {0.6f, 1f, 1f, 1f}, new float[] {0.8f, 1f, 1f, 1f}, new float[] {0.9f, 1f, 1f, 0.001f}, new float[] {2f, 1f, 1f, 0.001f})).build();
	public static final AnimationDefinition BISCIA_ANNUSA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("anello_1", turn(true, key(0f, 0f, -26f, 0f), key(1f, 0f, -40f, 0f), key(2f, 0f, -26f, 0f)))
			.addAnimation("anello_2", turn(true, key(0f, 0f, -26f, 0f), key(1f, 0f, -40f, 0f), key(2f, 0f, -26f, 0f)))
			.addAnimation("anello_3", turn(true, key(0f, 0f, 26f, 0f), key(1f, 0f, 40f, 0f), key(2f, 0f, 26f, 0f)))
			.addAnimation("anello_4", turn(true, key(0f, 0f, 26f, 0f), key(1f, 0f, 40f, 0f), key(2f, 0f, 26f, 0f)))
			.addAnimation("anello_5", turn(true, key(0f, 0f, -26f, 0f), key(1f, 0f, -40f, 0f), key(2f, 0f, -26f, 0f)))
			.addAnimation("anello_6", turn(true, key(0f, 0f, -26f, 0f), key(1f, 0f, -40f, 0f), key(2f, 0f, -26f, 0f)))
			.addAnimation("anello_7", turn(true, key(0f, 0f, 26f, 0f), key(1f, 0f, 40f, 0f), key(2f, 0f, 26f, 0f)))
			.addAnimation("testa", turn(true, key(0f, -14f, 16f, 0f), key(0.5f, -6f, -16f, 0f), key(1f, -14f, 16f, 0f), key(1.5f, -6f, -16f, 0f), key(2f, -14f, 16f, 0f)))
			.addAnimation("lingua", size(new float[] {0f, 1f, 1f, 0.001f}, new float[] {0.5f, 1f, 1f, 0.001f}, new float[] {0.6f, 1f, 1f, 1f}, new float[] {0.8f, 1f, 1f, 1f}, new float[] {0.9f, 1f, 1f, 0.001f}, new float[] {2f, 1f, 1f, 0.001f})).build();
	public static final AnimationDefinition BISCIA_FUGGE = AnimationDefinition.Builder.withLength(0.8f).looping()
			.addAnimation("anello_1", turn(true, key(0f, 0f, -30f, 0f), key(0.2f, 0f, 30f, 0f), key(0.4f, 0f, -30f, 0f), key(0.6f, 0f, 30f, 0f), key(0.8f, 0f, -30f, 0f)))
			.addAnimation("anello_2", turn(true, key(0f, 0f, 30f, 0f), key(0.2f, 0f, -30f, 0f), key(0.4f, 0f, 30f, 0f), key(0.6f, 0f, -30f, 0f), key(0.8f, 0f, 30f, 0f)))
			.addAnimation("anello_3", turn(true, key(0f, 0f, -30f, 0f), key(0.2f, 0f, 30f, 0f), key(0.4f, 0f, -30f, 0f), key(0.6f, 0f, 30f, 0f), key(0.8f, 0f, -30f, 0f)))
			.addAnimation("anello_4", turn(true, key(0f, 0f, 30f, 0f), key(0.2f, 0f, -30f, 0f), key(0.4f, 0f, 30f, 0f), key(0.6f, 0f, -30f, 0f), key(0.8f, 0f, 30f, 0f)))
			.addAnimation("anello_5", turn(true, key(0f, 0f, -30f, 0f), key(0.2f, 0f, 30f, 0f), key(0.4f, 0f, -30f, 0f), key(0.6f, 0f, 30f, 0f), key(0.8f, 0f, -30f, 0f)))
			.addAnimation("anello_6", turn(true, key(0f, 0f, 30f, 0f), key(0.2f, 0f, -30f, 0f), key(0.4f, 0f, 30f, 0f), key(0.6f, 0f, -30f, 0f), key(0.8f, 0f, 30f, 0f)))
			.addAnimation("anello_7", turn(true, key(0f, 0f, -30f, 0f), key(0.2f, 0f, 30f, 0f), key(0.4f, 0f, -30f, 0f), key(0.6f, 0f, 30f, 0f), key(0.8f, 0f, -30f, 0f)))
			.addAnimation("testa", turn(false, key(0f, -4f, 0f, 0f))).build();
	public static final AnimationDefinition BISCIA_ARROTOLATA = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("anello_1", turn(false, key(0f, 0f, -52f, 0f)))
			.addAnimation("anello_2", turn(false, key(0f, 0f, -52f, 0f)))
			.addAnimation("anello_3", turn(false, key(0f, 0f, -52f, 0f)))
			.addAnimation("anello_4", turn(false, key(0f, 0f, -52f, 0f)))
			.addAnimation("anello_5", turn(false, key(0f, 0f, -52f, 0f)))
			.addAnimation("anello_6", turn(false, key(0f, 0f, -52f, 0f)))
			.addAnimation("anello_7", turn(false, key(0f, 0f, -52f, 0f)))
			.addAnimation("testa", turn(true, key(0f, -20f, -20f, 0f), key(1f, -26f, -34f, 0f), key(2f, -20f, -20f, 0f), key(3f, -26f, -34f, 0f), key(4f, -20f, -20f, 0f))).build();
	public static final AnimationDefinition BISCIA_PASSI = AnimationDefinition.Builder.withLength(0.8f).looping()
			.addAnimation("anello_1", turn(true, key(0f, 0f, -16f, 0f), key(0.4f, 0f, 16f, 0f), key(0.8f, 0f, -16f, 0f)))
			.addAnimation("anello_2", turn(true, key(0f, 0f, 16f, 0f), key(0.4f, 0f, -16f, 0f), key(0.8f, 0f, 16f, 0f)))
			.addAnimation("anello_3", turn(true, key(0f, 0f, -16f, 0f), key(0.4f, 0f, 16f, 0f), key(0.8f, 0f, -16f, 0f)))
			.addAnimation("anello_4", turn(true, key(0f, 0f, 16f, 0f), key(0.4f, 0f, -16f, 0f), key(0.8f, 0f, 16f, 0f)))
			.addAnimation("anello_5", turn(true, key(0f, 0f, -16f, 0f), key(0.4f, 0f, 16f, 0f), key(0.8f, 0f, -16f, 0f)))
			.addAnimation("anello_6", turn(true, key(0f, 0f, 16f, 0f), key(0.4f, 0f, -16f, 0f), key(0.8f, 0f, 16f, 0f)))
			.addAnimation("anello_7", turn(true, key(0f, 0f, -16f, 0f), key(0.4f, 0f, 16f, 0f), key(0.8f, 0f, -16f, 0f))).build();

	public static final AnimationDefinition GABBIANO_RIPOSO = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("testa", turn(true, key(0f, 0f, 0f, 0f), key(1.4f, 0f, -40f, 0f), key(2.6f, 6f, -34f, 0f), key(3.6f, 0f, 36f, 0f), key(5f, 0f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, 0f), key(1.25f, 1f, 0f, 0f), key(2.5f, 0f, 0f, 0f), key(3.75f, 1f, 0f, 0f), key(5f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GABBIANO_BECCA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("collo", turn(true, key(0f, 30f, 0f, 0f), key(0.4f, 52f, -10f, 0f), key(0.8f, 30f, 0f, 0f), key(1.2f, 52f, -10f, 0f), key(1.6f, 30f, 0f, 0f)))
			.addAnimation("testa", turn(true, key(0f, 20f, 0f, 0f), key(0.4f, 34f, 0f, 0f), key(0.8f, 20f, 0f, 0f), key(1.2f, 34f, 0f, 0f), key(1.6f, 20f, 0f, 0f)))
			.addAnimation("body", turn(false, key(0f, 12f, 0f, 0f))).build();
	public static final AnimationDefinition GABBIANO_AGITATO = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("right_ala", turn(true, key(0f, 0f, 0f, -20f), key(0.15f, 0f, 0f, -96f), key(0.3f, 0f, 0f, -20f), key(0.45f, 0f, 0f, -96f), key(0.6f, 0f, 0f, -20f)))
			.addAnimation("left_ala", turn(true, key(0f, 0f, 0f, 20f), key(0.15f, 0f, 0f, 96f), key(0.3f, 0f, 0f, 20f), key(0.45f, 0f, 0f, 96f), key(0.6f, 0f, 0f, 20f)))
			.addAnimation("body", turn(true, key(0f, -6f, 0f, -3f), key(0.15f, -2f, 0f, 3f), key(0.3f, -6f, 0f, -3f), key(0.45f, -2f, 0f, 3f), key(0.6f, -6f, 0f, -3f)))
			.addAnimation("testa", turn(true, key(0f, -20f, 10f, 0f), key(0.3f, -30f, -10f, 0f), key(0.6f, -20f, 10f, 0f))).build();
	public static final AnimationDefinition GABBIANO_ACCOVACCIATO = AnimationDefinition.Builder.withLength(5f).looping()
			.addAnimation("body", shift(new float[] {0f, 0f, -5.4f, 0f}))
			.addAnimation("right_zampa", size(new float[] {0f, 1f, 0.05f, 1f}))
			.addAnimation("left_zampa", size(new float[] {0f, 1f, 0.05f, 1f}))
			.addAnimation("testa", turn(true, key(0f, 0f, 20f, 0f), key(2.5f, 0f, -20f, 0f), key(5f, 0f, 20f, 0f))).build();
	public static final AnimationDefinition GABBIANO_PASSI = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("right_zampa", turn(true, key(0f, 30f, 0f, 0f), key(0.3f, -30f, 0f, 0f), key(0.6f, 30f, 0f, 0f)))
			.addAnimation("left_zampa", turn(true, key(0f, -30f, 0f, 0f), key(0.3f, 30f, 0f, 0f), key(0.6f, -30f, 0f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 0f, -4f), key(0.3f, 0f, 0f, 4f), key(0.6f, 0f, 0f, -4f))).build();

	public static final AnimationDefinition DRONE_RIPOSO = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("rotore_0", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, -360f, 0f), key(0.5f, 0f, -720f, 0f), key(0.75f, 0f, -1080f, 0f), key(1f, 0f, -1440f, 0f), key(1.25f, 0f, -1800f, 0f), key(1.5f, 0f, -2160f, 0f), key(1.75f, 0f, -2520f, 0f), key(2f, 0f, -2880f, 0f)))
			.addAnimation("rotore_1", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, 360f, 0f), key(0.5f, 0f, 720f, 0f), key(0.75f, 0f, 1080f, 0f), key(1f, 0f, 1440f, 0f), key(1.25f, 0f, 1800f, 0f), key(1.5f, 0f, 2160f, 0f), key(1.75f, 0f, 2520f, 0f), key(2f, 0f, 2880f, 0f)))
			.addAnimation("rotore_2", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, 360f, 0f), key(0.5f, 0f, 720f, 0f), key(0.75f, 0f, 1080f, 0f), key(1f, 0f, 1440f, 0f), key(1.25f, 0f, 1800f, 0f), key(1.5f, 0f, 2160f, 0f), key(1.75f, 0f, 2520f, 0f), key(2f, 0f, 2880f, 0f)))
			.addAnimation("rotore_3", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, -360f, 0f), key(0.5f, 0f, -720f, 0f), key(0.75f, 0f, -1080f, 0f), key(1f, 0f, -1440f, 0f), key(1.25f, 0f, -1800f, 0f), key(1.5f, 0f, -2160f, 0f), key(1.75f, 0f, -2520f, 0f), key(2f, 0f, -2880f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.6f, 0f}, new float[] {1f, 0f, 0.6f, 0f}, new float[] {2f, 0f, -0.6f, 0f}))
			.addAnimation("body", turn(true, key(0f, -1f, 0f, -1.5f), key(0.5f, 1f, 0f, 1.5f), key(1f, -1f, 0f, -1.5f), key(1.5f, 1f, 0f, 1.5f), key(2f, -1f, 0f, -1.5f))).build();
	public static final AnimationDefinition DRONE_GUARDA = AnimationDefinition.Builder.withLength(3f).looping()
			.addAnimation("rotore_0", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, -360f, 0f), key(0.5f, 0f, -720f, 0f), key(0.75f, 0f, -1080f, 0f), key(1f, 0f, -1440f, 0f), key(1.25f, 0f, -1800f, 0f), key(1.5f, 0f, -2160f, 0f), key(1.75f, 0f, -2520f, 0f), key(2f, 0f, -2880f, 0f), key(2.25f, 0f, -3240f, 0f), key(2.5f, 0f, -3600f, 0f), key(2.75f, 0f, -3960f, 0f), key(3f, 0f, -4320f, 0f)))
			.addAnimation("rotore_1", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, 360f, 0f), key(0.5f, 0f, 720f, 0f), key(0.75f, 0f, 1080f, 0f), key(1f, 0f, 1440f, 0f), key(1.25f, 0f, 1800f, 0f), key(1.5f, 0f, 2160f, 0f), key(1.75f, 0f, 2520f, 0f), key(2f, 0f, 2880f, 0f), key(2.25f, 0f, 3240f, 0f), key(2.5f, 0f, 3600f, 0f), key(2.75f, 0f, 3960f, 0f), key(3f, 0f, 4320f, 0f)))
			.addAnimation("rotore_2", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, 360f, 0f), key(0.5f, 0f, 720f, 0f), key(0.75f, 0f, 1080f, 0f), key(1f, 0f, 1440f, 0f), key(1.25f, 0f, 1800f, 0f), key(1.5f, 0f, 2160f, 0f), key(1.75f, 0f, 2520f, 0f), key(2f, 0f, 2880f, 0f), key(2.25f, 0f, 3240f, 0f), key(2.5f, 0f, 3600f, 0f), key(2.75f, 0f, 3960f, 0f), key(3f, 0f, 4320f, 0f)))
			.addAnimation("rotore_3", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, -360f, 0f), key(0.5f, 0f, -720f, 0f), key(0.75f, 0f, -1080f, 0f), key(1f, 0f, -1440f, 0f), key(1.25f, 0f, -1800f, 0f), key(1.5f, 0f, -2160f, 0f), key(1.75f, 0f, -2520f, 0f), key(2f, 0f, -2880f, 0f), key(2.25f, 0f, -3240f, 0f), key(2.5f, 0f, -3600f, 0f), key(2.75f, 0f, -3960f, 0f), key(3f, 0f, -4320f, 0f)))
			.addAnimation("camera", turn(true, key(0f, -50f, 34f, 0f), key(1.5f, -50f, -34f, 0f), key(3f, -50f, 34f, 0f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.5f, 0f}, new float[] {1.5f, 0f, 0.5f, 0f}, new float[] {3f, 0f, -0.5f, 0f})).build();
	public static final AnimationDefinition DRONE_SEGNALA = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("rotore_0", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, -360f, 0f), key(0.5f, 0f, -720f, 0f), key(0.75f, 0f, -1080f, 0f), key(1f, 0f, -1440f, 0f)))
			.addAnimation("rotore_1", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, 360f, 0f), key(0.5f, 0f, 720f, 0f), key(0.75f, 0f, 1080f, 0f), key(1f, 0f, 1440f, 0f)))
			.addAnimation("rotore_2", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, 360f, 0f), key(0.5f, 0f, 720f, 0f), key(0.75f, 0f, 1080f, 0f), key(1f, 0f, 1440f, 0f)))
			.addAnimation("rotore_3", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, -360f, 0f), key(0.5f, 0f, -720f, 0f), key(0.75f, 0f, -1080f, 0f), key(1f, 0f, -1440f, 0f)))
			.addAnimation("body", turn(true, key(0f, 0f, 14f, 0f), key(0.25f, 0f, -14f, 0f), key(0.5f, 0f, 14f, 0f), key(0.75f, 0f, -14f, 0f), key(1f, 0f, 14f, 0f)))
			.addAnimation("camera", turn(false, key(0f, -60f, 0f, 0f))).build();
	public static final AnimationDefinition DRONE_FERMO = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("camera", turn(false, key(0f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition DRONE_PASSI = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("body", turn(false, key(0f, 14f, 0f, 0f))).build();

	public static final AnimationDefinition FENICOTTERO_RIPOSO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("body", turn(true, key(0f, -1.5f, 0f, -3f), key(1f, 1.5f, 0f, 3f), key(2f, -1.5f, 0f, -3f), key(3f, 1.5f, 0f, 3f), key(4f, -1.5f, 0f, -3f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.6f, 0f}, new float[] {0.5f, 0f, 0.6f, 0f}, new float[] {1f, 0f, -0.6f, 0f}, new float[] {1.5f, 0f, 0.6f, 0f}, new float[] {2f, 0f, -0.6f, 0f}, new float[] {2.5f, 0f, 0.6f, 0f}, new float[] {3f, 0f, -0.6f, 0f}, new float[] {3.5f, 0f, 0.6f, 0f}, new float[] {4f, 0f, -0.6f, 0f})).build();
	public static final AnimationDefinition FENICOTTERO_AGITA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("body", turn(true, key(0f, -3f, 0f, -6f), key(0.4f, 3f, 0f, 6f), key(0.8f, -3f, 0f, -6f), key(1.2f, 3f, 0f, 6f), key(1.6f, -3f, 0f, -6f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.96f, 0f}, new float[] {0.4f, 0f, 0.96f, 0f}, new float[] {0.8f, 0f, -0.96f, 0f}, new float[] {1.2f, 0f, 0.96f, 0f}, new float[] {1.6f, 0f, -0.96f, 0f})).build();
	public static final AnimationDefinition FENICOTTERO_SCIA = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("body", turn(false, key(0f, 3f, 0f, 0f))).build();

	public static final AnimationDefinition MATERASSINO_RIPOSO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("body", turn(true, key(0f, -2f, 0f, -4f), key(1f, 2f, 0f, 4f), key(2f, -2f, 0f, -4f), key(3f, 2f, 0f, 4f), key(4f, -2f, 0f, -4f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.5f, 0f}, new float[] {0.5f, 0f, 0.5f, 0f}, new float[] {1f, 0f, -0.5f, 0f}, new float[] {1.5f, 0f, 0.5f, 0f}, new float[] {2f, 0f, -0.5f, 0f}, new float[] {2.5f, 0f, 0.5f, 0f}, new float[] {3f, 0f, -0.5f, 0f}, new float[] {3.5f, 0f, 0.5f, 0f}, new float[] {4f, 0f, -0.5f, 0f})).build();
	public static final AnimationDefinition MATERASSINO_AGITA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("body", turn(true, key(0f, -4f, 0f, -8f), key(0.4f, 4f, 0f, 8f), key(0.8f, -4f, 0f, -8f), key(1.2f, 4f, 0f, 8f), key(1.6f, -4f, 0f, -8f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.8f, 0f}, new float[] {0.4f, 0f, 0.8f, 0f}, new float[] {0.8f, 0f, -0.8f, 0f}, new float[] {1.2f, 0f, 0.8f, 0f}, new float[] {1.6f, 0f, -0.8f, 0f})).build();
	public static final AnimationDefinition MATERASSINO_SCIA = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("body", turn(false, key(0f, 3f, 0f, 0f))).build();

	public static final AnimationDefinition CANOA_RIPOSO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("body", turn(true, key(0f, -2.5f, 0f, -5f), key(1f, 2.5f, 0f, 5f), key(2f, -2.5f, 0f, -5f), key(3f, 2.5f, 0f, 5f), key(4f, -2.5f, 0f, -5f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.5f, 0f}, new float[] {0.5f, 0f, 0.5f, 0f}, new float[] {1f, 0f, -0.5f, 0f}, new float[] {1.5f, 0f, 0.5f, 0f}, new float[] {2f, 0f, -0.5f, 0f}, new float[] {2.5f, 0f, 0.5f, 0f}, new float[] {3f, 0f, -0.5f, 0f}, new float[] {3.5f, 0f, 0.5f, 0f}, new float[] {4f, 0f, -0.5f, 0f})).build();
	public static final AnimationDefinition CANOA_AGITA = AnimationDefinition.Builder.withLength(1.6f).looping()
			.addAnimation("body", turn(true, key(0f, -5f, 0f, -10f), key(0.4f, 5f, 0f, 10f), key(0.8f, -5f, 0f, -10f), key(1.2f, 5f, 0f, 10f), key(1.6f, -5f, 0f, -10f)))
			.addAnimation("body", shift(new float[] {0f, 0f, -0.8f, 0f}, new float[] {0.4f, 0f, 0.8f, 0f}, new float[] {0.8f, 0f, -0.8f, 0f}, new float[] {1.2f, 0f, 0.8f, 0f}, new float[] {1.6f, 0f, -0.8f, 0f})).build();
	public static final AnimationDefinition CANOA_SCIA = AnimationDefinition.Builder.withLength(0.6f).looping()
			.addAnimation("body", turn(false, key(0f, 3f, 0f, 0f))).build();
}
