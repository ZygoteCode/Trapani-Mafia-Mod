// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class DroneModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "dronemodel"), "main");
	private final ModelPart body;
	private final ModelPart braccio_0;
	private final ModelPart braccio_1;
	private final ModelPart rotore_0;
	private final ModelPart rotore_1;
	private final ModelPart rotore_2;
	private final ModelPart rotore_3;
	private final ModelPart camera;

	public DroneModel(ModelPart root) {
		this.body = root.getChild("body");
		this.braccio_0 = this.body.getChild("braccio_0");
		this.braccio_1 = this.body.getChild("braccio_1");
		this.rotore_0 = this.body.getChild("rotore_0");
		this.rotore_1 = this.body.getChild("rotore_1");
		this.rotore_2 = this.body.getChild("rotore_2");
		this.rotore_3 = this.body.getChild("rotore_3");
		this.camera = this.body.getChild("camera");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -2.0F, -6.0F, 8.0F, 4.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 16).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 28).addBox(-9.0F, -2.6F, -9.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(52, 25).addBox(-8.5F, 0.2F, -8.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 28).addBox(7.0F, -2.6F, -9.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(56, 25).addBox(7.5F, 0.2F, -8.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 28).addBox(-9.0F, -2.6F, 7.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(60, 25).addBox(-8.5F, 0.2F, 7.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 28).addBox(7.0F, -2.6F, 7.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(26, 33).addBox(7.5F, 0.2F, 7.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(40, 0).addBox(-4.0F, 6.0F, -5.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(8, 28).addBox(-4.0F, 2.0F, -3.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(8, 28).addBox(-4.0F, 2.0F, 3.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(40, 0).addBox(3.0F, 6.0F, -5.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(8, 28).addBox(3.0F, 2.0F, -3.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(8, 28).addBox(3.0F, 2.0F, 3.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 17.0F, 0.0F));

		PartDefinition braccio_0 = body.addOrReplaceChild("braccio_0", CubeListBuilder.create().texOffs(0, 25).addBox(-12.0F, -0.4F, -1.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));

		PartDefinition braccio_1 = body.addOrReplaceChild("braccio_1", CubeListBuilder.create().texOffs(0, 25).addBox(-12.0F, -0.4F, -1.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.7854F, 0.0F));

		PartDefinition rotore_0 = body.addOrReplaceChild("rotore_0", CubeListBuilder.create().texOffs(0, 33).addBox(-6.0F, -0.8F, -0.5F, 12.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-8.0F, -2.8F, -8.0F));

		PartDefinition rotore_1 = body.addOrReplaceChild("rotore_1", CubeListBuilder.create().texOffs(0, 33).addBox(-6.0F, -0.8F, -0.5F, 12.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(8.0F, -2.8F, -8.0F));

		PartDefinition rotore_2 = body.addOrReplaceChild("rotore_2", CubeListBuilder.create().texOffs(0, 33).addBox(-6.0F, -0.8F, -0.5F, 12.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-8.0F, -2.8F, 8.0F));

		PartDefinition rotore_3 = body.addOrReplaceChild("rotore_3", CubeListBuilder.create().texOffs(0, 33).addBox(-6.0F, -0.8F, -0.5F, 12.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(8.0F, -2.8F, 8.0F));

		PartDefinition camera = body.addOrReplaceChild("camera", CubeListBuilder.create().texOffs(28, 16).addBox(-1.5F, -0.6F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 2.0F, -4.0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}