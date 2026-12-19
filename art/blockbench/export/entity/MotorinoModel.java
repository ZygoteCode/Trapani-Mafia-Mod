// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class MotorinoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "motorinomodel"), "main");
	private final ModelPart body;
	private final ModelPart front_wheel;
	private final ModelPart rear_wheel;
	private final ModelPart scudo;
	private final ModelPart sterzo;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_gamba_destro;
	private final ModelPart driver_stinco_destro;
	private final ModelPart driver_braccio_sinistro;
	private final ModelPart driver_gamba_sinistro;
	private final ModelPart driver_stinco_sinistro;

	public MotorinoModel(ModelPart root) {
		this.body = root.getChild("body");
		this.front_wheel = this.body.getChild("front_wheel");
		this.rear_wheel = this.body.getChild("rear_wheel");
		this.scudo = this.body.getChild("scudo");
		this.sterzo = this.body.getChild("sterzo");
		this.driver = this.body.getChild("driver");
		this.driver_braccio_destro = this.driver.getChild("driver_braccio_destro");
		this.driver_gamba_destro = this.driver.getChild("driver_gamba_destro");
		this.driver_stinco_destro = this.driver.getChild("driver_stinco_destro");
		this.driver_braccio_sinistro = this.driver.getChild("driver_braccio_sinistro");
		this.driver_gamba_sinistro = this.driver.getChild("driver_gamba_sinistro");
		this.driver_stinco_sinistro = this.driver.getChild("driver_stinco_sinistro");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(88, 0).addBox(-4.0F, -5.0F, -8.0F, 8.0F, 1.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(0, 12).addBox(-1.0F, -6.0F, -7.0F, 2.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(22, 12).addBox(-1.5F, -7.0F, -14.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 45).addBox(-3.0F, -11.0F, 2.0F, 6.0F, 6.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(34, 45).addBox(-4.6F, -10.0F, 3.0F, 2.0F, 6.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(34, 45).mirror().addBox(2.6F, -10.0F, 3.0F, 2.0F, 6.0F, 10.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(58, 45).addBox(-3.0F, -13.0F, 1.0F, 6.0F, 2.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(42, 40).addBox(-2.0F, -13.0F, 13.0F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F))
		.texOffs(16, 42).addBox(-1.5F, -10.0F, 12.8F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(24, 42).addBox(-2.0F, -7.4F, 13.4F, 4.0F, 3.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(40, 12).addBox(-4.0F, -4.0F, 4.0F, 2.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(46, 34).addBox(2.0F, -5.0F, 1.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.2F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition front_wheel = body.addOrReplaceChild("front_wheel", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -3.0F, -3.0F, 2.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(16, 0).addBox(-1.0F, -2.0F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(32, 0).addBox(-1.0F, -3.0F, -2.0F, 2.0F, 6.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(0.0F, -3.0F, -11.0F));

		PartDefinition rear_wheel = body.addOrReplaceChild("rear_wheel", CubeListBuilder.create().texOffs(44, 0).addBox(-1.0F, -3.0F, -3.0F, 2.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(60, 0).addBox(-1.0F, -2.0F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(76, 0).addBox(-1.0F, -3.0F, -2.0F, 2.0F, 6.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(0.0F, -3.0F, 10.0F));

		PartDefinition scudo = body.addOrReplaceChild("scudo", CubeListBuilder.create().texOffs(0, 22).addBox(-4.0F, -11.0F, -0.5F, 8.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(18, 22).addBox(-1.0F, -11.0F, -1.2F, 2.0F, 10.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 34).addBox(-3.0F, -7.0F, 0.6F, 6.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, -8.0F, -0.1745F, 0.0F, 0.0F));

		PartDefinition sterzo = body.addOrReplaceChild("sterzo", CubeListBuilder.create().texOffs(16, 34).addBox(-2.0F, -3.5F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(30, 34).addBox(-1.5F, -3.6F, -2.2F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.1F))
		.texOffs(0, 40).addBox(-6.0F, -3.0F, -0.4F, 12.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(38, 34).addBox(-4.5F, -6.0F, -0.4F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.28F))
		.texOffs(0, 42).addBox(-6.5F, -7.6F, -0.4F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(26, 40).addBox(-6.0F, -2.6F, -1.3F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F))
		.texOffs(42, 34).addBox(3.5F, -6.0F, -0.4F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.28F))
		.texOffs(8, 42).addBox(3.5F, -7.6F, -0.4F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(34, 40).addBox(3.0F, -2.6F, -1.3F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F)), PartPose.offsetAndRotation(0.0F, -15.0F, -9.0F, -0.1745F, 0.0F, 0.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(94, 45).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 62).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(32, 62).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 7.0F, 8.0F, new CubeDeformation(0.7F))
		.texOffs(32, 42).addBox(-4.0F, -15.0F, -6.0F, 8.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -12.0F, 4.0F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(24, 22).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -1.1519F, 0.0F, 0.1222F));

		PartDefinition driver_gamba_destro = driver.addOrReplaceChild("driver_gamba_destro", CubeListBuilder.create().texOffs(36, 22).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -1.0F, 0.0F, -1.3614F, 0.0F, -0.1396F));

		PartDefinition driver_stinco_destro = driver.addOrReplaceChild("driver_stinco_destro", CubeListBuilder.create().texOffs(60, 12).addBox(-1.5F, 0.0F, -1.4F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(50, 34).addBox(-1.5F, 7.0F, -3.4F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.6F, -1.6F, -7.0F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(48, 22).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -1.1519F, 0.0F, -0.1222F));

		PartDefinition driver_gamba_sinistro = driver.addOrReplaceChild("driver_gamba_sinistro", CubeListBuilder.create().texOffs(60, 22).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -1.0F, 0.0F, -1.3614F, 0.0F, 0.1396F));

		PartDefinition driver_stinco_sinistro = driver.addOrReplaceChild("driver_stinco_sinistro", CubeListBuilder.create().texOffs(72, 12).addBox(-1.5F, 0.0F, -1.4F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(66, 34).addBox(-1.5F, 7.0F, -3.4F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(2.6F, -1.6F, -7.0F));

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