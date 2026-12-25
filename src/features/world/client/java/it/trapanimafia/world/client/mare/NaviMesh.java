package it.trapanimafia.world.client.mare;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The geometry of the ships, as the Blockbench MCP exports it from art/blockbench/navi. Written by tools/gen_navi.py: do not change it by hand.
 */
public final class NaviMesh {
	private NaviMesh() {
	}

	public static LayerDefinition crociera() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-40f, -28f, -196f, 1f, 50f, 119f)
				.texOffs(0, 0).mirror().addBox(39f, -28f, -196f, 1f, 50f, 119f).mirror(false)
				.texOffs(240, 0).addBox(-40f, -28f, -77f, 1f, 50f, 119f)
				.texOffs(240, 0).mirror().addBox(39f, -28f, -77f, 1f, 50f, 119f).mirror(false)
				.texOffs(480, 0).addBox(-40f, -28f, 42f, 1f, 50f, 119f)
				.texOffs(480, 0).mirror().addBox(39f, -28f, 42f, 1f, 50f, 119f).mirror(false)
				.texOffs(720, 0).addBox(-40f, -28f, 161f, 1f, 50f, 119f)
				.texOffs(720, 0).mirror().addBox(39f, -28f, 161f, 1f, 50f, 119f).mirror(false)
				.texOffs(0, 169).addBox(-39f, -27f, -196f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, -162f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, -128f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, -94f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, -60f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, -26f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, 8f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, 42f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, 76f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, 110f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, 144f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, 178f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, 212f, 78f, 1f, 34f)
				.texOffs(0, 169).addBox(-39f, -27f, 246f, 78f, 1f, 34f)
				.texOffs(0, 269).addBox(-39f, -28f, -205f, 78f, 1f, 9f)
				.texOffs(174, 269).addBox(-38f, -28f, -214f, 76f, 1f, 9f)
				.texOffs(344, 269).addBox(-36.5f, -28f, -223f, 73f, 1f, 9f)
				.texOffs(508, 269).addBox(-35.5f, -28f, -232f, 71f, 1f, 9f)
				.texOffs(668, 269).addBox(-32.5f, -28f, -241f, 65f, 1f, 9f)
				.texOffs(816, 269).addBox(-29f, -28f, -250f, 58f, 1f, 9f)
				.texOffs(0, 279).addBox(-25.5f, -28f, -259f, 51f, 1f, 9f)
				.texOffs(120, 279).addBox(-22.5f, -28f, -268f, 45f, 1f, 9f)
				.texOffs(228, 279).addBox(-15.5f, -28f, -277f, 31f, 1f, 9f)
				.texOffs(950, 269).addBox(-9f, -28f, -286f, 18f, 1f, 9f)
				.texOffs(308, 279).addBox(-2.5f, -28f, -295f, 5f, 1f, 9f)
				.texOffs(1004, 269).addBox(-27.5f, -20f, -259f, 3f, 5f, 2f)
				.texOffs(1014, 269).addBox(24.5f, -20f, -259f, 3f, 5f, 2f)
				.texOffs(0, 289).addBox(-9f, -32f, -258f, 18f, 4f, 8f)
				.texOffs(0, 301).addBox(-1f, -40f, -274f, 2f, 12f, 2f)
				.texOffs(450, 204).addBox(-39f, -28f, 280f, 78f, 50f, 2f)
				.texOffs(224, 169).addBox(-34f, -5f, 282f, 68f, 27f, 8f)
				.texOffs(456, 279).addBox(9f, -35f, -226.5f, 2f, 7f, 1f)
				.texOffs(462, 279).addBox(4f, -35f, -228.5f, 2f, 7f, 1f)
				.texOffs(468, 279).addBox(-1f, -35f, -226.5f, 2f, 7f, 1f)
				.texOffs(474, 279).addBox(-6f, -35f, -228.5f, 2f, 7f, 1f)
				.texOffs(480, 279).addBox(-11f, -35f, -226.5f, 2f, 7f, 1f), PartPose.offset(0f, 0f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_0", CubeListBuilder.create().texOffs(0, 204).addBox(0f, -30f, -35f, 2f, 30f, 35f), PartPose.offsetAndRotation(-38f, 22f, -196f, 0f, -0.2031f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_0", CubeListBuilder.create().texOffs(0, 204).mirror().addBox(-2f, -30f, -35f, 2f, 30f, 35f).mirror(false), PartPose.offsetAndRotation(38f, 22f, -196f, 0f, 0.2031f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_1", CubeListBuilder.create().texOffs(74, 204).addBox(0f, -30f, -35f, 2f, 30f, 35f), PartPose.offsetAndRotation(-31f, 22f, -230f, 0f, -0.3859f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_1", CubeListBuilder.create().texOffs(74, 204).mirror().addBox(-2f, -30f, -35f, 2f, 30f, 35f).mirror(false), PartPose.offsetAndRotation(31f, 22f, -230f, 0f, 0.3859f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_2", CubeListBuilder.create().texOffs(148, 204).addBox(0f, -30f, -29f, 2f, 30f, 29f), PartPose.offsetAndRotation(-18f, 22f, -262f, 0f, -0.6857f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_2", CubeListBuilder.create().texOffs(148, 204).mirror().addBox(-2f, -30f, -29f, 2f, 30f, 29f).mirror(false), PartPose.offsetAndRotation(18f, 22f, -262f, 0f, 0.6857f, 0f));
		hull.addOrReplaceChild("right_prua_0", CubeListBuilder.create().texOffs(210, 204).addBox(0f, -24f, -39f, 2f, 24f, 39f), PartPose.offsetAndRotation(-40f, -8f, -196f, 0f, -0.1308f, 0f));
		hull.addOrReplaceChild("left_prua_0", CubeListBuilder.create().texOffs(210, 204).mirror().addBox(-2f, -24f, -39f, 2f, 24f, 39f).mirror(false), PartPose.offsetAndRotation(40f, -8f, -196f, 0f, 0.1308f, 0f));
		hull.addOrReplaceChild("right_prua_1", CubeListBuilder.create().texOffs(292, 204).addBox(0f, -24f, -37f, 2f, 24f, 37f), PartPose.offsetAndRotation(-35f, -8f, -234f, 0f, -0.3652f, 0f));
		hull.addOrReplaceChild("left_prua_1", CubeListBuilder.create().texOffs(292, 204).mirror().addBox(-2f, -24f, -37f, 2f, 24f, 37f).mirror(false), PartPose.offsetAndRotation(35f, -8f, -234f, 0f, 0.3652f, 0f));
		hull.addOrReplaceChild("right_prua_2", CubeListBuilder.create().texOffs(370, 204).addBox(0f, -24f, -38f, 2f, 24f, 38f), PartPose.offsetAndRotation(-22f, -8f, -268f, 0f, -0.6328f, 0f));
		hull.addOrReplaceChild("left_prua_2", CubeListBuilder.create().texOffs(370, 204).mirror().addBox(-2f, -24f, -38f, 2f, 24f, 38f).mirror(false), PartPose.offsetAndRotation(22f, -8f, -268f, 0f, 0.6328f, 0f));
		PartDefinition ponti = body.addOrReplaceChild("ponti", CubeListBuilder.create().texOffs(0, 315).addBox(-36f, -60f, -186f, 1f, 60f, 105f)
				.texOffs(0, 315).mirror().addBox(35f, -60f, -186f, 1f, 60f, 105f).mirror(false)
				.texOffs(212, 315).addBox(-36f, -60f, -81f, 1f, 60f, 105f)
				.texOffs(212, 315).mirror().addBox(35f, -60f, -81f, 1f, 60f, 105f).mirror(false)
				.texOffs(424, 315).addBox(-36f, -60f, 24f, 1f, 60f, 105f)
				.texOffs(424, 315).mirror().addBox(35f, -60f, 24f, 1f, 60f, 105f).mirror(false)
				.texOffs(636, 315).addBox(-36f, -60f, 129f, 1f, 60f, 105f)
				.texOffs(636, 315).mirror().addBox(35f, -60f, 129f, 1f, 60f, 105f).mirror(false)
				.texOffs(0, 480).addBox(-36.5f, -12f, -186f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, -167f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, -148f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, -129f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, -110f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, -91f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, -72f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, -53f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, -34f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, -15f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 4f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 23f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 42f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 61f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 80f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 99f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 118f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 137f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 156f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 175f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 194f, 73f, 1f, 19f)
				.texOffs(0, 480).addBox(-36.5f, -12f, 213f, 73f, 1f, 19f)
				.texOffs(52, 289).addBox(-35f, -11f, -187f, 70f, 11f, 1f)
				.texOffs(194, 289).addBox(-35f, -11f, 232f, 70f, 11f, 1f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -181f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -162f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -143f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -124f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -105f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -86f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -67f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -48f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -29f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, -10f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 9f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 28f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 47f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 66f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 85f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 104f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 123f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 142f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 161f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 180f, 73f, 1f, 19f)
				.texOffs(184, 480).addBox(-36.5f, -24f, 199f, 73f, 1f, 19f)
				.texOffs(336, 289).addBox(-35f, -23f, -182f, 70f, 11f, 1f)
				.texOffs(478, 289).addBox(-35f, -23f, 218f, 70f, 11f, 1f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -176f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -157f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -138f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -119f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -100f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -81f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -62f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -43f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -24f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, -5f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 14f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 33f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 52f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 71f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 90f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 109f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 128f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 147f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 166f, 73f, 1f, 19f)
				.texOffs(368, 480).addBox(-36.5f, -36f, 185f, 73f, 1f, 19f)
				.texOffs(620, 289).addBox(-35f, -35f, -177f, 70f, 11f, 1f)
				.texOffs(762, 289).addBox(-35f, -35f, 204f, 70f, 11f, 1f)
				.texOffs(552, 480).addBox(-36.5f, -48f, -171f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, -152f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, -133f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, -114f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, -95f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, -76f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, -57f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, -38f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, -19f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 0f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 19f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 38f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 57f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 76f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 95f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 114f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 133f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 152f, 73f, 1f, 19f)
				.texOffs(552, 480).addBox(-36.5f, -48f, 171f, 73f, 1f, 19f)
				.texOffs(8, 301).addBox(-35f, -47f, -172f, 70f, 11f, 1f)
				.texOffs(150, 301).addBox(-35f, -47f, 190f, 70f, 11f, 1f)
				.texOffs(736, 480).addBox(-36.5f, -60f, -166f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, -147f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, -128f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, -109f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, -90f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, -71f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, -52f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, -33f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, -14f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, 5f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, 24f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, 43f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, 62f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, 81f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, 100f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, 119f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, 138f, 73f, 1f, 19f)
				.texOffs(736, 480).addBox(-36.5f, -60f, 157f, 73f, 1f, 19f)
				.texOffs(292, 301).addBox(-35f, -59f, -167f, 70f, 11f, 1f)
				.texOffs(434, 301).addBox(-35f, -59f, 176f, 70f, 11f, 1f)
				.texOffs(376, 169).addBox(-44f, -58f, -172f, 88f, 10f, 18f)
				.texOffs(588, 169).addBox(-40f, -60f, -171f, 80f, 2f, 22f)
				.texOffs(0, 500).addBox(44f, -54f, -166f, 1f, 2f, 2f)
				.texOffs(6, 500).addBox(-45f, -54f, -166f, 1f, 2f, 2f)
				.texOffs(792, 169).addBox(-2f, -86f, -160f, 4f, 26f, 4f)
				.texOffs(12, 500).addBox(-12f, -76f, -159f, 24f, 2f, 2f)
				.texOffs(64, 500).addBox(-9f, -82f, -159f, 18f, 2f, 2f)
				.texOffs(920, 480).addBox(-5f, -71f, -150f, 10f, 9f, 10f)
				.texOffs(104, 500).addBox(-1f, -88f, -159f, 2f, 2f, 2f)
				.texOffs(610, 204).addBox(-16f, -62f, 20f, 32f, 2f, 46f)
				.texOffs(0, 504).addBox(-13f, -61.5f, 23f, 26f, 1f, 40f)
				.texOffs(0, 545).addBox(-29f, -62f, 20f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(21f, -62f, 20f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(-29f, -62f, 27f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(21f, -62f, 27f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(-29f, -62f, 34f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(21f, -62f, 34f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(-29f, -62f, 41f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(21f, -62f, 41f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(-29f, -62f, 48f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(21f, -62f, 48f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(-29f, -62f, 55f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(21f, -62f, 55f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(-29f, -62f, 62f, 8f, 2f, 4f)
				.texOffs(0, 545).addBox(21f, -62f, 62f, 8f, 2f, 4f)
				.texOffs(0, 551).addBox(-35f, -65f, -120f, 1f, 5f, 118f)
				.texOffs(0, 551).mirror().addBox(34f, -65f, -120f, 1f, 5f, 118f).mirror(false)
				.texOffs(24, 545).addBox(-34f, -65f, 175f, 68f, 5f, 1f)
				.texOffs(0, 674).addBox(-26f, -74f, -96f, 52f, 14f, 60f)
				.texOffs(260, 504).addBox(-28f, -61f, 130f, 56f, 1f, 40f)
				.texOffs(452, 504).addBox(-46f, -7f, -120f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(-45.5f, -11f, -118f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(-42f, -11.5f, -117f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(-42f, -11.5f, -91f, 8f, 1f, 1f)
				.texOffs(452, 504).addBox(36f, -7f, -120f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(36.5f, -11f, -118f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(34f, -11.5f, -117f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(34f, -11.5f, -91f, 8f, 1f, 1f)
				.texOffs(452, 504).addBox(-46f, -7f, -62f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(-45.5f, -11f, -60f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(-42f, -11.5f, -59f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(-42f, -11.5f, -33f, 8f, 1f, 1f)
				.texOffs(452, 504).addBox(36f, -7f, -62f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(36.5f, -11f, -60f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(34f, -11.5f, -59f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(34f, -11.5f, -33f, 8f, 1f, 1f)
				.texOffs(452, 504).addBox(-46f, -7f, -4f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(-45.5f, -11f, -2f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(-42f, -11.5f, -1f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(-42f, -11.5f, 25f, 8f, 1f, 1f)
				.texOffs(452, 504).addBox(36f, -7f, -4f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(36.5f, -11f, -2f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(34f, -11.5f, -1f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(34f, -11.5f, 25f, 8f, 1f, 1f)
				.texOffs(452, 504).addBox(-46f, -7f, 54f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(-45.5f, -11f, 56f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(-42f, -11.5f, 57f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(-42f, -11.5f, 83f, 8f, 1f, 1f)
				.texOffs(452, 504).addBox(36f, -7f, 54f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(36.5f, -11f, 56f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(34f, -11.5f, 57f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(34f, -11.5f, 83f, 8f, 1f, 1f)
				.texOffs(452, 504).addBox(-46f, -7f, 112f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(-45.5f, -11f, 114f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(-42f, -11.5f, 115f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(-42f, -11.5f, 141f, 8f, 1f, 1f)
				.texOffs(452, 504).addBox(36f, -7f, 112f, 10f, 5f, 34f)
				.texOffs(808, 169).addBox(36.5f, -11f, 114f, 9f, 4f, 30f)
				.texOffs(112, 500).addBox(34f, -11.5f, 115f, 8f, 1f, 1f)
				.texOffs(112, 500).addBox(34f, -11.5f, 141f, 8f, 1f, 1f)
				.texOffs(372, 279).addBox(30.5f, -67f, -110.5f, 2f, 7f, 1f)
				.texOffs(378, 279).addBox(-32.5f, -67f, -92.0172f, 2f, 7f, 1f)
				.texOffs(384, 279).addBox(30.5f, -67f, -83.4748f, 2f, 7f, 1f)
				.texOffs(390, 279).addBox(-32.5f, -67f, -61.6862f, 2f, 7f, 1f)
				.texOffs(396, 279).addBox(30.5f, -67f, -47.6084f, 2f, 7f, 1f)
				.texOffs(402, 279).addBox(-32.5f, -67f, -36.5018f, 2f, 7f, 1f)
				.texOffs(408, 279).addBox(30.5f, -67f, -13.7252f, 2f, 7f, 1f)
				.texOffs(414, 279).addBox(-32.5f, -67f, -3.5283f, 2f, 7f, 1f)
				.texOffs(420, 279).addBox(30.5f, -67f, 11.7617f, 2f, 7f, 1f)
				.texOffs(426, 279).addBox(-32.5f, -67f, 32.8446f, 2f, 7f, 1f)
				.texOffs(432, 279).addBox(30.5f, -67f, 41.1151f, 2f, 7f, 1f)
				.texOffs(438, 279).addBox(-32.5f, -67f, 60.6659f, 2f, 7f, 1f)
				.texOffs(444, 279).addBox(30.5f, -67f, 77.9975f, 2f, 7f, 1f)
				.texOffs(450, 279).addBox(-32.5f, -67f, 87.006f, 2f, 7f, 1f), PartPose.offset(0f, -28f, 0f));
		ponti.addOrReplaceChild("fumaiolo", CubeListBuilder.create().texOffs(224, 674).addBox(-11f, -34f, -16f, 22f, 34f, 40f)
				.texOffs(132, 504).addBox(-15f, -30f, -10f, 30f, 2f, 34f)
				.texOffs(336, 279).addBox(3f, -39f, -2f, 3f, 5f, 3f)
				.texOffs(348, 279).addBox(-2f, -39f, -2f, 3f, 5f, 3f)
				.texOffs(360, 279).addBox(-7f, -39f, -2f, 3f, 5f, 3f), PartPose.offsetAndRotation(0f, -60f, 100f, -0.1745f, 0f, 0f));
		return LayerDefinition.create(mesh, 1024, 1024);
	}

	public static LayerDefinition traghetto() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-32f, -26f, -104f, 1f, 44f, 94f)
				.texOffs(0, 0).mirror().addBox(31f, -26f, -104f, 1f, 44f, 94f).mirror(false)
				.texOffs(190, 0).addBox(-32f, -26f, -10f, 1f, 44f, 94f)
				.texOffs(190, 0).mirror().addBox(31f, -26f, -10f, 1f, 44f, 94f).mirror(false)
				.texOffs(380, 0).addBox(-32f, -26f, 84f, 1f, 44f, 94f)
				.texOffs(380, 0).mirror().addBox(31f, -26f, 84f, 1f, 44f, 94f).mirror(false)
				.texOffs(0, 252).addBox(-31.5f, -26f, -112f, 63f, 1f, 8f)
				.texOffs(142, 252).addBox(-30.5f, -26f, -120f, 61f, 1f, 8f)
				.texOffs(280, 252).addBox(-29.5f, -26f, -128f, 59f, 1f, 8f)
				.texOffs(414, 252).addBox(-28.5f, -26f, -136f, 57f, 1f, 8f)
				.texOffs(544, 252).addBox(-25.5f, -26f, -144f, 51f, 1f, 8f)
				.texOffs(662, 252).addBox(-22.5f, -26f, -152f, 45f, 1f, 8f)
				.texOffs(768, 252).addBox(-19f, -26f, -160f, 38f, 1f, 8f)
				.texOffs(860, 252).addBox(-14.5f, -26f, -168f, 29f, 1f, 8f)
				.texOffs(934, 252).addBox(-8.5f, -26f, -176f, 17f, 1f, 8f)
				.texOffs(984, 252).addBox(-2f, -26f, -184f, 4f, 1f, 8f)
				.texOffs(0, 261).addBox(-8f, -30f, -150f, 16f, 4f, 7f)
				.texOffs(0, 272).addBox(-31f, -26f, -104f, 62f, 1f, 35f)
				.texOffs(0, 272).addBox(-31f, -26f, -69f, 62f, 1f, 35f)
				.texOffs(0, 272).addBox(-31f, -26f, -34f, 62f, 1f, 35f)
				.texOffs(0, 272).addBox(-31f, -26f, 1f, 62f, 1f, 35f)
				.texOffs(0, 272).addBox(-31f, -26f, 36f, 62f, 1f, 35f)
				.texOffs(0, 272).addBox(-31f, -26f, 71f, 62f, 1f, 35f)
				.texOffs(0, 272).addBox(-31f, -26f, 106f, 62f, 1f, 35f)
				.texOffs(0, 272).addBox(-31f, -26f, 141f, 62f, 1f, 35f)
				.texOffs(296, 138).addBox(-31f, -26f, 176f, 62f, 44f, 2f), PartPose.offset(0f, 0f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_0", CubeListBuilder.create().texOffs(0, 138).addBox(0f, -24f, -31f, 2f, 24f, 31f), PartPose.offsetAndRotation(-30f, 18f, -104f, 0f, -0.1974f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_0", CubeListBuilder.create().texOffs(0, 138).mirror().addBox(-2f, -24f, -31f, 2f, 24f, 31f).mirror(false), PartPose.offsetAndRotation(30f, 18f, -104f, 0f, 0.1974f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_1", CubeListBuilder.create().texOffs(66, 138).addBox(0f, -24f, -29f, 2f, 24f, 29f), PartPose.offsetAndRotation(-24f, 18f, -134f, 0f, -0.4002f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_1", CubeListBuilder.create().texOffs(66, 138).mirror().addBox(-2f, -24f, -29f, 2f, 24f, 29f).mirror(false), PartPose.offsetAndRotation(24f, 18f, -134f, 0f, 0.4002f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_2", CubeListBuilder.create().texOffs(128, 138).addBox(0f, -24f, -21f, 2f, 24f, 21f), PartPose.offsetAndRotation(-13f, 18f, -160f, 0f, -0.6823f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_2", CubeListBuilder.create().texOffs(128, 138).mirror().addBox(-2f, -24f, -21f, 2f, 24f, 21f).mirror(false), PartPose.offsetAndRotation(13f, 18f, -160f, 0f, 0.6823f, 0f));
		hull.addOrReplaceChild("right_prua_0", CubeListBuilder.create().texOffs(0, 193).addBox(0f, -24f, -35f, 2f, 24f, 35f), PartPose.offsetAndRotation(-32f, -6f, -104f, 0f, -0.1171f, 0f));
		hull.addOrReplaceChild("left_prua_0", CubeListBuilder.create().texOffs(0, 193).mirror().addBox(-2f, -24f, -35f, 2f, 24f, 35f).mirror(false), PartPose.offsetAndRotation(32f, -6f, -104f, 0f, 0.1171f, 0f));
		hull.addOrReplaceChild("right_prua_1", CubeListBuilder.create().texOffs(174, 138).addBox(0f, -24f, -31f, 2f, 24f, 31f), PartPose.offsetAndRotation(-28f, -6f, -138f, 0f, -0.4049f, 0f));
		hull.addOrReplaceChild("left_prua_1", CubeListBuilder.create().texOffs(174, 138).mirror().addBox(-2f, -24f, -31f, 2f, 24f, 31f).mirror(false), PartPose.offsetAndRotation(28f, -6f, -138f, 0f, 0.4049f, 0f));
		hull.addOrReplaceChild("right_prua_2", CubeListBuilder.create().texOffs(240, 138).addBox(0f, -24f, -26f, 2f, 24f, 26f), PartPose.offsetAndRotation(-16f, -6f, -166f, 0f, -0.6747f, 0f));
		hull.addOrReplaceChild("left_prua_2", CubeListBuilder.create().texOffs(240, 138).mirror().addBox(-2f, -24f, -26f, 2f, 24f, 26f).mirror(false), PartPose.offsetAndRotation(16f, -6f, -166f, 0f, 0.6747f, 0f));
		hull.addOrReplaceChild("rampa", CubeListBuilder.create().texOffs(194, 272).addBox(-21f, -26f, 0f, 42f, 26f, 2f), PartPose.offsetAndRotation(0f, -2f, 178f, 0.2443f, 0f, 0f));
		body.addOrReplaceChild("ponti", CubeListBuilder.create().texOffs(570, 0).addBox(-29f, -22f, -96f, 1f, 22f, 92f)
				.texOffs(570, 0).mirror().addBox(28f, -22f, -96f, 1f, 22f, 92f).mirror(false)
				.texOffs(756, 0).addBox(-29f, -22f, -4f, 1f, 22f, 92f)
				.texOffs(756, 0).mirror().addBox(28f, -22f, -4f, 1f, 22f, 92f).mirror(false)
				.texOffs(424, 138).addBox(-30f, -11f, -96f, 60f, 1f, 46f)
				.texOffs(424, 138).addBox(-30f, -11f, -50f, 60f, 1f, 46f)
				.texOffs(424, 138).addBox(-30f, -11f, -4f, 60f, 1f, 46f)
				.texOffs(424, 138).addBox(-30f, -11f, 42f, 60f, 1f, 46f)
				.texOffs(46, 261).addBox(-28f, -10f, -97f, 56f, 10f, 1f)
				.texOffs(160, 261).addBox(-28f, -10f, 88f, 56f, 10f, 1f)
				.texOffs(636, 138).addBox(-30f, -22f, -90f, 60f, 1f, 42f)
				.texOffs(636, 138).addBox(-30f, -22f, -48f, 60f, 1f, 42f)
				.texOffs(636, 138).addBox(-30f, -22f, -6f, 60f, 1f, 42f)
				.texOffs(636, 138).addBox(-30f, -22f, 36f, 60f, 1f, 42f)
				.texOffs(274, 261).addBox(-28f, -21f, -91f, 56f, 10f, 1f)
				.texOffs(388, 261).addBox(-28f, -21f, 78f, 56f, 10f, 1f)
				.texOffs(282, 272).addBox(-33f, -31f, -82f, 66f, 9f, 18f)
				.texOffs(0, 308).addBox(33f, -28f, -78f, 1f, 2f, 2f)
				.texOffs(6, 308).addBox(-34f, -28f, -78f, 1f, 2f, 2f)
				.texOffs(450, 272).addBox(-2f, -53f, -72f, 4f, 22f, 4f)
				.texOffs(12, 308).addBox(-8f, -46f, -71f, 16f, 2f, 2f)
				.texOffs(48, 308).addBox(-1f, -55f, -71f, 2f, 2f, 2f)
				.texOffs(840, 138).addBox(-23f, -42f, 34f, 10f, 20f, 20f)
				.texOffs(466, 272).addBox(-35f, -17f, -6f, 8f, 5f, 26f)
				.texOffs(840, 138).addBox(13f, -42f, 34f, 10f, 20f, 20f)
				.texOffs(466, 272).addBox(27f, -17f, -6f, 8f, 5f, 26f)
				.texOffs(0, 312).addBox(-30f, -5f, 88f, 1f, 5f, 88f)
				.texOffs(0, 312).mirror().addBox(29f, -5f, 88f, 1f, 5f, 88f).mirror(false)
				.texOffs(0, 405).addBox(-18f, -2f, 104f, 36f, 2f, 4f)
				.texOffs(0, 405).addBox(-18f, -2f, 120f, 36f, 2f, 4f)
				.texOffs(0, 405).addBox(-18f, -2f, 136f, 36f, 2f, 4f)
				.texOffs(0, 405).addBox(-18f, -2f, 152f, 36f, 2f, 4f)
				.texOffs(1008, 252).addBox(26f, -7f, 97.5f, 2f, 7f, 1f)
				.texOffs(1014, 252).addBox(-28f, -7f, 106.5f, 2f, 7f, 1f)
				.texOffs(502, 261).addBox(26f, -7f, 115.5f, 2f, 7f, 1f)
				.texOffs(508, 261).addBox(-28f, -7f, 124.5f, 2f, 7f, 1f)
				.texOffs(514, 261).addBox(26f, -7f, 133.5f, 2f, 7f, 1f)
				.texOffs(520, 261).addBox(-28f, -7f, 142.5f, 2f, 7f, 1f)
				.texOffs(526, 261).addBox(26f, -7f, 151.5f, 2f, 7f, 1f)
				.texOffs(532, 261).addBox(-28f, -7f, 160.5f, 2f, 7f, 1f), PartPose.offset(0f, -26f, 0f));
		return LayerDefinition.create(mesh, 1024, 512);
	}

	public static LayerDefinition aliscafo() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-25f, -16f, -52f, 1f, 14f, 84f)
				.texOffs(0, 0).mirror().addBox(24f, -16f, -52f, 1f, 14f, 84f).mirror(false)
				.texOffs(170, 0).addBox(-20f, -2f, -52f, 1f, 10f, 84f)
				.texOffs(170, 0).mirror().addBox(19f, -2f, -52f, 1f, 10f, 84f).mirror(false)
				.texOffs(340, 0).addBox(-25f, -2f, -52f, 6f, 1f, 84f)
				.texOffs(340, 0).mirror().addBox(19f, -2f, -52f, 6f, 1f, 84f).mirror(false)
				.texOffs(520, 0).addBox(-25f, -16f, 32f, 1f, 14f, 84f)
				.texOffs(520, 0).mirror().addBox(24f, -16f, 32f, 1f, 14f, 84f).mirror(false)
				.texOffs(170, 0).addBox(-20f, -2f, 32f, 1f, 10f, 84f)
				.texOffs(170, 0).mirror().addBox(19f, -2f, 32f, 1f, 10f, 84f).mirror(false)
				.texOffs(340, 0).addBox(-25f, -2f, 32f, 6f, 1f, 84f)
				.texOffs(340, 0).mirror().addBox(19f, -2f, 32f, 6f, 1f, 84f).mirror(false)
				.texOffs(0, 98).addBox(-19f, 7f, -52f, 38f, 1f, 28f)
				.texOffs(0, 98).addBox(-19f, 7f, -24f, 38f, 1f, 28f)
				.texOffs(0, 98).addBox(-19f, 7f, 4f, 38f, 1f, 28f)
				.texOffs(0, 98).addBox(-19f, 7f, 32f, 38f, 1f, 28f)
				.texOffs(0, 98).addBox(-19f, 7f, 60f, 38f, 1f, 28f)
				.texOffs(0, 98).addBox(-19f, 7f, 88f, 38f, 1f, 28f)
				.texOffs(0, 251).addBox(-24f, -16f, -59f, 48f, 1f, 7f)
				.texOffs(110, 251).addBox(-23f, -16f, -66f, 46f, 1f, 7f)
				.texOffs(216, 251).addBox(-22f, -16f, -73f, 44f, 1f, 7f)
				.texOffs(318, 251).addBox(-20.5f, -16f, -80f, 41f, 1f, 7f)
				.texOffs(414, 251).addBox(-18.5f, -16f, -87f, 37f, 1f, 7f)
				.texOffs(502, 251).addBox(-16f, -16f, -94f, 32f, 1f, 7f)
				.texOffs(580, 251).addBox(-13.5f, -16f, -101f, 27f, 1f, 7f)
				.texOffs(648, 251).addBox(-11f, -16f, -108f, 22f, 1f, 7f)
				.texOffs(706, 251).addBox(-8f, -16f, -115f, 16f, 1f, 7f)
				.texOffs(752, 251).addBox(-4.5f, -16f, -122f, 9f, 1f, 7f)
				.texOffs(784, 251).addBox(-1f, -16f, -129f, 2f, 1f, 7f)
				.texOffs(166, 98).addBox(-24f, -16f, -52f, 48f, 1f, 28f)
				.texOffs(166, 98).addBox(-24f, -16f, -24f, 48f, 1f, 28f)
				.texOffs(166, 98).addBox(-24f, -16f, 4f, 48f, 1f, 28f)
				.texOffs(166, 98).addBox(-24f, -16f, 32f, 48f, 1f, 28f)
				.texOffs(166, 98).addBox(-24f, -16f, 60f, 48f, 1f, 28f)
				.texOffs(166, 98).addBox(-24f, -16f, 88f, 48f, 1f, 28f)
				.texOffs(318, 98).addBox(-24f, -16f, 116f, 48f, 24f, 1f)
				.texOffs(0, 259).addBox(-13f, -19f, -96f, 2f, 3f, 2f)
				.texOffs(0, 259).addBox(11f, -19f, -96f, 2f, 3f, 2f)
				.texOffs(690, 0).addBox(-22f, -33f, -58f, 1f, 17f, 77f)
				.texOffs(690, 0).mirror().addBox(21f, -33f, -58f, 1f, 17f, 77f).mirror(false)
				.texOffs(0, 264).addBox(-21f, -33f, -46f, 42f, 1f, 65f)
				.texOffs(846, 0).addBox(-22f, -33f, 19f, 1f, 17f, 77f)
				.texOffs(846, 0).mirror().addBox(21f, -33f, 19f, 1f, 17f, 77f).mirror(false)
				.texOffs(0, 330).addBox(-21f, -33f, 19f, 42f, 1f, 77f)
				.texOffs(0, 408).addBox(-21f, -32f, 95f, 42f, 16f, 1f)
				.texOffs(104, 127).addBox(-13f, -46f, -30f, 26f, 13f, 26f)
				.texOffs(208, 127).addBox(-14f, -47f, -32f, 28f, 1f, 30f)
				.texOffs(500, 98).addBox(-1f, -65f, -12f, 2f, 18f, 2f)
				.texOffs(8, 259).addBox(-6f, -58f, -13f, 12f, 2f, 2f)
				.texOffs(36, 259).addBox(-1f, -67f, -12f, 2f, 2f, 2f)
				.texOffs(44, 259).addBox(13f, -40f, -24f, 2f, 2f, 3f)
				.texOffs(54, 259).addBox(-15f, -40f, -24f, 2f, 2f, 3f)
				.texOffs(86, 408).addBox(7f, -38f, 10f, 10f, 5f, 12f)
				.texOffs(86, 408).addBox(-16f, -38f, 10f, 10f, 5f, 12f)
				.texOffs(86, 408).addBox(7f, -38f, 28f, 10f, 5f, 12f)
				.texOffs(86, 408).addBox(-16f, -38f, 28f, 10f, 5f, 12f)
				.texOffs(508, 98).addBox(-17f, -45f, 62f, 6f, 12f, 10f)
				.texOffs(508, 98).addBox(11f, -45f, 62f, 6f, 12f, 10f)
				.texOffs(540, 98).addBox(-24f, -24f, 96f, 1f, 8f, 20f)
				.texOffs(540, 98).mirror().addBox(23f, -24f, 96f, 1f, 8f, 20f).mirror(false)
				.texOffs(130, 408).addBox(8f, -30f, 104f, 4f, 14f, 2f)
				.texOffs(142, 408).addBox(-8f, -30f, 108f, 4f, 14f, 2f)
				.texOffs(154, 408).addBox(-18f, -30f, 102f, 4f, 14f, 2f), PartPose.offset(0f, 0f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_0", CubeListBuilder.create().texOffs(0, 127).addBox(0f, -12f, -27f, 1f, 12f, 27f), PartPose.offsetAndRotation(-20f, 8f, -52f, 0f, -0.19f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_0", CubeListBuilder.create().texOffs(0, 127).mirror().addBox(-1f, -12f, -27f, 1f, 12f, 27f).mirror(false), PartPose.offsetAndRotation(20f, 8f, -52f, 0f, 0.19f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_1", CubeListBuilder.create().texOffs(0, 166).addBox(0f, -12f, -28f, 1f, 12f, 28f), PartPose.offsetAndRotation(-15f, 8f, -78f, 0f, -0.2985f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_1", CubeListBuilder.create().texOffs(0, 166).mirror().addBox(-1f, -12f, -28f, 1f, 12f, 28f).mirror(false), PartPose.offsetAndRotation(15f, 8f, -78f, 0f, 0.2985f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_2", CubeListBuilder.create().texOffs(132, 98).addBox(0f, -12f, -16f, 1f, 12f, 16f), PartPose.offsetAndRotation(-7f, 8f, -104f, 0f, -0.4636f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_2", CubeListBuilder.create().texOffs(132, 98).mirror().addBox(-1f, -12f, -16f, 1f, 12f, 16f).mirror(false), PartPose.offsetAndRotation(7f, 8f, -104f, 0f, 0.4636f, 0f));
		hull.addOrReplaceChild("right_prua_0", CubeListBuilder.create().texOffs(0, 206).addBox(0f, -14f, -31f, 1f, 14f, 31f), PartPose.offsetAndRotation(-25f, -4f, -52f, 0f, -0.1651f, 0f));
		hull.addOrReplaceChild("left_prua_0", CubeListBuilder.create().texOffs(0, 206).mirror().addBox(-1f, -14f, -31f, 1f, 14f, 31f).mirror(false), PartPose.offsetAndRotation(25f, -4f, -52f, 0f, 0.1651f, 0f));
		hull.addOrReplaceChild("right_prua_1", CubeListBuilder.create().texOffs(64, 206).addBox(0f, -14f, -30f, 1f, 14f, 30f), PartPose.offsetAndRotation(-20f, -4f, -82f, 0f, -0.343f, 0f));
		hull.addOrReplaceChild("left_prua_1", CubeListBuilder.create().texOffs(64, 206).mirror().addBox(-1f, -14f, -30f, 1f, 14f, 30f).mirror(false), PartPose.offsetAndRotation(20f, -4f, -82f, 0f, 0.343f, 0f));
		hull.addOrReplaceChild("right_prua_2", CubeListBuilder.create().texOffs(56, 127).addBox(0f, -14f, -23f, 1f, 14f, 23f), PartPose.offsetAndRotation(-10f, -4f, -110f, 0f, -0.4636f, 0f));
		hull.addOrReplaceChild("left_prua_2", CubeListBuilder.create().texOffs(56, 127).mirror().addBox(-1f, -14f, -23f, 1f, 14f, 23f).mirror(false), PartPose.offsetAndRotation(10f, -4f, -110f, 0f, 0.4636f, 0f));
		hull.addOrReplaceChild("cabina_fronte", CubeListBuilder.create().texOffs(416, 98).addBox(-20.5f, -18f, -1f, 41f, 19f, 1f), PartPose.offsetAndRotation(0f, -18f, -58f, -0.6458f, 0f, 0f));
		PartDefinition ali = body.addOrReplaceChild("ali", CubeListBuilder.create().texOffs(582, 98).addBox(-15f, 6f, -69f, 2f, 18f, 6f)
				.texOffs(582, 98).addBox(13f, 6f, -69f, 2f, 18f, 6f)
				.texOffs(582, 98).addBox(-15f, 6f, 75f, 2f, 18f, 6f)
				.texOffs(582, 98).addBox(13f, 6f, 75f, 2f, 18f, 6f)
				.texOffs(166, 408).addBox(-1f, 8f, 70f, 2f, 14f, 3f), PartPose.offset(0f, 0f, 0f));
		ali.addOrReplaceChild("ala_0_destra", CubeListBuilder.create().texOffs(0, 425).addBox(-46f, 0f, -4f, 46f, 1f, 9f), PartPose.offsetAndRotation(0f, 30f, -66f, 0f, 0f, 0.4189f));
		ali.addOrReplaceChild("ala_0_sinistra", CubeListBuilder.create().texOffs(0, 425).addBox(0f, 0f, -4f, 46f, 1f, 9f), PartPose.offsetAndRotation(0f, 30f, -66f, 0f, 0f, -0.4189f));
		ali.addOrReplaceChild("ala_1_destra", CubeListBuilder.create().texOffs(110, 425).addBox(-42f, 0f, -4f, 42f, 1f, 9f), PartPose.offsetAndRotation(0f, 30f, 78f, 0f, 0f, 0.4189f));
		ali.addOrReplaceChild("ala_1_sinistra", CubeListBuilder.create().texOffs(110, 425).addBox(0f, 0f, -4f, 42f, 1f, 9f), PartPose.offsetAndRotation(0f, 30f, 78f, 0f, 0f, -0.4189f));
		return LayerDefinition.create(mesh, 1024, 512);
	}

	public static LayerDefinition scia() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-24f, 0f, 0f, 48f, 0f, 80f), PartPose.offset(0f, 24f, 0f));
		return LayerDefinition.create(mesh, 256, 160);
	}

	public static LayerDefinition aereo() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-8f, -6f, -62f, 16f, 12f, 60f)
				.texOffs(0, 72).addBox(-6f, -8f, -62f, 12f, 16f, 60f)
				.texOffs(152, 0).addBox(-8f, -6f, -2f, 16f, 12f, 60f)
				.texOffs(144, 72).addBox(-6f, -8f, -2f, 12f, 16f, 60f)
				.texOffs(0, 148).addBox(-6.5f, -6f, -67f, 13f, 13f, 5f)
				.texOffs(36, 148).addBox(-5f, -4.5f, -71f, 10f, 10f, 4f)
				.texOffs(0, 166).addBox(-3f, -2.5f, -74f, 6f, 6f, 3f)
				.texOffs(64, 148).addBox(-6.5f, -6f, 58f, 13f, 10f, 8f)
				.texOffs(106, 148).addBox(-4.5f, -5.5f, 66f, 9f, 8f, 7f)
				.texOffs(0, 175).addBox(-2.5f, -5f, 73f, 5f, 6f, 5f)
				.texOffs(0, 250).addBox(-28f, 3f, -18f, 8f, 8f, 18f)
				.texOffs(52, 250).addBox(20f, 3f, -18f, 8f, 8f, 18f)
				.texOffs(12, 247).addBox(-1f, 8f, -40f, 2f, 1f, 2f)
				.texOffs(20, 247).addBox(-1f, -9f, -8f, 2f, 1f, 2f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("deriva", CubeListBuilder.create().texOffs(0, 186).addBox(-0.5f, -24f, -2f, 1f, 26f, 15f), PartPose.offsetAndRotation(0f, -6f, 56f, -0.5934f, 0f, 0f));
		body.addOrReplaceChild("ala_destra", CubeListBuilder.create().texOffs(0, 227).addBox(-30f, 0f, -2f, 30f, 1f, 19f)
				.texOffs(20, 175).addBox(-61f, 0f, 6f, 31f, 1f, 10f)
				.texOffs(138, 148).addBox(-61.4f, -6f, 9f, 1f, 7f, 6f)
				.texOffs(0, 247).addBox(-62f, 0f, 6f, 1f, 1f, 2f), PartPose.offsetAndRotation(-7f, 4f, -6f, 0f, -0.4538f, 0.0873f));
		body.addOrReplaceChild("piano_destra", CubeListBuilder.create().texOffs(102, 175).addBox(-23f, -1f, -2f, 23f, 1f, 10f), PartPose.offsetAndRotation(-3f, -3f, 64f, 0f, -0.4189f, 0.0873f));
		body.addOrReplaceChild("ala_sinistra", CubeListBuilder.create().texOffs(98, 227).addBox(0f, 0f, -2f, 30f, 1f, 19f)
				.texOffs(168, 175).addBox(30f, 0f, 6f, 31f, 1f, 10f)
				.texOffs(152, 148).addBox(60.4f, -6f, 9f, 1f, 7f, 6f)
				.texOffs(6, 247).addBox(61f, 0f, 6f, 1f, 1f, 2f), PartPose.offsetAndRotation(7f, 4f, -6f, 0f, 0.4538f, -0.0873f));
		body.addOrReplaceChild("piano_sinistra", CubeListBuilder.create().texOffs(250, 175).addBox(0f, -1f, -2f, 23f, 1f, 10f), PartPose.offsetAndRotation(3f, -3f, 64f, 0f, 0.4189f, -0.0873f));
		return LayerDefinition.create(mesh, 512, 512);
	}

	public static LayerDefinition caccia() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -3f, -18f, 8f, 6f, 48f)
				.texOffs(0, 54).addBox(-2.5f, -2f, -28f, 5f, 4f, 10f)
				.texOffs(0, 68).addBox(-1f, -1f, -34f, 2f, 2f, 6f)
				.texOffs(0, 76).addBox(-2f, -6f, -18f, 4f, 3f, 12f)
				.texOffs(16, 68).addBox(-4.4f, -2f, 30f, 4f, 4f, 3f)
				.texOffs(30, 68).addBox(-9f, -2f, -16f, 6f, 1f, 5f)
				.texOffs(52, 68).addBox(0f, -2f, 30f, 4f, 4f, 3f)
				.texOffs(66, 68).addBox(3f, -2f, -16f, 6f, 1f, 5f)
				.texOffs(0, 110).addBox(-0.5f, -14f, 16f, 1f, 11f, 13f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("ala_destra", CubeListBuilder.create().texOffs(0, 91).addBox(-22f, -0.5f, 2f, 22f, 1f, 18f), PartPose.offsetAndRotation(-3f, 0f, -6f, 0f, -0.6283f, 0f));
		body.addOrReplaceChild("ala_sinistra", CubeListBuilder.create().texOffs(80, 91).addBox(0f, -0.5f, 2f, 22f, 1f, 18f), PartPose.offsetAndRotation(3f, 0f, -6f, 0f, 0.6283f, 0f));
		return LayerDefinition.create(mesh, 256, 256);
	}

	public static LayerDefinition peschereccio() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-25f, -17f, -34f, 1f, 17f, 63f)
				.texOffs(0, 0).mirror().addBox(24f, -17f, -34f, 1f, 17f, 63f).mirror(false)
				.texOffs(128, 0).addBox(-20f, 0f, -34f, 1f, 10f, 63f)
				.texOffs(128, 0).mirror().addBox(19f, 0f, -34f, 1f, 10f, 63f).mirror(false)
				.texOffs(256, 0).addBox(-25f, 0f, -34f, 6f, 1f, 63f)
				.texOffs(256, 0).mirror().addBox(19f, 0f, -34f, 6f, 1f, 63f).mirror(false)
				.texOffs(0, 80).addBox(-25f, -17f, 29f, 1f, 17f, 63f)
				.texOffs(0, 80).mirror().addBox(24f, -17f, 29f, 1f, 17f, 63f).mirror(false)
				.texOffs(128, 0).addBox(-20f, 0f, 29f, 1f, 10f, 63f)
				.texOffs(128, 0).mirror().addBox(19f, 0f, 29f, 1f, 10f, 63f).mirror(false)
				.texOffs(256, 0).addBox(-25f, 0f, 29f, 6f, 1f, 63f)
				.texOffs(256, 0).mirror().addBox(19f, 0f, 29f, 6f, 1f, 63f).mirror(false)
				.texOffs(0, 160).addBox(-19f, 9f, -34f, 38f, 1f, 42f)
				.texOffs(0, 160).addBox(-19f, 9f, 8f, 38f, 1f, 42f)
				.texOffs(0, 160).addBox(-19f, 9f, 50f, 38f, 1f, 42f)
				.texOffs(128, 80).addBox(-24f, -9f, -34f, 48f, 1f, 63f)
				.texOffs(0, 203).addBox(-24f, -9f, 29f, 48f, 1f, 63f)
				.texOffs(0, 292).addBox(-22.5f, -21f, -40f, 45f, 1f, 6f)
				.texOffs(102, 292).addBox(-21.5f, -21f, -46f, 43f, 1f, 6f)
				.texOffs(200, 292).addBox(-20.5f, -21f, -52f, 41f, 1f, 6f)
				.texOffs(294, 292).addBox(-19.5f, -21f, -58f, 39f, 1f, 6f)
				.texOffs(384, 292).addBox(-17.5f, -21f, -64f, 35f, 1f, 6f)
				.texOffs(0, 299).addBox(-15f, -21f, -70f, 30f, 1f, 6f)
				.texOffs(72, 299).addBox(-12.5f, -21f, -76f, 25f, 1f, 6f)
				.texOffs(134, 299).addBox(-9.5f, -21f, -82f, 19f, 1f, 6f)
				.texOffs(466, 292).addBox(-6.5f, -21f, -88f, 13f, 1f, 6f)
				.texOffs(184, 299).addBox(-3.5f, -21f, -94f, 7f, 1f, 6f)
				.texOffs(0, 306).addBox(-24f, -21f, -35f, 48f, 12f, 1f)
				.texOffs(0, 319).addBox(-24f, -17f, 92f, 48f, 27f, 1f)
				.texOffs(98, 306).addBox(-6f, -26f, -70f, 12f, 5f, 5f)
				.texOffs(132, 306).addBox(-15.5f, -19f, -77f, 2f, 8f, 3f)
				.texOffs(132, 306).mirror().addBox(13.5f, -19f, -77f, 2f, 8f, 3f).mirror(false)
				.texOffs(262, 160).addBox(-19f, -35f, -62f, 1f, 7f, 26f)
				.texOffs(262, 160).mirror().addBox(18f, -35f, -62f, 1f, 7f, 26f).mirror(false)
				.texOffs(314, 203).addBox(-17f, -35f, -34f, 34f, 14f, 32f)
				.texOffs(0, 347).addBox(-17f, -21f, -34f, 34f, 12f, 32f)
				.texOffs(316, 160).addBox(-15f, -48f, -32f, 30f, 13f, 20f)
				.texOffs(98, 319).addBox(-17f, -49f, -36f, 34f, 1f, 26f)
				.texOffs(0, 391).addBox(-23f, -35f, -30f, 6f, 1f, 14f)
				.texOffs(0, 391).mirror().addBox(17f, -35f, -30f, 6f, 1f, 14f).mirror(false)
				.texOffs(26, 267).addBox(-23f, -40f, -30f, 1f, 5f, 14f)
				.texOffs(26, 267).mirror().addBox(22f, -40f, -30f, 1f, 5f, 14f).mirror(false)
				.texOffs(210, 299).addBox(22f, -40f, -30f, 2f, 3f, 3f)
				.texOffs(220, 299).addBox(-24f, -40f, -30f, 2f, 3f, 3f)
				.texOffs(416, 160).addBox(-1.5f, -83f, -24f, 3f, 34f, 3f)
				.texOffs(0, 406).addBox(-13f, -72f, -23.5f, 26f, 2f, 2f)
				.texOffs(230, 299).addBox(-9f, -63f, -28f, 18f, 3f, 3f)
				.texOffs(272, 299).addBox(-1.5f, -86f, -24f, 3f, 3f, 3f)
				.texOffs(284, 299).addBox(10f, -70f, -22f, 3f, 3f, 3f)
				.texOffs(284, 299).addBox(5f, -70f, -22f, 3f, 3f, 3f)
				.texOffs(284, 299).addBox(-8f, -70f, -22f, 3f, 3f, 3f)
				.texOffs(284, 299).addBox(-13f, -70f, -22f, 3f, 3f, 3f)
				.texOffs(428, 160).addBox(13f, -79f, -14f, 1f, 30f, 1f)
				.texOffs(428, 160).addBox(-13f, -79f, -14f, 1f, 30f, 1f)
				.texOffs(142, 306).addBox(3f, -55f, -16f, 10f, 6f, 6f)
				.texOffs(432, 160).addBox(-13f, -55f, -10f, 9f, 20f, 9f)
				.texOffs(40, 391).addBox(-18f, -31f, -12f, 1f, 7f, 7f)
				.texOffs(40, 391).addBox(17f, -31f, -12f, 1f, 7f, 7f)
				.texOffs(56, 391).addBox(-16f, -12f, 6f, 32f, 3f, 12f)
				.texOffs(56, 267).addBox(5f, -21f, 7f, 10f, 10f, 10f)
				.texOffs(56, 267).addBox(-15f, -21f, 7f, 10f, 10f, 10f)
				.texOffs(144, 391).addBox(-5f, -18f, 8f, 10f, 7f, 8f)
				.texOffs(96, 267).addBox(-9f, -13f, 27f, 18f, 4f, 16f)
				.texOffs(174, 306).addBox(13f, -13f, 24f, 8f, 4f, 8f)
				.texOffs(206, 306).addBox(13f, -17f, 24f, 8f, 4f, 8f)
				.texOffs(238, 306).addBox(13f, -13f, 33f, 8f, 4f, 8f)
				.texOffs(174, 306).addBox(-21f, -13f, 26f, 8f, 4f, 8f)
				.texOffs(206, 306).addBox(-21f, -17f, 26f, 8f, 4f, 8f)
				.texOffs(238, 306).addBox(-21f, -21f, 26f, 8f, 4f, 8f)
				.texOffs(164, 267).addBox(-11f, -14f, 48f, 18f, 5f, 14f)
				.texOffs(270, 306).addBox(-8f, -17f, 51f, 11f, 3f, 8f)
				.texOffs(296, 299).addBox(2f, -15f, 47f, 3f, 3f, 3f)
				.texOffs(296, 299).addBox(-3f, -15f, 60f, 3f, 3f, 3f)
				.texOffs(296, 299).addBox(-12f, -15f, 50f, 3f, 3f, 3f)
				.texOffs(296, 299).addBox(-9f, -15f, 61f, 3f, 3f, 3f)
				.texOffs(468, 160).addBox(-22f, -45f, 76f, 3f, 36f, 4f)
				.texOffs(468, 160).mirror().addBox(19f, -45f, 76f, 3f, 36f, 4f).mirror(false)
				.texOffs(0, 410).addBox(-22f, -49f, 76f, 44f, 4f, 4f)
				.texOffs(308, 299).addBox(9f, -45f, 77f, 3f, 5f, 2f)
				.texOffs(228, 267).addBox(10f, -40f, 77.5f, 1f, 22f, 1f)
				.texOffs(308, 299).addBox(-12f, -45f, 77f, 3f, 5f, 2f)
				.texOffs(228, 267).addBox(-11f, -40f, 77.5f, 1f, 22f, 1f)
				.texOffs(232, 267).addBox(-16f, -26f, 74f, 32f, 10f, 10f)
				.texOffs(132, 347).addBox(-27f, -26f, 72f, 2f, 14f, 18f)
				.texOffs(132, 347).mirror().addBox(25f, -26f, 72f, 2f, 14f, 18f).mirror(false)
				.texOffs(318, 299).addBox(-2f, -51f, 77f, 4f, 2f, 3f)
				.texOffs(316, 267).addBox(22f, -35f, 90f, 1f, 18f, 1f)
				.texOffs(320, 267).addBox(23f, -34f, 91f, 0f, 7f, 11f)
				.texOffs(342, 267).addBox(-27f, -12f, -20f, 2f, 9f, 9f)
				.texOffs(342, 267).mirror().addBox(25f, -12f, -20f, 2f, 9f, 9f).mirror(false)
				.texOffs(342, 267).addBox(-27f, -12f, 10f, 2f, 9f, 9f)
				.texOffs(342, 267).mirror().addBox(25f, -12f, 10f, 2f, 9f, 9f).mirror(false)
				.texOffs(342, 267).addBox(-27f, -12f, 42f, 2f, 9f, 9f)
				.texOffs(342, 267).mirror().addBox(25f, -12f, 42f, 2f, 9f, 9f).mirror(false)
				.texOffs(342, 267).addBox(-27f, -12f, 70f, 2f, 9f, 9f)
				.texOffs(342, 267).mirror().addBox(25f, -12f, 70f, 2f, 9f, 9f).mirror(false), PartPose.offset(0f, 0f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_0", CubeListBuilder.create().texOffs(160, 160).addBox(0f, -13f, -27f, 1f, 13f, 27f), PartPose.offsetAndRotation(-20f, 10f, -34f, 0f, -0.2268f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_0", CubeListBuilder.create().texOffs(160, 160).mirror().addBox(-1f, -13f, -27f, 1f, 13f, 27f).mirror(false), PartPose.offsetAndRotation(20f, 10f, -34f, 0f, 0.2268f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_1", CubeListBuilder.create().texOffs(216, 160).addBox(0f, -13f, -22f, 1f, 13f, 22f), PartPose.offsetAndRotation(-14f, 10f, -60f, 0f, -0.3805f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_1", CubeListBuilder.create().texOffs(216, 160).mirror().addBox(-1f, -13f, -22f, 1f, 13f, 22f).mirror(false), PartPose.offsetAndRotation(14f, 10f, -60f, 0f, 0.3805f, 0f));
		hull.addOrReplaceChild("right_prua_sotto_2", CubeListBuilder.create().texOffs(0, 267).addBox(0f, -13f, -12f, 1f, 13f, 12f), PartPose.offsetAndRotation(-6f, 10f, -80f, 0f, -0.5404f, 0f));
		hull.addOrReplaceChild("left_prua_sotto_2", CubeListBuilder.create().texOffs(0, 267).mirror().addBox(-1f, -13f, -12f, 1f, 13f, 12f).mirror(false), PartPose.offsetAndRotation(6f, 10f, -80f, 0f, 0.5404f, 0f));
		hull.addOrReplaceChild("right_prua_0", CubeListBuilder.create().texOffs(394, 0).addBox(0f, -26f, -29f, 1f, 26f, 29f), PartPose.offsetAndRotation(-25f, -2f, -34f, 0f, -0.1767f, 0f));
		hull.addOrReplaceChild("left_prua_0", CubeListBuilder.create().texOffs(394, 0).mirror().addBox(-1f, -26f, -29f, 1f, 26f, 29f).mirror(false), PartPose.offsetAndRotation(25f, -2f, -34f, 0f, 0.1767f, 0f));
		hull.addOrReplaceChild("right_prua_1", CubeListBuilder.create().texOffs(222, 203).addBox(0f, -26f, -25f, 1f, 26f, 25f), PartPose.offsetAndRotation(-20f, -2f, -62f, 0f, -0.4266f, 0f));
		hull.addOrReplaceChild("left_prua_1", CubeListBuilder.create().texOffs(222, 203).mirror().addBox(-1f, -26f, -25f, 1f, 26f, 25f).mirror(false), PartPose.offsetAndRotation(20f, -2f, -62f, 0f, 0.4266f, 0f));
		hull.addOrReplaceChild("right_prua_2", CubeListBuilder.create().texOffs(274, 203).addBox(0f, -26f, -19f, 1f, 26f, 19f), PartPose.offsetAndRotation(-10f, -2f, -84f, 0f, -0.5586f, 0f));
		hull.addOrReplaceChild("left_prua_2", CubeListBuilder.create().texOffs(274, 203).mirror().addBox(-1f, -26f, -19f, 1f, 26f, 19f).mirror(false), PartPose.offsetAndRotation(10f, -2f, -84f, 0f, 0.5586f, 0f));
		return LayerDefinition.create(mesh, 512, 512);
	}

	public static LayerDefinition chiatta() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-28f, -6f, -72f, 56f, 14f, 72f)
				.texOffs(256, 0).addBox(-28f, -6f, 0f, 56f, 14f, 72f)
				.texOffs(0, 86).addBox(-24f, -5f, -76f, 48f, 9f, 4f)
				.texOffs(0, 99).addBox(-30f, -6f, -60f, 2f, 8f, 8f)
				.texOffs(0, 99).mirror().addBox(28f, -6f, -60f, 2f, 8f, 8f).mirror(false)
				.texOffs(0, 99).addBox(-30f, -6f, -34f, 2f, 8f, 8f)
				.texOffs(0, 99).mirror().addBox(28f, -6f, -34f, 2f, 8f, 8f).mirror(false)
				.texOffs(0, 99).addBox(-30f, -6f, -8f, 2f, 8f, 8f)
				.texOffs(0, 99).mirror().addBox(28f, -6f, -8f, 2f, 8f, 8f).mirror(false)
				.texOffs(0, 99).addBox(-30f, -6f, 18f, 2f, 8f, 8f)
				.texOffs(0, 99).mirror().addBox(28f, -6f, 18f, 2f, 8f, 8f).mirror(false)
				.texOffs(0, 99).addBox(-30f, -6f, 44f, 2f, 8f, 8f)
				.texOffs(0, 99).mirror().addBox(28f, -6f, 44f, 2f, 8f, 8f).mirror(false)
				.texOffs(0, 115).addBox(-11f, -28f, 44f, 22f, 22f, 20f)
				.texOffs(0, 157).addBox(-13f, -30f, 41f, 26f, 2f, 25f)
				.texOffs(102, 157).addBox(-1f, -46f, 52f, 2f, 16f, 2f)
				.texOffs(0, 184).addBox(-1.5f, -49f, 51.5f, 3f, 3f, 3f)
				.texOffs(20, 99).addBox(-12f, -19f, 50f, 1f, 7f, 7f)
				.texOffs(110, 157).addBox(-8f, -10f, -58f, 16f, 4f, 16f)
				.texOffs(84, 115).addBox(-7f, -24f, -57f, 14f, 14f, 14f)
				.texOffs(140, 115).addBox(-0.5f, -58f, -93.5f, 1f, 34f, 1f)
				.texOffs(104, 86).addBox(-2f, -24f, -95f, 4f, 5f, 4f)
				.texOffs(174, 157).addBox(4f, -8f, -34f, 18f, 2f, 18f)
				.texOffs(144, 115).addBox(5f, -20f, -33f, 16f, 12f, 16f)
				.texOffs(174, 157).addBox(-20f, -8f, -36f, 18f, 2f, 18f)
				.texOffs(246, 157).addBox(-19f, -17f, -35f, 16f, 9f, 16f)
				.texOffs(174, 157).addBox(2f, -8f, -10f, 18f, 2f, 18f)
				.texOffs(310, 157).addBox(3f, -17f, -9f, 16f, 9f, 16f)
				.texOffs(174, 157).addBox(-22f, -8f, -12f, 18f, 2f, 18f)
				.texOffs(208, 115).addBox(-21f, -20f, -11f, 16f, 12f, 16f)
				.texOffs(174, 157).addBox(4f, -8f, 14f, 18f, 2f, 18f)
				.texOffs(374, 157).addBox(5f, -14f, 15f, 16f, 6f, 16f)
				.texOffs(120, 86).addBox(-18f, -9f, 12f, 14f, 3f, 9f)
				.texOffs(120, 86).addBox(-19.5f, -12f, 12f, 14f, 3f, 9f)
				.texOffs(120, 86).addBox(-18f, -15f, 12f, 14f, 3f, 9f)
				.texOffs(438, 157).addBox(-16f, -19f, 25f, 10f, 10f, 10f)
				.texOffs(166, 86).addBox(-14f, -9f, 27f, 6f, 3f, 6f)
				.texOffs(0, 250).addBox(5f, -13f, 19.5f, 2f, 7f, 1f)
				.texOffs(6, 250).addBox(13f, -13f, 33.5f, 2f, 7f, 1f)
				.texOffs(12, 250).addBox(-21f, -13f, -48.5f, 2f, 7f, 1f)
				.texOffs(190, 86).addBox(12f, -42f, 64f, 1f, 12f, 1f)
				.texOffs(0, 258).addBox(13f, -42f, 65f, 0f, 7f, 10f), PartPose.offset(0f, 0f, 0f));
		hull.addOrReplaceChild("braccio", CubeListBuilder.create().texOffs(0, 190).addBox(-2f, -2f, -56f, 4f, 4f, 56f), PartPose.offsetAndRotation(0f, -22f, -50f, -0.6981f, 0f, 0f));
		return LayerDefinition.create(mesh, 512, 512);
	}
}
