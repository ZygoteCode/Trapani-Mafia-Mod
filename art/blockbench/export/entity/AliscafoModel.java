// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class AliscafoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "aliscafomodel"), "main");
	private final ModelPart body;
	private final ModelPart hull;
	private final ModelPart right_prua_sotto_0;
	private final ModelPart left_prua_sotto_0;
	private final ModelPart right_prua_sotto_1;
	private final ModelPart left_prua_sotto_1;
	private final ModelPart right_prua_sotto_2;
	private final ModelPart left_prua_sotto_2;
	private final ModelPart right_prua_0;
	private final ModelPart left_prua_0;
	private final ModelPart right_prua_1;
	private final ModelPart left_prua_1;
	private final ModelPart right_prua_2;
	private final ModelPart left_prua_2;
	private final ModelPart cabina_fronte;
	private final ModelPart ali;
	private final ModelPart ala_0_destra;
	private final ModelPart ala_0_sinistra;
	private final ModelPart ala_1_destra;
	private final ModelPart ala_1_sinistra;

	public AliscafoModel(ModelPart root) {
		this.body = root.getChild("body");
		this.hull = this.body.getChild("hull");
		this.right_prua_sotto_0 = this.hull.getChild("right_prua_sotto_0");
		this.left_prua_sotto_0 = this.hull.getChild("left_prua_sotto_0");
		this.right_prua_sotto_1 = this.hull.getChild("right_prua_sotto_1");
		this.left_prua_sotto_1 = this.hull.getChild("left_prua_sotto_1");
		this.right_prua_sotto_2 = this.hull.getChild("right_prua_sotto_2");
		this.left_prua_sotto_2 = this.hull.getChild("left_prua_sotto_2");
		this.right_prua_0 = this.hull.getChild("right_prua_0");
		this.left_prua_0 = this.hull.getChild("left_prua_0");
		this.right_prua_1 = this.hull.getChild("right_prua_1");
		this.left_prua_1 = this.hull.getChild("left_prua_1");
		this.right_prua_2 = this.hull.getChild("right_prua_2");
		this.left_prua_2 = this.hull.getChild("left_prua_2");
		this.cabina_fronte = this.hull.getChild("cabina_fronte");
		this.ali = this.body.getChild("ali");
		this.ala_0_destra = this.ali.getChild("ala_0_destra");
		this.ala_0_sinistra = this.ali.getChild("ala_0_sinistra");
		this.ala_1_destra = this.ali.getChild("ala_1_destra");
		this.ala_1_sinistra = this.ali.getChild("ala_1_sinistra");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-25.0F, -16.0F, -52.0F, 1.0F, 14.0F, 84.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).mirror().addBox(24.0F, -16.0F, -52.0F, 1.0F, 14.0F, 84.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(170, 0).addBox(-20.0F, -2.0F, -52.0F, 1.0F, 10.0F, 84.0F, new CubeDeformation(0.0F))
		.texOffs(170, 0).mirror().addBox(19.0F, -2.0F, -52.0F, 1.0F, 10.0F, 84.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(340, 0).addBox(-25.0F, -2.0F, -52.0F, 6.0F, 1.0F, 84.0F, new CubeDeformation(0.0F))
		.texOffs(340, 0).mirror().addBox(19.0F, -2.0F, -52.0F, 6.0F, 1.0F, 84.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(520, 0).addBox(-25.0F, -16.0F, 32.0F, 1.0F, 14.0F, 84.0F, new CubeDeformation(0.0F))
		.texOffs(520, 0).mirror().addBox(24.0F, -16.0F, 32.0F, 1.0F, 14.0F, 84.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(170, 0).addBox(-20.0F, -2.0F, 32.0F, 1.0F, 10.0F, 84.0F, new CubeDeformation(0.0F))
		.texOffs(170, 0).mirror().addBox(19.0F, -2.0F, 32.0F, 1.0F, 10.0F, 84.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(340, 0).addBox(-25.0F, -2.0F, 32.0F, 6.0F, 1.0F, 84.0F, new CubeDeformation(0.0F))
		.texOffs(340, 0).mirror().addBox(19.0F, -2.0F, 32.0F, 6.0F, 1.0F, 84.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 98).addBox(-19.0F, 7.0F, -52.0F, 38.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 98).addBox(-19.0F, 7.0F, -24.0F, 38.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 98).addBox(-19.0F, 7.0F, 4.0F, 38.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 98).addBox(-19.0F, 7.0F, 32.0F, 38.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 98).addBox(-19.0F, 7.0F, 60.0F, 38.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 98).addBox(-19.0F, 7.0F, 88.0F, 38.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 251).addBox(-24.0F, -16.0F, -59.0F, 48.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(110, 251).addBox(-23.0F, -16.0F, -66.0F, 46.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(216, 251).addBox(-22.0F, -16.0F, -73.0F, 44.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(318, 251).addBox(-20.5F, -16.0F, -80.0F, 41.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(414, 251).addBox(-18.5F, -16.0F, -87.0F, 37.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(502, 251).addBox(-16.0F, -16.0F, -94.0F, 32.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(580, 251).addBox(-13.5F, -16.0F, -101.0F, 27.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(648, 251).addBox(-11.0F, -16.0F, -108.0F, 22.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(706, 251).addBox(-8.0F, -16.0F, -115.0F, 16.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(752, 251).addBox(-4.5F, -16.0F, -122.0F, 9.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(784, 251).addBox(-1.0F, -16.0F, -129.0F, 2.0F, 1.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(166, 98).addBox(-24.0F, -16.0F, -52.0F, 48.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(166, 98).addBox(-24.0F, -16.0F, -24.0F, 48.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(166, 98).addBox(-24.0F, -16.0F, 4.0F, 48.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(166, 98).addBox(-24.0F, -16.0F, 32.0F, 48.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(166, 98).addBox(-24.0F, -16.0F, 60.0F, 48.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(166, 98).addBox(-24.0F, -16.0F, 88.0F, 48.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(318, 98).addBox(-24.0F, -16.0F, 116.0F, 48.0F, 24.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 259).addBox(-13.0F, -19.0F, -96.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 259).addBox(11.0F, -19.0F, -96.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(690, 0).addBox(-22.0F, -33.0F, -58.0F, 1.0F, 17.0F, 77.0F, new CubeDeformation(0.0F))
		.texOffs(690, 0).mirror().addBox(21.0F, -33.0F, -58.0F, 1.0F, 17.0F, 77.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 264).addBox(-21.0F, -33.0F, -46.0F, 42.0F, 1.0F, 65.0F, new CubeDeformation(0.0F))
		.texOffs(846, 0).addBox(-22.0F, -33.0F, 19.0F, 1.0F, 17.0F, 77.0F, new CubeDeformation(0.0F))
		.texOffs(846, 0).mirror().addBox(21.0F, -33.0F, 19.0F, 1.0F, 17.0F, 77.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 330).addBox(-21.0F, -33.0F, 19.0F, 42.0F, 1.0F, 77.0F, new CubeDeformation(0.0F))
		.texOffs(0, 408).addBox(-21.0F, -32.0F, 95.0F, 42.0F, 16.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(104, 127).addBox(-13.0F, -46.0F, -30.0F, 26.0F, 13.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(208, 127).addBox(-14.0F, -47.0F, -32.0F, 28.0F, 1.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(500, 98).addBox(-1.0F, -65.0F, -12.0F, 2.0F, 18.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(8, 259).addBox(-6.0F, -58.0F, -13.0F, 12.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(36, 259).addBox(-1.0F, -67.0F, -12.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(44, 259).addBox(13.0F, -40.0F, -24.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(54, 259).addBox(-15.0F, -40.0F, -24.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(86, 408).addBox(7.0F, -38.0F, 10.0F, 10.0F, 5.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(86, 408).addBox(-16.0F, -38.0F, 10.0F, 10.0F, 5.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(86, 408).addBox(7.0F, -38.0F, 28.0F, 10.0F, 5.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(86, 408).addBox(-16.0F, -38.0F, 28.0F, 10.0F, 5.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(508, 98).addBox(-17.0F, -45.0F, 62.0F, 6.0F, 12.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(508, 98).addBox(11.0F, -45.0F, 62.0F, 6.0F, 12.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(540, 98).addBox(-24.0F, -24.0F, 96.0F, 1.0F, 8.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(540, 98).mirror().addBox(23.0F, -24.0F, 96.0F, 1.0F, 8.0F, 20.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(130, 408).addBox(8.0F, -30.0F, 104.0F, 4.0F, 14.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(142, 408).addBox(-8.0F, -30.0F, 108.0F, 4.0F, 14.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(154, 408).addBox(-18.0F, -30.0F, 102.0F, 4.0F, 14.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition right_prua_sotto_0 = hull.addOrReplaceChild("right_prua_sotto_0", CubeListBuilder.create().texOffs(0, 127).addBox(0.0F, -12.0F, -27.0F, 1.0F, 12.0F, 27.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-20.0F, 8.0F, -52.0F, 0.0F, -0.19F, 0.0F));

		PartDefinition left_prua_sotto_0 = hull.addOrReplaceChild("left_prua_sotto_0", CubeListBuilder.create().texOffs(0, 127).mirror().addBox(-1.0F, -12.0F, -27.0F, 1.0F, 12.0F, 27.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(20.0F, 8.0F, -52.0F, 0.0F, 0.19F, 0.0F));

		PartDefinition right_prua_sotto_1 = hull.addOrReplaceChild("right_prua_sotto_1", CubeListBuilder.create().texOffs(0, 166).addBox(0.0F, -12.0F, -28.0F, 1.0F, 12.0F, 28.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-15.0F, 8.0F, -78.0F, 0.0F, -0.2985F, 0.0F));

		PartDefinition left_prua_sotto_1 = hull.addOrReplaceChild("left_prua_sotto_1", CubeListBuilder.create().texOffs(0, 166).mirror().addBox(-1.0F, -12.0F, -28.0F, 1.0F, 12.0F, 28.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(15.0F, 8.0F, -78.0F, 0.0F, 0.2985F, 0.0F));

		PartDefinition right_prua_sotto_2 = hull.addOrReplaceChild("right_prua_sotto_2", CubeListBuilder.create().texOffs(132, 98).addBox(0.0F, -12.0F, -16.0F, 1.0F, 12.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, 8.0F, -104.0F, 0.0F, -0.4636F, 0.0F));

		PartDefinition left_prua_sotto_2 = hull.addOrReplaceChild("left_prua_sotto_2", CubeListBuilder.create().texOffs(132, 98).mirror().addBox(-1.0F, -12.0F, -16.0F, 1.0F, 12.0F, 16.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(7.0F, 8.0F, -104.0F, 0.0F, 0.4636F, 0.0F));

		PartDefinition right_prua_0 = hull.addOrReplaceChild("right_prua_0", CubeListBuilder.create().texOffs(0, 206).addBox(0.0F, -14.0F, -31.0F, 1.0F, 14.0F, 31.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-25.0F, -4.0F, -52.0F, 0.0F, -0.1651F, 0.0F));

		PartDefinition left_prua_0 = hull.addOrReplaceChild("left_prua_0", CubeListBuilder.create().texOffs(0, 206).mirror().addBox(-1.0F, -14.0F, -31.0F, 1.0F, 14.0F, 31.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(25.0F, -4.0F, -52.0F, 0.0F, 0.1651F, 0.0F));

		PartDefinition right_prua_1 = hull.addOrReplaceChild("right_prua_1", CubeListBuilder.create().texOffs(64, 206).addBox(0.0F, -14.0F, -30.0F, 1.0F, 14.0F, 30.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-20.0F, -4.0F, -82.0F, 0.0F, -0.343F, 0.0F));

		PartDefinition left_prua_1 = hull.addOrReplaceChild("left_prua_1", CubeListBuilder.create().texOffs(64, 206).mirror().addBox(-1.0F, -14.0F, -30.0F, 1.0F, 14.0F, 30.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(20.0F, -4.0F, -82.0F, 0.0F, 0.343F, 0.0F));

		PartDefinition right_prua_2 = hull.addOrReplaceChild("right_prua_2", CubeListBuilder.create().texOffs(56, 127).addBox(0.0F, -14.0F, -23.0F, 1.0F, 14.0F, 23.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.0F, -4.0F, -110.0F, 0.0F, -0.4636F, 0.0F));

		PartDefinition left_prua_2 = hull.addOrReplaceChild("left_prua_2", CubeListBuilder.create().texOffs(56, 127).mirror().addBox(-1.0F, -14.0F, -23.0F, 1.0F, 14.0F, 23.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(10.0F, -4.0F, -110.0F, 0.0F, 0.4636F, 0.0F));

		PartDefinition cabina_fronte = hull.addOrReplaceChild("cabina_fronte", CubeListBuilder.create().texOffs(416, 98).addBox(-20.5F, -18.0F, -1.0F, 41.0F, 19.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -18.0F, -58.0F, -0.6458F, 0.0F, 0.0F));

		PartDefinition ali = body.addOrReplaceChild("ali", CubeListBuilder.create().texOffs(582, 98).addBox(-15.0F, 6.0F, -69.0F, 2.0F, 18.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(582, 98).addBox(13.0F, 6.0F, -69.0F, 2.0F, 18.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(582, 98).addBox(-15.0F, 6.0F, 75.0F, 2.0F, 18.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(582, 98).addBox(13.0F, 6.0F, 75.0F, 2.0F, 18.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(166, 408).addBox(-1.0F, 8.0F, 70.0F, 2.0F, 14.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition ala_0_destra = ali.addOrReplaceChild("ala_0_destra", CubeListBuilder.create().texOffs(0, 425).addBox(-46.0F, 0.0F, -4.0F, 46.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 30.0F, -66.0F, 0.0F, 0.0F, 0.4189F));

		PartDefinition ala_0_sinistra = ali.addOrReplaceChild("ala_0_sinistra", CubeListBuilder.create().texOffs(0, 425).addBox(0.0F, 0.0F, -4.0F, 46.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 30.0F, -66.0F, 0.0F, 0.0F, -0.4189F));

		PartDefinition ala_1_destra = ali.addOrReplaceChild("ala_1_destra", CubeListBuilder.create().texOffs(110, 425).addBox(-42.0F, 0.0F, -4.0F, 42.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 30.0F, 78.0F, 0.0F, 0.0F, 0.4189F));

		PartDefinition ala_1_sinistra = ali.addOrReplaceChild("ala_1_sinistra", CubeListBuilder.create().texOffs(110, 425).addBox(0.0F, 0.0F, -4.0F, 42.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 30.0F, 78.0F, 0.0F, 0.0F, -0.4189F));

		return LayerDefinition.create(meshdefinition, 1024, 512);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}