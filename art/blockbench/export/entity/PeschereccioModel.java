// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class PeschereccioModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "pescherecciomodel"), "main");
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

	public PeschereccioModel(ModelPart root) {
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
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-25.0F, -17.0F, -34.0F, 1.0F, 17.0F, 63.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).mirror().addBox(24.0F, -17.0F, -34.0F, 1.0F, 17.0F, 63.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(128, 0).addBox(-20.0F, 0.0F, -34.0F, 1.0F, 10.0F, 63.0F, new CubeDeformation(0.0F))
		.texOffs(128, 0).mirror().addBox(19.0F, 0.0F, -34.0F, 1.0F, 10.0F, 63.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(256, 0).addBox(-25.0F, 0.0F, -34.0F, 6.0F, 1.0F, 63.0F, new CubeDeformation(0.0F))
		.texOffs(256, 0).mirror().addBox(19.0F, 0.0F, -34.0F, 6.0F, 1.0F, 63.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 80).addBox(-25.0F, -17.0F, 29.0F, 1.0F, 17.0F, 63.0F, new CubeDeformation(0.0F))
		.texOffs(0, 80).mirror().addBox(24.0F, -17.0F, 29.0F, 1.0F, 17.0F, 63.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(128, 0).addBox(-20.0F, 0.0F, 29.0F, 1.0F, 10.0F, 63.0F, new CubeDeformation(0.0F))
		.texOffs(128, 0).mirror().addBox(19.0F, 0.0F, 29.0F, 1.0F, 10.0F, 63.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(256, 0).addBox(-25.0F, 0.0F, 29.0F, 6.0F, 1.0F, 63.0F, new CubeDeformation(0.0F))
		.texOffs(256, 0).mirror().addBox(19.0F, 0.0F, 29.0F, 6.0F, 1.0F, 63.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 160).addBox(-19.0F, 9.0F, -34.0F, 38.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(0, 160).addBox(-19.0F, 9.0F, 8.0F, 38.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(0, 160).addBox(-19.0F, 9.0F, 50.0F, 38.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(128, 80).addBox(-24.0F, -9.0F, -34.0F, 48.0F, 1.0F, 63.0F, new CubeDeformation(0.0F))
		.texOffs(0, 203).addBox(-24.0F, -9.0F, 29.0F, 48.0F, 1.0F, 63.0F, new CubeDeformation(0.0F))
		.texOffs(0, 292).addBox(-22.5F, -21.0F, -40.0F, 45.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(102, 292).addBox(-21.5F, -21.0F, -46.0F, 43.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(200, 292).addBox(-20.5F, -21.0F, -52.0F, 41.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(294, 292).addBox(-19.5F, -21.0F, -58.0F, 39.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(384, 292).addBox(-17.5F, -21.0F, -64.0F, 35.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 299).addBox(-15.0F, -21.0F, -70.0F, 30.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(72, 299).addBox(-12.5F, -21.0F, -76.0F, 25.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(134, 299).addBox(-9.5F, -21.0F, -82.0F, 19.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(466, 292).addBox(-6.5F, -21.0F, -88.0F, 13.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(184, 299).addBox(-3.5F, -21.0F, -94.0F, 7.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 306).addBox(-24.0F, -21.0F, -35.0F, 48.0F, 12.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 319).addBox(-24.0F, -17.0F, 92.0F, 48.0F, 27.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(98, 306).addBox(-6.0F, -26.0F, -70.0F, 12.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(132, 306).addBox(-15.5F, -19.0F, -77.0F, 2.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(132, 306).mirror().addBox(13.5F, -19.0F, -77.0F, 2.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(262, 160).addBox(-19.0F, -35.0F, -62.0F, 1.0F, 7.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(262, 160).mirror().addBox(18.0F, -35.0F, -62.0F, 1.0F, 7.0F, 26.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(314, 203).addBox(-17.0F, -35.0F, -34.0F, 34.0F, 14.0F, 32.0F, new CubeDeformation(0.0F))
		.texOffs(0, 347).addBox(-17.0F, -21.0F, -34.0F, 34.0F, 12.0F, 32.0F, new CubeDeformation(0.0F))
		.texOffs(316, 160).addBox(-15.0F, -48.0F, -32.0F, 30.0F, 13.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(98, 319).addBox(-17.0F, -49.0F, -36.0F, 34.0F, 1.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(0, 391).addBox(-23.0F, -35.0F, -30.0F, 6.0F, 1.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(0, 391).mirror().addBox(17.0F, -35.0F, -30.0F, 6.0F, 1.0F, 14.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(26, 267).addBox(-23.0F, -40.0F, -30.0F, 1.0F, 5.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(26, 267).mirror().addBox(22.0F, -40.0F, -30.0F, 1.0F, 5.0F, 14.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(210, 299).addBox(22.0F, -40.0F, -30.0F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(220, 299).addBox(-24.0F, -40.0F, -30.0F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(416, 160).addBox(-1.5F, -83.0F, -24.0F, 3.0F, 34.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 406).addBox(-13.0F, -72.0F, -23.5F, 26.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(230, 299).addBox(-9.0F, -63.0F, -28.0F, 18.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(272, 299).addBox(-1.5F, -86.0F, -24.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(284, 299).addBox(10.0F, -70.0F, -22.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(284, 299).addBox(5.0F, -70.0F, -22.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(284, 299).addBox(-8.0F, -70.0F, -22.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(284, 299).addBox(-13.0F, -70.0F, -22.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(428, 160).addBox(13.0F, -79.0F, -14.0F, 1.0F, 30.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(428, 160).addBox(-13.0F, -79.0F, -14.0F, 1.0F, 30.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(142, 306).addBox(3.0F, -55.0F, -16.0F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(432, 160).addBox(-13.0F, -55.0F, -10.0F, 9.0F, 20.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(40, 391).addBox(-18.0F, -31.0F, -12.0F, 1.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(40, 391).addBox(17.0F, -31.0F, -12.0F, 1.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(56, 391).addBox(-16.0F, -12.0F, 6.0F, 32.0F, 3.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(56, 267).addBox(5.0F, -21.0F, 7.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(56, 267).addBox(-15.0F, -21.0F, 7.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(144, 391).addBox(-5.0F, -18.0F, 8.0F, 10.0F, 7.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(96, 267).addBox(-9.0F, -13.0F, 27.0F, 18.0F, 4.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(174, 306).addBox(13.0F, -13.0F, 24.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(206, 306).addBox(13.0F, -17.0F, 24.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(238, 306).addBox(13.0F, -13.0F, 33.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(174, 306).addBox(-21.0F, -13.0F, 26.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(206, 306).addBox(-21.0F, -17.0F, 26.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(238, 306).addBox(-21.0F, -21.0F, 26.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(164, 267).addBox(-11.0F, -14.0F, 48.0F, 18.0F, 5.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(270, 306).addBox(-8.0F, -17.0F, 51.0F, 11.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(296, 299).addBox(2.0F, -15.0F, 47.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(296, 299).addBox(-3.0F, -15.0F, 60.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(296, 299).addBox(-12.0F, -15.0F, 50.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(296, 299).addBox(-9.0F, -15.0F, 61.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(468, 160).addBox(-22.0F, -45.0F, 76.0F, 3.0F, 36.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(468, 160).mirror().addBox(19.0F, -45.0F, 76.0F, 3.0F, 36.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 410).addBox(-22.0F, -49.0F, 76.0F, 44.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(308, 299).addBox(9.0F, -45.0F, 77.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(228, 267).addBox(10.0F, -40.0F, 77.5F, 1.0F, 22.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(308, 299).addBox(-12.0F, -45.0F, 77.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(228, 267).addBox(-11.0F, -40.0F, 77.5F, 1.0F, 22.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(232, 267).addBox(-16.0F, -26.0F, 74.0F, 32.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(132, 347).addBox(-27.0F, -26.0F, 72.0F, 2.0F, 14.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(132, 347).mirror().addBox(25.0F, -26.0F, 72.0F, 2.0F, 14.0F, 18.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(318, 299).addBox(-2.0F, -51.0F, 77.0F, 4.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(316, 267).addBox(22.0F, -35.0F, 90.0F, 1.0F, 18.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(320, 267).addBox(23.0F, -34.0F, 91.0F, 0.0F, 7.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(342, 267).addBox(-27.0F, -12.0F, -20.0F, 2.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(342, 267).mirror().addBox(25.0F, -12.0F, -20.0F, 2.0F, 9.0F, 9.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(342, 267).addBox(-27.0F, -12.0F, 10.0F, 2.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(342, 267).mirror().addBox(25.0F, -12.0F, 10.0F, 2.0F, 9.0F, 9.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(342, 267).addBox(-27.0F, -12.0F, 42.0F, 2.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(342, 267).mirror().addBox(25.0F, -12.0F, 42.0F, 2.0F, 9.0F, 9.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(342, 267).addBox(-27.0F, -12.0F, 70.0F, 2.0F, 9.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(342, 267).mirror().addBox(25.0F, -12.0F, 70.0F, 2.0F, 9.0F, 9.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition right_prua_sotto_0 = hull.addOrReplaceChild("right_prua_sotto_0", CubeListBuilder.create().texOffs(160, 160).addBox(0.0F, -13.0F, -27.0F, 1.0F, 13.0F, 27.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-20.0F, 10.0F, -34.0F, 0.0F, -0.2268F, 0.0F));

		PartDefinition left_prua_sotto_0 = hull.addOrReplaceChild("left_prua_sotto_0", CubeListBuilder.create().texOffs(160, 160).mirror().addBox(-1.0F, -13.0F, -27.0F, 1.0F, 13.0F, 27.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(20.0F, 10.0F, -34.0F, 0.0F, 0.2268F, 0.0F));

		PartDefinition right_prua_sotto_1 = hull.addOrReplaceChild("right_prua_sotto_1", CubeListBuilder.create().texOffs(216, 160).addBox(0.0F, -13.0F, -22.0F, 1.0F, 13.0F, 22.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-14.0F, 10.0F, -60.0F, 0.0F, -0.3805F, 0.0F));

		PartDefinition left_prua_sotto_1 = hull.addOrReplaceChild("left_prua_sotto_1", CubeListBuilder.create().texOffs(216, 160).mirror().addBox(-1.0F, -13.0F, -22.0F, 1.0F, 13.0F, 22.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(14.0F, 10.0F, -60.0F, 0.0F, 0.3805F, 0.0F));

		PartDefinition right_prua_sotto_2 = hull.addOrReplaceChild("right_prua_sotto_2", CubeListBuilder.create().texOffs(0, 267).addBox(0.0F, -13.0F, -12.0F, 1.0F, 13.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, 10.0F, -80.0F, 0.0F, -0.5404F, 0.0F));

		PartDefinition left_prua_sotto_2 = hull.addOrReplaceChild("left_prua_sotto_2", CubeListBuilder.create().texOffs(0, 267).mirror().addBox(-1.0F, -13.0F, -12.0F, 1.0F, 13.0F, 12.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(6.0F, 10.0F, -80.0F, 0.0F, 0.5404F, 0.0F));

		PartDefinition right_prua_0 = hull.addOrReplaceChild("right_prua_0", CubeListBuilder.create().texOffs(394, 0).addBox(0.0F, -26.0F, -29.0F, 1.0F, 26.0F, 29.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-25.0F, -2.0F, -34.0F, 0.0F, -0.1767F, 0.0F));

		PartDefinition left_prua_0 = hull.addOrReplaceChild("left_prua_0", CubeListBuilder.create().texOffs(394, 0).mirror().addBox(-1.0F, -26.0F, -29.0F, 1.0F, 26.0F, 29.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(25.0F, -2.0F, -34.0F, 0.0F, 0.1767F, 0.0F));

		PartDefinition right_prua_1 = hull.addOrReplaceChild("right_prua_1", CubeListBuilder.create().texOffs(222, 203).addBox(0.0F, -26.0F, -25.0F, 1.0F, 26.0F, 25.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-20.0F, -2.0F, -62.0F, 0.0F, -0.4266F, 0.0F));

		PartDefinition left_prua_1 = hull.addOrReplaceChild("left_prua_1", CubeListBuilder.create().texOffs(222, 203).mirror().addBox(-1.0F, -26.0F, -25.0F, 1.0F, 26.0F, 25.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(20.0F, -2.0F, -62.0F, 0.0F, 0.4266F, 0.0F));

		PartDefinition right_prua_2 = hull.addOrReplaceChild("right_prua_2", CubeListBuilder.create().texOffs(274, 203).addBox(0.0F, -26.0F, -19.0F, 1.0F, 26.0F, 19.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.0F, -2.0F, -84.0F, 0.0F, -0.5586F, 0.0F));

		PartDefinition left_prua_2 = hull.addOrReplaceChild("left_prua_2", CubeListBuilder.create().texOffs(274, 203).mirror().addBox(-1.0F, -26.0F, -19.0F, 1.0F, 26.0F, 19.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(10.0F, -2.0F, -84.0F, 0.0F, 0.5586F, 0.0F));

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