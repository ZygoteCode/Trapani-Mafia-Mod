// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class BiciModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "bicimodel"), "main");
	private final ModelPart body;
	private final ModelPart front_wheel;
	private final ModelPart rear_wheel;
	private final ModelPart tubo_giu_alto;
	private final ModelPart tubo_giu_basso;
	private final ModelPart tubo_sella;
	private final ModelPart foderi_bassi;
	private final ModelPart foderi_alti;
	private final ModelPart cannotto;
	private final ModelPart forcella_destra;
	private final ModelPart forcella_sinistra;
	private final ModelPart pedali;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_braccio_sinistro;
	private final ModelPart driver_coscia_destra;
	private final ModelPart driver_stinco_destra;
	private final ModelPart driver_coscia_sinistra;
	private final ModelPart driver_stinco_sinistra;

	public BiciModel(ModelPart root) {
		this.body = root.getChild("body");
		this.front_wheel = this.body.getChild("front_wheel");
		this.rear_wheel = this.body.getChild("rear_wheel");
		this.tubo_giu_alto = this.body.getChild("tubo_giu_alto");
		this.tubo_giu_basso = this.body.getChild("tubo_giu_basso");
		this.tubo_sella = this.body.getChild("tubo_sella");
		this.foderi_bassi = this.body.getChild("foderi_bassi");
		this.foderi_alti = this.body.getChild("foderi_alti");
		this.cannotto = this.body.getChild("cannotto");
		this.forcella_destra = this.body.getChild("forcella_destra");
		this.forcella_sinistra = this.body.getChild("forcella_sinistra");
		this.pedali = this.body.getChild("pedali");
		this.driver = this.body.getChild("driver");
		this.driver_braccio_destro = this.driver.getChild("driver_braccio_destro");
		this.driver_braccio_sinistro = this.driver.getChild("driver_braccio_sinistro");
		this.driver_coscia_destra = this.driver.getChild("driver_coscia_destra");
		this.driver_stinco_destra = this.driver.getChild("driver_stinco_destra");
		this.driver_coscia_sinistra = this.driver.getChild("driver_coscia_sinistra");
		this.driver_stinco_sinistra = this.driver.getChild("driver_stinco_sinistra");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(32, 22).addBox(-1.4F, -11.0F, 5.5F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.25F))
		.texOffs(52, 22).addBox(0.4F, -11.0F, 5.5F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.25F))
		.texOffs(68, 22).addBox(-1.5F, -11.2F, -12.5F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.25F))
		.texOffs(64, 35).addBox(-1.5F, -11.4F, 5.5F, 3.0F, 1.0F, 8.0F, new CubeDeformation(-0.25F))
		.texOffs(86, 35).addBox(-2.0F, -6.2F, 0.5F, 1.0F, 3.0F, 9.0F, new CubeDeformation(-0.25F))
		.texOffs(10, 30).addBox(1.0F, -5.0F, 6.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.3F))
		.texOffs(38, 30).addBox(-0.5F, -17.0F, -6.7F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(12, 20).addBox(-5.0F, -18.0F, -6.2F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F))
		.texOffs(42, 30).addBox(-5.1F, -18.0F, -6.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F))
		.texOffs(50, 30).addBox(-5.1F, -18.0F, -3.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
		.texOffs(56, 30).addBox(4.1F, -18.0F, -6.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F))
		.texOffs(64, 30).addBox(4.1F, -18.0F, -3.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
		.texOffs(34, 20).addBox(-3.2F, -18.6F, -6.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(70, 30).addBox(-0.5F, -17.0F, 3.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(96, 22).addBox(-1.5F, -17.6F, 1.6F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.1F))
		.texOffs(38, 20).addBox(0.2F, -16.6F, 5.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F))
		.texOffs(42, 20).addBox(-1.2F, -16.6F, 5.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F))
		.texOffs(0, 47).addBox(-3.5F, -16.0F, -12.6F, 7.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(112, 22).addBox(1.5F, -11.0F, -10.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.35F))
		.texOffs(116, 22).addBox(-2.5F, -11.0F, -10.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.35F))
		.texOffs(74, 30).addBox(-1.5F, -14.2F, -13.4F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.35F))
		.texOffs(24, 47).addBox(-2.0F, -13.2F, 6.0F, 4.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F))
		.texOffs(46, 20).addBox(-1.0F, -12.0F, 12.2F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F))
		.texOffs(106, 35).addBox(-2.0F, -16.0F, 6.5F, 4.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition front_wheel = body.addOrReplaceChild("front_wheel", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -5.0F, -5.0F, 1.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(0, 20).addBox(-1.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -5.0F, -9.0F));

		PartDefinition rear_wheel = body.addOrReplaceChild("rear_wheel", CubeListBuilder.create().texOffs(22, 0).addBox(-0.5F, -5.0F, -5.0F, 1.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(6, 20).addBox(-1.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -5.0F, 9.0F));

		PartDefinition tubo_giu_alto = body.addOrReplaceChild("tubo_giu_alto", CubeListBuilder.create().texOffs(0, 22).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0.0F, -11.5F, -6.8F, -0.9007F, 0.0F, 0.0F));

		PartDefinition tubo_giu_basso = body.addOrReplaceChild("tubo_giu_basso", CubeListBuilder.create().texOffs(0, 30).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0.0F, -6.2F, -2.6F, -0.4412F, 0.0F, 0.0F));

		PartDefinition tubo_sella = body.addOrReplaceChild("tubo_sella", CubeListBuilder.create().texOffs(0, 35).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 11.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0.0F, -4.5F, 1.0F, 1.3461F, 0.0F, 0.0F));

		PartDefinition foderi_bassi = body.addOrReplaceChild("foderi_bassi", CubeListBuilder.create().texOffs(24, 35).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0.0F, -4.5F, 1.0F, 0.0624F, 0.0F, 0.0F));

		PartDefinition foderi_alti = body.addOrReplaceChild("foderi_alti", CubeListBuilder.create().texOffs(42, 35).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0.0F, -5.0F, 9.0F, 2.1751F, 0.0F, 0.0F));

		PartDefinition cannotto = body.addOrReplaceChild("cannotto", CubeListBuilder.create().texOffs(16, 22).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.5F, -6.8F, 1.401F, 0.0F, 0.0F));

		PartDefinition forcella_destra = body.addOrReplaceChild("forcella_destra", CubeListBuilder.create().texOffs(28, 22).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(-1.0F, -11.5F, -6.8F, 0.2094F, 0.0F, 0.0F));

		PartDefinition forcella_sinistra = body.addOrReplaceChild("forcella_sinistra", CubeListBuilder.create().texOffs(48, 22).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(1.0F, -11.5F, -6.8F, 0.2094F, 0.0F, 0.0F));

		PartDefinition pedali = body.addOrReplaceChild("pedali", CubeListBuilder.create().texOffs(14, 30).addBox(-2.1F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F))
		.texOffs(18, 30).addBox(-3.6F, -3.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
		.texOffs(26, 30).addBox(1.1F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F))
		.texOffs(30, 30).addBox(1.6F, 2.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
		.texOffs(88, 22).addBox(-1.9F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F)), PartPose.offset(0.0F, -4.5F, 1.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(0, 57).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(44, 0).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -16.6F, 3.2F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(24, 57).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.7156F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(36, 57).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.7156F, 0.0F, -0.1222F));

		PartDefinition driver_coscia_destra = driver.addOrReplaceChild("driver_coscia_destra", CubeListBuilder.create().texOffs(44, 47).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -0.8F, 0.0F, 0.8273F, 0.0F, 0.0F));

		PartDefinition driver_stinco_destra = driver.addOrReplaceChild("driver_stinco_destra", CubeListBuilder.create().texOffs(48, 57).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, 3.9378F, 5.1529F, -0.9181F, 0.0F, 0.0F));

		PartDefinition driver_coscia_sinistra = driver.addOrReplaceChild("driver_coscia_sinistra", CubeListBuilder.create().texOffs(56, 47).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -0.8F, 0.0F, -0.1358F, 0.0F, 0.0F));

		PartDefinition driver_stinco_sinistra = driver.addOrReplaceChild("driver_stinco_sinistra", CubeListBuilder.create().texOffs(60, 57).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 6.1355F, -0.9477F, -0.206F, 0.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}