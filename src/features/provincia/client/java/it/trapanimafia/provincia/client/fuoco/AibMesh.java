package it.trapanimafia.provincia.client.fuoco;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * What flies over the fires, as the Blockbench MCP exports it from art/blockbench/aib, eight pixels to the metre. Written by tools/gen_aib.py: change it there.
 */
public final class AibMesh {
	private AibMesh() {
	}

	public static LayerDefinition elicottero() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-7f, -7f, -20f, 14f, 17f, 28f)
				.texOffs(0, 45).addBox(-6f, -1f, -25f, 12f, 11f, 5f)
				.texOffs(0, 61).addBox(-5f, 10f, -18f, 10f, 2f, 26f)
				.texOffs(72, 61).addBox(-5f, -13f, -8f, 10f, 6f, 20f)
				.texOffs(0, 89).addBox(-2f, -12f, 12f, 4f, 3f, 4f)
				.texOffs(132, 61).addBox(-4f, -6f, 8f, 8f, 11f, 12f)
				.texOffs(84, 0).addBox(-2f, -5f, 20f, 4f, 5f, 34f)
				.texOffs(172, 61).addBox(-0.5f, -16f, 50f, 1f, 16f, 8f)
				.texOffs(34, 45).addBox(-0.5f, 0f, 50f, 1f, 6f, 5f)
				.texOffs(16, 89).addBox(-9f, -3f, 42f, 18f, 1f, 5f)
				.texOffs(62, 89).addBox(-1f, -18f, -1f, 2f, 5f, 2f)
				.texOffs(160, 0).addBox(-9.5f, 17f, -20f, 1f, 1f, 34f)
				.texOffs(70, 89).addBox(-9.5f, 11f, -10f, 1f, 6f, 1f)
				.texOffs(0, 96).addBox(-9f, 11f, -10f, 5f, 1f, 1f)
				.texOffs(74, 89).addBox(-9.5f, 11f, 4f, 1f, 6f, 1f)
				.texOffs(12, 96).addBox(-9f, 11f, 4f, 5f, 1f, 1f)
				.texOffs(230, 0).addBox(8.5f, 17f, -20f, 1f, 1f, 34f)
				.texOffs(78, 89).addBox(8.5f, 11f, -10f, 1f, 6f, 1f)
				.texOffs(24, 96).addBox(4f, 11f, -10f, 5f, 1f, 1f)
				.texOffs(82, 89).addBox(8.5f, 11f, 4f, 1f, 6f, 1f)
				.texOffs(36, 96).addBox(4f, 11f, 4f, 5f, 1f, 1f)
				.texOffs(0, 98).addBox(-1f, -14f, 6f, 2f, 1f, 2f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("rotore", CubeListBuilder.create().texOffs(0, 101).addBox(-44f, -1f, -1.5f, 88f, 1f, 3f)
				.texOffs(0, 105).addBox(-1.5f, -1f, -44f, 3f, 1f, 88f)
				.texOffs(86, 89).addBox(-2f, -2f, -2f, 4f, 3f, 4f), PartPose.offset(0f, -18f, 0f));
		body.addOrReplaceChild("rotore_coda", CubeListBuilder.create().texOffs(46, 45).addBox(-1f, -7f, -1f, 1f, 14f, 2f), PartPose.offset(-2f, -10f, 54f));
		body.addOrReplaceChild("cavo", CubeListBuilder.create().texOffs(182, 105).addBox(-0.5f, 0f, -0.5f, 1f, 64f, 1f)
				.texOffs(190, 61).addBox(-5f, 65f, -5f, 10f, 11f, 10f)
				.texOffs(48, 96).addBox(-5f, 64f, -0.5f, 10f, 1f, 1f), PartPose.offset(0f, 12f, 0f));
		return LayerDefinition.create(mesh, 512, 256);
	}

	public static LayerDefinition anfibio() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -14f, -48f, 20f, 26f, 84f)
				.texOffs(0, 110).addBox(-8f, -10f, -62f, 16f, 20f, 14f)
				.texOffs(0, 144).addBox(-5f, -6f, -70f, 10f, 13f, 8f)
				.texOffs(0, 165).addBox(-8f, -20f, -46f, 16f, 6f, 16f)
				.texOffs(0, 187).addBox(-5f, 12f, -44f, 10f, 4f, 60f)
				.texOffs(0, 251).addBox(-7f, -14f, 36f, 14f, 18f, 22f)
				.texOffs(72, 251).addBox(-4f, -14f, 58f, 8f, 12f, 24f)
				.texOffs(140, 187).addBox(-1.5f, -44f, 60f, 3f, 30f, 20f)
				.texOffs(36, 144).addBox(-38f, -34f, 62f, 76f, 2f, 13f)
				.texOffs(60, 110).addBox(-112f, -23f, -20f, 224f, 3f, 24f)
				.texOffs(0, 291).addBox(-39f, -26f, -38f, 10f, 10f, 32f)
				.texOffs(556, 110).addBox(-95f, -12f, -20f, 6f, 6f, 22f)
				.texOffs(214, 144).addBox(-93f, -20f, -14f, 2f, 8f, 8f)
				.texOffs(54, 333).addBox(-113f, -22f, -16f, 1f, 1f, 2f)
				.texOffs(84, 291).addBox(29f, -26f, -38f, 10f, 10f, 32f)
				.texOffs(618, 110).addBox(89f, -12f, -20f, 6f, 6f, 22f)
				.texOffs(234, 144).addBox(91f, -20f, -14f, 2f, 8f, 8f)
				.texOffs(114, 333).addBox(112f, -22f, -16f, 1f, 1f, 2f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("elica_destro", CubeListBuilder.create().texOffs(612, 110).addBox(-1f, -13f, -0.5f, 2f, 26f, 1f)
				.texOffs(0, 333).addBox(-13f, -1f, -0.5f, 26f, 2f, 1f)
				.texOffs(0, 336).addBox(-1.5f, -1.5f, -3f, 3f, 3f, 4f), PartPose.offset(-34f, -21f, -39f));
		body.addOrReplaceChild("elica_sinistro", CubeListBuilder.create().texOffs(674, 110).addBox(-1f, -13f, -0.5f, 2f, 26f, 1f)
				.texOffs(60, 333).addBox(-13f, -1f, -0.5f, 26f, 2f, 1f)
				.texOffs(14, 336).addBox(-1.5f, -1.5f, -3f, 3f, 3f, 4f), PartPose.offset(34f, -21f, -39f));
		return LayerDefinition.create(mesh, 1024, 512);
	}
}
