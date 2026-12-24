package it.trapanimafia.vehicles.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The vehicles as the Blockbench MCP exports them from art/blockbench/veicoli. Written by tools/gen_veicoli.py: change them there.
 */
public final class VeicoliMesh {
	private VeicoliMesh() {
	}

	public static LayerDefinition motorino() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(88, 0).addBox(-4f, -5f, -8f, 8f, 1f, 11f)
				.texOffs(0, 12).addBox(-1f, -6f, -7f, 2f, 1f, 9f)
				.texOffs(22, 12).addBox(-1.5f, -7f, -14f, 3f, 3f, 6f)
				.texOffs(0, 45).addBox(-3f, -11f, 2f, 6f, 6f, 11f)
				.texOffs(34, 45).addBox(-4.6f, -10f, 3f, 2f, 6f, 10f)
				.texOffs(34, 45).mirror().addBox(2.6f, -10f, 3f, 2f, 6f, 10f).mirror(false)
				.texOffs(58, 45).addBox(-3f, -13f, 1f, 6f, 2f, 12f)
				.texOffs(42, 40).addBox(-2f, -13f, 13f, 4f, 1f, 1f, new CubeDeformation(-0.15f))
				.texOffs(16, 42).addBox(-1.5f, -10f, 12.8f, 3f, 2f, 1f)
				.texOffs(24, 42).addBox(-2f, -7.4f, 13.4f, 4f, 3f, 0f)
				.texOffs(40, 12).addBox(-4f, -4f, 4f, 2f, 2f, 8f)
				.texOffs(46, 34).addBox(2f, -5f, 1.5f, 1f, 4f, 1f, new CubeDeformation(-0.2f)), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("front_wheel", CubeListBuilder.create().texOffs(0, 0).addBox(-1f, -3f, -3f, 2f, 6f, 6f)
				.texOffs(16, 0).addBox(-1f, -2f, -3f, 2f, 4f, 6f, new CubeDeformation(-0.03f))
				.texOffs(32, 0).addBox(-1f, -3f, -2f, 2f, 6f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(0f, -3f, -11f));
		body.addOrReplaceChild("rear_wheel", CubeListBuilder.create().texOffs(44, 0).addBox(-1f, -3f, -3f, 2f, 6f, 6f)
				.texOffs(60, 0).addBox(-1f, -2f, -3f, 2f, 4f, 6f, new CubeDeformation(-0.03f))
				.texOffs(76, 0).addBox(-1f, -3f, -2f, 2f, 6f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(0f, -3f, 10f));
		body.addOrReplaceChild("scudo", CubeListBuilder.create().texOffs(0, 22).addBox(-4f, -11f, -0.5f, 8f, 11f, 1f)
				.texOffs(18, 22).addBox(-1f, -11f, -1.2f, 2f, 10f, 1f)
				.texOffs(0, 34).addBox(-3f, -7f, 0.6f, 6f, 4f, 2f), PartPose.offsetAndRotation(0f, -5f, -8f, -0.1745f, 0f, 0f));
		body.addOrReplaceChild("sterzo", CubeListBuilder.create().texOffs(16, 34).addBox(-2f, -3.5f, -1.5f, 4f, 3f, 3f)
				.texOffs(30, 34).addBox(-1.5f, -3.6f, -2.2f, 3f, 3f, 1f, new CubeDeformation(0.1f))
				.texOffs(0, 40).addBox(-6f, -3f, -0.4f, 12f, 1f, 1f)
				.texOffs(38, 34).addBox(-4.5f, -6f, -0.4f, 1f, 3f, 1f, new CubeDeformation(-0.28f))
				.texOffs(0, 42).addBox(-6.5f, -7.6f, -0.4f, 3f, 2f, 1f, new CubeDeformation(-0.1f))
				.texOffs(26, 40).addBox(-6f, -2.6f, -1.3f, 3f, 1f, 1f, new CubeDeformation(-0.3f))
				.texOffs(42, 34).addBox(3.5f, -6f, -0.4f, 1f, 3f, 1f, new CubeDeformation(-0.28f))
				.texOffs(8, 42).addBox(3.5f, -7.6f, -0.4f, 3f, 2f, 1f, new CubeDeformation(-0.1f))
				.texOffs(34, 40).addBox(3f, -2.6f, -1.3f, 3f, 1f, 1f, new CubeDeformation(-0.3f)), PartPose.offsetAndRotation(0f, -15f, -9f, -0.1745f, 0f, 0f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(94, 45).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(0, 62).addBox(-4f, -17f, -4f, 8f, 8f, 8f)
				.texOffs(32, 62).addBox(-4f, -17f, -4f, 8f, 7f, 8f, new CubeDeformation(0.7f))
				.texOffs(32, 42).addBox(-4f, -15f, -6f, 8f, 1f, 2f), PartPose.offset(0f, -12f, 4f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(24, 22).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -1.1519f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_gamba_destro", CubeListBuilder.create().texOffs(36, 22).addBox(-1.5f, -1f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(-2f, -1f, 0f, -1.3614f, 0f, -0.1396f));
		driver.addOrReplaceChild("driver_stinco_destro", CubeListBuilder.create().texOffs(60, 12).addBox(-1.5f, 0f, -1.4f, 3f, 7f, 3f)
				.texOffs(50, 34).addBox(-1.5f, 7f, -3.4f, 3f, 1f, 5f), PartPose.offset(-2.6f, -1.6f, -7f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(48, 22).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -1.1519f, 0f, -0.1222f));
		driver.addOrReplaceChild("driver_gamba_sinistro", CubeListBuilder.create().texOffs(60, 22).addBox(-1.5f, -1f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(2f, -1f, 0f, -1.3614f, 0f, 0.1396f));
		driver.addOrReplaceChild("driver_stinco_sinistro", CubeListBuilder.create().texOffs(72, 12).addBox(-1.5f, 0f, -1.4f, 3f, 7f, 3f)
				.texOffs(66, 34).addBox(-1.5f, 7f, -3.4f, 3f, 1f, 5f), PartPose.offset(2.6f, -1.6f, -7f));
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static LayerDefinition utilitaria() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-14f, -13f, -25f, 28f, 8f, 50f)
				.texOffs(0, 73).addBox(-14f, -12f, -26f, 28f, 6f, 1f)
				.texOffs(58, 73).addBox(-14f, -12f, 25f, 28f, 6f, 1f)
				.texOffs(116, 73).addBox(-15f, -7f, -28f, 30f, 3f, 3f)
				.texOffs(0, 80).addBox(-5f, -6.6f, -28.1f, 10f, 2f, 0f)
				.texOffs(182, 73).addBox(-15f, -7f, 25f, 30f, 3f, 3f)
				.texOffs(20, 80).addBox(-5f, -9.4f, 26.1f, 10f, 2f, 0f)
				.texOffs(0, 82).addBox(-10f, -5f, 22f, 2f, 2f, 5f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("cofano", CubeListBuilder.create().texOffs(0, 58).addBox(-13f, -0.6f, -14f, 26f, 1f, 14f), PartPose.offsetAndRotation(0f, -13f, -11f, -0.0524f, 0f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 89).addBox(-2f, -4f, -4f, 4f, 8f, 8f)
				.texOffs(80, 58).addBox(-2f, -2f, -4f, 4f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(104, 58).addBox(-2f, -3f, -3f, 4f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(124, 58).addBox(-2f, -4f, -2f, 4f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(12.3f, -4f, -16.5f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(24, 89).addBox(-2f, -4f, -4f, 4f, 8f, 8f)
				.texOffs(140, 58).addBox(-2f, -2f, -4f, 4f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(164, 58).addBox(-2f, -3f, -3f, 4f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(184, 58).addBox(-2f, -4f, -2f, 4f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-12.3f, -4f, -16.5f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(48, 89).addBox(-2f, -4f, -4f, 4f, 8f, 8f)
				.texOffs(200, 58).addBox(-2f, -2f, -4f, 4f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(224, 58).addBox(-2f, -3f, -3f, 4f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(72, 89).addBox(-2f, -4f, -2f, 4f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(12.3f, -4f, 16.5f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(88, 89).addBox(-2f, -4f, -4f, 4f, 8f, 8f)
				.texOffs(112, 89).addBox(-2f, -2f, -4f, 4f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(136, 89).addBox(-2f, -3f, -3f, 4f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(156, 89).addBox(-2f, -4f, -2f, 4f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-12.3f, -4f, 16.5f));
		PartDefinition cabin = body.addOrReplaceChild("cabin", CubeListBuilder.create().texOffs(156, 0).addBox(-14f, -12f, -11f, 1f, 12f, 29f)
				.texOffs(156, 0).mirror().addBox(13f, -12f, -11f, 1f, 12f, 29f).mirror(false)
				.texOffs(0, 117).addBox(-13.4f, -12f, -11f, 1f, 12f, 29f)
				.texOffs(0, 117).mirror().addBox(12.4f, -12f, -11f, 1f, 12f, 29f).mirror(false)
				.texOffs(0, 171).addBox(-13f, -13f, -4.4f, 26f, 1f, 20f)
				.texOffs(84, 105).addBox(-10f, -20.6f, -4f, 1f, 8f, 1f, new CubeDeformation(-0.36f))
				.texOffs(0, 192).addBox(-17f, -3.6f, -9f, 3f, 3f, 1f)
				.texOffs(8, 192).addBox(14f, -3.6f, -9f, 3f, 3f, 1f)
				.texOffs(14, 82).addBox(-12.6f, -2.6f, -11f, 25f, 3f, 4f)
				.texOffs(88, 105).addBox(-10f, -7f, 3.4f, 8f, 8f, 2f)
				.texOffs(16, 192).addBox(-8f, -10.4f, 3.8f, 4f, 3f, 1f)
				.texOffs(108, 105).addBox(2f, -7f, 3.4f, 8f, 8f, 2f)
				.texOffs(26, 192).addBox(4f, -10.4f, 3.8f, 4f, 3f, 1f)
				.texOffs(128, 105).addBox(-11f, -6f, 13.6f, 22f, 7f, 2f), PartPose.offset(0f, -13f, 0f));
		cabin.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(172, 89).addBox(-13f, -14f, -0.5f, 26f, 14f, 1f)
				.texOffs(40, 80).addBox(0f, -1.8f, -0.8f, 9f, 1f, 0f)
				.texOffs(58, 80).addBox(-10f, -1.8f, -0.8f, 9f, 1f, 0f), PartPose.offsetAndRotation(0f, 0f, -11f, -0.5236f, 0f, 0f));
		cabin.addOrReplaceChild("lunotto", CubeListBuilder.create().texOffs(0, 158).addBox(-13f, -12f, -0.6f, 26f, 12f, 1f), PartPose.offsetAndRotation(0f, 0f, 18f, 0.2094f, 0f, 0f));
		cabin.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(72, 82).addBox(-3f, -3.2f, 0f, 6f, 6f, 0f), PartPose.offsetAndRotation(6f, -0.6f, -7f, 0.5236f, 0f, 0f));
		PartDefinition vetri = body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(60, 117).addBox(-13.4f, -12f, -11f, 0f, 12f, 29f)
				.texOffs(60, 117).mirror().addBox(13.4f, -12f, -11f, 0f, 12f, 29f).mirror(false), PartPose.offset(0f, -13f, 0f));
		vetri.addOrReplaceChild("vetro_davanti", CubeListBuilder.create().texOffs(0, 105).addBox(-11f, -13f, 0f, 22f, 12f, 0f), PartPose.offsetAndRotation(0f, 0f, -11f, -0.5236f, 0f, 0f));
		vetri.addOrReplaceChild("vetro_lunotto", CubeListBuilder.create().texOffs(44, 105).addBox(-10f, -10f, 0f, 20f, 8f, 0f), PartPose.offsetAndRotation(0f, 0f, 18f, 0.2094f, 0f, 0f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(226, 89).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(92, 171).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(6f, -8f, 0.6f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(244, 58).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -1.0123f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(176, 105).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -1.0123f, 0f, -0.1222f));
		body.addOrReplaceChild("taxi_sign", CubeListBuilder.create().texOffs(188, 105).addBox(-8.5f, -7.4f, 1f, 17f, 7f, 3f), PartPose.offset(0f, -26f, 0f));
		body.addOrReplaceChild("scuola", CubeListBuilder.create().texOffs(124, 171).addBox(-12.5f, -14f, 2.5f, 25f, 13f, 3f)
				.texOffs(36, 192).addBox(6f, -1f, 3f, 2f, 1f, 2f)
				.texOffs(44, 192).addBox(-8f, -1f, 3f, 2f, 1f, 2f)
				.texOffs(0, 196).addBox(-14.05f, 14f, -24f, 0f, 2f, 48f)
				.texOffs(0, 196).mirror().addBox(14.05f, 14f, -24f, 0f, 2f, 48f).mirror(false), PartPose.offset(0f, -26f, 0f));
		PartDefinition istruttore = body.addOrReplaceChild("istruttore", CubeListBuilder.create().texOffs(54, 158).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(180, 171).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(-6f, -8f, 0.6f));
		istruttore.addOrReplaceChild("istruttore_braccio_destro", CubeListBuilder.create().texOffs(228, 105).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.3142f, 0f, 0.1222f));
		istruttore.addOrReplaceChild("istruttore_braccio_sinistro", CubeListBuilder.create().texOffs(240, 105).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.3142f, 0f, -0.1222f));
		return LayerDefinition.create(mesh, 256, 256);
	}

	public static LayerDefinition motocarro() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -6f, -8f, 8f, 2f, 27f)
				.texOffs(0, 29).addBox(-9f, -7f, -3f, 4f, 4f, 6f)
				.texOffs(20, 29).addBox(6f, -4.5f, 13f, 2f, 2f, 8f)
				.texOffs(70, 0).addBox(-11f, -9f, -5f, 22f, 1f, 25f)
				.texOffs(0, 39).addBox(-11f, -15f, -5f, 1f, 6f, 25f)
				.texOffs(0, 39).mirror().addBox(10f, -15f, -5f, 1f, 6f, 25f).mirror(false)
				.texOffs(40, 29).addBox(-10f, -17f, -5f, 20f, 8f, 1f)
				.texOffs(82, 29).addBox(-10f, -15f, 19f, 20f, 6f, 1f)
				.texOffs(0, 70).addBox(-11.5f, -8f, 6f, 3f, 2f, 12f)
				.texOffs(0, 70).mirror().addBox(8.5f, -8f, 6f, 3f, 2f, 12f).mirror(false)
				.texOffs(0, 84).addBox(-10f, -7.5f, 19.4f, 3f, 2f, 1f)
				.texOffs(0, 84).mirror().addBox(7f, -7.5f, 19.4f, 3f, 2f, 1f).mirror(false)
				.texOffs(8, 84).addBox(-3f, -8f, 19.6f, 6f, 3f, 0f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("front_wheel", CubeListBuilder.create().texOffs(0, 87).addBox(-1.5f, -4f, -4f, 3f, 8f, 8f)
				.texOffs(30, 70).addBox(-1.5f, -2f, -4f, 3f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(52, 70).addBox(-1.5f, -3f, -3f, 3f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(70, 70).addBox(-1.5f, -4f, -2f, 3f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(0f, -4f, -17f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(22, 87).addBox(-1.5f, -4f, -4f, 3f, 8f, 8f)
				.texOffs(84, 70).addBox(-1.5f, -2f, -4f, 3f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(106, 70).addBox(-1.5f, -3f, -3f, 3f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(124, 70).addBox(-1.5f, -4f, -2f, 3f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(9.5f, -4f, 12f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(44, 87).addBox(-1.5f, -4f, -4f, 3f, 8f, 8f)
				.texOffs(138, 70).addBox(-1.5f, -2f, -4f, 3f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(160, 70).addBox(-1.5f, -3f, -3f, 3f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(178, 70).addBox(-1.5f, -4f, -2f, 3f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-9.5f, -4f, 12f));
		PartDefinition cabin = body.addOrReplaceChild("cabin", CubeListBuilder.create().texOffs(164, 0).addBox(-10f, -10f, -6f, 20f, 10f, 14f)
				.texOffs(192, 70).addBox(-8f, -9.5f, -9f, 16f, 9f, 3f)
				.texOffs(124, 29).addBox(-5f, -8f, -10f, 10f, 7f, 1f)
				.texOffs(0, 103).addBox(-8f, -8f, -10f, 3f, 3f, 1f, new CubeDeformation(0.12f))
				.texOffs(20, 84).addBox(-9f, -3.5f, -9.6f, 2f, 1f, 1f)
				.texOffs(0, 107).addBox(-13f, -16f, -6.5f, 2f, 4f, 1f)
				.texOffs(26, 84).addBox(-11f, -14f, -6.5f, 1f, 1f, 1f)
				.texOffs(8, 103).addBox(5f, -8f, -10f, 3f, 3f, 1f, new CubeDeformation(0.12f))
				.texOffs(30, 84).addBox(7f, -3.5f, -9.6f, 2f, 1f, 1f)
				.texOffs(6, 107).addBox(11f, -16f, -6.5f, 2f, 4f, 1f)
				.texOffs(36, 84).addBox(10f, -14f, -6.5f, 1f, 1f, 1f)
				.texOffs(66, 87).addBox(-3f, -4f, -9.5f, 6f, 4f, 10f)
				.texOffs(52, 39).addBox(-10f, -21f, -6f, 1f, 11f, 14f)
				.texOffs(52, 39).mirror().addBox(9f, -21f, -6f, 1f, 11f, 14f).mirror(false)
				.texOffs(140, 87).addBox(-9f, -21f, 7f, 18f, 11f, 1f)
				.texOffs(178, 87).addBox(-10f, -22f, -5.5f, 20f, 1f, 14f)
				.texOffs(0, 118).addBox(-9f, -23f, -4.5f, 18f, 1f, 12f)
				.texOffs(16, 103).addBox(-9f, -11f, -6f, 18f, 2f, 2f)
				.texOffs(20, 112).addBox(-0.5f, -13f, -3.6f, 1f, 5f, 1f)
				.texOffs(58, 84).addBox(-6f, -13.6f, -3.4f, 12f, 1f, 1f)
				.texOffs(178, 29).addBox(-8f, -15.2f, 4.8f, 16f, 6f, 1f), PartPose.offset(0f, -4f, -14f));
		cabin.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(98, 87).addBox(-10f, -11f, -0.5f, 20f, 11f, 1f)
				.texOffs(40, 84).addBox(-3f, -2f, -0.9f, 9f, 1f, 0f), PartPose.offsetAndRotation(0f, -10f, -6f, -0.1222f, 0f, 0f));
		PartDefinition vetri = body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(82, 39).addBox(-9.5f, -21f, -6f, 0f, 11f, 14f)
				.texOffs(82, 39).mirror().addBox(9.5f, -21f, -6f, 0f, 11f, 14f).mirror(false)
				.texOffs(0, 112).addBox(-5f, -19f, 7.5f, 10f, 6f, 0f), PartPose.offset(0f, -4f, -14f));
		vetri.addOrReplaceChild("vetro_davanti", CubeListBuilder.create().texOffs(146, 29).addBox(-8f, -10f, 0f, 16f, 9f, 0f), PartPose.offsetAndRotation(0f, -10f, -6f, -0.1222f, 0f, 0f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(230, 70).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(0, 131).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(0f, -7f, -11f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(60, 118).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -1.0821f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(72, 118).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -1.0821f, 0f, -0.1222f));
		PartDefinition venditore = body.addOrReplaceChild("venditore", CubeListBuilder.create().texOffs(84, 118).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(32, 131).addBox(-4f, -17f, -4f, 8f, 8f, 8f)
				.texOffs(108, 118).addBox(-4f, -18f, -4f, 8f, 4f, 8f, new CubeDeformation(0.45f))
				.texOffs(56, 103).addBox(-4f, -15f, -7f, 8f, 1f, 3f), PartPose.offset(0f, -7f, -11f));
		venditore.addOrReplaceChild("venditore_braccio_destro", CubeListBuilder.create().texOffs(140, 118).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -1.0821f, 0f, 0.1222f));
		venditore.addOrReplaceChild("venditore_braccio_sinistro", CubeListBuilder.create().texOffs(152, 118).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -1.0821f, 0f, -0.1222f));
		PartDefinition load = body.addOrReplaceChild("load", CubeListBuilder.create().texOffs(110, 39).addBox(-9f, -6f, -3f, 18f, 6f, 21f)
				.texOffs(0, 157).addBox(-11.8f, -6.5f, -5f, 1f, 7f, 25f)
				.texOffs(52, 157).addBox(10.8f, -6.5f, -5f, 1f, 7f, 25f)
				.texOffs(160, 147).addBox(-3f, -9f, 14.5f, 6f, 3f, 4f)
				.texOffs(194, 112).addBox(-4f, -10.4f, 13.8f, 8f, 1f, 5f)
				.texOffs(144, 103).addBox(-1f, -20f, -14f, 2f, 2f, 2f)
				.texOffs(180, 147).addBox(-1.5f, -22f, -14f, 3f, 3f, 4f)
				.texOffs(194, 147).addBox(-2.5f, -23f, -16f, 5f, 5f, 2f)
				.texOffs(208, 147).addBox(-3.5f, -24f, -18f, 7f, 7f, 2f), PartPose.offset(0f, -9f, 0f));
		load.addOrReplaceChild("fila_destra", CubeListBuilder.create().texOffs(212, 29).addBox(-9f, -3f, -3.5f, 9f, 3f, 7f)
				.texOffs(24, 112).addBox(-8f, -2.4f, -2.5f, 7f, 1f, 5f)
				.texOffs(78, 103).addBox(-3.4f, -4.2f, -2f, 2f, 2f, 2f)
				.texOffs(86, 103).addBox(-6.2f, -4.2f, -0.1f, 2f, 2f, 2f)
				.texOffs(94, 103).addBox(-8.2f, -4.2f, -2.3f, 2f, 2f, 2f)
				.texOffs(164, 118).addBox(-4.1f, -8.6f, -3.6f, 0f, 6f, 7f)
				.texOffs(178, 118).addBox(-9f, -3f, 3.5f, 9f, 3f, 7f)
				.texOffs(48, 112).addBox(-8f, -2.4f, 4.5f, 7f, 1f, 5f)
				.texOffs(102, 103).addBox(-5f, -4.2f, 5.5f, 3f, 2f, 2f)
				.texOffs(112, 103).addBox(-7f, -4.2f, 7.1f, 2f, 2f, 2f)
				.texOffs(210, 118).addBox(-4.1f, -8.6f, 3.4f, 0f, 6f, 7f)
				.texOffs(224, 118).addBox(-9f, -3f, 10.5f, 9f, 3f, 7f)
				.texOffs(72, 112).addBox(-8f, -2.4f, 11.5f, 7f, 1f, 5f)
				.texOffs(120, 103).addBox(-3.4f, -4.2f, 13.9f, 2f, 2f, 2f)
				.texOffs(128, 103).addBox(-5.8f, -4.2f, 11.9f, 2f, 2f, 2f)
				.texOffs(136, 103).addBox(-8f, -4.2f, 13.5f, 2f, 2f, 2f)
				.texOffs(64, 131).addBox(-4.1f, -8.6f, 10.4f, 0f, 6f, 7f), PartPose.offsetAndRotation(-0.5f, -6f, 0f, 0f, 0f, -0.2269f));
		load.addOrReplaceChild("fila_sinistra", CubeListBuilder.create().texOffs(0, 147).addBox(0f, -3f, -3.5f, 9f, 3f, 7f)
				.texOffs(96, 112).addBox(1f, -2.4f, -2.5f, 7f, 1f, 5f)
				.texOffs(32, 147).addBox(4.6f, -4.2f, -2.1f, 3f, 2f, 5f)
				.texOffs(120, 112).addBox(2f, -4.2f, -2.5f, 2f, 2f, 4f)
				.texOffs(78, 131).addBox(4.1f, -8.6f, -3.6f, 0f, 6f, 7f)
				.texOffs(48, 147).addBox(0f, -3f, 3.5f, 9f, 3f, 7f)
				.texOffs(132, 112).addBox(1f, -2.4f, 4.5f, 7f, 1f, 5f)
				.texOffs(80, 147).addBox(4f, -5.2f, 4.5f, 4f, 3f, 5f)
				.texOffs(98, 147).addBox(1f, -5.2f, 4.9f, 3f, 3f, 5f)
				.texOffs(92, 131).addBox(4.1f, -8.6f, 3.4f, 0f, 6f, 7f)
				.texOffs(114, 147).addBox(0f, -3f, 10.5f, 9f, 3f, 7f)
				.texOffs(156, 112).addBox(1f, -2.4f, 11.5f, 7f, 1f, 5f)
				.texOffs(180, 112).addBox(5.8f, -3.2f, 11.9f, 2f, 1f, 5f)
				.texOffs(146, 147).addBox(2.6f, -4.2f, 11.5f, 2f, 2f, 5f)
				.texOffs(106, 131).addBox(4.1f, -8.6f, 10.4f, 0f, 6f, 7f), PartPose.offsetAndRotation(0.5f, -6f, 0f, 0f, 0f, 0.2269f));
		body.addOrReplaceChild("ombrellone", CubeListBuilder.create().texOffs(232, 0).addBox(-0.5f, -28f, 0f, 1f, 28f, 1f)
				.texOffs(104, 157).addBox(-12f, -28f, -11.5f, 24f, 2f, 24f)
				.texOffs(0, 189).addBox(-8f, -30f, -7.5f, 16f, 2f, 16f)
				.texOffs(0, 207).addBox(-4f, -31f, -3.5f, 8f, 1f, 8f), PartPose.offset(0f, -9f, 17f));
		return LayerDefinition.create(mesh, 256, 256);
	}

	public static LayerDefinition autobus() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 42).addBox(-20f, -38f, -72f, 1f, 38f, 48f)
				.texOffs(194, 42).addBox(19f, -38f, -72f, 1f, 38f, 48f)
				.texOffs(0, 128).addBox(-19f, -40f, -72f, 38f, 2f, 48f)
				.texOffs(172, 128).addBox(-19f, -3f, -72f, 38f, 1f, 48f)
				.texOffs(388, 42).addBox(-20f, -38f, -24f, 1f, 38f, 48f)
				.texOffs(96, 178).addBox(19f, -38f, -24f, 1f, 38f, 48f)
				.texOffs(0, 128).addBox(-19f, -40f, -24f, 38f, 2f, 48f)
				.texOffs(172, 128).addBox(-19f, -3f, -24f, 38f, 1f, 48f)
				.texOffs(290, 178).addBox(-20f, -38f, 24f, 1f, 38f, 48f)
				.texOffs(0, 264).addBox(19f, -38f, 24f, 1f, 38f, 48f)
				.texOffs(0, 128).addBox(-19f, -40f, 24f, 38f, 2f, 48f)
				.texOffs(172, 128).addBox(-19f, -3f, 24f, 38f, 1f, 48f)
				.texOffs(344, 128).addBox(-11f, -43f, -14f, 22f, 3f, 34f)
				.texOffs(0, 350).addBox(-20f, -38f, -73f, 40f, 38f, 1f)
				.texOffs(0, 408).addBox(1f, -15f, -73.3f, 14f, 1f, 0f)
				.texOffs(28, 408).addBox(-16f, -15f, -73.3f, 14f, 1f, 0f)
				.texOffs(0, 409).addBox(-20f, -3f, -74f, 40f, 3f, 1f)
				.texOffs(82, 409).addBox(-5f, -3f, -74.2f, 10f, 2f, 0f)
				.texOffs(82, 350).addBox(-20f, -38f, 72f, 40f, 38f, 1f)
				.texOffs(102, 409).addBox(-5f, -4f, 73.2f, 10f, 2f, 0f)
				.texOffs(0, 413).addBox(-23.5f, -30f, -74.5f, 3f, 8f, 1f)
				.texOffs(122, 409).addBox(-21.5f, -31f, -74.5f, 2f, 1f, 1f)
				.texOffs(8, 413).addBox(20.5f, -30f, -74.5f, 3f, 8f, 1f)
				.texOffs(128, 409).addBox(19.5f, -31f, -74.5f, 2f, 1f, 1f)
				.texOffs(112, 24).addBox(-18f, -8f, -42.4f, 14f, 5f, 8f)
				.texOffs(156, 24).addBox(-18f, -19f, -35.4f, 14f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(134, 409).addBox(-16f, -20f, -35.4f, 10f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(112, 24).addBox(4f, -8f, -42.4f, 14f, 5f, 8f)
				.texOffs(156, 24).addBox(4f, -19f, -35.4f, 14f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(134, 409).addBox(6f, -20f, -35.4f, 10f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(112, 24).addBox(-18f, -8f, -13.6f, 14f, 5f, 8f)
				.texOffs(156, 24).addBox(-18f, -19f, -6.6f, 14f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(134, 409).addBox(-16f, -20f, -6.6f, 10f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(112, 24).addBox(4f, -8f, -13.6f, 14f, 5f, 8f)
				.texOffs(156, 24).addBox(4f, -19f, -6.6f, 14f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(134, 409).addBox(6f, -20f, -6.6f, 10f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(112, 24).addBox(-18f, -8f, 15.2f, 14f, 5f, 8f)
				.texOffs(156, 24).addBox(-18f, -19f, 22.2f, 14f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(134, 409).addBox(-16f, -20f, 22.2f, 10f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(112, 24).addBox(4f, -8f, 15.2f, 14f, 5f, 8f)
				.texOffs(156, 24).addBox(4f, -19f, 22.2f, 14f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(134, 409).addBox(6f, -20f, 22.2f, 10f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(112, 24).addBox(-18f, -8f, 44f, 14f, 5f, 8f)
				.texOffs(156, 24).addBox(-18f, -19f, 51f, 14f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(134, 409).addBox(-16f, -20f, 51f, 10f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(112, 24).addBox(4f, -8f, 44f, 14f, 5f, 8f)
				.texOffs(156, 24).addBox(4f, -19f, 51f, 14f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(134, 409).addBox(6f, -20f, 51f, 10f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(456, 128).addBox(-4.5f, -38f, -46f, 1f, 35f, 1f, new CubeDeformation(-0.1f))
				.texOffs(456, 128).addBox(3.5f, -38f, -46f, 1f, 35f, 1f, new CubeDeformation(-0.1f))
				.texOffs(456, 128).addBox(-4.5f, -38f, -14f, 1f, 35f, 1f, new CubeDeformation(-0.1f))
				.texOffs(456, 128).addBox(-4.5f, -38f, 14f, 1f, 35f, 1f, new CubeDeformation(-0.1f))
				.texOffs(456, 128).addBox(3.5f, -38f, 34f, 1f, 35f, 1f, new CubeDeformation(-0.1f))
				.texOffs(456, 128).addBox(-4.5f, -38f, 34f, 1f, 35f, 1f, new CubeDeformation(-0.1f))
				.texOffs(0, 422).addBox(-4.5f, -36.5f, -50f, 1f, 1f, 24f, new CubeDeformation(-0.15f))
				.texOffs(0, 422).addBox(-4.5f, -36.5f, -26f, 1f, 1f, 24f, new CubeDeformation(-0.15f))
				.texOffs(0, 422).addBox(-4.5f, -36.5f, -2f, 1f, 1f, 24f, new CubeDeformation(-0.15f))
				.texOffs(0, 422).addBox(-4.5f, -36.5f, 22f, 1f, 1f, 24f, new CubeDeformation(-0.15f))
				.texOffs(156, 409).addBox(-4.5f, -35.5f, -40f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(-4.5f, -35.5f, -26f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(-4.5f, -35.5f, -12f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(-4.5f, -35.5f, 2f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(-4.5f, -35.5f, 16f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(-4.5f, -35.5f, 30f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(-4.5f, -35.5f, 44f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(0, 422).addBox(3.5f, -36.5f, -50f, 1f, 1f, 24f, new CubeDeformation(-0.15f))
				.texOffs(0, 422).addBox(3.5f, -36.5f, -26f, 1f, 1f, 24f, new CubeDeformation(-0.15f))
				.texOffs(0, 422).addBox(3.5f, -36.5f, -2f, 1f, 1f, 24f, new CubeDeformation(-0.15f))
				.texOffs(0, 422).addBox(3.5f, -36.5f, 22f, 1f, 1f, 24f, new CubeDeformation(-0.15f))
				.texOffs(156, 409).addBox(3.5f, -35.5f, -40f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(3.5f, -35.5f, -26f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(3.5f, -35.5f, -12f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(3.5f, -35.5f, 2f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(3.5f, -35.5f, 16f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(3.5f, -35.5f, 30f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(156, 409).addBox(3.5f, -35.5f, 44f, 1f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(164, 350).addBox(-4f, -3.02f, -54f, 8f, 0f, 26f)
				.texOffs(164, 350).addBox(-4f, -3.02f, -28f, 8f, 0f, 26f)
				.texOffs(164, 350).addBox(-4f, -3.02f, -2f, 8f, 0f, 26f)
				.texOffs(164, 350).addBox(-4f, -3.02f, 24f, 8f, 0f, 26f)
				.texOffs(50, 422).addBox(4f, -23f, -54f, 14f, 20f, 1f)
				.texOffs(0, 447).addBox(-18f, -13f, -72f, 36f, 5f, 5f)
				.texOffs(186, 24).addBox(7f, -9f, -62f, 8f, 6f, 7f)
				.texOffs(216, 24).addBox(7f, -20f, -56f, 8f, 11f, 2f), PartPose.offset(0f, -4f, 0f));
		hull.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(82, 447).addBox(-5f, -6f, 0f, 10f, 10f, 0f), PartPose.offsetAndRotation(11f, -13f, -66f, 0.9076f, 0f, 0f));
		body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(98, 42).addBox(-19.5f, -38f, -72f, 0f, 38f, 48f)
				.texOffs(292, 42).addBox(19.5f, -38f, -72f, 0f, 38f, 48f)
				.texOffs(0, 178).addBox(-19.5f, -38f, -24f, 0f, 38f, 48f)
				.texOffs(194, 178).addBox(19.5f, -38f, -24f, 0f, 38f, 48f)
				.texOffs(388, 178).addBox(-19.5f, -38f, 24f, 0f, 38f, 48f)
				.texOffs(98, 264).addBox(19.5f, -38f, 24f, 0f, 38f, 48f)
				.texOffs(0, 389).addBox(-18f, -32f, -72.5f, 36f, 19f, 0f)
				.texOffs(56, 24).addBox(-14f, -32f, 72.5f, 28f, 12f, 0f), PartPose.offset(0f, -4f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f)
				.texOffs(34, 0).addBox(-2.5f, -2f, -6f, 5f, 4f, 12f, new CubeDeformation(-0.03f))
				.texOffs(68, 0).addBox(-2.5f, -4f, -5f, 5f, 8f, 10f, new CubeDeformation(-0.03f))
				.texOffs(98, 0).addBox(-2.5f, -5f, -4f, 5f, 10f, 8f, new CubeDeformation(-0.03f))
				.texOffs(124, 0).addBox(-2.5f, -6f, -2f, 5f, 12f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(17.9f, -6f, -50f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(142, 0).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f)
				.texOffs(176, 0).addBox(-2.5f, -2f, -6f, 5f, 4f, 12f, new CubeDeformation(-0.03f))
				.texOffs(210, 0).addBox(-2.5f, -4f, -5f, 5f, 8f, 10f, new CubeDeformation(-0.03f))
				.texOffs(240, 0).addBox(-2.5f, -5f, -4f, 5f, 10f, 8f, new CubeDeformation(-0.03f))
				.texOffs(266, 0).addBox(-2.5f, -6f, -2f, 5f, 12f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-17.9f, -6f, -50f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(284, 0).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f)
				.texOffs(318, 0).addBox(-2.5f, -2f, -6f, 5f, 4f, 12f, new CubeDeformation(-0.03f))
				.texOffs(352, 0).addBox(-2.5f, -4f, -5f, 5f, 8f, 10f, new CubeDeformation(-0.03f))
				.texOffs(382, 0).addBox(-2.5f, -5f, -4f, 5f, 10f, 8f, new CubeDeformation(-0.03f))
				.texOffs(408, 0).addBox(-2.5f, -6f, -2f, 5f, 12f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(17.9f, -6f, 50f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(426, 0).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f)
				.texOffs(460, 0).addBox(-2.5f, -2f, -6f, 5f, 4f, 12f, new CubeDeformation(-0.03f))
				.texOffs(0, 24).addBox(-2.5f, -4f, -5f, 5f, 8f, 10f, new CubeDeformation(-0.03f))
				.texOffs(30, 24).addBox(-2.5f, -5f, -4f, 5f, 10f, 8f, new CubeDeformation(-0.03f))
				.texOffs(494, 0).addBox(-2.5f, -6f, -2f, 5f, 12f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-17.9f, -6f, 50f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(236, 24).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(260, 24).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(11f, -13f, -58.5f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(292, 24).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.9774f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(304, 24).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.9774f, 0f, -0.1222f));
		return LayerDefinition.create(mesh, 512, 512);
	}

	public static LayerDefinition corriera() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 76).addBox(-20f, -46f, -80f, 1f, 45f, 40f)
				.texOffs(162, 76).addBox(19f, -46f, -80f, 1f, 45f, 40f)
				.texOffs(0, 161).addBox(-19f, -48f, -80f, 38f, 2f, 40f)
				.texOffs(156, 161).addBox(-19f, -9f, -80f, 38f, 1f, 40f)
				.texOffs(324, 76).addBox(-20f, -46f, -40f, 1f, 45f, 40f)
				.texOffs(0, 203).addBox(19f, -46f, -40f, 1f, 45f, 40f)
				.texOffs(0, 161).addBox(-19f, -48f, -40f, 38f, 2f, 40f)
				.texOffs(156, 161).addBox(-19f, -9f, -40f, 38f, 1f, 40f)
				.texOffs(162, 203).addBox(-20f, -46f, 0f, 1f, 45f, 40f)
				.texOffs(324, 203).addBox(19f, -46f, 0f, 1f, 45f, 40f)
				.texOffs(0, 161).addBox(-19f, -48f, 0f, 38f, 2f, 40f)
				.texOffs(156, 161).addBox(-19f, -9f, 0f, 38f, 1f, 40f)
				.texOffs(0, 288).addBox(-20f, -46f, 40f, 1f, 45f, 40f)
				.texOffs(162, 288).addBox(19f, -46f, 40f, 1f, 45f, 40f)
				.texOffs(0, 161).addBox(-19f, -48f, 40f, 38f, 2f, 40f)
				.texOffs(156, 161).addBox(-19f, -9f, 40f, 38f, 1f, 40f)
				.texOffs(324, 288).addBox(-20.02f, -45.9f, -32.5f, 0f, 5f, 77f)
				.texOffs(0, 373).addBox(20.02f, -45.9f, -36.5f, 0f, 5f, 77f)
				.texOffs(312, 161).addBox(-20.03f, -19f, 57f, 0f, 11f, 19f)
				.texOffs(350, 161).addBox(20.03f, -19f, 57f, 0f, 11f, 19f)
				.texOffs(0, 455).addBox(-12f, -51f, -6f, 24f, 3f, 40f)
				.texOffs(202, 28).addBox(-7f, -48.6f, -44f, 14f, 1f, 14f)
				.texOffs(0, 498).addBox(-20f, -46f, -81f, 40f, 45f, 1f)
				.texOffs(0, 544).addBox(1f, -17.6f, -81.3f, 15f, 1f, 0f)
				.texOffs(30, 544).addBox(-16f, -17.6f, -81.3f, 15f, 1f, 0f)
				.texOffs(0, 545).addBox(-20f, -3f, -82f, 40f, 3f, 1f)
				.texOffs(82, 545).addBox(-5f, -3.2f, -82.2f, 10f, 2f, 0f)
				.texOffs(82, 498).addBox(-20f, -46f, 80f, 40f, 45f, 1f)
				.texOffs(102, 545).addBox(-5f, -4f, 81.2f, 10f, 2f, 0f)
				.texOffs(0, 561).addBox(-20f, -40f, -86f, 2f, 2f, 5f)
				.texOffs(60, 549).addBox(-21.6f, -38f, -86.4f, 4f, 10f, 2f)
				.texOffs(14, 561).addBox(18f, -40f, -86f, 2f, 2f, 5f)
				.texOffs(72, 549).addBox(17.6f, -38f, -86.4f, 4f, 10f, 2f)
				.texOffs(0, 568).addBox(-18f, -14f, -50.4f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(-18f, -29f, -43.4f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(0, 568).addBox(4f, -14f, -50.4f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(4f, -29f, -43.4f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(0, 568).addBox(-18f, -14f, -24.8f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(-18f, -29f, -17.8f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(0, 568).addBox(4f, -14f, -24.8f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(4f, -29f, -17.8f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(0, 568).addBox(-18f, -14f, 0.8f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(-18f, -29f, 7.8f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(0, 568).addBox(4f, -14f, 0.8f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(4f, -29f, 7.8f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(0, 568).addBox(-18f, -14f, 26.4f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(-18f, -29f, 33.4f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(0, 568).addBox(4f, -14f, 26.4f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(4f, -29f, 33.4f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(0, 568).addBox(-18f, -14f, 52f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(-18f, -29f, 59f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(0, 568).addBox(4f, -14f, 52f, 14f, 5f, 8f)
				.texOffs(258, 28).addBox(4f, -29f, 59f, 14f, 15f, 2f, new CubeDeformation(0.3f))
				.texOffs(128, 455).addBox(-19f, -41f, -56f, 6f, 1f, 42f)
				.texOffs(128, 455).addBox(-19f, -41f, -14f, 6f, 1f, 42f)
				.texOffs(128, 455).addBox(-19f, -41f, 28f, 6f, 1f, 42f)
				.texOffs(128, 455).addBox(13f, -41f, -56f, 6f, 1f, 42f)
				.texOffs(128, 455).addBox(13f, -41f, -14f, 6f, 1f, 42f)
				.texOffs(128, 455).addBox(13f, -41f, 28f, 6f, 1f, 42f)
				.texOffs(388, 161).addBox(-4f, -9.02f, -58f, 8f, 0f, 42f)
				.texOffs(388, 161).addBox(-4f, -9.02f, -16f, 8f, 0f, 42f)
				.texOffs(388, 161).addBox(-4f, -9.02f, 26f, 8f, 0f, 42f)
				.texOffs(290, 28).addBox(4f, -25f, -58f, 14f, 16f, 1f)
				.texOffs(84, 549).addBox(-18f, -18f, -79f, 36f, 5f, 6f)
				.texOffs(44, 568).addBox(7f, -15f, -67f, 8f, 6f, 7f)
				.texOffs(320, 28).addBox(7f, -27f, -61f, 8f, 12f, 2f), PartPose.offset(0f, -4f, 0f));
		hull.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(168, 549).addBox(-5f, -6f, 0f, 10f, 10f, 0f), PartPose.offsetAndRotation(11f, -18f, -72f, 0.9076f, 0f, 0f));
		body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(82, 76).addBox(-19.5f, -46f, -80f, 0f, 45f, 40f)
				.texOffs(244, 76).addBox(19.5f, -46f, -80f, 0f, 45f, 40f)
				.texOffs(406, 76).addBox(-19.5f, -46f, -40f, 0f, 45f, 40f)
				.texOffs(82, 203).addBox(19.5f, -46f, -40f, 0f, 45f, 40f)
				.texOffs(244, 203).addBox(-19.5f, -46f, 0f, 0f, 45f, 40f)
				.texOffs(406, 203).addBox(19.5f, -46f, 0f, 0f, 45f, 40f)
				.texOffs(82, 288).addBox(-19.5f, -46f, 40f, 0f, 45f, 40f)
				.texOffs(244, 288).addBox(19.5f, -46f, 40f, 0f, 45f, 40f)
				.texOffs(38, 48).addBox(-18f, -40f, -80.5f, 36f, 24f, 0f)
				.texOffs(0, 549).addBox(-15f, -39f, 80.5f, 30f, 12f, 0f), PartPose.offset(0f, -4f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -7f, -7f, 5f, 14f, 14f)
				.texOffs(38, 0).addBox(-2.5f, -3f, -7f, 5f, 6f, 14f, new CubeDeformation(-0.03f))
				.texOffs(76, 0).addBox(-2.5f, -4f, -6f, 5f, 8f, 12f, new CubeDeformation(-0.03f))
				.texOffs(110, 0).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f, new CubeDeformation(-0.03f))
				.texOffs(140, 0).addBox(-2.5f, -6f, -4f, 5f, 12f, 8f, new CubeDeformation(-0.03f))
				.texOffs(166, 0).addBox(-2.5f, -7f, -3f, 5f, 14f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(17.9f, -7f, -48f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(188, 0).addBox(-2.5f, -7f, -7f, 5f, 14f, 14f)
				.texOffs(226, 0).addBox(-2.5f, -3f, -7f, 5f, 6f, 14f, new CubeDeformation(-0.03f))
				.texOffs(264, 0).addBox(-2.5f, -4f, -6f, 5f, 8f, 12f, new CubeDeformation(-0.03f))
				.texOffs(298, 0).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f, new CubeDeformation(-0.03f))
				.texOffs(328, 0).addBox(-2.5f, -6f, -4f, 5f, 12f, 8f, new CubeDeformation(-0.03f))
				.texOffs(354, 0).addBox(-2.5f, -7f, -3f, 5f, 14f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-17.9f, -7f, -48f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(376, 0).addBox(-2.5f, -7f, -7f, 5f, 14f, 14f)
				.texOffs(414, 0).addBox(-2.5f, -3f, -7f, 5f, 6f, 14f, new CubeDeformation(-0.03f))
				.texOffs(452, 0).addBox(-2.5f, -4f, -6f, 5f, 8f, 12f, new CubeDeformation(-0.03f))
				.texOffs(0, 28).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f, new CubeDeformation(-0.03f))
				.texOffs(486, 0).addBox(-2.5f, -6f, -4f, 5f, 12f, 8f, new CubeDeformation(-0.03f))
				.texOffs(30, 28).addBox(-2.5f, -7f, -3f, 5f, 14f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(17.9f, -7f, 46f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(0, 48).addBox(-2.5f, -7f, -7f, 5f, 14f, 14f)
				.texOffs(52, 28).addBox(-2.5f, -3f, -7f, 5f, 6f, 14f, new CubeDeformation(-0.03f))
				.texOffs(90, 28).addBox(-2.5f, -4f, -6f, 5f, 8f, 12f, new CubeDeformation(-0.03f))
				.texOffs(124, 28).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f, new CubeDeformation(-0.03f))
				.texOffs(154, 28).addBox(-2.5f, -6f, -4f, 5f, 12f, 8f, new CubeDeformation(-0.03f))
				.texOffs(180, 28).addBox(-2.5f, -7f, -3f, 5f, 14f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-17.9f, -7f, 46f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(74, 568).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(340, 28).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(11f, -19f, -64f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(188, 549).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.9774f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(200, 549).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.9774f, 0f, -0.1222f));
		return LayerDefinition.create(mesh, 512, 1024);
	}

	public static LayerDefinition minibus() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 20).addBox(-17f, -34f, -42f, 1f, 34f, 42f)
				.texOffs(170, 20).addBox(16f, -34f, -42f, 1f, 34f, 42f)
				.texOffs(0, 96).addBox(-16f, -2f, -42f, 32f, 1f, 42f)
				.texOffs(340, 20).addBox(-17f, -34f, 0f, 1f, 34f, 42f)
				.texOffs(0, 139).addBox(16f, -34f, 0f, 1f, 34f, 42f)
				.texOffs(0, 96).addBox(-16f, -2f, 0f, 32f, 1f, 42f)
				.texOffs(0, 215).addBox(-16f, -35f, -38f, 32f, 1f, 80f)
				.texOffs(170, 139).addBox(-14f, -36f, -35f, 28f, 1f, 74f)
				.texOffs(148, 96).addBox(-10f, -39f, 4f, 20f, 3f, 28f)
				.texOffs(0, 296).addBox(-15.2f, -42.4f, -25f, 1f, 7f, 40f)
				.texOffs(82, 296).addBox(14.2f, -42.4f, -25f, 1f, 7f, 40f)
				.texOffs(384, 0).addBox(-7f, -38f, -20f, 14f, 2f, 12f)
				.texOffs(0, 343).addBox(-17f, -10f, -44f, 34f, 10f, 2f)
				.texOffs(0, 355).addBox(-16f, -2f, -45f, 32f, 3f, 1f)
				.texOffs(66, 355).addBox(-5f, -1.6f, -45.2f, 10f, 2f, 0f)
				.texOffs(244, 96).addBox(-17f, -34f, 42f, 34f, 34f, 1f)
				.texOffs(86, 355).addBox(-5f, -4f, 43.2f, 10f, 2f, 0f)
				.texOffs(106, 355).addBox(-16f, -1f, 43f, 32f, 2f, 1f)
				.texOffs(0, 400).addBox(-20.5f, -24f, -40f, 3f, 6f, 1f)
				.texOffs(172, 355).addBox(-18.6f, -25f, -40f, 2f, 1f, 1f)
				.texOffs(8, 400).addBox(17.5f, -24f, -40f, 3f, 6f, 1f)
				.texOffs(178, 355).addBox(16.6f, -25f, -40f, 2f, 1f, 1f)
				.texOffs(52, 385).addBox(5f, -7f, -13.6f, 10f, 5f, 8f, new CubeDeformation(0.2f))
				.texOffs(72, 343).addBox(5f, -18f, -6.6f, 10f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(184, 355).addBox(6f, -19f, -6.6f, 8f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(52, 385).addBox(5f, -7f, 0.8f, 10f, 5f, 8f, new CubeDeformation(0.2f))
				.texOffs(72, 343).addBox(5f, -18f, 7.8f, 10f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(184, 355).addBox(6f, -19f, 7.8f, 8f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(52, 385).addBox(5f, -7f, 15.2f, 10f, 5f, 8f, new CubeDeformation(0.2f))
				.texOffs(72, 343).addBox(5f, -18f, 22.2f, 10f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(184, 355).addBox(6f, -19f, 22.2f, 8f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(52, 385).addBox(-15f, -7f, 15.2f, 10f, 5f, 8f, new CubeDeformation(0.2f))
				.texOffs(72, 343).addBox(-15f, -18f, 22.2f, 10f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(184, 355).addBox(-14f, -19f, 22.2f, 8f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(52, 385).addBox(5f, -7f, 29.6f, 10f, 5f, 8f, new CubeDeformation(0.2f))
				.texOffs(72, 343).addBox(5f, -18f, 36.6f, 10f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(184, 355).addBox(6f, -19f, 36.6f, 8f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(52, 385).addBox(-15f, -7f, 29.6f, 10f, 5f, 8f, new CubeDeformation(0.2f))
				.texOffs(72, 343).addBox(-15f, -18f, 36.6f, 10f, 11f, 1f, new CubeDeformation(0.3f))
				.texOffs(184, 355).addBox(-14f, -19f, 36.6f, 8f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(314, 96).addBox(-4.5f, -34f, -10f, 1f, 32f, 1f, new CubeDeformation(-0.1f))
				.texOffs(314, 96).addBox(-4.5f, -34f, 10f, 1f, 32f, 1f, new CubeDeformation(-0.1f))
				.texOffs(314, 96).addBox(2.5f, -34f, -17f, 1f, 32f, 1f, new CubeDeformation(-0.1f))
				.texOffs(314, 96).addBox(2.5f, -34f, 26f, 1f, 32f, 1f, new CubeDeformation(-0.1f))
				.texOffs(70, 359).addBox(4f, -19f, -19f, 12f, 17f, 1f)
				.texOffs(94, 343).addBox(-15f, -11f, -40f, 30f, 4f, 4f)
				.texOffs(88, 385).addBox(5f, -8f, -30f, 8f, 6f, 7f)
				.texOffs(118, 385).addBox(5f, -19f, -24f, 8f, 11f, 2f), PartPose.offset(0f, -4f, 0f));
		hull.addOrReplaceChild("fronte", CubeListBuilder.create().texOffs(0, 359).addBox(-17f, -24f, -0.5f, 34f, 24f, 1f)
				.texOffs(0, 384).addBox(-8f, -2.2f, -1f, 17f, 1f, 0f), PartPose.offsetAndRotation(0f, -10f, -43f, -0.1571f, 0f, 0f));
		hull.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(162, 343).addBox(-4f, -5f, 0f, 8f, 8f, 0f), PartPose.offsetAndRotation(9f, -12f, -35.4f, 0.8727f, 0f, 0f));
		PartDefinition vetri = body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(86, 20).addBox(-16.5f, -34f, -42f, 0f, 34f, 42f)
				.texOffs(256, 20).addBox(16.5f, -34f, -42f, 0f, 34f, 42f)
				.texOffs(426, 20).addBox(-16.5f, -34f, 0f, 0f, 34f, 42f)
				.texOffs(86, 139).addBox(16.5f, -34f, 0f, 0f, 34f, 42f)
				.texOffs(0, 385).addBox(-13f, -29f, 42.5f, 26f, 15f, 0f), PartPose.offset(0f, -4f, 0f));
		vetri.addOrReplaceChild("vetro_fronte", CubeListBuilder.create().texOffs(436, 0).addBox(-15f, -19f, 0f, 30f, 18f, 0f), PartPose.offsetAndRotation(0f, -10f, -43f, -0.1571f, 0f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(28, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(56, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(80, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(15f, -5f, -28f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(96, 0).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(124, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(152, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(176, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-15f, -5f, -28f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(192, 0).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(220, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(248, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(272, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(15f, -5f, 28f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(288, 0).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(316, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(344, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(368, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-15f, -5f, 28f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(138, 385).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(0, 407).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(9f, -12f, -27f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(178, 343).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.9774f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(190, 343).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.9774f, 0f, -0.1222f));
		return LayerDefinition.create(mesh, 512, 512);
	}

	public static LayerDefinition bici() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(32, 22).addBox(-1.4f, -11f, 5.5f, 1f, 1f, 7f, new CubeDeformation(-0.25f))
				.texOffs(52, 22).addBox(0.4f, -11f, 5.5f, 1f, 1f, 7f, new CubeDeformation(-0.25f))
				.texOffs(68, 22).addBox(-1.5f, -11.2f, -12.5f, 3f, 1f, 7f, new CubeDeformation(-0.25f))
				.texOffs(64, 35).addBox(-1.5f, -11.4f, 5.5f, 3f, 1f, 8f, new CubeDeformation(-0.25f))
				.texOffs(86, 35).addBox(-2f, -6.2f, 0.5f, 1f, 3f, 9f, new CubeDeformation(-0.25f))
				.texOffs(10, 30).addBox(1f, -5f, 6.5f, 1f, 4f, 1f, new CubeDeformation(-0.3f))
				.texOffs(38, 30).addBox(-0.5f, -17f, -6.7f, 1f, 2f, 1f)
				.texOffs(12, 20).addBox(-5f, -18f, -6.2f, 10f, 1f, 1f, new CubeDeformation(-0.15f))
				.texOffs(42, 30).addBox(-5.1f, -18f, -6f, 1f, 1f, 3f, new CubeDeformation(-0.15f))
				.texOffs(50, 30).addBox(-5.1f, -18f, -3.4f, 1f, 1f, 2f, new CubeDeformation(0.05f))
				.texOffs(56, 30).addBox(4.1f, -18f, -6f, 1f, 1f, 3f, new CubeDeformation(-0.15f))
				.texOffs(64, 30).addBox(4.1f, -18f, -3.4f, 1f, 1f, 2f, new CubeDeformation(0.05f))
				.texOffs(34, 20).addBox(-3.2f, -18.6f, -6.4f, 1f, 1f, 1f, new CubeDeformation(-0.2f))
				.texOffs(70, 30).addBox(-0.5f, -17f, 3f, 1f, 2f, 1f, new CubeDeformation(-0.2f))
				.texOffs(96, 22).addBox(-1.5f, -17.6f, 1.6f, 3f, 1f, 5f, new CubeDeformation(0.1f))
				.texOffs(38, 20).addBox(0.2f, -16.6f, 5.2f, 1f, 1f, 1f, new CubeDeformation(-0.3f))
				.texOffs(42, 20).addBox(-1.2f, -16.6f, 5.2f, 1f, 1f, 1f, new CubeDeformation(-0.3f))
				.texOffs(0, 47).addBox(-3.5f, -16f, -12.6f, 7f, 5f, 5f)
				.texOffs(112, 22).addBox(1.5f, -11f, -10f, 1f, 6f, 1f, new CubeDeformation(-0.35f))
				.texOffs(116, 22).addBox(-2.5f, -11f, -10f, 1f, 6f, 1f, new CubeDeformation(-0.35f))
				.texOffs(74, 30).addBox(-1.5f, -14.2f, -13.4f, 3f, 3f, 1f, new CubeDeformation(-0.35f))
				.texOffs(24, 47).addBox(-2f, -13.2f, 6f, 4f, 1f, 6f, new CubeDeformation(-0.3f))
				.texOffs(46, 20).addBox(-1f, -12f, 12.2f, 2f, 1f, 1f, new CubeDeformation(-0.3f))
				.texOffs(106, 35).addBox(-2f, -16f, 6.5f, 4f, 3f, 5f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("front_wheel", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -5f, -5f, 1f, 10f, 10f)
				.texOffs(0, 20).addBox(-1f, -0.5f, -0.5f, 2f, 1f, 1f), PartPose.offset(0f, -5f, -9f));
		body.addOrReplaceChild("rear_wheel", CubeListBuilder.create().texOffs(22, 0).addBox(-0.5f, -5f, -5f, 1f, 10f, 10f)
				.texOffs(6, 20).addBox(-1f, -0.5f, -0.5f, 2f, 1f, 1f), PartPose.offset(0f, -5f, 9f));
		body.addOrReplaceChild("tubo_giu_alto", CubeListBuilder.create().texOffs(0, 22).addBox(-0.5f, -0.5f, 0f, 1f, 1f, 7f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(0f, -11.5f, -6.8f, -0.9007f, 0f, 0f));
		body.addOrReplaceChild("tubo_giu_basso", CubeListBuilder.create().texOffs(0, 30).addBox(-0.5f, -0.5f, 0f, 1f, 1f, 4f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(0f, -6.2f, -2.6f, -0.4412f, 0f, 0f));
		body.addOrReplaceChild("tubo_sella", CubeListBuilder.create().texOffs(0, 35).addBox(-0.5f, -0.5f, 0f, 1f, 1f, 11f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(0f, -4.5f, 1f, 1.3461f, 0f, 0f));
		body.addOrReplaceChild("foderi_bassi", CubeListBuilder.create().texOffs(24, 35).addBox(-0.5f, -0.5f, 0f, 1f, 1f, 8f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(0f, -4.5f, 1f, 0.0624f, 0f, 0f));
		body.addOrReplaceChild("foderi_alti", CubeListBuilder.create().texOffs(42, 35).addBox(-0.5f, -0.5f, 0f, 1f, 1f, 10f, new CubeDeformation(-0.15f)), PartPose.offsetAndRotation(0f, -5f, 9f, 2.1751f, 0f, 0f));
		body.addOrReplaceChild("cannotto", CubeListBuilder.create().texOffs(16, 22).addBox(-1f, -1f, 0f, 2f, 2f, 4f), PartPose.offsetAndRotation(0f, -11.5f, -6.8f, 1.401f, 0f, 0f));
		body.addOrReplaceChild("forcella_destra", CubeListBuilder.create().texOffs(28, 22).addBox(-0.5f, 0f, -0.5f, 1f, 7f, 1f, new CubeDeformation(-0.2f)), PartPose.offsetAndRotation(-1f, -11.5f, -6.8f, 0.2094f, 0f, 0f));
		body.addOrReplaceChild("forcella_sinistra", CubeListBuilder.create().texOffs(48, 22).addBox(-0.5f, 0f, -0.5f, 1f, 7f, 1f, new CubeDeformation(-0.2f)), PartPose.offsetAndRotation(1f, -11.5f, -6.8f, 0.2094f, 0f, 0f));
		body.addOrReplaceChild("pedali", CubeListBuilder.create().texOffs(14, 30).addBox(-2.1f, -3f, -0.5f, 1f, 3f, 1f, new CubeDeformation(-0.15f))
				.texOffs(18, 30).addBox(-3.6f, -3.5f, -1f, 2f, 1f, 2f, new CubeDeformation(-0.2f))
				.texOffs(26, 30).addBox(1.1f, 0f, -0.5f, 1f, 3f, 1f, new CubeDeformation(-0.15f))
				.texOffs(30, 30).addBox(1.6f, 2.5f, -1f, 2f, 1f, 2f, new CubeDeformation(-0.2f))
				.texOffs(88, 22).addBox(-1.9f, -1.5f, -1.5f, 1f, 3f, 3f, new CubeDeformation(-0.3f)), PartPose.offset(0f, -4.5f, 1f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(0, 57).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(44, 0).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(0f, -16.6f, 3.2f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(24, 57).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.7156f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(36, 57).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.7156f, 0f, -0.1222f));
		driver.addOrReplaceChild("driver_coscia_destra", CubeListBuilder.create().texOffs(44, 47).addBox(-1.5f, 0f, -1.5f, 3f, 7f, 3f), PartPose.offsetAndRotation(-2f, -0.8f, 0f, 0.8273f, 0f, 0f));
		driver.addOrReplaceChild("driver_stinco_destra", CubeListBuilder.create().texOffs(48, 57).addBox(-1.5f, 0f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(-2f, 3.9378f, 5.1529f, -0.9181f, 0f, 0f));
		driver.addOrReplaceChild("driver_coscia_sinistra", CubeListBuilder.create().texOffs(56, 47).addBox(-1.5f, 0f, -1.5f, 3f, 7f, 3f), PartPose.offsetAndRotation(2f, -0.8f, 0f, -0.1358f, 0f, 0f));
		driver.addOrReplaceChild("driver_stinco_sinistra", CubeListBuilder.create().texOffs(60, 57).addBox(-1.5f, 0f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(2f, 6.1355f, -0.9477f, -0.206f, 0f, 0f));
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static LayerDefinition monopattino() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 8).addBox(-2f, -3f, -5f, 4f, 1f, 11f)
				.texOffs(30, 8).addBox(-1f, -2f, -3f, 2f, 1f, 8f, new CubeDeformation(-0.1f))
				.texOffs(0, 20).addBox(-1f, -3f, 6f, 2f, 1f, 2f, new CubeDeformation(-0.2f))
				.texOffs(0, 23).addBox(-1f, -5f, 6f, 2f, 1f, 4f, new CubeDeformation(-0.2f))
				.texOffs(8, 20).addBox(-1f, -5f, 10f, 2f, 1f, 1f, new CubeDeformation(-0.25f))
				.texOffs(14, 20).addBox(1f, -2f, 3f, 1f, 2f, 1f, new CubeDeformation(-0.3f))
				.texOffs(22, 23).addBox(-1f, -5f, -10f, 2f, 1f, 3f, new CubeDeformation(-0.2f))
				.texOffs(32, 23).addBox(-1.8f, -5f, -9f, 1f, 3f, 1f, new CubeDeformation(-0.25f))
				.texOffs(36, 23).addBox(0.8f, -5f, -9f, 1f, 3f, 1f, new CubeDeformation(-0.25f))
				.texOffs(70, 20).addBox(-1f, -3f, 10f, 2f, 2f, 1f, new CubeDeformation(-0.3f)), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("front_wheel", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -2f, -2f, 1f, 4f, 4f)
				.texOffs(10, 0).addBox(-0.5f, -1f, -2f, 1f, 2f, 4f, new CubeDeformation(-0.03f))
				.texOffs(20, 0).addBox(-0.5f, -2f, -1f, 1f, 4f, 2f, new CubeDeformation(-0.03f)), PartPose.offset(0f, -2f, -8f));
		body.addOrReplaceChild("rear_wheel", CubeListBuilder.create().texOffs(26, 0).addBox(-0.5f, -2f, -2f, 1f, 4f, 4f)
				.texOffs(36, 0).addBox(-0.5f, -1f, -2f, 1f, 2f, 4f, new CubeDeformation(-0.03f))
				.texOffs(46, 0).addBox(-0.5f, -2f, -1f, 1f, 4f, 2f, new CubeDeformation(-0.03f)), PartPose.offset(0f, -2f, 8f));
		body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(12, 23).addBox(-1f, -1f, 0f, 2f, 2f, 3f), PartPose.offsetAndRotation(0f, -3f, -5f, 2.4859f, 0f, 0f));
		body.addOrReplaceChild("piantone", CubeListBuilder.create().texOffs(0, 28).addBox(-1f, -14f, -1f, 2f, 14f, 2f, new CubeDeformation(-0.2f))
				.texOffs(18, 20).addBox(-5f, -15f, -0.5f, 10f, 1f, 1f)
				.texOffs(40, 20).addBox(-6f, -15f, -0.5f, 3f, 1f, 1f, new CubeDeformation(0.15f))
				.texOffs(48, 20).addBox(3f, -15f, -0.5f, 3f, 1f, 1f, new CubeDeformation(0.15f))
				.texOffs(56, 20).addBox(-1f, -16f, -0.8f, 2f, 1f, 2f, new CubeDeformation(-0.1f))
				.texOffs(64, 20).addBox(-1f, -12f, -1.8f, 2f, 2f, 1f, new CubeDeformation(-0.1f))
				.texOffs(52, 0).addBox(-2f, -9f, -3.8f, 4f, 5f, 3f), PartPose.offsetAndRotation(0f, -5f, -7.6f, 0.1396f, 0f, 0f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(8, 28).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(32, 28).addBox(-4f, -17f, -4f, 8f, 8f, 8f)
				.texOffs(64, 28).addBox(-4f, -17f, -4f, 8f, 7f, 8f, new CubeDeformation(0.7f))
				.texOffs(76, 20).addBox(-4f, -15f, -6f, 8f, 1f, 2f)
				.texOffs(96, 28).addBox(-2f, -1f, -2.4f, 3f, 12f, 3f)
				.texOffs(108, 28).addBox(-1f, -1f, 0.6f, 3f, 12f, 3f)
				.texOffs(66, 0).addBox(-2f, 11f, -4.4f, 3f, 1f, 5f)
				.texOffs(40, 23).addBox(-1f, 11f, 0.6f, 3f, 1f, 4f), PartPose.offset(0f, -15f, 0.4f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(50, 8).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -1.117f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(62, 8).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -1.117f, 0f, -0.1222f));
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static LayerDefinition autocarro() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 110).addBox(-12f, -15f, -64f, 24f, 6f, 126f)
				.texOffs(0, 242).addBox(-19f, -58f, -66f, 38f, 44f, 28f)
				.texOffs(0, 314).addBox(-19f, -16f, -68f, 38f, 6f, 3f)
				.texOffs(0, 323).addBox(20f, -50f, -64f, 3f, 10f, 2f)
				.texOffs(0, 335).addBox(19f, -47f, -64f, 2f, 1f, 1f)
				.texOffs(10, 323).addBox(-23f, -50f, -64f, 3f, 10f, 2f)
				.texOffs(6, 335).addBox(-21f, -47f, -64f, 2f, 1f, 1f)
				.texOffs(0, 337).addBox(-20f, -60f, -36f, 40f, 42f, 100f)
				.texOffs(132, 242).addBox(19f, -15f, -20f, 1f, 6f, 44f)
				.texOffs(222, 242).addBox(-20f, -15f, -20f, 1f, 6f, 44f)
				.texOffs(0, 479).addBox(-18f, -12f, 64f, 36f, 3f, 2f)
				.texOffs(76, 479).addBox(13f, -16f, 64.5f, 5f, 3f, 1f)
				.texOffs(88, 479).addBox(-18f, -16f, 64.5f, 5f, 3f, 1f)
				.texOffs(132, 78).addBox(-18f, -17f, -30f, 6f, 7f, 18f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(44, 0).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(88, 0).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(128, 0).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(164, 0).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(196, 0).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, -50f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(220, 0).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(264, 0).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(308, 0).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(348, 0).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(384, 0).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(416, 0).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, -50f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(440, 0).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(0, 32).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(0, 54).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(40, 54).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(76, 54).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(484, 0).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, 34f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(0, 78).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(44, 32).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(108, 54).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(148, 54).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(184, 54).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(88, 32).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, 34f));
		body.addOrReplaceChild("wheel_rl2", CubeListBuilder.create().texOffs(44, 78).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(112, 32).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(216, 54).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(256, 54).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(292, 54).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(156, 32).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, 51f));
		body.addOrReplaceChild("wheel_rr2", CubeListBuilder.create().texOffs(88, 78).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(180, 32).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(324, 54).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(364, 54).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(400, 54).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(224, 32).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, 51f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(0, 484).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(248, 32).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(9f, -30f, -54f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(20, 323).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.8727f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(32, 323).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.8727f, 0f, -0.1222f));
		return LayerDefinition.create(mesh, 512, 512);
	}

	public static LayerDefinition trattore() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -13f, -28f, 8f, 6f, 44f)
				.texOffs(0, 50).addBox(-4.5f, -16f, -24f, 9f, 4f, 20f)
				.texOffs(0, 74).addBox(-5f, -25f, -29f, 10f, 9f, 24f)
				.texOffs(0, 107).addBox(-4f, -24f, -31f, 8f, 7f, 2f)
				.texOffs(0, 116).addBox(-8f, -22f, -28f, 3f, 3f, 2f)
				.texOffs(10, 116).addBox(-13.5f, -28f, 15.5f, 3f, 2f, 1f)
				.texOffs(18, 116).addBox(-8f, -8f, -21f, 5f, 2f, 3f)
				.texOffs(0, 121).addBox(-11f, -15f, 6f, 8f, 5f, 5f)
				.texOffs(34, 116).addBox(5f, -22f, -28f, 3f, 3f, 2f)
				.texOffs(44, 116).addBox(10.5f, -28f, 15.5f, 3f, 2f, 1f)
				.texOffs(52, 116).addBox(3f, -8f, -21f, 5f, 2f, 3f)
				.texOffs(26, 121).addBox(3f, -15f, 6f, 8f, 5f, 5f)
				.texOffs(20, 107).addBox(-4f, -13f, -32f, 8f, 5f, 3f)
				.texOffs(42, 107).addBox(-5f, -30f, -20f, 2f, 5f, 2f)
				.texOffs(52, 121).addBox(-4.5f, -39f, -19.5f, 1f, 9f, 1f)
				.texOffs(68, 116).addBox(-5f, -40f, -20f, 2f, 1f, 2f)
				.texOffs(0, 179).addBox(-10f, -12f, -7f, 6f, 1f, 12f)
				.texOffs(0, 179).mirror().addBox(4f, -12f, -7f, 6f, 1f, 12f).mirror(false)
				.texOffs(358, 50).addBox(-16.5f, -26f, -3f, 8f, 1f, 20f)
				.texOffs(358, 50).mirror().addBox(8.5f, -26f, -3f, 8f, 1f, 20f).mirror(false)
				.texOffs(56, 121).addBox(-16.5f, -25f, -4f, 8f, 9f, 1f)
				.texOffs(56, 121).mirror().addBox(8.5f, -25f, -4f, 8f, 9f, 1f).mirror(false)
				.texOffs(320, 74).addBox(-9f, -25f, -3f, 1f, 8f, 18f)
				.texOffs(320, 74).mirror().addBox(8f, -25f, -3f, 1f, 8f, 18f).mirror(false)
				.texOffs(414, 50).addBox(-5f, -18f, 2f, 10f, 5f, 11f)
				.texOffs(36, 179).addBox(-5f, -20f, 2f, 10f, 2f, 9f)
				.texOffs(50, 107).addBox(-5f, -25f, 10f, 10f, 5f, 2f)
				.texOffs(74, 107).addBox(-4f, -27f, -6f, 8f, 3f, 3f)
				.texOffs(132, 107).addBox(-6f, -26f, 1f, 1f, 6f, 1f)
				.texOffs(132, 107).mirror().addBox(5f, -26f, 1f, 1f, 6f, 1f).mirror(false)
				.texOffs(358, 74).addBox(-9f, -46f, 13f, 2f, 27f, 2f)
				.texOffs(358, 74).mirror().addBox(7f, -46f, 13f, 2f, 27f, 2f).mirror(false)
				.texOffs(76, 116).addBox(-9f, -48f, 13f, 18f, 2f, 2f)
				.texOffs(136, 107).addBox(-1.5f, -51f, 12.5f, 3f, 3f, 3f)
				.texOffs(116, 116).addBox(-4f, -30f, 15.2f, 8f, 3f, 0f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(68, 74).addBox(-2.5f, -7f, -7f, 5f, 14f, 14f)
				.texOffs(58, 50).addBox(-2.5f, -3f, -7f, 5f, 6f, 14f, new CubeDeformation(-0.03f))
				.texOffs(96, 50).addBox(-2.5f, -4f, -6f, 5f, 8f, 12f, new CubeDeformation(-0.03f))
				.texOffs(130, 50).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f, new CubeDeformation(-0.03f))
				.texOffs(160, 50).addBox(-2.5f, -6f, -4f, 5f, 12f, 8f, new CubeDeformation(-0.03f))
				.texOffs(186, 50).addBox(-2.5f, -7f, -3f, 5f, 14f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(9.5f, -7f, -19.5f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(106, 74).addBox(-2.5f, -7f, -7f, 5f, 14f, 14f)
				.texOffs(208, 50).addBox(-2.5f, -3f, -7f, 5f, 6f, 14f, new CubeDeformation(-0.03f))
				.texOffs(246, 50).addBox(-2.5f, -4f, -6f, 5f, 8f, 12f, new CubeDeformation(-0.03f))
				.texOffs(280, 50).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f, new CubeDeformation(-0.03f))
				.texOffs(310, 50).addBox(-2.5f, -6f, -4f, 5f, 12f, 8f, new CubeDeformation(-0.03f))
				.texOffs(336, 50).addBox(-2.5f, -7f, -3f, 5f, 14f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-9.5f, -7f, -19.5f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(104, 0).addBox(-3.5f, -12f, -12f, 7f, 24f, 24f)
				.texOffs(144, 74).addBox(-3.5f, -3f, -12f, 7f, 6f, 24f, new CubeDeformation(-0.03f))
				.texOffs(166, 0).addBox(-3.5f, -6f, -11f, 7f, 12f, 22f, new CubeDeformation(-0.03f))
				.texOffs(224, 0).addBox(-3.5f, -7f, -10f, 7f, 14f, 20f, new CubeDeformation(-0.03f))
				.texOffs(278, 0).addBox(-3.5f, -8f, -9f, 7f, 16f, 18f, new CubeDeformation(-0.03f))
				.texOffs(328, 0).addBox(-3.5f, -9f, -8f, 7f, 18f, 16f, new CubeDeformation(-0.03f))
				.texOffs(374, 0).addBox(-3.5f, -10f, -7f, 7f, 20f, 14f, new CubeDeformation(-0.03f))
				.texOffs(416, 0).addBox(-3.5f, -11f, -6f, 7f, 22f, 12f, new CubeDeformation(-0.03f))
				.texOffs(206, 74).addBox(-3.5f, -12f, -3f, 7f, 24f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(13f, -12f, 8.5f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(0, 131).addBox(-3.5f, -12f, -12f, 7f, 24f, 24f)
				.texOffs(232, 74).addBox(-3.5f, -3f, -12f, 7f, 6f, 24f, new CubeDeformation(-0.03f))
				.texOffs(454, 0).addBox(-3.5f, -6f, -11f, 7f, 12f, 22f, new CubeDeformation(-0.03f))
				.texOffs(62, 131).addBox(-3.5f, -7f, -10f, 7f, 14f, 20f, new CubeDeformation(-0.03f))
				.texOffs(116, 131).addBox(-3.5f, -8f, -9f, 7f, 16f, 18f, new CubeDeformation(-0.03f))
				.texOffs(166, 131).addBox(-3.5f, -9f, -8f, 7f, 18f, 16f, new CubeDeformation(-0.03f))
				.texOffs(212, 131).addBox(-3.5f, -10f, -7f, 7f, 20f, 14f, new CubeDeformation(-0.03f))
				.texOffs(254, 131).addBox(-3.5f, -11f, -6f, 7f, 22f, 12f, new CubeDeformation(-0.03f))
				.texOffs(294, 74).addBox(-3.5f, -12f, -3f, 7f, 24f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-13f, -12f, 8.5f));
		body.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(96, 107).addBox(-0.5f, 0f, -0.5f, 1f, 6f, 1f)
				.texOffs(100, 107).addBox(-4f, -1f, -4f, 8f, 1f, 8f), PartPose.offsetAndRotation(0f, -27f, -3.5f, 0.5585f, 0f, 0f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(74, 179).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(456, 50).addBox(-4f, -17f, -4f, 8f, 8f, 8f)
				.texOffs(146, 179).addBox(-4f, -18f, -4f, 8f, 4f, 8f, new CubeDeformation(0.5f))
				.texOffs(0, 192).addBox(-7f, -15f, -7f, 14f, 1f, 14f), PartPose.offset(0f, -20f, 6f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(98, 179).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.9425f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_gamba_destro", CubeListBuilder.create().texOffs(110, 179).addBox(-1.5f, -1f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(-2f, -1f, 0f, -1.3614f, 0f, -0.1396f));
		driver.addOrReplaceChild("driver_stinco_destro", CubeListBuilder.create().texOffs(74, 121).addBox(-1.5f, 0f, -1.4f, 3f, 7f, 3f)
				.texOffs(148, 107).addBox(-1.5f, 7f, -3.4f, 3f, 1f, 5f), PartPose.offset(-2.6f, -1.6f, -7f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(122, 179).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.9425f, 0f, -0.1222f));
		driver.addOrReplaceChild("driver_gamba_sinistro", CubeListBuilder.create().texOffs(134, 179).addBox(-1.5f, -1f, -1.5f, 3f, 8f, 3f), PartPose.offsetAndRotation(2f, -1f, 0f, -1.3614f, 0f, 0.1396f));
		driver.addOrReplaceChild("driver_stinco_sinistro", CubeListBuilder.create().texOffs(86, 121).addBox(-1.5f, 0f, -1.4f, 3f, 7f, 3f)
				.texOffs(164, 107).addBox(-1.5f, 7f, -3.4f, 3f, 1f, 5f), PartPose.offset(2.6f, -1.6f, -7f));
		PartDefinition rimorchio = body.addOrReplaceChild("rimorchio", CubeListBuilder.create().texOffs(0, 207).addBox(-1f, -1f, -1f, 2f, 2f, 16f)
				.texOffs(292, 131).addBox(-8f, -3f, 14f, 16f, 3f, 40f)
				.texOffs(0, 225).addBox(-14f, -4f, 14f, 28f, 1f, 40f)
				.texOffs(404, 131).addBox(-14f, -12f, 14f, 1f, 8f, 40f)
				.texOffs(404, 131).mirror().addBox(13f, -12f, 14f, 1f, 8f, 40f).mirror(false)
				.texOffs(180, 107).addBox(-13f, -12f, 14f, 26f, 8f, 1f)
				.texOffs(234, 107).addBox(-13f, -12f, 53f, 26f, 8f, 1f)
				.texOffs(132, 116).addBox(-3f, -4f, 54f, 6f, 4f, 0f), PartPose.offset(0f, -9f, 20f));
		rimorchio.addOrReplaceChild("rimorchio_ruota_s", CubeListBuilder.create().texOffs(366, 74).addBox(-2f, -7f, -7f, 4f, 14f, 14f)
				.texOffs(0, 266).addBox(-2f, -3f, -7f, 4f, 6f, 14f, new CubeDeformation(-0.03f))
				.texOffs(36, 266).addBox(-2f, -4f, -6f, 4f, 8f, 12f, new CubeDeformation(-0.03f))
				.texOffs(68, 266).addBox(-2f, -5f, -5f, 4f, 10f, 10f, new CubeDeformation(-0.03f))
				.texOffs(488, 50).addBox(-2f, -6f, -4f, 4f, 12f, 8f, new CubeDeformation(-0.03f))
				.texOffs(96, 266).addBox(-2f, -7f, -3f, 4f, 14f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(11.5f, 2f, 35f));
		rimorchio.addOrReplaceChild("rimorchio_ruota_d", CubeListBuilder.create().texOffs(402, 74).addBox(-2f, -7f, -7f, 4f, 14f, 14f)
				.texOffs(116, 266).addBox(-2f, -3f, -7f, 4f, 6f, 14f, new CubeDeformation(-0.03f))
				.texOffs(152, 266).addBox(-2f, -4f, -6f, 4f, 8f, 12f, new CubeDeformation(-0.03f))
				.texOffs(184, 266).addBox(-2f, -5f, -5f, 4f, 10f, 10f, new CubeDeformation(-0.03f))
				.texOffs(212, 266).addBox(-2f, -6f, -4f, 4f, 12f, 8f, new CubeDeformation(-0.03f))
				.texOffs(236, 266).addBox(-2f, -7f, -3f, 4f, 14f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-11.5f, 2f, 35f));
		rimorchio.addOrReplaceChild("carico_uva", CubeListBuilder.create().texOffs(56, 192).addBox(0f, -5f, -18f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(-12f, -5f, -18f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(0f, -5f, -9f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(-12f, -5f, -9f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(0f, -5f, 0f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(-12f, -5f, 0f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(0f, -5f, 9f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(-12f, -5f, 9f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(0f, -10f, -14f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(-12f, -10f, -14f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(0f, -10f, -5f, 12f, 5f, 9f)
				.texOffs(56, 192).addBox(-12f, -10f, -5f, 12f, 5f, 9f), PartPose.offset(0f, -4f, 34f));
		rimorchio.addOrReplaceChild("carico_olive", CubeListBuilder.create().texOffs(98, 192).addBox(0f, -5f, -18f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(-12f, -5f, -18f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(0f, -5f, -9f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(-12f, -5f, -9f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(0f, -5f, 0f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(-12f, -5f, 0f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(0f, -5f, 9f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(-12f, -5f, 9f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(0f, -10f, -14f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(-12f, -10f, -14f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(0f, -10f, -5f, 12f, 5f, 9f)
				.texOffs(98, 192).addBox(-12f, -10f, -5f, 12f, 5f, 9f), PartPose.offset(0f, -4f, 34f));
		rimorchio.addOrReplaceChild("carico_fieno", CubeListBuilder.create().texOffs(0, 286).addBox(0f, -9f, -18f, 13f, 9f, 12f)
				.texOffs(0, 286).addBox(-13f, -9f, -18f, 13f, 9f, 12f)
				.texOffs(0, 286).addBox(0f, -9f, -6f, 13f, 9f, 12f)
				.texOffs(0, 286).addBox(-13f, -9f, -6f, 13f, 9f, 12f)
				.texOffs(0, 286).addBox(0f, -9f, 6f, 13f, 9f, 12f)
				.texOffs(0, 286).addBox(-13f, -9f, 6f, 13f, 9f, 12f)
				.texOffs(0, 286).addBox(0f, -18f, -12f, 13f, 9f, 12f)
				.texOffs(0, 286).addBox(-13f, -18f, -12f, 13f, 9f, 12f)
				.texOffs(0, 286).addBox(0f, -18f, 0f, 13f, 9f, 12f)
				.texOffs(0, 286).addBox(-13f, -18f, 0f, 13f, 9f, 12f), PartPose.offset(0f, -4f, 34f));
		return LayerDefinition.create(mesh, 512, 512);
	}

	public static LayerDefinition cisterna() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 88).addBox(-12f, -15f, -64f, 24f, 6f, 126f)
				.texOffs(0, 220).addBox(-19f, -54f, -66f, 38f, 40f, 28f)
				.texOffs(0, 288).addBox(-19f, -16f, -68f, 38f, 6f, 3f)
				.texOffs(0, 297).addBox(20f, -48f, -64f, 3f, 10f, 2f)
				.texOffs(0, 309).addBox(19f, -45f, -64f, 2f, 1f, 1f)
				.texOffs(10, 297).addBox(-23f, -48f, -64f, 3f, 10f, 2f)
				.texOffs(6, 309).addBox(-21f, -45f, -64f, 2f, 1f, 1f)
				.texOffs(300, 88).addBox(-18f, -44f, -34f, 36f, 20f, 98f)
				.texOffs(568, 88).addBox(-15f, -48f, -34f, 30f, 28f, 96f)
				.texOffs(0, 311).addBox(-11f, -51f, -34f, 22f, 34f, 94f)
				.texOffs(0, 439).addBox(-4f, -52f, -26f, 8f, 1f, 82f)
				.texOffs(20, 297).addBox(-4f, -55f, 6f, 8f, 3f, 8f)
				.texOffs(180, 439).addBox(-15f, -19f, -20f, 30f, 5f, 68f)
				.texOffs(0, 522).addBox(-14f, -53f, 64.6f, 6f, 36f, 1f)
				.texOffs(132, 220).addBox(19f, -15f, -20f, 1f, 6f, 44f)
				.texOffs(222, 220).addBox(-20f, -15f, -20f, 1f, 6f, 44f)
				.texOffs(0, 559).addBox(-18f, -12f, 64f, 36f, 3f, 2f)
				.texOffs(76, 559).addBox(13f, -16f, 64.5f, 5f, 3f, 1f)
				.texOffs(88, 559).addBox(-18f, -16f, 64.5f, 5f, 3f, 1f)
				.texOffs(82, 288).addBox(-3f, -19f, 64f, 6f, 5f, 3f)
				.texOffs(100, 559).addBox(-3f, -18f, 67f, 6f, 2f, 1f)
				.texOffs(268, 32).addBox(-18f, -24f, 20f, 5f, 9f, 14f)
				.texOffs(44, 56).addBox(-18f, -17f, -30f, 6f, 7f, 18f)
				.texOffs(100, 288).addBox(-7f, -57f, -56f, 14f, 3f, 5f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(44, 0).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(88, 0).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(128, 0).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(164, 0).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(196, 0).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, -50f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(220, 0).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(264, 0).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(308, 0).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(348, 0).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(384, 0).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(416, 0).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, -50f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(440, 0).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(484, 0).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(528, 0).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(568, 0).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(604, 0).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(636, 0).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, 34f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(660, 0).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(704, 0).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(748, 0).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(788, 0).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(824, 0).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(856, 0).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, 34f));
		body.addOrReplaceChild("wheel_rl2", CubeListBuilder.create().texOffs(880, 0).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(924, 0).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(968, 0).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(0, 32).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(36, 32).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(68, 32).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, 51f));
		body.addOrReplaceChild("wheel_rr2", CubeListBuilder.create().texOffs(0, 56).addBox(-3f, -8f, -8f, 6f, 16f, 16f)
				.texOffs(92, 32).addBox(-3f, -3f, -8f, 6f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(136, 32).addBox(-3f, -5f, -7f, 6f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(176, 32).addBox(-3f, -6f, -6f, 6f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(212, 32).addBox(-3f, -7f, -5f, 6f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(244, 32).addBox(-3f, -8f, -3f, 6f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, 51f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(0, 564).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(306, 32).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(9f, -27f, -54f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(52, 297).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.8727f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(64, 297).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.8727f, 0f, -0.1222f));
		return LayerDefinition.create(mesh, 1024, 640);
	}

	public static LayerDefinition fuoristrada() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 42).addBox(-11f, -10f, -40f, 22f, 4f, 80f)
				.texOffs(0, 126).addBox(-14f, -20f, -42f, 28f, 10f, 18f)
				.texOffs(0, 154).addBox(-14f, -20f, -24f, 28f, 10f, 26f)
				.texOffs(108, 154).addBox(-13f, -30f, -21f, 26f, 10f, 22f)
				.texOffs(0, 190).addBox(-14f, -11f, -44f, 28f, 5f, 3f)
				.texOffs(62, 190).addBox(-14f, -10f, 39f, 28f, 4f, 2f)
				.texOffs(0, 198).addBox(-5f, -9f, 41f, 10f, 2f, 0f)
				.texOffs(0, 200).addBox(15f, -24f, -21f, 2f, 4f, 1f)
				.texOffs(6, 200).addBox(-17f, -24f, -21f, 2f, 4f, 1f)
				.texOffs(0, 205).addBox(-13f, -12f, 2f, 26f, 2f, 36f)
				.texOffs(0, 243).addBox(12f, -20f, 2f, 2f, 10f, 37f)
				.texOffs(78, 243).addBox(-14f, -20f, 2f, 2f, 10f, 37f)
				.texOffs(0, 290).addBox(-12f, -20f, 37f, 24f, 9f, 2f)
				.texOffs(52, 290).addBox(-12f, -21f, 2f, 24f, 9f, 1f)
				.texOffs(204, 154).addBox(-10f, -25f, 5f, 20f, 13f, 18f)
				.texOffs(92, 126).addBox(-8f, -24f, 25f, 16f, 11f, 10f)
				.texOffs(56, 24).addBox(-12f, -19f, 27f, 3f, 6f, 7f)
				.texOffs(76, 24).addBox(-3f, -19f, 6f, 12f, 7f, 10f)
				.texOffs(120, 24).addBox(-10f, -21f, 8f, 5f, 9f, 7f)
				.texOffs(144, 24).addBox(-3f, -15f, 24f, 9f, 3f, 9f)
				.texOffs(122, 190).addBox(-6f, -33f, -14f, 12f, 3f, 4f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f)
				.texOffs(34, 0).addBox(-2.5f, -2f, -6f, 5f, 4f, 12f, new CubeDeformation(-0.03f))
				.texOffs(68, 0).addBox(-2.5f, -4f, -5f, 5f, 8f, 10f, new CubeDeformation(-0.03f))
				.texOffs(98, 0).addBox(-2.5f, -5f, -4f, 5f, 10f, 8f, new CubeDeformation(-0.03f))
				.texOffs(124, 0).addBox(-2.5f, -6f, -2f, 5f, 12f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13f, -6f, -25f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(142, 0).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f)
				.texOffs(176, 0).addBox(-2.5f, -2f, -6f, 5f, 4f, 12f, new CubeDeformation(-0.03f))
				.texOffs(210, 0).addBox(-2.5f, -4f, -5f, 5f, 8f, 10f, new CubeDeformation(-0.03f))
				.texOffs(240, 0).addBox(-2.5f, -5f, -4f, 5f, 10f, 8f, new CubeDeformation(-0.03f))
				.texOffs(266, 0).addBox(-2.5f, -6f, -2f, 5f, 12f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13f, -6f, -25f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(284, 0).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f)
				.texOffs(318, 0).addBox(-2.5f, -2f, -6f, 5f, 4f, 12f, new CubeDeformation(-0.03f))
				.texOffs(352, 0).addBox(-2.5f, -4f, -5f, 5f, 8f, 10f, new CubeDeformation(-0.03f))
				.texOffs(382, 0).addBox(-2.5f, -5f, -4f, 5f, 10f, 8f, new CubeDeformation(-0.03f))
				.texOffs(408, 0).addBox(-2.5f, -6f, -2f, 5f, 12f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13f, -6f, 25f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(426, 0).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f)
				.texOffs(460, 0).addBox(-2.5f, -2f, -6f, 5f, 4f, 12f, new CubeDeformation(-0.03f))
				.texOffs(0, 24).addBox(-2.5f, -4f, -5f, 5f, 8f, 10f, new CubeDeformation(-0.03f))
				.texOffs(30, 24).addBox(-2.5f, -5f, -4f, 5f, 10f, 8f, new CubeDeformation(-0.03f))
				.texOffs(494, 0).addBox(-2.5f, -6f, -2f, 5f, 12f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13f, -6f, 25f));
		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(180, 24).addBox(-4f, -9f, -2f, 8f, 9f, 4f)
				.texOffs(204, 24).addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.offset(6f, -13f, -9f));
		driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(236, 24).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(-5f, -8f, 0f, -0.9425f, 0f, 0.1222f));
		driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(248, 24).addBox(-1.5f, -0.5f, -1.5f, 3f, 9f, 3f), PartPose.offsetAndRotation(5f, -8f, 0f, -0.9425f, 0f, -0.1222f));
		return LayerDefinition.create(mesh, 512, 512);
	}
}
