// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class TrattoreModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "trattoremodel"), "main");
	private final ModelPart body;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart volante;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_gamba_destro;
	private final ModelPart driver_stinco_destro;
	private final ModelPart driver_braccio_sinistro;
	private final ModelPart driver_gamba_sinistro;
	private final ModelPart driver_stinco_sinistro;
	private final ModelPart rimorchio;
	private final ModelPart rimorchio_ruota_s;
	private final ModelPart rimorchio_ruota_d;
	private final ModelPart carico_uva;
	private final ModelPart carico_olive;
	private final ModelPart carico_fieno;

	public TrattoreModel(ModelPart root) {
		this.body = root.getChild("body");
		this.wheel_fl = this.body.getChild("wheel_fl");
		this.wheel_fr = this.body.getChild("wheel_fr");
		this.wheel_rl = this.body.getChild("wheel_rl");
		this.wheel_rr = this.body.getChild("wheel_rr");
		this.volante = this.body.getChild("volante");
		this.driver = this.body.getChild("driver");
		this.driver_braccio_destro = this.driver.getChild("driver_braccio_destro");
		this.driver_gamba_destro = this.driver.getChild("driver_gamba_destro");
		this.driver_stinco_destro = this.driver.getChild("driver_stinco_destro");
		this.driver_braccio_sinistro = this.driver.getChild("driver_braccio_sinistro");
		this.driver_gamba_sinistro = this.driver.getChild("driver_gamba_sinistro");
		this.driver_stinco_sinistro = this.driver.getChild("driver_stinco_sinistro");
		this.rimorchio = this.body.getChild("rimorchio");
		this.rimorchio_ruota_s = this.rimorchio.getChild("rimorchio_ruota_s");
		this.rimorchio_ruota_d = this.rimorchio.getChild("rimorchio_ruota_d");
		this.carico_uva = this.rimorchio.getChild("carico_uva");
		this.carico_olive = this.rimorchio.getChild("carico_olive");
		this.carico_fieno = this.rimorchio.getChild("carico_fieno");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -13.0F, -28.0F, 8.0F, 6.0F, 44.0F, new CubeDeformation(0.0F))
		.texOffs(0, 50).addBox(-4.5F, -16.0F, -24.0F, 9.0F, 4.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(0, 74).addBox(-5.0F, -25.0F, -29.0F, 10.0F, 9.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 107).addBox(-4.0F, -24.0F, -31.0F, 8.0F, 7.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 116).addBox(-8.0F, -22.0F, -28.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(10, 116).addBox(-13.5F, -28.0F, 15.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(18, 116).addBox(-8.0F, -8.0F, -21.0F, 5.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 121).addBox(-11.0F, -15.0F, 6.0F, 8.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(34, 116).addBox(5.0F, -22.0F, -28.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(44, 116).addBox(10.5F, -28.0F, 15.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(52, 116).addBox(3.0F, -8.0F, -21.0F, 5.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(26, 121).addBox(3.0F, -15.0F, 6.0F, 8.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(20, 107).addBox(-4.0F, -13.0F, -32.0F, 8.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(42, 107).addBox(-5.0F, -30.0F, -20.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(52, 121).addBox(-4.5F, -39.0F, -19.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(68, 116).addBox(-5.0F, -40.0F, -20.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 179).addBox(-10.0F, -12.0F, -7.0F, 6.0F, 1.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 179).mirror().addBox(4.0F, -12.0F, -7.0F, 6.0F, 1.0F, 12.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(358, 50).addBox(-16.5F, -26.0F, -3.0F, 8.0F, 1.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(358, 50).mirror().addBox(8.5F, -26.0F, -3.0F, 8.0F, 1.0F, 20.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(56, 121).addBox(-16.5F, -25.0F, -4.0F, 8.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(56, 121).mirror().addBox(8.5F, -25.0F, -4.0F, 8.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(320, 74).addBox(-9.0F, -25.0F, -3.0F, 1.0F, 8.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(320, 74).mirror().addBox(8.0F, -25.0F, -3.0F, 1.0F, 8.0F, 18.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(414, 50).addBox(-5.0F, -18.0F, 2.0F, 10.0F, 5.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(36, 179).addBox(-5.0F, -20.0F, 2.0F, 10.0F, 2.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(50, 107).addBox(-5.0F, -25.0F, 10.0F, 10.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(74, 107).addBox(-4.0F, -27.0F, -6.0F, 8.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(132, 107).addBox(-6.0F, -26.0F, 1.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(132, 107).mirror().addBox(5.0F, -26.0F, 1.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(358, 74).addBox(-9.0F, -46.0F, 13.0F, 2.0F, 27.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(358, 74).mirror().addBox(7.0F, -46.0F, 13.0F, 2.0F, 27.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(76, 116).addBox(-9.0F, -48.0F, 13.0F, 18.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(136, 107).addBox(-1.5F, -51.0F, 12.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(116, 116).addBox(-4.0F, -30.0F, 15.2F, 8.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(68, 74).addBox(-2.5F, -7.0F, -7.0F, 5.0F, 14.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(58, 50).addBox(-2.5F, -3.0F, -7.0F, 5.0F, 6.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(96, 50).addBox(-2.5F, -4.0F, -6.0F, 5.0F, 8.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(130, 50).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(160, 50).addBox(-2.5F, -6.0F, -4.0F, 5.0F, 12.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(186, 50).addBox(-2.5F, -7.0F, -3.0F, 5.0F, 14.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(9.5F, -7.0F, -19.5F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(106, 74).addBox(-2.5F, -7.0F, -7.0F, 5.0F, 14.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(208, 50).addBox(-2.5F, -3.0F, -7.0F, 5.0F, 6.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(246, 50).addBox(-2.5F, -4.0F, -6.0F, 5.0F, 8.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(280, 50).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(310, 50).addBox(-2.5F, -6.0F, -4.0F, 5.0F, 12.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(336, 50).addBox(-2.5F, -7.0F, -3.0F, 5.0F, 14.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-9.5F, -7.0F, -19.5F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(104, 0).addBox(-3.5F, -12.0F, -12.0F, 7.0F, 24.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(144, 74).addBox(-3.5F, -3.0F, -12.0F, 7.0F, 6.0F, 24.0F, new CubeDeformation(-0.03F))
		.texOffs(166, 0).addBox(-3.5F, -6.0F, -11.0F, 7.0F, 12.0F, 22.0F, new CubeDeformation(-0.03F))
		.texOffs(224, 0).addBox(-3.5F, -7.0F, -10.0F, 7.0F, 14.0F, 20.0F, new CubeDeformation(-0.03F))
		.texOffs(278, 0).addBox(-3.5F, -8.0F, -9.0F, 7.0F, 16.0F, 18.0F, new CubeDeformation(-0.03F))
		.texOffs(328, 0).addBox(-3.5F, -9.0F, -8.0F, 7.0F, 18.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(374, 0).addBox(-3.5F, -10.0F, -7.0F, 7.0F, 20.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(416, 0).addBox(-3.5F, -11.0F, -6.0F, 7.0F, 22.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(206, 74).addBox(-3.5F, -12.0F, -3.0F, 7.0F, 24.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.0F, -12.0F, 8.5F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(0, 131).addBox(-3.5F, -12.0F, -12.0F, 7.0F, 24.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(232, 74).addBox(-3.5F, -3.0F, -12.0F, 7.0F, 6.0F, 24.0F, new CubeDeformation(-0.03F))
		.texOffs(454, 0).addBox(-3.5F, -6.0F, -11.0F, 7.0F, 12.0F, 22.0F, new CubeDeformation(-0.03F))
		.texOffs(62, 131).addBox(-3.5F, -7.0F, -10.0F, 7.0F, 14.0F, 20.0F, new CubeDeformation(-0.03F))
		.texOffs(116, 131).addBox(-3.5F, -8.0F, -9.0F, 7.0F, 16.0F, 18.0F, new CubeDeformation(-0.03F))
		.texOffs(166, 131).addBox(-3.5F, -9.0F, -8.0F, 7.0F, 18.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(212, 131).addBox(-3.5F, -10.0F, -7.0F, 7.0F, 20.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(254, 131).addBox(-3.5F, -11.0F, -6.0F, 7.0F, 22.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(294, 74).addBox(-3.5F, -12.0F, -3.0F, 7.0F, 24.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.0F, -12.0F, 8.5F));

		PartDefinition volante = body.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(96, 107).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(100, 107).addBox(-4.0F, -1.0F, -4.0F, 8.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -27.0F, -3.5F, 0.5585F, 0.0F, 0.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(74, 179).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(456, 50).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(146, 179).addBox(-4.0F, -18.0F, -4.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.5F))
		.texOffs(0, 192).addBox(-7.0F, -15.0F, -7.0F, 14.0F, 1.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -20.0F, 6.0F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(98, 179).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.9425F, 0.0F, 0.1222F));

		PartDefinition driver_gamba_destro = driver.addOrReplaceChild("driver_gamba_destro", CubeListBuilder.create().texOffs(110, 179).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -1.0F, 0.0F, -1.3614F, 0.0F, -0.1396F));

		PartDefinition driver_stinco_destro = driver.addOrReplaceChild("driver_stinco_destro", CubeListBuilder.create().texOffs(74, 121).addBox(-1.5F, 0.0F, -1.4F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(148, 107).addBox(-1.5F, 7.0F, -3.4F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.6F, -1.6F, -7.0F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(122, 179).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.9425F, 0.0F, -0.1222F));

		PartDefinition driver_gamba_sinistro = driver.addOrReplaceChild("driver_gamba_sinistro", CubeListBuilder.create().texOffs(134, 179).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -1.0F, 0.0F, -1.3614F, 0.0F, 0.1396F));

		PartDefinition driver_stinco_sinistro = driver.addOrReplaceChild("driver_stinco_sinistro", CubeListBuilder.create().texOffs(86, 121).addBox(-1.5F, 0.0F, -1.4F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(164, 107).addBox(-1.5F, 7.0F, -3.4F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(2.6F, -1.6F, -7.0F));

		PartDefinition rimorchio = body.addOrReplaceChild("rimorchio", CubeListBuilder.create().texOffs(0, 207).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(292, 131).addBox(-8.0F, -3.0F, 14.0F, 16.0F, 3.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(0, 225).addBox(-14.0F, -4.0F, 14.0F, 28.0F, 1.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(404, 131).addBox(-14.0F, -12.0F, 14.0F, 1.0F, 8.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(404, 131).mirror().addBox(13.0F, -12.0F, 14.0F, 1.0F, 8.0F, 40.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(180, 107).addBox(-13.0F, -12.0F, 14.0F, 26.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(234, 107).addBox(-13.0F, -12.0F, 53.0F, 26.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(132, 116).addBox(-3.0F, -4.0F, 54.0F, 6.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.0F, 20.0F));

		PartDefinition rimorchio_ruota_s = rimorchio.addOrReplaceChild("rimorchio_ruota_s", CubeListBuilder.create().texOffs(366, 74).addBox(-2.0F, -7.0F, -7.0F, 4.0F, 14.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(0, 266).addBox(-2.0F, -3.0F, -7.0F, 4.0F, 6.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(36, 266).addBox(-2.0F, -4.0F, -6.0F, 4.0F, 8.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(68, 266).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(488, 50).addBox(-2.0F, -6.0F, -4.0F, 4.0F, 12.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(96, 266).addBox(-2.0F, -7.0F, -3.0F, 4.0F, 14.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(11.5F, 2.0F, 35.0F));

		PartDefinition rimorchio_ruota_d = rimorchio.addOrReplaceChild("rimorchio_ruota_d", CubeListBuilder.create().texOffs(402, 74).addBox(-2.0F, -7.0F, -7.0F, 4.0F, 14.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(116, 266).addBox(-2.0F, -3.0F, -7.0F, 4.0F, 6.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(152, 266).addBox(-2.0F, -4.0F, -6.0F, 4.0F, 8.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(184, 266).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(212, 266).addBox(-2.0F, -6.0F, -4.0F, 4.0F, 12.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(236, 266).addBox(-2.0F, -7.0F, -3.0F, 4.0F, 14.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-11.5F, 2.0F, 35.0F));

		PartDefinition carico_uva = rimorchio.addOrReplaceChild("carico_uva", CubeListBuilder.create().texOffs(56, 192).addBox(0.0F, -5.0F, -18.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(-12.0F, -5.0F, -18.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(0.0F, -5.0F, -9.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(-12.0F, -5.0F, -9.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(0.0F, -5.0F, 0.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(-12.0F, -5.0F, 0.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(0.0F, -5.0F, 9.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(-12.0F, -5.0F, 9.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(0.0F, -10.0F, -14.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(-12.0F, -10.0F, -14.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(0.0F, -10.0F, -5.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 192).addBox(-12.0F, -10.0F, -5.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 34.0F));

		PartDefinition carico_olive = rimorchio.addOrReplaceChild("carico_olive", CubeListBuilder.create().texOffs(98, 192).addBox(0.0F, -5.0F, -18.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(-12.0F, -5.0F, -18.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(0.0F, -5.0F, -9.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(-12.0F, -5.0F, -9.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(0.0F, -5.0F, 0.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(-12.0F, -5.0F, 0.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(0.0F, -5.0F, 9.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(-12.0F, -5.0F, 9.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(0.0F, -10.0F, -14.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(-12.0F, -10.0F, -14.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(0.0F, -10.0F, -5.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(98, 192).addBox(-12.0F, -10.0F, -5.0F, 12.0F, 5.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 34.0F));

		PartDefinition carico_fieno = rimorchio.addOrReplaceChild("carico_fieno", CubeListBuilder.create().texOffs(0, 286).addBox(0.0F, -9.0F, -18.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(-13.0F, -9.0F, -18.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(0.0F, -9.0F, -6.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(-13.0F, -9.0F, -6.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(0.0F, -9.0F, 6.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(-13.0F, -9.0F, 6.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(0.0F, -18.0F, -12.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(-13.0F, -18.0F, -12.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(0.0F, -18.0F, 0.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 286).addBox(-13.0F, -18.0F, 0.0F, 13.0F, 9.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 34.0F));

		return LayerDefinition.create(meshdefinition, 512, 512);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}