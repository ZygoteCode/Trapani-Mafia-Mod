package it.trapanimafia.events.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.util.Set;

/**
 * The vara of the processions as the Blockbench MCP exports it from art/blockbench/processioni/vara.bbmodel, at twenty-four pixels to the metre: the poles, the
 * gilded base, the flowers, the candles, and everything that can stand on it, of which each group shows its part ({@link #shown}).
 * Written by tools/gen_vare.py: change it there.
 */
public final class VaraMesh {
	private VaraMesh() {
	}

	public static LayerDefinition vara() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition vara = root.addOrReplaceChild("vara", CubeListBuilder.create().texOffs(0, 0).addBox(-28.5f, -3f, -62f, 3f, 3f, 62f)
				.texOffs(0, 0).addBox(-28.5f, -3f, 0f, 3f, 3f, 62f)
				.texOffs(0, 65).addBox(-29f, -3.5f, -64f, 4f, 4f, 2f)
				.texOffs(0, 65).addBox(-29f, -3.5f, 62f, 4f, 4f, 2f)
				.texOffs(0, 0).addBox(25.5f, -3f, -62f, 3f, 3f, 62f)
				.texOffs(0, 0).addBox(25.5f, -3f, 0f, 3f, 3f, 62f)
				.texOffs(0, 65).mirror().addBox(25f, -3.5f, -64f, 4f, 4f, 2f).mirror(false)
				.texOffs(0, 65).mirror().addBox(25f, -3.5f, 62f, 4f, 4f, 2f).mirror(false)
				.texOffs(12, 65).addBox(-29f, -1.6f, -30f, 58f, 2f, 3f)
				.texOffs(12, 65).addBox(-29f, -1.6f, -1f, 58f, 2f, 3f)
				.texOffs(12, 65).addBox(-29f, -1.6f, 28f, 58f, 2f, 3f)
				.texOffs(0, 71).addBox(-23f, -2f, -39f, 46f, 27f, 39f)
				.texOffs(0, 71).addBox(-23f, -2f, 0f, 46f, 27f, 39f)
				.texOffs(0, 137).addBox(-25f, -4f, -37f, 50f, 2f, 37f)
				.texOffs(0, 137).addBox(-25f, -4f, 0f, 50f, 2f, 37f)
				.texOffs(0, 176).addBox(-22f, -8f, -38f, 44f, 4f, 38f)
				.texOffs(0, 176).addBox(-22f, -8f, 0f, 44f, 4f, 38f)
				.texOffs(164, 176).addBox(-26f, -10f, -38f, 52f, 2f, 38f)
				.texOffs(164, 176).addBox(-26f, -10f, 0f, 52f, 2f, 38f)
				.texOffs(0, 218).addBox(-23f, -12f, -39f, 46f, 2f, 39f)
				.texOffs(0, 218).addBox(-23f, -12f, 0f, 46f, 2f, 39f)
				.texOffs(134, 65).addBox(-21f, -4f, -41f, 42f, 2f, 4f)
				.texOffs(226, 65).addBox(-22f, -10f, -42f, 44f, 2f, 4f)
				.texOffs(134, 65).addBox(-21f, -4f, 37f, 42f, 2f, 4f)
				.texOffs(226, 65).addBox(-22f, -10f, 38f, 44f, 2f, 4f)
				.texOffs(0, 259).addBox(-7f, -10.5f, -43f, 14f, 8f, 1f)
				.texOffs(0, 259).addBox(-7f, -10.5f, 42f, 14f, 8f, 1f)
				.texOffs(0, 268).addBox(-22f, -19f, -38f, 44f, 7f, 11f)
				.texOffs(110, 268).addBox(-22f, -19f, 27f, 44f, 7f, 11f)
				.texOffs(174, 137).addBox(-22f, -19f, -27f, 9f, 7f, 27f)
				.texOffs(174, 137).addBox(-22f, -19f, 0f, 9f, 7f, 27f)
				.texOffs(246, 137).mirror().addBox(13f, -19f, -27f, 9f, 7f, 27f).mirror(false)
				.texOffs(246, 137).addBox(13f, -19f, 0f, 9f, 7f, 27f)
				.texOffs(220, 268).addBox(-22f, -19f, -38f, 44f, 7f, 11f, new CubeDeformation(0.7f))
				.texOffs(330, 268).addBox(-22f, -19f, 27f, 44f, 7f, 11f, new CubeDeformation(0.7f))
				.texOffs(318, 137).addBox(-22f, -19f, -27f, 9f, 7f, 27f, new CubeDeformation(0.7f))
				.texOffs(318, 137).addBox(-22f, -19f, 0f, 9f, 7f, 27f, new CubeDeformation(0.7f))
				.texOffs(390, 137).mirror().addBox(13f, -19f, -27f, 9f, 7f, 27f, new CubeDeformation(0.7f)).mirror(false)
				.texOffs(390, 137).addBox(13f, -19f, 0f, 9f, 7f, 27f, new CubeDeformation(0.7f))
				.texOffs(30, 259).addBox(-21.2f, -21.5f, -2.7f, 4f, 4f, 4f)
				.texOffs(46, 259).addBox(-19.6f, -21.5f, 7.7f, 6f, 4f, 4f)
				.texOffs(66, 259).addBox(-18.2f, -22.5f, 14f, 4f, 5f, 4f)
				.texOffs(0, 286).addBox(-16.8f, -23.5f, 19.9f, 4f, 6f, 4f)
				.texOffs(16, 286).addBox(-12.6f, -22.5f, 23.1f, 6f, 5f, 5f)
				.texOffs(82, 259).addBox(-7.2f, -21.5f, 27.1f, 4f, 4f, 5f)
				.texOffs(100, 259).addBox(-4.6f, -21.5f, 30.4f, 4f, 4f, 5f)
				.texOffs(118, 259).addBox(-1.7f, -20.5f, 29.1f, 5f, 3f, 4f)
				.texOffs(136, 259).addBox(4.3f, -20.5f, 28.9f, 6f, 3f, 5f)
				.texOffs(158, 259).addBox(6f, -21.5f, 23.4f, 5f, 4f, 4f)
				.texOffs(38, 286).addBox(11.2f, -23.5f, 19.5f, 4f, 6f, 4f)
				.texOffs(176, 259).addBox(11.6f, -20.5f, 11f, 5f, 3f, 5f)
				.texOffs(54, 286).addBox(13.9f, -23.5f, 5.6f, 5f, 6f, 4f)
				.texOffs(196, 259).addBox(14.4f, -20.5f, -0.7f, 6f, 3f, 4f)
				.texOffs(72, 286).addBox(15.8f, -22.5f, -12f, 5f, 5f, 5f)
				.texOffs(216, 259).addBox(13.1f, -21.5f, -19.1f, 5f, 4f, 4f)
				.texOffs(92, 286).addBox(9.7f, -23.5f, -24.9f, 6f, 6f, 4f)
				.texOffs(234, 259).addBox(6.8f, -21.5f, -27.3f, 4f, 4f, 4f)
				.texOffs(250, 259).addBox(5.3f, -21.5f, -31.8f, 4f, 4f, 4f)
				.texOffs(0, 296).addBox(1.6f, -23.5f, -37.1f, 4f, 6f, 5f)
				.texOffs(18, 296).addBox(-4.1f, -23.5f, -36.2f, 4f, 6f, 5f)
				.texOffs(266, 259).addBox(-8.1f, -21.5f, -33.8f, 5f, 4f, 4f)
				.texOffs(284, 259).addBox(-12.6f, -21.5f, -30.9f, 4f, 4f, 4f)
				.texOffs(300, 259).addBox(-14.8f, -21.5f, -22.4f, 6f, 4f, 4f)
				.texOffs(36, 296).addBox(-20.1f, -23.5f, -19.2f, 6f, 6f, 5f)
				.texOffs(112, 286).addBox(-20.3f, -23.5f, -9.9f, 6f, 6f, 4f)
				.texOffs(344, 176).addBox(-13f, -15f, -27f, 26f, 3f, 27f)
				.texOffs(344, 176).addBox(-13f, -15f, 0f, 26f, 3f, 27f)
				.texOffs(462, 137).addBox(-19.5f, -40f, -33.5f, 3f, 24f, 3f)
				.texOffs(320, 259).addBox(-20.5f, -26f, -34.5f, 5f, 3f, 5f)
				.texOffs(340, 259).addBox(-19f, -24f, -34.4f, 2f, 8f, 0f)
				.texOffs(462, 137).addBox(16.5f, -40f, -33.5f, 3f, 24f, 3f)
				.texOffs(320, 259).addBox(15.5f, -26f, -34.5f, 5f, 3f, 5f)
				.texOffs(340, 259).addBox(17f, -24f, -34.4f, 2f, 8f, 0f)
				.texOffs(462, 137).addBox(-19.5f, -40f, 30.5f, 3f, 24f, 3f)
				.texOffs(320, 259).addBox(-20.5f, -26f, 29.5f, 5f, 3f, 5f)
				.texOffs(340, 259).addBox(-19f, -24f, 29.6f, 2f, 8f, 0f)
				.texOffs(462, 137).addBox(16.5f, -40f, 30.5f, 3f, 24f, 3f)
				.texOffs(320, 259).addBox(15.5f, -26f, 29.5f, 5f, 3f, 5f)
				.texOffs(340, 259).addBox(17f, -24f, 29.6f, 2f, 8f, 0f), PartPose.offset(0f, -10f, 0f));
		vara.addOrReplaceChild("fiamme", CubeListBuilder.create().texOffs(344, 259).addBox(-19f, -45.5f, -33f, 2f, 5f, 2f)
				.texOffs(344, 259).addBox(17f, -45.5f, -33f, 2f, 5f, 2f)
				.texOffs(344, 259).addBox(-19f, -45.5f, 31f, 2f, 5f, 2f)
				.texOffs(344, 259).addBox(17f, -45.5f, 31f, 2f, 5f, 2f), PartPose.offset(0f, 0f, 0f));
		PartDefinition veloCentro = vara.addOrReplaceChild("velo_centro", CubeListBuilder.create().texOffs(0, 307).addBox(-10f, -6f, -8.5f, 20f, 6f, 17f)
				.texOffs(170, 218).addBox(-9f, -25f, -7f, 18f, 20f, 14f)
				.texOffs(450, 176).addBox(-8f, -42f, -5.5f, 16f, 18f, 11f)
				.texOffs(440, 268).addBox(-7f, -45f, -4.5f, 14f, 3f, 9f), PartPose.offset(0f, -15f, 2f));
		veloCentro.addOrReplaceChild("velo_centro_testa", CubeListBuilder.create().texOffs(74, 307).addBox(-4.5f, -11f, -5.5f, 9f, 9f, 9f)
				.texOffs(352, 259).addBox(-3.5f, -12f, -4.5f, 7f, 1f, 7f), PartPose.offsetAndRotation(0f, -43f, 0f, -0.1571f, 0f, 0.0698f));
		veloCentro.addOrReplaceChild("velo_centro_spiovente_destra", CubeListBuilder.create().texOffs(110, 307).addBox(-1f, -0.5f, -5f, 2f, 12f, 8f), PartPose.offsetAndRotation(-3.6f, -52.5f, 0f, 0f, 0f, 0.384f));
		veloCentro.addOrReplaceChild("velo_centro_spiovente_sinistra", CubeListBuilder.create().texOffs(130, 307).addBox(-1f, -0.5f, -5f, 2f, 12f, 8f), PartPose.offsetAndRotation(3.6f, -52.5f, 0f, 0f, 0f, -0.384f));
		veloCentro.addOrReplaceChild("velo_centro_spiovente_davanti", CubeListBuilder.create().texOffs(486, 268).addBox(-5f, 0f, -1f, 10f, 13f, 2f), PartPose.offsetAndRotation(0f, -52f, -4.2f, -0.2269f, 0f, 0f));
		veloCentro.addOrReplaceChild("velo_centro_spiovente_dietro", CubeListBuilder.create().texOffs(0, 330).addBox(-5f, 0f, -1f, 10f, 13f, 2f), PartPose.offsetAndRotation(0f, -52f, 2.6f, 0.2269f, 0f, 0f));
		PartDefinition veloDestra = vara.addOrReplaceChild("velo_destra", CubeListBuilder.create().texOffs(150, 307).addBox(-9f, -6f, -7.5f, 18f, 6f, 15f)
				.texOffs(234, 218).addBox(-8f, -23f, -6f, 16f, 18f, 12f)
				.texOffs(290, 218).addBox(-7f, -40f, -5f, 14f, 18f, 10f)
				.texOffs(58, 296).addBox(-6f, -43f, -4f, 12f, 3f, 8f)
				.texOffs(0, 345).addBox(5.36f, -40f, -7.92f, 3f, 15f, 9f)
				.texOffs(68, 330).addBox(2.832f, -42f, -7.92f, 5f, 3f, 9f), PartPose.offsetAndRotation(-13f, -15f, -10f, 0f, -0.2443f, -0.0524f));
		veloDestra.addOrReplaceChild("velo_destra_testa", CubeListBuilder.create().texOffs(216, 307).addBox(-4f, -11f, -5f, 8f, 9f, 8f)
				.texOffs(380, 259).addBox(-3f, -12f, -4f, 6f, 1f, 6f), PartPose.offsetAndRotation(0f, -41f, 0f, -0.1571f, 0f, -0.0698f));
		veloDestra.addOrReplaceChild("velo_destra_spiovente_destra", CubeListBuilder.create().texOffs(248, 307).addBox(-1f, -0.5f, -4.52f, 2f, 12f, 7f), PartPose.offsetAndRotation(-3.168f, -50.5f, 0f, 0f, 0f, 0.384f));
		veloDestra.addOrReplaceChild("velo_destra_spiovente_sinistra", CubeListBuilder.create().texOffs(266, 307).addBox(-1f, -0.5f, -4.52f, 2f, 12f, 7f), PartPose.offsetAndRotation(3.168f, -50.5f, 0f, 0f, 0f, -0.384f));
		veloDestra.addOrReplaceChild("velo_destra_spiovente_davanti", CubeListBuilder.create().texOffs(24, 330).addBox(-4.6f, 0f, -1f, 9f, 13f, 2f), PartPose.offsetAndRotation(0f, -50f, -3.696f, -0.2269f, 0f, 0f));
		veloDestra.addOrReplaceChild("velo_destra_spiovente_dietro", CubeListBuilder.create().texOffs(46, 330).addBox(-4.6f, 0f, -1f, 9f, 13f, 2f), PartPose.offsetAndRotation(0f, -50f, 2.288f, 0.2269f, 0f, 0f));
		PartDefinition veloSinistra = vara.addOrReplaceChild("velo_sinistra", CubeListBuilder.create().texOffs(284, 307).addBox(-9f, -6f, -7.5f, 18f, 6f, 15f)
				.texOffs(338, 218).addBox(-8f, -24f, -6f, 16f, 19f, 12f)
				.texOffs(394, 218).addBox(-7f, -41f, -5f, 14f, 18f, 10f)
				.texOffs(98, 296).addBox(-6f, -44f, -4f, 12f, 3f, 8f)
				.texOffs(24, 345).addBox(-8.72f, -41f, -7.92f, 3f, 15f, 9f)
				.texOffs(140, 330).addBox(-8.432f, -43f, -7.92f, 5f, 3f, 9f), PartPose.offsetAndRotation(13f, -15f, 9f, 0f, 0.1745f, 0.0524f));
		veloSinistra.addOrReplaceChild("velo_sinistra_testa", CubeListBuilder.create().texOffs(350, 307).addBox(-4f, -11f, -5f, 8f, 9f, 8f)
				.texOffs(404, 259).addBox(-3f, -12f, -4f, 6f, 1f, 6f), PartPose.offsetAndRotation(0f, -42f, 0f, -0.1571f, 0f, 0.0698f));
		veloSinistra.addOrReplaceChild("velo_sinistra_spiovente_destra", CubeListBuilder.create().texOffs(382, 307).addBox(-1f, -0.5f, -4.52f, 2f, 12f, 7f), PartPose.offsetAndRotation(-3.168f, -51.5f, 0f, 0f, 0f, 0.384f));
		veloSinistra.addOrReplaceChild("velo_sinistra_spiovente_sinistra", CubeListBuilder.create().texOffs(400, 307).addBox(-1f, -0.5f, -4.52f, 2f, 12f, 7f), PartPose.offsetAndRotation(3.168f, -51.5f, 0f, 0f, 0f, -0.384f));
		veloSinistra.addOrReplaceChild("velo_sinistra_spiovente_davanti", CubeListBuilder.create().texOffs(96, 330).addBox(-4.6f, 0f, -1f, 9f, 13f, 2f), PartPose.offsetAndRotation(0f, -51f, -3.696f, -0.2269f, 0f, 0f));
		veloSinistra.addOrReplaceChild("velo_sinistra_spiovente_dietro", CubeListBuilder.create().texOffs(118, 330).addBox(-4.6f, 0f, -1f, 9f, 13f, 2f), PartPose.offsetAndRotation(0f, -51f, 2.288f, 0.2269f, 0f, 0f));
		PartDefinition veloBasso = vara.addOrReplaceChild("velo_basso", CubeListBuilder.create().texOffs(418, 307).addBox(-9f, -6f, -7.5f, 18f, 6f, 15f)
				.texOffs(48, 345).addBox(-8f, -12f, -6f, 16f, 7f, 12f)
				.texOffs(104, 345).addBox(-7f, -19f, -5f, 14f, 8f, 10f)
				.texOffs(138, 296).addBox(-6f, -22f, -4f, 12f, 3f, 8f)
				.texOffs(202, 345).addBox(-8.72f, -14f, -7.92f, 3f, 10f, 9f)
				.texOffs(212, 330).addBox(-8.432f, -21f, -7.92f, 5f, 3f, 9f), PartPose.offsetAndRotation(5f, -15f, -19f, -0.1047f, -0.3491f, 0f));
		veloBasso.addOrReplaceChild("velo_basso_testa", CubeListBuilder.create().texOffs(152, 345).addBox(-4f, -11f, -5f, 8f, 9f, 8f)
				.texOffs(428, 259).addBox(-3f, -12f, -4f, 6f, 1f, 6f), PartPose.offsetAndRotation(0f, -20f, 0f, -0.1571f, 0f, 0.0698f));
		veloBasso.addOrReplaceChild("velo_basso_spiovente_destra", CubeListBuilder.create().texOffs(484, 307).addBox(-1f, -0.5f, -4.52f, 2f, 12f, 7f), PartPose.offsetAndRotation(-3.168f, -29.5f, 0f, 0f, 0f, 0.384f));
		veloBasso.addOrReplaceChild("velo_basso_spiovente_sinistra", CubeListBuilder.create().texOffs(184, 345).addBox(-1f, -0.5f, -4.52f, 2f, 12f, 7f), PartPose.offsetAndRotation(3.168f, -29.5f, 0f, 0f, 0f, -0.384f));
		veloBasso.addOrReplaceChild("velo_basso_spiovente_davanti", CubeListBuilder.create().texOffs(168, 330).addBox(-4.6f, 0f, -1f, 9f, 13f, 2f), PartPose.offsetAndRotation(0f, -29f, -3.696f, -0.2269f, 0f, 0f));
		veloBasso.addOrReplaceChild("velo_basso_spiovente_dietro", CubeListBuilder.create().texOffs(190, 330).addBox(-4.6f, 0f, -1f, 9f, 13f, 2f), PartPose.offsetAndRotation(0f, -29f, 2.288f, 0.2269f, 0f, 0f));
		PartDefinition veloDietro = vara.addOrReplaceChild("velo_dietro", CubeListBuilder.create().texOffs(226, 345).addBox(-8.5f, -6f, -7f, 17f, 6f, 14f)
				.texOffs(442, 218).addBox(-7.5f, -21f, -6f, 15f, 16f, 12f)
				.texOffs(0, 369).addBox(-6.5f, -38f, -4.5f, 13f, 18f, 9f)
				.texOffs(178, 296).addBox(-6f, -41f, -4f, 12f, 3f, 8f), PartPose.offsetAndRotation(-6f, -15f, 19f, 0f, 0.4189f, 0f));
		veloDietro.addOrReplaceChild("velo_dietro_testa", CubeListBuilder.create().texOffs(288, 345).addBox(-4f, -11f, -5f, 8f, 9f, 8f)
				.texOffs(452, 259).addBox(-3f, -12f, -4f, 6f, 1f, 6f), PartPose.offsetAndRotation(0f, -39f, 0f, -0.1571f, 0f, 0.0698f));
		veloDietro.addOrReplaceChild("velo_dietro_spiovente_destra", CubeListBuilder.create().texOffs(320, 345).addBox(-1f, -0.5f, -4.36f, 2f, 12f, 7f), PartPose.offsetAndRotation(-3.024f, -48.5f, 0f, 0f, 0f, 0.384f));
		veloDietro.addOrReplaceChild("velo_dietro_spiovente_sinistra", CubeListBuilder.create().texOffs(338, 345).addBox(-1f, -0.5f, -4.36f, 2f, 12f, 7f), PartPose.offsetAndRotation(3.024f, -48.5f, 0f, 0f, 0f, -0.384f));
		veloDietro.addOrReplaceChild("velo_dietro_spiovente_davanti", CubeListBuilder.create().texOffs(240, 330).addBox(-3.8f, 0f, -1f, 8f, 13f, 2f), PartPose.offsetAndRotation(0f, -48f, -3.528f, -0.2269f, 0f, 0f));
		veloDietro.addOrReplaceChild("velo_dietro_spiovente_dietro", CubeListBuilder.create().texOffs(260, 330).addBox(-3.8f, 0f, -1f, 8f, 13f, 2f), PartPose.offsetAndRotation(0f, -48f, 2.184f, 0.2269f, 0f, 0f));
		vara.addOrReplaceChild("velo_croce", CubeListBuilder.create().texOffs(130, 0).addBox(-3f, -48f, -3f, 6f, 48f, 6f)
				.texOffs(218, 296).addBox(-17f, -39f, -2.5f, 34f, 6f, 5f)
				.texOffs(356, 345).addBox(-15f, -33f, -1.5f, 30f, 20f, 3f)
				.texOffs(422, 345).addBox(-6f, -5f, -7f, 12f, 5f, 14f), PartPose.offset(0f, -15f, 8f));
		vara.addOrReplaceChild("velo_croce_china", CubeListBuilder.create().texOffs(130, 0).addBox(-3f, -48f, -3f, 6f, 48f, 6f)
				.texOffs(218, 296).addBox(-17f, -39f, -2.5f, 34f, 6f, 5f)
				.texOffs(356, 345).addBox(-15f, -33f, -1.5f, 30f, 20f, 3f)
				.texOffs(422, 345).addBox(-6f, -5f, -7f, 12f, 5f, 14f), PartPose.offsetAndRotation(0f, -15f, 8f, 0.4887f, 0f, 0f));
		vara.addOrReplaceChild("velo_urna", CubeListBuilder.create().texOffs(44, 369).addBox(-12f, -3f, -24f, 24f, 3f, 24f)
				.texOffs(44, 369).addBox(-12f, -3f, 0f, 24f, 3f, 24f)
				.texOffs(0, 396).addBox(-13f, -14f, -25f, 26f, 11f, 25f)
				.texOffs(0, 396).addBox(-13f, -14f, 0f, 26f, 11f, 25f)
				.texOffs(140, 369).addBox(-10f, -19f, -22f, 20f, 5f, 22f)
				.texOffs(140, 369).addBox(-10f, -19f, 0f, 20f, 5f, 22f)
				.texOffs(224, 369).addBox(-5f, -22f, -16f, 10f, 3f, 16f)
				.texOffs(224, 369).addBox(-5f, -22f, 0f, 10f, 3f, 16f), PartPose.offset(0f, -15f, 0f));
		vara.addOrReplaceChild("velo_quadro", CubeListBuilder.create().texOffs(0, 432).addBox(-12f, -5f, -6f, 24f, 5f, 12f)
				.texOffs(154, 0).addBox(-16f, -45f, -3f, 32f, 40f, 6f)
				.texOffs(102, 396).addBox(-12.5f, -41f, -4f, 25f, 33f, 1f)
				.texOffs(102, 396).addBox(-12.5f, -41f, 3f, 25f, 33f, 1f)
				.texOffs(476, 259).addBox(-7f, -50f, -2f, 14f, 5f, 4f)
				.texOffs(474, 137).addBox(-20f, -39f, -2f, 3f, 34f, 4f)
				.texOffs(132, 286).addBox(-20.5f, -44f, -2.5f, 4f, 5f, 5f)
				.texOffs(474, 137).mirror().addBox(17f, -39f, -2f, 3f, 34f, 4f).mirror(false)
				.texOffs(132, 286).mirror().addBox(16.5f, -44f, -2.5f, 4f, 5f, 5f).mirror(false), PartPose.offset(0f, -15f, 0f));
		vara.addOrReplaceChild("baldacchino", CubeListBuilder.create().texOffs(230, 0).addBox(-22f, -58f, -34f, 2f, 58f, 2f)
				.texOffs(150, 286).addBox(-22.5f, -68f, -34.5f, 3f, 4f, 3f)
				.texOffs(230, 0).addBox(20f, -58f, -34f, 2f, 58f, 2f)
				.texOffs(150, 286).addBox(19.5f, -68f, -34.5f, 3f, 4f, 3f)
				.texOffs(230, 0).addBox(-22f, -58f, 32f, 2f, 58f, 2f)
				.texOffs(150, 286).addBox(-22.5f, -68f, 31.5f, 3f, 4f, 3f)
				.texOffs(230, 0).addBox(20f, -58f, 32f, 2f, 58f, 2f)
				.texOffs(150, 286).addBox(19.5f, -68f, 31.5f, 3f, 4f, 3f)
				.texOffs(0, 449).addBox(-23f, -64f, -35f, 46f, 6f, 35f)
				.texOffs(0, 449).addBox(-23f, -64f, 0f, 46f, 6f, 35f)
				.texOffs(276, 369).addBox(-14f, -68f, -22f, 28f, 4f, 22f)
				.texOffs(276, 369).addBox(-14f, -68f, 0f, 28f, 4f, 22f), PartPose.offset(0f, -12f, 0f));
		root.addOrReplaceChild("ruote", CubeListBuilder.create().texOffs(238, 0).addBox(-25f, -22f, -35f, 3f, 22f, 22f)
				.texOffs(238, 0).addBox(22f, -22f, -35f, 3f, 22f, 22f)
				.texOffs(238, 0).addBox(-25f, -22f, 13f, 3f, 22f, 22f)
				.texOffs(238, 0).addBox(22f, -22f, 13f, 3f, 22f, 22f)
				.texOffs(322, 65).addBox(-22f, -12.5f, -18f, 44f, 3f, 3f)
				.texOffs(322, 65).addBox(-22f, -12.5f, 30f, 44f, 3f, 3f), PartPose.offset(0f, 24f, 0f));
		root.addOrReplaceChild("cavalletti", CubeListBuilder.create().texOffs(488, 137).addBox(-19f, -30f, -30f, 2f, 30f, 2f)
				.texOffs(488, 137).addBox(17f, -30f, -30f, 2f, 30f, 2f)
				.texOffs(488, 137).addBox(-19f, -30f, 28f, 2f, 30f, 2f)
				.texOffs(488, 137).addBox(17f, -30f, 28f, 2f, 30f, 2f)
				.texOffs(416, 65).addBox(-19f, -8f, -30f, 38f, 2f, 2f)
				.texOffs(416, 65).addBox(-19f, -8f, 28f, 38f, 2f, 2f), PartPose.offset(0f, 24f, 0f));
		PartDefinition portatori = root.addOrReplaceChild("portatori", CubeListBuilder.create(), PartPose.offset(0f, 24f, 0f));
		portatori.addOrReplaceChild("uomo_0", CubeListBuilder.create().texOffs(474, 345).addBox(0.6f, -16f, -2f, 5f, 16f, 5f)
				.texOffs(474, 345).addBox(-5.6f, -16f, -4f, 5f, 16f, 5f)
				.texOffs(376, 369).addBox(-5.4f, -33f, -3f, 11f, 17f, 6f)
				.texOffs(410, 369).addBox(-5f, -43f, -5f, 10f, 10f, 10f)
				.texOffs(72, 432).addBox(5.4f, -40f, -2.5f, 5f, 12f, 5f), PartPose.offset(-34f, 0f, -49f));
		portatori.addOrReplaceChild("uomo_1", CubeListBuilder.create().texOffs(474, 345).addBox(0.6f, -16f, -2f, 5f, 16f, 5f)
				.texOffs(474, 345).addBox(-5.6f, -16f, -4f, 5f, 16f, 5f)
				.texOffs(376, 369).addBox(-5.4f, -33f, -3f, 11f, 17f, 6f)
				.texOffs(410, 369).addBox(-5f, -43f, -5f, 10f, 10f, 10f)
				.texOffs(72, 432).addBox(-10.4f, -40f, -2.5f, 5f, 12f, 5f), PartPose.offset(34f, 0f, -49f));
		portatori.addOrReplaceChild("uomo_2", CubeListBuilder.create().texOffs(474, 345).addBox(0.6f, -16f, -4f, 5f, 16f, 5f)
				.texOffs(474, 345).addBox(-5.6f, -16f, -2f, 5f, 16f, 5f)
				.texOffs(376, 369).addBox(-5.4f, -33f, -3f, 11f, 17f, 6f)
				.texOffs(410, 369).addBox(-5f, -43f, -5f, 10f, 10f, 10f)
				.texOffs(72, 432).addBox(5.4f, -40f, -2.5f, 5f, 12f, 5f), PartPose.offset(-34f, 0f, -18f));
		portatori.addOrReplaceChild("uomo_3", CubeListBuilder.create().texOffs(474, 345).addBox(0.6f, -16f, -4f, 5f, 16f, 5f)
				.texOffs(474, 345).addBox(-5.6f, -16f, -2f, 5f, 16f, 5f)
				.texOffs(376, 369).addBox(-5.4f, -33f, -3f, 11f, 17f, 6f)
				.texOffs(410, 369).addBox(-5f, -43f, -5f, 10f, 10f, 10f)
				.texOffs(72, 432).addBox(-10.4f, -40f, -2.5f, 5f, 12f, 5f), PartPose.offset(34f, 0f, -18f));
		portatori.addOrReplaceChild("uomo_4", CubeListBuilder.create().texOffs(474, 345).addBox(0.6f, -16f, -2f, 5f, 16f, 5f)
				.texOffs(474, 345).addBox(-5.6f, -16f, -4f, 5f, 16f, 5f)
				.texOffs(376, 369).addBox(-5.4f, -33f, -3f, 11f, 17f, 6f)
				.texOffs(410, 369).addBox(-5f, -43f, -5f, 10f, 10f, 10f)
				.texOffs(72, 432).addBox(5.4f, -40f, -2.5f, 5f, 12f, 5f), PartPose.offset(-34f, 0f, 14f));
		portatori.addOrReplaceChild("uomo_5", CubeListBuilder.create().texOffs(474, 345).addBox(0.6f, -16f, -2f, 5f, 16f, 5f)
				.texOffs(474, 345).addBox(-5.6f, -16f, -4f, 5f, 16f, 5f)
				.texOffs(376, 369).addBox(-5.4f, -33f, -3f, 11f, 17f, 6f)
				.texOffs(410, 369).addBox(-5f, -43f, -5f, 10f, 10f, 10f)
				.texOffs(72, 432).addBox(-10.4f, -40f, -2.5f, 5f, 12f, 5f), PartPose.offset(34f, 0f, 14f));
		portatori.addOrReplaceChild("uomo_6", CubeListBuilder.create().texOffs(474, 345).addBox(0.6f, -16f, -4f, 5f, 16f, 5f)
				.texOffs(474, 345).addBox(-5.6f, -16f, -2f, 5f, 16f, 5f)
				.texOffs(376, 369).addBox(-5.4f, -33f, -3f, 11f, 17f, 6f)
				.texOffs(410, 369).addBox(-5f, -43f, -5f, 10f, 10f, 10f)
				.texOffs(72, 432).addBox(5.4f, -40f, -2.5f, 5f, 12f, 5f), PartPose.offset(-34f, 0f, 47f));
		portatori.addOrReplaceChild("uomo_7", CubeListBuilder.create().texOffs(474, 345).addBox(0.6f, -16f, -4f, 5f, 16f, 5f)
				.texOffs(474, 345).addBox(-5.6f, -16f, -2f, 5f, 16f, 5f)
				.texOffs(376, 369).addBox(-5.4f, -33f, -3f, 11f, 17f, 6f)
				.texOffs(410, 369).addBox(-5f, -43f, -5f, 10f, 10f, 10f)
				.texOffs(72, 432).addBox(-10.4f, -40f, -2.5f, 5f, 12f, 5f), PartPose.offset(34f, 0f, 47f));
		return LayerDefinition.create(mesh, 512, 512);
	}

	/** Everything that some have and some have not. */
	public static final Set<String> VARIOUS = Set.of("velo_centro", "velo_destra", "velo_sinistra", "velo_basso", "velo_dietro", "velo_croce", "velo_croce_china", "velo_urna", "velo_quadro", "baldacchino", "ruote");

	/** What stands on the vara of a group. */
	public static Set<String> shown(String group) {
		return switch (group) {
			case "separazione" -> Set.of("velo_centro", "velo_destra", "velo_sinistra");
			case "lavanda" -> Set.of("velo_centro", "velo_basso", "velo_dietro");
			case "orto" -> Set.of("velo_destra", "velo_basso", "velo_dietro");
			case "arresto" -> Set.of("velo_centro", "velo_destra", "velo_sinistra");
			case "cedron" -> Set.of("velo_centro", "velo_destra", "velo_sinistra", "velo_basso");
			case "hanna" -> Set.of("velo_centro", "velo_destra", "velo_sinistra");
			case "negazione" -> Set.of("velo_centro", "velo_destra");
			case "erode" -> Set.of("velo_centro", "velo_destra", "velo_sinistra");
			case "flagellazione" -> Set.of("velo_centro", "velo_destra", "velo_sinistra");
			case "spine" -> Set.of("velo_centro", "velo_destra", "velo_sinistra");
			case "ecce_homo" -> Set.of("velo_centro", "velo_destra", "velo_sinistra");
			case "sentenza" -> Set.of("velo_centro", "velo_destra", "velo_sinistra", "velo_basso");
			case "calvario" -> Set.of("velo_croce_china", "velo_basso", "velo_destra", "velo_sinistra");
			case "spogliazione" -> Set.of("velo_centro", "velo_destra", "velo_sinistra");
			case "croce" -> Set.of("velo_croce_china", "velo_destra", "velo_sinistra");
			case "costato" -> Set.of("velo_croce", "velo_destra", "velo_sinistra");
			case "deposizione" -> Set.of("velo_croce", "velo_basso", "velo_destra");
			case "trasporto" -> Set.of("velo_centro", "velo_destra", "velo_sinistra", "velo_basso", "velo_dietro");
			case "urna" -> Set.of("velo_urna");
			case "addolorata" -> Set.of("velo_centro");
			case "massari" -> Set.of("velo_quadro");
			case "popolo" -> Set.of("velo_quadro");
			case "risorto" -> Set.of("velo_centro");
			case "alberto" -> Set.of("velo_centro", "ruote");
			case "madonna" -> Set.of("velo_centro", "baldacchino");
			case "paola" -> Set.of("velo_centro", "ruote");
			case "santo" -> Set.of("velo_centro");
			case "santa" -> Set.of("velo_centro");
			case "maria" -> Set.of("velo_centro", "baldacchino");
			case "crocifisso" -> Set.of("velo_croce");
			default -> Set.of("velo_centro");
		};
	}
}
