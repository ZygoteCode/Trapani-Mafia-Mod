// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class Vara<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "vara"), "main");
	private final ModelPart vara;
	private final ModelPart fiamme;
	private final ModelPart velo_centro;
	private final ModelPart velo_centro_testa;
	private final ModelPart velo_centro_spiovente_destra;
	private final ModelPart velo_centro_spiovente_sinistra;
	private final ModelPart velo_centro_spiovente_davanti;
	private final ModelPart velo_centro_spiovente_dietro;
	private final ModelPart velo_destra;
	private final ModelPart velo_destra_testa;
	private final ModelPart velo_destra_spiovente_destra;
	private final ModelPart velo_destra_spiovente_sinistra;
	private final ModelPart velo_destra_spiovente_davanti;
	private final ModelPart velo_destra_spiovente_dietro;
	private final ModelPart velo_sinistra;
	private final ModelPart velo_sinistra_testa;
	private final ModelPart velo_sinistra_spiovente_destra;
	private final ModelPart velo_sinistra_spiovente_sinistra;
	private final ModelPart velo_sinistra_spiovente_davanti;
	private final ModelPart velo_sinistra_spiovente_dietro;
	private final ModelPart velo_basso;
	private final ModelPart velo_basso_testa;
	private final ModelPart velo_basso_spiovente_destra;
	private final ModelPart velo_basso_spiovente_sinistra;
	private final ModelPart velo_basso_spiovente_davanti;
	private final ModelPart velo_basso_spiovente_dietro;
	private final ModelPart velo_dietro;
	private final ModelPart velo_dietro_testa;
	private final ModelPart velo_dietro_spiovente_destra;
	private final ModelPart velo_dietro_spiovente_sinistra;
	private final ModelPart velo_dietro_spiovente_davanti;
	private final ModelPart velo_dietro_spiovente_dietro;
	private final ModelPart velo_croce;
	private final ModelPart velo_croce_china;
	private final ModelPart velo_urna;
	private final ModelPart velo_quadro;
	private final ModelPart baldacchino;
	private final ModelPart ruote;
	private final ModelPart cavalletti;
	private final ModelPart portatori;
	private final ModelPart uomo_0;
	private final ModelPart uomo_1;
	private final ModelPart uomo_2;
	private final ModelPart uomo_3;
	private final ModelPart uomo_4;
	private final ModelPart uomo_5;
	private final ModelPart uomo_6;
	private final ModelPart uomo_7;

	public Vara(ModelPart root) {
		this.vara = root.getChild("vara");
		this.fiamme = this.vara.getChild("fiamme");
		this.velo_centro = this.vara.getChild("velo_centro");
		this.velo_centro_testa = this.velo_centro.getChild("velo_centro_testa");
		this.velo_centro_spiovente_destra = this.velo_centro.getChild("velo_centro_spiovente_destra");
		this.velo_centro_spiovente_sinistra = this.velo_centro.getChild("velo_centro_spiovente_sinistra");
		this.velo_centro_spiovente_davanti = this.velo_centro.getChild("velo_centro_spiovente_davanti");
		this.velo_centro_spiovente_dietro = this.velo_centro.getChild("velo_centro_spiovente_dietro");
		this.velo_destra = this.vara.getChild("velo_destra");
		this.velo_destra_testa = this.velo_destra.getChild("velo_destra_testa");
		this.velo_destra_spiovente_destra = this.velo_destra.getChild("velo_destra_spiovente_destra");
		this.velo_destra_spiovente_sinistra = this.velo_destra.getChild("velo_destra_spiovente_sinistra");
		this.velo_destra_spiovente_davanti = this.velo_destra.getChild("velo_destra_spiovente_davanti");
		this.velo_destra_spiovente_dietro = this.velo_destra.getChild("velo_destra_spiovente_dietro");
		this.velo_sinistra = this.vara.getChild("velo_sinistra");
		this.velo_sinistra_testa = this.velo_sinistra.getChild("velo_sinistra_testa");
		this.velo_sinistra_spiovente_destra = this.velo_sinistra.getChild("velo_sinistra_spiovente_destra");
		this.velo_sinistra_spiovente_sinistra = this.velo_sinistra.getChild("velo_sinistra_spiovente_sinistra");
		this.velo_sinistra_spiovente_davanti = this.velo_sinistra.getChild("velo_sinistra_spiovente_davanti");
		this.velo_sinistra_spiovente_dietro = this.velo_sinistra.getChild("velo_sinistra_spiovente_dietro");
		this.velo_basso = this.vara.getChild("velo_basso");
		this.velo_basso_testa = this.velo_basso.getChild("velo_basso_testa");
		this.velo_basso_spiovente_destra = this.velo_basso.getChild("velo_basso_spiovente_destra");
		this.velo_basso_spiovente_sinistra = this.velo_basso.getChild("velo_basso_spiovente_sinistra");
		this.velo_basso_spiovente_davanti = this.velo_basso.getChild("velo_basso_spiovente_davanti");
		this.velo_basso_spiovente_dietro = this.velo_basso.getChild("velo_basso_spiovente_dietro");
		this.velo_dietro = this.vara.getChild("velo_dietro");
		this.velo_dietro_testa = this.velo_dietro.getChild("velo_dietro_testa");
		this.velo_dietro_spiovente_destra = this.velo_dietro.getChild("velo_dietro_spiovente_destra");
		this.velo_dietro_spiovente_sinistra = this.velo_dietro.getChild("velo_dietro_spiovente_sinistra");
		this.velo_dietro_spiovente_davanti = this.velo_dietro.getChild("velo_dietro_spiovente_davanti");
		this.velo_dietro_spiovente_dietro = this.velo_dietro.getChild("velo_dietro_spiovente_dietro");
		this.velo_croce = this.vara.getChild("velo_croce");
		this.velo_croce_china = this.vara.getChild("velo_croce_china");
		this.velo_urna = this.vara.getChild("velo_urna");
		this.velo_quadro = this.vara.getChild("velo_quadro");
		this.baldacchino = this.vara.getChild("baldacchino");
		this.ruote = root.getChild("ruote");
		this.cavalletti = root.getChild("cavalletti");
		this.portatori = root.getChild("portatori");
		this.uomo_0 = this.portatori.getChild("uomo_0");
		this.uomo_1 = this.portatori.getChild("uomo_1");
		this.uomo_2 = this.portatori.getChild("uomo_2");
		this.uomo_3 = this.portatori.getChild("uomo_3");
		this.uomo_4 = this.portatori.getChild("uomo_4");
		this.uomo_5 = this.portatori.getChild("uomo_5");
		this.uomo_6 = this.portatori.getChild("uomo_6");
		this.uomo_7 = this.portatori.getChild("uomo_7");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition vara = partdefinition.addOrReplaceChild("vara", CubeListBuilder.create().texOffs(0, 0).addBox(-28.5F, -3.0F, -62.0F, 3.0F, 3.0F, 62.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-28.5F, -3.0F, 0.0F, 3.0F, 3.0F, 62.0F, new CubeDeformation(0.0F))
		.texOffs(0, 65).addBox(-29.0F, -3.5F, -64.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 65).addBox(-29.0F, -3.5F, 62.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(25.5F, -3.0F, -62.0F, 3.0F, 3.0F, 62.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(25.5F, -3.0F, 0.0F, 3.0F, 3.0F, 62.0F, new CubeDeformation(0.0F))
		.texOffs(0, 65).mirror().addBox(25.0F, -3.5F, -64.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 65).mirror().addBox(25.0F, -3.5F, 62.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(12, 65).addBox(-29.0F, -1.6F, -30.0F, 58.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(12, 65).addBox(-29.0F, -1.6F, -1.0F, 58.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(12, 65).addBox(-29.0F, -1.6F, 28.0F, 58.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 71).addBox(-23.0F, -2.0F, -39.0F, 46.0F, 27.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(0, 71).addBox(-23.0F, -2.0F, 0.0F, 46.0F, 27.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(0, 137).addBox(-25.0F, -4.0F, -37.0F, 50.0F, 2.0F, 37.0F, new CubeDeformation(0.0F))
		.texOffs(0, 137).addBox(-25.0F, -4.0F, 0.0F, 50.0F, 2.0F, 37.0F, new CubeDeformation(0.0F))
		.texOffs(0, 176).addBox(-22.0F, -8.0F, -38.0F, 44.0F, 4.0F, 38.0F, new CubeDeformation(0.0F))
		.texOffs(0, 176).addBox(-22.0F, -8.0F, 0.0F, 44.0F, 4.0F, 38.0F, new CubeDeformation(0.0F))
		.texOffs(164, 176).addBox(-26.0F, -10.0F, -38.0F, 52.0F, 2.0F, 38.0F, new CubeDeformation(0.0F))
		.texOffs(164, 176).addBox(-26.0F, -10.0F, 0.0F, 52.0F, 2.0F, 38.0F, new CubeDeformation(0.0F))
		.texOffs(0, 218).addBox(-23.0F, -12.0F, -39.0F, 46.0F, 2.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(0, 218).addBox(-23.0F, -12.0F, 0.0F, 46.0F, 2.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(134, 65).addBox(-21.0F, -4.0F, -41.0F, 42.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(226, 65).addBox(-22.0F, -10.0F, -42.0F, 44.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(134, 65).addBox(-21.0F, -4.0F, 37.0F, 42.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(226, 65).addBox(-22.0F, -10.0F, 38.0F, 44.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 259).addBox(-7.0F, -10.5F, -43.0F, 14.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 259).addBox(-7.0F, -10.5F, 42.0F, 14.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 268).addBox(-22.0F, -19.0F, -38.0F, 44.0F, 7.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(110, 268).addBox(-22.0F, -19.0F, 27.0F, 44.0F, 7.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(174, 137).addBox(-22.0F, -19.0F, -27.0F, 9.0F, 7.0F, 27.0F, new CubeDeformation(0.0F))
		.texOffs(174, 137).addBox(-22.0F, -19.0F, 0.0F, 9.0F, 7.0F, 27.0F, new CubeDeformation(0.0F))
		.texOffs(246, 137).mirror().addBox(13.0F, -19.0F, -27.0F, 9.0F, 7.0F, 27.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(246, 137).addBox(13.0F, -19.0F, 0.0F, 9.0F, 7.0F, 27.0F, new CubeDeformation(0.0F))
		.texOffs(220, 268).addBox(-22.0F, -19.0F, -38.0F, 44.0F, 7.0F, 11.0F, new CubeDeformation(0.7F))
		.texOffs(330, 268).addBox(-22.0F, -19.0F, 27.0F, 44.0F, 7.0F, 11.0F, new CubeDeformation(0.7F))
		.texOffs(318, 137).addBox(-22.0F, -19.0F, -27.0F, 9.0F, 7.0F, 27.0F, new CubeDeformation(0.7F))
		.texOffs(318, 137).addBox(-22.0F, -19.0F, 0.0F, 9.0F, 7.0F, 27.0F, new CubeDeformation(0.7F))
		.texOffs(390, 137).mirror().addBox(13.0F, -19.0F, -27.0F, 9.0F, 7.0F, 27.0F, new CubeDeformation(0.7F)).mirror(false)
		.texOffs(390, 137).addBox(13.0F, -19.0F, 0.0F, 9.0F, 7.0F, 27.0F, new CubeDeformation(0.7F))
		.texOffs(30, 259).addBox(-21.2F, -21.5F, -2.7F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(46, 259).addBox(-19.6F, -21.5F, 7.7F, 6.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(66, 259).addBox(-18.2F, -22.5F, 14.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(-16.8F, -23.5F, 19.9F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(16, 286).addBox(-12.6F, -22.5F, 23.1F, 6.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(82, 259).addBox(-7.2F, -21.5F, 27.1F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(100, 259).addBox(-4.6F, -21.5F, 30.4F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(118, 259).addBox(-1.7F, -20.5F, 29.1F, 5.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(136, 259).addBox(4.3F, -20.5F, 28.9F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(158, 259).addBox(6.0F, -21.5F, 23.4F, 5.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(38, 286).addBox(11.2F, -23.5F, 19.5F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(176, 259).addBox(11.6F, -20.5F, 11.0F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(54, 286).addBox(13.9F, -23.5F, 5.6F, 5.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(196, 259).addBox(14.4F, -20.5F, -0.7F, 6.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(72, 286).addBox(15.8F, -22.5F, -12.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(216, 259).addBox(13.1F, -21.5F, -19.1F, 5.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(92, 286).addBox(9.7F, -23.5F, -24.9F, 6.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(234, 259).addBox(6.8F, -21.5F, -27.3F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(250, 259).addBox(5.3F, -21.5F, -31.8F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 296).addBox(1.6F, -23.5F, -37.1F, 4.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(18, 296).addBox(-4.1F, -23.5F, -36.2F, 4.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(266, 259).addBox(-8.1F, -21.5F, -33.8F, 5.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(284, 259).addBox(-12.6F, -21.5F, -30.9F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(300, 259).addBox(-14.8F, -21.5F, -22.4F, 6.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(36, 296).addBox(-20.1F, -23.5F, -19.2F, 6.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(112, 286).addBox(-20.3F, -23.5F, -9.9F, 6.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(344, 176).addBox(-13.0F, -15.0F, -27.0F, 26.0F, 3.0F, 27.0F, new CubeDeformation(0.0F))
		.texOffs(344, 176).addBox(-13.0F, -15.0F, 0.0F, 26.0F, 3.0F, 27.0F, new CubeDeformation(0.0F))
		.texOffs(462, 137).addBox(-19.5F, -40.0F, -33.5F, 3.0F, 24.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(320, 259).addBox(-20.5F, -26.0F, -34.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(340, 259).addBox(-19.0F, -24.0F, -34.4F, 2.0F, 8.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(462, 137).addBox(16.5F, -40.0F, -33.5F, 3.0F, 24.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(320, 259).addBox(15.5F, -26.0F, -34.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(340, 259).addBox(17.0F, -24.0F, -34.4F, 2.0F, 8.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(462, 137).addBox(-19.5F, -40.0F, 30.5F, 3.0F, 24.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(320, 259).addBox(-20.5F, -26.0F, 29.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(340, 259).addBox(-19.0F, -24.0F, 29.6F, 2.0F, 8.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(462, 137).addBox(16.5F, -40.0F, 30.5F, 3.0F, 24.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(320, 259).addBox(15.5F, -26.0F, 29.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(340, 259).addBox(17.0F, -24.0F, 29.6F, 2.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

		PartDefinition fiamme = vara.addOrReplaceChild("fiamme", CubeListBuilder.create().texOffs(344, 259).addBox(-19.0F, -45.5F, -33.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(344, 259).addBox(17.0F, -45.5F, -33.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(344, 259).addBox(-19.0F, -45.5F, 31.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(344, 259).addBox(17.0F, -45.5F, 31.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition velo_centro = vara.addOrReplaceChild("velo_centro", CubeListBuilder.create().texOffs(0, 307).addBox(-10.0F, -6.0F, -8.5F, 20.0F, 6.0F, 17.0F, new CubeDeformation(0.0F))
		.texOffs(170, 218).addBox(-9.0F, -25.0F, -7.0F, 18.0F, 20.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(450, 176).addBox(-8.0F, -42.0F, -5.5F, 16.0F, 18.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(440, 268).addBox(-7.0F, -45.0F, -4.5F, 14.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -15.0F, 2.0F));

		PartDefinition velo_centro_testa = velo_centro.addOrReplaceChild("velo_centro_testa", CubeListBuilder.create().texOffs(74, 307).addBox(-4.5F, -11.0F, -5.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(352, 259).addBox(-3.5F, -12.0F, -4.5F, 7.0F, 1.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -43.0F, 0.0F, -0.1571F, 0.0F, 0.0698F));

		PartDefinition velo_centro_spiovente_destra = velo_centro.addOrReplaceChild("velo_centro_spiovente_destra", CubeListBuilder.create().texOffs(110, 307).addBox(-1.0F, -0.5F, -5.0F, 2.0F, 12.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.6F, -52.5F, 0.0F, 0.0F, 0.0F, 0.384F));

		PartDefinition velo_centro_spiovente_sinistra = velo_centro.addOrReplaceChild("velo_centro_spiovente_sinistra", CubeListBuilder.create().texOffs(130, 307).addBox(-1.0F, -0.5F, -5.0F, 2.0F, 12.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.6F, -52.5F, 0.0F, 0.0F, 0.0F, -0.384F));

		PartDefinition velo_centro_spiovente_davanti = velo_centro.addOrReplaceChild("velo_centro_spiovente_davanti", CubeListBuilder.create().texOffs(486, 268).addBox(-5.0F, 0.0F, -1.0F, 10.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -52.0F, -4.2F, -0.2269F, 0.0F, 0.0F));

		PartDefinition velo_centro_spiovente_dietro = velo_centro.addOrReplaceChild("velo_centro_spiovente_dietro", CubeListBuilder.create().texOffs(0, 330).addBox(-5.0F, 0.0F, -1.0F, 10.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -52.0F, 2.6F, 0.2269F, 0.0F, 0.0F));

		PartDefinition velo_destra = vara.addOrReplaceChild("velo_destra", CubeListBuilder.create().texOffs(150, 307).addBox(-9.0F, -6.0F, -7.5F, 18.0F, 6.0F, 15.0F, new CubeDeformation(0.0F))
		.texOffs(234, 218).addBox(-8.0F, -23.0F, -6.0F, 16.0F, 18.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(290, 218).addBox(-7.0F, -40.0F, -5.0F, 14.0F, 18.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(58, 296).addBox(-6.0F, -43.0F, -4.0F, 12.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 345).addBox(5.36F, -40.0F, -7.92F, 3.0F, 15.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(68, 330).addBox(2.832F, -42.0F, -7.92F, 5.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-13.0F, -15.0F, -10.0F, 0.0F, -0.2443F, -0.0524F));

		PartDefinition velo_destra_testa = velo_destra.addOrReplaceChild("velo_destra_testa", CubeListBuilder.create().texOffs(216, 307).addBox(-4.0F, -11.0F, -5.0F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(380, 259).addBox(-3.0F, -12.0F, -4.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -41.0F, 0.0F, -0.1571F, 0.0F, -0.0698F));

		PartDefinition velo_destra_spiovente_destra = velo_destra.addOrReplaceChild("velo_destra_spiovente_destra", CubeListBuilder.create().texOffs(248, 307).addBox(-1.0F, -0.5F, -4.52F, 2.0F, 12.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.168F, -50.5F, 0.0F, 0.0F, 0.0F, 0.384F));

		PartDefinition velo_destra_spiovente_sinistra = velo_destra.addOrReplaceChild("velo_destra_spiovente_sinistra", CubeListBuilder.create().texOffs(266, 307).addBox(-1.0F, -0.5F, -4.52F, 2.0F, 12.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.168F, -50.5F, 0.0F, 0.0F, 0.0F, -0.384F));

		PartDefinition velo_destra_spiovente_davanti = velo_destra.addOrReplaceChild("velo_destra_spiovente_davanti", CubeListBuilder.create().texOffs(24, 330).addBox(-4.6F, 0.0F, -1.0F, 9.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -50.0F, -3.696F, -0.2269F, 0.0F, 0.0F));

		PartDefinition velo_destra_spiovente_dietro = velo_destra.addOrReplaceChild("velo_destra_spiovente_dietro", CubeListBuilder.create().texOffs(46, 330).addBox(-4.6F, 0.0F, -1.0F, 9.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -50.0F, 2.288F, 0.2269F, 0.0F, 0.0F));

		PartDefinition velo_sinistra = vara.addOrReplaceChild("velo_sinistra", CubeListBuilder.create().texOffs(284, 307).addBox(-9.0F, -6.0F, -7.5F, 18.0F, 6.0F, 15.0F, new CubeDeformation(0.0F))
		.texOffs(338, 218).addBox(-8.0F, -24.0F, -6.0F, 16.0F, 19.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(394, 218).addBox(-7.0F, -41.0F, -5.0F, 14.0F, 18.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(98, 296).addBox(-6.0F, -44.0F, -4.0F, 12.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(24, 345).addBox(-8.72F, -41.0F, -7.92F, 3.0F, 15.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(140, 330).addBox(-8.432F, -43.0F, -7.92F, 5.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(13.0F, -15.0F, 9.0F, 0.0F, 0.1745F, 0.0524F));

		PartDefinition velo_sinistra_testa = velo_sinistra.addOrReplaceChild("velo_sinistra_testa", CubeListBuilder.create().texOffs(350, 307).addBox(-4.0F, -11.0F, -5.0F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(404, 259).addBox(-3.0F, -12.0F, -4.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -42.0F, 0.0F, -0.1571F, 0.0F, 0.0698F));

		PartDefinition velo_sinistra_spiovente_destra = velo_sinistra.addOrReplaceChild("velo_sinistra_spiovente_destra", CubeListBuilder.create().texOffs(382, 307).addBox(-1.0F, -0.5F, -4.52F, 2.0F, 12.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.168F, -51.5F, 0.0F, 0.0F, 0.0F, 0.384F));

		PartDefinition velo_sinistra_spiovente_sinistra = velo_sinistra.addOrReplaceChild("velo_sinistra_spiovente_sinistra", CubeListBuilder.create().texOffs(400, 307).addBox(-1.0F, -0.5F, -4.52F, 2.0F, 12.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.168F, -51.5F, 0.0F, 0.0F, 0.0F, -0.384F));

		PartDefinition velo_sinistra_spiovente_davanti = velo_sinistra.addOrReplaceChild("velo_sinistra_spiovente_davanti", CubeListBuilder.create().texOffs(96, 330).addBox(-4.6F, 0.0F, -1.0F, 9.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -51.0F, -3.696F, -0.2269F, 0.0F, 0.0F));

		PartDefinition velo_sinistra_spiovente_dietro = velo_sinistra.addOrReplaceChild("velo_sinistra_spiovente_dietro", CubeListBuilder.create().texOffs(118, 330).addBox(-4.6F, 0.0F, -1.0F, 9.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -51.0F, 2.288F, 0.2269F, 0.0F, 0.0F));

		PartDefinition velo_basso = vara.addOrReplaceChild("velo_basso", CubeListBuilder.create().texOffs(418, 307).addBox(-9.0F, -6.0F, -7.5F, 18.0F, 6.0F, 15.0F, new CubeDeformation(0.0F))
		.texOffs(48, 345).addBox(-8.0F, -12.0F, -6.0F, 16.0F, 7.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(104, 345).addBox(-7.0F, -19.0F, -5.0F, 14.0F, 8.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(138, 296).addBox(-6.0F, -22.0F, -4.0F, 12.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(202, 345).addBox(-8.72F, -14.0F, -7.92F, 3.0F, 10.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(212, 330).addBox(-8.432F, -21.0F, -7.92F, 5.0F, 3.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -15.0F, -19.0F, -0.1047F, -0.3491F, 0.0F));

		PartDefinition velo_basso_testa = velo_basso.addOrReplaceChild("velo_basso_testa", CubeListBuilder.create().texOffs(152, 345).addBox(-4.0F, -11.0F, -5.0F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(428, 259).addBox(-3.0F, -12.0F, -4.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, -0.1571F, 0.0F, 0.0698F));

		PartDefinition velo_basso_spiovente_destra = velo_basso.addOrReplaceChild("velo_basso_spiovente_destra", CubeListBuilder.create().texOffs(484, 307).addBox(-1.0F, -0.5F, -4.52F, 2.0F, 12.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.168F, -29.5F, 0.0F, 0.0F, 0.0F, 0.384F));

		PartDefinition velo_basso_spiovente_sinistra = velo_basso.addOrReplaceChild("velo_basso_spiovente_sinistra", CubeListBuilder.create().texOffs(184, 345).addBox(-1.0F, -0.5F, -4.52F, 2.0F, 12.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.168F, -29.5F, 0.0F, 0.0F, 0.0F, -0.384F));

		PartDefinition velo_basso_spiovente_davanti = velo_basso.addOrReplaceChild("velo_basso_spiovente_davanti", CubeListBuilder.create().texOffs(168, 330).addBox(-4.6F, 0.0F, -1.0F, 9.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -29.0F, -3.696F, -0.2269F, 0.0F, 0.0F));

		PartDefinition velo_basso_spiovente_dietro = velo_basso.addOrReplaceChild("velo_basso_spiovente_dietro", CubeListBuilder.create().texOffs(190, 330).addBox(-4.6F, 0.0F, -1.0F, 9.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -29.0F, 2.288F, 0.2269F, 0.0F, 0.0F));

		PartDefinition velo_dietro = vara.addOrReplaceChild("velo_dietro", CubeListBuilder.create().texOffs(226, 345).addBox(-8.5F, -6.0F, -7.0F, 17.0F, 6.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(442, 218).addBox(-7.5F, -21.0F, -6.0F, 15.0F, 16.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 369).addBox(-6.5F, -38.0F, -4.5F, 13.0F, 18.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(178, 296).addBox(-6.0F, -41.0F, -4.0F, 12.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -15.0F, 19.0F, 0.0F, 0.4189F, 0.0F));

		PartDefinition velo_dietro_testa = velo_dietro.addOrReplaceChild("velo_dietro_testa", CubeListBuilder.create().texOffs(288, 345).addBox(-4.0F, -11.0F, -5.0F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(452, 259).addBox(-3.0F, -12.0F, -4.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -39.0F, 0.0F, -0.1571F, 0.0F, 0.0698F));

		PartDefinition velo_dietro_spiovente_destra = velo_dietro.addOrReplaceChild("velo_dietro_spiovente_destra", CubeListBuilder.create().texOffs(320, 345).addBox(-1.0F, -0.5F, -4.36F, 2.0F, 12.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.024F, -48.5F, 0.0F, 0.0F, 0.0F, 0.384F));

		PartDefinition velo_dietro_spiovente_sinistra = velo_dietro.addOrReplaceChild("velo_dietro_spiovente_sinistra", CubeListBuilder.create().texOffs(338, 345).addBox(-1.0F, -0.5F, -4.36F, 2.0F, 12.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.024F, -48.5F, 0.0F, 0.0F, 0.0F, -0.384F));

		PartDefinition velo_dietro_spiovente_davanti = velo_dietro.addOrReplaceChild("velo_dietro_spiovente_davanti", CubeListBuilder.create().texOffs(240, 330).addBox(-3.8F, 0.0F, -1.0F, 8.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -48.0F, -3.528F, -0.2269F, 0.0F, 0.0F));

		PartDefinition velo_dietro_spiovente_dietro = velo_dietro.addOrReplaceChild("velo_dietro_spiovente_dietro", CubeListBuilder.create().texOffs(260, 330).addBox(-3.8F, 0.0F, -1.0F, 8.0F, 13.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -48.0F, 2.184F, 0.2269F, 0.0F, 0.0F));

		PartDefinition velo_croce = vara.addOrReplaceChild("velo_croce", CubeListBuilder.create().texOffs(130, 0).addBox(-3.0F, -48.0F, -3.0F, 6.0F, 48.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 296).addBox(-17.0F, -39.0F, -2.5F, 34.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(356, 345).addBox(-15.0F, -33.0F, -1.5F, 30.0F, 20.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(422, 345).addBox(-6.0F, -5.0F, -7.0F, 12.0F, 5.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -15.0F, 8.0F));

		PartDefinition velo_croce_china = vara.addOrReplaceChild("velo_croce_china", CubeListBuilder.create().texOffs(130, 0).addBox(-3.0F, -48.0F, -3.0F, 6.0F, 48.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 296).addBox(-17.0F, -39.0F, -2.5F, 34.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(356, 345).addBox(-15.0F, -33.0F, -1.5F, 30.0F, 20.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(422, 345).addBox(-6.0F, -5.0F, -7.0F, 12.0F, 5.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, 8.0F, 0.4887F, 0.0F, 0.0F));

		PartDefinition velo_urna = vara.addOrReplaceChild("velo_urna", CubeListBuilder.create().texOffs(44, 369).addBox(-12.0F, -3.0F, -24.0F, 24.0F, 3.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(44, 369).addBox(-12.0F, -3.0F, 0.0F, 24.0F, 3.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 396).addBox(-13.0F, -14.0F, -25.0F, 26.0F, 11.0F, 25.0F, new CubeDeformation(0.0F))
		.texOffs(0, 396).addBox(-13.0F, -14.0F, 0.0F, 26.0F, 11.0F, 25.0F, new CubeDeformation(0.0F))
		.texOffs(140, 369).addBox(-10.0F, -19.0F, -22.0F, 20.0F, 5.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(140, 369).addBox(-10.0F, -19.0F, 0.0F, 20.0F, 5.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(224, 369).addBox(-5.0F, -22.0F, -16.0F, 10.0F, 3.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(224, 369).addBox(-5.0F, -22.0F, 0.0F, 10.0F, 3.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -15.0F, 0.0F));

		PartDefinition velo_quadro = vara.addOrReplaceChild("velo_quadro", CubeListBuilder.create().texOffs(0, 432).addBox(-12.0F, -5.0F, -6.0F, 24.0F, 5.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(154, 0).addBox(-16.0F, -45.0F, -3.0F, 32.0F, 40.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(102, 396).addBox(-12.5F, -41.0F, -4.0F, 25.0F, 33.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(102, 396).addBox(-12.5F, -41.0F, 3.0F, 25.0F, 33.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(476, 259).addBox(-7.0F, -50.0F, -2.0F, 14.0F, 5.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(474, 137).addBox(-20.0F, -39.0F, -2.0F, 3.0F, 34.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(132, 286).addBox(-20.5F, -44.0F, -2.5F, 4.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(474, 137).mirror().addBox(17.0F, -39.0F, -2.0F, 3.0F, 34.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(132, 286).mirror().addBox(16.5F, -44.0F, -2.5F, 4.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, -15.0F, 0.0F));

		PartDefinition baldacchino = vara.addOrReplaceChild("baldacchino", CubeListBuilder.create().texOffs(230, 0).addBox(-22.0F, -58.0F, -34.0F, 2.0F, 58.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(150, 286).addBox(-22.5F, -68.0F, -34.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(230, 0).addBox(20.0F, -58.0F, -34.0F, 2.0F, 58.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(150, 286).addBox(19.5F, -68.0F, -34.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(230, 0).addBox(-22.0F, -58.0F, 32.0F, 2.0F, 58.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(150, 286).addBox(-22.5F, -68.0F, 31.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(230, 0).addBox(20.0F, -58.0F, 32.0F, 2.0F, 58.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(150, 286).addBox(19.5F, -68.0F, 31.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 449).addBox(-23.0F, -64.0F, -35.0F, 46.0F, 6.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(0, 449).addBox(-23.0F, -64.0F, 0.0F, 46.0F, 6.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(276, 369).addBox(-14.0F, -68.0F, -22.0F, 28.0F, 4.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(276, 369).addBox(-14.0F, -68.0F, 0.0F, 28.0F, 4.0F, 22.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -12.0F, 0.0F));

		PartDefinition ruote = partdefinition.addOrReplaceChild("ruote", CubeListBuilder.create().texOffs(238, 0).addBox(-25.0F, -22.0F, -35.0F, 3.0F, 22.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(238, 0).addBox(22.0F, -22.0F, -35.0F, 3.0F, 22.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(238, 0).addBox(-25.0F, -22.0F, 13.0F, 3.0F, 22.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(238, 0).addBox(22.0F, -22.0F, 13.0F, 3.0F, 22.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(322, 65).addBox(-22.0F, -12.5F, -18.0F, 44.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(322, 65).addBox(-22.0F, -12.5F, 30.0F, 44.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition cavalletti = partdefinition.addOrReplaceChild("cavalletti", CubeListBuilder.create().texOffs(488, 137).addBox(-19.0F, -30.0F, -30.0F, 2.0F, 30.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(488, 137).addBox(17.0F, -30.0F, -30.0F, 2.0F, 30.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(488, 137).addBox(-19.0F, -30.0F, 28.0F, 2.0F, 30.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(488, 137).addBox(17.0F, -30.0F, 28.0F, 2.0F, 30.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(416, 65).addBox(-19.0F, -8.0F, -30.0F, 38.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(416, 65).addBox(-19.0F, -8.0F, 28.0F, 38.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition portatori = partdefinition.addOrReplaceChild("portatori", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition uomo_0 = portatori.addOrReplaceChild("uomo_0", CubeListBuilder.create().texOffs(474, 345).addBox(0.6F, -16.0F, -2.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(474, 345).addBox(-5.6F, -16.0F, -4.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(376, 369).addBox(-5.4F, -33.0F, -3.0F, 11.0F, 17.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(410, 369).addBox(-5.0F, -43.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(72, 432).addBox(5.4F, -40.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-34.0F, 0.0F, -49.0F));

		PartDefinition uomo_1 = portatori.addOrReplaceChild("uomo_1", CubeListBuilder.create().texOffs(474, 345).addBox(0.6F, -16.0F, -2.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(474, 345).addBox(-5.6F, -16.0F, -4.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(376, 369).addBox(-5.4F, -33.0F, -3.0F, 11.0F, 17.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(410, 369).addBox(-5.0F, -43.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(72, 432).addBox(-10.4F, -40.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(34.0F, 0.0F, -49.0F));

		PartDefinition uomo_2 = portatori.addOrReplaceChild("uomo_2", CubeListBuilder.create().texOffs(474, 345).addBox(0.6F, -16.0F, -4.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(474, 345).addBox(-5.6F, -16.0F, -2.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(376, 369).addBox(-5.4F, -33.0F, -3.0F, 11.0F, 17.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(410, 369).addBox(-5.0F, -43.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(72, 432).addBox(5.4F, -40.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-34.0F, 0.0F, -18.0F));

		PartDefinition uomo_3 = portatori.addOrReplaceChild("uomo_3", CubeListBuilder.create().texOffs(474, 345).addBox(0.6F, -16.0F, -4.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(474, 345).addBox(-5.6F, -16.0F, -2.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(376, 369).addBox(-5.4F, -33.0F, -3.0F, 11.0F, 17.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(410, 369).addBox(-5.0F, -43.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(72, 432).addBox(-10.4F, -40.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(34.0F, 0.0F, -18.0F));

		PartDefinition uomo_4 = portatori.addOrReplaceChild("uomo_4", CubeListBuilder.create().texOffs(474, 345).addBox(0.6F, -16.0F, -2.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(474, 345).addBox(-5.6F, -16.0F, -4.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(376, 369).addBox(-5.4F, -33.0F, -3.0F, 11.0F, 17.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(410, 369).addBox(-5.0F, -43.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(72, 432).addBox(5.4F, -40.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-34.0F, 0.0F, 14.0F));

		PartDefinition uomo_5 = portatori.addOrReplaceChild("uomo_5", CubeListBuilder.create().texOffs(474, 345).addBox(0.6F, -16.0F, -2.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(474, 345).addBox(-5.6F, -16.0F, -4.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(376, 369).addBox(-5.4F, -33.0F, -3.0F, 11.0F, 17.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(410, 369).addBox(-5.0F, -43.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(72, 432).addBox(-10.4F, -40.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(34.0F, 0.0F, 14.0F));

		PartDefinition uomo_6 = portatori.addOrReplaceChild("uomo_6", CubeListBuilder.create().texOffs(474, 345).addBox(0.6F, -16.0F, -4.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(474, 345).addBox(-5.6F, -16.0F, -2.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(376, 369).addBox(-5.4F, -33.0F, -3.0F, 11.0F, 17.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(410, 369).addBox(-5.0F, -43.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(72, 432).addBox(5.4F, -40.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-34.0F, 0.0F, 47.0F));

		PartDefinition uomo_7 = portatori.addOrReplaceChild("uomo_7", CubeListBuilder.create().texOffs(474, 345).addBox(0.6F, -16.0F, -4.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(474, 345).addBox(-5.6F, -16.0F, -2.0F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(376, 369).addBox(-5.4F, -33.0F, -3.0F, 11.0F, 17.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(410, 369).addBox(-5.0F, -43.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(72, 432).addBox(-10.4F, -40.0F, -2.5F, 5.0F, 12.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(34.0F, 0.0F, 47.0F));

		return LayerDefinition.create(meshdefinition, 512, 512);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		vara.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		ruote.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		cavalletti.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		portatori.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}