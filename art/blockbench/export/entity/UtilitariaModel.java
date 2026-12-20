// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class UtilitariaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "utilitariamodel"), "main");
	private final ModelPart body;
	private final ModelPart cofano;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart cabin;
	private final ModelPart parabrezza;
	private final ModelPart lunotto;
	private final ModelPart volante;
	private final ModelPart vetri;
	private final ModelPart vetro_davanti;
	private final ModelPart vetro_lunotto;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_braccio_sinistro;
	private final ModelPart taxi_sign;
	private final ModelPart scuola;
	private final ModelPart istruttore;
	private final ModelPart istruttore_braccio_destro;
	private final ModelPart istruttore_braccio_sinistro;

	public UtilitariaModel(ModelPart root) {
		this.body = root.getChild("body");
		this.cofano = this.body.getChild("cofano");
		this.wheel_fl = this.body.getChild("wheel_fl");
		this.wheel_fr = this.body.getChild("wheel_fr");
		this.wheel_rl = this.body.getChild("wheel_rl");
		this.wheel_rr = this.body.getChild("wheel_rr");
		this.cabin = this.body.getChild("cabin");
		this.parabrezza = this.cabin.getChild("parabrezza");
		this.lunotto = this.cabin.getChild("lunotto");
		this.volante = this.cabin.getChild("volante");
		this.vetri = this.body.getChild("vetri");
		this.vetro_davanti = this.vetri.getChild("vetro_davanti");
		this.vetro_lunotto = this.vetri.getChild("vetro_lunotto");
		this.driver = this.body.getChild("driver");
		this.driver_braccio_destro = this.driver.getChild("driver_braccio_destro");
		this.driver_braccio_sinistro = this.driver.getChild("driver_braccio_sinistro");
		this.taxi_sign = this.body.getChild("taxi_sign");
		this.scuola = this.body.getChild("scuola");
		this.istruttore = this.body.getChild("istruttore");
		this.istruttore_braccio_destro = this.istruttore.getChild("istruttore_braccio_destro");
		this.istruttore_braccio_sinistro = this.istruttore.getChild("istruttore_braccio_sinistro");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-14.0F, -13.0F, -25.0F, 28.0F, 8.0F, 50.0F, new CubeDeformation(0.0F))
		.texOffs(0, 73).addBox(-14.0F, -12.0F, -26.0F, 28.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(58, 73).addBox(-14.0F, -12.0F, 25.0F, 28.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(116, 73).addBox(-15.0F, -7.0F, -28.0F, 30.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 80).addBox(-5.0F, -6.6F, -28.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(182, 73).addBox(-15.0F, -7.0F, 25.0F, 30.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(20, 80).addBox(-5.0F, -9.4F, 26.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 82).addBox(-10.0F, -5.0F, 22.0F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition cofano = body.addOrReplaceChild("cofano", CubeListBuilder.create().texOffs(0, 58).addBox(-13.0F, -0.6F, -14.0F, 26.0F, 1.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, -11.0F, -0.0524F, 0.0F, 0.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 89).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(80, 58).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(104, 58).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(124, 58).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(12.3F, -4.0F, -16.5F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(24, 89).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(140, 58).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(164, 58).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(184, 58).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-12.3F, -4.0F, -16.5F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(48, 89).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(200, 58).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(224, 58).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(72, 89).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(12.3F, -4.0F, 16.5F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(88, 89).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(112, 89).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(136, 89).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(156, 89).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-12.3F, -4.0F, 16.5F));

		PartDefinition cabin = body.addOrReplaceChild("cabin", CubeListBuilder.create().texOffs(156, 0).addBox(-14.0F, -12.0F, -11.0F, 1.0F, 12.0F, 29.0F, new CubeDeformation(0.0F))
		.texOffs(156, 0).mirror().addBox(13.0F, -12.0F, -11.0F, 1.0F, 12.0F, 29.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 117).addBox(-13.4F, -12.0F, -11.0F, 1.0F, 12.0F, 29.0F, new CubeDeformation(0.0F))
		.texOffs(0, 117).mirror().addBox(12.4F, -12.0F, -11.0F, 1.0F, 12.0F, 29.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 171).addBox(-13.0F, -13.0F, -4.4F, 26.0F, 1.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(84, 105).addBox(-10.0F, -20.6F, -4.0F, 1.0F, 8.0F, 1.0F, new CubeDeformation(-0.36F))
		.texOffs(0, 192).addBox(-17.0F, -3.6F, -9.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(8, 192).addBox(14.0F, -3.6F, -9.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(14, 82).addBox(-12.6F, -2.6F, -11.0F, 25.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(88, 105).addBox(-10.0F, -7.0F, 3.4F, 8.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(16, 192).addBox(-8.0F, -10.4F, 3.8F, 4.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(108, 105).addBox(2.0F, -7.0F, 3.4F, 8.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(26, 192).addBox(4.0F, -10.4F, 3.8F, 4.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(128, 105).addBox(-11.0F, -6.0F, 13.6F, 22.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -13.0F, 0.0F));

		PartDefinition parabrezza = cabin.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(172, 89).addBox(-13.0F, -14.0F, -0.5F, 26.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(40, 80).addBox(0.0F, -1.8F, -0.8F, 9.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(58, 80).addBox(-10.0F, -1.8F, -0.8F, 9.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -11.0F, -0.5236F, 0.0F, 0.0F));

		PartDefinition lunotto = cabin.addOrReplaceChild("lunotto", CubeListBuilder.create().texOffs(0, 158).addBox(-13.0F, -12.0F, -0.6F, 26.0F, 12.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 18.0F, 0.2094F, 0.0F, 0.0F));

		PartDefinition volante = cabin.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(72, 82).addBox(-3.0F, -3.2F, 0.0F, 6.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -0.6F, -7.0F, 0.5236F, 0.0F, 0.0F));

		PartDefinition vetri = body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(60, 117).addBox(-13.4F, -12.0F, -11.0F, 0.0F, 12.0F, 29.0F, new CubeDeformation(0.0F))
		.texOffs(60, 117).mirror().addBox(13.4F, -12.0F, -11.0F, 0.0F, 12.0F, 29.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, -13.0F, 0.0F));

		PartDefinition vetro_davanti = vetri.addOrReplaceChild("vetro_davanti", CubeListBuilder.create().texOffs(0, 105).addBox(-11.0F, -13.0F, 0.0F, 22.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -11.0F, -0.5236F, 0.0F, 0.0F));

		PartDefinition vetro_lunotto = vetri.addOrReplaceChild("vetro_lunotto", CubeListBuilder.create().texOffs(44, 105).addBox(-10.0F, -10.0F, 0.0F, 20.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 18.0F, 0.2094F, 0.0F, 0.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(226, 89).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(92, 171).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(6.0F, -8.0F, 0.6F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(244, 58).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -1.0123F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(176, 105).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -1.0123F, 0.0F, -0.1222F));

		PartDefinition taxi_sign = body.addOrReplaceChild("taxi_sign", CubeListBuilder.create().texOffs(188, 105).addBox(-8.5F, -7.4F, 1.0F, 17.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -26.0F, 0.0F));

		PartDefinition scuola = body.addOrReplaceChild("scuola", CubeListBuilder.create().texOffs(124, 171).addBox(-12.5F, -14.0F, 2.5F, 25.0F, 13.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(36, 192).addBox(6.0F, -1.0F, 3.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(44, 192).addBox(-8.0F, -1.0F, 3.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 196).addBox(-14.05F, 14.0F, -24.0F, 0.0F, 2.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(0, 196).mirror().addBox(14.05F, 14.0F, -24.0F, 0.0F, 2.0F, 48.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, -26.0F, 0.0F));

		PartDefinition istruttore = body.addOrReplaceChild("istruttore", CubeListBuilder.create().texOffs(54, 158).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(180, 171).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(-6.0F, -8.0F, 0.6F));

		PartDefinition istruttore_braccio_destro = istruttore.addOrReplaceChild("istruttore_braccio_destro", CubeListBuilder.create().texOffs(228, 105).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.3142F, 0.0F, 0.1222F));

		PartDefinition istruttore_braccio_sinistro = istruttore.addOrReplaceChild("istruttore_braccio_sinistro", CubeListBuilder.create().texOffs(240, 105).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.3142F, 0.0F, -0.1222F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}