// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CrocieraModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "crocieramodel"), "main");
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
	private final ModelPart ponti;
	private final ModelPart fumaiolo;

	public CrocieraModel(ModelPart root) {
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
		this.ponti = this.body.getChild("ponti");
		this.fumaiolo = this.ponti.getChild("fumaiolo");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-40.0F, -28.0F, -196.0F, 1.0F, 50.0F, 119.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).mirror().addBox(39.0F, -28.0F, -196.0F, 1.0F, 50.0F, 119.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(240, 0).addBox(-40.0F, -28.0F, -77.0F, 1.0F, 50.0F, 119.0F, new CubeDeformation(0.0F))
		.texOffs(240, 0).mirror().addBox(39.0F, -28.0F, -77.0F, 1.0F, 50.0F, 119.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(480, 0).addBox(-40.0F, -28.0F, 42.0F, 1.0F, 50.0F, 119.0F, new CubeDeformation(0.0F))
		.texOffs(480, 0).mirror().addBox(39.0F, -28.0F, 42.0F, 1.0F, 50.0F, 119.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(720, 0).addBox(-40.0F, -28.0F, 161.0F, 1.0F, 50.0F, 119.0F, new CubeDeformation(0.0F))
		.texOffs(720, 0).mirror().addBox(39.0F, -28.0F, 161.0F, 1.0F, 50.0F, 119.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 169).addBox(-39.0F, -27.0F, -196.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, -162.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, -128.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, -94.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, -60.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, -26.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, 8.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, 42.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, 76.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, 110.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, 144.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, 178.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, 212.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-39.0F, -27.0F, 246.0F, 78.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 269).addBox(-39.0F, -28.0F, -205.0F, 78.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(174, 269).addBox(-38.0F, -28.0F, -214.0F, 76.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(344, 269).addBox(-36.5F, -28.0F, -223.0F, 73.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(508, 269).addBox(-35.5F, -28.0F, -232.0F, 71.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(668, 269).addBox(-32.5F, -28.0F, -241.0F, 65.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(816, 269).addBox(-29.0F, -28.0F, -250.0F, 58.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(0, 279).addBox(-25.5F, -28.0F, -259.0F, 51.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(120, 279).addBox(-22.5F, -28.0F, -268.0F, 45.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(228, 279).addBox(-15.5F, -28.0F, -277.0F, 31.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(950, 269).addBox(-9.0F, -28.0F, -286.0F, 18.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(308, 279).addBox(-2.5F, -28.0F, -295.0F, 5.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(1004, 269).addBox(-27.5F, -20.0F, -259.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(1014, 269).addBox(24.5F, -20.0F, -259.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 289).addBox(-9.0F, -32.0F, -258.0F, 18.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 301).addBox(-1.0F, -40.0F, -274.0F, 2.0F, 12.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(450, 204).addBox(-39.0F, -28.0F, 280.0F, 78.0F, 50.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(224, 169).addBox(-34.0F, -5.0F, 282.0F, 68.0F, 27.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(456, 279).addBox(9.0F, -35.0F, -226.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(462, 279).addBox(4.0F, -35.0F, -228.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(468, 279).addBox(-1.0F, -35.0F, -226.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(474, 279).addBox(-6.0F, -35.0F, -228.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(480, 279).addBox(-11.0F, -35.0F, -226.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition right_prua_sotto_0 = hull.addOrReplaceChild("right_prua_sotto_0", CubeListBuilder.create().texOffs(0, 204).addBox(0.0F, -30.0F, -35.0F, 2.0F, 30.0F, 35.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-38.0F, 22.0F, -196.0F, 0.0F, -0.2031F, 0.0F));

		PartDefinition left_prua_sotto_0 = hull.addOrReplaceChild("left_prua_sotto_0", CubeListBuilder.create().texOffs(0, 204).mirror().addBox(-2.0F, -30.0F, -35.0F, 2.0F, 30.0F, 35.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(38.0F, 22.0F, -196.0F, 0.0F, 0.2031F, 0.0F));

		PartDefinition right_prua_sotto_1 = hull.addOrReplaceChild("right_prua_sotto_1", CubeListBuilder.create().texOffs(74, 204).addBox(0.0F, -30.0F, -35.0F, 2.0F, 30.0F, 35.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-31.0F, 22.0F, -230.0F, 0.0F, -0.3859F, 0.0F));

		PartDefinition left_prua_sotto_1 = hull.addOrReplaceChild("left_prua_sotto_1", CubeListBuilder.create().texOffs(74, 204).mirror().addBox(-2.0F, -30.0F, -35.0F, 2.0F, 30.0F, 35.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(31.0F, 22.0F, -230.0F, 0.0F, 0.3859F, 0.0F));

		PartDefinition right_prua_sotto_2 = hull.addOrReplaceChild("right_prua_sotto_2", CubeListBuilder.create().texOffs(148, 204).addBox(0.0F, -30.0F, -29.0F, 2.0F, 30.0F, 29.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-18.0F, 22.0F, -262.0F, 0.0F, -0.6857F, 0.0F));

		PartDefinition left_prua_sotto_2 = hull.addOrReplaceChild("left_prua_sotto_2", CubeListBuilder.create().texOffs(148, 204).mirror().addBox(-2.0F, -30.0F, -29.0F, 2.0F, 30.0F, 29.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(18.0F, 22.0F, -262.0F, 0.0F, 0.6857F, 0.0F));

		PartDefinition right_prua_0 = hull.addOrReplaceChild("right_prua_0", CubeListBuilder.create().texOffs(210, 204).addBox(0.0F, -24.0F, -39.0F, 2.0F, 24.0F, 39.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-40.0F, -8.0F, -196.0F, 0.0F, -0.1308F, 0.0F));

		PartDefinition left_prua_0 = hull.addOrReplaceChild("left_prua_0", CubeListBuilder.create().texOffs(210, 204).mirror().addBox(-2.0F, -24.0F, -39.0F, 2.0F, 24.0F, 39.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(40.0F, -8.0F, -196.0F, 0.0F, 0.1308F, 0.0F));

		PartDefinition right_prua_1 = hull.addOrReplaceChild("right_prua_1", CubeListBuilder.create().texOffs(292, 204).addBox(0.0F, -24.0F, -37.0F, 2.0F, 24.0F, 37.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-35.0F, -8.0F, -234.0F, 0.0F, -0.3652F, 0.0F));

		PartDefinition left_prua_1 = hull.addOrReplaceChild("left_prua_1", CubeListBuilder.create().texOffs(292, 204).mirror().addBox(-2.0F, -24.0F, -37.0F, 2.0F, 24.0F, 37.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(35.0F, -8.0F, -234.0F, 0.0F, 0.3652F, 0.0F));

		PartDefinition right_prua_2 = hull.addOrReplaceChild("right_prua_2", CubeListBuilder.create().texOffs(370, 204).addBox(0.0F, -24.0F, -38.0F, 2.0F, 24.0F, 38.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-22.0F, -8.0F, -268.0F, 0.0F, -0.6328F, 0.0F));

		PartDefinition left_prua_2 = hull.addOrReplaceChild("left_prua_2", CubeListBuilder.create().texOffs(370, 204).mirror().addBox(-2.0F, -24.0F, -38.0F, 2.0F, 24.0F, 38.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(22.0F, -8.0F, -268.0F, 0.0F, 0.6328F, 0.0F));

		PartDefinition ponti = body.addOrReplaceChild("ponti", CubeListBuilder.create().texOffs(0, 315).addBox(-36.0F, -60.0F, -186.0F, 1.0F, 60.0F, 105.0F, new CubeDeformation(0.0F))
		.texOffs(0, 315).mirror().addBox(35.0F, -60.0F, -186.0F, 1.0F, 60.0F, 105.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(212, 315).addBox(-36.0F, -60.0F, -81.0F, 1.0F, 60.0F, 105.0F, new CubeDeformation(0.0F))
		.texOffs(212, 315).mirror().addBox(35.0F, -60.0F, -81.0F, 1.0F, 60.0F, 105.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(424, 315).addBox(-36.0F, -60.0F, 24.0F, 1.0F, 60.0F, 105.0F, new CubeDeformation(0.0F))
		.texOffs(424, 315).mirror().addBox(35.0F, -60.0F, 24.0F, 1.0F, 60.0F, 105.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(636, 315).addBox(-36.0F, -60.0F, 129.0F, 1.0F, 60.0F, 105.0F, new CubeDeformation(0.0F))
		.texOffs(636, 315).mirror().addBox(35.0F, -60.0F, 129.0F, 1.0F, 60.0F, 105.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -186.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -167.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -148.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -129.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -110.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -91.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -72.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -53.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -34.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, -15.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 4.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 23.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 42.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 61.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 80.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 99.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 118.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 137.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 156.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 175.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 194.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(0, 480).addBox(-36.5F, -12.0F, 213.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(52, 289).addBox(-35.0F, -11.0F, -187.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(194, 289).addBox(-35.0F, -11.0F, 232.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -181.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -162.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -143.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -124.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -105.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -86.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -67.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -48.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -29.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, -10.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 9.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 28.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 47.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 66.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 85.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 104.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 123.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 142.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 161.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 180.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(184, 480).addBox(-36.5F, -24.0F, 199.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(336, 289).addBox(-35.0F, -23.0F, -182.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(478, 289).addBox(-35.0F, -23.0F, 218.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -176.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -157.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -138.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -119.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -100.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -81.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -62.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -43.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -24.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, -5.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 14.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 33.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 52.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 71.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 90.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 109.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 128.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 147.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 166.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(368, 480).addBox(-36.5F, -36.0F, 185.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(620, 289).addBox(-35.0F, -35.0F, -177.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(762, 289).addBox(-35.0F, -35.0F, 204.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, -171.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, -152.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, -133.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, -114.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, -95.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, -76.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, -57.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, -38.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, -19.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 0.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 19.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 38.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 57.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 76.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 95.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 114.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 133.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 152.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(552, 480).addBox(-36.5F, -48.0F, 171.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(8, 301).addBox(-35.0F, -47.0F, -172.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(150, 301).addBox(-35.0F, -47.0F, 190.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, -166.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, -147.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, -128.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, -109.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, -90.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, -71.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, -52.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, -33.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, -14.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, 5.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, 24.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, 43.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, 62.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, 81.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, 100.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, 119.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, 138.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(736, 480).addBox(-36.5F, -60.0F, 157.0F, 73.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(292, 301).addBox(-35.0F, -59.0F, -167.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(434, 301).addBox(-35.0F, -59.0F, 176.0F, 70.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(376, 169).addBox(-44.0F, -58.0F, -172.0F, 88.0F, 10.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(588, 169).addBox(-40.0F, -60.0F, -171.0F, 80.0F, 2.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(0, 500).addBox(44.0F, -54.0F, -166.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(6, 500).addBox(-45.0F, -54.0F, -166.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(792, 169).addBox(-2.0F, -86.0F, -160.0F, 4.0F, 26.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(12, 500).addBox(-12.0F, -76.0F, -159.0F, 24.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(64, 500).addBox(-9.0F, -82.0F, -159.0F, 18.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(920, 480).addBox(-5.0F, -71.0F, -150.0F, 10.0F, 9.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(104, 500).addBox(-1.0F, -88.0F, -159.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(610, 204).addBox(-16.0F, -62.0F, 20.0F, 32.0F, 2.0F, 46.0F, new CubeDeformation(0.0F))
		.texOffs(0, 504).addBox(-13.0F, -61.5F, 23.0F, 26.0F, 1.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(-29.0F, -62.0F, 20.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(21.0F, -62.0F, 20.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(-29.0F, -62.0F, 27.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(21.0F, -62.0F, 27.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(-29.0F, -62.0F, 34.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(21.0F, -62.0F, 34.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(-29.0F, -62.0F, 41.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(21.0F, -62.0F, 41.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(-29.0F, -62.0F, 48.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(21.0F, -62.0F, 48.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(-29.0F, -62.0F, 55.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(21.0F, -62.0F, 55.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(-29.0F, -62.0F, 62.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 545).addBox(21.0F, -62.0F, 62.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 551).addBox(-35.0F, -65.0F, -120.0F, 1.0F, 5.0F, 118.0F, new CubeDeformation(0.0F))
		.texOffs(0, 551).mirror().addBox(34.0F, -65.0F, -120.0F, 1.0F, 5.0F, 118.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(24, 545).addBox(-34.0F, -65.0F, 175.0F, 68.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 674).addBox(-26.0F, -74.0F, -96.0F, 52.0F, 14.0F, 60.0F, new CubeDeformation(0.0F))
		.texOffs(260, 504).addBox(-28.0F, -61.0F, 130.0F, 56.0F, 1.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(-46.0F, -7.0F, -120.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(-45.5F, -11.0F, -118.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, -117.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, -91.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(36.0F, -7.0F, -120.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(36.5F, -11.0F, -118.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, -117.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, -91.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(-46.0F, -7.0F, -62.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(-45.5F, -11.0F, -60.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, -59.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, -33.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(36.0F, -7.0F, -62.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(36.5F, -11.0F, -60.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, -59.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, -33.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(-46.0F, -7.0F, -4.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(-45.5F, -11.0F, -2.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, -1.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, 25.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(36.0F, -7.0F, -4.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(36.5F, -11.0F, -2.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, -1.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, 25.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(-46.0F, -7.0F, 54.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(-45.5F, -11.0F, 56.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, 57.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, 83.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(36.0F, -7.0F, 54.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(36.5F, -11.0F, 56.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, 57.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, 83.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(-46.0F, -7.0F, 112.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(-45.5F, -11.0F, 114.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, 115.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(-42.0F, -11.5F, 141.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(452, 504).addBox(36.0F, -7.0F, 112.0F, 10.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(808, 169).addBox(36.5F, -11.0F, 114.0F, 9.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, 115.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 500).addBox(34.0F, -11.5F, 141.0F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(372, 279).addBox(30.5F, -67.0F, -110.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(378, 279).addBox(-32.5F, -67.0F, -92.0172F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(384, 279).addBox(30.5F, -67.0F, -83.4748F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(390, 279).addBox(-32.5F, -67.0F, -61.6862F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(396, 279).addBox(30.5F, -67.0F, -47.6084F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(402, 279).addBox(-32.5F, -67.0F, -36.5018F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(408, 279).addBox(30.5F, -67.0F, -13.7252F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(414, 279).addBox(-32.5F, -67.0F, -3.5283F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(420, 279).addBox(30.5F, -67.0F, 11.7617F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(426, 279).addBox(-32.5F, -67.0F, 32.8446F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(432, 279).addBox(30.5F, -67.0F, 41.1151F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(438, 279).addBox(-32.5F, -67.0F, 60.6659F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(444, 279).addBox(30.5F, -67.0F, 77.9975F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(450, 279).addBox(-32.5F, -67.0F, 87.006F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -28.0F, 0.0F));

		PartDefinition fumaiolo = ponti.addOrReplaceChild("fumaiolo", CubeListBuilder.create().texOffs(224, 674).addBox(-11.0F, -34.0F, -16.0F, 22.0F, 34.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(132, 504).addBox(-15.0F, -30.0F, -10.0F, 30.0F, 2.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(336, 279).addBox(3.0F, -39.0F, -2.0F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(348, 279).addBox(-2.0F, -39.0F, -2.0F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(360, 279).addBox(-7.0F, -39.0F, -2.0F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -60.0F, 100.0F, -0.1745F, 0.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 1024, 1024);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}