package it.trapanimafia.world.client.treno;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The geometry of the regional train, as the Blockbench MCP exports it from art/blockbench/treni. Written by tools/gen_treno.py: do not change it by hand.
 */
public final class TrenoMesh {
	private TrenoMesh() {
	}

	public static LayerDefinition carrozza() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(96, 76).addBox(-9f, -5f, -86f, 18f, 4f, 28f)
				.texOffs(96, 172).addBox(-9f, -7f, -84.5f, 2f, 7f, 7f)
				.texOffs(96, 172).mirror().addBox(7f, -7f, -84.5f, 2f, 7f, 7f).mirror(false)
				.texOffs(114, 172).addBox(-9f, -7f, -66.5f, 2f, 7f, 7f)
				.texOffs(114, 172).mirror().addBox(7f, -7f, -66.5f, 2f, 7f, 7f).mirror(false)
				.texOffs(96, 76).addBox(-9f, -5f, 58f, 18f, 4f, 28f)
				.texOffs(132, 172).addBox(-9f, -7f, 59.5f, 2f, 7f, 7f)
				.texOffs(132, 172).mirror().addBox(7f, -7f, 59.5f, 2f, 7f, 7f).mirror(false)
				.texOffs(150, 172).addBox(-9f, -7f, 77.5f, 2f, 7f, 7f)
				.texOffs(150, 172).mirror().addBox(7f, -7f, 77.5f, 2f, 7f, 7f).mirror(false)
				.texOffs(0, 199).addBox(-8f, -6f, -40f, 16f, 3f, 80f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("cassa", CubeListBuilder.create().texOffs(0, 0).addBox(-12f, -30f, -104f, 1f, 24f, 52f)
				.texOffs(0, 0).mirror().addBox(11f, -30f, -104f, 1f, 24f, 52f).mirror(false)
				.texOffs(106, 0).addBox(-12f, -30f, -52f, 1f, 24f, 52f)
				.texOffs(106, 0).mirror().addBox(11f, -30f, -52f, 1f, 24f, 52f).mirror(false)
				.texOffs(212, 0).addBox(-12f, -30f, 0f, 1f, 24f, 52f)
				.texOffs(212, 0).mirror().addBox(11f, -30f, 0f, 1f, 24f, 52f).mirror(false)
				.texOffs(318, 0).addBox(-12f, -30f, 52f, 1f, 24f, 52f)
				.texOffs(318, 0).mirror().addBox(11f, -30f, 52f, 1f, 24f, 52f).mirror(false)
				.texOffs(424, 0).addBox(-11f, -9f, -104f, 22f, 1f, 52f)
				.texOffs(572, 0).addBox(-12f, -31f, -104f, 24f, 1f, 52f)
				.texOffs(0, 76).addBox(-2f, -30f, -100f, 4f, 1f, 44f)
				.texOffs(424, 0).addBox(-11f, -9f, -52f, 22f, 1f, 52f)
				.texOffs(572, 0).addBox(-12f, -31f, -52f, 24f, 1f, 52f)
				.texOffs(0, 76).addBox(-2f, -30f, -48f, 4f, 1f, 44f)
				.texOffs(424, 0).addBox(-11f, -9f, 0f, 22f, 1f, 52f)
				.texOffs(572, 0).addBox(-12f, -31f, 0f, 24f, 1f, 52f)
				.texOffs(0, 76).addBox(-2f, -30f, 4f, 4f, 1f, 44f)
				.texOffs(424, 0).addBox(-11f, -9f, 52f, 22f, 1f, 52f)
				.texOffs(572, 0).addBox(-12f, -31f, 52f, 24f, 1f, 52f)
				.texOffs(0, 76).addBox(-2f, -30f, 56f, 4f, 1f, 44f)
				.texOffs(0, 121).addBox(-7f, -34f, -50f, 14f, 3f, 22f)
				.texOffs(0, 121).addBox(-7f, -34f, 30f, 14f, 3f, 22f)
				.texOffs(72, 121).addBox(-12f, -30f, 104f, 24f, 24f, 1f)
				.texOffs(0, 146).addBox(-12f, -30f, -106f, 24f, 24f, 2f)
				.texOffs(122, 121).addBox(-12f, -28f, -108f, 24f, 22f, 2f)
				.texOffs(174, 121).addBox(-12f, -25f, -110f, 24f, 19f, 2f)
				.texOffs(226, 121).addBox(-12f, -22f, -112f, 24f, 16f, 2f)
				.texOffs(0, 172).addBox(-11f, -20f, -114f, 22f, 14f, 2f)
				.texOffs(48, 172).addBox(-11f, -18f, -116f, 22f, 12f, 2f)
				.texOffs(0, 188).addBox(-6f, -25f, -107f, 12f, 2f, 1f)
				.texOffs(0, 191).addBox(-11f, -12f, -78f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(-11f, -17f, -74f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(2f, -12f, -78f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(2f, -17f, -74f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(-11f, -12f, -46f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(-11f, -17f, -42f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(2f, -12f, -46f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(2f, -17f, -42f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(-11f, -12f, -30f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(-11f, -17f, -26f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(2f, -12f, -30f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(2f, -17f, -26f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(-11f, -12f, -14f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(-11f, -17f, -10f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(2f, -12f, -14f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(2f, -17f, -10f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(-11f, -12f, 2f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(-11f, -17f, 6f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(2f, -12f, 2f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(2f, -17f, 6f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(-11f, -12f, 18f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(-11f, -17f, 22f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(2f, -12f, 18f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(2f, -17f, 22f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(-11f, -12f, 34f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(-11f, -17f, 38f, 9f, 5f, 1f)
				.texOffs(0, 191).addBox(2f, -12f, 34f, 9f, 3f, 5f)
				.texOffs(28, 191).addBox(2f, -17f, 38f, 9f, 5f, 1f), PartPose.offset(0f, 0f, 0f));
		return LayerDefinition.create(mesh, 1024, 512);
	}
}
