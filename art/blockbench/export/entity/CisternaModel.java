// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CisternaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "cisternamodel"), "main");
	private final ModelPart body;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart wheel_rl2;
	private final ModelPart wheel_rr2;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_braccio_sinistro;

	public CisternaModel(ModelPart root) {
		this.body = root.getChild("body");
		this.wheel_fl = this.body.getChild("wheel_fl");
		this.wheel_fr = this.body.getChild("wheel_fr");
		this.wheel_rl = this.body.getChild("wheel_rl");
		this.wheel_rr = this.body.getChild("wheel_rr");
		this.wheel_rl2 = this.body.getChild("wheel_rl2");
		this.wheel_rr2 = this.body.getChild("wheel_rr2");
		this.driver = this.body.getChild("driver");
		this.driver_braccio_destro = this.driver.getChild("driver_braccio_destro");
		this.driver_braccio_sinistro = this.driver.getChild("driver_braccio_sinistro");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 88).addBox(-12.0F, -15.0F, -64.0F, 24.0F, 6.0F, 126.0F, new CubeDeformation(0.0F))
		.texOffs(0, 220).addBox(-19.0F, -54.0F, -66.0F, 38.0F, 40.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 288).addBox(-19.0F, -16.0F, -68.0F, 38.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 297).addBox(20.0F, -48.0F, -64.0F, 3.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 309).addBox(19.0F, -45.0F, -64.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(10, 297).addBox(-23.0F, -48.0F, -64.0F, 3.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(6, 309).addBox(-21.0F, -45.0F, -64.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(300, 88).addBox(-18.0F, -44.0F, -34.0F, 36.0F, 20.0F, 98.0F, new CubeDeformation(0.0F))
		.texOffs(568, 88).addBox(-15.0F, -48.0F, -34.0F, 30.0F, 28.0F, 96.0F, new CubeDeformation(0.0F))
		.texOffs(0, 311).addBox(-11.0F, -51.0F, -34.0F, 22.0F, 34.0F, 94.0F, new CubeDeformation(0.0F))
		.texOffs(0, 439).addBox(-4.0F, -52.0F, -26.0F, 8.0F, 1.0F, 82.0F, new CubeDeformation(0.0F))
		.texOffs(20, 297).addBox(-4.0F, -55.0F, 6.0F, 8.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(180, 439).addBox(-15.0F, -19.0F, -20.0F, 30.0F, 5.0F, 68.0F, new CubeDeformation(0.0F))
		.texOffs(0, 522).addBox(-14.0F, -53.0F, 64.6F, 6.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(132, 220).addBox(19.0F, -15.0F, -20.0F, 1.0F, 6.0F, 44.0F, new CubeDeformation(0.0F))
		.texOffs(222, 220).addBox(-20.0F, -15.0F, -20.0F, 1.0F, 6.0F, 44.0F, new CubeDeformation(0.0F))
		.texOffs(0, 559).addBox(-18.0F, -12.0F, 64.0F, 36.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(76, 559).addBox(13.0F, -16.0F, 64.5F, 5.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(88, 559).addBox(-18.0F, -16.0F, 64.5F, 5.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(82, 288).addBox(-3.0F, -19.0F, 64.0F, 6.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(100, 559).addBox(-3.0F, -18.0F, 67.0F, 6.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(268, 32).addBox(-18.0F, -24.0F, 20.0F, 5.0F, 9.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(44, 56).addBox(-18.0F, -17.0F, -30.0F, 6.0F, 7.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(100, 288).addBox(-7.0F, -57.0F, -56.0F, 14.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -8.0F, -8.0F, 6.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(44, 0).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(88, 0).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(128, 0).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(164, 0).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(196, 0).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, -50.0F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(220, 0).addBox(-3.0F, -8.0F, -8.0F, 6.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(264, 0).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(308, 0).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(348, 0).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(384, 0).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(416, 0).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, -50.0F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(440, 0).addBox(-3.0F, -8.0F, -8.0F, 6.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(484, 0).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(528, 0).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(568, 0).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(604, 0).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(636, 0).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, 34.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(660, 0).addBox(-3.0F, -8.0F, -8.0F, 6.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(704, 0).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(748, 0).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(788, 0).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(824, 0).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(856, 0).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, 34.0F));

		PartDefinition wheel_rl2 = body.addOrReplaceChild("wheel_rl2", CubeListBuilder.create().texOffs(880, 0).addBox(-3.0F, -8.0F, -8.0F, 6.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(924, 0).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(968, 0).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(0, 32).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(36, 32).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(68, 32).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, 51.0F));

		PartDefinition wheel_rr2 = body.addOrReplaceChild("wheel_rr2", CubeListBuilder.create().texOffs(0, 56).addBox(-3.0F, -8.0F, -8.0F, 6.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(92, 32).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(136, 32).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(176, 32).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(212, 32).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(244, 32).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, 51.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(0, 564).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(306, 32).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(9.0F, -27.0F, -54.0F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(52, 297).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.8727F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(64, 297).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.8727F, 0.0F, -0.1222F));

		return LayerDefinition.create(meshdefinition, 1024, 640);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}