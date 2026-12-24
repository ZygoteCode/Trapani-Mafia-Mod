// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class GabbianoFeritoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "gabbianoferitomodel"), "main");
	private final ModelPart body;
	private final ModelPart collo;
	private final ModelPart testa;
	private final ModelPart right_ala;
	private final ModelPart right_zampa;
	private final ModelPart filo;
	private final ModelPart left_ala;
	private final ModelPart left_zampa;

	public GabbianoFeritoModel(ModelPart root) {
		this.body = root.getChild("body");
		this.collo = this.body.getChild("collo");
		this.testa = this.collo.getChild("testa");
		this.right_ala = this.body.getChild("right_ala");
		this.right_zampa = this.body.getChild("right_zampa");
		this.filo = this.right_zampa.getChild("filo");
		this.left_ala = this.body.getChild("left_ala");
		this.left_zampa = this.body.getChild("left_zampa");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -5.0F, -6.0F, 7.0F, 7.0F, 13.0F, new CubeDeformation(0.0F))
		.texOffs(0, 20).addBox(-2.5F, -3.0F, 7.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 16.0F, 0.0F));

		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(0, 27).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, -5.0F));

		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(0, 37).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(20, 20).addBox(-1.0F, -1.9F, -8.0F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.5F, 0.0F));

		PartDefinition right_ala = body.addOrReplaceChild("right_ala", CubeListBuilder.create().texOffs(40, 0).addBox(-1.0F, -0.2F, -1.0F, 1.0F, 6.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.5F, -4.4F, -4.0F));

		PartDefinition right_zampa = body.addOrReplaceChild("right_zampa", CubeListBuilder.create().texOffs(32, 20).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 48).addBox(-1.5F, 5.0F, -2.9F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.8F, 2.0F, 0.5F));

		PartDefinition filo = right_zampa.addOrReplaceChild("filo", CubeListBuilder.create().texOffs(12, 48).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.1F))
		.texOffs(0, 52).addBox(-6.8F, 1.8F, -0.5F, 6.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.0F, 0.0F));

		PartDefinition left_ala = body.addOrReplaceChild("left_ala", CubeListBuilder.create().texOffs(40, 0).mirror().addBox(0.0F, -0.2F, -1.0F, 1.0F, 6.0F, 14.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(3.5F, -4.4F, -4.0F));

		PartDefinition left_zampa = body.addOrReplaceChild("left_zampa", CubeListBuilder.create().texOffs(32, 20).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 48).mirror().addBox(-1.5F, 5.0F, -2.9F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(1.8F, 2.0F, 0.5F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}