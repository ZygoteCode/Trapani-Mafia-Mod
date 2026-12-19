package it.trapanimafia.personaggi.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The basket and its rope as the Blockbench MCP exports them from art/blockbench/personaggi/panaru_corda.bbmodel. Written by
 * tools/gen_panaru.py: change them there.
 */
public final class PanaruMesh {
	private PanaruMesh() {
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition cesto = root.addOrReplaceChild("cesto", CubeListBuilder.create().texOffs(0, 0).addBox(-6f, 8f, -6f, 12f, 6f, 12f)
				.texOffs(0, 18).addBox(-5f, 12f, -5f, 10f, 1f, 10f)
				.texOffs(48, 0).addBox(-6f, 8f, -6f, 12f, 1f, 12f, new CubeDeformation(0.35f))
				.texOffs(40, 18).addBox(-5f, 9f, -5f, 10f, 1f, 10f, new CubeDeformation(-0.05f))
				.texOffs(80, 18).addBox(5f, 0f, -1f, 1f, 8f, 2f, new CubeDeformation(-0.1f))
				.texOffs(86, 18).addBox(-6f, 0f, -1f, 1f, 8f, 2f, new CubeDeformation(-0.1f))
				.texOffs(0, 29).addBox(-6f, 0f, -1f, 12f, 1f, 2f), PartPose.offset(0f, 10f, 0f));
		cesto.addOrReplaceChild("biglietto", CubeListBuilder.create().texOffs(0, 32).addBox(-3f, -4f, -4f, 6f, 5f, 0f), PartPose.offset(0f, 8f, 0f));
		cesto.addOrReplaceChild("roba", CubeListBuilder.create().texOffs(92, 18).addBox(-4f, -3f, -2f, 8f, 3f, 5f)
				.texOffs(0, 37).addBox(-2f, -4f, -5f, 4f, 4f, 3f), PartPose.offset(0f, 9f, 0f));
		root.addOrReplaceChild("corda", CubeListBuilder.create().texOffs(96, 0).addBox(-0.5f, -16f, -0.5f, 1f, 16f, 1f, new CubeDeformation(-0.2f)), PartPose.offset(0f, 10f, 0f));
		return LayerDefinition.create(mesh, 128, 64);
	}
}
