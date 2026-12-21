// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class MonopattinoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "monopattinomodel"), "main");
	private final ModelPart body;
	private final ModelPart front_wheel;
	private final ModelPart rear_wheel;
	private final ModelPart collo;
	private final ModelPart piantone;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_braccio_sinistro;

	public MonopattinoModel(ModelPart root) {
		this.body = root.getChild("body");
		this.front_wheel = this.body.getChild("front_wheel");
		this.rear_wheel = this.body.getChild("rear_wheel");
		this.collo = this.body.getChild("collo");
		this.piantone = this.body.getChild("piantone");
		this.driver = this.body.getChild("driver");
		this.driver_braccio_destro = this.driver.getChild("driver_braccio_destro");
		this.driver_braccio_sinistro = this.driver.getChild("driver_braccio_sinistro");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 8).addBox(-2.0F, -3.0F, -5.0F, 4.0F, 1.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(30, 8).addBox(-1.0F, -2.0F, -3.0F, 2.0F, 1.0F, 8.0F, new CubeDeformation(-0.1F))
		.texOffs(0, 20).addBox(-1.0F, -3.0F, 6.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
		.texOffs(0, 23).addBox(-1.0F, -5.0F, 6.0F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F))
		.texOffs(8, 20).addBox(-1.0F, -5.0F, 10.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.25F))
		.texOffs(14, 20).addBox(1.0F, -2.0F, 3.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F))
		.texOffs(22, 23).addBox(-1.0F, -5.0F, -10.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.2F))
		.texOffs(32, 23).addBox(-1.8F, -5.0F, -9.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F))
		.texOffs(36, 23).addBox(0.8F, -5.0F, -9.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F))
		.texOffs(70, 20).addBox(-1.0F, -3.0F, 10.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition front_wheel = body.addOrReplaceChild("front_wheel", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(10, 0).addBox(-0.5F, -1.0F, -2.0F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.03F))
		.texOffs(20, 0).addBox(-0.5F, -2.0F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(-0.03F)), PartPose.offset(0.0F, -2.0F, -8.0F));

		PartDefinition rear_wheel = body.addOrReplaceChild("rear_wheel", CubeListBuilder.create().texOffs(26, 0).addBox(-0.5F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(36, 0).addBox(-0.5F, -1.0F, -2.0F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.03F))
		.texOffs(46, 0).addBox(-0.5F, -2.0F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(-0.03F)), PartPose.offset(0.0F, -2.0F, 8.0F));

		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(12, 23).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, -5.0F, 2.4859F, 0.0F, 0.0F));

		PartDefinition piantone = body.addOrReplaceChild("piantone", CubeListBuilder.create().texOffs(0, 28).addBox(-1.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F, new CubeDeformation(-0.2F))
		.texOffs(18, 20).addBox(-5.0F, -15.0F, -0.5F, 10.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(40, 20).addBox(-6.0F, -15.0F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.15F))
		.texOffs(48, 20).addBox(3.0F, -15.0F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.15F))
		.texOffs(56, 20).addBox(-1.0F, -16.0F, -0.8F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F))
		.texOffs(64, 20).addBox(-1.0F, -12.0F, -1.8F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(52, 0).addBox(-2.0F, -9.0F, -3.8F, 4.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, -7.6F, 0.1396F, 0.0F, 0.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(8, 28).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(32, 28).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(64, 28).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 7.0F, 8.0F, new CubeDeformation(0.7F))
		.texOffs(76, 20).addBox(-4.0F, -15.0F, -6.0F, 8.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(96, 28).addBox(-2.0F, -1.0F, -2.4F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(108, 28).addBox(-1.0F, -1.0F, 0.6F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(66, 0).addBox(-2.0F, 11.0F, -4.4F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(40, 23).addBox(-1.0F, 11.0F, 0.6F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -15.0F, 0.4F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(50, 8).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -1.117F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(62, 8).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -1.117F, 0.0F, -0.1222F));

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