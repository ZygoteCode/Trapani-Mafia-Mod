package it.trapanimafia.residents.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The body of the citizens as the Blockbench MCP exports it from art/blockbench/personaggi/cittadino.bbmodel: the player's parts with
 * their names, and what one citizen has and another has not. Written by tools/gen_cittadino.py: change it there.
 */
public final class CittadinoMesh {
	private CittadinoMesh() {
	}

	public static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -8f, -4f, 8f, 8f, 8f), PartPose.offset(0f, 0f, 0f));
		head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0).addBox(-4f, -8f, -4f, 8f, 8f, 8f, new CubeDeformation(0.5f)), PartPose.offset(0f, 0f, 0f));
		head.addOrReplaceChild("orecchie", CubeListBuilder.create().texOffs(116, 31).addBox(-4.9f, -6f, -0.6f, 1f, 3f, 2f, new CubeDeformation(-0.2f))
				.texOffs(116, 31).mirror().addBox(3.9f, -6f, -0.6f, 1f, 3f, 2f, new CubeDeformation(-0.2f)).mirror(false), PartPose.offset(0f, 0f, 0f));
		head.addOrReplaceChild("naso", CubeListBuilder.create().texOffs(110, 31).addBox(-1f, -4f, -4.75f, 2f, 2f, 1f, new CubeDeformation(-0.12f)), PartPose.offset(0f, 0f, 0f));
		head.addOrReplaceChild("naso_grande", CubeListBuilder.create().texOffs(96, 31).addBox(-1f, -4.9f, -5.8f, 2f, 3f, 2f, new CubeDeformation(-0.1f)), PartPose.offset(0f, 0f, 0f));
		head.addOrReplaceChild("naso_lungo", CubeListBuilder.create().texOffs(104, 31).addBox(-0.5f, -4.8f, -5.7f, 1f, 3f, 2f, new CubeDeformation(0.08f)), PartPose.offset(0f, 0f, 0f));
		head.addOrReplaceChild("chioma", CubeListBuilder.create().texOffs(102, 0).addBox(-4f, -0.6f, 3.2f, 8f, 6f, 1f, new CubeDeformation(0.2f)), PartPose.offset(0f, 0f, 0f));
		head.addOrReplaceChild("cotonatura", CubeListBuilder.create().texOffs(64, 13).addBox(-4.5f, -9.6f, -4.5f, 9f, 3f, 9f, new CubeDeformation(0.1f)), PartPose.offset(0f, 0f, 0f));
		head.addOrReplaceChild("crocchia", CubeListBuilder.create().texOffs(86, 31).addBox(-1.5f, -7.6f, 4.1f, 3f, 3f, 2f, new CubeDeformation(0.1f)), PartPose.offset(0f, 0f, 0f));
		head.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(78, 31).addBox(-1f, -0.3f, -0.4f, 2f, 7f, 2f), PartPose.offsetAndRotation(0f, -6.5f, 4.5f, 0.2094f, 0f, 0f));
		head.addOrReplaceChild("trecce", CubeListBuilder.create().texOffs(100, 13).addBox(-4.9f, -1.4f, 1.6f, 2f, 7f, 2f, new CubeDeformation(-0.15f))
				.texOffs(100, 13).mirror().addBox(2.9f, -1.4f, 1.6f, 2f, 7f, 2f, new CubeDeformation(-0.15f)).mirror(false), PartPose.offset(0f, 0f, 0f));
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4f, 0f, -2f, 8f, 12f, 4f), PartPose.offset(0f, 0f, 0f));
		body.addOrReplaceChild("jacket", CubeListBuilder.create().texOffs(16, 32).addBox(-4f, 0f, -2f, 8f, 12f, 4f, new CubeDeformation(0.25f)), PartPose.offset(0f, 0f, 0f));
		body.addOrReplaceChild("pancia", CubeListBuilder.create().texOffs(18, 23).addBox(-4f, 5f, -3.3f, 8f, 6f, 2f, new CubeDeformation(-0.02f)), PartPose.offset(0f, 0f, 0f));
		body.addOrReplaceChild("pancia_giacca", CubeListBuilder.create().texOffs(18, 39).addBox(-4f, 5f, -3.3f, 8f, 6f, 2f, new CubeDeformation(0.22f)), PartPose.offset(0f, 0f, 0f));
		body.addOrReplaceChild("sciarpa", CubeListBuilder.create().texOffs(64, 25).addBox(-4f, -0.3f, -2f, 8f, 2f, 4f, new CubeDeformation(0.7f)), PartPose.offset(0f, 0f, 0f));
		body.addOrReplaceChild("cappuccio", CubeListBuilder.create().texOffs(88, 25).addBox(-3.5f, 0f, 2f, 7f, 3f, 2f, new CubeDeformation(0.2f)), PartPose.offset(0f, 0f, 0f));
		body.addOrReplaceChild("zaino", CubeListBuilder.create().texOffs(84, 0).addBox(-3f, 2.4f, 2.3f, 6f, 8f, 3f), PartPose.offset(0f, 0f, 0f));
		body.addOrReplaceChild("borsa", CubeListBuilder.create().texOffs(64, 31).addBox(4.2f, 11.4f, -2.5f, 2f, 4f, 5f), PartPose.offset(0f, 0f, 0f));
		body.addOrReplaceChild("fondina", CubeListBuilder.create().texOffs(64, 40).addBox(-6.05f, 10.6f, -1.7f, 2f, 6f, 3f, new CubeDeformation(-0.12f)), PartPose.offset(0f, 0f, 0f));
		PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3f, -2f, -2f, 4f, 12f, 4f), PartPose.offset(-5f, 2f, 0f));
		rightArm.addOrReplaceChild("right_sleeve", CubeListBuilder.create().texOffs(40, 32).addBox(-3f, -2f, -2f, 4f, 12f, 4f, new CubeDeformation(0.25f)), PartPose.offset(0f, 0f, 0f));
		PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 48).addBox(-1f, -2f, -2f, 4f, 12f, 4f), PartPose.offset(5f, 2f, 0f));
		leftArm.addOrReplaceChild("left_sleeve", CubeListBuilder.create().texOffs(48, 48).addBox(-1f, -2f, -2f, 4f, 12f, 4f, new CubeDeformation(0.25f)), PartPose.offset(0f, 0f, 0f));
		PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2f, 0f, -2f, 4f, 12f, 4f), PartPose.offset(-1.9f, 12f, 0f));
		rightLeg.addOrReplaceChild("right_pants", CubeListBuilder.create().texOffs(0, 32).addBox(-2f, 0f, -2f, 4f, 12f, 4f, new CubeDeformation(0.25f)), PartPose.offset(0f, 0f, 0f));
		PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(16, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f), PartPose.offset(1.9f, 12f, 0f));
		leftLeg.addOrReplaceChild("left_pants", CubeListBuilder.create().texOffs(0, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f, new CubeDeformation(0.25f)), PartPose.offset(0f, 0f, 0f));
		root.addOrReplaceChild("gonna_davanti", CubeListBuilder.create().texOffs(64, 0).addBox(-4f, 0f, -2f, 8f, 11f, 2f, new CubeDeformation(0.4f)), PartPose.offset(0f, 12f, 0f));
		root.addOrReplaceChild("gonna_dietro", CubeListBuilder.create().texOffs(64, 0).addBox(-4f, 0f, 0f, 8f, 11f, 2f, new CubeDeformation(0.4f)), PartPose.offset(0f, 12f, 0f));
		return LayerDefinition.create(mesh, 128, 64);
	}
}
