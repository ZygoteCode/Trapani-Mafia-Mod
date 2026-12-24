// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class FuoristradaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "fuoristradamodel"), "main");
	private final ModelPart body;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_braccio_sinistro;

	public FuoristradaModel(ModelPart root) {
		this.body = root.getChild("body");
		this.wheel_fl = this.body.getChild("wheel_fl");
		this.wheel_fr = this.body.getChild("wheel_fr");
		this.wheel_rl = this.body.getChild("wheel_rl");
		this.wheel_rr = this.body.getChild("wheel_rr");
		this.driver = this.body.getChild("driver");
		this.driver_braccio_destro = this.driver.getChild("driver_braccio_destro");
		this.driver_braccio_sinistro = this.driver.getChild("driver_braccio_sinistro");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 42).addBox(-11.0F, -10.0F, -40.0F, 22.0F, 4.0F, 80.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-14.0F, -20.0F, -42.0F, 28.0F, 10.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(0, 154).addBox(-14.0F, -20.0F, -24.0F, 28.0F, 10.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(108, 154).addBox(-13.0F, -30.0F, -21.0F, 26.0F, 10.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(0, 190).addBox(-14.0F, -11.0F, -44.0F, 28.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(62, 190).addBox(-14.0F, -10.0F, 39.0F, 28.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 198).addBox(-5.0F, -9.0F, 41.0F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 200).addBox(15.0F, -24.0F, -21.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(6, 200).addBox(-17.0F, -24.0F, -21.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 205).addBox(-13.0F, -12.0F, 2.0F, 26.0F, 2.0F, 36.0F, new CubeDeformation(0.0F))
		.texOffs(0, 243).addBox(12.0F, -20.0F, 2.0F, 2.0F, 10.0F, 37.0F, new CubeDeformation(0.0F))
		.texOffs(78, 243).addBox(-14.0F, -20.0F, 2.0F, 2.0F, 10.0F, 37.0F, new CubeDeformation(0.0F))
		.texOffs(0, 290).addBox(-12.0F, -20.0F, 37.0F, 24.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(52, 290).addBox(-12.0F, -21.0F, 2.0F, 24.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(204, 154).addBox(-10.0F, -25.0F, 5.0F, 20.0F, 13.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(92, 126).addBox(-8.0F, -24.0F, 25.0F, 16.0F, 11.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(56, 24).addBox(-12.0F, -19.0F, 27.0F, 3.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(76, 24).addBox(-3.0F, -19.0F, 6.0F, 12.0F, 7.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(120, 24).addBox(-10.0F, -21.0F, 8.0F, 5.0F, 9.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(144, 24).addBox(-3.0F, -15.0F, 24.0F, 9.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(122, 190).addBox(-6.0F, -33.0F, -14.0F, 12.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(34, 0).addBox(-2.5F, -2.0F, -6.0F, 5.0F, 4.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(68, 0).addBox(-2.5F, -4.0F, -5.0F, 5.0F, 8.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(98, 0).addBox(-2.5F, -5.0F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(124, 0).addBox(-2.5F, -6.0F, -2.0F, 5.0F, 12.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.0F, -6.0F, -25.0F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(142, 0).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(176, 0).addBox(-2.5F, -2.0F, -6.0F, 5.0F, 4.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(210, 0).addBox(-2.5F, -4.0F, -5.0F, 5.0F, 8.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(240, 0).addBox(-2.5F, -5.0F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(266, 0).addBox(-2.5F, -6.0F, -2.0F, 5.0F, 12.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.0F, -6.0F, -25.0F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(284, 0).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(318, 0).addBox(-2.5F, -2.0F, -6.0F, 5.0F, 4.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(352, 0).addBox(-2.5F, -4.0F, -5.0F, 5.0F, 8.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(382, 0).addBox(-2.5F, -5.0F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(408, 0).addBox(-2.5F, -6.0F, -2.0F, 5.0F, 12.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.0F, -6.0F, 25.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(426, 0).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(460, 0).addBox(-2.5F, -2.0F, -6.0F, 5.0F, 4.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(0, 24).addBox(-2.5F, -4.0F, -5.0F, 5.0F, 8.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(30, 24).addBox(-2.5F, -5.0F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(494, 0).addBox(-2.5F, -6.0F, -2.0F, 5.0F, 12.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.0F, -6.0F, 25.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(180, 24).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(204, 24).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(6.0F, -13.0F, -9.0F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(236, 24).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.9425F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(248, 24).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.9425F, 0.0F, -0.1222F));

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