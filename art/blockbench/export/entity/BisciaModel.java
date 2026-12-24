// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class BisciaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "bisciamodel"), "main");
	private final ModelPart body;
	private final ModelPart anello_1;
	private final ModelPart anello_2;
	private final ModelPart anello_3;
	private final ModelPart anello_4;
	private final ModelPart anello_5;
	private final ModelPart anello_6;
	private final ModelPart anello_7;
	private final ModelPart testa;
	private final ModelPart lingua;

	public BisciaModel(ModelPart root) {
		this.body = root.getChild("body");
		this.anello_1 = this.body.getChild("anello_1");
		this.anello_2 = this.anello_1.getChild("anello_2");
		this.anello_3 = this.anello_2.getChild("anello_3");
		this.anello_4 = this.anello_3.getChild("anello_4");
		this.anello_5 = this.anello_4.getChild("anello_5");
		this.anello_6 = this.anello_5.getChild("anello_6");
		this.anello_7 = this.anello_6.getChild("anello_7");
		this.testa = this.body.getChild("testa");
		this.lingua = this.testa.getChild("lingua");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 22.5F, -14.0F));

		PartDefinition anello_1 = body.addOrReplaceChild("anello_1", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 6.0F));

		PartDefinition anello_2 = anello_1.addOrReplaceChild("anello_2", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 6.0F));

		PartDefinition anello_3 = anello_2.addOrReplaceChild("anello_3", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 6.0F));

		PartDefinition anello_4 = anello_3.addOrReplaceChild("anello_4", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 6.0F));

		PartDefinition anello_5 = anello_4.addOrReplaceChild("anello_5", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 6.0F));

		PartDefinition anello_6 = anello_5.addOrReplaceChild("anello_6", CubeListBuilder.create().texOffs(18, 0).addBox(-1.0F, -0.5F, 0.0F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 6.0F));

		PartDefinition anello_7 = anello_6.addOrReplaceChild("anello_7", CubeListBuilder.create().texOffs(18, 0).addBox(-1.0F, -0.5F, 0.0F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 6.0F));

		PartDefinition testa = body.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(34, 0).addBox(-2.0F, -1.9F, -5.0F, 4.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition lingua = testa.addOrReplaceChild("lingua", CubeListBuilder.create().texOffs(0, 9).addBox(-0.5F, 0.2F, -3.0F, 1.0F, 0.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.3F, -5.0F));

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