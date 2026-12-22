// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class MinibusModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "minibusmodel"), "main");
	private final ModelPart body;
	private final ModelPart hull;
	private final ModelPart fronte;
	private final ModelPart volante;
	private final ModelPart vetri;
	private final ModelPart vetro_fronte;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_braccio_sinistro;

	public MinibusModel(ModelPart root) {
		this.body = root.getChild("body");
		this.hull = this.body.getChild("hull");
		this.fronte = this.hull.getChild("fronte");
		this.volante = this.hull.getChild("volante");
		this.vetri = this.body.getChild("vetri");
		this.vetro_fronte = this.vetri.getChild("vetro_fronte");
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

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 20).addBox(-17.0F, -34.0F, -42.0F, 1.0F, 34.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(170, 20).addBox(16.0F, -34.0F, -42.0F, 1.0F, 34.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(0, 96).addBox(-16.0F, -2.0F, -42.0F, 32.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(340, 20).addBox(-17.0F, -34.0F, 0.0F, 1.0F, 34.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(0, 139).addBox(16.0F, -34.0F, 0.0F, 1.0F, 34.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(0, 96).addBox(-16.0F, -2.0F, 0.0F, 32.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(0, 215).addBox(-16.0F, -35.0F, -38.0F, 32.0F, 1.0F, 80.0F, new CubeDeformation(0.0F))
		.texOffs(170, 139).addBox(-14.0F, -36.0F, -35.0F, 28.0F, 1.0F, 74.0F, new CubeDeformation(0.0F))
		.texOffs(148, 96).addBox(-10.0F, -39.0F, 4.0F, 20.0F, 3.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 296).addBox(-15.2F, -42.4F, -25.0F, 1.0F, 7.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(82, 296).addBox(14.2F, -42.4F, -25.0F, 1.0F, 7.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(384, 0).addBox(-7.0F, -38.0F, -20.0F, 14.0F, 2.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 343).addBox(-17.0F, -10.0F, -44.0F, 34.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 355).addBox(-16.0F, -2.0F, -45.0F, 32.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(66, 355).addBox(-5.0F, -1.6F, -45.2F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(244, 96).addBox(-17.0F, -34.0F, 42.0F, 34.0F, 34.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(86, 355).addBox(-5.0F, -4.0F, 43.2F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(106, 355).addBox(-16.0F, -1.0F, 43.0F, 32.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 400).addBox(-20.5F, -24.0F, -40.0F, 3.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(172, 355).addBox(-18.6F, -25.0F, -40.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(8, 400).addBox(17.5F, -24.0F, -40.0F, 3.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(178, 355).addBox(16.6F, -25.0F, -40.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(52, 385).addBox(5.0F, -7.0F, -13.6F, 10.0F, 5.0F, 8.0F, new CubeDeformation(0.2F))
		.texOffs(72, 343).addBox(5.0F, -18.0F, -6.6F, 10.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(184, 355).addBox(6.0F, -19.0F, -6.6F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(52, 385).addBox(5.0F, -7.0F, 0.8F, 10.0F, 5.0F, 8.0F, new CubeDeformation(0.2F))
		.texOffs(72, 343).addBox(5.0F, -18.0F, 7.8F, 10.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(184, 355).addBox(6.0F, -19.0F, 7.8F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(52, 385).addBox(5.0F, -7.0F, 15.2F, 10.0F, 5.0F, 8.0F, new CubeDeformation(0.2F))
		.texOffs(72, 343).addBox(5.0F, -18.0F, 22.2F, 10.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(184, 355).addBox(6.0F, -19.0F, 22.2F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(52, 385).addBox(-15.0F, -7.0F, 15.2F, 10.0F, 5.0F, 8.0F, new CubeDeformation(0.2F))
		.texOffs(72, 343).addBox(-15.0F, -18.0F, 22.2F, 10.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(184, 355).addBox(-14.0F, -19.0F, 22.2F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(52, 385).addBox(5.0F, -7.0F, 29.6F, 10.0F, 5.0F, 8.0F, new CubeDeformation(0.2F))
		.texOffs(72, 343).addBox(5.0F, -18.0F, 36.6F, 10.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(184, 355).addBox(6.0F, -19.0F, 36.6F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(52, 385).addBox(-15.0F, -7.0F, 29.6F, 10.0F, 5.0F, 8.0F, new CubeDeformation(0.2F))
		.texOffs(72, 343).addBox(-15.0F, -18.0F, 36.6F, 10.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(184, 355).addBox(-14.0F, -19.0F, 36.6F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(314, 96).addBox(-4.5F, -34.0F, -10.0F, 1.0F, 32.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(314, 96).addBox(-4.5F, -34.0F, 10.0F, 1.0F, 32.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(314, 96).addBox(2.5F, -34.0F, -17.0F, 1.0F, 32.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(314, 96).addBox(2.5F, -34.0F, 26.0F, 1.0F, 32.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(70, 359).addBox(4.0F, -19.0F, -19.0F, 12.0F, 17.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(94, 343).addBox(-15.0F, -11.0F, -40.0F, 30.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(88, 385).addBox(5.0F, -8.0F, -30.0F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(118, 385).addBox(5.0F, -19.0F, -24.0F, 8.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));

		PartDefinition fronte = hull.addOrReplaceChild("fronte", CubeListBuilder.create().texOffs(0, 359).addBox(-17.0F, -24.0F, -0.5F, 34.0F, 24.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 384).addBox(-8.0F, -2.2F, -1.0F, 17.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.0F, -43.0F, -0.1571F, 0.0F, 0.0F));

		PartDefinition volante = hull.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(162, 343).addBox(-4.0F, -5.0F, 0.0F, 8.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, -12.0F, -35.4F, 0.8727F, 0.0F, 0.0F));

		PartDefinition vetri = body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(86, 20).addBox(-16.5F, -34.0F, -42.0F, 0.0F, 34.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(256, 20).addBox(16.5F, -34.0F, -42.0F, 0.0F, 34.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(426, 20).addBox(-16.5F, -34.0F, 0.0F, 0.0F, 34.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(86, 139).addBox(16.5F, -34.0F, 0.0F, 0.0F, 34.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(0, 385).addBox(-13.0F, -29.0F, 42.5F, 26.0F, 15.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));

		PartDefinition vetro_fronte = vetri.addOrReplaceChild("vetro_fronte", CubeListBuilder.create().texOffs(436, 0).addBox(-15.0F, -19.0F, 0.0F, 30.0F, 18.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.0F, -43.0F, -0.1571F, 0.0F, 0.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(28, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(56, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(80, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(15.0F, -5.0F, -28.0F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(96, 0).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(124, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(152, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(176, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-15.0F, -5.0F, -28.0F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(192, 0).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(220, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(248, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(272, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(15.0F, -5.0F, 28.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(288, 0).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(316, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(344, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(368, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-15.0F, -5.0F, 28.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(138, 385).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 407).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(9.0F, -12.0F, -27.0F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(178, 343).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.9774F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(190, 343).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.9774F, 0.0F, -0.1222F));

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