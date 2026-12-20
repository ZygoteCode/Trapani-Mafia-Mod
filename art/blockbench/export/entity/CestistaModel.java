// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CestistaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "cestistamodel"), "main");
	private final ModelPart tutto;
	private final ModelPart corpo;
	private final ModelPart testa;
	private final ModelPart right_arm;
	private final ModelPart left_arm;
	private final ModelPart right_leg;
	private final ModelPart left_leg;
	private final ModelPart palla;

	public CestistaModel(ModelPart root) {
		this.tutto = root.getChild("tutto");
		this.corpo = this.tutto.getChild("corpo");
		this.testa = this.corpo.getChild("testa");
		this.right_arm = this.corpo.getChild("right_arm");
		this.left_arm = this.corpo.getChild("left_arm");
		this.right_leg = this.tutto.getChild("right_leg");
		this.left_leg = this.tutto.getChild("left_leg");
		this.palla = this.tutto.getChild("palla");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition tutto = partdefinition.addOrReplaceChild("tutto", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition corpo = tutto.addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -12.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -15.0F, 0.0F));

		PartDefinition testa = corpo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(24, 0).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -12.0F, 0.0F));

		PartDefinition right_arm = corpo.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(48, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-5.5F, -11.0F, 0.0F));

		PartDefinition left_arm = corpo.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(48, 0).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(5.5F, -11.0F, 0.0F));

		PartDefinition right_leg = tutto.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 15.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, -15.0F, 0.0F));

		PartDefinition left_leg = tutto.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 15.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(2.0F, -15.0F, 0.0F));

		PartDefinition palla = tutto.addOrReplaceChild("palla", CubeListBuilder.create().texOffs(0, 35).addBox(-9.5F, -6.0F, -7.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		tutto.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}