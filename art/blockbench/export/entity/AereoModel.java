// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class AereoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "aereomodel"), "main");
	private final ModelPart body;
	private final ModelPart deriva;
	private final ModelPart ala_destra;
	private final ModelPart piano_destra;
	private final ModelPart ala_sinistra;
	private final ModelPart piano_sinistra;

	public AereoModel(ModelPart root) {
		this.body = root.getChild("body");
		this.deriva = this.body.getChild("deriva");
		this.ala_destra = this.body.getChild("ala_destra");
		this.piano_destra = this.body.getChild("piano_destra");
		this.ala_sinistra = this.body.getChild("ala_sinistra");
		this.piano_sinistra = this.body.getChild("piano_sinistra");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -6.0F, -62.0F, 16.0F, 12.0F, 60.0F, new CubeDeformation(0.0F))
		.texOffs(0, 72).addBox(-6.0F, -8.0F, -62.0F, 12.0F, 16.0F, 60.0F, new CubeDeformation(0.0F))
		.texOffs(152, 0).addBox(-8.0F, -6.0F, -2.0F, 16.0F, 12.0F, 60.0F, new CubeDeformation(0.0F))
		.texOffs(144, 72).addBox(-6.0F, -8.0F, -2.0F, 12.0F, 16.0F, 60.0F, new CubeDeformation(0.0F))
		.texOffs(0, 148).addBox(-6.5F, -6.0F, -67.0F, 13.0F, 13.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(36, 148).addBox(-5.0F, -4.5F, -71.0F, 10.0F, 10.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 166).addBox(-3.0F, -2.5F, -74.0F, 6.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(64, 148).addBox(-6.5F, -6.0F, 58.0F, 13.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(106, 148).addBox(-4.5F, -5.5F, 66.0F, 9.0F, 8.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(0, 175).addBox(-2.5F, -5.0F, 73.0F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 250).addBox(-28.0F, 3.0F, -18.0F, 8.0F, 8.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(52, 250).addBox(20.0F, 3.0F, -18.0F, 8.0F, 8.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(12, 247).addBox(-1.0F, 8.0F, -40.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(20, 247).addBox(-1.0F, -9.0F, -8.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition deriva = body.addOrReplaceChild("deriva", CubeListBuilder.create().texOffs(0, 186).addBox(-0.5F, -24.0F, -2.0F, 1.0F, 26.0F, 15.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, 56.0F, -0.5934F, 0.0F, 0.0F));

		PartDefinition ala_destra = body.addOrReplaceChild("ala_destra", CubeListBuilder.create().texOffs(0, 227).addBox(-30.0F, 0.0F, -2.0F, 30.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(20, 175).addBox(-61.0F, 0.0F, 6.0F, 31.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(138, 148).addBox(-61.4F, -6.0F, 9.0F, 1.0F, 7.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 247).addBox(-62.0F, 0.0F, 6.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0F, 4.0F, -6.0F, 0.0F, -0.4538F, 0.0873F));

		PartDefinition piano_destra = body.addOrReplaceChild("piano_destra", CubeListBuilder.create().texOffs(102, 175).addBox(-23.0F, -1.0F, -2.0F, 23.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -3.0F, 64.0F, 0.0F, -0.4189F, 0.0873F));

		PartDefinition ala_sinistra = body.addOrReplaceChild("ala_sinistra", CubeListBuilder.create().texOffs(98, 227).addBox(0.0F, 0.0F, -2.0F, 30.0F, 1.0F, 19.0F, new CubeDeformation(0.0F))
		.texOffs(168, 175).addBox(30.0F, 0.0F, 6.0F, 31.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(152, 148).addBox(60.4F, -6.0F, 9.0F, 1.0F, 7.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(6, 247).addBox(61.0F, 0.0F, 6.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0F, 4.0F, -6.0F, 0.0F, 0.4538F, -0.0873F));

		PartDefinition piano_sinistra = body.addOrReplaceChild("piano_sinistra", CubeListBuilder.create().texOffs(250, 175).addBox(0.0F, -1.0F, -2.0F, 23.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -3.0F, 64.0F, 0.0F, 0.4189F, -0.0873F));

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