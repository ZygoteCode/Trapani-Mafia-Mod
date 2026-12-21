// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class AutocarroModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "autocarromodel"), "main");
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

	public AutocarroModel(ModelPart root) {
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

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 110).addBox(-12.0F, -15.0F, -64.0F, 24.0F, 6.0F, 126.0F, new CubeDeformation(0.0F))
		.texOffs(0, 242).addBox(-19.0F, -58.0F, -66.0F, 38.0F, 44.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 314).addBox(-19.0F, -16.0F, -68.0F, 38.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 323).addBox(20.0F, -50.0F, -64.0F, 3.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 335).addBox(19.0F, -47.0F, -64.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(10, 323).addBox(-23.0F, -50.0F, -64.0F, 3.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(6, 335).addBox(-21.0F, -47.0F, -64.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 337).addBox(-20.0F, -60.0F, -36.0F, 40.0F, 42.0F, 100.0F, new CubeDeformation(0.0F))
		.texOffs(132, 242).addBox(19.0F, -15.0F, -20.0F, 1.0F, 6.0F, 44.0F, new CubeDeformation(0.0F))
		.texOffs(222, 242).addBox(-20.0F, -15.0F, -20.0F, 1.0F, 6.0F, 44.0F, new CubeDeformation(0.0F))
		.texOffs(0, 479).addBox(-18.0F, -12.0F, 64.0F, 36.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(76, 479).addBox(13.0F, -16.0F, 64.5F, 5.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(88, 479).addBox(-18.0F, -16.0F, 64.5F, 5.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(132, 78).addBox(-18.0F, -17.0F, -30.0F, 6.0F, 7.0F, 18.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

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
		.texOffs(0, 32).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(0, 54).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(40, 54).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(76, 54).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(484, 0).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, 34.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(0, 78).addBox(-3.0F, -8.0F, -8.0F, 6.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(44, 32).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(108, 54).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(148, 54).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(184, 54).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(88, 32).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, 34.0F));

		PartDefinition wheel_rl2 = body.addOrReplaceChild("wheel_rl2", CubeListBuilder.create().texOffs(44, 78).addBox(-3.0F, -8.0F, -8.0F, 6.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(112, 32).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(216, 54).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(256, 54).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(292, 54).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(156, 32).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, 51.0F));

		PartDefinition wheel_rr2 = body.addOrReplaceChild("wheel_rr2", CubeListBuilder.create().texOffs(88, 78).addBox(-3.0F, -8.0F, -8.0F, 6.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(180, 32).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(324, 54).addBox(-3.0F, -5.0F, -7.0F, 6.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(364, 54).addBox(-3.0F, -6.0F, -6.0F, 6.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(400, 54).addBox(-3.0F, -7.0F, -5.0F, 6.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(224, 32).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, 51.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(0, 484).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(248, 32).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(9.0F, -30.0F, -54.0F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(20, 323).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.8727F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(32, 323).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.8727F, 0.0F, -0.1222F));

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