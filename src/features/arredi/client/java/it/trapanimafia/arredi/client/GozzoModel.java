package it.trapanimafia.arredi.client;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.object.boat.AbstractBoatModel;
import net.minecraft.client.renderer.entity.state.BoatRenderState;

/**
 * The gozzo (E-57) of art/blockbench/arredi/gozzo.bbmodel, its bow towards +x as the boats of the game: two strakes of
 * planks to a side, closed at the ends on their stems, the gunwale, the decked ends, three thwarts; and the oars, which the
 * game moves.
 */
final class GozzoModel extends AbstractBoatModel {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("gozzo"), "main");
	static final ModelLayerLocation WATER = new ModelLayerLocation(TrapaniIds.id("gozzo"), "water_patch");

	GozzoModel(ModelPart root) {
		super(root);
	}

	/** One of the signs of the bow, or none: only the boat made for somebody has it (phase 25 [IT-46]). */
	@Override
	public void setupAnim(BoatRenderState state) {
		super.setupAnim(state);
		ModelPart hull = root().getChild("scafo");
		for (int k = 1; hull.hasChild("segno_" + k); k++) {
			hull.getChild("segno_" + k).visible = state instanceof GozzoState g && g.segno == k;
		}
	}

	static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// the heights of the project grow upwards from the keel; here they go down, the keel four pixels under the axis
		PartDefinition hull = root.addOrReplaceChild("scafo", CubeListBuilder.create()
				.texOffs(0, 32).addBox(-21, -2, -10, 42, 1, 20).texOffs(0, 32).addBox(21, -2, -7, 5, 1, 14).texOffs(0, 32).addBox(-26, -2, -7, 5, 1, 14)
				.texOffs(0, 32).addBox(26, -2, -4, 5, 1, 8).texOffs(0, 32).addBox(-31, -2, -4, 5, 1, 8)
				.texOffs(0, 6).addBox(-22, -7, 10, 44, 6, 2).texOffs(0, 6).addBox(-22, -7, -12, 44, 6, 2)
				.texOffs(0, 0).addBox(-22, -14, 12, 44, 7, 2).texOffs(0, 0).addBox(-22, -14, -14, 44, 7, 2)
				.texOffs(100, 64).addBox(38, -20, -1, 3, 19, 2).texOffs(100, 64).addBox(-41, -17, -1, 3, 16, 2)
				.texOffs(0, 84).addBox(-22, -15, 11, 44, 1, 4).texOffs(0, 84).addBox(-22, -15, -15, 44, 1, 4)
				.texOffs(0, 96).addBox(20, -13, -10, 5, 1, 20).texOffs(0, 96).addBox(25, -13, -6, 6, 1, 12).texOffs(0, 96).addBox(31, -13, -2, 6, 1, 4)
				.texOffs(0, 96).addBox(-31, -13, -6, 6, 1, 12)
				.texOffs(0, 64).addBox(-22, -11, -12, 7, 2, 24).texOffs(62, 64).addBox(-5, -11, -12, 6, 2, 24).texOffs(0, 64).addBox(11, -11, -12, 5, 2, 24),
				PartPose.offset(0, 5, 0));
		for (int end = -1; end <= 1; end += 2) {
			for (int side = -1; side <= 1; side += 2) {
				String name = (end > 0 ? "prua" : "poppa") + (side > 0 ? "_sinistra" : "_destra");
				hull.addOrReplaceChild(name + "_alta", CubeListBuilder.create().texOffs(40, 0).addBox(end > 0 ? 0 : -23, -8, -1, 23, 8, 2),
						PartPose.offsetAndRotation(22 * end, -7, 13 * side, 0, end * side * 0.6196f, 0));
				hull.addOrReplaceChild(name + "_bassa", CubeListBuilder.create().texOffs(40, 6).addBox(end > 0 ? 0 : -19, -6, -1, 19, 6, 2),
						PartPose.offsetAndRotation(22 * end, -1, 11 * side, 0, end * side * 0.6283f, 0));
			}
		}
		for (int side = -1; side <= 1; side += 2) {
			root.addOrReplaceChild(side > 0 ? "left_paddle" : "right_paddle", CubeListBuilder.create().texOffs(0, 64).addBox(-0.7f, 0, -9, 1.4f, 1.4f, 34)
					.texOffs(80, 64).addBox(-0.5f, -2, 23, 1, 5, 11), PartPose.offsetAndRotation(-2, -11, 13 * side, 0, side > 0 ? 0 : (float) Math.PI, 0.19635f));
		}
		return LayerDefinition.create(mesh, 128, 128);
	}

	/** What keeps the sea out of the hull: boxes as wide as its inside, up to the gunwale, that only the water sees. */
	static LayerDefinition water() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("water_patch", CubeListBuilder.create().texOffs(0, 0).addBox(-22, -8, -12, 44, 11, 24).addBox(22, -8, -8, 6, 11, 16)
				.addBox(28, -8, -4, 6, 11, 8).addBox(-28, -8, -8, 6, 11, 16).addBox(-34, -8, -4, 6, 11, 8), PartPose.ZERO);
		return LayerDefinition.create(mesh, 0, 0);
	}
}
