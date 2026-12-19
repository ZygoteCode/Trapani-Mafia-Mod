package it.trapanimafia.world.client.funivia;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The geometry of the cableway, as the Blockbench MCP exports it from art/blockbench/funivia. Written by tools/gen_funivia.py: do not change it by hand.
 */
public final class FuniviaMesh {
	private FuniviaMesh() {
	}

	public static LayerDefinition cabina() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("cassa", CubeListBuilder.create().texOffs(0, 0).addBox(-15f, -36f, -14f, 30f, 36f, 1f)
				.texOffs(0, 0).addBox(-15f, -36f, 13f, 30f, 36f, 1f)
				.texOffs(0, 37).addBox(-15f, -36f, -13f, 1f, 36f, 5f)
				.texOffs(0, 37).addBox(-15f, -36f, 8f, 1f, 36f, 5f)
				.texOffs(0, 37).addBox(14f, -36f, -13f, 1f, 36f, 5f)
				.texOffs(0, 37).addBox(14f, -36f, 8f, 1f, 36f, 5f)
				.texOffs(62, 0).addBox(-15f, 0f, -14f, 30f, 1f, 28f)
				.texOffs(12, 37).addBox(-15f, -38f, -14f, 30f, 2f, 28f)
				.texOffs(0, 78).addBox(-11f, -40f, -10f, 22f, 2f, 20f)
				.texOffs(0, 100).addBox(-13f, 1f, -12f, 26f, 3f, 24f)
				.texOffs(0, 169).addBox(-14f, -8f, -13f, 28f, 2f, 6f)
				.texOffs(0, 177).addBox(-14f, -17f, -13f, 28f, 9f, 1f)
				.texOffs(68, 169).addBox(-13f, -6f, -11f, 26f, 6f, 1f)
				.texOffs(0, 169).addBox(-14f, -8f, 7f, 28f, 2f, 6f)
				.texOffs(0, 177).addBox(-14f, -17f, 12f, 28f, 9f, 1f)
				.texOffs(68, 169).addBox(-13f, -6f, 9f, 26f, 6f, 1f)
				.texOffs(0, 187).addBox(-6f, -36f, -2f, 12f, 1f, 4f), PartPose.offset(0f, 0f, 0f));
		body.addOrReplaceChild("porta_destra_a", CubeListBuilder.create().texOffs(0, 127).addBox(-1f, -34f, 0f, 1f, 34f, 8f), PartPose.offset(-14f, 0f, -8f));
		body.addOrReplaceChild("porta_destra_b", CubeListBuilder.create().texOffs(0, 127).addBox(-1f, -34f, 0f, 1f, 34f, 8f), PartPose.offset(-14f, 0f, 0f));
		body.addOrReplaceChild("porta_sinistra_a", CubeListBuilder.create().texOffs(0, 127).addBox(-1f, -34f, 0f, 1f, 34f, 8f), PartPose.offset(15f, 0f, -8f));
		body.addOrReplaceChild("porta_sinistra_b", CubeListBuilder.create().texOffs(0, 127).addBox(-1f, -34f, 0f, 1f, 34f, 8f), PartPose.offset(15f, 0f, 0f));
		body.addOrReplaceChild("braccio", CubeListBuilder.create().texOffs(58, 177).addBox(-3f, -3f, -3f, 6f, 3f, 6f)
				.texOffs(178, 0).addBox(-1.5f, -28f, -1.5f, 3f, 25f, 3f)
				.texOffs(84, 78).addBox(-3.5f, -33f, -7f, 7f, 5f, 14f)
				.texOffs(0, 192).addBox(-2f, -37f, -4f, 4f, 4f, 8f)
				.texOffs(32, 187).addBox(-4.5f, -38f, -7f, 9f, 2f, 2f)
				.texOffs(32, 187).addBox(-4.5f, -38f, 3f, 9f, 2f, 2f), PartPose.offset(0f, -40f, 0f));
		body.addOrReplaceChild("p0", CubeListBuilder.create().texOffs(24, 192).addBox(-2.5f, -8f, -1.5f, 5f, 8f, 3f)
				.texOffs(122, 169).addBox(-2f, -12f, -2f, 4f, 4f, 4f)
				.texOffs(138, 169).addBox(-2.5f, 0f, 1.5f, 5f, 2f, 4f), PartPose.offset(10f, -8f, -8.5f));
		body.addOrReplaceChild("p1", CubeListBuilder.create().texOffs(40, 192).addBox(-2.5f, -8f, -1.5f, 5f, 8f, 3f)
				.texOffs(156, 169).addBox(-2f, -12f, -2f, 4f, 4f, 4f)
				.texOffs(172, 169).addBox(-2.5f, 0f, -5.5f, 5f, 2f, 4f), PartPose.offset(10f, -8f, 8.5f));
		body.addOrReplaceChild("p2", CubeListBuilder.create().texOffs(56, 192).addBox(-2.5f, -8f, -1.5f, 5f, 8f, 3f)
				.texOffs(190, 169).addBox(-2f, -12f, -2f, 4f, 4f, 4f)
				.texOffs(206, 169).addBox(-2.5f, 0f, 1.5f, 5f, 2f, 4f), PartPose.offset(0f, -8f, -8.5f));
		body.addOrReplaceChild("p3", CubeListBuilder.create().texOffs(72, 192).addBox(-2.5f, -8f, -1.5f, 5f, 8f, 3f)
				.texOffs(224, 169).addBox(-2f, -12f, -2f, 4f, 4f, 4f)
				.texOffs(0, 204).addBox(-2.5f, 0f, -5.5f, 5f, 2f, 4f), PartPose.offset(0f, -8f, 8.5f));
		body.addOrReplaceChild("p4", CubeListBuilder.create().texOffs(88, 192).addBox(-2.5f, -8f, -1.5f, 5f, 8f, 3f)
				.texOffs(240, 169).addBox(-2f, -12f, -2f, 4f, 4f, 4f)
				.texOffs(18, 204).addBox(-2.5f, 0f, 1.5f, 5f, 2f, 4f), PartPose.offset(-10f, -8f, -8.5f));
		body.addOrReplaceChild("p5", CubeListBuilder.create().texOffs(104, 192).addBox(-2.5f, -8f, -1.5f, 5f, 8f, 3f)
				.texOffs(82, 177).addBox(-2f, -12f, -2f, 4f, 4f, 4f)
				.texOffs(36, 204).addBox(-2.5f, 0f, -5.5f, 5f, 2f, 4f), PartPose.offset(-10f, -8f, 8.5f));
		return LayerDefinition.create(mesh, 256, 256);
	}

	public static LayerDefinition testata() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-7f, 28f, -7f, 14f, 18f, 14f)
				.texOffs(0, 32).addBox(-49.4f, 24f, -5f, 99f, 6f, 10f)
				.texOffs(0, 48).addBox(-49.4f, 31f, -12f, 99f, 1f, 24f)
				.texOffs(0, 73).addBox(-49.4f, 25f, -12f, 99f, 1f, 1f)
				.texOffs(0, 75).addBox(48.6f, 26f, -12f, 1f, 5f, 1f)
				.texOffs(0, 75).addBox(24.05f, 26f, -12f, 1f, 5f, 1f)
				.texOffs(0, 75).addBox(-0.5f, 26f, -12f, 1f, 5f, 1f)
				.texOffs(0, 75).addBox(-25.05f, 26f, -12f, 1f, 5f, 1f)
				.texOffs(0, 75).addBox(-49.6f, 26f, -12f, 1f, 5f, 1f)
				.texOffs(0, 73).addBox(-49.4f, 25f, 11f, 99f, 1f, 1f)
				.texOffs(0, 75).addBox(48.6f, 26f, 11f, 1f, 5f, 1f)
				.texOffs(0, 75).addBox(24.05f, 26f, 11f, 1f, 5f, 1f)
				.texOffs(0, 75).addBox(-0.5f, 26f, 11f, 1f, 5f, 1f)
				.texOffs(0, 75).addBox(-25.05f, 26f, 11f, 1f, 5f, 1f)
				.texOffs(0, 75).addBox(-49.6f, 26f, 11f, 1f, 5f, 1f)
				.texOffs(0, 81).addBox(-43.6f, 10f, -2f, 4f, 14f, 4f)
				.texOffs(0, 99).addBox(-44.1f, 6f, -40f, 5f, 4f, 80f)
				.texOffs(218, 32).addBox(-43.1f, 0f, -38f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(-43.1f, 0f, -28f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(-43.1f, 0f, -18f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(-43.1f, 0f, -8f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(-43.1f, 0f, 2f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(-43.1f, 0f, 12f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(-43.1f, 0f, 22f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(-43.1f, 0f, 32f, 3f, 6f, 6f)
				.texOffs(0, 81).addBox(39.6f, 10f, -2f, 4f, 14f, 4f)
				.texOffs(0, 99).addBox(39.1f, 6f, -40f, 5f, 4f, 80f)
				.texOffs(218, 32).addBox(40.1f, 0f, -38f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(40.1f, 0f, -28f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(40.1f, 0f, -18f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(40.1f, 0f, -8f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(40.1f, 0f, 2f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(40.1f, 0f, 12f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(40.1f, 0f, 22f, 3f, 6f, 6f)
				.texOffs(218, 32).addBox(40.1f, 0f, 32f, 3f, 6f, 6f), PartPose.offset(0f, 24f, 0f));
		return LayerDefinition.create(mesh, 256, 256);
	}

	public static LayerDefinition fusto() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-7f, -16f, -7f, 14f, 16f, 14f), PartPose.offset(0f, 24f, 0f));
		return LayerDefinition.create(mesh, 64, 32);
	}

	public static LayerDefinition ruota() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(72, 27).addBox(-3f, -36f, -3f, 6f, 30f, 6f), PartPose.offset(0f, 24f, 0f));
		PartDefinition ruota = body.addOrReplaceChild("ruota", CubeListBuilder.create().texOffs(0, 0).addBox(-6f, -6f, -6f, 12f, 8f, 12f), PartPose.offset(0f, 0f, 0f));
		ruota.addOrReplaceChild("cerchio_0", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offset(0f, 0f, 0f));
		ruota.addOrReplaceChild("cerchio_1", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.2618f, 0f));
		ruota.addOrReplaceChild("cerchio_2", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.5236f, 0f));
		ruota.addOrReplaceChild("cerchio_3", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.7854f, 0f));
		ruota.addOrReplaceChild("cerchio_4", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -1.0472f, 0f));
		ruota.addOrReplaceChild("cerchio_5", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -1.309f, 0f));
		ruota.addOrReplaceChild("cerchio_6", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -1.5708f, 0f));
		ruota.addOrReplaceChild("cerchio_7", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -1.8326f, 0f));
		ruota.addOrReplaceChild("cerchio_8", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -2.0944f, 0f));
		ruota.addOrReplaceChild("cerchio_9", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -2.3562f, 0f));
		ruota.addOrReplaceChild("cerchio_10", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -2.618f, 0f));
		ruota.addOrReplaceChild("cerchio_11", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -2.8798f, 0f));
		ruota.addOrReplaceChild("cerchio_12", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -3.1416f, 0f));
		ruota.addOrReplaceChild("cerchio_13", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -3.4034f, 0f));
		ruota.addOrReplaceChild("cerchio_14", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -3.6652f, 0f));
		ruota.addOrReplaceChild("cerchio_15", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -3.927f, 0f));
		ruota.addOrReplaceChild("cerchio_16", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -4.1888f, 0f));
		ruota.addOrReplaceChild("cerchio_17", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -4.4506f, 0f));
		ruota.addOrReplaceChild("cerchio_18", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -4.7124f, 0f));
		ruota.addOrReplaceChild("cerchio_19", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -4.9742f, 0f));
		ruota.addOrReplaceChild("cerchio_20", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -5.236f, 0f));
		ruota.addOrReplaceChild("cerchio_21", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -5.4978f, 0f));
		ruota.addOrReplaceChild("cerchio_22", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -5.7596f, 0f));
		ruota.addOrReplaceChild("cerchio_23", CubeListBuilder.create().texOffs(0, 20).addBox(-6f, -2f, 39.6f, 12f, 4f, 3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -6.0214f, 0f));
		ruota.addOrReplaceChild("raggio_0", CubeListBuilder.create().texOffs(0, 27).addBox(-1f, -1f, 6f, 2f, 2f, 34f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.1309f, 0f));
		ruota.addOrReplaceChild("raggio_1", CubeListBuilder.create().texOffs(0, 27).addBox(-1f, -1f, 6f, 2f, 2f, 34f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.9163f, 0f));
		ruota.addOrReplaceChild("raggio_2", CubeListBuilder.create().texOffs(0, 27).addBox(-1f, -1f, 6f, 2f, 2f, 34f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -1.7017f, 0f));
		ruota.addOrReplaceChild("raggio_3", CubeListBuilder.create().texOffs(0, 27).addBox(-1f, -1f, 6f, 2f, 2f, 34f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -2.4871f, 0f));
		ruota.addOrReplaceChild("raggio_4", CubeListBuilder.create().texOffs(0, 27).addBox(-1f, -1f, 6f, 2f, 2f, 34f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -3.2725f, 0f));
		ruota.addOrReplaceChild("raggio_5", CubeListBuilder.create().texOffs(0, 27).addBox(-1f, -1f, 6f, 2f, 2f, 34f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -4.0579f, 0f));
		ruota.addOrReplaceChild("raggio_6", CubeListBuilder.create().texOffs(0, 27).addBox(-1f, -1f, 6f, 2f, 2f, 34f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -4.8433f, 0f));
		ruota.addOrReplaceChild("raggio_7", CubeListBuilder.create().texOffs(0, 27).addBox(-1f, -1f, 6f, 2f, 2f, 34f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -5.6287f, 0f));
		return LayerDefinition.create(mesh, 256, 256);
	}

	public static LayerDefinition binari() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-42.6f, -13f, -208f, 2f, 3f, 52f)
				.texOffs(0, 55).addBox(-45.6f, -17f, -208f, 8f, 4f, 52f)
				.texOffs(0, 0).addBox(-42.6f, -13f, -156f, 2f, 3f, 52f)
				.texOffs(0, 55).addBox(-45.6f, -17f, -156f, 8f, 4f, 52f)
				.texOffs(0, 0).addBox(-42.6f, -13f, -104f, 2f, 3f, 52f)
				.texOffs(0, 55).addBox(-45.6f, -17f, -104f, 8f, 4f, 52f)
				.texOffs(0, 0).addBox(-42.6f, -13f, -52f, 2f, 3f, 52f)
				.texOffs(0, 55).addBox(-45.6f, -17f, -52f, 8f, 4f, 52f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -200f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -184f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -168f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -152f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -136f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -120f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -104f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -88f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -72f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -56f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -40f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(-38.6f, -11f, -24f, 3f, 5f, 5f)
				.texOffs(0, 0).addBox(40.6f, -13f, -208f, 2f, 3f, 52f)
				.texOffs(0, 55).addBox(37.6f, -17f, -208f, 8f, 4f, 52f)
				.texOffs(0, 0).addBox(40.6f, -13f, -156f, 2f, 3f, 52f)
				.texOffs(0, 55).addBox(37.6f, -17f, -156f, 8f, 4f, 52f)
				.texOffs(0, 0).addBox(40.6f, -13f, -104f, 2f, 3f, 52f)
				.texOffs(0, 55).addBox(37.6f, -17f, -104f, 8f, 4f, 52f)
				.texOffs(0, 0).addBox(40.6f, -13f, -52f, 2f, 3f, 52f)
				.texOffs(0, 55).addBox(37.6f, -17f, -52f, 8f, 4f, 52f)
				.texOffs(0, 111).addBox(44.6f, -11f, -200f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -184f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -168f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -152f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -136f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -120f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -104f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -88f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -72f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -56f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -40f, 3f, 5f, 5f)
				.texOffs(0, 111).addBox(44.6f, -11f, -24f, 3f, 5f, 5f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("curva_0", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 1.4399f, 0f));
		body.addOrReplaceChild("curva_1", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 1.1781f, 0f));
		body.addOrReplaceChild("curva_2", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0.9163f, 0f));
		body.addOrReplaceChild("curva_3", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0.6545f, 0f));
		body.addOrReplaceChild("curva_4", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0.3927f, 0f));
		body.addOrReplaceChild("curva_5", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0.1309f, 0f));
		body.addOrReplaceChild("curva_6", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.1309f, 0f));
		body.addOrReplaceChild("curva_7", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.3927f, 0f));
		body.addOrReplaceChild("curva_8", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.6545f, 0f));
		body.addOrReplaceChild("curva_9", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.9163f, 0f));
		body.addOrReplaceChild("curva_10", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -1.1781f, 0f));
		body.addOrReplaceChild("curva_11", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5f, -13f, 40.6f, 11f, 3f, 2f)
				.texOffs(0, 126).addBox(-5.5f, -17f, 37.6f, 11f, 4f, 8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -1.4399f, 0f));
		return LayerDefinition.create(mesh, 256, 256);
	}
}
