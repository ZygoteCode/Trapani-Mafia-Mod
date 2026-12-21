package it.trapanimafia.civic.client;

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
 * The mini excavator and the roller of the road works as the Blockbench MCP exports them from art/blockbench/lavori, sixteen pixels to the metre, with the clips of
 * their work. Written by tools/gen_mezzi_lavori.py: change them there.
 */
public final class MezziLavoriModels {
	private MezziLavoriModels() {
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

	public static LayerDefinition escavatore() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition escavatore = root.addOrReplaceChild("escavatore", CubeListBuilder.create().texOffs(0, 0).addBox(7f, -8f, -17f, 5f, 8f, 34f)
				.texOffs(0, 0).addBox(-12f, -8f, -17f, 5f, 8f, 34f)
				.texOffs(0, 42).addBox(-7f, -8f, -9f, 14f, 5f, 18f)
				.texOffs(0, 65).addBox(-12f, -8f, -23f, 24f, 7f, 2f)
				.texOffs(0, 74).addBox(5f, -5f, -21f, 2f, 2f, 13f)
				.texOffs(30, 74).addBox(-7f, -5f, -21f, 2f, 2f, 13f), PartPose.offset(0f, 24f, 0f));
		PartDefinition torretta = escavatore.addOrReplaceChild("torretta", CubeListBuilder.create().texOffs(60, 74).addBox(-5f, 0f, -5f, 10f, 1f, 10f)
				.texOffs(78, 0).addBox(-11f, -3f, -12f, 22f, 3f, 26f)
				.texOffs(64, 42).addBox(-11f, -13f, 4f, 22f, 10f, 9f)
				.texOffs(100, 74).addBox(-10f, -10f, 14f, 20f, 9f, 2f)
				.texOffs(52, 65).addBox(-9f, -18f, 7f, 2f, 5f, 2f)
				.texOffs(60, 65).addBox(1f, -6f, 0f, 8f, 3f, 4f)
				.texOffs(174, 0).addBox(-1f, -28f, -11f, 12f, 25f, 15f)
				.texOffs(248, 74).addBox(8f, -12f, -9f, 1f, 9f, 1f), PartPose.offset(0f, -9f, 0f));
		PartDefinition operatore = torretta.addOrReplaceChild("operatore", CubeListBuilder.create().texOffs(144, 74).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(126, 42).addBox(-4f, -17f, -4f, 8f, 8f, 8f)
				.texOffs(168, 74).addBox(-4f, -18f, -4f, 8f, 4f, 8f, new CubeDeformation(0.45f))
				.texOffs(0, 89).addBox(-4f, -15f, -7f, 8f, 1f, 3f), PartPose.offset(5f, -6f, 0f));
		operatore.addOrReplaceChild("operatore_braccio_destro", CubeListBuilder.create().texOffs(200, 74).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.733f, 0f, 0.1222f));
		operatore.addOrReplaceChild("operatore_braccio_sinistro", CubeListBuilder.create().texOffs(212, 74).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.733f, 0f, -0.1222f));
		operatore.addOrReplaceChild("operatore_coscia_destra", CubeListBuilder.create().texOffs(224, 74).addBox(-1.5f, 0f, -1.5f, 3f, 7f, 3f), PartPose.offsetAndRotation(-2f, -1f, 0f, 0.1095f, 0f, 0f));
		operatore.addOrReplaceChild("operatore_stinco_destra", CubeListBuilder.create().texOffs(236, 74).addBox(-1.5f, 0f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(-2f, 5.9581f, 0.7648f, -1.9898f, 0f, 0f));
		operatore.addOrReplaceChild("operatore_coscia_sinistra", CubeListBuilder.create().texOffs(0, 93).addBox(-1.5f, 0f, -1.5f, 3f, 7f, 3f), PartPose.offsetAndRotation(2f, -1f, 0f, 0.1095f, 0f, 0f));
		operatore.addOrReplaceChild("operatore_stinco_sinistra", CubeListBuilder.create().texOffs(0, 103).addBox(-1.5f, 0f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(2f, 5.9581f, 0.7648f, -1.9898f, 0f, 0f));
		PartDefinition braccio = torretta.addOrReplaceChild("braccio", CubeListBuilder.create().texOffs(0, 114).addBox(-2f, -3f, -32f, 4f, 6f, 34f)
				.texOffs(158, 42).addBox(-1f, -5f, -24f, 2f, 2f, 18f), PartPose.offsetAndRotation(-5f, -5f, -10f, -0.5236f, 0f, 0f));
		PartDefinition avambraccio = braccio.addOrReplaceChild("avambraccio", CubeListBuilder.create().texOffs(228, 0).addBox(-2f, -3f, -2f, 4f, 28f, 4f)
				.texOffs(198, 42).addBox(-1f, 2f, -4f, 2f, 16f, 2f), PartPose.offsetAndRotation(0f, 0f, -31f, 0.2443f, 0f, 0f));
		avambraccio.addOrReplaceChild("benna", CubeListBuilder.create().texOffs(0, 154).addBox(-5f, -1f, -4f, 10f, 11f, 2f)
				.texOffs(12, 93).addBox(-5f, 8f, -2f, 10f, 2f, 8f)
				.texOffs(206, 42).addBox(4f, -1f, -2f, 1f, 9f, 7f)
				.texOffs(222, 42).addBox(-5f, -1f, -2f, 1f, 9f, 7f)
				.texOffs(22, 89).addBox(3f, 9f, 6f, 1f, 1f, 2f)
				.texOffs(28, 89).addBox(1f, 9f, 6f, 1f, 1f, 2f)
				.texOffs(34, 89).addBox(-2f, 9f, 6f, 1f, 1f, 2f)
				.texOffs(40, 89).addBox(-4f, 9f, 6f, 1f, 1f, 2f), PartPose.offsetAndRotation(0f, 24f, 0f, 0.3491f, 0f, 0f));
		return LayerDefinition.create(mesh, 256, 256);
	}
	public static final AnimationDefinition ESCAVATORE_SCAVA = AnimationDefinition.Builder.withLength(10f).looping()
			.addAnimation("torretta", turn(true, key(0f, 0f, 0f, 0f), key(4.6f, 0f, 0f, 0f), key(6f, 0f, 46f, 0f), key(7.6f, 0f, 46f, 0f), key(9f, 0f, 0f, 0f), key(10f, 0f, 0f, 0f)))
			.addAnimation("braccio", turn(true, key(0f, 0f, 0f, 0f), key(1.4f, 21f, 0f, 0f), key(3.2f, 17f, 0f, 0f), key(4.6f, -14f, 0f, 0f), key(7.6f, -14f, 0f, 0f), key(9f, -2f, 0f, 0f), key(10f, 0f, 0f, 0f)))
			.addAnimation("avambraccio", turn(true, key(0f, -24f, 0f, 0f), key(1.4f, -24f, 0f, 0f), key(3.2f, 14f, 0f, 0f), key(4.6f, 6f, 0f, 0f), key(6.2f, -12f, 0f, 0f), key(7.6f, -16f, 0f, 0f), key(9f, -24f, 0f, 0f), key(10f, -24f, 0f, 0f)))
			.addAnimation("benna", turn(true, key(0f, -10f, 0f, 0f), key(1.4f, -4f, 0f, 0f), key(3.2f, 58f, 0f, 0f), key(4.6f, 78f, 0f, 0f), key(6.2f, 78f, 0f, 0f), key(6.9f, -24f, 0f, 0f), key(7.6f, -24f, 0f, 0f), key(9f, -10f, 0f, 0f), key(10f, -10f, 0f, 0f))).build();
	public static LayerDefinition rullo() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition rullo = root.addOrReplaceChild("rullo", CubeListBuilder.create().texOffs(0, 23).addBox(11f, -17f, -16f, 1f, 10f, 4f)
				.texOffs(10, 23).addBox(-12f, -17f, -16f, 1f, 10f, 4f)
				.texOffs(20, 23).addBox(11f, -17f, 12f, 1f, 10f, 4f)
				.texOffs(30, 23).addBox(-12f, -17f, 12f, 1f, 10f, 4f)
				.texOffs(0, 37).addBox(-12f, -17f, -15f, 24f, 4f, 30f)
				.texOffs(54, 0).addBox(-10f, -26f, -20f, 20f, 9f, 12f)
				.texOffs(118, 0).addBox(-10f, -25f, 10f, 20f, 8f, 9f)
				.texOffs(176, 0).addBox(-11f, -18f, -8f, 22f, 1f, 18f)
				.texOffs(40, 23).addBox(-4f, -22f, 4f, 8f, 4f, 6f)
				.texOffs(0, 71).addBox(-4f, -30f, 9f, 8f, 8f, 1f)
				.texOffs(68, 23).addBox(-1f, -28f, -6f, 2f, 10f, 2f)
				.texOffs(18, 71).addBox(-3f, -29f, -7f, 6f, 1f, 5f)
				.texOffs(108, 37).addBox(9f, -44f, -8f, 2f, 26f, 2f)
				.texOffs(116, 37).addBox(-11f, -44f, -8f, 2f, 26f, 2f)
				.texOffs(124, 37).addBox(9f, -44f, 9f, 2f, 26f, 2f)
				.texOffs(132, 37).addBox(-11f, -44f, 9f, 2f, 26f, 2f)
				.texOffs(140, 37).addBox(-12f, -46f, -10f, 24f, 2f, 22f)
				.texOffs(40, 71).addBox(-2f, -49f, 6f, 4f, 3f, 4f), PartPose.offset(0f, 24f, 0f));
		PartDefinition tamburoAnteriore = rullo.addOrReplaceChild("tamburo_anteriore", CubeListBuilder.create(), PartPose.offset(0f, -8f, -14f));
		tamburoAnteriore.addOrReplaceChild("tamburo_anteriore_0", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -8f, -4f, 20f, 16f, 7f), PartPose.offset(0f, 0f, 0f));
		tamburoAnteriore.addOrReplaceChild("tamburo_anteriore_1", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -8f, -4f, 20f, 16f, 7f), PartPose.offsetAndRotation(0f, 0f, 0f, -0.7854f, 0f, 0f));
		tamburoAnteriore.addOrReplaceChild("tamburo_anteriore_2", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -8f, -4f, 20f, 16f, 7f), PartPose.offsetAndRotation(0f, 0f, 0f, -1.5708f, 0f, 0f));
		tamburoAnteriore.addOrReplaceChild("tamburo_anteriore_3", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -8f, -4f, 20f, 16f, 7f), PartPose.offsetAndRotation(0f, 0f, 0f, -2.3562f, 0f, 0f));
		PartDefinition tamburoPosteriore = rullo.addOrReplaceChild("tamburo_posteriore", CubeListBuilder.create(), PartPose.offset(0f, -8f, 14f));
		tamburoPosteriore.addOrReplaceChild("tamburo_posteriore_0", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -8f, -4f, 20f, 16f, 7f), PartPose.offset(0f, 0f, 0f));
		tamburoPosteriore.addOrReplaceChild("tamburo_posteriore_1", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -8f, -4f, 20f, 16f, 7f), PartPose.offsetAndRotation(0f, 0f, 0f, -0.7854f, 0f, 0f));
		tamburoPosteriore.addOrReplaceChild("tamburo_posteriore_2", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -8f, -4f, 20f, 16f, 7f), PartPose.offsetAndRotation(0f, 0f, 0f, -1.5708f, 0f, 0f));
		tamburoPosteriore.addOrReplaceChild("tamburo_posteriore_3", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -8f, -4f, 20f, 16f, 7f), PartPose.offsetAndRotation(0f, 0f, 0f, -2.3562f, 0f, 0f));
		PartDefinition operatore = rullo.addOrReplaceChild("operatore", CubeListBuilder.create().texOffs(76, 23).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(0, 80).addBox(-4f, -17f, -4f, 8f, 8f, 8f)
				.texOffs(100, 23).addBox(-4f, -18f, -4f, 8f, 4f, 8f, new CubeDeformation(0.45f))
				.texOffs(0, 96).addBox(-4f, -15f, -7f, 8f, 1f, 3f), PartPose.offset(0f, -22f, 5f));
		operatore.addOrReplaceChild("operatore_braccio_destro", CubeListBuilder.create().texOffs(132, 23).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.8727f, 0f, 0.1222f));
		operatore.addOrReplaceChild("operatore_braccio_sinistro", CubeListBuilder.create().texOffs(144, 23).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.8727f, 0f, -0.1222f));
		operatore.addOrReplaceChild("operatore_coscia_destra", CubeListBuilder.create().texOffs(156, 23).addBox(-1.5f, 0f, -1.5f, 3f, 7f, 3f), PartPose.offsetAndRotation(-2f, -1f, 0f, -0.036f, 0f, 0f));
		operatore.addOrReplaceChild("operatore_stinco_destra", CubeListBuilder.create().texOffs(168, 23).addBox(-1.5f, 0f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(-2f, 5.9955f, -0.252f, -1.9946f, 0f, 0f));
		operatore.addOrReplaceChild("operatore_coscia_sinistra", CubeListBuilder.create().texOffs(180, 23).addBox(-1.5f, 0f, -1.5f, 3f, 7f, 3f), PartPose.offsetAndRotation(2f, -1f, 0f, -0.036f, 0f, 0f));
		operatore.addOrReplaceChild("operatore_stinco_sinistra", CubeListBuilder.create().texOffs(192, 23).addBox(-1.5f, 0f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(2f, 5.9955f, -0.252f, -1.9946f, 0f, 0f));
		return LayerDefinition.create(mesh, 256, 256);
	}
	public static final AnimationDefinition RULLO_RULLA = AnimationDefinition.Builder.withLength(19f).looping()
			.addAnimation("rullo", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {8f, 0f, 0f, -64f}, new float[] {9.5f, 0f, 0f, -64f}, new float[] {17.5f, 0f, 0f, 0f}, new float[] {19f, 0f, 0f, 0f}))
			.addAnimation("tamburo_anteriore", turn(true, key(0f, 0f, 0f, 0f), key(8f, 458.366f, 0f, 0f), key(9.5f, 458.366f, 0f, 0f), key(17.5f, 0f, 0f, 0f), key(19f, 0f, 0f, 0f)))
			.addAnimation("tamburo_posteriore", turn(true, key(0f, 0f, 0f, 0f), key(8f, 458.366f, 0f, 0f), key(9.5f, 458.366f, 0f, 0f), key(17.5f, 0f, 0f, 0f), key(19f, 0f, 0f, 0f))).build();
}
