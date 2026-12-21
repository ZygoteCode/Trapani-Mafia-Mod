// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CorrieraModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "corrieramodel"), "main");
	private final ModelPart body;
	private final ModelPart hull;
	private final ModelPart volante;
	private final ModelPart vetri;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_braccio_sinistro;

	public CorrieraModel(ModelPart root) {
		this.body = root.getChild("body");
		this.hull = this.body.getChild("hull");
		this.volante = this.hull.getChild("volante");
		this.vetri = this.body.getChild("vetri");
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

		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 76).addBox(-20.0F, -46.0F, -80.0F, 1.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(162, 76).addBox(19.0F, -46.0F, -80.0F, 1.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(0, 161).addBox(-19.0F, -48.0F, -80.0F, 38.0F, 2.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(156, 161).addBox(-19.0F, -9.0F, -80.0F, 38.0F, 1.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(324, 76).addBox(-20.0F, -46.0F, -40.0F, 1.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(0, 203).addBox(19.0F, -46.0F, -40.0F, 1.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(0, 161).addBox(-19.0F, -48.0F, -40.0F, 38.0F, 2.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(156, 161).addBox(-19.0F, -9.0F, -40.0F, 38.0F, 1.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(162, 203).addBox(-20.0F, -46.0F, 0.0F, 1.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(324, 203).addBox(19.0F, -46.0F, 0.0F, 1.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(0, 161).addBox(-19.0F, -48.0F, 0.0F, 38.0F, 2.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(156, 161).addBox(-19.0F, -9.0F, 0.0F, 38.0F, 1.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(0, 288).addBox(-20.0F, -46.0F, 40.0F, 1.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(162, 288).addBox(19.0F, -46.0F, 40.0F, 1.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(0, 161).addBox(-19.0F, -48.0F, 40.0F, 38.0F, 2.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(156, 161).addBox(-19.0F, -9.0F, 40.0F, 38.0F, 1.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(324, 288).addBox(-20.02F, -45.9F, -26.5F, 0.0F, 5.0F, 65.0F, new CubeDeformation(0.0F))
		.texOffs(0, 373).addBox(20.02F, -45.9F, -30.5F, 0.0F, 5.0F, 65.0F, new CubeDeformation(0.0F))
		.texOffs(312, 161).addBox(-20.03F, -19.0F, 57.0F, 0.0F, 11.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(350, 161).addBox(20.03F, -19.0F, 57.0F, 0.0F, 11.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 443).addBox(-12.0F, -51.0F, -6.0F, 24.0F, 3.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(202, 28).addBox(-7.0F, -48.6F, -44.0F, 14.0F, 1.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(0, 486).addBox(-20.0F, -46.0F, -81.0F, 40.0F, 45.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 532).addBox(1.0F, -17.6F, -81.3F, 15.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(30, 532).addBox(-16.0F, -17.6F, -81.3F, 15.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 533).addBox(-20.0F, -3.0F, -82.0F, 40.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(82, 533).addBox(-5.0F, -3.2F, -82.2F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(82, 486).addBox(-20.0F, -46.0F, 80.0F, 40.0F, 45.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(102, 533).addBox(-5.0F, -4.0F, 81.2F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 549).addBox(-20.0F, -40.0F, -86.0F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(60, 537).addBox(-21.6F, -38.0F, -86.4F, 4.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(14, 549).addBox(18.0F, -40.0F, -86.0F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(72, 537).addBox(17.6F, -38.0F, -86.4F, 4.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 556).addBox(-18.0F, -14.0F, -50.4F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(-18.0F, -29.0F, -43.4F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(0, 556).addBox(4.0F, -14.0F, -50.4F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(4.0F, -29.0F, -43.4F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(0, 556).addBox(-18.0F, -14.0F, -24.8F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(-18.0F, -29.0F, -17.8F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(0, 556).addBox(4.0F, -14.0F, -24.8F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(4.0F, -29.0F, -17.8F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(0, 556).addBox(-18.0F, -14.0F, 0.8F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(-18.0F, -29.0F, 7.8F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(0, 556).addBox(4.0F, -14.0F, 0.8F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(4.0F, -29.0F, 7.8F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(0, 556).addBox(-18.0F, -14.0F, 26.4F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(-18.0F, -29.0F, 33.4F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(0, 556).addBox(4.0F, -14.0F, 26.4F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(4.0F, -29.0F, 33.4F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(0, 556).addBox(-18.0F, -14.0F, 52.0F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(-18.0F, -29.0F, 59.0F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(0, 556).addBox(4.0F, -14.0F, 52.0F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(258, 28).addBox(4.0F, -29.0F, 59.0F, 14.0F, 15.0F, 2.0F, new CubeDeformation(0.3F))
		.texOffs(128, 443).addBox(-19.0F, -41.0F, -56.0F, 6.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(128, 443).addBox(-19.0F, -41.0F, -14.0F, 6.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(128, 443).addBox(-19.0F, -41.0F, 28.0F, 6.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(128, 443).addBox(13.0F, -41.0F, -56.0F, 6.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(128, 443).addBox(13.0F, -41.0F, -14.0F, 6.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(128, 443).addBox(13.0F, -41.0F, 28.0F, 6.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(388, 161).addBox(-4.0F, -9.02F, -58.0F, 8.0F, 0.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(388, 161).addBox(-4.0F, -9.02F, -16.0F, 8.0F, 0.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(388, 161).addBox(-4.0F, -9.02F, 26.0F, 8.0F, 0.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(290, 28).addBox(4.0F, -25.0F, -58.0F, 14.0F, 16.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(84, 537).addBox(-18.0F, -18.0F, -79.0F, 36.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(44, 556).addBox(7.0F, -15.0F, -67.0F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(320, 28).addBox(7.0F, -27.0F, -61.0F, 8.0F, 12.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));

		PartDefinition volante = hull.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(168, 537).addBox(-5.0F, -6.0F, 0.0F, 10.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.0F, -18.0F, -72.0F, 0.9076F, 0.0F, 0.0F));

		PartDefinition vetri = body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(82, 76).addBox(-19.5F, -46.0F, -80.0F, 0.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(244, 76).addBox(19.5F, -46.0F, -80.0F, 0.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(406, 76).addBox(-19.5F, -46.0F, -40.0F, 0.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(82, 203).addBox(19.5F, -46.0F, -40.0F, 0.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(244, 203).addBox(-19.5F, -46.0F, 0.0F, 0.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(406, 203).addBox(19.5F, -46.0F, 0.0F, 0.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(82, 288).addBox(-19.5F, -46.0F, 40.0F, 0.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(244, 288).addBox(19.5F, -46.0F, 40.0F, 0.0F, 45.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(38, 48).addBox(-18.0F, -40.0F, -80.5F, 36.0F, 24.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 537).addBox(-15.0F, -39.0F, 80.5F, 30.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -7.0F, -7.0F, 5.0F, 14.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(38, 0).addBox(-2.5F, -3.0F, -7.0F, 5.0F, 6.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(76, 0).addBox(-2.5F, -4.0F, -6.0F, 5.0F, 8.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(110, 0).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(140, 0).addBox(-2.5F, -6.0F, -4.0F, 5.0F, 12.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(166, 0).addBox(-2.5F, -7.0F, -3.0F, 5.0F, 14.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(17.9F, -7.0F, -48.0F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(188, 0).addBox(-2.5F, -7.0F, -7.0F, 5.0F, 14.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(226, 0).addBox(-2.5F, -3.0F, -7.0F, 5.0F, 6.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(264, 0).addBox(-2.5F, -4.0F, -6.0F, 5.0F, 8.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(298, 0).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(328, 0).addBox(-2.5F, -6.0F, -4.0F, 5.0F, 12.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(354, 0).addBox(-2.5F, -7.0F, -3.0F, 5.0F, 14.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-17.9F, -7.0F, -48.0F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(376, 0).addBox(-2.5F, -7.0F, -7.0F, 5.0F, 14.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(414, 0).addBox(-2.5F, -3.0F, -7.0F, 5.0F, 6.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(452, 0).addBox(-2.5F, -4.0F, -6.0F, 5.0F, 8.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(0, 28).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(486, 0).addBox(-2.5F, -6.0F, -4.0F, 5.0F, 12.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(30, 28).addBox(-2.5F, -7.0F, -3.0F, 5.0F, 14.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(17.9F, -7.0F, 46.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(0, 48).addBox(-2.5F, -7.0F, -7.0F, 5.0F, 14.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(52, 28).addBox(-2.5F, -3.0F, -7.0F, 5.0F, 6.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(90, 28).addBox(-2.5F, -4.0F, -6.0F, 5.0F, 8.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(124, 28).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(154, 28).addBox(-2.5F, -6.0F, -4.0F, 5.0F, 12.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(180, 28).addBox(-2.5F, -7.0F, -3.0F, 5.0F, 14.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-17.9F, -7.0F, 46.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(74, 556).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(340, 28).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(11.0F, -19.0F, -64.0F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(188, 537).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.9774F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(200, 537).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.9774F, 0.0F, -0.1222F));

		return LayerDefinition.create(meshdefinition, 512, 1024);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}