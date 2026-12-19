// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class PanaruCordaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "panarucordamodel"), "main");
	private final ModelPart cesto;
	private final ModelPart biglietto;
	private final ModelPart roba;
	private final ModelPart corda;

	public PanaruCordaModel(ModelPart root) {
		this.cesto = root.getChild("cesto");
		this.biglietto = this.cesto.getChild("biglietto");
		this.roba = this.cesto.getChild("roba");
		this.corda = root.getChild("corda");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition cesto = partdefinition.addOrReplaceChild("cesto", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, 8.0F, -6.0F, 12.0F, 6.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 18).addBox(-5.0F, 12.0F, -5.0F, 10.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(48, 0).addBox(-6.0F, 8.0F, -6.0F, 12.0F, 1.0F, 12.0F, new CubeDeformation(0.35F))
		.texOffs(40, 18).addBox(-5.0F, 9.0F, -5.0F, 10.0F, 1.0F, 10.0F, new CubeDeformation(-0.05F))
		.texOffs(80, 18).addBox(5.0F, 0.0F, -1.0F, 1.0F, 8.0F, 2.0F, new CubeDeformation(-0.1F))
		.texOffs(86, 18).addBox(-6.0F, 0.0F, -1.0F, 1.0F, 8.0F, 2.0F, new CubeDeformation(-0.1F))
		.texOffs(0, 29).addBox(-6.0F, 0.0F, -1.0F, 12.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 10.0F, 0.0F));

		PartDefinition biglietto = cesto.addOrReplaceChild("biglietto", CubeListBuilder.create().texOffs(0, 32).addBox(-3.0F, -4.0F, -4.0F, 6.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

		PartDefinition roba = cesto.addOrReplaceChild("roba", CubeListBuilder.create().texOffs(92, 18).addBox(-4.0F, -3.0F, -2.0F, 8.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 37).addBox(-2.0F, -4.0F, -5.0F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 9.0F, 0.0F));

		PartDefinition corda = partdefinition.addOrReplaceChild("corda", CubeListBuilder.create().texOffs(96, 0).addBox(-0.5F, -16.0F, -0.5F, 1.0F, 16.0F, 1.0F, new CubeDeformation(-0.2F)), PartPose.offset(0.0F, 10.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		cesto.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		corda.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}